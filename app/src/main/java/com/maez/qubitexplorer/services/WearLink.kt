package com.maez.qubitexplorer.services

import android.content.Context
import com.google.android.gms.wearable.CapabilityClient
import com.google.android.gms.wearable.Wearable
import com.maez.qubitexplorer.model.NetworkConnection
import com.maez.qubitexplorer.model.StorageProtocol
import com.maez.qubitexplorer.model.VfsItem
import com.maez.qubitexplorer.wearlink.WearProtocol
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.json.JSONObject
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream

/** Reloj con el agente de Qubit Explorer instalado. */
data class WatchNode(val id: String, val name: String)

/**
 * Cliente del agente de Wear OS: cada operación abre un canal de la Data Layer hacia el reloj.
 * El reloj se presenta al explorador como una conexión más ([StorageProtocol.WEAR]) cuyo
 * `host` es el id del nodo.
 */
object WearLink {

    private lateinit var appContext: Context

    fun init(context: Context) {
        appContext = context.applicationContext
    }

    private val ready get() = ::appContext.isInitialized

    /** Relojes al alcance con el agente instalado. Vacío si no hay Play Services o ningún reloj. */
    suspend fun watches(): List<WatchNode> = withContext(Dispatchers.IO) {
        if (!ready) return@withContext emptyList()
        runCatching {
            withTimeout(5_000) {
                Wearable.getCapabilityClient(appContext)
                    .getCapability(WearProtocol.CAPABILITY_WATCH, CapabilityClient.FILTER_REACHABLE)
                    .await().nodes.map { WatchNode(it.id, it.displayName) }
            }
        }.getOrDefault(emptyList())
    }

    fun connectionFor(watch: WatchNode) = NetworkConnection(
        id = "$ID_PREFIX${watch.id}",
        name = watch.name,
        protocol = StorageProtocol.WEAR,
        host = watch.id,
        initialPath = WearProtocol.ROOT
    )

    /**
     * Conexión a usar para un elemento del reloj. Los archivos del reloj llevan como
     * `connectionId` "wear_<nodo>", así que la conexión se reconstruye aunque no esté activa
     * (por ejemplo al pegar en el teléfono algo copiado desde el reloj).
     */
    fun resolve(conn: NetworkConnection?, connectionId: String?): NetworkConnection? {
        if (conn?.protocol == StorageProtocol.WEAR) return conn
        val id = connectionId?.takeIf { it.startsWith(ID_PREFIX) } ?: return null
        return NetworkConnection(id = id, name = "", protocol = StorageProtocol.WEAR, host = id.removePrefix(ID_PREFIX),
            initialPath = WearProtocol.ROOT)
    }

    private const val ID_PREFIX = "wear_"

    /** Abre un canal, envía la petición (y la subida opcional) y procesa la respuesta. */
    private suspend fun <T> call(
        nodeId: String,
        request: JSONObject,
        upload: ((OutputStream) -> Unit)? = null,
        body: (JSONObject, InputStream) -> T
    ): T = withContext(Dispatchers.IO) {
        check(ready) { "WearLink sin inicializar" }
        val client = Wearable.getChannelClient(appContext)
        val channel = withTimeout(10_000) { client.openChannel(nodeId, WearProtocol.PATH_RPC).await() }
        try {
            val out = client.getOutputStream(channel).await()
            val input = client.getInputStream(channel).await()
            out.use {
                WearProtocol.writeFrame(out, request.toString())
                upload?.invoke(out)
                val header = JSONObject(WearProtocol.readFrame(input))
                if (!header.optBoolean("ok")) {
                    throw IOException(header.optString("error", "error"))
                }
                input.use { body(header, input) }
            }
        } finally {
            runCatching { client.close(channel).await() }
        }
    }

    private fun req(op: String, path: String) = JSONObject().put("op", op).put("path", path)

    suspend fun list(conn: NetworkConnection, path: String, showHidden: Boolean): List<VfsItem> =
        call(conn.host, req(WearProtocol.OP_LIST, path).put("hidden", showHidden)) { header, _ ->
            val arr = header.getJSONArray("items")
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                VfsItem(
                    path = o.getString("path"),
                    name = o.getString("name"),
                    parentPath = path,
                    isDirectory = o.optBoolean("dir"),
                    sizeBytes = o.optLong("size"),
                    lastModified = o.optLong("modified"),
                    protocol = StorageProtocol.WEAR,
                    connectionId = conn.id
                )
            }
        }

    suspend fun readBytes(conn: NetworkConnection, path: String, offset: Long, length: Int): ByteArray =
        call(conn.host, req(WearProtocol.OP_READ, path).put("offset", offset).put("length", length)) { header, input ->
            val size = header.optLong("size").toInt()
            val buf = ByteArray(size)
            java.io.DataInputStream(input).readFully(buf)
            buf
        }

    suspend fun download(
        conn: NetworkConnection,
        path: String,
        dest: File,
        onProgress: ((Long) -> Unit)?,
        isCancelled: (() -> Boolean)?
    ): Boolean = call(conn.host, req(WearProtocol.OP_READ, path)) { header, input ->
        val size = header.optLong("size")
        dest.outputStream().use { WearProtocol.copy(input, it, size, onProgress, isCancelled) }
        dest.length() == size
    }

    suspend fun upload(
        conn: NetworkConnection,
        targetPath: String,
        source: File,
        lastModified: Long,
        onProgress: ((Long) -> Unit)?,
        isCancelled: (() -> Boolean)?
    ): Boolean {
        val size = source.length()
        val request = req(WearProtocol.OP_WRITE, targetPath).put("size", size).put("modified", lastModified)
        return call(conn.host, request, upload = { out ->
            source.inputStream().use { WearProtocol.copy(it, out, size, onProgress, isCancelled) }
        }) { _, _ -> true }
    }

    suspend fun mkdir(conn: NetworkConnection, path: String): Boolean =
        call(conn.host, req(WearProtocol.OP_MKDIR, path)) { h, _ -> h.optBoolean("ok") }

    suspend fun rename(conn: NetworkConnection, path: String, newName: String): Boolean =
        call(conn.host, req(WearProtocol.OP_RENAME, path).put("name", newName)) { h, _ -> h.optBoolean("ok") }

    suspend fun delete(conn: NetworkConnection, path: String): Boolean =
        call(conn.host, req(WearProtocol.OP_DELETE, path)) { h, _ -> h.optBoolean("ok") }
}
