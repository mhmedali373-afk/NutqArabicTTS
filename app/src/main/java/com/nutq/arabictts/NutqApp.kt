package com.nutq.arabictts

import android.app.Application
import com.nutq.arabictts.data.audio.AudioPlayerManager
import com.nutq.arabictts.data.local.HistoryRepository
import com.nutq.arabictts.data.local.SettingsStore
import com.nutq.arabictts.data.tts.AndroidTtsEngine
import com.nutq.arabictts.data.tts.GeminiApiClient

class NutqApp : Application() {

    lateinit var settingsStore: SettingsStore
        private set
    lateinit var historyRepository: HistoryRepository
        private set
    lateinit var androidTtsEngine: AndroidTtsEngine
        private set
    lateinit var geminiApiClient: GeminiApiClient
        private set
    lateinit var audioPlayerManager: AudioPlayerManager
        private set

    override fun onCreate() {
        super.onCreate()
        settingsStore = SettingsStore(this)
        historyRepository = HistoryRepository(this)
        androidTtsEngine = AndroidTtsEngine(this)
        geminiApiClient = GeminiApiClient()
        audioPlayerManager = AudioPlayerManager()
    }

    override fun onTerminate() {
        audioPlayerManager.release()
        androidTtsEngine.shutdown()
        super.onTerminate()
    }
}
