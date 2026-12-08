package com.atelier.court.domain

import com.atelier.court.data.local.LoggedProteinMeal
import com.atelier.court.data.local.ProteinSlot
import kotlin.math.roundToInt

internal data class ProteinScoop(val powderGrams: Double = 30.0, val proteinGrams: Double = 22.5) {
    init {
        require(powderGrams.isFinite() && proteinGrams.isFinite() && powderGrams > 0 &&
            proteinGrams in 0.0..powderGrams) { "每勺粉重须大于零，蛋白量须介于零和粉重之间。" }
    }
}

internal data class FoodPortion(
    val id: String, val name: String, val portion: String, val protein: Double,
    val carbs: Double, val fat: Double, val kcal: Int, val waterMl: Int = 0,
) {
    val asset get() = "foods/food_$id.webp"

    fun record(slot: ProteinSlot, id: String) = LoggedProteinMeal(
        slot, protein, "$name · $portion", foodId = this.id, entryId = id,
        carbsGrams = carbs, fatGrams = fat, kcal = kcal, waterMl = waterMl,
    )
}

internal object FoodCatalog {
    val foods = listOf(
        FoodPortion("milk", "纯牛奶", "250 ml", 8.0, 12.0, 8.0, 152),
        FoodPortion("water", "饮用水", "1 杯 · 250 ml", 0.0, 0.0, 0.0, 0, 250),
        FoodPortion("boiled_eggs", "水煮蛋", "2 枚 · 100 g", 13.0, 1.0, 11.0, 155),
        FoodPortion("protein_shake", "蛋白粉", "1 勺 · 30 g", 22.5, 3.0, 2.0, 120),
        FoodPortion("greek_yogurt", "高蛋白酸奶", "150 g", 15.0, 7.0, 3.0, 115),
        FoodPortion("banana", "香蕉", "1 根 · 120 g", 1.3, 27.0, 0.4, 107),
        FoodPortion("chicken_rice", "香煎鸡胸能量饭", "350 g", 37.0, 62.0, 12.0, 504),
        FoodPortion("beef_bowl", "嫩煎瘦牛肉能量碗", "350 g", 34.0, 54.0, 17.0, 505),
        FoodPortion("salmon_plate", "香煎三文鱼能量盘", "330 g", 32.0, 40.0, 22.0, 486),
        FoodPortion("tofu_shrimp", "豆腐虾仁均衡餐", "350 g", 29.0, 48.0, 14.0, 434),
    )

    fun portion(food: FoodPortion, scoop: ProteinScoop, half: Boolean): FoodPortion {
        if (food.id != "protein_shake") return food
        val fraction = if (half) 0.5 else 1.0
        val powder = scoop.powderGrams * fraction
        val protein = scoop.proteinGrams * fraction
        val other = minOf(powder / 30, (powder - protein) / 5)
        val carbs = food.carbs * other
        val fat = food.fat * other
        return food.copy(portion = "${if (half) "半勺" else "整勺"} · ${grams(powder)} g",
            protein = protein, carbs = carbs, fat = fat, kcal = (4 * (protein + carbs) + 9 * fat).roundToInt())
    }
}

internal fun grams(value: Double) = java.math.BigDecimal.valueOf(value)
    .setScale(2, java.math.RoundingMode.HALF_UP).stripTrailingZeros().toPlainString()
