package com.atelier.court.data.local

import kotlinx.serialization.Serializable

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "training_plans", indices = [Index(value = ["isActive", "isArchived"])])
@Serializable
data class TrainingPlanEntity(
    @PrimaryKey val id: String,
    val name: String,
    val schedule: PlanSchedule,
    val description: String = "",
    @ColumnInfo(defaultValue = "0") val isBuiltIn: Boolean = false,
    @ColumnInfo(defaultValue = "0") val isActive: Boolean = false,
    @ColumnInfo(defaultValue = "0") val isArchived: Boolean = false,
)

@Entity(
    tableName = "plan_days",
    foreignKeys = [
        ForeignKey(entity = TrainingPlanEntity::class, parentColumns = ["id"], childColumns = ["planId"]),
    ],
    indices = [Index(value = ["planId", "position"]), Index(value = ["planId", "isoWeekday"])],
)
@Serializable
data class PlanDayEntity(
    @PrimaryKey val id: String,
    val planId: String,
    val position: Int,
    val isoWeekday: Int?,
    val title: String,
    val kind: PlanDayKind,
    val preferredTime: String? = null,
    val basketballNote: String? = null,
    val warmupMinutes: Int? = null,
    val warmupNote: String? = null,
    val stretchMinSeconds: Int? = null,
    val stretchMaxSeconds: Int? = null,
    val stretchNote: String? = null,
    @ColumnInfo(defaultValue = "0") val isArchived: Boolean = false,
)

@Entity(
    tableName = "plan_day_exercises",
    foreignKeys = [
        ForeignKey(entity = PlanDayEntity::class, parentColumns = ["id"], childColumns = ["planDayId"]),
        ForeignKey(entity = ExerciseEntity::class, parentColumns = ["id"], childColumns = ["exerciseId"]),
        ForeignKey(entity = ExerciseEntity::class, parentColumns = ["id"], childColumns = ["alternativeExerciseId"]),
    ],
    indices = [Index(value = ["planDayId", "position"]), Index("exerciseId"), Index("alternativeExerciseId")],
)
@Serializable
data class PlanDayExerciseEntity(
    @PrimaryKey val id: String,
    val planDayId: String,
    val exerciseId: String,
    val position: Int,
    val target: ExerciseTarget,
    val alternativeExerciseId: String? = null,
    val alternativeTarget: ExerciseTarget? = null,
    val note: String = "",
    val safetyNote: String? = null,
    @ColumnInfo(defaultValue = "0") val isMonthlyBenchmark: Boolean = false,
    @ColumnInfo(defaultValue = "0") val skipIfShoulderOrElbowDiscomfort: Boolean = false,
    @ColumnInfo(defaultValue = "0") val isArchived: Boolean = false,
    val volumeBaselineSets: Int? = null,
)

@Entity(
    tableName = "equipment_swap_rules",
    foreignKeys = [
        ForeignKey(entity = ExerciseEntity::class, parentColumns = ["id"], childColumns = ["sourceExerciseId"]),
        ForeignKey(entity = ExerciseEntity::class, parentColumns = ["id"], childColumns = ["mergedSourceExerciseId"]),
        ForeignKey(entity = ExerciseEntity::class, parentColumns = ["id"], childColumns = ["replacementExerciseId"]),
    ],
    indices = [Index("sourceExerciseId"), Index("mergedSourceExerciseId"), Index("replacementExerciseId")],
)
@Serializable
data class EquipmentSwapRuleEntity(
    @PrimaryKey val id: String,
    val sourceExerciseId: String,
    val mergedSourceExerciseId: String? = null,
    val replacementExerciseId: String,
    val title: String,
    val replacementTarget: ExerciseTarget? = null,
    val note: String = "",
    @ColumnInfo(defaultValue = "0") val reselectWeight: Boolean = false,
    @ColumnInfo(defaultValue = "0") val isBuiltIn: Boolean = false,
    @ColumnInfo(defaultValue = "0") val isArchived: Boolean = false,
)
