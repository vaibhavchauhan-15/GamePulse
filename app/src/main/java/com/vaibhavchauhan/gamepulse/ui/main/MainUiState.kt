package com.vaibhavchauhan.gamepulse.ui.main

import com.vaibhavchauhan.gamepulse.model.OverlayMetric
import com.vaibhavchauhan.gamepulse.model.OverlayDensity
import com.vaibhavchauhan.gamepulse.model.OverlayLayout
import com.vaibhavchauhan.gamepulse.model.OverlayColorEngine
import com.vaibhavchauhan.gamepulse.monitor.PerformanceSnapshot

data class MainUiState(
    val canDrawOverlay: Boolean = false,
    val hasUsageStatsAccess: Boolean = false,
    val hasNotificationPermission: Boolean = true,
    val isOverlayRunning: Boolean = false,
    val selectedProfile: OverlayProfile = OverlayProfile.COMPETITIVE,
    val selectedMetrics: Set<OverlayMetric> = OverlayProfile.COMPETITIVE.metrics,
    val overlayDensity: OverlayDensity = OverlayDensity.MEDIUM,
    val overlayLayout: OverlayLayout = OverlayLayout.HORIZONTAL,
    val overlayColorEngine: OverlayColorEngine = OverlayColorEngine.NEON_GREEN,
    val overlayOpacity: Float = 0.9f,
    val telemetrySnapshot: PerformanceSnapshot? = null,
    val gamingModeEnabled: Boolean = true,
    val autoGamingDetectionEnabled: Boolean = true,
    val autoManagedGamingMode: Boolean = false,
    val detectedGamePackage: String? = null,
    val optimizationActive: Boolean = false,
    val adaptiveModeEnabled: Boolean = true,
    val tournamentModeEnabled: Boolean = false,
    val isScreenInteractive: Boolean = true,
    val telemetryIntervalMs: Long = 1_000L,
    val networkPollingIntervalMs: Long = 2_500L,
    val latestPingMs: Int? = null,
    val latestJitterMs: Int? = null,
    val averagePingMs: Int? = null,
    val networkPingHistory: List<Int> = emptyList()
)

enum class OverlayProfile(
    val title: String,
    val subtitle: String,
    val metrics: Set<OverlayMetric>
) {
    COMPETITIVE(
        title = "Competitive",
        subtitle = "Prioritize frame stability",
        metrics = setOf(OverlayMetric.FPS, OverlayMetric.CPU, OverlayMetric.RAM)
    ),
    DEBUG(
        title = "Debug",
        subtitle = "Show full diagnostics",
        metrics = OverlayMetric.defaultSelection
    ),
    BATTERY_SAVER(
        title = "Saver",
        subtitle = "Battery focused view",
        metrics = setOf(OverlayMetric.BATTERY, OverlayMetric.TEMPERATURE, OverlayMetric.CHARGING)
    ),
    CUSTOM(
        title = "Custom",
        subtitle = "Manual stat selection",
        metrics = emptySet()
    )
}

