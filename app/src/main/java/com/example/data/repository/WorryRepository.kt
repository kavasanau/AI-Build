package com.example.data.repository

import android.content.Context
import android.util.Log
import com.example.data.local.*
import com.example.data.remote.GeminiAnalyzer
import kotlinx.coroutines.flow.Flow
import java.text.SimpleDateFormat
import java.util.*

class WorryRepository(private val worryDao: WorryDao) {

    // --- User Profiles ---
    suspend fun getUser(userId: String): UserEntity? {
        return worryDao.getUserById(userId)
    }

    fun getUserFlow(userId: String): Flow<UserEntity?> {
        return worryDao.getUserFlow(userId)
    }

    suspend fun saveUser(user: UserEntity) {
        worryDao.insertUser(user)
    }

    suspend fun updateUser(user: UserEntity) {
        worryDao.updateUser(user)
    }

    suspend fun deleteUserAccount(userId: String) {
        worryDao.deleteUser(userId)
        worryDao.deleteAllWorriesForUser(userId)
        worryDao.deleteAllInsightsForUser(userId)
    }

    // --- Worries Management ---
    fun getWorries(userId: String): Flow<List<WorryEntity>> {
        return worryDao.getWorriesFlow(userId)
    }

    suspend fun getWorry(worryId: String): WorryEntity? {
        return worryDao.getWorryById(worryId)
    }

    /**
     * Creates a new worry, requests full AI emotion / category / cognitive distortion analysis from Gemini,
     * and saves it to local Room database.
     */
    suspend fun createWorry(
        userId: String,
        title: String,
        text: String,
        audioUrl: String? = null,
        transcript: String? = null
    ): WorryEntity {
        val worryId = UUID.randomUUID().toString()
        val baseWorry = WorryEntity(
            worryId = worryId,
            userId = userId,
            title = title,
            text = text,
            audioUrl = audioUrl,
            transcript = transcript,
            emotion = "Analyzing...",
            emotionConfidence = 0f,
            category = "Analyzing...",
            aiSummary = null,
            rootCause = null,
            cognitiveDistortion = null,
            reflectionQuestions = null,
            actionPlan = null,
            isActionable = null,
            acceptanceStrategy = null,
            status = "New",
            materialized = false,
            createdAt = System.currentTimeMillis()
        )
        
        // Save initial worry so user sees it in inbox immediately
        worryDao.insertWorry(baseWorry)

        // Asynchronously or synchronously trigger AI parsing
        try {
            val contentToAnalyze = if (!transcript.isNullOrBlank()) {
                "Title: $title. Voice Transcript: $transcript"
            } else {
                "Title: $title. Text: $text"
            }
            
            val aiResult = GeminiAnalyzer.analyzeWorry(title, contentToAnalyze)
            
            // Format reflection questions list as a nice plain text block with lines
            val formattedQuestions = aiResult.reflectionQuestions.joinToString("\n") { "• $it" }

            // Format action plan lists or acceptance
            val formattedActionPlan = aiResult.actionableSteps?.joinToString("\n") { "• $it" }

            val fullyAnalyzedWorry = baseWorry.copy(
                emotion = aiResult.emotion,
                emotionConfidence = aiResult.confidence,
                category = aiResult.category,
                rootCause = aiResult.rootCause,
                cognitiveDistortion = aiResult.cognitiveDistortion,
                reflectionQuestions = formattedQuestions,
                actionPlan = formattedActionPlan,
                isActionable = aiResult.isActionable,
                acceptanceStrategy = aiResult.acceptanceStrategy
            )
            worryDao.insertWorry(fullyAnalyzedWorry)
            return fullyAnalyzedWorry
        } catch (e: Exception) {
            Log.e("WorryRepository", "Double insert or AI failure for worry: $worryId", e)
            val fallback = baseWorry.copy(
                emotion = "Stress",
                emotionConfidence = 0.5f,
                category = "Other",
                cognitiveDistortion = "Overthinking",
                reflectionQuestions = "• What is the actual evidence?\n• Is this inside my circle of control?",
                isActionable = false,
                acceptanceStrategy = "Take three deep breaths. Let it pass like a cloud."
            )
            worryDao.insertWorry(fallback)
            return fallback
        }
    }

