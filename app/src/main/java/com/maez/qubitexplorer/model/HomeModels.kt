package com.maez.qubitexplorer.model

import androidx.annotation.StringRes
import com.maez.qubitexplorer.R
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/** Qué se ve en la pestaña Inicio. */
enum class HomeSection { HOME, BROWSE, GALLERY }

/** Carpetas principales que se ofrecen en el inicio. Las [optional] solo aparecen si existen. */
enum class ShortcutKind(
    @StringRes val labelRes: Int,
    val subFolders: List<String>,
    val optional: Boolean = false
) {
    DOWNLOADS(R.string.explorer_descargas, listOf("Download")),
    CAMERA(R.string.explorer_camara, listOf("DCIM/Camera")),
    PICTURES(R.string.explorer_imagenes, listOf("Pictures")),
    VIDEOS(R.string.explorer_videos, listOf("Movies")),
    DOCUMENTS(R.string.home_documentos, listOf("Documents")),
    MUSIC(R.string.home_musica, listOf("Music")),
    SCREENSHOTS(R.string.home_capturas, listOf("Pictures/Screenshots", "DCIM/Screenshots"), optional = true),
    WHATSAPP(
        R.string.home_whatsapp,
        listOf("Android/media/com.whatsapp/WhatsApp/Media", "WhatsApp/Media"),
        optional = true
    )
}

data class FolderShortcut(val kind: ShortcutKind, val subFolder: String, val itemCount: Int) {
    val key: String get() = shortcutKey(subFolder)
}

/** Clave con la que cada carpeta principal recuerda dónde quedó; null es el almacenamiento interno. */
fun shortcutKey(subFolder: String?): String = when (subFolder) {
    null -> "LOCAL_ROOT"
    "DCIM/Camera" -> "LOCAL_DCIM"
    else -> "LOCAL_$subFolder"
}

/** Foto o video de la galería. [takenAt] es la fecha de captura en milisegundos. */
data class GalleryMedia(
    val id: Long,
    val file: VfsItem,
    val takenAt: Long,
    val durationMs: Long = 0L
) {
    val isVideo: Boolean get() = file.category == FileCategory.VIDEO
}

data class GalleryAlbum(val path: String, val name: String, val cover: GalleryMedia, val count: Int)

data class ViewerState(val items: List<VfsItem>, val startPath: String)

/** Agrupa por carpeta conservando el orden de la lista: la portada es el elemento más reciente. */
fun List<GalleryMedia>.toAlbums(): List<GalleryAlbum> =
    groupBy { it.file.parentPath }.map { (path, media) ->
        GalleryAlbum(path, path.substringAfterLast('/').ifEmpty { path }, media.first(), media.size)
    }.sortedByDescending { it.count }

data class GallerySection(val date: LocalDate, val media: List<GalleryMedia>)

/** Separa por día (o por mes, con [byMonth]) una lista ya ordenada de lo más nuevo a lo más viejo. */
fun List<GalleryMedia>.toSections(byMonth: Boolean, zone: ZoneId = ZoneId.systemDefault()): List<GallerySection> =
    groupBy { media ->
        val day = Instant.ofEpochMilli(media.takenAt).atZone(zone).toLocalDate()
        if (byMonth) day.withDayOfMonth(1) else day
    }.map { (date, media) -> GallerySection(date, media) }

/** Minutos y segundos (con horas si hacen falta) para mostrar sobre la miniatura de un video. */
fun formatDuration(ms: Long): String {
    val total = ms / 1000
    val h = total / 3600
    val m = total % 3600 / 60
    val s = total % 60
    return if (h > 0) "%d:%02d:%02d".format(h, m, s) else "%d:%02d".format(m, s)
}
