package com.atelier.court.data.seed

import com.atelier.court.data.local.MedalEmblem
import com.atelier.court.data.local.MedalEntity
import com.atelier.court.data.local.MedalRule
import com.atelier.court.data.local.ProteinConfigEntity
import com.atelier.court.data.local.ProteinMeal
import com.atelier.court.data.local.ProteinSlot
import com.atelier.court.data.local.RewardItemEntity

internal object ProgressSeeds {
    val protein = ProteinConfigEntity(
        targetMinGrams = 110,
        targetMaxGrams = 125,
        meals = listOf(
            ProteinMeal(ProteinSlot.BREAKFAST, 20, "两颗蛋加一杯奶，搭配正常主食。", alternatives = listOf("豆浆加蛋")),
            ProteinMeal(ProteinSlot.LUNCH, 35, "选含肉、鱼或豆制品的套餐，份量不足时加一份。"),
            ProteinMeal(
                ProteinSlot.SNACK, 20, "半份蛋白粉约 12 g，加奶或豆浆约 8 g。按包装标签计算蛋白量。",
                windowStartMinute = 15 * 60 + 30, windowEndMinute = 17 * 60,
                alternatives = listOf("高蛋白酸奶", "茶叶蛋＋豆浆"),
            ),
            ProteinMeal(ProteinSlot.DINNER, 35, "正常吃主食，搭配充足的鱼、肉、蛋或豆腐。"),
        ),
        guidance = "平时以 110 g 为基准。球前可选易消化的主食或水果，打完正常吃饭、补水。",
        snackReminderMinute = 15 * 60 + 30,
    )

    val medals = listOf(
        MedalEntity("first_stamp", 1, "初印", "首次完成完整力量训练。", MedalRule.FIRST_STRENGTH_SESSION, 1, MedalEmblem.DOT),
        MedalEntity("breakthrough", 2, "破壁", "首次达成渐进超负荷破纪录。", MedalRule.FIRST_PERSONAL_RECORD, 1, MedalEmblem.FRACTURE),
        MedalEntity("cornerstone", 3, "基石刻痕", "同一动作在连续 2 个自然月均有负重正式组记录。", MedalRule.WEIGHTED_EXERCISE_MONTHS, 2, MedalEmblem.STONE),
        MedalEntity("ten_sessions", 4, "十炼", "累计完成 10 次力量训练。", MedalRule.STRENGTH_SESSION_COUNT, 10, MedalEmblem.DECAGON),
        MedalEntity("fifty_sessions", 5, "百炼之躯", "累计完成 50 次力量训练。", MedalRule.STRENGTH_SESSION_COUNT, 50, MedalEmblem.CROWN),
        MedalEntity("tonnage_5t", 6, "五吨铁幕", "单次训练的正式组总负荷达到 5,000 kg。", MedalRule.SESSION_TONNAGE, 5000, MedalEmblem.STONE),
        MedalEntity("bench_66", 7, "六十六推", "单次训练累计完成 66 次杠铃平板卧推。", MedalRule.BENCH_REPS, 66, MedalEmblem.FRACTURE),
        MedalEntity("squat_66", 8, "六十六蹲", "单次训练累计完成 66 次杠铃深蹲。", MedalRule.SQUAT_REPS, 66, MedalEmblem.STONE),
        MedalEntity("deadlift_66", 9, "六十六拉", "单次训练累计完成 66 次硬拉。", MedalRule.DEADLIFT_REPS, 66, MedalEmblem.ARCH),
        MedalEntity("court_ready", 10, "球场先觉", "累计完成 5 次 SHRed 篮球防伤热身。", MedalRule.SHRED_COMPLETIONS, 5, MedalEmblem.COMPASS),
        MedalEntity("two_courts", 11, "球场双栖", "同周完成力量训练与球局，且复盘恢复顺畅。", MedalRule.STRENGTH_AND_BASKETBALL_WEEK, 1, MedalEmblem.COURT),
        MedalEntity("adaptation", 12, "应变自如", "使用器械替换顺利完成整次训练。", MedalRule.SWAP_COMPLETION, 1, MedalEmblem.SWITCH),
        MedalEntity("court_obsessed", 13, "痴迷球场", "连续 7 天没有力量训练，期间有投篮、热身或球局记录。", MedalRule.COURT_ONLY_STREAK, 7, MedalEmblem.COURT),
        MedalEntity("weekly_rhythm", 14, "周律", "单周完成启用计划的全部预定力量日。", MedalRule.FULL_PLAN_WEEK, 1, MedalEmblem.GRID),
        MedalEntity("protein_streak", 15, "蛋白守恒", "连续 5 天蛋白摄入落入目标区间。", MedalRule.PROTEIN_STREAK, 5, MedalEmblem.RINGS),
        MedalEntity("reflection", 16, "静思录", "连续 4 周完成周记录与复盘。", MedalRule.WEEKLY_REVIEW_STREAK, 4, MedalEmblem.SPIRAL),
        MedalEntity("architect", 17, "秩序建筑师", "首次自主创建或深度定制训练计划或动作。", MedalRule.CUSTOM_PLAN_OR_EXERCISE, 1, MedalEmblem.ARCH),
        MedalEntity("night_owl", 18, "夜行铁匠", "当地时间 21:00 起完成 1 次力量训练。", MedalRule.LATE_TRAINING, 21, MedalEmblem.CROWN),
        MedalEntity("rust_warning", 19, "生锈警告", "连续 7 天未完成力量训练。", MedalRule.STRENGTH_INACTIVITY, 7, MedalEmblem.FRACTURE),
        MedalEntity("missing_person", 20, "失踪人口", "连续 14 天未完成力量训练与防伤热身。", MedalRule.FULL_INACTIVITY, 14, MedalEmblem.STONE),
        MedalEntity("back_from_dust", 21, "破灰归来", "间隔至少 7 个无力量训练日后，完成一次力量训练。", MedalRule.TRAINING_RETURN, 7, MedalEmblem.DOT),
    )

    val rewards = listOf(
        RewardItemEntity("special_drink", "特调饮品", 60),
        RewardItemEntity("movie_and_meal", "电影与自由餐", 120),
        RewardItemEntity("training_accessory", "训练小物", 240),
        RewardItemEntity("shoes_or_trip", "实战球鞋或短途出游", 500),
    )
}
