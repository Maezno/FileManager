package com.maez.qubitexplorer.wear

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.provider.Settings
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Audiotrack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.FolderZip
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.InsertDriveFile
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Sd
import androidx.compose.material.icons.filled.Sort
import androidx.compose.material.icons.filled.TextSnippet
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.wear.compose.foundation.lazy.ScalingLazyColumn
import androidx.wear.compose.foundation.lazy.items
import androidx.wear.compose.foundation.lazy.rememberScalingLazyListState
import androidx.wear.compose.material.Chip
import androidx.wear.compose.material.ChipDefaults
import androidx.wear.compose.material.Colors
import androidx.wear.compose.material.Icon
import androidx.wear.compose.material.MaterialTheme
import androidx.wear.compose.material.Scaffold
import androidx.wear.compose.material.Text
import androidx.wear.compose.material.TimeText
import androidx.wear.compose.material.Vignette
import androidx.wear.compose.material.VignettePosition
import androidx.wear.compose.material.dialog.Alert
import androidx.wear.compose.material.dialog.Dialog
import androidx.wear.compose.material.Button
import androidx.wear.compose.material.ButtonDefaults
import androidx.wear.compose.material.ListHeader
import java.io.File
import java.text.DateFormat
import java.util.Date
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

// Paleta de Qubit Explorer (índigo + cielo sobre casi-negro, apta para OLED)
private val QubitColors = Colors(
    primary = Color(0xFF818CF8),
    primaryVariant = Color(0xFF4F46E5),
    secondary = Color(0xFF38BDF8),
    secondaryVariant = Color(0xFF0284C7),
    background = Color.Black,
    surface = Color(0xFF161922),
    error = Color(0xFFF87171),
    onPrimary = Color(0xFF0D1424),
    onSecondary = Color(0xFF0D1424),
    onBackground = Color(0xFFF3F4F6),
    onSurface = Color(0xFFF3F4F6),
    onSurfaceVariant = Color(0xFF9CA3AF),
    onError = Color.Black
)

/** Pantallas de la pila de navegación. */
sealed interface Screen {
    data object Roots : Screen
    data class Folder(val path: String) : Screen
    data class Detail(val path: String) : Screen
    data class Text(val path: String) : Screen
    data class Img(val path: String) : Screen
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { MaterialTheme(colors = QubitColors) { WearApp() } }
    }
}

private fun hasAllFilesAccess(): Boolean =
    Build.VERSION.SDK_INT < Build.VERSION_CODES.R || Environment.isExternalStorageManager()

@Composable
fun WearApp() {
    val stack = remember { mutableStateListOf<Screen>(Screen.Roots) }
    val current = stack.last()
    BackHandler(enabled = stack.size > 1) { stack.removeAt(stack.lastIndex) }

    // Se incrementa tras borrar para que la carpeta se vuelva a listar
    var refresh by remember { mutableStateOf(0) }

    Scaffold(
        timeText = { TimeText() },
        vignette = { Vignette(vignettePosition = VignettePosition.TopAndBottom) }
    ) {
        when (val s = current) {
            Screen.Roots -> RootsScreen { stack.add(Screen.Folder(it)) }
            is Screen.Folder -> FolderScreen(
                dir = File(s.path), refresh = refresh,
                onOpen = { f ->
                    stack.add(
                        when {
                            f.isDirectory -> Screen.Folder(f.path)
                            else -> Screen.Detail(f.path)
                        }
                    )
                }
            )
            is Screen.Detail -> DetailScreen(
                file = File(s.path),
                onView = { k ->
                    stack.add(if (k == Kind.IMAGE) Screen.Img(s.path) else Screen.Text(s.path))
                },
                onDeleted = { refresh++; stack.removeAt(stack.lastIndex) }
            )
            is Screen.Text -> TextScreen(File(s.path))
            is Screen.Img -> ImageScreen(File(s.path))
        }
    }
}

