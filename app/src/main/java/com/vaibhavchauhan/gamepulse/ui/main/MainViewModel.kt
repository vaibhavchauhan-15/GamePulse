package com.vaibhavchauhan.gamepulse.ui.main

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.vaibhavchauhan.gamepulse.data.OverlayPersistedConfig
import com.vaibhavchauhan.gamepulse.data.OverlayPreferencesStore
import com.vaibhavchauhan.gamepulse.data.PerformanceRepository
import com.vaibhavchauhan.gamepulse.model.OverlayColorEngine
import com.vaibhavchauhan.gamepulse.model.OverlayDensity
import com.vaibhavchauhan.gamepulse.model.OverlayLayout
import com.vaibhavchauhan.gamepulse.model.OverlayMetric
import com.vaibhavchauhan.gamepulse.monitor.GameDetectionMonitor
import com.vaibhavchauhan.gamepulse.monitor.NetworkMonitor
import com.vaibhavchauhan.gamepulse.monitor.ScreenStateMonitor
import com.vaibhavchauhan.gamepulse.service.OverlayForegroundService
import com.vaibhavchauhan.gamepulse.util.GamingModeOptimizer
import com.vaibhavchauhan.gamepulse.util.PermissionUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val preferencesStore = OverlayPreferencesStore(application)
    private val performanceRepository = PerformanceRepository.getInstance(application)
    private val networkMonitor = NetworkMonitor(application)
    private val screenStateMonitor = ScreenStateMonitor(application)
    private val gameDetectionMonitor = GameDetectionMonitor(application)
    private val gamingModeOptimizer = GamingModeOptimizer(application)

    private val _uiState = MutableStateFlow(MainUiState())
    val uiState: StateFlow<MainUiState> = _uiState.asStateFlow()

    private var profileBeforeGamingMode: OverlayProfile = OverlayProfile.COMPETITIVE
    private var metricsBeforeGamingMode: Set<OverlayMetric> = OverlayProfile.COMPETITIVE.metrics
    private var densityBeforeGamingMode: OverlayDensity = OverlayDensity.MEDIUM
    private var profileBeforeTournamentMode: OverlayProfile = OverlayProfile.COMPETITIVE
    private var metricsBeforeTournamentMode: Set<OverlayMetric> = OverlayProfile.COMPETITIVE.metrics
    private var telemetryIntervalBeforeTournamentMode: Long = 1_000L
    private var adaptiveModeBeforeTournamentMode: Boolean = true

    init {
        observePersistedOverlayConfig()
        observeScreenState()
        observeAutoGameDetection()
        observePerformanceTelemetry()
        observeNetworkTelemetry()
        performanceRepository.start()
    }

    fun refreshPermissionState() {
        val context = getApplication<Application>()
        _uiState.update {
            it.copy(
                canDrawOverlay = PermissionUtils.canDrawOverlays(context),
                hasUsageStatsAccess = PermissionUtils.hasUsageStatsAccess(context),
                hasNotificationPermission = PermissionUtils.hasNotificationPermission(context),
                isOverlayRunning = OverlayForegroundService.isRunning
            )
        }
    }

    fun setProfile(profile: OverlayProfile) {
        if (profile == OverlayProfile.CUSTOM) {
            return
        }
        _uiState.update {
            it.copy(
                selectedProfile = profile,
                selectedMetrics = profile.metrics
            )
        }
        persistOverlayConfig()
    }

    fun setMetricEnabled(metric: OverlayMetric, enabled: Boolean) {
        _uiState.update { state ->
            val updatedSelection = state.selectedMetrics.toMutableSet().apply {
                if (enabled) {
                    add(metric)
                } else if (size > 1) {
                    remove(metric)
                }
            }.toSet()

            state.copy(
                selectedProfile = OverlayProfile.CUSTOM,
                selectedMetrics = updatedSelection
            )
        }
        persistOverlayConfig()
    }

    fun setOverlayDensity(density: OverlayDensity) {
        _uiState.update { it.copy(overlayDensity = density) }
        persistOverlayConfig()
    }

    fun setOverlayLayout(layout: OverlayLayout) {
        _uiState.update { it.copy(overlayLayout = layout) }
        persistOverlayConfig()
    }

    fun setOverlayColorEngine(colorEngine: OverlayColorEngine) {
        _uiState.update { it.copy(overlayColorEngine = colorEngine) }
        persistOverlayConfig()
    }

    fun setOverlayOpacity(opacity: Float) {
        _uiState.update { it.copy(overlayOpacity = opacity.coerceIn(0.3f, 1f)) }
        persistOverlayConfig()
    }

    fun setGamingModeEnabled(enabled: Boolean) {
        applyGamingOptimization(enabled)
        _uiState.update { state ->
            if (enabled) {
                profileBeforeGamingMode = state.selectedProfile
                metricsBeforeGamingMode = state.selectedMetrics
                densityBeforeGamingMode = state.overlayDensity
            }

            val profile = if (enabled) OverlayProfile.COMPETITIVE else profileBeforeGamingMode
            val metrics = if (enabled) OverlayProfile.COMPETITIVE.metrics else metricsBeforeGamingMode
            val density = if (enabled) OverlayDensity.MEDIUM else densityBeforeGamingMode

            applyAdaptivePolicy(state.copy(
                gamingModeEnabled = enabled,
                selectedProfile = profile,
                selectedMetrics = metrics,
                overlayDensity = density,
                optimizationActive = enabled,
                autoManagedGamingMode = false
            ))
        }
        persistOverlayConfig()
    }

    fun setAutoGamingDetectionEnabled(enabled: Boolean) {
        _uiState.update { state ->
            state.copy(autoGamingDetectionEnabled = enabled)
        }
    }

    fun setAdaptiveModeEnabled(enabled: Boolean) {
        _uiState.update { state ->
            applyAdaptivePolicy(
                state.copy(adaptiveModeEnabled = enabled)
            )
        }
    }

    fun setTournamentModeEnabled(enabled: Boolean) {
        _uiState.update { state ->
            if (enabled == state.tournamentModeEnabled) {
                return@update state
            }

            if (enabled) {
                profileBeforeTournamentMode = state.selectedProfile
                metricsBeforeTournamentMode = state.selectedMetrics
                telemetryIntervalBeforeTournamentMode = state.telemetryIntervalMs
                adaptiveModeBeforeTournamentMode = state.adaptiveModeEnabled

                return@update applyAdaptivePolicy(
                    state.copy(
                        tournamentModeEnabled = true,
                        selectedProfile = OverlayProfile.CUSTOM,
                        selectedMetrics = setOf(OverlayMetric.FPS),
                        telemetryIntervalMs = TOURNAMENT_TELEMETRY_INTERVAL_MS,
                        adaptiveModeEnabled = false
                    )
                )
            }

            applyAdaptivePolicy(
                state.copy(
                    tournamentModeEnabled = false,
                    selectedProfile = profileBeforeTournamentMode,
                    selectedMetrics = metricsBeforeTournamentMode,
                    telemetryIntervalMs = telemetryIntervalBeforeTournamentMode,
                    adaptiveModeEnabled = adaptiveModeBeforeTournamentMode
                )
            )
        }
        persistOverlayConfig()
    }

    fun setTelemetryIntervalMs(intervalMs: Long) {
        _uiState.update { state ->
            applyAdaptivePolicy(
                state.copy(
                    telemetryIntervalMs = intervalMs.coerceIn(MIN_TELEMETRY_INTERVAL_MS, MAX_TELEMETRY_INTERVAL_MS)
                )
            )
        }
    }

    private fun observePersistedOverlayConfig() {
        viewModelScope.launch {
            preferencesStore.configFlow.collectLatest { config ->
                _uiState.update {
                    applyAdaptivePolicy(it.copy(
                        selectedProfile = config.profile,
                        selectedMetrics = if (it.tournamentModeEnabled) it.selectedMetrics else config.metrics,
                        overlayDensity = config.density,
                        overlayLayout = config.layout,
                        overlayColorEngine = config.colorEngine,
                        overlayOpacity = config.opacity
                    ))
                }
            }
        }
    }

    private fun observeScreenState() {
        viewModelScope.launch {
            screenStateMonitor.screenInteractiveFlow().collectLatest { isInteractive ->
                _uiState.update { state ->
                    applyAdaptivePolicy(
                        state.copy(isScreenInteractive = isInteractive)
                    )
                }
            }
        }
    }

    private fun observeAutoGameDetection() {
        viewModelScope.launch(Dispatchers.IO) {
            while (currentCoroutineContext().isActive) {
                val state = _uiState.value
                if (!state.autoGamingDetectionEnabled || !state.hasUsageStatsAccess) {
                    delay(AUTO_DETECTION_INTERVAL_MS)
                    continue
                }

                val gamePackage = gameDetectionMonitor.detectActiveGamePackage()
                val gameDetected = gamePackage != null

                if (gameDetected && !state.gamingModeEnabled) {
                    applyGamingOptimization(true)
                    _uiState.update { current ->
                        profileBeforeGamingMode = current.selectedProfile
                        metricsBeforeGamingMode = current.selectedMetrics
                        densityBeforeGamingMode = current.overlayDensity

                        applyAdaptivePolicy(
                            current.copy(
                                gamingModeEnabled = true,
                                autoManagedGamingMode = true,
                                optimizationActive = true,
                                detectedGamePackage = gamePackage,
                                selectedProfile = OverlayProfile.COMPETITIVE,
                                selectedMetrics = OverlayProfile.COMPETITIVE.metrics,
                                overlayDensity = OverlayDensity.MEDIUM
                            )
                        )
                    }
                    persistOverlayConfig()
                } else if (!gameDetected && state.autoManagedGamingMode && state.gamingModeEnabled) {
                    applyGamingOptimization(false)
                    _uiState.update { current ->
                        applyAdaptivePolicy(
                            current.copy(
                                gamingModeEnabled = false,
                                autoManagedGamingMode = false,
                                optimizationActive = false,
                                detectedGamePackage = null,
                                selectedProfile = profileBeforeGamingMode,
                                selectedMetrics = metricsBeforeGamingMode,
                                overlayDensity = densityBeforeGamingMode
                            )
                        )
                    }
                    persistOverlayConfig()
                } else {
                    _uiState.update { current ->
                        current.copy(detectedGamePackage = gamePackage)
                    }
                }

                delay(AUTO_DETECTION_INTERVAL_MS)
            }
        }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private fun observePerformanceTelemetry() {
        viewModelScope.launch {
            _uiState
                .map { state -> state.telemetryIntervalMs to shouldCollectRuntimeTelemetry(state) }
                .distinctUntilChanged()
                .flatMapLatest { (intervalMs, collectEnabled) ->
                    if (collectEnabled) performanceRepository.streamSnapshots(intervalMs) else emptyFlow()
                }
                .conflate()
                .collectLatest { snapshot ->
                    _uiState.update { state ->
                        applyAdaptivePolicy(
                            state.copy(telemetrySnapshot = snapshot)
                        )
                    }
                }
        }
    }

    private fun observeNetworkTelemetry() {
        viewModelScope.launch(Dispatchers.IO) {
            _uiState
                .map { state -> state.networkPollingIntervalMs to shouldCollectNetworkTelemetry(state) }
                .distinctUntilChanged()
                .collectLatest { (intervalMs, collectEnabled) ->
                    if (!collectEnabled) {
                        return@collectLatest
                    }

                    while (currentCoroutineContext().isActive) {
                        val networkSample = networkMonitor.sampleNetworkStats()
                        val pingMs = networkSample.latencyMs
                        _uiState.update { state ->
                            val updatedHistory = when {
                                pingMs == null -> state.networkPingHistory
                                state.networkPingHistory.size >= MAX_NETWORK_SAMPLES ->
                                    state.networkPingHistory.drop(1) + pingMs

                                else -> state.networkPingHistory + pingMs
                            }

                            val average = updatedHistory
                                .takeIf { it.isNotEmpty() }
                                ?.average()
                                ?.toInt()

                            state.copy(
                                latestPingMs = pingMs,
                                latestJitterMs = networkSample.jitterMs,
                                averagePingMs = average,
                                networkPingHistory = updatedHistory
                            )
                        }
                        delay(intervalMs)
                    }
                }
        }
    }

    private fun persistOverlayConfig() {
        val state = _uiState.value
        val config = OverlayPersistedConfig(
            profile = state.selectedProfile,
            metrics = state.selectedMetrics,
            density = state.overlayDensity,
            layout = state.overlayLayout,
            colorEngine = state.overlayColorEngine,
            opacity = state.overlayOpacity
        )
        viewModelScope.launch {
            preferencesStore.saveConfig(config)
        }
    }

    override fun onCleared() {
        applyGamingOptimization(false)
        performanceRepository.stop()
        super.onCleared()
    }

    private fun applyGamingOptimization(enabled: Boolean) {
        if (enabled) {
            gamingModeOptimizer.enablePerformanceBoost()
        } else {
            gamingModeOptimizer.restoreSystemDefaults()
        }
    }

    private fun shouldCollectRuntimeTelemetry(state: MainUiState): Boolean {
        return state.gamingModeEnabled || state.isOverlayRunning
    }

    private fun shouldCollectNetworkTelemetry(state: MainUiState): Boolean {
        return shouldCollectRuntimeTelemetry(state) && !state.tournamentModeEnabled
    }

    private fun applyAdaptivePolicy(state: MainUiState): MainUiState {
        val telemetryInterval = state.telemetryIntervalMs.coerceIn(
            MIN_TELEMETRY_INTERVAL_MS,
            MAX_TELEMETRY_INTERVAL_MS
        )

        if (state.tournamentModeEnabled) {
            return state.copy(
                telemetryIntervalMs = TOURNAMENT_TELEMETRY_INTERVAL_MS,
                networkPollingIntervalMs = TOURNAMENT_NETWORK_INTERVAL_MS
            )
        }

        if (!state.adaptiveModeEnabled) {
            return state.copy(
                telemetryIntervalMs = telemetryInterval,
                networkPollingIntervalMs = if (state.gamingModeEnabled) GAMING_NETWORK_INTERVAL_MS else DEFAULT_NETWORK_INTERVAL_MS
            )
        }

        val batteryLevel = state.telemetrySnapshot?.batteryLevelPercent ?: 100
        val networkInterval = when {
            !state.isScreenInteractive -> SCREEN_OFF_NETWORK_INTERVAL_MS
            batteryLevel <= 20 -> LOW_BATTERY_NETWORK_INTERVAL_MS
            batteryLevel <= 40 -> MID_BATTERY_NETWORK_INTERVAL_MS
            state.gamingModeEnabled -> ADAPTIVE_GAMING_NETWORK_INTERVAL_MS
            else -> ADAPTIVE_DEFAULT_NETWORK_INTERVAL_MS
        }

        return state.copy(
            telemetryIntervalMs = telemetryInterval,
            networkPollingIntervalMs = networkInterval
        )
    }

    private companion object {
        const val AUTO_DETECTION_INTERVAL_MS = 2_000L
        const val MIN_TELEMETRY_INTERVAL_MS = 100L
        const val MAX_TELEMETRY_INTERVAL_MS = 5_000L
        const val DEFAULT_NETWORK_INTERVAL_MS = 3_500L
        const val GAMING_NETWORK_INTERVAL_MS = 1_000L
        const val MAX_NETWORK_SAMPLES = 40

        const val ADAPTIVE_DEFAULT_NETWORK_INTERVAL_MS = 3_500L
        const val ADAPTIVE_GAMING_NETWORK_INTERVAL_MS = 1_000L
        const val MID_BATTERY_NETWORK_INTERVAL_MS = 5_000L
        const val LOW_BATTERY_NETWORK_INTERVAL_MS = 10_000L
        const val SCREEN_OFF_NETWORK_INTERVAL_MS = 10_000L
        const val TOURNAMENT_TELEMETRY_INTERVAL_MS = 1_000L
        const val TOURNAMENT_NETWORK_INTERVAL_MS = 10_000L
    }
}

