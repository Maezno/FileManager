package com.maez.qubitexplorer.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Lan
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Screenshot
import androidx.compose.material.icons.filled.SdCard
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Usb
import androidx.compose.material.icons.filled.Watch
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.maez.qubitexplorer.R
import com.maez.qubitexplorer.model.ClipboardState
import com.maez.qubitexplorer.model.FolderShortcut
import com.maez.qubitexplorer.model.GalleryMedia
import com.maez.qubitexplorer.model.NetworkConnection
import com.maez.qubitexplorer.model.ShortcutKind
import com.maez.qubitexplorer.model.VfsItem
import com.maez.qubitexplorer.model.formatBytes
import com.maez.qubitexplorer.services.ExternalVolume
import com.maez.qubitexplorer.services.WatchNode
import com.maez.qubitexplorer.ui.components.FileThumbnailBox
import com.maez.qubitexplorer.ui.components.GalleryThumbnail
import com.maez.qubitexplorer.ui.components.folderLabel
import com.maez.qubitexplorer.ui.components.GlassSurface
import com.maez.qubitexplorer.ui.components.IconBubble
import com.maez.qubitexplorer.ui.components.PrimaryButton
import com.maez.qubitexplorer.ui.theme.Aqua
import com.maez.qubitexplorer.ui.theme.BgElevated
import com.maez.qubitexplorer.ui.theme.GlassBorder
import com.maez.qubitexplorer.ui.theme.GlassButtonShape
import com.maez.qubitexplorer.ui.theme.GlassCardShape
import com.maez.qubitexplorer.ui.theme.GlassChipShape
import com.maez.qubitexplorer.ui.theme.QubitExplorerTheme
import com.maez.qubitexplorer.ui.theme.TextMuted
import com.maez.qubitexplorer.ui.theme.TextPrimary
import com.maez.qubitexplorer.ui.theme.Violet
import com.maez.qubitexplorer.ui.theme.WarningAmber
import com.maez.qubitexplorer.viewmodel.MainViewModel

private const val SHORTCUT_COLUMNS = 4
private const val MOSAIC_SIZE = 5

@Composable
fun HomeScreen(
    viewModel: MainViewModel,
    hasAllFilesAccess: Boolean,
    onRequestStoragePermissions: () -> Unit
) {
    val shortcuts by viewModel.folderShortcuts.collectAsState()
    val media by viewModel.galleryMedia.collectAsState()
    val isGalleryLoading by viewModel.isGalleryLoading.collectAsState()
    val recentFiles by viewModel.recentFiles.collectAsState()
    val totalBytes by viewModel.localTotalBytes.collectAsState()
    val freeBytes by viewModel.localFreeBytes.collectAsState()
    val volumes by viewModel.storageVolumes.collectAsState()
    val connections by viewModel.savedConnections.collectAsState()
    val watches by viewModel.watches.collectAsState()
    val clipboard by viewModel.clipboard.collectAsState()

    LaunchedEffect(Unit) {
        viewModel.refreshHome()
        viewModel.refreshWatches()
    }

    HomeScreenContent(
        hasAllFilesAccess = hasAllFilesAccess,
        shortcuts = shortcuts,
        media = media,
        isGalleryLoading = isGalleryLoading,
        recentFiles = recentFiles,
        totalBytes = totalBytes,
        freeBytes = freeBytes,
        volumes = volumes,
        connections = connections,
        watches = watches,
        clipboard = clipboard,
        onRequestStoragePermissions = onRequestStoragePermissions,
        onSearch = { viewModel.searchFromHome() },
        onOpenFolder = { viewModel.openQuickLocalFolder(it) },
        onOpenGallery = { viewModel.openGallery() },
        onOpenMedia = { viewModel.openViewer(media.map { m -> m.file }, it.file) },
        onOpenVolume = { viewModel.openVolume(it) },
        onOpenConnection = { viewModel.connectAndBrowseNetwork(it) },
        onOpenWatch = { viewModel.openWatch(it) },
        onOpenFile = { viewModel.openFile(it) },
        onClearClipboard = { viewModel.clearClipboard() }
    )
}

