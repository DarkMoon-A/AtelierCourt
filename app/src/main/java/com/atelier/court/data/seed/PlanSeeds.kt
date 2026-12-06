package com.atelier.court.data.seed

import com.atelier.court.data.local.EquipmentSwapRuleEntity
import com.atelier.court.data.local.ExerciseTarget
import com.atelier.court.data.local.PlanDayEntity
import com.atelier.court.data.local.PlanDayExerciseEntity
import com.atelier.court.data.local.PlanDayKind
import com.atelier.court.data.local.PlanSchedule
import com.atelier.court.data.local.TrainingPlanEntity

internal object PlanSeeds {
    const val DEFAULT_PLAN_ID = "built_in_three_day_split"

    val plan = TrainingPlanEntity(
        id = DEFAULT_PLAN_ID,
        name = "体能与综合素质三分化",
        schedule = PlanSchedule.WEEKDAYS,
        description = "每周三次力量训练，配合主动恢复和球局。正式组统一保留约 2–3 次余力。",
        isBuiltIn = true,
        isActive = true,
    )

    val days = listOf(
        recovery("recovery_monday", 1),
        strengthDay("day_a", 2, "A 腿和核心", "上午"),
        recovery("recovery_wednesday", 3),
        strengthDay("day_b", 4, "B 拉", "上午", "晚间可打球。"),
        recovery("recovery_friday", 5),
        strengthDay("day_c", 6, "C 推", null, "若同日打球，尽量与力量训练错开几小时。"),
        PlanDayEntity("flex_sunday", DEFAULT_PLAN_ID, 7, 7, "灵活安排", PlanDayKind.FLEXIBLE, basketballNote = "周末其余时间灵活安排球局。"),
    )

    val entries = listOf(
        entry(
            "day_a", 1, "leg_press", reps(3, 8, 12, 120, 180),
            note = "腿举和杠铃深蹲二选一。选择深蹲时，先调好安全杠。",
        ).copy(
            alternativeExerciseId = "barbell_squat",
            alternativeTarget = reps(3, 6, 8, 120, 180, weightKg = 50.0),
        ),
        entry("day_a", 2, "seated_leg_curl", reps(3, 10, 15, 90, 120)),
        entry("day_a", 3, "low_step_up", reps(2, 8, 10, 90, 120, unilateral = true),
            note = "左右侧都完成后再休息。"),
        entry("day_a", 4, "standing_calf_raise", reps(2, 12, 15, 60, 90)),
        entry("day_a", 5, "pallof_press", reps(2, 8, 12, 60, 90, unilateral = true)),
        entry("day_b", 1, "chest_supported_row", reps(3, 8, 12, 120, 180), benchmark = true),
        entry("day_b", 2, "neutral_lat_pulldown", reps(3, 8, 12, 120)),
        entry("day_b", 3, "narrow_seated_row", reps(2, 10, 15, 90, 120)),
        entry("day_b", 4, "reverse_fly", reps(3, 12, 20, 60, 90)),
        entry("day_c", 1, "barbell_bench_press", reps(3, 8, 12, 120, 180, weightKg = 30.0),
            note = "先试 30 kg × 8，余力不足就降重。", safetyNote = "无保护架且无人保护时换器械胸推。"),
        entry("day_c", 2, "machine_shoulder_press", reps(2, 8, 12, 120),
            note = "单独试配重。"),
        entry("day_c", 3, "lateral_raise", reps(3, 12, 20, 60, 90, weightKg = 5.0),
            note = "5 kg／手，动作受控且仍有 2–3 次余力时保留。"),
        entry("day_c", 4, "triceps_pushdown", reps(3, 10, 15, 60, 90)),
        entry("day_c", 5, "overhead_cable_extension", reps(2, 10, 15, 60, 90),
            safetyNote = "肩或肘不适时跳过。", skipIfDiscomfort = true),
    )

    val swaps = listOf(
        EquipmentSwapRuleEntity(
            "swap_leg_press", "leg_press", replacementExerciseId = "goblet_squat",
            title = "腿举机 → 哑铃杯式深蹲", replacementTarget = reps(3, 8, 12, 120), isBuiltIn = true,
        ),
        EquipmentSwapRuleEntity(
            "swap_chest_supported_row", "chest_supported_row", replacementExerciseId = "incline_db_chest_supported_row",
            title = "胸托划船器 → 上斜凳胸托哑铃划船", note = "沿用原组数、次数和休息。", isBuiltIn = true,
        ),
        EquipmentSwapRuleEntity(
            "swap_bench", "barbell_bench_press", replacementExerciseId = "machine_chest_press",
            title = "卧推台 → 器械胸推", note = "沿用原组次和休息，重新选择器械配重。",
            reselectWeight = true, isBuiltIn = true,
        ),
        EquipmentSwapRuleEntity(
            "swap_core", "pallof_press", replacementExerciseId = "side_plank",
            title = "龙门架核心 → 侧桥", note = "两侧都做完后休息 60 秒。",
            replacementTarget = ExerciseTarget(2, minHoldSeconds = 20, maxHoldSeconds = 30, restMinSeconds = 60, unilateral = true),
            isBuiltIn = true,
        ),
        EquipmentSwapRuleEntity(
            "swap_triceps", "triceps_pushdown", mergedSourceExerciseId = "overhead_cable_extension",
            replacementExerciseId = "db_overhead_extension", title = "龙门架三头 → 哑铃过头臂屈伸",
            replacementTarget = reps(3, 10, 15, 60, 90), note = "两项绳索三头动作合并为一项。", isBuiltIn = true,
        ),
    )

    private fun strengthDay(id: String, weekday: Int, title: String, time: String?, basketball: String? = null) =
        PlanDayEntity(
            id, DEFAULT_PLAN_ID, weekday, weekday, title, PlanDayKind.STRENGTH,
            preferredTime = time,
            basketballNote = basketball,
            warmupMinutes = 5,
            warmupNote = "快走或轻踩车，再做当日轻量热身组，热身组独立记录。",
            stretchMinSeconds = 20,
            stretchMaxSeconds = 30,
            stretchNote = "每侧一轮，温和牵拉。时间紧可跳过。拉伸对减轻练后酸痛的效果有限。",
        )

    private fun recovery(id: String, weekday: Int) = PlanDayEntity(
        id, DEFAULT_PLAN_ID, weekday, weekday, "主动恢复", PlanDayKind.ACTIVE_RECOVERY,
        basketballNote = "散步、轻松投篮或轻松游泳。",
    )

    private fun entry(
        day: String,
        position: Int,
        exercise: String,
        target: ExerciseTarget,
        note: String = "",
        safetyNote: String? = null,
        benchmark: Boolean = false,
        skipIfDiscomfort: Boolean = false,
    ) = PlanDayExerciseEntity(
        id = "${day}_$exercise",
        planDayId = day,
        exerciseId = exercise,
        position = position,
        target = target,
        note = note,
        safetyNote = safetyNote,
        isMonthlyBenchmark = benchmark,
        skipIfShoulderOrElbowDiscomfort = skipIfDiscomfort,
    )

    private fun reps(
        sets: Int,
        min: Int,
        max: Int,
        restMin: Int,
        restMax: Int = restMin,
        unilateral: Boolean = false,
        weightKg: Double? = null,
    ) = ExerciseTarget(
        sets, minReps = min, maxReps = max, restMinSeconds = restMin, restMaxSeconds = restMax,
        unilateral = unilateral, startingWeightKg = weightKg,
    )
}
