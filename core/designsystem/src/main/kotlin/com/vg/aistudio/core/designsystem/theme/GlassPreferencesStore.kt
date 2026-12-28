package com.vg.aistudio.core.designsystem.theme

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.vgGlassDataStore: DataStore<Preferences> by preferencesDataStore(name = "vg_glass_engine_prefs")

/**
 * Persists Dual Liquid Glass Engine settings, selected theme, Morning/Night/Auto mode,
 * and battery-saving glow/animation toggle in DataStore Preferences.
 */
@Singleton
class GlassPreferencesStore @Inject constructor(
    @ApplicationContext private val context: Context
) {
    val configFlow: Flow<GlassEngineConfig> = context.vgGlassDataStore.data.map { prefs ->
        GlassEngineConfig(
            mode = prefs[KEY_MODE]?.let { name -> GlassMode.entries.firstOrNull { it.name == name } }
                ?: GlassMode.LIQUID_GLASS,
            intensity = prefs[KEY_INTENSITY]?.let { name -> GlassIntensity.entries.firstOrNull { it.name == name } }
                ?: GlassIntensity.MEDIUM,
            dayNightMode = prefs[KEY_DAY_NIGHT]?.let { name -> DayNightMode.entries.firstOrNull { it.name == name } }
                ?: DayNightMode.NIGHT,
            themeId = prefs[KEY_THEME_ID]?.let { name -> VgThemeId.entries.firstOrNull { it.name == name } }
                ?: VgThemeId.CYBER_PINK,
            glowAndAnimationsEnabled = prefs[KEY_GLOW_ANIMATIONS] ?: true
        )
    }

    suspend fun setGlassMode(mode: GlassMode) {
        context.vgGlassDataStore.edit { it[KEY_MODE] = mode.name }
    }

    suspend fun setGlassIntensity(intensity: GlassIntensity) {
        context.vgGlassDataStore.edit { it[KEY_INTENSITY] = intensity.name }
    }

    suspend fun setDayNightMode(mode: DayNightMode) {
        context.vgGlassDataStore.edit { it[KEY_DAY_NIGHT] = mode.name }
    }

    suspend fun setTheme(themeId: VgThemeId) {
        context.vgGlassDataStore.edit { it[KEY_THEME_ID] = themeId.name }
    }

    suspend fun setGlowAndAnimationsEnabled(enabled: Boolean) {
        context.vgGlassDataStore.edit { it[KEY_GLOW_ANIMATIONS] = enabled }
    }

    companion object {
        private val KEY_MODE = stringPreferencesKey("glass_mode")
        private val KEY_INTENSITY = stringPreferencesKey("glass_intensity")
        private val KEY_DAY_NIGHT = stringPreferencesKey("day_night_mode")
        private val KEY_THEME_ID = stringPreferencesKey("theme_id")
        private val KEY_GLOW_ANIMATIONS = booleanPreferencesKey("glow_animations_enabled")
    }
}
