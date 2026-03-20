package com.vaibhavchauhan.gamepulse.monitor

import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.view.Choreographer
import java.util.ArrayDeque
import kotlin.math.roundToLong

class FpsMonitor {
    private val mainHandler = Handler(Looper.getMainLooper())
    private val surfaceFlingerFpsSource = SurfaceFlingerFpsSource()
    private val frameDeltaNanos = ArrayDeque<Long>()
    private val frameTimesLock = Any()

    @Volatile
    private var latestFps: Float? = null

    @Volatile
    private var latestJankPercent: Float = 0f

    @Volatile
    private var lastFrameSampleTimeNanos: Long = 0L

    @Volatile
    private var lastChoreographerFrameTimeNanos: Long = 0L

    @Volatile
    private var latestFrameIntervalNanos: Long = DEFAULT_FRAME_INTERVAL_NANOS

    @Volatile
    private var running = false

    private val frameCallback = object : Choreographer.FrameCallback {
        override fun doFrame(frameTimeNanos: Long) {
            if (!running) {
                return
            }

            val sampleTimeNanos = nowNanos()
            synchronized(frameTimesLock) {
                val previousFrameTimeNanos = lastChoreographerFrameTimeNanos
                if (previousFrameTimeNanos > 0L && frameTimeNanos > previousFrameTimeNanos) {
                    frameDeltaNanos.addLast(frameTimeNanos - previousFrameTimeNanos)
                    while (frameDeltaNanos.size > FPS_BUFFER_SIZE) {
                        frameDeltaNanos.removeFirst()
                    }
                }
                lastChoreographerFrameTimeNanos = frameTimeNanos
                lastFrameSampleTimeNanos = sampleTimeNanos
                latestFrameIntervalNanos = medianFrameIntervalNanos(frameDeltaNanos) ?: DEFAULT_FRAME_INTERVAL_NANOS
                latestFps = calculateRollingAverageFps(frameDeltaNanos)
                latestJankPercent = calculateJankPercent(frameDeltaNanos, latestFrameIntervalNanos)
            }
            Choreographer.getInstance().postFrameCallback(this)
        }
    }

    fun start() {
        if (running) return

        running = true
        synchronized(frameTimesLock) {
            frameDeltaNanos.clear()
            latestFps = 0f
            latestJankPercent = 0f
            lastFrameSampleTimeNanos = 0L
            lastChoreographerFrameTimeNanos = 0L
            latestFrameIntervalNanos = DEFAULT_FRAME_INTERVAL_NANOS
        }

        mainHandler.post {
            Choreographer.getInstance().postFrameCallback(frameCallback)
        }
    }

    fun stop() {
        if (!running) return

        running = false
        latestFps = 0f
        latestJankPercent = 0f
        mainHandler.post {
            Choreographer.getInstance().removeFrameCallback(frameCallback)
        }
    }

    fun latestFpsEstimate(): Float {
        if (!running) {
            return 0f
        }

        val frameAgeNanos = nowNanos() - lastFrameSampleTimeNanos
        val realtimeFps = latestFps ?: 0f
        if (frameAgeNanos < STALE_FRAME_TIMEOUT_NANOS && realtimeFps > 0f) {
            return realtimeFps.coerceIn(0f, MAX_REPORTABLE_FPS)
        }

        val sampledFps = surfaceFlingerFpsSource.latestOrSample()
        if (sampledFps != null) {
            return sampledFps.coerceIn(0f, MAX_REPORTABLE_FPS)
        }

        if (frameAgeNanos >= STALE_FRAME_TIMEOUT_NANOS) {
            return 0f
        }

        return realtimeFps.coerceIn(0f, MAX_REPORTABLE_FPS)
    }

    fun latestJankPercentEstimate(): Float {
        if (!running) {
            return 0f
        }
        return latestJankPercent.coerceIn(0f, 100f)
    }

    private fun calculateRollingAverageFps(frameDeltas: ArrayDeque<Long>): Float? {
        if (frameDeltas.size < 3) return null

        // Trim outliers so occasional frame spikes do not collapse real-time FPS accuracy.
        val validDeltas = frameDeltas.filter { delta -> delta in MIN_VALID_FRAME_DELTA_NANOS..MAX_VALID_FRAME_DELTA_NANOS }
        if (validDeltas.size < 3) return null

        val sorted = validDeltas.sorted()
        val trimCount = (sorted.size * TRIM_RATIO).roundToLong().toInt().coerceAtMost((sorted.size - 1) / 2)
        val trimmed = sorted.subList(trimCount, sorted.size - trimCount)

        val durationNanos = trimmed.sum()
        if (durationNanos <= 0L) return null

        val fps = (trimmed.size.toDouble() * NANOS_PER_SECOND.toDouble()) / durationNanos.toDouble()
        return fps.toFloat().coerceIn(0f, MAX_REPORTABLE_FPS)
    }

    private fun calculateJankPercent(frameDeltas: ArrayDeque<Long>, frameIntervalNanos: Long): Float {
        if (frameDeltas.isEmpty()) return 0f

        val jankThresholdNanos = (frameIntervalNanos * JANK_FRAME_MULTIPLIER).roundToLong().coerceAtLeast(MIN_JANK_THRESHOLD_NANOS)
        val jankFrames = frameDeltas.count { delta -> delta > jankThresholdNanos }
        return (jankFrames.toFloat() / frameDeltas.size.toFloat()) * 100f
    }

    private fun medianFrameIntervalNanos(frameDeltas: ArrayDeque<Long>): Long? {
        if (frameDeltas.isEmpty()) return null
        val sorted = frameDeltas.sorted()
        return sorted[sorted.size / 2]
    }

    private companion object {
        const val NANOS_PER_SECOND = 1_000_000_000L
        const val FPS_BUFFER_SIZE = 60
        const val MIN_JANK_THRESHOLD_NANOS = 8_000_000L
        const val DEFAULT_FRAME_INTERVAL_NANOS = 16_666_667L
        const val JANK_FRAME_MULTIPLIER = 1.5
        const val TRIM_RATIO = 0.1
        const val STALE_FRAME_TIMEOUT_NANOS = 350_000_000L
        const val MIN_VALID_FRAME_DELTA_NANOS = 2_000_000L
        const val MAX_VALID_FRAME_DELTA_NANOS = 250_000_000L
        const val MAX_REPORTABLE_FPS = 240f

        fun nowNanos(): Long = SystemClock.elapsedRealtimeNanos()
    }
}

