package com.atelier.court.ui.components

import com.atelier.court.data.local.DemoPhase
import com.atelier.court.data.local.DemoPhaseSegment

enum class PlaybackSpeed(val multiplier: Float, val label: String) {
    HALF(0.5f, "0.5x"), THREE_QUARTERS(0.75f, "0.75x"), NORMAL(1f, "1.0x");

    fun scaleElapsedMs(elapsedMs: Double): Double = elapsedMs * multiplier
}

data class TempoSegment(val phase: DemoPhase, val durationMs: Long, val cue: String = "") {
    init {
        require(durationMs > 0)
    }
}

data class DemoPlaybackState(val phase: DemoPhase, val progress: Float)

val DefaultDemoTempo = listOf(
    TempoSegment(DemoPhase.SETUP, 1_000, "稳定姿势，准备开始。"),
    TempoSegment(DemoPhase.ECCENTRIC, 3_000, "沿轨迹缓慢下放。"),
    TempoSegment(DemoPhase.STRETCH, 1_000, "在舒适的拉伸位置短暂停留。"),
    TempoSegment(DemoPhase.CONCENTRIC, 1_000, "平稳发力回到起始位置。"),
)

fun demoTempoFrom(phases: List<DemoPhaseSegment>): List<TempoSegment> = DefaultDemoTempo.map { fallback ->
    val phase = phases.firstOrNull { it.phase == fallback.phase } ?: return@map fallback
    val duration = if (phase.phase == DemoPhase.ECCENTRIC) {
        val minimum = (phase.tempoMinSeconds ?: 2).coerceIn(2, 4)
        val maximum = (phase.tempoMaxSeconds ?: 4).coerceIn(minimum, 4)
        (minimum + maximum) * 500L
    } else {
        fallback.durationMs
    }
    fallback.copy(durationMs = duration, cue = phase.cue.ifBlank { fallback.cue })
}

fun resolveTempoPhase(
    elapsedMs: Double,
    segments: List<TempoSegment> = DefaultDemoTempo,
    speed: PlaybackSpeed = PlaybackSpeed.NORMAL,
    lockedPhase: DemoPhase? = null,
): DemoPlaybackState {
    val locked = segments.firstOrNull { it.phase == lockedPhase }
    require(segments.isNotEmpty() && elapsedMs.isFinite())
    val elapsed = speed.scaleElapsedMs(elapsedMs.coerceAtLeast(0.0))
    if (locked != null) {
        val progress = (elapsed % locked.durationMs) / locked.durationMs
        return DemoPlaybackState(locked.phase, progress.toFloat())
    }
    var remaining = elapsed % segments.sumOf { it.durationMs.toDouble() }
    for (segment in segments) {
        if (remaining < segment.durationMs) {
            return DemoPlaybackState(segment.phase, (remaining / segment.durationMs).toFloat())
        }
        remaining -= segment.durationMs
    }
    return DemoPlaybackState(segments.first().phase, 0f)
}
