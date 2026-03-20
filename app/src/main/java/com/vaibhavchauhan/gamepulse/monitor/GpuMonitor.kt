package com.vaibhavchauhan.gamepulse.monitor

import java.io.File
import kotlin.math.roundToInt

class GpuMonitor {
    fun sampleUsagePercent(): Int? {
        readPercentFromPath(KGSL_BUSY_PERCENT_PATH)?.let { busyPercent ->
            return busyPercent.coerceIn(0, 100)
        }

        readKgslBusyPairPercent(KGSL_BUSY_PATH)?.let { busyPercent ->
            return busyPercent.coerceIn(0, 100)
        }

        val currentKgslFreq = readPathAsLong(KGSL_CUR_FREQ_PATH)
        val maxKgslFreq = readPathAsLong(KGSL_MAX_FREQ_PATH)
        if (currentKgslFreq != null && maxKgslFreq != null && maxKgslFreq > 0L) {
            return ((currentKgslFreq.toDouble() / maxKgslFreq.toDouble()) * 100.0)
                .roundToInt()
                .coerceIn(0, 100)
        }

        val maliPercent = MALI_UTILIZATION_PATHS
            .asSequence()
            .mapNotNull(::readPercentFromPath)
            .firstOrNull()

        maliPercent?.let {
            return maliPercent.coerceIn(0, 100)
        }

        return null
    }

    private fun readPercentFromPath(path: String): Int? {
        val raw = runCatching { File(path).readText().trim() }.getOrNull() ?: return null

        raw.toIntOrNull()?.let { return it }

        // Covers formats like "busy 31", "utilization=45", and similar OEM variants.
        val parsed = Regex("([0-9]{1,3})").find(raw)?.groupValues?.getOrNull(1)?.toIntOrNull()
        return parsed?.coerceIn(0, 100)
    }

    private fun readKgslBusyPairPercent(path: String): Int? {
        val raw = runCatching { File(path).readText().trim() }.getOrNull() ?: return null
        val values = raw
            .split(Regex("\\s+"))
            .mapNotNull { token -> token.toLongOrNull() }

        if (values.size < 2) {
            return null
        }

        val busy = values[0]
        val total = values[1]
        if (busy < 0L || total <= 0L || busy > total) {
            return null
        }

        return ((busy.toDouble() / total.toDouble()) * 100.0)
            .roundToInt()
            .coerceIn(0, 100)
    }

    private fun readPathAsInt(path: String): Int? {
        return runCatching {
            File(path).readText().trim().toIntOrNull()
        }.getOrNull()
    }

    private fun readPathAsLong(path: String): Long? {
        return runCatching {
            File(path).readText().trim().toLongOrNull()
        }.getOrNull()
    }

    private companion object {
        const val KGSL_BUSY_PERCENT_PATH = "/sys/class/kgsl/kgsl-3d0/gpu_busy_percentage"
        const val KGSL_BUSY_PATH = "/sys/class/kgsl/kgsl-3d0/gpu_busy"
        const val KGSL_CUR_FREQ_PATH = "/sys/class/kgsl/kgsl-3d0/devfreq/cur_freq"
        const val KGSL_MAX_FREQ_PATH = "/sys/class/kgsl/kgsl-3d0/devfreq/max_freq"
        val MALI_UTILIZATION_PATHS = listOf(
            "/sys/class/misc/mali0/device/utilization",
            "/sys/devices/platform/mali/utilization",
            "/sys/class/devfreq/gpufreq/load"
        )
    }
}
