package com.atelier.court.data.local

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface ExerciseDao {
    @Query("SELECT * FROM exercises WHERE isArchived = 0 ORDER BY kind, name, id")
    fun observeActive(): Flow<List<ExerciseEntity>>

    @Query("SELECT * FROM exercises WHERE id = :id")
    suspend fun findById(id: String): ExerciseEntity?

    @Upsert suspend fun upsert(exercise: ExerciseEntity)
    @Upsert suspend fun upsertAll(exercises: List<ExerciseEntity>)

    @Query("UPDATE exercises SET isFavorite = :favorite WHERE id = :id AND isArchived = 0")
    suspend fun setFavorite(id: String, favorite: Boolean): Int

    @Query("UPDATE exercises SET isArchived = 1 WHERE id = :id")
    suspend fun archive(id: String): Int
}

@Dao
interface ExerciseMediaDao {
    @Query("SELECT * FROM exercise_media WHERE exerciseId = :exerciseId ORDER BY type, id")
    fun observeForExercise(exerciseId: String): Flow<List<ExerciseMediaEntity>>

    @Query("SELECT * FROM exercise_media WHERE exerciseId = :exerciseId ORDER BY type, id")
    suspend fun listForExercise(exerciseId: String): List<ExerciseMediaEntity>

    @Query("SELECT * FROM exercise_media WHERE exerciseId IS NULL AND videoId IS NOT NULL ORDER BY id")
    fun observeYouTubeReferences(): Flow<List<ExerciseMediaEntity>>

    @Query("SELECT * FROM exercise_media WHERE topic = :topic ORDER BY type, id")
    fun observeForTopic(topic: MediaTopic): Flow<List<ExerciseMediaEntity>>

    @Upsert suspend fun upsert(media: ExerciseMediaEntity)
    @Upsert suspend fun upsertAll(media: List<ExerciseMediaEntity>)

    @Query("DELETE FROM exercise_media WHERE id = :id")
    suspend fun remove(id: String): Int
}
