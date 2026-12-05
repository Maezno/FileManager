package com.maez.qubitexplorer.ui.screens

import com.maez.qubitexplorer.services.userMessage
import com.maez.qubitexplorer.R
import androidx.compose.ui.res.stringResource
import com.maez.qubitexplorer.ui.components.rememberSelectionBarShift
import com.maez.qubitexplorer.ui.components.shiftedItem
import com.maez.qubitexplorer.ui.components.KeepListStillWhileShown
import androidx.compose.foundation.layout.heightIn
import com.maez.qubitexplorer.ui.theme.PopupSurface
import kotlinx.coroutines.launch
import androidx.compose.runtime.rememberCoroutineScope
import com.maez.qubitexplorer.ui.theme.Motion
import android.content.Context
import com.maez.qubitexplorer.ui.components.DragSelection
import com.maez.qubitexplorer.ui.components.dragToSelect
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.Spring
import androidx.compose.animation.fadeOut
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.expandVertically
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Watch
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.CompareArrows
import androidx.compose.material.icons.automirrored.filled.ManageSearch
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.FindReplace
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Lan
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.ScreenRotation
import androidx.compose.material.icons.filled.SdCard
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.SelectAll
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.maez.qubitexplorer.model.DeviceSummary
import com.maez.qubitexplorer.model.DuplicateFileEntry
import com.maez.qubitexplorer.model.FileCategory
import com.maez.qubitexplorer.model.MediaOrientation
import com.maez.qubitexplorer.model.MediaSearchItem
import com.maez.qubitexplorer.model.NetworkConnection
import com.maez.qubitexplorer.model.SearchSortField
import com.maez.qubitexplorer.model.StorageProtocol
import com.maez.qubitexplorer.model.VfsItem
import com.maez.qubitexplorer.model.formatBytes
import com.maez.qubitexplorer.services.ConnectionStorage
import com.maez.qubitexplorer.services.VfsManager
import com.maez.qubitexplorer.ui.components.AppProgressBar
import com.maez.qubitexplorer.ui.components.CompactSearchField
import com.maez.qubitexplorer.ui.components.ControlShape
import com.maez.qubitexplorer.ui.components.EmptyState
import com.maez.qubitexplorer.ui.components.FileThumbnailBox
import com.maez.qubitexplorer.ui.components.GlassAlertDialog
import com.maez.qubitexplorer.ui.components.GlassDropdownMenu
import com.maez.qubitexplorer.ui.components.GlassIconButton
import com.maez.qubitexplorer.ui.components.GlassSearchField
import com.maez.qubitexplorer.ui.components.GlassSegmentedControl
import com.maez.qubitexplorer.ui.components.GlassSurface
import com.maez.qubitexplorer.ui.components.IconBadge
import com.maez.qubitexplorer.ui.components.IconBubble
import com.maez.qubitexplorer.ui.components.PrimaryButton
import com.maez.qubitexplorer.ui.components.PrimaryGlassButton
import com.maez.qubitexplorer.ui.components.SecondaryButton
import com.maez.qubitexplorer.ui.components.SecondaryGlassButton
import com.maez.qubitexplorer.ui.components.SectionCard
import com.maez.qubitexplorer.ui.components.SegmentedTabs
import com.maez.qubitexplorer.ui.components.SelectChip
import com.maez.qubitexplorer.ui.components.SettingSwitchRow
import com.maez.qubitexplorer.ui.components.Tag
import com.maez.qubitexplorer.ui.components.appTextFieldColors
import com.maez.qubitexplorer.ui.theme.Aqua
import com.maez.qubitexplorer.ui.theme.OnAccent
import com.maez.qubitexplorer.ui.theme.BgElevated
import com.maez.qubitexplorer.ui.theme.BorderDark
import com.maez.qubitexplorer.ui.theme.CardDark
import com.maez.qubitexplorer.ui.theme.Danger
import com.maez.qubitexplorer.ui.theme.DangerRed
import com.maez.qubitexplorer.ui.theme.DangerRedLight
import com.maez.qubitexplorer.ui.theme.QubitExplorerTheme
import com.maez.qubitexplorer.ui.theme.GlassBorder
import com.maez.qubitexplorer.ui.theme.GlassCardShape
import com.maez.qubitexplorer.ui.theme.GlassChipShape
import com.maez.qubitexplorer.ui.theme.GlassFill
import com.maez.qubitexplorer.ui.theme.InputDark
import com.maez.qubitexplorer.ui.theme.SelectedViolet
import com.maez.qubitexplorer.ui.theme.TextMuted
import com.maez.qubitexplorer.ui.theme.TextPrimary
import com.maez.qubitexplorer.ui.theme.TextSecondary
import com.maez.qubitexplorer.ui.theme.Violet
import com.maez.qubitexplorer.ui.theme.WarningAmber
import com.maez.qubitexplorer.viewmodel.MainViewModel

data class FolderPickerState(
    val title: String,
    val initialPath: String,
    val protocol: StorageProtocol,
    val connection: NetworkConnection?,
    val isFolderB: Boolean
)

