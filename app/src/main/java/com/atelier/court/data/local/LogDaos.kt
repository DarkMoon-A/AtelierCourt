package com.atelier.court.data.local

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import java.time.LocalDate
import kotlinx.coroutines.flow.Flow

@Dao
interface WorkoutSessionDao {
    @Query("""
        SELECT planDayId FROM workout_sessions WHERE planId = :planId AND status = 'COMPLETED'
          AND planDayId IS NOT NULL
        ORDER BY startedAtEpochMs DESC, id LIMIT 1
    """)
    suspend fun lastCompletedDayId(planId: String): String?

    @Query("""
        SELECT * FROM workout_sessions WHERE status = 'IN_PROGRESS'
        ORDER BY lastUpdatedAt DESC, startedAtEpochMs DESC, id LIMIT 1
    """)
    suspend fun findActive(): WorkoutSessionEntity?

    @Query("""
        SELECT * FROM workout_sessions WHERE planDayId = :dayId AND status = 'COMPLETED'
        ORDER BY localDate DESC, COALESCE(finishedAtEpochMs, startedAtEpochMs) DESC, id
    """)
    suspend fun listCompletedForDay(dayId: String): List<WorkoutSessionEntity>

    @Query("SELECT * FROM workout_sessions WHERE id = :id")
    suspend fun findById(id: String): WorkoutSessionEntity?

    @Query(
        """
        SELECT * FROM workout_sessions WHERE localDate BETWEEN :from AND :through
        ORDER BY localDate DESC, startedAtEpochMs DESC, id
        """,
    )
    fun observeInPeriod(from: LocalDate, through: LocalDate): Flow<List<WorkoutSessionEntity>>

    @Upsert suspend fun upsert(session: WorkoutSessionEntity)
}

@Dao
interface SetLogDao {
    @Query("""
        SELECT * FROM set_logs WHERE sessionId = :sessionId
        ORDER BY exercisePosition, isWarmup DESC, setNumber, side
    """)
    suspend fun listForSession(sessionId: String): List<SetLogEntity>

    @Query("""
        SELECT * FROM set_logs WHERE sessionId = :sessionId AND id = :id
    """)
    suspend fun findInSession(sessionId: String, id: String): SetLogEntity?

    @Query("""
        SELECT l.* FROM set_logs l
        JOIN workout_sessions s ON s.id = l.sessionId
        WHERE s.planDayId = :dayId AND s.status = 'COMPLETED' AND l.exerciseId = :exerciseId
          AND l.isWarmup = 0
    """)
    suspend fun listWorkingForCompletedSessions(dayId: String, exerciseId: String): List<SetLogEntity>

    @Query(
        """
        SELECT * FROM set_logs WHERE sessionId = :sessionId
        ORDER BY exercisePosition, isWarmup DESC, setNumber, side
        """,
    )
    fun observeForSession(sessionId: String): Flow<List<SetLogEntity>>

    @Query("""
        SELECT entry.* FROM set_logs entry JOIN workout_sessions ws ON ws.id = entry.sessionId
        WHERE ws.localDate BETWEEN :from AND :through AND ws.status = 'COMPLETED' AND entry.isWarmup = 0
        ORDER BY ws.startedAtEpochMs, entry.exercisePosition, entry.setNumber, entry.side
    """)
    fun observeWorkingHistory(from: LocalDate, through: LocalDate): Flow<List<SetLogEntity>>

    @Query("""
        SELECT entry.* FROM set_logs entry JOIN workout_sessions ws ON ws.id = entry.sessionId
        WHERE ws.status = 'COMPLETED' AND ws.id != :sessionId AND entry.isWarmup = 0
          AND entry.isSkipped = 0 AND entry.completedAtEpochMs IS NOT NULL
          AND entry.exerciseId IN (SELECT exerciseId FROM set_logs WHERE sessionId = :sessionId)
        ORDER BY ws.startedAtEpochMs DESC, ws.id, entry.setNumber, entry.side
    """)
    suspend fun previousWorkingSets(sessionId: String): List<SetLogEntity>

    @Upsert suspend fun upsert(log: SetLogEntity)
    @Upsert suspend fun upsertAll(logs: List<SetLogEntity>)

    @Query("DELETE FROM set_logs WHERE id = :id")
    suspend fun remove(id: String): Int
}

@Dao
interface ProteinConfigDao {
    @Query("SELECT * FROM protein_config WHERE id = 1")
    fun observeConfig(): Flow<ProteinConfigEntity?>

    @Query("SELECT * FROM protein_config WHERE id = 1")
    suspend fun find(): ProteinConfigEntity?

    @Upsert suspend fun upsert(config: ProteinConfigEntity)
}

@Dao
interface ProteinDailyLogDao {
    @Query("SELECT * FROM protein_daily_logs WHERE localDate BETWEEN :from AND :through ORDER BY localDate DESC")
    fun observeInPeriod(from: LocalDate, through: LocalDate): Flow<List<ProteinDailyLogEntity>>

    @Query("SELECT * FROM protein_daily_logs WHERE localDate = :date")
    suspend fun find(date: LocalDate): ProteinDailyLogEntity?

    @Upsert suspend fun upsert(log: ProteinDailyLogEntity)
}

@Dao
interface BasketballWarmupLogDao {
    @Query(
        """
        SELECT * FROM basketball_warmup_logs WHERE localDate BETWEEN :from AND :through
        ORDER BY localDate DESC, startedAtEpochMs DESC, id
        """,
    )
    fun observeInPeriod(from: LocalDate, through: LocalDate): Flow<List<BasketballWarmupLogEntity>>

    @Upsert suspend fun upsert(log: BasketballWarmupLogEntity)
}
