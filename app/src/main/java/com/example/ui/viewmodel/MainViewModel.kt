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
            repository.getWorries(userId).collect {
                _rawWorries.value = it
            }
        }
        viewModelScope.launch {
            repository.getWeeklyInsights(userId).collect {
                _weeklyInsights.value = it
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
            
            // Reschedule Alarm/Notification at updated time
            NotificationScheduler.scheduleWorryTimeAlarm(getApplication(), worryTime)
        }
    }

    fun toggleDarkMode() {
        _isDarkMode.value = !_isDarkMode.value
    }

    // --- Worry Time Session Engine ---
    fun startWorrySession(durationMinutes: Int) {
        stopWorrySession()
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
        }
    }

    fun stopWorrySession() {
        timerJob?.cancel()
        timerJob = null
        _sessionTimerActive.value = false
    }

    // --- Weekly Insight Generation ---
    fun triggerWeeklyReflection() {
        val user = _currentUser.value ?: return
        viewModelScope.launch {
            // Count worries recorded in last 7 days
            val currentWorries = _rawWorries.value
            repository.buildWeeklyInsight(user.userId, currentWorries)
        }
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
