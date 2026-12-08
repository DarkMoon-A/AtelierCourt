package com.atelier.court.domain

import com.atelier.court.data.local.*
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.Instant
import java.time.YearMonth
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import java.time.temporal.TemporalAdjusters
import javax.inject.Inject

data class HonorHistory(
    val sessions: List<WorkoutSessionEntity>,
    val sets: List<SetLogEntity>,
    val protein: List<ProteinDailyLogEntity>,
    val warmups: List<BasketballWarmupLogEntity>,
    val weekly: List<WeeklyReviewEntity>,
    val monthly: List<MonthlyReviewEntity>,
    val activePlan: TrainingPlanEntity?,
    val strengthDays: Set<String>,
    val customizationId: String?,
    val activitySince: LocalDate? = null,
    val zone: ZoneId = ZoneId.systemDefault(),
)

data class MedalAward(val medal: MedalEntity, val qualifyingRecordId: String)

class MedalEvaluatorUseCase @Inject constructor() {
    operator fun invoke(
        medals: List<MedalEntity>,
        alreadyUnlocked: Set<String>,
        history: HonorHistory,
        asOf: LocalDate,
    ): List<MedalAward> {
        val evidence = HonorEvidence(history, asOf)
        return medals.asSequence().filter { !it.isArchived && it.id !in alreadyUnlocked && it.threshold > 0 }
            .sortedBy { it.archiveNumber }
            .mapNotNull { medal -> evidence.qualifies(medal)?.let { MedalAward(medal, it) } }
            .toList()
    }
}

internal class HonorEvidence(private val history: HonorHistory, private val asOf: LocalDate) {
    val completed = history.sessions.filter { it.status == WorkoutStatus.COMPLETED && it.localDate <= asOf }
        .sortedWith(compareBy({ it.localDate }, { it.startedAtEpochMs }, { it.id }))
    val protein = history.protein.filter { log ->
        log.localDate <= asOf && log.meals.sumOf { it.grams } in log.targetMinGramsSnapshot.toDouble()..log.targetMaxGramsSnapshot.toDouble()
    }
    val warmups = history.warmups.filter { it.localDate <= asOf && it.completedAtEpochMs != null }
        .sortedWith(compareBy({ it.localDate }, { it.startedAtEpochMs }, { it.id }))
    val reviews = history.weekly.filter { it.weekStart <= asOf && it.completedAtEpochMs != null }
    val records: Map<String, Int> by lazy { personalRecords() }
    private val workingBySession by lazy { WorkoutExecution.workingSets(history.sets).groupBy { it.sessionId } }
    val shred get() = warmups.filter { "shooting_practice" !in it.completedDrillIds }
    private val firstTracked get() = listOfNotNull(history.activitySince, completed.firstOrNull()?.localDate,
        warmups.firstOrNull()?.localDate, history.protein.minOfOrNull { it.localDate }).minOrNull()
    private val lastStrength get() = completed.lastOrNull()?.localDate
    private val lastBasketball get() = listOfNotNull(warmups.lastOrNull()?.localDate,
        reviews.filter { it.intenseBasketballGames > 0 }.maxOfOrNull { it.weekStart.plusDays(6).coerceAtMost(asOf) }).maxOrNull()

