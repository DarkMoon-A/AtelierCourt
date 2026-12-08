package com.atelier.court.data

import android.content.Context
import androidx.room.withTransaction
import com.atelier.court.data.local.AtelierCourtDatabase
import com.atelier.court.data.seed.CourtSeeds
import com.atelier.court.data.seed.MediaSeeds
import com.atelier.court.data.seed.PlanSeeds
import com.atelier.court.data.seed.ProgressSeeds
import com.atelier.court.data.seed.StrengthSeeds
import com.atelier.court.domain.TrainingCatalog
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Singleton
internal class TrainingRepository @Inject constructor(
    private val database: AtelierCourtDatabase,
    @ApplicationContext private val context: Context,
) : TrainingCatalog {
    override suspend fun prepare() = withContext(Dispatchers.IO) {
        database.withTransaction {
            // The retained plan row is the marker, including after a user archives it.
            if (database.trainingPlans().findById(PlanSeeds.DEFAULT_PLAN_ID) != null) {
                if (database.exercises().findById("barbell_deadlift") == null) {
                    database.exercises().upsertAll(StrengthSeeds.exercises.filter { it.id == "barbell_deadlift" })
                }
                return@withTransaction
            }

            val exercises = StrengthSeeds.exercises + CourtSeeds.warmup + CourtSeeds.shooting
            val exerciseIds = exercises.mapTo(mutableSetOf()) { it.id }
            val media = MediaSeeds.youtube + MediaSeeds.fromDocument(readMediaAsset(), exerciseIds)

            database.exercises().upsertAll(exercises)
            database.exerciseMedia().upsertAll(media)
            database.trainingPlans().upsert(PlanSeeds.plan)
            database.planDays().upsertAll(PlanSeeds.days)
            database.planDayExercises().upsertAll(PlanSeeds.entries)
            database.equipmentSwapRules().upsertAll(PlanSeeds.swaps)
            database.proteinConfig().upsert(ProgressSeeds.protein)
            database.medals().upsertAll(ProgressSeeds.medals)
            database.rewardItems().upsertAll(ProgressSeeds.rewards)
        }
    }

    private fun readMediaAsset(): String? = try {
        context.assets.open("seed_exercise_media.json").bufferedReader(Charsets.UTF_8).use { it.readText() }
    } catch (_: IOException) {
        null
    }
}
