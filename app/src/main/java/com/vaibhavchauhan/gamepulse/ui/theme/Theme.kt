package com.vaibhavchauhan.gamepulse.ui.theme

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext

private val DarkColorScheme = darkColorScheme(
    primary = KineticPrimary,
    onPrimary = KineticOnPrimary,
    primaryContainer = KineticPrimaryContainer,
    secondary = KineticSecondary,
    onSecondary = KineticOnSecondary,
    tertiary = KineticTertiary,
    onTertiary = KineticOnTertiary,
    background = KineticBackground,
    surface = KineticSurface,
    surfaceVariant = KineticSurfaceVariant,
    onSurface = KineticOnSurface,
    onSurfaceVariant = KineticOnSurfaceVariant,
    error = KineticError,
    onBackground = KineticOnSurface,
    outlineVariant = KineticOutlineVariant
)

@Composable
fun GamePulseTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    // Dynamic color is available on Android 12+
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }

        else -> DarkColorScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}