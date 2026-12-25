package com.nutq.arabictts

import com.nutq.arabictts.data.audio.WavUtils
import com.nutq.arabictts.data.model.DialogueTurn
import com.nutq.arabictts.data.tts.GeminiApiClient
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Base64

class GeminiPayloadTest {

    private val client = GeminiApiClient(
        base64Decoder = { encoded -> Base64.getDecoder().decode(encoded) }
    )
    private val json = Json { ignoreUnknownKeys = true }

    @Test
    fun buildSingleSpeakerPayload_matchesGemini38TtsSchema() {
        val payloadStr = client.buildSingleSpeakerPayload(
            modelId = "gemini-3.8-flash-tts",
            text = "مرحباً بكم في نُطق",
            voiceId = "Charon",
            styleInstruction = "warm broadcast anchor"
        )
        val root = json.parseToJsonElement(payloadStr).jsonObject
        assertEquals("gemini-3.8-flash-tts", root["model"]?.jsonPrimitive?.content)
        assertEquals("audio", root["response_format"]?.jsonObject?.get("type")?.jsonPrimitive?.content)
        assertEquals("audio/wav", root["response_format"]?.jsonObject?.get("mime_type")?.jsonPrimitive?.content)

        val speechConfig = root["generation_config"]?.jsonObject?.get("speech_config")?.jsonArray
        assertNotNull(speechConfig)
        assertEquals("Charon", speechConfig!![0].jsonObject["voice"]?.jsonPrimitive?.content)

        val contentItem = root["input"]!!.jsonArray[0].jsonObject["content"]!!.jsonArray[0].jsonObject
        assertEquals("مرحباً بكم في نُطق", contentItem["text"]?.jsonPrimitive?.content)
        val annotation = contentItem["annotations"]!!.jsonArray[0].jsonObject
        assertEquals("speech_metadata", annotation["type"]?.jsonPrimitive?.content)
        assertEquals("warm broadcast anchor", annotation["style"]?.jsonPrimitive?.content)
    }

    @Test
    fun buildMultiSpeakerPayload_usesSpeakersObjectSchema() {
        val turns = listOf(
            DialogueTurn("1", 0, "مرحباً سارة"),
            DialogueTurn("2", 1, "أهلاً أحمد")
        )
        val payloadStr = client.buildMultiSpeakerPayload(
            modelId = "gemini-3.8-flash-tts",
            speakerOneName = "أحمد",
            speakerOneVoiceId = "Puck",
            speakerTwoName = "سارة",
            speakerTwoVoiceId = "Kore",
            turns = turns,
            defaultStyleOne = "friendly",
            defaultStyleTwo = "calm"
        )
        val root = json.parseToJsonElement(payloadStr).jsonObject
        val speakers = root["generation_config"]!!.jsonObject["speech_config"]!!.jsonObject["speakers"]!!.jsonArray
        assertEquals(2, speakers.size)
        assertEquals("أحمد", speakers[0].jsonObject["speaker"]?.jsonPrimitive?.content)
        assertEquals("Puck", speakers[0].jsonObject["voice"]?.jsonPrimitive?.content)
        assertEquals("سارة", speakers[1].jsonObject["speaker"]?.jsonPrimitive?.content)
        assertEquals("Kore", speakers[1].jsonObject["voice"]?.jsonPrimitive?.content)
    }

    @Test
    fun parseAudioFromResponse_extractsWavPayload() {
        val fakeWav = WavUtils.wrapPcmInWav(ByteArray(4800), sampleRate = 24000)
        val encoded = Base64.getEncoder().encodeToString(fakeWav)
        val mockResponse = """
            {
              "steps": [
                {
                  "type": "model_output",
                  "content": [
                    {
                      "type": "audio",
                      "mime_type": "audio/wav",
                      "data": "$encoded"
                    }
                  ]
                }
              ]
            }
        """.trimIndent()

        val result = client.parseAudioFromResponse(mockResponse)
        assertTrue(result.isSuccess)
        val payload = result.getOrThrow()
        assertEquals("audio/wav", payload.mimeType)
        assertEquals(fakeWav.size, payload.wavBytes.size)
        assertNotNull(WavUtils.parseHeader(payload.wavBytes))
    }

    @Test
    fun parseAudioFromResponse_wrapsRawPcmL16InWav() {
        val rawPcm = ByteArray(2400)
        val encoded = Base64.getEncoder().encodeToString(rawPcm)
        val mockResponse = """
            {
              "steps": [
                {
                  "type": "model_output",
                  "content": [
                    {
                      "type": "audio",
                      "mime_type": "audio/l16;rate=24000",
                      "data": "$encoded"
                    }
                  ]
                }
              ]
            }
        """.trimIndent()

        val result = client.parseAudioFromResponse(mockResponse)
        assertTrue(result.isSuccess)
        val header = WavUtils.parseHeader(result.getOrThrow().wavBytes)
        assertNotNull(header)
        assertEquals(24000, header!!.sampleRate)
        assertEquals(2400, header.dataSize)
    }

    @Test
    fun parseTextFromResponse_extractsDiacritizedText() {
        val mockResponse = """
            {
              "steps": [
                {
                  "type": "model_output",
                  "content": [
                    { "type": "text", "text": "مَرْحَباً بِكُمْ" }
                  ]
                }
              ]
            }
        """.trimIndent()
        val result = client.parseTextFromResponse(mockResponse)
        assertTrue(result.isSuccess)
        assertEquals("مَرْحَباً بِكُمْ", result.getOrThrow())
    }
}
