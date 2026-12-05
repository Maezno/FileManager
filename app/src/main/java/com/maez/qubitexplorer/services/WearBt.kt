package com.maez.qubitexplorer.services

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothClass
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothSocket
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import com.maez.qubitexplorer.wearlink.WearProtocol
import org.json.JSONObject
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream

/**
 * Enlace con el reloj por Bluetooth clásico (RFCOMM), de respaldo cuando no hay Data Layer. Usa los relojes ya emparejados: no hace falta buscar. Ids "bt:<MAC>".
 */
@SuppressLint("MissingPermission")
internal object WearBt {

    private const val PREFIX = "bt:"

    fun isBt(id: String) = id.startsWith(PREFIX)

    private fun prefs(ctx: Context) = ctx.getSharedPreferences("wear_bt", Context.MODE_PRIVATE)
    fun pin(ctx: Context, id: String): String? = prefs(ctx).getString(id, null)
    fun savePin(ctx: Context, id: String, pin: String) = prefs(ctx).edit().putString(id, pin.trim()).apply()
    fun forgetPin(ctx: Context, id: String) = prefs(ctx).edit().remove(id).apply()

    fun hasPermission(ctx: Context) = Build.VERSION.SDK_INT < 31 ||
        ctx.checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT) == PackageManager.PERMISSION_GRANTED

    private fun adapter(ctx: Context) = ctx.getSystemService(BluetoothManager::class.java)?.adapter

    /** Relojes emparejados que responden con el agente de Qubit abierto. */
    fun watches(ctx: Context): List<WatchNode> {
        if (!hasPermission(ctx)) return emptyList()
        val adapter = adapter(ctx)?.takeIf { it.isEnabled } ?: return emptyList()
        return adapter.bondedDevices.orEmpty()
            .filter { it.bluetoothClass?.majorDeviceClass == BluetoothClass.Device.Major.WEARABLE }
            .filter { probe(it) }
            .map { WatchNode(PREFIX + it.address, it.name ?: it.address) }
    }

    /** Hay agente si acepta la conexión (el PIN se valida después, en cada operación). */
    private fun probe(device: BluetoothDevice): Boolean = runCatching {
        device.createRfcommSocketToServiceRecord(WearProtocol.BT_UUID).use { it.connect() }
        true
    }.getOrDefault(false)

    fun <T> call(
        ctx: Context,
        id: String,
        pin: String?,
        request: JSONObject,
        upload: ((OutputStream) -> Unit)?,
        body: (JSONObject, InputStream) -> T
    ): T {
        if (!hasPermission(ctx)) throw IOException("unreachable")
        val adapter = adapter(ctx) ?: throw IOException("unreachable")
        val device = adapter.getRemoteDevice(id.removePrefix(PREFIX))
        val socket: BluetoothSocket = device.createRfcommSocketToServiceRecord(WearProtocol.BT_UUID)
        socket.use {
            it.connect()
            val out = BufferedOutputStream(it.outputStream, 32 * 1024)
            val input = BufferedInputStream(it.inputStream, 32 * 1024)
            WearProtocol.writeFrame(out, JSONObject(request.toString()).put("pin", pin.orEmpty()).toString())
            upload?.invoke(out)
            out.flush()
            val header = JSONObject(WearProtocol.readFrame(input))
            if (!header.optBoolean("ok")) throw IOException(header.optString("error", "error"))
            return body(header, input)
        }
    }
}
