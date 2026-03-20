package com.vaibhavchauhan.gamepulse.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.IBinder
import android.provider.Settings
import android.util.Log
import androidx.core.app.NotificationCompat
import com.vaibhavchauhan.gamepulse.MainActivity
import com.vaibhavchauhan.gamepulse.R
import com.vaibhavchauhan.gamepulse.data.PerformanceRepository
import com.vaibhavchauhan.gamepulse.model.OverlayColorEngine
import com.vaibhavchauhan.gamepulse.model.OverlayDensity
import com.vaibhavchauhan.gamepulse.model.OverlayLayout
import com.vaibhavchauhan.gamepulse.model.OverlayMetric
import com.vaibhavchauhan.gamepulse.monitor.PerformanceSnapshot
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.launch

class OverlayForegroundService : Service() {
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    private lateinit var overlayWindowController: OverlayWindowController
    private lateinit var performanceRepository: PerformanceRepository

    private var streamJob: Job? = null
    private var selectedMetrics: Set<OverlayMetric> = OverlayMetric.defaultSelection
    private var overlayDensity: OverlayDensity = OverlayDensity.MEDIUM
    private var overlayLayout: OverlayLayout = OverlayLayout.HORIZONTAL
    private var overlayColorEngine: OverlayColorEngine = OverlayColorEngine.NEON_GREEN
    private var overlayOpacity: Float = 0.9f
    private var lowOverheadMode: Boolean = true
    private var tournamentModeEnabled: Boolean = false
    private var pollingIntervalMs: Long = NORMAL_POLL_INTERVAL_MS
    private var latestSnapshot: PerformanceSnapshot? = null

    override fun onCreate() {
        super.onCreate()
        isRunning = true
        overlayWindowController = OverlayWindowController(this)
        performanceRepository = PerformanceRepository.getInstance(this)
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                stopSelf()
            }

            ACTION_UPDATE_CONFIG -> {
                if (streamJob == null) {
                    stopSelf()
                    return START_NOT_STICKY
                }
                selectedMetrics = resolveSelectedMetrics(intent)
                overlayDensity = resolveOverlayDensity(intent)
                overlayLayout = resolveOverlayLayout(intent)
                overlayColorEngine = resolveOverlayColorEngine(intent)
                overlayOpacity = resolveOverlayOpacity(intent)
                val updatedLowOverheadMode = resolveLowOverheadMode(intent)
                val updatedTournamentModeEnabled = resolveTournamentModeEnabled(intent)
                val updatedPollingIntervalMs = resolvePollingIntervalMs(intent)
                val shouldRestartStream =
                    lowOverheadMode != updatedLowOverheadMode ||
                        tournamentModeEnabled != updatedTournamentModeEnabled ||
                        pollingIntervalMs != updatedPollingIntervalMs
                lowOverheadMode = updatedLowOverheadMode
                tournamentModeEnabled = updatedTournamentModeEnabled
                pollingIntervalMs = updatedPollingIntervalMs
                performanceRepository.setTournamentModeEnabled(tournamentModeEnabled)
                overlayWindowController.applyConfig(
                    density = overlayDensity,
                    layout = overlayLayout,
                    colorEngine = overlayColorEngine,
                    opacity = overlayOpacity
                )
                latestSnapshot?.let { snapshot ->
                    overlayWindowController.update(snapshot, selectedMetrics)
                }
                if (shouldRestartStream) {
                    startMetricStreamingIfNeeded(forceRestart = true)
                }
            }

