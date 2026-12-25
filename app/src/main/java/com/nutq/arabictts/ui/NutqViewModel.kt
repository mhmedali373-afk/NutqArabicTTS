package com.nutq.arabictts.ui

import android.app.Application
import android.content.Intent
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.nutq.arabictts.NutqApp
import com.nutq.arabictts.data.audio.WavUtils
import com.nutq.arabictts.data.model.AppSettings
import com.nutq.arabictts.data.model.AudioHistoryItem
import com.nutq.arabictts.data.model.DeviceVoiceInfo
import com.nutq.arabictts.data.model.DialogueTemplate
import com.nutq.arabictts.data.model.DialogueTurn
import com.nutq.arabictts.data.model.EngineMode
import com.nutq.arabictts.data.model.GeminiTtsModel
import com.nutq.arabictts.data.model.PlayerState
import com.nutq.arabictts.data.model.SampleTemplate
import com.nutq.arabictts.data.model.ThemePreference
import com.nutq.arabictts.data.model.VoiceCatalog
import com.nutq.arabictts.domain.TextProcessor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.BufferedReader
import java.io.File
import java.io.InputStreamReader
import java.util.UUID

sealed interface UiEvent {
    data class ShowMessage(val message: String, val isError: Boolean = false) : UiEvent
    data class LaunchShare(val intent: Intent) : UiEvent
    data object OpenSettingsTab : UiEvent
}

data class DialogueUiState(
    val speakerOneName: String = "أحمد",
    val speakerOneGeminiVoiceId: String = "Puck",
    val speakerOneDeviceVoiceName: String = "",
    val speakerOneStyleId: String = "podcast",
    val speakerTwoName: String = "سارة",
    val speakerTwoGeminiVoiceId: String = "Kore",
    val speakerTwoDeviceVoiceName: String = "",
    val speakerTwoStyleId: String = "natural",
    val turns: List<DialogueTurn> = listOf(
        DialogueTurn(
            id = "turn_1",
            speakerIndex = 0,
            text = "أَهْلاً بِكُمْ في اسْتُودْيو نُطق لِتَحْويلِ النُّصوصِ إلى حِوارٍ عَرَبِيٍّ طَبيعِيّ."
        ),
        DialogueTurn(
            id = "turn_2",
            speakerIndex = 1,
            text = "شُكْراً لَكَ! <short pause> يُمْكِنُكَ الآنَ إِضافَةُ جُمَلٍ مُتَعَدِّدَةٍ وَتَخْصيصُ صَوْتِ وَنَبْرَةِ كُلِّ مُتَحَدِّث."
        )
    )
)

data class MainUiState(
    val studioText: String = "",
    val engineMode: EngineMode = EngineMode.DEVICE_OFFLINE,
    val selectedStyleId: String = "natural",
    val customStyleInstruction: String = "",
    val isSynthesizing: Boolean = false,
    val isDiacritizing: Boolean = false,
    val isTestingConnection: Boolean = false,
    val connectionTestResult: Pair<Boolean, String>? = null,
    val librarySearchQuery: String = "",
    val libraryFilter: LibraryFilter = LibraryFilter.ALL,
    val dialogue: DialogueUiState = DialogueUiState()
)

enum class LibraryFilter(val labelAr: String) {
    ALL("الكل"),
    SINGLE("نصوص مفردة"),
    DIALOGUE("حوارات"),
    CLOUD("Gemini AI"),
    OFFLINE("الجهاز")
}

class NutqViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as NutqApp
    private val settingsStore = app.settingsStore
    private val historyRepo = app.historyRepository
    private val androidTts = app.androidTtsEngine
    private val geminiApi = app.geminiApiClient
    private val player = app.audioPlayerManager

    val settings: StateFlow<AppSettings> = settingsStore.settings
    val historyItems: StateFlow<List<AudioHistoryItem>> = historyRepo.items
    val playerState: StateFlow<PlayerState> = player.state
    val deviceVoices: StateFlow<List<DeviceVoiceInfo>> = androidTts.availableVoices
    val isDeviceTtsReady: StateFlow<Boolean> = androidTts.isReady
    val hasArabicDeviceVoice: StateFlow<Boolean> = androidTts.hasArabicVoice
    val deviceTtsError: StateFlow<String?> = androidTts.initError

    private val _uiState = MutableStateFlow(
        MainUiState(engineMode = settingsStore.settings.value.defaultEngine)
    )
    val uiState: StateFlow<MainUiState> = _uiState.asStateFlow()

    private val _events = MutableSharedFlow<UiEvent>(extraBufferCapacity = 8)
    val events: SharedFlow<UiEvent> = _events.asSharedFlow()

    private fun emitMessage(message: String, isError: Boolean = false) {
        _events.tryEmit(UiEvent.ShowMessage(message, isError))
    }

    // --- Studio editor actions ---

    fun updateStudioText(newText: String) {
        _uiState.update { it.copy(studioText = newText) }
    }

    fun setEngineMode(mode: EngineMode) {
        _uiState.update { it.copy(engineMode = mode) }
    }

    fun selectStylePreset(styleId: String) {
        _uiState.update { it.copy(selectedStyleId = styleId) }
    }

    fun updateCustomStyleInstruction(instruction: String) {
        _uiState.update { it.copy(customStyleInstruction = instruction) }
    }

    fun selectGeminiVoice(voiceId: String) {
        settingsStore.updateSelectedGeminiVoice(voiceId)
    }

    fun selectDeviceVoice(voiceName: String) {
        settingsStore.updateSelectedDeviceVoice(voiceName)
    }

    fun updateSpeechRate(rate: Float) {
        settingsStore.updateSpeechRate(rate)
    }

    fun updatePitch(pitch: Float) {
        settingsStore.updatePitch(pitch)
    }

    fun insertVocalTag(tag: String) {
        _uiState.update {
            it.copy(studioText = TextProcessor.insertTagAtEnd(it.studioText, tag))
        }
    }

    fun applyTemplate(template: SampleTemplate) {
        _uiState.update {
            it.copy(
                studioText = template.text,
                selectedStyleId = template.styleId
            )
        }
    }

    fun normalizeStudioText() {
        val cleaned = TextProcessor.normalizeForSpeech(_uiState.value.studioText)
        _uiState.update { it.copy(studioText = cleaned) }
        emitMessage("تم تنظيف وتنسيق النص العربي بنجاح.")
    }

    fun stripStudioDiacritics() {
        val cleaned = TextProcessor.stripDiacritics(_uiState.value.studioText)
        _uiState.update { it.copy(studioText = cleaned) }
        emitMessage("تمت إزالة التشكيل من النص.")
    }

    fun importTextFromUri(uri: Uri) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    app.contentResolver.openInputStream(uri)?.use { stream ->
                        BufferedReader(InputStreamReader(stream, Charsets.UTF_8)).readText()
                    } ?: error("تعذر قراءة الملف المحدد.")
                }
            }
            result.fold(
                onSuccess = { raw ->
                    val cleaned = TextProcessor.normalizeForSpeech(raw).take(12_000)
                    if (cleaned.isBlank()) {
                        emitMessage("الملف فارغ أو لا يحتوي على نص مقروء.", isError = true)
                    } else {
                        _uiState.update { it.copy(studioText = cleaned) }
                        emitMessage("تم استيراد النص بنجاح (${TextProcessor.analyze(cleaned).words} كلمة).")
                    }
                },
                onFailure = { err ->
                    emitMessage(err.message ?: "فشل استيراد الملف النصي.", isError = true)
                }
            )
        }
    }

    fun autoDiacritizeStudioText() {
        val currentText = _uiState.value.studioText.trim()
        if (currentText.isBlank()) {
            emitMessage("أدخل نصاً عربياً أولاً لإضافة التشكيل.", isError = true)
            return
        }
        val apiKey = settings.value.apiKey
        if (apiKey.isBlank()) {
            emitMessage("أضف مفتاح Gemini API في الإعدادات لاستخدام التشكيل التلقائي.", isError = true)
            _events.tryEmit(UiEvent.OpenSettingsTab)
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isDiacritizing = true) }
            val result = geminiApi.diacritizeArabicText(apiKey, currentText)
            _uiState.update { it.copy(isDiacritizing = false) }
            result.fold(
                onSuccess = { vocalized ->
                    _uiState.update { it.copy(studioText = vocalized) }
                    emitMessage("تم تشكيل النص العربي بنجاح لتحسين جودة النطق!")
                },
                onFailure = { err ->
                    emitMessage(err.message ?: "تعذر تشكيل النص الآن.", isError = true)
                }
            )
        }
    }

    fun synthesizeStudioAudio() {
        val state = _uiState.value
        val currentSettings = settings.value
        val rawText = state.studioText.trim()
        if (rawText.isBlank()) {
            emitMessage("اكتب أو الصق نصاً عربياً أولاً.", isError = true)
            return
        }
        if (state.isSynthesizing) return

        when (state.engineMode) {
            EngineMode.GEMINI_AI -> synthesizeStudioWithGemini(rawText, state, currentSettings)
            EngineMode.DEVICE_OFFLINE -> synthesizeStudioWithDevice(rawText, currentSettings)
        }
    }

    private fun synthesizeStudioWithGemini(
        rawText: String,
        state: MainUiState,
        currentSettings: AppSettings
    ) {
        if (currentSettings.apiKey.isBlank()) {
            emitMessage("يرجى إضافة مفتاح Gemini API في الإعدادات لاستخدام الأصوات الاستوديوية.", isError = true)
            _events.tryEmit(UiEvent.OpenSettingsTab)
            return
        }

        val voice = VoiceCatalog.findVoice(currentSettings.selectedGeminiVoiceId)
        val stylePreset = VoiceCatalog.findStyle(state.selectedStyleId)
        val styleInstruction = state.customStyleInstruction.trim().ifEmpty { stylePreset.instructionEn }
        val styleLabel = if (state.customStyleInstruction.isNotBlank()) "أسلوب مخصص" else stylePreset.labelAr

        viewModelScope.launch {
            _uiState.update { it.copy(isSynthesizing = true) }
            val apiResult = geminiApi.synthesizeSingleSpeaker(
                apiKey = currentSettings.apiKey,
                modelId = currentSettings.geminiModel.modelId,
                text = rawText,
                voiceId = voice.id,
                styleInstruction = styleInstruction
            )
            apiResult.fold(
                onSuccess = { payload ->
                    val item = historyRepo.saveAudioItem(
                        wavBytes = payload.wavBytes,
                        fullText = rawText,
                        engineName = currentSettings.geminiModel.labelAr,
                        voiceName = "${voice.nameAr} (${voice.id})",
                        styleLabel = styleLabel,
                        isDialogue = false,
                        isCloudEngine = true,
                        saveToHistory = currentSettings.autoSaveToHistory
                    )
                    _uiState.update { it.copy(isSynthesizing = false) }
                    playHistoryItem(item)
                    emitMessage("تم توليد الصوت الاستوديوي بنجاح!")
                },
                onFailure = { err ->
                    _uiState.update { it.copy(isSynthesizing = false) }
                    emitMessage(err.message ?: "حدث خطأ أثناء الاتصال بـ Gemini TTS.", isError = true)
                }
            )
        }
    }

    private fun synthesizeStudioWithDevice(
        rawText: String,
        currentSettings: AppSettings
    ) {
        val cleanText = TextProcessor.stripVocalTagsForOfflineTts(rawText)
        if (cleanText.isBlank()) {
            emitMessage("النص لا يحتوي على كلمات قابلة للنطق.", isError = true)
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isSynthesizing = true) }
            val tempFile = File(historyRepo.cacheAudioDir, "temp_tts_${System.currentTimeMillis()}.wav")
            val ttsResult = androidTts.synthesizeToWavFile(
                text = cleanText,
                outputFile = tempFile,
                voiceName = currentSettings.selectedDeviceVoiceName,
                speechRate = currentSettings.speechRate,
                pitch = currentSettings.pitch
            )
            ttsResult.fold(
                onSuccess = { wavFile ->
                    val voiceDisplay = deviceVoices.value
                        .firstOrNull { it.name == currentSettings.selectedDeviceVoiceName }
                        ?.displayName
                        ?: "صوت الجهاز العربي"
                    val item = historyRepo.saveExistingFileAsHistory(
                        sourceFile = wavFile,
                        fullText = rawText,
                        engineName = "محرك الجهاز (بدون إنترنت)",
                        voiceName = voiceDisplay,
                        isDialogue = false,
                        isCloudEngine = false,
                        saveToHistory = currentSettings.autoSaveToHistory
                    )
                    runCatching { wavFile.delete() }
                    _uiState.update { it.copy(isSynthesizing = false) }
                    playHistoryItem(item)
                    emitMessage("تم تحويل النص إلى صوت بنجاح!")
                },
                onFailure = { err ->
                    runCatching { tempFile.delete() }
                    _uiState.update { it.copy(isSynthesizing = false) }
                    emitMessage(err.message ?: "تعذر التوليد عبر محرك الجهاز.", isError = true)
                }
            )
        }
    }

    // --- Dialogue Studio actions ---

    fun updateSpeakerOne(name: String? = null, geminiVoiceId: String? = null, deviceVoiceName: String? = null, styleId: String? = null) {
        _uiState.update { st ->
            st.copy(
                dialogue = st.dialogue.copy(
                    speakerOneName = name ?: st.dialogue.speakerOneName,
                    speakerOneGeminiVoiceId = geminiVoiceId ?: st.dialogue.speakerOneGeminiVoiceId,
                    speakerOneDeviceVoiceName = deviceVoiceName ?: st.dialogue.speakerOneDeviceVoiceName,
                    speakerOneStyleId = styleId ?: st.dialogue.speakerOneStyleId
                )
            )
        }
    }

    fun updateSpeakerTwo(name: String? = null, geminiVoiceId: String? = null, deviceVoiceName: String? = null, styleId: String? = null) {
        _uiState.update { st ->
            st.copy(
                dialogue = st.dialogue.copy(
                    speakerTwoName = name ?: st.dialogue.speakerTwoName,
                    speakerTwoGeminiVoiceId = geminiVoiceId ?: st.dialogue.speakerTwoGeminiVoiceId,
                    speakerTwoDeviceVoiceName = deviceVoiceName ?: st.dialogue.speakerTwoDeviceVoiceName,
                    speakerTwoStyleId = styleId ?: st.dialogue.speakerTwoStyleId
                )
            )
        }
    }

    fun addDialogueTurn(speakerIndex: Int) {
        val newTurn = DialogueTurn(
            id = UUID.randomUUID().toString(),
            speakerIndex = speakerIndex.coerceIn(0, 1),
            text = ""
        )
        _uiState.update { st ->
            st.copy(dialogue = st.dialogue.copy(turns = st.dialogue.turns + newTurn))
        }
    }

    fun updateDialogueTurnText(turnId: String, text: String) {
        _uiState.update { st ->
            val updated = st.dialogue.turns.map { if (it.id == turnId) it.copy(text = text) else it }
            st.copy(dialogue = st.dialogue.copy(turns = updated))
        }
    }

    fun toggleDialogueTurnSpeaker(turnId: String) {
        _uiState.update { st ->
            val updated = st.dialogue.turns.map {
                if (it.id == turnId) it.copy(speakerIndex = if (it.speakerIndex == 0) 1 else 0) else it
            }
            st.copy(dialogue = st.dialogue.copy(turns = updated))
        }
    }

    fun removeDialogueTurn(turnId: String) {
        _uiState.update { st ->
            val remaining = st.dialogue.turns.filterNot { it.id == turnId }
            st.copy(dialogue = st.dialogue.copy(turns = remaining))
        }
    }

    fun applyDialogueTemplate(template: DialogueTemplate) {
        _uiState.update { st ->
            st.copy(
                dialogue = st.dialogue.copy(
                    speakerOneName = template.speakerOneName,
                    speakerTwoName = template.speakerTwoName,
                    turns = template.turns.mapIndexed { idx, (speakerIdx, text) ->
                        DialogueTurn(
                            id = "${template.id}_$idx",
                            speakerIndex = speakerIdx,
                            text = text
                        )
                    }
                )
            )
        }
    }

    fun synthesizeDialogue() {
        val state = _uiState.value
        val dialogue = state.dialogue
        val currentSettings = settings.value
        val nonEmptyTurns = dialogue.turns.filter { it.text.isNotBlank() }
        if (nonEmptyTurns.isEmpty()) {
            emitMessage("أضف جملة واحدة على الأقل في الحوار.", isError = true)
            return
        }
        if (state.isSynthesizing) return

        val s1Name = dialogue.speakerOneName.trim().ifEmpty { "المتحدث 1" }
        val s2Name = dialogue.speakerTwoName.trim().ifEmpty { "المتحدث 2" }
        val fullTranscript = nonEmptyTurns.joinToString("\n") { turn ->
            val who = if (turn.speakerIndex == 0) s1Name else s2Name
            "$who: ${turn.text.trim()}"
        }

        if (state.engineMode == EngineMode.GEMINI_AI) {
            if (currentSettings.apiKey.isBlank()) {
                emitMessage("أضف مفتاح Gemini API في الإعدادات لتوليد حوار متعدد الأصوات بذكاء Gemini.", isError = true)
                _events.tryEmit(UiEvent.OpenSettingsTab)
                return
            }
            val voice1 = VoiceCatalog.findVoice(dialogue.speakerOneGeminiVoiceId)
            val voice2 = VoiceCatalog.findVoice(dialogue.speakerTwoGeminiVoiceId)
            val style1 = VoiceCatalog.findStyle(dialogue.speakerOneStyleId).instructionEn
            val style2 = VoiceCatalog.findStyle(dialogue.speakerTwoStyleId).instructionEn

            viewModelScope.launch {
                _uiState.update { it.copy(isSynthesizing = true) }
                val res = geminiApi.synthesizeMultiSpeaker(
                    apiKey = currentSettings.apiKey,
                    modelId = currentSettings.geminiModel.modelId,
                    speakerOneName = s1Name,
                    speakerOneVoiceId = voice1.id,
                    speakerTwoName = s2Name,
                    speakerTwoVoiceId = voice2.id,
                    turns = nonEmptyTurns,
                    defaultStyleOne = style1,
                    defaultStyleTwo = style2
                )
                res.fold(
                    onSuccess = { payload ->
                        val item = historyRepo.saveAudioItem(
                            wavBytes = payload.wavBytes,
                            fullText = fullTranscript,
                            engineName = currentSettings.geminiModel.labelAr,
                            voiceName = "${voice1.nameAr} × ${voice2.nameAr}",
                            styleLabel = "حوار ثنائي",
                            isDialogue = true,
                            isCloudEngine = true,
                            saveToHistory = currentSettings.autoSaveToHistory,
                            customTitle = "حوار: $s1Name و$s2Name"
                        )
                        _uiState.update { it.copy(isSynthesizing = false) }
                        playHistoryItem(item)
                        emitMessage("تم إنتاج الحوار الصوتي بنجاح!")
                    },
                    onFailure = { err ->
                        _uiState.update { it.copy(isSynthesizing = false) }
                        emitMessage(err.message ?: "تعذر إنتاج الحوار الصوتي.", isError = true)
                    }
                )
            }
        } else {
            // Offline mode: synthesize each turn sequentially with distinct pitch/voice and stitch WAVs
            viewModelScope.launch {
                _uiState.update { it.copy(isSynthesizing = true) }
                val segments = mutableListOf<ByteArray>()
                val tempFiles = mutableListOf<File>()
                var failedError: String? = null

                for ((index, turn) in nonEmptyTurns.withIndex()) {
                    val tempFile = File(historyRepo.cacheAudioDir, "dlg_${index}_${System.currentTimeMillis()}.wav")
                    tempFiles.add(tempFile)
                    val isOne = turn.speakerIndex == 0
                    val pitchForTurn = if (isOne) 0.94f else 1.12f
                    val voiceName = if (isOne) {
                        dialogue.speakerOneDeviceVoiceName.ifBlank { currentSettings.selectedDeviceVoiceName }
                    } else {
                        dialogue.speakerTwoDeviceVoiceName.ifBlank { currentSettings.selectedDeviceVoiceName }
                    }
                    val cleaned = TextProcessor.stripVocalTagsForOfflineTts(turn.text)
                    val res = androidTts.synthesizeToWavFile(
                        text = cleaned,
                        outputFile = tempFile,
                        voiceName = voiceName,
                        speechRate = currentSettings.speechRate,
                        pitch = pitchForTurn
                    )
                    val fileOut = res.getOrElse { err ->
                        failedError = err.message ?: "فشل توليد الجملة رقم ${index + 1}"
                        null
                    }
                    if (fileOut == null) break
                    segments.add(withContext(Dispatchers.IO) { fileOut.readBytes() })
                }

                tempFiles.forEach { runCatching { it.delete() } }

                if (failedError != null || segments.isEmpty()) {
                    _uiState.update { it.copy(isSynthesizing = false) }
                    emitMessage(failedError ?: "تعذر دمج مقاطع الحوار.", isError = true)
                    return@launch
                }

                val stitched = withContext(Dispatchers.Default) {
                    WavUtils.concatenateWavBytes(segments, gapMs = 280)
                }
                val item = historyRepo.saveAudioItem(
                    wavBytes = stitched,
                    fullText = fullTranscript,
                    engineName = "محرك الجهاز (حوار مدمج)",
                    voiceName = "$s1Name × $s2Name",
                    styleLabel = "حوار ثنائي",
                    isDialogue = true,
                    isCloudEngine = false,
                    saveToHistory = currentSettings.autoSaveToHistory,
                    customTitle = "حوار: $s1Name و$s2Name"
                )
                _uiState.update { it.copy(isSynthesizing = false) }
                playHistoryItem(item)
                emitMessage("تم إنتاج الحوار ودمجه في ملف WAV واحد بنجاح!")
            }
        }
    }

    // --- Library actions ---

    fun updateLibrarySearch(query: String) {
        _uiState.update { it.copy(librarySearchQuery = query) }
    }

    fun updateLibraryFilter(filter: LibraryFilter) {
        _uiState.update { it.copy(libraryFilter = filter) }
    }

    fun deleteHistoryItem(id: String) {
        viewModelScope.launch {
            if (player.state.value.activeItemId == id) {
                player.stopAndClear()
            }
            historyRepo.deleteItem(id)
            emitMessage("تم حذف التسجيل.")
        }
    }

    fun clearAllHistory() {
        viewModelScope.launch {
            player.stopAndClear()
            historyRepo.clearAll()
            emitMessage("تم مسح مكتبة التسجيلات بالكامل.")
        }
    }

    fun exportAudioToMusic(filePath: String, title: String) {
        viewModelScope.launch {
            val result = historyRepo.exportToDeviceMusic(filePath, title)
            result.fold(
                onSuccess = { path -> emitMessage("تم حفظ الملف في: $path") },
                onFailure = { err -> emitMessage(err.message ?: "فشل تصدير الملف الصوتي.", isError = true) }
            )
        }
    }

    fun exportActiveAudioToUri(destinationUri: Uri) {
        val activePath = player.state.value.activeFilePath ?: return
        viewModelScope.launch(Dispatchers.IO) {
            val res = historyRepo.exportToUri(activePath, destinationUri)
            res.fold(
                onSuccess = { emitMessage("تم حفظ ملف WAV بنجاح في المكان المحدد.") },
                onFailure = { err -> emitMessage(err.message ?: "فشل حفظ الملف.", isError = true) }
            )
        }
    }

    fun shareAudio(filePath: String, title: String) {
        val intent = historyRepo.createShareIntent(filePath, title)
        if (intent != null) {
            _events.tryEmit(UiEvent.LaunchShare(intent))
        } else {
            emitMessage("ملف الصوت غير متاح للمشاركة.", isError = true)
        }
    }

    // --- Player controls ---

    fun playHistoryItem(item: AudioHistoryItem) {
        player.playFile(
            filePath = item.filePath,
            title = item.title,
            subtitle = "${item.voiceName} • ${item.engineName}",
            itemId = item.id
        )
    }

    fun togglePlayPause() = player.togglePlayPause()
    fun seekTo(positionMs: Long) = player.seekTo(positionMs)
    fun cyclePlaybackSpeed() = player.cycleSpeed()
    fun closePlayer() = player.stopAndClear()

    // --- Settings actions ---

    fun saveApiKey(rawKey: String) {
        settingsStore.updateApiKey(rawKey)
        _uiState.update { it.copy(connectionTestResult = null) }
        if (rawKey.isNotBlank()) {
            _uiState.update { it.copy(engineMode = EngineMode.GEMINI_AI) }
            emitMessage("تم حفظ مفتاح Gemini API بشكل مشفر على جهازك.")
        } else {
            emitMessage("تم مسح مفتاح Gemini API.")
        }
    }

    fun testGeminiConnection(rawKey: String) {
        val keyToTest = rawKey.trim()
        if (keyToTest.isBlank()) {
            _uiState.update {
                it.copy(connectionTestResult = false to "أدخل مفتاح Gemini API أولاً.")
            }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isTestingConnection = true, connectionTestResult = null) }
            val result = geminiApi.testConnection(keyToTest)
            _uiState.update { state ->
                state.copy(
                    isTestingConnection = false,
                    connectionTestResult = result.fold(
                        onSuccess = { true to it },
                        onFailure = { false to (it.message ?: "فشل التحقق من الاتصال.") }
                    )
                )
            }
        }
    }

    fun updateDefaultEngine(engine: EngineMode) {
        settingsStore.updateDefaultEngine(engine)
        _uiState.update { it.copy(engineMode = engine) }
    }

    fun updateGeminiModel(model: GeminiTtsModel) {
        settingsStore.updateGeminiModel(model)
    }

    fun updateThemePreference(theme: ThemePreference) {
        settingsStore.updateTheme(theme)
    }

    fun updateAutoSave(enabled: Boolean) {
        settingsStore.updateAutoSave(enabled)
    }

    fun refreshDeviceVoices() {
        androidTts.refreshVoices()
        emitMessage("تم تحديث قائمة أصوات الجهاز.")
    }

    fun openAndroidTtsSettings() {
        androidTts.openTtsSettings(app)
    }

    fun openInstallArabicVoiceData() {
        androidTts.openInstallVoiceData(app)
    }
}
