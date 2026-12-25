package com.nutq.arabictts

import com.nutq.arabictts.domain.TextProcessor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TextProcessorTest {

    @Test
    fun analyze_countsArabicWordsAndDetectsDiacritics() {
        val text = "مَرْحَباً بِكُمْ <short pause> في تطبيق نُطق"
        val stats = TextProcessor.analyze(text)
        assertEquals(5, stats.words)
        assertTrue(stats.hasDiacritics)
        assertTrue(stats.estimatedSeconds >= 1)
    }

    @Test
    fun analyze_plainTextWithoutDiacritics() {
        val stats = TextProcessor.analyze("مرحبا بكم في عالم الصوت العربي")
        assertEquals(6, stats.words)
        assertFalse(stats.hasDiacritics)
    }

    @Test
    fun normalizeForSpeech_stripsTatweelAndExtraWhitespace() {
        val raw = "\uFEFF  مرحــباً\u200B   بكم  \r\n\r\n\r\n  اليوم  "
        val cleaned = TextProcessor.normalizeForSpeech(raw)
        assertEquals("مرحباً بكم\n\nاليوم", cleaned)
    }

    @Test
    fun stripVocalTagsForOfflineTts_replacesPauseWithArabicComma() {
        val raw = "أهلاً بكم <short pause> كيف حالكم <breath> اليوم؟"
        val stripped = TextProcessor.stripVocalTagsForOfflineTts(raw)
        assertFalse(stripped.contains("<short pause>"))
        assertFalse(stripped.contains("<breath>"))
        assertTrue(stripped.contains("،"))
    }

    @Test
    fun stripDiacritics_removesHarakatCleanly() {
        val vocalized = "الْعَرَبِيَّةُ"
        assertEquals("العربية", TextProcessor.stripDiacritics(vocalized))
    }

    @Test
    fun formatDuration_formatsMinutesAndSeconds() {
        assertEquals("00:00", TextProcessor.formatDuration(0L))
        assertEquals("00:09", TextProcessor.formatDuration(9_400L))
        assertEquals("01:05", TextProcessor.formatDuration(65_000L))
    }
}
