package com.atelier.court.ui

import android.animation.ValueAnimator
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.atelier.court.data.MedalExhibit
import com.atelier.court.data.WeekWorkout
import com.atelier.court.data.local.*
import com.atelier.court.domain.*
import com.atelier.court.ui.components.*
import com.atelier.court.ui.exercises.LibraryEntry
import com.atelier.court.ui.theme.AtelierTheme
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId

@Composable
internal fun ReviewAndHonorsScreen(honors: Boolean, showHonors: (Boolean) -> Unit, vm: Phase5ViewModel,
    plans: List<PlanOverview>, library: Map<String, LibraryEntry>) {
    Column(Modifier.fillMaxSize()) {
        Column(Modifier.padding(horizontal = 20.dp).padding(top = 16.dp)) {
            PageTitle("复盘")
            LineTabs(listOf(false, true), honors, showHonors, { if (it) "勋章展馆" else "周期复盘" })
        }
        if (honors) HonorsGallery(vm) else ReviewScreen(vm, plans, library)
    }
}

@Composable
private fun ReviewScreen(vm: Phase5ViewModel, plans: List<PlanOverview>, library: Map<String, LibraryEntry>) {
    val date by vm.today.collectAsStateWithLifecycle()
    val history by vm.history.collectAsStateWithLifecycle()
    val reviews by vm.weeks.collectAsStateWithLifecycle()
    val savedMonths by vm.months.collectAsStateWithLifecycle()
    val active = plans.firstOrNull { it.plan.isActive }
    var weekOffset by rememberSaveable { mutableIntStateOf(0) }
    val monday = date.monday().minusWeeks(weekOffset.toLong())
    val workouts = history.filter { it.session.localDate in monday..monday.plusDays(6) }
    val benchmark = active?.days.orEmpty().flatMap { it.entries }.filter { it.isMonthlyBenchmark }
    val changed = plans.flatMap { it.days }.flatMap { it.entries }.filter { it.volumeBaselineSets != null }
    val guardrail by produceState<Pair<PlanDayExerciseEntity, ProgressionAdvice>?>(null, date, history, reviews, benchmark) {
        value = null
        for (entry in benchmark) {
            val advice = try { vm.progression.assess(entry.id, date).volumeAdvice }
            catch (cancelled: kotlinx.coroutines.CancellationException) { throw cancelled }
            catch (_: IllegalArgumentException) { null }
            if (advice != null) { value = entry to advice; break }
        }
    }
    val type = AtelierTheme.typography
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(20.dp)) {
        item {
            GalleryPaperCard(Modifier.fillMaxWidth()) {
                Text("每周组次", style = type.editorialHeading)
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    TextButton({ weekOffset++ }, enabled = weekOffset < 20) { Text("上周") }
                    Text("${monday.monthValue}/${monday.dayOfMonth} 起", Modifier.weight(1f), style = type.label)
                    TextButton({ weekOffset-- }, enabled = weekOffset > 0) { Text("下周") }
                }
                WeeklyMatrix(active, workouts, library)
            }
        }
        item {
            val existing = reviews.firstOrNull { it.weekStart == monday } ?: WeeklyReviewEntity(monday)
            key(existing) { WeeklyForm(existing, vm::saveWeek) }
        }
        item {
            GalleryPaperCard(Modifier.fillMaxWidth()) {
                Text("月度趋势", style = type.editorialHeading)
                val recent = (0..5).map { YearMonth.from(date).minusMonths((5 - it).toLong()) }
                val monthReviews = savedMonths.associateBy { YearMonth.from(it.monthStart) }
                val grouped = reviews.groupBy { YearMonth.from(it.weekStart) }
                fun monthly(selector: (WeeklyReviewEntity) -> Double?, old: (MonthlyReviewEntity) -> Double?) =
                    recent.map { month ->
                        grouped[month].orEmpty().mapNotNull(selector).filter { it.isFinite() }.takeIf { it.isNotEmpty() }?.average()
                            ?: monthReviews[month]?.let(old)
                    }
                TrendLine("平均晨重", "kg", recent, monthly({ it.averageMorningWeightKg }, { it.averageMorningWeightKg }))
                TrendLine("腰围", "cm", recent, monthly({ it.waistCm }, { it.waistCm }))
                val liftIds = benchmark.map { it.exerciseId }.distinct().ifEmpty { listOf("chest_supported_row") }
                for (id in liftIds) {
                    val logs = history.groupBy { YearMonth.from(it.session.localDate) }
                    val estimates = recent.map { month ->
                        ProgressionEngine.completedEstimate(logs[month].orEmpty().flatMap { it.sets }.filter { it.exerciseId == id })
                            ?: monthReviews[month]?.takeIf { it.benchmarkExerciseId == id }?.let {
                                ProgressionEngine.epley(it.benchmarkWeightKg ?: 0.0, it.benchmarkReps ?: 0)
                            }
                    }
                    TrendLine(library[id]?.exercise?.name ?: "基准动作", "kg 估算 1RM", recent, estimates)
                }
                Text("弹跳训练参考将减脂约 5 磅与垂直跳约 1.5–2 英寸的潜在收益相关联。实际变化还取决于力量保持和技术。",
                    style = type.label, color = AtelierTheme.colors.secondaryInk)
            }
        }
        item {
            GalleryPaperCard(Modifier.fillMaxWidth()) {
                Text("加量护栏", style = type.editorialHeading)
                val suggestion = guardrail
                if (suggestion != null) {
                    Text(suggestion.second.reasonText)
                    AtelierSecondaryButton({ vm.applyVolume(suggestion.first.id) }) { Text("应用 +1 组") }
                } else if (changed.isEmpty()) Text("连续两周恢复顺畅、打球未受拖累且基准动作停滞时，会在这里给出建议。")
                for (entry in changed) {
                    Text("${library[entry.exerciseId]?.exercise?.name ?: "基准动作"} · 当前 ${entry.target.sets} 组", style = type.label)
                    TextButton({ vm.undoVolume(entry.id) }) { Text("撤回加组") }
                }
            }
        }
        item { BackupControls(vm) }
    }
}

