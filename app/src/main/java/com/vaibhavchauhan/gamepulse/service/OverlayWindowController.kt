package com.vaibhavchauhan.gamepulse.service

import android.content.Context
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Looper
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.TextView
import com.vaibhavchauhan.gamepulse.model.OverlayColorEngine
import com.vaibhavchauhan.gamepulse.model.OverlayDensity
import com.vaibhavchauhan.gamepulse.model.OverlayLayout
import com.vaibhavchauhan.gamepulse.model.OverlayMetric
import com.vaibhavchauhan.gamepulse.monitor.PerformanceSnapshot

class OverlayWindowController(context: Context) {
    private val appContext = context.applicationContext
    private val windowManager = appContext.getSystemService(Context.WINDOW_SERVICE) as WindowManager

    private var overlayTextView: TextView? = null
    private var layoutParams: WindowManager.LayoutParams? = null
    private var overlayDensity: OverlayDensity = OverlayDensity.MEDIUM
    private var overlayLayout: OverlayLayout = OverlayLayout.HORIZONTAL
    private var overlayColorEngine: OverlayColorEngine = OverlayColorEngine.NEON_GREEN
    private var overlayOpacity: Float = 0.9f
    private var lastRenderedSnapshot: PerformanceSnapshot? = null
    private var lastRenderedMetrics: Set<OverlayMetric> = emptySet()
    private var lastRenderedLayout: OverlayLayout = OverlayLayout.HORIZONTAL

    fun show() {
        if (overlayTextView != null) return

        val params = createLayoutParams()
        val textView = createOverlayView(params)
        applyVisualStyle(textView)

        windowManager.addView(textView, params)
        overlayTextView = textView
        layoutParams = params
    }

    fun applyConfig(
        density: OverlayDensity,
        layout: OverlayLayout,
        colorEngine: OverlayColorEngine,
        opacity: Float
    ) {
        overlayDensity = density
        overlayLayout = layout
        overlayColorEngine = colorEngine
        overlayOpacity = opacity.coerceIn(0.3f, 1f)
        overlayTextView?.let { applyVisualStyle(it) }
    }

    fun update(snapshot: PerformanceSnapshot, selectedMetrics: Set<OverlayMetric>) {
        val view = overlayTextView ?: return

        if (!shouldRender(snapshot, selectedMetrics)) {
            return
        }

        val formatted = OverlayTextFormatter.format(snapshot, selectedMetrics, overlayLayout)

        if (Looper.myLooper() == Looper.getMainLooper()) {
            if (view.text.toString() != formatted) {
                view.text = formatted
            }
            cacheRenderState(snapshot, selectedMetrics)
        } else {
            view.post {
                if (overlayTextView === view) {
                    if (view.text.toString() != formatted) {
                        view.text = formatted
                    }
                    cacheRenderState(snapshot, selectedMetrics)
                }
            }
        }
    }

    fun hide() {
        val view = overlayTextView ?: return
        windowManager.removeView(view)
        overlayTextView = null
        layoutParams = null
    }

