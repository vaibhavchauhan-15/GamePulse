package com.vaibhavchauhan.gamepulse.monitor

import android.os.Process
import android.os.SystemClock
import java.io.File
import kotlin.math.ceil
import kotlin.math.roundToInt

internal data class CpuTimes(
    val total: Long,
    val idle: Long
)

data class CpuUsageSample(
    val systemUsagePercent: Int?,
    val appUsagePercent: Int?
)

internal object CpuStatParser {
    fun parseCpuTimes(line: String): CpuTimes? {
        if (!line.startsWith("cpu")) {
            return null
        }

        var total = 0L
        var idle = 0L
        var tokenIndex = 0
        var i = 3 // skip "cpu"
        val length = line.length

        while (i < length) {
            while (i < length && line[i].isWhitespace()) {
                i++
            }
            if (i >= length) break

            var value = 0L
            var hasDigit = false
            while (i < length && line[i].isDigit()) {
                hasDigit = true
                value = (value * 10L) + (line[i] - '0')
                i++
            }

            if (!hasDigit) {
                while (i < length && !line[i].isWhitespace()) {
                    i++
                }
                continue
            }

            if (tokenIndex == 3 || tokenIndex == 4) {
                idle += value
            }
            total += value
            tokenIndex++
        }

        if (tokenIndex < 4 || total <= 0L) {
            return null
        }

        return CpuTimes(total = total, idle = idle)
    }
}