    suspend fun updateWorryStatus(worryId: String, status: String) {
        val worry = worryDao.getWorryById(worryId) ?: return
        worryDao.insertWorry(worry.copy(status = status))
    }

    suspend fun updateWorryMaterialized(worryId: String, materialized: Boolean) {
        val worry = worryDao.getWorryById(worryId) ?: return
        worryDao.insertWorry(worry.copy(materialized = materialized))
    }

    suspend fun deleteWorry(worry: WorryEntity) {
        worryDao.deleteWorry(worry)
    }

    // --- AI Summaries & Session Tools ---
    suspend fun compileDailySessionSummary(userId: String, activeWorries: List<WorryEntity>): String {
        if (activeWorries.isEmpty()) return "Your mind is beautifully clear today. No pending worries."
        val items = activeWorries.map { Pair(it.title, it.text) }
        return GeminiAnalyzer.generateDailySummary(items)
    }

    // --- Weekly Reflection Engine ---
    fun getWeeklyInsights(userId: String): Flow<List<WeeklyInsightEntity>> {
        return worryDao.getWeeklyInsightsFlow(userId)
    }

    /**
     * Gathers worries, counts offline metrics, and hits Gemini to create a gorgeous weekly well-being summary.
     */
    suspend fun buildWeeklyInsight(userId: String, worriesThisWeek: List<WorryEntity>): WeeklyInsightEntity {
        val insightId = UUID.randomUUID().toString()
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        val weekStartDate = sdf.format(Date(System.currentTimeMillis() - 7 * 24 * 3600 * 1000L))

        if (worriesThisWeek.isEmpty()) {
            val emptyInsight = WeeklyInsightEntity(
                insightId = insightId,
                userId = userId,
                weekStartDate = weekStartDate,
                topEmotion = "Calm",
                recurringThemes = "None",
                totalWorries = 0,
                resolvedWorries = 0,
                aiWeeklySummary = "Outstanding job! You had no worries recorded this week. Your practice of presence, mindfulness, and letting go is working beautifully. Rest in this quiet clarity."
            )
            worryDao.insertWeeklyInsight(emptyInsight)
            return emptyInsight
        }

        val total = worriesThisWeek.size
        val resolved = worriesThisWeek.count { it.status == "Resolved" }
        
        try {
            val items = worriesThisWeek.map { Pair(it.title, it.text) }
            val aiResult = GeminiAnalyzer.generateWeeklyInsight(items)

            val insight = WeeklyInsightEntity(
                insightId = insightId,
                userId = userId,
                weekStartDate = weekStartDate,
                topEmotion = aiResult.topEmotion,
                recurringThemes = aiResult.recurringThemes,
                totalWorries = total,
                resolvedWorries = resolved,
                aiWeeklySummary = aiResult.aiWeeklySummary
            )
            worryDao.insertWeeklyInsight(insight)
            return insight
        } catch (e: Exception) {
            // Offline fall back calculation
            val emotions = worriesThisWeek.mapNotNull { it.emotion }.filter { it != "Analyzing..." }
            val primary = emotions.groupBy { it }.maxByOrNull { it.value.size }?.key ?: "Anxiety"
            
            val insight = WeeklyInsightEntity(
                insightId = insightId,
                userId = userId,
                weekStartDate = weekStartDate,
                topEmotion = primary,
                recurringThemes = "Adjusting to daily schedules, managing expectations, and focusing on personal control.",
                totalWorries = total,
                resolvedWorries = resolved,
                aiWeeklySummary = "You successfully captured $total thoughts this week. $resolved of those worries have been processed and resolved. Excellent job stepping away from overthinking."
            )
            worryDao.insertWeeklyInsight(insight)
            return insight
        }
    }
}
