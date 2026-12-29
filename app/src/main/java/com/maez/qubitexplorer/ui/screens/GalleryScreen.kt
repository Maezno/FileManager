package com.maez.qubitexplorer.ui.screens

import android.text.format.DateFormat
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.maez.qubitexplorer.R
import com.maez.qubitexplorer.model.GalleryAlbum
import com.maez.qubitexplorer.model.GalleryMedia
import com.maez.qubitexplorer.model.JustifiedCell
import com.maez.qubitexplorer.model.VfsItem
import com.maez.qubitexplorer.model.toAlbums
import com.maez.qubitexplorer.model.toJustifiedCells
import com.maez.qubitexplorer.model.toSections
import com.maez.qubitexplorer.ui.components.DragSelection
import com.maez.qubitexplorer.ui.components.EmptyState
import com.maez.qubitexplorer.ui.components.GalleryThumbnail
import com.maez.qubitexplorer.ui.components.folderLabel
import com.maez.qubitexplorer.ui.components.GlassAlertDialog
import com.maez.qubitexplorer.ui.components.SegmentedTabs
import com.maez.qubitexplorer.ui.components.dragToSelect
import com.maez.qubitexplorer.ui.theme.Aqua
import com.maez.qubitexplorer.ui.theme.Danger
import com.maez.qubitexplorer.ui.theme.GlassCardShape
import com.maez.qubitexplorer.ui.theme.Motion
import com.maez.qubitexplorer.ui.theme.OnAccent
import com.maez.qubitexplorer.ui.theme.TextMuted
import com.maez.qubitexplorer.ui.theme.TextPrimary
import com.maez.qubitexplorer.ui.theme.Violet
import com.maez.qubitexplorer.viewmodel.MainViewModel
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt

private const val TAB_PHOTOS = 1
private const val TAB_VIDEOS = 2
private const val TAB_ALBUMS = 3

/** El nivel más cercano muestra cada foto en su proporción real, en filas; los demás, miniaturas cuadradas. */
private const val JUSTIFIED_LEVEL = 2
private const val MAX_COLUMNS = 6
private const val DEFAULT_COLUMNS = 3

/** Espacios en que se divide una fila con proporciones reales, y el alto que se busca para ella. */
private const val JUSTIFIED_SLOTS = 240
private val JUSTIFIED_ROW_HEIGHT = 150.dp

private val GRID_GAP = 3.dp

/** Desde esta cantidad de columnas se agrupa por mes: por día quedarían filas casi vacías. */
private const val MONTH_COLUMNS = 5

@Composable
fun GalleryScreen(viewModel: MainViewModel) {
    val media by viewModel.galleryMedia.collectAsState()
    val isLoading by viewModel.isGalleryLoading.collectAsState()
    val albumPath by viewModel.galleryAlbum.collectAsState()
    val selectedPaths by viewModel.selectedPaths.collectAsState()
    val confirmBeforeDelete by viewModel.confirmBeforeDelete.collectAsState()

    GalleryScreenContent(
        media = media,
        isLoading = isLoading,
        albumPath = albumPath,
        selectedPaths = selectedPaths,
        confirmBeforeDelete = confirmBeforeDelete,
        onBack = { viewModel.navigateUp() },
        onOpenAlbum = { viewModel.openGalleryAlbum(it.path) },
        onOpenMedia = { item, shown -> viewModel.openViewer(shown.map { it.file }, item.file) },
        onToggle = { viewModel.toggleSelection(it) },
        onToggleGroup = { viewModel.toggleGroupSelection(it) },
        onClearSelection = { viewModel.clearSelection() },
        onShare = { viewModel.shareSelectedItems() },
        onCopy = { viewModel.copySelectedToClipboard(isMove = false); viewModel.goHome() },
        onMove = { viewModel.copySelectedToClipboard(isMove = true); viewModel.goHome() },
        onDelete = { viewModel.deleteSelectedItems() }
    )
}

