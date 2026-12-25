package com.nutq.arabictts

import com.nutq.arabictts.data.audio.WavUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test

class WavUtilsTest {

    @Test
    fun wrapPcmAndParseHeader_roundTripsAccurateDuration() {
        // 1 second of 24kHz mono 16-bit PCM = 48,000 bytes
        val pcm = ByteArray(48_000)
        val wav = WavUtils.wrapPcmInWav(pcm, sampleRate = 24000, numChannels = 1, bitsPerSample = 16)

        val header = WavUtils.parseHeader(wav)
        assertNotNull(header)
        header!!
        assertEquals(24000, header.sampleRate)
        assertEquals(1, header.numChannels)
        assertEquals(16, header.bitsPerSample)
        assertEquals(44, header.dataOffset)
        assertEquals(48_000, header.dataSize)
        assertEquals(1000L, header.durationMs)
    }

    @Test
    fun concatenateWavBytes_joinsSegmentsWithSilenceGap() {
        val seg1 = WavUtils.wrapPcmInWav(ByteArray(24_000), sampleRate = 24000) // 500ms
        val seg2 = WavUtils.wrapPcmInWav(ByteArray(24_000), sampleRate = 24000) // 500ms

        val combined = WavUtils.concatenateWavBytes(listOf(seg1, seg2), gapMs = 250)
        val header = WavUtils.parseHeader(combined)
        assertNotNull(header)
        header!!
        assertEquals(1250L, header.durationMs)
    }
}
