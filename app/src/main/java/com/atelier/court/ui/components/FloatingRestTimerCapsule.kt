package com.atelier.court.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.atelier.court.ui.theme.AtelierTheme
import java.util.Locale

@Composable
fun FloatingRestTimerCapsule(
    timer: RestTimerState,
    onAction: (TimerAction) -> Unit,
    soundEnabled: Boolean,
    onToggleSound: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    onExpand: (() -> Unit)? = null,
) {
    val colors = AtelierTheme.colors
    val type = AtelierTheme.typography
    val touch = AtelierTheme.spacing.touch
    val stageLabel = when (timer.stage) {
        TimerStage.LEFT_SIDE -> "左侧"
        TimerStage.SWITCH_CUE -> "换边"
        TimerStage.RIGHT_SIDE -> "右侧"
        TimerStage.REST -> "组间休息"
        TimerStage.FINISHED -> if (timer.mode == RestTimerMode.UNILATERAL && !timer.autoRest) "两侧结束 · 请确认本组" else "休息完成"
    }
    val seconds = timer.remainingSeconds
    val time = if (seconds == null) "按次" else String.format(Locale.ROOT, "%02d:%02d", seconds / 60, seconds % 60)
    val finished = timer.stage == TimerStage.FINISHED
    val adjustments = seconds != null && timer.stage == TimerStage.REST
    val advance = when (timer.stage) {
        TimerStage.LEFT_SIDE -> "换边"
        TimerStage.SWITCH_CUE -> "右侧"
        TimerStage.RIGHT_SIDE -> if (timer.autoRest) "休息" else "结束节拍"
        TimerStage.REST -> "跳过"
        TimerStage.FINISHED -> ""
    }
    Surface(
        modifier = modifier, shape = AtelierTheme.shapes.capsule,
        color = colors.ink, contentColor = colors.paper,
        tonalElevation = 0.dp, shadowElevation = 4.dp,
    ) {
        Column(Modifier.padding(horizontal = 14.dp, vertical = 9.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Row(Modifier.weight(1f).then(
                    if (onExpand == null) Modifier else Modifier.clickable(onClickLabel = "展开计时", onClick = onExpand)
                ), verticalAlignment = Alignment.CenterVertically) {
                    Canvas(Modifier.padding(start = 5.dp, end = 8.dp).size(25.dp)) {
                        val line = 1.2.dp.toPx()
                        val inset = line / 2
                        val bounds = Size(size.width - line, size.height - line)
                        val origin = Offset(inset, inset)
                        drawArc(colors.paper.copy(alpha = 0.26f), -90f, 360f, false, origin, bounds, style = Stroke(line))
                        val progress = if (finished) 1f else timer.progress
                        drawArc(colors.orange, -90f, progress * 360f, false, origin, bounds,
                            style = Stroke(line, cap = StrokeCap.Round))
                    }
                    Column(Modifier.weight(1f)) {
                        Text(stageLabel, Modifier.semantics { liveRegion = LiveRegionMode.Polite }, style = type.label)
                        Text(time, style = type.timer)
                    }
                }
                IconButton(onToggleSound, Modifier.size(touch)) {
                    Icon(
                        if (soundEnabled) AtelierIcons.SoundOn else AtelierIcons.SoundOff,
                        if (soundEnabled) "关闭提示音" else "开启提示音",
                        tint = colors.paper,
                    )
                }
                IconButton(onDismiss, Modifier.size(touch)) {
                    Icon(AtelierIcons.Close, "关闭倒计时", tint = colors.paper)
                }
            }
            if (!finished) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                    if (seconds != null) {
                        if (adjustments) TimerTextControl("−15s", true) { onAction(TimerAction.MINUS_15) }
                        IconButton({ onAction(TimerAction.TOGGLE_PAUSE) }, Modifier.size(touch)) {
                            Icon(if (timer.isRunning) AtelierIcons.Pause else AtelierIcons.Play,
                                if (timer.isRunning) "暂停" else "继续", tint = colors.paper)
                        }
                        if (adjustments) TimerTextControl("+15s", true) { onAction(TimerAction.PLUS_15) }
                    }
                    TimerTextControl(advance, true) { onAction(TimerAction.ADVANCE) }
                }
            }
        }
    }
}

@Composable
private fun TimerTextControl(label: String, enabled: Boolean, onClick: () -> Unit) {
    val touch = AtelierTheme.spacing.touch
    TextButton(onClick, Modifier.sizeIn(minWidth = touch, minHeight = touch), enabled = enabled) {
        Text(label, color = AtelierTheme.colors.paper.copy(alpha = if (enabled) 1f else 0.55f),
            style = AtelierTheme.typography.label)
    }
}