@Composable
fun GalleryScreenContent(
    media: List<GalleryMedia>,
    isLoading: Boolean,
    albumPath: String?,
    selectedPaths: Set<String>,
    confirmBeforeDelete: Boolean = true,
    onBack: () -> Unit = {},
    onOpenAlbum: (GalleryAlbum) -> Unit = {},
    onOpenMedia: (GalleryMedia, List<GalleryMedia>) -> Unit = { _, _ -> },
    onToggle: (VfsItem) -> Unit = {},
    onToggleGroup: (List<VfsItem>) -> Unit = {},
    onClearSelection: () -> Unit = {},
    onShare: () -> Unit = {},
    onCopy: () -> Unit = {},
    onMove: () -> Unit = {},
    onDelete: () -> Unit = {}
) {
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var columns by rememberSaveable { mutableIntStateOf(DEFAULT_COLUMNS) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    val gridState = rememberLazyGridState()
    val albumsState = rememberLazyGridState()

    val shown = remember(media, albumPath, tab) {
        when {
            albumPath != null -> media.filter { it.file.parentPath == albumPath }
            tab == TAB_PHOTOS -> media.filter { !it.isVideo }
            tab == TAB_VIDEOS -> media.filter { it.isVideo }
            else -> media
        }
    }
    val albums = remember(media) { media.toAlbums() }
    val showAlbums = albumPath == null && tab == TAB_ALBUMS
    val itemCount = if (showAlbums) albums.size else shown.size

    Column(Modifier.fillMaxSize()) {
        if (selectedPaths.isNotEmpty()) {
            GallerySelectionBar(
                count = selectedPaths.size,
                onClear = onClearSelection,
                onShare = onShare,
                onCopy = onCopy,
                onMove = onMove,
                onDelete = { if (confirmBeforeDelete) showDeleteConfirm = true else onDelete() }
            )
        } else {
            Row(Modifier.fillMaxWidth().height(56.dp).padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.a11y_back), tint = TextPrimary)
                }
                Column {
                    Text(
                        albumPath?.let { folderLabel(it) } ?: stringResource(R.string.gallery_titulo),
                        color = TextPrimary,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        pluralStringResource(R.plurals.explorer_elementos, itemCount, itemCount),
                        color = TextMuted,
                        fontSize = 12.sp
                    )
                }
            }
        }

        if (albumPath == null) {
            SegmentedTabs(
                options = listOf(R.string.gallery_todo, R.string.gallery_fotos, R.string.gallery_videos, R.string.gallery_albumes)
                    .map { stringResource(it) to null },
                selectedIndex = tab,
                onSelect = { tab = it; onClearSelection() },
                modifier = Modifier.padding(horizontal = 16.dp)
            )
            Spacer(Modifier.height(8.dp))
        }

        when {
            isLoading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = Aqua, strokeWidth = 3.dp)
            }
            shown.isEmpty() -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                EmptyState(
                    icon = Icons.Default.PhotoLibrary,
                    title = stringResource(R.string.gallery_vacia_titulo),
                    message = stringResource(R.string.gallery_vacia_texto)
                )
            }
            showAlbums -> AlbumsGrid(albums, albumsState, onOpenAlbum)
            else -> MediaGrid(
                media = shown,
                // Cada álbum empieza desde arriba; al volver, la vista general sigue donde estaba
                state = if (albumPath == null) gridState else remember(albumPath) { LazyGridState() },
                columns = columns,
                onColumnsChange = { columns = it },
                selectedPaths = selectedPaths,
                onOpen = { onOpenMedia(it, shown) },
                onToggle = onToggle,
                onToggleGroup = onToggleGroup
            )
        }
    }

    if (showDeleteConfirm) {
        GlassAlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text(stringResource(R.string.explorer_eliminar_elementos_seleccionados), color = TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.Bold) },
            text = { Text(stringResource(R.string.explorer_estas_seguro_de_que_deseas_2, selectedPaths.size), color = TextMuted, fontSize = 13.sp) },
            confirmButton = {
                TextButton(onClick = { showDeleteConfirm = false; onDelete() }) {
                    Text(stringResource(R.string.explorer_eliminar_elementos, selectedPaths.size), color = Danger, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text(stringResource(R.string.explorer_cancelar), color = TextMuted) }
            }
        )
    }
}

