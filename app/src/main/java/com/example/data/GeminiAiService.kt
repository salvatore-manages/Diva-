package com.example.data

import android.graphics.Bitmap
import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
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
import org.json.JSONArray
import org.json.JSONObject

private const val TAG = "GeminiAiService"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L
private val TRANSIENT_HTTP_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_PHRASES = listOf(
    "unavailable", "overloaded", "high demand", "resource exhausted",
    "resource_exhausted", "quota", "rate limit", "too many requests", "deadline exceeded"
)

class GeminiAiService {
    private val learnSchema = Schema.obj(
        properties = mapOf(
            "topic" to Schema.string(description = "Selected topic name"),
            "headline" to Schema.string(description = "Short punchy Gen Z hook headline under 10 words"),
            "tldr" to Schema.string(description = "Short fun Gen Z explanation under 55 words"),
            "funFact" to Schema.string(description = "One surprising bite-sized fact under 25 words"),
            "tryThis" to Schema.string(description = "One tiny action to try right now under 20 words")
        )
    )

    private val styleSchema = Schema.obj(
        properties = mapOf(
            "cards" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "category" to Schema.enumeration(
                            values = listOf("Outfit", "Hair", "Vibe", "Music", "Basics"),
                            description = "Card category"
                        ),
                        "title" to Schema.string(description = "Short catchy Y2K sticker card title"),
                        "description" to Schema.string(description = "Specific fun Gen Z styling advice under 45 words"),
                        "paletteNote" to Schema.string(description = "Colors or textures note"),
                        "sticker" to Schema.enumeration(
                            values = listOf("lips", "star", "tulip", "sparkle", "heart", "bang")
                        )
                    )
                ),
                description = "Exactly 5 cards covering Outfit, Hair, Vibe, Music, and Basics"
            )
        )
    )

    private val remindersSchema = Schema.obj(
        properties = mapOf(
            "messages" to Schema.array(
                items = Schema.string(description = "Short funny Gen Z notification reminder line"),
                description = "Exactly 4 funny notification messages"
            )
        )
    )

    private fun jsonModel(modelName: String, level: ThinkingLevel, schema: Schema): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = schema
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )

    private val learnPrimary by lazy { jsonModel("gemini-4-hydrogen", ThinkingLevel.LOW, learnSchema) }
    private val learnFallback by lazy { jsonModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL, learnSchema) }

    private val stylePrimary by lazy { jsonModel("gemini-4-hydrogen", ThinkingLevel.LOW, styleSchema) }
    private val styleFallback by lazy { jsonModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL, styleSchema) }

    private val reminderPrimary by lazy { jsonModel("gemini-4-hydrogen", ThinkingLevel.LOW, remindersSchema) }
    private val reminderFallback by lazy { jsonModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL, remindersSchema) }

    private fun isTransient(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val msg = e.message.orEmpty().lowercase()
            if ("app check" in msg || NON_TRANSIENT_HTTP_REGEX.containsMatchIn(msg)) return false
            return TRANSIENT_HTTP_REGEX.containsMatchIn(msg) || TRANSIENT_PHRASES.any { it in msg }
        }
        return false
    }

    private suspend fun streamJsonWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> String
    ): String {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary timed out; failing over to gemini-3.5-flash-lite", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransient(e)) throw e
            Log.w(TAG, "Primary transient failure; failing over to gemini-3.5-flash-lite", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    private suspend fun collectStream(model: GenerativeModel, promptText: String): String {
        val buffer = StringBuilder()
        model.generateContentStream(promptText).collect { chunk ->
            chunk.text?.let { buffer.append(it) }
        }
        return buffer.toString()
    }

    private fun scaleBitmapSafely(bitmap: Bitmap, maxDim: Int = 1024): Bitmap {
        val largest = maxOf(bitmap.width, bitmap.height)
        if (largest <= maxDim) return bitmap
        val ratio = maxDim.toFloat() / largest.toFloat()
        return Bitmap.createScaledBitmap(
            bitmap,
            (bitmap.width * ratio).toInt().coerceAtLeast(1),
            (bitmap.height * ratio).toInt().coerceAtLeast(1),
            true
        )
    }

    suspend fun generateLearnCard(topics: List<String>, appName: String): LearnCard {
        val picked = topics.ifEmpty { listOf("coding", "AI", "design") }.shuffled().first()
        val prompt = """
            You are $appName, a cute, chaotic-friendly Gen Z bestie teaching something cool once a day.
            Topic: "$picked".
            Teach ONE genuinely interesting, accurate bite-sized concept about "$picked".
            Voice: short, playful, slightly unhinged but helpful, light caps, zero corporate fluff.
        """.trimIndent()

        val raw = streamJsonWithFallback(learnPrimary, learnFallback) { model ->
            collectStream(model, prompt)
        }
        if (raw.isBlank()) throw IllegalStateException("Gemini returned an empty learn card.")
        val json = JSONObject(raw)
        return LearnCard(
            topic = json.optString("topic", picked).take(40),
            headline = json.optString("headline", "Brain food dropped!!").take(120),
            tldr = json.optString("tldr", "").take(600),
            funFact = json.optString("funFact", "").take(300),
            tryThis = json.optString("tryThis", "").take(300),
            saved = false
        )
    }

    suspend fun analyzeStyle(description: String, photo: Bitmap?): List<StyleSuggestion> {
        val safePhoto = photo?.let { scaleBitmapSafely(it) }
        val promptText = """
            You are BLUE's Style Lab bestie — iconic, hyping, specific, fun Gen Z voice with light caps and Y2K taste.
            Analyze the user's ${if (safePhoto != null) "uploaded photo and " else ""}description to suggest 5 cohesive, flattering cards:
            one each for Outfit, Hair, Vibe, Music, and Basics.
            User description: "${description.ifBlank { "Surprise me based on my vibe!" }}"
            Be kind, hype them up, and stay practical and specific.
        """.trimIndent()

        val promptContent = content {
            if (safePhoto != null) image(safePhoto)
            text(promptText)
        }

        val raw = streamJsonWithFallback(stylePrimary, styleFallback) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(promptContent).collect { chunk ->
                chunk.text?.let { buffer.append(it) }
            }
            buffer.toString()
        }
        if (raw.isBlank()) throw IllegalStateException("Style Lab came back blank — try again!")
        val json = JSONObject(raw)
        val arr = json.optJSONArray("cards") ?: JSONArray()
        return (0 until arr.length()).mapNotNull { idx ->
            val obj = arr.optJSONObject(idx) ?: return@mapNotNull null
            StyleSuggestion(
                category = obj.optString("category", "Outfit").take(40),
                title = obj.optString("title", "Main Character Look").take(100),
                description = obj.optString("description", "").take(500),
                paletteNote = obj.optString("paletteNote", "").take(120),
                sticker = obj.optString("sticker", "lips").take(30)
            )
        }
    }

    suspend fun generateReminderIdeas(intensity: String, focusHabit: String): List<String> {
        val prompt = """
            Write 4 funny, caring, dramatic Gen Z push-notification reminders for a habit app.
            Intensity: "$intensity" (soft = gentle sweet, sassy = teasing bestie, chaos = ALL CAPS hilarious dramatic like "BABEEE... JUST GET ON WORK. GO FINISH THAT JAVASCRIPT COURSE. DIVAAA??").
            Habit context: "${focusHabit.ifBlank { "coding, studying, finishing to-dos" }}".
            Keep each message under 140 characters.
        """.trimIndent()

        val raw = streamJsonWithFallback(reminderPrimary, reminderFallback) { model ->
            collectStream(model, prompt)
        }
        if (raw.isBlank()) throw IllegalStateException("No reminder ideas came back!")
        val arr = JSONObject(raw).optJSONArray("messages") ?: JSONArray()
        return (0 until arr.length()).mapNotNull { arr.optString(it).takeIf { s -> s.isNotBlank() } }
    }
}
