package com.atelier.court.data

import androidx.room.withTransaction
import com.atelier.court.data.local.AtelierCourtDatabase
import com.atelier.court.data.seed.ProgressSeeds
import com.atelier.court.domain.BACKUP_VERSION
import com.atelier.court.domain.BackupFormat
import com.atelier.court.domain.BackupSnapshot
import com.atelier.court.domain.TrainingBackup
import com.atelier.court.domain.TrainingCatalog
import java.io.InputStream
import java.io.OutputStream
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

internal class RoomTrainingBackup @Inject constructor(
    private val db: AtelierCourtDatabase,
    private val catalog: TrainingCatalog,
) : TrainingBackup {
    override suspend fun export(format: BackupFormat, output: OutputStream) = withContext(Dispatchers.IO) {
        catalog.prepare()
        val snapshot = db.withTransaction { snapshot() }
        val writer = output.bufferedWriter(Charsets.UTF_8)
        writer.write(BackupCodec.encode(snapshot, format))
        writer.flush()
    }

    override suspend fun restore(format: BackupFormat, input: InputStream) = withContext(Dispatchers.IO) {
        val imported = BackupCodec.decode(input.bufferedReader(Charsets.UTF_8).readText(), format)
        catalog.prepare()
        db.withTransaction {
            val local = snapshot()
            val byId = local.medals.associateBy { it.id }
            val occupied = local.medals.mapTo(mutableSetOf()) { it.archiveNumber }
            val builtIn = ProgressSeeds.medals.mapTo(mutableSetOf()) { it.id }
            val normalized = imported.medals.filterNot { it.id in builtIn }.map { medal ->
                val localNumber = byId[medal.id]?.archiveNumber
                val number = localNumber ?: medal.archiveNumber.takeIf { it > 21 && it !in occupied }
                    ?: ((occupied.maxOrNull() ?: 21) + 1)
                occupied.add(number)
                medal.copy(archiveNumber = number)
            }
            val restored = BackupMerge.merge(local, imported.copy(
                medals = normalized,
                medalUnlocks = imported.medalUnlocks.map { it.copy(pendingPresentation = false) },
            ))
            save(local, restored)
        }
    }

    private suspend fun snapshot(): BackupSnapshot = db.backup().run {
        BackupSnapshot(
            BACKUP_VERSION,
            exercises(),
            exerciseMedia(),
            trainingPlans(),
            planDays(),
            planDayExercises(),
            swapRules(),
            workoutSessions(),
            setLogs(),
            proteinConfig(),
            proteinDailyLogs(),
            basketballWarmups(),
            weeklyReviews(),
            monthlyReviews(),
            medals(),
            medalUnlocks(),
            sparkLedger(),
            rewardItems(),
            rewardRedemptions(),
        )
    }

    private suspend fun save(local: BackupSnapshot, data: BackupSnapshot) {
        db.exercises().upsertAll(data.exercises)
        db.exerciseMedia().upsertAll(data.exerciseMedia)
        db.trainingPlans().deactivateAll()
        data.trainingPlans.forEach { db.trainingPlans().upsert(it) }
        db.planDays().upsertAll(data.planDays)
        db.planDayExercises().upsertAll(data.planDayExercises)
        db.equipmentSwapRules().upsertAll(data.swapRules)
        data.workoutSessions.forEach { db.workoutSessions().upsert(it) }
        db.setLogs().upsertAll(data.setLogs)
        data.proteinConfig.forEach { db.proteinConfig().upsert(it) }
        data.proteinDailyLogs.forEach { db.proteinDailyLogs().upsert(it) }
        data.basketballWarmups.forEach { db.basketballWarmupLogs().upsert(it) }
        data.weeklyReviews.forEach { db.weeklyReviews().upsert(it) }
        data.monthlyReviews.forEach { db.monthlyReviews().upsert(it) }
        db.medals().upsertAll(data.medals)
        val unlocked = local.medalUnlocks.mapTo(mutableSetOf()) { it.medalId }
        data.medalUnlocks.filterNot { it.medalId in unlocked }.forEach { db.medalUnlocks().insert(it) }
        val credited = local.sparkLedger.mapTo(mutableSetOf()) { it.event to it.sourceKey }
        data.sparkLedger.filterNot { (it.event to it.sourceKey) in credited }.forEach { db.sparkLedger().insert(it) }
        db.rewardItems().upsertAll(data.rewardItems)
        val redeemed = local.rewardRedemptions.mapTo(mutableSetOf()) { it.receiptNumber }
        data.rewardRedemptions.filterNot { it.receiptNumber in redeemed }.forEach { db.rewardRedemptions().insert(it) }
    }
}
