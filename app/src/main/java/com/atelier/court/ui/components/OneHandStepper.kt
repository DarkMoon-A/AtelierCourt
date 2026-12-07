package com.atelier.court.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import com.atelier.court.ui.theme.AtelierTheme
import java.math.BigDecimal
import java.text.NumberFormat

fun stepValue(value: Double, step: Double, range: ClosedFloatingPointRange<Double>, increase: Boolean): Double {
    require(value.isFinite() && step.isFinite() && step > 0)
    require(range.start.isFinite() && range.endInclusive.isFinite() && !range.isEmpty())
    val delta = BigDecimal.valueOf(if (increase) step else -step)
    return BigDecimal.valueOf(value.coerceIn(range.start, range.endInclusive)).add(delta)
        .toDouble().coerceIn(range.start, range.endInclusive)
}

@Composable
fun OneHandStepper(
    value: Double,
    onValueChange: (Double) -> Unit,
    unit: String,
    step: Double,
    range: ClosedFloatingPointRange<Double>,
    label: String,
    modifier: Modifier = Modifier,
) {
    val colors = AtelierTheme.colors
    val shape = AtelierTheme.shapes.control
    val spacing = AtelierTheme.spacing
    val precision = maxOf(
        BigDecimal.valueOf(step).stripTrailingZeros().scale(),
        BigDecimal.valueOf(value).stripTrailingZeros().scale(),
        0,
    )
    val number = NumberFormat.getNumberInstance().apply { maximumFractionDigits = precision }.format(value)

    Row(modifier.fillMaxWidth().background(colors.stone, shape).border(spacing.hairline, colors.border, shape),
        horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton({ onValueChange(stepValue(value, step, range, false)) }, Modifier.size(spacing.touch), value > range.start) {
            Icon(AtelierIcons.Minus, "减少$label")
        }
        Text("$number $unit", Modifier.weight(1f), style = AtelierTheme.typography.number, textAlign = TextAlign.Center)
        IconButton({ onValueChange(stepValue(value, step, range, true)) }, Modifier.size(spacing.touch), value < range.endInclusive) {
            Icon(AtelierIcons.Plus, "增加$label")
        }
    }
}
