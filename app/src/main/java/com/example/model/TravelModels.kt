package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class TravelerProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val city: String = "",
    val emergencyContact: String = "",
    val bio: String = "",
    val photoUrl: String = "",
    val avatarBase64: String = "",
    val preferredTourismTypes: List<String> = emptyList(),
    val points: Long = 0L,
    val level: String = "Explorador Inicial",
    val remindersEnabled: Boolean = true,
    val offersEnabled: Boolean = true,
    val communityAlertsEnabled: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class TripDay(
    val dayNumber: Int = 1,
    val title: String = "",
    val estimatedDuration: String = "",
    val activities: List<String> = emptyList(),
    val tips: String = ""
) {
    fun toFirestoreMap(): Map<String, Any> = mapOf(
        "dayNumber" to dayNumber,
        "title" to title,
        "estimatedDuration" to estimatedDuration,
        "activities" to activities,
        "tips" to tips
    )
}

@Keep
@IgnoreExtraProperties
data class TripPlan(
    @DocumentId val id: String = "",
    val userId: String = "",
    val destination: String = "",
    val region: String = "",
    val startDate: String = "",
    val endDate: String = "",
    val daysCount: Long = 1L,
    val travelersCount: Long = 1L,
    val budgetClp: Long = 0L,
    val tourismType: String = "",
    val preferences: String = "",
    val summary: String = "",
    val recommendedHotels: List<String> = emptyList(),
    val recommendedRestaurants: List<String> = emptyList(),
    val days: List<TripDay> = emptyList(),
    val estimatedTotalTime: String = "",
    val favorite: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PassportStamp(
    @DocumentId val id: String = "",
    val userId: String = "",
    val destinationId: String = "",
    val destinationName: String = "",
    val region: String = "",
    val badgeTitle: String = "",
    val pointsAwarded: Long = 100L,
    val notes: String = "",
    @ServerTimestamp val unlockedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class TravelMemory(
    @DocumentId val id: String = "",
    val userId: String = "",
    val destinationName: String = "",
    val title: String = "",
    val caption: String = "",
    val travelDate: String = "",
    val imageBase64: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

enum class NotificationCategory(val label: String) {
    REMINDER("Recordatorio"),
    ACTIVITY("Actividad"),
    BENEFIT("Beneficio"),
    ALERT("Aviso");

    companion object {
        fun fromRaw(raw: String): NotificationCategory =
            entries.firstOrNull { it.name == raw } ?: REMINDER
    }
}

@Keep
@IgnoreExtraProperties
data class TravelNotification(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val message: String = "",
    val category: String = NotificationCategory.REMINDER.name,
    val readFlag: Boolean = false,
    val scheduledLabel: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CommunityPost(
    @DocumentId val id: String = "",
    val authorId: String = "",
    val authorName: String = "",
    val destinationName: String = "",
    val region: String = "",
    val title: String = "",
    val experienceText: String = "",
    val recommendationTip: String = "",
    val rating: Long = 5L,
    val helpfulCount: Long = 0L,
    val likedByUids: List<String> = emptyList(),
    val imageBase64: String = "",
    val visibility: String = "public",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}
