package com.atelier.court.ui.launch

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.atelier.court.R
import com.atelier.court.ui.components.AtelierSecondaryButton
import com.atelier.court.ui.theme.AtelierTheme

@Composable
internal fun LaunchStatusBadge(state: LaunchState, onRetry: () -> Unit) {
    val colors = AtelierTheme.colors
    val capsule = AtelierTheme.shapes.capsule
    val message = when (state) {
        LaunchState.PREPARING -> R.string.launch_preparing
        LaunchState.READY -> R.string.launch_ready
        LaunchState.ERROR -> R.string.launch_error
    }
    val dot = when (state) {
        LaunchState.PREPARING -> colors.secondaryInk
        LaunchState.READY -> colors.sage
        LaunchState.ERROR -> colors.ochre
    }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        Surface(
            modifier = Modifier.weight(1f, fill = false),
            shape = capsule, color = colors.canvas, contentColor = colors.ink,
            border = BorderStroke(AtelierTheme.spacing.hairline, colors.border),
            tonalElevation = 0.dp, shadowElevation = 0.dp,
        ) {
            Row(Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                horizontalArrangement = Arrangement.spacedBy(7.dp), verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.size(5.dp).background(dot, capsule))
                Text(stringResource(message), Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                    color = colors.secondaryInk, style = AtelierTheme.typography.label)
            }
        }
        if (state == LaunchState.ERROR) {
            AtelierSecondaryButton(onRetry) { Text(stringResource(R.string.launch_retry)) }
        }
    }
}
