package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.AppLanguage
import com.example.data.AiBuddyRepository
import com.example.data.CareLog
import com.example.data.CareTask
import com.example.data.ChatMessage
import com.example.data.GeneratedRoutineItem
import com.example.data.HealthRecord
import com.example.data.PawBloomRepository
import com.example.data.PetProfile
import com.example.data.PetSupply
import com.example.data.UiState
import com.example.data.UserProfile
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.content
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID

private const val TAG = "PawBloomVM"
private const val STOP_TIMEOUT_MS = 5000L

class PawBloomViewModel(
    private val repository: PawBloomRepository,
    private val aiRepository: AiBuddyRepository,
    val currentUserId: String,
    userDisplayName: String?,
    userEmail: String?
) : ViewModel() {

    private fun <T> Flow<T>.toUiStateFlow(label: String): StateFlow<UiState<T>> =
        map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing $label", rootError)
                emit(UiState.Error(rootError.message ?: "Failed to load $label"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = UiState.Loading
            )

    val profileState: StateFlow<UiState<UserProfile?>> =
        repository.observeProfile(currentUserId).toUiStateFlow("profile")

    val petsState: StateFlow<UiState<List<PetProfile>>> =
        repository.observePets(currentUserId).toUiStateFlow("pets")

    val tasksState: StateFlow<UiState<List<CareTask>>> =
        repository.observeCareTasks(currentUserId).toUiStateFlow("care tasks")

    val healthState: StateFlow<UiState<List<HealthRecord>>> =
        repository.observeHealthRecords(currentUserId).toUiStateFlow("health records")

    val suppliesState: StateFlow<UiState<List<PetSupply>>> =
        repository.observeSupplies(currentUserId).toUiStateFlow("supplies")

    val logsState: StateFlow<UiState<List<CareLog>>> =
        repository.observeCareLogs(currentUserId).toUiStateFlow("care logs")

    private val _selectedPetId = MutableStateFlow<String?>(null)
    val selectedPetId: StateFlow<String?> = _selectedPetId.asStateFlow()

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    private val _confettiTrigger = MutableStateFlow(0)
    val confettiTrigger: StateFlow<Int> = _confettiTrigger.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    // AI Buddy state
    private val _chatMessages = MutableStateFlow<List<ChatMessage>>(emptyList())
    val chatMessages: StateFlow<List<ChatMessage>> = _chatMessages.asStateFlow()

    private val _aiStreamingText = MutableStateFlow<String?>(null)
    val aiStreamingText: StateFlow<String?> = _aiStreamingText.asStateFlow()

    private val _aiLoading = MutableStateFlow(false)
    val aiLoading: StateFlow<Boolean> = _aiLoading.asStateFlow()

    private val _aiError = MutableStateFlow<String?>(null)
    val aiError: StateFlow<String?> = _aiError.asStateFlow()

    private val _deepThinkingEnabled = MutableStateFlow(false)
    val deepThinkingEnabled: StateFlow<Boolean> = _deepThinkingEnabled.asStateFlow()

    private val _generatedRoutine = MutableStateFlow<List<GeneratedRoutineItem>>(emptyList())
    val generatedRoutine: StateFlow<List<GeneratedRoutineItem>> = _generatedRoutine.asStateFlow()

    private val _routineLoading = MutableStateFlow(false)
    val routineLoading: StateFlow<Boolean> = _routineLoading.asStateFlow()

    private val chatHistory = mutableListOf<Content>()

    init {
        viewModelScope.launch {
            repository.ensureUserProfile(userDisplayName, userEmail)
        }
    }

    fun selectPet(petId: String?) {
        _selectedPetId.value = petId
    }

    fun clearToast() {
        _toastMessage.value = null
    }

    fun postToast(message: String) {
        _toastMessage.value = message
    }

    fun toggleDeepThinking(enabled: Boolean) {
        _deepThinkingEnabled.value = enabled
    }

    fun clearAiError() {
        _aiError.value = null
    }

    fun seedStarterPets() {
        viewModelScope.launch {
            _isBusy.value = true
            repository.seedStarterPets()
                .onSuccess {
                    _toastMessage.value = "Luna & Milo joined your PawBloom family!"
                    _confettiTrigger.value += 1
                }
                .onFailure { _toastMessage.value = it.localizedMessage ?: "Couldn't add starter pets." }
            _isBusy.value = false
        }
    }

    fun savePet(pet: PetProfile, onSaved: () -> Unit = {}) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.savePet(pet)
                .onSuccess { newId ->
                    _selectedPetId.value = newId
                    _toastMessage.value = "${pet.name} saved!"
                    onSaved()
                }
                .onFailure { _toastMessage.value = it.localizedMessage ?: "Failed to save pet." }
            _isBusy.value = false
        }
    }

    fun deletePet(pet: PetProfile) {
        viewModelScope.launch {
            repository.deletePet(pet.id)
                .onSuccess {
                    if (_selectedPetId.value == pet.id) _selectedPetId.value = null
                    _toastMessage.value = "${pet.name} removed."
                }
                .onFailure { _toastMessage.value = it.localizedMessage ?: "Failed to delete pet." }
        }
    }

    fun toggleFavoritePet(pet: PetProfile) {
        viewModelScope.launch {
            repository.savePet(pet.copy(favorite = !pet.favorite))
                .onSuccess {
                    if (!pet.favorite) {
                        repository.updatePreferences(mapOf("favoritePetId" to pet.id))
                    }
                }
                .onFailure { _toastMessage.value = it.localizedMessage ?: "Could not update favorite." }
        }
    }

    fun saveCareTask(task: CareTask, onSaved: () -> Unit = {}) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.saveCareTask(task)
                .onSuccess {
                    _toastMessage.value = "${task.title} scheduled!"
                    onSaved()
                }
                .onFailure { _toastMessage.value = it.localizedMessage ?: "Failed to save task." }
            _isBusy.value = false
        }
    }

    fun updateTaskStatus(task: CareTask, newStatus: String, currentStreak: Long) {
        viewModelScope.launch {
            repository.updateTaskStatus(task, newStatus, currentStreak)
                .onSuccess {
                    when (newStatus) {
                        "COMPLETED" -> {
                            _confettiTrigger.value += 1
                            _toastMessage.value = "Pawsome! ${task.title} completed!"
                        }
                        "SNOOZED" -> _toastMessage.value = "${task.title} snoozed for later."
                        "SKIPPED" -> _toastMessage.value = "${task.title} skipped."
                    }
                }
                .onFailure { _toastMessage.value = it.localizedMessage ?: "Couldn't update task." }
        }
    }

    fun deleteCareTask(taskId: String) {
        viewModelScope.launch {
            repository.deleteCareTask(taskId)
                .onSuccess { _toastMessage.value = "Task deleted." }
                .onFailure { _toastMessage.value = it.localizedMessage ?: "Failed to delete task." }
        }
    }

    fun saveHealthRecord(record: HealthRecord, onSaved: () -> Unit = {}) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.saveHealthRecord(record)
                .onSuccess {
                    _toastMessage.value = "Health record saved!"
                    onSaved()
                }
                .onFailure { _toastMessage.value = it.localizedMessage ?: "Failed to save health record." }
            _isBusy.value = false
        }
    }

    fun deleteHealthRecord(recordId: String) {
        viewModelScope.launch {
            repository.deleteHealthRecord(recordId)
                .onSuccess { _toastMessage.value = "Record deleted." }
                .onFailure { _toastMessage.value = it.localizedMessage ?: "Failed to delete record." }
        }
    }

    fun saveSupply(supply: PetSupply, onSaved: () -> Unit = {}) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.saveSupply(supply)
                .onSuccess {
                    _toastMessage.value = "${supply.name} saved!"
                    onSaved()
                }
                .onFailure { _toastMessage.value = it.localizedMessage ?: "Failed to save supply." }
            _isBusy.value = false
        }
    }

    fun toggleSupplyShopping(supply: PetSupply) {
        viewModelScope.launch {
            val updated = if (supply.shoppingNeeded) {
                supply.copy(shoppingNeeded = false, remainingPercent = 100L)
            } else {
                supply.copy(shoppingNeeded = true)
            }
            repository.saveSupply(updated)
                .onSuccess {
                    _toastMessage.value = if (updated.shoppingNeeded) "Added to shopping list" else "Restocked to 100%!"
                }
                .onFailure { _toastMessage.value = it.localizedMessage ?: "Could not update supply." }
        }
    }

    fun deleteSupply(supplyId: String) {
        viewModelScope.launch {
            repository.deleteSupply(supplyId)
                .onSuccess { _toastMessage.value = "Supply removed." }
                .onFailure { _toastMessage.value = it.localizedMessage ?: "Failed to delete supply." }
        }
    }

    fun updatePreferences(updates: Map<String, Any>) {
        viewModelScope.launch {
            repository.updatePreferences(updates)
                .onFailure { _toastMessage.value = it.localizedMessage ?: "Failed to save preference." }
        }
    }

    fun sendAiMessage(userText: String, activePet: PetProfile?, langCode: String) {
        val clean = userText.trim()
        if (clean.isEmpty() || _aiLoading.value) return
        val deepMode = _deepThinkingEnabled.value
        val languageLabel = AppLanguage.fromCode(langCode).label
        val petContext = activePet?.let {
            "[Pet context: ${it.name}, ${it.species}, breed=${it.breed.ifBlank { "Mixed" }}, weight=${it.weightKg}kg, allergies=${it.allergies.ifBlank { "none" }}. Respond in $languageLabel.]\n"
        } ?: "[Respond in $languageLabel.]\n"

        _chatMessages.value = _chatMessages.value + ChatMessage(
            id = UUID.randomUUID().toString(),
            isUser = true,
            text = clean
        )
        _aiError.value = null
        _aiLoading.value = true
        _aiStreamingText.value = ""

        viewModelScope.launch {
            try {
                var latest = ""
                aiRepository.streamBuddyReply(
                    prompt = petContext + clean,
                    history = chatHistory.toList(),
                    deepThinking = deepMode
                ).collect { accumulated ->
                    latest = accumulated
                    _aiStreamingText.value = accumulated
                }
                chatHistory.add(content("user") { text(petContext + clean) })
                chatHistory.add(content("model") { text(latest) })
                _chatMessages.value = _chatMessages.value + ChatMessage(
                    id = UUID.randomUUID().toString(),
                    isUser = false,
                    text = latest,
                    modelTag = if (deepMode) "Deep Thinking · Gemini 4 Carbon" else "PawBloom AI Buddy"
                )
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI Buddy timed out", e)
                _aiError.value = "AI Buddy timed out. Please try a shorter question or toggle off Deep Thinking."
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI Buddy error", e)
                _aiError.value = e.localizedMessage ?: "Couldn't reach PawBloom AI Buddy right now."
            } finally {
                _aiStreamingText.value = null
                _aiLoading.value = false
            }
        }
    }

    fun generateSmartRoutine(pet: PetProfile, langCode: String) {
        if (_routineLoading.value) return
        _routineLoading.value = true
        _aiError.value = null
        val languageLabel = AppLanguage.fromCode(langCode).label
        viewModelScope.launch {
            aiRepository.generateSmartRoutine(pet, languageLabel)
                .onSuccess { items ->
                    _generatedRoutine.value = items
                    _toastMessage.value = "Generated ${items.size} care ideas for ${pet.name}!"
                }
                .onFailure {
                    _aiError.value = it.localizedMessage ?: "Failed to generate smart routine."
                }
            _routineLoading.value = false
        }
    }

    fun applyGeneratedRoutine(pet: PetProfile) {
        val items = _generatedRoutine.value
        if (items.isEmpty()) return
        viewModelScope.launch {
            _isBusy.value = true
            var added = 0
            items.forEach { item ->
                val res = repository.saveCareTask(
                    CareTask(
                        petId = pet.id,
                        petName = pet.name,
                        category = item.category,
                        title = item.title,
                        detail = item.detail,
                        foodType = item.foodType,
                        quantityLabel = item.quantityLabel,
                        scheduledTime = item.scheduledTime,
                        repeatLabel = item.repeatLabel,
                        status = "PENDING"
                    )
                )
                if (res.isSuccess) added++
            }
            _generatedRoutine.value = emptyList()
            _toastMessage.value = "Added $added smart care tasks for ${pet.name}!"
            _confettiTrigger.value += 1
            _isBusy.value = false
        }
    }

    fun dismissGeneratedRoutine() {
        _generatedRoutine.value = emptyList()
    }

    fun clearChat() {
        chatHistory.clear()
        _chatMessages.value = emptyList()
        _aiError.value = null
    }

    suspend fun exportDataJson(): Result<String> = repository.exportAllDataJson(currentUserId)

    suspend fun deleteAccountData(): Result<Unit> = repository.deleteAllUserData(currentUserId)
}
