package com.atelier.court.domain

import com.atelier.court.data.local.*
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters
import javax.inject.Inject
import kotlin.math.abs

enum class ProgressionAction { HOLD, ADD_REPS, ADD_WEIGHT, ADD_SET }

data class ProgressionAdvice(
    val actionType: ProgressionAction,
    val suggestedWeightKg: Double?,
    val suggestedReps: Int?,
    val reasonText: String,
    val suggestedSets: Int? = null,
)

data class ProgressionAssessment(
    val estimated1RmKg: Double?,
    val doubleProgression: ProgressionAdvice,
    val volumeAdvice: ProgressionAdvice?,
)

data class ExercisePerformance(val session: WorkoutSessionEntity, val sets: List<SetLogEntity>)

class ProgressionEngine @Inject constructor() {
    fun assess(
        exerciseName: String,
        target: ExerciseTarget,
        history: List<ExercisePerformance>,
        reviews: List<WeeklyReviewEntity>,
        asOf: LocalDate,
        weightStepKg: Double = 2.5,
        canIncreaseVolume: Boolean = true,
    ): ProgressionAssessment {
        require(weightStepKg.isFinite() && weightStepKg > 0)
        val min = target.minReps
        val max = target.maxReps
        val ordered = history.filter { it.session.status == WorkoutStatus.COMPLETED && it.session.localDate <= asOf }
            .sortedWith(compareByDescending<ExercisePerformance> { it.session.localDate }
                .thenByDescending { it.session.startedAtEpochMs }.thenByDescending { it.session.id })
        val efforts = ordered.map { it to completeEffort(it, target) }
        val recent = efforts.take(2)
        val current = recent.firstOrNull()?.second
        val estimate = completedEstimate(ordered.firstOrNull()?.sets.orEmpty())
        val advice = when {
            min == null || max == null ->
                hold(null, null, "该动作按时长记录，继续在目标时长内保持动作稳定。")
            current == null ->
                hold(null, min, "上次尚无同目标的完整正式组记录，先按原目标完成各组。")
            current.minimumRir == null || current.minimumRir < target.rirMin || current.minimumReps < min ->
                hold(current.weight, min, "上次有组低于次数下限或余力不足、未记录，先巩固当前负荷。")
            current.minimumReps < max ->
                ProgressionAdvice(ProgressionAction.ADD_REPS, current.weight, current.minimumReps + 1,
                    "上次各组达到次数下限并保留足够余力，下次可先为次数最低的组增加 1 次。")
            current.weight != null && current.weight > 0 && recent.size == 2 &&
                recent.all { (_, effort) -> effort != null && effort.weight == current.weight &&
                    effort.minimumReps >= max && (effort.minimumRir ?: -1) >= maxOf(2, target.rirMin) } ->
                ProgressionAdvice(ProgressionAction.ADD_WEIGHT, current.weight + weightStepKg,
                    min, "最近 2 次同重量的正式组均达到次数上限且余力充足，下次可小幅加重并从次数下限开始。")
            else -> hold(current.weight, max, "上次已到次数上限，先按同一负荷巩固，连续达标并保留足够余力后再加重。")
        }

        val lastWeek = asOf.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)).minusWeeks(1)
        val firstWeek = lastWeek.minusWeeks(1)
        val readyWeeks = setOf(firstWeek, lastWeek).all { monday ->
            reviews.any { it.weekStart == monday && it.completedAtEpochMs != null &&
                it.recoveryWentWell == true && it.basketballWasUnaffected == true }
        }
        val window = efforts.filter { (workout, _) ->
            workout.session.localDate >= firstWeek && workout.session.localDate < lastWeek.plusWeeks(1)
        }.reversed()
        val eligibleEfforts = window.mapNotNull { it.second }
        val bothWeeksTrained = window.any { (workout, effort) -> workout.session.localDate < lastWeek && effort != null } &&
            window.any { (workout, effort) -> workout.session.localDate >= lastWeek && effort != null }
        val baseline = eligibleEfforts.firstOrNull()
        val plateau = bothWeeksTrained && eligibleEfforts.size == window.size &&
            baseline?.estimate != null && baseline.weight != null &&
            efforts.filter { (workout, _) -> workout.session.localDate >= firstWeek }.all { (_, effort) ->
                effort?.estimate != null && abs(effort.estimate - baseline.estimate) <= 0.0001 &&
                    effort.minimumReps == baseline.minimumReps && effort.weight == baseline.weight
            }
        val volume = if (canIncreaseVolume && target.sets < 8 && readyWeeks && plateau &&
            (current?.minimumRir ?: -1) >= target.rirMin && advice.actionType != ProgressionAction.ADD_WEIGHT
        ) ProgressionAdvice(ProgressionAction.ADD_SET, current?.weight, current?.minimumReps,
            "最近连续 2 周恢复顺畅、打球未受拖累，且${exerciseName}的重量和次数停滞，可尝试增加 1 组。",
            suggestedSets = target.sets + 1) else null

        return ProgressionAssessment(estimate, advice, volume)
    }

    private fun hold(weight: Double?, reps: Int?, reason: String) =
        ProgressionAdvice(ProgressionAction.HOLD, weight, reps, reason)

    private data class Effort(val weight: Double?, val minimumReps: Int, val minimumRir: Int?, val estimate: Double?)

    private fun completeEffort(workout: ExercisePerformance, target: ExerciseTarget): Effort? {
        val sets = workout.sets.filter { it.setType == SetType.WORKING && it.completedAtEpochMs != null && !it.isSkipped }
        val expectedSides = if (target.unilateral) setOf(SetSide.LEFT, SetSide.RIGHT) else setOf(SetSide.BOTH)
        if (sets.any { it.targetSnapshot.sets != target.sets || it.targetSnapshot.minReps != target.minReps ||
                it.targetSnapshot.maxReps != target.maxReps || it.targetSnapshot.unilateral != target.unilateral } ||
            sets.size != target.sets * expectedSides.size || sets.map { it.setNumber to it.side }.toSet() !=
            (1..target.sets).flatMap { number -> expectedSides.map { number to it } }.toSet()
        ) return null
        val reps = sets.map { it.reps?.takeIf { count -> count > 0 } ?: return null }
        val minimumRir = sets.mapNotNull { it.rirValue }.takeIf { it.size == sets.size }?.minOrNull()
        val weight = sets.map { it.weightKg }.distinct().singleOrNull()
        return Effort(weight, reps.min(), minimumRir, completedEstimate(sets))
    }

    companion object {
        fun epley(weightKg: Double, reps: Int): Double? =
            if (weightKg.isFinite() && weightKg > 0 && reps > 0)
                (weightKg * (1.0 + reps / 30.0)).takeIf(Double::isFinite) else null

        fun completedEstimate(sets: List<SetLogEntity>): Double? = sets.asSequence()
            .filter { it.setType == SetType.WORKING && it.completedAtEpochMs != null && !it.isSkipped }
            .mapNotNull { set -> epley(set.weightKg ?: 0.0, set.reps ?: 0) }
            .maxOrNull()
    }
}

interface TrainingProgression {
    suspend fun assess(entryId: String, asOf: LocalDate, weightStepKg: Double = 2.5): ProgressionAssessment
    suspend fun applyVolumeIncrease(entryId: String, asOf: LocalDate): PlanDayExerciseEntity
    suspend fun undoVolumeIncrease(entryId: String): PlanDayExerciseEntity
}

internal object VolumeAdjustment {
    fun apply(entry: PlanDayExerciseEntity, advice: ProgressionAdvice?): PlanDayExerciseEntity {
        require(advice?.actionType == ProgressionAction.ADD_SET && advice.suggestedSets == entry.target.sets + 1 &&
            entry.target.sets < 8 && entry.volumeBaselineSets == null) { "当前未满足加组条件。" }
        return entry.copy(target = entry.target.copy(sets = entry.target.sets + 1), volumeBaselineSets = entry.target.sets)
    }

    fun undo(entry: PlanDayExerciseEntity): PlanDayExerciseEntity {
        val original = requireNotNull(entry.volumeBaselineSets) { "当前动作没有可撤回的加组记录。" }
        check(entry.target.sets == original + 1)
        return entry.copy(target = entry.target.copy(sets = original), volumeBaselineSets = null)
    }
}
