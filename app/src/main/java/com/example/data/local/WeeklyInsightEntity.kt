package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "weekly_insights")
data class WeeklyInsightEntity(
    @PrimaryKey val insightId: String,
    val userId: String,
    val weekStartDate: String, // e.g. "2026-06-01"
    val topEmotion: String,
    val recurringThemes: String,
    val totalWorries: Int,
    val resolvedWorries: Int,
    val aiWeeklySummary: String,
    val createdAt: Long = System.currentTimeMillis(),
    val sessionCount: Int = 0,
    val totalMinutes: Int = 0,
    val avgPreMoodScore: Float = 0f,
    val avgPostMoodScore: Float = 0f,
    val anxietyReliefRate: Int = 0,
    val anxietyProgressScore: Int = 0,
    val progressTier: String = "Growing Resilience",
    val keyMilestones: String = "",
    val nextWeekRecommendations: String = ""
)

