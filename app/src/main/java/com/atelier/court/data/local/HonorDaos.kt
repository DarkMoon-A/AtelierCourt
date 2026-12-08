package com.atelier.court.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface MedalDao {
    @Query("SELECT * FROM medals WHERE id = :id")
    suspend fun findById(id: String): MedalEntity?

    @Query("SELECT * FROM medals WHERE isArchived = 0 ORDER BY archiveNumber")
    fun observeCatalog(): Flow<List<MedalEntity>>

    @Query("SELECT MAX(COALESCE(MAX(archiveNumber), 0), 21) + 1 FROM medals")
    suspend fun nextArchiveNumber(): Int

    @Upsert suspend fun upsert(medal: MedalEntity)
    @Upsert suspend fun upsertAll(medals: List<MedalEntity>)

    @Query("UPDATE medals SET isArchived = 1 WHERE id = :id")
    suspend fun archive(id: String): Int
}

@Dao
interface MedalUnlockDao {
    @Query("SELECT * FROM medal_unlocks ORDER BY unlockedAtEpochMs DESC, medalId")
    fun observeAll(): Flow<List<MedalUnlockEntity>>

    @Query("UPDATE medal_unlocks SET pendingPresentation = 0 WHERE medalId = :id")
    suspend fun acknowledge(id: String)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(unlock: MedalUnlockEntity): Long
}

@Dao
interface SparkLedgerDao {
    @Query("SELECT COALESCE(SUM(amount), 0) FROM spark_ledger")
    suspend fun totalEarned(): Long

    @Query("SELECT * FROM spark_ledger ORDER BY earnedAtEpochMs DESC, id")
    fun observeAll(): Flow<List<SparkLedgerEntity>>

    @Query("SELECT COALESCE(SUM(amount), 0) FROM spark_ledger")
    fun observeEarnedTotal(): Flow<Long>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(credit: SparkLedgerEntity): Long
}

@Dao
interface RewardItemDao {
    @Query("SELECT * FROM reward_items WHERE id = :id")
    suspend fun findById(id: String): RewardItemEntity?

    @Query("SELECT * FROM reward_items WHERE isArchived = 0 ORDER BY cost, id")
    fun observeCatalog(): Flow<List<RewardItemEntity>>

    @Upsert suspend fun upsert(item: RewardItemEntity)
    @Upsert suspend fun upsertAll(items: List<RewardItemEntity>)

    @Query("UPDATE reward_items SET isArchived = 1 WHERE id = :id")
    suspend fun archive(id: String): Int
}

@Dao
interface RewardRedemptionDao {
    @Query("SELECT * FROM reward_redemptions WHERE requestId = :requestId")
    suspend fun findByRequestId(requestId: String): RewardRedemptionEntity?

    @Query("SELECT COALESCE(SUM(costSnapshot), 0) FROM reward_redemptions")
    suspend fun totalRedeemed(): Long

    @Query("SELECT * FROM reward_redemptions ORDER BY receiptNumber DESC")
    fun observeAll(): Flow<List<RewardRedemptionEntity>>

    @Query("SELECT COALESCE(SUM(costSnapshot), 0) FROM reward_redemptions")
    fun observeRedeemedTotal(): Flow<Long>

    @Insert
    suspend fun insert(redemption: RewardRedemptionEntity): Long
}
