package com.atelier.court.data.local

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

internal val migrate3To4 = object : Migration(3, 4) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE workout_sessions ADD COLUMN lastUpdatedAt INTEGER NOT NULL DEFAULT 0")
        db.execSQL("UPDATE workout_sessions SET lastUpdatedAt = COALESCE(finishedAtEpochMs, startedAtEpochMs)")
        db.execSQL("ALTER TABLE plan_day_exercises ADD COLUMN volumeBaselineSets INTEGER")
        db.execSQL("ALTER TABLE set_logs ADD COLUMN instructionSnapshot TEXT NOT NULL DEFAULT ''")
        db.execSQL("ALTER TABLE set_logs ADD COLUMN allowDiscomfortSkip INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE set_logs ADD COLUMN isSkipped INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE set_logs ADD COLUMN planDayExerciseIdSnapshot TEXT")
        db.execSQL("ALTER TABLE set_logs ADD COLUMN lastEditedAt INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE reward_redemptions ADD COLUMN requestId TEXT")
        db.execSQL("CREATE UNIQUE INDEX index_reward_redemptions_requestId ON reward_redemptions(requestId)")
    }
}

internal val migrate4To5 = object : Migration(4, 5) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE exercises ADD COLUMN primaryMuscles TEXT NOT NULL DEFAULT '[]'")
        db.execSQL("ALTER TABLE exercises ADD COLUMN secondaryMuscles TEXT NOT NULL DEFAULT '[]'")
        db.execSQL("ALTER TABLE exercises ADD COLUMN unilateral INTEGER")
        db.execSQL("ALTER TABLE exercises ADD COLUMN corrections TEXT NOT NULL DEFAULT ''")
    }
}
