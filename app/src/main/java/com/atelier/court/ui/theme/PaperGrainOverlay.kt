package com.atelier.court.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.PointMode
import androidx.compose.ui.graphics.StrokeCap
import kotlin.math.ceil
import kotlin.random.Random

@Composable
fun PaperCanvasSurface(
    modifier: Modifier = Modifier,
    grainAlpha: Float = 0.02f,
    content: @Composable BoxScope.() -> Unit,
) {
    Box(modifier.background(AtelierTheme.colors.canvas)) {
        if (clampPaperGrainAlpha(grainAlpha) > 0f) {
            WashiPaperGrainOverlay(Modifier.matchParentSize(), grainAlpha)
        }
        content()
    }
}

@Composable
fun WashiPaperGrainOverlay(modifier: Modifier = Modifier, alpha: Float = 0.02f) {
    val opacity = clampPaperGrainAlpha(alpha)
    if (opacity == 0f) return
    val colors = AtelierTheme.colors
    Box(modifier.drawWithCache {
        val spacing = (2.3f * density).coerceAtLeast(1f)
        val dotWidth = (0.85f * density).coerceAtLeast(1f)
        val random = Random(323)
        val columns = ceil(size.width / spacing).toInt()
        val rows = ceil(size.height / spacing).toInt()
        val dark = ArrayList<Offset>()
        val light = ArrayList<Offset>()
        for (y in 0 until rows) for (x in 0 until columns) {
            val point = Offset((x + random.nextFloat()) * spacing, (y + random.nextFloat()) * spacing)
            if (random.nextBoolean()) dark.add(point) else light.add(point)
        }
        onDrawBehind {
            drawPoints(dark, PointMode.Points, colors.ink, dotWidth, StrokeCap.Round, alpha = opacity)
            drawPoints(light, PointMode.Points, colors.paper, dotWidth, StrokeCap.Round, alpha = opacity)
        }
    })
}
