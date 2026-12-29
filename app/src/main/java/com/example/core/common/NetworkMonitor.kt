package com.example.core.common

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged

fun Context.isCurrentlyOnline(): Boolean {
    val cm = getSystemService(ConnectivityManager::class.java) ?: return false
    val network = cm.activeNetwork ?: return false
    val caps = cm.getNetworkCapabilities(network) ?: return false
    return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
        caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
}

fun observeNetworkOnline(context: Context): Flow<Boolean> = callbackFlow {
    val appContext = context.applicationContext
    val cm = appContext.getSystemService(ConnectivityManager::class.java)
    if (cm == null) {
        trySend(false)
        close()
        return@callbackFlow
    }

    fun emitCurrent() {
        trySend(appContext.isCurrentlyOnline())
    }

    val callback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) = emitCurrent()
        override fun onLost(network: Network) = emitCurrent()
        override fun onCapabilitiesChanged(network: Network, networkCapabilities: NetworkCapabilities) {
            emitCurrent()
        }
    }

    emitCurrent()
    val request = NetworkRequest.Builder()
        .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        .build()

    runCatching { cm.registerNetworkCallback(request, callback) }
    awaitClose {
        runCatching { cm.unregisterNetworkCallback(callback) }
    }
}.distinctUntilChanged()
