package com.example.data.remote

import android.util.Log
import com.example.BuildConfig
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@JsonClass(generateAdapter = true)
data class WorryAnalysisResult(
    val emotion: String,
    val confidence: Float,
    val category: String,
    val rootCause: String,
    val cognitiveDistortion: String,
    val reflectionQuestions: List<String>,
    val isActionable: Boolean,
    val actionableSteps: List<String>?,
    val acceptanceStrategy: String?
)

@JsonClass(generateAdapter = true)
data class WeeklyAnalysisResult(
    val topEmotion: String,
    val recurringThemes: String,
    val aiWeeklySummary: String,
    val progressTier: String? = "Growing Resilience",
    val anxietyProgressScore: Int? = 82,
    val keyMilestones: String? = "• Postponed intrusive worries until scheduled session\n• Shifted post-session state from tension to calm in majority of reviews\n• Addressed root triggers without spiraling into catastrophizing",
    val nextWeekRecommendations: String? = "• Continue 15-20 min scheduled worry window\n• Start each session with 1 minute of diaphragmatic breathing\n• Challenge fortune-telling assumptions before journaling"
)

object GeminiAnalyzer {
    private const val TAG = "GeminiAnalyzer"
    private val moshi = Moshi.Builder().build()
    private val analysisAdapter = moshi.adapter(WorryAnalysisResult::class.java)
    private val weeklyAdapter = moshi.adapter(WeeklyAnalysisResult::class.java)

    /**
     * Analyzes a single worry using Gemini API. Falls back to realistic analysis if API fails or key is missing.
     */
    suspend fun analyzeWorry(title: String, text: String): WorryAnalysisResult = withContext(Dispatchers.IO) {
        val apiKey = BuildConfig.GEMINI_API_KEY
        if (apiKey.isEmpty() || apiKey == "MY_GEMINI_API_KEY") {
            Log.w(TAG, "Gemini API Key is placeholder. Using offline fallback analysis.")
            return@withContext getFallbackAnalysis(title, text)
        }

        val systemPrompt = """
            You are a helpful and professional mental wellness AI assistant specializing in helping users process overthinking and anxiety.
            You MUST analyze the provided worry and return a JSON object EXACTLY matching this structure:
            {
              "emotion": "Primary emotion from: 'Anxiety', 'Fear', 'Stress', 'Frustration', 'Sadness', 'Hope', 'Optimism', 'Confusion' ",
              "confidence": float between 0.0 and 1.0,
              "category": "Primary category from: 'Career', 'Finance', 'Health', 'Family', 'Relationships', 'Education', 'Social Life', 'Other' ",
              "rootCause": "Identify underlying fear or primary trigger clearly.",
              "cognitiveDistortion": "Identify a cognitive distortion if present (e.g., Catastrophizing, Mind Reading, Fortune Telling, Overgeneralization, Black-and-White Thinking). Explain it in short, warm, simple language.",
              "reflectionQuestions": ["Question 1", "Question 2", "Question 3"],
              "isActionable": boolean (true if the user can control or take action on this concern, false if it is completely out of their control),
              "actionableSteps": ["One small step today", "One action this week", "One longer-term action"] (Provide this only if isActionable is true, else make it null),
              "acceptanceStrategy": "Offer an acceptance strategy, mindfulness reminder, or refocusing technique. (Provide this only if isActionable is false, else make it null)"
            }
            Do NOT enclose the response in markdown blocks. Just return the raw JSON.
        """.trimIndent()

        val userPrompt = "Analyze this worry.\nTitle: $title\nDescription: $text"

        try {
            val request = GenerateContentRequest(
                contents = listOf(Content(parts = listOf(Part(text = userPrompt)))),
                generationConfig = GenerationConfig(responseMimeType = "application/json", temperature = 0.5f),
                systemInstruction = Content(parts = listOf(Part(text = systemPrompt)))
            )

            val response = RetrofitClient.service.generateContent(apiKey, request)
            val jsonText = response.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text
            if (jsonText != null) {
                // Remove potential markdown code blocks
                val cleanJson = jsonText.replace("```json", "").replace("```", "").trim()
                val parsed = analysisAdapter.fromJson(cleanJson)
                if (parsed != null) {
                    return@withContext parsed
                }
            }
            Log.e(TAG, "Empty or invalid response from Gemini API. Falling back.")
            getFallbackAnalysis(title, text)
        } catch (e: Exception) {
            Log.e(TAG, "Gemini API call failed: ${e.message}", e)
            getFallbackAnalysis(title, text)
        }
    }

