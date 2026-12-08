@file:kotlinx.serialization.UseSerializers(BackupDateSerializer::class)

package com.atelier.court.data.local

import kotlinx.serialization.Serializable

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import java.time.LocalDate

@Entity(
    tableName = "workout_sessions",
    foreignKeys = [
        ForeignKey(entity = TrainingPlanEntity::class, parentColumns = ["id"], childColumns = ["planId"]),
        ForeignKey(entity = PlanDayEntity::class, parentColumns = ["id"], childColumns = ["planDayId"]),
    ],
    indices = [Index("planId"), Index("planDayId"), Index("localDate")],
)
@Serializable
data class WorkoutSessionEntity(
    @PrimaryKey val id: String,
    val planId: String?,
    val planDayId: String?,
    val planNameSnapshot: String,
    val dayTitleSnapshot: String,
    val localDate: LocalDate,
    val startedAtEpochMs: Long,
    val finishedAtEpochMs: Long? = null,
    val status: WorkoutStatus = WorkoutStatus.IN_PROGRESS,
    val note: String = "",
    @ColumnInfo(defaultValue = "0") val lastUpdatedAt: Long = finishedAtEpochMs ?: startedAtEpochMs,
)

@Entity(
    tableName = "set_logs",
    foreignKeys = [
        ForeignKey(entity = WorkoutSessionEntity::class, parentColumns = ["id"], childColumns = ["sessionId"]),
        ForeignKey(entity = ExerciseEntity::class, parentColumns = ["id"], childColumns = ["exerciseId"]),
        ForeignKey(entity = ExerciseEntity::class, parentColumns = ["id"], childColumns = ["originalExerciseId"]),
        ForeignKey(entity = EquipmentSwapRuleEntity::class, parentColumns = ["id"], childColumns = ["swapRuleId"]),
    ],
    indices = [
        Index(value = ["sessionId", "exercisePosition", "isWarmup", "setNumber", "side"], unique = true),
        Index("exerciseId"), Index("originalExerciseId"), Index("swapRuleId"),
    ],
)
@Serializable
data class SetLogEntity(
    @PrimaryKey val id: String,
    val sessionId: String,
    val exerciseId: String,
    val exerciseNameSnapshot: String,
    val targetSnapshot: ExerciseTarget,
    val exercisePosition: Int,
    val setNumber: Int,
    val side: SetSide = SetSide.BOTH,
    val originalExerciseId: String? = null,
    val swapRuleId: String? = null,
    val weightKg: Double? = null,
    val reps: Int? = null,
    val holdSeconds: Int? = null,
    @ColumnInfo(name = "rir") val rirValue: Int? = null,
    val completedAtEpochMs: Long? = null,
    @ColumnInfo(name = "isWarmup", typeAffinity = ColumnInfo.INTEGER) val setType: SetType = SetType.WORKING,
    val note: String = "",
    @ColumnInfo(defaultValue = "''") val instructionSnapshot: String = "",
    @ColumnInfo(defaultValue = "0") val allowDiscomfortSkip: Boolean = false,
    @ColumnInfo(defaultValue = "0") val isSkipped: Boolean = false,
    val planDayExerciseIdSnapshot: String? = null,
    @ColumnInfo(defaultValue = "0") val lastEditedAt: Long = 0,
)

@Entity(tableName = "protein_config")
@Serializable
data class ProteinConfigEntity(
    @PrimaryKey val id: Int = 1,
    val targetMinGrams: Int,
    val targetMaxGrams: Int,
    val meals: List<ProteinMeal>,
    val guidance: String = "",
    @ColumnInfo(defaultValue = "0") val snackReminderEnabled: Boolean = false,
    val snackReminderMinute: Int? = null,
    @ColumnInfo(defaultValue = "30.0") val scoopPowderGrams: Double = 30.0,
    @ColumnInfo(defaultValue = "22.5") val scoopProteinGrams: Double = 22.5,
)

@Entity(tableName = "protein_daily_logs")
@Serializable
data class ProteinDailyLogEntity(
    @PrimaryKey val localDate: LocalDate,
    val meals: List<LoggedProteinMeal>,
    val targetMinGramsSnapshot: Int,
    val targetMaxGramsSnapshot: Int,
    val note: String = "",
)

@Entity(tableName = "basketball_warmup_logs", indices = [Index("localDate")])
@Serializable
data class BasketballWarmupLogEntity(
    @PrimaryKey val id: String,
    val localDate: LocalDate,
    val level: WarmupLevel,
    val startedAtEpochMs: Long,
    val completedAtEpochMs: Long? = null,
    val completedDrillIds: List<String> = emptyList(),
)
