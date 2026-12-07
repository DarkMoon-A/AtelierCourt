package com.atelier.court.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt
import com.atelier.court.ui.theme.AtelierTheme

@Composable
fun RewardSwipeRedeemBar(
    availableSparks: Int,
    cost: Int,
    redeemed: Boolean,
    onRedeem: () -> Unit,
    modifier: Modifier = Modifier,
) {
    require(cost > 0 && availableSparks >= 0)
    val missing = (cost - availableSparks).coerceAtLeast(0)
    val colors = AtelierTheme.colors
    val capsule = AtelierTheme.shapes.capsule
    val haptic = LocalHapticFeedback.current
    var distance by remember(redeemed, cost, availableSparks) { mutableFloatStateOf(0f) }
    var dragging by remember(redeemed, cost, availableSparks) { mutableStateOf(false) }
    var submitted by remember(redeemed, cost, availableSparks) { mutableStateOf(false) }
    val complete = redeemed || submitted
    val enabled = missing == 0 && !complete
    val label = when {
        complete -> "已核销"
        missing > 0 -> "还差 $missing 刻点"
        else -> "右滑核销 · $cost 刻点"
    }
    fun redeem(): Boolean {
        if (missing != 0 || redeemed || submitted) return false
        submitted = true
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        onRedeem()
        return true
    }

    BoxWithConstraints(
        modifier.fillMaxWidth().heightIn(min = 52.dp).background(
            if (missing > 0 && !complete) colors.stone else colors.paper, capsule,
        ).border(AtelierTheme.spacing.hairline, if (enabled) colors.orange else colors.border, capsule),
        contentAlignment = Alignment.CenterStart,
    ) {
        val travel = with(LocalDensity.current) { (maxWidth - 52.dp).toPx().coerceAtLeast(1f) }
        val settled by animateFloatAsState(
            if (complete) travel else distance,
            animationSpec = if (dragging) snap() else spring(
                dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow,
            ),
            label = "reward swipe",
        )
        Box(
            Modifier.fillMaxWidth().heightIn(min = 52.dp).semantics(mergeDescendants = true) {
                stateDescription = label
                if (enabled) onClick("核销犒赏", action = ::redeem)
            }.draggable(
                state = rememberDraggableState { delta ->
                    distance = (distance + delta).coerceIn(0f, travel)
                },
                orientation = Orientation.Horizontal,
                enabled = enabled,
                onDragStarted = { dragging = true },
                onDragStopped = {
                    dragging = false
                    if (distance >= travel * 0.82f) redeem()
                    distance = 0f
                },
            ),
        ) {
            Text(label, Modifier.align(Alignment.Center).padding(horizontal = 54.dp, vertical = 4.dp),
                color = if (complete) colors.sage else colors.ink, style = AtelierTheme.typography.label,
                textAlign = TextAlign.Center)
            Box(
                Modifier.align(Alignment.CenterStart).padding(start = 2.dp)
                    .offset { IntOffset((if (dragging) distance else settled).coerceIn(0f, travel).roundToInt(), 0) }
                    .size(48.dp).background(if (enabled) colors.orangeTint else colors.stone, capsule),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    when {
                        complete -> AtelierIcons.Check
                        enabled -> AtelierIcons.ArrowRight
                        else -> AtelierIcons.Lock
                    }, null,
                    tint = when {
                        complete -> colors.sage
                        enabled -> colors.orange
                        else -> colors.secondaryInk
                    },
                )
            }
        }
    }
}
