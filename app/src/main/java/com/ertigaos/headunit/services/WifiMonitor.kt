package com.ertigaos.headunit.services

import android.Manifest
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.net.wifi.WifiManager

data class WifiSnapshot(
    val wifiEnabled: Boolean = false,
    val wifiConnected: Boolean = false,
    val hasInternet: Boolean = false,
    val ssid: String = "",
    val signalBars: Int = 0, // 0..4
    val linkSpeedMbps: Int = 0,
    val needsLocationForSsid: Boolean = false
) {
    val statusText: String
        get() = when {
            !wifiEnabled && hasInternet -> "Cellular / Hotspot"
            !wifiEnabled -> "Off"
            wifiConnected && ssid.isNotBlank() -> ssid
            wifiConnected && needsLocationForSsid -> "Connected"
            wifiConnected -> "Connected"
            hasInternet -> "Online"
            else -> "Not connected"
        }
}

/**
 * Real Android 10 Wi-Fi & internet connectivity monitor using NetworkCallback.
 * Respects Android 10 requirement that reading Wi-Fi SSID requires location permission.
 */
class WifiMonitor(
    private val context: Context,
    private val onUpdate: (WifiSnapshot) -> Unit
) {
    private val wifiMgr = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
    private val connMgr = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
    private var registered = false
    private var lastSnapshot = WifiSnapshot()

    private val netCallback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) = refresh()
        override fun onLost(network: Network) = refresh()
        override fun onCapabilitiesChanged(network: Network, nc: NetworkCapabilities) = refresh()
    }

    private val wifiReceiver = object : BroadcastReceiver() {
        override fun onReceive(ctx: Context?, intent: Intent?) = refresh()
    }

    fun snapshot(): WifiSnapshot = lastSnapshot

    fun start() {
        if (!registered) {
            try {
                val filter = IntentFilter().apply {
                    addAction(WifiManager.WIFI_STATE_CHANGED_ACTION)
                    addAction(WifiManager.NETWORK_STATE_CHANGED_ACTION)
                    addAction(WifiManager.RSSI_CHANGED_ACTION)
                }
                context.registerReceiver(wifiReceiver, filter)
                connMgr?.registerNetworkCallback(NetworkRequest.Builder().build(), netCallback)
                registered = true
            } catch (_: Throwable) {
            }
        }
        refresh()
    }

    fun stop() {
        if (!registered) return
        try { context.unregisterReceiver(wifiReceiver) } catch (_: Throwable) {}
        try { connMgr?.unregisterNetworkCallback(netCallback) } catch (_: Throwable) {}
        registered = false
    }

    @Suppress("DEPRECATION")
    fun refresh() {
        val enabled = try { wifiMgr?.isWifiEnabled == true } catch (_: Throwable) { false }
        var internet = false
        var wifiTransport = false

        try {
            val active = connMgr?.activeNetwork
            val caps = active?.let { connMgr?.getNetworkCapabilities(it) }
            if (caps != null) {
                internet = caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
                    caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
                wifiTransport = caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)
            }
        } catch (_: Throwable) {
        }

        val hasLoc = context.checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        var ssid = ""
        var bars = 0
        var speedMbps = 0
        var needsLoc = false

        if (enabled && wifiTransport) {
            try {
                val info = wifiMgr?.connectionInfo
                if (info != null) {
                    val raw = info.ssid ?: ""
                    if (raw == "<unknown ssid>" || raw.isBlank()) {
                        needsLoc = !hasLoc
                    } else {
                        ssid = raw.trim('"')
                    }
                    bars = WifiManager.calculateSignalLevel(info.rssi, 5).coerceIn(0, 4)
                    speedMbps = info.linkSpeed.coerceAtLeast(0)
                }
            } catch (_: Throwable) {
            }
        }

        lastSnapshot = WifiSnapshot(
            wifiEnabled = enabled,
            wifiConnected = wifiTransport,
            hasInternet = internet,
            ssid = ssid,
            signalBars = bars,
            linkSpeedMbps = speedMbps,
            needsLocationForSsid = needsLoc
        )
        onUpdate(lastSnapshot)
    }
}
