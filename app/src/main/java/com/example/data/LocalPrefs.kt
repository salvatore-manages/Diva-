package com.example.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.bluePrefsDataStore by preferencesDataStore(name = "blue_local_prefs")

data class LocalPrefsState(
    val customWallpaperPath: String = "",
    val customThemeAudioPath: String = "",
    val customThemeAudioName: String = "",
    val wallpaperPreset: String = "blue_grain",
    val sfxMuted: Boolean = false,
    val themeMuted: Boolean = false,
    val themeVolume: Float = 0.55f,
    val cachedAppName: String = "BLUE"
)

class LocalPrefs(private val context: Context) {
    private object Keys {
        val CUSTOM_WALLPAPER_PATH = stringPreferencesKey("custom_wallpaper_path")
        val CUSTOM_THEME_AUDIO_PATH = stringPreferencesKey("custom_theme_audio_path")
        val CUSTOM_THEME_AUDIO_NAME = stringPreferencesKey("custom_theme_audio_name")
        val WALLPAPER_PRESET = stringPreferencesKey("wallpaper_preset")
        val SFX_MUTED = booleanPreferencesKey("sfx_muted")
        val THEME_MUTED = booleanPreferencesKey("theme_muted")
        val THEME_VOLUME = floatPreferencesKey("theme_volume")
        val CACHED_APP_NAME = stringPreferencesKey("cached_app_name")
    }

    val state: Flow<LocalPrefsState> = context.bluePrefsDataStore.data.map { prefs ->
        LocalPrefsState(
            customWallpaperPath = prefs[Keys.CUSTOM_WALLPAPER_PATH].orEmpty(),
            customThemeAudioPath = prefs[Keys.CUSTOM_THEME_AUDIO_PATH].orEmpty(),
            customThemeAudioName = prefs[Keys.CUSTOM_THEME_AUDIO_NAME].orEmpty(),
            wallpaperPreset = prefs[Keys.WALLPAPER_PRESET] ?: "blue_grain",
            sfxMuted = prefs[Keys.SFX_MUTED] ?: false,
            themeMuted = prefs[Keys.THEME_MUTED] ?: false,
            themeVolume = prefs[Keys.THEME_VOLUME] ?: 0.55f,
            cachedAppName = prefs[Keys.CACHED_APP_NAME] ?: "BLUE"
        )
    }

    suspend fun setCustomWallpaper(path: String) {
        context.bluePrefsDataStore.edit {
            it[Keys.CUSTOM_WALLPAPER_PATH] = path
            it[Keys.WALLPAPER_PRESET] = "custom"
        }
    }

    suspend fun setWallpaperPreset(preset: String) {
        context.bluePrefsDataStore.edit { it[Keys.WALLPAPER_PRESET] = preset }
    }

    suspend fun setCustomThemeAudio(path: String, displayName: String) {
        context.bluePrefsDataStore.edit {
            it[Keys.CUSTOM_THEME_AUDIO_PATH] = path
            it[Keys.CUSTOM_THEME_AUDIO_NAME] = displayName
        }
    }

    suspend fun clearCustomThemeAudio() {
        context.bluePrefsDataStore.edit {
            it[Keys.CUSTOM_THEME_AUDIO_PATH] = ""
            it[Keys.CUSTOM_THEME_AUDIO_NAME] = ""
        }
    }

    suspend fun setSfxMuted(muted: Boolean) {
        context.bluePrefsDataStore.edit { it[Keys.SFX_MUTED] = muted }
    }

    suspend fun setThemeMuted(muted: Boolean) {
        context.bluePrefsDataStore.edit { it[Keys.THEME_MUTED] = muted }
    }

    suspend fun setThemeVolume(volume: Float) {
        context.bluePrefsDataStore.edit { it[Keys.THEME_VOLUME] = volume.coerceIn(0f, 1f) }
    }

    suspend fun setCachedAppName(name: String) {
        context.bluePrefsDataStore.edit { it[Keys.CACHED_APP_NAME] = name.ifBlank { "BLUE" } }
    }
}
