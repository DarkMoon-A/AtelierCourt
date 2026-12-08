package com.atelier.court.ui

import android.Manifest
import android.app.TimePickerDialog
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.atelier.court.data.local.ProteinConfigEntity
import com.atelier.court.data.local.ProteinSlot
import com.atelier.court.data.seed.ProgressSeeds
import com.atelier.court.domain.FoodCatalog
import com.atelier.court.domain.FoodPortion
import com.atelier.court.domain.ProteinScoop
import com.atelier.court.domain.grams
import com.atelier.court.ui.components.*
import com.atelier.court.ui.theme.AtelierTheme
import java.util.Locale

@Composable
internal fun NutritionScreen(vm: Phase5ViewModel) {
    val stored by vm.config.collectAsStateWithLifecycle()
    val config = stored ?: ProgressSeeds.protein
    val meals by vm.meals.collectAsStateWithLifecycle()
    val loggedSlots = meals.filter { it.foodId == null }.mapTo(mutableSetOf()) { it.slot }
    val water = meals.filter { it.waterMl > 0 }
    val foodLogs = meals.filter { it.foodId != null }.asReversed()
    var half by rememberSaveable { mutableStateOf(false) }
    var settings by rememberSaveable { mutableStateOf(false) }
    val colors = AtelierTheme.colors
    val type = AtelierTheme.typography
    val scoop = ProteinScoop(config.scoopPowderGrams, config.scoopProteinGrams)
    val foods = FoodCatalog.foods.map { FoodCatalog.portion(it, scoop, half) }.chunked(2)
    val slotGrams = config.meals.associate { it.slot to it.targetGrams }

    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.weight(1f)) { PageTitle("补给") }
                AtelierSecondaryButton({ settings = true }) { Text("补给设置") }
            }
        }
        item {
            GalleryPaperCard(Modifier.fillMaxWidth()) {
                SectionEyebrow("DAILY PROTEIN")
                ProteinTrackingBar(loggedSlots, { slot ->
                    val meal = config.meals.first { it.slot == slot }
                    vm.toggleMeal(slot, meal.example)
                }, slotGrams = slotGrams, targetMinGrams = config.targetMinGrams, targetMaxGrams = config.targetMaxGrams,
                    totalOverride = meals.sumOf { it.grams })
                Text("食物记录参考 · 碳水 ${grams(meals.sumOf { it.carbsGrams })} g · ${meals.sumOf { it.kcal.toLong() }} kcal",
                    color = colors.secondaryInk, style = type.label)
                Text("饮水 ${water.size} 杯 · ${water.sumOf { it.waterMl.toLong() }} ml", style = type.label)
                Text(config.guidance)
            }
        }
        items(config.meals.size, key = { config.meals[it].slot.name }) { index ->
            val meal = config.meals[index]
            val label = when (meal.slot) {
                ProteinSlot.BREAKFAST -> "早餐"
                ProteinSlot.LUNCH -> "午餐"
                ProteinSlot.SNACK -> "下午加餐"
                ProteinSlot.DINNER -> "晚餐"
            }
            val logged = meals.firstOrNull { it.foodId == null && it.slot == meal.slot }
            val options = listOf(meal.example) + meal.alternatives
            var choice by rememberSaveable(meal.slot) { mutableStateOf(0) }
            val chosen = options[choice.coerceIn(options.indices)]
            GalleryPaperCard(Modifier.fillMaxWidth()) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(label, Modifier.weight(1f), style = type.heading)
                    Text("${meal.targetGrams} g", style = type.number)
                }
                if (meal.slot == ProteinSlot.SNACK) Text("15:30–17:00", style = type.label, color = colors.secondaryInk)
                Text(logged?.note ?: chosen)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    AtelierSecondaryButton({ vm.toggleMeal(meal.slot, chosen) }) { Text(if (logged != null) "已记录 · 撤回" else "记录本餐") }
                    if (options.size > 1 && logged == null) TextButton({ choice = (choice + 1) % options.size }) { Text("换一组") }
                }
            }
        }
        item {
            Text("食物快速记录", style = type.editorialHeading)
            Text("份量与营养为参考值。同一份食物可选食物记录或时段打卡。", style = type.label, color = colors.secondaryInk)
            LineTabs(listOf(true, false), half, { half = it }, { if (it) "蛋白粉 · 半勺 0.5×" else "蛋白粉 · 整勺 1×" })
        }
        items(foods.size) { index ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                for (food in foods[index]) FoodCard(food, Modifier.weight(1f)) { vm.addFood(food.id, half) }
            }
        }
        if (foodLogs.isNotEmpty()) item { Text("今日食物记录", style = type.heading) }
        items(foodLogs.size, key = { foodLogs[it].entryId ?: "food-$it" }) { index ->
            val row = foodLogs[index]
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(row.note, Modifier.weight(1f), style = type.body)
                row.entryId?.let { id -> TextButton({ vm.removeFood(id) }) { Text("撤回") } }
            }
        }
    }
    if (settings) NutritionSettings(config, close = { settings = false },
        save = { min, max, powder, protein, enabled, minute ->
            vm.saveNutrition(min, max, powder, protein, enabled, minute)
            settings = false
        })
}

