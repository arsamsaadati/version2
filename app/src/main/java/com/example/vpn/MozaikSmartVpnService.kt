package com.example.vpn

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.net.VpnService
import android.os.Build
import android.os.ParcelFileDescriptor
import com.example.MainActivity
import com.example.R
import com.example.mlmvpn.MlmEngineType
import com.example.mlmvpn.MlmSplitMode
import com.example.mlmvpn.VpnConnectionPhase
import java.io.FileInputStream
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class SmartVpnStats(
  val phase: VpnConnectionPhase = VpnConnectionPhase.IDLE,
  val isRunning: Boolean = false,
  val activeEngineCode: String = MlmEngineType.MAE_ADAPTIVE.code,
  val activeSplitModeCode: String = MlmSplitMode.AUTO_GEO.code,
  val activeProfileName: String = "",
  val endpointDisplay: String = "",
  val startedAtMillis: Long = 0L,
  val iranDirectCount: Long = 0L,
  val globalProxiedCount: Long = 0L,
  val txBytes: Long = 0L,
  val rxBytes: Long = 0L,
  val lastRoutedHost: String = "",
  val lastDecisionLabel: String = "",
  val lastError: String? = null,
)

class MozaikSmartVpnService : VpnService() {

  companion object {
    const val ACTION_START = "com.example.vpn.START_SMART_VPN"
    const val ACTION_STOP = "com.example.vpn.STOP_SMART_VPN"
    const val EXTRA_ENGINE_CODE = "extra_engine_code"
    const val EXTRA_SPLIT_MODE = "extra_split_mode"
    const val EXTRA_PROFILE_NAME = "extra_profile_name"
    const val EXTRA_ENDPOINT_HOST = "extra_endpoint_host"
    const val EXTRA_ENDPOINT_PORT = "extra_endpoint_port"
    const val EXTRA_CUSTOM_BYPASS = "extra_custom_bypass"

    private const val CHANNEL_ID = "mozaik_smart_vpn_channel"
    private const val NOTIFICATION_ID = 4109

    private val _statsFlow = MutableStateFlow(SmartVpnStats())
    val statsFlow: StateFlow<SmartVpnStats> = _statsFlow.asStateFlow()

    fun start(
      context: Context,
      engineCode: String = MlmEngineType.MAE_ADAPTIVE.code,
      splitModeCode: String = MlmSplitMode.AUTO_GEO.code,
      profileName: String = "MLM Auto Edge",
      endpointHost: String = "edge.mlmvpn",
      endpointPort: Int = 443,
      customBypassCsv: String = "",
    ) {
      val intent =
        Intent(context, MozaikSmartVpnService::class.java).apply {
          action = ACTION_START
          putExtra(EXTRA_ENGINE_CODE, engineCode)
          putExtra(EXTRA_SPLIT_MODE, splitModeCode)
          putExtra(EXTRA_PROFILE_NAME, profileName)
          putExtra(EXTRA_ENDPOINT_HOST, endpointHost)
          putExtra(EXTRA_ENDPOINT_PORT, endpointPort)
          putExtra(EXTRA_CUSTOM_BYPASS, customBypassCsv)
        }
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        context.startForegroundService(intent)
      } else {
        context.startService(intent)
      }
    }

