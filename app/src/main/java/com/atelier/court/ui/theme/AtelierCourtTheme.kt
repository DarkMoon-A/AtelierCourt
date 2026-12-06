package com.atelier.court.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.atelier.court.R

private val SurfacePaper = Color.White
private val SurfaceStone = Color(0xFFEFECE6)
private val BorderHairline = Color(0xFFE4E1DA)
private val InkSecondary = Color(0xFF6D7078)
private val AccentOrangeTint = Color(0xFFFCECE6)

private val launchTypography = Typography(
    displaySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 36.sp,
        lineHeight = 42.sp,
        letterSpacing = 0.8.sp,
        fontFeatureSettings = "tnum",
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontSize = 16.sp,
        lineHeight = 24.sp,
        fontFeatureSettings = "tnum",
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontSize = 14.sp,
        lineHeight = 22.sp,
        fontFeatureSettings = "tnum",
    ),
    labelLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        fontFeatureSettings = "tnum",
    ),
)

@Composable
fun AtelierCourtTheme(content: @Composable () -> Unit) {
    val canvas = colorResource(R.color.canvas_gallery)
    val ink = colorResource(R.color.ink_primary)
    val accent = colorResource(R.color.accent_court_orange)
    MaterialTheme(
        colorScheme = lightColorScheme(
            primary = accent,
            onPrimary = ink,
            primaryContainer = AccentOrangeTint,
            onPrimaryContainer = ink,
            inversePrimary = AccentOrangeTint,
            secondary = InkSecondary,
            onSecondary = SurfacePaper,
            secondaryContainer = SurfaceStone,
            onSecondaryContainer = ink,
            tertiary = InkSecondary,
            onTertiary = SurfacePaper,
            tertiaryContainer = SurfaceStone,
            onTertiaryContainer = ink,
            background = canvas,
            onBackground = ink,
            surface = SurfacePaper,
            onSurface = ink,
            surfaceVariant = SurfaceStone,
            onSurfaceVariant = InkSecondary,
            surfaceTint = accent,
            inverseSurface = ink,
            inverseOnSurface = canvas,
            outline = InkSecondary,
            outlineVariant = BorderHairline,
            surfaceContainerLowest = SurfacePaper,
            surfaceContainerLow = canvas,
            surfaceContainer = canvas,
            surfaceContainerHigh = SurfaceStone,
            surfaceContainerHighest = SurfaceStone,
            surfaceBright = SurfacePaper,
            surfaceDim = SurfaceStone,
        ),
        typography = launchTypography,
        content = content,
    )
}
