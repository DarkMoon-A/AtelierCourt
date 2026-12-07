package com.atelier.court.data.local

import kotlinx.serialization.Serializable

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "exercises",
    indices = [Index(value = ["kind", "isArchived"]), Index("name")],
)
@Serializable
data class ExerciseEntity(
    @PrimaryKey val id: String,
    val name: String,
    val kind: ExerciseKind = ExerciseKind.STRENGTH,
    val muscles: List<String> = emptyList(),
    val equipment: Equipment,
    val tier: ScientificTier? = null,
    val cue: String,
    val recommendedSets: Int? = null,
    val demoPhases: List<DemoPhaseSegment> = emptyList(),
    val warmupPrescriptions: List<WarmupPrescription> = emptyList(),
    val drillPosition: Int? = null,
    @ColumnInfo(defaultValue = "0") val isFavorite: Boolean = false,
    @ColumnInfo(defaultValue = "0") val isCustom: Boolean = false,
    @ColumnInfo(defaultValue = "0") val isArchived: Boolean = false,
    val externalCatalogId: String? = null,
    @ColumnInfo(defaultValue = "'[]'") val primaryMuscles: List<String> = emptyList(),
    @ColumnInfo(defaultValue = "'[]'") val secondaryMuscles: List<String> = emptyList(),
    val unilateral: Boolean? = null,
    @ColumnInfo(defaultValue = "''") val corrections: String = "",
)

@Entity(
    tableName = "exercise_media",
    foreignKeys = [
        ForeignKey(entity = ExerciseEntity::class, parentColumns = ["id"], childColumns = ["exerciseId"]),
    ],
    indices = [Index("exerciseId"), Index("topic"), Index("videoId")],
)
@Serializable
data class ExerciseMediaEntity(
    @PrimaryKey val id: String,
    val exerciseId: String? = null,
    val type: MediaType,
    val topic: MediaTopic,
    val title: String,
    val uri: String,
    val videoId: String? = null,
    @ColumnInfo(name = "phasesJson") val phases: List<DemoPhaseSegment> = emptyList(),
    val chapters: List<VideoChapter> = emptyList(),
    val note: String = "",
)
