package com.example.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.domain.model.AppLanguage
import com.example.domain.model.JarvisSettings
import com.example.domain.model.ResponseStyle
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.Locale

private val Context.jarvisDataStore: DataStore<Preferences> by preferencesDataStore(name = "jarvis_settings")

class SettingsRepository(private val context: Context) {

    private object Keys {
        val LANGUAGE = stringPreferencesKey("language_code")
        val AUTO_SPEAK = booleanPreferencesKey("auto_speak")
        val SPEECH_RATE = floatPreferencesKey("speech_rate")
        val SPEECH_PITCH = floatPreferencesKey("speech_pitch")
        val RESPONSE_STYLE = stringPreferencesKey("response_style")
        val HAPTIC_FEEDBACK = booleanPreferencesKey("haptic_feedback")
    }

    private val defaultLanguage: AppLanguage =
        if (Locale.getDefault().language.startsWith("ru", ignoreCase = true)) {
            AppLanguage.RUSSIAN
        } else {
            AppLanguage.ENGLISH
        }

    val settingsFlow: Flow<JarvisSettings> = context.jarvisDataStore.data.map { prefs ->
        JarvisSettings(
            language = prefs[Keys.LANGUAGE]?.let(AppLanguage::fromCode) ?: defaultLanguage,
            autoSpeak = prefs[Keys.AUTO_SPEAK] ?: true,
            speechRate = (prefs[Keys.SPEECH_RATE] ?: 1.0f).coerceIn(0.6f, 1.6f),
            speechPitch = (prefs[Keys.SPEECH_PITCH] ?: 0.92f).coerceIn(0.7f, 1.4f),
            responseStyle = ResponseStyle.fromId(prefs[Keys.RESPONSE_STYLE]),
            hapticFeedback = prefs[Keys.HAPTIC_FEEDBACK] ?: true
        )
    }

    suspend fun setLanguage(language: AppLanguage) {
        context.jarvisDataStore.edit { it[Keys.LANGUAGE] = language.code }
    }

    suspend fun setAutoSpeak(enabled: Boolean) {
        context.jarvisDataStore.edit { it[Keys.AUTO_SPEAK] = enabled }
    }

    suspend fun setSpeechRate(rate: Float) {
        context.jarvisDataStore.edit { it[Keys.SPEECH_RATE] = rate.coerceIn(0.6f, 1.6f) }
    }

    suspend fun setSpeechPitch(pitch: Float) {
        context.jarvisDataStore.edit { it[Keys.SPEECH_PITCH] = pitch.coerceIn(0.7f, 1.4f) }
    }

    suspend fun setResponseStyle(style: ResponseStyle) {
        context.jarvisDataStore.edit { it[Keys.RESPONSE_STYLE] = style.id }
    }

    suspend fun setHapticFeedback(enabled: Boolean) {
        context.jarvisDataStore.edit { it[Keys.HAPTIC_FEEDBACK] = enabled }
    }
}