@Composable
fun SmartSearchScreen(viewModel: MainViewModel) {
    val toolIndex by viewModel.searchToolIndex.collectAsState()
    val folderA by viewModel.folderA.collectAsState()
    val folderB by viewModel.folderB.collectAsState()
    val compareTwoFolders by viewModel.compareTwoFolders.collectAsState()
    val isRecursive by viewModel.isRecursiveScan.collectAsState()

    val searchWord by viewModel.searchWord.collectAsState()
    val selectedCategory by viewModel.selectedCategory.collectAsState()
    val selectedOrientation by viewModel.selectedOrientation.collectAsState()
    val minSizeMB by viewModel.minSizeMB.collectAsState()

    val isScanning by viewModel.isScanning.collectAsState()
    val scanProgress by viewModel.scanProgress.collectAsState()
    val statusText by viewModel.scanStatusText.collectAsState()
    val metricsText by viewModel.scanMetricsText.collectAsState()

    val searchResults by viewModel.sortedSearchResults.collectAsState()
    val searchSortField by viewModel.searchSortField.collectAsState()
    val searchSortAscending by viewModel.searchSortAscending.collectAsState()
    val selectedSearchPaths by viewModel.selectedSearchPaths.collectAsState()
    val deviceSummaries by viewModel.deviceSummaries.collectAsState()
    val selectedDeviceFilter by viewModel.selectedDeviceFilter.collectAsState()
    val duplicateResults by viewModel.duplicateResults.collectAsState()
    val selectedDuplicatePaths by viewModel.selectedDuplicatePaths.collectAsState()

    val savedConnections by viewModel.savedConnections.collectAsState()
    val defaultLocalRoot = remember { viewModel.defaultLocalRoot }

    var itemToDeleteConfirm by remember { mutableStateOf<MediaSearchItem?>(null) }
    var showConfirmDeleteDuplicates by remember { mutableStateOf(false) }
    var showConfirmDeleteSelectedSearch by remember { mutableStateOf(false) }

    SmartSearchScreenContent(
        toolIndex = toolIndex,
        folderA = folderA,
        folderB = folderB,
        compareTwoFolders = compareTwoFolders,
        isRecursive = isRecursive,
        searchWord = searchWord,
        selectedCategory = selectedCategory,
        selectedOrientation = selectedOrientation,
        minSizeMB = minSizeMB,
        searchSortField = searchSortField,
        searchSortAscending = searchSortAscending,
        selectedSearchPaths = selectedSearchPaths,
        isScanning = isScanning,
        scanProgress = scanProgress,
        statusText = statusText,
        metricsText = metricsText,
        searchResults = searchResults,
        deviceSummaries = deviceSummaries,
        selectedDeviceFilter = selectedDeviceFilter,
        duplicateResults = duplicateResults,
        selectedDuplicatePaths = selectedDuplicatePaths,
        savedConnections = savedConnections,
        defaultLocalRoot = defaultLocalRoot,
        vfsManager = viewModel.vfsManager,
        onSetToolIndex = { viewModel.setSearchToolIndex(it) },
        onSetFolderAItem = { viewModel.setFolderAsSearchTarget(it, asFolderB = false) },
        onSetFolderBItem = { viewModel.setFolderAsSearchTarget(it, asFolderB = true) },
        onSetCompareTwoFolders = { viewModel.setCompareTwoFolders(it) },
        onSetDuplicateTargetShortcut = { viewModel.setDuplicateTargetShortcut(it) },
        onSetSearchWord = { viewModel.setSearchWord(it) },
        onSetSelectedCategory = { viewModel.setSelectedCategory(it) },
        onSetSelectedOrientation = { viewModel.setSelectedOrientation(it) },
        onSetMinSizeMB = { viewModel.setMinSizeMB(it) },
        onSetSearchSort = { field, asc -> viewModel.setSearchSort(field, asc) },
        onToggleSearchSelection = { viewModel.toggleSearchSelection(it) },
        onSelectAllSearchResults = { viewModel.selectAllSearchResults() },
        onClearSearchSelection = { viewModel.clearSearchSelection() },
        onRequestDeleteSelectedSearch = { showConfirmDeleteSelectedSearch = true },
        onShareSelectedSearch = { viewModel.shareSelectedSearchResults() },
        onStartScan = { viewModel.startSmartScan() },
        onCancelScan = { viewModel.cancelSmartScan() },
        onExportCsv = { viewModel.exportCsvReport(it) },
        onSelectDeviceFilter = { viewModel.setSelectedDeviceFilter(it) },
        onOpenItem = { viewModel.openFile(it.item) },
        onShareItem = { viewModel.shareItem(it.item) },
        onOpenParentFolder = { item ->
            viewModel.selectTab(0)
            val conn = item.connectionId?.let { id ->
                viewModel.savedConnections.value.find { it.id == id }
            } ?: viewModel.activeConnection.value
            viewModel.loadDirectory(item.parentPath, item.protocol, conn)
        },
        onDeleteItem = { itemToDeleteConfirm = it },
        onToggleDuplicateSelection = { viewModel.toggleDuplicateSelection(it) },
        onSelectDuplicateCopiesOnly = { viewModel.selectDuplicateCopiesOnly() },
        onRequestDeleteDuplicates = { showConfirmDeleteDuplicates = true },
        onOpenDuplicate = { viewModel.openIntegratedPreview(it.item) },
        onShareDuplicate = { viewModel.shareItem(it.item) },
        onDeleteDuplicate = { itemToDeleteConfirm = MediaSearchItem(it.item) }
    )

    // Diálogo de Confirmar Eliminación para Un Elemento
    if (itemToDeleteConfirm != null) {
        val item = itemToDeleteConfirm!!
        GlassAlertDialog(
            onDismissRequest = { itemToDeleteConfirm = null },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconBubble(icon = Icons.Default.Warning, tint = Danger, size = 32.dp)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.explorer_confirmar_eliminacion),
                        color = TextPrimary,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            text = {
                Text(
                    text = stringResource(R.string.smart_search_deseas_eliminar_permanentemente_esta_accion, item.item.name),
                    color = TextMuted,
                    fontSize = 13.sp,
                    lineHeight = 16.sp
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val target = itemToDeleteConfirm
                        itemToDeleteConfirm = null
                        if (target != null) viewModel.deleteItem(target.item)
                    }
                ) {
                    Text(stringResource(R.string.explorer_eliminar), color = Danger, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { itemToDeleteConfirm = null }) {
                    Text(stringResource(R.string.explorer_cancelar), color = TextMuted)
                }
            }
        )
    }

    // Diálogo de Confirmar Eliminación para Duplicados Seleccionados
    if (showConfirmDeleteDuplicates) {
        GlassAlertDialog(
            onDismissRequest = { showConfirmDeleteDuplicates = false },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconBubble(icon = Icons.Default.Warning, tint = Danger, size = 32.dp)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.smart_search_confirmar_eliminacion_de_duplicados),
                        color = TextPrimary,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            text = {
                Text(
                    text = stringResource(R.string.smart_search_deseas_eliminar_permanentemente_los_archivos, selectedDuplicatePaths.size),
                    color = TextMuted,
                    fontSize = 13.sp,
                    lineHeight = 16.sp
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showConfirmDeleteDuplicates = false
                        viewModel.deleteSelectedDuplicates()
                    }
                ) {
                    Text(stringResource(R.string.explorer_eliminar), color = Danger, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showConfirmDeleteDuplicates = false }) {
                    Text(stringResource(R.string.explorer_cancelar), color = TextMuted)
                }
            }
        )
    }

    // Diálogo de Confirmar Eliminación para Resultados de Búsqueda Seleccionados
    if (showConfirmDeleteSelectedSearch) {
        val selectedItems = searchResults.filter { it.item.path in selectedSearchPaths }
        val totalBytesToFree = selectedItems.sumOf { it.item.sizeBytes }
        GlassAlertDialog(
            onDismissRequest = { showConfirmDeleteSelectedSearch = false },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconBubble(icon = Icons.Default.Warning, tint = Danger, size = 32.dp)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.explorer_confirmar_eliminacion),
                        color = TextPrimary,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            text = {
                Text(
                    text = stringResource(R.string.smart_search_deseas_eliminar_permanentemente_los_archivos_2, selectedSearchPaths.size, formatBytes(totalBytesToFree)),
                    color = TextMuted,
                    fontSize = 13.sp,
                    lineHeight = 16.sp
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showConfirmDeleteSelectedSearch = false
                        viewModel.deleteSelectedSearchResults()
                    }
                ) {
                    Text(stringResource(R.string.explorer_eliminar), color = Danger, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showConfirmDeleteSelectedSearch = false }) {
                    Text(stringResource(R.string.explorer_cancelar), color = TextMuted)
                }
            }
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun SmartSearchScreenContent(
    toolIndex: Int,
    folderA: VfsItem,
    folderB: VfsItem?,
    compareTwoFolders: Boolean,
    isRecursive: Boolean,
    searchWord: String,
    selectedCategory: FileCategory,
    selectedOrientation: MediaOrientation,
    minSizeMB: Float,
    searchSortField: SearchSortField = SearchSortField.DATE,
    searchSortAscending: Boolean = false,
    selectedSearchPaths: Set<String> = emptySet(),
    isScanning: Boolean,
    scanProgress: Float,
    statusText: String,
    metricsText: String,
    searchResults: List<MediaSearchItem>,
    deviceSummaries: List<DeviceSummary>,
    selectedDeviceFilter: String?,
    duplicateResults: List<DuplicateFileEntry>,
    selectedDuplicatePaths: Set<String>,
    savedConnections: List<NetworkConnection> = emptyList(),
    defaultLocalRoot: String = "/storage/emulated/0",
    modifier: Modifier = Modifier,
    vfsManager: VfsManager? = null,
    onSetToolIndex: (Int) -> Unit = {},
    onSetFolderAItem: (VfsItem) -> Unit = {},
    onSetFolderBItem: (VfsItem) -> Unit = {},
    onSetCompareTwoFolders: (Boolean) -> Unit = {},
    onSetDuplicateTargetShortcut: (String) -> Unit = {},
    onSetSearchWord: (String) -> Unit = {},
    onSetSelectedCategory: (FileCategory) -> Unit = {},
    onSetSelectedOrientation: (MediaOrientation) -> Unit = {},
    onSetMinSizeMB: (Float) -> Unit = {},
    onSetSearchSort: (SearchSortField, Boolean) -> Unit = { _, _ -> },
    onToggleSearchSelection: (String) -> Unit = {},
    onSelectAllSearchResults: () -> Unit = {},
    onClearSearchSelection: () -> Unit = {},
    onRequestDeleteSelectedSearch: () -> Unit = {},
    onShareSelectedSearch: () -> Unit = {},
    onStartScan: () -> Unit = {},
    onCancelScan: () -> Unit = {},
    onExportCsv: (Boolean) -> Unit = {},
    onSelectDeviceFilter: (String?) -> Unit = {},
    onOpenItem: (MediaSearchItem) -> Unit = {},
    onShareItem: (MediaSearchItem) -> Unit = {},
    onOpenParentFolder: (VfsItem) -> Unit = {},
    onDeleteItem: (MediaSearchItem) -> Unit = {},
    onToggleDuplicateSelection: (String) -> Unit = {},
    onSelectDuplicateCopiesOnly: () -> Unit = {},
    onRequestDeleteDuplicates: () -> Unit = {},
    onOpenDuplicate: (DuplicateFileEntry) -> Unit = {},
    onShareDuplicate: (DuplicateFileEntry) -> Unit = {},
    onDeleteDuplicate: (DuplicateFileEntry) -> Unit = {}
) {
    val stringsContext = LocalContext.current
    var folderPickerState by remember { mutableStateOf<FolderPickerState?>(null) }
    var searchExpanded by remember { mutableStateOf(false) }
    var filtersExpanded by remember { mutableStateOf(false) }
    val filtersTransition = remember { Motion.panelFrom(TransformOrigin(1f, 0f)) }
    val activeFilterCount = listOf(
        selectedCategory != FileCategory.ALL,
        selectedOrientation != MediaOrientation.ALL,
        minSizeMB > 0f
    ).count { it }

    val filteredSearchResults = remember(
        searchResults,
        searchWord,
        selectedCategory,
        selectedOrientation,
        selectedDeviceFilter,
        minSizeMB
    ) {
        val minBytes = (minSizeMB * 1024L * 1024L).toLong()
        searchResults.filter { entry ->
            val matchWord = searchWord.isBlank() ||
                entry.item.name.contains(searchWord, ignoreCase = true) ||
                entry.item.parentPath.contains(searchWord, ignoreCase = true) ||
                entry.deviceModel.contains(searchWord, ignoreCase = true)

            val matchCat = selectedCategory == FileCategory.ALL || entry.item.category == selectedCategory
            val matchOrient = when (selectedOrientation) {
                MediaOrientation.ALL -> true
                MediaOrientation.VERTICAL -> entry.orientation.equals("Vertical", ignoreCase = true)
                MediaOrientation.HORIZONTAL -> entry.orientation.equals("Horizontal", ignoreCase = true)
            }
            val matchDevice = selectedDeviceFilter == null || entry.deviceModel.equals(selectedDeviceFilter, ignoreCase = true)
            val matchSize = entry.item.sizeBytes >= minBytes

            matchWord && matchCat && matchOrient && matchDevice && matchSize
        }
    }

    val resultsListState = rememberLazyListState()
    val barShift = rememberSelectionBarShift()
    val holdScope = rememberCoroutineScope()
    val latestResults by rememberUpdatedState(filteredSearchResults)
    val latestSelected by rememberUpdatedState(selectedSearchPaths)
    val dragSelection = remember { DragSelection() }

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            state = resultsListState,
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 12.dp)
                .dragToSelect(
                    scrollState = resultsListState,
                    // Solo las tarjetas de resultados tienen como clave la ruta del archivo
                    keyAt = { offset ->
                        resultsListState.layoutInfo.visibleItemsInfo
                            .firstOrNull { offset.y >= it.offset && offset.y <= it.offset + it.size }
                            ?.key
                            ?.takeIf { key -> latestResults.any { it.item.path == key } }
                    },
                    onSelectionStart = { key ->
                        val path = key as String
                        dragSelection.begin(path, latestSelected)
                        onToggleSearchSelection(path)
                    },
                    onDragOver = { startKey, currentKey ->
                        val paths = latestResults.map { it.item.path }
                        dragSelection.update(paths, startKey, currentKey) { i ->
                            onToggleSearchSelection(paths[i])
                        }
                    }
                ),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // 1. Selector de Modo (Archivos pesados vs Duplicados)
            shiftedItem(barShift) {
                GlassSegmentedControl(
                    options = listOf(
                        stringResource(R.string.smart_search_archivos_pesados) to Icons.Default.Storage,
                        stringResource(R.string.smart_search_duplicados) to Icons.Default.ContentCopy
                    ),
                    selectedIndex = toolIndex,
                    onSelect = onSetToolIndex
                )
            }

            if (toolIndex == 0) {
                shiftedItem(barShift) {
                    val focusRequester = remember { FocusRequester() }
                    val showSearchField = searchExpanded || searchWord.isNotBlank()

                    // Barra principal: ubicación + lupa (se expande a campo de búsqueda) + filtros
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .animateContentSize(animationSpec = Motion.elastic()),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (showSearchField) {
                            GlassSearchField(
                                value = searchWord,
                                onValueChange = onSetSearchWord,
                                placeholder = stringResource(R.string.smart_search_filtrar_por_nombre_carpeta_o),
                                height = 48.dp,
                                focusRequester = focusRequester,
                                onClose = { searchExpanded = false },
                                modifier = Modifier.weight(1f)
                            )
                            LaunchedEffect(searchExpanded) {
                                if (searchExpanded) focusRequester.requestFocus()
                            }
                        } else {
                            StorageSelectorIconDropdown(
                                currentFolder = folderA,
                                savedConnections = savedConnections,
                                defaultLocalRoot = defaultLocalRoot,
                                onSelectFolder = onSetFolderAItem,
                                isFolderB = false,
                                showLabel = true,
                                modifier = Modifier.weight(1f),
                                onRequestPicker = { item, isFolderB ->
                                    val conn = savedConnections.find { it.id == item.connectionId }
                                    folderPickerState = FolderPickerState(
                                        title = stringsContext.getString(R.string.smart_search_seleccionar_carpeta_a_en, item.name),
                                        initialPath = item.path.ifBlank { "/" },
                                        protocol = item.protocol,
                                        connection = conn,
                                        isFolderB = isFolderB
                                    )
                                }
                            )
                            GlassIconButton(
                                icon = Icons.Default.Search,
                                onClick = { searchExpanded = true },
                                tint = Aqua,
                                contentDescription = stringResource(R.string.explorer_buscar)
                            )
                        }

                        Box {
                            GlassIconButton(
                                icon = Icons.Default.Tune,
                                onClick = { filtersExpanded = !filtersExpanded },
                                tint = if (activeFilterCount > 0 || filtersExpanded) Aqua else TextMuted,
                                contentDescription = stringResource(R.string.smart_search_filtros_y_orden)
                            )
                            if (activeFilterCount > 0) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(4.dp)
                                        .size(16.dp)
                                        .clip(CircleShape)
                                        .background(Aqua),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = activeFilterCount.toString(),
                                        color = OnAccent,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }

                // Panel de filtros desplegable, con etiquetas legibles
                shiftedItem(barShift) {
                    AnimatedVisibility(
                        visible = filtersExpanded,
                        // Se despliega hacia abajo desde el botón de filtros (arriba a la derecha)
                        enter = filtersTransition.first,
                        exit = filtersTransition.second
                    ) {
                        GlassSurface(
                            shape = GlassCardShape,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                FilterChipRow(label = stringResource(R.string.smart_search_tipo)) {
                                    listOf(
                                        FileCategory.ALL,
                                        FileCategory.IMAGE,
                                        FileCategory.VIDEO,
                                        FileCategory.AUDIO,
                                        FileCategory.DOCUMENT,
                                        FileCategory.APK
                                    ).forEach { cat ->
                                        SelectChip(
                                            text = stringResource(cat.labelRes),
                                            selected = selectedCategory == cat,
                                            onClick = { onSetSelectedCategory(cat) },
                                            accent = Aqua
                                        )
                                    }
                                }

                                FilterChipRow(label = stringResource(R.string.smart_search_orientacion)) {
                                    listOf(
                                        MediaOrientation.ALL to stringResource(R.string.smart_search_todas),
                                        MediaOrientation.VERTICAL to stringResource(R.string.smart_search_vertical),
                                        MediaOrientation.HORIZONTAL to stringResource(R.string.smart_search_horizontal)
                                    ).forEach { (orient, label) ->
                                        SelectChip(
                                            text = label,
                                            selected = selectedOrientation == orient,
                                            onClick = { onSetSelectedOrientation(orient) },
                                            accent = Violet
                                        )
                                    }
                                }

                                FilterChipRow(label = stringResource(R.string.smart_search_tamano)) {
                                    listOf(0f to stringResource(R.string.smart_search_cualquiera), 100f to "> 100 MB", 500f to "> 500 MB", 1000f to "> 1 GB")
                                        .forEach { (sizeMB, label) ->
                                            SelectChip(
                                                text = label,
                                                selected = minSizeMB == sizeMB,
                                                onClick = {
                                                    onSetMinSizeMB(sizeMB)
                                                    if (sizeMB > 0f) onSetSearchSort(SearchSortField.SIZE, false)
                                                },
                                                accent = WarningAmber
                                            )
                                        }
                                }

                                FilterChipRow(label = stringResource(R.string.smart_search_ordenar_toca_de_nuevo_para)) {
                                    listOf(
                                        SearchSortField.DATE,
                                        SearchSortField.SIZE,
                                        SearchSortField.NAME,
                                        SearchSortField.TYPE
                                    ).forEach { field ->
                                        val isCurrent = searchSortField == field
                                        SelectChip(
                                            text = if (isCurrent) "${stringResource(field.labelRes)} ${if (searchSortAscending) "↑" else "↓"}" else stringResource(field.labelRes),
                                            selected = isCurrent,
                                            onClick = {
                                                if (isCurrent) onSetSearchSort(field, !searchSortAscending)
                                                else onSetSearchSort(field, false)
                                            },
                                            accent = Aqua
                                        )
                                    }
                                }

                                if (activeFilterCount > 0) {
                                    SecondaryButton(
                                        text = stringResource(R.string.smart_search_quitar_filtros),
                                        icon = Icons.Default.Close,
                                        onClick = {
                                            onSetSelectedCategory(FileCategory.ALL)
                                            onSetSelectedOrientation(MediaOrientation.ALL)
                                            onSetMinSizeMB(0f)
                                        },
                                        tint = TextMuted
                                    )
                                }
                            }
                        }
                    }
                }

                // Fila de Acciones de Escaneo
                shiftedItem(barShift) {
                    if (isScanning) {
                        GlassSurface(
                            shape = GlassCardShape,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(text = statusText, color = TextMuted, fontSize = 12.sp, modifier = Modifier.weight(1f))
                                    SecondaryButton(
                                        text = stringResource(R.string.smart_search_detener),
                                        icon = Icons.Default.Stop,
                                        onClick = onCancelScan,
                                        tint = Danger
                                    )
                                }
                                AppProgressBar(progress = scanProgress)
                            }
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            PrimaryGlassButton(
                                text = stringResource(R.string.smart_search_escanear_carpeta),
                                icon = Icons.AutoMirrored.Filled.ManageSearch,
                                onClick = onStartScan,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                if (metricsText.isNotEmpty() && !isScanning) {
                    shiftedItem(barShift) {
                        Text(
                            text = metricsText,
                            color = Aqua,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 2.dp)
                        )
                    }
                }

                // Barra de selección: entra desde la izquierda justo encima de los resultados y vuelve por donde vino
                stickyHeader(key = "selectionBar") {
                    androidx.compose.animation.AnimatedVisibility(
                        visible = selectedSearchPaths.isNotEmpty() && !isScanning,
                        enter = Motion.selectionBarEnter,
                        exit = Motion.selectionBarExit
                    ) {
                        KeepListStillWhileShown(resultsListState, "selectionBar", 52.dp, barShift)
        val selectedBytes = filteredSearchResults.filter { it.item.path in selectedSearchPaths }.sumOf { it.item.sizeBytes }
        val allSelected = selectedSearchPaths.size == filteredSearchResults.size
        GlassSurface(
            shape = GlassChipShape,
            fillColor = PopupSurface,
            borderColor = Violet,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onClearSearchSelection, modifier = Modifier.size(36.dp)) {
                    Icon(Icons.Default.Close, contentDescription = stringResource(R.string.explorer_cancelar_seleccion), tint = TextMuted, modifier = Modifier.size(18.dp))
                }
                Spacer(Modifier.width(4.dp))
                Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.smart_search_sel, selectedSearchPaths.size), color = Violet, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    Text(formatBytes(selectedBytes), color = WarningAmber, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
                IconButton(
                    onClick = { if (allSelected) onClearSearchSelection() else onSelectAllSearchResults() },
                    modifier = Modifier.size(40.dp)
                ) {
                    Icon(Icons.Default.SelectAll, contentDescription = if (allSelected) stringResource(R.string.smart_search_deseleccionar) else stringResource(R.string.explorer_seleccionar_todo), tint = Aqua, modifier = Modifier.size(20.dp))
                }
                IconButton(onClick = onShareSelectedSearch, modifier = Modifier.size(40.dp)) {
                    Icon(Icons.Default.Share, contentDescription = stringResource(R.string.explorer_compartir), tint = Violet, modifier = Modifier.size(20.dp))
                }
                IconButton(onClick = onRequestDeleteSelectedSearch, modifier = Modifier.size(40.dp)) {
                    Icon(Icons.Default.Delete, contentDescription = stringResource(R.string.explorer_eliminar), tint = Danger, modifier = Modifier.size(20.dp))
                }
            }
        }
                    }
                }

                // Lista de Resultados
                if (filteredSearchResults.isEmpty() && !isScanning) {
                    item {
                        EmptyState(
                            icon = Icons.Default.Search,
                            title = if (searchResults.isEmpty()) stringResource(R.string.smart_search_aun_no_hay_resultados_de) else stringResource(R.string.smart_search_sin_coincidencias_con_los_filtros),
                            message = if (searchResults.isEmpty()) stringResource(R.string.smart_search_elige_donde_buscar_y_pulsa) else stringResource(R.string.smart_search_prueba_con_otra_palabra_o)
                        )
                    }
                } else {
                    items(filteredSearchResults, key = { it.item.path }) { entry ->
                        val isSelected = entry.item.path in selectedSearchPaths
                        val isSelectionMode = selectedSearchPaths.isNotEmpty()
                        MediaSearchResultCard(
                            entry = entry,
                            isSelected = isSelected,
                            isSelectionMode = isSelectionMode,
                            vfsManager = vfsManager,
                            onClick = {
                                if (isSelectionMode) {
                                    onToggleSearchSelection(entry.item.path)
                                } else {
                                    onOpenItem(entry)
                                }
                            },
                            // El long-press lo gestiona dragToSelect en la lista
                            onLongClick = {},
                            onToggleSelect = {
                                onToggleSearchSelection(entry.item.path)
                            },
                            onShare = { onShareItem(entry) },
                            onOpenFolder = { onOpenParentFolder(entry.item) },
                            onDelete = { onDeleteItem(entry) }
                        )
                    }
                }
            } else {
                item {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            StorageSelectorIconDropdown(
                                currentFolder = folderA,
                                savedConnections = savedConnections,
                                defaultLocalRoot = defaultLocalRoot,
                                onSelectFolder = onSetFolderAItem,
                                isFolderB = false,
                                onRequestPicker = { item, isFolderB ->
                                    val conn = savedConnections.find { it.id == item.connectionId }
                                    folderPickerState = FolderPickerState(
                                        title = stringsContext.getString(R.string.smart_search_seleccionar_carpeta_a_en_2, item.name),
                                        initialPath = item.path.ifBlank { "/" },
                                        protocol = item.protocol,
                                        connection = conn,
                                        isFolderB = isFolderB
                                    )
                                }
                            )

                            GlassSurface(
                                shape = GlassChipShape,
                                fillColor = GlassFill,
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { onSetCompareTwoFolders(!compareTwoFolders) }
                                    .padding(horizontal = 10.dp, vertical = 8.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = if (compareTwoFolders) stringResource(R.string.smart_search_modo_carpeta_a_vs_b) else stringResource(R.string.smart_search_modo_solo_carpeta_a),
                                        color = TextPrimary,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }

                        if (compareTwoFolders) {
                            GlassSurface(
                                shape = GlassChipShape,
                                fillColor = GlassFill,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 4.dp, vertical = 2.dp)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text(stringResource(R.string.smart_search_b), color = WarningAmber, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            text = folderB?.name ?: stringResource(R.string.smart_search_elegir_b),
                                            color = if (folderB != null) TextPrimary else TextMuted,
                                            fontSize = 12.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                    StorageSelectorIconDropdown(
                                        currentFolder = folderB ?: folderA,
                                        savedConnections = savedConnections,
                                        defaultLocalRoot = defaultLocalRoot,
                                        onSelectFolder = onSetFolderBItem,
                                        isFolderB = true,
                                        onRequestPicker = { item, isFolderB ->
                                            val conn = savedConnections.find { it.id == item.connectionId }
                                            folderPickerState = FolderPickerState(
                                                title = stringsContext.getString(R.string.smart_search_seleccionar_carpeta_b_en, item.name),
                                                initialPath = item.path.ifBlank { "/" },
                                                protocol = item.protocol,
                                                connection = conn,
                                                isFolderB = true
                                            )
                                        }
                                    )
                                }
                            }
                        }
                    }
                }

                // Botón Principal de Búsqueda
                item {
                    if (isScanning) {
                        GlassSurface(
                            shape = GlassCardShape,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(text = statusText, color = TextMuted, fontSize = 12.sp, modifier = Modifier.weight(1f))
                                    SecondaryButton(
                                        text = stringResource(R.string.smart_search_detener),
                                        icon = Icons.Default.Stop,
                                        onClick = onCancelScan,
                                        tint = Danger
                                    )
                                }
                                AppProgressBar(progress = scanProgress)
                            }
                        }
                    } else {
                        PrimaryGlassButton(
                            text = stringResource(R.string.smart_search_buscar_archivos_repetidos),
                            icon = Icons.Default.FindReplace,
                            onClick = onStartScan,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                if (duplicateResults.isNotEmpty() && !isScanning) {
                    item {
                        val wastedBytes = duplicateResults.filter { !it.isPrimary }.sumOf { it.item.sizeBytes }
                        val groupCount = duplicateResults.map { it.groupId }.distinct().size

                        GlassSurface(
                            shape = GlassCardShape,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = stringResource(R.string.smart_search_grupos_de_duplicados, groupCount),
                                        color = TextPrimary,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = stringResource(R.string.smart_search_ocupados, formatBytes(wastedBytes)),
                                        color = WarningAmber,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    SecondaryGlassButton(
                                        text = stringResource(R.string.smart_search_marcar_copias_sobrantes),
                                        icon = Icons.Default.DoneAll,
                                        onClick = onSelectDuplicateCopiesOnly,
                                        modifier = Modifier.weight(1f),
                                        tint = Violet
                                    )
                                    PrimaryGlassButton(
                                        text = stringResource(R.string.smart_search_eliminar, selectedDuplicatePaths.size),
                                        icon = Icons.Default.Delete,
                                        onClick = onRequestDeleteDuplicates,
                                        enabled = selectedDuplicatePaths.isNotEmpty()
                                    )
                                }
                            }
                        }
                    }
                }

                // Lista de Duplicados
                if (duplicateResults.isEmpty() && !isScanning) {
                    item {
                        EmptyState(
                            icon = Icons.Default.ContentCopy,
                            title = stringResource(R.string.smart_search_sin_duplicados_analizados),
                            message = stringResource(R.string.smart_search_selecciona_una_ubicacion_y_pulsa)
                        )
                    }
                } else {
                    items(duplicateResults, key = { "${it.groupId}_${it.item.path}" }) { entry ->
                        val isSelected = entry.item.path in selectedDuplicatePaths
                        DuplicateFileCard(
                            entry = entry,
                            isSelected = isSelected,
                            vfsManager = vfsManager,
                            onClick = { onOpenDuplicate(entry) },
                            onToggleSelect = { onToggleDuplicateSelection(entry.item.path) },
                            onShare = { onShareDuplicate(entry) },
                            onDelete = { onDeleteDuplicate(entry) }
                        )
                    }
                }
            }
        }
    }

    // Diálogo Selector de Carpetas
    if (folderPickerState != null && vfsManager != null) {
        val state = folderPickerState!!
        FolderPickerDialog(
            title = state.title,
            initialPath = state.initialPath,
            protocol = state.protocol,
            connection = state.connection,
            vfsManager = vfsManager,
            onFolderSelected = { selectedSubfolder ->
                if (state.isFolderB) {
                    onSetFolderBItem(selectedSubfolder)
                } else {
                    onSetFolderAItem(selectedSubfolder)
                }
                folderPickerState = null
            },
            onDismiss = { folderPickerState = null }
        )
    }
}

