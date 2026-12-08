package com.atelier.court

import com.atelier.court.data.BackupCodec
import com.atelier.court.data.local.ProteinDailyLogEntity
import com.atelier.court.data.local.ProteinSlot
import com.atelier.court.data.seed.ProgressSeeds
import com.atelier.court.domain.*
import org.junit.Assert.*
import org.junit.Test

class Phase5NutritionTest {
    private val powder = FoodCatalog.foods.single { it.id == "protein_shake" }

    @Test fun scoopDefaultsAndCustomFractionsUseTheLabelAmounts() {
        val standard = ProteinScoop()
        assertEquals(30.0, standard.powderGrams, 0.0)
        assertEquals(22.5, FoodCatalog.portion(powder, standard, false).protein, 0.0)
        assertEquals(11.25, FoodCatalog.portion(powder, standard, true).protein, 0.0)
        val custom = ProteinScoop(40.0, 28.0)
        assertEquals("半勺 · 20 g", FoodCatalog.portion(powder, custom, true).portion)
        assertEquals(14.0, FoodCatalog.portion(powder, custom, true).protein, 0.0)
        assertEquals(28.0, FoodCatalog.portion(powder, custom, false).protein, 0.0)
        assertThrows(IllegalArgumentException::class.java) { ProteinScoop(30.0, 31.0) }
    }

    @Test fun galleryShipsAllTenAssetsAndWaterCountsSeparately() {
        assertEquals(10, FoodCatalog.foods.map { it.asset }.distinct().size)
        FoodCatalog.foods.forEach { assertTrue(it.asset, phase5Asset(it.asset).length() > 0) }
        val water = FoodCatalog.foods.single { it.id == "water" }.record(ProteinSlot.SNACK, "one")
        assertEquals(250, water.waterMl)
        assertEquals(0.0, water.grams, 0.0)
        assertEquals(0, water.kcal)
    }

    @Test fun backupPreservesCustomScoopAndLoggedPortionSnapshot() {
        val serving = FoodCatalog.portion(powder, ProteinScoop(40.0, 28.0), true).record(ProteinSlot.SNACK, "one")
        val snapshot = BackupSnapshot(
            BACKUP_VERSION, emptyList(), emptyList(), emptyList(), emptyList(), emptyList(), emptyList(), emptyList(), emptyList(),
            proteinConfig = listOf(ProgressSeeds.protein.copy(scoopPowderGrams = 40.0, scoopProteinGrams = 28.0)),
            proteinDailyLogs = listOf(ProteinDailyLogEntity(trainingDate, listOf(serving), 110, 125)),
            basketballWarmups = emptyList(), weeklyReviews = emptyList(), monthlyReviews = emptyList(), medals = emptyList(),
            medalUnlocks = emptyList(), sparkLedger = emptyList(), rewardItems = emptyList(), rewardRedemptions = emptyList(),
        )
        for (format in BackupFormat.entries) assertEquals(snapshot, BackupCodec.decode(BackupCodec.encode(snapshot, format), format))
    }
}
