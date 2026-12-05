package com.maez.qubitexplorer.ui.screens

import com.maez.qubitexplorer.ui.theme.PopupSurface
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import com.maez.qubitexplorer.ui.theme.Motion
import androidx.compose.material.icons.filled.SdCard
import androidx.compose.material.icons.filled.Usb
import androidx.compose.material.icons.filled.Watch
import androidx.compose.ui.layout.layout
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.CompareArrows
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.automirrored.filled.ViewList
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.DriveFileRenameOutline
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Lan
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.ui.unit.IntSize
import androidx.compose.material.icons.filled.Tune
import androidx.compose.animation.scaleOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.fadeIn
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.Spring
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.material.icons.filled.Storage
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.material.icons.filled.SelectAll
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.res.stringResource
import com.maez.qubitexplorer.R
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.maez.qubitexplorer.model.ClipboardState
import com.maez.qubitexplorer.model.ConflictRequest
import com.maez.qubitexplorer.model.ConflictResolution
import com.maez.qubitexplorer.model.ExplorerSearchFilters
import com.maez.qubitexplorer.model.ExplorerSearchTab
import com.maez.qubitexplorer.model.FileCategory
import com.maez.qubitexplorer.model.NetworkConnection
import com.maez.qubitexplorer.model.SortField
import com.maez.qubitexplorer.model.StorageProtocol
import com.maez.qubitexplorer.model.TransferJob
import com.maez.qubitexplorer.model.TransferStatus
import com.maez.qubitexplorer.model.VfsItem
import com.maez.qubitexplorer.model.formatBytes
import com.maez.qubitexplorer.services.ConnectionStorage
import com.maez.qubitexplorer.services.TransferManager
import com.maez.qubitexplorer.services.VfsManager
import com.maez.qubitexplorer.ui.components.AppProgressBar
import com.maez.qubitexplorer.ui.components.CardShape
import com.maez.qubitexplorer.ui.components.ControlShape
import com.maez.qubitexplorer.ui.components.EmptyState
import com.maez.qubitexplorer.ui.components.FileThumbnailBox
import com.maez.qubitexplorer.ui.components.GlassAlertDialog
import com.maez.qubitexplorer.ui.components.GlassDropdownMenu
import com.maez.qubitexplorer.ui.components.GlassIconButton
import com.maez.qubitexplorer.ui.components.GlassSearchField
import com.maez.qubitexplorer.ui.components.DragSelection
import com.maez.qubitexplorer.ui.components.dragToSelect
import com.maez.qubitexplorer.ui.components.GlassSurface
import com.maez.qubitexplorer.ui.components.IconBadge
import com.maez.qubitexplorer.ui.components.IconBubble
import com.maez.qubitexplorer.ui.components.PrimaryButton
import com.maez.qubitexplorer.ui.components.SecondaryButton
import com.maez.qubitexplorer.ui.components.SelectChip
import com.maez.qubitexplorer.ui.components.appTextFieldColors
import com.maez.qubitexplorer.ui.theme.Aqua
import com.maez.qubitexplorer.ui.theme.BgElevated
import com.maez.qubitexplorer.ui.theme.CardDark
import com.maez.qubitexplorer.ui.theme.Danger
import com.maez.qubitexplorer.ui.theme.QubitExplorerTheme
import com.maez.qubitexplorer.ui.theme.GlassBorder
import com.maez.qubitexplorer.ui.theme.GlassCardShape
import com.maez.qubitexplorer.ui.theme.GlassChipShape
import com.maez.qubitexplorer.ui.theme.GlassFill
import com.maez.qubitexplorer.ui.theme.SelectedViolet
import com.maez.qubitexplorer.ui.theme.SelectedVioletBorder
import com.maez.qubitexplorer.ui.theme.TextMuted
import com.maez.qubitexplorer.ui.theme.TextPrimary
import com.maez.qubitexplorer.ui.theme.TextSecondary
import com.maez.qubitexplorer.ui.theme.Violet
import com.maez.qubitexplorer.ui.theme.WarningAmber
import com.maez.qubitexplorer.viewmodel.MainViewModel

data class BreadcrumbSegment(val label: String, val fullPath: String)

fun parseBreadcrumbs(
    path: String,
    protocol: StorageProtocol,
    rootLabel: String,
    internalLabel: String,
    volumes: List<com.maez.qubitexplorer.services.ExternalVolume> = emptyList()
): List<BreadcrumbSegment> {
    if (path.isEmpty() || path == "/") return listOf(BreadcrumbSegment(rootLabel, "/"))
    val segments = mutableListOf<BreadcrumbSegment>()
    if (protocol == StorageProtocol.LOCAL) {
        // Dentro de un pendrive o SD, la ruta arranca con el nombre del volumen
        val vol = volumes.firstOrNull { path == it.path || path.startsWith(it.path + "/") }
        if (vol != null) {
            segments.add(BreadcrumbSegment(vol.label, vol.path))
            var acc = vol.path
            path.removePrefix(vol.path).trim('/').split('/').filter { it.isNotEmpty() }.forEach { part ->
                acc += "/$part"
                segments.add(BreadcrumbSegment(part, acc))
            }
            return segments
        }
        if (path.startsWith("/storage/emulated/0")) {
            segments.add(BreadcrumbSegment(internalLabel, "/storage/emulated/0"))
            val rel = path.removePrefix("/storage/emulated/0").trim('/')
            if (rel.isNotEmpty()) {
                var acc = "/storage/emulated/0"
                rel.split('/').forEach { part ->
                    acc += "/$part"
                    segments.add(BreadcrumbSegment(part, acc))
                }
            }
            return segments
        }
    }
    var acc = ""
    path.trim('/').split('/').forEach { part ->
        acc += "/$part"
        segments.add(BreadcrumbSegment(if (acc == "/") rootLabel else part, acc))
    }
    return segments.ifEmpty { listOf(BreadcrumbSegment(rootLabel, "/")) }
}

