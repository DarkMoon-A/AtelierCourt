package com.atelier.court

import com.atelier.court.data.local.*
import com.atelier.court.data.seed.MediaSeeds
import com.atelier.court.data.seed.PlanSeeds
import com.atelier.court.data.seed.ProgressSeeds
import com.atelier.court.domain.*
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test

class MediaHonorsTest {
    @Test fun slicesUseMillisecondsAndInferNextBoundaryOrVideoEnd() {
        val parser = VideoPhaseParser()
        val shooting = MediaSeeds.youtube.single { it.videoId == "t7ciq_x4138" }
        val open = parser.chapters(shooting.chapters)
        assertEquals(listOf(12_000L, 41_000L, 69_000L, 127_000L), open.map { it.video.startMs })
        assertEquals(listOf(41_000L, 69_000L, 127_000L, null), open.map { it.video.endMs })
        assertFalse(open.last().video.canLoop)
        assertEquals(150_000L, parser.chapters(shooting.chapters, 150_000).last().video.endMs)
        val phases = runBlocking {
            parser.parsePhases("""[{"phase":"SETUP","cue":"定位"},{"phase":"ECCENTRIC","cue":"离心","startMs":250},{"phase":"STRETCH","cue":"底部","startMs":1000}]""", 1600)
        }
        assertNull(phases.first().video)
        assertEquals(VideoSlice(250, 1000), phases[1].video)
        assertEquals(VideoSlice(1000, 1600), phases[2].video)
    }

    @Test fun mediaRejectsOverlapReversedTimesAndOutOfBoundsSegments() {
        val parser = VideoPhaseParser()
        assertThrows(IllegalArgumentException::class.java) {
            parser.chapters(listOf(VideoChapter("a", 0, 20), VideoChapter("b", 10)))
        }
        assertThrows(IllegalArgumentException::class.java) {
            parser.chapters(listOf(VideoChapter("a", 10, 8)))
        }
        assertThrows(IllegalArgumentException::class.java) {
            parser.phases(listOf(DemoPhaseSegment(DemoPhase.STRETCH, "拉伸", startMs = 2_500)), 2_000)
        }
    }

    private fun history(): HonorHistory {
        val monday = trainingDate.minusWeeks(1)
        val sessions = (1..50).map { workout("session_$it", monday.minusDays(50L - it)) } +
            listOf(workout("leg", monday, "day_a"), workout("pull", monday.plusDays(1)),
                workout("push", monday.plusDays(2), "day_c"), workout("draft", status = WorkoutStatus.IN_PROGRESS))
        val sets = listOf("x", "y", "z").flatMap { exercise ->
            listOf(set("session_1", exerciseId = exercise), set("pull", exerciseId = exercise, weight = 45.0))
        } + set("leg", exerciseId = "x") + set("push", exerciseId = "swap_exercise").copy(swapRuleId = "swap_bench")
        val protein = (0..4).map { offset -> ProteinDailyLogEntity(monday.plusDays(offset.toLong()),
            listOf(LoggedProteinMeal(ProteinSlot.BREAKFAST, 110.0)), 110, 125) }
        val warmups = (1..5).map { BasketballWarmupLogEntity("warmup_$it", monday, WarmupLevel.LEVEL_1, 1, 2) }
        val reviews = (0..3).map { offset ->
            WeeklyReviewEntity(monday.minusWeeks(offset.toLong()), intenseBasketballGames = 1,
                recoveryWentWell = true, basketballWasUnaffected = true, completedAtEpochMs = 10)
        }
        val months = (0..2).map { offset ->
            MonthlyReviewEntity(trainingDate.withDayOfMonth(1).minusMonths(2L - offset),
                benchmarkExerciseId = "row", benchmarkWeightKg = 40.0 + offset, benchmarkReps = 10)
        }
        return HonorHistory(sessions, sets, protein, warmups, reviews, months, PlanSeeds.plan.copy(isActive = true),
            setOf("day_a", "day_b", "day_c"), "custom")
    }

    @Test fun allTwelveSeedMedalsAwardAndAlreadyUnlockedDoNotRepeat() {
        val evaluator = MedalEvaluatorUseCase()
        val medals = ProgressSeeds.medals.filter { it.id in setOf(
            "first_stamp", "breakthrough", "weekly_rhythm", "protein_streak", "court_ready", "adaptation",
            "cornerstone", "two_courts", "reflection", "ten_sessions", "architect", "fifty_sessions",
        ) }
        val evidence = history()
        val awards = evaluator(medals, emptySet(), evidence, trainingDate)
        assertEquals(medals.map { it.id }, awards.map { it.medal.id })
        assertEquals("pull", awards.single { it.medal.id == "breakthrough" }.qualifyingRecordId)
        assertTrue(evaluator(medals, medals.mapTo(mutableSetOf()) { it.id }, evidence, trainingDate).isEmpty())
        val gapped = evidence.copy(protein = evidence.protein.filterIndexed { index, _ -> index != 2 },
            sets = evidence.sets.filterNot { it.sessionId == "leg" },
            monthly = evidence.monthly.drop(1), strengthDays = setOf("day_a", "day_b", "day_c", "missing"))
        val qualified = evaluator(medals, emptySet(), gapped, trainingDate).map { it.medal.id }
        assertFalse(qualified.contains("protein_streak"))
        assertFalse(qualified.contains("cornerstone"))
        assertFalse(qualified.contains("weekly_rhythm"))
    }

    @Test fun sparkEventsUseDeterministicKeysAndCapRecordsAndRedemptionOnlyChangesSpendableTotal() {
        val evidence = history()
        val award = MedalEvaluatorUseCase()(ProgressSeeds.medals, emptySet(), evidence, trainingDate)
        val credits = SparkRules.credits(evidence, award, 100, trainingDate)
        assertEquals(credits.map { it.id }.toSet().size, credits.size)
        assertEquals(20, credits.single { it.event == SparkEvent.PERSONAL_RECORD }.amount)
        assertEquals(53, credits.count { it.event == SparkEvent.STRENGTH_COMPLETED })
        assertEquals(5, credits.count { it.event == SparkEvent.PROTEIN_TARGET_MET })
        assertEquals(4, credits.count { it.event == SparkEvent.WEEKLY_REVIEW })
        assertEquals(12, credits.count { it.event == SparkEvent.MEDAL_UNLOCKED })
        val reward = ProgressSeeds.rewards.first()
        val balance = SparkRules.totals(credits, emptyList())
        assertTrue(SparkRules.canRedeem(balance, reward))
        assertFalse(SparkRules.canRedeem(SparkBalance(reward.cost - 1L, 0), reward))
        assertFalse(SparkRules.canRedeem(balance, reward.copy(isArchived = true)))
        val after = SparkRules.totals(credits, listOf(RewardRedemptionEntity(1, reward.id, reward.name, reward.cost, 1)))
        assertEquals(balance.earned, after.earned)
        assertEquals(balance.available - reward.cost, after.available)
    }
}