private data class MatrixRow(val title: String, val planned: Int, val completed: Set<Int>)

@Composable
private fun WeeklyMatrix(active: PlanOverview?, workouts: List<WeekWorkout>, library: Map<String, LibraryEntry>) {
    val colors = AtelierTheme.colors
    val type = AtelierTheme.typography
    val planned = active?.days.orEmpty().filter { it.day.kind == PlanDayKind.STRENGTH }
    val actual = workouts.groupBy { it.session.planDayId }
    val plansWithLogs = planned.map { day ->
        day.day.title to (actual[day.day.id]?.firstOrNull()?.let(::matrixActual) ?: day.entries.map {
            MatrixRow(library[it.exerciseId]?.exercise?.name ?: "动作", it.target.sets, emptySet())
        })
    }
    val plannedIds = planned.mapTo(mutableSetOf()) { it.day.id }
    val additional = workouts.filter { it.session.planDayId !in plannedIds }.map { it.session.dayTitleSnapshot to matrixActual(it) } +
        actual.filterKeys { it in plannedIds }.values.flatMap { it.drop(1) }.map {
            "${it.session.dayTitleSnapshot} · ${it.session.localDate.monthValue}/${it.session.localDate.dayOfMonth}" to matrixActual(it)
        }
    val groups = plansWithLogs + additional
    if (groups.isEmpty()) Text("这一周暂无训练计划或历史记录。")
    val width = groups.flatMap { it.second }.maxOfOrNull { it.planned }?.coerceIn(1, 8) ?: 1
    for ((title, rows) in groups) {
        Text(title, style = type.label)
        for (row in rows) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(row.title, Modifier.weight(4f), style = type.label)
                for (number in 1..width) {
                    val outside = number > row.planned
                    val completed = number in row.completed
                    val mark = if (outside) "—" else if (completed) "✓" else "$number"
                    Box(Modifier.weight(1f).heightIn(min = 27.dp)
                        .background(if (outside) colors.stone else if (completed) colors.sage.copy(alpha = 0.11f) else colors.canvas,
                            AtelierTheme.shapes.control)
                        .semantics { contentDescription = if (outside) "$number 组留空" else if (completed) "$number 组已完成" else "$number 组待完成" },
                        contentAlignment = Alignment.Center) {
                        Text(mark, style = type.label, color = if (completed) colors.sage else colors.secondaryInk)
                    }
                }
            }
        }
    }
    if (groups.isNotEmpty()) Text("✓ 已完成 · — 留空", style = type.label, color = colors.secondaryInk)
}

