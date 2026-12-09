package com.time.kamera.feature.settings

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.time.kamera.core.design.glass.MornyeGlassConfig
import com.time.kamera.core.design.glass.MornyeGlassLevel
import com.time.kamera.core.design.tokens.MornyeAccent
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.appearanceDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "appearance_settings",
)

class AppearanceRepository(
    context: Context,
) {
    private val dataStore = context.applicationContext.appearanceDataStore

    val settingsFlow: Flow<AppearanceSettings> =
        dataStore.data.map { prefs ->
            AppearanceSettings(
                themeMode = prefs[KEY_THEME_MODE].toEnumOrDefault(ThemeMode.SYSTEM),
                accent = prefs[KEY_ACCENT].toEnumOrDefault(MornyeAccent.BLUE),
                glassClarity = (prefs[KEY_GLASS_CLARITY] ?: MornyeGlassConfig.DEFAULT_CLARITY).coerceIn(0f, 1f),
                glassLevel = prefs[KEY_GLASS_LEVEL].toEnumOrDefault(MornyeGlassLevel.LIQUID),
                glassOutlines = prefs[KEY_GLASS_OUTLINES] ?: true,
                useSystemFont = prefs[KEY_USE_SYSTEM_FONT] ?: false,
            )
        }

    suspend fun setThemeMode(mode: ThemeMode) {
        dataStore.edit { it[KEY_THEME_MODE] = mode.name }
    }

    suspend fun setAccent(accent: MornyeAccent) {
        dataStore.edit { it[KEY_ACCENT] = accent.name }
    }

    suspend fun setGlassClarity(clarity: Float) {
        dataStore.edit { it[KEY_GLASS_CLARITY] = clarity.coerceIn(0f, 1f) }
    }

    suspend fun setGlassLevel(level: MornyeGlassLevel) {
        dataStore.edit { it[KEY_GLASS_LEVEL] = level.name }
    }

    suspend fun setGlassOutlines(enabled: Boolean) {
        dataStore.edit { it[KEY_GLASS_OUTLINES] = enabled }
    }

    suspend fun setUseSystemFont(enabled: Boolean) {
        dataStore.edit { it[KEY_USE_SYSTEM_FONT] = enabled }
    }

    private inline fun <reified T : Enum<T>> String?.toEnumOrDefault(defaultValue: T): T =
        this?.let { name -> runCatching { enumValueOf<T>(name) }.getOrNull() } ?: defaultValue

    private companion object {
        val KEY_THEME_MODE = stringPreferencesKey("theme_mode")
        val KEY_ACCENT = stringPreferencesKey("accent")
        val KEY_GLASS_CLARITY = floatPreferencesKey("glass_clarity")
        val KEY_GLASS_LEVEL = stringPreferencesKey("glass_level")
        val KEY_GLASS_OUTLINES = booleanPreferencesKey("glass_outlines")
        val KEY_USE_SYSTEM_FONT = booleanPreferencesKey("use_system_font")
    }
}
