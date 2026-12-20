package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

fun todayIsoDate(): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

fun yesterdayIsoDate(): String =
    SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(System.currentTimeMillis() - 86_400_000L))

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val appName: String = "BLUE",
    val displayName: String = "BESTIE",
    val streakCount: Long = 0L,
    val bestStreak: Long = 0L,
    val lastActiveDate: String = "",
    val totalTasksCompleted: Long = 0L,
    val totalFocusMinutes: Long = 0L,
    val notificationIntensity: String = "sassy",
    val reminderTimes: List<String> = listOf("09:30", "15:00", "21:00"),
    val selectedTopics: List<String> = listOf("coding", "AI", "design"),
    val wallpaperPreset: String = "blue_grain",
    val sfxMuted: Boolean = false,
    val themeMuted: Boolean = false,
    val themeVolume: Double = 0.55,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class StickerTask(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val startTime: String = "09:00",
    val endTime: String = "10:00",
    val sticker: String = "heart",
    val category: String = "Vibes",
    val completed: Boolean = false,
    val completedDate: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FocusGoal(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "Learn to code 2 hours",
    val targetMinutes: Long = 120L,
    val elapsedSeconds: Long = 0L,
    val goalDate: String = "",
    val sticker: String = "star",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FunnyReminder(
    @DocumentId val id: String = "",
    val userId: String = "",
    val message: String = "",
    val intensity: String = "sassy",
    val enabled: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class LearnCard(
    @DocumentId val id: String = "",
    val userId: String = "",
    val topic: String = "coding",
    val headline: String = "",
    val tldr: String = "",
    val funFact: String = "",
    val tryThis: String = "",
    val saved: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class StyleSuggestion(
    @DocumentId val id: String = "",
    val userId: String = "",
    val category: String = "Outfit",
    val title: String = "",
    val description: String = "",
    val paletteNote: String = "",
    val sticker: String = "lips",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

sealed interface AiTaskState<out T> {
    data object Idle : AiTaskState<Nothing>
    data object Loading : AiTaskState<Nothing>
    data class Success<T>(val data: T) : AiTaskState<T>
    data class Error(val message: String) : AiTaskState<Nothing>
}

data class CertificateMilestone(
    val id: String,
    val title: String,
    val subtitle: String,
    val badgeText: String,
    val requiredDays: Long,
    val unlocked: Boolean,
    val kind: String // "streak" or "code"
)

object BlueCatalog {
    val STICKERS = listOf("heart", "star", "tulip", "bang", "lips", "sparkle", "bear", "bandage")
    val CATEGORIES = listOf("All", "Code", "Study", "Self-Care", "Vibes", "Chores")
    val TASK_CATEGORIES = listOf("Code", "Study", "Self-Care", "Vibes", "Chores")
    val TOPICS = listOf("coding", "AI", "design", "psychology", "money", "music", "internet history", "fashion")
    val INTENSITIES = listOf("soft", "sassy", "chaos")
    val WALLPAPERS = listOf(
        "blue_grain" to "Blue Zine",
        "cream_scrap" to "Cream Paper",
        "chrome_y2k" to "Liquid Chrome",
        "custom" to "My Photo"
    )

    val DEFAULT_MESSAGES = mapOf(
        "soft" to listOf(
            "hey angel, drink water and check off one tiny thing today",
            "gentle reminder: 10 mins of coding still counts!! you're doing cute",
            "stretch those shoulders diva, your future self is cheering"
        ),
        "sassy" to listOf(
            "BESTIE... that to-do list isn't gonna check itself off. lock in pls",
            "okay main character, 25 mins of code THEN you can scroll",
            "not you staring at the wall again?? open the IDE icon"
        ),
        "chaos" to listOf(
            "BABEEE... JUST GET ON WORK. GO FINISH THAT JAVASCRIPT COURSE. DIVAAA??",
            "EMERGENCY!! YOUR PIXEL HEARTS ARE CRYING. CODE FOR 15 MINS RN",
            "STOP. BREATHE. CLOSE TIKTOK. SLAY YOUR STREAK BEFORE MIDNIGHT"
        )
    )

    fun stickerLabel(key: String): String = when (key) {
        "heart" -> "Heart"
        "star" -> "Chrome Star"
        "tulip" -> "Tulips"
        "bang" -> "Alert !!"
        "lips" -> "Halftone Lips"
        "sparkle" -> "Sparkle"
        "bear" -> "Teddy"
        "bandage" -> "Band-Aid"
        else -> "Heart"
    }
}