@Composable
private fun StorageSelectorIconDropdown(
    currentFolder: VfsItem,
    savedConnections: List<NetworkConnection>,
    defaultLocalRoot: String,
    onSelectFolder: (VfsItem) -> Unit,
    isFolderB: Boolean,
    onRequestPicker: (VfsItem, Boolean) -> Unit,
    showLabel: Boolean = false,
    modifier: Modifier = Modifier
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    var expanded by remember { mutableStateOf(false) }
    val locationIcon = when (currentFolder.protocol) {
        StorageProtocol.LOCAL -> Icons.Default.PhoneAndroid
        StorageProtocol.SMB -> Icons.Default.Lan
        StorageProtocol.FTP -> Icons.Default.Lan
        StorageProtocol.WEAR -> Icons.Default.Watch
    }

    Box(modifier = modifier) {
        if (showLabel) {
            // Muestra dónde se buscará para no tener que adivinarlo por el icono
            GlassSurface(
                shape = GlassChipShape,
                fillColor = GlassFill,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .clip(GlassChipShape)
                    .clickable { expanded = true }
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(locationIcon, contentDescription = null, tint = Violet, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(stringResource(R.string.smart_search_buscar_en), color = TextMuted, fontSize = 10.sp)
                        Text(
                            text = currentFolder.name,
                            color = TextPrimary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Icon(Icons.Default.KeyboardArrowDown, contentDescription = stringResource(R.string.smart_search_cambiar_ubicacion), tint = TextMuted, modifier = Modifier.size(18.dp))
                }
            }
        } else {
            GlassIconButton(
                icon = locationIcon,
                onClick = { expanded = true },
                tint = Violet,
                contentDescription = stringResource(R.string.smart_search_elegir_ubicacion)
            )
        }

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            shape = RoundedCornerShape(16.dp),
            containerColor = CardDark,
            border = BorderStroke(1.dp, GlassBorder)
        ) {
            DropdownMenuItem(
                text = { Text(stringResource(R.string.smart_search_almacenamiento_interno), color = TextPrimary, fontSize = 13.sp) },
                leadingIcon = { Icon(Icons.Default.PhoneAndroid, contentDescription = null, tint = Aqua) },
                onClick = {
                    expanded = false
                    val rootItem = VfsItem(
                        path = defaultLocalRoot,
                        name = context.getString(R.string.storage_internal),
                        parentPath = "/",
                        isDirectory = true,
                        protocol = StorageProtocol.LOCAL
                    )
                    onSelectFolder(rootItem)
                }
            )

            val downloadsItem = VfsItem(
                path = "$defaultLocalRoot/Download",
                name = context.getString(R.string.explorer_descargas),
                parentPath = defaultLocalRoot,
                isDirectory = true,
                protocol = StorageProtocol.LOCAL
            )
            DropdownMenuItem(
                text = { Text(stringResource(R.string.smart_search_carpeta_descargas), color = TextPrimary, fontSize = 13.sp) },
                leadingIcon = { Icon(Icons.Default.Download, contentDescription = null, tint = Violet) },
                onClick = {
                    expanded = false
                    onSelectFolder(downloadsItem)
                }
            )

            val cameraItem = VfsItem(
                path = "$defaultLocalRoot/DCIM/Camera",
                name = context.getString(R.string.explorer_camara),
                parentPath = "$defaultLocalRoot/DCIM",
                isDirectory = true,
                protocol = StorageProtocol.LOCAL
            )
            DropdownMenuItem(
                text = { Text(stringResource(R.string.smart_search_carpeta_camara_dcim), color = TextPrimary, fontSize = 13.sp) },
                leadingIcon = { Icon(Icons.Default.CameraAlt, contentDescription = null, tint = Aqua) },
                onClick = {
                    expanded = false
                    onSelectFolder(cameraItem)
                }
            )

            if (savedConnections.isNotEmpty()) {
                HorizontalDivider(color = GlassBorder)
                savedConnections.forEach { conn ->
                    DropdownMenuItem(
                        text = { Text("${conn.name} (${conn.protocol.name})", color = TextPrimary, fontSize = 13.sp) },
                        leadingIcon = { Icon(Icons.Default.Lan, contentDescription = null, tint = Violet) },
                        onClick = {
                            expanded = false
                            val netItem = VfsItem(
                                path = conn.initialPath.ifBlank { "/" },
                                name = conn.name,
                                parentPath = "/",
                                isDirectory = true,
                                protocol = conn.protocol,
                                connectionId = conn.id
                            )
                            onSelectFolder(netItem)
                        }
                    )
                }
            }

            HorizontalDivider(color = GlassBorder)
            DropdownMenuItem(
                text = { Text(stringResource(R.string.smart_search_elegir_subcarpeta_especifica), color = Aqua, fontSize = 13.sp, fontWeight = FontWeight.Bold) },
                leadingIcon = { Icon(Icons.Default.FolderOpen, contentDescription = null, tint = Aqua) },
                onClick = {
                    expanded = false
                    onRequestPicker(currentFolder, isFolderB)
                }
            )
        }
    }
}

