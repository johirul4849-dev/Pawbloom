package com.example.data

import android.util.Log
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
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "AiBuddyRepo"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L
private const val DEEP_THINK_TIMEOUT_MS = 55_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_PHRASES = listOf(
    "unavailable", "overloaded", "high demand", "resource exhausted",
    "resource_exhausted", "quota", "rate limit", "too many requests", "deadline exceeded"
)

class AiBuddyRepository {

    private val systemPrompt = content("system") {
        text(
            "You are PawBloom AI Buddy, a warm, friendly, expert pet-care education companion. " +
                "Help pet parents organize feeding schedules, grooming routines, enrichment play, and supplies for cats, dogs, rabbits, birds, hamsters, and other pets. " +
                "Keep language warm, simple, clear, and well-structured with concise bullets. " +
                "SAFETY RULE: Never diagnose diseases or prescribe medication dosages. " +
                "Always gently remind owners to consult a licensed veterinarian for any medical concern, injury, or persistent symptom."
        )
    }

    private fun buildModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            systemInstruction = systemPrompt,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig { thinkingLevel = level }
            }
        )

    private val primaryChatModel by lazy {
        // gemini-4-hydrogen requires LOW (never MINIMAL) for fast responsive chat
        buildModel("gemini-4-hydrogen", ThinkingLevel.LOW)
    }

    private val fallbackChatModel by lazy {
        buildModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL)
    }

    private val deepThinkingModel by lazy {
        // Deep reasoning mode using gemini-4-carbon with ThinkingLevel.HIGH and NO maxOutputTokens
        Firebase.ai.generativeModel(
            modelName = "gemini-4-carbon",
            systemInstruction = systemPrompt,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = ThinkingLevel.HIGH
                }
            }
        )
    }

    private val routineSchema = Schema.obj(
        properties = mapOf(
            "items" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "category" to Schema.enumeration(listOf("FEEDING", "GROOMING")),
                        "title" to Schema.string(description = "Short care task title"),
                        "detail" to Schema.string(description = "Brief helpful tip"),
                        "scheduledTime" to Schema.string(description = "24h HH:mm time like 08:00"),
                        "repeatLabel" to Schema.enumeration(listOf("Daily", "Weekly", "Biweekly", "Monthly")),
                        "foodType" to Schema.string(description = "Food type if FEEDING, else empty"),
                        "quantityLabel" to Schema.string(description = "Serving size or duration label")
                    )
                ),
                description = "4 to 5 practical daily and weekly pet-care tasks"
            )
        )
    )

    private fun routineConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = routineSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig { thinkingLevel = level }
    }

    private val primaryRoutineModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            systemInstruction = systemPrompt,
            generationConfig = routineConfig(ThinkingLevel.LOW)
        )
    }

    private val fallbackRoutineModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            systemInstruction = systemPrompt,
            generationConfig = routineConfig(ThinkingLevel.MINIMAL)
        )
    }

    private fun isTransientFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val msg = e.message.orEmpty().lowercase()
            if ("app check" in msg || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(msg)) return false
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(msg) || TRANSIENT_PHRASES.any { it in msg }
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
            Log.w(TAG, "Primary model timed out; failing over to gemini-3.5-flash-lite", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientFailure(e)) throw e
            Log.w(TAG, "Primary model transient failure; failing over to gemini-3.5-flash-lite", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    fun streamBuddyReply(
        prompt: String,
        history: List<Content>,
        deepThinking: Boolean
    ): Flow<String> = flow {
        val modelUsed = if (deepThinking) {
            withTimeout(DEEP_THINK_TIMEOUT_MS) {
                val chat = deepThinkingModel.startChat(history = history)
                val acc = StringBuilder()
                chat.sendMessageStream(prompt).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) {
                        acc.append(delta)
                        emit(acc.toString())
                    }
                }
                acc.toString()
            }
        } else {
            runWithFallback(primaryChatModel, fallbackChatModel) { model ->
                val chat = model.startChat(history = history)
                val acc = StringBuilder()
                chat.sendMessageStream(prompt).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) {
                        acc.append(delta)
                        emit(acc.toString())
                    }
                }
                acc.toString()
            }
        }
        if (modelUsed.isBlank()) {
            throw IllegalStateException("PawBloom AI Buddy returned an empty reply.")
        }
    }

    suspend fun generateSmartRoutine(pet: PetProfile, languageLabel: String): Result<List<GeneratedRoutineItem>> {
        return try {
            val prompt = """
                Create a realistic starter daily/weekly care routine in $languageLabel for:
                Name: ${pet.name}
                Species: ${pet.species}
                Breed: ${pet.breed.ifBlank { "Mixed" }}
                Weight: ${pet.weightKg} kg
                Allergies: ${pet.allergies.ifBlank { "None noted" }}
                Include 3 feeding/water tasks and 2 grooming tasks with practical 24h times.
            """.trimIndent()

            val jsonText = runWithFallback(primaryRoutineModel, fallbackRoutineModel) { model ->
                val buffer = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    buffer.append(chunk.text.orEmpty())
                }
                buffer.toString()
            }
            if (jsonText.isBlank()) {
                return Result.failure(IllegalStateException("Routine generator returned empty JSON."))
            }
            val root = JSONObject(jsonText)
            val arr = root.getJSONArray("items")
            val parsed = (0 until arr.length()).map { i ->
                val obj = arr.getJSONObject(i)
                GeneratedRoutineItem(
                    category = obj.optString("category", "FEEDING"),
                    title = obj.optString("title", "Care Task").take(100),
                    detail = obj.optString("detail", "").take(240),
                    scheduledTime = obj.optString("scheduledTime", "08:00").take(20),
                    repeatLabel = obj.optString("repeatLabel", "Daily"),
                    foodType = obj.optString("foodType", "").take(60),
                    quantityLabel = obj.optString("quantityLabel", "").take(60)
                )
            }
            Result.success(parsed)
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Routine generation timed out", e)
            Result.failure(Exception("Smart routine generation timed out. Please try again."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Routine generation failed", e)
            Result.failure(e)
        }
    }
}
