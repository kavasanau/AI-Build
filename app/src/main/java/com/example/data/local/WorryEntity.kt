package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "worries")
data class WorryEntity(
    @PrimaryKey val worryId: String,
    val userId: String,
    val title: String,
    val text: String,
    val audioUrl: String?,
    val transcript: String?,
    val emotion: String?,
    val emotionConfidence: Float?,
    val category: String?,
    val aiSummary: String?,
    val rootCause: String?,
    val cognitiveDistortion: String?,
    val reflectionQuestions: String?, // Saved as string or JSON
    val actionPlan: String?,           // Saved as string or JSON
    val isActionable: Boolean?,
    val acceptanceStrategy: String?,
    val status: String, // "New", "Reviewed", "Action Planned", "Resolved"
    val materialized: Boolean = false, // Track if it became a real problem
    val createdAt: Long = System.currentTimeMillis()
)
