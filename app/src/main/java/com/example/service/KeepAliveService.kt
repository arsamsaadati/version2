package com.example.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import com.example.MainActivity
import com.example.R
import com.example.data.LocalPrefsStore
import com.example.data.NetworkMonitor
import com.example.data.NetworkStatusSnapshot
import com.example.data.NetworkTransportKind
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Persistent foreground service keeping the app alive continuously,
 * dynamically updating the top system status-bar notification icon (`4G+` / `Wi-Fi`),
 * syncing the Quick Settings tile, and driving the system-wide floating 4G+ Aura overlay
 * across all phone screens even when the app UI is closed.
 */
class KeepAliveService : Service() {

  companion object {
    const val ACTION_START = "com.example.service.KEEP_ALIVE_START"
    const val ACTION_REFRESH = "com.example.service.KEEP_ALIVE_REFRESH"
    const val ACTION_STOP = "com.example.service.KEEP_ALIVE_STOP"
    private const val CHANNEL_ID = "mozaik_keep_alive_channel"
    private const val NOTIFICATION_ID = 4110

    private val _isRunningFlow = MutableStateFlow(false)
    val isRunningFlow: StateFlow<Boolean> = _isRunningFlow.asStateFlow()

    fun start(context: Context) {
      val intent = Intent(context, KeepAliveService::class.java).apply { action = ACTION_START }
      try {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
          context.startForegroundService(intent)
        } else {
          context.startService(intent)
        }
      } catch (_: Exception) {
        // Fallback safely if OS throttles background start
      }
    }

    fun refresh(context: Context) {
      val intent = Intent(context, KeepAliveService::class.java).apply { action = ACTION_REFRESH }
      try {
        if (_isRunningFlow.value) {
          context.startService(intent)
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
          context.startForegroundService(intent)
        } else {
          context.startService(intent)
        }
      } catch (_: Exception) {}
    }

