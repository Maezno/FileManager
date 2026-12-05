package com.maez.qubitexplorer.wear

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.runtime.collectAsState
import androidx.compose.material.icons.filled.InsertDriveFile
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import androidx.wear.compose.foundation.lazy.ScalingLazyColumn
import androidx.wear.compose.foundation.lazy.items
import androidx.wear.compose.material.Chip
import androidx.wear.compose.material.ChipDefaults
import androidx.wear.compose.material.Colors
import androidx.wear.compose.material.Icon
import androidx.wear.compose.material.ListHeader
import androidx.wear.compose.material.MaterialTheme
import androidx.wear.compose.material.Scaffold
import androidx.wear.compose.material.Text
import androidx.wear.compose.material.TimeText
import androidx.wear.compose.material.Vignette
import androidx.wear.compose.material.VignettePosition
import com.google.android.gms.wearable.Node
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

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

/**
 * App del reloj: el explorador está en el teléfono. Aquí solo se ve el estado del enlace,
 * se da acceso a los archivos y se envían al teléfono los archivos recientes.
 */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { MaterialTheme(colors = QubitColors) { WearApp() } }
        // Bluetooth y fotos/videos/audio se piden desde la app, sin adb
        Permissions.missing(this).takeIf { it.isNotEmpty() }?.let { permissionLauncher.launch(it) }
    }

    private val permissionLauncher =
        registerForActivityResult(androidx.activity.result.contract.ActivityResultContracts.RequestMultiplePermissions()) {
            BtServer.start(this)
            PermissionEvents.changed.value++
        }

    // El enlace Bluetooth viven mientras la app está a la vista; la pantalla no se apaga
    override fun onStart() {
        super.onStart()
        BtServer.start(this)
        window.addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
    }

    override fun onStop() {
        window.clearFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        BtServer.stop()
        super.onStop()
    }

    fun requestMedia() = permissionLauncher.launch(Permissions.media)
    fun requestBluetooth() = permissionLauncher.launch(Permissions.bluetooth)
}

/** Avisa a la UI que cambiaron los permisos concedidos. */
object PermissionEvents {
    val changed = kotlinx.coroutines.flow.MutableStateFlow(0)
}

@Composable
fun WearApp() {
    var sending by remember { mutableStateOf(false) }
    BackHandler(enabled = sending) { sending = false }

    Scaffold(
        timeText = { TimeText() },
        vignette = { Vignette(vignettePosition = VignettePosition.TopAndBottom) },
    ) {
        if (sending) RecentScreen(onDone = { sending = false })
        else HomeScreen(onSend = { sending = true })
    }
}

@Composable
private fun HomeScreen(onSend: () -> Unit) {
    val ctx = LocalContext.current
    var phone by remember { mutableStateOf<Node?>(null) }
    var checked by remember { mutableStateOf(false) }
    var allFiles by remember { mutableStateOf(WatchStorage.hasAllFilesAccess() || Permissions.hasMedia(ctx)) }
    val permTick by PermissionEvents.changed.collectAsState()
    LaunchedEffect(permTick) { allFiles = WatchStorage.hasAllFilesAccess() || Permissions.hasMedia(ctx) }
    var space by remember { mutableStateOf(0L to 0L) }
    var tick by remember { mutableStateOf(0) }

    // Al volver de Ajustes se refleja el permiso recién concedido
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(tick) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            allFiles = WatchStorage.hasAllFilesAccess() || Permissions.hasMedia(ctx)
            space = withContext(Dispatchers.IO) {
                WatchStorage.freeAndTotal(WatchStorage.roots(ctx).first().second)
            }
            phone = PhoneLink.phone(ctx)
            checked = true
        }
    }

    ScalingLazyColumn(Modifier.fillMaxWidth()) {
        item { ListHeader { Text(stringResource(R.string.app_name)) } }
        item {
            val label = when {
                !checked -> stringResource(R.string.status_checking)
                phone != null -> stringResource(R.string.status_connected, phone!!.displayName)
                else -> stringResource(R.string.status_no_phone)
            }
            InfoChip(Icons.Filled.PhoneAndroid, label,
                stringResource(if (phone != null) R.string.status_connected_hint else R.string.status_no_phone_hint)
            ) { checked = false; tick++ }
        }
        item {
            val pin by PinGuard.pin.collectAsState()
            LaunchedEffect(Unit) { withContext(Dispatchers.IO) { PinGuard.load(ctx) } }
            InfoChip(Icons.Filled.Lock, stringResource(R.string.pin_label, pin),
                stringResource(R.string.pin_hint)) {}
        }
        item {
            InfoChip(Icons.Filled.Refresh, stringResource(R.string.pin_change),
                stringResource(R.string.pin_change_hint)) { PinGuard.regenerate(ctx) }
        }
        item {
            val bt by BtServer.running.collectAsState()
            InfoChip(Icons.Filled.Bluetooth, stringResource(if (bt) R.string.bt_on else R.string.bt_off), null) {
                (ctx as? MainActivity)?.let { a ->
                    if (Permissions.hasBluetooth(a)) BtServer.start(a)
                    else a.requestBluetooth()
                }
            }
        }
        item {
            val (free, total) = space
            InfoChip(Icons.Filled.Storage, stringResource(R.string.storage_free, formatSize(free)),
                if (total > 0) stringResource(R.string.storage_total, formatSize(total)) else null) {}
        }
        if (!allFiles) item {
            InfoChip(Icons.Filled.Lock, stringResource(R.string.grant_access), stringResource(R.string.grant_access_hint)) {
                val pkg = Uri.parse("package:${ctx.packageName}")
                val opened = runCatching {
                    ctx.startActivity(Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION, pkg))
                }.isSuccess
                // Sin pantalla de "todos los archivos" (p. ej. Galaxy Watch): fotos, videos y audio
                if (!opened) (ctx as? MainActivity)?.requestMedia()
                    ?: Toast.makeText(ctx, R.string.open_settings_failed, Toast.LENGTH_SHORT).show()
            }
        }
        item {
            Chip(
                modifier = Modifier.fillMaxWidth(),
                onClick = onSend,
                enabled = phone != null,
                icon = { Icon(Icons.Filled.Send, null) },
                label = { Text(stringResource(R.string.send_to_phone), maxLines = 2) },
                colors = ChipDefaults.primaryChipColors()
            )
        }
    }
}

