package com.atelier.court.data

import com.atelier.court.data.local.*
import com.atelier.court.domain.BACKUP_VERSION
import com.atelier.court.domain.BackupSnapshot
import com.atelier.court.domain.PlanRules
import com.atelier.court.domain.ProteinScoop
import com.atelier.court.domain.SparkRules

internal object BackupMerge {
    fun merge(local: BackupSnapshot, imported: BackupSnapshot): BackupSnapshot {
        require(imported.formatVersion == BACKUP_VERSION)
        require(imported.trainingPlans.count { it.isActive } <= 1)
        val activeId = imported.trainingPlans.singleOrNull { it.isActive }?.id
        return BackupSnapshot(
            BACKUP_VERSION,
            combine(local.exercises, imported.exercises, { it.id }),
            combine(local.exerciseMedia, imported.exerciseMedia, { it.id }),
            combine(local.trainingPlans, imported.trainingPlans, { it.id }).map {
                if (it.isActive && it.id != activeId) it.copy(isActive = false) else it
            },
            combine(local.planDays, imported.planDays, { it.id }),
            combine(local.planDayExercises, imported.planDayExercises, { it.id }),
            combine(local.swapRules, imported.swapRules, { it.id }),
            preserveHistory(local.workoutSessions, imported.workoutSessions) { it.id },
            preserveHistory(local.setLogs, imported.setLogs) { it.id },
            combine(local.proteinConfig, imported.proteinConfig, { it.id }),
            combine(local.proteinDailyLogs, imported.proteinDailyLogs, { it.localDate }),
            combine(local.basketballWarmups, imported.basketballWarmups, { it.id }),
            combine(local.weeklyReviews, imported.weeklyReviews, { it.weekStart }),
            combine(local.monthlyReviews, imported.monthlyReviews, { it.monthStart }),
            combine(local.medals, imported.medals, { it.id }),
            combine(local.medalUnlocks, imported.medalUnlocks, { it.medalId }) { existing, _ -> existing },
            combine(local.sparkLedger, imported.sparkLedger, { it.event to it.sourceKey }) { existing, restored ->
                require(existing.amount == restored.amount) { "刻点来源存在冲突。" }
                existing
            },
            combine(local.rewardItems, imported.rewardItems, { it.id }),
            preserveHistory(local.rewardRedemptions, imported.rewardRedemptions) { it.receiptNumber },
        ).also(::validate)
    }

    private fun validate(data: BackupSnapshot) {
        val exercises = data.exercises.map { it.id }.toSet()
        val plans = data.trainingPlans.associateBy { it.id }
        val days = data.planDays.associateBy { it.id }
        val sessions = data.workoutSessions.associateBy { it.id }
        val rules = data.swapRules.map { it.id }.toSet()
        val medals = data.medals.map { it.id }.toSet()
        val rewards = data.rewardItems.map { it.id }.toSet()

        require(data.trainingPlans.none { it.isActive && it.isArchived })
        require(data.exerciseMedia.all { it.exerciseId == null || it.exerciseId in exercises })
        require(data.planDays.all { it.planId in plans && it.position > 0 &&
            (it.isoWeekday == null || it.isoWeekday in 1..7) })
        data.planDayExercises.forEach { entry ->
            require(entry.planDayId in days && entry.exerciseId in exercises && entry.position > 0)
            require((entry.alternativeExerciseId == null) == (entry.alternativeTarget == null))
            require(entry.alternativeExerciseId == null || entry.alternativeExerciseId in exercises)
            require(entry.volumeBaselineSets == null || entry.target.sets == entry.volumeBaselineSets + 1)
            PlanRules.validate(entry.target)
            entry.alternativeTarget?.let(PlanRules::validate)
        }
        data.swapRules.forEach { rule ->
            require(rule.sourceExerciseId in exercises && rule.replacementExerciseId in exercises &&
                (rule.mergedSourceExerciseId == null || rule.mergedSourceExerciseId in exercises))
            rule.replacementTarget?.let(PlanRules::validate)
        }
        require(data.workoutSessions.count { it.status == WorkoutStatus.IN_PROGRESS } <= 1) {
            "本机与备份各有一场未完成训练，请先处理本机草稿。"
        }
        data.workoutSessions.forEach { session ->
            require(session.planId == null || session.planId in plans)
            require(session.planDayId == null || session.planDayId in days)
            require(session.lastUpdatedAt >= session.startedAtEpochMs)
        }
        requireUnique(data.setLogs) { listOf(it.sessionId, it.exercisePosition, it.setType, it.setNumber, it.side) }
        data.setLogs.forEach { set ->
            require(set.sessionId in sessions && set.exerciseId in exercises && set.setNumber > 0)
            require(set.originalExerciseId == null || set.originalExerciseId in exercises)
            require(set.swapRuleId == null || set.swapRuleId in rules)
            require(set.weightKg?.let { it.isFinite() && it >= 0 } != false)
            require(set.rirValue?.let { it >= 0 } != false)
            PlanRules.validate(set.targetSnapshot)
        }
        require(data.proteinConfig.all { it.id == 1 && it.targetMinGrams in 1..it.targetMaxGrams })
        data.proteinConfig.forEach { ProteinScoop(it.scoopPowderGrams, it.scoopProteinGrams) }
        require(data.proteinDailyLogs.all { log ->
            log.targetMinGramsSnapshot in 1..log.targetMaxGramsSnapshot &&
                log.meals.all { meal ->
                    listOf(meal.grams, meal.carbsGrams, meal.fatGrams).all { it.isFinite() && it >= 0 } &&
                        meal.kcal >= 0 && meal.waterMl >= 0
                }
        })
        require(data.monthlyReviews.all { it.benchmarkExerciseId == null || it.benchmarkExerciseId in exercises })
        requireUnique(data.medals) { it.archiveNumber }
        require(data.medalUnlocks.all { it.medalId in medals })
        requireUnique(data.sparkLedger) { it.id }
        require(data.sparkLedger.all {
            val cap = it.event.pointsCapPerWorkout ?: it.event.points
            it.sourceKey.isNotBlank() && it.amount in it.event.points..cap && it.amount % it.event.points == 0
        })
        require(data.rewardItems.all { it.cost > 0 })
        requireUnique(data.rewardRedemptions.filter { it.requestId != null }) { it.requestId }
        require(data.rewardRedemptions.all { it.receiptNumber > 0 && it.costSnapshot > 0 && it.rewardItemId in rewards })
        require(SparkRules.totals(data.sparkLedger, data.rewardRedemptions).available >= 0)
    }

    private fun <T, K> preserveHistory(local: List<T>, imported: List<T>, key: (T) -> K): List<T> =
        combine(local, imported, key) { existing, restored ->
            require(existing == restored) { "备份与本机存在内容不同的同名历史记录。" }
            existing
        }

    private fun <T, K> combine(
        local: List<T>,
        imported: List<T>,
        key: (T) -> K,
        resolve: (T, T) -> T = { _, restored -> restored },
    ): List<T> {
        requireUnique(imported, key)
        val rows = local.associateByTo(linkedMapOf(), key)
        for (restored in imported) {
            val id = key(restored)
            rows[id] = rows[id]?.let { resolve(it, restored) } ?: restored
        }
        return rows.values.toList()
    }

    private fun <T, K> requireUnique(rows: List<T>, key: (T) -> K) {
        require(rows.map(key).toSet().size == rows.size) { "备份含重复标识。" }
    }
}
