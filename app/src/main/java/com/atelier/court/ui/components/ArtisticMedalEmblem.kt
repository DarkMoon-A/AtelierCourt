package com.atelier.court.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.withTransform
import com.atelier.court.data.local.MedalEmblem
import com.atelier.court.ui.theme.AtelierTheme
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun ArtisticMedalEmblem(
    emblem: MedalEmblem,
    unlocked: Boolean,
    modifier: Modifier = Modifier,
) {
    val colors = AtelierTheme.colors
    val sweep = remember(emblem) { Animatable(1f) }
    LaunchedEffect(emblem, unlocked) {
        sweep.snapTo(if (unlocked) 0f else 1f)
        if (unlocked) sweep.animateTo(1f, tween(720, easing = FastOutSlowInEasing))
    }
    Canvas(modifier.aspectRatio(1f)) {
        val unit = size.minDimension / 100f
        if (unit <= 0f) return@Canvas
        withTransform({
            translate((size.width - unit * 100f) / 2f, (size.height - unit * 100f) / 2f)
            scale(unit, unit, Offset.Zero)
        }) {
            val hub = Offset(50f, 50f)
            val key = if (unlocked) colors.orange else colors.tertiaryInk
            val gold = if (unlocked) colors.ochre else colors.tertiaryInk.copy(alpha = 0.69f)
            val rim = if (unlocked) colors.ochre.copy(alpha = 0.75f) else colors.border
            drawCircle(if (unlocked) colors.paper else colors.stone, 47f, hub)
            drawCircle(rim, 47f, hub, style = Stroke(0.85f))
            drawCircle(rim, 43f, hub, style = Stroke(0.55f))
            drawCircle(rim.copy(alpha = 0.55f), 39.5f, hub, style = Stroke(0.5f))
            drawCircle(if (unlocked) colors.orangeTint else colors.border.copy(alpha = 0.35f), 32f, hub)
            drawEmblem(emblem, key, gold)
            val progress = sweep.value
            if (unlocked && progress in 0.001f..0.999f) {
                val center = -42f + 184f * progress
                val clip = Path().apply { addOval(androidx.compose.ui.geometry.Rect(3f, 3f, 97f, 97f)) }
                clipPath(clip) {
                    drawRect(Brush.linearGradient(
                        listOf(Color.Transparent, colors.paper.copy(alpha = 0.62f), Color.Transparent),
                        start = Offset(center - 20f, center - 20f),
                        end = Offset(center + 20f, center + 20f),
                    ), size = Size(100f, 100f))
                }
            }
        }
    }
}

