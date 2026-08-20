package com.example.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Persists pre-session and post-session emotional states for reflection tracking.
 */
@Entity(
    tableName = "mood_logs",
    indices = [
        Index(value = ["userId", "timestamp"]),
        Index(value = ["sessionId"])
    ]
)
data class MoodLogEntity(
    @PrimaryKey val logId: String,
    val userId: String,
    val sessionId: String,
    val preMoodName: String,          // "Anxious", "Stressed", "Neutral", "Calm", "Peaceful"
    val preMoodIcon: String,          // "😰", "😟", "😐", "😌", "✨"
    val preMoodScore: Int,            // 1 to 5 (1 = Anxious, 5 = Peaceful)
    val preMoodNote: String? = null,
    val postMoodName: String? = null, // "Calm", "Relieved", "Peaceful", etc.
    val postMoodIcon: String? = null, // "😌", "🙂", "✨", etc.
    val postMoodScore: Int? = null,   // 1 to 5
    val postMoodNote: String? = null,
    val sessionDurationMinutes: Int = 30,
    val timestamp: Long = System.currentTimeMillis()
)

/**
 * Standard emotional state descriptors with icons, scores, and color representations.
 */
enum class MoodState(
    val score: Int,
    val label: String,
    val emoji: String,
    val description: String,
    val colorHex: Long
) {
    ANXIOUS(1, "Anxious", "😰", "Racing thoughts & tension", 0xFFEF4444),
    STRESSED(2, "Stressed", "😟", "Uneasy, tight, or on edge", 0xFFF97316),
    NEUTRAL(3, "Neutral", "😐", "Steady, reflective & observing", 0xFFF59E0B),
    CALM(4, "Calm", "😌", "Grounded, lighter & relieved", 0xFF10B981),
    PEACEFUL(5, "Peaceful", "✨", "Serene, clear & empowered", 0xFF6366F1);

    companion object {
        fun fromScore(score: Int): MoodState =
            entries.find { it.score == score } ?: NEUTRAL

        fun fromLabel(label: String?): MoodState =
            entries.find { it.label.equals(label, ignoreCase = true) } ?: NEUTRAL
    }
}
