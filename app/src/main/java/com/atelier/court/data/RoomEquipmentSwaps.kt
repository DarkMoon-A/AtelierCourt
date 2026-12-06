package com.atelier.court.data

import androidx.room.withTransaction
import com.atelier.court.data.local.*
import com.atelier.court.domain.EquipmentSwapEngine
import com.atelier.court.domain.EquipmentSwaps
import com.atelier.court.domain.PlanRules
import com.atelier.court.domain.TrainingCatalog
import java.util.UUID
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext

internal class RoomEquipmentSwaps @Inject constructor(
    private val db: AtelierCourtDatabase,
    private val catalog: TrainingCatalog,
    private val engine: EquipmentSwapEngine,
) : EquipmentSwaps {
    override suspend fun rulesFor(exerciseId: String) = read {
        db.equipmentSwapRules().observeForExercise(exerciseId).first()
    }

    override suspend fun findScientificAlternatives(exerciseId: String, equipment: Set<Equipment>) = read {
        val source = requireNotNull(db.exercises().findById(exerciseId)?.takeUnless { it.isArchived })
        engine.scientificAlternatives(source, db.exercises().observeActive().first(), equipment)
    }

    override suspend fun saveRule(rule: EquipmentSwapRuleEntity) = read {
        db.withTransaction {
            val previous = db.equipmentSwapRules().findById(rule.id)
            require(previous == null || (!previous.isBuiltIn && !previous.isArchived))
            val ids = listOfNotNull(rule.sourceExerciseId, rule.mergedSourceExerciseId, rule.replacementExerciseId)
            require(ids.distinct().size == ids.size && rule.title.isNotBlank())
            for (id in ids) require(db.exercises().findById(id)?.isArchived == false)
            rule.replacementTarget?.let(PlanRules::validate)
            rule.copy(id = rule.id.ifBlank { UUID.randomUUID().toString() }, isBuiltIn = false, isArchived = false)
                .also { db.equipmentSwapRules().upsert(it) }
        }
    }

    override suspend fun archiveRule(ruleId: String) = read {
        db.withTransaction {
            require(db.equipmentSwapRules().findById(ruleId)?.isBuiltIn == false)
            db.equipmentSwapRules().archive(ruleId)
            Unit
        }
    }

    private suspend fun <T> read(block: suspend () -> T): T = withContext(Dispatchers.IO) {
        catalog.prepare()
        block()
    }
}