@Composable
private fun GallerySelectionBar(
    count: Int,
    onClear: () -> Unit,
    onShare: () -> Unit,
    onCopy: () -> Unit,
    onMove: () -> Unit,
    onDelete: () -> Unit
) {
    @Composable
    fun Action(icon: ImageVector, label: Int, tint: Color = TextPrimary, onClick: () -> Unit) {
        IconButton(onClick = onClick) { Icon(icon, contentDescription = stringResource(label), tint = tint, modifier = Modifier.size(22.dp)) }
    }
    Row(Modifier.fillMaxWidth().height(56.dp).padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Action(Icons.Default.Close, R.string.explorer_cancelar_seleccion, onClick = onClear)
        Text(
            stringResource(R.string.explorer_sel, count),
            color = Violet,
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            modifier = Modifier.weight(1f)
        )
        Action(Icons.Default.Share, R.string.explorer_compartir, onClick = onShare)
        Action(Icons.Default.ContentCopy, R.string.explorer_copiar, onClick = onCopy)
        Action(Icons.Default.ContentCut, R.string.explorer_mover, onClick = onMove)
        Action(Icons.Default.Delete, R.string.explorer_eliminar, Danger, onDelete)
    }
}

@Composable
private fun AlbumsGrid(albums: List<GalleryAlbum>, state: LazyGridState, onOpen: (GalleryAlbum) -> Unit) {
    LazyVerticalGrid(
        columns = GridCells.Adaptive(150.dp),
        state = state,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        items(albums, key = { it.path }) { album ->
            Column(Modifier.clip(GlassCardShape).clickable { onOpen(album) }) {
                GalleryThumbnail(album.cover, 512, Modifier.fillMaxWidth().aspectRatio(1f).clip(GlassCardShape), showDuration = false)
                Spacer(Modifier.height(8.dp))
                Text(folderLabel(album.path), color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text("${album.count}", color = TextMuted, fontSize = 12.sp)
            }
        }
    }
}

private sealed interface GridEntry {
    val date: LocalDate

    data class Header(override val date: LocalDate, val files: List<VfsItem>) : GridEntry
    /** [cell] solo está en el nivel con proporciones reales. */
    data class Item(override val date: LocalDate, val media: GalleryMedia, val cell: JustifiedCell? = null) : GridEntry
}

@Composable
private fun MediaGrid(
    media: List<GalleryMedia>,
    state: LazyGridState,
    columns: Int,
    onColumnsChange: (Int) -> Unit,
    selectedPaths: Set<String>,
    onOpen: (GalleryMedia) -> Unit,
    onToggle: (VfsItem) -> Unit,
    onToggleGroup: (List<VfsItem>) -> Unit
) {
    val byMonth = columns >= MONTH_COLUMNS
    val isJustified = columns == JUSTIFIED_LEVEL
    val byPath = remember(media) { media.associateBy { it.file.path } }
    val currentMedia by rememberUpdatedState(media)
    val currentByPath by rememberUpdatedState(byPath)
    val currentSelection by rememberUpdatedState(selectedPaths)
    val currentColumns by rememberUpdatedState(columns)
    val dragSelection = remember { DragSelection() }
    val isSelecting = selectedPaths.isNotEmpty()

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val gridWidth = maxWidth
        val entries = remember(media, byMonth, isJustified, gridWidth) {
            media.toSections(byMonth).flatMap { section ->
                val items = if (isJustified) {
                    section.media.toJustifiedCells(gridWidth / JUSTIFIED_ROW_HEIGHT, JUSTIFIED_SLOTS)
                        .map { GridEntry.Item(section.date, it.media, it) }
                } else {
                    section.media.map { GridEntry.Item(section.date, it) }
                }
                listOf(GridEntry.Header(section.date, section.media.map { it.file })) + items
            }
        }
        LazyVerticalGrid(
            columns = GridCells.Fixed(if (isJustified) JUSTIFIED_SLOTS else columns),
            state = state,
            modifier = Modifier
                .fillMaxSize()
                .pinchColumns { step -> onColumnsChange((currentColumns + step).coerceIn(JUSTIFIED_LEVEL, MAX_COLUMNS)) }
                .dragToSelect(
                    scrollState = state,
                    keyAt = { offset ->
                        state.layoutInfo.visibleItemsInfo.firstOrNull {
                            offset.x >= it.offset.x && offset.x <= it.offset.x + it.size.width &&
                                offset.y >= it.offset.y && offset.y <= it.offset.y + it.size.height
                        }?.key?.takeIf { it in currentByPath }
                    },
                    onSelectionStart = { key ->
                        currentByPath[key]?.let {
                            dragSelection.begin(it.file.path, currentSelection)
                            onToggle(it.file)
                        }
                    },
                    onDragOver = { startKey, currentKey ->
                        val items = currentMedia
                        dragSelection.update(items.map { it.file.path }, startKey, currentKey) { onToggle(items[it].file) }
                    }
                ),
            // Con proporciones reales cada celda ocupa muchos espacios, así que la separación va dentro de ella
            horizontalArrangement = Arrangement.spacedBy(if (isJustified) 0.dp else GRID_GAP),
            verticalArrangement = Arrangement.spacedBy(GRID_GAP)
        ) {
            items(
                items = entries,
                key = { entry ->
                    when (entry) {
                        is GridEntry.Header -> "header:${entry.date}"
                        is GridEntry.Item -> entry.media.file.path
                    }
                },
                span = { entry ->
                    when (entry) {
                        is GridEntry.Header -> GridItemSpan(maxLineSpan)
                        is GridEntry.Item -> GridItemSpan(entry.cell?.span ?: 1)
                    }
                },
                contentType = { it is GridEntry.Header }
            ) { entry ->
                when (entry) {
                    is GridEntry.Header -> SectionHeader(
                        title = sectionTitle(entry.date, byMonth),
                        isSelecting = isSelecting,
                        isSelected = isSelecting && entry.files.all { it.path in selectedPaths },
                        onToggle = { onToggleGroup(entry.files) }
                    )
                    is GridEntry.Item -> {
                        val file = entry.media.file
                        val shape = entry.cell?.let {
                            Modifier.padding(end = if (it.endsRow) 0.dp else GRID_GAP).height(gridWidth / it.rowRatio)
                        } ?: Modifier.aspectRatio(1f)
                        MediaCell(
                            media = entry.media,
                            sizePx = when {
                                isJustified -> 768
                                columns <= DEFAULT_COLUMNS -> 512
                                else -> 256
                            },
                            isSelecting = isSelecting,
                            isSelected = file.path in selectedPaths,
                            onClick = { if (isSelecting) onToggle(file) else onOpen(entry.media) },
                            modifier = Modifier.animateItem().then(shape)
                        )
                    }
                }
            }
        }
        FastScroller(state, entries.size, Modifier.align(Alignment.TopEnd)) { index ->
            sectionTitle(entries[index.coerceIn(entries.indices)].date, byMonth = true)
        }
    }
}

