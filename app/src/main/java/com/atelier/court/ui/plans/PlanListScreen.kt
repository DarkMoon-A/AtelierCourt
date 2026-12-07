package com.atelier.court.ui.plans

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.atelier.court.data.local.*
import com.atelier.court.ui.*
import com.atelier.court.ui.components.*
import com.atelier.court.ui.components.atlas.*
import com.atelier.court.ui.exercises.LibraryEntry
import com.atelier.court.ui.theme.AtelierTheme

private enum class PlanFormMode { CREATE, EDIT, CLONE }

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun PlanListScreen(
    overviews: List<PlanOverview>,
    library: Map<String, LibraryEntry>,
    viewModel: Phase4ViewModel,
    status: EditStatus,
    onOpen: (String) -> Unit,
    onPeek: (AtlasSelection) -> Unit,
) {
    var form by rememberSaveable { mutableStateOf<PlanFormMode?>(null) }
    var subjectId by rememberSaveable { mutableStateOf<String?>(null) }
    var archiveId by rememberSaveable { mutableStateOf<String?>(null) }
    var reset by rememberSaveable { mutableStateOf(false) }
    val subject = overviews.firstOrNull { it.plan.id == subjectId }?.plan
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(24.dp)) {
        item("header") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                PageTitle("训练计划")
                AtelierPrimaryButton({
                    viewModel.clearError()
                    form = PlanFormMode.CREATE
                    subjectId = null
                }, enabled = !status.busy) { Text("新建计划") }
                TextButton({ viewModel.clearError(); reset = true }, Modifier.heightIn(min = 48.dp), enabled = !status.busy) {
                    Text("恢复内置三分化")
                }
                if (form == null && archiveId == null && !reset) EditMessage(status)
            }
        }
        items(overviews, key = { it.plan.id }) { overview ->
            val plan = overview.plan
            val highlights = remember(overview.days, library) {
                mergeHighlights(overview.days.flatMap { day ->
                    day.entries.mapNotNull { library[it.exerciseId]?.highlights }
                })
            }
            val summary = overview.days.sortedFor(plan.schedule).mapIndexed { index, item ->
                "${item.day.scheduleLabel(plan.schedule, index + 1)} ${item.day.title}"
            }.joinToString(" · ")
            GalleryPaperCard(Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(plan.name, Modifier.weight(1f), style = AtelierTheme.typography.heading)
                    if (plan.isActive) {
                        Box(Modifier.size(6.dp).background(AtelierTheme.colors.orange, AtelierTheme.shapes.capsule))
                        Text("已启用", color = AtelierTheme.colors.orange, style = AtelierTheme.typography.label)
                    }
                }
                Text("${plan.schedule.label} · ${overview.days.size} 个训练日", style = AtelierTheme.typography.label)
                if (plan.description.isNotBlank()) Text(plan.description, color = AtelierTheme.colors.secondaryInk)
                if (summary.isNotBlank()) Text(summary, color = AtelierTheme.colors.secondaryInk)
                if (highlights.primary.isNotEmpty() || highlights.secondary.isNotEmpty()) {
                    val atlas = AtlasSelection(plan.name, highlights)
                    MuscleAtlasStage(highlights, MuscleAtlasAssetCatalog.resolvePreferredView(highlights),
                        AtlasStageMode.COMPACT, onOpen = { onPeek(atlas) })
                }
                AtelierSecondaryButton({ onOpen(plan.id) }, Modifier.fillMaxWidth()) { Text("编排训练日") }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (!plan.isActive) {
                        TextButton({ viewModel.mutate { viewModel.plans.activate(plan.id) } }, enabled = !status.busy) {
                            Text("设为启用")
                        }
                    }
                    TextButton({
                        viewModel.clearError()
                        subjectId = plan.id
                        form = PlanFormMode.CLONE
                    }, enabled = !status.busy) { Text("克隆") }
                    TextButton({
                        viewModel.clearError()
                        subjectId = plan.id
                        form = PlanFormMode.EDIT
                    }, enabled = !status.busy) { Text("改名和说明") }
                    TextButton({ viewModel.clearError(); archiveId = plan.id }, enabled = !status.busy) { Text("归档") }
                }
            }
        }
    }
    val mode = form
    if (mode != null && (mode == PlanFormMode.CREATE || subject != null)) {
        PlanInfoDialog(mode, subject, status, onDismiss = { form = null; viewModel.clearError() }) { name, schedule, description ->
            viewModel.mutate(onSaved = { saved: TrainingPlanEntity ->
                form = null
                if (mode != PlanFormMode.EDIT) onOpen(saved.id)
            }) {
                when (mode) {
                    PlanFormMode.CREATE -> viewModel.plans.create(name, schedule, description)
                    PlanFormMode.EDIT -> {
                        val plan = requireNotNull(subject)
                        viewModel.plans.edit(plan.id, name, plan.schedule, description)
                    }
                    PlanFormMode.CLONE -> viewModel.plans.clone(requireNotNull(subject).id, name)
                }
            }
        }
    }
    archiveId?.let { id ->
        val plan = overviews.firstOrNull { it.plan.id == id }?.plan
        if (plan != null) {
            if (overviews.size <= 1) {
                AlertDialog(onDismissRequest = { archiveId = null }, containerColor = AtelierTheme.colors.paper,
                    tonalElevation = 0.dp, title = { Text("请保留一个可用计划") },
                    text = { Text("新建或克隆另一份计划后，即可归档「${plan.name}」。") },
                    confirmButton = { TextButton({ archiveId = null }) { Text("知道了") } })
            } else {
                ConfirmAction("归档「${plan.name}」？",
                    if (plan.isActive) "归档后会启用另一份可用计划。训练记录仍可查看。" else "归档后会从计划列表隐藏，训练记录仍可查看。",
                    "归档计划", status, { archiveId = null; viewModel.clearError() }) {
                    viewModel.mutate(onSaved = { archiveId = null }) { viewModel.plans.archive(id) }
                }
            }
        }
    }
    if (reset) {
        ConfirmAction("恢复内置三分化？", "内置计划的训练日及动作将按默认模板重建，并设为启用。其他计划和训练记录会保留。",
            "恢复模板", status, { reset = false; viewModel.clearError() }) {
            viewModel.mutate(onSaved = { saved: TrainingPlanEntity -> reset = false; onOpen(saved.id) }) {
                viewModel.plans.resetDefault()
            }
        }
    }
}

