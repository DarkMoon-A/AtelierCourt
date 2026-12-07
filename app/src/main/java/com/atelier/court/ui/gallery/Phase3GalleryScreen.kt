package com.atelier.court.ui.gallery

import android.os.SystemClock
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.atelier.court.R
import com.atelier.court.ui.components.AtelierIcons
import com.atelier.court.ui.components.AtelierSecondaryButton
import com.atelier.court.ui.components.CourtEdgeFlashOverlay
import com.atelier.court.ui.components.FloatingRestTimerCapsule
import com.atelier.court.ui.components.GalleryPaperCard
import com.atelier.court.ui.components.RestTimerReducer
import com.atelier.court.ui.components.RestTimerState
import com.atelier.court.ui.components.SectionEyebrow
import com.atelier.court.ui.components.TimerAction
import com.atelier.court.ui.components.TimerAlert
import com.atelier.court.ui.components.deliverTimerHaptic
import com.atelier.court.ui.components.playTimerTone
import com.atelier.court.ui.launch.LaunchState
import com.atelier.court.ui.launch.LaunchStatusBadge
import com.atelier.court.ui.theme.AtelierTheme
import com.atelier.court.ui.theme.PaperCanvasSurface
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun Phase3GalleryScreen(launchState: LaunchState, onRetry: () -> Unit) {
    val spacing = AtelierTheme.spacing
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    var grain by rememberSaveable { mutableStateOf(true) }
    var sound by rememberSaveable { mutableStateOf(false) }
    var flash by remember { mutableIntStateOf(0) }
    var timer by remember { mutableStateOf<RestTimerState?>(null) }
    var clockRevision by remember { mutableIntStateOf(0) }
    var timerHeight by remember { mutableIntStateOf(0) }

    fun dispatch(action: TimerAction) {
        val current = timer ?: return
        val transition = RestTimerReducer.reduce(current, action)
        timer = transition.state
        if (action != TimerAction.TICK &&
            (transition.state.stage != current.stage || transition.state.isRunning != current.isRunning)
        ) {
            clockRevision++
        }
        transition.alert?.let { alert ->
            if (alert == TimerAlert.REST_COMPLETE) flash++
            deliverTimerHaptic(context, haptic, alert)
            if (sound) scope.launch { playTimerTone(alert) }
        }
    }

    fun start(timerState: RestTimerState) {
        timer = RestTimerReducer.reduce(timerState, TimerAction.START).state
        clockRevision++
    }

    val canTick = timer?.let { it.isRunning && it.remainingSeconds != null } == true
    LaunchedEffect(canTick, clockRevision) {
        if (!canTick) return@LaunchedEffect
        var deadline = SystemClock.elapsedRealtime() + 1_000L
        while (timer?.let { it.isRunning && it.remainingSeconds != null } == true) {
            delay((deadline - SystemClock.elapsedRealtime()).coerceAtLeast(0L))
            dispatch(TimerAction.TICK)
            deadline += 1_000L
        }
    }
    val bottom = if (timer == null) spacing.section else {
        with(LocalDensity.current) { timerHeight.toDp() } + spacing.section
    }

    PaperCanvasSurface(Modifier.fillMaxSize(), if (grain) 0.02f else 0f) {
        Box(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)) {
            LazyColumn(
                Modifier.align(Alignment.TopCenter).widthIn(max = 620.dp).fillMaxWidth(),
                contentPadding = PaddingValues(start = spacing.page, end = spacing.page, top = spacing.section, bottom = bottom),
                verticalArrangement = Arrangement.spacedBy(spacing.section),
            ) {
                item("cover") { GalleryHeader(launchState, onRetry) }
                item("paper") { PaletteExhibit(grain) { grain = !grain } }
                item("medals") { MedalsExhibit() }
                item("muscles") { MuscleExhibit() }
                item("media") { MediaExhibit() }
                item("controls") { TrainingControlsExhibit() }
                item("timer") {
                    GalleryExhibit("TRAINING TIMER", "倒计时与换边") {
                        AtelierSecondaryButton({ start(RestTimerState.regular(10)) }, Modifier.fillMaxWidth()) {
                            Text("常规倒计时 · 10s")
                        }
                        AtelierSecondaryButton({ start(RestTimerState.unilateral(5, 5)) }, Modifier.fillMaxWidth()) {
                            Text("单侧换边 · 5s / 侧")
                        }
                        AtelierSecondaryButton({ start(RestTimerState.unilateral(null, 5)) }, Modifier.fillMaxWidth()) {
                            Text("按次换边")
                        }
                        AtelierSecondaryButton({ flash++ }, Modifier.fillMaxWidth()) {
                            Text("边缘微闪 · 600ms")
                        }
                    }
                }
            }
            timer?.let {
                FloatingRestTimerCapsule(
                    it, ::dispatch, sound, { sound = !sound }, { timer = null },
                    Modifier.align(Alignment.BottomCenter).widthIn(max = 540.dp).fillMaxWidth()
                        .padding(horizontal = spacing.page, vertical = 8.dp).onSizeChanged { size -> timerHeight = size.height },
                )
            }
        }
        CourtEdgeFlashOverlay(flash, Modifier.matchParentSize())
    }
}

@Composable
private fun GalleryHeader(state: LaunchState, onRetry: () -> Unit) {
    val type = AtelierTheme.typography
    val colors = AtelierTheme.colors
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        LaunchStatusBadge(state, onRetry)
        SectionEyebrow("PHASE 03 · GALLERY ATELIER")
        Text(stringResource(R.string.app_name), Modifier.semantics { heading() }, style = type.display, color = colors.ink)
        Text(stringResource(R.string.gallery_title), style = type.heading, color = colors.ink)
    }
}

@Composable
private fun PaletteExhibit(grain: Boolean, onToggle: () -> Unit) {
    val colors = AtelierTheme.colors
    GalleryExhibit("COLOUR & TYPE", "色彩与排版") {
        val swatches = listOf(
            "宣纸白" to colors.canvas, "纸白" to colors.paper, "暖石" to colors.stone,
            "描边" to colors.border, "深墨" to colors.ink, "岩灰" to colors.secondaryInk,
            "浅铅" to colors.tertiaryInk, "朱橙" to colors.orange, "橙雾" to colors.orangeTint,
            "松青" to colors.sage, "赭金" to colors.ochre, "灰蓝" to colors.slate,
        )
        swatches.chunked(6).forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                row.forEach { (label, color) ->
                    Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(Modifier.size(22.dp).background(color, AtelierTheme.shapes.capsule)
                            .border(AtelierTheme.spacing.hairline, colors.border, AtelierTheme.shapes.capsule))
                        Text(label, style = AtelierTheme.typography.label, color = colors.secondaryInk)
                    }
                }
            }
        }
        Text("02:35   42.5 kg", style = AtelierTheme.typography.number)
        AtelierSecondaryButton(onToggle, Modifier.fillMaxWidth(), selected = grain) {
            Icon(AtelierIcons.Layers, null)
            Text(if (grain) "  宣纸微粒 · 2.0%" else "  宣纸微粒 · 0%")
        }
    }
}

@Composable
internal fun GalleryExhibit(
    eyebrow: String, title: String, gilded: Boolean = false,
    content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit,
) {
    GalleryPaperCard(Modifier.fillMaxWidth(), gilded, eyebrow = { SectionEyebrow(eyebrow) }) {
        Text(title, Modifier.semantics { heading() }, style = AtelierTheme.typography.heading)
        content()
    }
}
