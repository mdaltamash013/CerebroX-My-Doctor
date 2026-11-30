package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.myDoctorPrefs: DataStore<Preferences> by preferencesDataStore(name = "my_doctor_prefs")

data class UserProfilePrefs(
    val languageCode: String = "en",
    val isDarkMode: Boolean = false,
    val enableGlassBlur: Boolean = true,
    val ttsMuted: Boolean = false,
    val ttsRate: Float = 1.0f,
    val ttsVolume: Float = 1.0f,
    val wakeWordEnabled: Boolean = false,
    val onboardingDone: Boolean = false,
    val displayName: String = "",
    val contactInfo: String = "",
    val authProvider: String = "guest"
)

class MyDoctorPreferencesRepository(private val context: Context) {

    private object Keys {
        val LANG = stringPreferencesKey("locale_code")
        val DARK = booleanPreferencesKey("is_dark_mode")
        val BLUR = booleanPreferencesKey("enable_glass_blur")
        val TTS_MUTED = booleanPreferencesKey("tts_muted")
        val TTS_RATE = floatPreferencesKey("tts_rate")
        val TTS_VOLUME = floatPreferencesKey("tts_volume")
        val WAKE_WORD = booleanPreferencesKey("wake_word_enabled")
        val ONBOARDING_DONE = booleanPreferencesKey("onboarding_done")
        val DISPLAY_NAME = stringPreferencesKey("user_display_name")
        val CONTACT_INFO = stringPreferencesKey("user_contact")
        val AUTH_PROVIDER = stringPreferencesKey("auth_provider")
    }

    val prefsFlow: Flow<UserProfilePrefs> = context.myDoctorPrefs.data.map { p ->
        UserProfilePrefs(
            languageCode = p[Keys.LANG] ?: "en",
            isDarkMode = p[Keys.DARK] ?: false,
            enableGlassBlur = p[Keys.BLUR] ?: true,
            ttsMuted = p[Keys.TTS_MUTED] ?: false,
            ttsRate = p[Keys.TTS_RATE] ?: 1.0f,
            ttsVolume = p[Keys.TTS_VOLUME] ?: 1.0f,
            wakeWordEnabled = p[Keys.WAKE_WORD] ?: false,
            onboardingDone = p[Keys.ONBOARDING_DONE] ?: false,
            displayName = p[Keys.DISPLAY_NAME] ?: "",
            contactInfo = p[Keys.CONTACT_INFO] ?: "",
            authProvider = p[Keys.AUTH_PROVIDER] ?: "guest"
        )
    }

    suspend fun update(transform: (UserProfilePrefs) -> UserProfilePrefs) {
        context.myDoctorPrefs.edit { p ->
            val current = UserProfilePrefs(
                languageCode = p[Keys.LANG] ?: "en",
                isDarkMode = p[Keys.DARK] ?: false,
                enableGlassBlur = p[Keys.BLUR] ?: true,
                ttsMuted = p[Keys.TTS_MUTED] ?: false,
                ttsRate = p[Keys.TTS_RATE] ?: 1.0f,
                ttsVolume = p[Keys.TTS_VOLUME] ?: 1.0f,
                wakeWordEnabled = p[Keys.WAKE_WORD] ?: false,
                onboardingDone = p[Keys.ONBOARDING_DONE] ?: false,
                displayName = p[Keys.DISPLAY_NAME] ?: "",
                contactInfo = p[Keys.CONTACT_INFO] ?: "",
                authProvider = p[Keys.AUTH_PROVIDER] ?: "guest"
            )
            val next = transform(current)
            p[Keys.LANG] = next.languageCode
            p[Keys.DARK] = next.isDarkMode
            p[Keys.BLUR] = next.enableGlassBlur
            p[Keys.TTS_MUTED] = next.ttsMuted
            p[Keys.TTS_RATE] = next.ttsRate
            p[Keys.TTS_VOLUME] = next.ttsVolume
            p[Keys.WAKE_WORD] = next.wakeWordEnabled
            p[Keys.ONBOARDING_DONE] = next.onboardingDone
            p[Keys.DISPLAY_NAME] = next.displayName
            p[Keys.CONTACT_INFO] = next.contactInfo
            p[Keys.AUTH_PROVIDER] = next.authProvider
        }
    }
}