private fun matrixActual(workout: WeekWorkout): List<MatrixRow> =
    workout.sets.groupBy { it.exercisePosition }.entries.sortedBy { it.key }.map { (_, sets) ->
        val first = sets.first()
        val done = sets.groupBy { it.setNumber }.filterValues { group ->
            group.all { it.completedAtEpochMs != null && !it.isSkipped }
        }.keys
        MatrixRow(first.exerciseNameSnapshot, first.targetSnapshot.sets, done)
    }

@Composable
private fun WeeklyForm(review: WeeklyReviewEntity, save: (WeeklyReviewEntity) -> Unit) {
    var weight by rememberSaveable { mutableStateOf(review.averageMorningWeightKg?.let(::grams).orEmpty()) }
    var waist by rememberSaveable { mutableStateOf(review.waistCm?.let(::grams).orEmpty()) }
    var games by rememberSaveable { mutableStateOf(review.intenseBasketballGames.toString()) }
    var notes by rememberSaveable { mutableStateOf(review.nextWeekChange) }
    var recovery by rememberSaveable { mutableStateOf(review.recoveryWentWell) }
    var basketball by rememberSaveable { mutableStateOf(review.basketballWasUnaffected) }
    var error by rememberSaveable { mutableStateOf(false) }
    GalleryPaperCard(Modifier.fillMaxWidth()) {
        Text("周复盘", style = AtelierTheme.typography.editorialHeading)
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            GalleryField("平均晨重 (kg)", weight, { weight = it }, Modifier.weight(1f), keyboardType = KeyboardType.Decimal)
            GalleryField("腰围 (cm)", waist, { waist = it }, Modifier.weight(1f), keyboardType = KeyboardType.Decimal)
        }
        GalleryField("高强度球局次数", games, { games = it }, keyboardType = KeyboardType.Number)
        ReviewChoice("恢复是否顺畅", recovery) { recovery = it }
        ReviewChoice("打球是否受拖累", basketball?.not()) { basketball = it?.not() }
        GalleryField("备注", notes, { notes = it }, singleLine = false)
        if (error) Text("请核对体重、腰围与球局次数，并选择两个复盘状态。", color = AtelierTheme.colors.ochre)
        AtelierPrimaryButton({
            val weightValue = weight.replace(',', '.').toDoubleOrNull()
            val waistValue = waist.replace(',', '.').toDoubleOrNull()
            val count = games.toIntOrNull()
            error = (weight.isNotBlank() && weightValue?.let { it.isFinite() && it > 0 } != true) ||
                (waist.isNotBlank() && waistValue?.let { it.isFinite() && it > 0 } != true) ||
                count == null || count < 0 || recovery == null || basketball == null
            if (!error && count != null) save(review.copy(averageMorningWeightKg = weightValue, waistCm = waistValue,
                intenseBasketballGames = count, recoveryWentWell = recovery, basketballWasUnaffected = basketball, nextWeekChange = notes.trim()))
        }, Modifier.fillMaxWidth()) { Text("保存周复盘") }
    }
}

