package com.atelier.court

import android.database.Cursor
import androidx.sqlite.db.SupportSQLiteDatabase
import com.atelier.court.data.BackupCodec
import com.atelier.court.data.BackupMerge
import com.atelier.court.data.local.*
import com.atelier.court.data.seed.CourtSeeds
import com.atelier.court.data.seed.MediaSeeds
import com.atelier.court.data.seed.PlanSeeds
import com.atelier.court.data.seed.ProgressSeeds
import com.atelier.court.data.seed.StrengthSeeds
import com.atelier.court.domain.*
import java.lang.reflect.Proxy
import java.sql.DriverManager
import org.junit.Assert.*
import org.junit.Test

class BackupAndMigrationTest {
    private fun backup(): BackupSnapshot = BackupSnapshot(
        BACKUP_VERSION,
        StrengthSeeds.exercises + CourtSeeds.warmup + CourtSeeds.shooting, MediaSeeds.youtube,
        listOf(PlanSeeds.plan), PlanSeeds.days, PlanSeeds.entries, PlanSeeds.swaps,
        listOf(workout("draft", status = WorkoutStatus.IN_PROGRESS), workout("finished")),
        listOf(set("draft", checked = false).copy(note = "带逗号，英文逗号, 引号 \"与换行\"\r\n第二行",
            instructionSnapshot = "", planDayExerciseIdSnapshot = "day_b_chest_supported_row"),
            set("finished", type = SetType.WARMUP, rir = null)),
        listOf(ProgressSeeds.protein), listOf(ProteinDailyLogEntity(trainingDate, emptyList(), 110, 125)),
        listOf(BasketballWarmupLogEntity("warmup", trainingDate, WarmupLevel.LEVEL_2, 1, 2)),
        listOf(WeeklyReviewEntity(trainingDate)), listOf(MonthlyReviewEntity(trainingDate.withDayOfMonth(1))),
        ProgressSeeds.medals, listOf(MedalUnlockEntity("first_stamp", 1)),
        listOf(SparkRules.credit(SparkEvent.STRENGTH_COMPLETED, "finished", 2),
            SparkRules.credit(SparkEvent.MEDAL_UNLOCKED, "first_stamp", 3),
            SparkRules.credit(SparkEvent.SHRED_COMPLETED, "warmup", 2)),
        ProgressSeeds.rewards, listOf(RewardRedemptionEntity(1, "special_drink", "特调饮品", 60, 4, "request")),
    )

    @Test fun jsonAndCsvRoundTripAllTablesDraftsEnumsDatesAndMultilineText() {
        val expected = backup()
        for (format in BackupFormat.entries) {
            val encoded = BackupCodec.encode(expected, format)
            assertEquals(expected, BackupCodec.decode("\uFEFF$encoded", format))
            assertEquals(expected, BackupMerge.merge(expected, BackupCodec.decode(encoded, format)))
        }
    }

    @Test fun restorePreservesLocalCreditsAndRejectsDuplicateOrConflictingHistory() {
        val local = backup()
        val older = local.copy(sparkLedger = emptyList(), rewardRedemptions = emptyList())
        val restored = BackupMerge.merge(local, older)
        assertEquals(local.sparkLedger, restored.sparkLedger)
        assertEquals(local.rewardRedemptions, restored.rewardRedemptions)
        assertThrows(IllegalArgumentException::class.java) {
            BackupMerge.merge(local, older.copy(workoutSessions = older.workoutSessions.map { it.copy(note = "冲突") }))
        }
        assertThrows(IllegalArgumentException::class.java) {
            BackupMerge.merge(local, older.copy(exercises = listOf(older.exercises.first(), older.exercises.first())))
        }
        assertThrows(IllegalArgumentException::class.java) {
            BackupMerge.merge(local, older.copy(workoutSessions = older.workoutSessions +
                workout("another_draft", status = WorkoutStatus.IN_PROGRESS)))
        }
        assertThrows(IllegalArgumentException::class.java) {
            BackupCodec.decode(BackupCodec.encode(local.copy(formatVersion = 999), BackupFormat.CSV), BackupFormat.CSV)
        }
    }

    @Test fun oldExerciseBackupsUseAtlasDefaultsAndNewFieldsRoundTrip() {
        val seed = StrengthSeeds.exercises.first()
        val original = backup().copy(
            exercises = listOf(seed), exerciseMedia = emptyList(), setLogs = emptyList(),
            planDayExercises = emptyList(), swapRules = emptyList(),
        )
        val preAtlasJson = BackupCodec.encode(original, BackupFormat.JSON)
            .replace(",\"primaryMuscles\":[],\"secondaryMuscles\":[],\"unilateral\":null,\"corrections\":\"\"", "")
        assertEquals(original, BackupCodec.decode(preAtlasJson, BackupFormat.JSON))
        val columns = setOf("primaryMuscles", "secondaryMuscles", "unilateral", "corrections",
            "scoopPowderGrams", "scoopProteinGrams", "pendingPresentation")
        val csv = BackupCodec.encode(original, BackupFormat.CSV)
        val header = csv.lineSequence().first().split(',')
        val preAtlasCsv = csv.lineSequence().filter { it.isNotEmpty() }.joinToString("\n") { line ->
            // Split outside quoted cells, including JSON and CSV field escapes.
            line.split(Regex(",(?=(?:[^\"]*\"[^\"]*\")*[^\"]*$)"))
                .filterIndexed { index, _ -> header[index] !in columns }.joinToString(",")
        }
        assertEquals(original, BackupCodec.decode(preAtlasCsv, BackupFormat.CSV))
        val updated = original.copy(exercises = listOf(seed.copy(primaryMuscles = listOf("glutes"),
            secondaryMuscles = listOf("quadriceps"), unilateral = true, corrections = "稳住骨盆。")))
        for (format in BackupFormat.entries) {
            assertEquals(updated, BackupCodec.decode(BackupCodec.encode(updated, format), format))
        }
    }

