package com.atelier.court.domain

import com.atelier.court.data.local.DemoPhaseSegment
import com.atelier.court.data.local.VideoChapter
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json

data class VideoSlice(val startMs: Long, val endMs: Long?) {
    val canLoop: Boolean get() = endMs != null
}

data class PhaseSlice(val phase: DemoPhaseSegment, val video: VideoSlice?)
data class ChapterSlice(val chapter: VideoChapter, val video: VideoSlice)

class VideoPhaseParser @Inject constructor() {
    suspend fun parsePhases(phasesJson: String, durationMs: Long? = null): List<PhaseSlice> =
        withContext(Dispatchers.IO) { phases(Json.decodeFromString(phasesJson), durationMs) }

    fun phases(phases: List<DemoPhaseSegment>, durationMs: Long? = null): List<PhaseSlice> {
        require(phases.zipWithNext().all { (a, b) -> a.phase.ordinal < b.phase.ordinal })
        require(phases.all { it.startMs != null || it.endMs == null })
        val timed = phases.filter { it.startMs != null }
        val slices = windows(timed.map { requireNotNull(it.startMs) to it.endMs }, durationMs)
        val byPhase = timed.map { it.phase }.zip(slices).toMap()
        return phases.map { PhaseSlice(it, byPhase[it.phase]) }
    }

    fun chapters(chapters: List<VideoChapter>, durationMs: Long? = null): List<ChapterSlice> {
        val times = chapters.map { it.startSeconds * 1_000L to it.endSeconds?.times(1_000L) }
        return chapters.zip(windows(times, durationMs), ::ChapterSlice)
    }

    private fun windows(times: List<Pair<Long, Long?>>, durationMs: Long?): List<VideoSlice> {
        require(durationMs == null || durationMs > 0)
        return times.mapIndexed { index, (start, explicitEnd) ->
            val next = times.getOrNull(index + 1)?.first
            val boundary = next ?: durationMs
            require(start >= 0 && (durationMs == null || start < durationMs))
            require(next == null || next > start)
            require(explicitEnd == null || (explicitEnd > start && (boundary == null || explicitEnd <= boundary)))
            VideoSlice(start, explicitEnd ?: boundary)
        }
    }
}