    /**
     * Generates a daily session summary for a list of worries.
     */
    suspend fun generateDailySummary(worries: List<Pair<String, String>>): String = withContext(Dispatchers.IO) {
        val apiKey = BuildConfig.GEMINI_API_KEY
        if (apiKey.isEmpty() || apiKey == "MY_GEMINI_API_KEY" || worries.isEmpty()) {
            return@withContext getFallbackDailySummary(worries)
        }

        val prompt = """
            Synthesize the following worries captured today and summarize them warmly in a single short paragraph. Help the user recognize the overarching theme (e.g. work performance or relationship doubts) and offer a calm, reassuring perspective.
            
            Today's Worries:
            ${worries.joinToString("\n") { "- ${it.first}: ${it.second}" }}
        """.trimIndent()

        try {
            val request = GenerateContentRequest(
                contents = listOf(Content(parts = listOf(Part(text = prompt)))),
                generationConfig = GenerationConfig(temperature = 0.4f)
            )
            val response = RetrofitClient.service.generateContent(apiKey, request)
            response.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text?.trim()
                ?: getFallbackDailySummary(worries)
        } catch (e: Exception) {
            getFallbackDailySummary(worries)
        }
    }

    /**
     * Generates a weekly analytics insight using Gemini API.
     */
    suspend fun generateWeeklyInsight(
        worries: List<Pair<String, String>>,
        sessionCount: Int = 0,
        totalMinutes: Int = 0,
        avgPreMood: Float = 2.0f,
        avgPostMood: Float = 4.0f,
        reliefRate: Int = 80,
        moodLogSummaries: List<String> = emptyList()
    ): WeeklyAnalysisResult = withContext(Dispatchers.IO) {
        val apiKey = BuildConfig.GEMINI_API_KEY
        if (apiKey.isEmpty() || apiKey == "MY_GEMINI_API_KEY") {
            return@withContext getFallbackWeeklyInsight(
                worries = worries,
                sessionCount = sessionCount,
                totalMinutes = totalMinutes,
                avgPreMood = avgPreMood,
                avgPostMood = avgPostMood,
                reliefRate = reliefRate
            )
        }

        val systemPrompt = """
            You are an expert clinical psychologist and well-being data analyst specializing in CBT and anxiety management.
            Analyze the user's weekly worries, mood shifts, and reflection session frequency to produce a comprehensive Weekly Wellness Report.
            
            Return a JSON object matching this structure EXACTLY:
            {
              "topEmotion": "The most dominant emotion name (e.g. 'Anxiety' or 'Stress')",
              "recurringThemes": "Identify 2-3 recurring core themes or fears found across these worries.",
              "aiWeeklySummary": "A warm, supportive, and insightful analysis of the user's week of reflection, highlighting their progress in managing anxiety, parking thoughts, and regaining calm control.",
              "progressTier": "One title from: 'Mindful Champion', 'Thriving Resilience', 'Growing Calm', 'Steadily Practicing'",
              "anxietyProgressScore": integer between 60 and 98 reflecting their anxiety management progress,
              "keyMilestones": "2-3 bullet points starting with • detailing tangible cognitive progress this week",
              "nextWeekRecommendations": "2-3 actionable bullet points starting with • with CBT practices to focus on next week"
            }
            Do NOT enclose in markdown blocks. Return raw JSON.
        """.trimIndent()

        val userPrompt = """
            Weekly Mental Wellness Report Context:
            - Recorded Worries Count: ${worries.size}
            - Completed Worry Time Sessions: $sessionCount
            - Total Mindful Reflection Time: $totalMinutes minutes
            - Average Starting Mood Score (1=Anxious, 5=Peaceful): ${"%.1f".format(avgPreMood)}
            - Average Ending Mood Score (1=Anxious, 5=Peaceful): ${"%.1f".format(avgPostMood)}
            - Anxiety-to-Calm Relief Transition Rate: $reliefRate%
            
            Recorded Worries:
            ${if (worries.isEmpty()) "None recorded this week." else worries.joinToString("\n") { "- ${it.first}: ${it.second}" }}
            
            Recent Session Mood Transitions:
            ${if (moodLogSummaries.isEmpty()) "Standard reflection check-ins." else moodLogSummaries.joinToString("\n") { "• $it" }}
        """.trimIndent()

        try {
            val request = GenerateContentRequest(
                contents = listOf(Content(parts = listOf(Part(text = userPrompt)))),
                generationConfig = GenerationConfig(responseMimeType = "application/json", temperature = 0.5f),
                systemInstruction = Content(parts = listOf(Part(text = systemPrompt)))
            )

            val response = RetrofitClient.service.generateContent(apiKey, request)
            val jsonText = response.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text
            if (jsonText != null) {
                val cleanJson = jsonText.replace("```json", "").replace("```", "").trim()
                val parsed = weeklyAdapter.fromJson(cleanJson)
                if (parsed != null) {
                    return@withContext parsed
                }
            }
            getFallbackWeeklyInsight(worries, sessionCount, totalMinutes, avgPreMood, avgPostMood, reliefRate)
        } catch (e: Exception) {
            getFallbackWeeklyInsight(worries, sessionCount, totalMinutes, avgPreMood, avgPostMood, reliefRate)
        }
    }

