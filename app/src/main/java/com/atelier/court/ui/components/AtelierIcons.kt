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
        cubicTo(4f, 3f, 20f, 2f, 20f, 12f)
        cubicTo(20f, 21f, 7f, 22f, 5f, 15f)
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
        cubicTo(19f, 10f, 19f, 14f, 16f, 16f)
        moveTo(19f, 5f)
        cubicTo(23f, 8f, 23f, 16f, 19f, 19f)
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
        cubicTo(9f, 3f, 15f, 3f, 15f, 7f)
        lineTo(15f, 10f)
    }
    val Close = icon("Close") {
        moveTo(6f, 6f)
        lineTo(18f, 18f)
        moveTo(18f, 6f)
        lineTo(6f, 18f)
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

    private fun icon(name: String, draw: PathBuilder.() -> Unit): ImageVector =
        ImageVector.Builder(name, 24.dp, 24.dp, 24f, 24f).apply {
            path(
                stroke = SolidColor(InkPrimary),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
                pathBuilder = draw,
            )
        }.build()
}