/** Pellizcar cambia el nivel de zoom: +1 columna al juntar los dedos, -1 al separarlos. */
private fun Modifier.pinchColumns(onStep: (Int) -> Unit): Modifier = pointerInput(Unit) {
    awaitEachGesture {
        awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
        var zoom = 1f
        do {
            val event = awaitPointerEvent(PointerEventPass.Initial)
            if (event.changes.count { it.pressed } > 1) {
                zoom *= event.calculateZoom()
                if (zoom > 1.3f) {
                    onStep(-1)
                    zoom = 1f
                } else if (zoom < 0.77f) {
                    onStep(1)
                    zoom = 1f
                }
                event.changes.forEach { it.consume() }
            }
        } while (event.changes.any { it.pressed })
    }
}

@Composable
private fun sectionTitle(date: LocalDate, byMonth: Boolean): String {
    val locale = LocalConfiguration.current.locales[0] ?: Locale.getDefault()
    val today = LocalDate.now()
    if (!byMonth && date == today) return stringResource(R.string.gallery_hoy)
    if (!byMonth && date == today.minusDays(1)) return stringResource(R.string.gallery_ayer)
    return remember(date, byMonth, locale) {
        val skeleton = (if (byMonth) "MMMM" else "EEEEdMMMM") + if (date.year != today.year) "y" else ""
        date.format(DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(locale, skeleton), locale))
            .replaceFirstChar { it.titlecase(locale) }
    }
}

