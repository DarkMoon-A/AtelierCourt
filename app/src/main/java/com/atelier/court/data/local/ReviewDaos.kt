package com.atelier.court.data.local

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface WeeklyReviewDao {
    @Query("SELECT * FROM weekly_reviews ORDER BY weekStart DESC")
    fun observeAll(): Flow<List<WeeklyReviewEntity>>

    @Upsert suspend fun upsert(review: WeeklyReviewEntity)
}

@Dao
interface MonthlyReviewDao {
    @Query("SELECT * FROM monthly_reviews ORDER BY monthStart DESC")
    fun observeAll(): Flow<List<MonthlyReviewEntity>>

    @Upsert suspend fun upsert(review: MonthlyReviewEntity)
}
