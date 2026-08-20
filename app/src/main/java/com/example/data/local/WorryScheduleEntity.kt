package com.example.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "worry_schedules",
    indices = [
        Index(value = ["userId", "dayOfWeek"], unique = true)
    ]
)
data class WorryScheduleEntity(
    @PrimaryKey
    val scheduleId: String,
    val userId: String,
    val dayOfWeek: String, // "Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday", "Sunday"
    val dayOrder: Int, // 1 for Monday to 7 for Sunday
    val timeSlot: String = "18:00", // HH:mm 24-hour format
    val worryZone: String = "Living Room",
    val durationMinutes: Int = 30,
    val isEnabled: Boolean = true,
    val reminderMinutesBefore: Int = 5,
    val notes: String? = null
)