class CpuMonitor(
    private val procStatFilePath: String = "/proc/stat",
    private val procPidStatFilePath: String = "/proc/self/stat"
) {
    private var previousCpuTimes: CpuTimes? = null
    private var previousProcessJiffies: Long? = null
    private var previousProcessCpuTimeMs: Long? = null
    private var previousElapsedRealtimeMs: Long? = null
    private val cpuCoreCount = Runtime.getRuntime().availableProcessors().coerceAtLeast(1)
    private val recentSystemUsageSamples = ArrayDeque<Int>(CPU_AVERAGE_WINDOW)
    private val recentAppUsageSamples = ArrayDeque<Int>(CPU_AVERAGE_WINDOW)

    fun sampleUsagePercent(): Int? {
        return sampleUsage().systemUsagePercent
    }

    fun sampleUsage(): CpuUsageSample {
        val current = readCurrentCpuTimes()
        val processFallbackPercent = sampleProcessUsagePercentFallback()
        if (current == null) {
            return CpuUsageSample(
                systemUsagePercent = processFallbackPercent ?: sampleSystemLoadAveragePercent(),
                appUsagePercent = processFallbackPercent
            )
        }
        val previous = previousCpuTimes
        previousCpuTimes = current

        val currentProcessJiffies = readCurrentProcessJiffies()
        val previousProcess = previousProcessJiffies
        previousProcessJiffies = currentProcessJiffies

        if (previous == null) {
            return CpuUsageSample(
                systemUsagePercent = processFallbackPercent ?: sampleSystemLoadAveragePercent(),
                appUsagePercent = processFallbackPercent
            )
        }

        val totalDelta = current.total - previous.total
        val idleDelta = current.idle - previous.idle
        if (totalDelta <= 0L) {
            return CpuUsageSample(
                systemUsagePercent = processFallbackPercent ?: sampleSystemLoadAveragePercent(),
                appUsagePercent = processFallbackPercent
            )
        }

        val systemUsage = ((totalDelta - idleDelta).toDouble() / totalDelta.toDouble()) * 100.0
        val systemUsagePercent = when {
            systemUsage <= 0.0 -> 0
            else -> ceil(systemUsage).toInt().coerceIn(1, 100)
        }

        val appUsagePercentFromJiffies = if (currentProcessJiffies != null && previousProcess != null) {
            val appDelta = currentProcessJiffies - previousProcess
            if (appDelta <= 0L) {
                0
            } else {
                ((appDelta.toDouble() / totalDelta.toDouble()) * 100.0)
                    .roundToInt()
                    .coerceIn(0, 100)
            }
        } else {
            null
        }

        val appUsagePercent = appUsagePercentFromJiffies ?: processFallbackPercent
        val resolvedSystemUsagePercent = systemUsagePercent
            .takeIf { it in 0..100 }
            ?: appUsagePercent
            ?: sampleSystemLoadAveragePercent()

        val smoothedSystemUsage = smoothRollingAverage(
            recentSystemUsageSamples,
            resolvedSystemUsagePercent,
            CPU_AVERAGE_WINDOW
        )

        val smoothedAppUsage = smoothRollingAverage(
            recentAppUsageSamples,
            appUsagePercent,
            CPU_AVERAGE_WINDOW
        )

        return CpuUsageSample(
            systemUsagePercent = smoothedSystemUsage,
            appUsagePercent = smoothedAppUsage
        )
    }

    private fun readCurrentCpuTimes(): CpuTimes? {
        val firstLine = runCatching {
            File(procStatFilePath).useLines { lines -> lines.firstOrNull() }
        }.getOrNull() ?: return null

        return CpuStatParser.parseCpuTimes(firstLine)
    }

    private fun readCurrentProcessJiffies(): Long? {
        val statLine = runCatching {
            File(procPidStatFilePath).readText()
        }.getOrNull() ?: return null

        return parseProcessCpuJiffies(statLine)
    }

    private fun sampleProcessUsagePercentFallback(): Int? {
        val currentCpuTimeMs = runCatching { Process.getElapsedCpuTime() }.getOrNull() ?: return null
        val currentElapsedMs = SystemClock.elapsedRealtime()

        val previousCpuMs = previousProcessCpuTimeMs
        val previousElapsedMs = previousElapsedRealtimeMs

        previousProcessCpuTimeMs = currentCpuTimeMs
        previousElapsedRealtimeMs = currentElapsedMs

        if (previousCpuMs == null || previousElapsedMs == null) {
            return null
        }

        val cpuDeltaMs = currentCpuTimeMs - previousCpuMs
        val elapsedDeltaMs = currentElapsedMs - previousElapsedMs
        if (cpuDeltaMs < 0L || elapsedDeltaMs <= 0L) {
            return null
        }

        val usage = (cpuDeltaMs.toDouble() / (elapsedDeltaMs.toDouble() * cpuCoreCount.toDouble())) * 100.0
        return usage.roundToInt().coerceIn(0, 100)
    }

    private fun sampleSystemLoadAveragePercent(): Int? {
        val loadAverage = runCatching {
            val text = File(PROC_LOAD_AVG_PATH).readText()
            parseLeadingDouble(text)
        }.getOrNull() ?: return null

        return ((loadAverage / cpuCoreCount.toDouble()) * 100.0)
            .roundToInt()
            .coerceIn(0, 100)
    }

    private fun parseProcessCpuJiffies(statLine: String): Long? {
        val closingParenIndex = statLine.lastIndexOf(')')
        if (closingParenIndex == -1 || closingParenIndex + 2 >= statLine.length) {
            return null
        }

        var tokenIndex = 0
        var i = closingParenIndex + 2
        val length = statLine.length
        var utime: Long? = null
        var stime: Long? = null

        while (i < length) {
            while (i < length && statLine[i].isWhitespace()) {
                i++
            }
            if (i >= length) break

            val valueStart = i
            var value = 0L
            var hasDigit = false
            while (i < length && statLine[i].isDigit()) {
                hasDigit = true
                value = (value * 10L) + (statLine[i] - '0')
                i++
            }

            if (!hasDigit) {
                i = valueStart
                while (i < length && !statLine[i].isWhitespace()) {
                    i++
                }
                continue
            }

            if (tokenIndex == 11) {
                utime = value
            } else if (tokenIndex == 12) {
                stime = value
                break
            }
            tokenIndex++
        }

        if (utime == null || stime == null) {
            return null
        }

        return utime + stime
    }

    private fun parseLeadingDouble(text: String): Double? {
        var i = 0
        while (i < text.length && text[i].isWhitespace()) {
            i++
        }
        if (i >= text.length) {
            return null
        }

        val start = i
        var dotSeen = false
        while (i < text.length) {
            val c = text[i]
            if (c == '.') {
                if (dotSeen) break
                dotSeen = true
            } else if (!c.isDigit()) {
                break
            }
            i++
        }

        if (start == i) {
            return null
        }

        return text.substring(start, i).toDoubleOrNull()
    }

    private fun smoothRollingAverage(buffer: ArrayDeque<Int>, sample: Int?, windowSize: Int): Int? {
        if (sample == null) {
            return null
        }

        if (buffer.size >= windowSize) {
            buffer.removeFirst()
        }
        buffer.addLast(sample)

        return (buffer.sum().toFloat() / buffer.size.toFloat()).roundToInt().coerceIn(0, 100)
    }

    private companion object {
        private const val PROC_LOAD_AVG_PATH = "/proc/loadavg"
        private const val CPU_AVERAGE_WINDOW = 3
    }
}

