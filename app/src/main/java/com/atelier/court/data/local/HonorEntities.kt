package com.atelier.court.data.local

import kotlinx.serialization.Serializable

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "medals", indices = [Index(value = ["archiveNumber"], unique = true)])
@Serializable
data class MedalEntity(
    @PrimaryKey val id: String,
    val archiveNumber: Int,
    val name: String,
    val description: String,
    val rule: MedalRule,
    val threshold: Int,
    val emblem: MedalEmblem,
    @ColumnInfo(defaultValue = "1") val isBuiltIn: Boolean = true,
    @ColumnInfo(defaultValue = "0") val isArchived: Boolean = false,
)

@Entity(
    tableName = "medal_unlocks",
    foreignKeys = [
        ForeignKey(entity = MedalEntity::class, parentColumns = ["id"], childColumns = ["medalId"]),
    ],
)
@Serializable
data class MedalUnlockEntity(
    @PrimaryKey val medalId: String,
    val unlockedAtEpochMs: Long,
    val qualifyingRecordId: String? = null,
    @ColumnInfo(defaultValue = "0") val pendingPresentation: Boolean = false,
)

@Entity(
    tableName = "spark_ledger",
    indices = [Index(value = ["event", "sourceKey"], unique = true), Index("earnedAtEpochMs")],
)
@Serializable
data class SparkLedgerEntity(
    @PrimaryKey val id: String,
    val event: SparkEvent,
    val sourceKey: String,
    val amount: Int,
    val earnedAtEpochMs: Long,
)

@Entity(tableName = "reward_items")
@Serializable
data class RewardItemEntity(
    @PrimaryKey val id: String,
    val name: String,
    val cost: Int,
    @ColumnInfo(defaultValue = "1") val isBuiltIn: Boolean = true,
    @ColumnInfo(defaultValue = "0") val isArchived: Boolean = false,
)

@Entity(
    tableName = "reward_redemptions",
    foreignKeys = [
        ForeignKey(entity = RewardItemEntity::class, parentColumns = ["id"], childColumns = ["rewardItemId"]),
    ],
    indices = [Index("rewardItemId"), Index(value = ["requestId"], unique = true)],
)
@Serializable
data class RewardRedemptionEntity(
    @PrimaryKey(autoGenerate = true) val receiptNumber: Long = 0,
    val rewardItemId: String,
    val rewardNameSnapshot: String,
    val costSnapshot: Int,
    val redeemedAtEpochMs: Long,
    val requestId: String? = null,
)
