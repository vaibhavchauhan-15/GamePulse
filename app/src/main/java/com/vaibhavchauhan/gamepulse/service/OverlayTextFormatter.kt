package com.vaibhavchauhan.gamepulse.service

import com.vaibhavchauhan.gamepulse.model.OverlayLayout
import com.vaibhavchauhan.gamepulse.model.OverlayMetric
import com.vaibhavchauhan.gamepulse.monitor.PerformanceSnapshot
import java.util.Locale

object OverlayTextFormatter {
    fun format(
        snapshot: PerformanceSnapshot,
        selectedMetrics: Set<OverlayMetric>,
        layout: OverlayLayout
    ): String {
        if (selectedMetrics.isEmpty()) {
            return "No stats selected"
        }

        val fpsText = snapshot.fps?.let { String.format(Locale.US, "%.1f", it) } ?: "--"
        val cpuText = snapshot.cpuUsagePercent?.let { "$it%" } ?: "--"
        val appCpuText = snapshot.appCpuUsagePercent?.let { "$it%" } ?: "--"
        val gpuText = snapshot.gpuUsagePercent?.let { "$it%" }
        val temperatureText = snapshot.gpuTempC
            ?: snapshot.cpuTempC
            ?: snapshot.batteryTempC
        val temperatureValueText = temperatureText?.let {
            String.format(Locale.US, "%.1fC", it)
        } ?: "--"
        val batteryText = snapshot.batteryLevelPercent?.let { "$it%" } ?: "--"
        val drainText = snapshot.batteryCurrentMa?.let { "${it}mA" }

        val rows = buildList {
            if (OverlayMetric.FPS in selectedMetrics) add("FPS $fpsText")
            if (OverlayMetric.CPU in selectedMetrics) {
                val cpuRow = buildString {
                    append("CPU $cpuText/$appCpuText")
                    gpuText?.let { append(" GPU $it") }
                }
                add(cpuRow)
            }
            if (OverlayMetric.RAM in selectedMetrics) add("RAM ${snapshot.ramUsedMb}/${snapshot.ramTotalMb} MB")
            if (OverlayMetric.BATTERY in selectedMetrics) {
                val batteryRow = buildString {
                    append("BAT $batteryText")
                    drainText?.let { append(" DRN $it") }
                }
                add(batteryRow)
            }
            if (OverlayMetric.TEMPERATURE in selectedMetrics) add("TMP $temperatureValueText")
            if (OverlayMetric.CHARGING in selectedMetrics) add("CHG ${if (snapshot.isCharging) "ON" else "OFF"}")
        }

        return when (layout) {
            OverlayLayout.HORIZONTAL -> rows.joinToString(separator = "   ")
            OverlayLayout.VERTICAL -> rows.joinToString(separator = "\n")
            OverlayLayout.COMPACT -> rows
                .chunked(2)
                .joinToString(separator = "\n") { lineItems -> lineItems.joinToString(separator = "  ") }
        }
    }
}

