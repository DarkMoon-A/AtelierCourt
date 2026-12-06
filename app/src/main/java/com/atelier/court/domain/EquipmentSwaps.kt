package com.atelier.court.domain

import com.atelier.court.data.local.*
import javax.inject.Inject

data class WorkoutExercise(
    val position: Int,
    val exerciseId: String,
    val name: String,
    val target: ExerciseTarget,
    val originalExerciseId: String? = null,
    val swapRuleId: String? = null,
    val note: String = "",
    val allowDiscomfortSkip: Boolean = false,
    val planDayExerciseId: String? = null,
) {
    val usesTimer: Boolean get() = target.minHoldSeconds != null
}

data class SwapResult(
    val exercise: WorkoutExercise,
    val replacedPositions: Set<Int>,
    val reselectWeight: Boolean,
)

class EquipmentSwapEngine @Inject constructor() {
    fun apply(
        exercises: List<WorkoutExercise>,
        selectedPosition: Int,
        rule: EquipmentSwapRuleEntity,
        replacement: ExerciseEntity,
    ): SwapResult {
        require(!rule.isArchived && !replacement.isArchived && rule.replacementExerciseId == replacement.id)
        val selected = exercises.single { it.position == selectedPosition }
        val sources = setOfNotNull(rule.sourceExerciseId, rule.mergedSourceExerciseId)
        require(selected.exerciseId in sources && selected.swapRuleId == null)
        val otherId = (sources - selected.exerciseId).singleOrNull()
        val other = exercises.firstOrNull { it.exerciseId == otherId && it.swapRuleId == null }
        val replaced = listOfNotNull(selected, other)
        val anchor = replaced.minBy { it.position }
        val target = rule.replacementTarget ?: anchor.target.copy(startingWeightKg = null)
        val exercise = anchor.copy(
            exerciseId = replacement.id,
            name = replacement.name,
            target = if (rule.reselectWeight) target.copy(startingWeightKg = null) else target,
            originalExerciseId = anchor.exerciseId,
            swapRuleId = rule.id,
            note = rule.note,
            allowDiscomfortSkip = replaced.any { it.allowDiscomfortSkip },
        )
        return SwapResult(exercise, replaced.mapTo(mutableSetOf()) { it.position }, rule.reselectWeight)
    }

    fun scientificAlternatives(
        source: ExerciseEntity,
        catalog: List<ExerciseEntity>,
        equipment: Set<Equipment> = emptySet(),
    ): List<ExerciseEntity> {
        return catalog.filter { candidate ->
            candidate.id != source.id && !candidate.isArchived && candidate.kind == ExerciseKind.STRENGTH &&
                candidate.tier in scientificTiers && sharedMuscles(source, candidate) > 0 &&
                (equipment.isEmpty() || candidate.equipment in equipment)
        }.sortedWith(compareBy<ExerciseEntity> { it.tier?.ordinal }
            .thenByDescending { candidate -> sharedMuscles(source, candidate) }
            .thenBy { it.name }.thenBy { it.id })
    }

    private fun sharedMuscles(source: ExerciseEntity, candidate: ExerciseEntity) =
        candidate.muscles.count { second -> source.muscles.any { first ->
            first == second || (first == "肱三头肌" && second == "肱三头肌长头") ||
                (second == "肱三头肌" && first == "肱三头肌长头")
        } }

    private val scientificTiers = setOf(ScientificTier.S_PLUS, ScientificTier.S, ScientificTier.A_PLUS, ScientificTier.A)
}

interface EquipmentSwaps {
    suspend fun rulesFor(exerciseId: String): List<EquipmentSwapRuleEntity>
    suspend fun findScientificAlternatives(exerciseId: String, equipment: Set<Equipment> = emptySet()): List<ExerciseEntity>
    suspend fun saveRule(rule: EquipmentSwapRuleEntity): EquipmentSwapRuleEntity
    suspend fun archiveRule(ruleId: String)
}