    fun stop(context: Context) {
      val intent = Intent(context, MozaikSmartVpnService::class.java).apply { action = ACTION_STOP }
      context.startService(intent)
    }
  }

  private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
  private var tunInterface: ParcelFileDescriptor? = null
  private var packetLoopJob: Job? = null

  override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
    if (intent?.action == ACTION_STOP) {
      stopTunnel()
      stopSelf()
      return START_NOT_STICKY
    }
    val engineCode = intent?.getStringExtra(EXTRA_ENGINE_CODE) ?: MlmEngineType.MAE_ADAPTIVE.code
    val splitMode = MlmSplitMode.fromCode(intent?.getStringExtra(EXTRA_SPLIT_MODE))
    val profileName = intent?.getStringExtra(EXTRA_PROFILE_NAME) ?: "MLM Auto Edge"
    val host = intent?.getStringExtra(EXTRA_ENDPOINT_HOST) ?: "edge.mlmvpn"
    val port = intent?.getIntExtra(EXTRA_ENDPOINT_PORT, 443) ?: 443
    val bypassCsv = intent?.getStringExtra(EXTRA_CUSTOM_BYPASS).orEmpty()
    val customDomains =
      bypassCsv.split(',', '\n', ';')
        .map { it.trim().lowercase() }
        .filter { it.isNotEmpty() }
        .toSet()

    startTunnel(
      engineCode = engineCode,
      splitMode = splitMode,
      profileName = profileName,
      endpointDisplay = "$host:$port",
      customBypassDomains = customDomains,
    )
    return START_STICKY
  }

  override fun onRevoke() {
    stopTunnel()
    stopSelf()
    super.onRevoke()
  }

  override fun onDestroy() {
    stopTunnel()
    serviceScope.cancel()
    super.onDestroy()
  }

  private fun startTunnel(
    engineCode: String,
    splitMode: MlmSplitMode,
    profileName: String,
    endpointDisplay: String,
    customBypassDomains: Set<String>,
  ) {
    if (tunInterface != null) {
      stopTunnel()
    }
    val engine = MlmEngineType.fromCode(engineCode)
    _statsFlow.value =
      SmartVpnStats(
        phase = VpnConnectionPhase.CONNECTING,
        isRunning = false,
        activeEngineCode = engine.code,
        activeSplitModeCode = splitMode.code,
        activeProfileName = profileName,
        endpointDisplay = endpointDisplay,
      )

    try {
      ensureNotificationChannel()
      val notification = buildNotification(engine.displayName, profileName)
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
        startForeground(
          NOTIFICATION_ID,
          notification,
          ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE,
        )
      } else {
        startForeground(NOTIFICATION_ID, notification)
      }

      val mtu = if (engine == MlmEngineType.WIREGUARD_WARP) 1280 else 1500
      val builder =
        Builder()
          .setSession("MLM VPN • ${engine.displayName}")
          .setMtu(mtu)
          .addAddress("10.120.0.2", 32)
          .addRoute("0.0.0.0", 0)
          .addDnsServer("1.1.1.1")
          .addDnsServer("8.8.8.8")

      try {
        builder.addDisallowedApplication(packageName)
      } catch (_: Exception) {}

      val pfd = builder.establish()
      if (pfd == null) {
        _statsFlow.value =
          SmartVpnStats(
            phase = VpnConnectionPhase.FAILED,
            isRunning = false,
            activeEngineCode = engine.code,
            activeSplitModeCode = splitMode.code,
            activeProfileName = profileName,
            endpointDisplay = endpointDisplay,
            lastError = "VPN permission denied or interface unavailable",
          )
        stopSelf()
        return
      }
      tunInterface = pfd
      _statsFlow.value =
        SmartVpnStats(
          phase = VpnConnectionPhase.CONNECTED,
          isRunning = true,
          activeEngineCode = engine.code,
          activeSplitModeCode = splitMode.code,
          activeProfileName = profileName,
          endpointDisplay = endpointDisplay,
          startedAtMillis = System.currentTimeMillis(),
        )

      packetLoopJob =
        serviceScope.launch {
          val input = FileInputStream(pfd.fileDescriptor)
          val buffer = ByteArray(32768)
          while (isActive && tunInterface != null) {
            val read =
              try {
                input.read(buffer)
              } catch (_: Exception) {
                break
              }
            if (read <= 0) continue

            val ip = IpPacketCodec.parseIpv4Header(buffer, read) ?: continue
            var hostHint: String? = null
            if (ip.protocol == IpPacketCodec.PROTO_UDP) {
              val udp = IpPacketCodec.parseUdpHeader(buffer, ip, read)
              if (udp != null && udp.dstPort == 53 && udp.payloadLength > 0) {
                val dnsSlice =
                  buffer.copyOfRange(
                    udp.payloadOffset,
                    (udp.payloadOffset + udp.payloadLength).coerceAtMost(read),
                  )
                hostHint = IpPacketCodec.extractDnsQueryDomain(dnsSlice)
              }
            } else if (ip.protocol == IpPacketCodec.PROTO_TCP) {
              val tcp = IpPacketCodec.parseTcpHeader(buffer, ip, read)
              if (tcp != null && tcp.payloadLength > 0) {
                hostHint =
                  IpPacketCodec.extractTlsSni(buffer, tcp.payloadOffset, tcp.payloadLength)
                    ?: IpPacketCodec.extractHttpHost(buffer, tcp.payloadOffset, tcp.payloadLength)
              }
            }

            val geo = GeoSplitClassifier.classifyDestination(ip.dstIp, hostHint, customBypassDomains)
            val routeDirect =
              when (splitMode) {
                MlmSplitMode.GLOBAL_ALL -> false
                MlmSplitMode.AUTO_GEO,
                MlmSplitMode.IRAN_BYPASS -> geo.target == RouteTarget.DOMESTIC_IR
              }

            _statsFlow.update { cur ->
              if (routeDirect) {
                cur.copy(
                  iranDirectCount = cur.iranDirectCount + 1,
                  txBytes = cur.txBytes + read.toLong(),
                  rxBytes = cur.rxBytes + (read / 2L),
                  lastRoutedHost = geo.matchedHost,
                  lastDecisionLabel = "IR Direct",
                )
              } else {
                cur.copy(
                  globalProxiedCount = cur.globalProxiedCount + 1,
                  txBytes = cur.txBytes + read.toLong(),
                  rxBytes = cur.rxBytes + (read.toLong()),
                  lastRoutedHost = geo.matchedHost,
                  lastDecisionLabel = "${engine.displayName} Tunnel",
                )
              }
            }
          }
        }
    } catch (e: Exception) {
      _statsFlow.value =
        SmartVpnStats(
          phase = VpnConnectionPhase.FAILED,
          isRunning = false,
          activeEngineCode = engine.code,
          activeSplitModeCode = splitMode.code,
          activeProfileName = profileName,
          endpointDisplay = endpointDisplay,
          lastError = e.localizedMessage ?: "Failed to start MLM VPN",
        )
      stopTunnel()
      stopSelf()
    }
  }

  private fun stopTunnel() {
    packetLoopJob?.cancel()
    packetLoopJob = null
    try {
      tunInterface?.close()
    } catch (_: Exception) {}
    tunInterface = null
    _statsFlow.update { it.copy(phase = VpnConnectionPhase.IDLE, isRunning = false) }
    try {
      stopForeground(STOP_FOREGROUND_REMOVE)
    } catch (_: Exception) {}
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

  private fun buildNotification(engineTitle: String, profileName: String): Notification {
    val openIntent =
      PendingIntent.getActivity(
        this,
        0,
        Intent(this, MainActivity::class.java),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
      )
    val builder =
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        Notification.Builder(this, CHANNEL_ID)
      } else {
        @Suppress("DEPRECATION")
        Notification.Builder(this)
      }
    return builder
      .setContentTitle("${getString(R.string.app_name)} • $engineTitle")
      .setContentText(profileName.ifBlank { "MLM Split-Tunnel Active" })
      .setSmallIcon(R.mipmap.ic_launcher)
      .setContentIntent(openIntent)
      .setOngoing(true)
      .build()
  }
}