@Composable
private fun RootsScreen(onPick: (String) -> Unit) {
    val ctx = LocalContext.current
    val roots = remember {
        buildList {
            val shared = Environment.getExternalStorageDirectory()
            if (hasAllFilesAccess() && shared.canRead()) add(shared to R.string.root_shared)
            ctx.getExternalFilesDir(null)?.let { add(it to R.string.root_app) }
            add(ctx.filesDir to R.string.root_app)
        }.distinctBy { it.first.absolutePath }
    }
    val listState = rememberScalingLazyListState()
    ScalingLazyColumn(Modifier.fillMaxSize(), state = listState) {
        item { ListHeader { Text(stringResource(R.string.roots_title)) } }
        items(roots) { (dir, label) ->
            Chip(
                modifier = Modifier.fillMaxWidth(),
                onClick = { onPick(dir.absolutePath) },
                icon = { Icon(Icons.Filled.Sd, null) },
                label = { Text(stringResource(label), maxLines = 1, overflow = TextOverflow.Ellipsis) },
                colors = ChipDefaults.secondaryChipColors()
            )
        }
        if (!hasAllFilesAccess() && Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            item {
                Chip(
                    modifier = Modifier.fillMaxWidth(),
                    onClick = {
                        val pkg = Uri.parse("package:${ctx.packageName}")
                        try {
                            ctx.startActivity(
                                Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION, pkg)
                                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            )
                        } catch (_: Exception) {
                            Toast.makeText(ctx, R.string.open_settings_failed, Toast.LENGTH_SHORT).show()
                        }
                    },
                    icon = { Icon(Icons.Filled.Lock, null) },
                    label = { Text(stringResource(R.string.grant_access), maxLines = 2) },
                    secondaryLabel = { Text(stringResource(R.string.grant_access_hint), maxLines = 3, fontSize = 10.sp) },
                    colors = ChipDefaults.primaryChipColors()
                )
            }
        }
    }
}

private fun iconFor(k: Kind): ImageVector = when (k) {
    Kind.FOLDER -> Icons.Filled.Folder
    Kind.IMAGE -> Icons.Filled.Image
    Kind.TEXT -> Icons.Filled.TextSnippet
    Kind.AUDIO -> Icons.Filled.Audiotrack
    Kind.VIDEO -> Icons.Filled.PlayCircle
    Kind.ARCHIVE -> Icons.Filled.FolderZip
    Kind.OTHER -> Icons.Filled.InsertDriveFile
}

