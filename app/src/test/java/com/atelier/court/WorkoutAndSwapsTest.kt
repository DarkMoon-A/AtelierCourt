package com.atelier.court

import com.atelier.court.data.local.*
import com.atelier.court.data.seed.PlanSeeds
import com.atelier.court.data.seed.StrengthSeeds
import com.atelier.court.domain.*
import org.junit.Assert.*
import org.junit.Test

class WorkoutAndSwapsTest {
    private val exercises = StrengthSeeds.exercises.associateBy { it.id }
    private val engine = EquipmentSwapEngine()

    private fun swap(ruleId: String, selectedId: String = PlanSeeds.swaps.single { it.id == ruleId }.sourceExerciseId): SwapResult {
        val rule = PlanSeeds.swaps.single { it.id == ruleId }
        val day = PlanSeeds.entries.first { it.exerciseId == selectedId }.planDayId
        val entries = PlanSeeds.entries.filter { it.planDayId == day }
        val snapshots = entries.map {
            WorkoutExercise(it.position, it.exerciseId, exercises.getValue(it.exerciseId).name,
                it.target, allowDiscomfortSkip = it.skipIfShoulderOrElbowDiscomfort)
        }
        return engine.apply(snapshots, entries.single { it.exerciseId == selectedId }.position, rule,
            exercises.getValue(rule.replacementExerciseId))
    }

    @Test fun legPressUsesPresetAndRowKeepsTargets() {
        val leg = swap("swap_leg_press").exercise
        assertEquals("goblet_squat", leg.exerciseId)
        assertEquals(repTarget, leg.target)
        val row = swap("swap_chest_supported_row").exercise
        assertEquals("incline_db_chest_supported_row", row.exerciseId)
        assertEquals(PlanSeeds.entries.single { it.exerciseId == "chest_supported_row" }.target, row.target)
    }

    @Test fun benchClearsBarbellWeightAndExplainsNewEquipment() {
        val result = swap("swap_bench")
        assertTrue(result.reselectWeight)
        assertEquals("machine_chest_press", result.exercise.exerciseId)
        assertNull(result.exercise.target.startingWeightKg)
        assertTrue(result.exercise.note.contains("重新"))
    }

    @Test fun sidePlankUsesTimerAndDistinctLeftAndRightSlots() {
        val replacement = swap("swap_core").exercise
        assertTrue(replacement.usesTimer)
        assertEquals(20, replacement.target.minHoldSeconds)
        assertEquals(30, replacement.target.maxHoldSeconds)
        assertEquals(listOf(1 to SetSide.LEFT, 1 to SetSide.RIGHT, 2 to SetSide.LEFT, 2 to SetSide.RIGHT),
            WorkoutRules.setSlots(replacement, 1..replacement.target.sets))
    }

    @Test fun tricepsMergesFromEitherSourceAndKeepsDiscomfortOption() {
        val a = swap("swap_triceps")
        val b = swap("swap_triceps", "overhead_cable_extension")
        assertEquals(a, b)
        assertEquals(setOf(4, 5), a.replacedPositions)
        assertEquals("db_overhead_extension", a.exercise.exerciseId)
        assertEquals(3, a.exercise.target.sets)
        assertEquals(10, a.exercise.target.minReps)
        assertEquals(15, a.exercise.target.maxReps)
        assertTrue(a.exercise.allowDiscomfortSkip)
    }

    @Test fun scientificLookupFiltersEquipmentArchivesTierAndMuscle() {
        val source = exercises.getValue("triceps_pushdown")
        val alternatives = engine.scientificAlternatives(source, exercises.values.toList(), setOf(Equipment.CABLE))
        assertEquals("overhead_cable_extension", alternatives.first().id)
        assertTrue(alternatives.all { it.equipment == Equipment.CABLE && it.id != source.id })
        assertTrue(engine.scientificAlternatives(source, listOf(alternatives.first().copy(isArchived = true))).isEmpty())
        val legs = engine.scientificAlternatives(exercises.getValue("leg_press"), exercises.values.toList())
        assertEquals("hack_squat", legs.first().id)
        assertFalse(legs.any { it.tier == ScientificTier.B })
    }

    @Test fun planRetainsEntryIdentityWhenReorderingAndCyclesStrengthDays() {
        val entries = PlanSeeds.entries.filter { it.planDayId == "day_b" }
        val reversedIds = entries.map { it.id }.reversed()
        val ordered = PlanRules.reorder(entries, reversedIds)
        assertEquals(reversedIds, ordered.map { it.id })
        assertEquals((1..4).toList(), ordered.map { it.position })
        assertEquals(entries.last().target, ordered.first().target)
        assertThrows(IllegalArgumentException::class.java) { PlanRules.reorder(entries, List(4) { entries.first().id }) }
        assertThrows(IllegalArgumentException::class.java) { PlanRules.validate(repTarget.copy(sets = 9)) }
        assertThrows(IllegalArgumentException::class.java) { PlanRules.validate(repTarget.copy(minHoldSeconds = 20, maxHoldSeconds = 30)) }
        assertEquals("day_a", PlanRules.nextRotatingDay(PlanSeeds.days, "day_c")?.id)
        assertEquals("day_b", PlanRules.nextRotatingDay(PlanSeeds.days, "day_a")?.id)
    }

    @Test fun unfinishedEditsRoundTripAndCompletedSetCanBeUnchecked() {
        val empty = set("draft", weight = null, reps = null, rir = null, checked = false)
        assertTrue(WorkoutRules.isUntouched(empty))
        val edited = WorkoutRules.updateSet(empty, SetInput(weightKg = 42.5, reps = 10, rirValue = 2, note = "轻松"), 100)
        assertEquals(42.5, edited.weightKg)
        assertEquals(2, edited.rirValue)
        assertNull(edited.completedAtEpochMs)
        assertFalse(WorkoutRules.isUntouched(edited))
        val checked = WorkoutRules.updateSet(edited, SetInput(reps = 10, completed = true), 110)
        assertEquals(110L, checked.completedAtEpochMs)
        assertEquals(110L, WorkoutRules.updateSet(checked, SetInput(reps = 9, completed = true), 120).completedAtEpochMs)
        assertEquals(checked, WorkoutRules.updateSet(checked, SetInput(reps = 2), 109))
        assertNull(WorkoutRules.updateSet(checked, SetInput(reps = 9), 120).completedAtEpochMs)
        assertThrows(IllegalArgumentException::class.java) { WorkoutRules.updateSet(empty, SetInput(completed = true), 110) }
        assertFalse(WorkoutRules.canFinish(listOf(checked, empty.copy(setNumber = 2))))
        assertTrue(WorkoutRules.canFinish(listOf(checked, empty.copy(setNumber = 2, isSkipped = true))))
        assertFalse(WorkoutRules.canFinish(listOf(checked.copy(setType = SetType.WARMUP))))
    }
}
