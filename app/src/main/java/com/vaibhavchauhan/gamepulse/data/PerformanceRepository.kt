package com.vaibhavchauhan.gamepulse.data

import android.content.Context
import android.os.SystemClock
import com.vaibhavchauhan.gamepulse.monitor.BatteryMonitor
import com.vaibhavchauhan.gamepulse.monitor.CpuMonitor
import com.vaibhavchauhan.gamepulse.monitor.FpsMonitor
import com.vaibhavchauhan.gamepulse.monitor.GpuMonitor
import com.vaibhavchauhan.gamepulse.monitor.MemoryMonitor
import com.vaibhavchauhan.gamepulse.monitor.NativeMetricsBridge
import com.vaibhavchauhan.gamepulse.monitor.PerformanceSnapshot
import com.vaibhavchauhan.gamepulse.monitor.ThermalMonitor
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.abs

class PerformanceRepository private constructor(context: Context) {
    private data class MetricSchedule(
        var lastUpdateElapsedMs: Long = 0L,
        val intervalMs: Long
    )

    private val appContext = context.applicationContext

    private val cpuMonitor = CpuMonitor()
    private val memoryMonitor = MemoryMonitor(appContext)
    private val batteryMonitor = BatteryMonitor(appContext)
    private val thermalMonitor = ThermalMonitor()
    private val gpuMonitor = GpuMonitor()
    private val nativeMetricsBridge = NativeMetricsBridge()
    private val fpsMonitor = FpsMonitor()
    private var latestMemorySnapshot: MemoryMonitor.MemorySnapshot? = null
    private var latestBatterySnapshot: BatteryMonitor.BatterySnapshot? = null
    private var latestNativeSample: com.vaibhavchauhan.gamepulse.monitor.NativeCollectorSample? = null
    private var latestCpuUsageSample: com.vaibhavchauhan.gamepulse.monitor.CpuUsageSample? = null
    private var latestCpuUsagePercent: Int? = null
    private var latestAppCpuUsagePercent: Int? = null
    private var latestCpuTempC: Float? = null
    private var latestGpuTempC: Float? = null
    private var latestGpuUsagePercent: Int? = null
    private var latestBatteryCurrentMa: Int? = null
    private val memorySchedule = MetricSchedule(intervalMs = MEMORY_SAMPLE_INTERVAL_MS)
    private val batterySchedule = MetricSchedule(intervalMs = BATTERY_SAMPLE_INTERVAL_MS)
    private val nativeSchedule = MetricSchedule(intervalMs = NATIVE_SAMPLE_INTERVAL_MS)
    private val cpuSchedule = MetricSchedule(intervalMs = CPU_SAMPLE_INTERVAL_MS)
    private val thermalSchedule = MetricSchedule(intervalMs = THERMAL_SAMPLE_INTERVAL_MS)
    private val gpuSchedule = MetricSchedule(intervalMs = GPU_SAMPLE_INTERVAL_MS)
    private val repositoryScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val snapshotFlow = MutableStateFlow<PerformanceSnapshot?>(null)
    @Volatile
    private var samplingIntervalMs: Long = DEFAULT_STREAM_INTERVAL_MS
    @Volatile
    private var tournamentModeEnabled: Boolean = false
    private var samplingJob: Job? = null

    fun start() {
        fpsMonitor.start()
        if (samplingJob?.isActive == true) {
            return
        }

        samplingJob = repositoryScope.launch {
            while (currentCoroutineContext().isActive) {
                snapshotFlow.value = readSnapshot()
                delay(samplingIntervalMs)
            }
        }
    }

    fun stop() {
        samplingJob?.cancel()
        samplingJob = null
        fpsMonitor.stop()
    }

    fun streamSnapshots(intervalMs: Long): Flow<PerformanceSnapshot> {
        samplingIntervalMs = intervalMs.coerceIn(MIN_STREAM_INTERVAL_MS, MAX_STREAM_INTERVAL_MS)
        start()
        return snapshotFlow
            .filterNotNull()
            .flowOn(Dispatchers.Default)
    }

    fun setTournamentModeEnabled(enabled: Boolean) {
        tournamentModeEnabled = enabled
    }

