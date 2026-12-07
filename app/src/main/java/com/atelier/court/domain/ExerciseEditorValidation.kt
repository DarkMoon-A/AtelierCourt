package com.atelier.court.domain

import com.atelier.court.data.local.*
import java.net.URI

internal object ExerciseEditorValidation {
    private val videoIdPattern = Regex("[A-Za-z0-9_-]{11}")
    private val youtubeHosts = setOf("youtube.com", "www.youtube.com", "m.youtube.com", "youtube-nocookie.com", "www.youtube-nocookie.com")

    fun webUri(input: String): URI? = uri(input)?.takeIf {
        it.scheme in setOf("https", "http") && !it.host.isNullOrBlank() && it.rawUserInfo == null
    }

    fun youtubeId(input: String): String? {
        val value = input.trim()
        if (videoIdPattern.matches(value)) return value
        val url = webUri(value) ?: return null
        val host = url.host.lowercase()
        val parts = url.path.orEmpty().trim('/').split('/')
        val id = when {
            host == "youtu.be" && parts.size == 1 -> parts.first()
            host in youtubeHosts && parts == listOf("watch") ->
                url.rawQuery.orEmpty().split('&').firstOrNull { it.startsWith("v=") }?.substringAfter('=')
            host in youtubeHosts && parts.size == 2 && parts.first() in setOf("embed", "shorts", "live") -> parts[1]
            else -> null
        }
        return id?.takeIf(videoIdPattern::matches)
    }

    fun millis(input: String, unitSeconds: Boolean): Long? =
        input.trim().takeIf { it.length <= 24 && it.all { char -> char in "0123456789." } }
            ?.toBigDecimalOrNull()?.let { number ->
            runCatching { (if (unitSeconds) number.movePointRight(3) else number).longValueExact() }.getOrNull()
        }?.takeIf { it >= 0 }

    fun phasesError(phases: List<DemoPhaseSegment>, durationMs: Long? = null): String? {
        if (phases.any {
            val min = it.tempoMinSeconds
            val max = it.tempoMaxSeconds
            (min != null || max != null) && (min == null || max == null || min <= 0 || max < min)
        }) return "节奏时长须为递增的正数区间。"
        return if (runCatching { VideoPhaseParser().phases(phases) }.isFailure) {
            "阶段须按定位、离心、拉伸、向心排列。开始点须递增，结束点须晚于开始点且不得跨入下一阶段。"
        } else if (durationMs != null && runCatching { VideoPhaseParser().phases(phases, durationMs) }.isFailure) {
            "阶段时间点超出视频时长。"
        } else null
    }

    fun validate(exercise: ExerciseEntity, media: List<ExerciseMediaEntity>): String? {
        if (exercise.name.isBlank()) return "请输入动作名称。"
        if (exercise.cue.isBlank()) return "请输入核心发力要点。"
        if (exercise.primaryMuscles.intersect(exercise.secondaryMuscles.toSet()).isNotEmpty()) {
            return "同一肌群只能选作主目标或协同。"
        }
        phasesError(exercise.demoPhases)?.let { return it }
        if (media.filter { it.id.isNotBlank() }.groupingBy { it.id }.eachCount().values.any { it > 1 }) {
            return "有重复的媒体记录。"
        }
        for (resource in media) {
            if (resource.title.isBlank()) return "请输入媒体名称。"
            val path = resource.uri.trim()
            val valid = when (resource.type) {
                MediaType.LOCAL_VIDEO -> uri(path)?.let {
                    (it.scheme == "content" && !it.authority.isNullOrBlank()) ||
                        (it.scheme == "file" && !it.path.isNullOrBlank())
                } == true || webUri(path) != null
                MediaType.YOUTUBE_SEGMENT -> youtubeId(path) != null && youtubeId(path) == resource.videoId
                MediaType.EXTERNAL_URL -> webUri(path) != null
                MediaType.MODEL_3D_GLB -> path.endsWith(".glb", ignoreCase = true)
            }
            if (!valid) return "请检查「${resource.title}」的路径或链接。"
            phasesError(resource.phases)?.let { return it }
        }
        return null
    }

    private fun uri(input: String): URI? = runCatching { URI(input) }.getOrNull()
}