    fun qualifies(medal: MedalEntity): String? = when (medal.rule) {
        MedalRule.FIRST_STRENGTH_SESSION, MedalRule.STRENGTH_SESSION_COUNT ->
            completed.getOrNull(medal.threshold - 1)?.id
        MedalRule.FIRST_PERSONAL_RECORD -> records.keys.elementAtOrNull(medal.threshold - 1)
        MedalRule.FULL_PLAN_WEEK -> when {
            history.strengthDays.isEmpty() || history.activePlan == null -> null
            else -> completed.filter { it.planId == history.activePlan.id }.groupBy { week(it.localDate) }
                .entries.firstOrNull { (_, sessions) -> sessions.map { it.planDayId }.containsAll(history.strengthDays) }
                ?.key?.toString()
        }
        MedalRule.PROTEIN_STREAK -> streak(protein.map { it.localDate }, 1, medal.threshold)
        MedalRule.SHRED_COMPLETIONS -> shred.getOrNull(medal.threshold - 1)?.id
        MedalRule.SWAP_COMPLETION -> {
            val swapped = history.sets.filter { (it.swapRuleId != null || it.originalExerciseId != null) &&
                it.setType == SetType.WORKING &&
                it.completedAtEpochMs != null && !it.isSkipped }.mapTo(mutableSetOf()) { it.sessionId }
            completed.firstOrNull { it.id in swapped }?.id
        }
        MedalRule.BENCHMARK_MONTHS -> benchmarkStreak(medal.threshold)
        MedalRule.STRENGTH_AND_BASKETBALL_WEEK -> {
            val strengthWeeks = completed.mapTo(mutableSetOf()) { week(it.localDate) }
            reviews.sortedBy { it.weekStart }.firstOrNull {
                it.weekStart in strengthWeeks && it.intenseBasketballGames > 0 && it.recoveryWentWell == true
            }?.weekStart?.toString()
        }
        MedalRule.WEEKLY_REVIEW_STREAK -> streak(reviews.map { it.weekStart }, 7, medal.threshold)
        MedalRule.CUSTOM_PLAN_OR_EXERCISE -> history.customizationId
        MedalRule.WEIGHTED_EXERCISE_MONTHS -> weightedMonths(medal.threshold)
        MedalRule.SESSION_TONNAGE -> completed.firstOrNull {
            WorkoutExecution.tonnage(workingBySession[it.id].orEmpty()) >= medal.threshold
        }?.id
        MedalRule.BENCH_REPS -> repChallenge(WorkoutExecution.benchIds, medal.threshold)
        MedalRule.SQUAT_REPS -> repChallenge(WorkoutExecution.squatIds, medal.threshold)
        MedalRule.DEADLIFT_REPS -> repChallenge(WorkoutExecution.deadliftIds, medal.threshold)
        MedalRule.LATE_TRAINING -> completed.firstOrNull { session ->
            session.finishedAtEpochMs?.let { Instant.ofEpochMilli(it).atZone(history.zone).hour >= medal.threshold } == true
        }?.id
        MedalRule.STRENGTH_INACTIVITY -> inactivity(lastStrength, medal.threshold)
        MedalRule.FULL_INACTIVITY -> inactivity(listOfNotNull(lastStrength, shred.lastOrNull()?.localDate).maxOrNull(), medal.threshold)
        MedalRule.COURT_ONLY_STREAK -> inactivity(lastStrength, medal.threshold)?.takeIf {
            lastBasketball?.let { date -> date >= asOf.minusDays(medal.threshold.toLong() - 1) &&
                lastStrength?.let { date <= it } != true } == true
        }
        MedalRule.TRAINING_RETURN -> completed.zipWithNext().firstOrNull { (previous, next) ->
            ChronoUnit.DAYS.between(previous.localDate, next.localDate) > medal.threshold
        }?.second?.id
        MedalRule.CUSTOM -> null
    }

    private fun inactivity(last: LocalDate?, days: Int): String? {
        val anchor = last ?: firstTracked ?: return null
        return asOf.toString().takeIf { ChronoUnit.DAYS.between(anchor, asOf) >= days }
    }

    private fun repChallenge(ids: Set<String>, count: Int) = completed.firstOrNull {
        workingBySession[it.id].orEmpty().filter { set -> set.exerciseId in ids }
            .sumOf { set -> (set.reps ?: 0).toLong() } >= count
    }?.id

    private fun weightedMonths(count: Int): String? {
        val sessions = completed.associateBy { it.id }
        val weighted = workingBySession.values.flatten().filter { it.sessionId in sessions && (it.weightKg ?: 0.0) > 0.0 }
        for ((_, sets) in weighted.groupBy { it.exerciseId }) {
            val byMonth = sets.map { sessions.getValue(it.sessionId).localDate }.groupBy { YearMonth.from(it) }.toSortedMap()
            var previous: YearMonth? = null
            var streak = 0
            for ((month, dates) in byMonth) {
                streak = if (previous?.plusMonths(1) == month) streak + 1 else 1
                if (streak >= count) return dates.min().toString()
                previous = month
            }
        }
        return null
    }

    private fun personalRecords(): Map<String, Int> {
        val bySession = history.sets.groupBy { it.sessionId }
        val bestByExercise = mutableMapOf<String, Double>()
        return buildMap {
            for (session in completed) {
                var count = 0
                for ((exerciseId, sets) in bySession[session.id].orEmpty().groupBy { it.exerciseId }) {
                    val estimate = ProgressionEngine.completedEstimate(sets) ?: continue
                    val previous = bestByExercise[exerciseId]
                    if (previous == null || estimate > previous + 0.0001) {
                        if (previous != null) count++
                        bestByExercise[exerciseId] = estimate
                    }
                }
                if (count > 0) put(session.id, count)
            }
        }
    }

