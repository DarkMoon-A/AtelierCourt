package com.atelier.court

import com.atelier.court.data.local.*
import com.atelier.court.domain.*
import java.time.LocalDate
import org.junit.Assert.*
import org.junit.Test

class ProgressionTest {
    private val engine = ProgressionEngine()
    private val previousMonday = trainingDate.minusWeeks(1)
    private val earlierMonday = trainingDate.minusWeeks(2)

    private fun effort(id: String, date: LocalDate, reps: Int, rir: Int? = 2, weight: Double = 40.0) =
        ExercisePerformance(workout(id, date), (1..3).map { set(id, it, reps = reps, rir = rir, weight = weight) })

    private fun review(monday: LocalDate, recovery: Boolean = true, ball: Boolean = true) =
        WeeklyReviewEntity(monday, recoveryWentWell = recovery, basketballWasUnaffected = ball, completedAtEpochMs = 1)

    private fun assess(history: List<ExercisePerformance>, reviews: List<WeeklyReviewEntity> = emptyList(),
        canIncrease: Boolean = true) =
        engine.assess("胸托划船", repTarget, history, reviews, trainingDate, weightStepKg = 1.25,
            canIncreaseVolume = canIncrease)

    @Test fun epleyAndDoubleProgressionUseCompletedWorkingSetsOnly() {
        val earlier = effort("a", earlierMonday, 12)
        val latest = effort("b", previousMonday, 12)
        val warmup = set("b", weight = 100.0, reps = 20, type = SetType.WARMUP)
        val draft = effort("c", trainingDate, 8).let { it.copy(session = it.session.copy(status = WorkoutStatus.IN_PROGRESS)) }
        val result = assess(listOf(draft, latest.copy(sets = latest.sets + warmup), earlier))
        assertEquals(56.0, result.estimated1RmKg!!, 1e-8)
        assertEquals(ProgressionAction.ADD_WEIGHT, result.doubleProgression.actionType)
        assertEquals(41.25, result.doubleProgression.suggestedWeightKg)
        assertEquals(8, result.doubleProgression.suggestedReps)
        assertTrue(result.doubleProgression.reasonText.contains("最近 2 次"))
        assertNull(ProgressionEngine.epley(0.0, 10))
    }

    @Test fun repsIncreaseBeforeWeightAndUnknownRirOrIncompleteGroupsHold() {
        assertEquals(ProgressionAction.ADD_REPS, assess(listOf(effort("a", earlierMonday, 10))).doubleProgression.actionType)
        val noRir = effort("b", previousMonday, 12, rir = null)
        assertEquals(ProgressionAction.HOLD,
            assess(listOf(effort("a", earlierMonday, 12), noRir)).doubleProgression.actionType)
        val incomplete = noRir.copy(sets = noRir.sets.take(2))
        assertEquals(ProgressionAction.HOLD, assess(listOf(incomplete)).doubleProgression.actionType)
        val latest = effort("c", trainingDate, 12)
        val skipped = latest.copy(sets = latest.sets.map { it.copy(completedAtEpochMs = null, isSkipped = true) })
        assertEquals(ProgressionAction.HOLD, assess(listOf(skipped, effort("b", previousMonday, 12),
            effort("a", earlierMonday, 12))).doubleProgression.actionType)
    }

    @Test fun volumeIncreaseRequiresBothConsecutiveWeeksTwoCompletedEffortsAndNoProgress() {
        val reviews = listOf(review(earlierMonday), review(previousMonday))
        val data = listOf(effort("a", earlierMonday, 10), effort("b", previousMonday, 10))
        assertEquals(4, assess(data, reviews).volumeAdvice?.suggestedSets)
        assertTrue(assess(data, reviews).volumeAdvice!!.reasonText.contains("胸托划船"))
        assertNull(assess(data, reviews.take(1)).volumeAdvice)
        assertNull(assess(data, listOf(review(earlierMonday), review(previousMonday, ball = false))).volumeAdvice)
        assertNull(assess(data, listOf(review(earlierMonday, recovery = false), review(previousMonday))).volumeAdvice)
        assertNull(assess(data, listOf(review(earlierMonday.minusWeeks(1)), review(previousMonday))).volumeAdvice)
        assertNull(assess(data.takeLast(1), reviews).volumeAdvice)
        assertNull(assess(data + effort("c", trainingDate, 12, 2, 42.0), reviews).volumeAdvice)
        assertNull(assess(listOf(effort("a", earlierMonday, 10, rir = 1), effort("b", previousMonday, 10, rir = 1)), reviews).volumeAdvice)
        assertNull(assess(data, reviews, canIncrease = false).volumeAdvice)
    }

    @Test fun volumeIncreaseAndUndoPreserveTheRestOfThePrescription() {
        val entry = PlanDayExerciseEntity("row", "day_b", "chest_supported_row", 1, repTarget)
        val advice = ProgressionAdvice(ProgressionAction.ADD_SET, 40.0, 10, "恢复顺畅且停滞", 4)
        val applied = VolumeAdjustment.apply(entry, advice)
        assertEquals(repTarget.copy(sets = 4), applied.target)
        assertEquals(3, applied.volumeBaselineSets)
        assertEquals(entry, VolumeAdjustment.undo(applied))
        assertThrows(IllegalArgumentException::class.java) { VolumeAdjustment.apply(applied, advice.copy(suggestedSets = 5)) }
    }

    @Test fun unilateralMustCompleteBothSidesForBothSessions() {
        val target = repTarget.copy(unilateral = true)
        val prior = effort("a", earlierMonday, 12)
        val sets = (1..3).flatMap { number -> listOf(SetSide.LEFT, SetSide.RIGHT)
            .map { set("a", number, target = target, reps = 12, side = it) } }
        val result = engine.assess("单侧动作", target, listOf(prior.copy(sets = sets.dropLast(1))), emptyList(), trainingDate)
        assertEquals(ProgressionAction.HOLD, result.doubleProgression.actionType)
    }
}
