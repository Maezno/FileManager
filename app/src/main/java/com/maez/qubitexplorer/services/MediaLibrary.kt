package com.maez.qubitexplorer.services

import android.content.ContentUris
import android.content.Context
import android.database.Cursor
import android.graphics.Bitmap
import android.media.MediaScannerConnection
import android.os.Build
import android.provider.MediaStore
import android.util.LruCache
import android.util.Size
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.maez.qubitexplorer.model.FileCategory
import com.maez.qubitexplorer.model.FolderShortcut
import com.maez.qubitexplorer.model.GalleryMedia
import com.maez.qubitexplorer.model.ShortcutKind
import com.maez.qubitexplorer.model.VfsItem
import com.maez.qubitexplorer.model.displayAspectRatio
import com.maez.qubitexplorer.ui.components.ThumbnailCache
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/** Lee el índice de medios del sistema: mucho más rápido que recorrer las carpetas. */
class MediaLibrary(private val context: Context) {

    private val filesUri = MediaStore.Files.getContentUri("external")

    suspend fun folderShortcuts(root: String): List<FolderShortcut> = withContext(Dispatchers.IO) {
        ShortcutKind.entries.mapNotNull { kind ->
            val existing = kind.subFolders.firstOrNull { File(root, it).isDirectory }
            if (existing == null && kind.optional) return@mapNotNull null
            val folder = existing ?: kind.subFolders.first()
            val count = File(root, folder).list { _, name -> !name.startsWith(".") }?.size ?: 0
            FolderShortcut(kind, folder, count)
        }
    }

    /** Todas las fotos y videos del dispositivo, de lo más nuevo a lo más viejo. */
    suspend fun gallery(): List<GalleryMedia> = withContext(Dispatchers.IO) {
        val projection = BASE_COLUMNS + arrayOf(COL_DATE_TAKEN, COL_DURATION, COL_WIDTH, COL_HEIGHT, COL_ORIENTATION)
        val selection = "${MediaStore.Files.FileColumns.MEDIA_TYPE} IN (" +
            "${MediaStore.Files.FileColumns.MEDIA_TYPE_IMAGE}, ${MediaStore.Files.FileColumns.MEDIA_TYPE_VIDEO})"
        val media = ArrayList<GalleryMedia>()
        query(projection, selection, null) { c ->
            val file = c.toVfsItem() ?: return@query true
            if (file.category == FileCategory.IMAGE || file.category == FileCategory.VIDEO) {
                media += GalleryMedia(
                    id = c.getLong(0),
                    file = file,
                    takenAt = c.getLong(5).takeIf { it > 0L } ?: file.lastModified,
                    durationMs = c.getLong(6),
                    aspectRatio = displayAspectRatio(c.getInt(7), c.getInt(8), c.getInt(9))
                )
            }
            true
        }
        media.sortedByDescending { it.takenAt }
    }

    /** Últimos archivos que no son fotos ni videos: lo recién descargado, recibido o creado. */
    suspend fun recentFiles(limit: Int = 6): List<VfsItem> = withContext(Dispatchers.IO) {
        val selection = "${MediaStore.Files.FileColumns.MEDIA_TYPE} NOT IN (" +
            "${MediaStore.Files.FileColumns.MEDIA_TYPE_IMAGE}, ${MediaStore.Files.FileColumns.MEDIA_TYPE_VIDEO})" +
            " AND ${MediaStore.Files.FileColumns.MIME_TYPE} IS NOT NULL"
        val recent = ArrayList<VfsItem>()
        query(BASE_COLUMNS, selection, "${MediaStore.Files.FileColumns.DATE_MODIFIED} DESC") { c ->
            c.toVfsItem()?.takeIf { it.extension.isNotEmpty() && File(it.path).isFile }?.let { recent += it }
            recent.size < limit
        }
        recent
    }

    /**
     * Avisa al sistema de archivos nuevos o renombrados. Sin este aviso una foto copiada no entra en el índice y la
     * galería no la muestra. Las carpetas se recorren acá porque antes de Android 10 el sistema no lo hace.
     */
    suspend fun index(files: List<File>) = withContext(Dispatchers.IO) {
        val paths = files.flatMap { root -> root.walkTopDown().filter { it.isFile }.map { it.absolutePath } }
        if (paths.isNotEmpty()) MediaScannerConnection.scanFile(context, paths.toTypedArray(), null, null)
    }

    private fun query(projection: Array<String>, selection: String, order: String?, onRow: (Cursor) -> Boolean) {
        // Sin permiso o con el almacenamiento desmontado no hay índice: se muestra vacío
        runCatching {
            context.contentResolver.query(filesUri, projection, selection, null, order)?.use { c ->
                while (c.moveToNext() && onRow(c)) Unit
            }
        }
    }

    private fun Cursor.toVfsItem(): VfsItem? {
        val path = getString(1) ?: return null
        val size = getLong(3)
        // Fuera lo vacío, lo oculto y los datos internos de otras apps
        if (size <= 0L || "/." in path || "/Android/data/" in path || "/Android/obb/" in path) return null
        // Antes de Android 11 el índice conserva lo que se borró directamente del disco
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R && !File(path).exists()) return null
        return VfsItem(
            path = path,
            name = getString(2) ?: path.substringAfterLast('/'),
            parentPath = path.substringBeforeLast('/'),
            isDirectory = false,
            sizeBytes = size,
            lastModified = getLong(4) * 1000L
        )
    }

    private companion object {
        const val COL_DATE_TAKEN = "datetaken"
        const val COL_DURATION = "duration"
        const val COL_WIDTH = "width"
        const val COL_HEIGHT = "height"
        const val COL_ORIENTATION = "orientation"

        @Suppress("DEPRECATION")
        val BASE_COLUMNS = arrayOf(
            MediaStore.Files.FileColumns._ID,
            MediaStore.Files.FileColumns.DATA,
            MediaStore.Files.FileColumns.DISPLAY_NAME,
            MediaStore.Files.FileColumns.SIZE,
            MediaStore.Files.FileColumns.DATE_MODIFIED
        )
    }
}

/** Miniaturas de la galería: usa las que el sistema ya tiene guardadas, para que el scroll sea fluido. */
object GalleryThumbnails {
    private val cache = object : LruCache<String, ImageBitmap>((Runtime.getRuntime().maxMemory() / 6 / 1024).toInt()) {
        override fun sizeOf(key: String, value: ImageBitmap) = (value.width * value.height * 4 / 1024).coerceAtLeast(1)
    }

    private fun key(media: GalleryMedia, px: Int) = "${media.id}:${media.file.lastModified}:$px"

    fun cached(media: GalleryMedia, px: Int): ImageBitmap? = cache.get(key(media, px))

    suspend fun load(context: Context, media: GalleryMedia, px: Int): ImageBitmap? {
        cached(media, px)?.let { return it }
        val bitmap = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            withContext(Dispatchers.IO) { loadFromSystem(context, media, px) }?.asImageBitmap()
        } else null
        return (bitmap ?: ThumbnailCache.loadThumbnail(context, media.file, targetPx = px))
            ?.also { cache.put(key(media, px), it) }
    }

    @androidx.annotation.RequiresApi(Build.VERSION_CODES.Q)
    private fun loadFromSystem(context: Context, media: GalleryMedia, px: Int): Bitmap? = runCatching {
        val collection = if (media.isVideo) MediaStore.Video.Media.EXTERNAL_CONTENT_URI
        else MediaStore.Images.Media.EXTERNAL_CONTENT_URI
        context.contentResolver.loadThumbnail(ContentUris.withAppendedId(collection, media.id), Size(px, px), null)
    }.getOrNull()
}
