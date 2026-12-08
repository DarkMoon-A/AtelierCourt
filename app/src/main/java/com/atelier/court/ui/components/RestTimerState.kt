package com.atelier.court.ui.components

enum class RestTimerMode { REGULAR, UNILATERAL }
enum class TimerStage { LEFT_SIDE, SWITCH_CUE, RIGHT_SIDE, REST, FINISHED }
enum class TimerAlert { SIDE_SWITCH, RIGHT_COMPLETE, REST_COMPLETE }
enum class TimerAction { START, TOGGLE_PAUSE, TICK, MINUS_15, PLUS_15, ADVANCE }

@ConsistentCopyVisibility
data class RestTimerState internal constructor(
    val mode: RestTimerMode,
    val stage: TimerStage,
    val remainingSeconds: Int?,
    val durationSeconds: Int?,
    val isRunning: Boolean,
    internal val sideSeconds: Int?,
    internal val restSeconds: Int,
    internal val switchCueSeconds: Int,
    internal val autoRest: Boolean = true,
    internal val notifyRight: Boolean = false,
) {
    val progress: Float
        get() = if (remainingSeconds == null || durationSeconds == null || durationSeconds == 0) {
            0f
        } else {
            1f - (remainingSeconds.toFloat() / durationSeconds).coerceIn(0f, 1f)
        }

    companion object {
        fun regular(seconds: Int): RestTimerState {
            require(seconds >= 0)
            return RestTimerState(RestTimerMode.REGULAR, TimerStage.REST, seconds, seconds, false, null, seconds, 0)
        }

        // A null side duration denotes a rep-based side, completed by ADVANCE.
        fun unilateral(sideSeconds: Int?, restSeconds: Int, switchCueSeconds: Int = 1,
            autoRest: Boolean = true, notifyRight: Boolean = false): RestTimerState {
            require(sideSeconds == null || sideSeconds > 0)
            require(restSeconds > 0 && switchCueSeconds >= 0)
            return RestTimerState(
                RestTimerMode.UNILATERAL, TimerStage.LEFT_SIDE, sideSeconds, sideSeconds,
                false, sideSeconds, restSeconds, switchCueSeconds, autoRest, notifyRight,
            )
        }
    }
}

data class TimerTransition(val state: RestTimerState, val alert: TimerAlert? = null)

object RestTimerReducer {
    fun reduce(state: RestTimerState, action: TimerAction): TimerTransition {
        if (state.stage == TimerStage.FINISHED) return TimerTransition(state)
        return when (action) {
            TimerAction.START -> if (state.remainingSeconds == 0) next(state) else TimerTransition(state.copy(isRunning = true))
            TimerAction.TOGGLE_PAUSE -> if (state.isRunning) {
                TimerTransition(state.copy(isRunning = false))
            } else {
                reduce(state, TimerAction.START)
            }
            TimerAction.TICK -> if (state.isRunning) changeTime(state, -1) else TimerTransition(state)
            TimerAction.MINUS_15 -> if (state.stage == TimerStage.SWITCH_CUE) TimerTransition(state) else changeTime(state, -15)
            TimerAction.PLUS_15 -> if (state.stage == TimerStage.SWITCH_CUE) TimerTransition(state) else changeTime(state, 15)
            TimerAction.ADVANCE -> next(state)
        }
    }

    private fun changeTime(state: RestTimerState, delta: Int): TimerTransition {
        val remaining = state.remainingSeconds ?: return TimerTransition(state)
        val updated = (remaining.toLong() + delta).coerceIn(0, Int.MAX_VALUE.toLong()).toInt()
        if (updated == 0) return next(state)
        return TimerTransition(state.copy(remainingSeconds = updated, durationSeconds = maxOf(state.durationSeconds ?: 0, updated)))
    }

    private fun next(state: RestTimerState): TimerTransition {
        fun enter(stage: TimerStage, seconds: Int?) =
            state.copy(stage = stage, remainingSeconds = seconds, durationSeconds = seconds, isRunning = true)

        return when (state.stage) {
            TimerStage.LEFT_SIDE -> TimerTransition(
                if (state.switchCueSeconds > 0) enter(TimerStage.SWITCH_CUE, state.switchCueSeconds)
                else enter(TimerStage.RIGHT_SIDE, state.sideSeconds),
                TimerAlert.SIDE_SWITCH,
            )
            TimerStage.SWITCH_CUE -> TimerTransition(enter(TimerStage.RIGHT_SIDE, state.sideSeconds))
            TimerStage.RIGHT_SIDE -> TimerTransition(
                if (state.autoRest) enter(TimerStage.REST, state.restSeconds)
                else state.copy(stage = TimerStage.FINISHED, remainingSeconds = 0, isRunning = false),
                if (state.notifyRight) TimerAlert.RIGHT_COMPLETE else null,
            )
            TimerStage.REST -> TimerTransition(
                state.copy(stage = TimerStage.FINISHED, remainingSeconds = 0, isRunning = false),
                TimerAlert.REST_COMPLETE,
            )
            TimerStage.FINISHED -> TimerTransition(state)
        }
    }
}
