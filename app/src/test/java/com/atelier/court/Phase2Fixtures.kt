package com.atelier.court

import com.atelier.court.data.local.*
import java.time.LocalDate

internal val trainingDate: LocalDate = LocalDate.of(2026, 12, 7)
internal val repTarget = ExerciseTarget(3, 8, 12, restMinSeconds = 120)

internal fun workout(
    id: String,
    date: LocalDate = trainingDate,
    dayId: String = "day_b",
    status: WorkoutStatus = WorkoutStatus.COMPLETED,
) = WorkoutSessionEntity(id, "built_in_three_day_split", dayId, "训练计划", "训练日", date,
    date.toEpochDay() * 86_400_000, status = status)

internal fun set(
    sessionId: String,
    number: Int = 1,
    exerciseId: String = "chest_supported_row",
    target: ExerciseTarget = repTarget,
    weight: Double? = 40.0,
    reps: Int? = 8,
    rir: Int? = 2,
    type: SetType = SetType.WORKING,
    side: SetSide = SetSide.BOTH,
    checked: Boolean = true,
) = SetLogEntity("$sessionId:$exerciseId:$number:$type:$side", sessionId, exerciseId, "胸托划船", target,
    1, number, side, weightKg = weight, reps = reps, rirValue = rir,
    setType = type, completedAtEpochMs = 1000L.takeIf { checked })
