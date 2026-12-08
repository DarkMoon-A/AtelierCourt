package com.atelier.court.ui.components

import android.animation.ValueAnimator
import android.net.Uri
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.currentStateAsState
import com.atelier.court.R
import com.atelier.court.data.local.DemoPhase
import com.atelier.court.data.local.DemoPhaseSegment
import com.atelier.court.data.local.VideoChapter
import com.atelier.court.ui.theme.AtelierColors
import com.atelier.court.ui.theme.AtelierTheme
import kotlin.math.PI
import kotlin.math.cos

enum class CameraPreset(val label: String) {
    FRONT("正面"), SIDE("侧面"), THREE_QUARTER("斜侧"), BACK("背面"),
}

data class Model3DConfig(val glbPath: String?, val preset: CameraPreset)

interface Model3DViewer {
    @Composable
    fun Render(config: Model3DConfig, modifier: Modifier)
}

enum class DemoMode(val label: String) {
    TEMPO("节奏"), YOUTUBE("投篮"), LOCAL_VIDEO("本地视频"), MODEL_3D("3D"),
}

@Composable
fun ExerciseDemoViewer(
    modifier: Modifier = Modifier,
    phases: List<DemoPhaseSegment> = emptyList(),
    youtubeId: String? = null,
    youtubeChapters: List<VideoChapter> = emptyList(),
    localVideo: Uri? = null,
    localPhases: List<DemoPhaseSegment> = emptyList(),
    onSelectLocalVideo: (() -> Unit)? = null,
    modelPath: String? = null,
    modelViewer: Model3DViewer? = null,
    onSelectModel: (() -> Unit)? = null,
    availableModes: List<DemoMode> = DemoMode.entries,
    youtubePhases: List<DemoPhaseSegment> = emptyList(),
    initialYouTubeChapter: Int? = null,
    youtubeTitle: String = "投篮基本功 · 分段教学",
) {
    var mode by rememberSaveable { mutableStateOf(DemoMode.TEMPO) }
    val activeMode = mode.takeIf { it in availableModes } ?: availableModes.firstOrNull() ?: DemoMode.TEMPO
    Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (availableModes.size > 1) {
            Row(Modifier.fillMaxWidth().selectableGroup(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                availableModes.forEach {
                    val label = if (it == DemoMode.YOUTUBE && youtubeTitle != "投篮基本功 · 分段教学") "YouTube" else it.label
                    DemoChoice(label, activeMode == it, { mode = it }, Modifier.weight(1f))
                }
            }
        }
        when (activeMode) {
            DemoMode.TEMPO -> TempoDemo(remember(phases) { demoTempoFrom(phases) })
            DemoMode.YOUTUBE -> YouTubeChapterDemo(youtubeId, youtubeChapters, youtubePhases, initialYouTubeChapter, youtubeTitle)
            DemoMode.LOCAL_VIDEO -> LocalVideoDemo(localVideo, localPhases, onSelectLocalVideo)
            DemoMode.MODEL_3D -> ModelPreview(modelPath, modelViewer, onSelectModel) { mode = DemoMode.TEMPO }
        }
    }
}

@Composable
internal fun DemoViewport(content: @Composable BoxScope.() -> Unit) {
    val colors = AtelierTheme.colors
    val frame = AtelierTheme.shapes.control
    Box(
        Modifier.fillMaxWidth().aspectRatio(16f / 10f).clip(frame).background(colors.stone)
            .border(AtelierTheme.spacing.hairline, colors.border, frame),
        contentAlignment = Alignment.Center, content = content,
    )
}

@Composable
internal fun DemoChoice(text: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val colors = AtelierTheme.colors
    val shape = AtelierTheme.shapes.control
    Box(
        modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
            .clip(shape)
            .background(if (selected) colors.orangeTint else Color.Transparent)
            .border(AtelierTheme.spacing.hairline, if (selected) colors.ochre else colors.border, shape)
            .selectable(selected, role = Role.Tab, onClick = onClick)
            .padding(horizontal = 3.dp, vertical = 4.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, color = colors.ink, textAlign = TextAlign.Center, style = AtelierTheme.typography.label)
    }
}

