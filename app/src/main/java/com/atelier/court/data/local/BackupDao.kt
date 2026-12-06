package com.atelier.court.data.local

import androidx.room.Dao
import androidx.room.Query

@Dao
interface BackupDao {
    @Query("SELECT * FROM exercises ORDER BY id")
    suspend fun exercises(): List<ExerciseEntity>

    @Query("SELECT * FROM exercise_media ORDER BY id")
    suspend fun exerciseMedia(): List<ExerciseMediaEntity>

    @Query("SELECT * FROM training_plans ORDER BY id")
    suspend fun trainingPlans(): List<TrainingPlanEntity>

    @Query("SELECT * FROM plan_days ORDER BY id")
    suspend fun planDays(): List<PlanDayEntity>

    @Query("SELECT * FROM plan_day_exercises ORDER BY id")
    suspend fun planDayExercises(): List<PlanDayExerciseEntity>

    @Query("SELECT * FROM equipment_swap_rules ORDER BY id")
    suspend fun swapRules(): List<EquipmentSwapRuleEntity>

    @Query("SELECT * FROM workout_sessions ORDER BY id")
    suspend fun workoutSessions(): List<WorkoutSessionEntity>

    @Query("SELECT * FROM set_logs ORDER BY id")
    suspend fun setLogs(): List<SetLogEntity>

    @Query("SELECT * FROM protein_config ORDER BY id")
    suspend fun proteinConfig(): List<ProteinConfigEntity>

    @Query("SELECT * FROM protein_daily_logs ORDER BY localDate")
    suspend fun proteinDailyLogs(): List<ProteinDailyLogEntity>

    @Query("SELECT * FROM basketball_warmup_logs ORDER BY id")
    suspend fun basketballWarmups(): List<BasketballWarmupLogEntity>

    @Query("SELECT * FROM weekly_reviews ORDER BY weekStart")
    suspend fun weeklyReviews(): List<WeeklyReviewEntity>

    @Query("SELECT * FROM monthly_reviews ORDER BY monthStart")
    suspend fun monthlyReviews(): List<MonthlyReviewEntity>

    @Query("SELECT * FROM medals ORDER BY archiveNumber, id")
    suspend fun medals(): List<MedalEntity>

    @Query("SELECT * FROM medal_unlocks ORDER BY medalId")
    suspend fun medalUnlocks(): List<MedalUnlockEntity>

    @Query("SELECT * FROM spark_ledger ORDER BY id")
    suspend fun sparkLedger(): List<SparkLedgerEntity>

    @Query("SELECT * FROM reward_items ORDER BY id")
    suspend fun rewardItems(): List<RewardItemEntity>

    @Query("SELECT * FROM reward_redemptions ORDER BY receiptNumber")
    suspend fun rewardRedemptions(): List<RewardRedemptionEntity>
}
