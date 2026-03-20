package com.vaibhavchauhan.gamepulse.monitor

import android.app.ActivityManager
import android.content.Context
import java.io.File

class MemoryMonitor(context: Context) {
    private val activityManager =
        context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager

    fun sampleMemory(): MemorySnapshot {
        val memoryInfo = ActivityManager.MemoryInfo()
        activityManager.getMemoryInfo(memoryInfo)

        val procMemInfo = readProcMemInfo()

        val activityTotalMb = memoryInfo.totalMem / BYTES_PER_MB
        val activityAvailableMb = memoryInfo.availMem / BYTES_PER_MB

        val totalMb = activityTotalMb
            .takeIf { it > 0L }
            ?: procMemInfo?.totalMb
            ?: 0L
        val availableMb = activityAvailableMb
            .takeIf { it in 0L..totalMb }
            ?: procMemInfo?.availableMb?.coerceIn(0L, totalMb)
            ?: 0L

        val usedMb = (totalMb - availableMb).coerceAtLeast(0)

        return MemorySnapshot(
            usedMb = usedMb,
            totalMb = totalMb,
            availableMb = availableMb,
            isLowMemory = memoryInfo.lowMemory || (totalMb > 0L && (availableMb * 100L / totalMb) <= 10L)
        )
    }

    private fun readProcMemInfo(): ProcMemInfo? {
        val lines = runCatching {
            File(PROC_MEMINFO_PATH).readLines()
        }.getOrNull() ?: return null

        val valuesKb = lines.mapNotNull { line ->
            val separatorIndex = line.indexOf(':')
            if (separatorIndex <= 0) {
                return@mapNotNull null
            }

            val key = line.substring(0, separatorIndex).trim()
            val value = line.substring(separatorIndex + 1)
                .trim()
                .split(Regex("\\s+"))
                .firstOrNull()
                ?.toLongOrNull()
                ?: return@mapNotNull null
            key to value
        }.toMap()

        val totalKb = valuesKb["MemTotal"] ?: return null
        val availableKb = valuesKb["MemAvailable"]
            ?: listOf("MemFree", "Buffers", "Cached")
                .mapNotNull { key -> valuesKb[key] }
                .sum()

        return ProcMemInfo(
            totalMb = totalKb / KB_PER_MB,
            availableMb = availableKb / KB_PER_MB
        )
    }

    data class MemorySnapshot(
        val usedMb: Long,
        val totalMb: Long,
        val availableMb: Long,
        val isLowMemory: Boolean
    )

    private companion object {
        const val BYTES_PER_MB = 1024L * 1024L
        const val KB_PER_MB = 1024L
        const val PROC_MEMINFO_PATH = "/proc/meminfo"
    }

    private data class ProcMemInfo(
        val totalMb: Long,
        val availableMb: Long
    )
}

