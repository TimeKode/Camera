package com.time.kamera.feature.photo

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.photoPrefsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "photo_preferences",
)

data class PhotoPreferences(
    val gridEnabled: Boolean = true,
    val levelEnabled: Boolean = true,
    val mirrorFrontCamera: Boolean = true,
    val shutterSoundEnabled: Boolean = true,
    val ultraHdrEnabled: Boolean = true,
)

class PhotoPreferencesRepository(
    context: Context,
) {
    private val dataStore = context.applicationContext.photoPrefsDataStore

    val preferencesFlow: Flow<PhotoPreferences> =
        dataStore.data.map { prefs ->
            PhotoPreferences(
                gridEnabled = prefs[KEY_GRID] ?: true,
                levelEnabled = prefs[KEY_LEVEL] ?: true,
                mirrorFrontCamera = prefs[KEY_MIRROR_FRONT] ?: true,
                shutterSoundEnabled = prefs[KEY_SHUTTER_SOUND] ?: true,
                ultraHdrEnabled = prefs[KEY_ULTRA_HDR] ?: true,
            )
        }

    suspend fun setGridEnabled(enabled: Boolean) {
        dataStore.edit { it[KEY_GRID] = enabled }
    }

    suspend fun setLevelEnabled(enabled: Boolean) {
        dataStore.edit { it[KEY_LEVEL] = enabled }
    }

    suspend fun setMirrorFrontCamera(enabled: Boolean) {
        dataStore.edit { it[KEY_MIRROR_FRONT] = enabled }
    }

    suspend fun setShutterSoundEnabled(enabled: Boolean) {
        dataStore.edit { it[KEY_SHUTTER_SOUND] = enabled }
    }

    suspend fun setUltraHdrEnabled(enabled: Boolean) {
        dataStore.edit { it[KEY_ULTRA_HDR] = enabled }
    }

    private companion object {
        val KEY_GRID = booleanPreferencesKey("grid_enabled")
        val KEY_LEVEL = booleanPreferencesKey("level_enabled")
        val KEY_MIRROR_FRONT = booleanPreferencesKey("mirror_front_camera")
        val KEY_SHUTTER_SOUND = booleanPreferencesKey("shutter_sound_enabled")
        val KEY_ULTRA_HDR = booleanPreferencesKey("ultra_hdr_enabled")
    }
}
