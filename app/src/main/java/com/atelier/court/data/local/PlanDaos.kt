package com.atelier.court.data.local

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface TrainingPlanDao {
    @Query("UPDATE training_plans SET isActive = 0 WHERE isActive = 1")
    suspend fun deactivateAll()

    @Query("SELECT * FROM training_plans WHERE isArchived = 0 ORDER BY isActive DESC, name, id")
    fun observeActiveCatalog(): Flow<List<TrainingPlanEntity>>

    @Query("SELECT * FROM training_plans WHERE isArchived = 0 AND id != :id ORDER BY name, id LIMIT 1")
    suspend fun nextAvailable(id: String): TrainingPlanEntity?

    @Query("SELECT * FROM training_plans WHERE id = :id")
    suspend fun findById(id: String): TrainingPlanEntity?

    @Upsert suspend fun upsert(plan: TrainingPlanEntity)

    @Query("UPDATE training_plans SET isArchived = 1, isActive = 0 WHERE id = :id")
    suspend fun archive(id: String): Int
}

@Dao
interface PlanDayDao {
    @Query("SELECT * FROM plan_days WHERE id = :id")
    suspend fun findById(id: String): PlanDayEntity?

    @Query("SELECT * FROM plan_days WHERE planId = :planId AND isArchived = 0 ORDER BY position, id")
    suspend fun listForPlan(planId: String): List<PlanDayEntity>

    @Query("SELECT * FROM plan_days WHERE planId = :planId AND isArchived = 0 ORDER BY position, id")
    fun observeForPlan(planId: String): Flow<List<PlanDayEntity>>

    @Upsert suspend fun upsert(day: PlanDayEntity)
    @Upsert suspend fun upsertAll(days: List<PlanDayEntity>)

    @Query("UPDATE plan_days SET isArchived = 1 WHERE id = :id")
    suspend fun archive(id: String): Int
}

@Dao
interface PlanDayExerciseDao {
    @Query("SELECT * FROM plan_day_exercises WHERE id = :id")
    suspend fun findById(id: String): PlanDayExerciseEntity?

    @Query("""
        SELECT entry.* FROM plan_day_exercises AS entry
        JOIN plan_days AS day ON day.id = entry.planDayId
        JOIN training_plans AS plan ON plan.id = day.planId
        WHERE entry.exerciseId = :exerciseId AND entry.isArchived = 0
          AND day.isArchived = 0 AND plan.isArchived = 0
          AND (entry.safetyNote IS NOT NULL OR entry.alternativeExerciseId IS NOT NULL)
        ORDER BY plan.isActive DESC, entry.id
    """)
    fun observeGuidance(exerciseId: String): Flow<List<PlanDayExerciseEntity>>

    @Query("""
        SELECT entry.* FROM plan_day_exercises AS entry
        INNER JOIN exercises ON exercises.id = entry.exerciseId
        WHERE entry.planDayId = :planDayId AND entry.isArchived = 0 AND exercises.isArchived = 0
        ORDER BY entry.position, entry.id
    """)
    suspend fun listForDay(planDayId: String): List<PlanDayExerciseEntity>

    @Query("""
        SELECT EXISTS(
            SELECT 1 FROM plan_day_exercises AS entry
            JOIN plan_days AS day ON day.id = entry.planDayId
            JOIN exercises ON exercises.id = entry.exerciseId
            WHERE day.planId = :planId AND day.isArchived = 0 AND entry.isArchived = 0
              AND exercises.isArchived = 0 AND entry.volumeBaselineSets IS NOT NULL
        )
    """)
    suspend fun hasVolumeIncrease(planId: String): Boolean

    @Query(
        """
        SELECT entry.* FROM plan_day_exercises AS entry
        INNER JOIN exercises ON exercises.id = entry.exerciseId
        WHERE entry.planDayId = :planDayId AND entry.isArchived = 0 AND exercises.isArchived = 0
        ORDER BY entry.position, entry.id
        """,
    )
    fun observeForDay(planDayId: String): Flow<List<PlanDayExerciseEntity>>

    @Upsert suspend fun upsert(exercise: PlanDayExerciseEntity)
    @Upsert suspend fun upsertAll(exercises: List<PlanDayExerciseEntity>)

    @Query("UPDATE plan_day_exercises SET isArchived = 1 WHERE id = :id")
    suspend fun archive(id: String): Int
}

@Dao
interface EquipmentSwapRuleDao {
    @Query("SELECT * FROM equipment_swap_rules WHERE id = :id")
    suspend fun findById(id: String): EquipmentSwapRuleEntity?

    @Query(
        """
        SELECT rule.* FROM equipment_swap_rules AS rule
        INNER JOIN exercises ON exercises.id = rule.replacementExerciseId
        WHERE rule.isArchived = 0 AND exercises.isArchived = 0
          AND (rule.sourceExerciseId = :exerciseId OR rule.mergedSourceExerciseId = :exerciseId)
        ORDER BY rule.isBuiltIn DESC, rule.id
        """,
    )
    fun observeForExercise(exerciseId: String): Flow<List<EquipmentSwapRuleEntity>>

    @Upsert suspend fun upsert(rule: EquipmentSwapRuleEntity)
    @Upsert suspend fun upsertAll(rules: List<EquipmentSwapRuleEntity>)

    @Query("UPDATE equipment_swap_rules SET isArchived = 1 WHERE id = :id")
    suspend fun archive(id: String): Int
}
