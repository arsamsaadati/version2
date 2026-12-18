package com.example.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.data.LocalPrefsStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Restores Always-Running KeepAliveService and Quick Settings Tile state
 * after device reboot or app update when allowed by Android OS policies.
 */
class BootKeepAliveReceiver : BroadcastReceiver() {
  override fun onReceive(context: Context, intent: Intent?) {
    val action = intent?.action ?: return
    if (action != Intent.ACTION_BOOT_COMPLETED && action != Intent.ACTION_MY_PACKAGE_REPLACED) {
      return
    }
    val pendingResult = goAsync()
    CoroutineScope(Dispatchers.IO).launch {
      try {
        val alwaysRun = LocalPrefsStore(context.applicationContext).alwaysRunInBackgroundFlow.first()
        if (alwaysRun) {
          KeepAliveService.start(context.applicationContext)
        }
        NetworkAuraTileService.requestSystemSync(context.applicationContext)
      } catch (_: Exception) {
      } finally {
        pendingResult.finish()
      }
    }
  }
}