@Composable
private fun FoodCard(food: FoodPortion, modifier: Modifier, add: () -> Unit) {
    val type = AtelierTheme.typography
    GalleryPaperCard(modifier) {
        Box(Modifier.fillMaxWidth().height(92.dp), contentAlignment = Alignment.Center) {
            CourtAssetImage(food.asset, Modifier.fillMaxSize())
        }
        Text(food.name, style = type.label)
        Text(food.portion, style = type.label)
        if (food.waterMl == 0) {
            Text("蛋白 ${grams(food.protein)} g · 碳水 ${grams(food.carbs)} g", style = type.label)
            Text("脂肪 ${grams(food.fat)} g · ${food.kcal} kcal", style = type.label)
        }
        TextButton(add, Modifier.heightIn(min = 48.dp).fillMaxWidth(), contentPadding = PaddingValues(horizontal = 4.dp)) {
            Text("添加一份")
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun NutritionSettings(config: ProteinConfigEntity, close: () -> Unit,
    save: (Int, Int, Double, Double, Boolean, Int) -> Unit) {
    var min by rememberSaveable { mutableStateOf(config.targetMinGrams.toString()) }
    var max by rememberSaveable { mutableStateOf(config.targetMaxGrams.toString()) }
    var powder by rememberSaveable { mutableStateOf(grams(config.scoopPowderGrams)) }
    var protein by rememberSaveable { mutableStateOf(grams(config.scoopProteinGrams)) }
    var enabled by rememberSaveable { mutableStateOf(config.snackReminderEnabled) }
    var minute by rememberSaveable { mutableIntStateOf(config.snackReminderMinute ?: 930) }
    var error by rememberSaveable { mutableStateOf<String?>(null) }
    val context = LocalContext.current
    val palette = AtelierTheme.colors
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        enabled = granted
        if (!granted) error = "通知权限尚未开启，已保留关闭状态。"
    }
    ModalBottomSheet(close, containerColor = palette.paper, tonalElevation = 0.dp,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).imePadding().padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)) {
            PageTitle("补给设置")
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                GalleryField("目标下限 (g)", min, { min = it }, Modifier.weight(1f), keyboardType = KeyboardType.Number)
                GalleryField("目标上限 (g)", max, { max = it }, Modifier.weight(1f), keyboardType = KeyboardType.Number)
            }
            GalleryField("每勺粉重 (g)", powder, { powder = it }, keyboardType = KeyboardType.Decimal)
            GalleryField("每勺蛋白质 (g)", protein, { protein = it }, keyboardType = KeyboardType.Decimal)
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("下午加餐提醒", Modifier.weight(1f))
                Switch(enabled, { next ->
                    error = null
                    if (next && Build.VERSION.SDK_INT >= 33 &&
                        context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                        permission.launch(Manifest.permission.POST_NOTIFICATIONS)
                    } else enabled = next
                })
            }
            AtelierSecondaryButton({
                TimePickerDialog(context, { _, hour, minutes -> minute = hour * 60 + minutes },
                    minute / 60, minute % 60, true).show()
            }) { Text(String.format(Locale.ROOT, "提醒时间 · %02d:%02d", minute / 60, minute % 60)) }
            error?.let { Text(it, color = palette.ochre) }
            AtelierPrimaryButton({
                val lo = min.toIntOrNull()
                val hi = max.toIntOrNull()
                val scoopGrams = powder.replace(',', '.').toDoubleOrNull()
                val proteinGrams = protein.replace(',', '.').toDoubleOrNull()
                if (lo == null || hi == null || lo !in 1..hi || hi > 1000) error = "请输入合理的目标上下限。"
                else if (scoopGrams == null || proteinGrams == null ||
                    runCatching { ProteinScoop(scoopGrams, proteinGrams) }.isFailure) {
                    error = "粉重须大于零，蛋白克数应介于零与粉重之间。"
                } else save(lo, hi, scoopGrams, proteinGrams, enabled, minute)
            }, Modifier.fillMaxWidth()) { Text("保存设置") }
        }
    }
}
