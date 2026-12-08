package com.atelier.court.data

import androidx.room.withTransaction
import com.atelier.court.data.local.*
import com.atelier.court.data.seed.ProgressSeeds
import com.atelier.court.domain.*
import java.time.LocalDate
import java.time.LocalTime
import java.util.UUID
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.withContext

internal data class MedalExhibit(val medal: MedalEntity, val unlock: MedalUnlockEntity?)
internal data class WeekWorkout(val session: WorkoutSessionEntity, val sets: List<SetLogEntity>)

internal class Phase5Records @Inject constructor(
    private val db: AtelierCourtDatabase,
    private val honors: RoomHonors,
) {
    val config = db.proteinConfig().observeConfig()
    val weeks = db.weeklyReviews().observeAll()
    val months = db.monthlyReviews().observeAll()
    val exhibits = combine(db.medals().observeCatalog(), db.medalUnlocks().observeAll()) { medals, unlocks ->
        val index = unlocks.associateBy { it.medalId }
        medals.map { MedalExhibit(it, index[it.id]) }
    }

    fun nutrition(date: LocalDate) = db.proteinDailyLogs().observeInPeriod(date, date)
    fun court(date: LocalDate) = db.basketballWarmupLogs().observeInPeriod(date, date)
    fun workouts(from: LocalDate, to: LocalDate) = db.workoutSessions().observeInPeriod(from, to)
    fun workingHistory(from: LocalDate, to: LocalDate) =
        combine(workouts(from, to), db.setLogs().observeWorkingHistory(from, to)) { sessions, rows ->
            val grouped = rows.groupBy { it.sessionId }
            sessions.filter { it.status == WorkoutStatus.COMPLETED }.map { WeekWorkout(it, grouped[it.id].orEmpty()) }
        }

    suspend fun updateConfig(min: Int, max: Int, scoop: ProteinScoop, enabled: Boolean, minute: Int, date: LocalDate, now: Long) {
        require(min in 1..max && max <= 1000 && minute in 0..1439) { "请核对目标克数和提醒时间。" }
        write {
            val updated = currentConfig().copy(targetMinGrams = min, targetMaxGrams = max, snackReminderEnabled = enabled,
                snackReminderMinute = minute, scoopPowderGrams = scoop.powderGrams, scoopProteinGrams = scoop.proteinGrams)
            db.proteinConfig().upsert(updated)
            db.proteinDailyLogs().find(date)?.let {
                db.proteinDailyLogs().upsert(it.copy(targetMinGramsSnapshot = min, targetMaxGramsSnapshot = max))
            }
            honors.evaluateInTransaction(now, date)
        }
    }

    suspend fun toggleMeal(date: LocalDate, now: Long, slot: ProteinSlot, description: String) = updateMeals(date, now) { config, meals ->
        val prior = meals.firstOrNull { it.slot == slot && it.foodId == null }
        if (prior != null) meals - prior else meals + LoggedProteinMeal(slot, config.meals.first { it.slot == slot }.targetGrams.toDouble(), description)
    }

    suspend fun addFood(date: LocalDate, now: Long, foodId: String, half: Boolean) = updateMeals(date, now) { config, meals ->
        val portion = FoodCatalog.portion(FoodCatalog.foods.single { it.id == foodId },
            ProteinScoop(config.scoopPowderGrams, config.scoopProteinGrams), half)
        val slot = when (LocalTime.now().hour) {
            in 0..10 -> ProteinSlot.BREAKFAST
            in 11..14 -> ProteinSlot.LUNCH
            in 15..17 -> ProteinSlot.SNACK
            else -> ProteinSlot.DINNER
        }
        meals + portion.record(slot, UUID.randomUUID().toString())
    }

    suspend fun removeFood(date: LocalDate, now: Long, id: String) = updateMeals(date, now) { _, meals ->
        meals.filterNot { it.entryId == id }
    }

    private suspend fun updateMeals(date: LocalDate, now: Long,
        change: (ProteinConfigEntity, List<LoggedProteinMeal>) -> List<LoggedProteinMeal>) = write {
        val config = currentConfig()
        val prior = db.proteinDailyLogs().find(date)
            ?: ProteinDailyLogEntity(date, emptyList(), config.targetMinGrams, config.targetMaxGrams)
        db.proteinDailyLogs().upsert(prior.copy(meals = change(config, prior.meals)))
        honors.evaluateInTransaction(now, date)
    }

    suspend fun saveCourt(date: LocalDate, now: Long, level: WarmupLevel?, drills: List<String>) = write {
        val shooting = level == null
        val prior = db.backup().basketballWarmups().any {
            it.localDate == date && it.completedAtEpochMs != null &&
                if (shooting) "shooting_practice" in it.completedDrillIds
                else "shooting_practice" !in it.completedDrillIds && it.level == level
        }
        if (!prior) {
            db.basketballWarmupLogs().upsert(BasketballWarmupLogEntity(UUID.randomUUID().toString(), date,
                level ?: WarmupLevel.LEVEL_1, now, now, if (shooting) listOf("shooting_practice") else drills))
            honors.evaluateInTransaction(now, date)
        }
    }

    suspend fun saveWeek(review: WeeklyReviewEntity, now: Long, date: LocalDate) = write {
        require(review.intenseBasketballGames >= 0)
        require(listOfNotNull(review.averageMorningWeightKg, review.waistCm).all { it.isFinite() && it > 0 })
        db.weeklyReviews().upsert(review.copy(completedAtEpochMs = now))
        honors.evaluateInTransaction(now, date)
    }

    suspend fun acknowledge(id: String) = db.medalUnlocks().acknowledge(id)

    suspend fun createMedal(name: String, description: String, emblem: MedalEmblem) = write {
        require(name.isNotBlank() && description.isNotBlank()) { "请填写藏品名称和达成条件。" }
        db.medals().upsert(MedalEntity(UUID.randomUUID().toString(), db.medals().nextArchiveNumber(), name.trim(),
            description.trim(), MedalRule.CUSTOM, 1, emblem, isBuiltIn = false))
    }

    suspend fun ghosts(sessionId: String): Map<String, List<SetLogEntity>> = withContext(Dispatchers.IO) {
        db.setLogs().previousWorkingSets(sessionId).groupBy { it.exerciseId }.mapValues { (_, rows) ->
            rows.filter { it.sessionId == rows.first().sessionId }
        }
    }

    private suspend fun currentConfig() = db.proteinConfig().find() ?: ProgressSeeds.protein

    private suspend fun <T> write(block: suspend () -> T) = withContext(Dispatchers.IO) { db.withTransaction { block() } }
}
