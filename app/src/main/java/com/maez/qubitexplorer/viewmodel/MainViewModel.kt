package com.maez.qubitexplorer.viewmodel

import com.maez.qubitexplorer.services.AppException
import com.maez.qubitexplorer.services.requiresCredentials
import com.maez.qubitexplorer.services.userMessage
import com.maez.qubitexplorer.R
import android.app.Application
import android.content.Intent
import android.os.Environment
import android.content.ActivityNotFoundException
import android.webkit.MimeTypeMap
import android.widget.Toast
import androidx.core.content.FileProvider
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.maez.qubitexplorer.model.ClipboardState
import com.maez.qubitexplorer.ui.theme.ThemeMode
import com.maez.qubitexplorer.model.ConflictRequest
import com.maez.qubitexplorer.model.ConflictResolution
import com.maez.qubitexplorer.model.DeviceSummary
import com.maez.qubitexplorer.model.DiscoveredHost
import com.maez.qubitexplorer.model.DuplicateFileEntry
import com.maez.qubitexplorer.model.FileCategory
import com.maez.qubitexplorer.model.MediaOrientation
import com.maez.qubitexplorer.model.ExplorerSearchFilters
import com.maez.qubitexplorer.model.ExplorerSearchTab
import com.maez.qubitexplorer.model.MediaSearchItem
import com.maez.qubitexplorer.model.NetworkConnection
import com.maez.qubitexplorer.model.SearchSortField
import com.maez.qubitexplorer.model.SortField
import com.maez.qubitexplorer.model.StorageProtocol
import com.maez.qubitexplorer.model.TransferJob
import com.maez.qubitexplorer.model.TransferStatus
import com.maez.qubitexplorer.model.TransferType
import com.maez.qubitexplorer.model.VfsItem
import com.maez.qubitexplorer.model.formatBytes
import com.maez.qubitexplorer.model.FolderShortcut
import com.maez.qubitexplorer.model.GalleryMedia
import com.maez.qubitexplorer.model.HomeSection
import com.maez.qubitexplorer.model.ViewerState
import com.maez.qubitexplorer.model.shortcutKey
import com.maez.qubitexplorer.services.ConnectionStorage
import com.maez.qubitexplorer.services.MediaLibrary
import com.maez.qubitexplorer.services.SmartSearchEngine
import com.maez.qubitexplorer.services.TransferManager
import com.maez.qubitexplorer.services.TransferService
import com.maez.qubitexplorer.services.VfsManager
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File
import java.util.Locale
import java.util.UUID

private const val DEFAULT_HEAVY_MB = 100f
private const val DEEP_SEARCH_LIMIT = 500

