package com.atelier.court

import com.atelier.court.data.local.Equipment
import com.atelier.court.data.local.ExerciseEntity
import com.atelier.court.data.seed.CourtSeeds
import com.atelier.court.data.seed.StrengthSeeds
import com.atelier.court.ui.components.AnatomicalView
import com.atelier.court.ui.components.MuscleHighlightSpec
import com.atelier.court.ui.components.MuscleRegion
import com.atelier.court.ui.components.MuscleRegion.*
import com.atelier.court.ui.components.atlas.AtlasView
import com.atelier.court.ui.components.atlas.MuscleAtlasAssetCatalog as Atlas
import java.io.File
import org.junit.Assert.*
import org.junit.Test

class MuscleAtlasCatalogTest {
    private val assets = listOf(File("src/main/assets"), File("app/src/main/assets"))
        .first { it.resolve(Atlas.mappingPath).isFile }

    @Test fun allSeventeenLayersAndBothBasesResolveOnDisk() {
        val layers = Atlas.regions.associateWith(Atlas::layer)
        assertEquals(17, layers.size)
        assertEquals(17, layers.values.map { it.path }.toSet().size)
        assertEquals(9, layers.values.count { it.view == AnatomicalView.ANTERIOR })
        assertEquals(8, layers.values.count { it.view == AnatomicalView.POSTERIOR })
        for ((region, layer) in layers) {
            assertFalse(layer.isProxy)
            val directory = if (layer.view == AnatomicalView.ANTERIOR) "front" else "back"
            assertEquals("muscle_atlas/$directory/${Atlas.assetKey(region)}.webp", layer.path)
            assertTrue(assets.resolve(layer.path).isFile)
        }
        assertTrue(AnatomicalView.entries.all { assets.resolve(Atlas.base(it)).isFile })
    }

    @Test fun proxiesRenderOnTheSideOfTheirActualAsset() {
        for ((proxy, target) in listOf(ABDUCTORS to GLUTES, ADDUCTORS to QUADRICEPS, NECK to UPPER_BACK)) {
            val layer = Atlas.layer(proxy)
            assertTrue(layer.isProxy)
            assertEquals(Atlas.layer(target), layer.copy(isProxy = false))
        }
        assertEquals(20, MuscleRegion.entries.size)
        assertEquals(AtlasView.FRONT, Atlas.resolvePreferredView(MuscleHighlightSpec(setOf(LATERAL_DELTOIDS), setOf(FOREARMS))))
        assertEquals(AtlasView.BACK, Atlas.resolvePreferredView(MuscleHighlightSpec(setOf(NECK), setOf(HAMSTRINGS))))
        assertEquals(AtlasView.BOTH, Atlas.resolvePreferredView(MuscleHighlightSpec(setOf(GLUTES), setOf(QUADRICEPS))))
        assertEquals(AtlasView.BOTH, Atlas.resolvePreferredView(MuscleHighlightSpec(emptySet(), emptySet())))
    }

    @Test fun parsesAllSeedIdsAndSupportsExplicitEditsAndLegacyLabels() {
        val mapped = Atlas.parse(assets.resolve(Atlas.mappingPath).readText(Charsets.UTF_8))
        val seeds = StrengthSeeds.exercises + CourtSeeds.warmup + CourtSeeds.shooting
        assertEquals(seeds.size, mapped.size)
        assertEquals(seeds.map { it.id }.toSet(), mapped.keys)
        assertEquals(setOf(QUADRICEPS, GLUTES), mapped.getValue("leg_press").primary)
        val seed = seeds.first { it.id == "leg_press" }
        assertEquals(mapped[seed.id], Atlas.highlights(seed.copy(muscles = listOf("胸大肌")), mapped))
        assertEquals(MuscleHighlightSpec(setOf(TRICEPS), setOf(BICEPS)), Atlas.highlights(
            seed.copy(primaryMuscles = listOf("triceps"), secondaryMuscles = listOf("biceps", "triceps")), mapped))
        val custom = ExerciseEntity("custom", "自定义", equipment = Equipment.DUMBBELL, cue = "保持稳定",
            muscles = listOf("core", "臀中肌", "core"))
        assertEquals(MuscleHighlightSpec(setOf(RECTUS_ABDOMINIS), setOf(ABDUCTORS)), Atlas.highlights(custom, mapped))
    }
}
