package com.atelier.court.data

import androidx.room.withTransaction
import com.atelier.court.data.local.*
import com.atelier.court.data.seed.PlanSeeds
import com.atelier.court.data.seed.StrengthSeeds
import com.atelier.court.domain.PlanRules
import com.atelier.court.domain.TrainingCatalog
import com.atelier.court.domain.TrainingPlans
import java.util.UUID
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext

internal class RoomTrainingPlans @Inject constructor(
    private val db: AtelierCourtDatabase,
    private val catalog: TrainingCatalog,
) : TrainingPlans {
    override fun observePlans() = db.trainingPlans().observeActiveCatalog().flowOn(Dispatchers.IO)
    override fun observeDays(planId: String) = db.planDays().observeForPlan(planId).flowOn(Dispatchers.IO)
    override fun observeExercises(dayId: String) = db.planDayExercises().observeForDay(dayId).flowOn(Dispatchers.IO)

    override suspend fun create(name: String, schedule: PlanSchedule, description: String) = write {
        TrainingPlanEntity(newId(), title(name), schedule, description).also { db.trainingPlans().upsert(it) }
    }

    override suspend fun edit(planId: String, name: String, schedule: PlanSchedule, description: String) = write {
        val plan = plan(planId)
        val days = db.planDays().listForPlan(planId)
        if (schedule == PlanSchedule.WEEKDAYS) require(days.all { it.isoWeekday?.let { weekday -> weekday in 1..7 } == true }) {
            "切换前请为所有训练日指定星期。"
        }
        plan.copy(name = title(name), schedule = schedule, description = description)
            .also { db.trainingPlans().upsert(it) }
    }

    override suspend fun activate(planId: String) = write {
        val plan = plan(planId)
        db.trainingPlans().deactivateAll()
        db.trainingPlans().upsert(plan.copy(isActive = true))
    }

    override suspend fun archive(planId: String) = write {
        val current = plan(planId)
        val replacement = PlanRules.archiveReplacement(current, db.trainingPlans().nextAvailable(planId))
        db.trainingPlans().archive(planId)
        replacement?.let { db.trainingPlans().upsert(it) }
        Unit
    }

    override suspend fun clone(planId: String, name: String) = write {
        val source = plan(planId)
        val clone = source.copy(id = newId(), name = title(name), isBuiltIn = false, isActive = false)
        db.trainingPlans().upsert(clone)
        for (day in db.planDays().listForPlan(source.id)) {
            copyDay(day, clone.id, db.planDayExercises().listForDay(day.id))
        }
        clone
    }

    override suspend fun resetDefault() = write {
        val referencedIds = PlanSeeds.entries.flatMap { listOfNotNull(it.exerciseId, it.alternativeExerciseId) }.toSet()
        for (seed in StrengthSeeds.exercises.filter { it.id in referencedIds }) {
            val current = db.exercises().findById(seed.id)
            if (current == null || current.isArchived) db.exercises().upsert(current?.copy(isArchived = false) ?: seed)
        }
        db.trainingPlans().deactivateAll()
        db.trainingPlans().upsert(PlanSeeds.plan)
        for (day in db.planDays().listForPlan(PlanSeeds.DEFAULT_PLAN_ID)) db.planDays().archive(day.id)
        for (day in PlanSeeds.days) {
            copyDay(day, PlanSeeds.DEFAULT_PLAN_ID, PlanSeeds.entries.filter { it.planDayId == day.id })
        }
        PlanSeeds.plan
    }

    override suspend fun nextRotatingStrengthDay(planId: String) = write {
        require(plan(planId).schedule == PlanSchedule.ROTATING)
        val days = db.planDays().listForPlan(planId)
        val previous = db.workoutSessions().lastCompletedDayId(planId)
        PlanRules.nextRotatingDay(days, previous)
    }

    override suspend fun saveDay(day: PlanDayEntity) = write {
        val plan = plan(day.planId)
        val previous = db.planDays().findById(day.id)
        require(previous == null || (previous.planId == day.planId && !previous.isArchived))
        require(day.isoWeekday == null || day.isoWeekday in 1..7)
        require(plan.schedule != PlanSchedule.WEEKDAYS || day.isoWeekday != null)
        require(day.warmupMinutes?.let { it >= 0 } != false)
        require(day.stretchMinSeconds?.let { it > 0 && (day.stretchMaxSeconds ?: 0) >= it }
            ?: (day.stretchMaxSeconds == null))
        val position = previous?.position ?: ((db.planDays().listForPlan(day.planId).maxOfOrNull { it.position } ?: 0) + 1)
        day.copy(id = day.id.ifBlank(::newId), title = title(day.title), position = position, isArchived = false)
            .also { db.planDays().upsert(it) }
    }

    override suspend fun archiveDay(dayId: String) = write {
        day(dayId)
        db.planDays().archive(dayId)
        Unit
    }

    override suspend fun reorderDays(planId: String, orderedIds: List<String>) = write {
        require(plan(planId).schedule == PlanSchedule.ROTATING)
        val days = db.planDays().listForPlan(planId).associateBy { it.id }
        require(orderedIds.size == days.size && orderedIds.toSet() == days.keys) { "训练日已变更，请重试排序。" }
        db.planDays().upsertAll(orderedIds.mapIndexed { index, id ->
            days.getValue(id).copy(position = index + 1)
        })
    }

    override suspend fun appendExercises(dayId: String, entries: List<PlanDayExerciseEntity>) = write {
        day(dayId)
        val offset = db.planDayExercises().listForDay(dayId).maxOfOrNull { it.position } ?: 0
        val copies = entries.mapIndexed { index, entry ->
            validate(entry)
            entry.copy(id = newId(), planDayId = dayId, position = offset + index + 1,
                isArchived = false, volumeBaselineSets = null)
        }
        db.planDayExercises().upsertAll(copies)
    }

    override suspend fun editExercise(entry: PlanDayExerciseEntity) = write {
        val previous = activeEntry(entry.id)
        require(entry.planDayId == previous.planDayId && entry.exerciseId == previous.exerciseId)
        validate(entry, previous.alternativeExerciseId)
        db.planDayExercises().upsert(entry.copy(position = previous.position, isArchived = false,
            volumeBaselineSets = previous.volumeBaselineSets?.takeIf { previous.target.sets == entry.target.sets }))
    }

    override suspend fun archiveExercise(entryId: String) = write {
        activeEntry(entryId)
        db.planDayExercises().archive(entryId)
        Unit
    }

    override suspend fun reorderExercises(dayId: String, orderedIds: List<String>) = write {
        day(dayId)
        val ordered = PlanRules.reorder(db.planDayExercises().listForDay(dayId), orderedIds)
        db.planDayExercises().upsertAll(ordered)
    }

    private suspend fun copyDay(day: PlanDayEntity, planId: String, entries: List<PlanDayExerciseEntity>) {
        val copy = day.copy(id = newId(), planId = planId)
        db.planDays().upsert(copy)
        db.planDayExercises().upsertAll(entries.map {
            it.copy(id = newId(), planDayId = copy.id, volumeBaselineSets = null)
        })
    }

    private suspend fun validate(entry: PlanDayExerciseEntity, retainedAlternative: String? = null) {
        PlanRules.validate(entry.target)
        require(db.exercises().findById(entry.exerciseId)?.isArchived == false) { "动作已归档，请重新选择。" }
        require((entry.alternativeExerciseId == null) == (entry.alternativeTarget == null))
        entry.alternativeExerciseId?.let {
            val alternate = db.exercises().findById(it)
            require(it != entry.exerciseId && alternate != null && (!alternate.isArchived || it == retainedAlternative))
        }
        entry.alternativeTarget?.let(PlanRules::validate)
    }

    private suspend fun plan(id: String) = requireNotNull(db.trainingPlans().findById(id)?.takeUnless { it.isArchived })
    private suspend fun day(id: String) = requireNotNull(db.planDays().findById(id)?.takeUnless { it.isArchived })
        .also { plan(it.planId) }
    private suspend fun activeEntry(id: String) =
        requireNotNull(db.planDayExercises().findById(id)?.takeUnless { it.isArchived }).also { day(it.planDayId) }
    private fun title(value: String) = value.trim().also { require(it.isNotEmpty()) }
    private fun newId() = UUID.randomUUID().toString()

    private suspend fun <T> write(block: suspend () -> T): T = withContext(Dispatchers.IO) {
        catalog.prepare()
        db.withTransaction { block() }
    }
}