            ACTION_START, null -> {
                selectedMetrics = resolveSelectedMetrics(intent)
                overlayDensity = resolveOverlayDensity(intent)
                overlayLayout = resolveOverlayLayout(intent)
                overlayColorEngine = resolveOverlayColorEngine(intent)
                overlayOpacity = resolveOverlayOpacity(intent)
                lowOverheadMode = resolveLowOverheadMode(intent)
                tournamentModeEnabled = resolveTournamentModeEnabled(intent)
                pollingIntervalMs = resolvePollingIntervalMs(intent)
                performanceRepository.setTournamentModeEnabled(tournamentModeEnabled)
                startForegroundCompat()
                if (!Settings.canDrawOverlays(this)) {
                    stopSelf()
                    return START_NOT_STICKY
                }

                val shown = runCatching {
                    overlayWindowController.show()
                    true
                }.getOrElse { throwable ->
                    Log.e(TAG, "Failed to attach overlay window", throwable)
                    false
                }

                if (!shown) {
                    stopSelf()
                    return START_NOT_STICKY
                }

                overlayWindowController.applyConfig(
                    density = overlayDensity,
                    layout = overlayLayout,
                    colorEngine = overlayColorEngine,
                    opacity = overlayOpacity
                )
                startMetricStreamingIfNeeded()
            }
        }

        return START_STICKY
    }

    override fun onDestroy() {
        streamJob?.cancel()
        streamJob = null
        isRunning = false
        performanceRepository.stop()
        overlayWindowController.hide()
        serviceScope.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun startMetricStreamingIfNeeded(forceRestart: Boolean = false) {
        if (streamJob != null && !forceRestart) return

        streamJob?.cancel()
        performanceRepository.start()
        val pollIntervalMs = pollingIntervalMs
            .coerceAtLeast(MIN_POLL_INTERVAL_MS)
            .coerceAtMost(MAX_POLL_INTERVAL_MS)
        streamJob = serviceScope.launch {
            performanceRepository.streamSnapshots(pollIntervalMs)
                .conflate()
                .collect { snapshot ->
                latestSnapshot = snapshot
                overlayWindowController.update(snapshot, selectedMetrics)
            }
        }
    }

    private fun resolveSelectedMetrics(intent: Intent?): Set<OverlayMetric> {
        val encodedNames = intent?.getStringArrayExtra(EXTRA_SELECTED_METRICS)
            ?.toSet()
            ?: return OverlayMetric.defaultSelection

        val parsed = OverlayMetric.entries.filter { metric ->
            metric.name in encodedNames
        }.toSet()

        return parsed.ifEmpty { OverlayMetric.defaultSelection }
    }

    private fun resolveOverlayDensity(intent: Intent?): OverlayDensity {
        val encoded = intent?.getStringExtra(EXTRA_OVERLAY_DENSITY)
            ?: return OverlayDensity.MEDIUM

        return OverlayDensity.entries.find { it.name == encoded } ?: OverlayDensity.MEDIUM
    }

    private fun resolveOverlayLayout(intent: Intent?): OverlayLayout {
        val encoded = intent?.getStringExtra(EXTRA_OVERLAY_LAYOUT)
            ?: return OverlayLayout.HORIZONTAL

        return OverlayLayout.entries.find { it.name == encoded } ?: OverlayLayout.HORIZONTAL
    }

    private fun resolveOverlayColorEngine(intent: Intent?): OverlayColorEngine {
        val encoded = intent?.getStringExtra(EXTRA_OVERLAY_COLOR_ENGINE)
            ?: return OverlayColorEngine.NEON_GREEN

        return OverlayColorEngine.entries.find { it.name == encoded } ?: OverlayColorEngine.NEON_GREEN
    }

    private fun resolveOverlayOpacity(intent: Intent?): Float {
        return intent?.getFloatExtra(EXTRA_OVERLAY_OPACITY, 0.9f)?.coerceIn(0.3f, 1f) ?: 0.9f
    }

    private fun resolveLowOverheadMode(intent: Intent?): Boolean {
        return intent?.getBooleanExtra(EXTRA_LOW_OVERHEAD_MODE, true) ?: true
    }

    private fun resolveTournamentModeEnabled(intent: Intent?): Boolean {
        return intent?.getBooleanExtra(EXTRA_TOURNAMENT_MODE_ENABLED, false) ?: false
    }

    private fun resolvePollingIntervalMs(intent: Intent?): Long {
        return intent?.getLongExtra(EXTRA_POLL_INTERVAL_MS, NORMAL_POLL_INTERVAL_MS)
            ?: NORMAL_POLL_INTERVAL_MS
    }

    private fun buildNotification(): Notification {
        val openAppIntent = Intent(this, MainActivity::class.java)
        val openAppPendingIntent = PendingIntent.getActivity(
            this,
            REQUEST_CODE_OPEN_APP,
            openAppIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val stopIntent = createStopIntent(this)
        val stopPendingIntent = PendingIntent.getService(
            this,
            REQUEST_CODE_STOP_SERVICE,
            stopIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(getString(R.string.overlay_notification_title))
            .setContentText(getString(R.string.overlay_notification_text))
            .setContentIntent(openAppPendingIntent)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setOngoing(true)
            .addAction(
                android.R.drawable.ic_media_pause,
                getString(R.string.stop_overlay),
                stopPendingIntent
            )
            .build()
    }

    private fun createNotificationChannel() {
        val notificationManager = getSystemService(NOTIFICATION_SERVICE) as NotificationManager
        val channel = NotificationChannel(
            CHANNEL_ID,
            getString(R.string.overlay_notification_channel_name),
            NotificationManager.IMPORTANCE_LOW
        )
        notificationManager.createNotificationChannel(channel)
    }

    private fun startForegroundCompat() {
        val serviceType = ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
        startForeground(NOTIFICATION_ID, buildNotification(), serviceType)
    }

    companion object {
        private const val CHANNEL_ID = "gamepulse_overlay_channel"
        private const val NOTIFICATION_ID = 101
        private const val REQUEST_CODE_OPEN_APP = 301
        private const val REQUEST_CODE_STOP_SERVICE = 302
        private const val NORMAL_POLL_INTERVAL_MS = 250L
        private const val LOW_OVERHEAD_POLL_INTERVAL_MS = 750L
        private const val MIN_POLL_INTERVAL_MS = 100L
        private const val MAX_POLL_INTERVAL_MS = 10_000L
        private const val EXTRA_SELECTED_METRICS = "extra_selected_metrics"
        private const val EXTRA_OVERLAY_DENSITY = "extra_overlay_density"
        private const val EXTRA_OVERLAY_LAYOUT = "extra_overlay_layout"
        private const val EXTRA_OVERLAY_COLOR_ENGINE = "extra_overlay_color_engine"
        private const val EXTRA_OVERLAY_OPACITY = "extra_overlay_opacity"
        private const val EXTRA_LOW_OVERHEAD_MODE = "extra_low_overhead_mode"
        private const val EXTRA_POLL_INTERVAL_MS = "extra_poll_interval_ms"
        private const val EXTRA_TOURNAMENT_MODE_ENABLED = "extra_tournament_mode_enabled"

        const val ACTION_START = "com.vaibhavchauhan.gamepulse.action.START_OVERLAY"
        const val ACTION_STOP = "com.vaibhavchauhan.gamepulse.action.STOP_OVERLAY"
        const val ACTION_UPDATE_CONFIG = "com.vaibhavchauhan.gamepulse.action.UPDATE_CONFIG"

        @Volatile
        var isRunning: Boolean = false
            private set

        private const val TAG = "OverlayForegroundService"

        fun createStartIntent(
            context: Context,
            selectedMetrics: Set<OverlayMetric>,
            density: OverlayDensity,
            layout: OverlayLayout,
            colorEngine: OverlayColorEngine,
            opacity: Float,
            lowOverheadMode: Boolean,
            pollingIntervalMs: Long,
            tournamentModeEnabled: Boolean
        ): Intent {
            return Intent(context, OverlayForegroundService::class.java).apply {
                action = ACTION_START
                putExtra(
                    EXTRA_SELECTED_METRICS,
                    selectedMetrics.map { it.name }.toTypedArray()
                )
                putExtra(EXTRA_OVERLAY_DENSITY, density.name)
                putExtra(EXTRA_OVERLAY_LAYOUT, layout.name)
                putExtra(EXTRA_OVERLAY_COLOR_ENGINE, colorEngine.name)
                putExtra(EXTRA_OVERLAY_OPACITY, opacity.coerceIn(0.3f, 1f))
                putExtra(EXTRA_LOW_OVERHEAD_MODE, lowOverheadMode)
                putExtra(EXTRA_POLL_INTERVAL_MS, pollingIntervalMs)
                putExtra(EXTRA_TOURNAMENT_MODE_ENABLED, tournamentModeEnabled)
            }
        }

        fun createUpdateConfigIntent(
            context: Context,
            selectedMetrics: Set<OverlayMetric>,
            density: OverlayDensity,
            layout: OverlayLayout,
            colorEngine: OverlayColorEngine,
            opacity: Float,
            lowOverheadMode: Boolean,
            pollingIntervalMs: Long,
            tournamentModeEnabled: Boolean
        ): Intent {
            return Intent(context, OverlayForegroundService::class.java).apply {
                action = ACTION_UPDATE_CONFIG
                putExtra(
                    EXTRA_SELECTED_METRICS,
                    selectedMetrics.map { it.name }.toTypedArray()
                )
                putExtra(EXTRA_OVERLAY_DENSITY, density.name)
                putExtra(EXTRA_OVERLAY_LAYOUT, layout.name)
                putExtra(EXTRA_OVERLAY_COLOR_ENGINE, colorEngine.name)
                putExtra(EXTRA_OVERLAY_OPACITY, opacity.coerceIn(0.3f, 1f))
                putExtra(EXTRA_LOW_OVERHEAD_MODE, lowOverheadMode)
                putExtra(EXTRA_POLL_INTERVAL_MS, pollingIntervalMs)
                putExtra(EXTRA_TOURNAMENT_MODE_ENABLED, tournamentModeEnabled)
            }
        }

        fun createStopIntent(context: Context): Intent {
            return Intent(context, OverlayForegroundService::class.java).apply {
                action = ACTION_STOP
            }
        }
    }
}
