package com.vaibhavchauhan.gamepulse.util

import android.app.ActivityManager
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.Process
import androidx.core.content.ContextCompat

class GamingModeOptimizer(context: Context) {
    private val appContext = context.applicationContext
    private val activityManager = appContext.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
    private val notificationManager = appContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

    fun enablePerformanceBoost() {
        Process.setThreadPriority(Process.THREAD_PRIORITY_DISPLAY)
        reduceBackgroundProcesses()
        applyDoNotDisturbBestEffort(enabled = true)
    }

    fun restoreSystemDefaults() {
        Process.setThreadPriority(Process.THREAD_PRIORITY_DEFAULT)
        applyDoNotDisturbBestEffort(enabled = false)
    }

    private fun reduceBackgroundProcesses() {
        val hasKillPermission = ContextCompat.checkSelfPermission(
            appContext,
            android.Manifest.permission.KILL_BACKGROUND_PROCESSES
        ) == PackageManager.PERMISSION_GRANTED

        if (!hasKillPermission) {
            return
        }

        val ownPackage = appContext.packageName
        val candidates = activityManager.runningAppProcesses
            ?.flatMap { it.pkgList?.asList().orEmpty() }
            ?.distinct()
            .orEmpty()

        candidates.forEach { packageName ->
            if (packageName != ownPackage) {
                runCatching {
                    activityManager.killBackgroundProcesses(packageName)
                }
            }
        }
    }

    private fun applyDoNotDisturbBestEffort(enabled: Boolean) {
        if (!notificationManager.isNotificationPolicyAccessGranted) {
            return
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            notificationManager.setInterruptionFilter(
                if (enabled) NotificationManager.INTERRUPTION_FILTER_PRIORITY
                else NotificationManager.INTERRUPTION_FILTER_ALL
            )
        }
    }
}
