package com.atelier.court.ui.components.atlas

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.atelier.court.ui.exercises.LibraryEntry
import com.atelier.court.ui.components.*
import com.atelier.court.ui.theme.AtelierTheme

data class AtlasSelection(
    val title: String,
    val highlights: MuscleHighlightSpec,
    val cue: String = "",
    val exerciseId: String? = null,
    val tier: String? = null,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MuscleAtlasPeekSheet(
    selection: AtlasSelection,
    onDismiss: () -> Unit,
    onFullAtlas: (() -> Unit)? = null,
    onDetail: (() -> Unit)? = null,
) {
    val highlights = selection.highlights
    var view by rememberSaveable(selection.title, highlights) {
        mutableStateOf(MuscleAtlasAssetCatalog.resolvePreferredView(highlights))
    }
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = AtelierTheme.colors.paper,
        tonalElevation = 0.dp, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(selection.title, Modifier.weight(1f), style = AtelierTheme.typography.heading)
                selection.tier?.let { TierMark(it) }
            }
            LineTabs(AtlasView.entries, view, { view = it }, AtlasView::label)
            MuscleAtlasStage(highlights, view, AtlasStageMode.SHEET)
            AtlasMuscleLabels(highlights)
            if (selection.cue.isNotBlank()) Text(selection.cue, color = AtelierTheme.colors.secondaryInk)
            if (onFullAtlas != null || onDetail != null) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    if (onFullAtlas != null) TextButton(onFullAtlas, Modifier.heightIn(min = 48.dp)) { Text("打开高清图谱") }
                    if (onDetail != null) TextButton(onDetail, Modifier.heightIn(min = 48.dp)) { Text("查看动作详情") }
                }
            }
        }
    }
}

@Composable
internal fun AtlasMuscleLabels(highlights: MuscleHighlightSpec, legendOnly: Boolean = false) {
    val proxy = highlights.primary.filter { MuscleAtlasAssetCatalog.layer(it).isProxy }.toSet()
    val labels = listOf(
        Triple("主目标", highlights.primary - proxy, Color(0xFFC82235)),
        Triple("协同", highlights.secondary + proxy, Color(0xFF993C47)),
    )
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        for ((label, regions, tint) in labels) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(7.dp).background(tint, AtelierTheme.shapes.capsule))
                val names = regions.sortedBy { it.ordinal }.joinToString(" · ", transform = MuscleAtlasAssetCatalog::label)
                Text(if (legendOnly) label else "$label  ${names.ifBlank { "—" }}",
                    style = AtelierTheme.typography.label, color = AtelierTheme.colors.secondaryInk)
            }
        }
    }
}

internal fun LibraryEntry.toAtlasSelection() =
    AtlasSelection(exercise.name, highlights, exercise.cue, exercise.id, exercise.tier?.label)