@Composable
private fun FilterChipRow(label: String, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(text = label, color = TextMuted, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            content()
        }
    }
}

@Composable
private fun <T> IconOnlyDropdownFilter(
    icon: ImageVector,
    title: String,
    value: T,
    options: List<T>,
    optionLabel: (T) -> String,
    onSelect: (T) -> Unit,
    activeColor: Color = Aqua
) {
    var expanded by remember { mutableStateOf(false) }

    Box {
        GlassIconButton(
            icon = icon,
            onClick = { expanded = true },
            tint = activeColor,
            contentDescription = title
        )

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            shape = RoundedCornerShape(16.dp),
            containerColor = CardDark,
            border = BorderStroke(1.dp, GlassBorder)
        ) {
            options.forEach { opt ->
                DropdownMenuItem(
                    text = {
                        Text(
                            text = optionLabel(opt),
                            color = if (opt == value) activeColor else TextPrimary,
                            fontSize = 13.sp,
                            fontWeight = if (opt == value) FontWeight.Bold else FontWeight.Normal
                        )
                    },
                    onClick = {
                        onSelect(opt)
                        expanded = false
                    }
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun MediaSearchResultCard(
    entry: MediaSearchItem,
    isSelected: Boolean = false,
    isSelectionMode: Boolean = false,
    vfsManager: VfsManager? = null,
    onClick: () -> Unit = {},
    onLongClick: () -> Unit = {},
    onToggleSelect: () -> Unit = {},
    onShare: () -> Unit = {},
    onOpenFolder: () -> Unit = {},
    onDelete: () -> Unit = {}
) {
    GlassSurface(
        shape = GlassChipShape,
        fillColor = if (isSelected) SelectedViolet else GlassFill,
        borderColor = if (isSelected) Aqua.copy(alpha = 0.6f) else GlassBorder,
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AnimatedVisibility(visible = isSelectionMode, enter = Motion.softInlineEnter, exit = Motion.softInlineExit) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onToggleSelect, modifier = Modifier.size(28.dp)) {
                        Icon(
                            imageVector = if (isSelected) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                            contentDescription = stringResource(R.string.a11y_select),
                            tint = if (isSelected) Aqua else TextMuted,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(Modifier.width(6.dp))
                }
            }

            FileThumbnailBox(
                item = entry.item,
                vfsManager = vfsManager,
                cornerRadius = 9.dp,
                showBadge = true,
                modifier = Modifier.size(48.dp)
            )
            Spacer(Modifier.width(12.dp))
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = entry.item.name,
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = entry.item.sizeFormatted,
                        color = Aqua,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (entry.deviceModel.isNotBlank() && entry.deviceModel != stringResource(R.string.device_unknown)) {
                        Tag(text = entry.deviceModel, color = Violet)
                    }
                    if (entry.orientation == "Vertical") {
                        Tag(text = stringResource(R.string.smart_search_vertical), color = Aqua)
                    } else if (entry.orientation == "Horizontal") {
                        Tag(text = stringResource(R.string.smart_search_horizontal), color = Violet)
                    }
                    if (entry.resolution.isNotBlank()) {
                        Tag(text = entry.resolution, color = TextMuted)
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${entry.item.protocol.name} • ${entry.item.parentPath}",
                        color = TextMuted,
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    AnimatedVisibility(visible = !isSelectionMode, enter = Motion.softInlineEnter, exit = Motion.softInlineExit) {
                        Row {
                            IconButton(onClick = onShare, modifier = Modifier.size(28.dp)) {
                                Icon(Icons.Default.Share, contentDescription = stringResource(R.string.explorer_compartir), tint = Violet, modifier = Modifier.size(16.dp))
                            }
                            IconButton(onClick = onOpenFolder, modifier = Modifier.size(28.dp)) {
                                Icon(Icons.Default.FolderOpen, contentDescription = stringResource(R.string.smart_search_ir_a_carpeta), tint = Aqua, modifier = Modifier.size(16.dp))
                            }
                            IconButton(onClick = onDelete, modifier = Modifier.size(28.dp)) {
                                Icon(Icons.Default.Delete, contentDescription = stringResource(R.string.explorer_eliminar), tint = Danger, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DuplicateFileCard(
    entry: DuplicateFileEntry,
    isSelected: Boolean,
    vfsManager: VfsManager? = null,
    onClick: () -> Unit = {},
    onToggleSelect: () -> Unit = {},
    onShare: () -> Unit = {},
    onDelete: () -> Unit = {}
) {
    GlassSurface(
        shape = GlassChipShape,
        fillColor = if (isSelected) SelectedViolet else GlassFill,
        borderColor = if (entry.isPrimary) Aqua.copy(alpha = 0.5f) else WarningAmber.copy(alpha = 0.6f),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onToggleSelect, modifier = Modifier.size(28.dp)) {
                Icon(
                    imageVector = if (isSelected) Icons.Default.CheckCircle else Icons.Default.Check,
                    contentDescription = stringResource(R.string.smart_search_marcar_duplicado),
                    tint = if (isSelected) Aqua else TextMuted,
                    modifier = Modifier.size(18.dp)
                )
            }
            Spacer(Modifier.width(6.dp))

            FileThumbnailBox(
                item = entry.item,
                vfsManager = vfsManager,
                cornerRadius = 9.dp,
                showBadge = false,
                modifier = Modifier.size(44.dp)
            )
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = stringResource(R.string.smart_search_grupo, entry.groupId, entry.sourceLabel, if (entry.isPrimary) stringResource(R.string.smart_search_original) else stringResource(R.string.smart_search_copia_duplicada)),
                        color = if (entry.isPrimary) Aqua else WarningAmber,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp
                    )
                }
                Text(
                    text = entry.item.name,
                    color = TextPrimary,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${entry.item.protocol.name} • ${entry.item.parentPath} • ${entry.item.sizeFormatted}",
                    color = TextMuted,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row {
                IconButton(onClick = onShare, modifier = Modifier.size(28.dp)) {
                    Icon(Icons.Default.Share, contentDescription = stringResource(R.string.explorer_compartir), tint = Violet, modifier = Modifier.size(16.dp))
                }
                if (!entry.isPrimary) {
                    IconButton(onClick = onDelete, modifier = Modifier.size(28.dp)) {
                        Icon(Icons.Default.Delete, contentDescription = stringResource(R.string.smart_search_eliminar_duplicado), tint = Danger, modifier = Modifier.size(16.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun FolderPickerDialog(
    title: String,
    initialPath: String,
    protocol: StorageProtocol,
    connection: NetworkConnection?,
    vfsManager: VfsManager,
    onFolderSelected: (VfsItem) -> Unit,
    onDismiss: () -> Unit
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    var currentPath by remember { mutableStateOf(initialPath.ifBlank { "/" }) }
    var folderItems by remember { mutableStateOf<List<VfsItem>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(currentPath) {
        isLoading = true
        errorMsg = null
        try {
            val list = vfsManager.listDirectory(
                path = currentPath,
                protocol = protocol,
                connection = connection
            )
            folderItems = list.filter { it.isDirectory }
            isLoading = false
        } catch (e: Exception) {
            errorMsg = e.userMessage(context) ?: context.getString(R.string.smart_search_error_al_listar_directorios)
            isLoading = false
        }
    }

    GlassAlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(text = title, color = TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                Text(text = currentPath, color = TextMuted, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(280.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (currentPath != "/" && currentPath != "/storage/emulated/0") {
                    Surface(
                        onClick = {
                            val parent = currentPath.substringBeforeLast('/', "/")
                            currentPath = if (parent.isBlank()) "/" else parent
                        },
                        color = GlassFill,
                        shape = GlassChipShape,
                        border = BorderStroke(1.dp, GlassBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.ArrowUpward, contentDescription = null, tint = Violet, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(stringResource(R.string.smart_search_subir_carpeta), color = Violet, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                if (isLoading) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = Aqua, strokeWidth = 3.dp, modifier = Modifier.size(32.dp))
                    }
                } else if (errorMsg != null) {
                    Text(text = errorMsg!!, color = Danger, fontSize = 12.sp)
                } else if (folderItems.isEmpty()) {
                    Text(stringResource(R.string.smart_search_no_hay_subcarpetas_en_este), color = TextMuted, fontSize = 12.sp, modifier = Modifier.padding(12.dp))
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        items(folderItems, key = { it.path }) { item ->
                            Surface(
                                onClick = { currentPath = item.path },
                                color = GlassFill,
                                shape = GlassChipShape,
                                border = BorderStroke(1.dp, GlassBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Default.Folder, contentDescription = null, tint = Aqua, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text(item.name, color = TextPrimary, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val selectedItem = VfsItem(
                        path = currentPath,
                        name = currentPath.substringAfterLast('/', currentPath),
                        parentPath = currentPath.substringBeforeLast('/', "/"),
                        isDirectory = true,
                        protocol = protocol,
                        connectionId = connection?.id
                    )
                    onFolderSelected(selectedItem)
                }
            ) {
                Text(stringResource(R.string.smart_search_usar_esta_carpeta))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.explorer_cancelar), color = TextMuted)
            }
        }
    )
}

@Preview(showBackground = true, backgroundColor = 0xFF120B26)
@Composable
fun SmartSearchScreenPreview() {
    val sampleFolder = VfsItem(
        name = "DCIM",
        path = "/storage/emulated/0/DCIM",
        parentPath = "/storage/emulated/0",
        sizeBytes = 0,
        lastModified = System.currentTimeMillis(),
        isDirectory = true,
        protocol = StorageProtocol.LOCAL
    )
    QubitExplorerTheme {
        SmartSearchScreenContent(
            toolIndex = 0,
            folderA = sampleFolder,
            folderB = null,
            compareTwoFolders = false,
            isRecursive = true,
            searchWord = "",
            selectedCategory = FileCategory.ALL,
            selectedOrientation = MediaOrientation.ALL,
            minSizeMB = 0f,
            isScanning = false,
            scanProgress = 0f,
            statusText = "",
            metricsText = "",
            searchResults = listOf(
                MediaSearchItem(
                    item = VfsItem(
                        name = "IMG_20260330_120000.jpg",
                        path = "/storage/emulated/0/DCIM/Camera/IMG_20260330_120000.jpg",
                        parentPath = "/storage/emulated/0/DCIM/Camera",
                        sizeBytes = 3_200_000,
                        lastModified = System.currentTimeMillis(),
                        isDirectory = false,
                        protocol = StorageProtocol.LOCAL
                    ),
                    deviceModel = "Samsung Galaxy S24",
                    orientation = "Vertical",
                    resolution = "1080x1920"
                )
            ),
            deviceSummaries = emptyList(),
            selectedDeviceFilter = null,
            duplicateResults = emptyList(),
            selectedDuplicatePaths = emptySet()
        )
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF120B26)
@Composable
fun MediaSearchResultCardPreview() {
    QubitExplorerTheme {
        MediaSearchResultCard(
            entry = MediaSearchItem(
                item = VfsItem(
                    name = "DSC_0042.jpg",
                    path = "/storage/emulated/0/DCIM/Camera/DSC_0042.jpg",
                    parentPath = "/storage/emulated/0/DCIM/Camera",
                    sizeBytes = 4_800_000,
                    lastModified = System.currentTimeMillis(),
                    isDirectory = false,
                    protocol = StorageProtocol.LOCAL
                ),
                deviceModel = "Sony Alpha 7",
                orientation = "Horizontal",
                resolution = "3840x2160"
            )
        )
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF120B26)
@Composable
fun DuplicateFileCardPreview() {
    QubitExplorerTheme {
        DuplicateFileCard(
            entry = DuplicateFileEntry(
                groupId = 1,
                item = VfsItem(
                    name = "Copia_Documento.pdf",
                    path = "/storage/emulated/0/Download/Copia_Documento.pdf",
                    parentPath = "/storage/emulated/0/Download",
                    sizeBytes = 1_500_000,
                    lastModified = System.currentTimeMillis(),
                    isDirectory = false,
                    protocol = StorageProtocol.LOCAL
                ),
                isPrimary = false,
                sourceLabel = "Carpeta B"
            ),
            isSelected = false
        )
    }
}
