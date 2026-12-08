package com.atelier.court.domain

import com.atelier.court.data.local.*
import com.atelier.court.data.seed.PlanSeeds
import kotlinx.coroutines.flow.first
import javax.inject.Inject

internal class PlanEditorActions @Inject constructor(private val plans: TrainingPlans) {
    suspend fun append(dayId: String, exercises: List<ExerciseEntity>) {
        require(exercises.isNotEmpty()) { "请至少选择一个动作。" }
        require(exercises.none { it.isArchived }) { "动作已归档，请重新选择。" }
        plans.appendExercises(dayId, exercises.distinctBy { it.id }.map { exercise ->
            val seed = PlanSeeds.entries.firstOrNull { it.exerciseId == exercise.id }
            PlanDayExerciseEntity("", dayId, exercise.id, 0, targetFor(exercise),
                safetyNote = seed?.safetyNote,
                skipIfShoulderOrElbowDiscomfort = seed?.skipIfShoulderOrElbowDiscomfort == true)
        })
    }

    suspend fun moveExercise(dayId: String, entryId: String, offset: Int) {
        val ids = plans.observeExercises(dayId).first().map { it.id }
        reorder(ids, entryId, offset)?.let { plans.reorderExercises(dayId, it) }
    }

    suspend fun moveDay(planId: String, dayId: String, offset: Int) {
        val ids = plans.observeDays(planId).first().map { it.id }
        reorder(ids, dayId, offset)?.let { plans.reorderDays(planId, it) }
    }

    private fun reorder(ids: List<String>, id: String, offset: Int): List<String>? {
        val from = ids.indexOf(id)
        val to = from + offset
        if (from < 0 || to !in ids.indices || from == to) return null
        return ids.toMutableList().apply { add(to, removeAt(from)) }
    }

    companion object {
        fun targetFor(exercise: ExerciseEntity): ExerciseTarget {
            val seed = PlanSeeds.entries.firstOrNull { it.exerciseId == exercise.id || it.alternativeExerciseId == exercise.id }
            val preset = if (seed?.alternativeExerciseId == exercise.id) seed.alternativeTarget else seed?.target
            val default = preset ?: if (exercise.id in setOf("side_plank", "shred_plank", "shred_single_leg_plank",
                    "shred_side_plank", "shred_thread_plank")) {
                ExerciseTarget(2, minHoldSeconds = 20, maxHoldSeconds = 30, restMinSeconds = 60,
                    unilateral = exercise.id != "shred_plank")
            } else {
                ExerciseTarget(exercise.recommendedSets?.coerceIn(1, 8) ?: 3, minReps = 8, maxReps = 12, restMinSeconds = 90)
            }
            return WorkoutExecution.defaultTarget(exercise.id,
                default.copy(unilateral = exercise.unilateral ?: (default.unilateral || WorkoutExecution.knownUnilateral(exercise.id))))
        }
    }
}
