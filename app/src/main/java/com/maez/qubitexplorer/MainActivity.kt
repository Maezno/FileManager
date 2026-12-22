package com.maez.qubitexplorer

import androidx.compose.ui.res.stringResource
import com.maez.qubitexplorer.ui.theme.Motion
import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.app.UiModeManager
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.maez.qubitexplorer.services.ExternalPathResolver
import com.maez.qubitexplorer.ui.components.AppBackground
import com.maez.qubitexplorer.ui.components.AppBottomNavigationBar
import com.maez.qubitexplorer.ui.components.GlassAlertDialog
import com.maez.qubitexplorer.ui.components.GlassSurface
import com.maez.qubitexplorer.ui.components.IconBadge
import com.maez.qubitexplorer.ui.components.MediaPreviewDialog
import com.maez.qubitexplorer.ui.components.MediaViewerScreen
import com.maez.qubitexplorer.model.HomeSection
import com.maez.qubitexplorer.ui.screens.ExplorerScreen
import com.maez.qubitexplorer.ui.screens.GalleryScreen
import com.maez.qubitexplorer.ui.screens.HomeScreen
import com.maez.qubitexplorer.ui.screens.NetworkScreen
import com.maez.qubitexplorer.ui.screens.SettingsScreen
import com.maez.qubitexplorer.ui.screens.SmartSearchScreen
import com.maez.qubitexplorer.ui.theme.Aqua
import com.maez.qubitexplorer.ui.theme.QubitExplorerTheme
import com.maez.qubitexplorer.ui.theme.TextMuted
import com.maez.qubitexplorer.ui.theme.ThemeMode
import com.maez.qubitexplorer.ui.theme.TextPrimary
import com.maez.qubitexplorer.ui.theme.TextSecondary
import com.maez.qubitexplorer.ui.theme.WarningAmber
import com.maez.qubitexplorer.viewmodel.MainViewModel

