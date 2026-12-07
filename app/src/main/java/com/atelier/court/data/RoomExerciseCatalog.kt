package com.atelier.court.data

import androidx.room.withTransaction
import com.atelier.court.data.local.*
import com.atelier.court.domain.ExerciseCatalog
import com.atelier.court.domain.ExerciseEditorValidation
import com.atelier.court.domain.TrainingCatalog
import java.util.UUID
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext

internal class RoomExerciseCatalog @Inject constructor(
    private val db: AtelierCourtDatabase,
    private val catalog: TrainingCatalog,
) : ExerciseCatalog {
    override fun observeExercises() = db.exercises().observeActive().flowOn(Dispatchers.IO)
    override fun observeMedia(exerciseId: String) = db.exerciseMedia().observeForExercise(exerciseId).flowOn(Dispatchers.IO)
    override fun observeYouTubeReferences() = db.exerciseMedia().observeYouTubeReferences().flowOn(Dispatchers.IO)
    override fun observePlanGuidance(exerciseId: String) =
        db.planDayExercises().observeGuidance(exerciseId).flowOn(Dispatchers.IO)

    override suspend fun save(exercise: ExerciseEntity, media: List<ExerciseMediaEntity>): ExerciseEntity = write {
        val result = ExerciseEditorValidation.validate(exercise, media)
        require(result == null) { requireNotNull(result) }
        val previous = exercise.id.takeIf(String::isNotBlank)?.let { active(it) }
        val saved = exercise.copy(
            id = previous?.id ?: UUID.randomUUID().toString(),
            name = exercise.name.trim(),
            cue = exercise.cue.trim(),
            corrections = exercise.corrections.trim(),
            isCustom = previous?.isCustom ?: true,
            isFavorite = previous?.isFavorite ?: false,
            isArchived = false,
        )
        val existing = db.exerciseMedia().listForExercise(saved.id).associateBy { it.id }
        require(media.all { it.id.isBlank() || it.id in existing }) { "媒体已变更，请重新打开编辑。" }
        db.exercises().upsert(saved)
        val retained = media.mapTo(mutableSetOf()) { it.id }
        for (id in existing.keys - retained) db.exerciseMedia().remove(id)
        db.exerciseMedia().upsertAll(media.map {
            it.copy(id = it.id.ifBlank { UUID.randomUUID().toString() }, exerciseId = saved.id)
        })
        saved
    }

    override suspend fun toggleFavorite(exerciseId: String) = write {
        val exercise = active(exerciseId)
        db.exercises().setFavorite(exerciseId, !exercise.isFavorite)
        Unit
    }

    override suspend fun archive(exerciseId: String) = write {
        active(exerciseId)
        db.exercises().archive(exerciseId)
        Unit
    }

    private suspend fun active(id: String) = requireNotNull(db.exercises().findById(id)?.takeUnless { it.isArchived }) {
        "该动作已归档。"
    }

    private suspend fun <T> write(block: suspend () -> T): T = withContext(Dispatchers.IO) {
        catalog.prepare()
        db.withTransaction { block() }
    }
}
