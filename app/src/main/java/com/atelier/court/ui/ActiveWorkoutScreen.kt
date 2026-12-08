package com.atelier.court.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.atelier.court.data.local.*
import com.atelier.court.domain.*
import com.atelier.court.ui.components.*
import com.atelier.court.ui.components.atlas.*
import com.atelier.court.ui.exercises.LibraryEntry
import com.atelier.court.ui.exercises.LearningViewer
import com.atelier.court.ui.theme.AtelierTheme
import java.util.Locale

private enum class WorkoutStage(val label: String) { WARMUP("热身"), WORK("正式组"), STRETCH("拉伸") }

@Composable
internal fun ActiveWorkoutScreen(
    workout: ActiveWorkout, vm: Phase5ViewModel, plans: List<PlanOverview>, library: Map<String, LibraryEntry>,
    back: () -> Unit, onArena: (Boolean) -> Unit,
) {
    val session = workout.session
    val sets = workout.sets
    val ghosts by vm.ghosts.collectAsStateWithLifecycle()
    val timer by vm.timer.collectAsStateWithLifecycle()
    val sound by vm.sound.collectAsStateWithLifecycle()
    val awake by vm.keepScreenOn.collectAsStateWithLifecycle()
    val planDay = plans.asSequence().flatMap { it.days.asSequence() }.firstOrNull { it.day.id == session.planDayId }
    val working = sets.filter { it.setType == SetType.WORKING }
    val canFinish = WorkoutRules.canFinish(sets)
    var stage by rememberSaveable(session.id) {
        mutableStateOf(if (canFinish) WorkoutStage.STRETCH
            else if (working.any { it.completedAtEpochMs != null }) WorkoutStage.WORK else WorkoutStage.WARMUP)
    }
    var atlas by rememberSaveable(session.id) { mutableStateOf<String?>(null) }
    var swap by rememberSaveable(session.id) { mutableStateOf<Int?>(null) }
    var expanded by rememberSaveable(session.id) { mutableStateOf(false) }
    var abandon by rememberSaveable(session.id) { mutableStateOf(false) }
    val colors = AtelierTheme.colors
    val type = AtelierTheme.typography
    val isArena = expanded && timer != null
    val arenaCallback by rememberUpdatedState(onArena)
    DisposableEffect(isArena) {
        arenaCallback(isArena)
        onDispose { arenaCallback(false) }
    }
    BackHandler(expanded && timer != null) { expanded = false }
    LaunchedEffect(timer == null) { if (timer == null) expanded = false }
    LaunchedEffect(canFinish) { if (canFinish && stage == WorkoutStage.WORK) stage = WorkoutStage.STRETCH }

    Box(Modifier.fillMaxSize().imePadding()) {
        Column(Modifier.fillMaxSize()) {
            LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp)) {
                item("header") {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.weight(1f)) { PageTitle(session.dayTitleSnapshot, back) }
                        TextButton({ vm.keepScreenOn.value = !awake }) { Text(if (awake) "常亮开" else "常亮关") }
                    }
                    LineTabs(WorkoutStage.entries, stage, { stage = it }, WorkoutStage::label)
                }
                item("stage") {
                    when (stage) {
                        WorkoutStage.WARMUP -> GalleryPaperCard(Modifier.fillMaxWidth()) {
                            Text("热身 · ${planDay?.day?.warmupMinutes ?: 5} 分钟", style = type.heading)
                            Text(planDay?.day?.warmupNote ?: "快走或轻踩车，随后按需要记录轻量热身组。")
                            AtelierSecondaryButton({ stage = WorkoutStage.WORK }) { Text("进入正式组") }
                        }
                        WorkoutStage.WORK -> Text("已完成 ${WorkoutExecution.logicalCount(working)} 组", style = type.label)
                        WorkoutStage.STRETCH -> GalleryPaperCard(Modifier.fillMaxWidth()) {
                            val minimum = planDay?.day?.stretchMinSeconds ?: 20
                            val maximum = planDay?.day?.stretchMaxSeconds ?: 30
                            Text("温和拉伸 · $minimum–$maximum 秒／侧", style = type.heading)
                            Text(planDay?.day?.stretchNote ?: "每侧一轮，时间紧可以跳过。练后拉伸对减少酸痛的效果有限。")
                            if (canFinish) TextButton(vm::finish) { Text("跳过拉伸并结束") }
                            else Text("正式组尚未完成，可返回继续记录。", color = colors.secondaryInk)
                        }
                    }
                }
                if (stage != WorkoutStage.STRETCH) {
                    val groups = sets.groupBy { it.exercisePosition }.entries.sortedBy { it.key }
                    items(groups.size, key = { groups[it].key }) { index ->
                        val (position, rows) = groups[index]
                        val first = rows.first { it.setType == SetType.WORKING }
                        val previous = ghosts[first.exerciseId].orEmpty()
                        ExerciseSetCard(first, rows, previous, library[first.exerciseId]?.exercise, stage, vm,
                            { atlas = first.exerciseId }, { swap = position })
                    }
                }
                item("actions") {
                    if (canFinish) AtelierPrimaryButton(vm::finish, Modifier.fillMaxWidth()) { Text("完成训练") }
                    TextButton({ abandon = true }, Modifier.heightIn(min = 48.dp)) { Text("结束并放弃草稿", color = colors.secondaryInk) }
                }
            }
            timer?.let { current ->
                FloatingRestTimerCapsule(current.state, vm::timerAction, sound, vm::toggleSound, vm::stopTimer,
                    Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp), onExpand = { expanded = true })
            }
        }
        val current = timer
        AnimatedVisibility(expanded && current != null, enter = fadeIn(), exit = fadeOut()) {
            if (current != null) ArenaTimer(current, library[current.set.exerciseId], sets, ghosts,
                { expanded = false }, vm::timerAction)
        }
    }

    atlas?.let { id -> library[id]?.let { entry -> WorkoutLearningSheet(entry, vm) { atlas = null } } }
    swap?.let { position ->
        val first = working.firstOrNull { it.exercisePosition == position }
        if (first != null) {
            val linked = planDay?.entries?.firstOrNull { it.id == first.planDayExerciseIdSnapshot }
            val other = linked?.let { if (first.exerciseId == it.exerciseId) it.alternativeExerciseId else it.exerciseId }
            SwapSheet(first, other?.let { library[it]?.exercise?.name }, vm) { swap = null }
        }
    }
    if (abandon) AlertDialog(onDismissRequest = { abandon = false }, title = { Text("放弃本次训练？") },
        text = { Text("已记组会留在放弃记录里。下次开始时会创建新训练。") },
        confirmButton = { TextButton({ abandon = false; vm.abandon(); back() }) { Text("放弃训练") } },
        dismissButton = { TextButton({ abandon = false }) { Text("继续记录") } })
}

