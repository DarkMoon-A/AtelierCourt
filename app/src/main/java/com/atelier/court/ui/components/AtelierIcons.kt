package com.atelier.court.ui.components

import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathBuilder
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp
import com.atelier.court.ui.theme.InkPrimary

object AtelierIcons {
    val Today = icon("Today") {
        moveTo(3f, 11f); lineTo(12f, 3.5f); lineTo(21f, 11f)
        moveTo(5.5f, 9.5f); lineTo(5.5f, 20f); lineTo(18.5f, 20f); lineTo(18.5f, 9.5f)
    }
    val Nutrition = icon("Nutrition") {
        moveTo(12f, 3f); curveTo(10f, 6f, 5f, 11f, 5f, 14.5f)
        curveTo(5f, 18.5f, 8f, 21f, 12f, 21f)
        curveTo(16f, 21f, 19f, 18.5f, 19f, 14.5f)
        curveTo(19f, 11f, 14f, 6f, 12f, 3f)
        close()
    }
    val Play = icon("Play") {
        moveTo(8f, 5f)
        lineTo(19f, 12f)
        lineTo(8f, 19f)
        close()
    }
    val Pause = icon("Pause") {
        moveTo(9f, 5f)
        lineTo(9f, 19f)
        moveTo(15f, 5f)
        lineTo(15f, 19f)
    }
    val Skip = icon("Skip") {
        moveTo(5f, 5f)
        lineTo(15f, 12f)
        lineTo(5f, 19f)
        close()
        moveTo(19f, 5f)
        lineTo(19f, 19f)
    }
    val Plus = icon("Plus") {
        moveTo(5f, 12f)
        lineTo(19f, 12f)
        moveTo(12f, 5f)
        lineTo(12f, 19f)
    }
    val Minus = icon("Minus") {
        moveTo(5f, 12f)
        lineTo(19f, 12f)
    }
    val Check = icon("Check") {
        moveTo(5f, 12f)
        lineTo(10f, 17f)
        lineTo(19f, 7f)
    }
    val Reset = icon("Reset") {
        moveTo(4f, 12f)
        curveTo(4f, 3f, 20f, 2f, 20f, 12f)
        curveTo(20f, 21f, 7f, 22f, 5f, 15f)
        moveTo(4f, 6f)
        lineTo(4f, 12f)
        lineTo(10f, 12f)
    }
    val ArrowRight = icon("ArrowRight") {
        moveTo(4f, 12f)
        lineTo(20f, 12f)
        moveTo(14f, 6f)
        lineTo(20f, 12f)
        lineTo(14f, 18f)
    }
    val SoundOn = icon("SoundOn") {
        speaker()
        moveTo(16f, 8f)
        curveTo(19f, 10f, 19f, 14f, 16f, 16f)
        moveTo(19f, 5f)
        curveTo(23f, 8f, 23f, 16f, 19f, 19f)
    }
    val SoundOff = icon("SoundOff") {
        speaker()
        moveTo(16f, 9f)
        lineTo(21f, 15f)
        moveTo(21f, 9f)
        lineTo(16f, 15f)
    }
    val Layers = icon("Layers") {
        moveTo(12f, 3f)
        lineTo(21f, 8f)
        lineTo(12f, 13f)
        lineTo(3f, 8f)
        close()
        moveTo(3f, 12f)
        lineTo(12f, 17f)
        lineTo(21f, 12f)
        moveTo(3f, 16f)
        lineTo(12f, 21f)
        lineTo(21f, 16f)
    }
    val Switch = icon("Switch") {
        moveTo(3f, 8f)
        lineTo(20f, 8f)
        moveTo(16f, 4f)
        lineTo(20f, 8f)
        lineTo(16f, 12f)
        moveTo(21f, 16f)
        lineTo(4f, 16f)
        moveTo(8f, 12f)
        lineTo(4f, 16f)
        lineTo(8f, 20f)
    }
    val Lock = icon("Lock") {
        moveTo(6f, 10f)
        lineTo(18f, 10f)
        lineTo(18f, 20f)
        lineTo(6f, 20f)
        close()
        moveTo(9f, 10f)
        lineTo(9f, 7f)
        curveTo(9f, 3f, 15f, 3f, 15f, 7f)
        lineTo(15f, 10f)
    }
    val Close = icon("Close") {
        moveTo(6f, 6f)
        lineTo(18f, 18f)
        moveTo(18f, 6f)
        lineTo(6f, 18f)
    }

    val Star = icon("Star", draw = { star() })
    val StarFilled = icon("StarFilled", filled = true, draw = { star() })
    val Calendar = icon("Calendar") {
        moveTo(4f, 6f)
        lineTo(20f, 6f)
        lineTo(20f, 20f)
        lineTo(4f, 20f)
        close()
        moveTo(4f, 10f)
        lineTo(20f, 10f)
        moveTo(8f, 4f)
        lineTo(8f, 7f)
        moveTo(16f, 4f)
        lineTo(16f, 7f)
    }
    val Gallery = icon("Gallery") {
        moveTo(3f, 8f)
        lineTo(12f, 4f)
        lineTo(21f, 8f)
        close()
        moveTo(6f, 11f)
        lineTo(6f, 17f)
        moveTo(12f, 11f)
        lineTo(12f, 17f)
        moveTo(18f, 11f)
        lineTo(18f, 17f)
        moveTo(3f, 20f)
        lineTo(21f, 20f)
    }

    private fun PathBuilder.star() {
        moveTo(12f, 3f)
        lineTo(14.7f, 8.9f)
        lineTo(21f, 9.6f)
        lineTo(16.4f, 14f)
        lineTo(17.6f, 20.4f)
        lineTo(12f, 17.2f)
        lineTo(6.4f, 20.4f)
        lineTo(7.6f, 14f)
        lineTo(3f, 9.6f)
        lineTo(9.3f, 8.9f)
        close()
    }

    private fun PathBuilder.speaker() {
        moveTo(3f, 9f)
        lineTo(7f, 9f)
        lineTo(12f, 5f)
        lineTo(12f, 19f)
        lineTo(7f, 15f)
        lineTo(3f, 15f)
        close()
    }

    private fun icon(name: String, filled: Boolean = false, draw: PathBuilder.() -> Unit): ImageVector =
        ImageVector.Builder(name, 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = if (filled) SolidColor(InkPrimary) else null,
                stroke = SolidColor(InkPrimary),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
                pathBuilder = draw,
            )
        }.build()
}