    private fun getFallbackAnalysis(title: String, text: String): WorryAnalysisResult {
        val lowerText = (title + " " + text).lowercase()
        return when {
            lowerText.contains("money") || lowerText.contains("cash") || lowerText.contains("finance") || lowerText.contains("pay") -> {
                WorryAnalysisResult(
                    emotion = "Stress",
                    confidence = 0.85f,
                    category = "Finance",
                    rootCause = "Concern regarding financial security, budgeting controls, or future resource limits.",
                    cognitiveDistortion = "Catastrophizing (picturing severe debt or financial failure over a standard monthly expense).",
                    reflectionQuestions = listOf(
                        "What is your immediate budget look like, and are you mistaking a short-term cost for a long-term deficit?",
                        "What concrete control step can you take today (e.g., tracking current transactions) rather than stressing over next year?",
                        "If a friend told you about this concern, would you advise them to panic or make a simple step-by-step plan?"
                    ),
                    isActionable = true,
                    actionableSteps = listOf(
                        "List your primary actual expenses for the month to review real numbers.",
                        "Allocate 15 minutes this Thursday to automate a small savings transfer.",
                        "Research secondary income sources or budget adjustment strategies over the next month."
                    ),
                    acceptanceStrategy = null
                )
            }
            lowerText.contains("work") || lowerText.contains("job") || lowerText.contains("boss") || lowerText.contains("career") || lowerText.contains("office") -> {
                WorryAnalysisResult(
                    emotion = "Anxiety",
                    confidence = 0.90f,
                    category = "Career",
                    rootCause = "Fear of professional inadequacy, negative evaluation from superiors, or fear of career stagnation.",
                    cognitiveDistortion = "Mind Reading (assuming your manager is disappointed with you because of a brief email or slow reply).",
                    reflectionQuestions = listOf(
                        "Do you have concrete facts showing poor performance, or are you filling silences with self-doubt?",
                        "Does your manager’s reaction typically depend on more than just recent small mistakes?",
                        "What evidence supports that you are capable and doing your best?"
                    ),
                    isActionable = true,
                    actionableSteps = listOf(
                        "Draft a respectful follow-up email or request a 5-minute align call.",
                        "Write down three professional objectives you accomplished successfully this month.",
                        "Establish a healthy boundary to completely close work emails after 6:00 PM."
                    ),
                    acceptanceStrategy = null
                )
            }
            lowerText.contains("health") || lowerText.contains("doctor") || lowerText.contains("sick") || lowerText.contains("pain") || lowerText.contains("hospital") -> {
                WorryAnalysisResult(
                    emotion = "Fear",
                    confidence = 0.88f,
                    category = "Health",
                    rootCause = "Fear of physical illness, loss of body controls, or medical uncertainty.",
                    cognitiveDistortion = "Fortune Telling (predicting a worst-case medical diagnosis based on minor physical symptoms).",
                    reflectionQuestions = listOf(
                        "Are you searching symptoms on Google and expecting extreme results?",
                        "What are other common, harmless explanations for how you feel?",
                        "How can you ground yourself in your current body's actual sensations without over-analyzing?"
                    ),
                    isActionable = false,
                    actionableSteps = null,
                    acceptanceStrategy = "Practice soft progressive muscle relaxation (PMR), focus your breath on counts of 4, and let temporary physical sensations pass naturally."
                )
            }
            else -> {
                WorryAnalysisResult(
                    emotion = "Anxiety",
                    confidence = 0.75f,
                    category = "Other",
                    rootCause = "Sensing general loss of control or fear of unpredictable difficulties ahead.",
                    cognitiveDistortion = "Overgeneralization (believing that because one event didn't go perfectly, everything else is compromised).",
                    reflectionQuestions = listOf(
                        "Is this event fully inside your circle of direct control, or are you carrying weight that belongs elsewhere?",
                        "What is the most likely middle-ground outcome rather than the worst-case scenario?",
                        "Can you accept a degree of healthy uncertainty to enjoy the present moment?"
                    ),
                    isActionable = false,
                    actionableSteps = null,
                    acceptanceStrategy = "Gently refocus your energy on a physical task right in front of you. Observe five blue things and count three slow deep belly breaths."
                )
            }
        }
    }

