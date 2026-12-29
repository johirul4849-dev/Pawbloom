package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "Pet Parent",
    val email: String = "",
    val preferredUnit: String = "metric",
    val preferredLanguage: String = "en",
    val themeMode: String = "system",
    val notificationsEnabled: Boolean = true,
    val streakDays: Long = 0L,
    val favoritePetId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PetProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val species: String = "Cat",
    val breed: String = "",
    val gender: String = "Female",
    val birthDate: String = "",
    val weightKg: Double = 0.0,
    val color: String = "",
    val microchip: String = "",
    val allergies: String = "",
    val medicalConditions: String = "",
    val vetName: String = "",
    val vetPhone: String = "",
    val vetClinic: String = "",
    val notes: String = "",
    val photoUri: String = "",
    val avatarKey: String = "cat_british",
    val favorite: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CareTask(
    @DocumentId val id: String = "",
    val userId: String = "",
    val petId: String = "",
    val petName: String = "",
    val category: String = "FEEDING",
    val title: String = "",
    val detail: String = "",
    val foodType: String = "",
    val quantityLabel: String = "",
    val scheduledTime: String = "08:00",
    val repeatLabel: String = "Daily",
    val status: String = "PENDING",
    val lastCompletedDate: String = "",
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class HealthRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val petId: String = "",
    val petName: String = "",
    val recordType: String = "VACCINE",
    val title: String = "",
    val recordDate: String = "",
    val nextDueDate: String = "",
    val description: String = "",
    val weightKg: Double? = null,
    val attachmentUri: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PetSupply(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val category: String = "Food",
    val quantityLabel: String = "1 bag",
    val remainingPercent: Long = 100L,
    val purchaseDate: String = "",
    val replacementDate: String = "",
    val shoppingNeeded: Boolean = false,
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CareLog(
    @DocumentId val id: String = "",
    val userId: String = "",
    val petId: String = "",
    val taskId: String = "",
    val category: String = "FEEDING",
    val title: String = "",
    val dateKey: String = "",
    val status: String = "COMPLETED",
    @ServerTimestamp val createdAt: Timestamp? = null
)

data class GeneratedRoutineItem(
    val category: String,
    val title: String,
    val detail: String,
    val scheduledTime: String,
    val repeatLabel: String,
    val foodType: String = "",
    val quantityLabel: String = ""
)

data class ChatMessage(
    val id: String,
    val isUser: Boolean,
    val text: String,
    val modelTag: String = ""
)

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

object PawBloomConstants {
    val SPECIES_LIST = listOf("Cat", "Dog", "Rabbit", "Bird", "Hamster", "Other")
    val GENDER_LIST = listOf("Female", "Male", "Unknown")
    val REPEAT_LIST = listOf("Daily", "Weekly", "Biweekly", "Monthly", "Once")
    val FOOD_TYPES = listOf("Dry Food", "Wet Food", "Mixed", "Treats", "Fresh Water")
    val GROOMING_TYPES = listOf(
        "Brushing", "Bathing", "Nail Trimming", "Ear Cleaning",
        "Dental Care", "Hair Trimming", "Flea & Tick", "Eye Cleaning"
    )
    val SUPPLY_CATEGORIES = listOf(
        "Cat Food", "Dog Food", "Treats", "Litter",
        "Shampoo", "Dental", "Flea Care", "Toys", "Cleaning", "Water Filter"
    )
    val HEALTH_RECORD_TYPES = listOf("VACCINE", "MEDICAL", "WEIGHT", "ALLERGY")
    val AVATAR_KEYS = listOf("cat_british", "dog_golden", "mascot_happy", "mascot_sleepy")
}
