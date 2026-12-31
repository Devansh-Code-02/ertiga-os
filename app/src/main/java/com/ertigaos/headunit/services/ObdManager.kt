package com.ertigaos.headunit.services

import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothSocket
import android.content.Context
import android.os.Handler
import android.os.Looper
import java.io.InputStream
import java.io.OutputStream
import java.util.UUID
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean

data class ObdSnapshot(
    val connected: Boolean = false,
    val connecting: Boolean = false,
    val deviceName: String = "",
    val statusText: String = "Not connected",
    val rpm: Int? = null,
    val speedKmh: Int? = null,
    val coolantC: Int? = null,
    val throttlePct: Int? = null,
    val engineLoadPct: Int? = null,
    val batteryVoltage: String? = null,
    val intakeAirC: Int? = null,
    val fuelLevelPct: Int? = null,
    val lastUpdatedMs: Long = 0L
)

/**
 * Real Bluetooth ELM327 OBD-II RFCOMM SPP client.
 * Connects ONLY when the user picks a paired ELM327 adapter. Never fabricates ECU readings.
 */
class ObdManager(
    private val context: Context,
    private val onUpdate: (ObdSnapshot) -> Unit
) {
    private val sppUuid: UUID = UUID.fromString("00001101-0000-1000-8000-00805F9B34FB")
    private val executor = Executors.newSingleThreadExecutor()
    private val mainHandler = Handler(Looper.getMainLooper())
    private val running = AtomicBoolean(false)
    private var socket: BluetoothSocket? = null
    private var lastSnapshot = ObdSnapshot()

    fun snapshot(): ObdSnapshot = lastSnapshot

    fun connect(address: String, name: String) {
        disconnect()
        running.set(true)
        emit(ObdSnapshot(connecting = true, deviceName = name, statusText = "Connecting to $name..."))

        executor.execute {
            var sock: BluetoothSocket? = null
            try {
                val mgr = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
                val adapter: BluetoothAdapter? = mgr?.adapter
                if (adapter == null || !adapter.isEnabled) {
                    emit(ObdSnapshot(statusText = "Turn on Bluetooth first"))
                    return@execute
                }
                val device = adapter.getRemoteDevice(address)
                runCatching { adapter.cancelDiscovery() }
                sock = device.createRfcommSocketToServiceRecord(sppUuid)
                sock.connect()
                socket = sock

                val ins = sock.inputStream
                val out = sock.outputStream

                // Standard ELM327 initialization
                sendCmd(ins, out, "ATZ", 600L)
                sendCmd(ins, out, "ATE0", 200L)
                sendCmd(ins, out, "ATL0", 200L)
                sendCmd(ins, out, "ATS0", 200L)
                sendCmd(ins, out, "ATH0", 200L)
                sendCmd(ins, out, "ATSP0", 300L)

                emit(ObdSnapshot(connected = true, deviceName = name, statusText = "Live ECU ($name)"))

                while (running.get() && sock.isConnected) {
                    val rpm = parseRpm(sendCmd(ins, out, "010C", 180L))
                    val spd = parseByteA(sendCmd(ins, out, "010D", 160L))
                    val coolant = parseTempC(sendCmd(ins, out, "0105", 160L))
                    val throttle = parsePercent(sendCmd(ins, out, "0111", 160L))
                    val load = parsePercent(sendCmd(ins, out, "0104", 160L))
                    val intake = parseTempC(sendCmd(ins, out, "010F", 160L))
                    val fuel = parsePercent(sendCmd(ins, out, "012F", 160L))
                    val voltRaw = sendCmd(ins, out, "ATRV", 160L).trim()
                    val volt = if (voltRaw.contains("V", true)) voltRaw.replace(">", "").trim() else null

                    emit(
                        ObdSnapshot(
                            connected = true,
                            deviceName = name,
                            statusText = "Live ECU ($name)",
                            rpm = rpm,
                            speedKmh = spd,
                            coolantC = coolant,
                            throttlePct = throttle,
                            engineLoadPct = load,
                            batteryVoltage = volt,
                            intakeAirC = intake,
                            fuelLevelPct = fuel,
                            lastUpdatedMs = System.currentTimeMillis()
                        )
                    )
                    Thread.sleep(750L)
                }
            } catch (sec: SecurityException) {
                emit(ObdSnapshot(statusText = "Bluetooth permission required"))
            } catch (e: Throwable) {
                val msg = e.message?.take(48) ?: "Connection failed"
                emit(ObdSnapshot(statusText = "OBD disconnected ($msg)"))
            } finally {
                runCatching { sock?.close() }
                if (socket === sock) socket = null
                running.set(false)
            }
        }
    }

    fun disconnect() {
        running.set(false)
        runCatching { socket?.close() }
        socket = null
        emit(ObdSnapshot(statusText = "Not connected"))
    }

    fun shutdown() {
        disconnect()
        executor.shutdownNow()
    }

    private fun sendCmd(ins: InputStream, out: OutputStream, cmd: String, waitMs: Long): String {
        out.write("$cmd\r".toByteArray(Charsets.US_ASCII))
        out.flush()
        val deadline = System.currentTimeMillis() + waitMs + 900L
        val sb = StringBuilder()
        val buf = ByteArray(128)
        Thread.sleep(waitMs.coerceAtLeast(80L))
        while (System.currentTimeMillis() < deadline) {
            if (ins.available() > 0) {
                val n = ins.read(buf)
                if (n <= 0) break
                val chunk = String(buf, 0, n, Charsets.US_ASCII)
                sb.append(chunk)
                if (chunk.contains('>')) break
            } else {
                Thread.sleep(25L)
            }
        }
        return sb.toString().replace("\r", " ").replace("\n", " ").trim()
    }

    private fun cleanHex(raw: String, prefix: String): String? {
        val stripped = raw.replace(" ", "").replace(">", "").uppercase()
        val idx = stripped.indexOf(prefix)
        if (idx < 0) return null
        return stripped.substring(idx + prefix.length)
    }

    private fun parseRpm(raw: String): Int? {
        return try {
            val h = cleanHex(raw, "410C") ?: return null
            if (h.length < 4) return null
            val a = h.substring(0, 2).toInt(16)
            val b = h.substring(2, 4).toInt(16)
            ((a * 256) + b) / 4
        } catch (_: Throwable) { null }
    }

    private fun parseByteA(raw: String): Int? {
        return try {
            val h = cleanHex(raw, "410D") ?: return null
            if (h.length < 2) return null
            h.substring(0, 2).toInt(16)
        } catch (_: Throwable) { null }
    }

    private fun parseTempC(raw: String): Int? {
        return try {
            val pfx = if (raw.replace(" ", "").uppercase().contains("4105")) "4105" else "410F"
            val h = cleanHex(raw, pfx) ?: return null
            if (h.length < 2) return null
            h.substring(0, 2).toInt(16) - 40
        } catch (_: Throwable) { null }
    }

    private fun parsePercent(raw: String): Int? {
        return try {
            val s = raw.replace(" ", "").uppercase()
            val pfx = listOf("4111", "4104", "412F").firstOrNull { s.contains(it) } ?: return null
            val h = cleanHex(raw, pfx) ?: return null
            if (h.length < 2) return null
            (h.substring(0, 2).toInt(16) * 100) / 255
        } catch (_: Throwable) { null }
    }

    private fun emit(snap: ObdSnapshot) {
        lastSnapshot = snap
        mainHandler.post { onUpdate(snap) }
    }
}
