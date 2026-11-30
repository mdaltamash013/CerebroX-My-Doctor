package com.example.ui.theme

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

// Aurora Canvas Tokens
val LightAuroraCanvas = Color(0xFFF1EFFF)
val DarkNavyCanvas = Color(0xFF0F0E24)

// Light Ambient Blobs
val LightBlobIndigo = Color(0xFF6366F1)
val LightBlobPink = Color(0xFFF472B6)
val LightBlobSky = Color(0xFF60A5FA)
val LightBlobViolet = Color(0xFFA855F7)

// Dark Jewel-Toned Ambient Blobs
val DarkBlobIndigo = Color(0xFF4338CA)
val DarkBlobMagenta = Color(0xFFBE185D)
val DarkBlobCobalt = Color(0xFF1D4ED8)
val DarkBlobViolet = Color(0xFF7E22CE)

// Brand & SOS Gradients
val BrandIndigo = Color(0xFF5B5BF0)
val BrandViolet = Color(0xFFA855F7)
val SosAmber = Color(0xFFFF9A00)
val SosOrange = Color(0xFFFF5A00)

val BrandPrimaryGradient = Brush.linearGradient(listOf(BrandIndigo, BrandViolet))
val EmergencySosGradient = Brush.linearGradient(listOf(SosAmber, SosOrange))

// Preserved Clinical Severity Tokens
val SeverityEmergencyRed = Color(0xFFB53434)
val SeverityEmergencyLightBg = Color(0xFFFDECEC)
val SeverityEmergencyDarkBg = Color(0xFF3B1518)

val SeverityModerateAmber = Color(0xFFC47320)
val SeverityModerateLightBg = Color(0xFFFEF4E6)
val SeverityModerateDarkBg = Color(0xFF3A2510)

val SeverityLowGreen = Color(0xFF3E6D48)
val SeverityLowLightBg = Color(0xFFECF7EE)
val SeverityLowDarkBg = Color(0xFF142F1C)

// WCAG AA Contrast Text & Surface Roles
val LightInkPrimary = Color(0xFF14132A)
val LightInkSecondary = Color(0xFF4A4968)
val DarkInkPrimary = Color(0xFFF4F3FF)
val DarkInkSecondary = Color(0xFFC2C0E0)
