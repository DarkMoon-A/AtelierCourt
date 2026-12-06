@file:kotlinx.serialization.UseSerializers(BackupDateSerializer::class)

package com.atelier.court.data.local

import kotlinx.serialization.Serializable

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import java.time.LocalDate

@Entity(tableName = "weekly_reviews")
@Serializable
data class WeeklyReviewEntity(
    @PrimaryKey val weekStart: LocalDate,
    val averageMorningWeightKg: Double? = null,
    val waistCm: Double? = null,
    val intenseBasketballGames: Int = 0,
    val nextWeekChange: String = "",
    val snackTimeThatWorked: String = "",
    val dayMostLikelyToForgetSnack: String = "",
    val recoveryWentWell: Boolean? = null,
    val basketballWasUnaffected: Boolean? = null,
    val completedAtEpochMs: Long? = null,
)

@Entity(
    tableName = "monthly_reviews",
    foreignKeys = [
        ForeignKey(entity = ExerciseEntity::class, parentColumns = ["id"], childColumns = ["benchmarkExerciseId"]),
    ],
    indices = [Index("benchmarkExerciseId")],
)
@Serializable
data class MonthlyReviewEntity(
    @PrimaryKey val monthStart: LocalDate,
    val averageMorningWeightKg: Double? = null,
    val waistCm: Double? = null,
    val benchmarkExerciseId: String? = null,
    val benchmarkNameSnapshot: String? = null,
    val benchmarkWeightKg: Double? = null,
    val benchmarkReps: Int? = null,
    val basketballOrNextMonthNote: String = "",
)
