package com.maez.qubitexplorer.ui.components

import android.app.Activity
import android.content.Context
import android.graphics.ImageDecoder
import android.os.Build
import android.widget.MediaController
import android.widget.VideoView
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.center
import androidx.compose.ui.geometry.toRect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.toSize
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import com.maez.qubitexplorer.R
import com.maez.qubitexplorer.model.FileCategory
import com.maez.qubitexplorer.model.VfsItem
import com.maez.qubitexplorer.model.ViewerState
import com.maez.qubitexplorer.services.VfsManager
import com.maez.qubitexplorer.ui.theme.Danger
import com.maez.qubitexplorer.ui.theme.MediaAccent
import com.maez.qubitexplorer.ui.theme.MediaDanger
import com.maez.qubitexplorer.ui.theme.MediaTextMuted
import com.maez.qubitexplorer.ui.theme.Motion
import com.maez.qubitexplorer.ui.theme.TextMuted
import com.maez.qubitexplorer.ui.theme.TextPrimary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

private const val MAX_ZOOM = 6f
private const val DOUBLE_TAP_ZOOM = 2.5f
private const val MAX_IMAGE_PX = 3072

/** Visor a pantalla completa: deslizar entre fotos y videos, pellizcar o tocar dos veces para acercar. */
@Composable
fun MediaViewerScreen(
    state: ViewerState,
    vfsManager: VfsManager?,
    confirmBeforeDelete: Boolean,
    onShare: (VfsItem) -> Unit,
    onOpenExternal: (VfsItem) -> Unit,
    onShowInFolder: (VfsItem) -> Unit,
    onDelete: (VfsItem) -> Unit,
    onClose: () -> Unit
) {
    BackHandler(onBack = onClose)
    LightSystemBarIcons()

    // Al eliminar llega una lista nueva: se arma otro paginador ya ubicado en la foto que sigue
    key(state) {
        val items = state.items
        val pagerState = rememberPagerState(
            initialPage = items.indexOfFirst { it.path == state.startPath }.coerceAtLeast(0)
        ) { items.size }
        val current = items[pagerState.currentPage.coerceIn(items.indices)]
        var showControls by remember { mutableStateOf(true) }
        var isZoomed by remember { mutableStateOf(false) }
        var playingPath by remember { mutableStateOf<String?>(null) }
        var showDetails by remember { mutableStateOf(false) }
        var showDeleteConfirm by remember { mutableStateOf(false) }

        LaunchedEffect(pagerState.settledPage) {
            isZoomed = false
            if (playingPath != null && playingPath != items[pagerState.settledPage].path) {
                playingPath = null
                showControls = true
            }
        }

        Box(Modifier.fillMaxSize().background(Color.Black)) {
            HorizontalPager(
                state = pagerState,
                userScrollEnabled = !isZoomed,
                pageSpacing = 16.dp,
                key = { items[it].path },
                modifier = Modifier.fillMaxSize()
            ) { page ->
                val item = items[page]
                if (item.category == FileCategory.VIDEO) {
                    VideoPage(
                        item = item,
                        isPlaying = playingPath == item.path,
                        onPlay = { playingPath = item.path; showControls = false },
                        onStop = { playingPath = null; showControls = true },
                        onTap = { showControls = !showControls },
                        onUnsupported = { playingPath = null; showControls = true; onOpenExternal(item) }
                    )
                } else {
                    ZoomableImage(
                        item = item,
                        isCurrent = page == pagerState.settledPage,
                        onZoomChange = { isZoomed = it },
                        onTap = { showControls = !showControls }
                    )
                }
            }

            AnimatedVisibility(
                visible = showControls,
                enter = fadeIn(Motion.fade()),
                exit = fadeOut(Motion.fade()),
                modifier = Modifier.align(Alignment.TopCenter)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.75f), Color.Transparent)))
                        .statusBarsPadding()
                        .padding(start = 4.dp, end = 4.dp, bottom = 20.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onClose) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.a11y_back), tint = Color.White)
                    }
                    Column(Modifier.weight(1f)) {
                        Text(current.name, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(
                            listOf(
                                stringResource(R.string.viewer_posicion, pagerState.currentPage + 1, items.size),
                                current.dateFormatted,
                                current.sizeFormatted
                            ).joinToString(" · "),
                            color = MediaTextMuted,
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(onClick = { onOpenExternal(current) }) {
                        Icon(
                            Icons.AutoMirrored.Filled.OpenInNew,
                            contentDescription = stringResource(R.string.explorer_abrir_con_app_externa),
                            tint = Color.White
                        )
                    }
                }
            }

            AnimatedVisibility(
                visible = showControls,
                enter = fadeIn(Motion.fade()),
                exit = fadeOut(Motion.fade()),
                modifier = Modifier.align(Alignment.BottomCenter)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.8f))))
                        .navigationBarsPadding()
                        .padding(top = 24.dp, bottom = 8.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    ViewerAction(Icons.Default.Share, stringResource(R.string.explorer_compartir)) { onShare(current) }
                    ViewerAction(Icons.Default.FolderOpen, stringResource(R.string.media_preview_carpeta)) { onShowInFolder(current) }
                    ViewerAction(Icons.Default.Info, stringResource(R.string.viewer_detalles)) { showDetails = true }
                    ViewerAction(Icons.Default.Delete, stringResource(R.string.explorer_eliminar), MediaDanger) {
                        if (confirmBeforeDelete) showDeleteConfirm = true else onDelete(current)
                    }
                }
            }
        }

        if (showDetails) {
            PropertiesDialog(item = current, vfsManager = vfsManager, connection = null, onDismiss = { showDetails = false })
        }
        if (showDeleteConfirm) {
            GlassAlertDialog(
                onDismissRequest = { showDeleteConfirm = false },
                title = { Text(stringResource(R.string.explorer_confirmar_eliminacion), color = TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.Bold) },
                text = { Text(stringResource(R.string.explorer_estas_seguro_de_que_deseas, current.name), color = TextMuted, fontSize = 13.sp) },
                confirmButton = {
                    TextButton(onClick = { showDeleteConfirm = false; onDelete(current) }) {
                        Text(stringResource(R.string.explorer_eliminar), color = Danger, fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showDeleteConfirm = false }) { Text(stringResource(R.string.explorer_cancelar), color = TextMuted) }
                }
            )
        }
    }
}

