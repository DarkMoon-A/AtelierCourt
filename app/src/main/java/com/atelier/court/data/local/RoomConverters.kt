package com.atelier.court.data.local

import androidx.room.TypeConverter
import java.time.LocalDate
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

class RoomConverters {
    @TypeConverter fun dateToEpochDay(value: LocalDate?): Long? = value?.toEpochDay()
    @TypeConverter fun epochDayToDate(value: Long?): LocalDate? = value?.let(LocalDate::ofEpochDay)

    @TypeConverter fun stringsToJson(value: List<String>): String = json.encodeToString(value)
    @TypeConverter fun jsonToStrings(value: String): List<String> = json.decodeFromString(value)

    @TypeConverter fun phasesToJson(value: List<DemoPhaseSegment>): String = json.encodeToString(value)
    @TypeConverter fun jsonToPhases(value: String): List<DemoPhaseSegment> = json.decodeFromString(value)

    @TypeConverter fun chaptersToJson(value: List<VideoChapter>): String = json.encodeToString(value)
    @TypeConverter fun jsonToChapters(value: String): List<VideoChapter> = json.decodeFromString(value)

    @TypeConverter fun warmupsToJson(value: List<WarmupPrescription>): String = json.encodeToString(value)
    @TypeConverter fun jsonToWarmups(value: String): List<WarmupPrescription> = json.decodeFromString(value)

    @TypeConverter fun targetToJson(value: ExerciseTarget?): String? =
        value?.let { json.encodeToString(it) }

    @TypeConverter fun jsonToTarget(value: String?): ExerciseTarget? =
        value?.let { json.decodeFromString<ExerciseTarget>(it) }

    @TypeConverter fun proteinMealsToJson(value: List<ProteinMeal>): String = json.encodeToString(value)
    @TypeConverter fun jsonToProteinMeals(value: String): List<ProteinMeal> = json.decodeFromString(value)

    @TypeConverter fun loggedMealsToJson(value: List<LoggedProteinMeal>): String = json.encodeToString(value)
    @TypeConverter fun jsonToLoggedMeals(value: String): List<LoggedProteinMeal> = json.decodeFromString(value)

    private companion object {
        val json = Json { ignoreUnknownKeys = true }
    }
}
