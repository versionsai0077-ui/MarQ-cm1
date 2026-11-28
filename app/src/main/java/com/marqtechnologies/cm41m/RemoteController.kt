package com.marqtechnologies.cm41m

import android.annotation.SuppressLint
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothSocket
import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.IOException
import java.io.OutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import java.util.concurrent.RejectedExecutionException

/**
 * Sends press / release commands to the CM41M control box.
 *
 * Improvements over the original app:
 *  - all commands run on ONE ordered queue, so "release" can never overtake "press"
 *  - only one button can be held at a time (release always stops everything)
 *  - release is sent automatically if the app is paused / closed mid-press
 *  - Wi-Fi traffic is bound to the controller's Wi-Fi even when it has no internet
 *  - Bluetooth auto-reconnects once if the link dropped
 *  - connection status and readable errors are exposed to the UI
 */
class RemoteController(private val appContext: Context) {

    enum class Mode { WIFI, BLUETOOTH }
    enum class Link { IDLE, CONNECTING, CONNECTED, FAILED }
    data class Status(val link: Link, val message: String)

    private val _status = MutableStateFlow(Status(Link.IDLE, "Not connected"))
    val status: StateFlow<Status> = _status.asStateFlow()

    private val _active = MutableStateFlow<Int?>(null)
    val active: StateFlow<Int?> = _active.asStateFlow()

    private val lock = Any()
    @Volatile private var io: ExecutorService = Executors.newSingleThreadExecutor()
    @Volatile private var mode: Mode? = null

    private var netCallback: ConnectivityManager.NetworkCallback? = null
    private var socket: BluetoothSocket? = null
    private var out: OutputStream? = null

    // ---------------------------------------------------------------- public API

    fun start(newMode: Mode) {
        stop()
        synchronized(lock) {
            if (io.isShutdown) io = Executors.newSingleThreadExecutor()
            mode = newMode
        }
        when (newMode) {
            Mode.WIFI -> { bindToWifi(); submit { probeWifi() } }
            Mode.BLUETOOTH -> submit { connectBluetooth() }
        }
    }

    fun retry() {
        when (mode) {
            Mode.WIFI -> submit { probeWifi() }
            Mode.BLUETOOTH -> submit { connectBluetooth() }
            null -> Unit
        }
    }

    /** Finger down. Returns false (and sends nothing) if another button is already held. */
    fun press(id: Int): Boolean {
        val m = mode ?: return false
        synchronized(lock) {
            if (_active.value != null) return false
            _active.value = id
        }
        submit { sendPress(m, id) }
        return true
    }

    /** Finger up. Only the button that is currently held can release. */
    fun release(id: Int) {
        val m = mode ?: return
        synchronized(lock) {
            if (_active.value != id) return
            _active.value = null
        }
        submit { sendRelease(m) }
    }

    fun releaseAll() {
        val id = _active.value ?: return
        release(id)
    }

    fun stop() {
        releaseAll()
        val old = io
        submit { closeBluetooth() }
        mode = null
        old.shutdown()
        unbindWifi()
        _status.value = Status(Link.IDLE, "Not connected")
    }

    // ---------------------------------------------------------------- sending

    private fun sendPress(m: Mode, id: Int) {
        when (m) {
            Mode.WIFI -> reportWifi(httpGet(Protocol.wifiPressUrl(id)))
            Mode.BLUETOOTH -> btWrite(Protocol.btPressPayload(id))
        }
    }

    private fun sendRelease(m: Mode) {
        when (m) {
            Mode.WIFI -> reportWifi(httpGet(Protocol.WIFI_RELEASE_URL))
            Mode.BLUETOOTH -> btWrite(Protocol.BT_RELEASE_PAYLOAD)
        }
    }

    private fun submit(task: () -> Unit) {
        try {
            io.execute { task() }
        } catch (_: RejectedExecutionException) {
            // controller was stopped; nothing to do
        }
    }

    private fun setStatus(link: Link, message: String) {
        if (mode != null) _status.value = Status(link, message)
    }

    private fun fail(message: String): Boolean {
        setStatus(Link.FAILED, message)
        return false
    }

    // ---------------------------------------------------------------- Wi-Fi

