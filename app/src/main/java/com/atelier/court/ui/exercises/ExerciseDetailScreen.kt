package com.atelier.court.ui.exercises

import android.net.Uri
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.atelier.court.data.local.*
import com.atelier.court.domain.ExerciseEditorValidation
import com.atelier.court.ui.*
import com.atelier.court.ui.components.*
import com.atelier.court.ui.components.atlas.*
import com.atelier.court.ui.plans.PlanDestinationSheet
import com.atelier.court.ui.theme.AtelierTheme
import kotlinx.coroutines.CancellationException

@Composable
internal fun ExerciseDetailScreen(
    entry: LibraryEntry,
    library: List<LibraryEntry>,
    overviews: List<PlanOverview>,
    viewModel: Phase4ViewModel,
    status: EditStatus,
    onBack: () -> Unit,
    onPeek: (AtlasSelection) -> Unit,
    onFull: (AtlasSelection) -> Unit,
    onDetail: (String) -> Unit,
    onEdit: (LibraryEntry, List<ExerciseMediaEntity>) -> Unit,
) {
    val original = entry.exercise
    var level by rememberSaveable(original.id) {
        mutableStateOf(original.warmupPrescriptions.firstOrNull()?.level ?: WarmupLevel.LEVEL_1)
    }
    val byLevel = remember(library, original) {
        if (original.kind == ExerciseKind.SHRED_WARMUP) warmupVariants(original, library) else emptyMap()
    }
    val displayed = byLevel[level] ?: entry
    val exercise = displayed.exercise
    val atlas = displayed.toAtlasSelection()
    val media by remember(exercise.id) { viewModel.catalog.observeMedia(exercise.id) }
        .collectAsStateWithLifecycle(initialValue = null)
    val guidance by remember(exercise.id) { viewModel.catalog.observePlanGuidance(exercise.id) }
        .collectAsStateWithLifecycle(initialValue = emptyList())
    val references by viewModel.youtubeReferences.collectAsStateWithLifecycle()
    val equipmentAlternatives by produceState(ExerciseAlternatives(), exercise.id, exercise.kind) {
        value = ExerciseAlternatives()
        if (exercise.kind != ExerciseKind.STRENGTH) return@produceState
        try {
            value = viewModel.equipmentAlternatives(exercise.id)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            value = ExerciseAlternatives()
        }
    }
    val topic = when (exercise.kind) {
        ExerciseKind.SHRED_WARMUP -> MediaTopic.SHRED_WARMUP
        ExerciseKind.SHOOTING_DRILL -> MediaTopic.SHOOTING
        ExerciseKind.STRENGTH -> null
    }
    val videos = remember(exercise.id, references, media, topic) {
        val related = references.filter { it.topic == topic || it.chapters.any { chapter -> chapter.exerciseId == exercise.id } }
        val direct = media.orEmpty().filter { it.type == MediaType.YOUTUBE_SEGMENT }
        (direct + related).distinctBy { it.videoId }
    }
    var adding by rememberSaveable(exercise.id) { mutableStateOf(false) }
    var added by rememberSaveable(exercise.id) { mutableStateOf(false) }
    val uriHandler = LocalUriHandler.current
    var linkError by remember { mutableStateOf<String?>(null) }
    val openLink: (String) -> Unit = { url ->
        linkError = if (ExerciseEditorValidation.webUri(url) != null && runCatching { uriHandler.openUri(url) }.isSuccess) {
            null
        } else "无法打开此链接。"
    }
    val swapNotes = equipmentAlternatives.rules.map { listOf(it.title, it.note).filter(String::isNotBlank).joinToString(" · ") }
    val alternativeIds = guidance.mapNotNull { it.alternativeExerciseId }.toSet() + equipmentAlternatives.ids
    val alternatives = alternativeIds.mapNotNull { id -> library.firstOrNull { it.exercise.id == id } }
    val safety = guidance.mapNotNull { it.safetyNote }.distinct()
    val shooting = library.filter { it.exercise.kind == ExerciseKind.SHOOTING_DRILL && it.exercise.drillPosition != null }
        .sortedBy { it.exercise.drillPosition }
    val shootingReference = references.firstOrNull { it.topic == MediaTopic.SHOOTING }

    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(24.dp)) {
        item("heading") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.weight(1f)) { PageTitle(exercise.name, onBack) }
                    FavoriteButton(exercise.isFavorite, !status.busy) {
                        viewModel.mutate { viewModel.catalog.toggleFavorite(exercise.id) }
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    exercise.tier?.let { TierMark(it.label) }
                    Text("${exercise.equipment.label}  /  ${exercise.kind.label}", style = AtelierTheme.typography.label,
                        color = AtelierTheme.colors.secondaryInk)
                }
                if (exercise.kind == ExerciseKind.SHRED_WARMUP) {
                    LineTabs(WarmupLevel.entries, level, { level = it }, { if (it == WarmupLevel.LEVEL_1) "Level 1" else "Level 2" })
                    if (byLevel[level] == null) Text("该级暂无对应动作。", color = AtelierTheme.colors.secondaryInk)
                }
                MuscleAtlasStage(atlas.highlights, MuscleAtlasAssetCatalog.resolvePreferredView(atlas.highlights),
                    AtlasStageMode.SHEET, onOpen = { onFull(atlas) })
                AtlasMuscleLabels(atlas.highlights)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    AtlasPeekButton { onPeek(atlas) }
                    TextButton({ media?.let { onEdit(displayed, it) } }, enabled = !status.busy && media != null) {
                        Text("编辑动作")
                    }
                }
            }
        }
        item("learning") {
            GalleryPaperCard(Modifier.fillMaxWidth()) {
                Text("动作演示", style = AtelierTheme.typography.heading)
                LearningViewer(exercise, media.orEmpty(), videos)
                media.orEmpty().filter { it.type == MediaType.EXTERNAL_URL }.forEach { link ->
                    TextButton({ openLink(link.uri) }, Modifier.heightIn(min = 48.dp)) { Text(link.title) }
                }
                linkError?.let { Text(it, color = AtelierTheme.colors.ochre) }
            }
        }
        item("technique") {
            GalleryPaperCard(Modifier.fillMaxWidth()) {
                Text("发力要点", style = AtelierTheme.typography.heading)
                Text(exercise.cue)
                if (exercise.corrections.isNotBlank()) {
                    Text("常见错误与纠偏", style = AtelierTheme.typography.label)
                    Text(exercise.corrections)
                }
                if (safety.isNotEmpty()) {
                    Text("安全提示", color = AtelierTheme.colors.ochre, style = AtelierTheme.typography.label)
                    safety.forEach { Text(it) }
                }
                if (alternatives.isNotEmpty() || swapNotes.isNotEmpty()) {
                    Text("可选替代", style = AtelierTheme.typography.label)
                    alternatives.forEach { other ->
                        TextButton({ onDetail(other.exercise.id) }) { Text(other.exercise.name) }
                    }
                    swapNotes.distinct().forEach { Text(it) }
                }
            }
        }
        if (exercise.kind == ExerciseKind.SHOOTING_DRILL && shooting.isNotEmpty()) {
            item("shooting_steps") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("四步跳投", style = AtelierTheme.typography.heading)
                    for (step in shooting) {
                        val drill = step.exercise
                        val marker = shootingReference?.chapters?.firstOrNull { it.exerciseId == drill.id }
                        GalleryPaperCard(Modifier.fillMaxWidth()) {
                            Text("${drill.drillPosition}  /  ${drill.name}", style = AtelierTheme.typography.label)
                            Text(drill.cue)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (drill.id != exercise.id) TextButton({ onDetail(drill.id) }) { Text("练习详情") }
                                if (marker != null && shootingReference != null) {
                                    TextButton({ openLink("${shootingReference.uri}&t=${marker.startSeconds}s") }) {
                                        Text("YouTube · ${marker.startSeconds}s")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        item("add") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (!adding) EditMessage(status)
                if (added) Text("已加入训练日。", color = AtelierTheme.colors.sage)
                AtelierPrimaryButton({
                    added = false
                    adding = true
                    viewModel.clearError()
                }, Modifier.fillMaxWidth(), enabled = !status.busy) { Text("加入训练计划") }
            }
        }
    }
    if (adding) {
        PlanDestinationSheet(exercise, overviews, viewModel, status,
            onDismiss = { adding = false; viewModel.clearError() },
            onAdded = { adding = false; added = true })
    }
}

@Composable
internal fun LearningViewer(
    exercise: ExerciseEntity,
    media: List<ExerciseMediaEntity>,
    youtube: List<ExerciseMediaEntity>,
) {
    val local = media.filter { it.type == MediaType.LOCAL_VIDEO }
    val models = media.filter { it.type == MediaType.MODEL_3D_GLB }
    val sources = local + youtube + models
    var selectedId by rememberSaveable(exercise.id) { mutableStateOf<String?>(null) }
    val selected = sources.firstOrNull { it.id == selectedId } ?: sources.firstOrNull()
    if (sources.size > 1 && selected != null) {
        GalleryPicker("演示资源", selected.id, sources.map { it.id },
            { id -> sources.first { it.id == id }.title }, { selectedId = it })
    }
    val mode = when (selected?.type) {
        MediaType.LOCAL_VIDEO -> DemoMode.LOCAL_VIDEO
        MediaType.YOUTUBE_SEGMENT -> DemoMode.YOUTUBE
        MediaType.MODEL_3D_GLB -> DemoMode.MODEL_3D
        else -> null
    }
    val chapters = selected?.chapters.orEmpty()
    val chapterIndex = chapters.indexOfFirst { it.exerciseId == exercise.id }.takeIf { it >= 0 }
    key(exercise.id, selected?.id) {
        ExerciseDemoViewer(
            phases = exercise.demoPhases,
            localVideo = selected?.uri?.takeIf { mode == DemoMode.LOCAL_VIDEO }?.let(Uri::parse),
            localPhases = selected?.phases.orEmpty().ifEmpty { exercise.demoPhases },
            youtubeId = selected?.videoId,
            youtubeChapters = chapters,
            youtubePhases = selected?.phases.orEmpty(),
            initialYouTubeChapter = chapterIndex,
            youtubeTitle = selected?.title ?: "视频分段",
            availableModes = listOfNotNull(DemoMode.TEMPO, mode),
            modelPath = selected?.uri?.takeIf { mode == DemoMode.MODEL_3D },
        )
    }
}

private fun warmupVariants(exercise: ExerciseEntity, library: List<LibraryEntry>): Map<WarmupLevel, LibraryEntry> {
    val position = exercise.warmupPrescriptions.firstOrNull()?.position
    return WarmupLevel.entries.mapNotNull { level ->
        val original = library.firstOrNull { it.exercise.id == exercise.id &&
            it.exercise.warmupPrescriptions.any { phase -> phase.level == level } }
        val variant = original ?: library.firstOrNull { candidate ->
            position != null && position > 0 && candidate.exercise.kind == ExerciseKind.SHRED_WARMUP &&
                candidate.exercise.warmupPrescriptions.any { it.position == position && it.level == level }
        }
        variant?.let { level to it }
    }.toMap()
}