    @Synchronized
    fun readSnapshot(): PerformanceSnapshot {
        val nowElapsedMs = SystemClock.elapsedRealtime()

        if (tournamentModeEnabled) {
            val cachedMemory = latestMemorySnapshot
            val cachedBattery = latestBatterySnapshot

            return PerformanceSnapshot(
                fps = fpsMonitor.latestFpsEstimate(),
                cpuUsagePercent = null,
                appCpuUsagePercent = null,
                ramUsedMb = cachedMemory?.usedMb ?: 0L,
                ramTotalMb = cachedMemory?.totalMb ?: 0L,
                ramAvailableMb = cachedMemory?.availableMb ?: 0L,
                isLowMemory = cachedMemory?.isLowMemory ?: false,
                batteryLevelPercent = cachedBattery?.levelPercent,
                batteryTempC = cachedBattery?.temperatureC,
                cpuTempC = null,
                gpuUsagePercent = null,
                gpuTempC = null,
                batteryCurrentMa = null,
                isCharging = cachedBattery?.isCharging ?: false,
                batteryHealth = cachedBattery?.batteryHealth
            )
        }

        val memorySnapshot = if (shouldSample(nowElapsedMs, memorySchedule, latestMemorySnapshot == null)) {
            memoryMonitor.sampleMemory().also {
                latestMemorySnapshot = it
                memorySchedule.lastUpdateElapsedMs = nowElapsedMs
            }
        } else {
            latestMemorySnapshot!!
        }

        val batterySnapshot = if (shouldSample(nowElapsedMs, batterySchedule, latestBatterySnapshot == null)) {
            batteryMonitor.sampleBattery().also {
                latestBatterySnapshot = it
                batterySchedule.lastUpdateElapsedMs = nowElapsedMs
            }
        } else {
            latestBatterySnapshot!!
        }

        val nativeSample = if (shouldSample(nowElapsedMs, nativeSchedule, latestNativeSample == null)) {
            nativeMetricsBridge.sample().also {
                latestNativeSample = it
                nativeSchedule.lastUpdateElapsedMs = nowElapsedMs
            }
        } else {
            latestNativeSample
        }

        val cpuUsageSample = if (shouldSample(nowElapsedMs, cpuSchedule, latestCpuUsageSample == null)) {
            cpuMonitor.sampleUsage().also {
                latestCpuUsageSample = it
                cpuSchedule.lastUpdateElapsedMs = nowElapsedMs
            }
        } else {
            latestCpuUsageSample
        }

        val sampledCpuThermalTempC: Float?
        val sampledGpuThermalTempC: Float?
        if (shouldSample(nowElapsedMs, thermalSchedule, latestCpuTempC == null || latestGpuTempC == null)) {
            sampledCpuThermalTempC = thermalMonitor.sampleCpuTemperatureC()
            sampledGpuThermalTempC = thermalMonitor.sampleGpuTemperatureC()
            thermalSchedule.lastUpdateElapsedMs = nowElapsedMs
        } else {
            sampledCpuThermalTempC = null
            sampledGpuThermalTempC = null
        }

        val resolvedGpuUsagePercent = if (shouldSample(nowElapsedMs, gpuSchedule, latestGpuUsagePercent == null)) {
            gpuSchedule.lastUpdateElapsedMs = nowElapsedMs
            gpuMonitor.sampleUsagePercent() ?: latestGpuUsagePercent
        } else {
            latestGpuUsagePercent
        }

        val resolvedAppCpuPercent =
            nativeSample?.appCpuPercent
                ?: cpuUsageSample?.appUsagePercent
                ?: latestAppCpuUsagePercent

        val resolvedSystemCpuPercent =
            nativeSample?.systemCpuPercent
                ?: cpuUsageSample?.systemUsagePercent
                ?: latestCpuUsagePercent
                ?: resolvedAppCpuPercent

        latestAppCpuUsagePercent = smoothIntAdaptive(
            previous = latestAppCpuUsagePercent,
            current = resolvedAppCpuPercent,
            baseAlpha = 0.5f,
            min = 0,
            max = 100
        )
        latestCpuUsagePercent = smoothIntAdaptive(
            previous = latestCpuUsagePercent,
            current = resolvedSystemCpuPercent,
            baseAlpha = 0.42f,
            min = 0,
            max = 100
        )

        val resolvedCpuTempC =
            nativeSample?.cpuTempC
                ?: sampledCpuThermalTempC
                ?: sampledGpuThermalTempC
                ?: batterySnapshot.temperatureC
                ?: latestCpuTempC

        val resolvedGpuTempC =
            sampledGpuThermalTempC
                ?: sampledCpuThermalTempC
                ?: resolvedCpuTempC
                ?: latestGpuTempC

        val resolvedBatteryCurrentMa =
            batterySnapshot.currentNowMa
                ?: latestBatteryCurrentMa

        latestCpuTempC = smoothFloatAdaptive(latestCpuTempC, resolvedCpuTempC, baseAlpha = 0.28f)
        latestGpuTempC = smoothFloatAdaptive(latestGpuTempC, resolvedGpuTempC, baseAlpha = 0.28f)
        latestGpuUsagePercent = smoothIntAdaptive(
            previous = latestGpuUsagePercent,
            current = resolvedGpuUsagePercent,
            baseAlpha = 0.45f,
            min = 0,
            max = 100
        )
        latestBatteryCurrentMa = smoothIntAdaptive(
            previous = latestBatteryCurrentMa,
            current = resolvedBatteryCurrentMa,
            baseAlpha = 0.4f,
            min = 0,
            max = 15_000
        )

        return PerformanceSnapshot(
            fps = fpsMonitor.latestFpsEstimate(),
            cpuUsagePercent = latestCpuUsagePercent,
            appCpuUsagePercent = latestAppCpuUsagePercent,
            ramUsedMb = memorySnapshot.usedMb,
            ramTotalMb = memorySnapshot.totalMb,
            ramAvailableMb = memorySnapshot.availableMb,
            isLowMemory = memorySnapshot.isLowMemory,
            batteryLevelPercent = batterySnapshot.levelPercent,
            batteryTempC = batterySnapshot.temperatureC,
            cpuTempC = latestCpuTempC,
            gpuUsagePercent = latestGpuUsagePercent,
            gpuTempC = latestGpuTempC,
            batteryCurrentMa = latestBatteryCurrentMa,
            isCharging = batterySnapshot.isCharging,
            batteryHealth = batterySnapshot.batteryHealth
        )
    }

