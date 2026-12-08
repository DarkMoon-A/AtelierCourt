package com.atelier.court.domain

import com.atelier.court.data.local.ExerciseTarget
import com.atelier.court.data.local.SetLogEntity
import com.atelier.court.data.local.SetType
import com.atelier.court.data.seed.PlanSeeds

internal object WorkoutExecution {
    val benchIds = setOf("barbell_bench_press", "flat_barbell_bench_press")
    val squatIds = setOf("barbell_squat", "high_bar_squat", "low_bar_squat", "front_squat")
    val deadliftIds = setOf("barbell_deadlift", "deadlift", "conventional_deadlift", "sumo_deadlift")
    private val heavy = benchIds + squatIds + deadliftIds +
        setOf("leg_press", "inclined_leg_press", "hack_squat", "pendulum_squat", "smith_squat", "close_grip_bench_press")
    private val longUnilateral = setOf("low_step_up", "bulgarian_split_squat", "single_arm_db_row",
        "one_arm_db_row", "meadows_row", "kroc_row")

    private val otherUnilateral = setOf("pallof_press", "half_kneeling_single_lat_pulldown", "cross_body_lat_pulldown",
        "one_arm_db_overhead_extension", "side_seated_reverse_pec_deck", "arnold_side_lying_raise")

    fun knownUnilateral(id: String) = id in longUnilateral || id in otherUnilateral

    fun defaultRest(exerciseId: String) = if (exerciseId in heavy) 180 else 60

    fun defaultTarget(exerciseId: String, target: ExerciseTarget): ExerciseTarget {
        val seconds = defaultRest(exerciseId)
        return target.copy(restMinSeconds = seconds, restMaxSeconds = seconds, useDefaultRest = true)
    }

    fun prefersDefaultRest(id: String, target: ExerciseTarget): Boolean {
        target.useDefaultRest?.let { return it }
        val preset = PlanSeeds.entries.firstNotNullOfOrNull { entry ->
            when (id) {
                entry.exerciseId -> entry.target
                entry.alternativeExerciseId -> entry.alternativeTarget
                else -> null
            }
        }
        return preset != null && target.restMinSeconds == preset.restMinSeconds && target.restMaxSeconds == preset.restMaxSeconds
    }

    fun effectiveTarget(id: String, target: ExerciseTarget): ExerciseTarget =
        if (prefersDefaultRest(id, target)) defaultTarget(id, target) else target

    fun sideSeconds(exerciseId: String, target: ExerciseTarget, muscleLabels: List<String> = emptyList()): Int {
        val hold = target.minHoldSeconds
        if (hold != null) return hold + ((target.maxHoldSeconds ?: hold) - hold) / 2
        return if (exerciseId in longUnilateral || muscleLabels.any {
            it in setOf("股四头肌", "臀大肌", "臀中肌", "腘绳肌", "股二头肌")
        }) 35 else 30
    }

    fun workingSets(sets: List<SetLogEntity>) = sets.filter {
        it.setType == SetType.WORKING && it.completedAtEpochMs != null && !it.isSkipped
    }

    fun tonnage(sets: List<SetLogEntity>) = workingSets(sets).sumOf { (it.weightKg ?: 0.0) * (it.reps ?: 0) }

    fun logicalCount(sets: List<SetLogEntity>) =
        sets.groupBy { Triple(it.exercisePosition, it.setType, it.setNumber) }.count { (_, rows) ->
            rows.all { it.completedAtEpochMs != null && !it.isSkipped }
        }
}
