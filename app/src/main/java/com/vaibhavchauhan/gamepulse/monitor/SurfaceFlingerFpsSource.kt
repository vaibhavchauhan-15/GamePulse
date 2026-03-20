package com.vaibhavchauhan.gamepulse.monitor

import android.os.SystemClock
import java.io.BufferedReader
import java.util.concurrent.TimeUnit

class SurfaceFlingerFpsSource(
    private val samplingIntervalMs: Long = 1_000L,
    private val cooldownAfterFailureMs: Long = 10_000L,
    private val commandTimeoutMs: Long = 800L
) {
    private var lastSampleElapsedMs: Long = 0L
    private var cooldownUntilElapsedMs: Long = 0L
    private var lastFps: Float? = null

    fun latestOrSample(nowElapsedMs: Long = SystemClock.elapsedRealtime()): Float? {
        if (nowElapsedMs < cooldownUntilElapsedMs) {
            return lastFps
        }

        val shouldSample = lastFps == null || (nowElapsedMs - lastSampleElapsedMs) >= samplingIntervalMs
        if (!shouldSample) {
            return lastFps
        }

        lastSampleElapsedMs = nowElapsedMs
        val sampledFps = runCatching { sampleSurfaceFlingerFps() }.getOrNull()
        if (sampledFps == null) {
            cooldownUntilElapsedMs = nowElapsedMs + cooldownAfterFailureMs
            return lastFps
        }

        lastFps = sampledFps
        return sampledFps
    }

    private fun sampleSurfaceFlingerFps(): Float? {
        val process = ProcessBuilder(
            "sh",
            "-c",
            "dumpsys SurfaceFlinger --latency"
        )
            .redirectErrorStream(true)
            .start()

        val completed = process.waitFor(commandTimeoutMs, TimeUnit.MILLISECONDS)
        if (!completed) {
            process.destroy()
            return null
        }

        if (process.exitValue() != 0) {
            return null
        }

        val lines = process.inputStream.bufferedReader().use(BufferedReader::readLines)
        if (lines.size < 4) {
            return null
        }

        val timestampsNanos = lines
            .drop(1)
            .mapNotNull(::parsePresentedTimestampNanos)
            .filter { it > 0L }

        if (timestampsNanos.size < 2) {
            return null
        }

        val lastTimestamp = timestampsNanos.last()
        val oneSecondWindowStart = lastTimestamp - NANOS_PER_SECOND
        val inWindow = timestampsNanos.filter { it >= oneSecondWindowStart }
        if (inWindow.size < 2) {
            return null
        }

        val durationNanos = inWindow.last() - inWindow.first()
        if (durationNanos <= 0L) {
            return null
        }

        return (((inWindow.size - 1).toDouble() * NANOS_PER_SECOND.toDouble()) / durationNanos.toDouble())
            .toFloat()
            .coerceIn(0f, 240f)
    }

    private fun parsePresentedTimestampNanos(line: String): Long? {
        val parts = line.trim().split(Regex("\\s+"))
        if (parts.size < 3) {
            return null
        }

        val candidates = parts.mapNotNull { token ->
            token.toLongOrNull()?.takeIf { value -> value > 0L && value != INVALID_TIMESTAMP }
        }

        return candidates.maxOrNull()
    }

    private companion object {
        const val NANOS_PER_SECOND = 1_000_000_000L
        const val INVALID_TIMESTAMP = Long.MAX_VALUE
    }
}