    private fun getFallbackDailySummary(worries: List<Pair<String, String>>): String {
        if (worries.isEmpty()) return "No worries recorded today. Your mind is beautifully clear and present."
        val categories = worries.map { "concern" }
        return "Today you checked in with ${worries.size} worries. The overarching themes center around managing expectations, stabilizing daily rhythms, and separating immediate actions from healthy acceptance. Taking time to list them shows incredible self-care."
    }

    private fun getFallbackWeeklyInsight(
        worries: List<Pair<String, String>>,
        sessionCount: Int = 0,
        totalMinutes: Int = 0,
        avgPreMood: Float = 2.0f,
        avgPostMood: Float = 4.0f,
        reliefRate: Int = 80
    ): WeeklyAnalysisResult {
        val score = when {
            sessionCount >= 5 && reliefRate >= 70 -> 88
            sessionCount >= 3 -> 78
            sessionCount >= 1 -> 70
            else -> 65
        }
        val tier = when {
            score >= 85 -> "Mindful Champion"
            score >= 75 -> "Thriving Resilience"
            score >= 68 -> "Growing Calm"
            else -> "Steadily Practicing"
        }

        val topEmotion = if (worries.isEmpty()) "Calm" else "Anxiety"
        val themes = if (worries.isEmpty()) {
            "Maintaining present-moment awareness, mental stillness, and daily self-compassion."
        } else {
            "Managing future-oriented uncertainty, balancing daily commitments, and separating immediate actions from healthy acceptance."
        }

        val summary = if (worries.isEmpty()) {
            "Outstanding weekly practice! You dedicated $totalMinutes minutes to $sessionCount mindfulness sessions. Your practice of intentional presence is keeping your mental space light and clear."
        } else {
            "This week you completed $sessionCount reflection sessions totaling $totalMinutes minutes. Your emotional check-ins achieved a $reliefRate% calming relief rate, successfully de-escalating starting tension into grounded clarity. You have proven that worries do not need to dictate your day."
        }

        return WeeklyAnalysisResult(
            topEmotion = topEmotion,
            recurringThemes = themes,
            aiWeeklySummary = summary,
            progressTier = tier,
            anxietyProgressScore = score,
            keyMilestones = "• Completed $sessionCount reflection sessions ($totalMinutes min in designated zone)\n• Achieved $reliefRate% anxiety relief rate across logged check-ins\n• Successfully parked intrusive thoughts during daytime hours",
            nextWeekRecommendations = "• Maintain your consistent 15-20 min scheduled worry window\n• Take 3 diaphragmatic breaths before opening your Worry Inbox\n• Practice the 10-minute actionable vs acceptance rule for each worry"
        )
    }

