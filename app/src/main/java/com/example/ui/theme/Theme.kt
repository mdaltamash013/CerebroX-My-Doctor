package com.example.ui.theme

import android.app.Activity
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

data class LiquidGlassConfig(
    val isDark: Boolean = false,
    val enableGlassBlur: Boolean = true
)

val LocalLiquidGlassConfig = staticCompositionLocalOf { LiquidGlassConfig() }

private val MyDoctorLightScheme = lightColorScheme(
    primary = BrandIndigo,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE6E4FF),
    onPrimaryContainer = Color(0xFF1A1662),
    secondary = BrandViolet,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFF3E4FF),
    onSecondaryContainer = Color(0xFF330F57),
    tertiary = SeverityLowGreen,
    onTertiary = Color.White,
    tertiaryContainer = SeverityLowLightBg,
    onTertiaryContainer = Color(0xFF14351C),
    error = SeverityEmergencyRed,
    onError = Color.White,
    errorContainer = SeverityEmergencyLightBg,
    onErrorContainer = Color(0xFF5D1313),
    background = LightAuroraCanvas,
    onBackground = LightInkPrimary,
    surface = Color(0xFFF6F5FF),
    onSurface = LightInkPrimary,
    surfaceVariant = Color(0xFFEAE7FA),
    onSurfaceVariant = LightInkSecondary,
    outline = Color(0xFF8380A6),
    outlineVariant = Color(0xFFD5D2EA)
)

private val MyDoctorDarkScheme = darkColorScheme(
    primary = Color(0xFF9C9BFF),
    onPrimary = Color(0xFF13114D),
    primaryContainer = Color(0xFF2B287C),
    onPrimaryContainer = Color(0xFFE8E6FF),
    secondary = Color(0xFFD8A8FF),
    onSecondary = Color(0xFF3A0F63),
    secondaryContainer = Color(0xFF4B2175),
    onSecondaryContainer = Color(0xFFF5E6FF),
    tertiary = Color(0xFF88D99A),
    onTertiary = Color(0xFF0E3418),
    tertiaryContainer = SeverityLowDarkBg,
    onTertiaryContainer = Color(0xFFC8F4D0),
    error = Color(0xFFFF8F8F),
    onError = Color(0xFF550E10),
    errorContainer = SeverityEmergencyDarkBg,
    onErrorContainer = Color(0xFFFFDAD9),
    background = DarkNavyCanvas,
    onBackground = DarkInkPrimary,
    surface = Color(0xFF151332),
    onSurface = DarkInkPrimary,
    surfaceVariant = Color(0xFF23204C),
    onSurfaceVariant = DarkInkSecondary,
    outline = Color(0xFF7B77A8),
    outlineVariant = Color(0xFF343066)
)

@Composable
fun MyDoctorTheme(
    darkTheme: Boolean,
    isHindi: Boolean,
    enableGlassBlur: Boolean,
    content: @Composable () -> Unit
) {
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                WindowCompat.getInsetsController(window, view).apply {
                    isAppearanceLightStatusBars = !darkTheme
                    isAppearanceLightNavigationBars = !darkTheme
                }
            }
        }
    }

    CompositionLocalProvider(
        LocalLiquidGlassConfig provides LiquidGlassConfig(
            isDark = darkTheme,
            enableGlassBlur = enableGlassBlur
        )
    ) {
        MaterialTheme(
            colorScheme = if (darkTheme) MyDoctorDarkScheme else MyDoctorLightScheme,
            typography = appTypographyForLanguage(isHindi),
            content = content
        )
    }
}
