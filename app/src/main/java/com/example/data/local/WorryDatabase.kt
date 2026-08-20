package com.example.data.local

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [
        UserEntity::class,
        WorryEntity::class,
        WeeklyInsightEntity::class,
        WorryScheduleEntity::class,
        MoodLogEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class WorryDatabase : RoomDatabase() {
    abstract fun worryDao(): WorryDao
}