@Composable
private fun ReviewChoice(label: String, value: Boolean?, choose: (Boolean?) -> Unit) {
    Text(label, style = AtelierTheme.typography.label)
    LineTabs(listOf<Boolean?>(true, false, null), value, choose, { if (it == true) "是" else if (it == false) "否" else "待填" })
}

@Composable
private fun TrendLine(label: String, unit: String, months: List<YearMonth>, values: List<Double?>) {
    val observed = values.mapIndexedNotNull { index, value -> value?.takeIf(Double::isFinite)?.let { index to it } }
    val tone = AtelierTheme.colors
    val type = AtelierTheme.typography
    val latest = observed.lastOrNull()
    Text(label, style = type.heading)
    if (latest == null) {
        Text("暂无月度记录", color = tone.secondaryInk, style = type.label)
        return
    }
    val earliest = observed.first()
    Text("最新 ${months[latest.first].monthValue} 月 · ${grams(latest.second)} $unit", style = type.label)
    val low = observed.minOf { it.second }
    val high = observed.maxOf { it.second }
    val range = (high - low).takeIf { it > 0 } ?: 1.0
    Canvas(Modifier.fillMaxWidth().height(72.dp).semantics {
        contentDescription = "$label，${months[earliest.first].monthValue} 月 ${grams(earliest.second)}，" +
            "${months[latest.first].monthValue} 月 ${grams(latest.second)} $unit"
    }) {
        val inset = 5.dp.toPx()
        val line = 0.8.dp.toPx()
        drawLine(tone.border, Offset(inset, size.height - inset), Offset(size.width - inset, size.height - inset), line)
        val points = observed.map { (position, value) ->
            Offset(inset + (size.width - 2 * inset) * position / (months.size - 1),
                if (high == low) size.height / 2 else size.height - inset - (size.height - 2 * inset) * ((value - low) / range).toFloat())
        }
        points.zipWithNext().forEach { (a, b) -> drawLine(tone.ink, a, b, 1.2.dp.toPx()) }
        points.forEach { drawCircle(tone.sage, 2.5.dp.toPx(), it) }
    }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        months.forEach { Text("${it.monthValue}月", style = type.eyebrow, color = tone.secondaryInk) }
    }
}

@Composable
private fun BackupControls(vm: Phase5ViewModel) {
    var restoreFormat by rememberSaveable { mutableStateOf(BackupFormat.JSON) }
    val json = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) {
        it?.let { vm.transfer(it, BackupFormat.JSON, false) }
    }
    val csv = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) {
        it?.let { vm.transfer(it, BackupFormat.CSV, false) }
    }
    val restore = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) {
        it?.let { vm.transfer(it, restoreFormat, true) }
    }
    GalleryPaperCard(Modifier.fillMaxWidth()) {
        Text("数据备份", style = AtelierTheme.typography.heading)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            TextButton({ json.launch("atelier-court.json") }) { Text("导出 JSON") }
            TextButton({ csv.launch("atelier-court.csv") }) { Text("导出 CSV") }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            TextButton({ restoreFormat = BackupFormat.JSON; restore.launch(arrayOf("*/*")) }) { Text("恢复 JSON") }
            TextButton({ restoreFormat = BackupFormat.CSV; restore.launch(arrayOf("*/*")) }) { Text("恢复 CSV") }
        }
    }
}

private enum class MedalFilter(val label: String) { ALL("全部"), EARNED("已解锁"), LOCKED("未解锁") }

