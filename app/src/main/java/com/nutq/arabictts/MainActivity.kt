package com.nutq.arabictts

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.nutq.arabictts.ui.NutqViewModel
import com.nutq.arabictts.ui.UiEvent
import com.nutq.arabictts.ui.components.MiniAudioPlayerBar
import com.nutq.arabictts.ui.components.NutqBrandBadge
import com.nutq.arabictts.ui.screens.DialogueScreen
import com.nutq.arabictts.ui.screens.LibraryScreen
import com.nutq.arabictts.ui.screens.SettingsScreen
import com.nutq.arabictts.ui.screens.StudioScreen
import com.nutq.arabictts.ui.theme.NutqTheme

enum class AppTab(val labelAr: String, val icon: ImageVector) {
    STUDIO("الاستوديو", Icons.Rounded.GraphicEq),
    DIALOGUE("الحوار", Icons.Rounded.Forum),
    LIBRARY("المكتبة", Icons.Rounded.LibraryMusic),
    SETTINGS("الإعدادات", Icons.Rounded.Settings)
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val vm: NutqViewModel = viewModel()
            val settings by vm.settings.collectAsStateWithLifecycle()
            NutqTheme(themePreference = settings.themePreference) {
                NutqMainScaffold(viewModel = vm)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun NutqMainScaffold(viewModel: NutqViewModel) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val historyItems by viewModel.historyItems.collectAsStateWithLifecycle()
    val playerState by viewModel.playerState.collectAsStateWithLifecycle()
    val deviceVoices by viewModel.deviceVoices.collectAsStateWithLifecycle()
    val isDeviceTtsReady by viewModel.isDeviceTtsReady.collectAsStateWithLifecycle()
    val hasArabicDeviceVoice by viewModel.hasArabicDeviceVoice.collectAsStateWithLifecycle()

    var currentTab by rememberSaveable { mutableStateOf(AppTab.STUDIO) }
    val snackbarHostState = remember { SnackbarHostState() }
    var lastMessageIsError by remember { mutableStateOf(false) }

    val importTxtLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.importTextFromUri(uri)
        }
    }

    val saveWavLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("audio/wav")
    ) { uri ->
        if (uri != null) {
            viewModel.exportActiveAudioToUri(uri)
        }
    }

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                is UiEvent.ShowMessage -> {
                    lastMessageIsError = event.isError
                    snackbarHostState.showSnackbar(event.message)
                }
                is UiEvent.LaunchShare -> {
                    val chooser = Intent.createChooser(event.intent, "مشاركة الملف الصوتي")
                    runCatching { context.startActivity(chooser) }
                }
                UiEvent.OpenSettingsTab -> {
                    currentTab = AppTab.SETTINGS
                }
            }
        }
    }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                ),
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        NutqBrandBadge()
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "نُطق",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "استوديو الصوت العربي",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            )
        },
        snackbarHost = {
            SnackbarHost(hostState = snackbarHostState) { data ->
                Snackbar(
                    snackbarData = data,
                    shape = RoundedCornerShape(14.dp),
                    containerColor = if (lastMessageIsError) MaterialTheme.colorScheme.errorContainer
                    else MaterialTheme.colorScheme.inverseSurface,
                    contentColor = if (lastMessageIsError) MaterialTheme.colorScheme.onErrorContainer
                    else MaterialTheme.colorScheme.inverseOnSurface
                )
            }
        },
        bottomBar = {
            Column(modifier = Modifier.fillMaxWidth()) {
                MiniAudioPlayerBar(
                    state = playerState,
                    onTogglePlayPause = viewModel::togglePlayPause,
                    onSeek = viewModel::seekTo,
                    onCycleSpeed = viewModel::cyclePlaybackSpeed,
                    onShare = {
                        playerState.activeFilePath?.let { path ->
                            viewModel.shareAudio(path, playerState.activeTitle)
                        }
                    },
                    onSave = {
                        val safeName = playerState.activeTitle
                            .replace(Regex("[\\\\/:*?\"<>|]"), "_")
                            .ifBlank { "nutq_audio" } + ".wav"
                        saveWavLauncher.launch(safeName)
                    },
                    onClose = viewModel::closePlayer
                )
                Surface(
                    tonalElevation = 2.dp,
                    color = MaterialTheme.colorScheme.surface
                ) {
                    NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                        AppTab.entries.forEach { tab ->
                            NavigationBarItem(
                                selected = currentTab == tab,
                                onClick = { currentTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = tab.icon,
                                        contentDescription = tab.labelAr
                                    )
                                },
                                label = {
                                    Text(
                                        text = tab.labelAr,
                                        fontWeight = if (currentTab == tab) FontWeight.Bold else FontWeight.Normal
                                    )
                                }
                            )
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (currentTab) {
                AppTab.STUDIO -> StudioScreen(
                    uiState = uiState,
                    settings = settings,
                    deviceVoices = deviceVoices,
                    isDeviceTtsReady = isDeviceTtsReady,
                    hasArabicDeviceVoice = hasArabicDeviceVoice,
                    onTextChange = viewModel::updateStudioText,
                    onEngineChange = viewModel::setEngineMode,
                    onStyleSelect = viewModel::selectStylePreset,
                    onCustomStyleChange = viewModel::updateCustomStyleInstruction,
                    onGeminiVoiceSelect = viewModel::selectGeminiVoice,
                    onDeviceVoiceSelect = viewModel::selectDeviceVoice,
                    onRateChange = viewModel::updateSpeechRate,
                    onPitchChange = viewModel::updatePitch,
                    onInsertTag = viewModel::insertVocalTag,
                    onApplyTemplate = viewModel::applyTemplate,
                    onImportTxtClick = { importTxtLauncher.launch(arrayOf("text/plain", "text/*")) },
                    onDiacritizeClick = viewModel::autoDiacritizeStudioText,
                    onStripDiacriticsClick = viewModel::stripStudioDiacritics,
                    onNormalizeClick = viewModel::normalizeStudioText,
                    onSynthesizeClick = viewModel::synthesizeStudioAudio,
                    onOpenSettingsClick = { currentTab = AppTab.SETTINGS },
                    onRefreshDeviceVoices = viewModel::refreshDeviceVoices,
                    onOpenInstallVoices = viewModel::openInstallArabicVoiceData
                )

                AppTab.DIALOGUE -> DialogueScreen(
                    uiState = uiState,
                    settings = settings,
                    deviceVoices = deviceVoices,
                    onEngineChange = viewModel::setEngineMode,
                    onUpdateSpeakerOne = viewModel::updateSpeakerOne,
                    onUpdateSpeakerTwo = viewModel::updateSpeakerTwo,
                    onAddTurn = viewModel::addDialogueTurn,
                    onUpdateTurnText = viewModel::updateDialogueTurnText,
                    onToggleTurnSpeaker = viewModel::toggleDialogueTurnSpeaker,
                    onRemoveTurn = viewModel::removeDialogueTurn,
                    onApplyTemplate = viewModel::applyDialogueTemplate,
                    onSynthesizeDialogue = viewModel::synthesizeDialogue,
                    onRefreshDeviceVoices = viewModel::refreshDeviceVoices,
                    onOpenInstallVoices = viewModel::openInstallArabicVoiceData
                )

                AppTab.LIBRARY -> LibraryScreen(
                    items = historyItems,
                    playerState = playerState,
                    searchQuery = uiState.librarySearchQuery,
                    activeFilter = uiState.libraryFilter,
                    onSearchChange = viewModel::updateLibrarySearch,
                    onFilterChange = viewModel::updateLibraryFilter,
                    onPlayItem = viewModel::playHistoryItem,
                    onExportItem = { item -> viewModel.exportAudioToMusic(item.filePath, item.title) },
                    onShareItem = { item -> viewModel.shareAudio(item.filePath, item.title) },
                    onLoadToStudio = { item ->
                        viewModel.updateStudioText(item.fullText)
                        currentTab = AppTab.STUDIO
                    },
                    onDeleteItem = viewModel::deleteHistoryItem,
                    onClearAll = viewModel::clearAllHistory
                )

                AppTab.SETTINGS -> SettingsScreen(
                    settings = settings,
                    isTestingConnection = uiState.isTestingConnection,
                    connectionTestResult = uiState.connectionTestResult,
                    hasArabicDeviceVoice = hasArabicDeviceVoice,
                    arabicDeviceVoiceCount = deviceVoices.count { it.isArabic },
                    onSaveApiKey = viewModel::saveApiKey,
                    onTestConnection = viewModel::testGeminiConnection,
                    onDefaultEngineChange = viewModel::updateDefaultEngine,
                    onGeminiModelChange = viewModel::updateGeminiModel,
                    onThemeChange = viewModel::updateThemePreference,
                    onAutoSaveChange = viewModel::updateAutoSave,
                    onRefreshDeviceVoices = viewModel::refreshDeviceVoices,
                    onOpenTtsSettings = viewModel::openAndroidTtsSettings,
                    onOpenInstallVoices = viewModel::openInstallArabicVoiceData
                )
            }
        }
    }
}
