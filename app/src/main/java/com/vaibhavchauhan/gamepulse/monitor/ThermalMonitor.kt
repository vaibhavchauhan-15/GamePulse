package com.vaibhavchauhan.gamepulse.monitor

import java.io.File

class ThermalMonitor(
    private val thermalRootPaths: List<String> = listOf(
        "/sys/class/thermal",
        "/sys/devices/virtual/thermal",
        "/sys/class/mtk_thermal"
    )
) {
    private val cachedZoneDirs = mutableMapOf<String, List<File>>()

    fun sampleCpuTemperatureC(): Float? {
        return sampleTemperatureForHints(CPU_ZONE_HINTS)
    }

    fun sampleGpuTemperatureC(): Float? {
        return sampleTemperatureForHints(GPU_ZONE_HINTS)
    }

    private fun sampleTemperatureForHints(hints: List<String>): Float? {
        val zones = loadThermalZones()
        if (zones.isEmpty()) {
            return null
        }

        val preferred = zones.filter { zone ->
            hints.any { hint -> zone.type.contains(hint, ignoreCase = true) }
        }

        val prioritized = if (preferred.isNotEmpty()) preferred else zones
        val sorted = prioritized.map { it.tempC }.sorted()
        return sorted.getOrNull(sorted.size / 2)
    }

    private fun loadThermalZones(): List<ThermalZoneSample> {
        val zones = buildList {
            thermalRootPaths.forEach { rootPath ->
                val root = File(rootPath)
                if (!root.exists() || !root.isDirectory) {
                    cachedZoneDirs.remove(rootPath)
                    return@forEach
                }

                val cachedForRoot = cachedZoneDirs[rootPath]
                if (cachedForRoot.isNullOrEmpty()) {
                    cachedZoneDirs[rootPath] = root.listFiles()
                        ?.filter { file -> file.isDirectory && file.name.startsWith("thermal_zone") }
                        ?: emptyList()
                }

                addAll(cachedZoneDirs[rootPath].orEmpty())
            }
        }

        if (zones.isEmpty()) {
            return emptyList()
        }

        val parsed = zones.mapNotNull { zoneDir ->
            val type = runCatching {
                File(zoneDir, "type").readText().trim()
            }.getOrNull().orEmpty().ifBlank { zoneDir.name }

            val rawTemp = runCatching {
                File(zoneDir, "temp").readText().trim()
            }.getOrNull()?.toFloatOrNull() ?: return@mapNotNull null

            val tempC = normalizeTemperature(rawTemp) ?: return@mapNotNull null
            ThermalZoneSample(type = type, tempC = tempC)
        }

        if (parsed.isEmpty()) {
            cachedZoneDirs.clear()
        }

        return parsed
    }

    private fun normalizeTemperature(rawTemp: Float): Float? {
        val normalized = when {
            rawTemp > 1_000f -> rawTemp / 1_000f
            rawTemp > 150f -> rawTemp / 10f
            else -> rawTemp
        }

        return normalized.takeIf { it in 0f..130f }
    }

    private data class ThermalZoneSample(
        val type: String,
        val tempC: Float
    )

    private companion object {
        val CPU_ZONE_HINTS = listOf(
            "cpu",
            "soc",
            "ap",
            "cluster",
            "big",
            "little",
            "gold",
            "silver"
        )

        val GPU_ZONE_HINTS = listOf(
            "gpu",
            "gpuss",
            "adreno",
            "mali",
            "graphics"
        )
    }
}
