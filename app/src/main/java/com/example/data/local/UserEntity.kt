package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "users")
data class UserEntity(
    @PrimaryKey val userId: String,
    val name: String,
    val email: String,
    val profileImage: String?,
    val worryTime: String = "18:00",
    val worryZone: String = "Living Room",
    val notificationsEnabled: Boolean = true,
    val sessionDuration: Int = 30,
    val createdAt: Long = System.currentTimeMillis()
)
