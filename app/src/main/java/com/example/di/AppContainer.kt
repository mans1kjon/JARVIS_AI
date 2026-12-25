package com.example.di

import android.content.Context
import com.example.data.ai.GeminiAiRepository
import com.example.data.local.JarvisDatabase
import com.example.data.preferences.SettingsRepository
import com.example.data.repository.JarvisRepository
import com.example.data.speech.VoiceManager

class AppContainer(context: Context) {
    private val appContext = context.applicationContext
    private val database: JarvisDatabase = JarvisDatabase.getInstance(appContext)
    private val aiClient = GeminiAiRepository()

    val settingsRepository: SettingsRepository = SettingsRepository(appContext)
    val jarvisRepository: JarvisRepository = JarvisRepository(
        messageDao = database.messageDao(),
        aiClient = aiClient
    )
    val voiceManager: VoiceManager = VoiceManager(appContext)
}