    @Test fun atlasMigrationPreservesExistingExerciseRowsAndTheirLinks() {
        DriverManager.getConnection("jdbc:sqlite::memory:").use { connection ->
            connection.createStatement().use { sql ->
                sql.execute("PRAGMA foreign_keys = ON")
                sql.execute("CREATE TABLE exercises (id TEXT PRIMARY KEY, name TEXT NOT NULL, isFavorite INTEGER NOT NULL)")
                sql.execute("CREATE TABLE plan_day_exercises (exerciseId TEXT REFERENCES exercises(id))")
                sql.execute("INSERT INTO exercises VALUES ('row', '划船', 1)")
                sql.execute("INSERT INTO plan_day_exercises VALUES ('row')")
                val database = Proxy.newProxyInstance(SupportSQLiteDatabase::class.java.classLoader,
                    arrayOf(SupportSQLiteDatabase::class.java)) { _, method, args ->
                    check(method.name == "execSQL")
                    sql.execute(args!![0] as String)
                    null
                } as SupportSQLiteDatabase
                migrate4To5.migrate(database)
                sql.executeQuery("""
                    SELECT name, isFavorite, primaryMuscles, secondaryMuscles, unilateral, corrections
                    FROM exercises JOIN plan_day_exercises ON exerciseId = id
                """).use { rows ->
                    assertTrue(rows.next())
                    assertEquals("划船", rows.getString(1))
                    assertEquals(1, rows.getInt(2))
                    assertEquals("[]", rows.getString(3))
                    assertEquals("[]", rows.getString(4))
                    assertNull(rows.getObject(5))
                    assertEquals("", rows.getString(6))
                }
            }
        }
    }

    @Test fun phase5MigrationPreservesUnlocksAndMovesConflictingCustomArchiveNumbers() {
        DriverManager.getConnection("jdbc:sqlite::memory:").use { connection ->
            connection.createStatement().use { sql ->
                sql.execute("PRAGMA foreign_keys = ON")
                sql.execute("CREATE TABLE protein_config (id INTEGER PRIMARY KEY)")
                sql.execute("INSERT INTO protein_config VALUES (1)")
                sql.execute("""
                    CREATE TABLE medals (id TEXT PRIMARY KEY, archiveNumber INTEGER UNIQUE NOT NULL, name TEXT NOT NULL,
                    description TEXT NOT NULL, rule TEXT NOT NULL, threshold INTEGER NOT NULL, emblem TEXT NOT NULL,
                    isBuiltIn INTEGER NOT NULL, isArchived INTEGER NOT NULL)
                """)
                sql.execute("INSERT INTO medals VALUES ('cornerstone', 7, '基石刻痕', '旧规则', 'BENCHMARK_MONTHS', 2, 'STONE', 1, 0)")
                sql.execute("INSERT INTO medals VALUES ('custom', 13, '自铸', '自定', 'CUSTOM', 1, 'DOT', 0, 0)")
                sql.execute("CREATE TABLE medal_unlocks (medalId TEXT PRIMARY KEY REFERENCES medals(id), unlockedAtEpochMs INTEGER)")
                sql.execute("INSERT INTO medal_unlocks VALUES ('cornerstone', 123)")
                sql.execute("INSERT INTO medal_unlocks VALUES ('custom', 234)")
                val database = Proxy.newProxyInstance(SupportSQLiteDatabase::class.java.classLoader,
                    arrayOf(SupportSQLiteDatabase::class.java)) { _, method, args ->
                    val statement = args!![0] as String
                    when (method.name) {
                        "execSQL" -> {
                            if (args.size == 1) sql.execute(statement)
                            else connection.prepareStatement(statement).use { cmd ->
                                (args[1] as Array<*>).forEachIndexed { i, value -> cmd.setObject(i + 1, value) }
                                cmd.execute()
                            }
                            null
                        }
                        "query" -> {
                            val result = sql.executeQuery(statement)
                            Proxy.newProxyInstance(Cursor::class.java.classLoader, arrayOf(Cursor::class.java)) { _, fetch, a ->
                                when (fetch.name) {
                                    "moveToFirst", "moveToNext" -> result.next()
                                    "getInt" -> result.getInt((a!![0] as Int) + 1)
                                    "getString" -> result.getString((a!![0] as Int) + 1)
                                    "close" -> result.close()
                                    else -> error(fetch.name)
                                }
                            }
                        }
                        else -> error(method.name)
                    }
                } as SupportSQLiteDatabase
                migrate5To6.migrate(database)
                sql.executeQuery("SELECT COUNT(*) FROM medals WHERE archiveNumber BETWEEN 1 AND 21").use {
                    assertTrue(it.next()); assertEquals(21, it.getInt(1))
                }
                sql.executeQuery("""
                    SELECT archiveNumber, rule, unlockedAtEpochMs, pendingPresentation
                    FROM medals JOIN medal_unlocks ON medalId = id ORDER BY archiveNumber
                """).use {
                    assertTrue(it.next()); assertEquals(3, it.getInt(1))
                    assertEquals("WEIGHTED_EXERCISE_MONTHS", it.getString(2))
                    assertEquals(123L, it.getLong(3)); assertEquals(0, it.getInt(4))
                    assertTrue(it.next()); assertTrue(it.getInt(1) > 21)
                    assertEquals(234L, it.getLong(3)); assertEquals(0, it.getInt(4))
                }
                sql.executeQuery("SELECT scoopPowderGrams, scoopProteinGrams FROM protein_config").use {
                    assertTrue(it.next())
                    assertEquals(30.0, it.getDouble(1), 0.0)
                    assertEquals(22.5, it.getDouble(2), 0.0)
                }
            }
        }
    }

