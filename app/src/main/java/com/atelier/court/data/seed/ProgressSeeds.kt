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
        MedalEntity("weekly_rhythm", 3, "周律", "单周完成启用计划的全部预定力量日。", MedalRule.FULL_PLAN_WEEK, 1, MedalEmblem.GRID),
        MedalEntity("protein_streak", 4, "蛋白守恒", "连续 5 天蛋白摄入落入目标区间。", MedalRule.PROTEIN_STREAK, 5, MedalEmblem.RINGS),
        MedalEntity("court_ready", 5, "球场先觉", "累计完成 5 次 SHRed 篮球防伤热身。", MedalRule.SHRED_COMPLETIONS, 5, MedalEmblem.COMPASS),
        MedalEntity("adaptation", 6, "应变自如", "使用器械替换顺利完成训练。", MedalRule.SWAP_COMPLETION, 1, MedalEmblem.SWITCH),
        MedalEntity("cornerstone", 7, "基石刻痕", "基准动作连续 2 个月稳步提升。", MedalRule.BENCHMARK_MONTHS, 2, MedalEmblem.STONE),
        MedalEntity("two_courts", 8, "球场双栖", "同周完成力量与球局且复盘恢复顺畅。", MedalRule.STRENGTH_AND_BASKETBALL_WEEK, 1, MedalEmblem.COURT),
        MedalEntity("reflection", 9, "静思录", "连续 4 周完成周记录与复盘。", MedalRule.WEEKLY_REVIEW_STREAK, 4, MedalEmblem.SPIRAL),
        MedalEntity("ten_sessions", 10, "十炼", "累计完成 10 次力量训练。", MedalRule.STRENGTH_SESSION_COUNT, 10, MedalEmblem.DECAGON),
        MedalEntity("architect", 11, "秩序建筑师", "首次自主创建或深度定制计划或动作。", MedalRule.CUSTOM_PLAN_OR_EXERCISE, 1, MedalEmblem.ARCH),
        MedalEntity("fifty_sessions", 12, "百炼之躯", "累计完成 50 次力量训练。", MedalRule.STRENGTH_SESSION_COUNT, 50, MedalEmblem.CROWN),
    )

    val rewards = listOf(
        RewardItemEntity("special_drink", "特调饮品", 60),
        RewardItemEntity("movie_and_meal", "电影与自由餐", 120),
        RewardItemEntity("training_accessory", "训练小物", 240),
        RewardItemEntity("shoes_or_trip", "实战球鞋或短途出游", 500),
    )
}
