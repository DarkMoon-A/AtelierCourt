package com.atelier.court.ui.components

import java.util.Locale

enum class AnatomicalView { ANTERIOR, POSTERIOR }

enum class MuscleRegion(vararg sides: AnatomicalView) {
    PECTORALS(AnatomicalView.ANTERIOR),
    ANTERIOR_DELTOIDS(AnatomicalView.ANTERIOR),
    LATERAL_DELTOIDS(AnatomicalView.ANTERIOR, AnatomicalView.POSTERIOR),
    BICEPS(AnatomicalView.ANTERIOR),
    FOREARMS(AnatomicalView.ANTERIOR, AnatomicalView.POSTERIOR),
    RECTUS_ABDOMINIS(AnatomicalView.ANTERIOR),
    OBLIQUES(AnatomicalView.ANTERIOR),
    QUADRICEPS(AnatomicalView.ANTERIOR),
    TIBIALIS_ANTERIOR(AnatomicalView.ANTERIOR),
    UPPER_BACK(AnatomicalView.POSTERIOR),
    LATISSIMUS(AnatomicalView.POSTERIOR),
    POSTERIOR_DELTOIDS(AnatomicalView.POSTERIOR),
    TRICEPS(AnatomicalView.POSTERIOR),
    GLUTES(AnatomicalView.POSTERIOR),
    HAMSTRINGS(AnatomicalView.POSTERIOR),
    CALVES(AnatomicalView.POSTERIOR),
    ADDUCTORS(AnatomicalView.ANTERIOR),
    ABDUCTORS(AnatomicalView.POSTERIOR),
    LOWER_BACK(AnatomicalView.POSTERIOR),
    NECK(AnatomicalView.ANTERIOR, AnatomicalView.POSTERIOR);

    val views: Set<AnatomicalView> = sides.toSet()
}

data class MuscleHighlightSpec(
    val primary: Set<MuscleRegion>,
    val secondary: Set<MuscleRegion>,
)

object MuscleRegionMapper {
    private val separators = Regex("[_,、，；;／/\\-]+")
    private val spaces = Regex("\\s+")

    private fun normalize(label: String) =
        label.trim().lowercase(Locale.ROOT).replace(separators, " ").replace(spaces, " ").trim()

    private val aliases = buildMap<String, Set<MuscleRegion>> {
        fun add(region: MuscleRegion, vararg labels: String) {
            labels.forEach { put(normalize(it), setOf(region)) }
        }
        add(MuscleRegion.PECTORALS, "胸大肌", "胸肌", "chest", "pectorals", "pectoralis major", "pecs")
        add(MuscleRegion.ANTERIOR_DELTOIDS, "肩前束", "前束", "front delts", "anterior deltoid", "anterior deltoids")
        add(MuscleRegion.LATERAL_DELTOIDS, "肩中束", "中束", "side delts", "lateral deltoid", "lateral deltoids", "middle deltoid", "medial deltoid")
        add(MuscleRegion.BICEPS, "肱二头肌", "biceps", "biceps brachii")
        add(MuscleRegion.FOREARMS, "前臂", "前臂肌", "forearm", "forearms", "brachioradialis")
        add(MuscleRegion.RECTUS_ABDOMINIS, "核心", "腹直肌", "腹肌", "abdominals", "abs", "core", "rectus abdominis")
        add(MuscleRegion.OBLIQUES, "腹斜肌", "obliques", "external oblique", "internal oblique")
        add(MuscleRegion.QUADRICEPS, "股四头肌", "股直肌", "quadriceps", "quads", "rectus femoris")
        add(MuscleRegion.TIBIALIS_ANTERIOR, "小腿前侧", "胫骨前肌", "tibialis anterior", "shins")
        add(MuscleRegion.UPPER_BACK, "上背", "斜方肌", "菱形肌", "upper back", "middle back", "traps", "trapezius", "rhomboids")
        add(MuscleRegion.LATISSIMUS, "背阔肌", "大圆肌", "lats", "latissimus dorsi", "teres major")
        add(MuscleRegion.POSTERIOR_DELTOIDS, "肩后束", "后束", "rear delts", "posterior deltoid", "posterior deltoids")
        add(MuscleRegion.TRICEPS, "肱三头肌", "肱三头肌长头", "triceps", "triceps brachii", "long head of triceps", "triceps long head")
        add(MuscleRegion.GLUTES, "臀大肌", "臀肌", "glutes", "gluteus maximus")
        add(MuscleRegion.HAMSTRINGS, "腘绳肌", "股二头肌", "hamstrings", "biceps femoris")
        add(MuscleRegion.CALVES, "小腿后侧", "腓肠肌", "比目鱼肌", "calves", "calf", "gastrocnemius", "soleus")
        add(MuscleRegion.ADDUCTORS, "内收肌", "adductors", "adductor")
        add(MuscleRegion.ABDUCTORS, "外展肌", "臀中肌", "abductors", "gluteus medius")
        add(MuscleRegion.LOWER_BACK, "下背", "竖脊肌", "lower back", "erector spinae")
        add(MuscleRegion.NECK, "颈部", "neck")
        val shoulders = setOf(MuscleRegion.ANTERIOR_DELTOIDS, MuscleRegion.LATERAL_DELTOIDS, MuscleRegion.POSTERIOR_DELTOIDS)
        put("shoulders", shoulders)
        put("deltoids", shoulders)
        put("肩部", shoulders)
    }

    fun regionsFor(label: String): Set<MuscleRegion> = aliases[normalize(label)].orEmpty()

    fun fromLabels(labels: List<String>): MuscleHighlightSpec =
        fromLabels(labels.take(1), labels.drop(1))

    fun fromLabels(primary: Iterable<String>, secondary: Iterable<String>): MuscleHighlightSpec {
        val main = primary.flatMap(::regionsFor).toSet()
        return MuscleHighlightSpec(main, secondary.flatMap(::regionsFor).toSet() - main)
    }
}
