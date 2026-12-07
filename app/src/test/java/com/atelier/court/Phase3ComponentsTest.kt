package com.atelier.court

import com.atelier.court.data.local.DemoPhase
import com.atelier.court.data.local.DemoPhaseSegment
import com.atelier.court.data.local.ProteinSlot
import com.atelier.court.data.seed.StrengthSeeds
import com.atelier.court.ui.components.AnatomicalView
import com.atelier.court.ui.components.MuscleRegion
import com.atelier.court.ui.components.MuscleRegionMapper
import com.atelier.court.ui.components.PlaybackSpeed
import com.atelier.court.ui.components.ProteinTargetStatus
import com.atelier.court.ui.components.RestTimerMode
import com.atelier.court.ui.components.RestTimerReducer.reduce
import com.atelier.court.ui.components.RestTimerState
import com.atelier.court.ui.components.TimerAction
import com.atelier.court.ui.components.TimerAlert
import com.atelier.court.ui.components.TimerStage
import com.atelier.court.ui.components.demoTempoFrom
import com.atelier.court.ui.components.evaluateProteinTracking
import com.atelier.court.ui.components.resolveTempoPhase
import com.atelier.court.ui.components.stepValue
import com.atelier.court.ui.theme.clampPaperGrainAlpha
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class Phase3ComponentsTest {
    @Test
    fun regularTimerStartsPausesResumesAndCompletesOnce() {
        val ready = RestTimerState.regular(2)
        assertEquals(RestTimerMode.REGULAR, ready.mode)
        assertEquals(ready, reduce(ready, TimerAction.TICK).state)

        val running = reduce(ready, TimerAction.START).state
        val ticked = reduce(running, TimerAction.TICK)
        assertEquals(1, ticked.state.remainingSeconds)
        assertNull(ticked.alert)
        val paused = reduce(ticked.state, TimerAction.TOGGLE_PAUSE).state
        assertFalse(paused.isRunning)
        assertEquals(paused, reduce(paused, TimerAction.TICK).state)
        val continued = reduce(paused, TimerAction.TOGGLE_PAUSE).state
        assertTrue(continued.isRunning)
        val completed = reduce(continued, TimerAction.TICK)
        assertEquals(TimerStage.FINISHED, completed.state.stage)
        assertEquals(0, completed.state.remainingSeconds)
        assertEquals(TimerAlert.REST_COMPLETE, completed.alert)
        assertFalse(completed.state.isRunning)
        assertNull(reduce(completed.state, TimerAction.TICK).alert)
        assertNull(reduce(completed.state, TimerAction.ADVANCE).alert)
    }

    @Test
    fun regularTimerExtendsClampsAndSkips() {
        val running = reduce(RestTimerState.regular(10), TimerAction.START).state
        val extended = reduce(running, TimerAction.PLUS_15).state
        assertEquals(25, extended.remainingSeconds)
        assertEquals(25, extended.durationSeconds)
        assertEquals(10, reduce(extended, TimerAction.MINUS_15).state.remainingSeconds)
        val reduced = reduce(running, TimerAction.MINUS_15)
        assertEquals(0, reduced.state.remainingSeconds)
        assertEquals(TimerAlert.REST_COMPLETE, reduced.alert)
        val skipped = reduce(extended, TimerAction.ADVANCE)
        assertEquals(TimerStage.FINISHED, skipped.state.stage)
        assertEquals(TimerAlert.REST_COMPLETE, skipped.alert)
    }

    @Test
    fun timedUnilateralTimerCrossesAllStages() {
        val left = reduce(RestTimerState.unilateral(1, 2), TimerAction.START).state
        assertEquals(RestTimerMode.UNILATERAL, left.mode)
        assertEquals(TimerStage.LEFT_SIDE, left.stage)
        val cue = reduce(left, TimerAction.TICK)
        assertEquals(TimerAlert.SIDE_SWITCH, cue.alert)
        assertEquals(TimerStage.SWITCH_CUE, cue.state.stage)
        val right = reduce(cue.state, TimerAction.TICK)
        assertEquals(TimerStage.RIGHT_SIDE, right.state.stage)
        assertEquals(1, right.state.remainingSeconds)
        assertNull(right.alert)
        val rest = reduce(right.state, TimerAction.TICK)
        assertEquals(TimerStage.REST, rest.state.stage)
        assertEquals(2, rest.state.remainingSeconds)
        assertTrue(rest.state.isRunning)
        assertNull(rest.alert)
        val partialRest = reduce(rest.state, TimerAction.TICK)
        assertEquals(1, partialRest.state.remainingSeconds)
        val done = reduce(partialRest.state, TimerAction.TICK)
        assertEquals(TimerStage.FINISHED, done.state.stage)
        assertEquals(TimerAlert.REST_COMPLETE, done.alert)
    }

    @Test
    fun repBasedUnilateralTimerAdvancesManuallyWithOrWithoutCue() {
        val left = reduce(RestTimerState.unilateral(null, 8), TimerAction.START).state
        assertEquals(left, reduce(left, TimerAction.TICK).state)
        val cue = reduce(left, TimerAction.ADVANCE)
        assertEquals(TimerStage.SWITCH_CUE, cue.state.stage)
        assertEquals(TimerAlert.SIDE_SWITCH, cue.alert)
        val right = reduce(cue.state, TimerAction.ADVANCE)
        assertNull(right.state.remainingSeconds)
        assertNull(right.alert)
        val rest = reduce(right.state, TimerAction.ADVANCE)
        assertEquals(TimerStage.REST, rest.state.stage)
        assertEquals(8, rest.state.remainingSeconds)

        val direct = reduce(RestTimerState.unilateral(null, 8, switchCueSeconds = 0), TimerAction.ADVANCE)
        assertEquals(TimerStage.RIGHT_SIDE, direct.state.stage)
        assertEquals(TimerAlert.SIDE_SWITCH, direct.alert)
    }

    @Test
    fun everyStrengthSeedMuscleMapsToAnAnatomicalRegion() {
        for (exercise in StrengthSeeds.exercises) {
            assertTrue(exercise.name, exercise.muscles.isNotEmpty())
            for (label in exercise.muscles) {
                val regions = MuscleRegionMapper.regionsFor(label)
                assertTrue("${exercise.id}: $label", regions.isNotEmpty() && regions.all { it.views.isNotEmpty() })
            }
            val spec = MuscleRegionMapper.fromLabels(exercise.muscles)
            assertEquals(MuscleRegionMapper.regionsFor(exercise.muscles.first()), spec.primary)
            assertEquals(exercise.muscles.drop(1).flatMap(MuscleRegionMapper::regionsFor).toSet() - spec.primary,
                spec.secondary)
        }
    }

    @Test
    fun mapperPreservesPrimaryPriorityAndRecognizesEnglishCatalogLabels() {
        val spec = MuscleRegionMapper.fromLabels(
            listOf("  LATS ", "pectoralIS_Major"), listOf("latissimus-dorsi", "triceps", "middle back"),
        )
        assertEquals(setOf(MuscleRegion.LATISSIMUS, MuscleRegion.PECTORALS), spec.primary)
        assertEquals(setOf(MuscleRegion.TRICEPS, MuscleRegion.UPPER_BACK), spec.secondary)
        assertEquals(setOf(AnatomicalView.ANTERIOR), MuscleRegion.PECTORALS.views)
        assertEquals(setOf(AnatomicalView.POSTERIOR), MuscleRegion.LATISSIMUS.views)
        assertEquals(AnatomicalView.entries.toSet(), MuscleRegion.FOREARMS.views)
        assertEquals(setOf(MuscleRegion.ANTERIOR_DELTOIDS, MuscleRegion.LATERAL_DELTOIDS, MuscleRegion.POSTERIOR_DELTOIDS),
            MuscleRegionMapper.regionsFor("shoulders"))
        assertTrue(MuscleRegionMapper.regionsFor("unknown").isEmpty())
    }

    @Test
    fun proteinProgressSummarizesFourSlotsAndUsesAnInclusiveTarget() {
        val all = ProteinSlot.entries.toSet()
        val empty = evaluateProteinTracking(emptySet())
        assertEquals(0, empty.totalGrams)
        assertEquals(0f, empty.progress, 0f)
        val partial = evaluateProteinTracking(setOf(ProteinSlot.BREAKFAST, ProteinSlot.LUNCH))
        assertEquals(55, partial.totalGrams)
        assertEquals(0.5f, partial.progress, 0.0001f)
        assertEquals(ProteinTargetStatus.BELOW, partial.status)
        assertFalse(partial.reachedMinimum)
        val lower = evaluateProteinTracking(all)
        assertEquals(110, lower.totalGrams)
        assertEquals(1f, lower.progress, 0f)
        assertEquals(ProteinTargetStatus.IN_RANGE, lower.status)
        assertTrue(lower.reachedMinimum)
        val upper = evaluateProteinTracking(all, targetMinGrams = 100, targetMaxGrams = 110)
        assertEquals(ProteinTargetStatus.IN_RANGE, upper.status)
        val above = evaluateProteinTracking(all, targetMinGrams = 90, targetMaxGrams = 109)
        assertEquals(ProteinTargetStatus.ABOVE, above.status)
        assertEquals(1f, above.progress, 0f)
        assertTrue(above.reachedMinimum)
    }

    @Test
    fun paperGrainNeverExceedsTwoPointFivePercent() {
        assertEquals(0f, clampPaperGrainAlpha(-0.01f), 0f)
        assertEquals(0f, clampPaperGrainAlpha(Float.NaN), 0f)
        assertEquals(0.02f, clampPaperGrainAlpha(0.02f), 0f)
        assertEquals(0.025f, clampPaperGrainAlpha(0.025f), 0f)
        assertEquals(0.025f, clampPaperGrainAlpha(Float.POSITIVE_INFINITY), 0f)
        assertEquals(0.025f, clampPaperGrainAlpha(0.5f), 0f)
    }

    @Test
    fun tempoCyclesThroughSetupEccentricStretchAndConcentric() {
        assertEquals(DemoPhase.SETUP, resolveTempoPhase(0.0).phase)
        val eccentric = resolveTempoPhase(2_500.0)
        assertEquals(DemoPhase.ECCENTRIC, eccentric.phase)
        assertEquals(0.5f, eccentric.progress, 0.0001f)
        assertEquals(DemoPhase.STRETCH, resolveTempoPhase(4_000.0).phase)
        assertEquals(DemoPhase.CONCENTRIC, resolveTempoPhase(5_000.0).phase)
        assertEquals(DemoPhase.SETUP, resolveTempoPhase(6_000.0).phase)
    }

    @Test
    fun tempoSupportsAllSpeedsAndKeepsLockedPhasesLooping() {
        assertEquals(2_000.0, PlaybackSpeed.HALF.scaleElapsedMs(4_000.0), 0.0)
        assertEquals(3_000.0, PlaybackSpeed.THREE_QUARTERS.scaleElapsedMs(4_000.0), 0.0)
        assertEquals(4_000.0, PlaybackSpeed.NORMAL.scaleElapsedMs(4_000.0), 0.0)
        assertEquals(1f / 3f, resolveTempoPhase(4_000.0, speed = PlaybackSpeed.HALF).progress, 0.0001f)
        assertEquals(2f / 3f, resolveTempoPhase(4_000.0, speed = PlaybackSpeed.THREE_QUARTERS).progress, 0.0001f)
        assertEquals(DemoPhase.STRETCH, resolveTempoPhase(4_000.0, speed = PlaybackSpeed.NORMAL).phase)
        val locked = resolveTempoPhase(3_000.0, speed = PlaybackSpeed.HALF, lockedPhase = DemoPhase.CONCENTRIC)
        assertEquals(DemoPhase.CONCENTRIC, locked.phase)
        assertEquals(0.5f, locked.progress, 0.0001f)
        val shortest = DemoPhaseSegment(DemoPhase.ECCENTRIC, "慢放", tempoMinSeconds = 1, tempoMaxSeconds = 2)
        val longest = shortest.copy(tempoMinSeconds = 4, tempoMaxSeconds = 9)
        assertEquals(2_000L, demoTempoFrom(listOf(shortest))[1].durationMs)
        assertEquals(4_000L, demoTempoFrom(listOf(longest))[1].durationMs)
    }

    @Test
    fun stepperClampsIntegerAndFractionalValuesWithoutAccumulatingRoundingErrors() {
        assertEquals(45.0, stepValue(42.5, 2.5, 0.0..100.0, true), 0.0)
        assertEquals(100.0, stepValue(99.0, 2.5, 0.0..100.0, true), 0.0)
        assertEquals(0.0, stepValue(1.0, 2.5, 0.0..100.0, false), 0.0)
        assertEquals(15.0, stepValue(30.0, 15.0, 0.0..90.0, false), 0.0)
        assertEquals(3.0, stepValue(2.0, 1.0, 1.0..8.0, true), 0.0)
        assertEquals(0.3, stepValue(0.2, 0.1, 0.0..1.0, true), 0.0)
    }
}
