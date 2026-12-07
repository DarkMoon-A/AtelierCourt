package com.atelier.court.ui.components

import com.atelier.court.data.local.ProteinSlot

val DefaultProteinSlots: Map<ProteinSlot, Int> = mapOf(
    ProteinSlot.BREAKFAST to 20, ProteinSlot.LUNCH to 35,
    ProteinSlot.SNACK to 20, ProteinSlot.DINNER to 35,
)

enum class ProteinTargetStatus { BELOW, IN_RANGE, ABOVE }

data class ProteinProgress(
    val totalGrams: Int,
    val progress: Float,
    val status: ProteinTargetStatus,
) {
    val reachedMinimum: Boolean get() = status != ProteinTargetStatus.BELOW
}

fun evaluateProteinTracking(
    checkedSlots: Set<ProteinSlot>,
    slotGrams: Map<ProteinSlot, Int> = DefaultProteinSlots,
    targetMinGrams: Int = 110,
    targetMaxGrams: Int = 125,
): ProteinProgress {
    require(targetMinGrams > 0 && targetMaxGrams >= targetMinGrams)
    require(slotGrams.values.all { it >= 0 })
    val total = checkedSlots.sumOf { (slotGrams[it] ?: 0).toLong() }.coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
    val status = when {
        total < targetMinGrams -> ProteinTargetStatus.BELOW
        total <= targetMaxGrams -> ProteinTargetStatus.IN_RANGE
        else -> ProteinTargetStatus.ABOVE
    }
    return ProteinProgress(total, (total.toFloat() / targetMinGrams).coerceAtMost(1f), status)
}