@Composable
fun ExplorerScreen(
    viewModel: MainViewModel,
    hasAllFilesAccess: Boolean = true,
    onRequestStoragePermissions: () -> Unit = {}
) {
    val currentPath by viewModel.currentPath.collectAsState()
    val currentProtocol by viewModel.currentProtocol.collectAsState()
    val activeConnection by viewModel.activeConnection.collectAsState()
    val activeShortcutKey by viewModel.activeShortcutKey.collectAsState()
    val rememberedTabPaths by viewModel.rememberedTabPaths.collectAsState()
    val items by viewModel.directoryItems.collectAsState()
    val isLoading by viewModel.isExplorerLoading.collectAsState()
    val errorText by viewModel.explorerError.collectAsState()
    val needsCredentials by viewModel.explorerNeedsCredentials.collectAsState()
    val quickFilter by viewModel.quickFilterQuery.collectAsState()
    val isSearchOpen by viewModel.isSearchOpen.collectAsState()
    val searchFilters by viewModel.searchFilters.collectAsState()
    val searchTab by viewModel.searchTab.collectAsState()
    val shownSearchTab by viewModel.shownSearchTab.collectAsState()
    val sortField by viewModel.sortField.collectAsState()
    val sortAsc by viewModel.sortAscending.collectAsState()
    val isGrid by viewModel.isGridView.collectAsState()
    val clipboard by viewModel.clipboard.collectAsState()
    val selectedPaths by viewModel.selectedPaths.collectAsState()
    val revealPath by viewModel.revealPath.collectAsState()
    val savedConnections by viewModel.savedConnections.collectAsState()
    val confirmBeforeDelete by viewModel.confirmBeforeDelete.collectAsState()
    val storageVolumes by viewModel.storageVolumes.collectAsState()
    val watches by viewModel.watches.collectAsState()
    LaunchedEffect(Unit) { viewModel.refreshWatches() }

    // PIN del enlace por Wi-Fi con el reloj
    val pinWatch by viewModel.watchPinPrompt.collectAsState()
    pinWatch?.let { watch ->
        var pin by remember(watch.id) { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { viewModel.submitWatchPin(null) },
            title = { Text(stringResource(R.string.wear_pin_title, watch.name)) },
            text = {
                androidx.compose.foundation.layout.Column {
                    Text(stringResource(R.string.wear_pin_message))
                    androidx.compose.material3.OutlinedTextField(
                        value = pin,
                        onValueChange = { v -> pin = v.filter { it.isDigit() }.take(6) },
                        label = { Text(stringResource(R.string.wear_pin_label)) },
                        singleLine = true,
                        keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                            keyboardType = androidx.compose.ui.text.input.KeyboardType.NumberPassword
                        ),
                        modifier = Modifier.padding(top = 12.dp)
                    )
                }
            },
            confirmButton = {
                TextButton(enabled = pin.length == 6, onClick = { viewModel.submitWatchPin(pin) }) {
                    Text(stringResource(R.string.wear_pin_connect))
                }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.submitWatchPin(null) }) { Text(stringResource(android.R.string.cancel)) }
            }
        )
    }

    ExplorerScreenContent(
        currentPath = currentPath,
        currentProtocol = currentProtocol,
        activeConnection = activeConnection,
        activeShortcutKey = activeShortcutKey,
        rememberedTabPaths = rememberedTabPaths,
        items = items,
        isLoading = isLoading,
        errorText = errorText,
        needsCredentials = needsCredentials,
        quickFilter = quickFilter,
        isSearchOpen = isSearchOpen,
        searchFilters = searchFilters,
        searchTab = searchTab,
        shownSearchTab = shownSearchTab,
        sortField = sortField,
        sortAsc = sortAsc,
        isGrid = isGrid,
        clipboard = clipboard,
        selectedPaths = selectedPaths,
        savedConnections = savedConnections,
        confirmBeforeDelete = confirmBeforeDelete,
        hasAllFilesAccess = hasAllFilesAccess,
        onRequestStoragePermissions = onRequestStoragePermissions,
        vfsManager = viewModel.vfsManager,
        getShortcutRootPath = { key -> viewModel.getShortcutRootPath(key) },
        onConnectAndBrowseNetwork = { viewModel.connectAndBrowseNetwork(it) },
        onResetTabToRoot = { key, conn, subFolder -> viewModel.resetTabToRoot(key, subFolder = subFolder, conn = conn) },
        onOpenQuickLocalFolder = { viewModel.openQuickLocalFolder(it) },
        storageVolumes = storageVolumes,
        onOpenVolume = { viewModel.openVolume(it) },
        watches = watches,
        onOpenWatch = { viewModel.openWatch(it) },
        onNavigateUp = { viewModel.navigateUp() },
        onNavigateToPath = { viewModel.loadDirectory(it, currentProtocol, activeConnection) },
        onRefreshDirectory = { viewModel.refreshCurrentDirectory() },
        onCreateFolder = { viewModel.createNewFolder(it) },
        onSetFolderA = { viewModel.startHeavySearchFromCurrentFolder() },
        onSetFolderB = { viewModel.setCurrentFolderAsSearchFolderB() },
        onClearSelection = { viewModel.clearSelection() },
        revealPath = revealPath,
        onRevealHandled = { viewModel.consumeRevealPath() },
        onSelectAll = { viewModel.selectAllCurrent(it) },
        onCopySelected = { viewModel.copySelectedToClipboard(isMove = false) },
        onCutSelected = { viewModel.copySelectedToClipboard(isMove = true) },
        onShareSelected = { viewModel.shareSelectedItems() },
        onDeleteSelected = { viewModel.deleteSelectedItems() },
        onPasteClipboard = { viewModel.pasteClipboardHere() },
        onClearClipboard = { viewModel.clearClipboard() },
        onSetQuickFilter = { viewModel.setQuickFilter(it) },
        onOpenSearch = { viewModel.openSearch() },
        onCloseSearch = { viewModel.closeSearch() },
        onSetSearchFilters = { viewModel.setSearchFilters(it) },
        onOpenSearchTab = { viewModel.openSearchTab() },
        onCloseSearchTab = { viewModel.closeSearchTab() },
        onSetSorting = { field, asc -> viewModel.setSorting(field, asc) },
        onToggleGridView = { viewModel.toggleGridView() },
        onItemClick = { item ->
            if (selectedPaths.isNotEmpty()) {
                viewModel.toggleSelection(item)
            } else if (item.isDirectory) {
                viewModel.loadDirectory(item.path, item.protocol, activeConnection)
            } else {
                viewModel.openFile(item)
            }
        },
        onItemLongClick = { item -> viewModel.toggleSelection(item) },
        onToggleSelectPath = { item -> viewModel.toggleSelection(item) },
        onOpenExternal = { viewModel.openInExternalApp(it) },
        onShareItem = { viewModel.shareItem(it) },
        onSendToVidForge = { viewModel.sendToVidForge(it) },
        onCopySingle = { viewModel.copyToClipboard(it, isMove = false) },
        onMoveSingle = { viewModel.copyToClipboard(it, isMove = true) },
        onRenameItem = { item, newName -> viewModel.renameItem(item, newName) },
        onDeleteItem = { viewModel.deleteItem(it) },
        onSetItemFolderA = { viewModel.setFolderAsSearchTarget(it, asFolderB = false) },
        onSetItemFolderB = { viewModel.setFolderAsSearchTarget(it, asFolderB = true) },
        onPromptCredentials = { host, port, user, pass, isAnon ->
            viewModel.updateActiveConnectionCredentials(user, pass, isAnon, activeConnection?.shareName ?: "")
        }
    )
}

private const val TRANSFER_DONE_HOLD_MS = 800L
private val SEARCH_SIZE_OPTIONS_MB = listOf(0L, 10L, 100L, 500L, 1024L)

@Composable
private fun searchSizeLabel(mb: Long): String = when {
    mb <= 0L -> stringResource(R.string.explorer_cualquier_tamano)
    mb >= 1024L -> "≥ ${mb / 1024L} GB"
    else -> "≥ $mb MB"
}

@Composable
private fun TransferProgressSection(job: TransferJob, activeCount: Int, onClick: () -> Unit) {
    val isActive = job.status == TransferStatus.RUNNING || job.status == TransferStatus.QUEUED
    val progress = if (job.status == TransferStatus.COMPLETED) 1f else job.progress
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = when {
                    !isActive -> stringResource(job.status.labelRes)
                    activeCount > 1 -> stringResource(R.string.explorer_transferencias_2, activeCount, job.currentFileName.ifBlank { stringResource(R.string.explorer_procesando) })
                    else -> job.currentFileName.ifBlank { stringResource(R.string.explorer_procesando) }
                },
                color = TextPrimary,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = if (isActive) "${(progress * 100).toInt()}% • ${job.speedFormatted}" else "${(progress * 100).toInt()}%",
                color = Aqua,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold
            )
        }
        AppProgressBar(progress = progress * 100f)
    }
}

