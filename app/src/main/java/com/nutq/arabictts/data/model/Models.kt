package com.nutq.arabictts.data.model

import kotlinx.serialization.Serializable

enum class EngineMode(val labelAr: String, val subtitleAr: String) {
    GEMINI_AI(
        labelAr = "Gemini AI استوديوي",
        subtitleAr = "أصوات طبيعية وتعبيرية فائقة الدقة"
    ),
    DEVICE_OFFLINE(
        labelAr = "محرك الجهاز",
        subtitleAr = "سريع ومجاني ويعمل بدون إنترنت"
    )
}

enum class GeminiTtsModel(val modelId: String, val labelAr: String, val descriptionAr: String) {
    FLASH_TTS(
        modelId = "gemini-3.8-flash-tts",
        labelAr = "Gemini 3.8 Flash TTS",
        descriptionAr = "أعلى جودة استوديوية، أداء درامي وحوارات متقنة"
    ),
    FLASH_LITE_TTS(
        modelId = "gemini-3.8-flash-lite-tts",
        labelAr = "Gemini 3.8 Flash-Lite TTS",
        descriptionAr = "أسرع وأكثر توفيراً للكميات الكبيرة والقراءة اليومية"
    )
}

enum class ThemePreference(val labelAr: String) {
    SYSTEM("حسب النظام"),
    LIGHT("فاتح"),
    DARK("داكن")
}

data class GeminiVoiceProfile(
    val id: String,
    val nameAr: String,
    val traitEn: String,
    val traitAr: String,
    val genderTag: String,
    val bestForAr: String
)

data class DeviceVoiceInfo(
    val name: String,
    val displayName: String,
    val localeTag: String,
    val isArabic: Boolean,
    val isNetworkRequired: Boolean,
    val quality: Int
)

data class StylePreset(
    val id: String,
    val labelAr: String,
    val instructionEn: String,
    val descriptionAr: String
)

data class VocalTag(
    val tag: String,
    val labelAr: String
)

data class SampleTemplate(
    val id: String,
    val titleAr: String,
    val text: String,
    val styleId: String
)

data class DialogueTemplate(
    val id: String,
    val titleAr: String,
    val speakerOneName: String,
    val speakerTwoName: String,
    val turns: List<Pair<Int, String>>
)

@Serializable
data class DialogueTurn(
    val id: String,
    val speakerIndex: Int, // 0 = speaker 1, 1 = speaker 2
    val text: String,
    val styleInstruction: String = ""
)

@Serializable
data class AudioHistoryItem(
    val id: String,
    val title: String,
    val textPreview: String,
    val fullText: String,
    val filePath: String,
    val engineName: String,
    val voiceName: String,
    val styleLabel: String = "",
    val isDialogue: Boolean = false,
    val isCloudEngine: Boolean = false,
    val durationMs: Long = 0L,
    val fileSizeBytes: Long = 0L,
    val createdAtMillis: Long = System.currentTimeMillis()
)

data class AppSettings(
    val apiKey: String = "",
    val defaultEngine: EngineMode = EngineMode.DEVICE_OFFLINE,
    val geminiModel: GeminiTtsModel = GeminiTtsModel.FLASH_TTS,
    val themePreference: ThemePreference = ThemePreference.SYSTEM,
    val autoSaveToHistory: Boolean = true,
    val selectedGeminiVoiceId: String = "Charon",
    val selectedDeviceVoiceName: String = "",
    val speechRate: Float = 1.0f,
    val pitch: Float = 1.0f
)

data class PlayerState(
    val activeItemId: String? = null,
    val activeTitle: String = "",
    val activeSubtitle: String = "",
    val activeFilePath: String? = null,
    val isPlaying: Boolean = false,
    val isPrepared: Boolean = false,
    val currentPositionMs: Long = 0L,
    val durationMs: Long = 0L,
    val playbackSpeed: Float = 1.0f
)

data class TextStats(
    val characters: Int,
    val words: Int,
    val lines: Int,
    val estimatedSeconds: Int,
    val hasDiacritics: Boolean
)
