package com.atelier.court.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.atelier.court.data.local.ExerciseEntity
import com.atelier.court.data.local.ExerciseMediaEntity
import com.atelier.court.ui.atlas.MuscleAtlasScreen
import com.atelier.court.ui.components.*
import com.atelier.court.ui.components.atlas.AtlasSelection
import com.atelier.court.ui.components.atlas.MuscleAtlasPeekSheet
import com.atelier.court.ui.components.atlas.toAtlasSelection
import com.atelier.court.ui.exercises.ExerciseDetailScreen
import com.atelier.court.ui.exercises.ExerciseEditorDraft
import com.atelier.court.ui.exercises.ExerciseEditorSheet
import com.atelier.court.ui.exercises.ExerciseLibraryScreen
import com.atelier.court.ui.exercises.LibraryEntry
import com.atelier.court.ui.launch.*
import com.atelier.court.ui.plans.PlanEditorScreen
import com.atelier.court.ui.plans.PlanListScreen
import com.atelier.court.ui.theme.AtelierTheme
import java.util.UUID

private enum class CourtTab(val label: String, val icon: ImageVector) {
    TODAY("今日", AtelierIcons.Today),
    PLANS("计划", AtelierIcons.Calendar),
    EXERCISES("动作", AtelierIcons.Layers),
    NUTRITION("补给", AtelierIcons.Nutrition),
    REVIEW("复盘", AtelierIcons.Gallery),
}