/** Íconos claros en las barras del sistema mientras el fondo es negro, también con el tema claro. */
@Composable
private fun LightSystemBarIcons() {
    val view = LocalView.current
    DisposableEffect(view) {
        val window = (view.context as? Activity)?.window
        val controller = window?.let { WindowCompat.getInsetsController(it, view) }
        val statusWasLight = controller?.isAppearanceLightStatusBars ?: false
        val navigationWasLight = controller?.isAppearanceLightNavigationBars ?: false
        controller?.isAppearanceLightStatusBars = false
        controller?.isAppearanceLightNavigationBars = false
        onDispose {
            controller?.isAppearanceLightStatusBars = statusWasLight
            controller?.isAppearanceLightNavigationBars = navigationWasLight
        }
    }
}

@Composable
private fun ViewerAction(icon: ImageVector, label: String, tint: Color = Color.White, onClick: () -> Unit) {
    Column(
        modifier = Modifier.clip(RoundedCornerShape(12.dp)).clickable(onClick = onClick).padding(horizontal = 14.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(22.dp))
        Text(label, color = tint, fontSize = 11.sp, maxLines = 1)
    }
}

/** Imagen a buena resolución y ya girada según su EXIF, sin cargar en memoria fotos de 50 MP enteras. */
private suspend fun loadFullImage(context: Context, item: VfsItem): ImageBitmap? {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        val decoded = withContext(Dispatchers.IO) {
            runCatching {
                ImageDecoder.decodeBitmap(ImageDecoder.createSource(File(item.path))) { decoder, info, _ ->
                    val largest = maxOf(info.size.width, info.size.height)
                    if (largest > MAX_IMAGE_PX) {
                        val scale = MAX_IMAGE_PX.toFloat() / largest
                        decoder.setTargetSize(
                            (info.size.width * scale).toInt().coerceAtLeast(1),
                            (info.size.height * scale).toInt().coerceAtLeast(1)
                        )
                    }
                }.asImageBitmap()
            }.getOrNull()
        }
        if (decoded != null) return decoded
    }
    return ThumbnailCache.loadThumbnail(context, item, targetPx = MAX_IMAGE_PX / 2)
}

