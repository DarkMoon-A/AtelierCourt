package com.atelier.court.ui.exercises

import com.atelier.court.data.local.Equipment
import com.atelier.court.data.local.ExerciseKind
import com.atelier.court.data.local.ExerciseEntity
import com.atelier.court.data.local.ScientificTier
import com.atelier.court.ui.components.MuscleHighlightSpec
import com.atelier.court.ui.components.MuscleRegion
import com.atelier.court.ui.components.atlas.MuscleAtlasAssetCatalog
import java.util.Locale

internal data class LibraryEntry(val exercise: ExerciseEntity, val highlights: MuscleHighlightSpec)

internal data class ExerciseFilter(
    val keyword: String = "",
    val region: MuscleRegion? = null,
    val equipment: Equipment? = null,
    val tier: ScientificTier? = null,
    val kind: ExerciseKind? = null,
    val favoritesOnly: Boolean = false,
    val customOnly: Boolean = false,
) {
    fun apply(library: List<LibraryEntry>): List<LibraryEntry> {
        val terms = keyword.lowercase(Locale.ROOT).trim().split(Regex("\\s+")).filter(String::isNotEmpty)
        return library.filter { (exercise, highlights) ->
            val muscles = highlights.primary + highlights.secondary
            !exercise.isArchived && (region == null || region in muscles) &&
                (equipment == null || exercise.equipment == equipment) &&
                (tier == null || exercise.tier == tier) && (kind == null || exercise.kind == kind) &&
                (!favoritesOnly || exercise.isFavorite) && (!customOnly || exercise.isCustom) &&
                (terms.isEmpty() || run {
                    val searchable = listOf(exercise.name, exercise.id, exercise.equipment.label, exercise.kind.label) +
                        exercise.muscles + muscles.map(MuscleAtlasAssetCatalog::label) +
                        muscles.map(MuscleAtlasAssetCatalog::assetKey)
                    val labels = searchable.map { it.lowercase(Locale.ROOT) }
                    terms.all { term -> labels.any { term in it } }
                })
        }
    }
}

internal val ExerciseKind.label: String
    get() = when (this) {
        ExerciseKind.STRENGTH -> "力量"
        ExerciseKind.SHRED_WARMUP -> "SHRed 防伤"
        ExerciseKind.SHOOTING_DRILL -> "投篮基本功"
    }

internal val Equipment.label: String
    get() = when (this) {
        Equipment.BODYWEIGHT -> "自重"
        Equipment.BARBELL -> "杠铃"
        Equipment.DUMBBELL -> "哑铃"
        Equipment.EZ_BAR -> "EZ 杆"
        Equipment.CABLE -> "绳索"
        Equipment.MACHINE -> "固定器械"
        Equipment.LEG_PRESS -> "腿举机"
        Equipment.HACK_SQUAT -> "哈克深蹲机"
        Equipment.PENDULUM_SQUAT -> "钟摆深蹲机"
        Equipment.SMITH_MACHINE -> "史密斯机"
        Equipment.PULL_UP_BAR -> "引体架"
        Equipment.BENCH -> "训练凳"
        Equipment.STEP -> "台阶"
        Equipment.BASKETBALL -> "篮球"
    }
