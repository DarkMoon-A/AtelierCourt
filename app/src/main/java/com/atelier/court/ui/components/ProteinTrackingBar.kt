package com.atelier.court.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.atelier.court.domain.grams
import com.atelier.court.data.local.ProteinSlot
import com.atelier.court.ui.theme.AtelierTheme

@Composable
fun ProteinTrackingBar(
    checkedSlots: Set<ProteinSlot>,
    onToggle: (ProteinSlot) -> Unit,
    modifier: Modifier = Modifier,
    slotGrams: Map<ProteinSlot, Int> = DefaultProteinSlots,
    targetMinGrams: Int = 110,
    targetMaxGrams: Int = 125,
    totalOverride: Double? = null,
) {
    val result = evaluateProteinTracking(checkedSlots, slotGrams, targetMinGrams, targetMaxGrams)
    val colors = AtelierTheme.colors
    val type = AtelierTheme.typography
    val total = totalOverride ?: result.totalGrams.toDouble()
    val reached = total >= targetMinGrams
    val indicator = if (reached) colors.sage else colors.ochre
    Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("${grams(total)} g", color = if (reached) colors.sage else colors.ink, style = type.number)
        val status = when {
            total < targetMinGrams -> "今日目标"
            total <= targetMaxGrams -> "已达目标"
            else -> "已超过目标区间"
        }
        Text("$status · $targetMinGrams–$targetMaxGrams g", color = colors.secondaryInk, style = type.label)
        Row(
            Modifier.fillMaxWidth().semantics {
                progressBarRangeInfo = ProgressBarRangeInfo((total / targetMinGrams).toFloat().coerceIn(0f, 1f), 0f..1f)
            },
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            ProteinSlot.entries.forEach { slot ->
                val checked = slot in checkedSlots
                Column(
                    Modifier.weight(1f).heightIn(min = 48.dp)
                        .toggleable(checked, role = Role.Checkbox) { onToggle(slot) },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Box(Modifier.fillMaxWidth().height(2.dp).background(if (checked) indicator else colors.border))
                    val label = when (slot) {
                        ProteinSlot.BREAKFAST -> "早"
                        ProteinSlot.LUNCH -> "午"
                        ProteinSlot.SNACK -> "加餐"
                        ProteinSlot.DINNER -> "晚"
                    }
                    Text(label, color = colors.ink, style = type.label)
                    Text("${slotGrams[slot] ?: 0} g", color = colors.secondaryInk, style = type.label)
                }
            }
        }
    }
}
