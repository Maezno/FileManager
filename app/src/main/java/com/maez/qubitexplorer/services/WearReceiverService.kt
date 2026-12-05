package com.maez.qubitexplorer.services

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.ContentValues
import android.content.pm.PackageManager
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.google.android.gms.wearable.ChannelClient
import com.google.android.gms.wearable.Wearable
import com.google.android.gms.wearable.WearableListenerService
import com.maez.qubitexplorer.R
import com.maez.qubitexplorer.wearlink.WearProtocol
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import org.json.JSONObject
import java.io.File
import java.io.InputStream

/** Recibe los archivos que el reloj envía con "Enviar al teléfono" y los guarda en Descargas. */
class WearReceiverService : WearableListenerService() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onChannelOpened(channel: ChannelClient.Channel) {
        if (channel.path != WearProtocol.PATH_PUSH) return
        scope.launch {
            val client = Wearable.getChannelClient(this@WearReceiverService)
            try {
                val input = client.getInputStream(channel).await()
                val out = client.getOutputStream(channel).await()
                input.use { ins ->
                    out.use { o ->
                        val header = JSONObject(WearProtocol.readFrame(ins))
                        val name = safeName(header.optString("name"))
                        val size = header.optLong("size", -1L)
                        val saved = if (size >= 0) runCatching { save(name, size, ins) }
                            .onFailure { Log.w(TAG, "No se pudo guardar $name", it) }.getOrDefault(false) else false
                        WearProtocol.writeFrame(o, JSONObject().put("ok", saved).toString())
                        if (saved) notifyReceived(name)
                    }
                }
            } catch (e: Exception) {
                Log.w(TAG, "Fallo al recibir del reloj", e)
            } finally {
                runCatching { client.close(channel).await() }
            }
        }
    }

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }

    private fun safeName(raw: String): String =
        raw.substringAfterLast('/').replace(Regex("[\\\\:*?\"<>|]"), "_").ifBlank { "reloj_${System.currentTimeMillis()}" }

    /** Guarda en Descargas/Qubit Explorer. En Android 10+ vía MediaStore (no requiere permisos). */
    private fun save(name: String, size: Long, input: InputStream): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val resolver = contentResolver
            val values = ContentValues().apply {
                put(MediaStore.Downloads.DISPLAY_NAME, name)
                put(MediaStore.Downloads.RELATIVE_PATH, "${Environment.DIRECTORY_DOWNLOADS}/$FOLDER")
                put(MediaStore.Downloads.IS_PENDING, 1)
            }
            val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values) ?: return false
            return try {
                resolver.openOutputStream(uri)!!.use { WearProtocol.copy(input, it, size) }
                resolver.update(uri, ContentValues().apply { put(MediaStore.Downloads.IS_PENDING, 0) }, null, null)
                true
            } catch (e: Exception) {
                resolver.delete(uri, null, null)
                throw e
            }
        }
        @Suppress("DEPRECATION")
        val dir = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS), FOLDER)
        dir.mkdirs()
        var target = File(dir, name)
        var n = 1
        while (target.exists()) target = File(dir, "${name.substringBeforeLast('.')} ($n)${name.substringAfterLast('.', "").let { if (it.isEmpty()) "" else ".$it" }}").also { n++ }
        val part = File(dir, target.name + ".part")
        try {
            part.outputStream().use { WearProtocol.copy(input, it, size) }
            return part.renameTo(target)
        } finally {
            if (part.exists()) part.delete()
        }
    }

    private fun notifyReceived(name: String) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(this, android.Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            getSystemService(NotificationManager::class.java).createNotificationChannel(
                NotificationChannel(CHANNEL_ID, getString(R.string.wear_recibido_canal), NotificationManager.IMPORTANCE_DEFAULT)
            )
        }
        val notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.stat_sys_download_done)
            .setContentTitle(getString(R.string.wear_recibido_titulo))
            .setContentText(getString(R.string.wear_recibido_texto, name))
            .setAutoCancel(true)
            .build()
        runCatching { NotificationManagerCompat.from(this).notify(name.hashCode(), notification) }
    }

    companion object {
        private const val TAG = "QubitWearReceiver"
        private const val CHANNEL_ID = "wear_received"
        private const val FOLDER = "Qubit Explorer"
    }
}
