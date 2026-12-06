package com.atelier.court.data.seed

import com.atelier.court.data.local.ExerciseMediaEntity
import com.atelier.court.data.local.MediaTopic
import com.atelier.court.data.local.MediaType
import com.atelier.court.data.local.VideoChapter
import java.net.URI
import java.net.URISyntaxException
import java.util.UUID
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json

@Serializable
internal data class DocMediaLink(
    val relationshipId: String,
    val label: String,
    val url: String,
    val topic: MediaTopic = MediaTopic.GENERAL,
    val exerciseId: String? = null,
    val exerciseName: String? = null,
)

internal object MediaSeeds {
    private val json = Json { ignoreUnknownKeys = true }

    // Supplied anchors and chapters from the original video descriptions.
    val youtube = listOf(
        video(
            "71op1DQ2gyo", "How To Train For Pure Muscle Growth", MediaTopic.HYPERTROPHY,
            "五个要点：肌肉张力、受控离心与充分拉伸、用 RIR 衡量努力程度、渐进超负荷、比较刺激与疲劳之比（SFR）。",
            VideoChapter("肌肉张力", 17, 53),
            VideoChapter("增肌技术：离心速度和拉伸位", 53),
            VideoChapter("渐进超负荷", 480),
        ),
        video(
            "jLvqKgW-_G8", "The Best And Worst Back Exercises (Ranked By Science)", MediaTopic.BACK,
            "背部动作分级与示范。",
            VideoChapter("分级标准", 0),
            VideoChapter("胸托划船", 533, exerciseId = "chest_supported_row"),
        ),
        video(
            "SgyUoY0IZ7A", "The Best And Worst Shoulder Exercises", MediaTopic.SHOULDERS,
            "肩部前束、中束和后束的动作选择与示范。",
            VideoChapter("分级标准", 0),
            VideoChapter("器械肩推", 349, exerciseId = "machine_shoulder_press"),
            VideoChapter("绳索侧平举", 477, exerciseId = "cable_lateral_raise"),
        ),
        video(
            "OpRMRhr0Ycc", "The Best & Worst TRICEPS Exercises (Ranked Using Science)", MediaTopic.TRICEPS,
            "直杆下压、过头拉伸长头及其他三头动作的分级示范。",
            VideoChapter("直杆绳索下压", 129, exerciseId = "triceps_pushdown"),
            VideoChapter("绳索过头臂屈伸", 193, exerciseId = "overhead_cable_extension"),
        ),
        video(
            "kIXcoivzGf8", "The Best & Worst QUAD Exercises (Ranked Using Science)", MediaTopic.QUADS,
            "腿部／股四头肌动作分级与示范。",
            VideoChapter("分级标准", 0),
            VideoChapter("哈克深蹲", 276, exerciseId = "hack_squat"),
        ),
        video(
            "QLvB9eTC5J8", "SHRED Injuries: Basketball NMT Warmup 2017", MediaTopic.SHRED_WARMUP,
            "篮球防伤神经肌肉热身。可对照动作库中的 Level 1 和 Level 2 变式。",
            VideoChapter("热身全片", 0),
        ),
        video(
            "rp-fnzx5lr8", "Anyone Can Jump 40+ Inches (If You Do THESE 5 Things)", MediaTopic.MONTHLY_REVIEW,
            "月度复盘的弹跳参考。视频中的估算约为每减 5 磅纯脂肪增加 1.5–2 英寸，实际变化应通过测量追踪。",
            VideoChapter("弹跳参考全片", 0),
        ),
        video(
            "t7ciq_x4138", "Fundamentals Of Shooting (Jr. NBA / Allan Houston)", MediaTopic.SHOOTING,
            "Jr. NBA 轻松投篮基本功，按四张练习卡跳转。",
            VideoChapter("下盘平衡", 12, 41, "shooting_balance"),
            VideoChapter("肘部内收与 U 型起手", 41, 69, "shooting_u_shape"),
            VideoChapter("高位出手与一体发力", 69, 127, "shooting_release"),
            VideoChapter("肘外翻纠偏", 127, exerciseId = "shooting_elbow_correction"),
            scheme = "http",
        ),
    )

    fun fromDocument(asset: String?, exerciseIds: Set<String>): List<ExerciseMediaEntity> {
        val extracted = try {
            asset?.let { json.decodeFromString<List<DocMediaLink>>(it) }.orEmpty()
        } catch (_: SerializationException) {
            emptyList()
        }
        val validLinks = extracted.filter { link ->
            link.relationshipId.isNotBlank() && link.label.isNotBlank() &&
                (link.exerciseId == null || link.exerciseId in exerciseIds) && isWebUrl(link.url)
        }
        return (validLinks + docMediaFallback)
            .distinctBy { it.relationshipId }
            .distinctBy { (it.exerciseId ?: it.topic.name) to it.url }
            .map { link ->
                val scope = link.exerciseId ?: link.topic.name
                val id = UUID.nameUUIDFromBytes("$scope|${link.url}".toByteArray(Charsets.UTF_8))
                ExerciseMediaEntity(
                    id = "doc_$id",
                    exerciseId = link.exerciseId,
                    type = MediaType.EXTERNAL_URL,
                    topic = link.topic,
                    title = if (link.exerciseName != null && !link.label.startsWith(link.exerciseName)) {
                        "${link.exerciseName} · ${link.label}"
                    } else {
                        link.label
                    },
                    uri = link.url,
                )
            }
    }

    private fun isWebUrl(url: String): Boolean = try {
        val uri = URI(url)
        uri.host != null && (uri.scheme == "https" || uri.scheme == "http")
    } catch (_: URISyntaxException) {
        false
    }

    private fun video(
        id: String,
        title: String,
        topic: MediaTopic,
        note: String,
        vararg chapters: VideoChapter,
        scheme: String = "https",
    ) = ExerciseMediaEntity(
        id = "youtube_$id",
        type = MediaType.YOUTUBE_SEGMENT,
        topic = topic,
        title = title,
        uri = "$scheme://www.youtube.com/watch?v=$id",
        videoId = id,
        chapters = chapters.toList(),
        note = note,
    )
}
