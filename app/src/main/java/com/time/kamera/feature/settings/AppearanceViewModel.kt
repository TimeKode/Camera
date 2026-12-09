package com.time.kamera.feature.settings

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.time.kamera.core.design.glass.MornyeGlassLevel
import com.time.kamera.core.design.tokens.MornyeAccent
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class AppearanceViewModel(
    application: Application,
) : AndroidViewModel(application) {
    private val repository = AppearanceRepository(application)

    val settings: StateFlow<AppearanceSettings> =
        repository.settingsFlow.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = AppearanceSettings(),
        )

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { repository.setThemeMode(mode) }
    }

    fun setAccent(accent: MornyeAccent) {
        viewModelScope.launch { repository.setAccent(accent) }
    }

    fun setGlassClarity(clarity: Float) {
        viewModelScope.launch { repository.setGlassClarity(clarity) }
    }

    fun setGlassLevel(level: MornyeGlassLevel) {
        viewModelScope.launch { repository.setGlassLevel(level) }
    }

    fun setGlassOutlines(enabled: Boolean) {
        viewModelScope.launch { repository.setGlassOutlines(enabled) }
    }

    fun setUseSystemFont(enabled: Boolean) {
        viewModelScope.launch { repository.setUseSystemFont(enabled) }
    }
}