@Composable
fun HomeScreenContent(
    hasAllFilesAccess: Boolean,
    shortcuts: List<FolderShortcut>,
    media: List<GalleryMedia>,
    isGalleryLoading: Boolean,
    recentFiles: List<VfsItem>,
    totalBytes: Long,
    freeBytes: Long,
    volumes: List<ExternalVolume> = emptyList(),
    connections: List<NetworkConnection> = emptyList(),
    watches: List<WatchNode> = emptyList(),
    clipboard: ClipboardState = ClipboardState(),
    onRequestStoragePermissions: () -> Unit = {},
    onSearch: () -> Unit = {},
    onOpenFolder: (String?) -> Unit = {},
    onOpenGallery: () -> Unit = {},
    onOpenMedia: (GalleryMedia) -> Unit = {},
    onOpenVolume: (ExternalVolume) -> Unit = {},
    onOpenConnection: (NetworkConnection) -> Unit = {},
    onOpenWatch: (WatchNode) -> Unit = {},
    onOpenFile: (VfsItem) -> Unit = {},
    onClearClipboard: () -> Unit = {}
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        if (!hasAllFilesAccess) {
            item(key = "permission") { PermissionCard(onRequestStoragePermissions) }
        }
        if (clipboard.items.isNotEmpty()) {
            item(key = "clipboard") { ClipboardCard(clipboard, onClearClipboard) }
        }
        item(key = "search") { SearchPill(onSearch) }
        item(key = "folders") {
            HomeSectionBlock(stringResource(R.string.home_carpetas)) {
                ShortcutGrid(shortcuts, onOpenFolder)
            }
        }
        item(key = "gallery") {
            HomeSectionBlock(
                title = stringResource(R.string.home_fotos_y_videos),
                action = stringResource(R.string.home_ver_galeria).takeIf { media.isNotEmpty() },
                onAction = onOpenGallery
            ) {
                if (media.isNotEmpty()) {
                    MediaMosaic(media, onOpenMedia, onOpenGallery)
                } else if (!isGalleryLoading) {
                    Text(stringResource(R.string.home_sin_fotos), color = TextMuted, fontSize = 13.sp)
                } else {
                    Spacer(Modifier.height(MOSAIC_HEIGHT))
                }
            }
        }
        item(key = "places") {
            HomeSectionBlock(stringResource(R.string.home_ubicaciones)) {
                GlassSurface(modifier = Modifier.fillMaxWidth()) {
                    Column {
                        InternalStorageRow(totalBytes, freeBytes) { onOpenFolder(null) }
                        volumes.forEach { volume ->
                            PlaceRow(
                                icon = if (volume.isUsb) Icons.Default.Usb else Icons.Default.SdCard,
                                title = volume.label,
                                detail = stringResource(if (volume.isUsb) R.string.home_volumen_usb else R.string.home_volumen_sd),
                                onClick = { onOpenVolume(volume) }
                            )
                        }
                        watches.forEach { watch ->
                            PlaceRow(Icons.Default.Watch, watch.name, stringResource(R.string.home_reloj)) { onOpenWatch(watch) }
                        }
                        connections.forEach { conn ->
                            PlaceRow(Icons.Default.Lan, conn.name, conn.displayAddress) { onOpenConnection(conn) }
                        }
                    }
                }
            }
        }
        if (recentFiles.isNotEmpty()) {
            item(key = "recent") {
                HomeSectionBlock(stringResource(R.string.home_recientes)) {
                    GlassSurface(modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(vertical = 4.dp)) {
                            recentFiles.forEach { file -> RecentFileRow(file) { onOpenFile(file) } }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeSectionBlock(
    title: String,
    action: String? = null,
    onAction: () -> Unit = {},
    content: @Composable () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(Modifier.fillMaxWidth().height(28.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(title, color = TextPrimary, fontSize = 17.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            if (action != null) {
                TextButton(onClick = onAction, contentPadding = PaddingValues(start = 12.dp)) {
                    Text(action, color = Violet, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = Violet, modifier = Modifier.size(18.dp))
                }
            }
        }
        content()
    }
}

@Composable
private fun SearchPill(onClick: () -> Unit) {
    GlassSurface(shape = GlassButtonShape, modifier = Modifier.fillMaxWidth().clip(GlassButtonShape).clickable(onClick = onClick)) {
        Row(Modifier.height(52.dp).padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.Search, contentDescription = null, tint = Aqua, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(12.dp))
            Text(stringResource(R.string.home_buscar), color = TextMuted, fontSize = 15.sp)
        }
    }
}

internal fun ShortcutKind.style(): Pair<ImageVector, Color> = when (this) {
    ShortcutKind.DOWNLOADS -> Icons.Default.Download to Color(0xFF3B82F6)
    ShortcutKind.CAMERA -> Icons.Default.CameraAlt to Color(0xFFE0457B)
    ShortcutKind.PICTURES -> Icons.Default.Image to Color(0xFF2FA866)
    ShortcutKind.VIDEOS -> Icons.Default.Movie to Color(0xFF9B4DE0)
    ShortcutKind.DOCUMENTS -> Icons.Default.Description to Color(0xFFE8711C)
    ShortcutKind.MUSIC -> Icons.Default.MusicNote to Color(0xFF0F9DA8)
    ShortcutKind.SCREENSHOTS -> Icons.Default.Screenshot to Color(0xFF5B5BD6)
    ShortcutKind.WHATSAPP -> Icons.AutoMirrored.Filled.Chat to Color(0xFF1E9E5A)
}

@Composable
private fun ShortcutGrid(shortcuts: List<FolderShortcut>, onOpen: (String) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        shortcuts.chunked(SHORTCUT_COLUMNS).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { shortcut ->
                    val (icon, color) = shortcut.kind.style()
                    GlassSurface(
                        modifier = Modifier
                            .weight(1f)
                            .clip(GlassCardShape)
                            .clickable { onOpen(shortcut.subFolder) }
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 2.dp, vertical = 12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            IconBubble(icon = icon, tint = color, size = 40.dp)
                            Spacer(Modifier.height(8.dp))
                            Text(
                                stringResource(shortcut.kind.labelRes),
                                color = TextPrimary,
                                // Sin espaciado: "Documentos" tiene que entrar también con la letra del sistema agrandada
                                fontSize = 11.sp,
                                letterSpacing = 0.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text("${shortcut.itemCount}", color = TextMuted, fontSize = 11.sp, maxLines = 1)
                        }
                    }
                }
                repeat(SHORTCUT_COLUMNS - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

private val MOSAIC_HEIGHT = 220.dp

/** Lo más nuevo en grande y cuatro más al lado; el último resume cuántas quedan y abre la galería. */
@Composable
private fun MediaMosaic(media: List<GalleryMedia>, onOpen: (GalleryMedia) -> Unit, onOpenAll: () -> Unit) {
    val shown = media.take(MOSAIC_SIZE)
    val remaining = media.size - shown.size
    Row(
        modifier = Modifier.fillMaxWidth().height(MOSAIC_HEIGHT).clip(GlassCardShape),
        horizontalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        GalleryThumbnail(shown.first(), 512, Modifier.weight(1f).fillMaxHeight().clickable { onOpen(shown.first()) })
        if (shown.size > 1) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                shown.drop(1).chunked(2).forEach { row ->
                    Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                        row.forEach { item ->
                            val isSummary = remaining > 0 && item == shown.last()
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .clickable { if (isSummary) onOpenAll() else onOpen(item) },
                                contentAlignment = Alignment.Center
                            ) {
                                GalleryThumbnail(item, 320, Modifier.fillMaxSize(), showDuration = !isSummary)
                                if (isSummary) {
                                    Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.55f)))
                                    Text("+$remaining", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun InternalStorageRow(totalBytes: Long, freeBytes: Long, onClick: () -> Unit) {
    val used = if (totalBytes > 0L) (totalBytes - freeBytes).toFloat() / totalBytes else 0f
    Column(Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 14.dp, vertical = 12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconBubble(icon = Icons.Default.PhoneAndroid, tint = Aqua, size = 38.dp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.storage_internal), color = TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                if (totalBytes > 0L) {
                    Text(
                        stringResource(R.string.home_libres, formatBytes(freeBytes), formatBytes(totalBytes)),
                        color = TextMuted,
                        fontSize = 12.sp
                    )
                }
            }
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = TextMuted)
        }
        Spacer(Modifier.height(10.dp))
        Box(Modifier.fillMaxWidth().height(6.dp).clip(CircleShape).background(BgElevated)) {
            Box(
                Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(used.coerceIn(0f, 1f))
                    .clip(CircleShape)
                    .background(if (used > 0.9f) WarningAmber else Violet)
            )
        }
    }
}

@Composable
private fun PlaceRow(icon: ImageVector, title: String, detail: String, onClick: () -> Unit) {
    Column {
        Box(Modifier.fillMaxWidth().height(1.dp).background(GlassBorder))
        Row(
            modifier = Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconBubble(icon = icon, tint = Violet, size = 38.dp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(title, color = TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(detail, color = TextMuted, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = TextMuted)
        }
    }
}

@Composable
private fun RecentFileRow(file: VfsItem, onClick: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        FileThumbnailBox(item = file, cornerRadius = 10.dp, showBadge = false, modifier = Modifier.size(40.dp))
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(file.name, color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                "${file.sizeFormatted} · ${folderLabel(file.parentPath)}",
                color = TextMuted,
                fontSize = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun PermissionCard(onRequest: () -> Unit) {
    GlassSurface(borderColor = WarningAmber, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconBubble(icon = Icons.Default.Security, tint = WarningAmber)
                Spacer(Modifier.width(12.dp))
                Column {
                    Text(stringResource(R.string.home_permiso_titulo), color = TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                    Text(stringResource(R.string.home_permiso_texto), color = TextMuted, fontSize = 13.sp, lineHeight = 17.sp)
                }
            }
            PrimaryButton(
                text = stringResource(R.string.main_activity_dar_permiso),
                icon = Icons.Default.Security,
                onClick = onRequest,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun ClipboardCard(clipboard: ClipboardState, onClear: () -> Unit) {
    val summary = clipboard.items.singleOrNull()?.name ?: pluralStringResource(R.plurals.explorer_elementos, clipboard.items.size, clipboard.items.size)
    GlassSurface(shape = GlassChipShape, borderColor = Aqua, modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.padding(start = 14.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.ContentPaste, contentDescription = null, tint = Aqua, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(10.dp))
            Text(
                stringResource(R.string.home_portapapeles, summary),
                color = TextPrimary,
                fontSize = 13.sp,
                lineHeight = 17.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = onClear) {
                Icon(Icons.Default.Close, contentDescription = stringResource(R.string.explorer_cancelar), tint = TextMuted, modifier = Modifier.size(18.dp))
            }
        }
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF0D0F14, heightDp = 1100)
@Composable
fun HomeScreenPreview() {
    val now = System.currentTimeMillis()
    fun file(name: String, folder: String) = VfsItem(
        path = "/storage/emulated/0/$folder/$name",
        name = name,
        parentPath = "/storage/emulated/0/$folder",
        isDirectory = false,
        sizeBytes = 2_400_000,
        lastModified = now
    )
    QubitExplorerTheme {
        HomeScreenContent(
            hasAllFilesAccess = true,
            shortcuts = ShortcutKind.entries.mapIndexed { i, kind -> FolderShortcut(kind, kind.subFolders.first(), 12 * (i + 1)) },
            media = List(40) { GalleryMedia(it.toLong(), file("IMG_$it.jpg", "DCIM/Camera"), now) },
            isGalleryLoading = false,
            recentFiles = listOf(file("Factura.pdf", "Download"), file("Notas.txt", "Documents")),
            totalBytes = 256_000_000_000,
            freeBytes = 91_000_000_000
        )
    }
}
