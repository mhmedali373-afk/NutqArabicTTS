package com.nutq.arabictts.domain

import com.nutq.arabictts.data.model.TextStats
import kotlin.math.ceil

object TextProcessor {

    private val DIACRITICS_REGEX = Regex("[\\u064B-\\u065F\\u0670]")
    private val TATWEEL_REGEX = Regex("\\u0640+")
    private val MULTI_SPACE_REGEX = Regex("[ \\t]+")
    private val MULTI_NEWLINE_REGEX = Regex("\\n{3,}")
    private val VOCAL_TAG_REGEX = Regex("<[a-zA-Z0-9_ ]+>")

    fun analyze(text: String): TextStats {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) {
            return TextStats(
                characters = 0,
                words = 0,
                lines = 0,
                estimatedSeconds = 0,
                hasDiacritics = false
            )
        }
        val textWithoutTags = VOCAL_TAG_REGEX.replace(trimmed, " ")
        val words = textWithoutTags
            .split(Regex("\\s+"))
            .count { it.isNotBlank() }
        val lines = trimmed.lines().count { it.isNotBlank() }.coerceAtLeast(1)
        // Average expressive Arabic narration speed ~130 words per minute (~2.17 words/sec)
        val estimatedSeconds = if (words == 0) 0 else ceil(words / 2.17).toInt().coerceAtLeast(1)
        return TextStats(
            characters = trimmed.length,
            words = words,
            lines = lines,
            estimatedSeconds = estimatedSeconds,
            hasDiacritics = DIACRITICS_REGEX.containsMatchIn(trimmed)
        )
    }

    /**
     * Cleans imported or pasted Arabic text by stripping tatweel/kashida,
     * zero-width characters, and normalizing excessive whitespace.
     */
    fun normalizeForSpeech(text: String): String {
        return text
            .replace("\u200B", "")
            .replace("\u200C", "")
            .replace("\u200D", "")
            .replace("\uFEFF", "")
            .replace(TATWEEL_REGEX, "")
            .replace("\r\n", "\n")
            .replace("\r", "\n")
            .replace(MULTI_SPACE_REGEX, " ")
            .replace(MULTI_NEWLINE_REGEX, "\n\n")
            .lines()
            .joinToString("\n") { it.trim() }
            .trim()
    }

    /**
     * Strips Gemini-specific inline vocal tags (<short pause>, <breath>, etc.)
     * before sending text to Android's on-device TextToSpeech engine.
     */
    fun stripVocalTagsForOfflineTts(text: String): String {
        return text
            .replace(Regex("<short pause>", RegexOption.IGNORE_CASE), "، ")
            .replace(VOCAL_TAG_REGEX, " ")
            .replace(MULTI_SPACE_REGEX, " ")
            .trim()
    }

    /**
     * Removes Arabic diacritics (tashkeel) cleanly when requested by the user.
     */
    fun stripDiacritics(text: String): String = DIACRITICS_REGEX.replace(text, "")

    /**
     * Appends or inserts a vocal tag cleanly with surrounding spaces.
     */
    fun insertTagAtEnd(currentText: String, tag: String): String {
        val base = currentText.trimEnd()
        return if (base.isEmpty()) "$tag " else "$base $tag "
    }

    fun buildTitle(text: String, isDialogue: Boolean = false): String {
        val cleaned = stripVocalTagsForOfflineTts(text)
            .replace("\n", " ")
            .trim()
        if (cleaned.isEmpty()) {
            return if (isDialogue) "حوار صوتي" else "تسجيل صوتي"
        }
        val words = cleaned.split(Regex("\\s+")).take(5).joinToString(" ")
        val maxLen = 42
        val truncated = if (words.length > maxLen) words.take(maxLen).trimEnd() + "…" else words
        return if (isDialogue) "حوار: $truncated" else truncated
    }

    fun formatDuration(durationMs: Long): String {
        val totalSeconds = (durationMs / 1000L).coerceAtLeast(0L)
        val minutes = totalSeconds / 60L
        val seconds = totalSeconds % 60L
        return "%02d:%02d".format(minutes, seconds)
    }

    fun formatFileSize(bytes: Long): String {
        return when {
            bytes < 1024L -> "$bytes B"
            bytes < 1024L * 1024L -> "%.1f KB".format(bytes / 1024.0)
            else -> "%.2f MB".format(bytes / (1024.0 * 1024.0))
        }
    }
}
