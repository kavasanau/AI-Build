package com.example

import android.app.Application
import androidx.room.Room
import com.example.data.local.WorryDatabase
import com.example.data.repository.WorryRepository
import com.example.util.NotificationScheduler

class WorryTimeApp : Application() {
    lateinit var database: WorryDatabase
    lateinit var repository: WorryRepository

    override fun onCreate() {
        super.onCreate()
        database = Room.databaseBuilder(
            applicationContext,
            WorryDatabase::class.java,
            "worry_time_db"
        ).fallbackToDestructiveMigration().build()
        
        repository = WorryRepository(database.worryDao())
        NotificationScheduler.createNotificationChannel(this)
    }
}