@Composable
private fun ExerciseSetCard(
    first: SetLogEntity, rows: List<SetLogEntity>, previous: List<SetLogEntity>, exercise: ExerciseEntity?,
    stage: WorkoutStage, vm: Phase5ViewModel, openAtlas: () -> Unit, openSwap: () -> Unit,
) {
    val type = AtelierTheme.typography
    val colors = AtelierTheme.colors
    val target = first.targetSnapshot
    val canSwap = rows.all(WorkoutRules::isUntouched)
    val isWorking = stage == WorkoutStage.WORK
    val visible = if (isWorking) rows else rows.filter { it.setType == SetType.WARMUP }
    val groups = visible.groupBy { it.setType to it.setNumber }.entries
        .sortedWith(compareBy({ it.key.first.ordinal }, { it.key.second }))
    GalleryPaperCard(Modifier.fillMaxWidth()) {
        Text(first.exerciseNameSnapshot, style = type.editorialHeading)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            TextButton(openAtlas, Modifier.heightIn(min = 48.dp), enabled = exercise != null) {
                Icon(AtelierIcons.Layers, null, Modifier.size(16.dp))
                Spacer(Modifier.width(5.dp))
                Text("图谱 / ATLAS", color = colors.ink, style = type.label)
            }
            TextButton(openSwap, Modifier.heightIn(min = 48.dp), enabled = canSwap) {
                Icon(AtelierIcons.Switch, null, Modifier.size(15.dp))
                Spacer(Modifier.width(5.dp))
                Text("替代 / SWAP", color = colors.secondaryInk.copy(alpha = if (canSwap) 1f else 0.62f), style = type.label)
            }
        }
        val amount = if (target.minHoldSeconds != null) "${target.minHoldSeconds}–${target.maxHoldSeconds} 秒"
            else "${target.minReps}–${target.maxReps} 次"
        Text("${target.sets} 组 × $amount${if (target.unilateral) "／侧" else ""} · 休息 ${target.restMinSeconds} 秒",
            style = type.label, color = colors.secondaryInk)
        if (first.instructionSnapshot.isNotBlank()) Text(first.instructionSnapshot,
            style = type.body, color = if (first.exerciseId in WorkoutExecution.benchIds) colors.ochre else colors.ink)
        val unfinished = rows.firstOrNull { it.setType == SetType.WORKING && it.completedAtEpochMs == null }
        if (unfinished?.allowDiscomfortSkip == true) {
            TextButton({ vm.skip(unfinished) }) { Text(if (unfinished.isSkipped) "恢复剩余组" else "肩肘不适 · 跳过剩余组") }
        }
        for ((index, group) in groups.withIndex()) {
            val row = group.value.first()
            key(row.id) {
                SetEntryRow(row, group.value.all { it.completedAtEpochMs != null },
                    groups.getOrNull(index - 1)?.value?.firstOrNull(),
                    previous.firstOrNull { it.setNumber == row.setNumber && it.side == row.side } ?: previous.firstOrNull(),
                    exercise, vm)
            }
        }
        if (unfinished?.isSkipped != true) TextButton({ vm.addWarmup(first) }) { Text("＋ 热身组") }
    }
}

