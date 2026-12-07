package com.atelier.court.ui.exercises

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.atelier.court.data.local.*
import com.atelier.court.ui.EditStatus
import com.atelier.court.ui.atlas.MuscleAtlasScreen
import com.atelier.court.ui.components.*
import com.atelier.court.ui.components.atlas.MuscleAtlasAssetCatalog
import com.atelier.court.ui.theme.AtelierTheme

private enum class LibraryTab(val label: String) { LIBRARY("动作库"), ATLAS("肌群图谱") }

@Composable
internal fun ExerciseLibraryScreen(
    library: List<LibraryEntry>,
    status: EditStatus,
    onCreate: () -> Unit,
    onDetail: (String) -> Unit,
    onFavorite: (String) -> Unit,
    onPeek: (LibraryEntry) -> Unit,
) {
    var tab by rememberSaveable { mutableStateOf(LibraryTab.LIBRARY) }
    var query by rememberSaveable { mutableStateOf("") }
    var muscle by rememberSaveable { mutableStateOf<MuscleRegion?>(null) }
    var equipment by rememberSaveable { mutableStateOf<Equipment?>(null) }
    var tier by rememberSaveable { mutableStateOf<ScientificTier?>(null) }
    var kind by rememberSaveable { mutableStateOf<ExerciseKind?>(null) }
    var favorites by rememberSaveable { mutableStateOf(false) }
    var custom by rememberSaveable { mutableStateOf(false) }
    val filter = ExerciseFilter(query, muscle, equipment, tier, kind, favorites, custom)
    val results = remember(library, filter) { filter.apply(library) }
    val stateHolder = rememberSaveableStateHolder()
    Column(Modifier.fillMaxSize()) {
        LineTabs(LibraryTab.entries, tab, { tab = it }, LibraryTab::label, Modifier.padding(horizontal = 20.dp))
        if (tab == LibraryTab.ATLAS) {
            stateHolder.SaveableStateProvider(tab.name) { MuscleAtlasScreen(library, onDetail) }
        } else {
            LazyColumn(
                Modifier.fillMaxSize(), contentPadding = PaddingValues(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item("search") {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        GalleryField("搜索动作", query, { query = it })
                        ExerciseFilters(filter, {
                            muscle = it.region
                            equipment = it.equipment
                            tier = it.tier
                            kind = it.kind
                            favorites = it.favoritesOnly
                            custom = it.customOnly
                        })
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("${results.size} 个动作", color = AtelierTheme.colors.secondaryInk,
                                style = AtelierTheme.typography.label)
                            AtelierPrimaryButton(onCreate, enabled = !status.busy) { Text("新建动作") }
                        }
                        EditMessage(status)
                        if (results.isEmpty()) Text("没有符合条件的动作。")
                    }
                }
                items(results, key = { it.exercise.id }) { entry ->
                    ExerciseLibraryCard(entry, status, onDetail, onFavorite, onPeek)
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ExerciseFilters(filter: ExerciseFilter, onChange: (ExerciseFilter) -> Unit) {
    val active = filter.copy(keyword = "") != ExerciseFilter()
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        MusclePicker(filter.region) { onChange(filter.copy(region = it)) }
        GalleryPicker("器械", filter.equipment, listOf(null) + Equipment.entries,
            { it?.label ?: "全部" }, { onChange(filter.copy(equipment = it)) })
        GalleryPicker("梯队", filter.tier, listOf(null) + ScientificTier.entries,
            { it?.label ?: "全部" }, { onChange(filter.copy(tier = it)) })
        GalleryPicker("分类", filter.kind, listOf(null) + ExerciseKind.entries,
            { it?.label ?: "全部" }, { onChange(filter.copy(kind = it)) })
        AtelierSecondaryButton({ onChange(filter.copy(favoritesOnly = !filter.favoritesOnly)) },
            selected = filter.favoritesOnly) { Text("收藏") }
        AtelierSecondaryButton({ onChange(filter.copy(customOnly = !filter.customOnly)) },
            selected = filter.customOnly) { Text("自定义") }
        if (active) TextButton({ onChange(ExerciseFilter(keyword = filter.keyword)) }, Modifier.heightIn(min = 48.dp)) {
            Text("清除筛选")
        }
    }
}

@Composable
internal fun MusclePicker(region: MuscleRegion?, onChange: (MuscleRegion?) -> Unit) {
    GalleryPicker("肌群", region, listOf(null) + MuscleRegion.entries,
        { it?.let(MuscleAtlasAssetCatalog::label) ?: "全部" }, onChange)
}

@Composable
private fun ExerciseLibraryCard(
    entry: LibraryEntry,
    status: EditStatus,
    onDetail: (String) -> Unit,
    onFavorite: (String) -> Unit,
    onPeek: (LibraryEntry) -> Unit,
) {
    val exercise = entry.exercise
    GalleryPaperCard(Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TextButton({ onDetail(exercise.id) }, Modifier.weight(1f).heightIn(min = 48.dp),
                contentPadding = PaddingValues(0.dp)) {
                Text(exercise.name, Modifier.fillMaxWidth(), color = AtelierTheme.colors.ink,
                    style = AtelierTheme.typography.body)
            }
            exercise.tier?.let { TierMark(it.label) }
            FavoriteButton(exercise.isFavorite, !status.busy) { onFavorite(exercise.id) }
        }
        val muscles = entry.highlights.primary.joinToString(" · ", transform = MuscleAtlasAssetCatalog::label)
        Text(listOf(muscles, exercise.equipment.label, exercise.kind.label).filter(String::isNotBlank).joinToString("  /  "),
            color = AtelierTheme.colors.secondaryInk, style = AtelierTheme.typography.label)
        AtlasPeekButton { onPeek(entry) }
    }
}

@Composable
internal fun FavoriteButton(favorite: Boolean, enabled: Boolean, onClick: () -> Unit) {
    IconButton(onClick, Modifier.size(48.dp), enabled = enabled) {
        Icon(if (favorite) AtelierIcons.StarFilled else AtelierIcons.Star, if (favorite) "取消收藏" else "收藏动作",
            tint = if (favorite) AtelierTheme.colors.ochre else AtelierTheme.colors.secondaryInk)
    }
}

@Composable
internal fun AtlasPeekButton(onClick: () -> Unit) {
    AtelierSecondaryButton(onClick) {
        Icon(AtelierIcons.Layers, null, Modifier.size(17.dp))
        Spacer(Modifier.width(6.dp))
        Text("肌群")
    }
}
