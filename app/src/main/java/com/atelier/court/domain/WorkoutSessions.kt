package com.atelier.court.domain

import com.atelier.court.data.local.*
import java.time.LocalDate
import javax.inject.Inject

data class ActiveWorkout(val session: WorkoutSessionEntity, val sets: List<SetLogEntity>)

data class SetInput(
    val weightKg: Double? = null,
    val reps: Int? = null,
    val holdSeconds: Int? = null,
    val rirValue: Int? = null,
    val completed: Boolean = false,
    val note: String = "",
)

interface WorkoutSessions {
    suspend fun resume(): ActiveWorkout?
    suspend fun start(dayId: String, date: LocalDate, now: Long, alternativeEntryIds: Set<String> = emptySet()): ActiveWorkout
    suspend fun saveSet(sessionId: String, setId: String, input: SetInput, now: Long): SetLogEntity
    suspend fun saveGroup(sessionId: String, setId: String, input: SetInput, now: Long): List<SetLogEntity>
    suspend fun removeWarmupGroup(sessionId: String, setId: String, now: Long)
    suspend fun swapPlannedAlternative(sessionId: String, position: Int, now: Long)
    suspend fun addWarmup(sessionId: String, exercisePosition: Int, now: Long): List<SetLogEntity>
    suspend fun removeWarmup(sessionId: String, setId: String, now: Long)
    suspend fun skipForDiscomfort(sessionId: String, exercisePosition: Int, skip: Boolean, now: Long)
    suspend fun swap(sessionId: String, exercisePosition: Int, ruleId: String, now: Long): SwapResult
    suspend fun swapScientific(sessionId: String, exercisePosition: Int, replacementId: String,
        now: Long, saveAsRule: Boolean = false): SwapResult
    suspend fun finish(sessionId: String, now: Long, note: String = ""): WorkoutSessionEntity
    suspend fun abandon(sessionId: String, now: Long)
}

class ResumeActiveSessionUseCase @Inject constructor(private val sessions: WorkoutSessions) {
    suspend operator fun invoke(): ActiveWorkout? = sessions.resume()
}

internal object WorkoutRules {
    fun setSlots(exercise: WorkoutExercise, numbers: IntRange): List<Pair<Int, SetSide>> {
        val sides = if (exercise.target.unilateral) listOf(SetSide.LEFT, SetSide.RIGHT) else listOf(SetSide.BOTH)
        return numbers.flatMap { number -> sides.map { side -> number to side } }
    }

    fun updateSet(set: SetLogEntity, input: SetInput, now: Long): SetLogEntity {
        if (now < set.lastEditedAt) return set
        require(!set.isSkipped)
        require(input.weightKg?.let { it.isFinite() && it >= 0 } != false)
        require(input.reps?.let { it >= 0 } != false)
        require(input.holdSeconds?.let { it >= 0 } != false)
        require(input.rirValue?.let { it >= 0 } != false)
        val timed = set.targetSnapshot.minHoldSeconds != null
        val repsComplete = (input.reps ?: 0) > 0
        val holdComplete = (input.holdSeconds ?: 0) > 0
        if (input.completed) require(when {
            set.setType == SetType.WARMUP -> repsComplete || holdComplete
            timed -> holdComplete
            else -> repsComplete
        }) { "请先填写本组完成的次数或时长。" }
        return set.copy(weightKg = input.weightKg, reps = input.reps, holdSeconds = input.holdSeconds,
            rirValue = input.rirValue, completedAtEpochMs = if (input.completed) set.completedAtEpochMs ?: now else null,
            note = input.note, lastEditedAt = now)
    }

    fun canFinish(sets: List<SetLogEntity>): Boolean {
        val working = sets.filter { it.setType == SetType.WORKING }
        return working.any { it.completedAtEpochMs != null } &&
            working.all { it.completedAtEpochMs != null || it.isSkipped }
    }

    fun isUntouched(set: SetLogEntity) = set.completedAtEpochMs == null && !set.isSkipped &&
        set.reps == null && set.holdSeconds == null && set.rirValue == null && set.weightKg == null && set.note.isEmpty()
}
