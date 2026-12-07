package com.atelier.court

import com.atelier.court.data.local.*
import com.atelier.court.data.seed.StrengthSeeds
import com.atelier.court.domain.PlanEditorActions
import com.atelier.court.domain.PlanRules
import com.atelier.court.domain.TrainingPlans
import java.lang.reflect.Proxy
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test

class PlanEditorViewModelTest {
    @Test fun batchAddRetainsPickerOrderAndSeedsValidTargetsForTheTrainingDay() = runBlocking {
        val entries = MutableStateFlow(emptyList<PlanDayExerciseEntity>())
        val actions = PlanEditorActions(recordingPlans(entries))
        val step = StrengthSeeds.exercises.first { it.id == "low_step_up" }
        val plank = StrengthSeeds.exercises.first { it.id == "side_plank" }
        val custom = step.copy(id = "custom", unilateral = false, recommendedSets = 4)
        actions.append("day", listOf(step, plank, custom, step))
        assertEquals(listOf(step.id, plank.id, custom.id), entries.value.map { it.exerciseId })
        assertTrue(entries.value.all { it.planDayId == "day" })
        assertEquals(listOf(2, 2, 4), entries.value.map { it.target.sets })
        assertEquals(listOf(true, true, false), entries.value.map { it.target.unilateral })
        assertEquals(20, entries.value[1].target.minHoldSeconds)
        entries.value.forEach { PlanRules.validate(it.target) }
    }

    @Test fun movingExercisesReadsTheLatestOrderAndPersistsEveryId() = runBlocking {
        val sample = StrengthSeeds.exercises.take(3)
        val rows = MutableStateFlow(emptyList<PlanDayExerciseEntity>())
        val actions = PlanEditorActions(recordingPlans(rows))
        actions.append("day", sample)
        val ids = rows.value.map { it.id }
        actions.moveExercise("day", ids[2], -1)
        actions.moveExercise("day", ids[2], -1)
        actions.moveExercise("day", ids[2], -1)
        assertEquals(listOf(ids[2], ids[0], ids[1]), rows.value.map { it.id })
        assertEquals(listOf(1, 2, 3), rows.value.map { it.position })
    }

    @Test fun archiveGuardsLastPlanAndPromotesTheFallbackOnlyWhenNeeded() {
        val active = TrainingPlanEntity("one", "循环", PlanSchedule.ROTATING, isActive = true)
        val spare = TrainingPlanEntity("two", "按星期", PlanSchedule.WEEKDAYS)
        assertThrows(IllegalArgumentException::class.java) { PlanRules.archiveReplacement(active, null) }
        assertEquals(spare.copy(isActive = true), PlanRules.archiveReplacement(active, spare))
        assertNull(PlanRules.archiveReplacement(spare, active))
    }

    private fun recordingPlans(entries: MutableStateFlow<List<PlanDayExerciseEntity>>): TrainingPlans =
        Proxy.newProxyInstance(TrainingPlans::class.java.classLoader, arrayOf(TrainingPlans::class.java)) { _, method, args ->
            when (method.name) {
                "observeExercises" -> entries
                "appendExercises" -> {
                    @Suppress("UNCHECKED_CAST")
                    val pending = requireNotNull(args)[1] as List<PlanDayExerciseEntity>
                    val offset = entries.value.size
                    entries.value = entries.value + pending.mapIndexed { index, entry ->
                        entry.copy(id = entry.exerciseId, position = offset + index + 1)
                    }
                    Unit
                }
                "reorderExercises" -> {
                    @Suppress("UNCHECKED_CAST")
                    val order = requireNotNull(args)[1] as List<String>
                    entries.value = PlanRules.reorder(entries.value, order)
                    Unit
                }
                else -> error("Unexpected method ${method.name}")
            }
        } as TrainingPlans
}
