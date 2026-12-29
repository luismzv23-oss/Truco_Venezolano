package com.example.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.settingsDataStore by preferencesDataStore(name = "truco_criollo_settings")

data class AppSettings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val defaultTargetScore: Int = 24,
    val defaultPlayerCount: Int = 4,
    val withFlor: Boolean = true,
    val notificationsEnabled: Boolean = true,
    val hapticsEnabled: Boolean = true,
    val soundEnabled: Boolean = true,
    val ambienceEnabled: Boolean = true
)

class SettingsStore(private val context: Context) {
    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val TARGET_SCORE = intPreferencesKey("target_score")
        val PLAYER_COUNT = intPreferencesKey("player_count")
        val WITH_FLOR = booleanPreferencesKey("with_flor")
        val NOTIFICATIONS = booleanPreferencesKey("notifications_enabled")
        val HAPTICS = booleanPreferencesKey("haptics_enabled")
        val SOUND = booleanPreferencesKey("sound_enabled")
        val AMBIENCE = booleanPreferencesKey("ambience_enabled")
    }

    val settingsFlow: Flow<AppSettings> = context.settingsDataStore.data.map { prefs ->
        val rawTheme = prefs[Keys.THEME_MODE] ?: ThemeMode.SYSTEM.name
        val theme = ThemeMode.entries.firstOrNull { it.name == rawTheme } ?: ThemeMode.SYSTEM
        AppSettings(
            themeMode = theme,
            defaultTargetScore = if (prefs[Keys.TARGET_SCORE] == 12) 12 else 24,
            defaultPlayerCount = if (prefs[Keys.PLAYER_COUNT] == 2) 2 else 4,
            withFlor = prefs[Keys.WITH_FLOR] ?: true,
            notificationsEnabled = prefs[Keys.NOTIFICATIONS] ?: true,
            hapticsEnabled = prefs[Keys.HAPTICS] ?: true,
            soundEnabled = prefs[Keys.SOUND] ?: true,
            ambienceEnabled = prefs[Keys.AMBIENCE] ?: true
        )
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.settingsDataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setDefaultTargetScore(target: Int) {
        context.settingsDataStore.edit { it[Keys.TARGET_SCORE] = if (target == 12) 12 else 24 }
    }

    suspend fun setDefaultPlayerCount(count: Int) {
        context.settingsDataStore.edit { it[Keys.PLAYER_COUNT] = if (count == 2) 2 else 4 }
    }

    suspend fun setWithFlor(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.WITH_FLOR] = enabled }
    }

    suspend fun setNotificationsEnabled(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.NOTIFICATIONS] = enabled }
    }

    suspend fun setHapticsEnabled(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.HAPTICS] = enabled }
    }

    suspend fun setSoundEnabled(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.SOUND] = enabled }
    }

    suspend fun setAmbienceEnabled(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.AMBIENCE] = enabled }
    }
}