@Composable
private fun PlanInfoDialog(
    mode: PlanFormMode,
    source: TrainingPlanEntity?,
    status: EditStatus,
    onDismiss: () -> Unit,
    onSave: (String, PlanSchedule, String) -> Unit,
) {
    var name by rememberSaveable(source?.id, mode) {
        mutableStateOf(if (mode == PlanFormMode.CLONE) "${source?.name.orEmpty()} 副本" else source?.name.orEmpty())
    }
    var description by rememberSaveable(source?.id, mode) { mutableStateOf(source?.description.orEmpty()) }
    var schedule by rememberSaveable { mutableStateOf(source?.schedule ?: PlanSchedule.WEEKDAYS) }
    val title = when (mode) {
        PlanFormMode.CREATE -> "新建计划"
        PlanFormMode.EDIT -> "改名和说明"
        PlanFormMode.CLONE -> "克隆计划"
    }
    AlertDialog(
        onDismissRequest = { if (!status.busy) onDismiss() }, containerColor = AtelierTheme.colors.paper, tonalElevation = 0.dp,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                GalleryField("计划名称", name, { name = it })
                if (mode != PlanFormMode.CLONE) GalleryField("说明", description, { description = it }, singleLine = false)
                if (mode == PlanFormMode.CREATE) LineTabs(PlanSchedule.entries, schedule, { schedule = it }, { it.label })
                EditMessage(status)
            }
        },
        dismissButton = { TextButton(onDismiss, enabled = !status.busy) { Text("取消") } },
        confirmButton = { AtelierPrimaryButton({ onSave(name, schedule, description) }, enabled = name.isNotBlank() && !status.busy) {
            Text("保存")
        } },
    )
}

internal val PlanSchedule.label: String
    get() = if (this == PlanSchedule.WEEKDAYS) "按星期" else "循环训练"

internal val PlanDayKind.label: String
    get() = when (this) {
        PlanDayKind.STRENGTH -> "力量"
        PlanDayKind.ACTIVE_RECOVERY -> "主动恢复"
        PlanDayKind.BASKETBALL -> "篮球"
        PlanDayKind.FLEXIBLE -> "灵活安排"
    }

internal fun weekdayLabel(weekday: Int?): String =
    listOf("周一", "周二", "周三", "周四", "周五", "周六", "周日").getOrNull((weekday ?: 0) - 1) ?: "未设星期"

internal fun List<PlannedDay>.sortedFor(schedule: PlanSchedule): List<PlannedDay> =
    if (schedule == PlanSchedule.WEEKDAYS) sortedBy { it.day.isoWeekday ?: 8 } else sortedBy { it.day.position }

internal fun PlanDayEntity.scheduleLabel(schedule: PlanSchedule, dayNumber: Int = position): String =
    if (schedule == PlanSchedule.WEEKDAYS) weekdayLabel(isoWeekday) else "Day $dayNumber"
