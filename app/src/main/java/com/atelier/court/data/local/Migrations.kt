package com.atelier.court.data.local

import androidx.room.migration.Migration
import com.atelier.court.data.seed.ProgressSeeds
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

internal val migrate5To6 = object : Migration(5, 6) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE protein_config ADD COLUMN scoopPowderGrams REAL NOT NULL DEFAULT 30.0")
        db.execSQL("ALTER TABLE protein_config ADD COLUMN scoopProteinGrams REAL NOT NULL DEFAULT 22.5")
        db.execSQL("ALTER TABLE medal_unlocks ADD COLUMN pendingPresentation INTEGER NOT NULL DEFAULT 0")
        // Reassign exhibit numbers without changing the foreign keys of any unlocks.
        var next = db.query("SELECT COALESCE(MAX(archiveNumber),21) FROM medals").use {
            if (it.moveToFirst()) maxOf(21, it.getInt(0)) + 1 else 22
        }
        val seeds = ProgressSeeds.medals
        val ids = seeds.mapTo(mutableSetOf()) { it.id }
        val rows = db.query("SELECT id, archiveNumber FROM medals ORDER BY archiveNumber").use { cursor ->
            buildList { while (cursor.moveToNext()) add(cursor.getString(0) to cursor.getInt(1)) }
        }
        for ((id, number) in rows) {
            if (number in 1..seeds.size || id in ids) db.execSQL(
                "UPDATE medals SET archiveNumber = ? WHERE id = ?", arrayOf(next++, id))
        }
        for (medal in seeds) {
            db.execSQL("INSERT OR IGNORE INTO medals (id, archiveNumber, name, description, rule, threshold, emblem, isBuiltIn, isArchived) VALUES (?, ?, ?, ?, ?, ?, ?, 1, 0)",
                arrayOf(medal.id, medal.archiveNumber, medal.name, medal.description, medal.rule.name, medal.threshold, medal.emblem.name))
            db.execSQL("UPDATE medals SET archiveNumber = ?, name = ?, description = ?, rule = ?, threshold = ?, emblem = ? WHERE id = ?",
                arrayOf(medal.archiveNumber, medal.name, medal.description, medal.rule.name, medal.threshold, medal.emblem.name, medal.id))
        }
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
