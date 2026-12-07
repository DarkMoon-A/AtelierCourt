package com.atelier.court

import com.atelier.court.data.local.*
import com.atelier.court.domain.ExerciseEditorValidation as Editor
import com.atelier.court.domain.VideoPhaseParser
import org.junit.Assert.*
import org.junit.Test

class ExerciseEditorValidationTest {
    private val movement = ExerciseEntity("custom", "自定义侧平举", equipment = Equipment.DUMBBELL, cue = "缓慢回落。",
        primaryMuscles = listOf("lateral_deltoids"), secondaryMuscles = listOf("upper_back"))
    private val phases = listOf(
        DemoPhaseSegment(DemoPhase.SETUP, "站稳", 0, 500),
        DemoPhaseSegment(DemoPhase.ECCENTRIC, "下落", 500, 2_250),
        DemoPhaseSegment(DemoPhase.STRETCH, "保持", 2_250, 2_750),
        DemoPhaseSegment(DemoPhase.CONCENTRIC, "推起", 2_750, 3_500),
    )

    @Test fun decimalSecondsRoundTripToExactMillisecondIntervals() {
        assertEquals(2_250L, Editor.millis("2.250", true))
        assertEquals(2_250L, Editor.millis("2250", false))
        assertEquals(0L, Editor.millis("0", true))
        assertNull(Editor.millis("2.2501", true))
        assertNull(Editor.millis("-1", false))
        assertNull(Editor.millis("9223372036854775808", false))
        assertNull(Editor.phasesError(phases))
        assertNull(Editor.phasesError(phases, durationMs = 3_500))
        assertNotNull(Editor.phasesError(phases, durationMs = 3_499))
        assertTrue(VideoPhaseParser().phases(phases).all { it.video?.canLoop == true })
    }

    @Test fun rejectsOverlapReverseOrderMissingStartAndZeroLengthWithoutRejectingCueOnlyStages() {
        val setup = phases.first()
        val eccentric = phases[1]
        assertNotNull(Editor.phasesError(listOf(setup.copy(endMs = 501), eccentric)))
        assertNotNull(Editor.phasesError(listOf(eccentric, setup)))
        assertNotNull(Editor.phasesError(listOf(setup.copy(startMs = null))))
        assertNotNull(Editor.phasesError(listOf(setup.copy(endMs = 0))))
        assertNotNull(Editor.phasesError(listOf(setup, eccentric.copy(startMs = 0))))
        assertNull(Editor.phasesError(listOf(setup.copy(startMs = null, endMs = null), eccentric)))
        assertEquals(500L, VideoPhaseParser().phases(listOf(setup.copy(endMs = null), eccentric)).first().video?.endMs)
    }

    @Test fun validatesMediaTypesAndHonorsYouTubeHostAndID() {
        val id = "t7ciq_x4138"
        assertEquals(id, Editor.youtubeId(id))
        assertEquals(id, Editor.youtubeId("https://youtu.be/$id?t=12"))
        assertEquals(id, Editor.youtubeId("https://www.youtube.com/watch?feature=share&v=$id"))
        assertNull(Editor.youtubeId("https://youtube.com.invalid/watch?v=$id"))
        assertNull(Editor.youtubeId("https://www.youtube.com/watch?v=short"))
        val local = ExerciseMediaEntity("", movement.id, MediaType.LOCAL_VIDEO, MediaTopic.EXERCISE_DEMO,
            "本地回放", "content://provider/videos/1", phases = phases)
        val youtube = local.copy(type = MediaType.YOUTUBE_SEGMENT, uri = "https://youtu.be/$id", videoId = id)
        assertNull(Editor.validate(movement, listOf(local, youtube)))
        assertNotNull(Editor.validate(movement, listOf(youtube.copy(videoId = "wrong"))))
        assertNotNull(Editor.validate(movement, listOf(local.copy(phases = phases.reversed()))))
        assertNotNull(Editor.validate(movement, listOf(local.copy(type = MediaType.MODEL_3D_GLB))))
        assertNotNull(Editor.validate(movement.copy(secondaryMuscles = movement.primaryMuscles), emptyList()))
    }
}
