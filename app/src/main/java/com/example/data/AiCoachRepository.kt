package com.example.data

import android.util.Log
import com.example.core.DateUtils
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "AiCoachRepo"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

class AiCoachRepository {

    private val coachSystemInstruction: Content = content {
        text(
            "You are Aura, an elite, sharp, supportive Gen Z-coded 2027 AI goal coach. " +
                "Your vibe is warm, witty, grounded, and hyper-practical — zero cringe buzzwords, zero corporate fluff. " +
                "Give concrete daily action steps, tight time-blocks, and momentum strategies tailored to the user's " +
                "actual 2027 goals, streaks, and days remaining until December 31, 2027."
        )
    }

    private val dailyPlanSchema = Schema.obj(
        properties = mapOf(
            "headline" to Schema.string(description = "Short punchy Gen Z daily headline under 10 words"),
            "pepTalk" to Schema.string(description = "1-2 sentences of sharp motivation tailored to their countdown and streak"),
            "tasks" to Schema.array(
                description = "4 to 5 concrete high-leverage daily action items",
                items = Schema.obj(
                    properties = mapOf(
                        "title" to Schema.string(description = "Actionable task title under 8 words"),
                        "reason" to Schema.string(description = "Why this accelerates their 2027 goal ASAP"),
                        "timeOfDay" to Schema.enumeration(
                            values = listOf("MORNING", "AFTERNOON", "EVENING", "ANYTIME"),
                            description = "Best slot of day"
                        ),
                        "durationMinutes" to Schema.integer(description = "Realistic minutes needed (5-120)"),
                        "goalTitle" to Schema.string(description = "Matching goal title or General Discipline")
                    )
                )
            )
        )
    )

    private fun createChatModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            systemInstruction = coachSystemInstruction,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )

    private fun createPlanModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            systemInstruction = coachSystemInstruction,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = dailyPlanSchema
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )

    // Lazy initialization avoids evaluating Firebase.ai before App Check setup completes.
    private val primaryChatModel by lazy {
        createChatModel("gemini-4-hydrogen", ThinkingLevel.LOW)
    }
    private val fallbackChatModel by lazy {
        createChatModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL)
    }
    private val primaryPlanModel by lazy {
        createPlanModel("gemini-4-hydrogen", ThinkingLevel.LOW)
    }
    private val fallbackPlanModel by lazy {
        createPlanModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL)
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    private fun buildContextSnapshot(
        profile: UserProfile?,
        goals: List<Goal2027>,
        habits: List<HabitItem>
    ): String {
        val countdown = DateUtils.countdownToEndOf2027()
        val today = DateUtils.todayIso()
        val doneToday = habits.count { today in it.completedDates }
        val goalsText = if (goals.isEmpty()) {
            "No specific goals entered yet."
        } else {
            goals.joinToString("\n") { g ->
                "- ${g.title} [${g.categoryEnum.label}]: ${DateUtils.formatCompactNumber(g.currentValue)} / ${DateUtils.formatCompactNumber(g.targetValue)} ${g.unit} (${(g.progress * 100).toInt()}%)"
            }
        }
        val habitsText = if (habits.isEmpty()) {
            "No daily habits logged yet."
        } else {
            habits.take(10).joinToString("\n") { h ->
                val checked = if (today in h.completedDates) "DONE" else "PENDING"
                "- ${h.title} ($checked, streak ${h.streak}d)"
            }
        }
        return """
            User: ${profile?.name?.ifBlank { "Builder" } ?: "Builder"} from ${profile?.country?.ifBlank { "Earth" } ?: "Earth"}
            Era vibe: ${profile?.vibe ?: "Soft Discipline"}
            Current streak: ${profile?.streakCount ?: 0} days (longest: ${profile?.longestStreak ?: 0})
            Time left until end of 2027: ${countdown.days} days, ${countdown.hours} hours
            Today's date: $today
            Today's habit progress: $doneToday/${habits.size}
            2027 Goals:
            $goalsText
            Current Habits:
            $habitsText
        """.trimIndent()
    }

    suspend fun generateDailyGamePlan(
        profile: UserProfile?,
        goals: List<Goal2027>,
        habits: List<HabitItem>
    ): DailyPlanResult {
        val context = buildContextSnapshot(profile, goals, habits)
        val prompt = """
            Build a high-leverage DAILY GAME PLAN for today so this user reaches their 2027 goals ASAP.
            Base every task tightly on their goals and current progress.
            $context
        """.trimIndent()

        val jsonString = runWithFallback(primaryPlanModel, fallbackPlanModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString()
        }

        if (jsonString.isBlank()) {
            throw IllegalStateException("AI Coach returned an empty game plan. Please try again.")
        }

        val json = JSONObject(jsonString)
        val headline = json.optString("headline", "Lock In Mode Activated")
        val pepTalk = json.optString("pepTalk", "Small daily reps stack fast before 2027 ends.")
        val tasksArr = json.optJSONArray("tasks")
        val tasks = mutableListOf<DailyPlanTask>()
        if (tasksArr != null) {
            for (i in 0 until tasksArr.length()) {
                val obj = tasksArr.optJSONObject(i) ?: continue
                tasks.add(
                    DailyPlanTask(
                        title = obj.optString("title", "Focus block").take(100),
                        reason = obj.optString("reason", "Builds momentum toward your goal"),
                        timeOfDay = HabitTimeOfDay.fromRaw(obj.optString("timeOfDay")),
                        durationMinutes = obj.optInt("durationMinutes", 25).coerceIn(5, 180),
                        goalTitle = obj.optString("goalTitle", "General Discipline")
                    )
                )
            }
        }
        return DailyPlanResult(headline = headline, pepTalk = pepTalk, tasks = tasks)
    }

    suspend fun streamCoachReply(
        history: List<ChatMessage>,
        userPrompt: String,
        profile: UserProfile?,
        goals: List<Goal2027>,
        habits: List<HabitItem>,
        onPartial: (String) -> Unit
    ): String {
        val context = buildContextSnapshot(profile, goals, habits)
        val sdkHistory = history.takeLast(12).map { msg ->
            content(role = msg.role) { text(msg.text) }
        }
        val contextualMessage = if (history.isEmpty()) {
            "User context:\n$context\n\nUser asks: $userPrompt"
        } else {
            "[Updated snapshot: $context]\n\n$userPrompt"
        }

        return runWithFallback(primaryChatModel, fallbackChatModel) { model ->
            val chat = model.startChat(history = sdkHistory)
            val accumulated = StringBuilder()
            chat.sendMessageStream(contextualMessage).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    accumulated.append(delta)
                    onPartial(accumulated.toString())
                }
            }
            val result = accumulated.toString()
            if (result.isBlank()) {
                throw IllegalStateException("AI Coach returned an empty reply.")
            }
            result
        }
    }
}
