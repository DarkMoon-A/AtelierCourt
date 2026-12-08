package com.atelier.court.data

import android.content.Context
import androidx.room.withTransaction
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.Instant
import java.time.ZoneId
import com.atelier.court.data.local.*
import com.atelier.court.data.seed.PlanSeeds
import com.atelier.court.domain.*
import java.time.LocalDate
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

internal class RoomHonors @Inject constructor(
    private val db: AtelierCourtDatabase,
    private val catalog: TrainingCatalog,
    private val evaluator: MedalEvaluatorUseCase,
    @ApplicationContext private val context: Context,
) : HonorsRepository {
    override suspend fun evaluate(now: Long, asOf: LocalDate) = transaction { evaluateInTransaction(now, asOf) }

    suspend fun evaluateInTransaction(now: Long, asOf: LocalDate): List<MedalAward> {
        val read = db.backup()
        val plans = read.trainingPlans()
        val active = plans.firstOrNull { it.isActive && !it.isArchived }
        val days = active?.let { db.planDays().listForPlan(it.id) }.orEmpty()
        val history = HonorHistory(
            read.workoutSessions(), read.setLogs(), read.proteinDailyLogs(), read.basketballWarmups(),
            read.weeklyReviews(), read.monthlyReviews(), active,
            days.filter { it.kind == PlanDayKind.STRENGTH }.mapTo(mutableSetOf()) { it.id },
            customizationId(plans), activitySince = trackingStart(),
        )
        val awarded = evaluator(read.medals(), read.medalUnlocks().mapTo(mutableSetOf()) { it.medalId }, history, asOf)
            .filter { db.medalUnlocks().insert(MedalUnlockEntity(it.medal.id, now, it.qualifyingRecordId, pendingPresentation = true)) != -1L }
        for (credit in SparkRules.credits(history, awarded, now, asOf)) db.sparkLedger().insert(credit)
        return awarded
    }

    override suspend fun unlockCustomMedal(medalId: String, now: Long) = transaction {
        val medal = requireNotNull(db.medals().findById(medalId))
        require(!medal.isBuiltIn && !medal.isArchived && medal.rule == MedalRule.CUSTOM)
        val awarded = db.medalUnlocks().insert(MedalUnlockEntity(medalId, now, pendingPresentation = true)) != -1L
        if (awarded) db.sparkLedger().insert(SparkRules.credit(SparkEvent.MEDAL_UNLOCKED, medalId, now))
        awarded
    }

    override suspend fun balance() = transaction { readBalance() }

    override suspend fun redeem(rewardId: String, now: Long, requestId: String) = transaction {
        require(requestId.isNotBlank())
        db.rewardRedemptions().findByRequestId(requestId)?.let {
            require(it.rewardItemId == rewardId)
            return@transaction it
        }
        val reward = requireNotNull(db.rewardItems().findById(rewardId))
        require(SparkRules.canRedeem(readBalance(), reward)) { "可用刻点不足，或犒赏已归档。" }
        val redemption = RewardRedemptionEntity(rewardItemId = reward.id, rewardNameSnapshot = reward.name,
            costSnapshot = reward.cost, redeemedAtEpochMs = now, requestId = requestId)
        redemption.copy(receiptNumber = db.rewardRedemptions().insert(redemption))
    }

    @Suppress("DEPRECATION")
    private fun trackingStart(): LocalDate? = runCatching {
        val installed = context.packageManager.getPackageInfo(context.packageName, 0).firstInstallTime
        Instant.ofEpochMilli(installed).atZone(ZoneId.systemDefault()).toLocalDate()
    }.getOrNull()

    private suspend fun readBalance() = SparkBalance(db.sparkLedger().totalEarned(), db.rewardRedemptions().totalRedeemed())

    private suspend fun customizationId(plans: List<TrainingPlanEntity>): String? {
        plans.firstOrNull { !it.isBuiltIn }?.let { return it.id }
        db.backup().exercises().firstOrNull { it.isCustom }?.let { return it.id }
        val builtIn = plans.firstOrNull { it.id == PlanSeeds.DEFAULT_PLAN_ID && !it.isArchived } ?: return null
        if (builtIn.copy(isActive = true) != PlanSeeds.plan) return builtIn.id

        val days = db.planDays().listForPlan(builtIn.id)
        if (days.size != PlanSeeds.days.size) return builtIn.id
        for ((actualDay, seedDay) in days.zip(PlanSeeds.days)) {
            if (actualDay.copy(id = seedDay.id) != seedDay) return actualDay.id
            val actualEntries = db.planDayExercises().listForDay(actualDay.id)
            val seedEntries = PlanSeeds.entries.filter { it.planDayId == seedDay.id }
            if (actualEntries.size != seedEntries.size || actualEntries.zip(seedEntries).any { (actual, seed) ->
                    actual.copy(id = seed.id, planDayId = seed.planDayId, volumeBaselineSets = null) != seed
                }
            ) return actualDay.id
        }
        return null
    }

    private suspend fun <T> transaction(block: suspend () -> T): T = withContext(Dispatchers.IO) {
        catalog.prepare()
        db.withTransaction { block() }
    }
}
