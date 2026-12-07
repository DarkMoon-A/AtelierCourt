package com.atelier.court.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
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
import com.atelier.court.ui.gallery.Phase3GalleryScreen
import com.atelier.court.ui.launch.*
import com.atelier.court.ui.plans.PlanEditorScreen
import com.atelier.court.ui.plans.PlanListScreen
import com.atelier.court.ui.theme.AtelierTheme
import java.util.UUID

private enum class CourtTab(val label: String, val icon: ImageVector) {
    PLANS("计划", AtelierIcons.Calendar), EXERCISES("动作", AtelierIcons.Layers), GALLERY("展馆", AtelierIcons.Gallery),
}

@Composable
internal fun Phase4App(launch: LaunchViewModel, viewModel: Phase4ViewModel) {
    val launchState by launch.state.collectAsStateWithLifecycle()
    val status by viewModel.editStatus.collectAsStateWithLifecycle()
    val plans by viewModel.planOverviews.collectAsStateWithLifecycle()
    val library by viewModel.library.collectAsStateWithLifecycle()
    val lookup = remember(library) { library.associateBy { it.exercise.id } }
    var tab by rememberSaveable { mutableStateOf(CourtTab.PLANS) }
    var routes by rememberSaveable { mutableStateOf(arrayListOf<String>()) }
    var peek by remember { mutableStateOf<AtlasSelection?>(null) }
    val stateHolder = rememberSaveableStateHolder()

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

    BackHandler(routes.isNotEmpty() && viewModel.exerciseEditor == null && peek == null, onBack = ::back)

    Scaffold(
        containerColor = AtelierTheme.colors.canvas,
        bottomBar = {
            if (routes.lastOrNull()?.startsWith("atlas/") != true) {
                CourtNavigation(tab, { if (!status.busy) selectTab(it) })
            }
        },
    ) { contentPadding ->
        Box(Modifier.fillMaxSize().padding(contentPadding).consumeWindowInsets(contentPadding),
            contentAlignment = Alignment.TopCenter) {
            val route = routes.lastOrNull()
            Box(Modifier.widthIn(max = 680.dp).fillMaxSize()) {
                if (tab != CourtTab.GALLERY && launchState != LaunchState.READY) {
                    Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        PageTitle("Atelier Court")
                        LaunchStatusBadge(launchState, launch::prepare)
                    }
                } else {
                    stateHolder.SaveableStateProvider(route ?: "tab/${tab.name}") {
                        when {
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
                            tab == CourtTab.EXERCISES -> ExerciseLibraryScreen(library, status,
                                onCreate = {
                                    viewModel.clearError()
                                    viewModel.exerciseEditor = ExerciseEditorDraft(null, emptyList())
                                },
                                onDetail = detail,
                                onFavorite = { id -> viewModel.mutate { viewModel.catalog.toggleFavorite(id) } },
                                onPeek = { peek = it.toAtlasSelection() })
                            else -> Phase3GalleryScreen(launchState, launch::prepare)
                        }
                    }
                }
            }
        }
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
