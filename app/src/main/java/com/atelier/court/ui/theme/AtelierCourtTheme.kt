package com.atelier.court.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.Font
import com.atelier.court.R
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

val CanvasGallery = Color(0xFFF7F6F2)
val SurfacePaper = Color(0xFFFFFFFF)
val SurfaceStone = Color(0xFFEFECE6)
val BorderHairline = Color(0xFFE4E1DA)
val InkPrimary = Color(0xFF141518)
val InkSecondary = Color(0xFF6D7078)
val InkTertiary = Color(0xFFA1A4AC)
val AccentCourtOrange = Color(0xFFE84E1B)
val AccentOrangeTint = Color(0xFFFCECE6)
val SemanticSage = Color(0xFF2E7D6B)
val SemanticOchre = Color(0xFFB4691E)
val PhaseSlateBlue = Color(0xFF3B6B8C)

class AtelierColors internal constructor() {
    val canvas = CanvasGallery
    val paper = SurfacePaper
    val stone = SurfaceStone
    val border = BorderHairline
    val ink = InkPrimary
    val secondaryInk = InkSecondary
    val tertiaryInk = InkTertiary
    val orange = AccentCourtOrange
    val orangeTint = AccentOrangeTint
    val sage = SemanticSage
    val ochre = SemanticOchre
    val slate = PhaseSlateBlue
    val arena = Color(0xFF0B0C0F)
}

private val tabular = TextStyle(fontFamily = FontFamily.SansSerif, fontFeatureSettings = "tnum")

private val barlow = FontFamily(
    Font(R.font.barlow_condensed_semibold, FontWeight.SemiBold),
    Font(R.font.barlow_condensed_bold, FontWeight.Bold),
    Font(R.font.barlow_condensed_black, FontWeight.Black),
)
private val editorial = FontFamily(
    Font(R.font.fz_xiaobiaosong, FontWeight.Normal),
    Font(R.font.fz_cuheisong, FontWeight.Bold),
)

class AtelierTypography internal constructor() {
    val display = tabular.copy(fontFamily = barlow, fontSize = 38.sp, lineHeight = 43.sp, fontWeight = FontWeight.Black, letterSpacing = (-1).sp)
    val heading = tabular.copy(fontSize = 24.sp, lineHeight = 30.sp, fontWeight = FontWeight.SemiBold)
    val editorialHeading = heading.copy(fontFamily = editorial, fontWeight = FontWeight.Bold, fontSize = 28.sp, lineHeight = 34.sp)
    val body = tabular.copy(fontSize = 14.sp, lineHeight = 21.sp)
    val label = tabular.copy(fontSize = 13.sp, lineHeight = 18.sp, fontWeight = FontWeight.Medium)
    val eyebrow = tabular.copy(fontFamily = barlow, fontWeight = FontWeight.SemiBold, fontSize = 10.sp, lineHeight = 15.sp, letterSpacing = 1.4.sp)
    val number = tabular.copy(fontFamily = barlow, fontSize = 32.sp, lineHeight = 38.sp, fontWeight = FontWeight.Bold)
    val timer = number.copy(fontSize = 42.sp, lineHeight = 46.sp)
}

class AtelierShapes internal constructor() {
    val card = RoundedCornerShape(20.dp)
    val control = RoundedCornerShape(12.dp)
    val capsule = RoundedCornerShape(999.dp)
}

class AtelierSpacing internal constructor() {
    val page = 20.dp
    val section = 24.dp
    val card = 18.dp
    val gap = 8.dp
    val hairline = 0.8.dp
    val touch = 48.dp
}

private val colors = AtelierColors()
private val typography = AtelierTypography()
private val shapes = AtelierShapes()
private val spacing = AtelierSpacing()
private val LocalColors = staticCompositionLocalOf { colors }
private val LocalTypography = staticCompositionLocalOf { typography }
private val LocalShapes = staticCompositionLocalOf { shapes }
private val LocalSpacing = staticCompositionLocalOf { spacing }

object AtelierTheme {
    val colors: AtelierColors @Composable get() = LocalColors.current
    val typography: AtelierTypography @Composable get() = LocalTypography.current
    val shapes: AtelierShapes @Composable get() = LocalShapes.current
    val spacing: AtelierSpacing @Composable get() = LocalSpacing.current
}

private val galleryScheme = lightColorScheme(
    primary = AccentCourtOrange, onPrimary = SurfacePaper,
    primaryContainer = AccentOrangeTint, onPrimaryContainer = InkPrimary,
    secondary = InkSecondary, onSecondary = SurfacePaper,
    secondaryContainer = SurfaceStone, onSecondaryContainer = InkPrimary,
    tertiary = SemanticSage, onTertiary = SurfacePaper,
    tertiaryContainer = SurfaceStone, onTertiaryContainer = InkPrimary,
    background = CanvasGallery, onBackground = InkPrimary,
    surface = SurfacePaper, onSurface = InkPrimary,
    surfaceVariant = SurfaceStone, onSurfaceVariant = InkSecondary,
    surfaceTint = AccentCourtOrange, inverseSurface = InkPrimary,
    inverseOnSurface = CanvasGallery, inversePrimary = AccentOrangeTint,
    error = SemanticOchre, onError = SurfacePaper,
    errorContainer = AccentOrangeTint, onErrorContainer = InkPrimary,
    outline = InkSecondary, outlineVariant = BorderHairline, scrim = InkPrimary,
    surfaceBright = SurfacePaper, surfaceDim = SurfaceStone,
    surfaceContainerLowest = SurfacePaper, surfaceContainerLow = CanvasGallery,
    surfaceContainer = CanvasGallery, surfaceContainerHigh = SurfaceStone, surfaceContainerHighest = SurfaceStone,
)

@Composable
fun AtelierCourtTheme(content: @Composable () -> Unit) {
    CompositionLocalProvider(
        LocalColors provides colors, LocalTypography provides typography,
        LocalShapes provides shapes, LocalSpacing provides spacing,
    ) {
        val type = AtelierTheme.typography
        val form = AtelierTheme.shapes
        MaterialTheme(
            colorScheme = galleryScheme,
            typography = Typography(
                displayLarge = type.display, displayMedium = type.display, displaySmall = type.display,
                headlineLarge = type.heading, headlineMedium = type.heading, headlineSmall = type.heading,
                titleLarge = type.heading, titleMedium = type.body, titleSmall = type.label,
                bodyLarge = type.body, bodyMedium = type.body, bodySmall = type.label,
                labelLarge = type.label, labelMedium = type.label, labelSmall = type.eyebrow,
            ),
            shapes = Shapes(extraSmall = form.control, small = form.control, medium = form.card,
                large = form.card, extraLarge = form.card),
            content = content,
        )
    }
}
