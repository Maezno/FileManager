package com.maez.qubitexplorer.wear

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import java.io.File
import java.text.DecimalFormat
import java.util.Locale

enum class SortBy { NAME, DATE, SIZE;
    fun next() = entries[(ordinal + 1) % entries.size]
}

data class WFile(
    val name: String,
    val path: String,
    val isDirectory: Boolean,
    val size: Long,
    val modified: Long,
    val ext: String
)

enum class Kind { FOLDER, IMAGE, TEXT, AUDIO, VIDEO, ARCHIVE, OTHER }

private val IMAGE = setOf("jpg", "jpeg", "png", "webp", "gif", "bmp")
private val TEXT = setOf("txt", "md", "json", "xml", "csv", "log", "html", "kt", "java", "py", "js", "ini", "yml", "yaml")
private val AUDIO = setOf("mp3", "wav", "flac", "aac", "ogg", "m4a", "opus")
private val VIDEO = setOf("mp4", "mkv", "avi", "3gp", "webm", "mov")
private val ARCHIVE = setOf("zip", "rar", "7z", "tar", "gz")

fun WFile.kind(): Kind = when {
    isDirectory -> Kind.FOLDER
    ext in IMAGE -> Kind.IMAGE
    ext in TEXT -> Kind.TEXT
    ext in AUDIO -> Kind.AUDIO
    ext in VIDEO -> Kind.VIDEO
    ext in ARCHIVE -> Kind.ARCHIVE
    else -> Kind.OTHER
}

/** Lista una carpeta (carpetas primero). Devuelve null si no se puede leer. */
fun listDir(dir: File, sort: SortBy): List<WFile>? {
    val children = dir.listFiles() ?: return null
    val items = children.filter { !it.name.startsWith(".") }.map {
        WFile(
            name = it.name,
            path = it.absolutePath,
            isDirectory = it.isDirectory,
            size = if (it.isDirectory) 0L else it.length(),
            modified = it.lastModified(),
            ext = it.extension.lowercase(Locale.ROOT)
        )
    }
    val cmp: Comparator<WFile> = when (sort) {
        SortBy.NAME -> compareBy(String.CASE_INSENSITIVE_ORDER) { it.name }
        SortBy.DATE -> compareByDescending { it.modified }
        SortBy.SIZE -> compareByDescending { it.size }
    }
    return items.sortedWith(compareByDescending<WFile> { it.isDirectory }.then(cmp))
}

fun formatSize(bytes: Long): String {
    if (bytes < 1024) return "$bytes B"
    val units = arrayOf("KB", "MB", "GB", "TB")
    var v = bytes.toDouble()
    var i = -1
    while (v >= 1024 && i < units.lastIndex) { v /= 1024; i++ }
    return DecimalFormat(if (v >= 100) "0" else "0.#").format(v) + " " + units[i]
}

/** Lee como máximo [maxBytes] de un archivo de texto. Devuelve (texto, truncado). */
fun readTextPreview(file: File, maxBytes: Int = 8 * 1024): Pair<String, Boolean> {
    file.inputStream().use { input ->
        val buf = ByteArray(maxBytes)
        var n = 0
        while (n < maxBytes) {
            val r = input.read(buf, n, maxBytes - n)
            if (r < 0) break
            n += r
        }
        val truncated = n == maxBytes && input.read() >= 0
        return String(buf, 0, n, Charsets.UTF_8) to truncated
    }
}

/** Decodifica una imagen reducida para que quepa en una pantalla de reloj. */
fun decodeThumb(file: File, maxPx: Int = 400): Bitmap? {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeFile(file.absolutePath, bounds)
    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
    var sample = 1
    while (bounds.outWidth / (sample * 2) >= maxPx && bounds.outHeight / (sample * 2) >= maxPx) sample *= 2
    return BitmapFactory.decodeFile(
        file.absolutePath,
        BitmapFactory.Options().apply { inSampleSize = sample }
    )
}
