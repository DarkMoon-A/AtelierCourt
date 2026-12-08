package com.atelier.court.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.atelier.court.data.local.*
import com.atelier.court.data.seed.ProgressSeeds
import com.atelier.court.ui.components.*
import com.atelier.court.ui.components.atlas.*
import com.atelier.court.ui.exercises.LibraryEntry
import com.atelier.court.ui.theme.AtelierTheme

@Composable
internal fun TodayScreen(
    plans: List<PlanOverview>, library: Map<String, LibraryEntry>, vm: Phase5ViewModel,
    onWorkout: () -> Unit, onNutrition: () -> Unit, onReview: () -> Unit, onWarmup: () -> Unit,
    onShooting: () -> Unit, onPlans: () -> Unit, onAtlas: (AtlasSelection) -> Unit,
) {
    val date by vm.today.collectAsStateWithLifecycle()
    val active by vm.active.collectAsStateWithLifecycle()
    val config by vm.config.collectAsStateWithLifecycle()
    val meals by vm.meals.collectAsStateWithLifecycle()
    val history by vm.history.collectAsStateWithLifecycle()
    val exhibits by vm.exhibits.collectAsStateWithLifecycle()
    val plan = plans.firstOrNull { it.plan.isActive }
    val days = plan?.days.orEmpty()
    val strength = days.filter { it.day.kind == PlanDayKind.STRENGTH && it.entries.isNotEmpty() }
    val scheduled = days.firstOrNull { it.day.isoWeekday == date.dayOfWeek.value }
    val rotatingId by produceState<String?>(null, plan, history) {
        value = if (plan?.plan?.schedule == PlanSchedule.ROTATING) vm.trainingPlans.nextRotatingStrengthDay(plan.plan.id)?.id else null
    }
    var chosen by rememberSaveable(date.toString(), plan?.plan?.id) { mutableStateOf<String?>(null) }
    val hero = strength.firstOrNull { it.day.id == chosen }
        ?: if (plan?.plan?.schedule == PlanSchedule.ROTATING) strength.firstOrNull { it.day.id == rotatingId } else scheduled
    val selected = hero?.takeIf { it in strength }
    var startDialog by rememberSaveable { mutableStateOf(false) }
    val colors = AtelierTheme.colors
    val type = AtelierTheme.typography
    val weekDone = history.filter { it.session.localDate >= date.monday() && it.session.planId == plan?.plan?.id }
        .mapNotNull { it.session.planDayId }.toSet()
    val percent = if (strength.isEmpty()) 0 else 100 * strength.count { it.day.id in weekDone } / strength.size

    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(24.dp)) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Column(Modifier.weight(1f)) {
                    SectionEyebrow("ATELIER COURT / TODAY")
                    Text("${date.monthValue.toString().padStart(2, '0')}.${date.dayOfMonth.toString().padStart(2, '0')}", style = type.number)
                }
                AtelierSecondaryButton(onReview) {
                    Icon(AtelierIcons.Gallery, null, Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("${exhibits.count { it.unlock != null }} / ${exhibits.size} 勋章", style = type.label)
                }
            }
        }
        if (active != null) item {
            GalleryPaperCard(Modifier.fillMaxWidth()) {
                Text("${active?.session?.dayTitleSnapshot} · 草稿已保存", style = type.label)
                AtelierSecondaryButton(onWorkout) { Text("继续上次未完成的训练") }
            }
        }
        item {
            GalleryPaperCard(Modifier.fillMaxWidth()) {
                val ordinal = strength.indexOfFirst { it.day.id == selected?.day?.id } + 1
                val title = hero?.day?.title ?: "按自己的节奏安排"
                val label = when (hero?.day?.id) {
                    "day_a" -> "LEGS"
                    "day_b" -> "PULL"
                    "day_c" -> "PUSH"
                    else -> "STRENGTH"
                }
                val entries = selected?.entries.orEmpty().mapNotNull { library[it.exerciseId] }
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        if (ordinal > 0) Text("SESSION ${ordinal.toString().padStart(2, '0')} · $label",
                            style = type.display.copy(fontSize = 27.sp, lineHeight = 30.sp))
                        Text("$percent%", style = type.display.copy(fontSize = 62.sp, lineHeight = 65.sp))
                        Text("本周力量训练完成度", style = type.label, color = colors.secondaryInk)
                    }
                    if (entries.isNotEmpty()) {
                        val primary = entries.flatMap { it.highlights.primary }.toSet()
                        val highlights = MuscleHighlightSpec(primary, entries.flatMap { it.highlights.secondary }.toSet() - primary)
                        val atlas = AtlasSelection(title, highlights)
                        MuscleAtlasStage(highlights, AtlasView.BOTH, AtlasStageMode.COMPACT, Modifier.weight(1f),
                            onOpen = { onAtlas(atlas) })
                    }
                }
                Text(listOfNotNull(title, entries.firstOrNull()?.exercise?.name).joinToString(" · "),
                    style = type.editorialHeading)
                if (selected == null) Text(hero?.day?.basketballNote ?: "可以轻松活动，也可选一个力量训练日开练。")
                if (selected != null) {
                    AtelierPrimaryButton({
                        if (selected.day.basketballNote != null || selected.entries.any { it.alternativeExerciseId != null }) startDialog = true
                        else vm.start(selected.day.id, emptySet(), onWorkout)
                    }, Modifier.fillMaxWidth(), enabled = active == null) { Text("开始今日训练") }
                }
                if (strength.isNotEmpty()) {
                    val currentId = selected?.day?.id.orEmpty()
                    GalleryPicker("训练日", currentId, strength.map { it.day.id }, { id ->
                        strength.firstOrNull { it.day.id == id }?.day?.title ?: "选择"
                    }, { chosen = it })
                } else AtelierSecondaryButton(onPlans) { Text("查看训练计划") }
            }
        }
        if (plan?.plan?.schedule == PlanSchedule.WEEKDAYS) item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                for (number in 1..7) {
                    val day = days.firstOrNull { it.day.isoWeekday == number }
                    val isToday = number == date.dayOfWeek.value
                    val dayChoice = day?.takeIf { it in strength }
                    val done = day?.day?.id in weekDone
                    val mark = when {
                        done -> "✓"
                        dayChoice != null -> "练"
                        day?.day?.kind == PlanDayKind.ACTIVE_RECOVERY -> "恢复"
                        day?.day?.kind == PlanDayKind.BASKETBALL -> "球"
                        else -> "—"
                    }
                    Column(Modifier.weight(1f).heightIn(min = 48.dp)
                        .background(if (isToday) colors.orangeTint else colors.canvas, AtelierTheme.shapes.control)
                        .then(if (dayChoice != null) Modifier.clickable { chosen = dayChoice.day.id } else Modifier)
                        .padding(vertical = 5.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("一二三四五六日"[number - 1].toString(), style = type.label)
                        Text(mark, style = type.eyebrow, color = if (done) colors.sage else colors.secondaryInk, maxLines = 1)
                    }
                }
            }
        }
        item {
            GalleryPaperCard(Modifier.fillMaxWidth()) {
                Text("今日蛋白", style = type.heading)
                val mealConfig = config ?: ProgressSeeds.protein
                ProteinTrackingBar(meals.filter { it.foodId == null }.mapTo(mutableSetOf()) { it.slot }, { onNutrition() },
                    slotGrams = mealConfig.meals.associate { it.slot to it.targetGrams },
                    targetMinGrams = mealConfig.targetMinGrams, targetMaxGrams = mealConfig.targetMaxGrams,
                    totalOverride = meals.sumOf { it.grams })
                TextButton(onNutrition, Modifier.heightIn(min = 48.dp)) { Text("记录补给 →") }
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                TodayLink("SHRed 篮球防伤热身", onWarmup, Modifier.weight(1f))
                TodayLink("轻松投篮基本功", onShooting, Modifier.weight(1f))
            }
        }
    }

    if (startDialog && selected != null) {
        var alternatives by remember(selected.day.id) { mutableStateOf(emptySet<String>()) }
        AlertDialog(onDismissRequest = { startDialog = false }, title = { Text(selected.day.title) },
            text = {
                Column {
                    selected.day.basketballNote?.let { Text(it) }
                    for (entry in selected.entries.filter { it.alternativeExerciseId != null }) {
                        val primary = library[entry.exerciseId]?.exercise?.name.orEmpty()
                        val alternate = library[entry.alternativeExerciseId]?.exercise?.name.orEmpty()
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(entry.id in alternatives, {
                                alternatives = if (it) alternatives + entry.id else alternatives - entry.id
                            })
                            Text("以${alternate}替代${primary}")
                        }
                    }
                }
            },
            confirmButton = { TextButton({
                startDialog = false
                vm.start(selected.day.id, alternatives, onWorkout)
            }) { Text("开始训练") } },
            dismissButton = { TextButton({ startDialog = false }) { Text("返回") } })
    }
}

