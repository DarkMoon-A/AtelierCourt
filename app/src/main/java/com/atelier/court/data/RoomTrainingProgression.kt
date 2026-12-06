package com.atelier.court.data

import androidx.room.withTransaction
import com.atelier.court.data.local.*
import com.atelier.court.domain.ExercisePerformance
import com.atelier.court.domain.ProgressionEngine
import com.atelier.court.domain.ProgressionAssessment
import com.atelier.court.domain.TrainingProgression
import com.atelier.court.domain.VolumeAdjustment
import java.time.LocalDate
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

internal class RoomTrainingProgression @Inject constructor(
    private val db: AtelierCourtDatabase,
    private val engine: ProgressionEngine,
) : TrainingProgression {
    override suspend fun assess(entryId: String, asOf: LocalDate, weightStepKg: Double) = transaction {
        assess(entry(entryId), asOf, weightStepKg)
    }

    override suspend fun applyVolumeIncrease(entryId: String, asOf: LocalDate) = transaction {
        val entry = entry(entryId)
        VolumeAdjustment.apply(entry, assess(entry, asOf, 2.5).volumeAdvice)
            .also { db.planDayExercises().upsert(it) }
    }

    override suspend fun undoVolumeIncrease(entryId: String) = transaction {
        VolumeAdjustment.undo(entry(entryId))
            .also { db.planDayExercises().upsert(it) }
    }

    private suspend fun assess(entry: PlanDayExerciseEntity, asOf: LocalDate, weightStepKg: Double): ProgressionAssessment {
        val day = requireNotNull(db.planDays().findById(entry.planDayId))
        val exercise = requireNotNull(db.exercises().findById(entry.exerciseId))
        val logs = db.setLogs().listWorkingForCompletedSessions(day.id, exercise.id)
            .filter { set -> set.originalExerciseId == null &&
                (set.planDayExerciseIdSnapshot?.let { it == entry.id } ?: (set.exercisePosition == entry.position)) }
            .groupBy { it.sessionId }
        val history = db.workoutSessions().listCompletedForDay(day.id).mapNotNull { session ->
            logs[session.id]?.let { ExercisePerformance(session, it) }
        }
        return engine.assess(exercise.name, entry.target, history, db.backup().weeklyReviews(), asOf, weightStepKg,
            canIncreaseVolume = entry.isMonthlyBenchmark && !db.planDayExercises().hasVolumeIncrease(day.planId))
    }

    private suspend fun entry(id: String): PlanDayExerciseEntity {
        val entry = requireNotNull(db.planDayExercises().findById(id)?.takeUnless { it.isArchived })
        val day = requireNotNull(db.planDays().findById(entry.planDayId)?.takeUnless { it.isArchived })
        require(db.trainingPlans().findById(day.planId)?.isArchived == false)
        require(db.exercises().findById(entry.exerciseId)?.isArchived == false)
        return entry
    }

    private suspend fun <T> transaction(block: suspend () -> T): T =
        withContext(Dispatchers.IO) { db.withTransaction { block() } }
}
