package com.vaibhavchauhan.gamepulse

import android.Manifest
import android.content.Intent
import android.content.SharedPreferences
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.compose.runtime.collectAsState
import androidx.core.content.ContextCompat
import com.vaibhavchauhan.gamepulse.model.OverlayColorEngine
import com.vaibhavchauhan.gamepulse.model.OverlayDensity
import com.vaibhavchauhan.gamepulse.model.OverlayLayout
import com.vaibhavchauhan.gamepulse.model.OverlayMetric
import com.vaibhavchauhan.gamepulse.service.OverlayForegroundService
import com.vaibhavchauhan.gamepulse.ui.main.MainScreen
import com.vaibhavchauhan.gamepulse.ui.main.MainViewModel
import com.vaibhavchauhan.gamepulse.ui.theme.GamePulseTheme

class MainActivity : ComponentActivity() {
    private val viewModel: MainViewModel by viewModels()
    private lateinit var onboardingPreferences: SharedPreferences

    private var initialPermissionFlowCompleted: Boolean = false
    private var promptedOverlayInInitialFlow: Boolean = false
    private var promptedUsageInInitialFlow: Boolean = false
    private var promptedNotificationsInInitialFlow: Boolean = false

    private val requestNotificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) {
        viewModel.refreshPermissionState()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        onboardingPreferences = getSharedPreferences(PREFS_NAME, MODE_PRIVATE)
        initialPermissionFlowCompleted = onboardingPreferences.getBoolean(KEY_INITIAL_PERMISSION_FLOW_COMPLETED, false)

        setContent {
            val uiState by viewModel.uiState.collectAsState()

            GamePulseTheme {
                MainScreen(
                    state = uiState,
                    onGrantOverlayPermissionClick = ::openOverlayPermissionSettings,
                    onGrantUsageAccessClick = ::openUsageAccessSettings,
                    onRequestNotificationPermissionClick = ::requestNotificationPermission,
                    onStartOverlayClick = {
                        startOverlayOrRequestMissingPermissions(
                            selectedMetrics = uiState.selectedMetrics,
                            density = uiState.overlayDensity,
                            layout = uiState.overlayLayout,
                            colorEngine = uiState.overlayColorEngine,
                            opacity = uiState.overlayOpacity,
                            lowOverheadMode = uiState.gamingModeEnabled,
                            pollingIntervalMs = uiState.telemetryIntervalMs,
                            tournamentModeEnabled = uiState.tournamentModeEnabled,
                            forceRetry = true
                        )
                    },
                    onStopOverlayClick = ::stopOverlay,
                    onGamingModeChange = { enabled ->
                        viewModel.setGamingModeEnabled(enabled)
                        pushOverlayConfigIfRunning()
                    },
                    onAutoGamingDetectionChange = { enabled ->
                        viewModel.setAutoGamingDetectionEnabled(enabled)
                    },
                    onAdaptiveModeChange = { enabled ->
                        viewModel.setAdaptiveModeEnabled(enabled)
                        pushOverlayConfigIfRunning()
                    },
                    onTournamentModeChange = { enabled ->
                        viewModel.setTournamentModeEnabled(enabled)
                        pushOverlayConfigIfRunning()
                    },
                    onProfileSelected = { profile ->
                        viewModel.setProfile(profile)
                        pushOverlayConfigIfRunning()
                    },
                    onMetricSelectionChange = { metric, enabled ->
                        viewModel.setMetricEnabled(metric, enabled)
                        pushOverlayConfigIfRunning()
                    },
                    onOverlayDensityChange = { density ->
                        viewModel.setOverlayDensity(density)
                        pushOverlayConfigIfRunning()
                    },
                    onOverlayLayoutChange = { layout ->
                        viewModel.setOverlayLayout(layout)
                        pushOverlayConfigIfRunning()
                    },
                    onOverlayColorEngineChange = { colorEngine ->
                        viewModel.setOverlayColorEngine(colorEngine)
                        pushOverlayConfigIfRunning()
                    },
                    onOverlayOpacityChange = { opacity ->
                        viewModel.setOverlayOpacity(opacity)
                        pushOverlayConfigIfRunning()
                    },
                    onTelemetryIntervalChange = { intervalMs ->
                        viewModel.setTelemetryIntervalMs(intervalMs)
                        pushOverlayConfigIfRunning()
                    }
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.refreshPermissionState()

        if (!initialPermissionFlowCompleted) {
            val launched = requestNextMissingPermission(forceRetry = false)
            if (!launched) {
                completeInitialPermissionFlow()
            }
        }
    }

    private fun requestNotificationPermission() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
            return
        }
        if (!initialPermissionFlowCompleted) {
            promptedNotificationsInInitialFlow = true
        }
        requestNotificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
    }

    private fun openOverlayPermissionSettings() {
        if (!initialPermissionFlowCompleted) {
            promptedOverlayInInitialFlow = true
        }
        val intent = Intent(
            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
            Uri.parse("package:$packageName")
        )
        startActivity(intent)
    }

    private fun openUsageAccessSettings() {
        if (!initialPermissionFlowCompleted) {
            promptedUsageInInitialFlow = true
        }
        startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS))
    }

    private fun startOverlayOrRequestMissingPermissions(
        selectedMetrics: Set<OverlayMetric>,
        density: OverlayDensity,
        layout: OverlayLayout,
        colorEngine: OverlayColorEngine,
        opacity: Float,
        lowOverheadMode: Boolean,
        pollingIntervalMs: Long,
        tournamentModeEnabled: Boolean,
        forceRetry: Boolean
    ) {
        viewModel.refreshPermissionState()
        val launched = requestNextMissingPermission(forceRetry)
        if (launched) {
            return
        }

        startOverlay(
            selectedMetrics = selectedMetrics,
            density = density,
            layout = layout,
            colorEngine = colorEngine,
            opacity = opacity,
            lowOverheadMode = lowOverheadMode,
            pollingIntervalMs = pollingIntervalMs,
            tournamentModeEnabled = tournamentModeEnabled
        )
    }

    private fun requestNextMissingPermission(forceRetry: Boolean): Boolean {
        val state = viewModel.uiState.value

        if (!state.canDrawOverlay && (forceRetry || !promptedOverlayInInitialFlow)) {
            openOverlayPermissionSettings()
            return true
        }

        if (!state.hasUsageStatsAccess && (forceRetry || !promptedUsageInInitialFlow)) {
            openUsageAccessSettings()
            return true
        }

        if (!state.hasNotificationPermission && (forceRetry || !promptedNotificationsInInitialFlow)) {
            requestNotificationPermission()
            return true
        }

        return false
    }

    private fun completeInitialPermissionFlow() {
        initialPermissionFlowCompleted = true
        onboardingPreferences
            .edit()
            .putBoolean(KEY_INITIAL_PERMISSION_FLOW_COMPLETED, true)
            .apply()
    }

    private fun startOverlay(
        selectedMetrics: Set<OverlayMetric>,
        density: OverlayDensity,
        layout: OverlayLayout,
        colorEngine: OverlayColorEngine,
        opacity: Float,
        lowOverheadMode: Boolean,
        pollingIntervalMs: Long,
        tournamentModeEnabled: Boolean
    ) {
        val intent = OverlayForegroundService.createStartIntent(
            context = this,
            selectedMetrics = selectedMetrics,
            density = density,
            layout = layout,
            colorEngine = colorEngine,
            opacity = opacity,
            lowOverheadMode = lowOverheadMode,
            pollingIntervalMs = pollingIntervalMs,
            tournamentModeEnabled = tournamentModeEnabled
        )
        ContextCompat.startForegroundService(this, intent)
        viewModel.refreshPermissionState()
    }

    private fun pushOverlayConfigIfRunning() {
        val state = viewModel.uiState.value
        if (!state.isOverlayRunning) {
            return
        }

        startService(
            OverlayForegroundService.createUpdateConfigIntent(
                context = this,
                selectedMetrics = state.selectedMetrics,
                density = state.overlayDensity,
                layout = state.overlayLayout,
                colorEngine = state.overlayColorEngine,
                opacity = state.overlayOpacity,
                lowOverheadMode = state.gamingModeEnabled,
                pollingIntervalMs = state.telemetryIntervalMs,
                tournamentModeEnabled = state.tournamentModeEnabled
            )
        )
    }

    private fun stopOverlay() {
        startService(OverlayForegroundService.createStopIntent(this))
        viewModel.refreshPermissionState()
    }

    companion object {
        private const val PREFS_NAME = "gamepulse_onboarding_prefs"
        private const val KEY_INITIAL_PERMISSION_FLOW_COMPLETED = "initial_permission_flow_completed"
    }
}