    private fun createOverlayView(params: WindowManager.LayoutParams): TextView {
        val textView = TextView(appContext).apply {
            text = "GamePulse starting..."
            setTextColor(Color.WHITE)
            typeface = Typeface.MONOSPACE
            setLineSpacing(0f, 1.08f)
            alpha = 0.96f
        }

        var startX = 0
        var startY = 0
        var touchStartX = 0f
        var touchStartY = 0f

        textView.setOnTouchListener { _: View, event: MotionEvent ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    startX = params.x
                    startY = params.y
                    touchStartX = event.rawX
                    touchStartY = event.rawY
                    true
                }

                MotionEvent.ACTION_MOVE -> {
                    params.x = startX + (event.rawX - touchStartX).toInt()
                    params.y = startY + (event.rawY - touchStartY).toInt()
                    windowManager.updateViewLayout(textView, params)
                    true
                }

                else -> false
            }
        }

        return textView
    }

    private fun applyVisualStyle(textView: TextView) {
        val density = overlayDensity
        val (textSizeSp, horizontalPadding, verticalPadding, cornerRadiusPx, strokePx) = when (density) {
            OverlayDensity.SMALL -> DensityStyle(12f, 20, 14, 16f, 2)
            OverlayDensity.MEDIUM -> DensityStyle(14f, 28, 20, 20f, 2)
            OverlayDensity.LARGE -> DensityStyle(16f, 36, 26, 24f, 3)
        }

        val alphaInt = (overlayOpacity * 255f).toInt().coerceIn(60, 255)
        val backgroundColor = Color.argb(alphaInt, 10, 10, 10)

        val background = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = cornerRadiusPx
            setColor(backgroundColor)
            setStroke(strokePx, overlayColorEngine.strokeColorArgb)
        }

        textView.textSize = textSizeSp
        textView.setPadding(horizontalPadding, verticalPadding, horizontalPadding, verticalPadding)
        textView.background = background
        textView.setTextColor(overlayColorEngine.textColorArgb)
        textView.alpha = overlayOpacity
    }

    private data class DensityStyle(
        val textSizeSp: Float,
        val horizontalPadding: Int,
        val verticalPadding: Int,
        val cornerRadiusPx: Float,
        val strokePx: Int
    )

    private fun shouldRender(snapshot: PerformanceSnapshot, selectedMetrics: Set<OverlayMetric>): Boolean {
        val previous = lastRenderedSnapshot ?: return true
        if (selectedMetrics != lastRenderedMetrics || overlayLayout != lastRenderedLayout) {
            return true
        }

        if (OverlayMetric.FPS in selectedMetrics && changedBy(snapshot.fps, previous.fps, FPS_DELTA_THRESHOLD)) {
            return true
        }

        if (OverlayMetric.CPU in selectedMetrics) {
            if (changedBy(snapshot.cpuUsagePercent, previous.cpuUsagePercent, CPU_DELTA_THRESHOLD)) {
                return true
            }
            if (changedBy(snapshot.appCpuUsagePercent, previous.appCpuUsagePercent, CPU_DELTA_THRESHOLD)) {
                return true
            }
            if (changedBy(snapshot.gpuUsagePercent, previous.gpuUsagePercent, CPU_DELTA_THRESHOLD)) {
                return true
            }
        }

        if (OverlayMetric.TEMPERATURE in selectedMetrics) {
            if (changedBy(snapshot.cpuTempC, previous.cpuTempC, TEMP_DELTA_THRESHOLD_C)) {
                return true
            }
            if (changedBy(snapshot.gpuTempC, previous.gpuTempC, TEMP_DELTA_THRESHOLD_C)) {
                return true
            }
            if (changedBy(snapshot.batteryTempC, previous.batteryTempC, TEMP_DELTA_THRESHOLD_C)) {
                return true
            }
        }

        if (OverlayMetric.BATTERY in selectedMetrics) {
            if (changedBy(snapshot.batteryLevelPercent, previous.batteryLevelPercent, BATTERY_DELTA_THRESHOLD)) {
                return true
            }
            if (changedBy(snapshot.batteryCurrentMa, previous.batteryCurrentMa, CURRENT_DELTA_THRESHOLD_MA)) {
                return true
            }
        }

        if (OverlayMetric.RAM in selectedMetrics) {
            if (changedBy(snapshot.ramUsedMb, previous.ramUsedMb, RAM_DELTA_THRESHOLD_MB)) {
                return true
            }
        }

        if (OverlayMetric.CHARGING in selectedMetrics && snapshot.isCharging != previous.isCharging) {
            return true
        }

        return false
    }

    private fun cacheRenderState(snapshot: PerformanceSnapshot, selectedMetrics: Set<OverlayMetric>) {
        lastRenderedSnapshot = snapshot
        lastRenderedMetrics = selectedMetrics
        lastRenderedLayout = overlayLayout
    }

    private fun changedBy(current: Int?, previous: Int?, threshold: Int): Boolean {
        if (current == null || previous == null) {
            return current != previous
        }
        return kotlin.math.abs(current - previous) >= threshold
    }

    private fun changedBy(current: Long, previous: Long, threshold: Long): Boolean {
        return kotlin.math.abs(current - previous) >= threshold
    }

    private fun changedBy(current: Float?, previous: Float?, threshold: Float): Boolean {
        if (current == null || previous == null) {
            return current != previous
        }
        return kotlin.math.abs(current - previous) >= threshold
    }

    private fun createLayoutParams(): WindowManager.LayoutParams {
        return WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            } else {
                @Suppress("DEPRECATION")
                WindowManager.LayoutParams.TYPE_PHONE
            },
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = 32
            y = 170
        }
    }

    private companion object {
        private const val FPS_DELTA_THRESHOLD = 0.1f
        private const val CPU_DELTA_THRESHOLD = 2
        private const val TEMP_DELTA_THRESHOLD_C = 0.5f
        private const val BATTERY_DELTA_THRESHOLD = 1
        private const val CURRENT_DELTA_THRESHOLD_MA = 75
        private const val RAM_DELTA_THRESHOLD_MB = 32L
    }
}

