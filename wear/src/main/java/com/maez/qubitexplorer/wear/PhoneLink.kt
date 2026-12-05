package com.maez.qubitexplorer.wear

import android.content.Context
import com.google.android.gms.wearable.CapabilityClient
import com.google.android.gms.wearable.Node
import com.google.android.gms.wearable.Wearable
import com.maez.qubitexplorer.wearlink.WearProtocol
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File

/** Conexión del reloj con Qubit Explorer en el teléfono. */
object PhoneLink {

    /** Teléfono emparejado con Qubit Explorer instalado, o null si no hay ninguno al alcance. */
    suspend fun phone(context: Context): Node? = withContext(Dispatchers.IO) {
        runCatching {
            val nodes = Wearable.getCapabilityClient(context)
                .getCapability(WearProtocol.CAPABILITY_PHONE, CapabilityClient.FILTER_REACHABLE)
                .await().nodes
            nodes.firstOrNull { it.isNearby } ?: nodes.firstOrNull()
        }.getOrNull()
    }

    /** Envía un archivo al teléfono. Devuelve true si el teléfono lo guardó. */
    suspend fun send(context: Context, node: Node, file: File, onProgress: (Float) -> Unit): Boolean =
        withContext(Dispatchers.IO) {
            val client = Wearable.getChannelClient(context)
            val channel = client.openChannel(node.id, WearProtocol.PATH_PUSH).await()
            try {
                val out = client.getOutputStream(channel).await()
                val input = client.getInputStream(channel).await()
                val size = file.length()
                WearProtocol.writeFrame(out, JSONObject()
                    .put("name", file.name).put("size", size).put("modified", file.lastModified()).toString())
                var sent = 0L
                file.inputStream().use {
                    WearProtocol.copy(it, out, size, onProgress = { n ->
                        sent += n
                        if (size > 0) onProgress(sent.toFloat() / size)
                    })
                }
                JSONObject(WearProtocol.readFrame(input)).optBoolean("ok")
            } finally {
                runCatching { client.close(channel).await() }
            }
        }
}
