package com.vaibhavchauhan.gamepulse.monitor

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import java.io.File
import kotlin.math.abs
import kotlin.math.roundToInt

class BatteryMonitor(private val context: Context) {
    private val batteryManager =
        context.applicationContext.getSystemService(Context.BATTERY_SERVICE) as BatteryManager

    fun sampleBattery(): BatterySnapshot {
        val batteryIntent = context.registerReceiver(
            null,
            IntentFilter(Intent.ACTION_BATTERY_CHANGED)
        )

        if (batteryIntent == null) {
            return BatterySnapshot(
                levelPercent = null,
                temperatureC = null,
                isCharging = false,
                batteryHealth = null,
                currentNowMa = sampleBatteryCurrentNowMa()
            )
        }

        val level = batteryIntent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
        val scale = batteryIntent.getIntExtra(BatteryManager.EXTRA_SCALE, -1)
        val rawTemp = batteryIntent.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, Int.MIN_VALUE)
        val status = batteryIntent.getIntExtra(BatteryManager.EXTRA_STATUS, BatteryManager.BATTERY_STATUS_UNKNOWN)
        val health = batteryIntent.getIntExtra(BatteryManager.EXTRA_HEALTH, BatteryManager.BATTERY_HEALTH_UNKNOWN)

        val managerLevel = batteryManager
            .getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
            .takeIf { it in 0..100 }

        val computedLevel = if (managerLevel != null) {
            managerLevel
        } else if (level >= 0 && scale > 0) {
            (level * 100) / scale
        } else {
            null
        }

        val tempC = if (rawTemp != Int.MIN_VALUE) {
            rawTemp / 10f
        } else {
            null
        }

        return BatterySnapshot(
            levelPercent = computedLevel,
            temperatureC = tempC,
            isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
                status == BatteryManager.BATTERY_STATUS_FULL,
            batteryHealth = health.toBatteryHealthLabel(),
            currentNowMa = sampleBatteryCurrentNowMa()
        )
    }

    data class BatterySnapshot(
        val levelPercent: Int?,
        val temperatureC: Float?,
        val isCharging: Boolean,
        val batteryHealth: String?,
        val currentNowMa: Int?
    )

    private fun sampleBatteryCurrentNowMa(): Int? {
        val managerCurrentRaw = runCatching {
            batteryManager.getIntProperty(BatteryManager.BATTERY_PROPERTY_CURRENT_NOW)
        }.getOrNull()

        val managerCurrentMa = managerCurrentRaw
            ?.takeUnless { it == Int.MIN_VALUE || it == 0 }
            ?.toLong()
            ?.toCurrentMilliAmps()

        val fileCurrentMa = CURRENT_NOW_PATHS
            .asSequence()
            .mapNotNull { path ->
                runCatching { File(path).readText().trim().toLongOrNull() }.getOrNull()
            }
            .mapNotNull { raw -> raw?.toCurrentMilliAmps() }
            .firstOrNull()

        return managerCurrentMa ?: fileCurrentMa
    }

    private fun Long.toCurrentMilliAmps(): Int? {
        val magnitude = abs(this)
        if (magnitude == 0L) {
            return 0
        }

        val currentMa = when {
            magnitude >= 1_000L -> magnitude / 1_000f
            else -> magnitude.toFloat()
        }

        return currentMa
            .takeIf { it in 0f..15_000f }
            ?.roundToInt()
    }

    private fun Int.toBatteryHealthLabel(): String? {
        return when (this) {
            BatteryManager.BATTERY_HEALTH_GOOD -> "Good"
            BatteryManager.BATTERY_HEALTH_OVERHEAT -> "Overheat"
            BatteryManager.BATTERY_HEALTH_DEAD -> "Dead"
            BatteryManager.BATTERY_HEALTH_OVER_VOLTAGE -> "Over-voltage"
            BatteryManager.BATTERY_HEALTH_UNSPECIFIED_FAILURE -> "Failure"
            BatteryManager.BATTERY_HEALTH_COLD -> "Cold"
            else -> null
        }
    }

    private companion object {
        val CURRENT_NOW_PATHS = listOf(
            "/sys/class/power_supply/battery/current_now",
            "/sys/class/power_supply/Battery/current_now"
        )
    }
}

