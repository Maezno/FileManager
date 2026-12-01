package com.maez.qubitexplorer.services

import android.content.Context
import android.os.Build
import android.os.Environment
import android.os.storage.StorageManager
import android.os.storage.StorageVolume
import java.io.File

/** Un volumen extraíble montado: tarjeta SD, pendrive o disco OTG. Cada partición montada es uno. */
data class ExternalVolume(
    val key: String,
    val label: String,
    val path: String,
    val isUsb: Boolean
)

object ExternalVolumes {

    /** Lista los volúmenes no primarios montados y legibles. */
    fun list(context: Context): List<ExternalVolume> {
        val sm = context.getSystemService(StorageManager::class.java) ?: return emptyList()
        val raw = sm.storageVolumes.mapNotNull { vol ->
            if (vol.isPrimary) return@mapNotNull null
            val state = vol.state
            if (state != Environment.MEDIA_MOUNTED && state != Environment.MEDIA_MOUNTED_READ_ONLY) return@mapNotNull null
            val dir = volumeDir(vol) ?: return@mapNotNull null
            if (!dir.canRead()) return@mapNotNull null
            val desc = vol.getDescription(context).orEmpty().ifBlank { dir.name }
            val id = vol.uuid ?: dir.name
            Triple(vol, dir, desc to id)
        }
        // Un disco con varias particiones da varios volúmenes con la misma descripción: los distinguimos
        val named = raw.map { (_, dir, pair) ->
            val (desc, id) = pair
            val isSd = desc.contains("sd", ignoreCase = true) && !desc.contains("usb", ignoreCase = true)
            // Algunos fabricantes describen el volumen como "disk" o con su UUID: usamos un nombre claro
            val generic = desc.isBlank() || desc.equals("disk", true) || desc == id ||
                desc.equals("usb", true) || desc.equals(dir.name, true)
            val base = if (generic) (if (isSd) "SD" else "USB") else desc
            Triple(base, id, dir to !isSd)
        }
        // Un disco con varias particiones da varios volúmenes con el mismo nombre: los distinguimos
        val counts = named.groupingBy { it.first }.eachCount()
        return named.map { (base, id, info) ->
            ExternalVolume(
                key = "VOL_$id",
                label = if ((counts[base] ?: 0) > 1) "$base · $id" else base,
                path = info.first.absolutePath,
                isUsb = info.second
            )
        }
    }

    private fun volumeDir(vol: StorageVolume): File? {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) return vol.directory
        val viaReflection = runCatching {
            StorageVolume::class.java.getMethod("getPathFile").invoke(vol) as? File
        }.getOrNull()
        if (viaReflection != null) return viaReflection
        return vol.uuid?.let { File("/storage/$it") }?.takeIf { it.exists() }
    }
}
