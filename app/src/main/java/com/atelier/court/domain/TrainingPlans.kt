package com.atelier.court.domain

import com.atelier.court.data.local.*
import kotlinx.coroutines.flow.Flow

interface TrainingPlans {
    fun observePlans(): Flow<List<TrainingPlanEntity>>
    fun observeDays(planId: String): Flow<List<PlanDayEntity>>
    fun observeExercises(dayId: String): Flow<List<PlanDayExerciseEntity>>
    suspend fun create(name: String, schedule: PlanSchedule, description: String = ""): TrainingPlanEntity
    suspend fun edit(planId: String, name: String, schedule: PlanSchedule, description: String): TrainingPlanEntity
    suspend fun activate(planId: String)
    suspend fun archive(planId: String)
    suspend fun clone(planId: String, name: String): TrainingPlanEntity
    suspend fun resetDefault(): TrainingPlanEntity
    suspend fun nextRotatingStrengthDay(planId: String): PlanDayEntity?
    suspend fun saveDay(day: PlanDayEntity): PlanDayEntity
    suspend fun archiveDay(dayId: String)
    suspend fun reorderDays(planId: String, orderedIds: List<String>)
    suspend fun appendExercises(dayId: String, entries: List<PlanDayExerciseEntity>)
    suspend fun editExercise(entry: PlanDayExerciseEntity)
    suspend fun archiveExercise(entryId: String)
    suspend fun reorderExercises(dayId: String, orderedIds: List<String>)
}

internal object PlanRules {
    fun archiveReplacement(plan: TrainingPlanEntity, available: TrainingPlanEntity?): TrainingPlanEntity? {
        val replacement = requireNotNull(available) { "至少保留一个可用训练计划。" }
        return if (plan.isActive) replacement.copy(isActive = true) else null
    }

    fun validate(target: ExerciseTarget) {
        require(target.sets in 1..8) { "目标组数须为 1–8。" }
        val reps = target.minReps != null || target.maxReps != null
        val holds = target.minHoldSeconds != null || target.maxHoldSeconds != null
        require(reps != holds) { "请填写次数区间或时长区间。" }
        if (reps) require(validRange(target.minReps, target.maxReps))
        if (holds) require(validRange(target.minHoldSeconds, target.maxHoldSeconds))
        require(target.restMinSeconds >= 0 && target.restMaxSeconds >= target.restMinSeconds)
        require(target.rirMin >= 0 && target.rirMax >= target.rirMin)
        require(target.startingWeightKg?.let { it.isFinite() && it >= 0 } != false)
    }

    fun reorder(entries: List<PlanDayExerciseEntity>, orderedIds: List<String>): List<PlanDayExerciseEntity> {
        val byId = entries.associateBy { it.id }
        require(orderedIds.size == byId.size && orderedIds.toSet() == byId.keys) {
            "排序须包含训练日的全部有效动作，且每个动作只出现一次。"
        }
        return orderedIds.mapIndexed { index, id -> byId.getValue(id).copy(position = index + 1) }
    }

    fun nextRotatingDay(days: List<PlanDayEntity>, lastDayId: String?): PlanDayEntity? {
        val strength = days.filter { !it.isArchived && it.kind == PlanDayKind.STRENGTH }
            .sortedWith(compareBy(PlanDayEntity::position, PlanDayEntity::id))
        if (strength.isEmpty()) return null
        val lastIndex = strength.indexOfFirst { it.id == lastDayId }
        return strength[(lastIndex + 1) % strength.size]
    }

    private fun validRange(min: Int?, max: Int?) = min != null && max != null && min > 0 && max >= min
}