private const val VIDFORGE_PACKAGE = "com.maez.vidforge.app"

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private fun str(@androidx.annotation.StringRes id: Int, vararg args: Any): String =
        getApplication<Application>().getString(id, *args)

    val vfsManager = VfsManager()
    private val searchEngine = SmartSearchEngine(application.applicationContext, vfsManager)
    private val connectionStorage = ConnectionStorage(application.applicationContext)

    // Dentro de la primera pestaña: el inicio, el explorador de carpetas o la galería
    private val _homeSection = MutableStateFlow(HomeSection.HOME)
    val homeSection: StateFlow<HomeSection> = _homeSection.asStateFlow()

    // Navegación principal (0 = Inicio, 1 = Buscador Inteligente, 2 = Red SMB/FTP)
    private val _selectedTab = MutableStateFlow(0)
    val selectedTab: StateFlow<Int> = _selectedTab.asStateFlow()

    // Vista previa integrada de Fotos y Videos (estilo MediaRecoveryMobile)
    private val _previewItem = MutableStateFlow<VfsItem?>(null)
    val previewItem: StateFlow<VfsItem?> = _previewItem.asStateFlow()

    private val _previewLocalPath = MutableStateFlow<String?>(null)
    val previewLocalPath: StateFlow<String?> = _previewLocalPath.asStateFlow()

    private val _isPreviewLoading = MutableStateFlow(false)
    val isPreviewLoading: StateFlow<Boolean> = _isPreviewLoading.asStateFlow()

    // ── Herramientas integradas: lector PDF, editor de texto y extractor ──
    data class PdfViewerState(val item: VfsItem, val localPath: String? = null, val loading: Boolean = true)
    data class EditorState(
        val item: VfsItem,
        val text: String? = null,
        val error: String? = null,
        val readOnlyReason: String? = null
    )

    data class OfficeViewerState(val item: VfsItem, val localPath: String? = null)
    private val _officeViewer = MutableStateFlow<OfficeViewerState?>(null)
    val officeViewer: StateFlow<OfficeViewerState?> = _officeViewer.asStateFlow()

    private val _pdfViewer = MutableStateFlow<PdfViewerState?>(null)
    val pdfViewer: StateFlow<PdfViewerState?> = _pdfViewer.asStateFlow()

    private val _textEditor = MutableStateFlow<EditorState?>(null)
    val textEditor: StateFlow<EditorState?> = _textEditor.asStateFlow()

    private val _archive = MutableStateFlow<com.maez.qubitexplorer.ui.components.ArchiveUiState?>(null)
    val archive: StateFlow<com.maez.qubitexplorer.ui.components.ArchiveUiState?> = _archive.asStateFlow()
    private var archiveItem: VfsItem? = null
    private var archiveLocalFile: File? = null
    private var archiveDestination: File? = null
    private var archiveJob: Job? = null

    // ─────────────────────────────────────────────────────────────────────────────
    // ESTADO DEL EXPLORADOR DE ARCHIVOS (LOCAL + SMB + FTP)
    // ─────────────────────────────────────────────────────────────────────────────

    val defaultLocalRoot: String = Environment.getExternalStorageDirectory().absolutePath

    private val _currentPath = MutableStateFlow(defaultLocalRoot)
    val currentPath: StateFlow<String> = _currentPath.asStateFlow()

    private val _currentProtocol = MutableStateFlow(StorageProtocol.LOCAL)
    val currentProtocol: StateFlow<StorageProtocol> = _currentProtocol.asStateFlow()

    private val _activeConnection = MutableStateFlow<NetworkConnection?>(null)
    val activeConnection: StateFlow<NetworkConnection?> = _activeConnection.asStateFlow()

    private val _directoryItems = MutableStateFlow<List<VfsItem>>(emptyList())
    val directoryItems: StateFlow<List<VfsItem>> = _directoryItems.asStateFlow()

    private val _isExplorerLoading = MutableStateFlow(false)
    val isExplorerLoading: StateFlow<Boolean> = _isExplorerLoading.asStateFlow()

    private val _explorerNeedsCredentials = MutableStateFlow(false)
    val explorerNeedsCredentials: StateFlow<Boolean> = _explorerNeedsCredentials.asStateFlow()
    private val _explorerError = MutableStateFlow<String?>(null)
    val explorerError: StateFlow<String?> = _explorerError.asStateFlow()

    private val _quickFilterQuery = MutableStateFlow("")
    val quickFilterQuery: StateFlow<String> = _quickFilterQuery.asStateFlow()

    // Búsqueda dentro del explorador (índice en memoria por carpeta). La pestaña de resultados
    // sobrevive a la navegación hasta que se haga otra búsqueda o el usuario la cierre.
    private val _isSearchOpen = MutableStateFlow(false)
    val isSearchOpen: StateFlow<Boolean> = _isSearchOpen.asStateFlow()

    private val _searchFilters = MutableStateFlow(ExplorerSearchFilters())
    val searchFilters: StateFlow<ExplorerSearchFilters> = _searchFilters.asStateFlow()

    private val _searchTab = MutableStateFlow<ExplorerSearchTab?>(null)
    val searchTab: StateFlow<ExplorerSearchTab?> = _searchTab.asStateFlow()

    /** La pestaña de resultados, solo mientras es lo que se está viendo en el explorador. */
    val shownSearchTab: StateFlow<ExplorerSearchTab?> = combine(
        _isSearchOpen,
        _searchTab,
        _quickFilterQuery,
        _searchFilters,
        _currentPath
    ) { open, tab, query, filters, path ->
        tab?.takeIf { open && it.query == query.trim() && it.filters == filters && it.rootPath == path }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    private var deepSearchJob: Job? = null
    private var deepIndexKey: String? = null
    private var deepIndex: List<VfsItem> = emptyList()

    private val _sortField = MutableStateFlow(SortField.NAME)
    val sortField: StateFlow<SortField> = _sortField.asStateFlow()

    private val _sortAscending = MutableStateFlow(true)
    val sortAscending: StateFlow<Boolean> = _sortAscending.asStateFlow()

    // La pestaña Cámara tiene su propio orden (por defecto: más nuevo primero)
    private var generalSort = SortField.NAME to true
    private var cameraSort = SortField.DATE to false
    private fun isCameraShortcut(key: String) = key == "LOCAL_DCIM"

    private val _isGridView = MutableStateFlow(false)
    val isGridView: StateFlow<Boolean> = _isGridView.asStateFlow()

    private val _themeMode = MutableStateFlow(ThemeMode.SYSTEM)
    val themeMode: StateFlow<ThemeMode> = _themeMode.asStateFlow()

    private val _showHiddenFiles = MutableStateFlow(false)
    val showHiddenFiles: StateFlow<Boolean> = _showHiddenFiles.asStateFlow()

    private val _confirmBeforeDelete = MutableStateFlow(connectionStorage.getConfirmBeforeDelete())
    val confirmBeforeDelete: StateFlow<Boolean> = _confirmBeforeDelete.asStateFlow()

    private val _metadataCopyOptions = MutableStateFlow(connectionStorage.getMetadataCopyOptions())
    val metadataCopyOptions: StateFlow<com.maez.qubitexplorer.services.MetadataCopyOptions> = _metadataCopyOptions.asStateFlow()

    private val _autoClearRemoteCache = MutableStateFlow(connectionStorage.getAutoClearRemoteCache())
    val autoClearRemoteCache: StateFlow<Boolean> = _autoClearRemoteCache.asStateFlow()

    private val _tabMemoryTimeoutMinutes = MutableStateFlow(connectionStorage.getTabMemoryTimeoutMinutes())
    val tabMemoryTimeoutMinutes: StateFlow<Int> = _tabMemoryTimeoutMinutes.asStateFlow()

    private val _remoteCacheSizeBytes = MutableStateFlow(0L)
    val remoteCacheSizeBytes: StateFlow<Long> = _remoteCacheSizeBytes.asStateFlow()

    private val _localTotalBytes = MutableStateFlow(0L)
    val localTotalBytes: StateFlow<Long> = _localTotalBytes.asStateFlow()

    private val _localFreeBytes = MutableStateFlow(0L)
    val localFreeBytes: StateFlow<Long> = _localFreeBytes.asStateFlow()

    private val _clipboard = MutableStateFlow(ClipboardState())
    val clipboard: StateFlow<ClipboardState> = _clipboard.asStateFlow()

    // Selección múltiple de archivos
    private val _selectedPaths = MutableStateFlow<Set<String>>(emptySet())
    val selectedPaths: StateFlow<Set<String>> = _selectedPaths.asStateFlow()

    // Pestañas rápidas con memoria de última carpeta visitada (y expiración de 20 min)
    private val _activeShortcutKey = MutableStateFlow("LOCAL_ROOT")
    val activeShortcutKey: StateFlow<String> = _activeShortcutKey.asStateFlow()

    private val _rememberedTabPaths = MutableStateFlow<Map<String, String>>(emptyMap())
    val rememberedTabPaths: StateFlow<Map<String, String>> = _rememberedTabPaths.asStateFlow()

    // ─────────────────────────────────────────────────────────────────────────────
    // ESTADO DEL BUSCADOR INTELIGENTE (HERENCIA EVOLUTIVA DE MEDIARECOVERY)
    // ─────────────────────────────────────────────────────────────────────────────

    // 0 = Buscador & Orientación, 1 = Analizador Dispositivos/Prensa, 2 = Duplicados
    private val _searchToolIndex = MutableStateFlow(0)
    val searchToolIndex: StateFlow<Int> = _searchToolIndex.asStateFlow()

    private val _folderA = MutableStateFlow(
        VfsItem(
            path = defaultLocalRoot,
            name = str(R.string.storage_internal),
            parentPath = "",
            isDirectory = true,
            protocol = StorageProtocol.LOCAL
        )
    )
    val folderA: StateFlow<VfsItem> = _folderA.asStateFlow()

    private val _folderB = MutableStateFlow<VfsItem?>(null)
    val folderB: StateFlow<VfsItem?> = _folderB.asStateFlow()

    private val _compareTwoFolders = MutableStateFlow(false)
    val compareTwoFolders: StateFlow<Boolean> = _compareTwoFolders.asStateFlow()

    private val _isRecursiveScan = MutableStateFlow(true)
    val isRecursiveScan: StateFlow<Boolean> = _isRecursiveScan.asStateFlow()

    // Filtros de búsqueda
    private val _searchWord = MutableStateFlow("")
    val searchWord: StateFlow<String> = _searchWord.asStateFlow()

    private val _selectedCategory = MutableStateFlow(FileCategory.ALL)
    val selectedCategory: StateFlow<FileCategory> = _selectedCategory.asStateFlow()

    private val _selectedOrientation = MutableStateFlow(MediaOrientation.ALL)
    val selectedOrientation: StateFlow<MediaOrientation> = _selectedOrientation.asStateFlow()

    private val _selectedMonth = MutableStateFlow("Todos")
    val selectedMonth: StateFlow<String> = _selectedMonth.asStateFlow()

    private val _selectedYear = MutableStateFlow("Todos")
    val selectedYear: StateFlow<String> = _selectedYear.asStateFlow()

    private val _minSizeMB = MutableStateFlow(DEFAULT_HEAVY_MB)
    val minSizeMB: StateFlow<Float> = _minSizeMB.asStateFlow()

    val monthsList = listOf(
        "Todos", "Enero", "Febrero", "Marzo", "Abril", "Mayo", "Junio",
        "Julio", "Agosto", "Septiembre", "Octubre", "Noviembre", "Diciembre"
    )
    val yearsList = listOf("Todos", "2026", "2025", "2024", "2023", "2022", "2021", "2020", "2019", "2018")

    // Estado de progreso de escaneo
    private val _isScanning = MutableStateFlow(false)
    val isScanning: StateFlow<Boolean> = _isScanning.asStateFlow()

    private val _scanProgress = MutableStateFlow(0f)
    val scanProgress: StateFlow<Float> = _scanProgress.asStateFlow()

    private val _scanStatusText = MutableStateFlow(str(R.string.main_view_model_listo_para_buscar_en_carpetas))
    val scanStatusText: StateFlow<String> = _scanStatusText.asStateFlow()

    private val _scanMetricsText = MutableStateFlow("")
    val scanMetricsText: StateFlow<String> = _scanMetricsText.asStateFlow()

    private val _searchResults = MutableStateFlow<List<MediaSearchItem>>(emptyList())
    val searchResults: StateFlow<List<MediaSearchItem>> = _searchResults.asStateFlow()

    private val _searchSortField = MutableStateFlow(SearchSortField.SIZE)
    val searchSortField: StateFlow<SearchSortField> = _searchSortField.asStateFlow()

    private val _searchSortAscending = MutableStateFlow(false)
    val searchSortAscending: StateFlow<Boolean> = _searchSortAscending.asStateFlow()

    private val _selectedSearchPaths = MutableStateFlow<Set<String>>(emptySet())
    val selectedSearchPaths: StateFlow<Set<String>> = _selectedSearchPaths.asStateFlow()

    val sortedSearchResults: StateFlow<List<MediaSearchItem>> = combine(
        _searchResults,
        _searchSortField,
        _searchSortAscending
    ) { results, field, ascending ->
        val comparator = when (field) {
            SearchSortField.DATE -> compareBy<MediaSearchItem> { it.item.lastModified }
            SearchSortField.SIZE -> compareBy<MediaSearchItem> { it.item.sizeBytes }
            SearchSortField.NAME -> compareBy<MediaSearchItem> { it.item.name.lowercase(Locale.ROOT) }
            SearchSortField.TYPE -> compareBy<MediaSearchItem> { str(it.item.category.labelRes) }
                .thenBy { it.item.name.lowercase(Locale.ROOT) }
        }
        val directed = if (ascending) comparator else comparator.reversed()
        results.sortedWith(directed)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _deviceSummaries = MutableStateFlow<List<DeviceSummary>>(emptyList())
    val deviceSummaries: StateFlow<List<DeviceSummary>> = _deviceSummaries.asStateFlow()

    private val _selectedDeviceFilter = MutableStateFlow<String?>(null)
    val selectedDeviceFilter: StateFlow<String?> = _selectedDeviceFilter.asStateFlow()

    private val _duplicateResults = MutableStateFlow<List<DuplicateFileEntry>>(emptyList())
    val duplicateResults: StateFlow<List<DuplicateFileEntry>> = _duplicateResults.asStateFlow()

    private val _selectedDuplicatePaths = MutableStateFlow<Set<String>>(emptySet())
    val selectedDuplicatePaths: StateFlow<Set<String>> = _selectedDuplicatePaths.asStateFlow()

    private var scanJob: Job? = null

    // ─────────────────────────────────────────────────────────────────────────────
    // ESTADO DE RED LOCAL (CONEXIONES SMB / FTP Y DESCUBRIMIENTO)
    // ─────────────────────────────────────────────────────────────────────────────

    private val _savedConnections = MutableStateFlow<List<NetworkConnection>>(emptyList())
    val savedConnections: StateFlow<List<NetworkConnection>> = _savedConnections.asStateFlow()

    private val _discoveredHosts = MutableStateFlow<List<DiscoveredHost>>(emptyList())
    val discoveredHosts: StateFlow<List<DiscoveredHost>> = _discoveredHosts.asStateFlow()

    private val _isDiscoveringLan = MutableStateFlow(false)
    val isDiscoveringLan: StateFlow<Boolean> = _isDiscoveringLan.asStateFlow()

    private val _lanScanProgress = MutableStateFlow(0f)
    val lanScanProgress: StateFlow<Float> = _lanScanProgress.asStateFlow()

    init {
        com.maez.qubitexplorer.services.VfsManager.metadataCopyOptions = _metadataCopyOptions.value
        _themeMode.value = ThemeMode.entries.find { it.name == connectionStorage.getThemeMode() } ?: ThemeMode.SYSTEM
        _showHiddenFiles.value = connectionStorage.getShowHiddenFiles()
        _isGridView.value = connectionStorage.getDefaultGridView()
        _savedConnections.value = connectionStorage.loadConnections()
        _rememberedTabPaths.value = connectionStorage.loadAllValidTabPaths()
        updateRemoteCacheSize()
        calculateLocalStorageStats()
        val initialLocal = connectionStorage.getTabLastPath("LOCAL_ROOT", defaultLocalRoot)
        loadDirectory(initialLocal, StorageProtocol.LOCAL, null, shortcutKey = "LOCAL_ROOT", show = false)

        TransferManager.onTransferFinished = { job, success ->
            viewModelScope.launch {
                refreshCurrentDirectory()
                val verb = if (job.type == TransferType.MOVE) str(R.string.main_view_model_movidos) else str(R.string.main_view_model_copiados)
                if (success) {
                    Toast.makeText(
                        getApplication(),
                        str(R.string.main_view_model_archivos_correctamente, verb, job.totalFiles),
                        Toast.LENGTH_SHORT
                    ).show()
                } else if (job.status == TransferStatus.ERROR) {
                    Toast.makeText(
                        getApplication(),
                        str(R.string.main_view_model_transferencia_completada_con_algunos_errores),
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        }
    }

    fun selectTab(index: Int) {
        // Tocar "Inicio" estando ya en su pestaña vuelve al inicio desde cualquier carpeta
        if (index == 0 && _selectedTab.value == 0) goHome()
        _selectedTab.value = index
    }

    // ── Inicio: accesos directos, recientes y galería ──
    private val mediaLibrary = MediaLibrary(application.applicationContext)

    private val _folderShortcuts = MutableStateFlow<List<FolderShortcut>>(emptyList())
    val folderShortcuts: StateFlow<List<FolderShortcut>> = _folderShortcuts.asStateFlow()

    private val _recentFiles = MutableStateFlow<List<VfsItem>>(emptyList())
    val recentFiles: StateFlow<List<VfsItem>> = _recentFiles.asStateFlow()

    private val _galleryMedia = MutableStateFlow<List<GalleryMedia>>(emptyList())
    val galleryMedia: StateFlow<List<GalleryMedia>> = _galleryMedia.asStateFlow()

    private val _isGalleryLoading = MutableStateFlow(true)
    val isGalleryLoading: StateFlow<Boolean> = _isGalleryLoading.asStateFlow()

    /** Carpeta del álbum abierto en la galería, o null si se ven todas las fotos. */
    private val _galleryAlbum = MutableStateFlow<String?>(null)
    val galleryAlbum: StateFlow<String?> = _galleryAlbum.asStateFlow()

    // Visor a pantalla completa: la lista por la que se desliza y el archivo por el que empieza
    private val _viewer = MutableStateFlow<ViewerState?>(null)
    val viewer: StateFlow<ViewerState?> = _viewer.asStateFlow()

    private var homeRefreshJob: Job? = null

    /** Vuelve a leer accesos, recientes y galería. Agrupa los avisos seguidos de MediaStore en una sola lectura. */
    fun refreshHome(debounceMs: Long = 0L) {
        homeRefreshJob?.cancel()
        homeRefreshJob = viewModelScope.launch {
            delay(debounceMs)
            calculateLocalStorageStats()
            _folderShortcuts.value = mediaLibrary.folderShortcuts(defaultLocalRoot)
            _recentFiles.value = mediaLibrary.recentFiles()
            _galleryMedia.value = mediaLibrary.gallery()
            _isGalleryLoading.value = false
        }
    }

    private val mediaObserver = object : android.database.ContentObserver(null) {
        override fun onChange(selfChange: Boolean) {
            viewModelScope.launch { refreshHome(debounceMs = 1_000L) }
        }
    }

    fun goHome() {
        if (_isSearchOpen.value) closeSearch()
        _selectedPaths.value = emptySet()
        _homeSection.value = HomeSection.HOME
    }

    fun openGallery() {
        _selectedPaths.value = emptySet()
        _galleryAlbum.value = null
        _homeSection.value = HomeSection.GALLERY
    }

    fun openGalleryAlbum(path: String) {
        _galleryAlbum.value = path
    }

    /** Busca en todo el almacenamiento interno desde el inicio. */
    fun searchFromHome() {
        loadDirectory(defaultLocalRoot, StorageProtocol.LOCAL, null, shortcutKey = "LOCAL_ROOT")
        openSearch()
    }

    /** Selecciona o deselecciona juntos varios archivos (los de un día de la galería). */
    fun toggleGroupSelection(items: List<VfsItem>) {
        val paths = items.map { it.path }.toSet()
        val current = _selectedPaths.value
        _selectedPaths.value = if (current.containsAll(paths)) current - paths else current + paths
    }

    fun openViewer(items: List<VfsItem>, start: VfsItem) {
        _viewer.value = ViewerState(items.ifEmpty { listOf(start) }, start.path)
    }

    fun closeViewer() {
        _viewer.value = null
    }

    fun deleteFromViewer(item: VfsItem) {
        deleteItem(item) {
            val state = _viewer.value ?: return@deleteItem
            val index = state.items.indexOfFirst { it.path == item.path }
            val remaining = state.items.filterNot { it.path == item.path }
            _viewer.value = remaining.getOrNull(index.coerceIn(0, maxOf(0, remaining.lastIndex)))
                ?.let { ViewerState(remaining, it.path) }
        }
    }

    /** Muestra un archivo dentro de su carpeta. */
    fun showInFolder(item: VfsItem) {
        _viewer.value = null
        openExternalLocation(item.parentPath, revealPath = item.path)
    }

    // ── Volúmenes extraíbles (SD, pendrives, discos OTG) ──
    private val _storageVolumes = MutableStateFlow<List<com.maez.qubitexplorer.services.ExternalVolume>>(emptyList())
    val storageVolumes: StateFlow<List<com.maez.qubitexplorer.services.ExternalVolume>> = _storageVolumes.asStateFlow()

    private val volumeReceiver = object : android.content.BroadcastReceiver() {
        override fun onReceive(context: android.content.Context, intent: android.content.Intent) {
            // El montaje tarda un instante en reflejarse en StorageManager
            viewModelScope.launch {
                kotlinx.coroutines.delay(800)
                refreshStorageVolumes()
            }
        }
    }

    fun refreshStorageVolumes() {
        val volumes = runCatching { com.maez.qubitexplorer.services.ExternalVolumes.list(getApplication()) }
            .getOrDefault(emptyList())
        _storageVolumes.value = volumes
        // Si se desconectó el volumen que estábamos viendo, volver al inicio
        val current = _currentPath.value
        val key = _activeShortcutKey.value
        if (_currentProtocol.value == StorageProtocol.LOCAL && key.startsWith("VOL_") &&
            volumes.none { it.key == key && current.startsWith(it.path) }
        ) {
            leaveDisconnectedLocation()
        }
    }

    fun openVolume(vol: com.maez.qubitexplorer.services.ExternalVolume) {
        _selectedTab.value = 0
        val remembered = connectionStorage.getTabLastPath(vol.key, vol.path)
        val target = if (remembered.startsWith(vol.path) && File(remembered).isDirectory) remembered else vol.path
        loadDirectory(target, StorageProtocol.LOCAL, null, shortcutKey = vol.key)
    }

    private fun isVolumeRoot(path: String) = _storageVolumes.value.any { it.path == path }

    init {
        refreshStorageVolumes()
        refreshHome()
        TransferManager.onLocalFilesWritten = { files -> viewModelScope.launch { mediaLibrary.index(files) } }
        getApplication<Application>().contentResolver.registerContentObserver(
            android.provider.MediaStore.Files.getContentUri("external"), true, mediaObserver
        )
        val volumeFilter = android.content.IntentFilter().apply {
            addAction(android.content.Intent.ACTION_MEDIA_MOUNTED)
            addAction(android.content.Intent.ACTION_MEDIA_UNMOUNTED)
            addAction(android.content.Intent.ACTION_MEDIA_REMOVED)
            addAction(android.content.Intent.ACTION_MEDIA_EJECT)
            addAction(android.content.Intent.ACTION_MEDIA_BAD_REMOVAL)
            addDataScheme("file")
        }
        androidx.core.content.ContextCompat.registerReceiver(
            getApplication(), volumeReceiver, volumeFilter, androidx.core.content.ContextCompat.RECEIVER_EXPORTED
        )
        com.maez.qubitexplorer.services.WearLink.init(getApplication()) { refreshWatches() }
        refreshWatches()
        runCatching {
            com.google.android.gms.wearable.Wearable.getCapabilityClient(getApplication<Application>())
                .addListener(watchListener, com.maez.qubitexplorer.wearlink.WearProtocol.CAPABILITY_WATCH)
        }
    }

    // ── Relojes Wear OS con el agente de Qubit (aparecen como un chip más) ──
    private val _watches = MutableStateFlow<List<com.maez.qubitexplorer.services.WatchNode>>(emptyList())
    val watches: StateFlow<List<com.maez.qubitexplorer.services.WatchNode>> = _watches.asStateFlow()

    private val watchListener = com.google.android.gms.wearable.CapabilityClient.OnCapabilityChangedListener {
        refreshWatches()
    }

    fun refreshWatches() {
        viewModelScope.launch {
            val list = com.maez.qubitexplorer.services.WearLink.watches()
            _watches.value = list
            // Si se desconectó el reloj que estábamos viendo, volver al inicio
            val conn = _activeConnection.value
            if (_currentProtocol.value == StorageProtocol.WEAR && conn != null && list.none { it.id == conn.host }) {
                leaveDisconnectedLocation()
            }
        }
    }

    // Reloj por Wi-Fi al que hay que ingresarle el PIN que muestra en pantalla
    private val _watchPinPrompt = MutableStateFlow<com.maez.qubitexplorer.services.WatchNode?>(null)
    val watchPinPrompt: StateFlow<com.maez.qubitexplorer.services.WatchNode?> = _watchPinPrompt.asStateFlow()

    fun submitWatchPin(pin: String?) {
        val watch = _watchPinPrompt.value ?: return
        _watchPinPrompt.value = null
        if (!pin.isNullOrBlank()) {
            com.maez.qubitexplorer.services.WearLink.savePin(watch, pin)
            openWatch(watch)
        }
    }

    fun openWatch(watch: com.maez.qubitexplorer.services.WatchNode) {
        if (com.maez.qubitexplorer.services.WearLink.isLan(watch) && !com.maez.qubitexplorer.services.WearLink.hasPin(watch)) {
            _watchPinPrompt.value = watch
            return
        }
        _selectedTab.value = 0
        val conn = com.maez.qubitexplorer.services.WearLink.connectionFor(watch)
        val key = "WEAR_${watch.id}"
        val remembered = connectionStorage.getTabLastPath(key, conn.initialPath)
        loadDirectory(remembered, StorageProtocol.WEAR, conn, shortcutKey = key)
    }


    fun getShortcutRootPath(shortcutKey: String, conn: NetworkConnection? = null): String {
        if (conn != null) return conn.initialPath.ifBlank { "/" }
        if (shortcutKey.startsWith("VOL_")) {
            return _storageVolumes.value.firstOrNull { it.key == shortcutKey }?.path ?: defaultLocalRoot
        }
        return when (shortcutKey) {
            "LOCAL_ROOT" -> defaultLocalRoot
            "LOCAL_DCIM" -> File(defaultLocalRoot, "DCIM/Camera").absolutePath
            else -> if (shortcutKey.startsWith("LOCAL_")) {
                File(defaultLocalRoot, shortcutKey.removePrefix("LOCAL_")).absolutePath
            } else defaultLocalRoot
        }
    }

    // ─────────────────────────────────────────────────────────────────────────────
    // MÉTODOS DEL EXPLORADOR DE ARCHIVOS
    // ─────────────────────────────────────────────────────────────────────────────

    /** Abre una ruta local recibida de otra app; si es un archivo, abre su carpeta. */
    fun openExternalLocation(path: String, revealPath: String? = null) {
        val target = java.io.File(path)
        val dir = if (target.isDirectory) target else target.parentFile ?: return
        // Si nos pasan un archivo (o la ruta apunta a uno), lo resaltamos dentro de su carpeta
        val reveal = revealPath ?: path.takeIf { target.isFile }
        _selectedTab.value = 0
        loadDirectory(dir.absolutePath, StorageProtocol.LOCAL, null)
        if (reveal != null && java.io.File(reveal).parentFile?.absolutePath == dir.absolutePath) {
            viewModelScope.launch {
                _isExplorerLoading.first { !it }
                _selectedPaths.value = setOf(reveal)
                _revealPath.value = reveal
            }
        }
    }

    private val _revealPath = MutableStateFlow<String?>(null)
    val revealPath: StateFlow<String?> = _revealPath.asStateFlow()
    fun consumeRevealPath() { _revealPath.value = null }

    private var directoryLoadGeneration = 0

    fun loadDirectory(
        path: String,
        protocol: StorageProtocol = _currentProtocol.value,
        connection: NetworkConnection? = _activeConnection.value,
        shortcutKey: String? = null,
        show: Boolean = true
    ) {
        if (show) _homeSection.value = HomeSection.BROWSE
        val resolvedShortcut = when {
            shortcutKey != null -> shortcutKey
            protocol == StorageProtocol.WEAR && connection != null -> "WEAR_${connection.host}"
            protocol != StorageProtocol.LOCAL && connection != null -> "NET_${connection.id}"
            else -> _activeShortcutKey.value.takeIf { !it.startsWith("NET_") && !it.startsWith("WEAR_") } ?: "LOCAL_ROOT"
        }
        _activeShortcutKey.value = resolvedShortcut
        (if (isCameraShortcut(resolvedShortcut)) cameraSort else generalSort).let { (f, asc) ->
            _sortField.value = f
            _sortAscending.value = asc
        }
        if (_currentPath.value != path || _currentProtocol.value != protocol) {
            _isSearchOpen.value = false
            _quickFilterQuery.value = ""
        }
        _currentPath.value = path
        _currentProtocol.value = protocol
        _activeConnection.value = connection
        _selectedPaths.value = emptySet()
        _explorerError.value = null
        _explorerNeedsCredentials.value = false
        _isExplorerLoading.value = true

        // Guardar última carpeta recordada en esta pestaña
        connectionStorage.saveTabLastPath(resolvedShortcut, path)
        _rememberedTabPaths.value = connectionStorage.loadAllValidTabPaths()

        // Si es una conexión de red, actualizar su marca de uso reciente para posicionarla primera
        if (protocol != StorageProtocol.LOCAL && connection != null) {
            markConnectionUsed(connection)
        }

        // Una carga nueva descarta a la anterior (p. ej. la inicial al abrir desde otra app)
        val generation = ++directoryLoadGeneration
        viewModelScope.launch {
            try {
                val rawItems = vfsManager.listDirectory(
                    path = path,
                    protocol = protocol,
                    connection = connection,
                    showHidden = _showHiddenFiles.value
                )
                if (generation == directoryLoadGeneration) _directoryItems.value = sortItems(rawItems)
            } catch (e: Exception) {
                if (generation == directoryLoadGeneration) {
                    _explorerNeedsCredentials.value = e.requiresCredentials
                    _explorerError.value = e.userMessage(getApplication()) ?: str(R.string.main_view_model_no_se_pudo_abrir_la, path)
                    _directoryItems.value = emptyList()
                }
            } finally {
                if (generation == directoryLoadGeneration) _isExplorerLoading.value = false
            }
        }
    }

    private fun markConnectionUsed(conn: NetworkConnection) {
        val now = System.currentTimeMillis()
        val updated = _savedConnections.value.map {
            if (it.id == conn.id) it.copy(lastUsedAt = now) else it
        }.sortedByDescending { it.lastUsedAt }
        _savedConnections.value = updated
        connectionStorage.saveConnections(updated)
    }

    fun refreshCurrentDirectory() {
        _rememberedTabPaths.value = connectionStorage.loadAllValidTabPaths()
        deepIndexKey = null
        if (shownSearchTab.value != null) runSearch(debounce = false)
        loadDirectory(_currentPath.value, _currentProtocol.value, _activeConnection.value, show = false)
        refreshHome()
    }

    private fun leaveDisconnectedLocation() {
        if (_homeSection.value == HomeSection.BROWSE) _homeSection.value = HomeSection.HOME
        loadDirectory(defaultLocalRoot, StorageProtocol.LOCAL, null, shortcutKey = "LOCAL_ROOT", show = false)
    }

    /** Vuelve atrás un paso; devuelve false si ya se está en el inicio y no queda a dónde volver. */
    fun navigateUp(): Boolean {
        if (_selectedPaths.value.isNotEmpty()) {
            _selectedPaths.value = emptySet()
            return true
        }
        if (_isSearchOpen.value) {
            closeSearch()
            return true
        }
        when (_homeSection.value) {
            HomeSection.HOME -> return false
            HomeSection.GALLERY -> {
                if (_galleryAlbum.value != null) _galleryAlbum.value = null else goHome()
                return true
            }
            HomeSection.BROWSE -> Unit
        }
        val current = _currentPath.value
        val proto = _currentProtocol.value

        if (proto == StorageProtocol.LOCAL) {
            // La raíz de cada acceso directo vuelve al inicio, no a su carpeta contenedora
            val isRoot = current == defaultLocalRoot || isVolumeRoot(current) ||
                current == getShortcutRootPath(_activeShortcutKey.value)
            val parent = File(current).parentFile
            if (!isRoot && parent != null && parent.canRead()) {
                loadDirectory(parent.absolutePath, StorageProtocol.LOCAL, null)
                return true
            }
        } else if (current != "/" && current.isNotEmpty()) {
            val parent = current.trimEnd('/').substringBeforeLast('/', "")
            loadDirectory(parent.ifEmpty { "/" }, proto, _activeConnection.value)
            return true
        }
        goHome()
        return true
    }

    /**
     * Abre la carpeta de un acceso directo; null es el almacenamiento interno. Con [resume] vuelve a la última
     * subcarpeta visitada, para ir y venir entre dos lugares mientras se copia.
     */
    fun openQuickLocalFolder(subFolder: String?, resume: Boolean = false) {
        val key = shortcutKey(subFolder)
        val rootDir = File(getShortcutRootPath(key))
        if (!rootDir.exists()) rootDir.mkdirs()
        val rootPath = rootDir.absolutePath
        val target = if (resume) {
            connectionStorage.getTabLastPath(key, rootPath).takeIf { File(it).isDirectory } ?: rootPath
        } else rootPath
        loadDirectory(target, StorageProtocol.LOCAL, null, shortcutKey = key)
    }

    fun connectAndBrowseNetwork(conn: NetworkConnection, forceRoot: Boolean = false) {
        _selectedTab.value = 0
        val shortcutKey = "NET_${conn.id}"
        val rootPath = conn.initialPath.ifBlank { "/" }
        val targetPath = if (forceRoot) {
            connectionStorage.saveTabLastPath(shortcutKey, rootPath)
            rootPath
        } else {
            connectionStorage.getTabLastPath(shortcutKey, rootPath)
        }
        loadDirectory(targetPath, conn.protocol, conn, shortcutKey = shortcutKey)
    }

    fun resetTabToRoot(shortcutKey: String, subFolder: String? = null, conn: NetworkConnection? = null) {
        if (conn != null) {
            val rootPath = conn.initialPath.ifBlank { "/" }
            connectionStorage.clearTabLastPath(shortcutKey)
            _rememberedTabPaths.value = connectionStorage.loadAllValidTabPaths()
            if (_activeConnection.value?.id == conn.id && _currentProtocol.value != StorageProtocol.LOCAL) {
                loadDirectory(rootPath, conn.protocol, conn, shortcutKey = shortcutKey)
            }
        } else {
            val rootPath = getShortcutRootPath(shortcutKey)
            connectionStorage.clearTabLastPath(shortcutKey)
            _rememberedTabPaths.value = connectionStorage.loadAllValidTabPaths()
            if (_activeShortcutKey.value == shortcutKey && _currentProtocol.value == StorageProtocol.LOCAL) {
                loadDirectory(rootPath, StorageProtocol.LOCAL, null, shortcutKey = shortcutKey)
            }
        }
    }

    fun setQuickFilter(query: String) {
        _quickFilterQuery.value = query
        runSearch()
    }

    /** La lupa: abre las herramientas para una búsqueda nueva; la pestaña anterior sigue hasta que haya otra. */
    fun openSearch() {
        deepIndexKey = null // Una búsqueda nueva ve también los archivos creados fuera de la app
        _quickFilterQuery.value = ""
        _searchFilters.value = ExplorerSearchFilters()
        _isSearchOpen.value = true
    }

    /** Vuelve a la carpeta sin perder la pestaña de resultados. */
    fun closeSearch() {
        deepSearchJob?.cancel()
        _searchTab.value = _searchTab.value?.copy(isSearching = false)
        _isSearchOpen.value = false
        _quickFilterQuery.value = ""
    }

    fun setSearchFilters(filters: ExplorerSearchFilters) {
        _searchFilters.value = filters
        runSearch(debounce = false)
    }

    /** Regresa a la pestaña de resultados: recupera su ubicación, para que abrir y copiar usen su conexión. */
    fun openSearchTab() {
        val tab = _searchTab.value ?: return
        _homeSection.value = HomeSection.BROWSE
        if (_currentPath.value != tab.rootPath || _currentProtocol.value != tab.protocol) {
            loadDirectory(tab.rootPath, tab.protocol, tab.connection, shortcutKey = tab.shortcutKey)
        }
        _quickFilterQuery.value = tab.query
        _searchFilters.value = tab.filters
        _isSearchOpen.value = true
        runSearch(debounce = false)
    }

    fun closeSearchTab() {
        deepSearchJob?.cancel()
        val wasShown = shownSearchTab.value != null
        _searchTab.value = null
        if (wasShown) {
            _isSearchOpen.value = false
            _quickFilterQuery.value = ""
        }
    }

    private fun runSearch(debounce: Boolean = true) {
        deepSearchJob?.cancel()
        val q = _quickFilterQuery.value.trim()
        val filters = _searchFilters.value
        if (q.length < 2 && !filters.isActive) return
        val root = _currentPath.value
        val protocol = _currentProtocol.value
        val connection = _activeConnection.value
        val shortcutKey = _activeShortcutKey.value
        deepSearchJob = viewModelScope.launch {
            if (debounce) delay(250) // Espera a que el usuario deje de escribir
            // Una búsqueda igual conserva lo que ya muestra mientras se actualiza
            val previous = _searchTab.value?.takeIf { it.query == q && it.filters == filters && it.rootPath == root }
            val tab = ExplorerSearchTab(
                query = q,
                filters = filters,
                rootPath = root,
                protocol = protocol,
                connection = connection,
                shortcutKey = shortcutKey,
                results = previous?.results,
                isSearching = true
            )
            _searchTab.value = tab
            val key = "$protocol|${connection?.id}|$root|${filters.includeSubfolders}"
            if (deepIndexKey != key) {
                try {
                    deepIndex = vfsManager.collectFilesRecursive(
                        rootPath = root,
                        protocol = protocol,
                        connection = connection,
                        recursive = filters.includeSubfolders,
                        includeDirectories = true
                    )
                    deepIndexKey = key
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                    deepIndex = emptyList()
                    deepIndexKey = null
                }
            }
            val minBytes = filters.minSizeMB * 1024L * 1024L
            val matches = deepIndex.filter { item ->
                (q.isEmpty() || item.name.contains(q, ignoreCase = true)) &&
                    (filters.category == FileCategory.ALL || item.category == filters.category) &&
                    item.sizeBytes >= minBytes
            }
            _searchTab.value = tab.copy(results = sortItems(matches).take(DEEP_SEARCH_LIMIT), isSearching = false)
        }
    }

    /** Lo que se ve en el explorador: las acciones sobre la selección también valen para los resultados. */
    private fun visibleItems(): List<VfsItem> = when (_homeSection.value) {
        HomeSection.GALLERY -> _galleryMedia.value.map { it.file }
        else -> shownSearchTab.value?.results ?: _directoryItems.value
    }

    /** Prepara la pestaña de archivos pesados en la carpeta actual; el escaneo lo inicia el usuario. */
    fun startHeavySearchFromCurrentFolder() {
        setCurrentFolderAsSearchFolderA()
        _searchToolIndex.value = 0
        _selectedCategory.value = FileCategory.ALL
        _selectedOrientation.value = MediaOrientation.ALL
        if (_minSizeMB.value <= 0f) _minSizeMB.value = DEFAULT_HEAVY_MB
        _searchSortField.value = SearchSortField.SIZE
        _searchSortAscending.value = false
    }

    fun setSorting(field: SortField, ascending: Boolean = _sortAscending.value) {
        _sortField.value = field
        _sortAscending.value = ascending
        if (isCameraShortcut(_activeShortcutKey.value)) cameraSort = field to ascending
        else generalSort = field to ascending
        _directoryItems.value = sortItems(_directoryItems.value)
        _searchTab.value = _searchTab.value?.let { tab -> tab.copy(results = tab.results?.let(::sortItems)) }
    }

    fun toggleGridView() {
        val newValue = !_isGridView.value
        _isGridView.value = newValue
        connectionStorage.setDefaultGridView(newValue)
    }

    fun setThemeMode(mode: ThemeMode) {
        _themeMode.value = mode
        connectionStorage.setThemeMode(mode.name)
    }

    fun toggleHiddenFiles() {
        val newValue = !_showHiddenFiles.value
        _showHiddenFiles.value = newValue
        connectionStorage.setShowHiddenFiles(newValue)
        refreshCurrentDirectory()
    }

    fun setMetadataCopyOptions(value: com.maez.qubitexplorer.services.MetadataCopyOptions) {
        _metadataCopyOptions.value = value
        com.maez.qubitexplorer.services.VfsManager.metadataCopyOptions = value
        connectionStorage.setMetadataCopyOptions(value)
    }

    fun setConfirmBeforeDelete(value: Boolean) {
        _confirmBeforeDelete.value = value
        connectionStorage.setConfirmBeforeDelete(value)
    }

    fun setAutoClearRemoteCache(value: Boolean) {
        _autoClearRemoteCache.value = value
        connectionStorage.setAutoClearRemoteCache(value)
    }

    fun setTabMemoryTimeoutMinutes(value: Int) {
        _tabMemoryTimeoutMinutes.value = value
        connectionStorage.setTabMemoryTimeoutMinutes(value)
        _rememberedTabPaths.value = connectionStorage.loadAllValidTabPaths()
    }

    fun updateRemoteCacheSize() {
        viewModelScope.launch {
            val cacheDir = File(getApplication<Application>().cacheDir, "remote_preview")
            var size = 0L
            if (cacheDir.exists() && cacheDir.isDirectory) {
                cacheDir.walkTopDown().forEach { f ->
                    if (f.isFile) size += f.length()
                }
            }
            _remoteCacheSizeBytes.value = size
        }
    }

    fun calculateLocalStorageStats() {
        try {
            val stat = android.os.StatFs(defaultLocalRoot)
            val blockSize = stat.blockSizeLong
            val totalBlocks = stat.blockCountLong
            val availableBlocks = stat.availableBlocksLong
            _localTotalBytes.value = totalBlocks * blockSize
            _localFreeBytes.value = availableBlocks * blockSize
        } catch (_: Exception) {
            _localTotalBytes.value = 0L
            _localFreeBytes.value = 0L
        }
    }

    fun clearRemotePreviewCache() {
        viewModelScope.launch {
            val cacheDir = File(getApplication<Application>().cacheDir, "remote_preview")
            var freed = 0L
            if (cacheDir.exists() && cacheDir.isDirectory) {
                cacheDir.listFiles()?.forEach { f ->
                    if (f.isFile) {
                        freed += f.length()
                        f.delete()
                    }
                }
            }
            updateRemoteCacheSize()
            val freedText = formatBytes(freed)
            Toast.makeText(getApplication(), str(R.string.main_view_model_cache_de_vistas_previas_limpiada, freedText), Toast.LENGTH_SHORT).show()
        }
    }

    override fun onCleared() {
        super.onCleared()
        getApplication<Application>().contentResolver.unregisterContentObserver(mediaObserver)
        runCatching { getApplication<Application>().unregisterReceiver(volumeReceiver) }
        runCatching {
            com.google.android.gms.wearable.Wearable.getCapabilityClient(getApplication<Application>())
                .removeListener(watchListener)
        }
        if (_autoClearRemoteCache.value) {
            try {
                val cacheDir = File(getApplication<Application>().cacheDir, "remote_preview")
                if (cacheDir.exists() && cacheDir.isDirectory) {
                    cacheDir.deleteRecursively()
                }
            } catch (_: Exception) {
            }
        }
    }

    private fun sortItems(items: List<VfsItem>): List<VfsItem> {
        val field = _sortField.value
        val asc = _sortAscending.value

        val comparator = when (field) {
            SortField.NAME -> compareBy<VfsItem> { it.name.lowercase(Locale.ROOT) }
            SortField.DATE -> compareBy<VfsItem> { it.lastModified }
            SortField.SIZE -> compareBy<VfsItem> { it.sizeBytes }
            SortField.TYPE -> compareBy<VfsItem> { it.extension }.thenBy { it.name.lowercase(Locale.ROOT) }
        }
        val directed = if (asc) comparator else comparator.reversed()
        return items.sortedWith(compareByDescending<VfsItem> { it.isDirectory }.then(directed))
    }

    fun openOrNavigateItem(item: VfsItem) {
        if (item.isDirectory) {
            val conn = item.connectionId?.let { id -> _savedConnections.value.find { it.id == id } } ?: _activeConnection.value
            _selectedTab.value = 0
            loadDirectory(item.path, item.protocol, conn)
            return
        }

        if (openWithBuiltInTool(item)) return

        // Si es Foto, Video o Audio, abrir primero en el diálogo de vista previa integrado (como MediaRecoveryMobile)
        if (item.category == FileCategory.IMAGE || item.category == FileCategory.VIDEO || item.category == FileCategory.AUDIO) {
            openIntegratedPreview(item)
        } else {
            openInExternalApp(item)
        }
    }

    fun openIntegratedPreview(item: VfsItem) {
        _previewItem.value = item
        if (item.protocol == StorageProtocol.LOCAL) {
            _isPreviewLoading.value = false
            _previewLocalPath.value = item.path
        } else {
            _isPreviewLoading.value = true
            _previewLocalPath.value = null
            viewModelScope.launch {
                val app = getApplication<Application>()
                val cacheDir = File(app.cacheDir, "remote_preview").apply { mkdirs() }
                val dest = File(cacheDir, item.name)
                val conn = item.connectionId?.let { id -> _savedConnections.value.find { it.id == id } } ?: _activeConnection.value
                val ok = vfsManager.downloadToLocalFile(item, conn, dest)
                _isPreviewLoading.value = false
                if (ok && dest.exists()) {
                    _previewLocalPath.value = dest.absolutePath
                }
            }
        }
    }

    /** Abre PDF, comprimidos y texto con las herramientas integradas. Devuelve false si no aplica. */
    fun openWithBuiltInTool(item: VfsItem): Boolean {
        if (item.isDirectory) return false
        when {
            item.extension == "pdf" -> openPdfViewer(item)
            com.maez.qubitexplorer.services.OfficeFormats.isSupported(item.extension) -> openOfficeViewer(item)
            com.maez.qubitexplorer.services.ArchiveExtractor.isArchive(item.name) &&
                item.extension !in setOf("apk", "epub", "jar", "aar") -> openArchive(item)
            item.extension in com.maez.qubitexplorer.services.CodeLanguage.EDITABLE_EXTENSIONS ||
                (item.extension.isEmpty() && item.sizeBytes in 1..(512 * 1024)) -> openTextEditor(item)
            else -> return false
        }
        return true
    }

    /** Apertura por defecto de un archivo: herramienta integrada o vista previa. */
    fun openFile(item: VfsItem) {
        when {
            openWithBuiltInTool(item) -> Unit
            isLocalVisual(item) -> openViewer(visibleItems().filter(::isLocalVisual), item)
            else -> openIntegratedPreview(item)
        }
    }

    private fun isLocalVisual(item: VfsItem) = item.protocol == StorageProtocol.LOCAL && item.sizeBytes > 0L &&
        (item.category == FileCategory.IMAGE || item.category == FileCategory.VIDEO)

    private fun connectionFor(item: VfsItem): NetworkConnection? =
        item.connectionId?.let { id -> _savedConnections.value.find { it.id == id } } ?: _activeConnection.value

    /** Devuelve el archivo local (descargándolo a caché si es remoto). */
    private suspend fun ensureLocalCopy(item: VfsItem): File? {
        if (item.protocol == StorageProtocol.LOCAL) return File(item.path).takeIf { it.exists() }
        val app = getApplication<Application>()
        val cacheDir = File(app.cacheDir, "remote_preview").apply { mkdirs() }
        val dest = File(cacheDir, item.name)
        if (dest.exists() && dest.length() == item.sizeBytes) return dest
        return if (vfsManager.downloadToLocalFile(item, connectionFor(item), dest) && dest.exists()) dest else null
    }

    fun openPdfViewer(item: VfsItem) {
        _pdfViewer.value = PdfViewerState(item)
        viewModelScope.launch {
            val f = ensureLocalCopy(item)
            if (_pdfViewer.value?.item?.path != item.path) return@launch
            if (f == null) {
                _pdfViewer.value = null
                Toast.makeText(getApplication(), str(R.string.main_view_model_no_se_pudo_abrir_el), Toast.LENGTH_SHORT).show()
            } else {
                _pdfViewer.value = PdfViewerState(item, f.absolutePath, loading = false)
            }
        }
    }

    fun closePdfViewer() { _pdfViewer.value = null }

    fun openOfficeViewer(item: VfsItem) {
        _officeViewer.value = OfficeViewerState(item)
        viewModelScope.launch {
            val f = ensureLocalCopy(item)
            if (_officeViewer.value?.item?.path != item.path) return@launch
            if (f == null) {
                _officeViewer.value = null
                Toast.makeText(getApplication(), str(R.string.main_view_model_no_se_pudo_abrir_el_2), Toast.LENGTH_SHORT).show()
            } else {
                _officeViewer.value = OfficeViewerState(item, f.absolutePath)
            }
        }
    }

    fun closeOfficeViewer() { _officeViewer.value = null }

    fun openTextEditor(item: VfsItem, forcedReadOnly: String? = null) {
        val maxBytes = 5L * 1024 * 1024
        if (item.sizeBytes > maxBytes) {
            _textEditor.value = EditorState(item, error = str(R.string.main_view_model_el_archivo_pesa_el_editor, formatBytes(item.sizeBytes)))
            return
        }
        _textEditor.value = EditorState(item)
        viewModelScope.launch {
            val f = ensureLocalCopy(item)
            val state = if (f == null) {
                EditorState(item, error = str(R.string.main_view_model_no_se_pudo_leer_el))
            } else {
                val bytes = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { f.readBytes() }
                // Archivos binarios: muchos bytes nulos → no se editan
                val nulls = bytes.take(8192).count { it == 0.toByte() }
                if (nulls > 8) {
                    EditorState(item, error = str(R.string.main_view_model_parece_un_archivo_binario_no))
                } else {
                    val text = decodeText(bytes)
                    val ro = when {
                        forcedReadOnly != null -> forcedReadOnly
                        item.protocol == StorageProtocol.LOCAL && !File(item.path).canWrite() -> str(R.string.main_view_model_sin_permiso_de_escritura)
                        else -> null
                    }
                    EditorState(item, text = text, readOnlyReason = ro)
                }
            }
            if (_textEditor.value?.item?.path == item.path) _textEditor.value = state
        }
    }

    private fun decodeText(bytes: ByteArray): String {
        // BOM UTF-8 / UTF-16; si no es UTF-8 válido, se cae a Windows-1252 (Latin-1 extendido)
        if (bytes.size >= 3 && bytes[0] == 0xEF.toByte() && bytes[1] == 0xBB.toByte() && bytes[2] == 0xBF.toByte()) {
            return String(bytes, 3, bytes.size - 3, Charsets.UTF_8)
        }
        if (bytes.size >= 2 && bytes[0] == 0xFF.toByte() && bytes[1] == 0xFE.toByte()) return String(bytes, Charsets.UTF_16LE).drop(1)
        if (bytes.size >= 2 && bytes[0] == 0xFE.toByte() && bytes[1] == 0xFF.toByte()) return String(bytes, Charsets.UTF_16BE).drop(1)
        val decoder = Charsets.UTF_8.newDecoder()
            .onMalformedInput(java.nio.charset.CodingErrorAction.REPORT)
            .onUnmappableCharacter(java.nio.charset.CodingErrorAction.REPORT)
        return try {
            decoder.decode(java.nio.ByteBuffer.wrap(bytes)).toString()
        } catch (_: java.nio.charset.CharacterCodingException) {
            String(bytes, charset("windows-1252"))
        }
    }

    suspend fun saveTextEditor(text: String): Boolean {
        val item = _textEditor.value?.item ?: return false
        return kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            try {
                if (item.protocol == StorageProtocol.LOCAL) {
                    val target = File(item.path)
                    val tmp = File(target.parentFile, ".${target.name}.qe-tmp")
                    tmp.writeText(text, Charsets.UTF_8)
                    if (!tmp.renameTo(target)) {
                        target.writeText(text, Charsets.UTF_8); tmp.delete()
                    }
                    true
                } else {
                    // Remoto: guardar en caché y subir reemplazando el original
                    val app = getApplication<Application>()
                    val local = File(File(app.cacheDir, "remote_preview").apply { mkdirs() }, item.name)
                    local.writeText(text, Charsets.UTF_8)
                    val tempItem = VfsItem(
                        path = local.absolutePath, name = item.name, parentPath = local.parent ?: "",
                        isDirectory = false, sizeBytes = local.length(), lastModified = local.lastModified()
                    )
                    vfsManager.transferFile(
                        source = tempItem, sourceConn = null, targetParentPath = item.parentPath,
                        targetProtocol = item.protocol, targetConn = connectionFor(item), targetFileName = item.name
                    )
                }
            } catch (_: Exception) {
                false
            }
        }.also { ok -> if (ok) refreshCurrentDirectory() }
    }

    fun closeTextEditor() { _textEditor.value = null }

    fun openArchive(item: VfsItem) {
        archiveJob?.cancel()
        archiveItem = item
        _archive.value = com.maez.qubitexplorer.ui.components.ArchiveUiState(fileName = item.name)
        archiveJob = viewModelScope.launch {
            val f = ensureLocalCopy(item)
            if (f == null) {
                _archive.value = _archive.value?.copy(error = str(R.string.main_view_model_no_se_pudo_acceder_al))
                return@launch
            }
            archiveLocalFile = f
            val dest = if (item.protocol == StorageProtocol.LOCAL) {
                com.maez.qubitexplorer.services.ArchiveExtractor.defaultDestination(f)
            } else {
                val downloads = File(defaultLocalRoot, "Download")
                com.maez.qubitexplorer.services.ArchiveExtractor.defaultDestination(File(downloads, f.name))
            }
            archiveDestination = dest
            try {
                val listing = com.maez.qubitexplorer.services.ArchiveExtractor.list(f)
                _archive.value = _archive.value?.copy(listing = listing, destinationLabel = dest.absolutePath.removePrefix(defaultLocalRoot).ifEmpty { "/" })
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _archive.value = _archive.value?.copy(error = archiveErrorMessage(e))
            }
        }
    }

    private fun archiveErrorMessage(e: Exception): String {
        val msg = (e.message ?: "").lowercase(Locale.ROOT)
        return when {
            e is com.github.junrar.exception.UnsupportedRarV5Exception || msg.contains("rar5") ->
                str(R.string.main_view_model_este_rar_usa_el_formato)
            (e as? AppException)?.passwordProtected == true || msg.contains("password") || msg.contains("contraseña") || msg.contains("encrypt") ->
                str(R.string.main_view_model_el_comprimido_esta_protegido_con)
            else -> str(R.string.main_view_model_no_se_pudo_leer_el_2, e.userMessage(getApplication()) ?: e.javaClass.simpleName)
        }
    }

    fun extractArchive(include: ((String) -> Boolean)? = null) {
        val f = archiveLocalFile ?: return
        val dest = archiveDestination ?: return
        val total = _archive.value?.listing?.entries
            ?.filter { !it.isDirectory && (include == null || include(com.maez.qubitexplorer.services.ArchiveExtractor.normalizeName(it.name))) }
            ?.sumOf { it.size.coerceAtLeast(0) } ?: 0L
        _archive.value = _archive.value?.copy(extracting = true, bytesWritten = 0, bytesTotal = total, done = false, error = null)
        archiveJob = viewModelScope.launch {
            try {
                val count = com.maez.qubitexplorer.services.ArchiveExtractor.extract(f, dest, include) { written ->
                    _archive.value = _archive.value?.copy(bytesWritten = written)
                }
                _archive.value = _archive.value?.copy(extracting = false, done = true, extractedCount = count)
                refreshCurrentDirectory()
            } catch (e: CancellationException) {
                _archive.value = _archive.value?.copy(extracting = false, error = str(R.string.main_view_model_extraccion_cancelada_los_archivos_ya))
            } catch (e: Exception) {
                _archive.value = _archive.value?.copy(extracting = false, error = archiveErrorMessage(e))
            }
            // En otra corrutina: si se canceló la extracción, lo ya extraído también tiene que indexarse
            viewModelScope.launch { mediaLibrary.index(listOf(dest)) }
        }
    }

    fun cancelArchiveExtraction() { archiveJob?.cancel() }

    /** Extrae un único archivo a caché y lo abre con la herramienta que corresponda. */
    fun openArchiveEntry(entryPath: String) {
        val f = archiveLocalFile ?: return
        if (_archive.value?.openingEntry != null) return
        _archive.value = _archive.value?.copy(openingEntry = entryPath)
        viewModelScope.launch {
            try {
                val app = getApplication<Application>()
                val dir = File(app.cacheDir, "archive_preview/${f.absolutePath.hashCode().toUInt().toString(16)}")
                com.maez.qubitexplorer.services.ArchiveExtractor.extract(f, dir, include = { it == entryPath })
                val out = File(dir, entryPath)
                if (!out.exists()) throw IllegalStateException(str(R.string.main_view_model_no_se_pudo_extraer, entryPath.substringAfterLast('/')))
                val item = VfsItem(
                    path = out.absolutePath, name = out.name, parentPath = out.parent ?: "",
                    isDirectory = false, sizeBytes = out.length(), lastModified = out.lastModified()
                )
                when {
                    item.extension in com.maez.qubitexplorer.services.CodeLanguage.EDITABLE_EXTENSIONS ->
                        openTextEditor(item, forcedReadOnly = str(R.string.main_view_model_vista_desde_comprimido))
                    com.maez.qubitexplorer.services.ArchiveExtractor.isArchive(item.name) ->
                        Toast.makeText(app, str(R.string.main_view_model_extrae_este_comprimido_para_abrirlo), Toast.LENGTH_SHORT).show()
                    !openWithBuiltInTool(item) -> openInExternalApp(item)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Toast.makeText(getApplication(), e.userMessage(getApplication()) ?: str(R.string.main_view_model_no_se_pudo_abrir_el_3), Toast.LENGTH_SHORT).show()
            } finally {
                _archive.value = _archive.value?.copy(openingEntry = null)
            }
        }
    }

    fun openArchiveDestination() {
        val dest = archiveDestination ?: return
        closeArchive()
        _selectedTab.value = 0
        loadDirectory(dest.absolutePath, StorageProtocol.LOCAL, null)
    }

    fun closeArchive() {
        archiveJob?.cancel()
        _archive.value = null
        archiveItem = null
        archiveLocalFile = null
    }

    fun closePreview() {
        _previewItem.value = null
        _previewLocalPath.value = null
        _isPreviewLoading.value = false
    }

    fun openInExternalApp(item: VfsItem) {
        viewModelScope.launch {
            val app = getApplication<Application>()
            val localFile = if (item.protocol == StorageProtocol.LOCAL) {
                File(item.path)
            } else {
                Toast.makeText(app, str(R.string.main_view_model_abriendo, item.name), Toast.LENGTH_SHORT).show()
                val cacheDir = File(app.cacheDir, "remote_preview").apply { mkdirs() }
                val dest = File(cacheDir, item.name)
                val conn = item.connectionId?.let { id -> _savedConnections.value.find { it.id == id } } ?: _activeConnection.value
                if (!dest.exists() || dest.length() != item.sizeBytes) {
                    val ok = vfsManager.downloadToLocalFile(item, conn, dest)
                    if (!ok) {
                        Toast.makeText(app, str(R.string.main_view_model_no_se_pudo_descargar_el), Toast.LENGTH_SHORT).show()
                        return@launch
                    }
                }
                dest
            }

            try {
                val uri = FileProvider.getUriForFile(app, "${app.packageName}.provider", localFile)
                val ext = localFile.extension.lowercase(Locale.ROOT)
                val mime = MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext)
                // Muchos reproductores no declaran video/quicktime: se prueba de lo más exacto a lo más genérico
                val family = when (item.category) {
                    FileCategory.VIDEO -> listOf("video/mp4", "video/*")
                    FileCategory.AUDIO -> listOf("audio/*")
                    FileCategory.IMAGE -> listOf("image/*")
                    else -> emptyList()
                }
                val opened = (listOfNotNull(mime) + family + "*/*").distinct().any { type ->
                    try {
                        app.startActivity(Intent(Intent.ACTION_VIEW).apply {
                            setDataAndType(uri, type)
                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
                        })
                        true
                    } catch (_: ActivityNotFoundException) {
                        false
                    }
                }
                if (!opened) {
                    Toast.makeText(app, str(R.string.main_view_model_no_hay_aplicacion_instalada_para, item.name), Toast.LENGTH_SHORT).show()
                }
            } catch (_: Exception) {
                Toast.makeText(app, str(R.string.main_view_model_no_se_pudo_abrir, item.name), Toast.LENGTH_SHORT).show()
            }
        }
    }

    fun createNewFolder(folderName: String) {
        if (folderName.isBlank()) return
        viewModelScope.launch {
            val ok = vfsManager.createFolder(
                parentPath = _currentPath.value,
                folderName = folderName.trim(),
                protocol = _currentProtocol.value,
                connection = _activeConnection.value
            )
            if (ok) {
                refreshCurrentDirectory()
            } else {
                Toast.makeText(getApplication(), str(R.string.main_view_model_no_se_pudo_crear_la), Toast.LENGTH_SHORT).show()
            }
        }
    }

    fun renameItem(item: VfsItem, newName: String) {
        if (newName.isBlank()) return
        viewModelScope.launch {
            val conn = item.connectionId?.let { id -> _savedConnections.value.find { it.id == id } } ?: _activeConnection.value
            val ok = vfsManager.renameItem(item, newName.trim(), conn)
            if (ok) {
                if (item.protocol == StorageProtocol.LOCAL) mediaLibrary.index(listOf(File(item.parentPath, newName.trim())))
                refreshCurrentDirectory()
            } else {
                Toast.makeText(getApplication(), str(R.string.main_view_model_no_se_pudo_renombrar), Toast.LENGTH_SHORT).show()
            }
        }
    }

    fun deleteItem(item: VfsItem, onDeleted: (() -> Unit)? = null) {
        viewModelScope.launch {
            val conn = item.connectionId?.let { id -> _savedConnections.value.find { it.id == id } } ?: _activeConnection.value
            val ok = vfsManager.deleteItem(item, conn)
            if (ok) {
                refreshCurrentDirectory()
                _searchResults.value = _searchResults.value.filterNot { it.item.path == item.path }
                _duplicateResults.value = _duplicateResults.value.filterNot { it.item.path == item.path }
                onDeleted?.invoke()
            } else {
                Toast.makeText(getApplication(), str(R.string.main_view_model_no_se_pudo_eliminar, item.name), Toast.LENGTH_SHORT).show()
            }
        }
    }

    // ─────────────────────────────────────────────────────────────────────────────
    // SELECCIÓN MÚLTIPLE, COMPARTIR Y PORTAPAPELES
    // ─────────────────────────────────────────────────────────────────────────────

    fun toggleSelection(item: VfsItem) {
        val current = _selectedPaths.value.toMutableSet()
        if (current.contains(item.path)) {
            current.remove(item.path)
        } else {
            current.add(item.path)
        }
        _selectedPaths.value = current
    }

    fun setSelectionRange(itemsList: List<VfsItem>, startIndex: Int, endIndex: Int, baseSelection: Set<String>) {
        if (itemsList.isEmpty()) return
        val minIdx = minOf(startIndex, endIndex).coerceIn(0, itemsList.lastIndex)
        val maxIdx = maxOf(startIndex, endIndex).coerceIn(0, itemsList.lastIndex)
        val updated = baseSelection.toMutableSet()
        for (i in minIdx..maxIdx) {
            updated.add(itemsList[i].path)
        }
        _selectedPaths.value = updated
    }

    fun selectAllCurrent(itemsList: List<VfsItem>) {
        _selectedPaths.value = itemsList.map { it.path }.toSet()
    }

    fun clearSelection() {
        _selectedPaths.value = emptySet()
    }

    fun copyToClipboard(item: VfsItem, isMove: Boolean) {
        _clipboard.value = ClipboardState(items = listOf(item), isMove = isMove)
        val msg = if (isMove) str(R.string.main_view_model_cortado_al_portapapeles, item.name) else str(R.string.main_view_model_copiado_al_portapapeles, item.name)
        Toast.makeText(getApplication(), msg, Toast.LENGTH_SHORT).show()
    }

    fun copySelectedToClipboard(isMove: Boolean) {
        val selected = visibleItems().filter { it.path in _selectedPaths.value }
        if (selected.isEmpty()) return
        _clipboard.value = ClipboardState(items = selected, isMove = isMove)
        _selectedPaths.value = emptySet()
        val msg = if (isMove) {
            str(R.string.main_view_model_elemento_s_listos_para_mover, selected.size)
        } else {
            str(R.string.main_view_model_elemento_s_copiados_al_portapapeles, selected.size)
        }
        Toast.makeText(getApplication(), msg, Toast.LENGTH_SHORT).show()
    }

    fun deleteSelectedItems() {
        val selected = visibleItems().filter { it.path in _selectedPaths.value }
        if (selected.isEmpty()) return
        _isExplorerLoading.value = true
        viewModelScope.launch {
            var deletedCount = 0
            for (item in selected) {
                val conn = item.connectionId?.let { id -> _savedConnections.value.find { it.id == id } } ?: _activeConnection.value
                if (vfsManager.deleteItem(item, conn)) {
                    deletedCount++
                }
            }
            _selectedPaths.value = emptySet()
            refreshCurrentDirectory()
            Toast.makeText(getApplication(), str(R.string.main_view_model_eliminados_de_elementos, deletedCount, selected.size), Toast.LENGTH_SHORT).show()
        }
    }

    fun shareItem(item: VfsItem) {
        if (item.isDirectory) {
            Toast.makeText(getApplication(), str(R.string.main_view_model_selecciona_archivos_para_compartir), Toast.LENGTH_SHORT).show()
            return
        }
        shareItems(listOf(item))
    }

    fun shareSelectedItems() {
        val selectedFiles = visibleItems().filter { it.path in _selectedPaths.value && !it.isDirectory }
        if (selectedFiles.isEmpty()) {
            Toast.makeText(getApplication(), str(R.string.main_view_model_selecciona_al_menos_un_archivo), Toast.LENGTH_SHORT).show()
            return
        }
        shareItems(selectedFiles)
    }

    fun sendToVidForge(item: VfsItem) {
        if (item.category != FileCategory.VIDEO) return
        shareItems(listOf(item), VIDFORGE_PACKAGE)
    }

    fun shareItems(itemsToShare: List<VfsItem>, targetPackage: String? = null) {
        val filesOnly = itemsToShare.filter { !it.isDirectory }
        if (filesOnly.isEmpty()) return
        viewModelScope.launch {
            val app = getApplication<Application>()
            val uris = ArrayList<android.net.Uri>()
            var mimeType = "*/*"

            for (item in filesOnly) {
                val localFile = if (item.protocol == StorageProtocol.LOCAL) {
                    File(item.path)
                } else {
                    val cacheDir = File(app.cacheDir, "remote_preview").apply { mkdirs() }
                    val dest = File(cacheDir, item.name)
                    val conn = item.connectionId?.let { id -> _savedConnections.value.find { it.id == id } } ?: _activeConnection.value
                    if (!dest.exists() || dest.length() != item.sizeBytes) {
                        Toast.makeText(app, str(R.string.main_view_model_preparando_para_compartir, item.name), Toast.LENGTH_SHORT).show()
                        val ok = vfsManager.downloadToLocalFile(item, conn, dest)
                        if (!ok) continue
                    }
                    dest
                }
                if (localFile.exists()) {
                    try {
                        val uri = FileProvider.getUriForFile(app, "${app.packageName}.provider", localFile)
                        uris.add(uri)
                        val ext = localFile.extension.lowercase(Locale.ROOT)
                        val itemMime = MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext) ?: "*/*"
                        if (uris.size == 1) mimeType = itemMime else if (mimeType != itemMime) mimeType = "*/*"
                    } catch (_: Exception) {
                    }
                }
            }

            if (uris.isEmpty()) {
                Toast.makeText(app, str(R.string.main_view_model_no_se_pudo_compartir_el), Toast.LENGTH_SHORT).show()
                return@launch
            }

            try {
                val shareIntent = if (uris.size == 1) {
                    Intent(Intent.ACTION_SEND).apply {
                        type = mimeType
                        putExtra(Intent.EXTRA_STREAM, uris.first())
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                } else {
                    Intent(Intent.ACTION_SEND_MULTIPLE).apply {
                        type = mimeType
                        putParcelableArrayListExtra(Intent.EXTRA_STREAM, uris)
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                }
                if (targetPackage != null) {
                    shareIntent.setPackage(targetPackage).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    app.startActivity(shareIntent)
                } else {
                    val chooser = Intent.createChooser(shareIntent, str(R.string.main_view_model_compartir_archivo)).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    app.startActivity(chooser)
                }
                _selectedPaths.value = emptySet()
            } catch (_: Exception) {
                val msg = if (targetPackage != null) str(R.string.main_view_model_vidforge_no_esta_instalado_o) else str(R.string.main_view_model_no_se_encontro_aplicacion_para)
                Toast.makeText(app, msg, Toast.LENGTH_SHORT).show()
            }
        }
    }

    fun clearClipboard() {
        _clipboard.value = ClipboardState()
    }

    fun pasteClipboardHere() {
        val clip = _clipboard.value
        if (clip.items.isEmpty()) return
        val targetPath = _currentPath.value
        val targetProto = _currentProtocol.value
        val targetConn = _activeConnection.value

        val job = TransferJob(
            id = UUID.randomUUID().toString(),
            type = if (clip.isMove) TransferType.MOVE else TransferType.COPY,
            items = clip.items,
            targetParentPath = targetPath,
            targetProtocol = targetProto,
            targetConnection = targetConn,
            sourceConnections = _savedConnections.value + listOfNotNull(_activeConnection.value)
        )

        TransferManager.enqueue(job)
        TransferService.start(getApplication())

        if (clip.isMove) {
            _clipboard.value = ClipboardState()
        }

        Toast.makeText(
            getApplication(),
            str(R.string.main_view_model_encolada_transferencia_de_archivos, clip.items.size),
            Toast.LENGTH_SHORT
        ).show()
    }

    fun updateActiveConnectionCredentials(
        username: String,
        password: String,
        anonymous: Boolean,
        shareName: String
    ) {
        val active = _activeConnection.value ?: return
        saveNetworkConnection(
            existingId = active.id,
            name = active.name,
            protocol = active.protocol,
            host = active.host,
            port = active.port,
            shareName = shareName,
            username = username,
            password = password,
            anonymous = anonymous,
            initialPath = active.initialPath,
            useTls = active.useTls
        )
        val updated = _savedConnections.value.find { it.id == active.id } ?: return
        _activeConnection.value = updated
        refreshCurrentDirectory()
    }

    // ─────────────────────────────────────────────────────────────────────────────
    // MÉTODOS DEL BUSCADOR INTELIGENTE & DUPLICADOS
    // ─────────────────────────────────────────────────────────────────────────────

    fun setSearchSort(field: SearchSortField, ascending: Boolean) {
        _searchSortField.value = field
        _searchSortAscending.value = ascending
    }

    fun toggleSearchSelection(path: String) {
        val current = _selectedSearchPaths.value.toMutableSet()
        if (current.contains(path)) current.remove(path) else current.add(path)
        _selectedSearchPaths.value = current
    }

    fun selectAllSearchResults() {
        val allPaths = sortedSearchResults.value.map { it.item.path }.toSet()
        _selectedSearchPaths.value = allPaths
    }

    fun clearSearchSelection() {
        _selectedSearchPaths.value = emptySet()
    }

    fun deleteSelectedSearchResults() {
        val toDelete = _searchResults.value.filter { it.item.path in _selectedSearchPaths.value }
        if (toDelete.isEmpty()) return
        viewModelScope.launch {
            var count = 0
            val connMap = _savedConnections.value.associateBy { it.id }
            for (entry in toDelete) {
                val conn = entry.item.connectionId?.let { connMap[it] }
                val ok = vfsManager.deleteItem(entry.item, conn)
                if (ok) {
                    count++
                    _searchResults.value = _searchResults.value.filterNot { it.item.path == entry.item.path }
                }
            }
            _selectedSearchPaths.value = emptySet()
            Toast.makeText(getApplication(), str(R.string.main_view_model_se_eliminaron_archivos, count), Toast.LENGTH_SHORT).show()
        }
    }

    fun shareSelectedSearchResults() {
        val selectedItems = _searchResults.value
            .filter { it.item.path in _selectedSearchPaths.value }
            .map { it.item }
        if (selectedItems.isEmpty()) {
            Toast.makeText(getApplication(), str(R.string.main_view_model_selecciona_al_menos_un_archivo), Toast.LENGTH_SHORT).show()
            return
        }
        shareItems(selectedItems)
    }

    fun setSearchToolIndex(index: Int) {
        _searchToolIndex.value = index
        _selectedSearchPaths.value = emptySet()
        _selectedDuplicatePaths.value = emptySet()
    }

    fun setCurrentFolderAsSearchFolderA() {
        val currentName = if (_currentProtocol.value == StorageProtocol.LOCAL) {
            File(_currentPath.value).name.ifBlank { str(R.string.main_view_model_raiz) }
        } else {
            "${_activeConnection.value?.name ?: str(R.string.main_view_model_red)}:${_currentPath.value}"
        }
        _folderA.value = VfsItem(
            path = _currentPath.value,
            name = currentName,
            parentPath = "",
            isDirectory = true,
            protocol = _currentProtocol.value,
            connectionId = _activeConnection.value?.id
        )
        _selectedTab.value = 1
        Toast.makeText(getApplication(), str(R.string.main_view_model_carpeta_a_fijada, _currentPath.value), Toast.LENGTH_SHORT).show()
    }

    fun setCurrentFolderAsSearchFolderB() {
        val currentName = if (_currentProtocol.value == StorageProtocol.LOCAL) {
            File(_currentPath.value).name.ifBlank { str(R.string.main_view_model_raiz) }
        } else {
            "${_activeConnection.value?.name ?: str(R.string.main_view_model_red)}:${_currentPath.value}"
        }
        _folderB.value = VfsItem(
            path = _currentPath.value,
            name = currentName,
            parentPath = "",
            isDirectory = true,
            protocol = _currentProtocol.value,
            connectionId = _activeConnection.value?.id
        )
        _compareTwoFolders.value = true
        _searchToolIndex.value = 1
        _selectedTab.value = 1
        Toast.makeText(getApplication(), str(R.string.main_view_model_carpeta_b_fijada_para_comparar, _currentPath.value), Toast.LENGTH_SHORT).show()
    }

    fun setFolderAsSearchTarget(folder: VfsItem, asFolderB: Boolean) {
        if (asFolderB) {
            _folderB.value = folder
            _compareTwoFolders.value = true
            _searchToolIndex.value = 1
        } else {
            _folderA.value = folder
            _searchToolIndex.value = 0
        }
        _selectedTab.value = 1
    }

    fun setDuplicateTargetShortcut(folderType: String) {
        val (targetDir, label) = when (folderType) {
            "DOWNLOADS" -> File(defaultLocalRoot, "Download") to str(R.string.explorer_descargas)
            "CAMERA" -> {
                val cam = File(defaultLocalRoot, "DCIM/Camera")
                if (cam.exists()) cam to str(R.string.main_view_model_fotos_y_camara) else File(defaultLocalRoot, "DCIM") to str(R.string.main_view_model_fotos_y_camara)
            }
            "INTERNAL" -> File(defaultLocalRoot) to str(R.string.main_view_model_todo_el_almacenamiento)
            else -> File(defaultLocalRoot) to str(R.string.storage_internal)
        }
        if (!targetDir.exists()) targetDir.mkdirs()
        _folderA.value = VfsItem(
            path = targetDir.absolutePath,
            name = label,
            parentPath = "",
            isDirectory = true,
            protocol = StorageProtocol.LOCAL
        )
    }

    fun toggleDuplicateSelection(path: String) {
        val current = _selectedDuplicatePaths.value.toMutableSet()
        if (current.contains(path)) current.remove(path) else current.add(path)
        _selectedDuplicatePaths.value = current
    }

    fun selectDuplicateCopiesOnly() {
        val copyPaths = _duplicateResults.value
            .filter { !it.isPrimary }
            .map { it.item.path }
            .toSet()
        _selectedDuplicatePaths.value = copyPaths
    }

    fun clearDuplicateSelection() {
        _selectedDuplicatePaths.value = emptySet()
    }

    fun deleteSelectedDuplicates() {
        val toDelete = _duplicateResults.value.filter { it.item.path in _selectedDuplicatePaths.value }
        if (toDelete.isEmpty()) return
        viewModelScope.launch {
            var count = 0
            val connMap = _savedConnections.value.associateBy { it.id }
            for (entry in toDelete) {
                val conn = entry.item.connectionId?.let { connMap[it] }
                val ok = vfsManager.deleteItem(entry.item, conn)
                if (ok) {
                    count++
                    _duplicateResults.value = _duplicateResults.value.filterNot { it.item.path == entry.item.path }
                }
            }
            _selectedDuplicatePaths.value = emptySet()
            Toast.makeText(getApplication(), str(R.string.main_view_model_se_eliminaron_archivos_duplicados, count), Toast.LENGTH_SHORT).show()
        }
    }

    fun setCompareTwoFolders(enabled: Boolean) {
        _compareTwoFolders.value = enabled
    }

    fun setRecursiveScan(enabled: Boolean) {
        _isRecursiveScan.value = enabled
    }

    fun setSearchWord(word: String) {
        _searchWord.value = word
    }

    fun setSelectedCategory(category: FileCategory) {
        _selectedCategory.value = category
    }

    fun setSelectedOrientation(orientation: MediaOrientation) {
        _selectedOrientation.value = orientation
    }

    fun setSelectedMonth(month: String) {
        _selectedMonth.value = month
    }

    fun setSelectedYear(year: String) {
        _selectedYear.value = year
    }

    fun setMinSizeMB(mb: Float) {
        _minSizeMB.value = mb
    }

    fun setSelectedDeviceFilter(deviceModel: String?) {
        _selectedDeviceFilter.value = if (_selectedDeviceFilter.value == deviceModel) null else deviceModel
    }

    fun startSmartScan() {
        if (_isScanning.value) return
        _selectedSearchPaths.value = emptySet()
        _selectedDuplicatePaths.value = emptySet()
        val targetA = _folderA.value
        val connMap = _savedConnections.value.associateBy { it.id }
        val connA = targetA.connectionId?.let { connMap[it] }

        _isScanning.value = true
        _scanProgress.value = 0f
        _scanStatusText.value = str(R.string.main_view_model_recolectando_archivos_en, targetA.path)
        _scanMetricsText.value = ""

        scanJob = viewModelScope.launch {
            try {
                val filesA = vfsManager.collectFilesRecursive(
                    rootPath = targetA.path,
                    protocol = targetA.protocol,
                    connection = connA,
                    recursive = _isRecursiveScan.value,
                    includeDirectories = false
                ) { count, lastFile ->
                    _scanStatusText.value = str(R.string.main_view_model_descubiertos_archivos, count, lastFile)
                }

                if (filesA.isEmpty()) {
                    _scanStatusText.value = str(R.string.main_view_model_no_se_encontraron_archivos_en)
                    _isScanning.value = false
                    return@launch
                }

                val monthIdx = monthsList.indexOf(_selectedMonth.value).takeIf { it > 0 }
                val yearVal = _selectedYear.value.toIntOrNull()
                val minBytes = (_minSizeMB.value * 1024L * 1024L).toLong()

                when (_searchToolIndex.value) {
                    0 -> {
                        val results = searchEngine.analyzeFiles(
                            files = filesA,
                            connectionMap = connMap,
                            filterMonth = monthIdx,
                            filterYear = yearVal,
                            categoryFilter = _selectedCategory.value,
                            minSizeBytes = minBytes,
                            analyzeMediaHeaders = true
                        ) { current, total, name ->
                            _scanProgress.value = if (total > 0) (current * 100f) / total else 0f
                            _scanStatusText.value = str(R.string.main_view_model_analizando, current, total, name)
                        }

                        _searchResults.value = results
                        val summaries = searchEngine.buildDeviceSummaries(results)
                        _deviceSummaries.value = summaries
                        _selectedDeviceFilter.value = null

                        val vCount = results.count { it.orientation == "Vertical" }
                        val hCount = results.count { it.orientation == "Horizontal" }
                        val totalSize = results.sumOf { it.item.sizeBytes }
                        _scanStatusText.value = str(R.string.main_view_model_analisis_completado)
                        _scanMetricsText.value = str(R.string.main_view_model_archivos_vert_horiz_camaras, results.size, formatBytes(totalSize), vCount, hCount, summaries.size)
                    }

                    1 -> {
                        var filesB: List<VfsItem>? = null
                        val folderBSnapshot = _folderB.value
                        if (_compareTwoFolders.value && folderBSnapshot != null) {
                            val targetB = folderBSnapshot
                            val connB = targetB.connectionId?.let { connMap[it] }
                            _scanStatusText.value = str(R.string.main_view_model_recolectando_archivos_en_carpeta_b, targetB.path)
                            filesB = vfsManager.collectFilesRecursive(
                                rootPath = targetB.path,
                                protocol = targetB.protocol,
                                connection = connB,
                                recursive = _isRecursiveScan.value,
                                includeDirectories = false
                            )
                        }

                        val dups = searchEngine.scanDuplicates(
                            folderAFiles = filesA,
                            folderBFiles = filesB,
                            connectionMap = connMap
                        ) { current, total, name ->
                            _scanProgress.value = if (total > 0) (current * 100f) / total else 0f
                            _scanStatusText.value = str(R.string.main_view_model_verificando_sha_256, current, total, name)
                        }

                        _duplicateResults.value = dups
                        _selectedDuplicatePaths.value = emptySet()
                        val groups = dups.map { it.groupId }.distinct().size
                        val wastedBytes = dups.filter { !it.isPrimary }.sumOf { it.item.sizeBytes }
                        _scanStatusText.value = str(R.string.main_view_model_busqueda_de_duplicados_finalizada)
                        _scanMetricsText.value = str(R.string.main_view_model_grupos_detectados_archivos_espacio_recuperable, groups, dups.size, formatBytes(wastedBytes))
                    }
                }
            } catch (e: Exception) {
                _scanStatusText.value = str(R.string.main_view_model_escaneo_interrumpido, e.userMessage(getApplication()).orEmpty())
            } finally {
                _isScanning.value = false
                _scanProgress.value = 100f
            }
        }
    }

    fun cancelSmartScan() {
        scanJob?.cancel()
        _isScanning.value = false
        _scanStatusText.value = str(R.string.main_view_model_escaneo_cancelado_por_el_usuario)
    }

    fun exportCsvReport(exportDetails: Boolean) {
        val items = _searchResults.value
        val summaries = _deviceSummaries.value
        if (items.isEmpty()) {
            Toast.makeText(getApplication(), str(R.string.main_view_model_primero_realiza_un_analisis_para), Toast.LENGTH_SHORT).show()
            return
        }
        viewModelScope.launch {
            try {
                val downloads = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
                if (!downloads.exists()) downloads.mkdirs()
                val suffix = if (exportDetails) "detalle" else "resumen_dispositivos"
                val file = File(downloads, "QubitExplorer_${suffix}_${System.currentTimeMillis()}.csv")
                searchEngine.exportResultsToCsv(file, items, summaries, exportDetails)
                Toast.makeText(
                    getApplication(),
                    str(R.string.main_view_model_csv_guardado_en_descargas, file.name),
                    Toast.LENGTH_LONG
                ).show()
            } catch (e: Exception) {
                Toast.makeText(
                    getApplication(),
                    str(R.string.main_view_model_error_al_exportar_csv, e.userMessage(getApplication()).orEmpty()),
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    // ─────────────────────────────────────────────────────────────────────────────
    // MÉTODOS DE GESTIÓN DE CONEXIONES SMB / FTP Y ESCÁNER DE RED
    // ─────────────────────────────────────────────────────────────────────────────

    fun saveNetworkConnection(
        existingId: String?,
        name: String,
        protocol: StorageProtocol,
        host: String,
        port: Int,
        shareName: String,
        username: String,
        password: String,
        anonymous: Boolean,
        initialPath: String,
        useTls: Boolean = false
    ) {
        val cleanHost = host.trim().removePrefix("smb://").removePrefix("ftp://").removePrefix("ftps://").trim('/')
        if (cleanHost.isEmpty()) return

        val existingLastUsed = existingId?.let { id -> _savedConnections.value.find { it.id == id }?.lastUsedAt } ?: 0L
        val newConn = NetworkConnection(
            id = existingId ?: UUID.randomUUID().toString(),
            name = name.ifBlank { "${protocol.name} ($cleanHost)" },
            protocol = protocol,
            host = cleanHost,
            port = port,
            shareName = shareName.trim('/', '\\'),
            username = username.trim(),
            password = password,
            anonymous = anonymous,
            initialPath = if (initialPath.isBlank()) "/" else initialPath.trim(),
            useTls = protocol == StorageProtocol.FTP && useTls,
            lastUsedAt = existingLastUsed
        )

        val updated = _savedConnections.value.toMutableList()
        val idx = updated.indexOfFirst { it.id == newConn.id }
        if (idx >= 0) updated[idx] = newConn else updated.add(newConn)

        val sorted = updated.sortedByDescending { it.lastUsedAt }
        _savedConnections.value = sorted
        connectionStorage.saveConnections(sorted)
    }

    fun deleteNetworkConnection(conn: NetworkConnection) {
        connectionStorage.clearTabLastPath("NET_${conn.id}")
        _rememberedTabPaths.value = connectionStorage.loadAllValidTabPaths()
        val updated = _savedConnections.value.filterNot { it.id == conn.id }
        _savedConnections.value = updated
        connectionStorage.saveConnections(updated)
    }

    fun scanLocalNetworkForServers() {
        if (_isDiscoveringLan.value) return
        _isDiscoveringLan.value = true
        _lanScanProgress.value = 0f
        _discoveredHosts.value = emptyList()

        viewModelScope.launch {
            try {
                val hosts = vfsManager.discoverLanServers { done, total ->
                    _lanScanProgress.value = (done * 100f) / total
                }
                _discoveredHosts.value = hosts
            } finally {
                _isDiscoveringLan.value = false
                _lanScanProgress.value = 100f
            }
        }
    }
}