@Composable
private fun SetEntryRow(set: SetLogEntity, complete: Boolean, previous: SetLogEntity?, ghost: SetLogEntity?,
    exercise: ExerciseEntity?, vm: Phase5ViewModel) {
    val type = AtelierTheme.typography
    val colors = AtelierTheme.colors
    val target = set.targetSnapshot
    val timed = target.minHoldSeconds != null
    var kg by rememberSaveable(set.id) { mutableStateOf(set.weightKg?.let(::grams).orEmpty()) }
    var count by rememberSaveable(set.id) { mutableStateOf((if (timed) set.holdSeconds else set.reps)?.toString().orEmpty()) }
    var rir by rememberSaveable(set.id) { mutableStateOf(set.rirValue?.toString().orEmpty()) }
    var seconds by rememberSaveable(set.id) {
        mutableIntStateOf(WorkoutExecution.sideSeconds(set.exerciseId, target, exercise?.muscles.orEmpty()))
    }
    LaunchedEffect(complete, set.holdSeconds) {
        if (complete && timed && set.holdSeconds != null) count = set.holdSeconds.toString()
    }
    val reps = count.toIntOrNull()
    val valid = (reps ?: 0) > 0 && (kg.isBlank() || kg.replace(',', '.').toDoubleOrNull()?.isFinite() == true)
    fun persist(done: Boolean, startRest: Boolean = false) {
        val value = count.toIntOrNull()
        vm.edit(set, SetInput(kg.replace(',', '.').toDoubleOrNull(), reps = value.takeUnless { timed },
            holdSeconds = value.takeIf { timed }, rirValue = rir.toIntOrNull(), completed = done && (value ?: 0) > 0), startRest)
    }
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        HorizontalDivider(color = colors.border, thickness = 0.8.dp)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            Text("${if (set.setType == SetType.WARMUP) "热" else "组"}${set.setNumber}", style = type.label,
                modifier = Modifier.width(30.dp))
            SetNumberField("重量 kg", kg, ghost?.weightKg?.let(::grams) ?: target.startingWeightKg?.let(::grams), !set.isSkipped,
                Modifier.weight(1.25f), decimal = true) { kg = it; persist(complete) }
            SetNumberField(if (timed) "秒" else "次数", count,
                (if (timed) ghost?.holdSeconds else ghost?.reps)?.toString(), !set.isSkipped,
                Modifier.weight(1f)) { count = it; persist(complete) }
            val rirColor = when (rir.toIntOrNull()) { 2, 3 -> colors.sage; 0, 1 -> colors.ochre; else -> colors.ink }
            SetNumberField("RIR", rir, ghost?.rirValue?.toString(), !set.isSkipped, Modifier.weight(0.85f),
                tint = rirColor) { rir = it; persist(complete) }
            IconButton({ persist(!complete, !complete) }, Modifier.size(48.dp), enabled = !set.isSkipped && (valid || complete)) {
                Icon(AtelierIcons.Check, if (complete) "取消本组完成" else "完成本组",
                    tint = if (complete) colors.orange else colors.secondaryInk)
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            if (previous != null && !set.isSkipped) TextButton({
                kg = previous.weightKg?.let(::grams).orEmpty()
                count = (if (timed) previous.holdSeconds else previous.reps)?.toString().orEmpty()
                rir = previous.rirValue?.toString().orEmpty()
                persist(complete)
            }, contentPadding = PaddingValues(horizontal = 7.dp)) { Text("复制上组", style = type.label) }
            if (set.setType == SetType.WARMUP) TextButton({ vm.removeWarmup(set) },
                contentPadding = PaddingValues(horizontal = 7.dp)) { Text("删除热身组", style = type.label) }
        }
        if (target.unilateral && !set.isSkipped && !complete) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                TextButton({ vm.unilateral(set, seconds) }, Modifier.weight(1f)) { Text("单侧节拍 · ${seconds}s") }
                TextButton({ seconds = (seconds - 5).coerceAtLeast(5) }) { Text("−5s", style = type.label) }
                TextButton({ seconds = (seconds + 5).coerceAtMost(300) }) { Text("+5s", style = type.label) }
            }
        }
    }
}

