package com.nutq.arabictts.data.tts

import android.util.Base64
import com.nutq.arabictts.data.audio.WavUtils
import com.nutq.arabictts.data.model.DialogueTurn
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.util.concurrent.TimeUnit

data class GeneratedAudioPayload(
    val wavBytes: ByteArray,
    val mimeType: String
)

/**
 * Clean REST client for Gemini 3.8 TTS and Gemini Helium using the v1beta Interactions API.
 * Uses kotlinx.serialization so payload building and response parsing are fully JVM-testable.
 */
class GeminiApiClient(
    private val base64Decoder: (String) -> ByteArray = { encoded ->
        Base64.decode(encoded, Base64.DEFAULT)
    }
) {

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(180, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .build()

    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    /**
     * Builds the exact REST JSON body for single-speaker Gemini 3.8 TTS.
     */
    fun buildSingleSpeakerPayload(
        modelId: String,
        text: String,
        voiceId: String,
        styleInstruction: String
    ): String {
        val body = buildJsonObject {
            put("model", modelId)
            put("input", buildJsonArray {
                add(buildJsonObject {
                    put("type", "user_input")
                    put("content", buildJsonArray {
                        add(buildJsonObject {
                            put("type", "text")
                            put("text", text)
                            if (styleInstruction.isNotBlank()) {
                                put("annotations", buildJsonArray {
                                    add(buildJsonObject {
                                        put("type", "speech_metadata")
                                        put("style", styleInstruction)
                                    })
                                })
                            }
                        })
                    })
                })
            })
            put("response_format", buildJsonObject {
                put("type", "audio")
                put("mime_type", "audio/wav")
            })
            put("generation_config", buildJsonObject {
                put("speech_config", buildJsonArray {
                    add(buildJsonObject {
                        put("voice", voiceId)
                    })
                })
            })
        }
        return body.toString()
    }

    /**
     * Builds the exact REST JSON body for multi-speaker Gemini 3.8 TTS dialogue.
     */
    fun buildMultiSpeakerPayload(
        modelId: String,
        speakerOneName: String,
        speakerOneVoiceId: String,
        speakerTwoName: String,
        speakerTwoVoiceId: String,
        turns: List<DialogueTurn>,
        defaultStyleOne: String = "",
        defaultStyleTwo: String = ""
    ): String {
        val s1 = speakerOneName.trim().ifEmpty { "Speaker1" }
        val s2 = speakerTwoName.trim().ifEmpty { "Speaker2" }

        val body = buildJsonObject {
            put("model", modelId)
            put("input", buildJsonArray {
                add(buildJsonObject {
                    put("type", "user_input")
                    put("content", buildJsonArray {
                        turns.filter { it.text.isNotBlank() }.forEach { turn ->
                            val speakerName = if (turn.speakerIndex == 0) s1 else s2
                            val style = turn.styleInstruction.ifBlank {
                                if (turn.speakerIndex == 0) defaultStyleOne else defaultStyleTwo
                            }
                            add(buildJsonObject {
                                put("type", "text")
                                put("text", turn.text.trim())
                                put("annotations", buildJsonArray {
                                    add(buildJsonObject {
                                        put("type", "speech_metadata")
                                        put("speaker", speakerName)
                                        if (style.isNotBlank()) {
                                            put("style", style)
                                        }
                                    })
                                })
                            })
                        }
                    })
                })
            })
            put("response_format", buildJsonObject {
                put("type", "audio")
                put("mime_type", "audio/wav")
            })
            put("generation_config", buildJsonObject {
                put("speech_config", buildJsonObject {
                    put("speakers", buildJsonArray {
                        add(buildJsonObject {
                            put("speaker", s1)
                            put("voice", speakerOneVoiceId)
                        })
                        add(buildJsonObject {
                            put("speaker", s2)
                            put("voice", speakerTwoVoiceId)
                        })
                    })
                })
            })
        }
        return body.toString()
    }

    /**
     * Builds the REST JSON body for automatic Arabic diacritization using Gemini Helium.
     */
    fun buildDiacritizePayload(arabicText: String): String {
        val prompt = buildString {
            appendLine("أضف التشكيل العربي الصحيح والكامل (الفتحة، الضمة، الكسرة، السكون، الشدة، التنوين) للنص التالي بدقة نحوية وصرفية عالية.")
            appendLine("قواعد إلزامية:")
            appendLine("- أعد النص المُشكّل فقط بدون أي شرح أو مقدمات أو علامات اقتباس.")
            appendLine("- حافظ على علامات الترقيم والأسطر والوسوم الإنجليزية مثل <short pause> أو <breath> كما هي دون تعديل.")
            appendLine()
            append(arabicText.trim())
        }
        val body = buildJsonObject {
            put("model", DIACRITIZE_MODEL)
            put("input", prompt)
        }
        return body.toString()
    }

    /**
     * Extracts the last generated audio block from a raw Interactions API JSON response.
     * Unary Gemini 3.8 TTS returns complete WAV bytes (`audio/wav`). If raw `audio/l16`
     * is ever returned, wraps it safely in a 24kHz mono 16-bit WAV container.
     */
    fun parseAudioFromResponse(responseBody: String): Result<GeneratedAudioPayload> = runCatching {
        val root = json.parseToJsonElement(responseBody).jsonObject
        val steps = root["steps"]?.jsonArray
            ?: error("لم يتضمن الرد أي مخرجات صوتية (steps مفقودة).")

        var lastAudioObj: JsonObject? = null
        for (stepElem in steps) {
            val step = stepElem as? JsonObject ?: continue
            if (step["type"]?.jsonPrimitive?.contentOrNull != "model_output") continue
            val contentArray = step["content"] as? JsonArray ?: continue
            for (contentElem in contentArray) {
                val item = contentElem as? JsonObject ?: continue
                if (item["type"]?.jsonPrimitive?.contentOrNull == "audio") {
                    lastAudioObj = item
                }
            }
        }

        val audioItem = lastAudioObj
            ?: error("لم يُعد النموذج أي بيانات صوتية. تأكد من النص المختار والمحاولة مجدداً.")
        val base64Data = audioItem["data"]?.jsonPrimitive?.contentOrNull
            ?.takeIf { it.isNotBlank() }
            ?: error("بيانات الصوت فارغة.")
        val mimeType = audioItem["mime_type"]?.jsonPrimitive?.contentOrNull ?: "audio/wav"

        val rawBytes = base64Decoder(base64Data)
        val finalWavBytes = when {
            mimeType.contains("l16", ignoreCase = true) ||
                mimeType.contains("pcm", ignoreCase = true) -> {
                val rate = extractSampleRate(mimeType) ?: 24000
                WavUtils.wrapPcmInWav(rawBytes, sampleRate = rate, numChannels = 1, bitsPerSample = 16)
            }
            else -> rawBytes
        }
        GeneratedAudioPayload(wavBytes = finalWavBytes, mimeType = mimeType)
    }

    /**
     * Extracts text output from the trailing model_output step of an Interactions API JSON response.
     */
    fun parseTextFromResponse(responseBody: String): Result<String> = runCatching {
        val root = json.parseToJsonElement(responseBody).jsonObject
        val steps = root["steps"]?.jsonArray
            ?: error("رد غير صالح من الخادم.")

        val parts = mutableListOf<String>()
        for (stepElem in steps) {
            val step = stepElem as? JsonObject ?: continue
            if (step["type"]?.jsonPrimitive?.contentOrNull != "model_output") continue
            val contentArray = step["content"] as? JsonArray ?: continue
            for (contentElem in contentArray) {
                val item = contentElem as? JsonObject ?: continue
                if (item["type"]?.jsonPrimitive?.contentOrNull == "text") {
                    val text = item["text"]?.jsonPrimitive?.contentOrNull
                    if (!text.isNullOrEmpty()) parts.add(text)
                }
            }
        }
        val combined = parts.joinToString("").trim()
        if (combined.isEmpty()) error("لم يتم إرجاع نص مُشكّل.")
        combined
    }

    private fun extractSampleRate(mimeType: String): Int? {
        val match = Regex("rate=(\\d+)").find(mimeType)
        return match?.groupValues?.getOrNull(1)?.toIntOrNull()
    }

    suspend fun synthesizeSingleSpeaker(
        apiKey: String,
        modelId: String,
        text: String,
        voiceId: String,
        styleInstruction: String
    ): Result<GeneratedAudioPayload> = withContext(Dispatchers.IO) {
        if (apiKey.isBlank()) {
            return@withContext Result.failure(
                IllegalArgumentException("يرجى إدخال مفتاح Gemini API في الإعدادات أولاً.")
            )
        }
        val payload = buildSingleSpeakerPayload(modelId, text, voiceId, styleInstruction)
        executePost(apiKey, payload).fold(
            onSuccess = { body -> parseAudioFromResponse(body) },
            onFailure = { Result.failure(it) }
        )
    }

    suspend fun synthesizeMultiSpeaker(
        apiKey: String,
        modelId: String,
        speakerOneName: String,
        speakerOneVoiceId: String,
        speakerTwoName: String,
        speakerTwoVoiceId: String,
        turns: List<DialogueTurn>,
        defaultStyleOne: String = "",
        defaultStyleTwo: String = ""
    ): Result<GeneratedAudioPayload> = withContext(Dispatchers.IO) {
        if (apiKey.isBlank()) {
            return@withContext Result.failure(
                IllegalArgumentException("يرجى إدخال مفتاح Gemini API في الإعدادات أولاً.")
            )
        }
        if (turns.none { it.text.isNotBlank() }) {
            return@withContext Result.failure(
                IllegalArgumentException("أضف جملة حوارية واحدة على الأقل.")
            )
        }
        val payload = buildMultiSpeakerPayload(
            modelId = modelId,
            speakerOneName = speakerOneName,
            speakerOneVoiceId = speakerOneVoiceId,
            speakerTwoName = speakerTwoName,
            speakerTwoVoiceId = speakerTwoVoiceId,
            turns = turns,
            defaultStyleOne = defaultStyleOne,
            defaultStyleTwo = defaultStyleTwo
        )
        executePost(apiKey, payload).fold(
            onSuccess = { body -> parseAudioFromResponse(body) },
            onFailure = { Result.failure(it) }
        )
    }

    suspend fun diacritizeArabicText(
        apiKey: String,
        text: String
    ): Result<String> = withContext(Dispatchers.IO) {
        if (apiKey.isBlank()) {
            return@withContext Result.failure(
                IllegalArgumentException("التشكيل التلقائي بالذكاء الاصطناعي يتطلب مفتاح Gemini API في الإعدادات.")
            )
        }
        if (text.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("أدخل نصاً عربياً لتشكيله."))
        }
        val payload = buildDiacritizePayload(text)
        executePost(apiKey, payload).fold(
            onSuccess = { body -> parseTextFromResponse(body) },
            onFailure = { Result.failure(it) }
        )
    }

    /**
     * Tests API key validity via a lightweight text call against Gemini Helium.
     */
    suspend fun testConnection(apiKey: String): Result<String> = withContext(Dispatchers.IO) {
        if (apiKey.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("أدخل مفتاح API أولاً."))
        }
        val body = buildJsonObject {
            put("model", DIACRITIZE_MODEL)
            put("input", "اكتب كلمة واحدة فقط: جاهز")
        }.toString()
        executePost(apiKey, body).fold(
            onSuccess = { Result.success("الاتصال بـ Gemini API ناجح ومفتاحك يعمل بشكل ممتاز!") },
            onFailure = { Result.failure(it) }
        )
    }

    private fun executePost(apiKey: String, jsonBody: String): Result<String> = runCatching {
        val request = Request.Builder()
            .url(INTERACTIONS_ENDPOINT)
            .addHeader("x-goog-api-key", apiKey.trim())
            .addHeader("Content-Type", "application/json")
            .post(jsonBody.toRequestBody(jsonMediaType))
            .build()

        httpClient.newCall(request).execute().use { response ->
            val bodyString = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                val friendlyError = formatHttpError(response.code, bodyString)
                throw IllegalStateException(friendlyError)
            }
            bodyString
        }
    }

    private fun formatHttpError(statusCode: Int, rawBody: String): String {
        val serverMessage = runCatching {
            val obj = json.parseToJsonElement(rawBody).jsonObject
            obj["error"]?.jsonObject?.get("message")?.jsonPrimitive?.contentOrNull
                ?: obj["message"]?.jsonPrimitive?.contentOrNull
        }.getOrNull()

        return when (statusCode) {
            400 -> "طلب غير صالح (400): ${serverMessage ?: "تحقق من النص أو الإعدادات"}"
            401, 403 -> "مفتاح Gemini API غير صالح أو لا يملك الصلاحية ($statusCode)."
            404 -> "النموذج أو المسار غير متاح حالياً (404)."
            429 -> "تم تجاوز حد الطلبات مؤقتاً (429). انتظر قليلاً ثم أعد المحاولة."
            in 500..599 -> "خطأ مؤقت في خوادم Gemini ($statusCode). حاول بعد قليل."
            else -> serverMessage?.let { "خطأ ($statusCode): $it" }
                ?: "فشل الاتصال بالخادم (رمز الحالة: $statusCode)."
        }
    }

    companion object {
        const val INTERACTIONS_ENDPOINT =
            "https://generativelanguage.googleapis.com/v1beta/interactions"
        const val DIACRITIZE_MODEL = "gemini-helium"
    }
}
