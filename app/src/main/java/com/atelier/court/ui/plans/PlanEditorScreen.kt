package com.atelier.court.ui.plans

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.atelier.court.data.local.*
import com.atelier.court.ui.*
import com.atelier.court.ui.components.*
import com.atelier.court.ui.components.atlas.*
import com.atelier.court.ui.exercises.AtlasPeekButton
import com.atelier.court.ui.exercises.LibraryEntry
import com.atelier.court.ui.theme.AtelierTheme

@Composable
internal fun PlanEditorScreen(
    overview: PlanOverview,
    library: List<LibraryEntry>,
    viewModel: Phase4ViewModel,
    status: EditStatus,
    onBack: () -> Unit,
    onPeek: (AtlasSelection) -> Unit,
) {
    val plan = overview.plan
    val days = overview.days.sortedFor(plan.schedule)
    val byId = remember(library) { library.associateBy { it.exercise.id } }
    var selectedDayId by rememberSaveable(plan.id) { mutableStateOf<String?>(null) }
    var dayFormId by rememberSaveable(plan.id) { mutableStateOf<String?>(null) }
    var editingEntryId by rememberSaveable(plan.id) { mutableStateOf<String?>(null) }
    var picking by rememberSaveable(plan.id) { mutableStateOf(false) }
    var archivingDay by rememberSaveable(plan.id) { mutableStateOf(false) }
    val selected = days.firstOrNull { it.day.id == selectedDayId } ?: days.firstOrNull()
    val day = selected?.day
    val entries = selected?.entries.orEmpty()
    val dayIndex = days.indexOfFirst { it.day.id == day?.id }
    val highlights = remember(entries, byId) { mergeHighlights(entries.mapNotNull { byId[it.exerciseId]?.highlights }) }

    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)) {
        item("plan") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                PageTitle(plan.name, onBack)
                Text(plan.schedule.label, style = AtelierTheme.typography.label, color = AtelierTheme.colors.secondaryInk)
                if (plan.description.isNotBlank()) Text(plan.description)
                AtelierPrimaryButton({ dayFormId = ""; viewModel.clearError() }, enabled = !status.busy) {
                    Text("新增训练日")
                }
                if (dayFormId == null && editingEntryId == null && !picking && !archivingDay) EditMessage(status)
                if (days.isEmpty()) Text("添加训练日后即可编排动作。", color = AtelierTheme.colors.secondaryInk)
                if (day != null) {
                    GalleryPicker("训练日", day.id, days.map { it.day.id }, { id ->
                        val index = days.indexOfFirst { it.day.id == id }
                        val item = days[index].day
                        "${item.scheduleLabel(plan.schedule, index + 1)} · ${item.title}"
                    }, { selectedDayId = it })
                }
            }
        }
        if (day != null) {
            item("day_${day.id}") {
                GalleryPaperCard(Modifier.fillMaxWidth()) {
                    val label = day.scheduleLabel(plan.schedule, dayIndex + 1)
                    Text("$label  /  ${day.kind.label}", style = AtelierTheme.typography.label)
                    Text(day.title, style = AtelierTheme.typography.heading)
                    day.basketballNote?.let { Text(it, color = AtelierTheme.colors.secondaryInk) }
                    if (highlights.primary.isNotEmpty() || highlights.secondary.isNotEmpty()) {
                        MuscleAtlasStage(highlights, MuscleAtlasAssetCatalog.resolvePreferredView(highlights),
                            AtlasStageMode.COMPACT, onOpen = { onPeek(AtlasSelection(day.title, highlights)) })
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        TextButton({ dayFormId = day.id; viewModel.clearError() }, enabled = !status.busy) { Text("编辑训练日") }
                        TextButton({ archivingDay = true; viewModel.clearError() }, enabled = !status.busy) { Text("归档") }
                    }
                    if (plan.schedule == PlanSchedule.ROTATING) {
                        SortControls("训练日", dayIndex > 0, dayIndex < days.lastIndex, status.busy) { offset ->
                            viewModel.mutate { viewModel.planActions.moveDay(plan.id, day.id, offset) }
                        }
                    }
                }
            }
            item("add") {
                AtelierSecondaryButton({ picking = true; viewModel.clearError() }, Modifier.fillMaxWidth(),
                    enabled = !status.busy) { Text("从动作库添加") }
            }
            itemsIndexed(entries, key = { _, entry -> entry.id }) { index, entry ->
                val exercise = byId[entry.exerciseId]
                GalleryPaperCard(Modifier.fillMaxWidth()) {
                    Text(exercise?.exercise?.name ?: entry.exerciseId, style = AtelierTheme.typography.heading)
                    Text(entry.target.summary(), style = AtelierTheme.typography.label, color = AtelierTheme.colors.secondaryInk)
                    if (entry.isMonthlyBenchmark) Text("月度基准", color = AtelierTheme.colors.ochre)
                    if (entry.skipIfShoulderOrElbowDiscomfort) Text("肩肘不适时跳过", color = AtelierTheme.colors.ochre)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        exercise?.let { AtlasPeekButton { onPeek(it.toAtlasSelection()) } }
                        TextButton({ editingEntryId = entry.id; viewModel.clearError() }, enabled = !status.busy) { Text("编辑目标") }
                    }
                    SortControls("动作", index > 0, index < entries.lastIndex, status.busy) { offset ->
                        viewModel.mutate { viewModel.planActions.moveExercise(day.id, entry.id, offset) }
                    }
                }
            }
        }
    }

    dayFormId?.let { id ->
        val existing = days.firstOrNull { it.day.id == id }?.day
        if (id.isEmpty() || existing != null) {
            DayEditorDialog(plan, existing, status, { dayFormId = null; viewModel.clearError() }) { draft ->
                viewModel.mutate(onSaved = { saved: PlanDayEntity -> selectedDayId = saved.id; dayFormId = null }) {
                    viewModel.plans.saveDay(draft)
                }
            }
        }
    }
    if (archivingDay && day != null) {
        ConfirmAction("归档「${day.title}」？", "训练日将从计划隐藏，已有训练记录仍可查看。", "归档训练日", status,
            { archivingDay = false; viewModel.clearError() }) {
            viewModel.mutate(onSaved = { archivingDay = false; selectedDayId = null }) { viewModel.plans.archiveDay(day.id) }
        }
    }
    val editing = entries.firstOrNull { it.id == editingEntryId }
    if (editing != null) {
        TargetEditorSheet(byId[editing.exerciseId]?.exercise?.name ?: editing.exerciseId, editing, status,
            { editingEntryId = null; viewModel.clearError() },
            onSave = { draft ->
                viewModel.mutate(onSaved = { editingEntryId = null }) { viewModel.plans.editExercise(draft) }
            },
            onArchive = {
                viewModel.mutate(onSaved = { editingEntryId = null }) { viewModel.plans.archiveExercise(editing.id) }
            },
        )
    }
    if (picking && day != null) {
        PlanExercisePicker(library, status, { picking = false; viewModel.clearError() }) { exercises ->
            viewModel.mutate(onSaved = { picking = false }) { viewModel.planActions.append(day.id, exercises) }
        }
    }
}

@Composable
private fun SortControls(label: String, canMoveUp: Boolean, canMoveDown: Boolean, busy: Boolean, onMove: (Int) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        AtelierSecondaryButton({ onMove(-1) }, enabled = canMoveUp && !busy) { Text("↑ 上移$label") }
        AtelierSecondaryButton({ onMove(1) }, enabled = canMoveDown && !busy) { Text("↓ 下移$label") }
    }
}

private fun ExerciseTarget.summary(): String {
    val units = if (minHoldSeconds != null) "$minHoldSeconds–$maxHoldSeconds 秒" else "$minReps–$maxReps 次"
    val side = if (unilateral) " / 侧" else ""
    val rest = if (restMinSeconds == restMaxSeconds) "$restMinSeconds" else "$restMinSeconds–$restMaxSeconds"
    return "$sets 组 × $units$side  ·  休息 $rest 秒  ·  RIR $rirMin–$rirMax"
}
