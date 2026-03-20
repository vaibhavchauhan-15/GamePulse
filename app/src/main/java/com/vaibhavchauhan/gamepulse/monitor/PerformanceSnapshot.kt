package com.vaibhavchauhan.gamepulse.monitor

data class PerformanceSnapshot(
    val fps: Float?,
    val cpuUsagePercent: Int?,
    val appCpuUsagePercent: Int?,
    val ramUsedMb: Long,
    val ramTotalMb: Long,
    val ramAvailableMb: Long,
    val isLowMemory: Boolean,
    val batteryLevelPercent: Int?,
    val batteryTempC: Float?,
    val cpuTempC: Float?,
    val gpuUsagePercent: Int? = null,
    val gpuTempC: Float? = null,
    val batteryCurrentMa: Int? = null,
    val isCharging: Boolean,
    val batteryHealth: String?,
    val timestampMillis: Long = System.currentTimeMillis()
)

