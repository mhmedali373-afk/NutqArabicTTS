package com.nutq.arabictts.data.audio

import java.io.ByteArrayOutputStream
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder

data class WavHeader(
    val sampleRate: Int,
    val numChannels: Int,
    val bitsPerSample: Int,
    val dataOffset: Int,
    val dataSize: Int
) {
    val byteRate: Int
        get() = sampleRate * numChannels * (bitsPerSample / 8)

    val durationMs: Long
        get() = if (byteRate <= 0) 0L else (dataSize.toLong() * 1000L) / byteRate.toLong()
}

object WavUtils {

    private const val RIFF_HEADER_SIZE = 44

    /**
     * Parses a RIFF/WAVE header by scanning subchunks until `fmt ` and `data` are found.
     * Works safely even when extra metadata chunks (LIST, JUNK, etc.) appear before `data`.
     */
    fun parseHeader(bytes: ByteArray): WavHeader? {
        if (bytes.size < 12) return null
        val riff = String(bytes, 0, 4, Charsets.US_ASCII)
        val wave = String(bytes, 8, 4, Charsets.US_ASCII)
        if (riff != "RIFF" || wave != "WAVE") return null

        val buf = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
        var offset = 12
        var sampleRate = 24000
        var numChannels = 1
        var bitsPerSample = 16
        var fmtFound = false

        while (offset + 8 <= bytes.size) {
            val chunkId = String(bytes, offset, 4, Charsets.US_ASCII)
            val chunkSize = buf.getInt(offset + 4)
            if (chunkSize < 0) return null
            val payloadStart = offset + 8
            when (chunkId) {
                "fmt " -> {
                    if (payloadStart + 16 > bytes.size) return null
                    numChannels = buf.getShort(payloadStart + 2).toInt() and 0xFFFF
                    sampleRate = buf.getInt(payloadStart + 4)
                    bitsPerSample = buf.getShort(payloadStart + 14).toInt() and 0xFFFF
                    fmtFound = true
                }
                "data" -> {
                    if (!fmtFound) return null
                    val actualSize = chunkSize.coerceAtMost(bytes.size - payloadStart).coerceAtLeast(0)
                    return WavHeader(
                        sampleRate = sampleRate,
                        numChannels = numChannels,
                        bitsPerSample = bitsPerSample,
                        dataOffset = payloadStart,
                        dataSize = actualSize
                    )
                }
            }
            // RIFF chunks are padded to even byte boundaries
            val paddedSize = chunkSize + (chunkSize % 2)
            offset = payloadStart + paddedSize
        }
        return null
    }

    fun getDurationMs(file: File): Long {
        if (!file.exists() || file.length() < 44L) return 0L
        return runCatching {
            val bytes = file.readBytes()
            parseHeader(bytes)?.durationMs ?: 0L
        }.getOrDefault(0L)
    }

    /**
     * Wraps headerless 16-bit signed little-endian PCM bytes in a standard RIFF/WAVE container.
     */
    fun wrapPcmInWav(
        pcmData: ByteArray,
        sampleRate: Int = 24000,
        numChannels: Int = 1,
        bitsPerSample: Int = 16
    ): ByteArray {
        val output = ByteArray(RIFF_HEADER_SIZE + pcmData.size)
        val header = buildWavHeader(
            dataSize = pcmData.size,
            sampleRate = sampleRate,
            numChannels = numChannels,
            bitsPerSample = bitsPerSample
        )
        System.arraycopy(header, 0, output, 0, RIFF_HEADER_SIZE)
        System.arraycopy(pcmData, 0, output, RIFF_HEADER_SIZE, pcmData.size)
        return output
    }

    /**
     * Concatenates multiple WAV files (with optional silence gap between segments)
     * into a single valid WAV byte array.
     */
    fun concatenateWavBytes(segments: List<ByteArray>, gapMs: Int = 260): ByteArray {
        val parsed = segments.mapNotNull { seg ->
            parseHeader(seg)?.let { header -> seg to header }
        }
        if (parsed.isEmpty()) return ByteArray(0)
        if (parsed.size == 1) return parsed.first().first

        val base = parsed.first().second
        val bytesPerSampleFrame = base.numChannels * (base.bitsPerSample / 8)
        val gapSamples = ((base.sampleRate.toLong() * gapMs.toLong()) / 1000L).toInt()
        val gapBytes = ByteArray(gapSamples * bytesPerSampleFrame)

        val pcmOut = ByteArrayOutputStream()
        parsed.forEachIndexed { index, (bytes, header) ->
            val end = (header.dataOffset + header.dataSize).coerceAtMost(bytes.size)
            val length = (end - header.dataOffset).coerceAtLeast(0)
            if (length > 0) {
                pcmOut.write(bytes, header.dataOffset, length)
            }
            if (index < parsed.lastIndex && gapBytes.isNotEmpty()) {
                pcmOut.write(gapBytes)
            }
        }
        return wrapPcmInWav(
            pcmData = pcmOut.toByteArray(),
            sampleRate = base.sampleRate,
            numChannels = base.numChannels,
            bitsPerSample = base.bitsPerSample
        )
    }

    fun buildWavHeader(
        dataSize: Int,
        sampleRate: Int,
        numChannels: Int,
        bitsPerSample: Int
    ): ByteArray {
        val byteRate = sampleRate * numChannels * (bitsPerSample / 8)
        val blockAlign = (numChannels * (bitsPerSample / 8)).toShort()
        val buffer = ByteBuffer.allocate(RIFF_HEADER_SIZE).order(ByteOrder.LITTLE_ENDIAN)

        buffer.put("RIFF".toByteArray(Charsets.US_ASCII))
        buffer.putInt(36 + dataSize)
        buffer.put("WAVE".toByteArray(Charsets.US_ASCII))
        buffer.put("fmt ".toByteArray(Charsets.US_ASCII))
        buffer.putInt(16) // PCM subchunk size
        buffer.putShort(1) // PCM audio format
        buffer.putShort(numChannels.toShort())
        buffer.putInt(sampleRate)
        buffer.putInt(byteRate)
        buffer.putShort(blockAlign)
        buffer.putShort(bitsPerSample.toShort())
        buffer.put("data".toByteArray(Charsets.US_ASCII))
        buffer.putInt(dataSize)
        return buffer.array()
    }
}