@Composable
internal fun AtelierCourtApp(launch: LaunchViewModel, viewModel: Phase4ViewModel, phase5: Phase5ViewModel,
    nutritionRequest: StateFlow<Boolean>, consumeRequest: () -> Unit, setWindow: (Boolean, Boolean) -> Unit) {
    val launchState by launch.state.collectAsStateWithLifecycle()
    val status by viewModel.editStatus.collectAsStateWithLifecycle()
    val plans by viewModel.planOverviews.collectAsStateWithLifecycle()
    val library by viewModel.library.collectAsStateWithLifecycle()
    val lookup = remember(library) { library.associateBy { it.exercise.id } }
    var tab by rememberSaveable { mutableStateOf(CourtTab.TODAY) }
    var atlasTab by rememberSaveable { mutableStateOf(false) }
    var honorsTab by rememberSaveable { mutableStateOf(false) }
    var routes by rememberSaveable { mutableStateOf(arrayListOf<String>()) }
    var peek by remember { mutableStateOf<AtlasSelection?>(null) }
    val stateHolder = rememberSaveableStateHolder()
    val workout by phase5.active.collectAsStateWithLifecycle()
    val summary by phase5.summary.collectAsStateWithLifecycle()
    val exhibits by phase5.exhibits.collectAsStateWithLifecycle()
    val wake by phase5.keepScreenOn.collectAsStateWithLifecycle()
    val sound by phase5.sound.collectAsStateWithLifecycle()
    val soundNow by rememberUpdatedState(sound)
    val notification by nutritionRequest.collectAsStateWithLifecycle()
    val feedback by phase5.feedback.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val ready = launchState == LaunchState.READY
    val currentRoute = routes.lastOrNull()
    val training = currentRoute == "workout"
    var expandedTimer by remember { mutableStateOf(false) }
    val inArena = training && expandedTimer && workout != null
    val award = exhibits.filter { it.unlock?.pendingPresentation == true }
        .minWithOrNull(compareBy({ it.unlock?.unlockedAtEpochMs }, { it.medal.archiveNumber }))
    var flash by remember { mutableIntStateOf(0) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { if (ready) phase5.refresh() }
    LaunchedEffect(ready) { if (ready) phase5.refresh() }
    val custom = remember(library) { library.filter { it.exercise.isCustom }.map { it.exercise.id } }
    LaunchedEffect(ready, plans, custom) { if (ready) phase5.assessHonors() }
    LaunchedEffect(feedback) { feedback?.let { snackbar.showSnackbar(it); phase5.clearFeedback() } }
    LaunchedEffect(phase5) {
        phase5.alerts.collect { alert ->
            if (alert == TimerAlert.REST_COMPLETE) flash++
            deliverTimerHaptic(context, haptic, alert)
            if (soundNow && alert == TimerAlert.REST_COMPLETE) launch { playTimerTone(alert) }
        }
    }
    DisposableEffect(training, wake, workout != null, inArena) {
        setWindow(training && wake && workout != null, inArena)
        onDispose { setWindow(false, false) }
    }

    fun open(route: String) {
        if (routes.lastOrNull() == route) return
        viewModel.clearError()
        routes = ArrayList(routes + route)
    }
    fun back() {
        val removed = routes.lastOrNull()
        if (removed == null) return
        routes = ArrayList(routes.dropLast(1))
        if (removed !in routes) stateHolder.removeState(removed)
        if (removed.startsWith("atlas/")) viewModel.atlasRoutes.remove(removed)
        viewModel.clearError()
    }
    fun selectTab(next: CourtTab) {
        for (route in routes) stateHolder.removeState(route)
        viewModel.atlasRoutes.clear()
        routes = arrayListOf()
        tab = next
        viewModel.clearError()
    }
    LaunchedEffect(notification) {
        if (notification) {
            selectTab(CourtTab.NUTRITION)
            consumeRequest()
        }
    }
    val backFromWorkout: () -> Unit = { phase5.clearSummary(); back() }
    val detail: (String) -> Unit = { open("exercise/$it") }
    val peekAtlas: (AtlasSelection) -> Unit = { peek = it }
    val openAtlas: (AtlasSelection) -> Unit = {
        val route = "atlas/${UUID.randomUUID()}"
        viewModel.atlasRoutes[route] = it
        open(route)
    }
    val editExercise: (LibraryEntry, List<ExerciseMediaEntity>) -> Unit = { entry, media ->
        viewModel.clearError()
        viewModel.exerciseEditor = ExerciseEditorDraft(entry, media)
    }

    BackHandler(routes.isNotEmpty() && viewModel.exerciseEditor == null && peek == null && award == null) {
        if (training) backFromWorkout() else back()
    }

    Box(Modifier.fillMaxSize()) {
        Scaffold(
            snackbarHost = { SnackbarHost(snackbar) },
            containerColor = if (inArena) AtelierTheme.colors.arena else AtelierTheme.colors.canvas,
            bottomBar = {
                if (routes.lastOrNull()?.startsWith("atlas/") != true && !training) {
                    CourtNavigation(tab, { if (!status.busy) selectTab(it) })
                }
            },
        ) { contentPadding ->
            Box(Modifier.fillMaxSize().padding(contentPadding).consumeWindowInsets(contentPadding),
                contentAlignment = Alignment.TopCenter) {
                val route = routes.lastOrNull()
                Box(Modifier.widthIn(max = 680.dp).fillMaxSize()) {
                    if (!ready) {
                        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            PageTitle("Atelier Court")
                            LaunchStatusBadge(launchState, launch::prepare)
                        }
                    } else {
                        stateHolder.SaveableStateProvider(route ?: "tab/${tab.name}") {
                            when {
                                route == "workout" -> {
                                    val active = workout
                                    val finished = summary
                                    when {
                                        finished != null -> WorkoutSummaryScreen(finished, backFromWorkout)
                                        active != null -> ActiveWorkoutScreen(active, phase5, plans, lookup, backFromWorkout,
                                            onArena = { expandedTimer = it })
                                        else -> Column(Modifier.padding(20.dp)) {
                                            PageTitle("训练", backFromWorkout)
                                            Text("当前没有可继续的训练。")
                                        }
                                    }
                                }
                                route == "warmup" || route == "shooting" ->
                                    CourtPracticeScreen(route == "shooting", lookup, phase5, ::back, detail)
                                route?.startsWith("plan/") == true -> {
                                    val plan = plans.firstOrNull { it.plan.id == route.substringAfter('/') }
                                    if (plan != null) PlanEditorScreen(plan, library, viewModel, status, ::back, peekAtlas)
                                    else Column(Modifier.padding(20.dp)) { PageTitle("训练计划", ::back) }
                                }
                                route?.startsWith("exercise/") == true -> {
                                    val entry = lookup[route.substringAfter('/')]
                                    if (entry != null) {
                                        ExerciseDetailScreen(entry, library, plans, viewModel, status, ::back,
                                            peekAtlas, openAtlas, detail, editExercise)
                                    } else {
                                        Column(Modifier.padding(20.dp)) { PageTitle("动作详情", ::back) }
                                    }
                                }
                                route?.startsWith("atlas/") == true ->
                                    MuscleAtlasScreen(library, detail, viewModel.atlasRoutes[route], ::back)
                                tab == CourtTab.PLANS -> PlanListScreen(plans, lookup, viewModel, status,
                                    { open("plan/$it") }, peekAtlas)
                                tab == CourtTab.EXERCISES -> Column(Modifier.fillMaxSize()) {
                                    LineTabs(listOf(false, true), atlasTab, { atlasTab = it },
                                        { if (it) "肌群图谱" else "动作库" }, Modifier.padding(horizontal = 20.dp))
                                    Box(Modifier.weight(1f)) {
                                        if (atlasTab) MuscleAtlasScreen(library, detail)
                                        else ExerciseLibraryScreen(library, status,
                                            onCreate = {
                                                viewModel.clearError()
                                                viewModel.exerciseEditor = ExerciseEditorDraft(null, emptyList())
                                            },
                                            onDetail = detail,
                                            onFavorite = { id -> viewModel.mutate { viewModel.catalog.toggleFavorite(id) } },
                                            onPeek = { peek = it.toAtlasSelection() })
                                    }
                                }
                                tab == CourtTab.NUTRITION -> NutritionScreen(phase5)
                                tab == CourtTab.REVIEW -> ReviewAndHonorsScreen(honorsTab, { honorsTab = it }, phase5, plans, lookup)
                                else -> TodayScreen(plans, lookup, phase5, { open("workout") },
                                    { selectTab(CourtTab.NUTRITION) },
                                    { honorsTab = true; selectTab(CourtTab.REVIEW) },
                                    { open("warmup") }, { open("shooting") }, { selectTab(CourtTab.PLANS) }, peekAtlas)
                            }
                        }
                    }
                }
            }
        }

        CourtEdgeFlashOverlay(flash, Modifier.matchParentSize())
    }

    peek?.let { selection ->
        MuscleAtlasPeekSheet(selection, onDismiss = { peek = null },
            onFullAtlas = { peek = null; openAtlas(selection) },
            onDetail = selection.exerciseId?.let { id -> { peek = null; detail(id) } })
    }
    viewModel.exerciseEditor?.let { editor ->
        ExerciseEditorSheet(editor, status, onDismiss = {
            viewModel.exerciseEditor = null
            viewModel.clearError()
        }, onSave = { exercise: ExerciseEntity, media: List<ExerciseMediaEntity> ->
            viewModel.mutate(onSaved = { saved: ExerciseEntity ->
                viewModel.exerciseEditor = null
                if (editor.id.isBlank()) detail(saved.id)
            }) { viewModel.catalog.save(exercise, media) }
        }, onArchive = editor.id.takeIf(String::isNotBlank)?.let { id ->
            {
                viewModel.mutate(onSaved = {
                    viewModel.exerciseEditor = null
                    if (routes.lastOrNull() == "exercise/$id") back()
                }) { viewModel.catalog.archive(id) }
            }
        })
    }
    if (ready && award != null) {
        ExhibitDialog(award, close = { phase5.acknowledge(award.medal.id) }, ceremony = true)
    }
}

@Composable
private fun CourtNavigation(selected: CourtTab, onSelect: (CourtTab) -> Unit) {
    val colors = AtelierTheme.colors
    Column(Modifier.fillMaxWidth().background(colors.canvas)) {
        Box(Modifier.fillMaxWidth().height(AtelierTheme.spacing.hairline).background(colors.border))
        Row(Modifier.fillMaxWidth().windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal))
            .selectableGroup()) {
            CourtTab.entries.forEach { tab ->
                val active = selected == tab
                Column(Modifier.weight(1f).heightIn(min = 56.dp)
                    .selectable(active, role = Role.Tab) { onSelect(tab) }.padding(vertical = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterVertically)) {
                    Icon(tab.icon, null, Modifier.size(19.dp), tint = if (active) colors.ink else colors.secondaryInk)
                    Text(tab.label, style = AtelierTheme.typography.label, color = if (active) colors.ink else colors.secondaryInk)
                    Box(Modifier.size(4.dp).background(if (active) colors.orange else Color.Transparent, AtelierTheme.shapes.capsule))
                }
            }
        }
    }
}
