package com.atelier.court.ui.components.atlas

import android.content.Context
import com.atelier.court.data.local.ExerciseEntity
import com.atelier.court.ui.components.AnatomicalView
import com.atelier.court.ui.components.AnatomicalView.ANTERIOR
import com.atelier.court.ui.components.AnatomicalView.POSTERIOR
import com.atelier.court.ui.components.MuscleHighlightSpec
import com.atelier.court.ui.components.MuscleRegion
import com.atelier.court.ui.components.MuscleRegion.*
import com.atelier.court.ui.components.MuscleRegionMapper
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.IOException
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json

enum class AtlasView(val label: String, val sides: List<AnatomicalView>) {
    BOTH("双视图", listOf(ANTERIOR, POSTERIOR)),
    FRONT("正面", listOf(ANTERIOR)),
    BACK("背面", listOf(POSTERIOR)),
}

data class AtlasLayer(val view: AnatomicalView, val path: String, val isProxy: Boolean = false)

object MuscleAtlasAssetCatalog {
    const val mappingPath = "muscle_atlas/exercise_muscle_map.json"
    val regions = MuscleRegion.entries.filterNot { it in setOf(ABDUCTORS, ADDUCTORS, NECK) }
    private val front = setOf(PECTORALS, ANTERIOR_DELTOIDS, LATERAL_DELTOIDS, BICEPS, FOREARMS,
        RECTUS_ABDOMINIS, OBLIQUES, QUADRICEPS, TIBIALIS_ANTERIOR)
    private val byAssetKey = MuscleRegion.entries.associateBy(::assetKey)
    private val json = Json { ignoreUnknownKeys = true }

    fun assetKey(region: MuscleRegion): String = region.name.lowercase(Locale.ROOT)

    fun label(region: MuscleRegion): String = when (region) {
        PECTORALS -> "胸大肌"
        ANTERIOR_DELTOIDS -> "三角肌前束"
        LATERAL_DELTOIDS -> "三角肌中束"
        BICEPS -> "肱二头肌"
        FOREARMS -> "前臂肌群"
        RECTUS_ABDOMINIS -> "腹直肌"
        OBLIQUES -> "腹斜肌"
        QUADRICEPS -> "股四头肌"
        TIBIALIS_ANTERIOR -> "胫骨前肌"
        UPPER_BACK -> "上背及斜方肌"
        LATISSIMUS -> "背阔肌"
        POSTERIOR_DELTOIDS -> "三角肌后束"
        TRICEPS -> "肱三头肌"
        LOWER_BACK -> "下背及竖脊肌"
        GLUTES -> "臀肌"
        HAMSTRINGS -> "腘绳肌"
        CALVES -> "小腿后侧"
        ADDUCTORS -> "内收肌"
        ABDUCTORS -> "外展肌"
        NECK -> "颈部"
    }

    fun base(view: AnatomicalView): String = when (view) {
        ANTERIOR -> "muscle_atlas/front/anterior_base.webp"
        POSTERIOR -> "muscle_atlas/back/posterior_base.webp"
    }

    fun layer(region: MuscleRegion): AtlasLayer {
        val assetRegion = when (region) {
            ABDUCTORS -> GLUTES
            ADDUCTORS -> QUADRICEPS
            NECK -> UPPER_BACK
            else -> region
        }
        val view = if (assetRegion in front) ANTERIOR else POSTERIOR
        val directory = if (view == ANTERIOR) "front" else "back"
        return AtlasLayer(view, "muscle_atlas/$directory/${assetKey(assetRegion)}.webp", region != assetRegion)
    }

    fun resolvePreferredView(highlights: MuscleHighlightSpec): AtlasView {
        val views = (highlights.primary + highlights.secondary).map { layer(it).view }.toSet()
        return when (views.singleOrNull()) {
            ANTERIOR -> AtlasView.FRONT
            POSTERIOR -> AtlasView.BACK
            null -> AtlasView.BOTH
        }
    }

    fun highlights(exercise: ExerciseEntity, mapped: Map<String, MuscleHighlightSpec>): MuscleHighlightSpec {
        if (exercise.primaryMuscles.isEmpty() && exercise.secondaryMuscles.isEmpty()) {
            return mapped[exercise.id] ?: MuscleRegionMapper.fromLabels(exercise.muscles)
        }
        val primary = exercise.primaryMuscles.flatMap(::resolveRegion).toSet()
        val secondary = exercise.secondaryMuscles.flatMap(::resolveRegion).toSet() - primary
        return MuscleHighlightSpec(primary, secondary)
    }

    fun parse(source: String): Map<String, MuscleHighlightSpec> {
        val document = json.decodeFromString<AtlasDocument>(source)
        require(document.schemaVersion == 1)
        require(document.exercises.map { it.id }.distinct().size == document.exercises.size)
        return document.exercises.associate { entry ->
            val primary = entry.primary.map(byAssetKey::getValue).toSet()
            val secondary = entry.secondary.map(byAssetKey::getValue).toSet() - primary
            entry.id to MuscleHighlightSpec(primary, secondary)
        }
    }

    private fun resolveRegion(value: String): Set<MuscleRegion> =
        byAssetKey[value]?.let(::setOf) ?: MuscleRegionMapper.regionsFor(value)

    @Serializable
    private data class AtlasDocument(val schemaVersion: Int, val exercises: List<AtlasExercise>)

    @Serializable
    private data class AtlasExercise(val id: String, val primary: List<String>, val secondary: List<String>)
}

@Singleton
class MuscleAtlasAssetSource @Inject constructor(@ApplicationContext private val context: Context) {
    private val mutex = Mutex()
    private var cached: Map<String, MuscleHighlightSpec>? = null

    suspend fun load(): Map<String, MuscleHighlightSpec> = withContext(Dispatchers.IO) {
        mutex.withLock {
            cached ?: read().also { cached = it }
        }
    }

    private fun read(): Map<String, MuscleHighlightSpec> = try {
        context.assets.open(MuscleAtlasAssetCatalog.mappingPath).bufferedReader(Charsets.UTF_8).use {
            MuscleAtlasAssetCatalog.parse(it.readText())
        }
    } catch (_: IOException) {
        emptyMap()
    } catch (_: SerializationException) {
        emptyMap()
    } catch (_: NoSuchElementException) {
        emptyMap()
    } catch (_: IllegalArgumentException) {
        emptyMap()
    }
}

internal fun mergeHighlights(highlights: Iterable<MuscleHighlightSpec>): MuscleHighlightSpec {
    val primary = highlights.flatMap { it.primary }.toSet()
    return MuscleHighlightSpec(primary, highlights.flatMap { it.secondary }.toSet() - primary)
}
