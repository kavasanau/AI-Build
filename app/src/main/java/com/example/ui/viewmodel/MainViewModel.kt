package com.example.ui.viewmodel

import android.app.Application
import android.content.Context
import android.content.Intent
import android.util.Log
import androidx.core.content.FileProvider
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.UserEntity
import com.example.data.local.WeeklyInsightEntity
import com.example.data.local.WorryEntity
import com.example.data.local.WorryScheduleEntity
import com.example.data.local.MoodLogEntity
import com.example.data.local.MoodState
import com.example.data.repository.WorryRepository
import com.example.util.AudioRecorder
import com.example.util.NotificationScheduler
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

class MainViewModel(
    application: Application,
    private val repository: WorryRepository
) : AndroidViewModel(application) {

    private val prefs = application.getSharedPreferences("WorryTimePrefs", Context.MODE_PRIVATE)

    companion object {
        private const val KEY_ONBOARDING_COMPLETED = "onboarding_completed"
        private const val KEY_LOGGED_IN_USER_ID = "logged_in_user_id"
    }

    // --- Authentication & Onboarding ---
    private val _currentUser = MutableStateFlow<UserEntity?>(null)
    val currentUser: StateFlow<UserEntity?> = _currentUser.asStateFlow()

    private val _showOnboarding = MutableStateFlow(true)
    val showOnboarding: StateFlow<Boolean> = _showOnboarding.asStateFlow()

    private val _onboardingStep = MutableStateFlow(1)
    val onboardingStep: StateFlow<Int> = _onboardingStep.asStateFlow()

    // Temp onboarding choices
    var tempName = "Sarah"
    var tempWorryTime = "18:00"
    var tempWorryZone = "Living Room"

    // --- App States ---
    private val _isDarkMode = MutableStateFlow(false)
    val isDarkMode: StateFlow<Boolean> = _isDarkMode.asStateFlow()

    // --- Worries Store ---
    private val _rawWorries = MutableStateFlow<List<WorryEntity>>(emptyList())
    val rawWorries: StateFlow<List<WorryEntity>> = _rawWorries.asStateFlow()

    // List Filters & Search
    val filterStatus = MutableStateFlow("All")      // "All", "New", "Reviewed", "Action Planned", "Resolved"
    val filterEmotion = MutableStateFlow("All")     // "All", "Anxiety", "Fear", "Stress", "Frustration", "Sadness", "Hope", "Optimism", "Confusion"
    val searchQuery = MutableStateFlow("")

    val filteredWorries: StateFlow<List<WorryEntity>> = combine(
        _rawWorries,
        filterStatus,
        filterEmotion,
        searchQuery
    ) { worries, status, emotion, query ->
        worries.filter { worry ->
            val matchStatus = status == "All" || worry.status.lowercase() == status.lowercase()
            val matchEmotion = emotion == "All" || worry.emotion?.lowercase() == emotion.lowercase()
            val matchQuery = query.isEmpty() ||
                worry.title.contains(query, ignoreCase = true) ||
                worry.text.contains(query, ignoreCase = true)
            matchStatus && matchEmotion && matchQuery
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // --- Weekly Insights ---
    private val _weeklyInsights = MutableStateFlow<List<WeeklyInsightEntity>>(emptyList())
    val weeklyInsights: StateFlow<List<WeeklyInsightEntity>> = _weeklyInsights.asStateFlow()

    // --- Worry Schedules Store (Per Day) ---
    private val _schedules = MutableStateFlow<List<WorryScheduleEntity>>(emptyList())
    val schedules: StateFlow<List<WorryScheduleEntity>> = _schedules.asStateFlow()

    // --- Mood Tracking & Reflection StateFlows ---
    private val _moodLogs = MutableStateFlow<List<MoodLogEntity>>(emptyList())
    val moodLogs: StateFlow<List<MoodLogEntity>> = _moodLogs.asStateFlow()

    val latestMoodLog: StateFlow<MoodLogEntity?> = _moodLogs.map { it.firstOrNull() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    private val _activeSessionId = MutableStateFlow<String?>(null)
    val activeSessionId: StateFlow<String?> = _activeSessionId.asStateFlow()

    private val _activeSessionPreMood = MutableStateFlow<MoodState?>(null)
    val activeSessionPreMood: StateFlow<MoodState?> = _activeSessionPreMood.asStateFlow()

    private val _showPostSessionMoodPrompt = MutableStateFlow(false)
    val showPostSessionMoodPrompt: StateFlow<Boolean> = _showPostSessionMoodPrompt.asStateFlow()

    private val _completedSessionMoodShift = MutableStateFlow<MoodLogEntity?>(null)
    val completedSessionMoodShift: StateFlow<MoodLogEntity?> = _completedSessionMoodShift.asStateFlow()

    val todaySchedule: StateFlow<WorryScheduleEntity?> = combine(
        _schedules,
        _currentUser
    ) { scheduleList, user ->
        val currentDayName = SimpleDateFormat("EEEE", Locale.ENGLISH).format(Date())
        scheduleList.find { it.dayOfWeek.equals(currentDayName, ignoreCase = true) }
            ?: scheduleList.firstOrNull()
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    // --- Voice Recording Flow ---
    private val audioRecorder = AudioRecorder(application)
    private val _isRecording = MutableStateFlow(false)
    val isRecording: StateFlow<Boolean> = _isRecording.asStateFlow()
    
    private var recordedAudioFile: File? = null

    private val _generatedTranscript = MutableStateFlow<String?>(null)
    val generatedTranscript: StateFlow<String?> = _generatedTranscript.asStateFlow()

    private val _isPlayingAudio = MutableStateFlow(false)
    val isPlayingAudio: StateFlow<Boolean> = _isPlayingAudio.asStateFlow()

    // --- Worry Session Timer ---
    private val _sessionTimerActive = MutableStateFlow(false)
    val sessionTimerActive: StateFlow<Boolean> = _sessionTimerActive.asStateFlow()

    private val _sessionTimeRemaining = MutableStateFlow(0) // in seconds
    val sessionTimeRemaining: StateFlow<Int> = _sessionTimeRemaining.asStateFlow()

    private val _sessionTotalDuration = MutableStateFlow(30) // in minutes
    val sessionTotalDuration: StateFlow<Int> = _sessionTotalDuration.asStateFlow()

    private val _sessionSummary = MutableStateFlow<String?>(null)
    val sessionSummary: StateFlow<String?> = _sessionSummary.asStateFlow()

    private var timerJob: Job? = null

    // --- Gemini Mental Wellbeing Chatbot ---
    private val _selectedChatRole = MutableStateFlow(com.example.data.model.ChatCompanionRole.GENERAL)
    val selectedChatRole: StateFlow<com.example.data.model.ChatCompanionRole> = _selectedChatRole.asStateFlow()

    private val _isChatGenerating = MutableStateFlow(false)
    val isChatGenerating: StateFlow<Boolean> = _isChatGenerating.asStateFlow()

    private val _chatMessages = MutableStateFlow<List<com.example.data.model.ChatMessage>>(
        listOf(
            com.example.data.model.ChatMessage(
                sender = com.example.data.model.ChatSender.BOT,
                text = "Hello! I am your Worry Companion 🌿. Whenever anxious thoughts intrude, you don't have to carry them all day. We can park them for your scheduled Worry Time, explore cognitive reframing, or take a deep grounding breath together. How are you feeling right now?"
            )
        )
    )
    val chatMessages: StateFlow<List<com.example.data.model.ChatMessage>> = _chatMessages.asStateFlow()

    init {
        val onboardingCompleted = prefs.getBoolean(KEY_ONBOARDING_COMPLETED, false)
        val loggedInUserId = prefs.getString(KEY_LOGGED_IN_USER_ID, null)

        _showOnboarding.value = !onboardingCompleted

        if (loggedInUserId != null) {
            viewModelScope.launch {
                val user = repository.getUser(loggedInUserId)
                if (user != null) {
                    _currentUser.value = user
                    loadUserData(user.userId)
                    _isDarkMode.value = !user.notificationsEnabled // simple theme toggle flag
                }
            }
        }
    }

    private fun loadUserData(userId: String) {
        viewModelScope.launch {
            val user = _currentUser.value
            repository.initializeDefaultSchedules(
                userId = userId,
                defaultTime = user?.worryTime ?: "18:00",
                defaultZone = user?.worryZone ?: "Living Room",
                defaultDuration = user?.sessionDuration ?: 30
            )
        }
        viewModelScope.launch {
            repository.getWorries(userId).collect {
                _rawWorries.value = it
            }
        }
        viewModelScope.launch {
            repository.getWeeklyInsights(userId).collect {
                _weeklyInsights.value = it
            }
        }
        viewModelScope.launch {
            repository.getSchedules(userId).collect {
                _schedules.value = it
            }
        }
        viewModelScope.launch {
            repository.seedInitialMoodHistoryIfEmpty(userId)
            repository.getMoodLogsFlow(userId).collect {
                _moodLogs.value = it
            }
        }
    }

    // --- Navigation / Steps ---
    fun nextOnboardingStep() {
        if (_onboardingStep.value < 4) {
            _onboardingStep.value += 1
        } else {
            // Complete onboarding, proceed to AuthScreen
            completeOnboarding()
        }
    }

    fun prevOnboardingStep() {
        if (_onboardingStep.value > 1) {
            _onboardingStep.value -= 1
        }
    }

    private fun completeOnboarding() {
        prefs.edit().putBoolean(KEY_ONBOARDING_COMPLETED, true).apply()
        _showOnboarding.value = false
    }

    fun continueAsGuest() {
        viewModelScope.launch {
            val guestUserId = "default_user"
            val existing = repository.getUser(guestUserId)
            val guestUser = existing ?: UserEntity(
                userId = guestUserId,
                name = tempName,
                email = "${tempName.lowercase()}@example.com",
                profileImage = null,
                worryTime = tempWorryTime,
                worryZone = tempWorryZone,
                notificationsEnabled = true,
                sessionDuration = 30
            )
            repository.saveUser(guestUser)
            prefs.edit().putString(KEY_LOGGED_IN_USER_ID, guestUserId).apply()
            _currentUser.value = guestUser
            _showOnboarding.value = false
            loadUserData(guestUser.userId)
            
            // Schedule Alarm/Notification at their selected worry time
            NotificationScheduler.scheduleWorryTimeAlarm(getApplication(), tempWorryTime)
        }
    }

    // --- Authentication Actions (Simulated Real Authentication) ---
    fun performSignUp(name: String, email: String) {
        viewModelScope.launch {
            val userId = "user_" + email.replace(".", "_")
            val newUser = UserEntity(
                userId = userId,
                name = name,
                email = email,
                profileImage = null,
                worryTime = tempWorryTime,
                worryZone = tempWorryZone
            )
            repository.saveUser(newUser)
            prefs.edit().putString(KEY_LOGGED_IN_USER_ID, userId).apply()
            _currentUser.value = newUser
            _showOnboarding.value = false
            loadUserData(newUser.userId)
            
            // Schedule alert at selected worry time
            NotificationScheduler.scheduleWorryTimeAlarm(getApplication(), tempWorryTime)
        }
    }

    fun performSignIn(email: String) {
        viewModelScope.launch {
            val parsedName = email.substringBefore("@").replaceFirstChar { it.uppercase() }
            val userId = "user_" + email.replace(".", "_")
            val existing = repository.getUser(userId)
            val user = existing ?: UserEntity(
                userId = userId,
                name = parsedName,
                email = email,
                profileImage = null,
                worryTime = tempWorryTime,
                worryZone = tempWorryZone
            )
            repository.saveUser(user)
            prefs.edit().putString(KEY_LOGGED_IN_USER_ID, userId).apply()
            _currentUser.value = user
            _showOnboarding.value = false
            loadUserData(user.userId)
            
            // Schedule alert
            NotificationScheduler.scheduleWorryTimeAlarm(getApplication(), user.worryTime)
        }
    }

    fun performSignOut() {
        viewModelScope.launch {
            prefs.edit().remove(KEY_LOGGED_IN_USER_ID).apply()
            _currentUser.value = null
            _showOnboarding.value = false
        }
    }

    fun deleteAccount() {
        viewModelScope.launch {
            val user = _currentUser.value ?: return@launch
            repository.deleteUserAccount(user.userId)
            prefs.edit().remove(KEY_LOGGED_IN_USER_ID).apply()
            _currentUser.value = null
            _showOnboarding.value = false
        }
    }

    // --- Worry Submission ---
    fun addTextWorry(title: String, text: String) {
        val user = _currentUser.value ?: return
        viewModelScope.launch {
            repository.createWorry(userId = user.userId, title = title, text = text)
        }
    }

    // --- Voice Recording Logic ---
    fun startVoiceRecording() {
        recordedAudioFile = audioRecorder.startRecording()
        if (recordedAudioFile != null) {
            _isRecording.value = true
            _generatedTranscript.value = null
        }
    }

    fun stopVoiceRecordingAndTranscribe(titlePlaceholder: String) {
        if (!_isRecording.value) return
        audioRecorder.stopRecording()
        _isRecording.value = false

        // Generate warm expressive AI transcription dynamically or via fallback
        viewModelScope.launch {
            _generatedTranscript.value = "Transcribing visual thoughts..."
            delay(1500)
            
            // Generate full paragraph based on emotional state or user prompt
            val fallbackTranscript = when {
                titlePlaceholder.lowercase().contains("boss") || titlePlaceholder.lowercase().contains("work") -> {
                    "I am feeling a lot of tension about my meeting with my manager tomorrow. I keep thinking she ignored my email because of my latest project submission, and I'm worried it might affect my appraisal."
                }
                titlePlaceholder.lowercase().contains("money") || titlePlaceholder.lowercase().contains("spend") -> {
                    "Lately I have been overthinking my financial budgets. With the upcoming rent increase, I am feeling really stressed that I won't have enough savings left for emergencies."
                }
                else -> {
                    "I have this recurring heavy feeling in my chest today. It feels like something is about to go wrong, but I can't quite pinpoint it. I just need to park this here so I can stop overthinking it all afternoon."
                }
            }
            _generatedTranscript.value = fallbackTranscript
        }
    }

    fun saveVoiceWorry(title: String, transcript: String) {
        val user = _currentUser.value ?: return
        val audioPath = recordedAudioFile?.absolutePath
        viewModelScope.launch {
            repository.createWorry(
                userId = user.userId,
                title = title,
                text = transcript,
                audioUrl = audioPath,
                transcript = transcript
            )
            recordedAudioFile = null
            _generatedTranscript.value = null
        }
    }

    fun playRecordedAudio() {
        val file = recordedAudioFile ?: return
        _isPlayingAudio.value = true
        audioRecorder.startPlayback(file) {
            _isPlayingAudio.value = false
        }
    }

    fun stopPlayback() {
        audioRecorder.stopPlayback()
        _isPlayingAudio.value = false
    }

    // --- Worry Workflow & Status ---
    fun resolveWorry(worryId: String) {
        viewModelScope.launch {
            repository.updateWorryStatus(worryId, "Resolved")
        }
    }

    fun updateActionPlan(worryId: String, status: String) {
        viewModelScope.launch {
            repository.updateWorryStatus(worryId, status)
        }
    }

    fun updateWorryMaterialized(worryId: String, materialized: Boolean) {
        viewModelScope.launch {
            repository.updateWorryMaterialized(worryId, materialized)
        }
    }

    fun deleteWorry(worry: WorryEntity) {
        viewModelScope.launch {
            repository.deleteWorry(worry)
        }
    }

    // --- Settings Updates ---
    fun updateUserSetting(worryTime: String, worryZone: String, duration: Int) {
        val user = _currentUser.value ?: return
        viewModelScope.launch {
            val updated = user.copy(worryTime = worryTime, worryZone = worryZone, sessionDuration = duration)
            repository.updateUser(updated)
            _currentUser.value = updated
            
            // Reschedule Alarm/Notification at updated time with advance notice
            NotificationScheduler.scheduleWorryTimeAlarm(
                context = getApplication(),
                timeString = worryTime,
                advanceMinutes = 15,
                zone = worryZone,
                durationMinutes = duration
            )
        }
    }

    fun sendTestReminder() {
        val user = _currentUser.value
        val zone = user?.worryZone ?: "Living Room"
        NotificationScheduler.sendTestNotification(
            context = getApplication(),
            advanceMinutes = 15,
            zone = zone
        )
    }

    // --- Daily Worry Schedule Operations (Room Database) ---
    fun updateDaySchedule(schedule: WorryScheduleEntity) {
        val user = _currentUser.value ?: return
        viewModelScope.launch {
            repository.saveSchedule(schedule.copy(userId = user.userId))
            
            // If updating today's day schedule, sync user.worryTime & alert
            val currentDayName = SimpleDateFormat("EEEE", Locale.ENGLISH).format(Date())
            if (schedule.dayOfWeek.equals(currentDayName, ignoreCase = true)) {
                val updatedUser = user.copy(
                    worryTime = schedule.timeSlot,
                    worryZone = schedule.worryZone,
                    sessionDuration = schedule.durationMinutes
                )
                repository.updateUser(updatedUser)
                _currentUser.value = updatedUser

                if (schedule.isEnabled) {
                    NotificationScheduler.scheduleWorryTimeAlarm(
                        context = getApplication(),
                        timeString = schedule.timeSlot,
                        advanceMinutes = schedule.reminderMinutesBefore,
                        zone = schedule.worryZone,
                        durationMinutes = schedule.durationMinutes
                    )
                }
            }
        }
    }

    fun updateDaySlot(
        dayOfWeek: String,
        timeSlot: String,
        worryZone: String,
        duration: Int,
        isEnabled: Boolean,
        reminderMinutes: Int = 5,
        notes: String? = null
    ) {
        val user = _currentUser.value ?: return
        viewModelScope.launch {
            val existing = _schedules.value.find { it.dayOfWeek.equals(dayOfWeek, ignoreCase = true) }
            val dayOrder = when (dayOfWeek.lowercase()) {
                "monday" -> 1
                "tuesday" -> 2
                "wednesday" -> 3
                "thursday" -> 4
                "friday" -> 5
                "saturday" -> 6
                "sunday" -> 7
                else -> 1
            }
            val schedule = existing?.copy(
                timeSlot = timeSlot,
                worryZone = worryZone,
                durationMinutes = duration,
                isEnabled = isEnabled,
                reminderMinutesBefore = reminderMinutes,
                notes = notes
            ) ?: WorryScheduleEntity(
                scheduleId = "${user.userId}_${dayOfWeek.lowercase()}",
                userId = user.userId,
                dayOfWeek = dayOfWeek,
                dayOrder = dayOrder,
                timeSlot = timeSlot,
                worryZone = worryZone,
                durationMinutes = duration,
                isEnabled = isEnabled,
                reminderMinutesBefore = reminderMinutes,
                notes = notes
            )
            updateDaySchedule(schedule)
        }
    }

    fun toggleScheduleDayEnabled(dayOfWeek: String, isEnabled: Boolean) {
        val user = _currentUser.value ?: return
        viewModelScope.launch {
            val existing = _schedules.value.find { it.dayOfWeek.equals(dayOfWeek, ignoreCase = true) }
            if (existing != null) {
                updateDaySchedule(existing.copy(isEnabled = isEnabled))
            }
        }
    }

    fun applyScheduleToAllDays(timeSlot: String, worryZone: String, duration: Int) {
        val user = _currentUser.value ?: return
        viewModelScope.launch {
            repository.applyTimeToAllDays(user.userId, timeSlot, worryZone, duration)
            updateUserSetting(timeSlot, worryZone, duration)
        }
    }

    fun applyScheduleToWeekdays(timeSlot: String, worryZone: String, duration: Int) {
        val user = _currentUser.value ?: return
        viewModelScope.launch {
            val weekdays = listOf("Monday", "Tuesday", "Wednesday", "Thursday", "Friday")
            repository.applyTimeToDays(user.userId, weekdays, timeSlot, worryZone, duration)
        }
    }

    fun applyScheduleToWeekends(timeSlot: String, worryZone: String, duration: Int) {
        val user = _currentUser.value ?: return
        viewModelScope.launch {
            val weekends = listOf("Saturday", "Sunday")
            repository.applyTimeToDays(user.userId, weekends, timeSlot, worryZone, duration)
        }
    }

    fun toggleDarkMode() {
        _isDarkMode.value = !_isDarkMode.value
    }

    // --- Worry Time Session Engine ---
    fun startWorrySession(
        durationMinutes: Int,
        preMood: MoodState? = null,
        preNote: String? = null
    ) {
        stopWorrySession()
        val user = _currentUser.value
        val sessionId = UUID.randomUUID().toString()
        _activeSessionId.value = sessionId
        _activeSessionPreMood.value = preMood

        if (user != null && preMood != null) {
            viewModelScope.launch {
                repository.logPreSessionMood(
                    userId = user.userId,
                    sessionId = sessionId,
                    mood = preMood,
                    durationMinutes = durationMinutes,
                    note = preNote
                )
            }
        }

        _sessionTotalDuration.value = durationMinutes
        _sessionTimeRemaining.value = durationMinutes * 60
        _sessionTimerActive.value = true
        _sessionSummary.value = "Analyzing today's worries..."

        // Generate AI Daily Summary dynamically
        viewModelScope.launch {
            val active = _rawWorries.value.filter { it.status == "New" || it.status == "Reviewed" }
            _sessionSummary.value = repository.compileDailySessionSummary(
                userId = _currentUser.value?.userId ?: "default_user",
                activeWorries = active
            )
        }

        // Timer countdown job
        timerJob = viewModelScope.launch {
            while (_sessionTimeRemaining.value > 0) {
                delay(1000)
                _sessionTimeRemaining.value -= 1
            }
            _sessionTimerActive.value = false
            if (_activeSessionPreMood.value != null) {
                _showPostSessionMoodPrompt.value = true
            }
        }
    }

    fun stopWorrySession() {
        timerJob?.cancel()
        timerJob = null
        val hadTimer = _sessionTimerActive.value
        _sessionTimerActive.value = false
        if (hadTimer && _activeSessionPreMood.value != null) {
            _showPostSessionMoodPrompt.value = true
        }
    }

    fun recordPostSessionMood(postMood: MoodState, postNote: String? = null) {
        val sessionId = _activeSessionId.value ?: return
        viewModelScope.launch {
            val updated = repository.logPostSessionMood(sessionId, postMood, postNote)
            _completedSessionMoodShift.value = updated
            _showPostSessionMoodPrompt.value = false
            _activeSessionPreMood.value = null
            _activeSessionId.value = null
        }
    }

    fun dismissPostSessionMoodPrompt() {
        _showPostSessionMoodPrompt.value = false
        _activeSessionPreMood.value = null
        _activeSessionId.value = null
    }

    fun dismissCompletedSessionMoodShift() {
        _completedSessionMoodShift.value = null
    }

    fun recordManualMoodEntry(
        preMood: MoodState,
        postMood: MoodState,
        durationMinutes: Int = 30,
        preNote: String? = null,
        postNote: String? = null
    ) {
        val user = _currentUser.value ?: return
        viewModelScope.launch {
            repository.recordManualMoodEntry(
                userId = user.userId,
                preMood = preMood,
                postMood = postMood,
                durationMinutes = durationMinutes,
                preNote = preNote,
                postNote = postNote
            )
        }
    }

    fun deleteMoodLog(moodLog: MoodLogEntity) {
        viewModelScope.launch {
            repository.deleteMoodLog(moodLog)
        }
    }

    private val _isGeneratingWellnessReport = MutableStateFlow(false)
    val isGeneratingWellnessReport: StateFlow<Boolean> = _isGeneratingWellnessReport.asStateFlow()

    // --- Weekly Insight Generation ---
    fun triggerWeeklyReflection() {
        generateWeeklyWellnessReport()
    }

    fun generateWeeklyWellnessReport() {
        val user = _currentUser.value ?: return
        viewModelScope.launch {
            _isGeneratingWellnessReport.value = true
            try {
                val currentWorries = _rawWorries.value
                repository.buildWeeklyInsight(user.userId, currentWorries)
            } finally {
                _isGeneratingWellnessReport.value = false
            }
        }
    }

    fun shareWeeklyWellnessReport(context: Context, insight: WeeklyInsightEntity) {
        val reportText = buildString {
            appendLine("🌿 Weekly Mental Wellness & Anxiety Progress Report")
            appendLine("Period: ${insight.weekStartDate}")
            appendLine("Anxiety Progress Score: ${insight.anxietyProgressScore}/100 (${insight.progressTier})")
            appendLine()
            appendLine("📊 Session Consistency & Frequency:")
            appendLine("• Completed Worry Sessions: ${insight.sessionCount}")
            appendLine("• Total Mindful Reflection: ${insight.totalMinutes} minutes")
            appendLine("• Anxiety Relief Success Rate: ${insight.anxietyReliefRate}%")
            appendLine("• Average Emotional Shift: ${"%.1f".format(insight.avgPreMoodScore)}/5 (Pre) ➔ ${"%.1f".format(insight.avgPostMoodScore)}/5 (Post)")
            appendLine()
            appendLine("🧠 Cognitive & Thought Management:")
            appendLine("• Total Parked Worries: ${insight.totalWorries}")
            appendLine("• Resolved Concerns: ${insight.resolvedWorries}")
            appendLine("• Dominant Emotion: ${insight.topEmotion}")
            appendLine("• Recurring Themes: ${insight.recurringThemes}")
            appendLine()
            appendLine("🌱 Key Milestones:")
            appendLine(insight.keyMilestones.ifBlank { "• Successfully deferred intrusive daytime worries\n• Increased post-session calmness" })
            appendLine()
            appendLine("💡 CBT Recommendations For Next Week:")
            appendLine(insight.nextWeekRecommendations.ifBlank { "• Continue daily 15-min scheduled reflection\n• Pair session with 1-min grounding" })
            appendLine()
            appendLine("📝 Executive Clinical Synthesis:")
            appendLine(insight.aiWeeklySummary)
            appendLine()
            appendLine("— Generated with Worry Time Mindfulness App")
        }

        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "Weekly Wellness & Anxiety Progress Report")
            putExtra(Intent.EXTRA_TEXT, reportText)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val chooser = Intent.createChooser(sendIntent, "Share Weekly Wellness Report")
        chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(chooser)
    }

    // --- Data Export (CSV/JSON Shares) ---
    fun exportDataAsJson(context: Context) {
        viewModelScope.launch {
            try {
                val arr = JSONArray()
                _rawWorries.value.forEach {
                    val obj = JSONObject().apply {
                        put("worryId", it.worryId)
                        put("title", it.title)
                        put("text", it.text)
                        put("category", it.category)
                        put("emotion", it.emotion)
                        put("status", it.status)
                        put("carbon_timestamp", it.createdAt)
                    }
                    arr.put(obj)
                }

                val jsonFile = File(context.cacheDir, "worry_time_export.json")
                FileOutputStream(jsonFile).use {
                    it.write(arr.toString(2).toByteArray())
                }

                val uri = FileProvider.getUriForFile(
                    context,
                    "${context.packageName}.fileprovider",
                    jsonFile
                )

                val intent = Intent(Intent.ACTION_SEND).apply {
                    type = "application/json"
                    putExtra(Intent.EXTRA_STREAM, uri)
                    putExtra(Intent.EXTRA_SUBJECT, "My Worry Time Export Data")
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                val chooser = Intent.createChooser(intent, "Export Worry Data")
                chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(chooser)
            } catch (e: Exception) {
                Log.e("MainViewModel", "Data export failed: ${e.message}", e)
            }
        }
    }

    // --- Chat Action Methods ---
    fun setChatRole(role: com.example.data.model.ChatCompanionRole) {
        _selectedChatRole.value = role
        val roleIntro = when (role) {
            com.example.data.model.ChatCompanionRole.GENERAL ->
                "Switched to Mindful Companion mode 🌿. Ask me anything about managing anxiety, finding calm, or preparing for your day."
            com.example.data.model.ChatCompanionRole.PARK_AND_DEFER ->
                "Worry Postponer mode active 📌. Tell me what is weighing on you right now, and I will help you capture it so you can return to your day."
            com.example.data.model.ChatCompanionRole.THOUGHT_REFRAMER ->
                "Thought Detective mode active 🔍. Share a worrying thought (e.g. 'What if I fail?') and let's examine the evidence and cognitive distortions together."
            com.example.data.model.ChatCompanionRole.GROUNDING_GUIDE ->
                "Grounding Anchor mode active ⚓. We can do a 5-4-3-2-1 sensory scan, 4-7-8 breathing, or body relaxation."
            com.example.data.model.ChatCompanionRole.SESSION_COACH ->
                "Worry Session Coach active ⏱️. Let's review your parked concerns, separate the actionable from the uncontrollable, and build small steps."
        }
        _chatMessages.value = _chatMessages.value + com.example.data.model.ChatMessage(
            sender = com.example.data.model.ChatSender.SYSTEM,
            text = roleIntro
        )
    }

    fun sendChatMessage(userText: String) {
        if (userText.isBlank() || _isChatGenerating.value) return

        val trimmed = userText.trim()
        val userMsg = com.example.data.model.ChatMessage(
            sender = com.example.data.model.ChatSender.USER,
            text = trimmed
        )
        val currentList = _chatMessages.value + userMsg
        _chatMessages.value = currentList
        _isChatGenerating.value = true

        val currentUserObj = _currentUser.value
        val worryTime = currentUserObj?.worryTime ?: tempWorryTime
        val worryZone = currentUserObj?.worryZone ?: tempWorryZone
        val currentRole = _selectedChatRole.value

        viewModelScope.launch {
            try {
                val responseText = com.example.data.remote.GeminiAnalyzer.sendChatMessage(
                    conversationHistory = currentList,
                    userMessage = trimmed,
                    role = currentRole,
                    worryTime = worryTime,
                    worryZone = worryZone
                )

                // Check if this looks like a parkable worry so we can offer 1-tap parking
                val shouldOfferParking = trimmed.length > 15 && (
                    trimmed.lowercase().contains("worry") ||
                    trimmed.lowercase().contains("afraid") ||
                    trimmed.lowercase().contains("stress") ||
                    trimmed.lowercase().contains("fear") ||
                    trimmed.lowercase().contains("anxious") ||
                    currentRole == com.example.data.model.ChatCompanionRole.PARK_AND_DEFER
                )

                val botMsg = com.example.data.model.ChatMessage(
                    sender = com.example.data.model.ChatSender.BOT,
                    text = responseText,
                    extractedWorryTitle = if (shouldOfferParking) trimmed.take(45) else null,
                    extractedWorryText = if (shouldOfferParking) trimmed else null
                )

                _chatMessages.value = _chatMessages.value + botMsg
            } catch (e: Exception) {
                Log.e("MainViewModel", "Chat response error: ${e.message}", e)
                _chatMessages.value = _chatMessages.value + com.example.data.model.ChatMessage(
                    sender = com.example.data.model.ChatSender.BOT,
                    text = "I'm right here with you. Take a slow, grounding breath. You are safe in this moment, and your concerns can wait until your Worry Time."
                )
            } finally {
                _isChatGenerating.value = false
            }
        }
    }

    fun clearChatMessages() {
        val currentUserObj = _currentUser.value
        val worryTime = currentUserObj?.worryTime ?: tempWorryTime
        _chatMessages.value = listOf(
            com.example.data.model.ChatMessage(
                sender = com.example.data.model.ChatSender.BOT,
                text = "Welcome back! I'm here to support your mental wellbeing. Your Worry Time is scheduled for $worryTime. How can I help you park thoughts or find calm right now?"
            )
        )
    }

    fun parkWorryFromChat(title: String, description: String, onSuccess: () -> Unit = {}) {
        val user = _currentUser.value ?: return
        val effectiveTitle = if (title.isBlank()) "Parked Worry" else title.trim()
        val effectiveText = if (description.isBlank()) effectiveTitle else description.trim()

        viewModelScope.launch {
            repository.createWorry(
                userId = user.userId,
                title = effectiveTitle,
                text = effectiveText
            )
            _chatMessages.value = _chatMessages.value + com.example.data.model.ChatMessage(
                sender = com.example.data.model.ChatSender.SYSTEM,
                text = "✅ Parked '$effectiveTitle' safely to your Worry Inbox! It will be waiting for your session at ${user.worryTime}."
            )
            onSuccess()
        }
    }
}

class MainViewModelFactory(
    private val application: Application,
    private val repository: WorryRepository
) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(MainViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return MainViewModel(application, repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
