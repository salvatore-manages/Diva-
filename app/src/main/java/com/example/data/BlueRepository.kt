package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class BlueRepository(private val db: FirebaseFirestore) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth = Firebase.auth

    private fun requireUserId(): String =
        auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("Please sign in with Google first.")

    private fun <T> Flow<T>.handleListenerErrors(uid: String, op: OperationType, path: String): Flow<T> =
        this.catch { error ->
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

    fun observeProfile(): Flow<UserProfile?> = flow {
        val uid = requireUserId()
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid)
                .snapshots()
                .map { snap ->
                    if (!snap.exists()) null
                    else snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .handleListenerErrors(uid, OperationType.GET, path)
        )
    }

    fun observeTasks(): Flow<List<StickerTask>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/tasks"
        emitAll(
            db.collection("users").document(uid).collection("tasks")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snap ->
                    snap.toObjects(StickerTask::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .handleListenerErrors(uid, OperationType.LIST, path)
        )
    }

    fun observeGoals(): Flow<List<FocusGoal>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/goals"
        emitAll(
            db.collection("users").document(uid).collection("goals")
                .orderBy("createdAt", Query.Direction.ASCENDING)
                .snapshots()
                .map { snap ->
                    snap.toObjects(FocusGoal::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .handleListenerErrors(uid, OperationType.LIST, path)
        )
    }

    fun observeReminders(): Flow<List<FunnyReminder>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/reminders"
        emitAll(
            db.collection("users").document(uid).collection("reminders")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snap ->
                    snap.toObjects(FunnyReminder::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .handleListenerErrors(uid, OperationType.LIST, path)
        )
    }

    fun observeLearnCards(): Flow<List<LearnCard>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/learnCards"
        emitAll(
            db.collection("users").document(uid).collection("learnCards")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snap ->
                    snap.toObjects(LearnCard::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .handleListenerErrors(uid, OperationType.LIST, path)
        )
    }

    fun observeStyleSaves(): Flow<List<StyleSuggestion>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/styleSaves"
        emitAll(
            db.collection("users").document(uid).collection("styleSaves")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snap ->
                    snap.toObjects(StyleSuggestion::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .handleListenerErrors(uid, OperationType.LIST, path)
        )
    }

    suspend fun ensureUserInitialized(displayNameHint: String): Result<Unit> {
        var docPath = "users/unknown"
        return try {
            val uid = requireUserId()
            val userRef = db.collection("users").document(uid)
            docPath = userRef.path
            val snap = userRef.get().await()
            if (!snap.exists()) {
                val safeName = displayNameHint.trim().take(50).ifBlank { "BESTIE" }
                userRef.set(
                    mapOf(
                        "userId" to uid,
                        "appName" to "BLUE",
                        "displayName" to safeName,
                        "streakCount" to 1L,
                        "bestStreak" to 1L,
                        "lastActiveDate" to todayIsoDate(),
                        "totalTasksCompleted" to 0L,
                        "totalFocusMinutes" to 0L,
                        "notificationIntensity" to "sassy",
                        "reminderTimes" to listOf("09:30", "15:00", "21:00"),
                        "selectedTopics" to listOf("coding", "AI", "design"),
                        "wallpaperPreset" to "blue_grain",
                        "sfxMuted" to false,
                        "themeMuted" to false,
                        "themeVolume" to 0.55,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()

                // Seed the iconic "Learn to code 2 hours" goal
                userRef.collection("goals").document("default_code_goal").set(
                    mapOf(
                        "userId" to uid,
                        "title" to "Learn to code 2 hours",
                        "targetMinutes" to 120L,
                        "elapsedSeconds" to 0L,
                        "goalDate" to todayIsoDate(),
                        "sticker" to "star",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()

                // Seed a starter chaos reminder
                userRef.collection("reminders").document("starter_chaos").set(
                    mapOf(
                        "userId" to uid,
                        "message" to "BABEEE... JUST GET ON WORK. GO FINISH THAT JAVASCRIPT COURSE. DIVAAA??",
                        "intensity" to "chaos",
                        "enabled" to true,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                // Check daily streak rollover: missing a day breaks it!
                val lastActive = snap.getString("lastActiveDate").orEmpty()
                val today = todayIsoDate()
                val yesterday = yesterdayIsoDate()
                if (lastActive.isNotBlank() && lastActive != today && lastActive != yesterday) {
                    userRef.update(
                        mapOf(
                            "streakCount" to 0L,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateProfileFields(fields: Map<String, Any?>): Result<Unit> {
        var docPath = "users/unknown"
        return try {
            val uid = requireUserId()
            val userRef = db.collection("users").document(uid)
            docPath = userRef.path
            val payload = fields.filterValues { it != null }.toMutableMap().apply {
                this["updatedAt"] = FieldValue.serverTimestamp()
            }
            userRef.update(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun recordStreakCheckIn(current: UserProfile, completedDelta: Long = 0L, minutesDelta: Long = 0L): Result<Boolean> {
        return try {
            val today = todayIsoDate()
            val yesterday = yesterdayIsoDate()
            var newStreak = current.streakCount
            var leveledUp = false
            if (current.lastActiveDate != today) {
                newStreak = if (current.lastActiveDate == yesterday) current.streakCount + 1L else 1L
                leveledUp = true
            }
            val newBest = maxOf(current.bestStreak, newStreak)
            val fields = mutableMapOf<String, Any?>(
                "streakCount" to newStreak,
                "bestStreak" to newBest,
                "lastActiveDate" to today
            )
            if (completedDelta > 0L) {
                fields["totalTasksCompleted"] = current.totalTasksCompleted + completedDelta
            }
            if (minutesDelta > 0L) {
                fields["totalFocusMinutes"] = current.totalFocusMinutes + minutesDelta
            }
            updateProfileFields(fields).getOrThrow()
            Result.success(leveledUp)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun addTask(
        title: String,
        startTime: String,
        endTime: String,
        sticker: String,
        category: String
    ): Result<Unit> {
        var docPath = "users/unknown/tasks"
        return try {
            val uid = requireUserId()
            val cleanTitle = title.trim().take(120)
            require(cleanTitle.isNotEmpty()) { "Task title can't be blank bestie" }
            val docRef = db.collection("users").document(uid).collection("tasks").document()
            docPath = docRef.path
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "title" to cleanTitle,
                    "startTime" to startTime.trim().take(10),
                    "endTime" to endTime.trim().take(10),
                    "sticker" to sticker.take(30),
                    "category" to category.take(30),
                    "completed" to false,
                    "completedDate" to "",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun toggleTaskCompleted(taskId: String, completed: Boolean): Result<Unit> {
        var docPath = "users/unknown/tasks/$taskId"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid).collection("tasks").document(taskId)
            docPath = ref.path
            ref.update(
                mapOf(
                    "completed" to completed,
                    "completedDate" to if (completed) todayIsoDate() else "",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteTask(taskId: String): Result<Unit> {
        var docPath = "users/unknown/tasks/$taskId"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid).collection("tasks").document(taskId)
            docPath = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun addGoal(title: String, targetMinutes: Long, sticker: String): Result<Unit> {
        var docPath = "users/unknown/goals"
        return try {
            val uid = requireUserId()
            val clean = title.trim().take(100)
            require(clean.isNotEmpty()) { "Goal needs a cute title!" }
            val ref = db.collection("users").document(uid).collection("goals").document()
            docPath = ref.path
            ref.set(
                mapOf(
                    "userId" to uid,
                    "title" to clean,
                    "targetMinutes" to targetMinutes.coerceIn(1L, 720L),
                    "elapsedSeconds" to 0L,
                    "goalDate" to todayIsoDate(),
                    "sticker" to sticker.take(30),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateGoalProgress(goalId: String, elapsedSeconds: Long, goalDate: String): Result<Unit> {
        var docPath = "users/unknown/goals/$goalId"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid).collection("goals").document(goalId)
            docPath = ref.path
            ref.update(
                mapOf(
                    "elapsedSeconds" to elapsedSeconds.coerceIn(0L, 864000L),
                    "goalDate" to goalDate.take(20),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteGoal(goalId: String): Result<Unit> {
        var docPath = "users/unknown/goals/$goalId"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid).collection("goals").document(goalId)
            docPath = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun addReminder(message: String, intensity: String): Result<Unit> {
        var docPath = "users/unknown/reminders"
        return try {
            val uid = requireUserId()
            val clean = message.trim().take(240)
            require(clean.isNotEmpty()) { "Write a message first!" }
            val safeIntensity = intensity.takeIf { it in BlueCatalog.INTENSITIES } ?: "sassy"
            val ref = db.collection("users").document(uid).collection("reminders").document()
            docPath = ref.path
            ref.set(
                mapOf(
                    "userId" to uid,
                    "message" to clean,
                    "intensity" to safeIntensity,
                    "enabled" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateReminder(reminderId: String, message: String, intensity: String, enabled: Boolean): Result<Unit> {
        var docPath = "users/unknown/reminders/$reminderId"
        return try {
            val uid = requireUserId()
            val safeIntensity = intensity.takeIf { it in BlueCatalog.INTENSITIES } ?: "sassy"
            val ref = db.collection("users").document(uid).collection("reminders").document(reminderId)
            docPath = ref.path
            ref.update(
                mapOf(
                    "message" to message.trim().take(240),
                    "intensity" to safeIntensity,
                    "enabled" to enabled,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteReminder(reminderId: String): Result<Unit> {
        var docPath = "users/unknown/reminders/$reminderId"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid).collection("reminders").document(reminderId)
            docPath = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun saveLearnCard(card: LearnCard): Result<Unit> {
        var docPath = "users/unknown/learnCards"
        return try {
            val uid = requireUserId()
            val col = db.collection("users").document(uid).collection("learnCards")
            val ref = if (card.id.isNotBlank()) col.document(card.id) else col.document()
            docPath = ref.path
            ref.set(
                mapOf(
                    "userId" to uid,
                    "topic" to card.topic.trim().take(40).ifBlank { "coding" },
                    "headline" to card.headline.trim().take(120),
                    "tldr" to card.tldr.trim().take(600),
                    "funFact" to card.funFact.trim().take(300),
                    "tryThis" to card.tryThis.trim().take(300),
                    "saved" to card.saved,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun toggleLearnCardSaved(cardId: String, saved: Boolean): Result<Unit> {
        var docPath = "users/unknown/learnCards/$cardId"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid).collection("learnCards").document(cardId)
            docPath = ref.path
            ref.update(
                mapOf(
                    "saved" to saved,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun saveStyleSuggestion(suggestion: StyleSuggestion): Result<Unit> {
        var docPath = "users/unknown/styleSaves"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid).collection("styleSaves").document()
            docPath = ref.path
            ref.set(
                mapOf(
                    "userId" to uid,
                    "category" to suggestion.category.trim().take(40).ifBlank { "Outfit" },
                    "title" to suggestion.title.trim().take(100),
                    "description" to suggestion.description.trim().take(500),
                    "paletteNote" to suggestion.paletteNote.trim().take(120),
                    "sticker" to suggestion.sticker.take(30).ifBlank { "lips" },
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteStyleSave(saveId: String): Result<Unit> {
        var docPath = "users/unknown/styleSaves/$saveId"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid).collection("styleSaves").document(saveId)
            docPath = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }
}