@Composable
private fun SectionHeader(title: String, isSelecting: Boolean, isSelected: Boolean, onToggle: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().height(44.dp).padding(start = 16.dp, end = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(title, color = TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
        if (isSelecting) {
            IconButton(onClick = onToggle) {
                Icon(
                    if (isSelected) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                    contentDescription = stringResource(if (isSelected) R.string.a11y_deselect else R.string.a11y_select),
                    tint = if (isSelected) Violet else TextMuted,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
private fun MediaCell(
    media: GalleryMedia,
    sizePx: Int,
    isSelecting: Boolean,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(modifier.clickable(onClick = onClick)) {
        GalleryThumbnail(media, sizePx, Modifier.fillMaxSize())
        if (isSelected) {
            Box(Modifier.fillMaxSize().background(Violet.copy(alpha = 0.35f)).border(3.dp, Violet))
        }
        if (isSelecting) {
            Icon(
                if (isSelected) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                contentDescription = stringResource(if (isSelected) R.string.a11y_deselect else R.string.a11y_select),
                tint = Color.White,
                modifier = Modifier.align(Alignment.TopStart).padding(6.dp).size(20.dp)
            )
        }
    }
}

/** Tirador lateral para recorrer años de fotos de un gesto; al arrastrarlo muestra el mes. */
@Composable
private fun FastScroller(state: LazyGridState, itemCount: Int, modifier: Modifier, label: @Composable (Int) -> String) {
    val scope = rememberCoroutineScope()
    var isDragging by remember { mutableStateOf(false) }
    var dragFraction by remember { mutableStateOf(0f) }
    val scrollable by remember(state) { derivedStateOf { state.canScrollForward || state.canScrollBackward } }
    val scrollFraction by remember(state, itemCount) {
        derivedStateOf {
            val lastStart = (itemCount - state.layoutInfo.visibleItemsInfo.size).coerceAtLeast(1)
            (state.firstVisibleItemIndex.toFloat() / lastStart).coerceIn(0f, 1f)
        }
    }

    AnimatedVisibility(
        visible = scrollable && (isDragging || state.isScrollInProgress),
        enter = fadeIn(Motion.fade()),
        exit = fadeOut(androidx.compose.animation.core.tween(400, delayMillis = 900)),
        modifier = modifier
    ) {
        BoxWithConstraints(Modifier.fillMaxHeight().width(200.dp)) {
            val thumb = 48.dp
            val trackPx = with(LocalDensity.current) { (maxHeight - thumb).toPx() }.coerceAtLeast(1f)
            val fraction = if (isDragging) dragFraction else scrollFraction
            Row(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset { IntOffset(0, (fraction * trackPx).roundToInt()) }
                    .height(thumb),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (isDragging) {
                    Text(
                        label((dragFraction * (itemCount - 1)).roundToInt()),
                        color = OnAccent,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        modifier = Modifier.clip(CircleShape).background(Violet).padding(horizontal = 14.dp, vertical = 8.dp)
                    )
                }
                Box(
                    modifier = Modifier
                        .width(32.dp)
                        .fillMaxHeight()
                        .pointerInput(itemCount, trackPx) {
                            detectVerticalDragGestures(
                                onDragStart = { dragFraction = scrollFraction; isDragging = true },
                                onDragEnd = { isDragging = false },
                                onDragCancel = { isDragging = false }
                            ) { change, amount ->
                                change.consume()
                                dragFraction = (dragFraction + amount / trackPx).coerceIn(0f, 1f)
                                scope.launch { state.scrollToItem((dragFraction * (itemCount - 1)).roundToInt()) }
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Box(Modifier.width(6.dp).fillMaxHeight().clip(RoundedCornerShape(3.dp)).background(Violet))
                }
            }
        }
    }
}
