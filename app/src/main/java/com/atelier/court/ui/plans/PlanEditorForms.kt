package com.atelier.court.ui.plans

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.atelier.court.data.local.*
import com.atelier.court.domain.WorkoutExecution
import com.atelier.court.ui.*
import com.atelier.court.ui.components.*
import com.atelier.court.ui.exercises.ExerciseFilter
import com.atelier.court.ui.exercises.LibraryEntry
import com.atelier.court.ui.exercises.MusclePicker
import com.atelier.court.ui.theme.AtelierTheme

@Composable
internal fun DayEditorDialog(
    plan: TrainingPlanEntity,
    source: PlanDayEntity?,
    status: EditStatus,
    onDismiss: () -> Unit,
    onSave: (PlanDayEntity) -> Unit,
) {
    var title by rememberSaveable(source?.id) { mutableStateOf(source?.title.orEmpty()) }
    var kind by rememberSaveable(source?.id) { mutableStateOf(source?.kind ?: PlanDayKind.STRENGTH) }
    var weekday by rememberSaveable(source?.id) { mutableIntStateOf(source?.isoWeekday ?: 1) }
    var note by rememberSaveable(source?.id) { mutableStateOf(source?.basketballNote.orEmpty()) }
    val kinds = listOf(PlanDayKind.STRENGTH, PlanDayKind.ACTIVE_RECOVERY, PlanDayKind.BASKETBALL) +
        listOfNotNull(PlanDayKind.FLEXIBLE.takeIf { source?.kind == it })
    AlertDialog(
        onDismissRequest = { if (!status.busy) onDismiss() }, containerColor = AtelierTheme.colors.paper, tonalElevation = 0.dp,
        title = { Text(if (source == null) "新增训练日" else "编辑训练日") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                GalleryField("名称", title, { title = it })
                GalleryPicker("类型", kind, kinds, { it.label }, { kind = it })
                if (plan.schedule == PlanSchedule.WEEKDAYS) {
                    GalleryPicker("绑定星期", weekday, (1..7).toList(), { weekdayLabel(it) }, { weekday = it })
                }
                GalleryField("备注", note, { note = it }, singleLine = false)
                EditMessage(status)
            }
        },
        dismissButton = { TextButton(onDismiss, enabled = !status.busy) { Text("取消") } },
        confirmButton = {
            AtelierPrimaryButton({
                val bound = if (plan.schedule == PlanSchedule.WEEKDAYS) weekday else source?.isoWeekday
                val initial = source ?: PlanDayEntity("", plan.id, 0, bound, title, kind)
                onSave(initial.copy(title = title, isoWeekday = bound, kind = kind,
                    basketballNote = note.trim().ifBlank { null }))
            }, enabled = title.isNotBlank() && !status.busy) { Text("保存") }
        },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun TargetEditorSheet(
    name: String,
    entry: PlanDayExerciseEntity,
    status: EditStatus,
    onDismiss: () -> Unit,
    onSave: (PlanDayExerciseEntity) -> Unit,
    onArchive: () -> Unit,
) {
    val original = entry.target
    val display = WorkoutExecution.effectiveTarget(entry.exerciseId, original)
    var sets by rememberSaveable(entry.id) { mutableIntStateOf(original.sets) }
    var timed by rememberSaveable(entry.id) { mutableStateOf(original.minHoldSeconds != null) }
    var minReps by rememberSaveable(entry.id) { mutableIntStateOf(original.minReps ?: 8) }
    var maxReps by rememberSaveable(entry.id) { mutableIntStateOf(original.maxReps ?: 12) }
    var minHold by rememberSaveable(entry.id) { mutableIntStateOf(original.minHoldSeconds ?: 20) }
    var maxHold by rememberSaveable(entry.id) { mutableIntStateOf(original.maxHoldSeconds ?: 30) }
    var restMin by rememberSaveable(entry.id) { mutableIntStateOf(display.restMinSeconds) }
    var restMax by rememberSaveable(entry.id) { mutableIntStateOf(display.restMaxSeconds) }
    var defaultRest by rememberSaveable(entry.id) { mutableStateOf(WorkoutExecution.prefersDefaultRest(entry.exerciseId, original)) }
    var rirMin by rememberSaveable(entry.id) { mutableIntStateOf(original.rirMin) }
    var rirMax by rememberSaveable(entry.id) { mutableIntStateOf(original.rirMax) }
    var unilateral by rememberSaveable(entry.id) { mutableStateOf(original.unilateral) }
    var benchmark by rememberSaveable(entry.id) { mutableStateOf(entry.isMonthlyBenchmark) }
    var discomfort by rememberSaveable(entry.id) { mutableStateOf(entry.skipIfShoulderOrElbowDiscomfort) }
    var archive by rememberSaveable(entry.id) { mutableStateOf(false) }
    ModalBottomSheet(onDismissRequest = { if (!status.busy) onDismiss() }, containerColor = AtelierTheme.colors.paper,
        tonalElevation = 0.dp, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(name, style = AtelierTheme.typography.heading)
            CountStepper("目标组数", "组", sets, 1..8) { sets = it }
            LineTabs(listOf(false, true), timed, { timed = it }, { if (it) "按时长" else "按次数" })
            if (timed) {
                TargetRange("时长", "秒", minHold, maxHold, 1..600, 1) { lo, hi -> minHold = lo; maxHold = hi }
            } else {
                TargetRange("次数", "次", minReps, maxReps, 1..99, 1) { lo, hi -> minReps = lo; maxReps = hi }
            }
            ToggleRow("使用默认休息（${WorkoutExecution.defaultRest(entry.exerciseId)} 秒）", defaultRest) { defaultRest = it }
            if (!defaultRest) {
                TargetRange("组间休息", "秒", restMin, restMax, 0..600, 5) { lo, hi -> restMin = lo; restMax = hi }
            }
            TargetRange("目标 RIR", "RIR", rirMin, rirMax, 0..10, 1) { lo, hi -> rirMin = lo; rirMax = hi }
            ToggleRow("单侧执行", unilateral) { unilateral = it }
            ToggleRow("月度基准追踪", benchmark) { benchmark = it }
            ToggleRow("肩肘不适时允许跳过", discomfort) { discomfort = it }
            EditMessage(status)
            AtelierPrimaryButton({
                onSave(entry.copy(
                    target = original.copy(sets = sets, minReps = minReps.takeUnless { timed },
                        maxReps = maxReps.takeUnless { timed }, minHoldSeconds = minHold.takeIf { timed },
                        maxHoldSeconds = maxHold.takeIf { timed },
                        restMinSeconds = if (defaultRest) WorkoutExecution.defaultRest(entry.exerciseId) else restMin,
                        restMaxSeconds = if (defaultRest) WorkoutExecution.defaultRest(entry.exerciseId) else restMax,
                        rirMin = rirMin, rirMax = rirMax, unilateral = unilateral, useDefaultRest = defaultRest),
                    isMonthlyBenchmark = benchmark, skipIfShoulderOrElbowDiscomfort = discomfort,
                ))
            }, Modifier.fillMaxWidth(), enabled = !status.busy) { Text("保存训练目标") }
            TextButton({ archive = true }, Modifier.heightIn(min = 48.dp), enabled = !status.busy) { Text("从训练日归档") }
        }
    }
    if (archive) {
        ConfirmAction("从训练日归档？", "「$name」将从该训练日隐藏。动作库与历史训练记录仍可使用。",
            "归档动作", status, { archive = false }, onArchive)
    }
}