@Composable
private fun ZoomableImage(item: VfsItem, isCurrent: Boolean, onZoomChange: (Boolean) -> Unit, onTap: () -> Unit) {
    val context = LocalContext.current
    var bitmap by remember(item.path) { mutableStateOf<ImageBitmap?>(null) }
    var failed by remember(item.path) { mutableStateOf(false) }
    var scale by remember(item.path) { mutableFloatStateOf(1f) }
    var offset by remember(item.path) { mutableStateOf(Offset.Zero) }

    LaunchedEffect(item.path) {
        // Primero la miniatura, para que nunca se vea la pantalla vacía al deslizar
        bitmap = ThumbnailCache.loadThumbnail(context, item)
        val full = loadFullImage(context, item)
        if (full != null) bitmap = full
        failed = bitmap == null
    }
    LaunchedEffect(isCurrent) {
        if (!isCurrent) {
            scale = 1f
            offset = Offset.Zero
        }
    }

    fun zoomTo(target: Float, focus: Offset, pan: Offset, size: IntSize) {
        val newScale = target.coerceIn(1f, MAX_ZOOM)
        val fromCenter = focus - size.toSize().center
        val moved = (offset - fromCenter) * (newScale / scale) + fromCenter + pan
        val limit = size.toSize().toRect().bottomRight * ((newScale - 1f) / 2f)
        scale = newScale
        offset = Offset(moved.x.coerceIn(-limit.x, limit.x), moved.y.coerceIn(-limit.y, limit.y))
        onZoomChange(newScale > 1f)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(item.path) {
                detectTapGestures(
                    onTap = { onTap() },
                    onDoubleTap = { zoomTo(if (scale > 1f) 1f else DOUBLE_TAP_ZOOM, it, Offset.Zero, size) }
                )
            }
            .pointerInput(item.path) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    do {
                        val event = awaitPointerEvent()
                        // Con un dedo y sin zoom, el gesto es del paginador
                        if (scale > 1f || event.changes.count { it.pressed } > 1) {
                            val zoom = event.calculateZoom()
                            val pan = event.calculatePan()
                            if (zoom != 1f || pan != Offset.Zero) {
                                zoomTo(scale * zoom, event.calculateCentroid(useCurrent = false), pan, size)
                                event.changes.forEach { if (it.positionChanged()) it.consume() }
                            }
                        }
                    } while (event.changes.any { it.pressed })
                }
            },
        contentAlignment = Alignment.Center
    ) {
        val shown = bitmap
        when {
            shown != null -> Image(
                bitmap = shown,
                contentDescription = item.name,
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize().graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                    translationX = offset.x
                    translationY = offset.y
                }
            )
            failed -> Text(stringResource(R.string.media_preview_no_se_pudo_decodificar_la), color = MediaTextMuted, fontSize = 13.sp)
            else -> CircularProgressIndicator(color = MediaAccent)
        }
    }
}

@Composable
private fun VideoPage(
    item: VfsItem,
    isPlaying: Boolean,
    onPlay: () -> Unit,
    onStop: () -> Unit,
    onTap: () -> Unit,
    onUnsupported: () -> Unit
) {
    val context = LocalContext.current
    var poster by remember(item.path) { mutableStateOf<ImageBitmap?>(null) }
    LaunchedEffect(item.path) { poster = ThumbnailCache.loadThumbnail(context, item, targetPx = 1024) }

    Box(
        modifier = Modifier.fillMaxSize().pointerInput(item.path) { detectTapGestures(onTap = { onTap() }) },
        contentAlignment = Alignment.Center
    ) {
        if (isPlaying) {
            // Sin fillMaxSize: VideoView respeta la proporción del video si puede elegir su tamaño
            AndroidView(
                factory = { ctx ->
                    VideoView(ctx).apply {
                        setMediaController(MediaController(ctx).also { it.setAnchorView(this) })
                        setOnCompletionListener { onStop() }
                        setOnErrorListener { _, _, _ -> onUnsupported(); true }
                        setOnPreparedListener { start() }
                        setVideoPath(item.path)
                        requestFocus()
                    }
                },
                onRelease = { it.stopPlayback() },
                modifier = Modifier.navigationBarsPadding()
            )
        } else {
            poster?.let { Image(it, contentDescription = item.name, contentScale = ContentScale.Fit, modifier = Modifier.fillMaxSize()) }
            Box(
                modifier = Modifier.size(72.dp).clip(CircleShape).background(Color.Black.copy(alpha = 0.55f)).clickable(onClick = onPlay),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.PlayArrow, contentDescription = stringResource(R.string.gallery_reproducir), tint = Color.White, modifier = Modifier.size(42.dp))
            }
        }
    }
}
