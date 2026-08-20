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
        worryDao.deleteAllSchedulesForUser(userId)
        worryDao.deleteAllMoodLogsForUser(userId)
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
     * Gathers worries, counts offline mood metrics and session frequency, and calls Gemini to create a weekly wellness report.
     */
    suspend fun buildWeeklyInsight(userId: String, worriesThisWeek: List<WorryEntity>): WeeklyInsightEntity {
        val insightId = UUID.randomUUID().toString()
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        val weekStartDate = sdf.format(Date(System.currentTimeMillis() - 7 * 24 * 3600 * 1000L))

        val moodLogs = worryDao.getMoodLogs(userId)
        val sessionCount = moodLogs.size
        val totalMinutes = moodLogs.sumOf { it.sessionDurationMinutes }
        val avgPreMood = if (moodLogs.isNotEmpty()) {
            moodLogs.map { it.preMoodScore.toFloat() }.average().toFloat()
        } else 2.0f

        val completedWithPost = moodLogs.filter { it.postMoodScore != null }
        val avgPostMood = if (completedWithPost.isNotEmpty()) {
            completedWithPost.map { it.postMoodScore!!.toFloat() }.average().toFloat()
        } else 4.0f

        val reliefCount = completedWithPost.count { (it.postMoodScore ?: 0) > it.preMoodScore }
        val reliefRate = if (completedWithPost.isNotEmpty()) {
            (reliefCount * 100) / completedWithPost.size
        } else 80

        val moodSummaries = moodLogs.take(5).map { log ->
            "${log.preMoodName} (${log.preMoodScore}/5) -> ${log.postMoodName ?: "Calm"} (${log.postMoodScore ?: 4}/5) [${log.sessionDurationMinutes}m]"
        }

        val total = worriesThisWeek.size
        val resolved = worriesThisWeek.count { it.status == "Resolved" }

        try {
            val items = worriesThisWeek.map { Pair(it.title, it.text) }
            val aiResult = GeminiAnalyzer.generateWeeklyInsight(
                worries = items,
                sessionCount = sessionCount,
                totalMinutes = totalMinutes,
                avgPreMood = avgPreMood,
                avgPostMood = avgPostMood,
                reliefRate = reliefRate,
                moodLogSummaries = moodSummaries
            )

            val insight = WeeklyInsightEntity(
                insightId = insightId,
                userId = userId,
                weekStartDate = weekStartDate,
                topEmotion = aiResult.topEmotion,
                recurringThemes = aiResult.recurringThemes,
                totalWorries = total,
                resolvedWorries = resolved,
                aiWeeklySummary = aiResult.aiWeeklySummary,
                sessionCount = sessionCount,
                totalMinutes = totalMinutes,
                avgPreMoodScore = avgPreMood,
                avgPostMoodScore = avgPostMood,
                anxietyReliefRate = reliefRate,
                anxietyProgressScore = aiResult.anxietyProgressScore ?: 80,
                progressTier = aiResult.progressTier ?: "Growing Resilience",
                keyMilestones = aiResult.keyMilestones ?: "• Processed intrusive thoughts into scheduled sessions\n• Achieved $reliefRate% anxiety relief across reviews",
                nextWeekRecommendations = aiResult.nextWeekRecommendations ?: "• Maintain 15-20 min scheduled worry window\n• Practice diaphragmatic breathing before review"
            )
            worryDao.insertWeeklyInsight(insight)
            return insight
        } catch (e: Exception) {
            // Offline fallback calculation
            val emotions = worriesThisWeek.mapNotNull { it.emotion }.filter { it != "Analyzing..." }
            val primary = emotions.groupBy { it }.maxByOrNull { it.value.size }?.key ?: "Anxiety"
            
            val calcScore = when {
                sessionCount >= 5 && reliefRate >= 70 -> 88
                sessionCount >= 3 -> 78
                sessionCount >= 1 -> 70
                else -> 65
            }
            val calcTier = when {
                calcScore >= 85 -> "Mindful Champion"
                calcScore >= 75 -> "Thriving Resilience"
                calcScore >= 68 -> "Growing Calm"
                else -> "Steadily Practicing"
            }

            val insight = WeeklyInsightEntity(
                insightId = insightId,
                userId = userId,
                weekStartDate = weekStartDate,
                topEmotion = primary,
                recurringThemes = "Managing future-oriented uncertainty, professional and personal rhythms, and cognitive deferral.",
                totalWorries = total,
                resolvedWorries = resolved,
                aiWeeklySummary = "This week you logged $sessionCount mindful reflection sessions totaling $totalMinutes minutes. Your emotional check-ins showed a $reliefRate% anxiety relief rate from pre-session tension to post-session calm.",
                sessionCount = sessionCount,
                totalMinutes = totalMinutes,
                avgPreMoodScore = avgPreMood,
                avgPostMoodScore = avgPostMood,
                anxietyReliefRate = reliefRate,
                anxietyProgressScore = calcScore,
                progressTier = calcTier,
                keyMilestones = "• Completed $sessionCount reflection sessions ($totalMinutes min mindful practice)\n• Achieved $reliefRate% calming relief transition rate\n• Prevented intrusive worries from disrupting productive hours",
                nextWeekRecommendations = "• Continue holding your scheduled Worry Time daily\n• Pair session start with 1 minute of Box Breathing\n• Apply the 10-minute Actionable vs Acceptance rule"
            )
            worryDao.insertWeeklyInsight(insight)
            return insight
        }
    }

    // --- Worry Schedules Management ---
    fun getSchedules(userId: String): Flow<List<WorryScheduleEntity>> {
        return worryDao.getSchedulesFlow(userId)
    }

    suspend fun getScheduleForDay(userId: String, dayOfWeek: String): WorryScheduleEntity? {
        return worryDao.getScheduleForDay(userId, dayOfWeek)
    }

    suspend fun saveSchedule(schedule: WorryScheduleEntity) {
        worryDao.insertSchedule(schedule)
    }

    suspend fun updateSchedule(schedule: WorryScheduleEntity) {
        worryDao.updateSchedule(schedule)
    }

    suspend fun initializeDefaultSchedules(
        userId: String,
        defaultTime: String = "18:00",
        defaultZone: String = "Living Room",
        defaultDuration: Int = 30
    ) {
        val existing = worryDao.getSchedules(userId)
        if (existing.isEmpty()) {
            val days = listOf(
                Pair("Monday", 1),
                Pair("Tuesday", 2),
                Pair("Wednesday", 3),
                Pair("Thursday", 4),
                Pair("Friday", 5),
                Pair("Saturday", 6),
                Pair("Sunday", 7)
            )
            val defaultSchedules = days.map { (day, order) ->
                WorryScheduleEntity(
                    scheduleId = "${userId}_${day.lowercase()}",
                    userId = userId,
                    dayOfWeek = day,
                    dayOrder = order,
                    timeSlot = defaultTime,
                    worryZone = defaultZone,
                    durationMinutes = defaultDuration,
                    isEnabled = true,
                    reminderMinutesBefore = 5
                )
            }
            worryDao.insertSchedules(defaultSchedules)
        }
    }

    suspend fun applyTimeToAllDays(
        userId: String,
        timeSlot: String,
        zone: String,
        duration: Int
    ) {
        val days = listOf(
            Pair("Monday", 1),
            Pair("Tuesday", 2),
            Pair("Wednesday", 3),
            Pair("Thursday", 4),
            Pair("Friday", 5),
            Pair("Saturday", 6),
            Pair("Sunday", 7)
        )
        val schedules = days.map { (day, order) ->
            WorryScheduleEntity(
                scheduleId = "${userId}_${day.lowercase()}",
                userId = userId,
                dayOfWeek = day,
                dayOrder = order,
                timeSlot = timeSlot,
                worryZone = zone,
                durationMinutes = duration,
                isEnabled = true,
                reminderMinutesBefore = 5
            )
        }
        worryDao.insertSchedules(schedules)
    }

    suspend fun applyTimeToDays(
        userId: String,
        targetDays: List<String>,
        timeSlot: String,
        zone: String,
        duration: Int
    ) {
        val days = listOf(
            Pair("Monday", 1),
            Pair("Tuesday", 2),
            Pair("Wednesday", 3),
            Pair("Thursday", 4),
            Pair("Friday", 5),
            Pair("Saturday", 6),
            Pair("Sunday", 7)
        )
        val existing = worryDao.getSchedules(userId).associateBy { it.dayOfWeek }
        val updated = days.map { (day, order) ->
            val prev = existing[day]
            if (targetDays.contains(day)) {
                WorryScheduleEntity(
                    scheduleId = "${userId}_${day.lowercase()}",
                    userId = userId,
                    dayOfWeek = day,
                    dayOrder = order,
                    timeSlot = timeSlot,
                    worryZone = zone,
                    durationMinutes = duration,
                    isEnabled = true,
                    reminderMinutesBefore = prev?.reminderMinutesBefore ?: 5
                )
            } else {
                prev ?: WorryScheduleEntity(
                    scheduleId = "${userId}_${day.lowercase()}",
                    userId = userId,
                    dayOfWeek = day,
                    dayOrder = order,
                    timeSlot = "18:00",
                    worryZone = "Living Room",
                    durationMinutes = 30,
                    isEnabled = true,
                    reminderMinutesBefore = 5
                )
            }
        }
        worryDao.insertSchedules(updated)
    }

    // --- Mood Tracking & Trends Operations ---
    fun getMoodLogsFlow(userId: String): Flow<List<MoodLogEntity>> {
        return worryDao.getMoodLogsFlow(userId)
    }

    suspend fun getMoodLogs(userId: String): List<MoodLogEntity> {
        return worryDao.getMoodLogs(userId)
    }

    suspend fun getLatestMoodLog(userId: String): MoodLogEntity? {
        return worryDao.getLatestMoodLog(userId)
    }

    suspend fun logPreSessionMood(
        userId: String,
        sessionId: String,
        mood: MoodState,
        durationMinutes: Int,
        note: String? = null
    ): MoodLogEntity {
        val logId = UUID.randomUUID().toString()
        val entry = MoodLogEntity(
            logId = logId,
            userId = userId,
            sessionId = sessionId,
            preMoodName = mood.label,
            preMoodIcon = mood.emoji,
            preMoodScore = mood.score,
            preMoodNote = note,
            postMoodName = null,
            postMoodIcon = null,
            postMoodScore = null,
            postMoodNote = null,
            sessionDurationMinutes = durationMinutes,
            timestamp = System.currentTimeMillis()
        )
        worryDao.insertMoodLog(entry)
        return entry
    }

    suspend fun logPostSessionMood(
        sessionId: String,
        mood: MoodState,
        note: String? = null
    ): MoodLogEntity? {
        val existing = worryDao.getMoodLogBySessionId(sessionId) ?: return null
        val updated = existing.copy(
            postMoodName = mood.label,
            postMoodIcon = mood.emoji,
            postMoodScore = mood.score,
            postMoodNote = note
        )
        worryDao.updateMoodLog(updated)
        return updated
    }

    suspend fun recordManualMoodEntry(
        userId: String,
        preMood: MoodState,
        postMood: MoodState,
        durationMinutes: Int = 30,
        preNote: String? = null,
        postNote: String? = null
    ): MoodLogEntity {
        val logId = UUID.randomUUID().toString()
        val entry = MoodLogEntity(
            logId = logId,
            userId = userId,
            sessionId = UUID.randomUUID().toString(),
            preMoodName = preMood.label,
            preMoodIcon = preMood.emoji,
            preMoodScore = preMood.score,
            preMoodNote = preNote,
            postMoodName = postMood.label,
            postMoodIcon = postMood.emoji,
            postMoodScore = postMood.score,
            postMoodNote = postNote,
            sessionDurationMinutes = durationMinutes,
            timestamp = System.currentTimeMillis()
        )
        worryDao.insertMoodLog(entry)
        return entry
    }

    suspend fun deleteMoodLog(moodLog: MoodLogEntity) {
        worryDao.deleteMoodLog(moodLog)
    }

    /**
     * Seeds realistic recent session mood history if the user has no logs yet.
     */
    suspend fun seedInitialMoodHistoryIfEmpty(userId: String) {
        val existing = worryDao.getMoodLogs(userId)
        if (existing.isNotEmpty()) return

        val now = System.currentTimeMillis()
        val oneDay = 86400000L
        val seeds = listOf(
            MoodLogEntity(
                logId = UUID.randomUUID().toString(),
                userId = userId,
                sessionId = UUID.randomUUID().toString(),
                preMoodName = MoodState.ANXIOUS.label,
                preMoodIcon = MoodState.ANXIOUS.emoji,
                preMoodScore = MoodState.ANXIOUS.score,
                preMoodNote = "Overwhelmed with presentation prep",
                postMoodName = MoodState.CALM.label,
                postMoodIcon = MoodState.CALM.emoji,
                postMoodScore = MoodState.CALM.score,
                postMoodNote = "Structured worry into 3 actionable steps",
                sessionDurationMinutes = 20,
                timestamp = now - (oneDay * 4)
            ),
            MoodLogEntity(
                logId = UUID.randomUUID().toString(),
                userId = userId,
                sessionId = UUID.randomUUID().toString(),
                preMoodName = MoodState.STRESSED.label,
                preMoodIcon = MoodState.STRESSED.emoji,
                preMoodScore = MoodState.STRESSED.score,
                preMoodNote = "Anxious about project deadline",
                postMoodName = MoodState.CALM.label,
                postMoodIcon = MoodState.CALM.emoji,
                postMoodScore = MoodState.CALM.score,
                postMoodNote = "Grounded breathing calmed somatic tightness",
                sessionDurationMinutes = 30,
                timestamp = now - (oneDay * 3)
            ),
            MoodLogEntity(
                logId = UUID.randomUUID().toString(),
                userId = userId,
                sessionId = UUID.randomUUID().toString(),
                preMoodName = MoodState.STRESSED.label,
                preMoodIcon = MoodState.STRESSED.emoji,
                preMoodScore = MoodState.STRESSED.score,
                preMoodNote = "Catastrophizing finances",
                postMoodName = MoodState.PEACEFUL.label,
                postMoodIcon = MoodState.PEACEFUL.emoji,
                postMoodScore = MoodState.PEACEFUL.score,
                postMoodNote = "Categorized as unmaterialized hypotheticals",
                sessionDurationMinutes = 15,
                timestamp = now - (oneDay * 2)
            ),
            MoodLogEntity(
                logId = UUID.randomUUID().toString(),
                userId = userId,
                sessionId = UUID.randomUUID().toString(),
                preMoodName = MoodState.ANXIOUS.label,
                preMoodIcon = MoodState.ANXIOUS.emoji,
                preMoodScore = MoodState.ANXIOUS.score,
                preMoodNote = "Restless evening thoughts",
                postMoodName = MoodState.CALM.label,
                postMoodIcon = MoodState.CALM.emoji,
                postMoodScore = MoodState.CALM.score,
                postMoodNote = "Parked in container and closed notebook",
                sessionDurationMinutes = 30,
                timestamp = now - (oneDay * 1)
            )
        )
        worryDao.insertMoodLogs(seeds)
    }
}
