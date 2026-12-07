package com.atelier.court

import com.atelier.court.data.local.*
import com.atelier.court.ui.components.MuscleHighlightSpec
import com.atelier.court.ui.components.MuscleRegion.*
import com.atelier.court.ui.exercises.ExerciseFilter
import com.atelier.court.ui.exercises.LibraryEntry
import org.junit.Assert.*
import org.junit.Test

class ExerciseFilterTest {
    private val row = ExerciseEntity("chest_supported_row", "胸托划船", equipment = Equipment.MACHINE,
        tier = ScientificTier.S_PLUS, cue = "胸部贴垫。", isFavorite = true, isCustom = true)
    private val spec = MuscleHighlightSpec(setOf(UPPER_BACK), setOf(LATISSIMUS, BICEPS))

    @Test fun allCombinationsIntersectAndCountUsesOnlyActiveMatches() {
        val options = listOf(row, row.copy(id = "wrong_equipment", equipment = Equipment.CABLE),
            row.copy(id = "wrong_tier", tier = ScientificTier.S),
            row.copy(id = "not_favorite", isFavorite = false),
            row.copy(id = "not_custom", isCustom = false),
            row.copy(id = "wrong_keyword", name = "哈克深蹲"),
            row.copy(id = "wrong_region"),
            row.copy(id = "archived", isArchived = true))
            .map { LibraryEntry(it, if (it.id == "wrong_region") MuscleHighlightSpec(setOf(QUADRICEPS), emptySet()) else spec) }

        val filter = ExerciseFilter("  划船  斜方肌 ", LATISSIMUS, Equipment.MACHINE, ScientificTier.S_PLUS,
            ExerciseKind.STRENGTH, favoritesOnly = true, customOnly = true)

        assertEquals(listOf("chest_supported_row"), filter.apply(options).map { it.exercise.id })
        assertEquals(2, filter.copy(favoritesOnly = false).apply(options).size)
        assertEquals(2, filter.copy(customOnly = false).apply(options).size)
        assertEquals(7, ExerciseFilter().apply(options).size)
        assertTrue(filter.copy(kind = ExerciseKind.SHRED_WARMUP).apply(options).isEmpty())
    }

    @Test fun matchesEnglishIdAndChineseEquipmentWithoutLosingSecondaryMuscles() {
        val library = listOf(LibraryEntry(row, spec))
        assertEquals(1, ExerciseFilter(keyword = "ROW 固定器械", region = BICEPS).apply(library).size)
        assertTrue(ExerciseFilter(keyword = "ROW 哑铃").apply(library).isEmpty())
    }
}