@Composable
private fun RecentScreen(onDone: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var files by remember { mutableStateOf<List<File>?>(null) }
    var busy by remember { mutableStateOf<String?>(null) }
    var progress by remember { mutableStateOf(0f) }

    LaunchedEffect(Unit) { files = withContext(Dispatchers.IO) { WatchStorage.recentFiles(ctx) } }

    ScalingLazyColumn(Modifier.fillMaxWidth()) {
        item { ListHeader { Text(stringResource(R.string.recent_title)) } }
        val list = files
        when {
            list == null -> item { Text(stringResource(R.string.status_checking), textAlign = TextAlign.Center) }
            list.isEmpty() -> item {
                Text(stringResource(R.string.recent_empty), Modifier.padding(12.dp), textAlign = TextAlign.Center,
                    color = MaterialTheme.colors.onSurfaceVariant, fontSize = 13.sp)
            }
            else -> items(list, key = { it.path }) { f ->
                val isBusy = busy == f.path
                Chip(
                    modifier = Modifier.fillMaxWidth(),
                    enabled = busy == null,
                    onClick = {
                        busy = f.path; progress = 0f
                        scope.launch {
                            val node = PhoneLink.phone(ctx)
                            val ok = node != null && runCatching {
                                PhoneLink.send(ctx, node, f) { progress = it }
                            }.getOrDefault(false)
                            busy = null
                            Toast.makeText(ctx, if (ok) R.string.sent_ok else R.string.sent_failed, Toast.LENGTH_SHORT).show()
                        }
                    },
                    icon = { Icon(Icons.Filled.InsertDriveFile, null) },
                    label = { Text(f.name, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    secondaryLabel = {
                        Text(if (isBusy) stringResource(R.string.sending, (progress * 100).toInt()) else formatSize(f.length()))
                    },
                    colors = ChipDefaults.secondaryChipColors()
                )
            }
        }
        item {
            Chip(modifier = Modifier.fillMaxWidth(), onClick = onDone, enabled = busy == null,
                icon = { Icon(Icons.AutoMirrored.Filled.ArrowBack, null) },
                label = { Text(stringResource(R.string.action_back)) },
                colors = ChipDefaults.childChipColors())
        }
    }
}

@Composable
private fun InfoChip(icon: ImageVector, label: String, secondary: String?, onClick: () -> Unit) {
    Chip(
        modifier = Modifier.fillMaxWidth(),
        onClick = onClick,
        icon = { Icon(icon, null) },
        label = { Text(label, maxLines = 2, overflow = TextOverflow.Ellipsis) },
        secondaryLabel = secondary?.let { { Text(it, maxLines = 3, fontSize = 11.sp) } },
        colors = ChipDefaults.secondaryChipColors()
    )
}