@Composable
private fun HonorsGallery(vm: Phase5ViewModel) {
    val exhibits by vm.exhibits.collectAsStateWithLifecycle()
    var filter by rememberSaveable { mutableStateOf(MedalFilter.ALL) }
    var selection by rememberSaveable { mutableStateOf<String?>(null) }
    var create by rememberSaveable { mutableStateOf(false) }
    val visible = exhibits.filter { filter == MedalFilter.ALL || (it.unlock != null) == (filter == MedalFilter.EARNED) }.chunked(3)
    val type = AtelierTheme.typography
    val colors = AtelierTheme.colors
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item { LineTabs(MedalFilter.entries, filter, { filter = it }, MedalFilter::label) }
        if (visible.isEmpty()) item { Text("此筛选下暂无勋章。", color = colors.secondaryInk) }
        items(visible.size) { index ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                for (exhibit in visible[index]) {
                    Column(Modifier.weight(1f).clip(AtelierTheme.shapes.control)
                        .background(colors.paper).border(0.8.dp, colors.border, AtelierTheme.shapes.control)
                        .clickable { selection = exhibit.medal.id }.padding(6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        MedalArt(exhibit, Modifier.fillMaxWidth().aspectRatio(1f))
                        Text(exhibit.medal.name, style = type.label)
                        Text(if (exhibit.unlock == null) "未解锁" else "已解锁", style = type.eyebrow,
                            color = if (exhibit.unlock == null) colors.secondaryInk else colors.sage)
                    }
                }
                repeat(3 - visible[index].size) { Spacer(Modifier.weight(1f)) }
            }
        }
        item { AtelierSecondaryButton({ create = true }) { Text("自铸专属勋章") } }
    }
    exhibits.firstOrNull { it.medal.id == selection }?.let { exhibit ->
        ExhibitDialog(exhibit, close = { selection = null }, customUnlock = if (!exhibit.medal.isBuiltIn && exhibit.unlock == null) {
            { selection = null; vm.awardCustom(exhibit.medal.id) }
        } else null)
    }
    if (create) {
        var name by rememberSaveable { mutableStateOf("") }
        var condition by rememberSaveable { mutableStateOf("") }
        var emblem by rememberSaveable { mutableStateOf(MedalEmblem.DOT) }
        AlertDialog(onDismissRequest = { create = false }, title = { Text("自铸专属勋章") },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    GalleryField("藏品名称", name, { name = it })
                    GalleryField("达成条件", condition, { condition = it }, singleLine = false)
                    val emblems = MedalEmblem.entries
                    val names = listOf("初印", "裂纹", "方格", "同心环", "罗盘", "交替", "刻石", "球场", "螺旋", "十边形", "拱门", "冠冕")
                    GalleryPicker("印章", emblem, emblems, { names[it.ordinal] }, { emblem = it })
                }
            }, confirmButton = {
                TextButton({ vm.createMedal(name, condition, emblem) { create = false } }, enabled = name.isNotBlank() && condition.isNotBlank()) {
                    Text("自铸")
                }
            }, dismissButton = { TextButton({ create = false }) { Text("取消") } })
    }
}

@Composable
private fun MedalArt(exhibit: MedalExhibit, modifier: Modifier, large: Boolean = false) {
    val medal = exhibit.medal
    val unlocked = exhibit.unlock != null
    if (medal.isBuiltIn) {
        val state = if (unlocked) "unlocked" else "locked"
        Box(modifier, contentAlignment = Alignment.Center) {
            CourtAssetImage("medals/${medal.id}_$state.webp", Modifier.fillMaxSize(), thumbnail = !large) {
                ArtisticMedalEmblem(medal.emblem, unlocked, Modifier.fillMaxSize(0.8f))
            }
        }
    } else ArtisticMedalEmblem(medal.emblem, unlocked, modifier)
}

private val medalQuotes = mapOf(
    "first_stamp" to "第一次把完整的一场训练，留在这里。",
    "cornerstone" to "两个月的重量，都有迹可循。",
    "court_obsessed" to "铁馆已经忘了你长什么样，只有篮筐记得你。",
    "night_owl" to "别人的夜宵时间，你的充血时间。",
    "rust_warning" to "杠铃片已经落灰了，今晚去擦擦？",
    "missing_person" to "健身房前台已经在问你是不是退卡了。",
    "back_from_dust" to "欢迎重返铁馆，今天先别急着上极限重量。",
)