    /**
     * Sends a multi-turn chat message to Gemini for mental wellbeing and Worry Time guidance.
     */
    suspend fun sendChatMessage(
        conversationHistory: List<com.example.data.model.ChatMessage>,
        userMessage: String,
        role: com.example.data.model.ChatCompanionRole,
        worryTime: String = "18:00",
        worryZone: String = "Living Room"
    ): String = withContext(Dispatchers.IO) {
        val apiKey = BuildConfig.GEMINI_API_KEY
        if (apiKey.isEmpty() || apiKey == "MY_GEMINI_API_KEY") {
            Log.w(TAG, "Gemini API Key is placeholder. Using offline empathetic CBT response.")
            return@withContext getFallbackChatResponse(userMessage, role, worryTime)
        }

        val systemInstructionText = """
            You are "Worry Companion", a compassionate, CBT-informed mental health and anxiety management guide for the "Worry Time" app.
            
            Current Mode: ${role.title} (${role.subtitle})
            Role Specifics: ${role.promptRoleDescription}
            User's Scheduled Worry Time: $worryTime
            User's Dedicated Worry Zone: $worryZone
            
            Core Principles:
            1. Validate emotions with warmth, kindness, and psychological safety. Avoid robotic or cold phrasing.
            2. Reinforce the Worry Time technique: when worries intrude during the day, we write them down ("park them") and postpone dwelling on them until our designated Worry Time ($worryTime).
            3. Keep responses conversational, concise (2-4 short paragraphs maximum or bullet points), easily digestible for someone feeling overwhelmed.
            4. Help identify cognitive distortions (e.g., catastrophizing, mind-reading, fortune-telling) with gentle curiosity rather than judgment.
            5. Provide interactive grounding exercises (like 5-4-3-2-1 sensory checks or 4-7-8 breathing) if the user describes acute stress or panic.
            6. Suggest a clear 1-line title if they want to park a specific worry.
        """.trimIndent()

        // Build contents for multi-turn history (up to last 10 messages for context)
        val contents = mutableListOf<Content>()
        val recentHistory = conversationHistory.takeLast(10)
        
        for (msg in recentHistory) {
            when (msg.sender) {
                com.example.data.model.ChatSender.USER -> {
                    contents.add(Content(parts = listOf(Part(text = msg.text)), role = "user"))
                }
                com.example.data.model.ChatSender.BOT -> {
                    contents.add(Content(parts = listOf(Part(text = msg.text)), role = "model"))
                }
                com.example.data.model.ChatSender.SYSTEM -> {
                    // Skip system tags or append as user context
                }
            }
        }
        
        // Add current user message
        contents.add(Content(parts = listOf(Part(text = userMessage)), role = "user"))

        try {
            val request = GenerateContentRequest(
                contents = contents,
                generationConfig = GenerationConfig(temperature = 0.7f, maxOutputTokens = 600),
                systemInstruction = Content(parts = listOf(Part(text = systemInstructionText)))
            )

            val response = RetrofitClient.service.generateContentWithModel(
                model = "gemini-2.5-flash",
                apiKey = apiKey,
                request = request
            )

            val reply = response.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text?.trim()
            if (!reply.isNullOrEmpty()) {
                return@withContext reply
            }
            getFallbackChatResponse(userMessage, role, worryTime)
        } catch (e: Exception) {
            Log.e(TAG, "Gemini Chat API call error: ${e.message}", e)
            getFallbackChatResponse(userMessage, role, worryTime)
        }
    }

