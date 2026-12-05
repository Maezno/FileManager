package com.maez.qubitexplorer.wear

import android.annotation.SuppressLint
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothServerSocket
import android.content.Context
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
import java.io.IOException

/**
 * Enlace por Bluetooth clásico (RFCOMM seguro: cifrado y solo con dispositivos emparejados), para
 * teléfonos sin Data Layer. Exige el PIN del reloj ([PinGuard]). Activo mientras la app está abierta.
 */
object BtServer {

    private val _running = MutableStateFlow(false)
    val running: StateFlow<Boolean> = _running.asStateFlow()

    private var scope: CoroutineScope? = null
    private var server: BluetoothServerSocket? = null

    @SuppressLint("MissingPermission")
    @Synchronized
    fun start(context: Context) {
        if (scope != null || !Permissions.hasBluetooth(context)) return
        val ctx = context.applicationContext
        val adapter = ctx.getSystemService(BluetoothManager::class.java)?.adapter ?: return
        val socket = runCatching {
            adapter.listenUsingRfcommWithServiceRecord("Qubit Explorer", WearProtocol.BT_UUID)
        }.onFailure { Log.w(TAG, "No se pudo abrir RFCOMM", it) }.getOrNull() ?: return
        server = socket
        val s = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        scope = s
        _running.value = true
        PinGuard.load(ctx)
        s.launch {
            while (true) {
                val client = try { socket.accept() } catch (_: IOException) { break }
                s.launch {
                    runCatching {
                        client.use { WatchRpc.handle(ctx, it.inputStream, it.outputStream, checkPin = true) }
                    }.onFailure { e -> Log.w(TAG, "Fallo en conexión Bluetooth", e) }
                }
            }
            _running.value = false
        }
    }

    @Synchronized
    fun stop() {
        runCatching { server?.close() }
        server = null
        scope?.cancel()
        scope = null
        _running.value = false
    }

    private const val TAG = "QubitBt"
}
