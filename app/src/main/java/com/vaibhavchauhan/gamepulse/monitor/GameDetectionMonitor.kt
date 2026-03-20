package com.vaibhavchauhan.gamepulse.monitor

import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.os.Build

class GameDetectionMonitor(context: Context) {
    private val appContext = context.applicationContext
    private val usageStatsManager = appContext.getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
    private val packageManager = appContext.packageManager

    fun detectActiveGamePackage(windowMs: Long = 15_000L): String? {
        val now = System.currentTimeMillis()
        val events = usageStatsManager.queryEvents(now - windowMs, now)
        val event = UsageEvents.Event()
        var candidatePackage: String? = null

        while (events.hasNextEvent()) {
            events.getNextEvent(event)
            val isForegroundEvent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                event.eventType == UsageEvents.Event.ACTIVITY_RESUMED
            } else {
                @Suppress("DEPRECATION")
                event.eventType == UsageEvents.Event.MOVE_TO_FOREGROUND
            }

            if (isForegroundEvent) {
                candidatePackage = event.packageName
            }
        }

        val packageName = candidatePackage ?: return null
        if (packageName == appContext.packageName) {
            return null
        }

        return if (isGamePackage(packageName)) packageName else null
    }

    private fun isGamePackage(packageName: String): Boolean {
        val appInfo = runCatching {
            packageManager.getApplicationInfo(packageName, 0)
        }.getOrNull() ?: return false

        if ((appInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0) {
            return false
        }

        if (appInfo.category == ApplicationInfo.CATEGORY_GAME) {
            return true
        }

        val label = runCatching {
            packageManager.getApplicationLabel(appInfo).toString().lowercase()
        }.getOrDefault("")

        val packageLower = packageName.lowercase()
        return gameHints.any { hint ->
            packageLower.contains(hint) || label.contains(hint)
        }
    }

    private companion object {
        val gameHints = listOf("game", "pubg", "bgmi", "codm", "asphalt", "freefire")
    }
}