    private fun getFallbackChatResponse(
        userMessage: String,
        role: com.example.data.model.ChatCompanionRole,
        worryTime: String
    ): String {
        val lower = userMessage.lowercase()
        return when {
            lower.contains("5-4-3-2-1") || lower.contains("ground") || lower.contains("panic") || lower.contains("breathe") || role == com.example.data.model.ChatCompanionRole.GROUNDING_GUIDE -> {
                """
                🌿 Let's pause and ground ourselves right now with the **5-4-3-2-1 Sensory Exercise**:

                Take a slow, deep breath in through your nose for 4 seconds... and let it out gently. Now look around your space:
                • 👁️ **5 things you can see** (e.g., a lamp, a shadow, your phone, the floor, a picture)
                • ✋ **4 things you can touch/feel** (e.g., the texture of your shirt, the surface of the desk, feet on the floor)
                • 👂 **3 things you can hear** (e.g., distant traffic, hum of a fan, your own breath)
                • 👃 **2 things you can smell** (e.g., fresh air, coffee, your hand soap)
                • 👅 **1 thing you can taste** (e.g., mint, water, or the clean taste of your mouth)

                Notice how your body is safe in this exact second. What is one thing you can see right now?
                """.trimIndent()
            }
            lower.contains("park") || lower.contains("postpone") || lower.contains("stop thinking") || lower.contains("can't stop") || role == com.example.data.model.ChatCompanionRole.PARK_AND_DEFER -> {
                """
                I hear how heavy and urgent this thought feels right now. Remember: **your brain wants to solve it immediately, but dwelling on it now won't resolve it faster.**

                📌 **Let's park this worry together:**
                1. Give this worry a quick name (e.g., *"Concern about upcoming presentation"*).
                2. Tap the **Park as Worry** button below to deposit it safely in your Worry Inbox.
                3. Tell your mind: *"I've safely stored this. I will give it my full attention at $worryTime in my Worry Zone."*

                Would you like me to help you summarize this into a quick 1-line note to park?
                """.trimIndent()
            }
            lower.contains("reframe") || lower.contains("distortion") || lower.contains("worst case") || lower.contains("catastroph") || role == com.example.data.model.ChatCompanionRole.THOUGHT_REFRAMER -> {
                """
                Let's put on our **Thought Detective** hat and look at this thought with gentle curiosity 🔍.

                Often our anxious mind jumps to:
                • **Catastrophizing**: Assuming the worst possible outcome will definitely happen.
                • **Fortune Telling**: Predicting future disaster without solid proof.
                • **Mind Reading**: Assuming others are thinking negatively of us.

                Ask yourself:
                1. *"What is the concrete factual evidence for and against this fear?"*
                2. *"What is a more realistic, middle-ground outcome?"*
                3. *"If a good friend was facing this, what loving advice would I give them?"*

                Tell me more about what your mind is telling you will happen.
                """.trimIndent()
            }
            lower.contains("session") || lower.contains("review") || role == com.example.data.model.ChatCompanionRole.SESSION_COACH -> {
                """
                Welcome to your **Worry Time Coaching**! ⏱️

                During your session, we use the **Action vs. Acceptance Filter**:
                • 🛠️ **Actionable**: Is there a concrete step within your control you can do in under 10 minutes or schedule for this week?
                • 🌊 **Non-Actionable (Uncontrollable)**: Is this about future unknowns, other people's choices, or past events? For these, we practice intentional acceptance and letting go.

                Which worry would you like to explore first today?
                """.trimIndent()
            }
            else -> {
                """
                Thank you for sharing that with me. It is completely normal and human to feel uncertain or overwhelmed when thoughts begin to swirl.

                Remember the core rule of **Worry Time**: You don't have to carry this worry all day. By acknowledging it, writing it down, and giving yourself permission to postpone it until $worryTime, you protect your peace right now.

                How can I support you most in this moment?
                • 🌿 **Do a quick 2-minute grounding exercise**
                • 📥 **Park this worry into your Inbox**
                • 🔍 **Reframe this specific thought together**
                """.trimIndent()
            }
        }
    }
}