private fun DrawScope.drawEmblem(emblem: MedalEmblem, ink: Color, gold: Color) {
    val center = Offset(50f, 50f)
    val fine = Stroke(1.2f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    val bold = Stroke(2.4f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    fun line(color: Color, vararg points: Float, closed: Boolean = false, heavy: Boolean = false) {
        val path = Path().apply {
            moveTo(points[0], points[1])
            for (index in 2 until points.size step 2) lineTo(points[index], points[index + 1])
            if (closed) close()
        }
        drawPath(path, color, style = if (heavy) bold else fine)
    }
    fun ring(color: Color, radius: Float, x: Float = 50f, y: Float = 50f) {
        drawCircle(color, radius, Offset(x, y), style = fine)
    }

    when (emblem) {
        MedalEmblem.DOT -> {
            ring(gold, 22f)
            ring(ink, 14f)
            drawCircle(ink, 5.5f, center)
            line(gold, 50f, 23f, 50f, 36f)
            line(gold, 50f, 64f, 50f, 77f)
        }
        MedalEmblem.FRACTURE -> {
            line(gold, 31f, 29f, 65f, 29f, 69f, 70f, 32f, 70f, closed = true)
            line(ink, 63f, 24f, 43f, 48f, 56f, 49f, 38f, 76f, heavy = true)
            line(gold, 28f, 58f, 43f, 58f)
            line(gold, 56f, 40f, 73f, 40f)
        }
        MedalEmblem.GRID -> {
            for (i in 0..4) {
                val p = 28f + i * 11f
                line(gold, 28f, p, 72f, p)
                line(gold, p, 28f, p, 72f)
            }
            line(ink, 28f, 61f, 39f, 50f, 50f, 61f, 72f, 39f, heavy = true)
        }
        MedalEmblem.RINGS -> {
            ring(ink, 14f, 44f, 43f)
            ring(gold, 14f, 57f, 43f)
            ring(gold, 14f, 44f, 57f)
            ring(ink, 14f, 57f, 57f)
        }
        MedalEmblem.COMPASS -> {
            ring(gold, 23f)
            line(ink, 50f, 24f, 56f, 44f, 74f, 50f, 56f, 56f, 50f, 76f, 44f, 56f,
                26f, 50f, 44f, 44f, closed = true)
            line(gold, 50f, 24f, 50f, 76f)
            drawCircle(ink, 2.4f, center)
        }
        MedalEmblem.SWITCH -> {
            line(ink, 27f, 43f, 68f, 43f, 57f, 32f, heavy = true)
            line(ink, 57f, 54f, 68f, 43f, heavy = true)
            line(gold, 73f, 57f, 32f, 57f, 43f, 46f, heavy = true)
            line(gold, 43f, 68f, 32f, 57f, heavy = true)
        }
        MedalEmblem.STONE -> {
            line(gold, 24f, 65f, 38f, 37f, 62f, 37f, 76f, 65f, closed = true, heavy = true)
            line(ink, 37f, 65f, 44f, 46f, 56f, 46f, 63f, 65f)
            line(ink, 30f, 54f, 70f, 54f)
            line(gold, 49f, 27f, 56f, 27f)
        }
        MedalEmblem.COURT -> {
            drawRect(gold, Offset(25f, 34f), Size(50f, 32f), style = fine)
            line(ink, 50f, 34f, 50f, 66f)
            ring(ink, 9f)
            drawArc(gold, -90f, 180f, false, Offset(15f, 40f), Size(20f, 20f), style = fine)
            drawArc(gold, 90f, 180f, false, Offset(65f, 40f), Size(20f, 20f), style = fine)
        }
        MedalEmblem.SPIRAL -> {
            val spiral = Path()
            for (i in 0..120) {
                val angle = i * PI / 28
                val radius = 1f + i * 0.21f
                val x = 50f + cos(angle).toFloat() * radius
                val y = 50f + sin(angle).toFloat() * radius
                if (i == 0) spiral.moveTo(x, y) else spiral.lineTo(x, y)
            }
            drawPath(spiral, ink, style = fine)
            ring(gold, 27f)
            drawCircle(gold, 1.75f, center)
        }
        MedalEmblem.DECAGON -> {
            for ((radius, color) in listOf(26f to ink, 17f to gold)) {
                val polygon = Path().apply {
                    for (i in 0..9) {
                        val angle = (i / 5.0 - 0.5) * PI
                        val x = 50f + cos(angle).toFloat() * radius
                        val y = 50f + sin(angle).toFloat() * radius
                        if (i == 0) moveTo(x, y) else lineTo(x, y)
                    }
                    close()
                }
                drawPath(polygon, color, style = fine)
            }
            line(ink, 43f, 57f, 57f, 43f, heavy = true)
        }
        MedalEmblem.ARCH -> {
            for ((radius, color) in listOf(20f to ink, 13f to gold, 6f to ink)) {
                drawArc(color, 180f, 180f, false, Offset(50f - radius, 50f - radius), Size(radius * 2f, radius * 2f), style = fine)
                line(color, 50f - radius, 50f, 50f - radius, 70f)
                line(color, 50f + radius, 50f, 50f + radius, 70f)
            }
            line(gold, 25f, 70f, 75f, 70f)
        }
        MedalEmblem.CROWN -> {
            line(ink, 27f, 42f, 39f, 49f, 50f, 31f, 61f, 49f, 73f, 42f, 67f, 65f, 33f, 65f, closed = true, heavy = true)
            line(gold, 34f, 70f, 66f, 70f, heavy = true)
            for (x in listOf(38f, 50f, 62f)) drawCircle(gold, 2f, Offset(x, 57f))
        }
    }
}