    private fun bindToWifi() {
        val cm = appContext.getSystemService(ConnectivityManager::class.java) ?: return
        val request = NetworkRequest.Builder()
            .addTransportType(NetworkCapabilities.TRANSPORT_WIFI)
            .removeCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
            .build()
        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                cm.bindProcessToNetwork(network)
            }

            override fun onLost(network: Network) {
                cm.bindProcessToNetwork(null)
            }
        }
        netCallback = callback
        try {
            cm.requestNetwork(request, callback)
        } catch (_: Exception) {
            // binding is a best-effort improvement; plain HTTP still works without it
        }
    }

    private fun unbindWifi() {
        val cm = appContext.getSystemService(ConnectivityManager::class.java)
        netCallback?.let {
            try { cm?.unregisterNetworkCallback(it) } catch (_: Exception) {}
        }
        netCallback = null
        try { cm?.bindProcessToNetwork(null) } catch (_: Exception) {}
    }

    /** "/release" is a harmless stop command, so it doubles as a connection check. */
    private fun probeWifi() {
        setStatus(Link.CONNECTING, "Looking for controller…")
        var ok = false
        for (attempt in 1..3) {
            ok = httpGet(Protocol.WIFI_RELEASE_URL)
            if (ok) break
            try { Thread.sleep(700) } catch (_: InterruptedException) { return }
        }
        reportWifi(ok)
    }

    private fun reportWifi(ok: Boolean) {
        if (ok) setStatus(Link.CONNECTED, "Connected to controller")
        else fail("Can't reach controller. Join its Wi-Fi network, then tap Retry.")
    }

    /** Any HTTP response counts as success; only network errors count as failure. */
    private fun httpGet(url: String): Boolean {
        var conn: HttpURLConnection? = null
        return try {
            conn = URL(url).openConnection() as HttpURLConnection
            conn.connectTimeout = 1500
            conn.readTimeout = 1500
            conn.useCaches = false
            conn.requestMethod = "GET"
            conn.setRequestProperty("Connection", "close")
            val code = conn.responseCode
            code > 0
        } catch (_: IOException) {
            false
        } finally {
            conn?.disconnect()
        }
    }

    // ---------------------------------------------------------------- Bluetooth

    @SuppressLint("MissingPermission")
    private fun connectBluetooth(): Boolean {
        setStatus(Link.CONNECTING, "Connecting to ${Protocol.BT_DEVICE_NAME}…")
        closeBluetooth()
        return try {
            val adapter = appContext.getSystemService(BluetoothManager::class.java)?.adapter
                ?: return fail("This phone has no Bluetooth")
            if (!adapter.isEnabled) return fail("Turn Bluetooth on, then tap Retry")
            val device = adapter.bondedDevices.firstOrNull { it.name == Protocol.BT_DEVICE_NAME }
                ?: return fail("Pair with ${Protocol.BT_DEVICE_NAME} in your phone's Bluetooth settings first")
            val s = device.createRfcommSocketToServiceRecord(Protocol.SPP_UUID)
            s.connect()
            socket = s
            out = s.outputStream
            setStatus(Link.CONNECTED, "Connected to ${Protocol.BT_DEVICE_NAME}")
            true
        } catch (_: SecurityException) {
            fail("Bluetooth permission needed. Allow it, then tap Retry")
        } catch (_: IOException) {
            closeBluetooth()
            fail("Couldn't connect to ${Protocol.BT_DEVICE_NAME}. Is it powered on and in range?")
        }
    }

    /** Writes one command line; if the link dropped, reconnects once and retries. */
    private fun btWrite(payload: String): Boolean {
        for (attempt in 0..1) {
            try {
                if (out == null && !connectBluetooth()) return false
                val stream = out ?: return false
                stream.write((payload + "\n").toByteArray())
                stream.flush()
                return true
            } catch (_: IOException) {
                closeBluetooth()
                setStatus(Link.FAILED, "Bluetooth connection lost")
            }
        }
        return false
    }

    private fun closeBluetooth() {
        try { out?.close() } catch (_: IOException) {}
        try { socket?.close() } catch (_: IOException) {}
        out = null
        socket = null
    }
}
