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
    val aiWeeklySummary: String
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
    suspend fun generateWeeklyInsight(worries: List<Pair<String, String>>): WeeklyAnalysisResult = withContext(Dispatchers.IO) {
        val apiKey = BuildConfig.GEMINI_API_KEY
        if (apiKey.isEmpty() || apiKey == "MY_GEMINI_API_KEY" || worries.isEmpty()) {
            return@withContext getFallbackWeeklyInsight(worries)
        }

        val systemPrompt = """
            You are an expert well-being data analyst. Analyze multiple worries from the past week.
            Return a JSON object matching this structure EXACTLY:
            {
              "topEmotion": "The most dominant emotion name (e.g. 'Anxiety' or 'Stress')",
              "recurringThemes": "Identify 2-3 recurring core themes or fears found across these worries.",
              "aiWeeklySummary": "A warm, supportive summary paragraph of the user's week of reflection, highlighting their progress in putting worries aside and focusing on what fits within their control."
            }
            Do NOT enclose in markdown blocks. Return raw JSON.
        """.trimIndent()

        val userPrompt = """
            Analyze these weekly worries:
            ${worries.joinToString("\n") { "- ${it.first}: ${it.second}" }}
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
            getFallbackWeeklyInsight(worries)
        } catch (e: Exception) {
            getFallbackWeeklyInsight(worries)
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

    private fun getFallbackWeeklyInsight(worries: List<Pair<String, String>>): WeeklyAnalysisResult {
        return WeeklyAnalysisResult(
            topEmotion = "Anxiety",
            recurringThemes = "Managing future-oriented uncertainty, professional and social performance, and wanting to secure immediate outcomes.",
            aiWeeklySummary = "This week, you took intentional control of your mental well-being by parking your worries until Worry Time. By observing themes of overgeneralization, you are teaching your mind that thoughts are not facts. Keep trusting this process."
        )
    }
}
