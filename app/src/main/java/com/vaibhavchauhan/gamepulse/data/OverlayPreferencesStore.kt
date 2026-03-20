package com.vaibhavchauhan.gamepulse.data

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.vaibhavchauhan.gamepulse.model.OverlayColorEngine
import com.vaibhavchauhan.gamepulse.model.OverlayDensity
import com.vaibhavchauhan.gamepulse.model.OverlayLayout
import com.vaibhavchauhan.gamepulse.model.OverlayMetric
import com.vaibhavchauhan.gamepulse.ui.main.OverlayProfile
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.overlayPreferencesDataStore by preferencesDataStore(name = "overlay_preferences")

class OverlayPreferencesStore(private val context: Context) {
    val configFlow: Flow<OverlayPersistedConfig> =
        context.overlayPreferencesDataStore.data.map(::toConfig)

    suspend fun saveConfig(config: OverlayPersistedConfig) {
        context.overlayPreferencesDataStore.edit { prefs ->
            prefs[Keys.PROFILE] = config.profile.name
            prefs[Keys.METRICS] = config.metrics.map { it.name }.toSet()
            prefs[Keys.DENSITY] = config.density.name
            prefs[Keys.LAYOUT] = config.layout.name
            prefs[Keys.COLOR_ENGINE] = config.colorEngine.name
            prefs[Keys.OPACITY] = config.opacity
        }
    }

    private fun toConfig(preferences: Preferences): OverlayPersistedConfig {
        val profile = preferences[Keys.PROFILE]
            ?.let { raw -> OverlayProfile.entries.find { it.name == raw } }
            ?: OverlayProfile.COMPETITIVE

        val metrics = preferences[Keys.METRICS]
            ?.mapNotNull { raw -> OverlayMetric.entries.find { it.name == raw } }
            ?.toSet()
            ?.ifEmpty { profile.metrics.ifEmpty { OverlayMetric.defaultSelection } }
            ?: profile.metrics.ifEmpty { OverlayMetric.defaultSelection }

        val density = preferences[Keys.DENSITY]
            ?.let { raw -> OverlayDensity.entries.find { it.name == raw } }
            ?: OverlayDensity.MEDIUM

        val layout = preferences[Keys.LAYOUT]
            ?.let { raw -> OverlayLayout.entries.find { it.name == raw } }
            ?: OverlayLayout.HORIZONTAL

        val colorEngine = preferences[Keys.COLOR_ENGINE]
            ?.let { raw -> OverlayColorEngine.entries.find { it.name == raw } }
            ?: OverlayColorEngine.NEON_GREEN

        val opacity = (preferences[Keys.OPACITY] ?: 0.9f).coerceIn(0.3f, 1f)

        return OverlayPersistedConfig(
            profile = profile,
            metrics = metrics,
            density = density,
            layout = layout,
            colorEngine = colorEngine,
            opacity = opacity
        )
    }

    private object Keys {
        val PROFILE = stringPreferencesKey("selected_profile")
        val METRICS = stringSetPreferencesKey("selected_metrics")
        val DENSITY = stringPreferencesKey("overlay_density")
        val LAYOUT = stringPreferencesKey("overlay_layout")
        val COLOR_ENGINE = stringPreferencesKey("overlay_color_engine")
        val OPACITY = floatPreferencesKey("overlay_opacity")
    }
}

data class OverlayPersistedConfig(
    val profile: OverlayProfile,
    val metrics: Set<OverlayMetric>,
    val density: OverlayDensity,
    val layout: OverlayLayout,
    val colorEngine: OverlayColorEngine,
    val opacity: Float
)
