package com.maez.qubitexplorer.wear

import android.content.Context
import android.util.Log
import com.google.android.gms.wearable.ChannelClient
import com.google.android.gms.wearable.Wearable
import com.google.android.gms.wearable.WearableListenerService
import com.maez.qubitexplorer.wearlink.WearProtocol
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.InputStream
import java.io.OutputStream
import java.io.RandomAccessFile

/**
 * Agente del reloj: atiende las operaciones que Qubit Explorer (en el teléfono) hace sobre
 * el almacenamiento del reloj. Lo despierta la Data Layer cuando el teléfono abre un canal.
 */
class WearAgentService : WearableListenerService() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onChannelOpened(channel: ChannelClient.Channel) {
        if (channel.path != WearProtocol.PATH_RPC) return
        scope.launch {
            val client = Wearable.getChannelClient(this@WearAgentService)
            try {
                val input = client.getInputStream(channel).await()
                val output = client.getOutputStream(channel).await()
                input.use { ins -> output.use { out -> WatchRpc.handle(this@WearAgentService, ins, out) } }
            } catch (e: Exception) {
                Log.w("QubitWearAgent", "Fallo en el canal", e)
            } finally {
                runCatching { client.close(channel).await() }
            }
        }
    }

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }
}

/** Atiende una peticion del telefono (por la Data Layer o por Wi-Fi). */
object WatchRpc {

    /** [checkPin]: el enlace Bluetooth exige el PIN (la Data Layer ya autentica por firma de la app). */
    fun handle(ctx: Context, input: InputStream, out: OutputStream, checkPin: Boolean = false) {
        val req = JSONObject(WearProtocol.readFrame(input))
        if (checkPin) when (PinGuard.check(ctx, req.optString("pin"))) {
            PinGuard.Result.OK -> Unit
            PinGuard.Result.WRONG -> return fail(out, WearProtocol.ERR_AUTH)
            PinGuard.Result.LOCKED -> return fail(out, WearProtocol.ERR_LOCKED)
        }
        val op = req.optString("op")
        val path = req.optString("path")
        try {
            when (op) {
                WearProtocol.OP_INFO -> {
                    val roots = WatchStorage.roots(ctx)
                    val (free, total) = WatchStorage.freeAndTotal(roots.first().second)
                    reply(out, ok().put("free", free).put("total", total)
                        .put("allFiles", WatchStorage.hasAllFilesAccess()))
                }
                WearProtocol.OP_LIST -> reply(out, ok().put("items", list(ctx, path, req.optBoolean("hidden"))))
                WearProtocol.OP_READ -> {
                    val f = WatchStorage.resolve(ctx, path)?.takeIf { it.isFile } ?: return fail(out, "not_found")
                    val offset = req.optLong("offset", 0L).coerceIn(0L, f.length())
                    val length = req.optLong("length", -1L)
                    val count = if (length < 0) f.length() - offset else minOf(length, f.length() - offset)
                    reply(out, ok().put("size", count))
                    RandomAccessFile(f, "r").use { raf ->
                        raf.seek(offset)
                        WearProtocol.copy(RafInput(raf), out, count)
                    }
                }
                WearProtocol.OP_WRITE -> {
                    val size = req.optLong("size", -1L)
                    val target = WatchStorage.resolve(ctx, path)
                    if (target == null || target.parentFile?.isDirectory != true || size < 0) {
                        // Hay que consumir lo enviado igual, para que el teléfono lea la respuesta
                        if (size > 0) WearProtocol.copy(input, NullOutput, size)
                        return fail(out, if (target == null) WearProtocol.ERR_NO_ACCESS else "bad_target")
                    }
                    val part = File(target.parentFile, target.name + ".part")
                    try {
                        part.outputStream().use { WearProtocol.copy(input, it, size) }
                        if (target.exists()) target.delete()
                        if (!part.renameTo(target)) return fail(out, "rename_failed")
                        req.optLong("modified", 0L).takeIf { it > 0 }?.let { target.setLastModified(it) }
                    } finally {
                        if (part.exists()) part.delete()
                    }
                    reply(out, ok())
                }
                WearProtocol.OP_MKDIR -> {
                    val f = WatchStorage.resolve(ctx, path) ?: return fail(out, WearProtocol.ERR_NO_ACCESS)
                    reply(out, JSONObject().put("ok", f.isDirectory || f.mkdirs()))
                }
                WearProtocol.OP_RENAME -> {
                    val f = WatchStorage.resolve(ctx, path) ?: return fail(out, WearProtocol.ERR_NO_ACCESS)
                    val name = req.optString("name")
                    if (name.isBlank() || '/' in name || WatchStorage.isRoot(ctx, f)) return fail(out, "bad_name")
                    val dst = File(f.parentFile, name)
                    reply(out, JSONObject().put("ok", !dst.exists() && f.renameTo(dst)))
                }
                WearProtocol.OP_DELETE -> {
                    val f = WatchStorage.resolve(ctx, path) ?: return fail(out, WearProtocol.ERR_NO_ACCESS)
                    if (WatchStorage.isRoot(ctx, f)) return fail(out, "is_root")
                    reply(out, JSONObject().put("ok", if (f.isDirectory) f.deleteRecursively() else f.delete()))
                }
                else -> fail(out, "unknown_op")
            }
        } catch (e: Exception) {
            Log.w(TAG, "Error en $op $path", e)
            runCatching { fail(out, e.message ?: "error") }
        }
    }

    private fun list(ctx: Context, path: String, hidden: Boolean): JSONArray {
        val arr = JSONArray()
        if (path.isEmpty() || path == WearProtocol.ROOT) {
            WatchStorage.roots(ctx).forEach { (label, dir) ->
                arr.put(JSONObject().put("name", label).put("path", dir.absolutePath)
                    .put("dir", true).put("size", 0L).put("modified", dir.lastModified()))
            }
            return arr
        }
        val dir = WatchStorage.resolve(ctx, path) ?: throw SecurityException(WearProtocol.ERR_NO_ACCESS)
        val children = dir.listFiles() ?: throw java.io.IOException("unreadable")
        children.filter { hidden || !it.name.startsWith(".") }.forEach { f ->
            arr.put(JSONObject().put("name", f.name).put("path", f.absolutePath)
                .put("dir", f.isDirectory).put("size", if (f.isDirectory) 0L else f.length())
                .put("modified", f.lastModified()))
        }
        return arr
    }

    private fun ok() = JSONObject().put("ok", true)

    private fun reply(out: OutputStream, json: JSONObject) = WearProtocol.writeFrame(out, json.toString())

    private fun fail(out: OutputStream, error: String) =
        reply(out, JSONObject().put("ok", false).put("error", error))

    private class RafInput(private val raf: RandomAccessFile) : InputStream() {
        override fun read(): Int = raf.read()
        override fun read(b: ByteArray, off: Int, len: Int): Int = raf.read(b, off, len)
    }

    private object NullOutput : OutputStream() {
        override fun write(b: Int) {}
        override fun write(b: ByteArray, off: Int, len: Int) {}
    }

    private const val TAG = "QubitWearAgent"
}
