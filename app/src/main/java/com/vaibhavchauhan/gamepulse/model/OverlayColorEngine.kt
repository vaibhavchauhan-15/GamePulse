package com.vaibhavchauhan.gamepulse.model

enum class OverlayColorEngine(
    val title: String,
    val textColorArgb: Int,
    val strokeColorArgb: Int
) {
    NEON_GREEN(
        title = "Neon Green",
        textColorArgb = 0xFFFFFFFF.toInt(),
        strokeColorArgb = 0xFF7DFF65.toInt()
    ),
    ELECTRIC_BLUE(
        title = "Electric Blue",
        textColorArgb = 0xFFEFF9FF.toInt(),
        strokeColorArgb = 0xFF22D3EE.toInt()
    ),
    RGB_GRADIENT(
        title = "RGB Gradient",
        textColorArgb = 0xFFECFEFF.toInt(),
        strokeColorArgb = 0xFF6DE7E8.toInt()
    )
}
