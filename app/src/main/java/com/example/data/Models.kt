package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class SubscriptionStatus {
    FREE, ACTIVE, DEMO;

    companion object {
        fun fromRaw(raw: String?): SubscriptionStatus =
            entries.firstOrNull { it.name == raw } ?: FREE
    }
}

enum class GoalCategory(val label: String, val defaultUnit: String) {
    FITNESS("Fitness", "workouts"),
    WEALTH("Wealth", "USD"),
    CAREER("Career", "milestones"),
    MINDSET("Mindset", "days"),
    TRAVEL("Travel", "trips"),
    CREATIVE("Creative", "projects"),
    LIFESTYLE("Lifestyle", "habits");

    companion object {
        fun fromRaw(raw: String?): GoalCategory =
            entries.firstOrNull { it.name == raw } ?: LIFESTYLE
    }
}

enum class HabitTimeOfDay(val label: String) {
    MORNING("Morning"),
    AFTERNOON("Afternoon"),
    EVENING("Evening"),
    ANYTIME("Anytime");

    companion object {
        fun fromRaw(raw: String?): HabitTimeOfDay =
            entries.firstOrNull { it.name == raw } ?: ANYTIME
    }
}

enum class BucketCategory(val label: String) {
    TRAVEL("Travel"),
    WEALTH("Wealth"),
    FITNESS("Fitness"),
    CREATIVE("Creative"),
    LIFESTYLE("Lifestyle"),
    CORE_MEMORY("Core Memory");

    companion object {
        fun fromRaw(raw: String?): BucketCategory =
            entries.firstOrNull { it.name == raw } ?: CORE_MEMORY
    }
}

enum class VisionTemplate(
    val label: String,
    val subtitle: String,
    val defaultAffirmations: List<String>
) {
    COQUETTE_PASTEL(
        label = "Coquette 2027",
        subtitle = "Soft pink, torn-paper & bow aesthetic",
        defaultAffirmations = listOf("Discipline.", "11:11", "Consistency", "Dream Life", "Be Kind")
    ),
    EDITORIAL_SCRAPBOOK(
        label = "Scrapbook Collage",
        subtitle = "Dense Pinterest grid & cutout title",
        defaultAffirmations = listOf("Get Sh*t Done.", "Stick to the plan.", "Follow that dream")
    ),
    MANIFEST_DARK(
        label = "Manifest Dark",
        subtitle = "Moody espresso, gold & glowing neon",
        defaultAffirmations = listOf("CONSISTENCY", "YOU VS YOU", "Money works for me.", "My era.")
    );

    companion object {
        fun fromRaw(raw: String?): VisionTemplate =
            entries.firstOrNull { it.name == raw } ?: COQUETTE_PASTEL
    }
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val phone: String = "",
    val email: String = "",
    val country: String = "",
    val vibe: String = "Soft Discipline",
    val quizCompleted: Boolean = false,
    val subscriptionStatus: String = SubscriptionStatus.FREE.name,
    val cashfreeOrderId: String = "",
    val cashfreeCurrency: String = "USD",
    val paidAmount: Double = 0.0,
    val streakCount: Long = 0L,
    val longestStreak: Long = 0L,
    val lastCheckInDate: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val statusEnum: SubscriptionStatus
        get() = SubscriptionStatus.fromRaw(subscriptionStatus)
    val hasUnlockedAccess: Boolean
        get() = statusEnum == SubscriptionStatus.ACTIVE || statusEnum == SubscriptionStatus.DEMO
}

@Keep
@IgnoreExtraProperties
data class Goal2027(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val category: String = GoalCategory.LIFESTYLE.name,
    val targetValue: Double = 100.0,
    val currentValue: Double = 0.0,
    val unit: String = "steps",
    val notes: String = "",
    val archived: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val categoryEnum: GoalCategory
        get() = GoalCategory.fromRaw(category)
    val progress: Float
        get() = if (targetValue <= 0.0) 0f else (currentValue / targetValue).toFloat().coerceIn(0f, 1f)
}

@Keep
@IgnoreExtraProperties
data class HabitItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val goalId: String = "",
    val goalTitle: String = "",
    val timeOfDay: String = HabitTimeOfDay.ANYTIME.name,
    val completedDates: List<String> = emptyList(),
    val streak: Long = 0L,
    val aiSuggested: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val timeEnum: HabitTimeOfDay
        get() = HabitTimeOfDay.fromRaw(timeOfDay)
}

@Keep
@IgnoreExtraProperties
data class BucketItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val category: String = BucketCategory.CORE_MEMORY.name,
    val quarter: String = "Q2 2027",
    val notes: String = "",
    val completed: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val categoryEnum: BucketCategory
        get() = BucketCategory.fromRaw(category)
}

@Keep
@IgnoreExtraProperties
data class VisionBoardMeta(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "2027 Vision",
    val templateId: String = VisionTemplate.COQUETTE_PASTEL.name,
    val affirmations: List<String> = emptyList(),
    val photoCount: Long = 0L,
    val localImagePath: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val templateEnum: VisionTemplate
        get() = VisionTemplate.fromRaw(templateId)
}

data class DailyPlanTask(
    val title: String,
    val reason: String,
    val timeOfDay: HabitTimeOfDay,
    val durationMinutes: Int,
    val goalTitle: String
)

data class DailyPlanResult(
    val headline: String,
    val pepTalk: String,
    val tasks: List<DailyPlanTask>
)

data class ChatMessage(
    val id: String,
    val role: String, // "user" or "model"
    val text: String,
    val streaming: Boolean = false
)

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}