@Composable
private fun TodayLink(label: String, open: () -> Unit, modifier: Modifier) {
    Text(label, modifier.background(AtelierTheme.colors.paper, AtelierTheme.shapes.card)
        .border(AtelierTheme.spacing.hairline, AtelierTheme.colors.border, AtelierTheme.shapes.card)
        .clickable(onClick = open).heightIn(min = 64.dp).padding(14.dp), style = AtelierTheme.typography.label,
        overflow = TextOverflow.Ellipsis)
}

@Composable
internal fun CourtPracticeScreen(shooting: Boolean, library: Map<String, LibraryEntry>, vm: Phase5ViewModel,
    back: () -> Unit, detail: (String) -> Unit) {
    val recorded by vm.court.collectAsStateWithLifecycle()
    val videos by remember { vm.catalog.observeYouTubeReferences() }.collectAsStateWithLifecycle(initialValue = emptyList())
    var level by rememberSaveable { mutableStateOf(WarmupLevel.LEVEL_1) }
    val drills = if (shooting) library.values.filter { it.exercise.kind == ExerciseKind.SHOOTING_DRILL }.sortedBy { it.exercise.drillPosition }
    else library.values.filter { row -> row.exercise.warmupPrescriptions.any { it.level == level } }
        .sortedBy { row -> row.exercise.warmupPrescriptions.first { it.level == level }.position }
    val done = recorded.any { it.completedAtEpochMs != null && if (shooting) "shooting_practice" in it.completedDrillIds
        else "shooting_practice" !in it.completedDrillIds && it.level == level }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item { PageTitle(if (shooting) "轻松投篮基本功" else "SHRed 篮球防伤热身", back) }
        item {
            if (shooting) {
                val ref = videos.firstOrNull { it.topic == MediaTopic.SHOOTING }
                ExerciseDemoViewer(youtubeId = ref?.videoId, youtubeChapters = ref?.chapters.orEmpty(),
                    availableModes = listOf(DemoMode.YOUTUBE))
            } else LineTabs(WarmupLevel.entries, level, { level = it }, { if (it == WarmupLevel.LEVEL_1) "Level 1" else "Level 2" })
        }
        items(drills.size, key = { drills[it].exercise.id }) { index ->
            val drill = drills[index].exercise
            GalleryPaperCard(Modifier.fillMaxWidth()) {
                Text(drill.name, style = AtelierTheme.typography.heading)
                Text(drill.cue)
                TextButton({ detail(drill.id) }) { Text("动作详情") }
            }
        }
        item {
            AtelierPrimaryButton({ vm.saveCourt(level.takeUnless { shooting }, drills.map { it.exercise.id }) },
                Modifier.fillMaxWidth(), enabled = !done && drills.isNotEmpty()) { Text(if (done) "今日已打卡" else "完成并打卡") }
        }
    }
}
