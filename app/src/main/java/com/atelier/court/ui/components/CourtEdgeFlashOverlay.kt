package com.atelier.court.ui.components

import android.content.Context
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.unit.dp
import com.atelier.court.ui.theme.AtelierTheme
import kotlinx.coroutines.delay

const val CourtEdgeFlashDurationMs = 600

@Composable
fun CourtEdgeFlashOverlay(trigger: Int, modifier: Modifier = Modifier) {
    val opacity = remember { Animatable(0f) }
    val orange = AtelierTheme.colors.orange
    LaunchedEffect(trigger) {
        if (trigger == 0) return@LaunchedEffect
        opacity.snapTo(0f)
        opacity.animateTo(0.8f, tween(90, easing = LinearEasing))
        opacity.animateTo(0f, tween(CourtEdgeFlashDurationMs - 90, easing = LinearEasing))
    }
    Canvas(modifier) {
        val alpha = opacity.value
        if (alpha <= 0f) return@Canvas
        val glow = 9.dp.toPx()
        drawRect(Color(0xFFC82235), Offset(glow / 2, glow / 2),
            Size((size.width - glow).coerceAtLeast(0f), (size.height - glow).coerceAtLeast(0f)),
            alpha = alpha * 0.22f, style = Stroke(glow))
        val stroke = 1.5.dp.toPx()
        drawRect(orange, Offset(stroke / 2, stroke / 2),
            Size((size.width - stroke).coerceAtLeast(0f), (size.height - stroke).coerceAtLeast(0f)),
            alpha = alpha, style = Stroke(stroke))
    }
}

fun deliverTimerHaptic(context: Context, fallback: HapticFeedback, alert: TimerAlert) {
    try {
        val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            context.getSystemService(VibratorManager::class.java)?.defaultVibrator
        } else {
            context.getSystemService(Vibrator::class.java)
        }
        if (vibrator?.hasVibrator() == true) {
            val effect = when (alert) {
                TimerAlert.SIDE_SWITCH, TimerAlert.RIGHT_COMPLETE -> VibrationEffect.createOneShot(38, 95)
                TimerAlert.REST_COMPLETE -> VibrationEffect.createWaveform(
                    longArrayOf(0, 45, 70, 65), intArrayOf(0, 105, 0, 150), -1,
                )
            }
            vibrator.vibrate(effect)
            return
        }
    } catch (_: RuntimeException) {
        // Devices may reject a vibration request even when the service is present.
    }
    fallback.performHapticFeedback(HapticFeedbackType.LongPress)
}

suspend fun playTimerTone(alert: TimerAlert) {
    val tone = try {
        ToneGenerator(AudioManager.STREAM_MUSIC, 24)
    } catch (_: RuntimeException) {
        return
    }
    try {
        val duration = if (alert == TimerAlert.REST_COMPLETE) 125 else 65
        val kind = if (alert == TimerAlert.REST_COMPLETE) ToneGenerator.TONE_PROP_ACK else ToneGenerator.TONE_PROP_BEEP
        if (tone.startTone(kind, duration)) delay(duration.toLong())
    } catch (_: RuntimeException) {
        // Haptics and the edge overlay remain available when audio cannot start.
    } finally {
        tone.release()
    }
}
