package com.atelier.court

import com.atelier.court.data.local.*
import com.atelier.court.data.seed.ProgressSeeds
import com.atelier.court.domain.HonorHistory
import com.atelier.court.domain.MedalEvaluatorUseCase
import java.io.File
import java.time.LocalDate
import java.time.ZoneId
import org.junit.Assert.*
import org.junit.Test

class Phase5MedalRulesTest {
    private val today = LocalDate.of(2026, 12, 8)
    private val empty = HonorHistory(emptyList(), emptyList(), emptyList(), emptyList(), emptyList(), emptyList(),
        null, emptySet(), null, today.minusDays(20), ZoneId.of("Asia/Shanghai"))

    private fun earned(evidence: HonorHistory) = MedalEvaluatorUseCase()(ProgressSeeds.medals,
        emptySet(), evidence, today).associate { it.medal.id to it.qualifyingRecordId }

    @Test fun weightedHistoryCrossesConsecutiveCalendarMonthsForTheSameExercise() {
        val sessions = listOf(workout("nov", today.minusMonths(1)), workout("dec", today))
        val records = sessions.map { set(it.id, exerciseId = "lateral_raise", weight = 5.0) }
        assertEquals(today.toString(), earned(empty.copy(sessions = sessions, sets = records))["cornerstone"])
        assertFalse("cornerstone" in earned(empty.copy(sessions = sessions, sets = records.map {
            if (it.sessionId == "dec") it.copy(exerciseId = "leg_press") else it
        })))
        assertFalse("cornerstone" in earned(empty.copy(sessions = sessions, sets = records.map { it.copy(weightKg = 0.0) })))
        assertFalse("cornerstone" in earned(empty.copy(sessions = listOf(sessions.first().copy(localDate = today.minusMonths(2)), sessions.last()), sets = records)))
    }

    @Test fun challengesUseOnlyWorkingRepsOfTheActualLiftWithinOneSession() {
        val cases = mapOf("bench_66" to "barbell_bench_press", "squat_66" to "barbell_squat", "deadlift_66" to "barbell_deadlift")
        val sessions = listOf(workout("one", today), workout("two", today))
        for ((medal, lift) in cases) {
            val set = set("one", exerciseId = lift, reps = 65, weight = 20.0)
            val decoys = listOf(set.copy(exerciseId = "machine_chest_press", reps = 80),
                set.copy(setType = SetType.WARMUP, reps = 1), set.copy(sessionId = "two", reps = 1))
            assertFalse(medal in earned(empty.copy(sessions = sessions, sets = listOf(set) + decoys)))
            assertEquals("one", earned(empty.copy(sessions = sessions, sets = listOf(set.copy(reps = 66))))[medal])
        }
        val threshold = set("one", reps = 50, weight = 100.0)
        assertEquals("one", earned(empty.copy(sessions = sessions, sets = listOf(threshold)))["tonnage_5t"])
        assertFalse("tonnage_5t" in earned(empty.copy(sessions = sessions, sets = listOf(threshold.copy(weightKg = 99.99)))))
    }

    @Test fun courtOnlyAndInactivityUseTheirOwnEvidenceAndThresholds() {
        val last = workout("last", today.minusDays(7))
        val court = BasketballWarmupLogEntity("court", today.minusDays(2), WarmupLevel.LEVEL_1, 1, 2)
        val shooting = court.copy(completedDrillIds = listOf("shooting_practice"))
        assertTrue("rust_warning" in earned(empty.copy(sessions = listOf(last))))
        assertFalse("court_obsessed" in earned(empty.copy(sessions = listOf(last))))
        assertTrue("court_obsessed" in earned(empty.copy(sessions = listOf(last), warmups = listOf(shooting))))
        assertFalse("rust_warning" in earned(empty.copy(sessions = listOf(last.copy(localDate = today.minusDays(6))))))
        assertTrue("missing_person" in earned(empty.copy(sessions = listOf(last.copy(localDate = today.minusDays(14))))))
        assertFalse("missing_person" in earned(empty.copy(warmups = listOf(court))))
        assertTrue("missing_person" in earned(empty.copy(warmups = listOf(shooting))))
        assertFalse("rust_warning" in earned(empty.copy(activitySince = today)))
    }

    @Test fun lateAndReturnUseLocalFinishTimeAndWholeDaysAway() {
        val at = today.atTime(21, 0).atZone(empty.zone).toInstant().toEpochMilli()
        val last = workout("after", today).copy(finishedAtEpochMs = at)
        val before = workout("before", today.minusDays(8))
        val awards = earned(empty.copy(sessions = listOf(before, last)))
        assertEquals("after", awards["night_owl"])
        assertEquals("after", awards["back_from_dust"])
        val short = earned(empty.copy(sessions = listOf(before.copy(localDate = today.minusDays(7)),
            last.copy(finishedAtEpochMs = at - 1))))
        assertFalse("night_owl" in short)
        assertFalse("back_from_dust" in short)
    }

    @Test fun galleryShipsBothAssetsForEachExhibitInArchiveOrder() {
        val medals = ProgressSeeds.medals
        assertEquals((1..21).toList(), medals.map { it.archiveNumber })
        assertEquals(21, medals.distinctBy { it.id }.size)
        for (medal in medals) for (state in listOf("locked", "unlocked")) {
            val file = phase5Asset("medals/${medal.id}_$state.webp")
            assertTrue(file.path, file.isFile && file.length() > 0L)
        }
    }
}

internal fun phase5Asset(relative: String): File =
    sequenceOf(File("src/main/assets", relative), File("app/src/main/assets", relative))
        .firstOrNull(File::isFile) ?: File(relative)