    fun stop(context: Context) {
      try {
        context.stopService(Intent(context, KeepAliveService::class.java))
      } catch (_: Exception) {}
      _isRunningFlow.value = false
    }
  }

  private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
  private var observerJob: Job? = null
  private lateinit var prefsStore: LocalPrefsStore
  private lateinit var overlayController: GlobalNetworkAuraController

  override fun onCreate() {
    super.onCreate()
    prefsStore = LocalPrefsStore(applicationContext)
    overlayController =
      GlobalNetworkAuraController(applicationContext) { x, y ->
        serviceScope.launch { prefsStore.saveOverlayPosition(x, y) }
      }
  }

  override fun onBind(intent: Intent?): IBinder? = null

  override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
    if (intent?.action == ACTION_STOP) {
      shutdownCleanly()
      return START_NOT_STICKY
    }

    ensureNotificationChannel()
    val initialNotif = buildNotification(NetworkStatusSnapshot(), hideWifi = false)
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
      startForeground(
        NOTIFICATION_ID,
        initialNotif,
        ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE,
      )
    } else {
      startForeground(NOTIFICATION_ID, initialNotif)
    }
    _isRunningFlow.value = true

    if (observerJob == null) {
      startObservers()
    } else if (intent?.action == ACTION_REFRESH) {
      serviceScope.launch { syncOnce() }
    }
    return START_STICKY
  }

  override fun onTaskRemoved(rootIntent: Intent?) {
    // Keep foreground monitor & overlay alive if user swipes the app away from Recents
    super.onTaskRemoved(rootIntent)
  }

  override fun onDestroy() {
    observerJob?.cancel()
    observerJob = null
    overlayController.detach()
    serviceScope.cancel()
    _isRunningFlow.value = false
    super.onDestroy()
  }

  private fun startObservers() {
    observerJob =
      serviceScope.launch {
        launch {
          prefsStore.overlayPositionFlow.collect { (x, y) ->
            overlayController.setSavedPosition(x, y)
          }
        }
        combine(
          NetworkMonitor.observeNetworkStatus(applicationContext),
          prefsStore.alwaysRunInBackgroundFlow,
          prefsStore.hideWifiAs4GPlusFlow,
          prefsStore.globalOverlay4GPlusFlow,
        ) { netSnap, alwaysRun, hideWifi, globalOverlay ->
          MonitorState(netSnap, alwaysRun, hideWifi, globalOverlay)
        }.collect { st ->
          applyMonitorState(st)
        }
      }
  }

  private suspend fun syncOnce() {
    val st =
      MonitorState(
        netSnap = NetworkMonitor.observeNetworkStatus(applicationContext).first(),
        alwaysRun = prefsStore.alwaysRunInBackgroundFlow.first(),
        hideWifi = prefsStore.hideWifiAs4GPlusFlow.first(),
        globalOverlay = prefsStore.globalOverlay4GPlusFlow.first(),
      )
    applyMonitorState(st)
  }

  private fun applyMonitorState(st: MonitorState) {
    if (!st.alwaysRun) {
      shutdownCleanly()
      return
    }
    val nm = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
    nm?.notify(NOTIFICATION_ID, buildNotification(st.netSnap, st.hideWifi))
    overlayController.update(
      shouldShow = st.hideWifi && st.globalOverlay,
      snapshot = st.netSnap,
    )
    NetworkAuraTileService.requestSystemSync(applicationContext)
  }

  private fun shutdownCleanly() {
    _isRunningFlow.value = false
    overlayController.detach()
    try {
      stopForeground(STOP_FOREGROUND_REMOVE)
    } catch (_: Exception) {}
    stopSelf()
  }

  private fun ensureNotificationChannel() {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      val nm = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
      if (nm.getNotificationChannel(CHANNEL_ID) == null) {
        val channel =
          NotificationChannel(
            CHANNEL_ID,
            getString(R.string.app_name),
            NotificationManager.IMPORTANCE_LOW,
          )
        nm.createNotificationChannel(channel)
      }
    }
  }

  private fun buildNotification(
    snapshot: NetworkStatusSnapshot,
    hideWifi: Boolean,
  ): Notification {
    val openIntent =
      PendingIntent.getActivity(
        this,
        0,
        Intent(this, MainActivity::class.java),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
      )

    val isWifi = snapshot.isOnline && snapshot.transport == NetworkTransportKind.WIFI
    val isCellular = snapshot.isOnline && snapshot.transport == NetworkTransportKind.CELLULAR

    val (iconRes, titleText, bodyText) =
      when {
        hideWifi && isWifi ->
          Triple(
            R.drawable.ic_stat_4g_plus,
            "4G+ • وضعیت شبکه فعال",
            "وای‌فای فعال (نمایش 4G+ با هاله نورانی در کل گوشی)",
          )
        isCellular ->
          Triple(
            R.drawable.ic_stat_cellular_4g,
            "4G+ • داده موبایل",
            "اتصال مستقیم اینترنت همراه فعال است",
          )
        isWifi ->
          Triple(
            R.drawable.ic_stat_wifi_live,
            getString(R.string.app_name),
            "متصل به وای‌فای • اجرای مداوم در پس‌زمینه",
          )
        else ->
          Triple(
            R.mipmap.ic_launcher,
            getString(R.string.app_name),
            "اجرای مداوم در پس‌زمینه (حالت آفلاین)",
          )
      }

    val builder =
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        Notification.Builder(this, CHANNEL_ID)
      } else {
        @Suppress("DEPRECATION")
        Notification.Builder(this)
      }
    return builder
      .setContentTitle(titleText)
      .setContentText(bodyText)
      .setSmallIcon(iconRes)
      .setContentIntent(openIntent)
      .setOngoing(true)
      .setOnlyAlertOnce(true)
      .build()
  }

  private data class MonitorState(
    val netSnap: NetworkStatusSnapshot,
    val alwaysRun: Boolean,
    val hideWifi: Boolean,
    val globalOverlay: Boolean,
  )
}
