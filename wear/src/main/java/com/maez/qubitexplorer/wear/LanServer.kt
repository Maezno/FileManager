package com.maez.qubitexplorer.wear

import android.content.Context
import android.net.ConnectivityManager
import android.net.LinkProperties
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import android.os.Build
import android.util.Log
import com.maez.qubitexplorer.wearlink.WearProtocol
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.net.Inet4Address
import java.net.ServerSocket
import java.net.SocketException
import kotlin.random.Random

/**
 * Enlace por Wi-Fi: alternativa a la Data Layer para teléfonos donde Google Play Services no
 * ofrece la API de Wear OS (por ejemplo, ROM chinas). Mientras la app del reloj está abierta,
 * mantiene el Wi-Fi activo, escucha en un puerto TCP y se anuncia por mDNS. Cada petición
 * debe traer el PIN que se muestra en el reloj.
 */
object LanServer {

    data class State(val address: String? = null, val port: Int = 0, val pin: String = "")

    private val _state = MutableStateFlow(State())
    val state: StateFlow<State> = _state.asStateFlow()

    private var scope: CoroutineScope? = null
    private var server: ServerSocket? = null
    private var nsd: NsdManager? = null
    private var registration: NsdManager.RegistrationListener? = null
    private var wifiCallback: ConnectivityManager.NetworkCallback? = null

    @Synchronized
    fun start(context: Context) {
        if (scope != null) return
        val ctx = context.applicationContext
        val pin = pin(ctx)
        val s = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        scope = s
        _state.value = State(pin = pin)
        requestWifi(ctx)
        s.launch {
            val socket = runCatching { ServerSocket(WearProtocol.LAN_PORT) }.getOrElse { ServerSocket(0) }
            server = socket
            _state.value = _state.value.copy(port = socket.localPort)
            register(ctx, socket.localPort)
            while (true) {
                val client = try { socket.accept() } catch (_: SocketException) { break }
                s.launch {
                    client.use {
                        runCatching {
                            it.soTimeout = 60_000
                            WatchRpc.handle(ctx, it.getInputStream(), it.getOutputStream(), pin)
                        }.onFailure { e -> Log.w(TAG, "Fallo en conexión Wi-Fi", e) }
                    }
                }
            }
        }
    }

    @Synchronized
    fun stop(context: Context) {
        val cm = context.getSystemService(ConnectivityManager::class.java)
        wifiCallback?.let { runCatching { cm.unregisterNetworkCallback(it) } }
        wifiCallback = null
        registration?.let { runCatching { nsd?.unregisterService(it) } }
        registration = null
        runCatching { server?.close() }
        server = null
        scope?.cancel()
        scope = null
        _state.value = State()
    }

    /** PIN fijo por instalación: el teléfono lo pide una sola vez. */
    private fun pin(ctx: Context): String {
        val prefs = ctx.getSharedPreferences("lan", Context.MODE_PRIVATE)
        return prefs.getString("pin", null) ?: Random.nextInt(100000, 1000000).toString().also {
            prefs.edit().putString("pin", it).apply()
        }
    }

    /** Wear OS apaga el Wi-Fi si el teléfono está por Bluetooth: se pide explícitamente. */
    private fun requestWifi(ctx: Context) {
        val cm = ctx.getSystemService(ConnectivityManager::class.java)
        val cb = object : ConnectivityManager.NetworkCallback() {
            override fun onLinkPropertiesChanged(network: Network, lp: LinkProperties) {
                val ip = lp.linkAddresses.map { it.address }.firstOrNull { it is Inet4Address }?.hostAddress
                if (ip != null) _state.value = _state.value.copy(address = ip)
            }
            override fun onLost(network: Network) {
                _state.value = _state.value.copy(address = null)
            }
        }
        wifiCallback = cb
        runCatching {
            cm.requestNetwork(
                NetworkRequest.Builder()
                    .addTransportType(NetworkCapabilities.TRANSPORT_WIFI)
                    .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                    .build(),
                cb
            )
        }.onFailure { Log.w(TAG, "No se pudo pedir Wi-Fi", it) }
    }

    private fun register(ctx: Context, port: Int) {
        val manager = ctx.getSystemService(NsdManager::class.java) ?: return
        nsd = manager
        val info = NsdServiceInfo().apply {
            serviceName = "Qubit ${Build.MODEL}"
            serviceType = WearProtocol.NSD_TYPE
            setPort(port)
        }
        val listener = object : NsdManager.RegistrationListener {
            override fun onServiceRegistered(info: NsdServiceInfo) {}
            override fun onRegistrationFailed(info: NsdServiceInfo, code: Int) { Log.w(TAG, "mDNS falló: $code") }
            override fun onServiceUnregistered(info: NsdServiceInfo) {}
            override fun onUnregistrationFailed(info: NsdServiceInfo, code: Int) {}
        }
        registration = listener
        runCatching { manager.registerService(info, NsdManager.PROTOCOL_DNS_SD, listener) }
    }

    private const val TAG = "QubitLan"
}
