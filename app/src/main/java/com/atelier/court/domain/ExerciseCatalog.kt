package com.atelier.court.domain

import com.atelier.court.data.local.*
import kotlinx.coroutines.flow.Flow

interface ExerciseCatalog {
    fun observeExercises(): Flow<List<ExerciseEntity>>
    fun observeMedia(exerciseId: String): Flow<List<ExerciseMediaEntity>>
    fun observeYouTubeReferences(): Flow<List<ExerciseMediaEntity>>
    fun observePlanGuidance(exerciseId: String): Flow<List<PlanDayExerciseEntity>>
    suspend fun save(exercise: ExerciseEntity, media: List<ExerciseMediaEntity>): ExerciseEntity
    suspend fun toggleFavorite(exerciseId: String)
    suspend fun archive(exerciseId: String)
}