@Composable
private fun ExplorerSearchTools(
    filters: ExplorerSearchFilters,
    sortField: SortField,
    sortAsc: Boolean,
    onFiltersChange: (ExplorerSearchFilters) -> Unit,
    onSetSorting: (SortField, Boolean) -> Unit
) {
    var showCategoryMenu by remember { mutableStateOf(false) }
    var showSizeMenu by remember { mutableStateOf(false) }
    var showSortMenu by remember { mutableStateOf(false) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        SelectChip(
            text = stringResource(R.string.explorer_subcarpetas),
            icon = Icons.Default.Folder,
            selected = filters.includeSubfolders,
            onClick = { onFiltersChange(filters.copy(includeSubfolders = !filters.includeSubfolders)) },
            accent = Aqua
        )
        Box {
            SelectChip(
                text = if (filters.category == FileCategory.ALL) stringResource(R.string.smart_search_tipo) else stringResource(filters.category.labelRes),
                icon = Icons.Default.Tune,
                selected = filters.category != FileCategory.ALL,
                onClick = { showCategoryMenu = true },
                accent = Aqua
            )
            GlassDropdownMenu(expanded = showCategoryMenu, onDismissRequest = { showCategoryMenu = false }) {
                FileCategory.entries.forEach { category ->
                    DropdownMenuItem(
                        text = { Text(stringResource(category.labelRes), color = TextPrimary, fontSize = 13.sp) },
                        onClick = {
                            onFiltersChange(filters.copy(category = category))
                            showCategoryMenu = false
                        }
                    )
                }
            }
        }
        Box {
            SelectChip(
                text = if (filters.minSizeMB > 0L) searchSizeLabel(filters.minSizeMB) else stringResource(R.string.smart_search_tamano),
                icon = Icons.Default.Storage,
                selected = filters.minSizeMB > 0L,
                onClick = { showSizeMenu = true },
                accent = Aqua
            )
            GlassDropdownMenu(expanded = showSizeMenu, onDismissRequest = { showSizeMenu = false }) {
                SEARCH_SIZE_OPTIONS_MB.forEach { mb ->
                    DropdownMenuItem(
                        text = { Text(searchSizeLabel(mb), color = TextPrimary, fontSize = 13.sp) },
                        onClick = {
                            onFiltersChange(filters.copy(minSizeMB = mb))
                            showSizeMenu = false
                        }
                    )
                }
            }
        }
        Box {
            SelectChip(
                text = "${stringResource(sortField.labelRes)} ${if (sortAsc) "↑" else "↓"}",
                icon = Icons.AutoMirrored.Filled.Sort,
                selected = false,
                onClick = { showSortMenu = true },
                accent = Violet
            )
            GlassDropdownMenu(expanded = showSortMenu, onDismissRequest = { showSortMenu = false }) {
                SortField.entries.forEach { field ->
                    DropdownMenuItem(
                        text = {
                            val arrow = if (sortField == field) (if (sortAsc) " ↑" else " ↓") else ""
                            Text(stringResource(R.string.explorer_ordenar_por, stringResource(field.labelRes), arrow), color = TextPrimary, fontSize = 13.sp)
                        },
                        onClick = {
                            onSetSorting(field, if (sortField == field) !sortAsc else field.defaultAscending)
                            showSortMenu = false
                        }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ExplorerScreenContent(
    currentPath: String,
    currentProtocol: StorageProtocol,
    activeConnection: NetworkConnection?,
    activeShortcutKey: String?,
    rememberedTabPaths: Map<String, String>,
    items: List<VfsItem>,
    isLoading: Boolean,
    errorText: String?,
    needsCredentials: Boolean = false,
    quickFilter: String,
    isSearchOpen: Boolean = false,
    searchFilters: ExplorerSearchFilters = ExplorerSearchFilters(),
    searchTab: ExplorerSearchTab? = null,
    shownSearchTab: ExplorerSearchTab? = null,
    sortField: SortField,
    sortAsc: Boolean,
    isGrid: Boolean,
    clipboard: ClipboardState,
    selectedPaths: Set<String>,
    savedConnections: List<NetworkConnection>,
    confirmBeforeDelete: Boolean = true,
    hasAllFilesAccess: Boolean = true,
    onRequestStoragePermissions: () -> Unit = {},
    modifier: Modifier = Modifier,
    vfsManager: VfsManager? = null,
    getShortcutRootPath: (String) -> String = { "/" },
    onConnectAndBrowseNetwork: (NetworkConnection) -> Unit = {},
    onResetTabToRoot: (String, NetworkConnection?, String?) -> Unit = { _, _, _ -> },
    onOpenQuickLocalFolder: (String?) -> Unit = {},
    storageVolumes: List<com.maez.qubitexplorer.services.ExternalVolume> = emptyList(),
    onOpenVolume: (com.maez.qubitexplorer.services.ExternalVolume) -> Unit = {},
    watches: List<com.maez.qubitexplorer.services.WatchNode> = emptyList(),
    onOpenWatch: (com.maez.qubitexplorer.services.WatchNode) -> Unit = {},
    onNavigateUp: () -> Unit = {},
    onNavigateToPath: (String) -> Unit = {},
    onRefreshDirectory: () -> Unit = {},
    onCreateFolder: (String) -> Unit = {},
    onSetFolderA: () -> Unit = {},
    onSetFolderB: () -> Unit = {},
    onClearSelection: () -> Unit = {},
    revealPath: String? = null,
    onRevealHandled: () -> Unit = {},
    onSelectAll: (List<VfsItem>) -> Unit = {},
    onCopySelected: () -> Unit = {},
    onCutSelected: () -> Unit = {},
    onShareSelected: () -> Unit = {},
    onDeleteSelected: () -> Unit = {},
    onPasteClipboard: () -> Unit = {},
    onClearClipboard: () -> Unit = {},
    onSetQuickFilter: (String) -> Unit = {},
    onOpenSearch: () -> Unit = {},
    onCloseSearch: () -> Unit = {},
    onSetSearchFilters: (ExplorerSearchFilters) -> Unit = {},
    onOpenSearchTab: () -> Unit = {},
    onCloseSearchTab: () -> Unit = {},
    onSetSorting: (SortField, Boolean) -> Unit = { _, _ -> },
    onToggleGridView: () -> Unit = {},
    onItemClick: (VfsItem) -> Unit = {},
    onItemLongClick: (VfsItem) -> Unit = {},
    onToggleSelectPath: (VfsItem) -> Unit = {},
    onOpenExternal: (VfsItem) -> Unit = {},
    onShareItem: (VfsItem) -> Unit = {},
    onSendToVidForge: (VfsItem) -> Unit = {},
    onCopySingle: (VfsItem) -> Unit = {},
    onMoveSingle: (VfsItem) -> Unit = {},
    onRenameItem: (VfsItem, String) -> Unit = { _, _ -> },
    onDeleteItem: (VfsItem) -> Unit = {},
    onSetItemFolderA: (VfsItem) -> Unit = {},
    onSetItemFolderB: (VfsItem) -> Unit = {},
    onPromptCredentials: (String, Int, String, String, Boolean) -> Unit = { _, _, _, _, _ -> }
) {
    val isSelectionMode = selectedPaths.isNotEmpty()

    var showNewFolderDialog by remember { mutableStateOf(false) }
    var newFolderName by remember { mutableStateOf("") }

    var renameTarget by remember { mutableStateOf<VfsItem?>(null) }
    var renameText by remember { mutableStateOf("") }

    var propertyItem by remember { mutableStateOf<VfsItem?>(null) }
    var itemToDeleteConfirm by remember { mutableStateOf<VfsItem?>(null) }
    var showDeleteSelectedConfirm by remember { mutableStateOf(false) }

    var showSortMenu by remember { mutableStateOf(false) }
    var showCredentialsDialog by remember { mutableStateOf(false) }
    var showTransfersSheet by remember { mutableStateOf(false) }

    val searchFocusRequester = remember { FocusRequester() }

    // Con texto: primero coincidencias de la carpeta actual y, al terminar el índice, también las de subcarpetas
    val deepResults = shownSearchTab?.results
    val isDeepSearching = shownSearchTab?.isSearching == true
    val isShowingResults = shownSearchTab != null
    val filteredItems = remember(items, quickFilter, deepResults) {
        when {
            deepResults != null -> deepResults
            quickFilter.isBlank() -> items
            else -> items.filter { it.name.contains(quickFilter, ignoreCase = true) }
        }
    }

    val now = System.currentTimeMillis()
    val (recentNetConns, olderNetConns) = remember(savedConnections, activeConnection, currentProtocol, now) {
        savedConnections.partition { conn ->
            (activeConnection?.id == conn.id && currentProtocol != StorageProtocol.LOCAL) ||
                (conn.lastUsedAt > 0L && (now - conn.lastUsedAt) <= ConnectionStorage.TAB_MEMORY_TIMEOUT_MS)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // 1. Accesos rápidos
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        // Pendrives, discos OTG y SD: algo temporal, así que asoman pegados al borde izquierdo
        // y salen del borde al conectarse (cada partición montada es un chip)
        var shownVolumes by remember { mutableStateOf(storageVolumes) }
        if (storageVolumes.isNotEmpty()) shownVolumes = storageVolumes
        AnimatedVisibility(
            visible = storageVolumes.isNotEmpty(),
            // El bloque entero (y su recorte animado) se extiende bajo el margen hasta el borde de la pantalla
            modifier = Modifier.layout { measurable, constraints ->
                val edge = 18.dp.roundToPx() // 16 de margen + 2 para esconder el borde izquierdo
                val p = measurable.measure(constraints)
                layout((p.width - edge).coerceAtLeast(0), p.height) { p.place(-edge, 0) }
            },
            // El chip entero sale del borde (con su punta redondeada siempre visible) mientras se abre el lugar
            enter = androidx.compose.animation.expandHorizontally(
                animationSpec = androidx.compose.animation.core.spring(dampingRatio = 0.75f, stiffness = 300f),
                expandFrom = Alignment.Start
            ) + androidx.compose.animation.slideInHorizontally(
                animationSpec = androidx.compose.animation.core.spring(dampingRatio = 0.75f, stiffness = 300f)
            ) { -it },
            exit = androidx.compose.animation.shrinkHorizontally(shrinkTowards = Alignment.Start) +
                androidx.compose.animation.slideOutHorizontally { -it }
        ) {
            Row(
                modifier = Modifier.padding(end = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                shownVolumes.forEachIndexed { index, vol ->
                    val isSelected = currentProtocol == StorageProtocol.LOCAL && activeShortcutKey == vol.key
                    val remembered = rememberedTabPaths[vol.key]
                    val isNotAtRoot = if (isSelected) currentPath != vol.path else remembered != null && remembered != vol.path
                    val first = index == 0
                    SelectChip(
                        text = vol.label,
                        icon = if (vol.isUsb) Icons.Default.Usb else Icons.Default.SdCard,
                        selected = isSelected,
                        onClick = { onOpenVolume(vol) },
                        accent = Aqua,
                        onClear = if (isNotAtRoot) {
                            { onResetTabToRoot(vol.key, null, null) }
                        } else null,
                        shape = if (first) androidx.compose.foundation.shape.RoundedCornerShape(topEnd = 50.dp, bottomEnd = 50.dp) else GlassChipShape,
                        startInset = if (first) 18.dp else 0.dp
                    )
                }
            }
        }
        Row(
            modifier = Modifier
                .weight(1f)
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Pestaña de resultados: se queda hasta que haya otra búsqueda o se cierre
            AnimatedVisibility(visible = searchTab != null, enter = Motion.inlineEnter, exit = Motion.inlineExit) {
                SelectChip(
                    text = stringResource(R.string.explorer_resultados, searchTab?.let { tab -> tab.query.ifEmpty { stringResource(if (tab.filters.category != FileCategory.ALL) tab.filters.category.labelRes else R.string.search_tab_filters) } }.orEmpty()),
                    icon = Icons.Default.Search,
                    selected = isShowingResults,
                    onClick = onOpenSearchTab,
                    accent = Aqua,
                    onClear = onCloseSearchTab
                )
            }

            // Relojes Wear OS con el agente de Qubit: se exploran como una ubicación más
            watches.forEach { watch ->
                val key = "WEAR_${watch.id}"
                val isSelected = currentProtocol == StorageProtocol.WEAR && activeShortcutKey == key
                val remembered = rememberedTabPaths[key]
                val isNotAtRoot = if (isSelected) currentPath != "/" else remembered != null && remembered != "/"
                SelectChip(
                    text = watch.name,
                    icon = Icons.Default.Watch,
                    selected = isSelected,
                    onClick = { onOpenWatch(watch) },
                    accent = Aqua,
                    onClear = if (isNotAtRoot) {
                        { onResetTabToRoot(key, com.maez.qubitexplorer.services.WearLink.connectionFor(watch), null) }
                    } else null
                )
            }

            @Composable
            fun renderNetworkChip(conn: NetworkConnection) {
                val key = "NET_${conn.id}"
                val rootPath = conn.initialPath.ifBlank { "/" }
                val isSelected = activeConnection?.id == conn.id && currentProtocol != StorageProtocol.LOCAL
                val remembered = rememberedTabPaths[key]
                val isNotAtRoot = if (isSelected) {
                    currentPath != rootPath
                } else {
                    remembered != null && remembered != rootPath
                }
                SelectChip(
                    text = "${conn.name} (${conn.protocol.name})",
                    icon = Icons.Default.Lan,
                    selected = isSelected,
                    onClick = { onConnectAndBrowseNetwork(conn) },
                    accent = Violet,
                    onClear = if (isNotAtRoot) {
                        { onResetTabToRoot(key, conn, null) }
                    } else null
                )
            }

            for (conn in recentNetConns) {
                renderNetworkChip(conn)
            }

            val localShortcuts = listOf(
                Triple("LOCAL_ROOT", stringResource(R.string.explorer_interno), null as String?) to (Icons.Default.PhoneAndroid to Aqua),
                Triple("LOCAL_Download", stringResource(R.string.explorer_descargas), "Download") to (Icons.Default.Download to Violet),
                Triple("LOCAL_DCIM", stringResource(R.string.explorer_camara), "DCIM/Camera") to (Icons.Default.CameraAlt to Aqua),
                Triple("LOCAL_Movies", stringResource(R.string.explorer_videos), "Movies") to (Icons.Default.Movie to Violet),
                Triple("LOCAL_Pictures", stringResource(R.string.explorer_imagenes), "Pictures") to (Icons.Default.Image to Aqua)
            )

            for ((info, style) in localShortcuts) {
                val (key, label, subFolder) = info
                val (icon, accent) = style
                val rootPath = getShortcutRootPath(key)
                val isSelected = currentProtocol == StorageProtocol.LOCAL && activeShortcutKey == key
                val remembered = rememberedTabPaths[key]
                val isNotAtRoot = if (isSelected) {
                    currentPath != rootPath
                } else {
                    remembered != null && remembered != rootPath
                }
                SelectChip(
                    text = label,
                    icon = icon,
                    selected = isSelected,
                    onClick = { onOpenQuickLocalFolder(subFolder) },
                    accent = accent,
                    onClear = if (isNotAtRoot) {
                        { onResetTabToRoot(key, null, subFolder) }
                    } else null
                )
            }

            for (conn in olderNetConns) {
                renderNetworkChip(conn)
            }
        }
        }

        // Sin separación propia: la del portapapeles va dentro del panel para animarse con él al cerrarse
        Column(Modifier.fillMaxWidth()) {
        // 2. Tarjeta de Carpeta Actual (Segmentos de ruta)
        GlassSurface(
            shape = GlassCardShape,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(GlassChipShape)
                        .background(Violet.copy(alpha = 0.18f))
                        .clickable { onNavigateUp() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.ArrowUpward,
                        contentDescription = stringResource(R.string.explorer_subir_nivel),
                        tint = Violet,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    val badge = when (currentProtocol) {
                        StorageProtocol.LOCAL -> stringResource(R.string.explorer_almacenamiento_local)
                        StorageProtocol.SMB -> stringResource(R.string.explorer_red_smb, activeConnection?.name ?: activeConnection?.host.orEmpty())
                        StorageProtocol.FTP -> stringResource(R.string.explorer_red_ftp, activeConnection?.name ?: activeConnection?.host.orEmpty())
                        StorageProtocol.WEAR -> stringResource(R.string.explorer_reloj, activeConnection?.name.orEmpty())
                    }
                    Text(
                        text = badge,
                        color = Violet,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val rootLabel = stringResource(R.string.main_view_model_raiz)
                        val internalLabel = stringResource(R.string.explorer_interno)
                        val segments = remember(currentPath, currentProtocol, rootLabel, internalLabel, storageVolumes) {
                            parseBreadcrumbs(currentPath, currentProtocol, rootLabel, internalLabel, storageVolumes)
                        }
                        segments.forEachIndexed { idx, segment ->
                            if (idx > 0) {
                                Text(" › ", color = TextMuted, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                            val isLast = idx == segments.lastIndex
                            Text(
                                text = segment.label,
                                color = if (isLast) TextPrimary else TextMuted,
                                fontSize = 13.sp,
                                fontWeight = if (isLast) FontWeight.Bold else FontWeight.Medium,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .then(
                                        if (!isLast) Modifier.clickable { onNavigateToPath(segment.fullPath) }
                                        else Modifier
                                    )
                                    .padding(horizontal = 3.dp, vertical = 1.dp)
                            )
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                    GlassIconButton(icon = Icons.Default.Storage, onClick = onSetFolderA, tint = WarningAmber, contentDescription = stringResource(R.string.explorer_archivos_pesados_de_esta_carpeta))
                    GlassIconButton(icon = Icons.AutoMirrored.Filled.CompareArrows, onClick = onSetFolderB, tint = Aqua, contentDescription = stringResource(R.string.explorer_comparar_dups_b))
                }
            }
        }



        // 4. Portapapeles flotante
        // Se expande con el progreso de la transferencia y se contrae al terminar
        val transferJobs by TransferManager.jobs.collectAsState()
        val activeTransferJobs = remember(transferJobs) {
            transferJobs.filter { it.status == TransferStatus.RUNNING || it.status == TransferStatus.QUEUED }
        }
        val hasActiveTransfers = activeTransferJobs.isNotEmpty()
        var shownJobId by remember { mutableStateOf<String?>(null) }
        var showTransferProgress by remember { mutableStateOf(false) }
        var lastClipboard by remember { mutableStateOf(clipboard) }
        LaunchedEffect(activeTransferJobs.firstOrNull()?.id) {
            activeTransferJobs.firstOrNull()?.let { shownJobId = it.id }
        }
        LaunchedEffect(clipboard) {
            if (clipboard.items.isNotEmpty()) lastClipboard = clipboard
        }
        LaunchedEffect(hasActiveTransfers) {
            if (hasActiveTransfers) {
                showTransferProgress = true
            } else if (showTransferProgress) {
                delay(TRANSFER_DONE_HOLD_MS) // Deja ver el resultado antes de contraerse
                showTransferProgress = false
            }
        }
        val shownJob = transferJobs.firstOrNull { it.id == shownJobId }

        AnimatedVisibility(
            visible = clipboard.items.isNotEmpty() || showTransferProgress,
            enter = Motion.progressEnter,
            exit = if (shownJob != null) Motion.progressExit else Motion.panelExit
        ) {
            GlassSurface(
                shape = GlassChipShape,
                borderColor = Aqua,
                modifier = Modifier
                    .padding(top = 10.dp)
                    .fillMaxWidth()
            ) {
                Column(Modifier.fillMaxWidth()) {
                AnimatedVisibility(visible = clipboard.items.isNotEmpty(), enter = Motion.progressEnter, exit = Motion.progressExit) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    val shownClipboard = if (clipboard.items.isNotEmpty()) clipboard else lastClipboard
                    val actionLabel = if (shownClipboard.isMove) stringResource(R.string.explorer_mover) else stringResource(R.string.explorer_copiar)
                    val summaryLabel = if (shownClipboard.items.size == 1) {
                        shownClipboard.items.first().name
                    } else {
                        stringResource(R.string.explorer_elementos, shownClipboard.items.size)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(
                            imageVector = if (shownClipboard.isMove) Icons.Default.ContentCut else Icons.Default.ContentCopy,
                            contentDescription = null,
                            tint = Aqua,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "$actionLabel: $summaryLabel",
                            color = TextPrimary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        SecondaryButton(
                            text = stringResource(R.string.explorer_pegar_aqui),
                            icon = Icons.Default.ContentPaste,
                            onClick = onPasteClipboard,
                            tint = Aqua
                        )
                        IconButton(onClick = onClearClipboard, modifier = Modifier.size(32.dp)) {
                            Icon(Icons.Default.Close, contentDescription = stringResource(R.string.explorer_cancelar), tint = Danger, modifier = Modifier.size(18.dp))
                        }
                    }
                }
                }
                AnimatedVisibility(visible = showTransferProgress, enter = Motion.progressEnter, exit = Motion.progressExit) {
                    shownJob?.let { job ->
                        TransferProgressSection(
                            job = job,
                            activeCount = activeTransferJobs.size,
                            onClick = { showTransfersSheet = true }
                        )
                    }
                }
                }
            }
        }

        }

        // 5. Barra de herramientas: la lupa se expande empujando los iconos, que se agrupan en un botón
        val showSearch = isSearchOpen
        val collapseSearch = onCloseSearch
        // Al seleccionar, la barra de selección entra desde la izquierda y ocupa el lugar de las herramientas
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
        ) {
            androidx.compose.animation.AnimatedVisibility(visible = !isSelectionMode, enter = Motion.toolsEnter, exit = Motion.toolsExit) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                    Box(modifier = Modifier.animateContentSize(animationSpec = Motion.elastic())) {
                        if (showSearch) {
                            GlassSearchField(
                                value = quickFilter,
                                onValueChange = onSetQuickFilter,
                                placeholder = stringResource(R.string.explorer_buscar_aqui_y_en_subcarpetas),
                                height = 48.dp,
                                focusRequester = searchFocusRequester,
                                onClose = { collapseSearch() },
                                modifier = Modifier.fillMaxWidth()
                            )
                            LaunchedEffect(Unit) {
                                // Al volver a la pestaña de resultados no se abre el teclado
                                if (quickFilter.isBlank()) searchFocusRequester.requestFocus()
                            }
                        } else {
                            GlassIconButton(
                                icon = Icons.Default.Search,
                                onClick = onOpenSearch,
                                tint = Aqua,
                                contentDescription = stringResource(R.string.explorer_buscar)
                            )
                        }
                    }
                }

                // Iconos agrupados mientras se busca: tocar el botón los devuelve a su sitio
                AnimatedVisibility(
                    visible = showSearch,
                    enter = Motion.popEnter + Motion.inlineEnter,
                    exit = Motion.popExit + Motion.inlineExit
                ) {
                    GlassIconButton(
                        icon = Icons.Default.Tune,
                        onClick = { collapseSearch() },
                        tint = Violet,
                        contentDescription = stringResource(R.string.explorer_mostrar_herramientas),
                        modifier = Modifier.padding(start = 8.dp)
                    )
                }

                AnimatedVisibility(
                    visible = !showSearch,
                    enter = Motion.inlineEnter,
                    exit = Motion.inlineExit
                ) {
                    Row(
                        modifier = Modifier.padding(start = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box {
                            GlassIconButton(
                                icon = Icons.AutoMirrored.Filled.Sort,
                                onClick = { showSortMenu = true },
                                tint = Violet,
                                contentDescription = stringResource(R.string.explorer_ordenar)
                            )
                            GlassDropdownMenu(
                                expanded = showSortMenu,
                                onDismissRequest = { showSortMenu = false }
                            ) {
                                SortField.entries.forEach { field ->
                                    DropdownMenuItem(
                                        text = {
                                            val arrow = if (sortField == field) (if (sortAsc) " ↑" else " ↓") else ""
                                            Text(stringResource(R.string.explorer_ordenar_por_2, stringResource(field.labelRes), arrow), color = TextPrimary, fontSize = 13.sp)
                                        },
                                        onClick = {
                                            val nextAsc = if (sortField == field) !sortAsc else field.defaultAscending
                                            onSetSorting(field, nextAsc)
                                            showSortMenu = false
                                        }
                                    )
                                }
                            }
                        }

                        GlassIconButton(
                            icon = Icons.Default.Refresh,
                            onClick = onRefreshDirectory,
                            tint = TextMuted,
                            contentDescription = stringResource(R.string.explorer_actualizar)
                        )

                        GlassIconButton(
                            icon = Icons.Default.CreateNewFolder,
                            onClick = { showNewFolderDialog = true },
                            tint = Aqua,
                            contentDescription = stringResource(R.string.explorer_nueva_carpeta)
                        )

                        GlassIconButton(
                            icon = if (isGrid) Icons.AutoMirrored.Filled.ViewList else Icons.Default.GridView,
                            onClick = onToggleGridView,
                            tint = Violet,
                            contentDescription = stringResource(R.string.explorer_cambiar_vista)
                        )
                    }
                }
            }
            }
            androidx.compose.animation.AnimatedVisibility(
                visible = isSelectionMode,
                enter = Motion.selectionBarEnter,
                exit = Motion.selectionBarExit,
                modifier = Modifier.matchParentSize()
            ) {
                GlassSurface(
                    shape = GlassChipShape,
                    fillColor = PopupSurface,
                    borderColor = Violet,
                    modifier = Modifier.fillMaxSize()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            IconButton(onClick = onClearSelection, modifier = Modifier.size(32.dp)) {
                                Icon(Icons.Default.Close, contentDescription = stringResource(R.string.explorer_cancelar_seleccion), tint = TextMuted, modifier = Modifier.size(18.dp))
                            }
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = stringResource(R.string.explorer_sel, selectedPaths.size),
                                color = Violet,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = {
                                    if (selectedPaths.size == filteredItems.size) {
                                        onClearSelection()
                                    } else {
                                        onSelectAll(filteredItems)
                                    }
                                },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(Icons.Default.SelectAll, contentDescription = stringResource(R.string.explorer_seleccionar_todo), tint = TextPrimary, modifier = Modifier.size(18.dp))
                            }
                            IconButton(onClick = onCopySelected, modifier = Modifier.size(32.dp)) {
                                Icon(Icons.Default.ContentCopy, contentDescription = stringResource(R.string.explorer_copiar), tint = Violet, modifier = Modifier.size(18.dp))
                            }
                            IconButton(onClick = onCutSelected, modifier = Modifier.size(32.dp)) {
                                Icon(Icons.Default.ContentCut, contentDescription = stringResource(R.string.explorer_mover), tint = Aqua, modifier = Modifier.size(18.dp))
                            }
                            IconButton(onClick = onShareSelected, modifier = Modifier.size(32.dp)) {
                                Icon(Icons.Default.Share, contentDescription = stringResource(R.string.explorer_compartir), tint = Violet, modifier = Modifier.size(18.dp))
                            }
                            IconButton(
                                onClick = {
                                    if (confirmBeforeDelete) {
                                        showDeleteSelectedConfirm = true
                                    } else {
                                        onDeleteSelected()
                                    }
                                },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(Icons.Default.Delete, contentDescription = stringResource(R.string.explorer_eliminar), tint = Danger, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        }

        // Herramientas de búsqueda: se quedan a la vista junto con los resultados
        AnimatedVisibility(visible = showSearch, enter = Motion.panelEnter, exit = Motion.panelExit) {
            ExplorerSearchTools(
                filters = searchFilters,
                sortField = sortField,
                sortAsc = sortAsc,
                onFiltersChange = onSetSearchFilters,
                onSetSorting = onSetSorting
            )
        }

        Text(
            text = when {
                isDeepSearching -> stringResource(R.string.explorer_resultados_buscando, filteredItems.size)
                deepResults != null && searchFilters.includeSubfolders -> stringResource(R.string.explorer_resultados_incluye_subcarpetas, filteredItems.size)
                deepResults != null -> stringResource(R.string.explorer_resultados_en_esta_carpeta, filteredItems.size)
                quickFilter.isBlank() -> stringResource(R.string.explorer_elementos, filteredItems.size)
                else -> stringResource(R.string.explorer_resultados_en_esta_carpeta, filteredItems.size)
            },
            color = TextMuted,
            fontSize = 12.sp,
            modifier = Modifier.padding(start = 4.dp, top = 2.dp)
        )

        if (isLoading && !isShowingResults) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = Aqua, strokeWidth = 3.dp, modifier = Modifier.size(36.dp))
            }
        } else if (errorText != null && !isShowingResults) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .weight(1f)
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                EmptyState(
                    icon = Icons.Default.Folder,
                    title = stringResource(R.string.explorer_no_se_pudo_acceder_a),
                    message = errorText,
                    tint = Danger
                )
                if (currentProtocol != StorageProtocol.LOCAL && needsCredentials) {
                    Spacer(Modifier.height(12.dp))
                    PrimaryButton(
                        text = stringResource(R.string.explorer_ingresar_usuario_y_contrasena),
                        icon = Icons.Default.Key,
                        onClick = { showCredentialsDialog = true }
                    )
                }
            }
        } else if (filteredItems.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                EmptyState(
                    icon = Icons.Default.Folder,
                    title = if (quickFilter.isBlank() && !isShowingResults) stringResource(R.string.components_carpeta_vacia) else stringResource(R.string.explorer_sin_coincidencias),
                    message = if (isDeepSearching) stringResource(R.string.explorer_buscando) else if (quickFilter.isBlank() && !isShowingResults) stringResource(R.string.explorer_no_hay_elementos_en_esta) else stringResource(R.string.explorer_no_hay_archivos_ni_carpetas)
                )
            }
        } else {
            val lazyListState = rememberLazyListState()
            val lazyGridState = rememberLazyGridState()
            val holdScope = rememberCoroutineScope()
            // Posición de la lista en pantalla: se mueve cuando aparece la barra o se compactan las herramientas
            var listTop by remember { mutableIntStateOf(0) }

            val dragSelection = remember { DragSelection() }

            // "Abrir ubicación" desde otra app: desplazar la lista hasta el archivo pedido
            LaunchedEffect(revealPath, filteredItems) {
                val target = revealPath ?: return@LaunchedEffect
                val index = filteredItems.indexOfFirst { it.path == target }
                if (index >= 0) {
                    if (isGrid) lazyGridState.animateScrollToItem(index) else lazyListState.animateScrollToItem(index)
                    onRevealHandled()
                }
            }

            val updatedItems by rememberUpdatedState(filteredItems)
            val updatedSelectedPaths by rememberUpdatedState(selectedPaths)

            val dragGestureModifier = Modifier.dragToSelect(
                scrollState = if (isGrid) lazyGridState else lazyListState,
                keyAt = { offset ->
                    if (isGrid) {
                        lazyGridState.layoutInfo.visibleItemsInfo.firstOrNull {
                            offset.x >= it.offset.x && offset.x <= (it.offset.x + it.size.width) &&
                                offset.y >= it.offset.y && offset.y <= (it.offset.y + it.size.height)
                        }?.key
                    } else {
                        lazyListState.layoutInfo.visibleItemsInfo.firstOrNull {
                            offset.y >= it.offset && offset.y <= (it.offset + it.size)
                        }?.key
                    }
                },
                onSelectionStart = { key ->
                    val startItem = updatedItems.firstOrNull { it.path == key } ?: return@dragToSelect
                    dragSelection.begin(startItem.path, updatedSelectedPaths)
                    onToggleSelectPath(startItem)
                },
                onDragOver = { startKey, currentKey ->
                    val items = updatedItems
                    dragSelection.update(items.map { it.path }, startKey, currentKey) { i ->
                        onToggleSelectPath(items[i])
                    }
                }
            )

            if (isGrid) {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(110.dp),
                    state = lazyGridState,
                    modifier = Modifier
                        .fillMaxSize()
                        .weight(1f)
                        .onGloballyPositioned { listTop = it.positionInRoot().y.toInt() }
                        .then(dragGestureModifier),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    itemsIndexed(filteredItems, key = { _, item -> item.path }) { _, item ->
                        val isSelected = item.path in selectedPaths
                        ExplorerGridCard(
                            item = item,
                            isSelected = isSelected,
                            isSelectionMode = isSelectionMode,
                            vfsManager = vfsManager,
                            connection = activeConnection,
                            onClick = { onItemClick(item) },
                            onLongClick = {}, // Lo gestiona dragToSelect
                            onToggleSelect = { onToggleSelectPath(item) },
                            onOpenExternal = { onOpenExternal(item) },
                            onShare = { onShareItem(item) },
                            onSendToVidForge = { onSendToVidForge(item) },
                            onCopy = { onCopySingle(item) },
                            onMove = { onMoveSingle(item) },
                            onRename = {
                                renameTarget = item
                                renameText = item.name
                            },
                            onDelete = {
                                if (confirmBeforeDelete) {
                                    itemToDeleteConfirm = item
                                } else {
                                    onDeleteItem(item)
                                }
                            },
                            onSetFolderA = { onSetItemFolderA(item) },
                            onSetFolderB = { onSetItemFolderB(item) },
                            onShowProperties = { propertyItem = item }
                        )
                    }
                }
            } else {
                LazyColumn(
                    state = lazyListState,
                    modifier = Modifier
                        .fillMaxSize()
                        .weight(1f)
                        .onGloballyPositioned { listTop = it.positionInRoot().y.toInt() }
                        .then(dragGestureModifier),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    itemsIndexed(filteredItems, key = { _, item -> item.path }) { _, item ->
                        val isSelected = item.path in selectedPaths
                        ExplorerListRow(
                            item = item,
                            location = if (isShowingResults) item.parentPath else null,
                            isSelected = isSelected,
                            isSelectionMode = isSelectionMode,
                            vfsManager = vfsManager,
                            connection = activeConnection,
                            onClick = { onItemClick(item) },
                            onLongClick = {}, // Lo gestiona dragToSelect
                            onToggleSelect = { onToggleSelectPath(item) },
                            onOpenExternal = { onOpenExternal(item) },
                            onShare = { onShareItem(item) },
                            onSendToVidForge = { onSendToVidForge(item) },
                            onCopy = { onCopySingle(item) },
                            onMove = { onMoveSingle(item) },
                            onRename = {
                                renameTarget = item
                                renameText = item.name
                            },
                            onDelete = {
                                if (confirmBeforeDelete) {
                                    itemToDeleteConfirm = item
                                } else {
                                    onDeleteItem(item)
                                }
                            },
                            onSetFolderA = { onSetItemFolderA(item) },
                            onSetFolderB = { onSetItemFolderB(item) },
                            onShowProperties = { propertyItem = item }
                        )
                    }
                }
            }
        }
    }

    // Modal Crear Nueva Carpeta
    if (showNewFolderDialog) {
        GlassAlertDialog(
            onDismissRequest = { showNewFolderDialog = false },
            title = { Text(stringResource(R.string.explorer_crear_nueva_carpeta), color = TextPrimary) },
            text = {
                OutlinedTextField(
                    value = newFolderName,
                    onValueChange = { newFolderName = it },
                    label = { Text(stringResource(R.string.explorer_nombre_de_carpeta)) },
                    singleLine = true,
                    colors = appTextFieldColors()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (newFolderName.isNotBlank()) {
                            onCreateFolder(newFolderName.trim())
                            newFolderName = ""
                            showNewFolderDialog = false
                        }
                    }
                ) {
                    Text(stringResource(R.string.explorer_crear))
                }
            },
            dismissButton = {
                TextButton(onClick = { showNewFolderDialog = false }) {
                    Text(stringResource(R.string.explorer_cancelar), color = TextMuted)
                }
            }
        )
    }

    // Modal Renombrar Elemento
    renameTarget?.let { item ->
        GlassAlertDialog(
            onDismissRequest = { renameTarget = null },
            title = { Text(stringResource(R.string.explorer_renombrar_elemento), color = TextPrimary) },
            text = {
                OutlinedTextField(
                    value = renameText,
                    onValueChange = { renameText = it },
                    label = { Text(stringResource(R.string.explorer_nuevo_nombre)) },
                    singleLine = true,
                    colors = appTextFieldColors()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (renameText.isNotBlank() && renameText != item.name) {
                            onRenameItem(item, renameText.trim())
                            renameTarget = null
                        }
                    }
                ) {
                    Text(stringResource(R.string.explorer_guardar))
                }
            },
            dismissButton = {
                TextButton(onClick = { renameTarget = null }) {
                    Text(stringResource(R.string.explorer_cancelar), color = TextMuted)
                }
            }
        )
    }

    // Diálogo de Propiedades (metadatos detallados: EXIF, GPS, multimedia, hashes)
    propertyItem?.let { item ->
        val conn = item.connectionId?.let { id -> savedConnections.find { it.id == id } } ?: activeConnection
        com.maez.qubitexplorer.ui.components.PropertiesDialog(
            item = item,
            vfsManager = vfsManager,
            connection = conn,
            onDismiss = { propertyItem = null }
        )
    }

    // Diálogo de Confirmación Eliminar Un Elemento
    itemToDeleteConfirm?.let { item ->
        GlassAlertDialog(
            onDismissRequest = { itemToDeleteConfirm = null },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconBubble(icon = Icons.Default.Delete, tint = Danger, size = 32.dp)
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.explorer_confirmar_eliminacion), color = TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                }
            },
            text = {
                Text(stringResource(R.string.explorer_estas_seguro_de_que_deseas, item.name),
                    color = TextMuted,
                    fontSize = 13.sp,
                    lineHeight = 16.sp
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    itemToDeleteConfirm = null
                    onDeleteItem(item)
                }) {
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

    // Diálogo de Confirmación Eliminar Selección Múltiple
    if (showDeleteSelectedConfirm) {
        GlassAlertDialog(
            onDismissRequest = { showDeleteSelectedConfirm = false },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconBubble(icon = Icons.Default.Delete, tint = Danger, size = 32.dp)
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.explorer_eliminar_elementos_seleccionados), color = TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                }
            },
            text = {
                Text(stringResource(R.string.explorer_estas_seguro_de_que_deseas_2, selectedPaths.size),
                    color = TextMuted,
                    fontSize = 13.sp,
                    lineHeight = 16.sp
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    showDeleteSelectedConfirm = false
                    onDeleteSelected()
                }) {
                    Text(stringResource(R.string.explorer_eliminar_elementos, selectedPaths.size), color = Danger, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteSelectedConfirm = false }) {
                    Text(stringResource(R.string.explorer_cancelar), color = TextMuted)
                }
            }
        )
    }

    // Modal para Credenciales cuando falla acceso
    if (showCredentialsDialog) {
        var userVal by remember { mutableStateOf(activeConnection?.username ?: "") }
        var passVal by remember { mutableStateOf(activeConnection?.password ?: "") }
        var isAnonVal by remember { mutableStateOf(activeConnection?.anonymous ?: false) }

        GlassAlertDialog(
            onDismissRequest = { showCredentialsDialog = false },
            title = { Text(stringResource(R.string.explorer_credenciales_de_acceso_a_red), color = TextPrimary, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = stringResource(R.string.explorer_la_conexion_a_requiere_autenticacion, activeConnection?.name ?: currentPath),
                        color = TextMuted,
                        fontSize = 12.sp
                    )

                    Switch(
                        checked = isAnonVal,
                        onCheckedChange = { isAnonVal = it }
                    )

                    if (!isAnonVal) {
                        OutlinedTextField(
                            value = userVal,
                            onValueChange = { userVal = it },
                            label = { Text(stringResource(R.string.explorer_usuario)) },
                            singleLine = true,
                            colors = appTextFieldColors()
                        )
                        OutlinedTextField(
                            value = passVal,
                            onValueChange = { passVal = it },
                            label = { Text(stringResource(R.string.explorer_contrasena)) },
                            singleLine = true,
                            visualTransformation = PasswordVisualTransformation(),
                            colors = appTextFieldColors()
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val host = activeConnection?.host ?: ""
                        val port = activeConnection?.port ?: 445
                        onPromptCredentials(host, port, userVal, passVal, isAnonVal)
                        showCredentialsDialog = false
                    }
                ) {
                    Text(stringResource(R.string.explorer_reintentar_acceso))
                }
            },
            dismissButton = {
                TextButton(onClick = { showCredentialsDialog = false }) {
                    Text(stringResource(R.string.explorer_cancelar), color = TextMuted)
                }
            }
        )
    }

    // Modal / Diálogo de Conflictos de Archivos
    val activeConflict by TransferManager.activeConflict.collectAsState()
    if (activeConflict != null) {
        val conflict = activeConflict!!
        var applyToAll by remember { mutableStateOf(false) }

        GlassAlertDialog(
            onDismissRequest = {
                conflict.onResolve(ConflictResolution.SKIP, false)
            },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconBubble(icon = Icons.Default.Info, tint = WarningAmber, size = 32.dp)
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.explorer_conflicto_de_archivo), color = TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = stringResource(R.string.explorer_el_archivo_ya_existe_en, conflict.fileName),
                        color = TextSecondary,
                        fontSize = 13.sp
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { applyToAll = !applyToAll }
                            .padding(vertical = 4.dp)
                    ) {
                        Switch(
                            checked = applyToAll,
                            onCheckedChange = { applyToAll = it }
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.explorer_aplicar_a_todos_los_conflictos),
                            color = TextPrimary,
                            fontSize = 12.sp
                        )
                    }
                }
            },
            confirmButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TextButton(onClick = { conflict.onResolve(ConflictResolution.KEEP_BOTH, applyToAll) }) {
                        Text(stringResource(R.string.explorer_mantener_ambos), color = Aqua, fontWeight = FontWeight.Bold)
                    }
                    TextButton(onClick = { conflict.onResolve(ConflictResolution.OVERWRITE, applyToAll) }) {
                        Text(stringResource(R.string.explorer_reemplazar), color = Danger, fontWeight = FontWeight.Bold)
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { conflict.onResolve(ConflictResolution.SKIP, applyToAll) }) {
                    Text(stringResource(R.string.explorer_omitir), color = TextMuted)
                }
            }
        )
    }

    // Hoja / Diálogo de Lista de Transferencias Activas y Finalizadas
    if (showTransfersSheet) {
        val allJobs by TransferManager.jobs.collectAsState()
        GlassAlertDialog(
            onDismissRequest = { showTransfersSheet = false },
            title = {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(stringResource(R.string.explorer_transferencias), color = TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    if (allJobs.any { it.status == TransferStatus.COMPLETED || it.status == TransferStatus.ERROR || it.status == TransferStatus.CANCELLED }) {
                        TextButton(onClick = { TransferManager.clearFinished() }) {
                            Text(stringResource(R.string.explorer_limpiar), color = Violet, fontSize = 12.sp)
                        }
                    }
                }
            },
            text = {
                if (allJobs.isEmpty()) {
                    Text(stringResource(R.string.explorer_no_hay_transferencias_activas_ni), color = TextMuted, fontSize = 13.sp)
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(280.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(allJobs.size) { idx ->
                            val job = allJobs[idx]
                            GlassSurface(
                                shape = GlassChipShape,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "${stringResource(job.type.labelRes)}: ${job.currentFileName.ifBlank { stringResource(R.string.explorer_elementos, job.totalFiles) }}",
                                            color = TextPrimary,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        if (job.status == TransferStatus.RUNNING || job.status == TransferStatus.QUEUED) {
                                            IconButton(
                                                onClick = { TransferManager.cancel(job.id) },
                                                modifier = Modifier.size(24.dp)
                                            ) {
                                                Icon(Icons.Default.Close, contentDescription = stringResource(R.string.explorer_cancelar), tint = Danger, modifier = Modifier.size(16.dp))
                                            }
                                        } else {
                                            Text(
                                                text = stringResource(job.status.labelRes),
                                                color = when (job.status) {
                                                    TransferStatus.COMPLETED -> Aqua
                                                    TransferStatus.ERROR -> Danger
                                                    TransferStatus.CANCELLED -> TextMuted
                                                    else -> Violet
                                                },
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }

                                    if (job.status == TransferStatus.RUNNING || job.status == TransferStatus.QUEUED) {
                                        AppProgressBar(progress = job.progress * 100f)
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(
                                                text = "${job.currentIndex}/${job.totalFiles} • ${formatBytes(job.bytesTransferred)}/${formatBytes(job.totalBytes)}",
                                                color = TextMuted,
                                                fontSize = 11.sp
                                            )
                                            Text(
                                                text = job.speedFormatted,
                                                color = Aqua,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showTransfersSheet = false }) {
                    Text(stringResource(R.string.close), color = Aqua)
                }
            },
            dismissButton = null
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ExplorerListRow(
    item: VfsItem,
    location: String? = null,
    isSelected: Boolean,
    isSelectionMode: Boolean,
    vfsManager: VfsManager? = null,
    connection: NetworkConnection? = null,
    onClick: () -> Unit = {},
    onLongClick: () -> Unit = {},
    onToggleSelect: () -> Unit = {},
    onOpenExternal: () -> Unit = {},
    onShare: () -> Unit = {},
    onSendToVidForge: () -> Unit = {},
    onCopy: () -> Unit = {},
    onMove: () -> Unit = {},
    onRename: () -> Unit = {},
    onDelete: () -> Unit = {},
    onSetFolderA: () -> Unit = {},
    onSetFolderB: () -> Unit = {},
    onShowProperties: () -> Unit = {}
) {
    var menuExpanded by remember { mutableStateOf(false) }

    GlassSurface(
        shape = GlassChipShape,
        fillColor = if (isSelected) SelectedViolet else GlassFill,
        borderColor = if (isSelected) SelectedVioletBorder else GlassBorder,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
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
                            contentDescription = stringResource(if (isSelected) R.string.a11y_deselect else R.string.a11y_select),
                            tint = if (isSelected) Violet else TextMuted,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(Modifier.width(4.dp))
                }
            }

            FileThumbnailBox(
                item = item,
                vfsManager = vfsManager,
                connection = connection,
                cornerRadius = 10.dp,
                showBadge = false,
                modifier = Modifier.size(42.dp)
            )

            Spacer(Modifier.width(12.dp))

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = item.name,
                    color = TextPrimary,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = listOfNotNull(if (item.isDirectory) stringResource(R.string.media_preview_carpeta) else item.sizeFormatted, location).joinToString(" · "),
                    color = TextMuted,
                    fontSize = 13.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Box {
                IconButton(onClick = { menuExpanded = true }, modifier = Modifier.size(26.dp)) {
                    Icon(Icons.Default.MoreVert, contentDescription = stringResource(R.string.explorer_menu), tint = TextMuted, modifier = Modifier.size(15.dp))
                }
                ItemContextMenu(
                    item = item,
                    expanded = menuExpanded,
                    onDismiss = { menuExpanded = false },
                    onToggleSelect = onToggleSelect,
                    onOpenExternal = onOpenExternal,
                    onShare = onShare,
                    onSendToVidForge = onSendToVidForge,
                    onCopy = onCopy,
                    onMove = onMove,
                    onRename = onRename,
                    onDelete = onDelete,
                    onSetFolderA = onSetFolderA,
                    onSetFolderB = onSetFolderB,
                    onShowProperties = onShowProperties
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ExplorerGridCard(
    item: VfsItem,
    isSelected: Boolean,
    isSelectionMode: Boolean,
    vfsManager: VfsManager? = null,
    connection: NetworkConnection? = null,
    onClick: () -> Unit = {},
    onLongClick: () -> Unit = {},
    onToggleSelect: () -> Unit = {},
    onOpenExternal: () -> Unit = {},
    onShare: () -> Unit = {},
    onSendToVidForge: () -> Unit = {},
    onCopy: () -> Unit = {},
    onMove: () -> Unit = {},
    onRename: () -> Unit = {},
    onDelete: () -> Unit = {},
    onSetFolderA: () -> Unit = {},
    onSetFolderB: () -> Unit = {},
    onShowProperties: () -> Unit = {}
) {
    var menuExpanded by remember { mutableStateOf(false) }

    // Tile compacto y uniforme: miniatura (o ícono por tipo) a sangre, con nombre y detalle superpuestos
    run {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(RoundedCornerShape(8.dp))
                .clickable(onClick = onClick)
        ) {
            FileThumbnailBox(
                item = item,
                vfsManager = vfsManager,
                connection = connection,
                cornerRadius = 0.dp,
                showBadge = false,
                showBorder = false,
                modifier = Modifier.fillMaxSize()
            )
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .background(
                        androidx.compose.ui.graphics.Brush.verticalGradient(
                            listOf(Color.Transparent, Color.Black.copy(alpha = 0.7f))
                        )
                    )
                    .padding(start = 5.dp, end = 5.dp, top = 10.dp, bottom = 3.dp)
            ) {
                Text(
                    text = item.name,
                    color = Color.White,
                    fontSize = 9.sp,
                    lineHeight = 10.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (item.isDirectory) stringResource(R.string.media_preview_carpeta)
                    else listOf(
                        Regex("""(?i)\.(tar\.\w+)$""").find(item.name)?.groupValues?.get(1)?.uppercase()
                            ?: item.extension.uppercase().take(5),
                        item.sizeFormatted
                    )
                        .filter { it.isNotBlank() }.joinToString(" · "),
                    color = Color.White.copy(alpha = 0.75f),
                    fontSize = 8.sp,
                    lineHeight = 9.sp,
                    maxLines = 1
                )
            }
            // Distintivo de tipo (color + ícono) para documentos, audio, etc., aun con miniatura
            if (!item.isDirectory && item.category != FileCategory.IMAGE && item.category != FileCategory.VIDEO && !isSelectionMode) {
                val style = com.maez.qubitexplorer.ui.components.fileTypeStyle(item)
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(3.dp)
                        .size(20.dp)
                        .clip(RoundedCornerShape(5.dp))
                        .background(style.color),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(style.icon, contentDescription = stringResource(style.labelRes), tint = Color.White, modifier = Modifier.size(13.dp))
                }
            }
            if (isSelected) {
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(Violet.copy(alpha = 0.28f))
                        .border(2.dp, Violet, RoundedCornerShape(8.dp))
                )
            }
            androidx.compose.animation.AnimatedVisibility(
                visible = isSelectionMode,
                enter = Motion.softPopEnter,
                exit = Motion.softPopExit,
                modifier = Modifier.align(Alignment.TopStart)
            ) {
                Icon(
                    imageVector = if (isSelected) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                    contentDescription = stringResource(R.string.a11y_select),
                    tint = if (isSelected) Violet else Color.White,
                    modifier = Modifier
                        .padding(3.dp)
                        .size(18.dp)
                        .clickable { onToggleSelect() }
                )
            }
            Box(modifier = Modifier.align(Alignment.TopEnd)) {
                Box(
                    modifier = Modifier
                        .padding(3.dp)
                        .size(20.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.45f))
                        .clickable { menuExpanded = true },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.MoreVert, contentDescription = stringResource(R.string.explorer_opciones), tint = Color.White, modifier = Modifier.size(13.dp))
                }
                ItemContextMenu(
                    item = item,
                    expanded = menuExpanded,
                    onDismiss = { menuExpanded = false },
                    onToggleSelect = onToggleSelect,
                    onOpenExternal = onOpenExternal,
                    onShare = onShare,
                    onSendToVidForge = onSendToVidForge,
                    onCopy = onCopy,
                    onMove = onMove,
                    onRename = onRename,
                    onDelete = onDelete,
                    onSetFolderA = onSetFolderA,
                    onSetFolderB = onSetFolderB,
                    onShowProperties = onShowProperties
                )
            }
        }
    }
}

@Composable
private fun ItemContextMenu(
    item: VfsItem,
    expanded: Boolean,
    onDismiss: () -> Unit,
    onToggleSelect: () -> Unit,
    onOpenExternal: () -> Unit,
    onShare: () -> Unit,
    onSendToVidForge: () -> Unit,
    onCopy: () -> Unit,
    onMove: () -> Unit,
    onRename: () -> Unit,
    onDelete: () -> Unit,
    onSetFolderA: () -> Unit,
    onSetFolderB: () -> Unit,
    onShowProperties: () -> Unit
) {
    GlassDropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismiss
    ) {
        DropdownMenuItem(
            text = { Text(stringResource(R.string.a11y_select), color = TextPrimary) },
            leadingIcon = { Icon(Icons.Default.CheckCircle, contentDescription = null, tint = Violet) },
            onClick = { onDismiss(); onToggleSelect() }
        )
        DropdownMenuItem(
            text = { Text(stringResource(R.string.explorer_detalles_propiedades), color = TextPrimary) },
            leadingIcon = { Icon(Icons.Default.Info, contentDescription = null, tint = Aqua) },
            onClick = { onDismiss(); onShowProperties() }
        )
        if (item.isDirectory) {
            DropdownMenuItem(
                text = { Text(stringResource(R.string.explorer_ver_archivos_pesados_aqui), color = TextPrimary) },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = Violet) },
                onClick = { onDismiss(); onSetFolderA() }
            )
            DropdownMenuItem(
                text = { Text(stringResource(R.string.explorer_comparar_duplicados_carpeta_b), color = TextPrimary) },
                leadingIcon = { Icon(Icons.AutoMirrored.Filled.CompareArrows, contentDescription = null, tint = Aqua) },
                onClick = { onDismiss(); onSetFolderB() }
            )
        } else {
            DropdownMenuItem(
                text = { Text(stringResource(R.string.explorer_abrir_con_app_externa), color = TextPrimary) },
                leadingIcon = { Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, tint = Aqua) },
                onClick = { onDismiss(); onOpenExternal() }
            )
            DropdownMenuItem(
                text = { Text(stringResource(R.string.explorer_compartir), color = TextPrimary) },
                leadingIcon = { Icon(Icons.Default.Share, contentDescription = null, tint = Violet) },
                onClick = { onDismiss(); onShare() }
            )
            if (item.category == FileCategory.VIDEO) {
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.explorer_convertir_en_vidforge), color = TextPrimary) },
                    leadingIcon = { Icon(Icons.Default.Movie, contentDescription = null, tint = Aqua) },
                    onClick = { onDismiss(); onSendToVidForge() }
                )
            }
            DropdownMenuItem(
                text = { Text(stringResource(R.string.explorer_copiar), color = TextPrimary) },
                leadingIcon = { Icon(Icons.Default.ContentCopy, contentDescription = null, tint = Violet) },
                onClick = { onDismiss(); onCopy() }
            )
            DropdownMenuItem(
                text = { Text(stringResource(R.string.explorer_cortar_mover), color = TextPrimary) },
                leadingIcon = { Icon(Icons.Default.ContentCut, contentDescription = null, tint = Aqua) },
                onClick = { onDismiss(); onMove() }
            )
        }
        DropdownMenuItem(
            text = { Text(stringResource(R.string.explorer_renombrar), color = TextPrimary) },
            leadingIcon = { Icon(Icons.Default.DriveFileRenameOutline, contentDescription = null, tint = TextMuted) },
            onClick = { onDismiss(); onRename() }
        )
        DropdownMenuItem(
            text = { Text(stringResource(R.string.explorer_eliminar), color = Danger) },
            leadingIcon = { Icon(Icons.Default.Delete, contentDescription = null, tint = Danger) },
            onClick = { onDismiss(); onDelete() }
        )
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF120B26)
@Composable
fun ExplorerScreenPreview() {
    QubitExplorerTheme {
        ExplorerScreenContent(
            currentPath = "/storage/emulated/0/Download",
            currentProtocol = StorageProtocol.LOCAL,
            activeConnection = null,
            activeShortcutKey = "LOCAL_Download",
            rememberedTabPaths = emptyMap(),
            items = listOf(
                VfsItem(
                    name = "Proyectos",
                    path = "/storage/emulated/0/Download/Proyectos",
                    parentPath = "/storage/emulated/0/Download",
                    sizeBytes = 0,
                    lastModified = System.currentTimeMillis(),
                    isDirectory = true,
                    protocol = StorageProtocol.LOCAL
                ),
                VfsItem(
                    name = "Foto_Vacaciones.jpg",
                    path = "/storage/emulated/0/Download/Foto_Vacaciones.jpg",
                    parentPath = "/storage/emulated/0/Download",
                    sizeBytes = 2_450_000,
                    lastModified = System.currentTimeMillis(),
                    isDirectory = false,
                    protocol = StorageProtocol.LOCAL
                ),
                VfsItem(
                    name = "Video_Presentacion.mp4",
                    path = "/storage/emulated/0/Download/Video_Presentacion.mp4",
                    parentPath = "/storage/emulated/0/Download",
                    sizeBytes = 15_800_000,
                    lastModified = System.currentTimeMillis(),
                    isDirectory = false,
                    protocol = StorageProtocol.LOCAL
                )
            ),
            isLoading = false,
            errorText = null,
            quickFilter = "",
            sortField = SortField.NAME,
            sortAsc = true,
            isGrid = false,
            clipboard = ClipboardState(),
            selectedPaths = emptySet(),
            savedConnections = emptyList()
        )
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF120B26)
@Composable
fun ExplorerListRowPreview() {
    QubitExplorerTheme {
        ExplorerListRow(
            item = VfsItem(
                name = "Manual_Usuario.pdf",
                path = "/storage/emulated/0/Manual_Usuario.pdf",
                parentPath = "/storage/emulated/0",
                sizeBytes = 3_400_000,
                lastModified = System.currentTimeMillis(),
                isDirectory = false,
                protocol = StorageProtocol.LOCAL
            ),
            isSelected = false,
            isSelectionMode = false
        )
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF120B26)
@Composable
fun ExplorerGridCardPreview() {
    QubitExplorerTheme {
        Box(modifier = Modifier.width(130.dp)) {
            ExplorerGridCard(
                item = VfsItem(
                    name = "Foto_Atardecer.png",
                    path = "/storage/emulated/0/Foto_Atardecer.png",
                    parentPath = "/storage/emulated/0",
                    sizeBytes = 1_800_000,
                    lastModified = System.currentTimeMillis(),
                    isDirectory = false,
                    protocol = StorageProtocol.LOCAL
                ),
                isSelected = false,
                isSelectionMode = false
            )
        }
    }
}
