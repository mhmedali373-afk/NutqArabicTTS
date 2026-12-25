package com.nutq.arabictts.data.tts

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.speech.tts.Voice
import com.nutq.arabictts.data.model.DeviceVoiceInfo
import kotlinx.coroutines.CancellableContinuation
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import java.io.File
import java.util.Locale
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import kotlin.coroutines.resume

class AndroidTtsEngine(private val context: Context) {

    private var tts: TextToSpeech? = null
    private val pendingCallbacks = ConcurrentHashMap<String, (Result<Unit>) -> Unit>()

    private val _isReady = MutableStateFlow(false)
    val isReady: StateFlow<Boolean> = _isReady.asStateFlow()

    private val _hasArabicVoice = MutableStateFlow(false)
    val hasArabicVoice: StateFlow<Boolean> = _hasArabicVoice.asStateFlow()

    private val _availableVoices = MutableStateFlow<List<DeviceVoiceInfo>>(emptyList())
    val availableVoices: StateFlow<List<DeviceVoiceInfo>> = _availableVoices.asStateFlow()

    private val _initError = MutableStateFlow<String?>(null)
    val initError: StateFlow<String?> = _initError.asStateFlow()

    init {
        initialize()
    }

    fun initialize() {
        runCatching { tts?.shutdown() }
        _isReady.value = false
        _initError.value = null

        tts = TextToSpeech(context.applicationContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                val engine = tts ?: return@TextToSpeech
                engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) = Unit

                    override fun onDone(utteranceId: String?) {
                        utteranceId?.let { id ->
                            pendingCallbacks.remove(id)?.invoke(Result.success(Unit))
                        }
                    }

                    @Deprecated("Deprecated in Java")
                    override fun onError(utteranceId: String?) {
                        utteranceId?.let { id ->
                            pendingCallbacks.remove(id)?.invoke(
                                Result.failure(IllegalStateException("فشل توليد الصوت عبر محرك الجهاز"))
                            )
                        }
                    }

                    override fun onError(utteranceId: String?, errorCode: Int) {
                        utteranceId?.let { id ->
                            pendingCallbacks.remove(id)?.invoke(
                                Result.failure(IllegalStateException("خطأ من محرك الصوت (رمز: $errorCode)"))
                            )
                        }
                    }
                })

                val arabicLocale = Locale("ar")
                val langSupport = engine.isLanguageAvailable(arabicLocale)
                val voicesList = loadVoices(engine)
                _availableVoices.value = voicesList
                val arabicAvailable = langSupport >= TextToSpeech.LANG_AVAILABLE ||
                    voicesList.any { it.isArabic }
                _hasArabicVoice.value = arabicAvailable
                if (arabicAvailable) {
                    engine.language = arabicLocale
                }
                _isReady.value = true
            } else {
                _isReady.value = false
                _initError.value = "تعذر تشغيل محرك النطق المدمج في هذا الجهاز."
            }
        }
    }

    private fun loadVoices(engine: TextToSpeech): List<DeviceVoiceInfo> {
        val rawVoices: Set<Voice> = runCatching { engine.voices ?: emptySet() }.getOrDefault(emptySet())
        return rawVoices
            .map { voice ->
                val loc = voice.locale
                val isArabic = loc.language.equals("ar", ignoreCase = true)
                val localeDisplay = loc.getDisplayName(Locale("ar")).ifBlank { loc.toLanguageTag() }
                val tagLabel = when {
                    voice.name.contains("network", ignoreCase = true) -> "عبر الشبكة"
                    voice.isNetworkRequiresFlag() -> "عبر الشبكة"
                    else -> "بدون إنترنت"
                }
                val friendlyName = if (isArabic) {
                    val shortId = voice.name.substringAfterLast("-").take(10)
                    "صوت عربي ($localeDisplay) • $tagLabel [$shortId]"
                } else {
                    "$localeDisplay • ${voice.name.takeLast(10)}"
                }
                DeviceVoiceInfo(
                    name = voice.name,
                    displayName = friendlyName,
                    localeTag = loc.toLanguageTag(),
                    isArabic = isArabic,
                    isNetworkRequired = voice.isNetworkRequiresFlag(),
                    quality = voice.quality
                )
            }
            .sortedWith(
                compareByDescending<DeviceVoiceInfo> { it.isArabic }
                    .thenBy { it.isNetworkRequired }
                    .thenByDescending { it.quality }
                    .thenBy { it.displayName }
            )
    }

    private fun Voice.isNetworkRequiresFlag(): Boolean = this.isNetworkConnectionRequired

    fun refreshVoices() {
        val engine = tts ?: return
        if (!_isReady.value) {
            initialize()
            return
        }
        val voices = loadVoices(engine)
        _availableVoices.value = voices
        _hasArabicVoice.value = voices.any { it.isArabic } ||
            engine.isLanguageAvailable(Locale("ar")) >= TextToSpeech.LANG_AVAILABLE
    }

    /**
     * Synthesizes Arabic text to a WAV file using the device TextToSpeech engine.
     */
    suspend fun synthesizeToWavFile(
        text: String,
        outputFile: File,
        voiceName: String = "",
        speechRate: Float = 1.0f,
        pitch: Float = 1.0f
    ): Result<File> {
        val engine = tts
            ?: return Result.failure(IllegalStateException("محرك الصوت غير مهيأ بعد."))
        if (!_isReady.value) {
            return Result.failure(IllegalStateException("محرك الصوت قيد التهيئة، حاول بعد لحظة."))
        }
        if (text.isBlank()) {
            return Result.failure(IllegalArgumentException("يرجى إدخال نص أولاً."))
        }

        val selectedVoice = if (voiceName.isNotBlank()) {
            runCatching { engine.voices?.firstOrNull { it.name == voiceName } }.getOrNull()
        } else {
            runCatching {
                engine.voices
                    ?.filter { it.locale.language.equals("ar", ignoreCase = true) }
                    ?.sortedWith(
                        compareBy<Voice> { it.isNetworkConnectionRequired }
                            .thenByDescending { it.quality }
                    )
                    ?.firstOrNull()
            }.getOrNull()
        }

        if (selectedVoice != null) {
            engine.voice = selectedVoice
        } else {
            engine.language = Locale("ar")
        }
        engine.setSpeechRate(speechRate.coerceIn(0.5f, 2.0f))
        engine.setPitch(pitch.coerceIn(0.5f, 2.0f))

        outputFile.parentFile?.mkdirs()
        val utteranceId = "nutq_${UUID.randomUUID()}"

        val result = withTimeoutOrNull(90_000L) {
            suspendCancellableCoroutine<Result<Unit>> { cont: CancellableContinuation<Result<Unit>> ->
                pendingCallbacks[utteranceId] = { res ->
                    if (cont.isActive) cont.resume(res)
                }
                cont.invokeOnCancellation {
                    pendingCallbacks.remove(utteranceId)
                    runCatching { engine.stop() }
                }
                val params = Bundle()
                val queueStatus = engine.synthesizeToFile(text, params, outputFile, utteranceId)
                if (queueStatus != TextToSpeech.SUCCESS) {
                    pendingCallbacks.remove(utteranceId)
                    if (cont.isActive) {
                        cont.resume(
                            Result.failure(
                                IllegalStateException(
                                    "تعذر بدء التحويل عبر محرك الجهاز. تأكد من تثبيت حزمة الصوت العربية في إعدادات النظام."
                                )
                            )
                        )
                    }
                }
            }
        } ?: Result.failure(IllegalStateException("انتهت مهلة توليد الصوت عبر محرك الجهاز."))

        return result.mapCatching {
            if (!outputFile.exists() || outputFile.length() <= 44L) {
                throw IllegalStateException(
                    "لم يتم إنشاء ملف صوتي صالح. تأكد من تثبيت حزمة اللغة العربية في إعدادات تحويل النص إلى كلام."
                )
            }
            outputFile
        }
    }

    fun openTtsSettings(context: Context) {
        val intent = Intent("com.android.settings.TTS_SETTINGS").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }

    fun openInstallVoiceData(context: Context) {
        val intent = Intent(TextToSpeech.Engine.ACTION_INSTALL_TTS_DATA).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
            .onFailure { openTtsSettings(context) }
    }

    fun shutdown() {
        pendingCallbacks.clear()
        runCatching { tts?.stop() }
        runCatching { tts?.shutdown() }
        tts = null
    }
}
