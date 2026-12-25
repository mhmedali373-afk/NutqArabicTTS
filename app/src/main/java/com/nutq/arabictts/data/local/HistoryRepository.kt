package com.nutq.arabictts.data.local

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import com.nutq.arabictts.data.audio.WavUtils
import com.nutq.arabictts.data.model.AudioHistoryItem
import com.nutq.arabictts.domain.TextProcessor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

class HistoryRepository(private val context: Context) {

    private val json = Json {
        ignoreUnknownKeys = true
        prettyPrint = false
        encodeDefaults = true
    }

    val audioDir: File = File(context.filesDir, "audio").apply { mkdirs() }
    val cacheAudioDir: File = File(context.cacheDir, "audio_cache").apply { mkdirs() }
    private val indexFile: File = File(context.filesDir, "history_index.json")

    private val _items = MutableStateFlow<List<AudioHistoryItem>>(emptyList())
    val items: StateFlow<List<AudioHistoryItem>> = _items.asStateFlow()

    init {
        _items.value = loadFromDisk()
    }

    private fun loadFromDisk(): List<AudioHistoryItem> {
        if (!indexFile.exists()) return emptyList()
        return runCatching {
            val content = indexFile.readText(Charsets.UTF_8)
            val list = json.decodeFromString(ListSerializer(AudioHistoryItem.serializer()), content)
            list.filter { File(it.filePath).exists() }.sortedByDescending { it.createdAtMillis }
        }.getOrDefault(emptyList())
    }

    private fun persistToDisk(items: List<AudioHistoryItem>) {
        runCatching {
            val encoded = json.encodeToString(ListSerializer(AudioHistoryItem.serializer()), items)
            indexFile.writeText(encoded, Charsets.UTF_8)
        }
    }

    suspend fun saveAudioItem(
        wavBytes: ByteArray,
        fullText: String,
        engineName: String,
        voiceName: String,
        styleLabel: String = "",
        isDialogue: Boolean = false,
        isCloudEngine: Boolean = false,
        saveToHistory: Boolean = true,
        customTitle: String? = null
    ): AudioHistoryItem = withContext(Dispatchers.IO) {
        val id = UUID.randomUUID().toString()
        val targetDir = if (saveToHistory) audioDir else cacheAudioDir
        val outFile = File(targetDir, "nutq_${id.take(8)}_${System.currentTimeMillis()}.wav")
        outFile.writeBytes(wavBytes)

        val durationMs = WavUtils.getDurationMs(outFile)
        val cleanedPreview = TextProcessor.stripVocalTagsForOfflineTts(fullText)
            .replace("\n", " ")
            .trim()
            .let { if (it.length > 140) it.take(140) + "…" else it }

        val item = AudioHistoryItem(
            id = id,
            title = customTitle ?: TextProcessor.buildTitle(fullText, isDialogue),
            textPreview = cleanedPreview,
            fullText = fullText,
            filePath = outFile.absolutePath,
            engineName = engineName,
            voiceName = voiceName,
            styleLabel = styleLabel,
            isDialogue = isDialogue,
            isCloudEngine = isCloudEngine,
            durationMs = durationMs,
            fileSizeBytes = outFile.length(),
            createdAtMillis = System.currentTimeMillis()
        )

        if (saveToHistory) {
            val updated = listOf(item) + _items.value
            _items.value = updated
            persistToDisk(updated)
        }
        item
    }

    suspend fun saveExistingFileAsHistory(
        sourceFile: File,
        fullText: String,
        engineName: String,
        voiceName: String,
        styleLabel: String = "",
        isDialogue: Boolean = false,
        isCloudEngine: Boolean = false,
        saveToHistory: Boolean = true,
        customTitle: String? = null
    ): AudioHistoryItem = withContext(Dispatchers.IO) {
        val bytes = sourceFile.readBytes()
        saveAudioItem(
            wavBytes = bytes,
            fullText = fullText,
            engineName = engineName,
            voiceName = voiceName,
            styleLabel = styleLabel,
            isDialogue = isDialogue,
            isCloudEngine = isCloudEngine,
            saveToHistory = saveToHistory,
            customTitle = customTitle
        )
    }

    suspend fun deleteItem(id: String) = withContext(Dispatchers.IO) {
        val target = _items.value.firstOrNull { it.id == id } ?: return@withContext
        runCatching { File(target.filePath).delete() }
        val updated = _items.value.filterNot { it.id == id }
        _items.value = updated
        persistToDisk(updated)
    }

    suspend fun clearAll() = withContext(Dispatchers.IO) {
        _items.value.forEach { item ->
            runCatching { File(item.filePath).delete() }
        }
        _items.value = emptyList()
        persistToDisk(emptyList())
    }

    /**
     * Exports a generated WAV file into the device Music/NutqArabicTTS directory
     * using MediaStore on Android 10+ (no runtime permissions required).
     */
    suspend fun exportToDeviceMusic(filePath: String, title: String): Result<String> =
        withContext(Dispatchers.IO) {
            runCatching {
                val source = File(filePath)
                if (!source.exists()) {
                    throw IllegalStateException("ملف الصوت غير موجود")
                }
                val safeName = title
                    .replace(Regex("[\\\\/:*?\"<>|]"), "_")
                    .trim()
                    .ifEmpty { "nutq_audio" }
                    .take(40) + "_${System.currentTimeMillis() % 10000}.wav"

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    val values = ContentValues().apply {
                        put(MediaStore.Audio.Media.DISPLAY_NAME, safeName)
                        put(MediaStore.Audio.Media.MIME_TYPE, "audio/wav")
                        put(
                            MediaStore.Audio.Media.RELATIVE_PATH,
                            "${Environment.DIRECTORY_MUSIC}/NutqArabicTTS"
                        )
                        put(MediaStore.Audio.Media.IS_PENDING, 1)
                    }
                    val resolver = context.contentResolver
                    val uri = resolver.insert(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, values)
                        ?: throw IllegalStateException("تعذر إنشاء ملف في مجلد الموسيقى")
                    resolver.openOutputStream(uri)?.use { out ->
                        source.inputStream().use { input -> input.copyTo(out) }
                    } ?: throw IllegalStateException("تعذر الكتابة إلى الملف")
                    values.clear()
                    values.put(MediaStore.Audio.Media.IS_PENDING, 0)
                    resolver.update(uri, values, null, null)
                    "Music/NutqArabicTTS/$safeName"
                } else {
                    @Suppress("DEPRECATION")
                    val dir = File(
                        Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MUSIC),
                        "NutqArabicTTS"
                    ).apply { mkdirs() }
                    val dest = File(dir, safeName)
                    FileOutputStream(dest).use { out ->
                        source.inputStream().use { input -> input.copyTo(out) }
                    }
                    dest.absolutePath
                }
            }
        }

    fun exportToUri(sourceFilePath: String, destinationUri: Uri): Result<Unit> = runCatching {
        val source = File(sourceFilePath)
        if (!source.exists()) error("ملف الصوت غير موجود")
        context.contentResolver.openOutputStream(destinationUri)?.use { out ->
            source.inputStream().use { input -> input.copyTo(out) }
        } ?: error("تعذر فتح الوجهة المحددة للحفظ")
    }

    fun createShareIntent(filePath: String, title: String): Intent? {
        val file = File(filePath)
        if (!file.exists()) return null
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        return Intent(Intent.ACTION_SEND).apply {
            type = "audio/wav"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, title)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }
}
