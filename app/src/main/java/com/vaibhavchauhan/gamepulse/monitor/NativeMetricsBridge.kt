package com.vaibhavchauhan.gamepulse.monitor

data class NativeCollectorSample(
    val systemCpuPercent: Int?,
    val appCpuPercent: Int?,
    val cpuTempC: Float?
)

class NativeMetricsBridge {
    fun sample(): NativeCollectorSample? {
        if (!isAvailable) {
            return null
        }

        return runCatching {
            nativeSampleMetrics()
        }.getOrNull()
    }

    private external fun nativeSampleMetrics(): NativeCollectorSample?

    private companion object {
        private const val LIB_NAME = "gamepulse_native"

        val isAvailable: Boolean by lazy {
            runCatching {
                System.loadLibrary(LIB_NAME)
            }.isSuccess
        }
    }
}
