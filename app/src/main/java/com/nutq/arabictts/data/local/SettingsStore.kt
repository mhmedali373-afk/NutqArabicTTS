package com.nutq.arabictts.data.local

import android.content.Context
import android.content.SharedPreferences
import com.nutq.arabictts.data.model.AppSettings
import com.nutq.arabictts.data.model.EngineMode
import com.nutq.arabictts.data.model.GeminiTtsModel
import com.nutq.arabictts.data.model.ThemePreference
import com.nutq.arabictts.util.SecureKeyCipher
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class SettingsStore(context: Context) {

    private val prefs: SharedPreferences =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _settings = MutableStateFlow(loadSettings())
    val settings: StateFlow<AppSettings> = _settings.asStateFlow()

    private fun loadSettings(): AppSettings {
        val encryptedKey = prefs.getString(KEY_API_KEY_ENC, "").orEmpty()
        val apiKey = SecureKeyCipher.decrypt(encryptedKey)

        val defaultEngineName = prefs.getString(
            KEY_DEFAULT_ENGINE,
            if (apiKey.isNotBlank()) EngineMode.GEMINI_AI.name else EngineMode.DEVICE_OFFLINE.name
        )
        val defaultEngine = EngineMode.entries.firstOrNull { it.name == defaultEngineName }
            ?: EngineMode.DEVICE_OFFLINE

        val modelName = prefs.getString(KEY_GEMINI_MODEL, GeminiTtsModel.FLASH_TTS.name)
        val geminiModel = GeminiTtsModel.entries.firstOrNull { it.name == modelName }
            ?: GeminiTtsModel.FLASH_TTS

        val themeName = prefs.getString(KEY_THEME, ThemePreference.SYSTEM.name)
        val theme = ThemePreference.entries.firstOrNull { it.name == themeName }
            ?: ThemePreference.SYSTEM

        return AppSettings(
            apiKey = apiKey,
            defaultEngine = defaultEngine,
            geminiModel = geminiModel,
            themePreference = theme,
            autoSaveToHistory = prefs.getBoolean(KEY_AUTO_SAVE, true),
            selectedGeminiVoiceId = prefs.getString(KEY_GEMINI_VOICE, "Charon") ?: "Charon",
            selectedDeviceVoiceName = prefs.getString(KEY_DEVICE_VOICE, "").orEmpty(),
            speechRate = prefs.getFloat(KEY_SPEECH_RATE, 1.0f).coerceIn(0.5f, 2.0f),
            pitch = prefs.getFloat(KEY_PITCH, 1.0f).coerceIn(0.5f, 2.0f)
        )
    }

    fun updateApiKey(rawKey: String) {
        val trimmed = rawKey.trim()
        val encrypted = if (trimmed.isEmpty()) "" else SecureKeyCipher.encrypt(trimmed)
        prefs.edit().putString(KEY_API_KEY_ENC, encrypted).apply()
        _settings.value = _settings.value.copy(apiKey = trimmed)
    }

    fun updateDefaultEngine(engine: EngineMode) {
        prefs.edit().putString(KEY_DEFAULT_ENGINE, engine.name).apply()
        _settings.value = _settings.value.copy(defaultEngine = engine)
    }

    fun updateGeminiModel(model: GeminiTtsModel) {
        prefs.edit().putString(KEY_GEMINI_MODEL, model.name).apply()
        _settings.value = _settings.value.copy(geminiModel = model)
    }

    fun updateTheme(theme: ThemePreference) {
        prefs.edit().putString(KEY_THEME, theme.name).apply()
        _settings.value = _settings.value.copy(themePreference = theme)
    }

    fun updateAutoSave(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_AUTO_SAVE, enabled).apply()
        _settings.value = _settings.value.copy(autoSaveToHistory = enabled)
    }

    fun updateSelectedGeminiVoice(voiceId: String) {
        prefs.edit().putString(KEY_GEMINI_VOICE, voiceId).apply()
        _settings.value = _settings.value.copy(selectedGeminiVoiceId = voiceId)
    }

    fun updateSelectedDeviceVoice(voiceName: String) {
        prefs.edit().putString(KEY_DEVICE_VOICE, voiceName).apply()
        _settings.value = _settings.value.copy(selectedDeviceVoiceName = voiceName)
    }

    fun updateSpeechRate(rate: Float) {
        val clamped = rate.coerceIn(0.5f, 2.0f)
        prefs.edit().putFloat(KEY_SPEECH_RATE, clamped).apply()
        _settings.value = _settings.value.copy(speechRate = clamped)
    }

    fun updatePitch(pitch: Float) {
        val clamped = pitch.coerceIn(0.5f, 2.0f)
        prefs.edit().putFloat(KEY_PITCH, clamped).apply()
        _settings.value = _settings.value.copy(pitch = clamped)
    }

    companion object {
        private const val PREFS_NAME = "nutq_settings_prefs"
        private const val KEY_API_KEY_ENC = "gemini_api_key_enc"
        private const val KEY_DEFAULT_ENGINE = "default_engine"
        private const val KEY_GEMINI_MODEL = "gemini_model"
        private const val KEY_THEME = "theme_preference"
        private const val KEY_AUTO_SAVE = "auto_save_history"
        private const val KEY_GEMINI_VOICE = "selected_gemini_voice"
        private const val KEY_DEVICE_VOICE = "selected_device_voice"
        private const val KEY_SPEECH_RATE = "speech_rate"
        private const val KEY_PITCH = "speech_pitch"
    }
}
