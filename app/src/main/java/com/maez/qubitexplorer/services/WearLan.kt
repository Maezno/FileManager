package com.maez.qubitexplorer.services

import android.content.Context
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import android.os.Build
import android.util.Log
import com.maez.qubitexplorer.wearlink.WearProtocol
import org.json.JSONObject
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.net.InetSocketAddress
import java.net.Socket
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executors

/**
 * Enlace con el reloj por Wi-Fi: el reloj se anuncia por mDNS ([WearProtocol.NSD_TYPE]) mientras
 * su app está abierta, y cada operación es una conexión TCP con el mismo protocolo de tramas
 * que la Data Layer, más el PIN que muestra el reloj. Los ids de estos relojes empiezan por "lan:".
 */
internal object WearLan {

    private const val PREFIX = "lan:"
    private const val TAG = "QubitWearLan"

    private lateinit var ctx: Context
    private val found = ConcurrentHashMap<String, InetSocketAddress>()
    private var onChanged: () -> Unit = {}

    fun isLan(id: String) = id.startsWith(PREFIX)

    fun watches(): List<WatchNode> = found.keys.sorted().map { WatchNode(PREFIX + it, it.removePrefix("Qubit ")) }

    private val prefs get() = ctx.getSharedPreferences("wear_lan", Context.MODE_PRIVATE)
    fun pin(id: String): String? = prefs.getString(id, null)
    fun savePin(id: String, pin: String) = prefs.edit().putString(id, pin.trim()).apply()
    private fun forgetPin(id: String) = prefs.edit().remove(id).apply()

    fun start(context: Context, changed: () -> Unit) {
        ctx = context.applicationContext
        onChanged = changed
        val nsd = ctx.getSystemService(NsdManager::class.java) ?: return
        val resolver = Executors.newSingleThreadExecutor()
        val listener = object : NsdManager.DiscoveryListener {
            override fun onDiscoveryStarted(type: String) {}
            override fun onDiscoveryStopped(type: String) {}
            override fun onStartDiscoveryFailed(type: String, code: Int) { Log.w(TAG, "Descubrimiento falló: $code") }
            override fun onStopDiscoveryFailed(type: String, code: Int) {}
            override fun onServiceFound(info: NsdServiceInfo) {
                resolver.execute { resolve(nsd, info) }
            }
            override fun onServiceLost(info: NsdServiceInfo) {
                if (found.remove(info.serviceName) != null) onChanged()
            }
        }
        runCatching { nsd.discoverServices(WearProtocol.NSD_TYPE, NsdManager.PROTOCOL_DNS_SD, listener) }
            .onFailure { Log.w(TAG, "Sin mDNS", it) }
    }

    /** Resuelve de a uno (NsdManager no admite resoluciones simultáneas). */
    @Suppress("DEPRECATION")
    private fun resolve(nsd: NsdManager, info: NsdServiceInfo) {
        val done = java.util.concurrent.CountDownLatch(1)
        nsd.resolveService(info, object : NsdManager.ResolveListener {
            override fun onResolveFailed(info: NsdServiceInfo, code: Int) { done.countDown() }
            override fun onServiceResolved(info: NsdServiceInfo) {
                val host = if (Build.VERSION.SDK_INT >= 34) info.hostAddresses.firstOrNull() else info.host
                if (host != null) {
                    found[info.serviceName] = InetSocketAddress(host, info.port)
                    onChanged()
                }
                done.countDown()
            }
        })
        done.await(10, java.util.concurrent.TimeUnit.SECONDS)
    }

    fun <T> call(
        id: String,
        request: JSONObject,
        upload: ((OutputStream) -> Unit)?,
        body: (JSONObject, InputStream) -> T
    ): T {
        val name = id.removePrefix(PREFIX)
        val address = found[name] ?: throw IOException("unreachable")
        Socket().use { socket ->
            socket.connect(address, 5_000)
            socket.soTimeout = 60_000
            val out = BufferedOutputStream(socket.getOutputStream(), 64 * 1024)
            val input = BufferedInputStream(socket.getInputStream(), 64 * 1024)
            WearProtocol.writeFrame(out, JSONObject(request.toString()).put("pin", pin(id).orEmpty()).toString())
            upload?.invoke(out)
            out.flush()
            val header = JSONObject(WearProtocol.readFrame(input))
            if (!header.optBoolean("ok")) {
                val error = header.optString("error", "error")
                // PIN incorrecto: se olvida para volver a pedirlo
                if (error == WearProtocol.ERR_AUTH) forgetPin(id)
                throw IOException(error)
            }
            return body(header, input)
        }
    }
}
