package com.atelier.court.ui.exercises

import androidx.compose.runtime.*
import com.atelier.court.data.local.*
import com.atelier.court.domain.ExerciseEditorValidation
import com.atelier.court.domain.PlanEditorActions
import com.atelier.court.ui.components.MuscleHighlightSpec
import com.atelier.court.ui.components.MuscleRegion
import com.atelier.court.ui.components.atlas.MuscleAtlasAssetCatalog
import java.math.BigDecimal

internal class ExerciseEditorDraft(entry: LibraryEntry?, resources: List<ExerciseMediaEntity>) {
    private val original = entry?.exercise ?: ExerciseEntity("", "", equipment = Equipment.BODYWEIGHT, cue = "")
    private val initial = entry?.highlights ?: MuscleHighlightSpec(emptySet(), emptySet())
    val id = original.id
    var name by mutableStateOf(original.name)
    var kind by mutableStateOf(original.kind)
    var equipment by mutableStateOf(original.equipment)
    var tier by mutableStateOf(original.tier)
    var cue by mutableStateOf(original.cue)
    var corrections by mutableStateOf(original.corrections)
    var unilateral by mutableStateOf(PlanEditorActions.targetFor(original).unilateral)
    var primary by mutableStateOf(initial.primary)
        private set
    var secondary by mutableStateOf(initial.secondary)
        private set
    var levels by mutableStateOf(original.warmupPrescriptions.map { it.level }.toSet())
    val phases = PhaseDraft(original.demoPhases)
    val media = mutableStateListOf<MediaDraft>().apply { addAll(resources.map(::MediaDraft)) }

    fun toggle(muscle: MuscleRegion, main: Boolean) {
        if (main) {
            primary = if (muscle in primary) primary - muscle else primary + muscle
            secondary = secondary - muscle
        } else {
            secondary = if (muscle in secondary) secondary - muscle else secondary + muscle
            primary = primary - muscle
        }
    }

    fun addMedia(): MediaDraft = MediaDraft().also { media.add(it) }

    fun build(): Result<Pair<ExerciseEntity, List<ExerciseMediaEntity>>> = runCatching {
        val changedMuscles = initial != MuscleHighlightSpec(primary, secondary)
        require(primary.isNotEmpty() || (!changedMuscles && id.isNotBlank())) { "请至少选择一个主目标肌群。" }
        val oldLevels = original.warmupPrescriptions.associateBy { it.level }
        val exercise = original.copy(
            name = name.trim(), kind = kind, equipment = equipment, tier = tier, cue = cue.trim(),
            corrections = corrections.trim(), unilateral = unilateral,
            muscles = if (changedMuscles) (primary + secondary).map(MuscleAtlasAssetCatalog::label) else original.muscles,
            primaryMuscles = if (changedMuscles) primary.map(MuscleAtlasAssetCatalog::assetKey) else original.primaryMuscles,
            secondaryMuscles = if (changedMuscles) secondary.map(MuscleAtlasAssetCatalog::assetKey) else original.secondaryMuscles,
            warmupPrescriptions = if (kind == ExerciseKind.SHRED_WARMUP) {
                levels.sortedBy { it.ordinal }.map { oldLevels[it] ?: WarmupPrescription(it, oldLevels.values.firstOrNull()?.position ?: 0) }
            } else emptyList(),
            demoPhases = phases.build(),
        )
        val attachments = media.map { it.build(id) }
        val error = ExerciseEditorValidation.validate(exercise, attachments)
        require(error == null) { requireNotNull(error) }
        exercise to attachments
    }
}

internal class MediaDraft(private val original: ExerciseMediaEntity? = null) {
    var title by mutableStateOf(original?.title.orEmpty())
    var type by mutableStateOf(original?.type ?: MediaType.LOCAL_VIDEO)
        private set
    var uri by mutableStateOf(original?.uri.orEmpty())
        private set
    var durationMs by mutableStateOf<Long?>(null)
    val phases = PhaseDraft(original?.phases.orEmpty())

    fun changeType(value: MediaType) {
        if (type == value) return
        type = value
        changeUri("")
    }

    fun changeUri(value: String) {
        if (uri != value) durationMs = null
        uri = value
    }

    fun build(exerciseId: String): ExerciseMediaEntity {
        val raw = uri.trim()
        val id = if (type == MediaType.YOUTUBE_SEGMENT) ExerciseEditorValidation.youtubeId(raw) else null
        val address = if (id == null) raw else "https://www.youtube.com/watch?v=$id"
        return ExerciseMediaEntity(
            id = original?.id.orEmpty(), exerciseId = exerciseId.ifBlank { null },
            title = title.trim().ifBlank { type.label }, type = type, topic = original?.topic ?: MediaTopic.EXERCISE_DEMO,
            uri = address, videoId = id, phases = phases.build(durationMs),
            chapters = original?.chapters.orEmpty().takeIf { id != null && original?.videoId == id }.orEmpty(),
            note = original?.note.orEmpty(),
        )
    }
}

internal class PhaseDraft(source: List<DemoPhaseSegment>) {
    var seconds by mutableStateOf(false)
        private set
    val rows = DemoPhase.entries.map { phase -> PhaseInput(phase, source.firstOrNull { it.phase == phase }) }

    fun changeUnit(useSeconds: Boolean): Boolean {
        if (useSeconds == seconds) return true
        if (rows.any { row ->
            listOf(row.start, row.end).any { it.isNotBlank() && ExerciseEditorValidation.millis(it, seconds) == null }
        }) return false
        for (row in rows) {
            row.start = display(ExerciseEditorValidation.millis(row.start, seconds), useSeconds)
            row.end = display(ExerciseEditorValidation.millis(row.end, seconds), useSeconds)
        }
        seconds = useSeconds
        return true
    }

    fun build(durationMs: Long? = null): List<DemoPhaseSegment> = rows.mapNotNull { row ->
        if (row.cue.isBlank() && row.start.isBlank() && row.end.isBlank() && row.original == null) return@mapNotNull null
        fun timestamp(text: String) = if (text.isBlank()) null else {
            requireNotNull(ExerciseEditorValidation.millis(text, seconds)) { "请输入有效的非负时间点，精度为毫秒。" }
        }
        DemoPhaseSegment(row.phase, row.cue.trim(), timestamp(row.start), timestamp(row.end),
            row.original?.tempoMinSeconds, row.original?.tempoMaxSeconds)
    }.also {
        val error = ExerciseEditorValidation.phasesError(it, durationMs)
        require(error == null) { requireNotNull(error) }
    }

    private fun display(value: Long?, useSeconds: Boolean): String =
        if (useSeconds) value?.let { BigDecimal.valueOf(it, 3).stripTrailingZeros().toPlainString() }.orEmpty() else value?.toString().orEmpty()
}

internal class PhaseInput(val phase: DemoPhase, val original: DemoPhaseSegment?) {
    var cue by mutableStateOf(original?.cue.orEmpty())
    var start by mutableStateOf(original?.startMs?.toString().orEmpty())
    var end by mutableStateOf(original?.endMs?.toString().orEmpty())
}

internal val MediaType.label: String
    get() = when (this) {
        MediaType.LOCAL_VIDEO -> "本地视频"
        MediaType.YOUTUBE_SEGMENT -> "YouTube"
        MediaType.EXTERNAL_URL -> "外部参考"
        MediaType.MODEL_3D_GLB -> "GLB 模型"
    }
