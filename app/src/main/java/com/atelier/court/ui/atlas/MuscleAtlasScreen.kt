package com.atelier.court.ui.atlas

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.atelier.court.data.local.ScientificTier
import com.atelier.court.ui.components.*
import com.atelier.court.ui.components.atlas.*
import com.atelier.court.ui.exercises.ExerciseFilter
import com.atelier.court.ui.exercises.LibraryEntry
import com.atelier.court.ui.exercises.label
import com.atelier.court.ui.theme.AtelierTheme
import kotlinx.coroutines.launch

private enum class BrowseMode(val label: String) { EXERCISES("选动作亮红光"), REGIONS("点肌群反查动作") }

private val shortcuts = listOf(
    "chest_supported_row" to "胸托划船",
    "barbell_bench_press" to "平板卧推",
    "barbell_squat" to "杠铃深蹲",
    "lateral_raise" to "侧平举",
)

@Composable
internal fun MuscleAtlasScreen(
    library: List<LibraryEntry>,
    onDetail: (String) -> Unit,
    initial: AtlasSelection? = null,
    onBack: (() -> Unit)? = null,
) {
    var mode by rememberSaveable { mutableStateOf(BrowseMode.EXERCISES) }
    var selectedId by rememberSaveable(initial?.exerciseId) {
        mutableStateOf(initial?.exerciseId ?: if (initial == null) shortcuts.first().first else null)
    }
    var region by rememberSaveable { mutableStateOf(MuscleRegion.PECTORALS) }
    var query by rememberSaveable { mutableStateOf("") }
    val selected = library.firstOrNull { it.exercise.id == selectedId }
    val highlights = if (mode == BrowseMode.REGIONS) MuscleHighlightSpec(setOf(region), emptySet()) else {
        selected?.highlights ?: initial?.highlights ?: MuscleHighlightSpec(emptySet(), emptySet())
    }
    val preferred = MuscleAtlasAssetCatalog.resolvePreferredView(highlights)
    var view by rememberSaveable(mode, selectedId, region, preferred) { mutableStateOf(preferred) }
    val matches = remember(library, mode, query, region) {
        if (mode == BrowseMode.EXERCISES) ExerciseFilter(keyword = query).apply(library)
        else ExerciseFilter(region = region).apply(library)
            .filter { it.exercise.tier in setOf(ScientificTier.S_PLUS, ScientificTier.S, ScientificTier.A_PLUS, ScientificTier.A) }
            .sortedWith(compareBy({ it.exercise.tier?.ordinal }, { region !in it.highlights.primary }, { it.exercise.name }))
    }
    val title = selected?.exercise?.name ?: initial?.title
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    fun selectExercise(id: String) {
        selectedId = id
        scope.launch { listState.animateScrollToItem(0) }
    }
    LazyColumn(Modifier.fillMaxSize(), state = listState, contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item("atlas") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (onBack != null) PageTitle("肌群图谱", onBack)
                LineTabs(AtlasView.entries, view, { view = it }, AtlasView::label)
                AtlasMuscleLabels(highlights, legendOnly = true)
                MuscleAtlasStage(highlights, view, AtlasStageMode.FULL)
                LineTabs(BrowseMode.entries, mode, { mode = it }, BrowseMode::label)
                if (mode == BrowseMode.EXERCISES && title != null) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(title, Modifier.weight(1f), style = AtelierTheme.typography.heading)
                        if (selectedId != null && selected != null) TextButton({ onDetail(selected.exercise.id) }) {
                            Text("动作详情")
                        }
                    }
                    AtlasMuscleLabels(highlights)
                }
            }
        }
        item("picks") {
            if (mode == BrowseMode.EXERCISES) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    GalleryField("搜索动作", query, { query = it })
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(shortcuts.filter { (id, _) -> library.any { it.exercise.id == id } }, key = { it.first }) { (id, label) ->
                            AtelierSecondaryButton({ selectExercise(id) }, selected = id == selectedId) { Text(label) }
                        }
                    }
                }
            } else {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(MuscleAtlasAssetCatalog.regions, key = { it.name }) { muscle ->
                        AtelierSecondaryButton({ region = muscle; scope.launch { listState.animateScrollToItem(0) } },
                            selected = muscle == region) {
                            Text(MuscleAtlasAssetCatalog.label(muscle))
                        }
                    }
                }
            }
        }
        item("count") {
            Text(if (matches.isEmpty()) "没有符合条件的动作。" else "${matches.size} 个动作",
                color = AtelierTheme.colors.secondaryInk, style = AtelierTheme.typography.label)
        }
        items(matches, key = { it.exercise.id }) { entry ->
            val exercise = entry.exercise
            val active = mode == BrowseMode.EXERCISES && exercise.id == selectedId
            val note = when {
                active -> "已点亮"
                mode == BrowseMode.REGIONS && region in entry.highlights.primary -> "主目标"
                mode == BrowseMode.REGIONS -> "协同"
                else -> exercise.equipment.label
            }
            DemoChoice(
                listOfNotNull(exercise.name, exercise.tier?.label, note).joinToString("  ·  "), active,
                { if (mode == BrowseMode.EXERCISES) selectExercise(exercise.id) else onDetail(exercise.id) },
                Modifier.fillMaxWidth(),
            )
        }
    }
}