@Composable
private fun CountStepper(label: String, unit: String, value: Int, range: IntRange, step: Int = 1, onChange: (Int) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(label, style = AtelierTheme.typography.label, color = AtelierTheme.colors.secondaryInk)
        OneHandStepper(value.toDouble(), { onChange(it.toInt()) }, unit, step.toDouble(),
            range.first.toDouble()..maxOf(range.last, value).toDouble(), label)
    }
}

@Composable
private fun TargetRange(
    label: String, unit: String, minimum: Int, maximum: Int,
    range: IntRange, step: Int, onChange: (Int, Int) -> Unit,
) {
    CountStepper("$label 下限", unit, minimum, range, step) { next -> onChange(next, maxOf(next, maximum)) }
    CountStepper("$label 上限", unit, maximum, range, step) { next -> onChange(minOf(next, minimum), next) }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun PlanExercisePicker(
    library: List<LibraryEntry>,
    status: EditStatus,
    onDismiss: () -> Unit,
    onAdd: (List<ExerciseEntity>) -> Unit,
) {
    var query by rememberSaveable { mutableStateOf("") }
    var region by rememberSaveable { mutableStateOf<MuscleRegion?>(null) }
    var selected by rememberSaveable { mutableStateOf(arrayListOf<String>()) }
    val matches = remember(library, region, query) { ExerciseFilter(keyword = query, region = region).apply(library) }
    val byId = remember(library) { library.associateBy { it.exercise.id } }
    val exercises = selected.mapNotNull { byId[it]?.exercise }
    ModalBottomSheet(onDismissRequest = { if (!status.busy) onDismiss() }, containerColor = AtelierTheme.colors.paper,
        tonalElevation = 0.dp, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(Modifier.fillMaxWidth().imePadding().padding(horizontal = 20.dp).padding(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("从动作库添加", style = AtelierTheme.typography.heading)
            GalleryField("搜索动作", query, { query = it })
            MusclePicker(region) { region = it }
            Text("${matches.size} 个动作 · 已选 ${exercises.size} 个", style = AtelierTheme.typography.label)
            LazyColumn(Modifier.weight(1f, fill = false)) {
                if (matches.isEmpty()) item { Text("没有符合条件的动作。") }
                items(matches, key = { it.exercise.id }) { entry ->
                    val id = entry.exercise.id
                    val checked = id in selected
                    Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).toggleable(checked, role = Role.Checkbox) {
                        selected = ArrayList(if (it) selected + id else selected - id)
                    }, verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked, onCheckedChange = null, modifier = Modifier.padding(end = 12.dp))
                        Text(entry.exercise.name, Modifier.weight(1f))
                        entry.exercise.tier?.let { TierMark(it.label) }
                    }
                }
            }
            EditMessage(status)
            AtelierPrimaryButton({ onAdd(exercises) }, Modifier.fillMaxWidth(), enabled = exercises.isNotEmpty() && !status.busy) {
                Text("添加所选动作")
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun PlanDestinationSheet(
    exercise: ExerciseEntity,
    overviews: List<PlanOverview>,
    viewModel: Phase4ViewModel,
    status: EditStatus,
    onDismiss: () -> Unit,
    onAdded: () -> Unit,
) {
    var planId by rememberSaveable { mutableStateOf<String?>(null) }
    var dayId by rememberSaveable { mutableStateOf<String?>(null) }
    val plan = overviews.firstOrNull { it.plan.id == planId } ?: overviews.firstOrNull()
    val days = plan?.days?.sortedFor(plan.plan.schedule).orEmpty()
    val selected = days.firstOrNull { it.day.id == dayId } ?: days.firstOrNull()
    ModalBottomSheet(onDismissRequest = { if (!status.busy) onDismiss() }, containerColor = AtelierTheme.colors.paper,
        tonalElevation = 0.dp, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("加入训练计划", style = AtelierTheme.typography.heading)
            Text(exercise.name)
            if (plan != null) {
                GalleryPicker("计划", plan.plan.id, overviews.map { it.plan.id },
                    { id -> overviews.first { it.plan.id == id }.plan.name },
                    { planId = it; dayId = null })
                if (selected != null) {
                    GalleryPicker("训练日", selected.day.id, days.map { it.day.id },
                        { id ->
                            val index = days.indexOfFirst { it.day.id == id }
                            "${days[index].day.scheduleLabel(plan.plan.schedule, index + 1)} · ${days[index].day.title}"
                        }, { dayId = it })
                } else {
                    Text("该计划还没有训练日。")
                }
            }
            EditMessage(status)
            AtelierPrimaryButton({
                val destination = selected ?: return@AtelierPrimaryButton
                viewModel.mutate(onSaved = { onAdded() }) { viewModel.planActions.append(destination.day.id, listOf(exercise)) }
            }, Modifier.fillMaxWidth(), enabled = selected != null && !status.busy) { Text("加入训练日") }
        }
    }
}