    @Test fun sqliteMigrationKeepsDraftsCompletedSessionsLegacyRirAndReceiptNumber() {
        DriverManager.getConnection("jdbc:sqlite::memory:").use { connection ->
            connection.createStatement().use { sql ->
                sql.execute("CREATE TABLE workout_sessions (id TEXT PRIMARY KEY, startedAtEpochMs INTEGER, finishedAtEpochMs INTEGER, status TEXT)")
                sql.execute("CREATE TABLE plan_day_exercises (id TEXT PRIMARY KEY)")
                sql.execute("CREATE TABLE set_logs (id TEXT PRIMARY KEY, isWarmup INTEGER, rir INTEGER)")
                sql.execute("CREATE TABLE reward_redemptions (receiptNumber INTEGER PRIMARY KEY AUTOINCREMENT)")
                sql.execute("INSERT INTO workout_sessions VALUES ('draft', 100, NULL, 'IN_PROGRESS'), ('done', 1, 199, 'COMPLETED')")
                sql.execute("INSERT INTO plan_day_exercises VALUES ('row')")
                sql.execute("INSERT INTO set_logs VALUES ('warmup', 1, NULL), ('working', 0, 2)")
                sql.execute("INSERT INTO reward_redemptions (receiptNumber) VALUES (3), (8)")
                val database = Proxy.newProxyInstance(SupportSQLiteDatabase::class.java.classLoader,
                    arrayOf(SupportSQLiteDatabase::class.java)) { _, method, args ->
                    check(method.name == "execSQL")
                    sql.execute(args!![0] as String)
                    null
                } as SupportSQLiteDatabase
                migrate3To4.migrate(database)
                sql.executeQuery("SELECT status, lastUpdatedAt FROM workout_sessions ORDER BY id").use { rows ->
                    assertTrue(rows.next())
                    assertEquals("COMPLETED", rows.getString(1))
                    assertEquals(199L, rows.getLong(2))
                    assertTrue(rows.next())
                    assertEquals("IN_PROGRESS", rows.getString(1))
                    assertEquals(100L, rows.getLong(2))
                }
                sql.executeQuery("SELECT volumeBaselineSets FROM plan_day_exercises").use { rows ->
                    assertTrue(rows.next())
                    assertNull(rows.getObject(1))
                }
                sql.executeQuery("SELECT isWarmup, rir, isSkipped, instructionSnapshot FROM set_logs ORDER BY id").use { rows ->
                    assertTrue(rows.next())
                    assertEquals(SetType.WARMUP, RoomConverters().flagToSetType(rows.getInt(1)))
                    assertNull(rows.getObject(2))
                    assertTrue(rows.next())
                    assertEquals(SetType.WORKING, RoomConverters().flagToSetType(rows.getInt(1)))
                    assertEquals(2, rows.getInt(2))
                    assertEquals(0, rows.getInt(3))
                    assertEquals("", rows.getString(4))
                }
                sql.execute("INSERT INTO reward_redemptions (requestId) VALUES ('retry')")
                assertThrows(java.sql.SQLException::class.java) {
                    sql.execute("INSERT INTO reward_redemptions (requestId) VALUES ('retry')")
                }
                sql.executeQuery("SELECT receiptNumber, requestId FROM reward_redemptions ORDER BY receiptNumber").use { rows ->
                    assertTrue(rows.next())
                    assertEquals(3, rows.getInt(1))
                    assertNull(rows.getObject(2))
                    assertTrue(rows.next())
                    assertEquals(8, rows.getInt(1))
                    assertTrue(rows.next())
                    assertEquals(9, rows.getInt(1))
                }
            }
        }
    }
}