@Composable
private fun TempoDemo(segments: List<TempoSegment>) {
    var speed by rememberSaveable { mutableStateOf(PlaybackSpeed.NORMAL) }
    var locked by rememberSaveable { mutableStateOf<DemoPhase?>(null) }
    var playing by rememberSaveable { mutableStateOf(true) }
    var elapsed by remember(segments, locked) { mutableDoubleStateOf(0.0) }
    val lifecycle by LocalLifecycleOwner.current.lifecycle.currentStateAsState()
    val active = lifecycle.isAtLeast(Lifecycle.State.RESUMED)
    val motionEnabled = remember(active) { ValueAnimator.areAnimatorsEnabled() }

    LaunchedEffect(segments, locked, playing, speed, active, motionEnabled) {
        if (!playing || !active) return@LaunchedEffect
        if (motionEnabled) {
            var previous = withFrameNanos { it }
            while (true) {
                val now = withFrameNanos { it }
                elapsed += speed.scaleElapsedMs((now - previous) / 1_000_000.0)
                previous = now
            }
        } else {
            while (true) {
                kotlinx.coroutines.delay(100)
                elapsed += speed.scaleElapsedMs(100.0)
            }
        }
    }
    val colors = AtelierTheme.colors
    val currentPhase by remember(segments, locked) {
        androidx.compose.runtime.derivedStateOf { resolveTempoPhase(elapsed, segments, lockedPhase = locked).phase }
    }
    DemoViewport {
        Canvas(Modifier.fillMaxSize()) {
            val motion = resolveTempoPhase(elapsed, segments, lockedPhase = locked)
            val progress = if (motionEnabled) motion.progress else 0f
            val smooth = ((1.0 - cos(progress * PI)) / 2.0).toFloat()
            val travel = when (motion.phase) {
                DemoPhase.SETUP -> 0f
                DemoPhase.ECCENTRIC -> smooth
                DemoPhase.STRETCH -> 1f
                DemoPhase.CONCENTRIC -> 1f - smooth
            }
            val top = size.height * 0.28f
            val bottom = size.height * 0.69f
            val axis = size.width * 0.5f
            for (index in 1..7) {
                val x = size.width * index / 8f
                drawLine(colors.border, Offset(x, size.height * 0.12f), Offset(x, size.height * 0.88f), 0.55.dp.toPx())
            }
            for (index in 1..5) {
                val y = size.height * index / 6f
                drawLine(colors.border, Offset(size.width * 0.08f, y), Offset(size.width * 0.92f, y), 0.55.dp.toPx())
            }
            drawLine(colors.secondaryInk.copy(alpha = 0.5f), Offset(axis, top), Offset(axis, bottom), 0.8.dp.toPx())
            drawLine(colors.secondaryInk.copy(alpha = 0.5f), Offset(axis - 10.dp.toPx(), bottom),
                Offset(axis + 10.dp.toPx(), bottom), 0.8.dp.toPx())
            val marker = Offset(axis, top + (bottom - top) * travel)
            val tint = colors.phaseColor(motion.phase)
            val radius = size.height * (0.11f + 0.09f * travel)
            drawCircle(tint.copy(alpha = 0.12f), radius, marker)
            drawCircle(tint, radius, marker, style = Stroke(1.5.dp.toPx()))
            drawCircle(tint, 3.dp.toPx(), marker)
        }
    }
    DemoPhaseTimeline(currentPhase, locked) { locked = if (locked == it) null else it }
    val activeSegment = segments.first { it.phase == currentPhase }
    val caption = if (locked == null) "" else " · 单阶段循环"
    val seconds = activeSegment.durationMs / 1_000.0
    val duration = if (seconds % 1.0 == 0.0) seconds.toInt().toString() else seconds.toString()
    Text("${activeSegment.phase.label} · ${duration}s$caption · ${activeSegment.cue}",
        style = AtelierTheme.typography.body, color = colors.secondaryInk)
    PlaybackControls(playing, { playing = !playing }, speed) { speed = it }
}

