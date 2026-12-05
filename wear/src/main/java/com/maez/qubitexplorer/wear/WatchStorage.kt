package com.maez.qubitexplorer.wear

import android.content.Context
import android.os.Build
import android.os.Environment
import android.os.StatFs
import com.maez.qubitexplorer.wearlink.WearProtocol
import java.io.File

/** Almacenamientos del reloj que se ofrecen al teléfono y reglas de acceso. */
object WatchStorage {

    fun hasAllFilesAccess(): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.R || Environment.isExternalStorageManager()

    /** Raíces visibles: el almacenamiento compartido (si hay permiso) y la carpeta de la app. */
    fun roots(context: Context): List<Pair<String, File>> = buildList {
        val shared = Environment.getExternalStorageDirectory()
        if ((hasAllFilesAccess() || Permissions.hasMedia(context)) && shared.canRead()) add(context.getString(R.string.root_shared) to shared)
        val app = context.getExternalFilesDir(null) ?: context.filesDir
        add(context.getString(R.string.root_app) to app)
    }

    /** Solo se permite operar dentro de alguna raíz (evita salir con rutas relativas). */
    fun resolve(context: Context, path: String): File? {
        if (path.isEmpty() || path == WearProtocol.ROOT) return null
        val file = File(path).canonicalFile
        val allowed = roots(context).any { (_, root) ->
            val r = root.canonicalFile
            file == r || file.path.startsWith(r.path + File.separator)
        }
        return file.takeIf { allowed }
    }

    fun isRoot(context: Context, file: File): Boolean =
        roots(context).any { it.second.canonicalFile == file.canonicalFile }

    fun freeAndTotal(dir: File): Pair<Long, Long> = runCatching {
        val st = StatFs(dir.path)
        st.availableBytes to st.totalBytes
    }.getOrDefault(0L to 0L)

    /** Últimos archivos multimedia y grabaciones del reloj, para enviar al teléfono. */
    fun recentFiles(context: Context, limit: Int = 20): List<File> {
        val dirs = buildList {
            if (hasAllFilesAccess() || Permissions.hasMedia(context)) {
                val base = Environment.getExternalStorageDirectory()
                listOf("DCIM", "Pictures", "Recordings", "Music", "Movies", "Download", "Documents")
                    .forEach { add(File(base, it)) }
            }
            add(context.getExternalFilesDir(null) ?: context.filesDir)
        }
        val out = ArrayList<File>()
        fun walk(dir: File, depth: Int) {
            val children = dir.listFiles() ?: return
            for (c in children) {
                if (c.name.startsWith(".")) continue
                if (c.isDirectory) { if (depth < 3) walk(c, depth + 1) } else out.add(c)
            }
        }
        dirs.forEach { walk(it, 0) }
        return out.sortedByDescending { it.lastModified() }.take(limit)
    }
}
