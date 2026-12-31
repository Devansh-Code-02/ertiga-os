package com.ertigaos.headunit.services

import android.Manifest
import android.bluetooth.BluetoothA2dp
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothHeadset
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.os.Build

data class BtDeviceInfo(
    val name: String,
    val address: String,
    val connected: Boolean,
    val profileHint: String
)

data class BluetoothSnapshot(
    val supported: Boolean = false,
    val enabled: Boolean = false,
    val permissionMissing: Boolean = false,
    val connectedDevices: List<BtDeviceInfo> = emptyList(),
    val pairedDevices: List<BtDeviceInfo> = emptyList(),
    val a2dpConnected: Boolean = false,
    val hfpConnected: Boolean = false
) {
    val statusText: String
        get() = when {
            !supported -> "Unavailable"
            permissionMissing -> "Permission needed"
            !enabled -> "Off"
            connectedDevices.isNotEmpty() -> connectedDevices.first().name
            else -> "Not connected"
        }

    val isConnected: Boolean get() = connectedDevices.isNotEmpty()
}

/**
 * Universal Android 7–14 Bluetooth monitor.
 * Respects Android 12+ (API 31+) BLUETOOTH_CONNECT runtime permission and never fakes state.
 */
class BluetoothMonitor(
    private val context: Context,
    private val onUpdate: (BluetoothSnapshot) -> Unit
) {
    private val adapter: BluetoothAdapter? = try {
        val mgr = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
        mgr?.adapter
    } catch (_: Throwable) {
        null
    }

    private var a2dpProxy: BluetoothA2dp? = null
    private var headsetProxy: BluetoothHeadset? = null
    private var registered = false
    private var lastSnapshot = BluetoothSnapshot()

    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(ctx: Context?, intent: Intent?) = refresh()
    }

    private val profileListener = object : BluetoothProfile.ServiceListener {
        override fun onServiceConnected(profile: Int, proxy: BluetoothProfile) {
            if (profile == BluetoothProfile.A2DP) a2dpProxy = proxy as? BluetoothA2dp
            if (profile == BluetoothProfile.HEADSET) headsetProxy = proxy as? BluetoothHeadset
            refresh()
        }
        override fun onServiceDisconnected(profile: Int) {
            if (profile == BluetoothProfile.A2DP) a2dpProxy = null
            if (profile == BluetoothProfile.HEADSET) headsetProxy = null
            refresh()
        }
    }

    fun hasConnectPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= 31) {
            context.checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT) == PackageManager.PERMISSION_GRANTED
        } else true
    }

    fun snapshot(): BluetoothSnapshot = lastSnapshot

    fun start() {
        if (!registered) {
            val filter = IntentFilter().apply {
                addAction(BluetoothAdapter.ACTION_STATE_CHANGED)
                addAction(BluetoothAdapter.ACTION_CONNECTION_STATE_CHANGED)
                addAction(BluetoothDevice.ACTION_ACL_CONNECTED)
                addAction(BluetoothDevice.ACTION_ACL_DISCONNECTED)
                addAction(BluetoothDevice.ACTION_BOND_STATE_CHANGED)
            }
            try {
                context.registerReceiver(receiver, filter)
                registered = true
            } catch (_: Throwable) {}
        }
        if (hasConnectPermission()) {
            try {
                adapter?.getProfileProxy(context, profileListener, BluetoothProfile.A2DP)
                adapter?.getProfileProxy(context, profileListener, BluetoothProfile.HEADSET)
            } catch (_: Throwable) {}
        }
        refresh()
    }

    fun stop() {
        if (registered) {
            try { context.unregisterReceiver(receiver) } catch (_: Throwable) {}
            registered = false
        }
        try {
            a2dpProxy?.let { adapter?.closeProfileProxy(BluetoothProfile.A2DP, it) }
            headsetProxy?.let { adapter?.closeProfileProxy(BluetoothProfile.HEADSET, it) }
        } catch (_: Throwable) {}
        a2dpProxy = null
        headsetProxy = null
    }

    fun refresh() {
        val bt = adapter
        if (bt == null) {
            lastSnapshot = BluetoothSnapshot(supported = false)
            onUpdate(lastSnapshot)
            return
        }
        if (!hasConnectPermission()) {
            lastSnapshot = BluetoothSnapshot(supported = true, permissionMissing = true)
            onUpdate(lastSnapshot)
            return
        }
        val enabled = try { bt.isEnabled } catch (_: SecurityException) { false }
        if (!enabled) {
            lastSnapshot = BluetoothSnapshot(supported = true, enabled = false)
            onUpdate(lastSnapshot)
            return
        }

        val a2dpList = try { a2dpProxy?.connectedDevices ?: emptyList() } catch (_: Throwable) { emptyList() }
        val hfpList = try { headsetProxy?.connectedDevices ?: emptyList() } catch (_: Throwable) { emptyList() }
        val connectedAddrs = mutableMapOf<String, String>()
        a2dpList.forEach { d -> connectedAddrs[d.address] = "Audio (A2DP)" }
        hfpList.forEach { d ->
            val prev = connectedAddrs[d.address]
            connectedAddrs[d.address] = if (prev != null) "Audio + Calls" else "Calls (HFP)"
        }

        val bonded = try { bt.bondedDevices ?: emptySet() } catch (_: SecurityException) { emptySet() }
        val paired = mutableListOf<BtDeviceInfo>()
        val connected = mutableListOf<BtDeviceInfo>()

        bonded.forEach { dev ->
            val name = try { dev.name?.takeIf { it.isNotBlank() } ?: dev.address } catch (_: Throwable) { dev.address }
            val profileHint = connectedAddrs[dev.address]
            val aclConnected = if (profileHint == null) {
                try {
                    val m = dev.javaClass.getMethod("isConnected")
                    (m.invoke(dev) as? Boolean) == true
                } catch (_: Throwable) { false }
            } else true
            val info = BtDeviceInfo(name, dev.address, aclConnected, profileHint ?: if (aclConnected) "Connected" else "Paired")
            paired.add(info)
            if (aclConnected) connected.add(info)
        }

        (a2dpList + hfpList).distinctBy { it.address }.forEach { dev ->
            if (connected.none { it.address == dev.address }) {
                val name = try { dev.name?.takeIf { it.isNotBlank() } ?: dev.address } catch (_: Throwable) { dev.address }
                connected.add(BtDeviceInfo(name, dev.address, true, connectedAddrs[dev.address] ?: "Connected"))
            }
        }

        lastSnapshot = BluetoothSnapshot(
            supported = true,
            enabled = true,
            connectedDevices = connected,
            pairedDevices = paired.sortedWith(compareByDescending<BtDeviceInfo> { it.connected }.thenBy { it.name }),
            a2dpConnected = a2dpList.isNotEmpty(),
            hfpConnected = hfpList.isNotEmpty()
        )
        onUpdate(lastSnapshot)
    }
}
