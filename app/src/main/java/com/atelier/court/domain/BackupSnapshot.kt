package com.atelier.court.domain

import com.atelier.court.data.local.*
import kotlinx.serialization.Serializable

const val BACKUP_VERSION = 1

@Serializable
data class BackupSnapshot(
    val formatVersion: Int,
    val exercises: List<ExerciseEntity>,
    val exerciseMedia: List<ExerciseMediaEntity>,
    val trainingPlans: List<TrainingPlanEntity>,
    val planDays: List<PlanDayEntity>,
    val planDayExercises: List<PlanDayExerciseEntity>,
    val swapRules: List<EquipmentSwapRuleEntity>,
    val workoutSessions: List<WorkoutSessionEntity>,
    val setLogs: List<SetLogEntity>,
    val proteinConfig: List<ProteinConfigEntity>,
    val proteinDailyLogs: List<ProteinDailyLogEntity>,
    val basketballWarmups: List<BasketballWarmupLogEntity>,
    val weeklyReviews: List<WeeklyReviewEntity>,
    val monthlyReviews: List<MonthlyReviewEntity>,
    val medals: List<MedalEntity>,
    val medalUnlocks: List<MedalUnlockEntity>,
    val sparkLedger: List<SparkLedgerEntity>,
    val rewardItems: List<RewardItemEntity>,
    val rewardRedemptions: List<RewardRedemptionEntity>,
)