internal val DemoPhase.label: String
    get() = when (this) {
        DemoPhase.SETUP -> "定位"
        DemoPhase.ECCENTRIC -> "离心"
        DemoPhase.STRETCH -> "拉伸"
        DemoPhase.CONCENTRIC -> "向心"
    }

private fun AtelierColors.phaseColor(phase: DemoPhase) = when (phase) {
    DemoPhase.SETUP -> secondaryInk
    DemoPhase.ECCENTRIC -> slate
    DemoPhase.STRETCH -> orange
    DemoPhase.CONCENTRIC -> sage
}

@Composable
internal fun DemoPhaseTimeline(
    current: DemoPhase?,
    locked: DemoPhase?,
    phases: List<DemoPhase> = DemoPhase.entries,
    onSelect: (DemoPhase) -> Unit,
) {
    val colors = AtelierTheme.colors
    Row(Modifier.fillMaxWidth().selectableGroup(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        phases.forEach { phase ->
            Column(
                Modifier.weight(1f).heightIn(min = 48.dp).clip(AtelierTheme.shapes.control)
                    .background(if (locked == phase) colors.orangeTint else Color.Transparent)
                    .selectable(locked == phase, role = Role.Tab) { onSelect(phase) }
                    .padding(horizontal = 4.dp, vertical = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterVertically),
            ) {
                val tint = colors.phaseColor(phase)
                Box(Modifier.fillMaxWidth().height(if (current == phase) 3.dp else 1.dp)
                    .background(tint.copy(alpha = if (current == phase) 1f else 0.65f)))
                Text(phase.label, color = colors.ink, style = AtelierTheme.typography.label)
            }
        }
    }
}

@Composable
internal fun PlaybackControls(
    playing: Boolean, onToggle: () -> Unit,
    speed: PlaybackSpeed, onSpeed: (PlaybackSpeed) -> Unit,
) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
        IconButton(onToggle, Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)) {
            Icon(if (playing) AtelierIcons.Pause else AtelierIcons.Play, if (playing) "暂停演示" else "播放演示")
        }
        Row(Modifier.weight(1f).selectableGroup(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            PlaybackSpeed.entries.forEach {
                DemoChoice(it.label, speed == it, { onSpeed(it) }, Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun ModelPreview(
    path: String?, viewer: Model3DViewer?, onSelectModel: (() -> Unit)?, onTempo: () -> Unit,
) {
    var preset by rememberSaveable { mutableStateOf(CameraPreset.THREE_QUARTER) }
    val colors = AtelierTheme.colors
    val available = !path.isNullOrBlank()
    DemoViewport {
        if (available && viewer != null) {
            viewer.Render(Model3DConfig(path, preset), Modifier.fillMaxSize())
        } else {
            Column(Modifier.padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(AtelierIcons.Layers, null, tint = colors.ochre)
                Text(
                    stringResource(if (available) R.string.gallery_model_interface else R.string.gallery_model_empty),
                    style = AtelierTheme.typography.label, textAlign = TextAlign.Center,
                )
                TextButton(onTempo) { Text(stringResource(R.string.gallery_back_to_tempo), color = colors.ink) }
            }
        }
    }
    if (path != null) Text(path, style = AtelierTheme.typography.body, color = colors.secondaryInk)
    Row(Modifier.fillMaxWidth().selectableGroup(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        CameraPreset.entries.forEach { DemoChoice(it.label, preset == it, { preset = it }, Modifier.weight(1f)) }
    }
    if (onSelectModel != null) {
        AtelierSecondaryButton(onSelectModel) { Text(stringResource(R.string.gallery_open_model)) }
    }
}
