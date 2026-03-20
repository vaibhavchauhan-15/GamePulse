package com.vaibhavchauhan.gamepulse.monitor

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import java.net.InetSocketAddress
import java.net.Socket
import kotlin.math.abs

class NetworkMonitor(context: Context) {
    private val connectivityManager =
        context.applicationContext.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
    private var previousLatencyMs: Int? = null
    private val latencyHistory = ArrayDeque<Int>(JITTER_WINDOW_SIZE)

    data class NetworkSample(
        val latencyMs: Int?,
        val jitterMs: Int?
    )

    fun sampleLatencyMs(timeoutMs: Int = 1_200): Int? {
        return sampleNetworkStats(timeoutMs).latencyMs
    }

    fun sampleNetworkStats(timeoutMs: Int = 1_200): NetworkSample {
        if (!hasInternetConnectivity()) {
            previousLatencyMs = null
            latencyHistory.clear()
            return NetworkSample(latencyMs = null, jitterMs = null)
        }

        val latency = measureLatencyViaIcmp(timeoutMs) ?: measureLatencyViaSocket(timeoutMs)
        if (latency != null) {
            if (latencyHistory.size >= JITTER_WINDOW_SIZE) {
                latencyHistory.removeFirst()
            }
            latencyHistory.addLast(latency)
        }

        val jitter = calculateRollingJitterMs(latencyHistory)

        previousLatencyMs = latency
        return NetworkSample(latencyMs = latency, jitterMs = jitter)
    }

    private fun calculateRollingJitterMs(samples: ArrayDeque<Int>): Int? {
        if (samples.size < 2) {
            return null
        }

        var totalDelta = 0
        var pairCount = 0
        var previous: Int? = null
        for (value in samples) {
            if (previous != null) {
                totalDelta += abs(value - previous)
                pairCount++
            }
            previous = value
        }

        if (pairCount == 0) {
            return null
        }

        return (totalDelta.toDouble() / pairCount.toDouble()).toInt().coerceAtLeast(0)
    }

    private fun measureLatencyViaIcmp(timeoutMs: Int): Int? {
        val deadlineSeconds = (timeoutMs / 1_000).coerceAtLeast(1)

        for (host in probeHosts) {
            val result = runCatching {
                val process = ProcessBuilder(
                    "ping",
                    "-c",
                    "1",
                    "-W",
                    deadlineSeconds.toString(),
                    host
                )
                    .redirectErrorStream(true)
                    .start()

                val output = process.inputStream.bufferedReader().use { it.readText() }
                val exitCode = process.waitFor()
                if (exitCode != 0) {
                    return@runCatching null
                }

                parsePingTimeMs(output)
            }.getOrNull()

            if (result != null) {
                return result
            }
        }

        return null
    }

    private fun measureLatencyViaSocket(timeoutMs: Int): Int? {
        for (host in probeHosts) {
            val latency = runCatching {
                Socket().use { socket ->
                    val startNanos = System.nanoTime()
                    socket.connect(InetSocketAddress(host, 53), timeoutMs)
                    val elapsedMs = (System.nanoTime() - startNanos) / NANOS_PER_MILLI
                    elapsedMs.toInt().coerceAtLeast(1)
                }
            }.getOrNull()

            if (latency != null) {
                return latency
            }
        }

        return null
    }

    private fun parsePingTimeMs(output: String): Int? {
        val regex = Regex("time[=<]\\s*([0-9]+(?:\\.[0-9]+)?)")
        val millis = regex.find(output)
            ?.groupValues
            ?.getOrNull(1)
            ?.toDoubleOrNull()
            ?: return null

        return millis.toInt().coerceAtLeast(1)
    }

    private fun hasInternetConnectivity(): Boolean {
        val activeNetwork = connectivityManager.activeNetwork ?: return false
        val capabilities = connectivityManager.getNetworkCapabilities(activeNetwork) ?: return false
        return capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    private companion object {
        const val NANOS_PER_MILLI = 1_000_000L
        const val JITTER_WINDOW_SIZE = 8
        val probeHosts = listOf("1.1.1.1", "8.8.8.8", "9.9.9.9")
    }
}