@Composable
private fun FolderScreen(dir: File, refresh: Int, onOpen: (WFile) -> Unit) {
    var sort by remember { mutableStateOf(SortBy.NAME) }
    val state by produceState<List<WFile>?>(initialValue = null, dir, sort, refresh) {
        value = withContext(Dispatchers.IO) { listDir(dir, sort) }
    }
    val listState = rememberScalingLazyListState()
    val entries = state
    ScalingLazyColumn(Modifier.fillMaxSize(), state = listState) {
        item { ListHeader { Text(dir.name.ifEmpty { "/" }, maxLines = 1, overflow = TextOverflow.Ellipsis) } }
        item {
            val label = stringResource(
                when (sort) { SortBy.NAME -> R.string.sort_name; SortBy.DATE -> R.string.sort_date; SortBy.SIZE -> R.string.sort_size }
            )
            Chip(
                modifier = Modifier.fillMaxWidth(),
                onClick = { sort = sort.next() },
                icon = { Icon(Icons.Filled.Sort, null) },
                label = { Text(stringResource(R.string.sort_label, label), maxLines = 1) },
                colors = ChipDefaults.chipColors(backgroundColor = Color(0xFF1E232F))
            )
        }
        when {
            entries == null -> Unit
            entries.isEmpty() -> item {
                Text(stringResource(R.string.empty_folder), Modifier.padding(16.dp), textAlign = TextAlign.Center,
                    color = MaterialTheme.colors.onSurfaceVariant)
            }
            else -> items(entries, key = { it.path }) { f ->
                val k = f.kind()
                Chip(
                    modifier = Modifier.fillMaxWidth(),
                    onClick = { onOpen(f) },
                    icon = { Icon(iconFor(k), null, tint = if (f.isDirectory) MaterialTheme.colors.primary else MaterialTheme.colors.secondary) },
                    label = { Text(f.name, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    secondaryLabel = if (f.isDirectory) null else ({ Text(formatSize(f.size), maxLines = 1) }),
                    colors = ChipDefaults.secondaryChipColors()
                )
            }
        }
    }
}

@Composable
private fun DetailScreen(file: File, onView: (Kind) -> Unit, onDeleted: () -> Unit) {
    val ctx = LocalContext.current
    val wf = remember(file) {
        WFile(file.name, file.absolutePath, file.isDirectory, file.length(), file.lastModified(), file.extension.lowercase())
    }
    val kind = wf.kind()
    var confirming by remember { mutableStateOf(false) }
    val listState = rememberScalingLazyListState()

    ScalingLazyColumn(Modifier.fillMaxSize(), state = listState) {
        item { ListHeader { Text(wf.name, maxLines = 2, overflow = TextOverflow.Ellipsis) } }
        item { Info(stringResource(R.string.detail_size), formatSize(wf.size)) }
        item {
            Info(stringResource(R.string.detail_modified),
                DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT).format(Date(wf.modified)))
        }
        item { Info(stringResource(R.string.detail_path), wf.path) }
        if (kind == Kind.IMAGE || kind == Kind.TEXT) item {
            Chip(
                modifier = Modifier.fillMaxWidth(),
                onClick = { onView(kind) },
                icon = { Icon(Icons.Filled.Visibility, null) },
                label = { Text(stringResource(R.string.action_open)) },
                colors = ChipDefaults.primaryChipColors()
            )
        }
        item {
            Chip(
                modifier = Modifier.fillMaxWidth(),
                onClick = { confirming = true },
                icon = { Icon(Icons.Filled.Delete, null) },
                label = { Text(stringResource(R.string.action_delete)) },
                colors = ChipDefaults.chipColors(
                    backgroundColor = Color(0xFF3A1F24), contentColor = MaterialTheme.colors.error,
                    iconColor = MaterialTheme.colors.error
                )
            )
        }
    }

    Dialog(showDialog = confirming, onDismissRequest = { confirming = false }) {
        Alert(
            title = { Text(stringResource(R.string.confirm_delete, wf.name), textAlign = TextAlign.Center, maxLines = 4) },
            negativeButton = {
                Button(onClick = { confirming = false },
                    colors = ButtonDefaults.secondaryButtonColors()) { Icon(Icons.Filled.Close, stringResource(R.string.action_cancel)) }
            },
            positiveButton = {
                Button(onClick = {
                    confirming = false
                    if (file.delete()) onDeleted()
                    else Toast.makeText(ctx, R.string.delete_failed, Toast.LENGTH_SHORT).show()
                }, colors = ButtonDefaults.buttonColors(backgroundColor = MaterialTheme.colors.error)) {
                    Icon(Icons.Filled.Check, stringResource(R.string.action_delete))
                }
            }
        )
    }
}

@Composable
private fun Info(label: String, value: String) {
    Text(
        text = "$label\n$value",
        modifier = Modifier.padding(horizontal = 12.dp),
        fontSize = 12.sp,
        color = MaterialTheme.colors.onSurfaceVariant,
        maxLines = 4,
        overflow = TextOverflow.Ellipsis
    )
}

@Composable
private fun TextScreen(file: File) {
    val content by produceState<Pair<String, Boolean>?>(null, file) {
        value = withContext(Dispatchers.IO) { runCatching { readTextPreview(file) }.getOrNull() }
    }
    val listState = rememberScalingLazyListState()
    ScalingLazyColumn(Modifier.fillMaxSize(), state = listState) {
        item { ListHeader { Text(file.name, maxLines = 1, overflow = TextOverflow.Ellipsis) } }
        val c = content
        item {
            Text(
                text = when {
                    c == null -> stringResource(R.string.preview_failed)
                    c.second -> c.first + "\n" + stringResource(R.string.preview_truncated)
                    else -> c.first
                },
                fontSize = 12.sp,
                modifier = Modifier.padding(horizontal = 14.dp)
            )
        }
    }
}

@Composable
private fun ImageScreen(file: File) {
    val bmp by produceState<android.graphics.Bitmap?>(null, file) {
        value = withContext(Dispatchers.IO) { runCatching { decodeThumb(file) }.getOrNull() }
    }
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        val b = bmp
        if (b != null) {
            Image(b.asImageBitmap(), file.name, Modifier.fillMaxSize(), contentScale = ContentScale.Fit)
        } else {
            Text(stringResource(R.string.preview_failed), textAlign = TextAlign.Center)
        }
    }
}
