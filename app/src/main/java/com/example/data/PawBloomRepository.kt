package com.example.data

import android.content.Context
import com.example.R
import com.example.core.OperationType
import com.example.core.handleFirestoreError
import com.example.core.todayDateKey
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import org.json.JSONArray
import org.json.JSONObject

class PawBloomRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Please sign in with Google to access PawBloom cloud data.")

    private fun userDoc(uid: String) = db.collection("users").document(uid)
    private fun petsCol(uid: String) = userDoc(uid).collection("pets")
    private fun tasksCol(uid: String) = userDoc(uid).collection("care_tasks")
    private fun healthCol(uid: String) = userDoc(uid).collection("health_records")
    private fun suppliesCol(uid: String) = userDoc(uid).collection("supplies")
    private fun logsCol(uid: String) = userDoc(uid).collection("care_logs")

    private fun <T> Flow<T>.logFirestoreErrors(uid: String, op: OperationType, path: String): Flow<T> =
        catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val toLog = firestoreError ?: (error as? Exception)
            if (toLog != null && auth.currentUser?.uid == uid) {
                handleFirestoreError(toLog, op, path)
            }
            throw error
        }

    fun observeProfile(uid: String): Flow<UserProfile?> = flow {
        emitAll(
            userDoc(uid).snapshots()
                .map { it.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .logFirestoreErrors(uid, OperationType.GET, "users/$uid")
        )
    }

    fun observePets(uid: String): Flow<List<PetProfile>> = flow {
        emitAll(
            petsCol(uid).snapshots()
                .map { snap -> snap.toObjects(PetProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .logFirestoreErrors(uid, OperationType.LIST, "users/$uid/pets")
        )
    }

    fun observeCareTasks(uid: String): Flow<List<CareTask>> = flow {
        emitAll(
            tasksCol(uid).snapshots()
                .map { snap -> snap.toObjects(CareTask::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .logFirestoreErrors(uid, OperationType.LIST, "users/$uid/care_tasks")
        )
    }

    fun observeHealthRecords(uid: String): Flow<List<HealthRecord>> = flow {
        emitAll(
            healthCol(uid).snapshots()
                .map { snap -> snap.toObjects(HealthRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .logFirestoreErrors(uid, OperationType.LIST, "users/$uid/health_records")
        )
    }

    fun observeSupplies(uid: String): Flow<List<PetSupply>> = flow {
        emitAll(
            suppliesCol(uid).snapshots()
                .map { snap -> snap.toObjects(PetSupply::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .logFirestoreErrors(uid, OperationType.LIST, "users/$uid/supplies")
        )
    }

    fun observeCareLogs(uid: String): Flow<List<CareLog>> = flow {
        emitAll(
            logsCol(uid).snapshots()
                .map { snap -> snap.toObjects(CareLog::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .logFirestoreErrors(uid, OperationType.LIST, "users/$uid/care_logs")
        )
    }

    suspend fun ensureUserProfile(userDisplayName: String?, userEmail: String?): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "users/$uid"
        return try {
            val snap = userDoc(uid).get().await()
            if (!snap.exists()) {
                val safeName = userDisplayName?.take(80)?.ifBlank { "Pet Parent" } ?: "Pet Parent"
                val payload = mapOf(
                    "userId" to uid,
                    "displayName" to safeName,
                    "email" to (userEmail?.take(160) ?: ""),
                    "preferredUnit" to "metric",
                    "preferredLanguage" to "en",
                    "themeMode" to "system",
                    "notificationsEnabled" to true,
                    "streakDays" to 0L,
                    "favoritePetId" to "",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                userDoc(uid).set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updatePreferences(updates: Map<String, Any>): Result<Unit> {
        var path = "users/unauthenticated"
        return try {
            val uid = requireUserId()
            path = "users/$uid"
            val allowed = setOf(
                "displayName", "preferredUnit", "preferredLanguage",
                "themeMode", "notificationsEnabled", "streakDays", "favoritePetId"
            )
            val filtered = updates.filterKeys { it in allowed }.toMutableMap()
            filtered["updatedAt"] = FieldValue.serverTimestamp()
            userDoc(uid).update(filtered).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun savePet(pet: PetProfile): Result<String> {
        var path = "users/unauthenticated/pets"
        return try {
            val uid = requireUserId()
            val cleanName = pet.name.trim().take(60)
            require(cleanName.isNotEmpty()) { "Pet name is required." }
            val safeSpecies = if (pet.species in PawBloomConstants.SPECIES_LIST) pet.species else "Other"
            val safeGender = if (pet.gender in PawBloomConstants.GENDER_LIST) pet.gender else "Unknown"
            val safeAvatar = if (pet.avatarKey in PawBloomConstants.AVATAR_KEYS) pet.avatarKey else "cat_british"
            val safeWeight = pet.weightKg.coerceIn(0.0, 300.0)

            val docRef = if (pet.id.isBlank()) petsCol(uid).document() else petsCol(uid).document(pet.id)
            path = docRef.path

            val baseFields = mutableMapOf<String, Any>(
                "name" to cleanName,
                "species" to safeSpecies,
                "breed" to pet.breed.trim().take(80),
                "gender" to safeGender,
                "birthDate" to pet.birthDate.trim().take(32),
                "weightKg" to safeWeight,
                "color" to pet.color.trim().take(60),
                "microchip" to pet.microchip.trim().take(64),
                "allergies" to pet.allergies.trim().take(300),
                "medicalConditions" to pet.medicalConditions.trim().take(400),
                "vetName" to pet.vetName.trim().take(80),
                "vetPhone" to pet.vetPhone.trim().take(40),
                "vetClinic" to pet.vetClinic.trim().take(120),
                "notes" to pet.notes.trim().take(600),
                "photoUri" to pet.photoUri.trim().take(500),
                "avatarKey" to safeAvatar,
                "favorite" to pet.favorite,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (pet.id.isBlank()) {
                baseFields["userId"] = uid
                baseFields["createdAt"] = FieldValue.serverTimestamp()
                docRef.set(baseFields).await()
            } else {
                docRef.update(baseFields).await()
            }
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deletePet(petId: String): Result<Unit> {
        var path = "users/unauthenticated/pets/$petId"
        return try {
            val uid = requireUserId()
            require(petId.isNotBlank())
            path = "users/$uid/pets/$petId"
            petsCol(uid).document(petId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun saveCareTask(task: CareTask): Result<String> {
        var path = "users/unauthenticated/care_tasks"
        return try {
            val uid = requireUserId()
            val cleanTitle = task.title.trim().take(100)
            require(cleanTitle.isNotEmpty()) { "Task title is required." }
            require(task.petId.isNotBlank()) { "Please select a pet." }
            val safeCat = if (task.category in listOf("FEEDING", "GROOMING", "MEDICATION", "VET")) task.category else "FEEDING"
            val safeRepeat = if (task.repeatLabel in PawBloomConstants.REPEAT_LIST) task.repeatLabel else "Daily"
            val safeStatus = if (task.status in listOf("PENDING", "COMPLETED", "SNOOZED", "SKIPPED")) task.status else "PENDING"

            val docRef = if (task.id.isBlank()) tasksCol(uid).document() else tasksCol(uid).document(task.id)
            path = docRef.path

            val fields = mutableMapOf<String, Any>(
                "petId" to task.petId.take(128),
                "petName" to task.petName.trim().take(60).ifEmpty { "Pet" },
                "category" to safeCat,
                "title" to cleanTitle,
                "detail" to task.detail.trim().take(240),
                "foodType" to task.foodType.trim().take(60),
                "quantityLabel" to task.quantityLabel.trim().take(60),
                "scheduledTime" to task.scheduledTime.trim().take(20).ifEmpty { "08:00" },
                "repeatLabel" to safeRepeat,
                "status" to safeStatus,
                "lastCompletedDate" to task.lastCompletedDate.take(32),
                "notes" to task.notes.trim().take(500),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (task.id.isBlank()) {
                fields["userId"] = uid
                fields["createdAt"] = FieldValue.serverTimestamp()
                docRef.set(fields).await()
            } else {
                docRef.update(fields).await()
            }
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updateTaskStatus(task: CareTask, newStatus: String, currentStreak: Long): Result<Unit> {
        var path = "users/unauthenticated/care_tasks/${task.id}"
        return try {
            val uid = requireUserId()
            require(task.id.isNotBlank())
            val safeStatus = if (newStatus in listOf("PENDING", "COMPLETED", "SNOOZED", "SKIPPED")) newStatus else "PENDING"
            val today = todayDateKey()
            val taskRef = tasksCol(uid).document(task.id)
            path = taskRef.path

            val updatePayload = mutableMapOf<String, Any>(
                "status" to safeStatus,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (safeStatus == "COMPLETED") {
                updatePayload["lastCompletedDate"] = today
            }
            taskRef.update(updatePayload).await()

            if (safeStatus == "COMPLETED" || safeStatus == "SKIPPED") {
                val logPayload = mapOf(
                    "userId" to uid,
                    "petId" to task.petId.take(128),
                    "taskId" to task.id.take(128),
                    "category" to task.category,
                    "title" to task.title.take(100),
                    "dateKey" to today,
                    "status" to safeStatus,
                    "createdAt" to FieldValue.serverTimestamp()
                )
                logsCol(uid).document().set(logPayload).await()
            }
            if (safeStatus == "COMPLETED" && task.lastCompletedDate != today) {
                val nextStreak = (currentStreak + 1L).coerceAtMost(36500L)
                userDoc(uid).update(
                    mapOf(
                        "streakDays" to nextStreak,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteCareTask(taskId: String): Result<Unit> {
        var path = "users/unauthenticated/care_tasks/$taskId"
        return try {
            val uid = requireUserId()
            path = "users/$uid/care_tasks/$taskId"
            tasksCol(uid).document(taskId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun saveHealthRecord(record: HealthRecord): Result<String> {
        var path = "users/unauthenticated/health_records"
        return try {
            val uid = requireUserId()
            val cleanTitle = record.title.trim().take(100)
            require(cleanTitle.isNotEmpty()) { "Record title is required." }
            require(record.petId.isNotBlank()) { "Please select a pet." }
            val safeType = if (record.recordType in PawBloomConstants.HEALTH_RECORD_TYPES) record.recordType else "MEDICAL"
            val docRef = if (record.id.isBlank()) healthCol(uid).document() else healthCol(uid).document(record.id)
            path = docRef.path

            val fields = mutableMapOf<String, Any?>(
                "petId" to record.petId.take(128),
                "petName" to record.petName.trim().take(60).ifEmpty { "Pet" },
                "recordType" to safeType,
                "title" to cleanTitle,
                "recordDate" to record.recordDate.trim().take(32).ifEmpty { todayDateKey() },
                "nextDueDate" to record.nextDueDate.trim().take(32),
                "description" to record.description.trim().take(600),
                "weightKg" to record.weightKg?.coerceIn(0.0, 300.0),
                "attachmentUri" to record.attachmentUri.trim().take(500),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (record.id.isBlank()) {
                fields["userId"] = uid
                fields["createdAt"] = FieldValue.serverTimestamp()
                docRef.set(fields.filterValues { it != null }).await()
            } else {
                docRef.update(fields.filterValues { it != null }).await()
            }
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteHealthRecord(recordId: String): Result<Unit> {
        var path = "users/unauthenticated/health_records/$recordId"
        return try {
            val uid = requireUserId()
            path = "users/$uid/health_records/$recordId"
            healthCol(uid).document(recordId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun saveSupply(supply: PetSupply): Result<String> {
        var path = "users/unauthenticated/supplies"
        return try {
            val uid = requireUserId()
            val cleanName = supply.name.trim().take(100)
            require(cleanName.isNotEmpty()) { "Supply name is required." }
            val docRef = if (supply.id.isBlank()) suppliesCol(uid).document() else suppliesCol(uid).document(supply.id)
            path = docRef.path

            val fields = mutableMapOf<String, Any>(
                "name" to cleanName,
                "category" to supply.category.trim().take(60).ifEmpty { "Supplies" },
                "quantityLabel" to supply.quantityLabel.trim().take(60).ifEmpty { "1 pack" },
                "remainingPercent" to supply.remainingPercent.coerceIn(0L, 100L),
                "purchaseDate" to supply.purchaseDate.trim().take(32),
                "replacementDate" to supply.replacementDate.trim().take(32),
                "shoppingNeeded" to supply.shoppingNeeded,
                "notes" to supply.notes.trim().take(500),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (supply.id.isBlank()) {
                fields["userId"] = uid
                fields["createdAt"] = FieldValue.serverTimestamp()
                docRef.set(fields).await()
            } else {
                docRef.update(fields).await()
            }
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteSupply(supplyId: String): Result<Unit> {
        var path = "users/unauthenticated/supplies/$supplyId"
        return try {
            val uid = requireUserId()
            path = "users/$uid/supplies/$supplyId"
            suppliesCol(uid).document(supplyId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun seedStarterPets(): Result<Unit> {
        return try {
            val uid = requireUserId()
            val lunaId = savePet(
                PetProfile(
                    userId = uid,
                    name = "Luna",
                    species = "Cat",
                    breed = "British Shorthair",
                    gender = "Female",
                    birthDate = "2024-04-12",
                    weightKg = 3.8,
                    color = "Silver Cream",
                    allergies = "Chicken-heavy treats",
                    vetName = "Dr. Maya Patel",
                    vetPhone = "+1 555 014 8920",
                    vetClinic = "Blossom Paws Clinic",
                    notes = "Loves morning window sunshine and gentle chin scratches.",
                    avatarKey = "cat_british",
                    favorite = true
                )
            ).getOrThrow()

            val miloId = savePet(
                PetProfile(
                    userId = uid,
                    name = "Milo",
                    species = "Dog",
                    breed = "Golden Retriever",
                    gender = "Male",
                    birthDate = "2025-02-18",
                    weightKg = 11.4,
                    color = "Cream Golden",
                    vetName = "Dr. Maya Patel",
                    vetPhone = "+1 555 014 8920",
                    vetClinic = "Blossom Paws Clinic",
                    notes = "Super playful puppy, enjoys soft brushing after walks.",
                    avatarKey = "dog_golden",
                    favorite = false
                )
            ).getOrThrow()

            val today = todayDateKey()
            saveCareTask(
                CareTask(
                    petId = lunaId, petName = "Luna", category = "FEEDING",
                    title = "Morning Breakfast", detail = "Salmon & pumpkin recipe",
                    foodType = "Wet Food", quantityLabel = "85 g", scheduledTime = "08:00",
                    repeatLabel = "Daily", status = "COMPLETED", lastCompletedDate = today
                )
            )
            saveCareTask(
                CareTask(
                    petId = lunaId, petName = "Luna", category = "FEEDING",
                    title = "Fresh Water Refill", detail = "Rinse ceramic fountain",
                    foodType = "Fresh Water", quantityLabel = "250 ml", scheduledTime = "10:00",
                    repeatLabel = "Daily", status = "COMPLETED", lastCompletedDate = today
                )
            )
            saveCareTask(
                CareTask(
                    petId = lunaId, petName = "Luna", category = "GROOMING",
                    title = "Silky Coat Brushing", detail = "Soft slicker brush",
                    scheduledTime = "16:30", repeatLabel = "Daily", status = "PENDING"
                )
            )
            saveCareTask(
                CareTask(
                    petId = lunaId, petName = "Luna", category = "FEEDING",
                    title = "Evening Dinner", detail = "Grain-free indoor kibble",
                    foodType = "Dry Food", quantityLabel = "45 g", scheduledTime = "19:00",
                    repeatLabel = "Daily", status = "PENDING"
                )
            )
            saveCareTask(
                CareTask(
                    petId = miloId, petName = "Milo", category = "GROOMING",
                    title = "Paw Wipe & Nails Check", detail = "Post-park tidy up",
                    scheduledTime = "18:00", repeatLabel = "Weekly", status = "PENDING"
                )
            )

            saveHealthRecord(
                HealthRecord(
                    petId = lunaId, petName = "Luna", recordType = "VACCINE",
                    title = "FVRCP Booster Vaccine", recordDate = "2026-06-15",
                    nextDueDate = "2027-06-15", description = "Annual core feline vaccination at Blossom Paws."
                )
            )
            saveHealthRecord(
                HealthRecord(
                    petId = lunaId, petName = "Luna", recordType = "WEIGHT",
                    title = "Monthly Weigh-In", recordDate = "2026-10-01",
                    weightKg = 3.5, description = "Healthy growth trajectory."
                )
            )
            saveHealthRecord(
                HealthRecord(
                    petId = lunaId, petName = "Luna", recordType = "WEIGHT",
                    title = "Winter Check-In", recordDate = today,
                    weightKg = 3.8, description = "Ideal playful energy and coat shine."
                )
            )

            saveSupply(
                PetSupply(
                    name = "Salmon Indoor Cat Food", category = "Cat Food",
                    quantityLabel = "2 kg bag", remainingPercent = 28L,
                    purchaseDate = "2026-12-01", replacementDate = "2027-01-05",
                    shoppingNeeded = true, notes = "Preferred low-grain blend."
                )
            )
            saveSupply(
                PetSupply(
                    name = "Clumping Pine Litter", category = "Litter",
                    quantityLabel = "10 L bag", remainingPercent = 65L,
                    purchaseDate = "2026-12-10", replacementDate = "2027-01-18",
                    shoppingNeeded = false
                )
            )
            saveSupply(
                PetSupply(
                    name = "Fountain Charcoal Filters", category = "Water Filter",
                    quantityLabel = "4-pack", remainingPercent = 25L,
                    purchaseDate = "2026-11-15", replacementDate = "2027-01-02",
                    shoppingNeeded = true
                )
            )
            updatePreferences(mapOf("favoritePetId" to lunaId, "streakDays" to 4L))
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "seedStarterPets")
            Result.failure(e)
        }
    }

    suspend fun exportAllDataJson(uid: String): Result<String> {
        return try {
            val root = JSONObject()
            val profile = userDoc(uid).get().await().data
            root.put("profile", JSONObject(profile?.mapValues { it.value?.toString() ?: "" } ?: emptyMap<String, String>()))
            val pets = petsCol(uid).get().await().documents.map { JSONObject(it.data?.mapValues { e -> e.value?.toString() ?: "" } ?: emptyMap<String, String>()) }
            root.put("pets", JSONArray(pets))
            val tasks = tasksCol(uid).get().await().documents.map { JSONObject(it.data?.mapValues { e -> e.value?.toString() ?: "" } ?: emptyMap<String, String>()) }
            root.put("care_tasks", JSONArray(tasks))
            val health = healthCol(uid).get().await().documents.map { JSONObject(it.data?.mapValues { e -> e.value?.toString() ?: "" } ?: emptyMap<String, String>()) }
            root.put("health_records", JSONArray(health))
            val supplies = suppliesCol(uid).get().await().documents.map { JSONObject(it.data?.mapValues { e -> e.value?.toString() ?: "" } ?: emptyMap<String, String>()) }
            root.put("supplies", JSONArray(supplies))
            Result.success(root.toString(2))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, "users/$uid/export")
            Result.failure(e)
        }
    }

    suspend fun deleteAllUserData(uid: String): Result<Unit> {
        return try {
            listOf(petsCol(uid), tasksCol(uid), healthCol(uid), suppliesCol(uid), logsCol(uid)).forEach { col ->
                val docs = col.get().await().documents
                docs.forEach { it.reference.delete().await() }
            }
            userDoc(uid).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "users/$uid")
            Result.failure(e)
        }
    }
}