@Composable
internal fun ExhibitDialog(exhibit: MedalExhibit, close: () -> Unit, ceremony: Boolean = false, customUnlock: (() -> Unit)? = null) {
    val motion = remember { ValueAnimator.areAnimatorsEnabled() }
    val fade = remember { Animatable(if (ceremony && motion) 0f else 1f) }
    val scale = remember(exhibit.medal.id) { Animatable(if (ceremony && motion) .72f else 1f) }
    val haptic = LocalHapticFeedback.current
    LaunchedEffect(ceremony) { if (ceremony && motion) fade.animateTo(1f, tween(260)) }
    LaunchedEffect(exhibit.medal.id) {
        if (ceremony) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        if (ceremony && motion) scale.animateTo(1f, spring(dampingRatio = 0.72f, stiffness = 320f))
    }
    val glow = if (ceremony && motion) rememberInfiniteTransition(label = "勋章光晕")
        .animateFloat(.18f, .32f, infiniteRepeatable(tween(1700), RepeatMode.Reverse), label = "光晕") else null
    val type = AtelierTheme.typography
    val colors = AtelierTheme.colors
    val currentClose by rememberUpdatedState(close)
    Dialog(close, DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = !ceremony)) {
        Box(Modifier.fillMaxSize().then(if (ceremony) Modifier.background(Color(0xFF15161A).copy(alpha = .78f * fade.value))
            .safeDrawingPadding() else Modifier), contentAlignment = Alignment.Center) {
            Column(Modifier.widthIn(max = 430.dp).fillMaxWidth().verticalScroll(rememberScrollState()).padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (ceremony) Box(Modifier.fillMaxWidth().height(222.dp).graphicsLayer {
                    scaleX = scale.value
                    scaleY = scale.value
                    alpha = fade.value
                }.pointerInput(exhibit.medal.id) {
                    var distance = 0f
                    detectHorizontalDragGestures(onDragStart = { distance = 0f }, onDragEnd = {
                        if (kotlin.math.abs(distance) > 90.dp.toPx()) currentClose()
                    }) { change, delta ->
                        change.consume()
                        distance += delta
                    }
                }.background(Brush.radialGradient(listOf(colors.orange.copy(alpha = glow?.value ?: .24f), Color.Transparent))),
                    contentAlignment = Alignment.Center) {
                    MedalArt(exhibit, Modifier.size(210.dp), large = true)
                }
                GalleryPaperCard(Modifier.fillMaxWidth().graphicsLayer { alpha = fade.value }) {
                    if (!ceremony) MedalArt(exhibit, Modifier.fillMaxWidth().height(180.dp), large = true)
                    SectionEyebrow("ARCHIVE NO. ${exhibit.medal.archiveNumber.toString().padStart(3, '0')}")
                    Text(exhibit.medal.name, style = type.editorialHeading.copy(fontWeight = FontWeight.Normal))
                    Text(exhibit.medal.description)
                    if (!ceremony) {
                        val unlocked = exhibit.unlock?.let { Instant.ofEpochMilli(it.unlockedAtEpochMs).atZone(ZoneId.systemDefault()).toLocalDate() }
                        Text(unlocked?.let { "解锁于 $it" } ?: "尚未解锁", style = type.label, color = colors.secondaryInk)
                    }
                    Text(medalQuotes[exhibit.medal.id] ?: "把这次达成收入你的训练记录。", color = colors.secondaryInk)
                    if (customUnlock != null) AtelierPrimaryButton(customUnlock, Modifier.fillMaxWidth()) { Text("标记达成") }
                    AtelierSecondaryButton(close, Modifier.fillMaxWidth()) { Text(if (ceremony) "收入展馆" else "关闭展签") }
                }
            }
        }
    }
}