@Composable
private fun SetNumberField(label: String, value: String, ghost: String?, enabled: Boolean, modifier: Modifier,
    decimal: Boolean = false, tint: Color = Color.Unspecified, onEdit: (String) -> Unit) {
    val type = AtelierTheme.typography
    val colors = AtelierTheme.colors
    Column(modifier) {
        Text(label, style = type.eyebrow, color = colors.secondaryInk, maxLines = 1)
        BasicTextField(value, {
            val normalized = it.replace(',', '.')
            val valid = if (decimal) normalized.matches(Regex("[0-9]{0,5}(\\.[0-9]{0,2})?"))
                else normalized.length <= 4 && normalized.all(Char::isDigit)
            if (valid) onEdit(normalized)
        }, Modifier.fillMaxWidth().semantics { contentDescription = label },
            enabled = enabled, singleLine = true,
            textStyle = type.number.copy(fontSize = 24.sp, lineHeight = 27.sp, color = tint.takeUnless { it == Color.Unspecified } ?: colors.ink),
            keyboardOptions = KeyboardOptions(keyboardType = if (decimal) KeyboardType.Decimal else KeyboardType.Number),
            cursorBrush = SolidColor(colors.orange),
            decorationBox = { field ->
                Box(Modifier.fillMaxWidth().heightIn(min = 48.dp).background(colors.stone, AtelierTheme.shapes.control)
                    .padding(horizontal = 7.dp), contentAlignment = Alignment.CenterStart) {
                    if (value.isEmpty() && ghost != null) Text(ghost, color = colors.secondaryInk,
                        style = type.number.copy(fontSize = 21.sp, lineHeight = 24.sp), maxLines = 1)
                    field()
                }
            })
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun WorkoutLearningSheet(entry: LibraryEntry, vm: Phase5ViewModel, close: () -> Unit) {
    var atlas by rememberSaveable { mutableStateOf(true) }
    val media by remember(entry.exercise.id) { vm.catalog.observeMedia(entry.exercise.id) }
        .collectAsStateWithLifecycle(initialValue = emptyList())
    val refs by remember { vm.catalog.observeYouTubeReferences() }.collectAsStateWithLifecycle(initialValue = emptyList())
    val exercise = entry.exercise
    ModalBottomSheet(onDismissRequest = close, containerColor = AtelierTheme.colors.paper, tonalElevation = 0.dp) {
        Column(Modifier.fillMaxWidth().heightIn(max = 550.dp).verticalScroll(rememberScrollState()).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(exercise.name, style = AtelierTheme.typography.editorialHeading)
            LineTabs(listOf(true, false), atlas, { atlas = it }, { if (it) "2K 肌群红光" else "节奏与视频" })
            if (atlas) {
                MuscleAtlasStage(entry.highlights, MuscleAtlasAssetCatalog.resolvePreferredView(entry.highlights), AtlasStageMode.SHEET)
                AtlasMuscleLabels(entry.highlights)
                Text(exercise.cue)
            } else LearningViewer(exercise, media, (media.filter { it.type == MediaType.YOUTUBE_SEGMENT } +
                refs.filter { ref -> ref.chapters.any { it.exerciseId == exercise.id } }).distinctBy { it.videoId })
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SwapSheet(set: SetLogEntity, alternative: String?, vm: Phase5ViewModel, close: () -> Unit) {
    val rules by produceState(emptyList<EquipmentSwapRuleEntity>(), set.exerciseId) { value = vm.swaps.rulesFor(set.exerciseId) }
    val scientific by produceState(emptyList<ExerciseEntity>(), set.exerciseId) { value = vm.swaps.findScientificAlternatives(set.exerciseId) }
    var save by rememberSaveable { mutableStateOf(false) }
    ModalBottomSheet(onDismissRequest = close, containerColor = AtelierTheme.colors.paper, tonalElevation = 0.dp) {
        LazyColumn(Modifier.fillMaxWidth().heightIn(max = 520.dp), contentPadding = PaddingValues(20.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)) {
            item { PageTitle("替代 · ${set.exerciseNameSnapshot}") }
            if (alternative != null && set.swapRuleId == null) item {
                Text("计划备选 · 两个动作二选一", style = AtelierTheme.typography.label)
                AtelierSecondaryButton({ vm.plannedSwap(set); close() }) { Text(alternative) }
            }
            items(rules.size, key = { rules[it].id }) { index ->
                val rule = rules[index]
                GalleryPaperCard(Modifier.fillMaxWidth()) {
                    Text(rule.title, style = AtelierTheme.typography.label)
                    if (rule.note.isNotBlank()) Text(rule.note)
                    TextButton({ vm.swap(set, rule.id); close() }) { Text("使用此替代") }
                }
            }
            if (scientific.isNotEmpty()) item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(save, { save = it })
                    Text("保存为常用替代规则")
                }
            }
            items(scientific.size, key = { scientific[it].id }) { index ->
                val item = scientific[index]
                TextButton({ vm.scientificSwap(set, item.id, save); close() }) { Text("${item.name} · ${item.tier?.label}") }
            }
            if (rules.isEmpty() && scientific.isEmpty() && alternative == null) item { Text("暂无适用替代。") }
        }
    }
}

@Composable
private fun ArenaTimer(timer: WorkoutTimer, entry: LibraryEntry?, sets: List<SetLogEntity>,
    ghosts: Map<String, List<SetLogEntity>>, close: () -> Unit, action: (TimerAction) -> Unit) {
    val colors = AtelierTheme.colors
    val type = AtelierTheme.typography
    val stage = timer.state.stage
    val seconds = timer.state.remainingSeconds ?: 0
    val next = sets.firstOrNull { it.exercisePosition == timer.set.exercisePosition &&
        it.setType == SetType.WORKING && !it.isSkipped && it.completedAtEpochMs == null }
    val ghost = ghosts[timer.set.exerciseId]?.firstOrNull { it.setNumber == next?.setNumber }
        ?: ghosts[timer.set.exerciseId]?.firstOrNull()
    val weight = next?.weightKg ?: ghost?.weightKg ?: timer.set.targetSnapshot.startingWeightKg
    val nextAmount = next?.reps ?: ghost?.reps ?: next?.targetSnapshot?.minReps
    val restLabel = when (stage) {
        TimerStage.LEFT_SIDE -> "左侧"
        TimerStage.SWITCH_CUE -> "换边"
        TimerStage.RIGHT_SIDE -> "右侧"
        TimerStage.REST -> "组间休息"
        TimerStage.FINISHED -> if (timer.state.autoRest) "休息完成" else "两侧结束 · 请确认本组"
    }
    Column(Modifier.fillMaxSize().background(colors.arena).verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(restLabel, color = colors.paper, style = type.label)
            TextButton(close) { Text("收起计时", color = colors.paper) }
        }
        Text(String.format(Locale.ROOT, "%02d:%02d", seconds / 60, seconds % 60), color = colors.paper,
            style = type.timer.copy(fontSize = 109.sp, lineHeight = 112.sp), maxLines = 1)
        Text(timer.set.exerciseNameSnapshot, color = colors.paper, style = type.editorialHeading)
        val highlights = entry?.highlights ?: MuscleHighlightSpec(emptySet(), emptySet())
        MuscleAtlasStage(highlights, MuscleAtlasAssetCatalog.resolvePreferredView(highlights), AtlasStageMode.SHEET)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            for (color in listOf(colors.slate, colors.orange, colors.sage)) Box(Modifier.weight(1f).height(2.dp).background(color))
        }
        if (next != null && nextAmount != null) Text("下一组参考 · ${weight?.let { "${grams(it)} kg × " }.orEmpty()}$nextAmount 次",
            style = type.label, color = colors.paper)
        if (next?.targetSnapshot?.minHoldSeconds != null) Text("下一组参考 · ${next.targetSnapshot.minHoldSeconds} 秒／侧",
            style = type.label, color = colors.paper)
        if (stage != TimerStage.FINISHED) {
            val canAdjust = stage == TimerStage.REST
            Row(Modifier.fillMaxWidth().background(colors.orange, AtelierTheme.shapes.capsule),
                horizontalArrangement = Arrangement.SpaceEvenly) {
                if (canAdjust) TextButton({ action(TimerAction.MINUS_15) }) { Text("−15s", color = colors.ink, style = type.label) }
                TextButton({ action(TimerAction.ADVANCE) }) {
                    Text(if (stage == TimerStage.REST) "跳过休息" else "下一阶段", color = colors.ink, style = type.label)
                }
                if (canAdjust) TextButton({ action(TimerAction.PLUS_15) }) { Text("+15s", color = colors.ink, style = type.label) }
            }
        }
    }
}

@Composable
internal fun WorkoutSummaryScreen(summary: WorkoutSummary, close: () -> Unit) {
    val workout = summary.workout
    val working = WorkoutExecution.workingSets(workout.sets)
    val type = AtelierTheme.typography
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        item {
            PageTitle("训练完成", close)
            Text(workout.session.dayTitleSnapshot, style = type.editorialHeading)
        }
        item {
            GalleryPaperCard(Modifier.fillMaxWidth()) {
                Text("${WorkoutExecution.logicalCount(workout.sets.filter { it.setType == SetType.WORKING })} 组", style = type.number)
                Text("${grams(WorkoutExecution.tonnage(working))} kg", style = type.number)
                Text("正式组总负荷", style = type.label)
            }
        }
        val exercises = working.distinctBy { it.exercisePosition }
        items(exercises.size, key = { exercises[it].exercisePosition }) { index ->
            val exercise = exercises[index]
            val assessment = summary.advice[exercise.exercisePosition]
            GalleryPaperCard(Modifier.fillMaxWidth()) {
                Text(exercise.exerciseNameSnapshot, style = type.heading)
                assessment?.estimated1RmKg?.let { Text("Epley 估算 1RM · ${grams(it)} kg", style = type.label) }
                assessment?.doubleProgression?.let { advice ->
                    Text(advice.reasonText)
                    val prescription = listOfNotNull(advice.suggestedWeightKg?.let { "${grams(it)} kg" },
                        advice.suggestedReps?.let { "$it 次" })
                    if (prescription.isNotEmpty()) Text(prescription.joinToString(" × "), style = type.number)
                }
            }
        }
        item { AtelierPrimaryButton(close, Modifier.fillMaxWidth()) { Text("回到今日") } }
    }
}
