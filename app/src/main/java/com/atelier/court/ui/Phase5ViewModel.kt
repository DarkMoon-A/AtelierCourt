package com.atelier.court.ui

import android.content.Context
import android.net.Uri
import android.os.SystemClock
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.atelier.court.data.Phase5Records
import com.atelier.court.data.SnackReminder
import com.atelier.court.data.local.*
import com.atelier.court.domain.*
import com.atelier.court.ui.components.*
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters
import javax.inject.Inject
import kotlinx.coroutines.*
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.*

internal data class WorkoutSummary(val workout: ActiveWorkout, val advice: Map<Int, ProgressionAssessment>)
internal data class TimedGroup(val set: SetLogEntity, val holdSeconds: Int)
internal data class WorkoutTimer(val set: SetLogEntity, val state: RestTimerState)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
internal class Phase5ViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    val records: Phase5Records,
    val catalog: ExerciseCatalog,
    private val workoutSessions: WorkoutSessions,
    private val resumeSession: ResumeActiveSessionUseCase,
    val trainingPlans: TrainingPlans,
    val swaps: EquipmentSwaps,
    val progression: TrainingProgression,
    private val engine: ProgressionEngine,
    private val honors: HonorsRepository,
    private val backup: TrainingBackup,
) : ViewModel() {
    private val retention = SharingStarted.WhileSubscribed(5_000)
    private val date = MutableStateFlow(LocalDate.now())
    val today = date.asStateFlow()
    val config = records.config.stateIn(viewModelScope, retention, null)
    val meals = date.flatMapLatest(records::nutrition).map { it.firstOrNull()?.meals.orEmpty() }
        .stateIn(viewModelScope, retention, emptyList())
    val court = date.flatMapLatest(records::court).stateIn(viewModelScope, retention, emptyList())
    val history = date.flatMapLatest { records.workingHistory(it.withDayOfMonth(1).minusMonths(5), it) }
        .stateIn(viewModelScope, retention, emptyList())
    val weeks = records.weeks.stateIn(viewModelScope, retention, emptyList())
    val months = records.months.stateIn(viewModelScope, retention, emptyList())
    val exhibits = records.exhibits.stateIn(viewModelScope, retention, emptyList())

    private val activeState = MutableStateFlow<ActiveWorkout?>(null)
    val active = activeState.asStateFlow()
    private val done = MutableStateFlow<WorkoutSummary?>(null)
    val summary = done.asStateFlow()
    private val previous = MutableStateFlow<Map<String, List<SetLogEntity>>>(emptyMap())
    val ghosts = previous.asStateFlow()
    private val timerState = MutableStateFlow<WorkoutTimer?>(null)
    val timer = timerState.asStateFlow()
    private val timerEvents = Channel<TimerAlert>(Channel.BUFFERED)
    val alerts = timerEvents.receiveAsFlow()
    private val settings = context.getSharedPreferences("workout_ui", Context.MODE_PRIVATE)
    val sound = MutableStateFlow(settings.getBoolean("timer_sound", true))
    val keepScreenOn = MutableStateFlow(true)

    private val message = MutableStateFlow<String?>(null)
    val feedback = message.asStateFlow()
    private val work = Channel<suspend () -> Unit>(Channel.UNLIMITED)
    private var timerJob: Job? = null
    private var deadline = 0L
    private var timedGroup: TimedGroup? = null

    init {
        viewModelScope.launch {
            for (operation in work) {
                try {
                    operation()
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (error: Exception) {
                    message.value = error.message?.takeUnless {
                        it == "Failed requirement." || error is android.database.SQLException
                    } ?: "暂时无法保存，请核对数据后重试。"
                    activeState.value = runCatching { resumeSession() }.getOrDefault(activeState.value)
                }
            }
        }
        viewModelScope.launch {
            while (isActive) {
                delay(30_000)
                if (date.value != LocalDate.now()) refresh()
            }
        }
    }

    fun refresh() = submit {
        date.value = LocalDate.now()
        reloadActive()
        honors.evaluate(now(), date.value)
        records.config.first()?.let { SnackReminder.reconcile(context, it.snackReminderEnabled, it.snackReminderMinute ?: 930) }
    }

    fun assessHonors() = submit { honors.evaluate(now(), LocalDate.now()) }
    fun clearFeedback() { message.value = null }
    fun start(dayId: String, alternatives: Set<String>, onStarted: () -> Unit) = submit {
        if (activeState.value != null) return@submit
        done.value = null
        activeState.value = workoutSessions.start(dayId, LocalDate.now(), now(), alternatives)
        keepScreenOn.value = true
        onStarted()
        loadGhosts()
    }

    private suspend fun reloadActive() {
        val old = activeState.value?.session?.id
        activeState.value = resumeSession()
        if (activeState.value?.session?.id != old) {
            stopTimer()
            loadGhosts()
        }
    }

    private suspend fun loadGhosts() { previous.value = activeState.value?.session?.id?.let { records.ghosts(it) }.orEmpty() }

    fun edit(set: SetLogEntity, input: SetInput, startRest: Boolean = false) = submit {
        val workout = activeState.value?.takeIf { it.session.id == set.sessionId } ?: return@submit
        val saved = workoutSessions.saveGroup(workout.session.id, set.id, input, now()).associateBy { it.id }
        activeState.value = workout.copy(sets = workout.sets.map { saved[it.id] ?: it })
        if (startRest) beginRest(set)
    }

    fun addWarmup(set: SetLogEntity) = modify(set) { workoutSessions.addWarmup(set.sessionId, set.exercisePosition, now()) }
    fun removeWarmup(set: SetLogEntity) = modify(set) { workoutSessions.removeWarmupGroup(set.sessionId, set.id, now()) }
    fun skip(set: SetLogEntity) = modify(set) {
        workoutSessions.skipForDiscomfort(set.sessionId, set.exercisePosition, !set.isSkipped, now())
    }
    fun swap(set: SetLogEntity, rule: String) = modify(set, refreshGhosts = true) {
        workoutSessions.swap(set.sessionId, set.exercisePosition, rule, now())
    }
    fun scientificSwap(set: SetLogEntity, exercise: String, saveRule: Boolean) = modify(set, refreshGhosts = true) {
        workoutSessions.swapScientific(set.sessionId, set.exercisePosition, exercise, now(), saveRule)
    }
    fun plannedSwap(set: SetLogEntity) = modify(set, refreshGhosts = true) {
        workoutSessions.swapPlannedAlternative(set.sessionId, set.exercisePosition, now())
    }

    private fun modify(set: SetLogEntity, refreshGhosts: Boolean = false, block: suspend () -> Unit) = submit {
        if (activeState.value?.session?.id != set.sessionId) return@submit
        block()
        activeState.value = resumeSession()
        val timerSet = timer.value?.set
        if (timerSet != null && activeState.value?.sets?.any { it.id == timerSet.id && !it.isSkipped } != true) stopTimer()
        if (refreshGhosts) loadGhosts()
    }

    fun finish() = submit {
        val workout = activeState.value ?: return@submit
        val session = workoutSessions.finish(workout.session.id, now())
        stopTimer()
        activeState.value = null
        val assessments = WorkoutExecution.workingSets(workout.sets).groupBy { it.exercisePosition }.mapValues { (_, rows) ->
            val set = rows.first()
            val past = previous.value[set.exerciseId].orEmpty()
            val pastSession = history.value.firstOrNull { it.session.id == past.firstOrNull()?.sessionId }
            val performances = listOf(ExercisePerformance(session, rows)) +
                listOfNotNull(pastSession?.let { ExercisePerformance(it.session, past) })
            engine.assess(set.exerciseNameSnapshot, set.targetSnapshot, performances, weeks.value, date.value,
                canIncreaseVolume = false)
        }
        done.value = WorkoutSummary(workout.copy(session = session), assessments)
    }

    fun abandon() = submit {
        val workout = activeState.value ?: return@submit
        workoutSessions.abandon(workout.session.id, now())
        stopTimer()
        activeState.value = null
    }

    fun clearSummary() { done.value = null }
    fun toggleSound() {
        sound.value = !sound.value
        settings.edit().putBoolean("timer_sound", sound.value).apply()
    }

    fun unilateral(set: SetLogEntity, seconds: Int) {
        if (set.completedAtEpochMs != null || set.isSkipped) return
        val automatic = set.setType == SetType.WORKING && set.targetSnapshot.minHoldSeconds != null
        timedGroup = if (automatic) TimedGroup(set, seconds) else null
        installTimer(set, RestTimerState.unilateral(seconds, set.targetSnapshot.restMinSeconds.coerceAtLeast(1), 4,
            autoRest = automatic, notifyRight = true))
    }

    private fun beginRest(set: SetLogEntity) {
        timedGroup = null
        installTimer(set, RestTimerState.regular(set.targetSnapshot.restMinSeconds))
    }

    private fun installTimer(set: SetLogEntity, state: RestTimerState) {
        timerJob?.cancel()
        timerState.value = WorkoutTimer(set, state)
        timerAction(TimerAction.START)
        timerJob = viewModelScope.launch {
            while (isActive && timerState.value?.state?.stage != TimerStage.FINISHED) {
                delay(150)
                var remainingTicks = 0
                while (timerState.value?.state?.isRunning == true && SystemClock.elapsedRealtime() >= deadline &&
                    remainingTicks++ < 600) applyTimer(TimerAction.TICK, scheduleFromNow = false)
            }
        }
    }

    fun timerAction(action: TimerAction) {
        val stage = timerState.value?.state?.stage
        if (action == TimerAction.ADVANCE && stage in setOf(TimerStage.LEFT_SIDE, TimerStage.RIGHT_SIDE)) timedGroup = null
        applyTimer(action, scheduleFromNow = true)
    }

    private fun applyTimer(action: TimerAction, scheduleFromNow: Boolean) {
        val timer = timerState.value ?: return
        val transition = RestTimerReducer.reduce(timer.state, action)
        if (scheduleFromNow) {
            if (!timer.state.isRunning || timer.state.stage != transition.state.stage)
                deadline = SystemClock.elapsedRealtime() + 1_000
        } else deadline += 1_000
        timerState.value = timer.copy(state = transition.state)
        transition.alert?.let { timerEvents.trySend(it) }
        if (transition.alert == TimerAlert.RIGHT_COMPLETE) {
            timedGroup?.let { (set, seconds) ->
                val latest = activeState.value?.sets?.firstOrNull { it.id == set.id } ?: set
                edit(latest, SetInput(latest.weightKg, holdSeconds = seconds, rirValue = latest.rirValue, completed = true))
            }
            timedGroup = null
        }
    }

    fun stopTimer() {
        timerJob?.cancel()
        timerState.value = null
        timedGroup = null
    }

    fun toggleMeal(slot: ProteinSlot, description: String) = submit { records.toggleMeal(date.value, now(), slot, description) }
    fun addFood(id: String, half: Boolean) = submit { records.addFood(date.value, now(), id, half) }
    fun removeFood(id: String) = submit { records.removeFood(date.value, now(), id) }
    fun saveNutrition(min: Int, max: Int, powder: Double, protein: Double, reminder: Boolean, minute: Int) = submit {
        records.updateConfig(min, max, ProteinScoop(powder, protein), reminder, minute, date.value, now())
        SnackReminder.reconcile(context, reminder, minute)
        message.value = "补给设置已保存"
    }
    fun saveCourt(level: WarmupLevel?, drills: List<String>) = submit { records.saveCourt(date.value, now(), level, drills) }
    fun saveWeek(review: WeeklyReviewEntity) = submit { records.saveWeek(review, now(), date.value); message.value = "本周复盘已保存" }
    fun acknowledge(id: String) = submit { records.acknowledge(id) }
    fun createMedal(name: String, condition: String, emblem: MedalEmblem, onSaved: () -> Unit) = submit {
        records.createMedal(name, condition, emblem)
        onSaved()
    }
    fun awardCustom(id: String) = submit { honors.unlockCustomMedal(id, now()) }

    fun applyVolume(entry: String) = submit { progression.applyVolumeIncrease(entry, date.value); message.value = "已增加 1 组" }
    fun undoVolume(entry: String) = submit { progression.undoVolumeIncrease(entry); message.value = "已恢复原组数" }

    fun transfer(uri: Uri, format: BackupFormat, restore: Boolean) = submit {
        withContext(Dispatchers.IO) {
            val resolver = context.contentResolver
            if (restore) requireNotNull(resolver.openInputStream(uri)).use { backup.restore(format, it) }
            else requireNotNull(resolver.openOutputStream(uri, "wt")).use { backup.export(format, it) }
        }
        if (restore) {
            reloadActive()
            honors.evaluate(now(), date.value)
            records.config.first()?.let { SnackReminder.reconcile(context, it.snackReminderEnabled, it.snackReminderMinute ?: 930) }
        }
        message.value = if (restore) "已恢复备份" else "备份已导出"
    }

    private fun submit(block: suspend () -> Unit) { work.trySend(block) }
    private fun now() = System.currentTimeMillis()
}

internal fun LocalDate.monday(): LocalDate = with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
