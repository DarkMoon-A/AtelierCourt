package com.atelier.court.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters

@Database(
    entities = [
        ExerciseEntity::class, ExerciseMediaEntity::class,
        TrainingPlanEntity::class, PlanDayEntity::class, PlanDayExerciseEntity::class,
        EquipmentSwapRuleEntity::class,
        WorkoutSessionEntity::class, SetLogEntity::class,
        ProteinConfigEntity::class, ProteinDailyLogEntity::class, BasketballWarmupLogEntity::class,
        WeeklyReviewEntity::class, MonthlyReviewEntity::class,
        MedalEntity::class, MedalUnlockEntity::class, SparkLedgerEntity::class,
        RewardItemEntity::class, RewardRedemptionEntity::class,
    ],
    version = 4,
    exportSchema = true,
)
@TypeConverters(RoomConverters::class)
abstract class AtelierCourtDatabase : RoomDatabase() {
    abstract fun exercises(): ExerciseDao
    abstract fun exerciseMedia(): ExerciseMediaDao
    abstract fun trainingPlans(): TrainingPlanDao
    abstract fun planDays(): PlanDayDao
    abstract fun planDayExercises(): PlanDayExerciseDao
    abstract fun equipmentSwapRules(): EquipmentSwapRuleDao
    abstract fun workoutSessions(): WorkoutSessionDao
    abstract fun setLogs(): SetLogDao
    abstract fun proteinConfig(): ProteinConfigDao
    abstract fun proteinDailyLogs(): ProteinDailyLogDao
    abstract fun basketballWarmupLogs(): BasketballWarmupLogDao
    abstract fun weeklyReviews(): WeeklyReviewDao
    abstract fun monthlyReviews(): MonthlyReviewDao
    abstract fun medals(): MedalDao
    abstract fun medalUnlocks(): MedalUnlockDao
    abstract fun sparkLedger(): SparkLedgerDao
    abstract fun rewardItems(): RewardItemDao
    abstract fun rewardRedemptions(): RewardRedemptionDao
    abstract fun backup(): BackupDao
}