    private fun benchmarkStreak(threshold: Int): String? {
        val months = history.monthly.filter { it.monthStart <= asOf }.sortedBy { it.monthStart }
        var improvements = 0
        for ((previous, current) in months.zipWithNext()) {
            val earlier = ProgressionEngine.epley(previous.benchmarkWeightKg ?: 0.0, previous.benchmarkReps ?: 0)
            val later = ProgressionEngine.epley(current.benchmarkWeightKg ?: 0.0, current.benchmarkReps ?: 0)
            improvements = if (previous.benchmarkExerciseId != null && previous.benchmarkExerciseId == current.benchmarkExerciseId &&
                previous.monthStart.plusMonths(1) == current.monthStart && earlier != null && later != null && later > earlier
            ) improvements + 1 else 0
            if (improvements >= threshold) return current.monthStart.toString()
        }
        return null
    }

    private fun streak(dates: List<LocalDate>, step: Long, threshold: Int): String? {
        var last: LocalDate? = null
        var consecutive = 0
        for (date in dates.distinct().sorted()) {
            consecutive = if (last?.plusDays(step) == date) consecutive + 1 else 1
            if (consecutive >= threshold) return date.toString()
            last = date
        }
        return null
    }

    private fun week(date: LocalDate) = date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
}

data class SparkBalance(val earned: Long, val redeemed: Long) {
    val available: Long get() = earned - redeemed
}

interface HonorsRepository {
    suspend fun evaluate(now: Long, asOf: LocalDate): List<MedalAward>
    suspend fun unlockCustomMedal(medalId: String, now: Long): Boolean
    suspend fun balance(): SparkBalance
    suspend fun redeem(rewardId: String, now: Long, requestId: String): RewardRedemptionEntity
}

class SparkAndRewardUseCase @Inject constructor(private val repository: HonorsRepository) {
    suspend fun refresh(now: Long, asOf: LocalDate): List<MedalAward> = repository.evaluate(now, asOf)
    suspend fun unlockCustomMedal(medalId: String, now: Long): Boolean = repository.unlockCustomMedal(medalId, now)
    suspend fun balance(): SparkBalance = repository.balance()
    suspend fun redeem(rewardId: String, now: Long, requestId: String): RewardRedemptionEntity =
        repository.redeem(rewardId, now, requestId)
}

internal object SparkRules {
    fun credits(history: HonorHistory, medals: List<MedalAward>, now: Long, asOf: LocalDate): List<SparkLedgerEntity> {
        val evidence = HonorEvidence(history, asOf)
        return buildList {
            evidence.completed.forEach { add(credit(SparkEvent.STRENGTH_COMPLETED, it.id, it.finishedAtEpochMs ?: now)) }
            evidence.protein.forEach { add(credit(SparkEvent.PROTEIN_TARGET_MET, it.localDate.toString(), now)) }
            evidence.shred.forEach { add(credit(SparkEvent.SHRED_COMPLETED, it.id, it.completedAtEpochMs ?: now)) }
            evidence.reviews.forEach { add(credit(SparkEvent.WEEKLY_REVIEW, it.weekStart.toString(), it.completedAtEpochMs ?: now)) }
            evidence.records.forEach { (session, count) -> add(credit(SparkEvent.PERSONAL_RECORD, session, now, count)) }
            medals.forEach { add(credit(SparkEvent.MEDAL_UNLOCKED, it.medal.id, now)) }
        }
    }

    fun credit(event: SparkEvent, source: String, at: Long, occurrences: Int = 1): SparkLedgerEntity {
        require(occurrences > 0)
        val awarded = event.pointsCapPerWorkout?.let { cap ->
            (event.points.toLong() * occurrences).coerceAtMost(cap.toLong()).toInt()
        } ?: event.points
        return SparkLedgerEntity("${event.name}:$source", event, source, awarded, at)
    }

    fun totals(ledger: List<SparkLedgerEntity>, receipts: List<RewardRedemptionEntity>) =
        SparkBalance(ledger.sumOf { it.amount.toLong() }, receipts.sumOf { it.costSnapshot.toLong() })

    fun canRedeem(balance: SparkBalance, reward: RewardItemEntity): Boolean =
        !reward.isArchived && reward.cost > 0 && balance.available >= reward.cost
}
