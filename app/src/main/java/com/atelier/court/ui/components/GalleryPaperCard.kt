package com.atelier.court.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.atelier.court.ui.theme.AtelierTheme
import java.util.Locale

@Composable
fun GalleryPaperCard(
    modifier: Modifier = Modifier,
    gilded: Boolean = false,
    eyebrow: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = AtelierTheme.colors
    Surface(
        modifier = modifier, shape = AtelierTheme.shapes.card,
        color = colors.paper, contentColor = colors.ink,
        border = BorderStroke(AtelierTheme.spacing.hairline, if (gilded) colors.ochre else colors.border),
        tonalElevation = 0.dp, shadowElevation = 0.dp,
    ) {
        Column(
            Modifier.padding(AtelierTheme.spacing.card),
            verticalArrangement = Arrangement.spacedBy(AtelierTheme.spacing.gap),
        ) {
            eyebrow?.invoke()
            content()
        }
    }
}

@Composable
fun SectionEyebrow(text: String, modifier: Modifier = Modifier) {
    Text(text.uppercase(Locale.ROOT), modifier, color = AtelierTheme.colors.tertiaryInk, style = AtelierTheme.typography.eyebrow)
}

@Composable
fun AtelierPrimaryButton(
    onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true,
    content: @Composable RowScope.() -> Unit,
) {
    val colors = AtelierTheme.colors
    val touch = AtelierTheme.spacing.touch
    Button(
        onClick = onClick, modifier = modifier.sizeIn(minWidth = touch, minHeight = touch),
        enabled = enabled, shape = AtelierTheme.shapes.control, elevation = null,
        colors = ButtonDefaults.buttonColors(
            containerColor = colors.orange, contentColor = colors.paper,
            disabledContainerColor = colors.stone, disabledContentColor = colors.secondaryInk,
        ),
    ) {
        val style = AtelierTheme.typography.label.copy(fontSize = 19.sp, lineHeight = 23.sp, fontWeight = FontWeight.Bold)
        ProvideTextStyle(style) { content() }
    }
}

@Composable
fun AtelierSecondaryButton(
    onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true,
    selected: Boolean = false, content: @Composable RowScope.() -> Unit,
) {
    val colors = AtelierTheme.colors
    val touch = AtelierTheme.spacing.touch
    OutlinedButton(
        onClick = onClick, modifier = modifier.sizeIn(minWidth = touch, minHeight = touch),
        enabled = enabled, shape = AtelierTheme.shapes.control,
        border = BorderStroke(1.dp, if (selected) colors.orange else colors.border),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = if (selected) colors.orangeTint else Color.Transparent,
            contentColor = colors.ink, disabledContentColor = colors.secondaryInk,
        ),
        content = content,
    )
}
