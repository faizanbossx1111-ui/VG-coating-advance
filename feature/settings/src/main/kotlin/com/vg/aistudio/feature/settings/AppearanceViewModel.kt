package com.vg.aistudio.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.vg.aistudio.core.designsystem.theme.DayNightMode
import com.vg.aistudio.core.designsystem.theme.GlassEngineConfig
import com.vg.aistudio.core.designsystem.theme.GlassIntensity
import com.vg.aistudio.core.designsystem.theme.GlassMode
import com.vg.aistudio.core.designsystem.theme.GlassPreferencesStore
import com.vg.aistudio.core.designsystem.theme.VgThemeId
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class AppearanceViewModel @Inject constructor(
    private val preferencesStore: GlassPreferencesStore
) : ViewModel() {

    val config: StateFlow<GlassEngineConfig> = preferencesStore.configFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = GlassEngineConfig()
    )

    fun setGlassMode(mode: GlassMode) {
        viewModelScope.launch { preferencesStore.setGlassMode(mode) }
    }

    fun setGlassIntensity(intensity: GlassIntensity) {
        viewModelScope.launch { preferencesStore.setGlassIntensity(intensity) }
    }

    fun setDayNightMode(mode: DayNightMode) {
        viewModelScope.launch { preferencesStore.setDayNightMode(mode) }
    }

    fun setTheme(themeId: VgThemeId) {
        viewModelScope.launch { preferencesStore.setTheme(themeId) }
    }

    fun setGlowAndAnimationsEnabled(enabled: Boolean) {
        viewModelScope.launch { preferencesStore.setGlowAndAnimationsEnabled(enabled) }
    }
}
