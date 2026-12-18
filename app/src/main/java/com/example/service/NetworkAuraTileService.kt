package com.example.service

import android.content.ComponentName
import android.content.Context
import android.graphics.drawable.Icon
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import androidx.annotation.RequiresApi
import com.example.R
import com.example.data.LocalPrefsStore
import com.example.data.NetworkMonitor
import com.example.data.NetworkTransportKind
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Android System Quick Settings Tile allowing users to view the masked 4G+ state
 * and toggle Wi-Fi hiding across every screen on the phone, even when the app is closed.
 */
@RequiresApi(Build.VERSION_CODES.N)
class NetworkAuraTileService : TileService() {

  private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

  override fun onStartListening() {
    super.onStartListening()
    refreshTileState()
  }

  override fun onClick() {
    super.onClick()
    scope.launch {
      val prefs = LocalPrefsStore(applicationContext)
      val next = !prefs.hideWifiAs4GPlusFlow.first()
      prefs.setHideWifiAs4GPlus(next)
      if (prefs.alwaysRunInBackgroundFlow.first()) {
        KeepAliveService.refresh(applicationContext)
      }
      refreshTileState()
    }
  }

  override fun onDestroy() {
    scope.cancel()
    super.onDestroy()
  }

  private fun refreshTileState() {
    scope.launch {
      val tile = qsTile ?: return@launch
      val prefs = LocalPrefsStore(applicationContext)
      val hideWifi = prefs.hideWifiAs4GPlusFlow.first()
      val netSnap = NetworkMonitor.observeNetworkStatus(applicationContext).first()
      val isWifi = netSnap.isOnline && netSnap.transport == NetworkTransportKind.WIFI
      val isCellular = netSnap.isOnline && netSnap.transport == NetworkTransportKind.CELLULAR

      when {
        hideWifi && isWifi -> {
          tile.state = Tile.STATE_ACTIVE
          tile.label = "4G+"
          tile.icon = Icon.createWithResource(applicationContext, R.drawable.ic_stat_4g_plus)
          if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            tile.subtitle = "هاله وای‌فای فعال"
          }
        }
        isCellular -> {
          tile.state = Tile.STATE_ACTIVE
          tile.label = "4G+"
          tile.icon = Icon.createWithResource(applicationContext, R.drawable.ic_stat_cellular_4g)
          if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            tile.subtitle = "داده موبایل"
          }
        }
        else -> {
          tile.state = if (hideWifi) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
          tile.label = if (hideWifi) "4G+ آماده" else "Wi-Fi"
          tile.icon =
            Icon.createWithResource(
              applicationContext,
              if (hideWifi) R.drawable.ic_stat_4g_plus else R.drawable.ic_stat_wifi_live,
            )
          if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            tile.subtitle = if (netSnap.isOnline) "وای‌فای" else "آفلاین"
          }
        }
      }
      tile.updateTile()
    }
  }

  companion object {
    fun requestSystemSync(context: Context) {
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
        try {
          requestListeningState(
            context.applicationContext,
            ComponentName(context.applicationContext, NetworkAuraTileService::class.java),
          )
        } catch (_: Exception) {}
      }
    }
  }
}
