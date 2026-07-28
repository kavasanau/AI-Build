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
}
