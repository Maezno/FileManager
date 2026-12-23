package com.maez.qubitexplorer.model

import androidx.annotation.StringRes
import com.maez.qubitexplorer.R
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlin.math.roundToInt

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

/** Foto o video de la galería. [takenAt] es la fecha de captura en milisegundos y [aspectRatio], ancho sobre alto. */
data class GalleryMedia(
    val id: Long,
    val file: VfsItem,
    val takenAt: Long,
    val durationMs: Long = 0L,
    val aspectRatio: Float = 1f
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

/** Proporción con la que se ve un archivo: con 90° o 270° de giro, el ancho y el alto guardados están cambiados. */
fun displayAspectRatio(width: Int, height: Int, orientation: Int): Float = when {
    width <= 0 || height <= 0 -> 1f
    orientation % 180 != 0 -> height.toFloat() / width
    else -> width.toFloat() / height
}

/**
 * Lugar de un elemento en una fila con proporciones reales: ocupa [span] espacios de la fila, cuyo alto es el ancho
 * de la cuadrícula dividido por [rowRatio].
 */
data class JustifiedCell(val media: GalleryMedia, val span: Int, val rowRatio: Float, val endsRow: Boolean)

/** Lo más angosto y lo más ancho que se muestra sin recortar: una panorámica no puede dejar la fila diminuta. */
private const val MIN_RATIO = 0.4f
private const val MAX_RATIO = 3f

/** Una fila se da por llena desde esta parte de la proporción buscada. */
private const val FULL_ROW = 0.8f

/**
 * Reparte la lista en filas que llenan el ancho respetando la proporción de cada elemento. [targetRatio] es la
 * proporción buscada para cada fila y [slots], los espacios en que se divide. La última puede quedar incompleta.
 */
fun List<GalleryMedia>.toJustifiedCells(targetRatio: Float, slots: Int): List<JustifiedCell> {
    val cells = ArrayList<JustifiedCell>(size)
    val row = ArrayList<GalleryMedia>()
    var sum = 0f

    fun ratio(media: GalleryMedia) = media.aspectRatio.coerceIn(MIN_RATIO, MAX_RATIO)

    fun closeRow(isLast: Boolean) {
        val rowRatio = if (isLast && sum < targetRatio * FULL_ROW) targetRatio else sum
        var used = 0f
        var usedSlots = 0
        row.forEachIndexed { index, media ->
            used += ratio(media)
            // Se redondea el acumulado, así los espacios de una fila llena suman justo el total
            val end = (used / rowRatio * slots).roundToInt().coerceAtMost(slots)
            cells += JustifiedCell(media, end - usedSlots, rowRatio, endsRow = index == row.lastIndex)
            usedSlots = end
        }
        row.clear()
        sum = 0f
    }

    for (media in this) {
        val next = sum + ratio(media)
        // Una foto apaisada común no va sola: la vista dejaría de ser una cuadrícula
        val canClose = row.size > 1 || sum >= targetRatio * FULL_ROW
        if (canClose && targetRatio - sum < next - targetRatio) closeRow(isLast = false)
        row += media
        sum += ratio(media)
    }
    if (row.isNotEmpty()) closeRow(isLast = true)
    return cells
}

/** Minutos y segundos (con horas si hacen falta) para mostrar sobre la miniatura de un video. */
fun formatDuration(ms: Long): String {
    val total = ms / 1000
    val h = total / 3600
    val m = total % 3600 / 60
    val s = total % 60
    return if (h > 0) "%d:%02d:%02d".format(h, m, s) else "%d:%02d".format(m, s)
}
