package com.example.data.local

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface WorryDao {
    // User Transactions
    @Query("SELECT * FROM users WHERE userId = :userId LIMIT 1")
    suspend fun getUserById(userId: String): UserEntity?

    @Query("SELECT * FROM users WHERE userId = :userId LIMIT 1")
    fun getUserFlow(userId: String): Flow<UserEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertUser(user: UserEntity)

    @Update
    suspend fun updateUser(user: UserEntity)

    @Query("DELETE FROM users WHERE userId = :userId")
    suspend fun deleteUser(userId: String)

    // Worry Transactions
    @Query("SELECT * FROM worries WHERE userId = :userId ORDER BY createdAt DESC")
    fun getWorriesFlow(userId: String): Flow<List<WorryEntity>>

    @Query("SELECT * FROM worries WHERE worryId = :worryId LIMIT 1")
    suspend fun getWorryById(worryId: String): WorryEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWorry(worry: WorryEntity)

    @Update
    suspend fun updateWorry(worry: WorryEntity)

    @Delete
    suspend fun deleteWorry(worry: WorryEntity)

    @Query("DELETE FROM worries WHERE userId = :userId")
    suspend fun deleteAllWorriesForUser(userId: String)

    // Weekly Insights Transactions
    @Query("SELECT * FROM weekly_insights WHERE userId = :userId ORDER BY weekStartDate DESC")
    fun getWeeklyInsightsFlow(userId: String): Flow<List<WeeklyInsightEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWeeklyInsight(insight: WeeklyInsightEntity)

    @Query("DELETE FROM weekly_insights WHERE userId = :userId")
    suspend fun deleteAllInsightsForUser(userId: String)

    // Daily Worry Schedule Transactions
    @Query("SELECT * FROM worry_schedules WHERE userId = :userId ORDER BY dayOrder ASC")
    fun getSchedulesFlow(userId: String): Flow<List<WorryScheduleEntity>>

    @Query("SELECT * FROM worry_schedules WHERE userId = :userId ORDER BY dayOrder ASC")
    suspend fun getSchedules(userId: String): List<WorryScheduleEntity>

    @Query("SELECT * FROM worry_schedules WHERE userId = :userId AND dayOfWeek = :dayOfWeek LIMIT 1")
    suspend fun getScheduleForDay(userId: String, dayOfWeek: String): WorryScheduleEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSchedule(schedule: WorryScheduleEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSchedules(schedules: List<WorryScheduleEntity>)

    @Update
    suspend fun updateSchedule(schedule: WorryScheduleEntity)

    @Delete
    suspend fun deleteSchedule(schedule: WorryScheduleEntity)

    @Query("DELETE FROM worry_schedules WHERE userId = :userId")
    suspend fun deleteAllSchedulesForUser(userId: String)

    // Mood Tracking Transactions
    @Query("SELECT * FROM mood_logs WHERE userId = :userId ORDER BY timestamp DESC")
    fun getMoodLogsFlow(userId: String): Flow<List<MoodLogEntity>>

    @Query("SELECT * FROM mood_logs WHERE userId = :userId ORDER BY timestamp DESC")
    suspend fun getMoodLogs(userId: String): List<MoodLogEntity>

    @Query("SELECT * FROM mood_logs WHERE logId = :logId LIMIT 1")
    suspend fun getMoodLogById(logId: String): MoodLogEntity?

    @Query("SELECT * FROM mood_logs WHERE sessionId = :sessionId LIMIT 1")
    suspend fun getMoodLogBySessionId(sessionId: String): MoodLogEntity?

    @Query("SELECT * FROM mood_logs WHERE userId = :userId ORDER BY timestamp DESC LIMIT 1")
    suspend fun getLatestMoodLog(userId: String): MoodLogEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMoodLog(moodLog: MoodLogEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMoodLogs(moodLogs: List<MoodLogEntity>)

    @Update
    suspend fun updateMoodLog(moodLog: MoodLogEntity)

    @Delete
    suspend fun deleteMoodLog(moodLog: MoodLogEntity)

    @Query("DELETE FROM mood_logs WHERE userId = :userId")
    suspend fun deleteAllMoodLogsForUser(userId: String)
}
