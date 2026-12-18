package com.example.data

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

enum class NetworkTransportKind {
  WIFI,
  CELLULAR,
  OTHER,
  NONE,
}

data class NetworkStatusSnapshot(
  val isOnline: Boolean = true,
  val transport: NetworkTransportKind = NetworkTransportKind.NONE,
)

object NetworkMonitor {

  fun observeNetworkStatus(context: Context): Flow<NetworkStatusSnapshot> =
    callbackFlow {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager

        fun checkCurrent(): NetworkStatusSnapshot {
          val active = cm.activeNetwork ?: return NetworkStatusSnapshot(false, NetworkTransportKind.NONE)
          val caps = cm.getNetworkCapabilities(active)
            ?: return NetworkStatusSnapshot(false, NetworkTransportKind.NONE)
          val online = caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
          val transport =
            when {
              !online -> NetworkTransportKind.NONE
              caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> NetworkTransportKind.WIFI
              caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> NetworkTransportKind.CELLULAR
              else -> NetworkTransportKind.OTHER
            }
          return NetworkStatusSnapshot(isOnline = online, transport = transport)
        }

        trySend(checkCurrent())

        val callback =
          object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
              trySend(checkCurrent())
            }

            override fun onLost(network: Network) {
              trySend(checkCurrent())
            }

            override fun onCapabilitiesChanged(
              network: Network,
              networkCapabilities: NetworkCapabilities,
            ) {
              trySend(checkCurrent())
            }
          }

        val req =
          NetworkRequest.Builder()
            .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
            .build()
        cm.registerNetworkCallback(req, callback)

        awaitClose {
          try {
            cm.unregisterNetworkCallback(callback)
          } catch (_: Exception) {}
        }
      }
      .distinctUntilChanged()

  fun observeIsOnline(context: Context): Flow<Boolean> =
    observeNetworkStatus(context).map { it.isOnline }.distinctUntilChanged()
}
