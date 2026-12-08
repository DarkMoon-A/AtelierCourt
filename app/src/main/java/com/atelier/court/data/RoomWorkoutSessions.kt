package com.atelier.court.data

import androidx.room.withTransaction
import com.atelier.court.data.local.*
import com.atelier.court.domain.*
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.UUID
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

internal class RoomWorkoutSessions @Inject constructor(
    private val db: AtelierCourtDatabase,
    private val catalog: TrainingCatalog,
    private val swaps: EquipmentSwapEngine,
    private val honors: RoomHonors,
) : WorkoutSessions {
    override suspend fun resume() = write {
        db.workoutSessions().findActive()?.let { ActiveWorkout(it, db.setLogs().listForSession(it.id)) }
    }

    override suspend fun start(dayId: String, date: LocalDate, now: Long, alternativeEntryIds: Set<String>) = write {
        check(db.workoutSessions().findActive() == null) { "请先继续或结束未完成的训练。" }
        val day = requireNotNull(db.planDays().findById(dayId)?.takeIf { !it.isArchived && it.kind == PlanDayKind.STRENGTH })
        val plan = requireNotNull(db.trainingPlans().findById(day.planId)?.takeUnless { it.isArchived })
        val entries = db.planDayExercises().listForDay(dayId)
        require(entries.isNotEmpty() && alternativeEntryIds.all { id -> entries.any { it.id == id } })
        val session = WorkoutSessionEntity(UUID.randomUUID().toString(), plan.id, day.id, plan.name, day.title, date, now)
        val sets = entries.flatMapIndexed { index, entry ->
            val alternate = entry.id in alternativeEntryIds
            val id = if (alternate) requireNotNull(entry.alternativeExerciseId) else entry.exerciseId
            val exercise = requireNotNull(db.exercises().findById(id)?.takeUnless { it.isArchived })
            val target = WorkoutExecution.effectiveTarget(id, if (alternate) requireNotNull(entry.alternativeTarget) else entry.target)
            val snapshot = WorkoutExercise(index + 1, id, exercise.name, target,
                originalExerciseId = entry.exerciseId.takeIf { alternate },
                note = listOfNotNull(entry.note.takeIf(String::isNotBlank), entry.safetyNote).joinToString("\n"),
                allowDiscomfortSkip = entry.skipIfShoulderOrElbowDiscomfort, planDayExerciseId = entry.id)
            createSets(session.id, snapshot, SetType.WORKING, 1..target.sets)
        }
        db.workoutSessions().upsert(session)
        db.setLogs().upsertAll(sets)
        ActiveWorkout(session, sets)
    }

    override suspend fun saveSet(sessionId: String, setId: String, input: SetInput, now: Long) = write {
        val session = active(sessionId)
        val set = requireNotNull(db.setLogs().findInSession(sessionId, setId))
        WorkoutRules.updateSet(set, input, now).also {
            db.setLogs().upsert(it)
            touch(session, now)
        }
    }

    override suspend fun saveGroup(sessionId: String, setId: String, input: SetInput, now: Long) = write {
        val session = active(sessionId)
        val group = groupRows(sessionId, setId)
        group.map { WorkoutRules.updateSet(it, input.copy(note = it.note), now) }.also {
            db.setLogs().upsertAll(it)
            touch(session, now)
        }
    }

    override suspend fun removeWarmupGroup(sessionId: String, setId: String, now: Long) = write {
        val session = active(sessionId)
        val group = groupRows(sessionId, setId)
        require(group.all { it.setType == SetType.WARMUP })
        for (row in group) db.setLogs().remove(row.id)
        touch(session, now)
    }

    override suspend fun swapPlannedAlternative(sessionId: String, position: Int, now: Long) = write {
        val session = active(sessionId)
        val rows = db.setLogs().listForSession(sessionId).filter { it.exercisePosition == position }
        val first = rows.first { it.setType == SetType.WORKING }
        val entry = requireNotNull(first.planDayExerciseIdSnapshot?.let { db.planDayExercises().findById(it) })
        val nextId = if (first.exerciseId == entry.exerciseId) requireNotNull(entry.alternativeExerciseId) else entry.exerciseId
        val exercise = requireNotNull(db.exercises().findById(nextId)?.takeUnless { it.isArchived })
        val planned = if (nextId == entry.exerciseId) entry.target else requireNotNull(entry.alternativeTarget)
        require(first.swapRuleId == null && rows.all(WorkoutRules::isUntouched)) { "请在记组前切换计划备选动作。" }
        val replacement = first.toExercise().copy(exerciseId = exercise.id, name = exercise.name,
            target = WorkoutExecution.effectiveTarget(exercise.id, planned), originalExerciseId = entry.exerciseId.takeIf { nextId != it })
        for (row in rows) db.setLogs().remove(row.id)
        db.setLogs().upsertAll(createSets(sessionId, replacement, SetType.WORKING, 1..planned.sets))
        touch(session, now)
    }

    private suspend fun groupRows(sessionId: String, setId: String): List<SetLogEntity> {
        val first = requireNotNull(db.setLogs().findInSession(sessionId, setId))
        return db.setLogs().listForSession(sessionId).filter {
            it.exercisePosition == first.exercisePosition && it.setType == first.setType && it.setNumber == first.setNumber
        }
    }

    override suspend fun addWarmup(sessionId: String, exercisePosition: Int, now: Long) = write {
        val session = active(sessionId)
        val rows = db.setLogs().listForSession(sessionId).filter { it.exercisePosition == exercisePosition }
        val working = rows.first { it.setType == SetType.WORKING }
        require(!working.isSkipped)
        val number = (rows.filter { it.setType == SetType.WARMUP }.maxOfOrNull { it.setNumber } ?: 0) + 1
        createSets(sessionId, working.toExercise(), SetType.WARMUP, number..number).also {
            db.setLogs().upsertAll(it)
            touch(session, now)
        }
    }

    override suspend fun removeWarmup(sessionId: String, setId: String, now: Long) = write {
        val session = active(sessionId)
        val row = requireNotNull(db.setLogs().findInSession(sessionId, setId))
        require(row.setType == SetType.WARMUP)
        db.setLogs().remove(setId)
        touch(session, now)
    }

    override suspend fun skipForDiscomfort(sessionId: String, exercisePosition: Int, skip: Boolean, now: Long) = write {
        val session = active(sessionId)
        val rows = db.setLogs().listForSession(sessionId)
            .filter { it.exercisePosition == exercisePosition && it.setType == SetType.WORKING && it.completedAtEpochMs == null }
        require(rows.isNotEmpty() && rows.all { it.allowDiscomfortSkip })
        db.setLogs().upsertAll(rows.map { it.copy(isSkipped = skip) })
        touch(session, now)
    }

    override suspend fun swap(sessionId: String, exercisePosition: Int, ruleId: String, now: Long) = write {
        val session = active(sessionId)
        val rule = requireNotNull(db.equipmentSwapRules().findById(ruleId))
        val replacement = requireNotNull(db.exercises().findById(rule.replacementExerciseId))
        applySwap(session, exercisePosition, rule, replacement, now)
    }

    override suspend fun swapScientific(sessionId: String, exercisePosition: Int, replacementId: String,
        now: Long, saveAsRule: Boolean) = write {
        val session = active(sessionId)
        val selected = db.setLogs().listForSession(sessionId).first { it.exercisePosition == exercisePosition }
        val source = requireNotNull(db.exercises().findById(selected.exerciseId))
        val replacement = requireNotNull(db.exercises().findById(replacementId))
        require(swaps.scientificAlternatives(source, listOf(replacement)).isNotEmpty())
        val rule = EquipmentSwapRuleEntity(UUID.randomUUID().toString(), source.id,
            replacementExerciseId = replacement.id, title = "${source.name} → ${replacement.name}",
            reselectWeight = true, note = "沿用目标组次和休息，重新试配重。")
        // Retain the replacement provenance even when the user did not save a reusable rule.
        db.equipmentSwapRules().upsert(rule.copy(isArchived = !saveAsRule))
        applySwap(session, exercisePosition, rule, replacement, now)
    }

    private suspend fun applySwap(session: WorkoutSessionEntity, exercisePosition: Int, rule: EquipmentSwapRuleEntity,
        replacement: ExerciseEntity, now: Long): SwapResult {
        val sessionId = session.id
        val rows = db.setLogs().listForSession(sessionId)
        val exercises = rows.filter { it.setType == SetType.WORKING }.distinctBy { it.exercisePosition }
            .map { it.toExercise() }
        val result = swaps.apply(exercises, exercisePosition, rule, replacement)
        val affected = rows.filter { it.exercisePosition in result.replacedPositions }
        check(affected.all(WorkoutRules::isUntouched)) { "替换会覆盖已输入的组记录，请先清空相关输入。" }
        for (row in affected) db.setLogs().remove(row.id)
        val replacementTarget = if ((rule.isBuiltIn && rule.replacementTarget != null) ||
            result.exercise.target.useDefaultRest == true && rule.replacementTarget == null
        ) WorkoutExecution.defaultTarget(replacement.id, result.exercise.target) else result.exercise.target
        val activeTarget = if (rule.replacementTarget == null) {
            val unilateral = PlanEditorActions.targetFor(replacement).unilateral
            replacementTarget.copy(unilateral = unilateral)
        } else replacementTarget
        val exercise = result.exercise.copy(target = activeTarget)
        db.setLogs().upsertAll(createSets(sessionId, exercise, SetType.WORKING, 1..exercise.target.sets))
        touch(session, now)
        return result.copy(exercise = exercise)
    }

    override suspend fun finish(sessionId: String, now: Long, note: String) = write {
        val existing = requireNotNull(db.workoutSessions().findById(sessionId))
        if (existing.status == WorkoutStatus.COMPLETED) return@write existing
        require(existing.status == WorkoutStatus.IN_PROGRESS)
        require(WorkoutRules.canFinish(db.setLogs().listForSession(sessionId))) { "请先完成训练的正式组。" }
        val time = maxOf(now, existing.lastUpdatedAt)
        existing.copy(status = WorkoutStatus.COMPLETED, finishedAtEpochMs = time, lastUpdatedAt = time, note = note).also {
            db.workoutSessions().upsert(it)
            honors.evaluateInTransaction(time, Instant.ofEpochMilli(time).atZone(ZoneId.systemDefault()).toLocalDate())
        }
    }

    override suspend fun abandon(sessionId: String, now: Long) = write {
        val session = active(sessionId)
        val time = maxOf(now, session.lastUpdatedAt)
        db.workoutSessions().upsert(session.copy(status = WorkoutStatus.ABANDONED, finishedAtEpochMs = time, lastUpdatedAt = time))
    }

    private suspend fun active(id: String) =
        requireNotNull(db.workoutSessions().findById(id)?.takeIf { it.status == WorkoutStatus.IN_PROGRESS })

    private suspend fun touch(session: WorkoutSessionEntity, now: Long) {
        db.workoutSessions().upsert(session.copy(lastUpdatedAt = maxOf(session.lastUpdatedAt, now)))
    }

    private fun createSets(sessionId: String, exercise: WorkoutExercise, type: SetType, numbers: IntRange) =
        WorkoutRules.setSlots(exercise, numbers).map { (number, side) ->
            SetLogEntity(UUID.randomUUID().toString(), sessionId, exercise.exerciseId, exercise.name, exercise.target,
                exercise.position, number, side, exercise.originalExerciseId, exercise.swapRuleId,
                setType = type, instructionSnapshot = exercise.note, allowDiscomfortSkip = exercise.allowDiscomfortSkip,
                planDayExerciseIdSnapshot = exercise.planDayExerciseId)
        }

    private fun SetLogEntity.toExercise() = WorkoutExercise(
        exercisePosition, exerciseId, exerciseNameSnapshot, targetSnapshot, originalExerciseId, swapRuleId,
        instructionSnapshot, allowDiscomfortSkip, planDayExerciseIdSnapshot,
    )

    private suspend fun <T> write(block: suspend () -> T): T = withContext(Dispatchers.IO) {
        catalog.prepare()
        db.withTransaction { block() }
    }
}
