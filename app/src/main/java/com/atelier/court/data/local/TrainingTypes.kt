package com.atelier.court.data.local

import kotlinx.serialization.Serializable

enum class ExerciseKind { STRENGTH, SHRED_WARMUP, SHOOTING_DRILL }

enum class ScientificTier(val label: String) {
    S_PLUS("S+"), S("S"), A_PLUS("A+"), A("A"), B("B"),
}

enum class Equipment {
    BODYWEIGHT, BARBELL, DUMBBELL, EZ_BAR, CABLE, MACHINE, LEG_PRESS,
    HACK_SQUAT, PENDULUM_SQUAT, SMITH_MACHINE, PULL_UP_BAR, BENCH,
    STEP, BASKETBALL,
}

enum class MediaType { MODEL_3D_GLB, LOCAL_VIDEO, YOUTUBE_SEGMENT, EXTERNAL_URL }

@Serializable
enum class MediaTopic {
    GENERAL, EXERCISE_DEMO, HYPERTROPHY, BACK, SHOULDERS, TRICEPS, QUADS,
    SHRED_WARMUP, MONTHLY_REVIEW, SHOOTING, WARMUP_AND_STRETCH, NUTRITION, PROGRAMMING,
}

enum class PlanSchedule { WEEKDAYS, ROTATING }

enum class PlanDayKind { STRENGTH, ACTIVE_RECOVERY, FLEXIBLE, BASKETBALL }

enum class WorkoutStatus { IN_PROGRESS, COMPLETED, ABANDONED }

enum class SetSide { BOTH, LEFT, RIGHT }
enum class SetType { WARMUP, WORKING }

@Serializable
enum class DemoPhase { SETUP, ECCENTRIC, STRETCH, CONCENTRIC }

@Serializable
data class DemoPhaseSegment(
    val phase: DemoPhase,
    val cue: String,
    val startMs: Long? = null,
    val endMs: Long? = null,
    val tempoMinSeconds: Int? = null,
    val tempoMaxSeconds: Int? = null,
)

@Serializable
data class VideoChapter(
    val title: String,
    val startSeconds: Int,
    val endSeconds: Int? = null,
    val exerciseId: String? = null,
)

@Serializable
data class ExerciseTarget(
    val sets: Int,
    val minReps: Int? = null,
    val maxReps: Int? = null,
    val minHoldSeconds: Int? = null,
    val maxHoldSeconds: Int? = null,
    val restMinSeconds: Int,
    val restMaxSeconds: Int = restMinSeconds,
    val rirMin: Int = 2,
    val rirMax: Int = 3,
    val unilateral: Boolean = false,
    val startingWeightKg: Double? = null,
    val useDefaultRest: Boolean? = null,
)

@Serializable
enum class WarmupLevel { LEVEL_1, LEVEL_2 }

@Serializable
data class WarmupPrescription(
    val level: WarmupLevel,
    val position: Int,
)

@Serializable
enum class ProteinSlot { BREAKFAST, LUNCH, SNACK, DINNER }

@Serializable
data class ProteinMeal(
    val slot: ProteinSlot,
    val targetGrams: Int,
    val example: String,
    val windowStartMinute: Int? = null,
    val windowEndMinute: Int? = null,
    val alternatives: List<String> = emptyList(),
)

@Serializable
data class LoggedProteinMeal(
    val slot: ProteinSlot, val grams: Double, val note: String = "",
    val foodId: String? = null, val entryId: String? = null,
    val carbsGrams: Double = 0.0, val fatGrams: Double = 0.0, val kcal: Int = 0, val waterMl: Int = 0,
)

enum class MedalRule {
    FIRST_STRENGTH_SESSION, FIRST_PERSONAL_RECORD, FULL_PLAN_WEEK, PROTEIN_STREAK,
    SHRED_COMPLETIONS, SWAP_COMPLETION, BENCHMARK_MONTHS, STRENGTH_AND_BASKETBALL_WEEK,
    WEEKLY_REVIEW_STREAK, STRENGTH_SESSION_COUNT, CUSTOM_PLAN_OR_EXERCISE, CUSTOM,
    WEIGHTED_EXERCISE_MONTHS, SESSION_TONNAGE, BENCH_REPS, SQUAT_REPS, DEADLIFT_REPS,
    COURT_ONLY_STREAK, LATE_TRAINING, STRENGTH_INACTIVITY, FULL_INACTIVITY, TRAINING_RETURN,
}

enum class MedalEmblem {
    DOT, FRACTURE, GRID, RINGS, COMPASS, SWITCH, STONE, COURT, SPIRAL, DECAGON, ARCH, CROWN,
}

enum class SparkEvent(val points: Int, val pointsCapPerWorkout: Int? = null) {
    STRENGTH_COMPLETED(30), PROTEIN_TARGET_MET(15), SHRED_COMPLETED(15), WEEKLY_REVIEW(25),
    PERSONAL_RECORD(10, pointsCapPerWorkout = 20), MEDAL_UNLOCKED(25),
}