    private fun smoothIntAdaptive(previous: Int?, current: Int?, baseAlpha: Float, min: Int = 0, max: Int = 100): Int? {
        if (current == null) {
            return previous
        }

        if (previous == null) {
            return current.coerceIn(min, max)
        }

        val dynamicAlpha = adaptiveAlpha(
            baseAlpha = baseAlpha,
            previous = previous.toFloat(),
            current = current.toFloat(),
            normalizationRange = (max - min).coerceAtLeast(1).toFloat()
        )
        val resolvedAlpha = dynamicAlpha.coerceIn(0.1f, 0.9f)
        return ((resolvedAlpha * current) + ((1f - resolvedAlpha) * previous)).toInt().coerceIn(min, max)
    }

    private fun smoothFloatAdaptive(previous: Float?, current: Float?, baseAlpha: Float): Float? {
        if (current == null) {
            return previous
        }

        if (previous == null) {
            return current
        }

        val dynamicAlpha = adaptiveAlpha(
            baseAlpha = baseAlpha,
            previous = previous,
            current = current,
            normalizationRange = TEMP_NORMALIZATION_RANGE_C
        )
        val resolvedAlpha = dynamicAlpha.coerceIn(0.1f, 0.9f)
        return (resolvedAlpha * current) + ((1f - resolvedAlpha) * previous)
    }

    private fun adaptiveAlpha(baseAlpha: Float, previous: Float, current: Float, normalizationRange: Float): Float {
        val deltaRatio = (abs(current - previous) / normalizationRange).coerceIn(0f, 1f)
        return baseAlpha.coerceIn(0.1f, 0.8f) + (deltaRatio * 0.25f)
    }

    private fun shouldSample(nowElapsedMs: Long, schedule: MetricSchedule, force: Boolean): Boolean {
        return force || nowElapsedMs - schedule.lastUpdateElapsedMs >= schedule.intervalMs
    }

    companion object {
        @Volatile
        private var instance: PerformanceRepository? = null

        fun getInstance(context: Context): PerformanceRepository {
            val existing = instance
            if (existing != null) {
                return existing
            }

            return synchronized(this) {
                instance ?: PerformanceRepository(context.applicationContext).also { instance = it }
            }
        }

        private const val DEFAULT_STREAM_INTERVAL_MS = 250L
        private const val MIN_STREAM_INTERVAL_MS = 100L
        private const val MAX_STREAM_INTERVAL_MS = 10_000L
        private const val CPU_SAMPLE_INTERVAL_MS = 400L
        private const val MEMORY_SAMPLE_INTERVAL_MS = 1_000L
        private const val NATIVE_SAMPLE_INTERVAL_MS = 400L
        private const val GPU_SAMPLE_INTERVAL_MS = 800L
        private const val BATTERY_SAMPLE_INTERVAL_MS = 3_000L
        private const val THERMAL_SAMPLE_INTERVAL_MS = 1_500L
        private const val TEMP_NORMALIZATION_RANGE_C = 20f
    }
}

