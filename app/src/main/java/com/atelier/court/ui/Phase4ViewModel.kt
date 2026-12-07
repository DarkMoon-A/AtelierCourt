package com.atelier.court.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.atelier.court.data.local.*
import com.atelier.court.domain.*
import com.atelier.court.ui.components.atlas.AtlasSelection
import com.atelier.court.ui.components.atlas.MuscleAtlasAssetCatalog
import com.atelier.court.ui.components.atlas.MuscleAtlasAssetSource
import com.atelier.court.ui.exercises.ExerciseEditorDraft
import com.atelier.court.ui.exercises.LibraryEntry
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

internal data class PlannedDay(val day: PlanDayEntity, val entries: List<PlanDayExerciseEntity>)
internal data class PlanOverview(val plan: TrainingPlanEntity, val days: List<PlannedDay>)

internal data class EditStatus(val busy: Boolean = false, val error: String? = null)
internal data class ExerciseAlternatives(val rules: List<EquipmentSwapRuleEntity> = emptyList(), val ids: Set<String> = emptySet())

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
internal class Phase4ViewModel @Inject constructor(
    val plans: TrainingPlans,
    val catalog: ExerciseCatalog,
    private val atlas: MuscleAtlasAssetSource,
    private val swaps: EquipmentSwaps,
    val planActions: PlanEditorActions,
) : ViewModel() {
    private val retention = SharingStarted.WhileSubscribed(5_000)
    private val planFlow = plans.observePlans().distinctUntilChanged().shareIn(viewModelScope, retention, replay = 1)
    private val daysByPlan = planFlow.map { list -> list.map { it.id }.sorted() }.distinctUntilChanged().flatMapLatest { ids ->
        combineRows(ids) { planId ->
            plans.observeDays(planId).distinctUntilChanged().flatMapLatest { days ->
                val entriesByDay = combineRows(days.map { it.id }) { dayId -> plans.observeExercises(dayId) }
                entriesByDay.map { byDay -> days.map { PlannedDay(it, byDay.getValue(it.id)) } }
            }
        }
    }

    val planOverviews = combine(planFlow, daysByPlan) { plans, days ->
        plans.map { PlanOverview(it, days[it.id].orEmpty()) }
    }.stateIn(viewModelScope, retention, emptyList())

    val library = combine(catalog.observeExercises(), flow { emit(atlas.load()) }) { exercises, atlasMap ->
        exercises.map { LibraryEntry(it, MuscleAtlasAssetCatalog.highlights(it, atlasMap)) }
    }.stateIn(viewModelScope, retention, emptyList())

    val youtubeReferences = catalog.observeYouTubeReferences().stateIn(viewModelScope, retention, emptyList())
    val atlasRoutes = mutableMapOf<String, AtlasSelection>()
    var exerciseEditor by mutableStateOf<ExerciseEditorDraft?>(null)

    private val operation = MutableStateFlow(EditStatus())
    val editStatus = operation.asStateFlow()

    fun clearError() { operation.update { it.copy(error = null) } }

    fun <T> mutate(onSaved: (T) -> Unit = {}, block: suspend () -> T) {
        if (operation.value.busy) return
        operation.value = EditStatus(busy = true)
        viewModelScope.launch {
            try {
                val result = block()
                operation.value = EditStatus()
                onSaved(result)
            } catch (cancelled: CancellationException) {
                operation.value = EditStatus()
                throw cancelled
            } catch (invalid: IllegalArgumentException) {
                operation.value = EditStatus(error = invalid.message?.takeUnless { it == "Failed requirement." }
                    ?: "数据已变更或填写有误，请核对后重试。")
            } catch (_: Exception) {
                operation.value = EditStatus(error = "保存失败，请重试。")
            }
        }
    }

    suspend fun equipmentAlternatives(exerciseId: String): ExerciseAlternatives {
        val rules = swaps.rulesFor(exerciseId)
        return if (rules.isNotEmpty()) ExerciseAlternatives(rules) else {
            val ids = swaps.findScientificAlternatives(exerciseId).take(3).mapTo(linkedSetOf()) { it.id }
            ExerciseAlternatives(ids = ids)
        }
    }

    private inline fun <reified T> combineRows(ids: List<String>, source: (String) -> Flow<T>): Flow<Map<String, T>> =
        if (ids.isEmpty()) flowOf(emptyMap()) else combine(ids.map(source)) { ids.zip(it.toList()).toMap() }
}
