package com.vaibhavchauhan.gamepulse.model

enum class OverlayMetric(
    val title: String,
    val overlayLabel: String
) {
    FPS(title = "FPS", overlayLabel = "FPS"),
    CPU(title = "CPU", overlayLabel = "CPU"),
    RAM(title = "RAM", overlayLabel = "RAM"),
    BATTERY(title = "Battery", overlayLabel = "BAT"),
    TEMPERATURE(title = "Temperature", overlayLabel = "TMP"),
    CHARGING(title = "Charging", overlayLabel = "CHG");

    companion object {
        val defaultSelection: Set<OverlayMetric> = entries.toSet()
    }
}
