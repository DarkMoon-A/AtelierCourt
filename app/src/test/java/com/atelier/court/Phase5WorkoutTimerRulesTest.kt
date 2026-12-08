package com.atelier.court

import com.atelier.court.data.local.ExerciseTarget
import com.atelier.court.domain.WorkoutExecution
import com.atelier.court.ui.components.*
import org.junit.Assert.*
import org.junit.Test

class Phase5WorkoutTimerRulesTest {
    @Test fun compoundsRestForThreeMinutesAndRegularStrengthRestsOne() {
        for (id in listOf("barbell_bench_press", "barbell_squat", "barbell_deadlift", "leg_press",
            "inclined_leg_press", "hack_squat", "pendulum_squat", "smith_squat", "front_squat", "low_bar_squat")) {
            assertEquals(id, 180, WorkoutExecution.defaultRest(id))
        }
        for (id in listOf("chest_supported_row", "machine_shoulder_press", "lateral_raise", "pallof_press")) {
            assertEquals(id, 60, WorkoutExecution.defaultRest(id))
        }
    }

    @Test fun legacyTemplateRestGetsUpdatedButExplicitOverridesAreHonored() {
        val original = com.atelier.court.data.seed.PlanSeeds.entries.single { it.exerciseId == "barbell_bench_press" }.target
        assertEquals(180, WorkoutExecution.effectiveTarget("barbell_bench_press", original).restMinSeconds)
        assertEquals(120, WorkoutExecution.effectiveTarget("barbell_bench_press", original.copy(useDefaultRest = false)).restMinSeconds)
        assertEquals(105, WorkoutExecution.effectiveTarget("barbell_bench_press", original.copy(restMinSeconds = 105)).restMinSeconds)
    }

    @Test fun sidePresetsRespectTimedTargetsAndMovementSize() {
        val plank = ExerciseTarget(2, minHoldSeconds = 20, maxHoldSeconds = 30, restMinSeconds = 60, unilateral = true)
        assertEquals(25, WorkoutExecution.sideSeconds("side_plank", plank))
        assertEquals(40, WorkoutExecution.sideSeconds("side_plank", plank.copy(minHoldSeconds = 40, maxHoldSeconds = 40)))
        assertEquals(30, WorkoutExecution.sideSeconds("pallof_press", repTarget))
        assertEquals(35, WorkoutExecution.sideSeconds("low_step_up", repTarget))
        assertEquals(35, WorkoutExecution.sideSeconds("meadows_row", repTarget))
    }

    @Test fun fourSecondSwitchAndTwoSidesRunWithoutTouch() {
        for (auto in listOf(false, true)) {
            var timer = RestTimerReducer.reduce(RestTimerState.unilateral(25, 60, 4, auto, true), TimerAction.START).state
            val events = mutableListOf<TimerAlert>()
            fun tick(times: Int) = repeat(times) {
                val result = RestTimerReducer.reduce(timer, TimerAction.TICK)
                result.alert?.let(events::add)
                timer = result.state
            }
            tick(25)
            assertEquals(TimerStage.SWITCH_CUE, timer.stage)
            tick(3)
            assertEquals(1, timer.remainingSeconds)
            tick(1)
            assertEquals(TimerStage.RIGHT_SIDE, timer.stage)
            tick(25)
            assertEquals(if (auto) TimerStage.REST else TimerStage.FINISHED, timer.stage)
            if (auto) {
                assertEquals(60, timer.remainingSeconds)
                tick(60)
            }
            assertEquals(if (auto) listOf(TimerAlert.SIDE_SWITCH, TimerAlert.RIGHT_COMPLETE, TimerAlert.REST_COMPLETE)
                else listOf(TimerAlert.SIDE_SWITCH, TimerAlert.RIGHT_COMPLETE), events)
        }
    }
}