class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels()
    private var hasAllFilesAccess by mutableStateOf(false)
    private var showProminentDisclosure by mutableStateOf(false)

    private val legacyPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) {
        updatePermissionState()
        viewModel.refreshCurrentDirectory()
    }

    private val manageStorageLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) {
        updatePermissionState()
        viewModel.refreshCurrentDirectory()
    }

    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { _ ->
        // Si el usuario acepta o rechaza, la transferencia sigue funcionando de fondo
    }

    private val bluetoothPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted -> if (granted) viewModel.refreshWatches() }

    /**
     * El enlace Bluetooth con el reloj necesita "Dispositivos cercanos". Solo se pide a quien
     * tiene instalada la app compañera de un reloj, para no molestar al resto.
     */
    private fun requestBluetoothIfWatchUser() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return
        val perm = android.Manifest.permission.BLUETOOTH_CONNECT
        if (checkSelfPermission(perm) == android.content.pm.PackageManager.PERMISSION_GRANTED) return
        val companions = listOf(
            "com.google.android.wearable.app", "com.google.android.wearable.app.cn",
            "com.samsung.android.app.watchmanager"
        )
        val hasWatch = companions.any { runCatching { packageManager.getPackageInfo(it, 0) }.isSuccess }
        if (hasWatch) bluetoothPermissionLauncher.launch(perm)
    }

    /** Desde Android 12 el sistema recuerda el tema de la app y lo usa también en el arranque. */
    private fun applySystemNightMode(mode: ThemeMode) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return
        getSystemService(UiModeManager::class.java).setApplicationNightMode(
            when (mode) {
                ThemeMode.SYSTEM -> UiModeManager.MODE_NIGHT_AUTO
                ThemeMode.LIGHT -> UiModeManager.MODE_NIGHT_NO
                ThemeMode.DARK -> UiModeManager.MODE_NIGHT_YES
            }
        )
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        updatePermissionState()
        if (savedInstanceState == null) handleExternalIntent(intent)
        requestBluetoothIfWatchUser()

        setContent {
            val themeMode by viewModel.themeMode.collectAsState()
            LaunchedEffect(themeMode) { applySystemNightMode(themeMode) }

            QubitExplorerTheme(themeMode = themeMode) {
                val selectedTab by viewModel.selectedTab.collectAsState()
                val previewItem by viewModel.previewItem.collectAsState()
                val previewLocalPath by viewModel.previewLocalPath.collectAsState()
                val isPreviewLoading by viewModel.isPreviewLoading.collectAsState()
                val pdfViewer by viewModel.pdfViewer.collectAsState()
                val textEditor by viewModel.textEditor.collectAsState()
                val archiveState by viewModel.archive.collectAsState()
                val officeViewer by viewModel.officeViewer.collectAsState()
                val homeSection by viewModel.homeSection.collectAsState()
                val viewer by viewModel.viewer.collectAsState()

                BackHandler(enabled = true) {
                    if (selectedTab != 0) {
                        viewModel.selectTab(0)
                    } else {
                        if (!viewModel.navigateUp()) {
                            finish()
                        }
                    }
                }

                
                    MainScreenContent(
                        selectedTab = selectedTab,
                        // El explorador y la galería traen su propia cabecera
                        showTopBar = selectedTab != 0 || homeSection == HomeSection.HOME,
                        onTabSelected = { viewModel.selectTab(it) }
                    ) { innerPadding ->
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(innerPadding)
                        ) {
                            AnimatedContent(
                                targetState = selectedTab,
                                transitionSpec = {
                                    val forward = targetState > initialState
                                    Motion.tabEnter(forward).togetherWith(Motion.tabExit(forward))
                                },
                                label = "TabScreenTransition"
                            ) { targetTab ->
                                when (targetTab) {
                                    0 -> AnimatedContent(
                                        targetState = homeSection,
                                        transitionSpec = {
                                            val forward = targetState > initialState
                                            Motion.tabEnter(forward).togetherWith(Motion.tabExit(forward))
                                        },
                                        label = "HomeSectionTransition"
                                    ) { section ->
                                        when (section) {
                                            HomeSection.HOME -> HomeScreen(
                                                viewModel = viewModel,
                                                hasAllFilesAccess = hasAllFilesAccess,
                                                onRequestStoragePermissions = { requestStoragePermissions() }
                                            )
                                            HomeSection.BROWSE -> ExplorerScreen(viewModel = viewModel)
                                            HomeSection.GALLERY -> GalleryScreen(viewModel = viewModel)
                                        }
                                    }
                                    1 -> SmartSearchScreen(viewModel = viewModel)
                                    2 -> NetworkScreen(viewModel = viewModel)
                                    3 -> SettingsScreen(
                                        viewModel = viewModel,
                                        hasAllFilesAccess = hasAllFilesAccess,
                                        onRequestStoragePermissions = { requestStoragePermissions() }
                                    )
                                }
                            }

                            AnimatedVisibility(
                                visible = previewItem != null,
                                enter = Motion.dialogEnter,
                                exit = Motion.dialogExit
                            ) {
                                previewItem?.let { item ->
                                    MediaPreviewDialog(
                                        item = item,
                                        localPreviewPath = previewLocalPath,
                                        isLoadingRemote = isPreviewLoading,
                                        onOpenExternal = {
                                            viewModel.closePreview()
                                            viewModel.openInExternalApp(item)
                                        },
                                        onShare = {
                                            viewModel.shareItem(item)
                                        },
                                        onOpenFolder = {
                                            viewModel.closePreview()
                                            viewModel.selectTab(0)
                                            val conn = item.connectionId?.let { id ->
                                                viewModel.savedConnections.value.find { it.id == id }
                                            } ?: viewModel.activeConnection.value
                                            viewModel.loadDirectory(item.parentPath, item.protocol, conn)
                                        },
                                        onDismiss = { viewModel.closePreview() }
                                    )
                                }
                            }
                        }
                    }

                    // Conserva el último contenido mientras se desvanece al cerrar
                    var lastViewer by remember { mutableStateOf(viewer) }
                    if (viewer != null) lastViewer = viewer
                    AnimatedVisibility(visible = viewer != null, enter = Motion.dialogEnter, exit = Motion.dialogExit) {
                        lastViewer?.let { state ->
                            MediaViewerScreen(
                                state = state,
                                vfsManager = viewModel.vfsManager,
                                confirmBeforeDelete = viewModel.confirmBeforeDelete.collectAsState().value,
                                onShare = { viewModel.shareItem(it) },
                                onOpenExternal = { viewModel.openInExternalApp(it) },
                                onShowInFolder = { viewModel.showInFolder(it) },
                                onDelete = { viewModel.deleteFromViewer(it) },
                                onClose = { viewModel.closeViewer() }
                            )
                        }
                    }

                    officeViewer?.let { ov ->
                        com.maez.qubitexplorer.ui.components.OfficeViewerScreen(
                            fileName = ov.item.name,
                            localPath = ov.localPath,
                            onOpenExternal = { viewModel.closeOfficeViewer(); viewModel.openInExternalApp(ov.item) },
                            onShare = { viewModel.shareItem(ov.item) },
                            onClose = { viewModel.closeOfficeViewer() }
                        )
                    }

                    pdfViewer?.let { pdf ->
                        com.maez.qubitexplorer.ui.components.PdfViewerScreen(
                            fileName = pdf.item.name,
                            localPath = pdf.localPath,
                            isLoading = pdf.loading,
                            onOpenExternal = { viewModel.closePdfViewer(); viewModel.openInExternalApp(pdf.item) },
                            onShare = { viewModel.shareItem(pdf.item) },
                            onClose = { viewModel.closePdfViewer() }
                        )
                    }

                    textEditor?.let { ed ->
                        androidx.compose.runtime.key(ed.item.path) {
                            com.maez.qubitexplorer.ui.components.TextEditorScreen(
                                fileName = ed.item.name,
                                initialText = ed.text,
                                loadError = ed.error,
                                readOnlyReason = ed.readOnlyReason,
                                onSave = { viewModel.saveTextEditor(it) },
                                onClose = { viewModel.closeTextEditor() }
                            )
                        }
                    }

                    archiveState?.let { st ->
                        com.maez.qubitexplorer.ui.components.ArchiveBrowserScreen(
                            state = st,
                            onExtract = { viewModel.extractArchive(it) },
                            onOpenEntry = { viewModel.openArchiveEntry(it) },
                            onOpenDestination = { viewModel.openArchiveDestination() },
                            onCancel = { viewModel.cancelArchiveExtraction() },
                            onClose = { viewModel.closeArchive() }
                        )
                    }

                    if (showProminentDisclosure) {
                        GlassAlertDialog(
                            onDismissRequest = { showProminentDisclosure = false },
                            title = {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconBadge(icon = Icons.Default.Security, tint = Aqua, size = 32)
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = stringResource(R.string.main_activity_acceso_a_todos_los_archivos),
                                        color = TextPrimary,
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            },
                            text = {
                                Text(
                                    text = stringResource(R.string.main_activity_por_que_qubit_explorer_necesita),
                                    color = TextSecondary,
                                    fontSize = 12.sp,
                                    lineHeight = 16.sp
                                )
                            },
                            confirmButton = {
                                TextButton(onClick = { launchManageStorageIntent() }) {
                                    Text(
                                        stringResource(R.string.main_activity_continuar_a_ajustes),
                                        color = Aqua,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            },
                            dismissButton = {
                                TextButton(onClick = { showProminentDisclosure = false }) {
                                    Text(
                                        stringResource(R.string.main_activity_ahora_no),
                                        color = TextMuted
                                    )
                                }
                            }
                        )
                    }
                
            }
        }
    }

    private fun requestNotificationPermissionIfRequired() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val isGranted = ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!isGranted) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        requestNotificationPermissionIfRequired()
        val prev = hasAllFilesAccess
        updatePermissionState()
        if (!prev && hasAllFilesAccess) {
            viewModel.refreshCurrentDirectory()
        }
    }

    private fun updatePermissionState() {
        hasAllFilesAccess = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            Environment.isExternalStorageManager()
        } else {
            ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.READ_EXTERNAL_STORAGE
            ) == PackageManager.PERMISSION_GRANTED
        }
    }

    private fun requestStoragePermissions() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && !hasAllFilesAccess) {
            showProminentDisclosure = true
        } else {
            launchManageStorageIntent()
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleExternalIntent(intent)
    }

    /** Abre la carpeta pedida por otra app (p. ej. "Abrir ubicación" en Vidforge). */
    private fun handleExternalIntent(intent: Intent?) {
        if (intent?.action != Intent.ACTION_VIEW) return
        val uri = intent.data ?: return
        val path = ExternalPathResolver.resolve(this, uri) ?: return
        viewModel.openExternalLocation(path, intent.getStringExtra("com.maez.qubitexplorer.extra.REVEAL_PATH"))
    }

    private fun launchManageStorageIntent() {
        showProminentDisclosure = false
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            try {
                val intent = Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION).apply {
                    data = Uri.parse("package:$packageName")
                }
                manageStorageLauncher.launch(intent)
            } catch (_: Exception) {
                val intent = Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION)
                manageStorageLauncher.launch(intent)
            }
        } else {
            legacyPermissionLauncher.launch(
                arrayOf(
                    Manifest.permission.READ_EXTERNAL_STORAGE,
                    Manifest.permission.WRITE_EXTERNAL_STORAGE
                )
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreenContent(
    selectedTab: Int,
    onTabSelected: (Int) -> Unit,
    showTopBar: Boolean = true,
    content: @Composable (PaddingValues) -> Unit
) {
    AppBackground(modifier = Modifier) {
        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                if (showTopBar) TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
                    title = {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(end = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Image(
                                    painter = painterResource(id = R.drawable.app_logo),
                                    contentDescription = "Qubit Explorer",
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                )
                                Spacer(Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = "Qubit Explorer",
                                        color = TextPrimary,
                                        fontSize = 22.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                )
            },
            bottomBar = {
                AppBottomNavigationBar(
                    selectedTab = selectedTab,
                    onTabSelected = onTabSelected
                )
            }
        ) { innerPadding ->
            content(innerPadding)
        }
    }
}

@Preview(showBackground = true)
@Composable
fun MainScreenPreview() {
    QubitExplorerTheme {
        MainScreenContent(
            selectedTab = 0,
            onTabSelected = {},
            content = { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                )
            }
        )
    }
}
