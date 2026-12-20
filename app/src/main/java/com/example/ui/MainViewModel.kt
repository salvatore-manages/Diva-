package com.example.ui

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AiTaskState
import com.example.data.BlueCatalog
import com.example.data.BlueRepository
import com.example.data.CertificateGenerator
import com.example.data.CertificateMilestone
import com.example.data.FocusGoal
import com.example.data.FunnyReminder
import com.example.data.GeminiAiService
import com.example.data.LearnCard
import com.example.data.LocalPrefs
import com.example.data.LocalPrefsState
import com.example.data.ReminderScheduler
import com.example.data.SfxType
import com.example.data.SoundEngine
import com.example.data.StickerTask
import com.example.data.StyleSuggestion
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.data.todayIsoDate
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

private const val TAG = "MainViewModel"

class MainViewModel(
    private val appContext: Context,
    private val repository: BlueRepository,
    private val aiService: GeminiAiService,
    private val localPrefs: LocalPrefs,
    val soundEngine: SoundEngine
) : ViewModel() {

    private fun <T> Flow<T>.asUiState(defaultError: String): StateFlow<UiState<T>> =
        this.map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val fsError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsError == null && error is CancellationException) throw error
                val root = fsError ?: error
                emit(UiState.Error(root.message ?: defaultError))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val profileState: StateFlow<UiState<UserProfile?>> =
        repository.observeProfile().asUiState("Couldn't load your profile")

    val tasksState: StateFlow<UiState<List<StickerTask>>> =
        repository.observeTasks().asUiState("Couldn't load your sticker tasks")

    val goalsState: StateFlow<UiState<List<FocusGoal>>> =
        repository.observeGoals().asUiState("Couldn't load your focus goals")

    val remindersState: StateFlow<UiState<List<FunnyReminder>>> =
        repository.observeReminders().asUiState("Couldn't load reminders")

    val learnCardsState: StateFlow<UiState<List<LearnCard>>> =
        repository.observeLearnCards().asUiState("Couldn't load learn cards")

    val styleSavesState: StateFlow<UiState<List<StyleSuggestion>>> =
        repository.observeStyleSaves().asUiState("Couldn't load saved styles")

    val localPrefsState: StateFlow<LocalPrefsState> =
        localPrefs.state.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), LocalPrefsState())

    // Active audio / playful UI effects
    private val _themePlaying = MutableStateFlow(false)
    val themePlaying: StateFlow<Boolean> = _themePlaying.asStateFlow()

    private var themeBootstrapped = false

    private val _confettiCount = MutableStateFlow(0)
    val confettiCount: StateFlow<Int> = _confettiCount.asStateFlow()

    private val _popupMessage = MutableStateFlow<String?>(null)
    val popupMessage: StateFlow<String?> = _popupMessage.asStateFlow()

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    // Focus timer state (supports running any goal!)
    private val _runningGoalId = MutableStateFlow<String?>(null)
    val runningGoalId: StateFlow<String?> = _runningGoalId.asStateFlow()

    private val _liveElapsedSeconds = MutableStateFlow<Map<String, Long>>(emptyMap())
    val liveElapsedSeconds: StateFlow<Map<String, Long>> = _liveElapsedSeconds.asStateFlow()

    private var timerJob: Job? = null

    // Gemini AI task states
    private val _learnAiState = MutableStateFlow<AiTaskState<LearnCard>>(AiTaskState.Idle)
    val learnAiState: StateFlow<AiTaskState<LearnCard>> = _learnAiState.asStateFlow()

    private val _styleAiState = MutableStateFlow<AiTaskState<List<StyleSuggestion>>>(AiTaskState.Idle)
    val styleAiState: StateFlow<AiTaskState<List<StyleSuggestion>>> = _styleAiState.asStateFlow()

    private val _reminderIdeasState = MutableStateFlow<AiTaskState<List<String>>>(AiTaskState.Idle)
    val reminderIdeasState: StateFlow<AiTaskState<List<String>>> = _reminderIdeasState.asStateFlow()

    init {
        val displayHint = Firebase.auth.currentUser?.displayName ?: "BESTIE"
        viewModelScope.launch {
            repository.ensureUserInitialized(displayHint)
        }
        viewModelScope.launch {
            localPrefs.state.collect { prefs ->
                soundEngine.sfxMuted = prefs.sfxMuted
                soundEngine.themeMuted = prefs.themeMuted
                soundEngine.themeVolume = prefs.themeVolume
            }
        }
    }

    fun onFirstUserTap() {
        soundEngine.playSfx(SfxType.TAP)
        if (!themeBootstrapped) {
            themeBootstrapped = true
            val prefs = localPrefsState.value
            if (!prefs.themeMuted) {
                soundEngine.startOrSwitchTheme(prefs.customThemeAudioPath.ifBlank { null }) { playing ->
                    _themePlaying.value = playing
                }
            }
        }
    }

    fun toggleThemePlayback() {
        soundEngine.playSfx(SfxType.TAP)
        themeBootstrapped = true
        val path = localPrefsState.value.customThemeAudioPath.ifBlank { null }
        soundEngine.toggleThemePlayback(path) { playing ->
            _themePlaying.value = playing
        }
    }

    fun toggleThemeMute() {
        val next = !localPrefsState.value.themeMuted
        soundEngine.themeMuted = next
        viewModelScope.launch {
            localPrefs.setThemeMuted(next)
            repository.updateProfileFields(mapOf("themeMuted" to next))
        }
    }

    fun setThemeVolume(volume: Float) {
        val clamped = volume.coerceIn(0f, 1f)
        soundEngine.themeVolume = clamped
        if (clamped > 0f && localPrefsState.value.themeMuted) {
            soundEngine.themeMuted = false
            viewModelScope.launch { localPrefs.setThemeMuted(false) }
        }
        viewModelScope.launch {
            localPrefs.setThemeVolume(clamped)
        }
    }

    fun toggleSfxMute() {
        val next = !localPrefsState.value.sfxMuted
        soundEngine.sfxMuted = next
        if (!next) soundEngine.playSfx(SfxType.TAP)
        viewModelScope.launch {
            localPrefs.setSfxMuted(next)
            repository.updateProfileFields(mapOf("sfxMuted" to next))
        }
    }

    fun importCustomThemeSong(uri: Uri, displayName: String) {
        viewModelScope.launch {
            val res = soundEngine.importCustomThemeAudio(uri, displayName)
            res.onSuccess { file ->
                localPrefs.setCustomThemeAudio(file.absolutePath, displayName.ifBlank { "My Theme Song" })
                soundEngine.startOrSwitchTheme(file.absolutePath) { playing ->
                    _themePlaying.value = playing
                }
                _statusBanner.value = "New theme song loaded!! vibes upgraded"
                soundEngine.playSfx(SfxType.LEVEL_UP)
            }.onFailure { err ->
                _statusBanner.value = "Couldn't load that song: ${err.localizedMessage}"
            }
        }
    }

    fun deleteCustomThemeSong() {
        viewModelScope.launch {
            val current = localPrefsState.value.customThemeAudioPath
            if (current.isNotBlank()) {
                withContext(Dispatchers.IO) { File(current).delete() }
            }
            localPrefs.clearCustomThemeAudio()
            soundEngine.startOrSwitchTheme(null) { playing -> _themePlaying.value = playing }
            soundEngine.playSfx(SfxType.DELETE)
            _statusBanner.value = "Back to the default BLUE chiptune loop"
        }
    }

    fun setWallpaperPreset(preset: String) {
        soundEngine.playSfx(SfxType.TAP)
        viewModelScope.launch {
            localPrefs.setWallpaperPreset(preset)
            repository.updateProfileFields(mapOf("wallpaperPreset" to preset))
        }
    }

    fun importCustomWallpaper(uri: Uri) {
        viewModelScope.launch {
            val saved = withContext(Dispatchers.IO) {
                try {
                    val dest = File(appContext.filesDir, "custom_wallpaper.jpg")
                    appContext.contentResolver.openInputStream(uri)?.use { input ->
                        FileOutputStream(dest).use { out -> input.copyTo(out) }
                    }
                    dest.takeIf { it.exists() && it.length() > 0 }
                } catch (e: Exception) {
                    Log.e(TAG, "Wallpaper import failed", e)
                    null
                }
            }
            if (saved != null) {
                localPrefs.setCustomWallpaper(saved.absolutePath)
                repository.updateProfileFields(mapOf("wallpaperPreset" to "custom"))
                soundEngine.playSfx(SfxType.CHECK)
                _statusBanner.value = "New wallpaper slayed!!"
            } else {
                _statusBanner.value = "Oops, couldn't save that wallpaper"
            }
        }
    }

    fun updateAppName(newName: String) {
        val clean = newName.trim().take(20).ifBlank { "BLUE" }
        soundEngine.playSfx(SfxType.CHECK)
        viewModelScope.launch {
            localPrefs.setCachedAppName(clean)
            repository.updateProfileFields(mapOf("appName" to clean))
            _statusBanner.value = "Renamed your OS to $clean!!"
        }
    }

    fun updateDisplayName(newName: String) {
        val clean = newName.trim().take(50).ifBlank { "BESTIE" }
        soundEngine.playSfx(SfxType.CHECK)
        viewModelScope.launch {
            repository.updateProfileFields(mapOf("displayName" to clean))
            _statusBanner.value = "Cert name updated to $clean"
        }
    }

    fun triggerConfetti() {
        _confettiCount.value += 1
    }

    fun clearStatusBanner() {
        _statusBanner.value = null
    }

    fun dismissPopup() {
        soundEngine.playSfx(SfxType.TAP)
        _popupMessage.value = null
    }

    fun showRandomFunnyPopup(profile: UserProfile?, reminders: List<FunnyReminder>, alsoNotifySystem: Boolean = false) {
        val intensity = profile?.notificationIntensity ?: "sassy"
        val customPool = reminders.filter { it.enabled }.map { it.message }
        val defaultPool = BlueCatalog.DEFAULT_MESSAGES[intensity].orEmpty()
        val combined = (customPool + defaultPool).ifEmpty { listOf("BABEEE... GET BACK ON WORK!!") }
        val chosen = combined.random()
        soundEngine.playSfx(SfxType.POPUP)
        _popupMessage.value = chosen
        if (alsoNotifySystem) {
            ReminderScheduler.showNotificationNow(appContext, profile?.appName ?: "BLUE", chosen)
        }
    }

    // --- TASKS ---
    fun addTask(title: String, startTime: String, endTime: String, sticker: String, category: String) {
        if (title.isBlank()) {
            _statusBanner.value = "Give your task a cute name first!!"
            return
        }
        soundEngine.playSfx(SfxType.CHECK)
        viewModelScope.launch {
            val res = repository.addTask(title, startTime, endTime, sticker, category)
            res.onFailure { _statusBanner.value = "Couldn't add task: ${it.localizedMessage}" }
        }
    }

    fun toggleTask(task: StickerTask, profile: UserProfile?) {
        val next = !task.completed
        viewModelScope.launch {
            val res = repository.toggleTaskCompleted(task.id, next)
            res.onSuccess {
                if (next) {
                    triggerConfetti()
                    val streakRes = profile?.let { repository.recordStreakCheckIn(it, completedDelta = 1L) }
                    val leveled = streakRes?.getOrNull() == true
                    soundEngine.playSfx(if (leveled) SfxType.LEVEL_UP else SfxType.CHECK)
                    if (leveled) {
                        _statusBanner.value = "STREAK UP!! Pixel hearts restored"
                    }
                } else {
                    soundEngine.playSfx(SfxType.TAP)
                }
            }.onFailure {
                _statusBanner.value = "Couldn't update task: ${it.localizedMessage}"
            }
        }
    }

    fun deleteTask(taskId: String) {
        soundEngine.playSfx(SfxType.DELETE)
        viewModelScope.launch {
            repository.deleteTask(taskId)
        }
    }

    // --- FOCUS / CODE GOALS ---
    fun addGoal(title: String, targetMinutes: Long, sticker: String) {
        if (title.isBlank()) {
            _statusBanner.value = "Goal needs a name, diva!"
            return
        }
        soundEngine.playSfx(SfxType.CHECK)
        viewModelScope.launch {
            repository.addGoal(title, targetMinutes, sticker)
                .onFailure { _statusBanner.value = "Couldn't create goal: ${it.localizedMessage}" }
        }
    }

    fun toggleGoalTimer(goal: FocusGoal, profile: UserProfile?) {
        if (_runningGoalId.value == goal.id) {
            stopAndPersistGoalTimer(goal, profile)
        } else {
            // Stop previous goal if running
            val prevId = _runningGoalId.value
            if (prevId != null) {
                val prevSecs = _liveElapsedSeconds.value[prevId]
                if (prevSecs != null) {
                    viewModelScope.launch {
                        repository.updateGoalProgress(prevId, prevSecs, todayIsoDate())
                    }
                }
            }
            timerJob?.cancel()
            val today = todayIsoDate()
            val baseSeconds = if (goal.goalDate == today) {
                _liveElapsedSeconds.value[goal.id] ?: goal.elapsedSeconds
            } else {
                0L
            }
            _runningGoalId.value = goal.id
            _liveElapsedSeconds.value = _liveElapsedSeconds.value + (goal.id to baseSeconds)
            soundEngine.playSfx(SfxType.TAP)
            timerJob = viewModelScope.launch {
                var tickCount = 0
                while (true) {
                    delay(1000L)
                    val cur = (_liveElapsedSeconds.value[goal.id] ?: baseSeconds) + 1L
                    _liveElapsedSeconds.value = _liveElapsedSeconds.value + (goal.id to cur)
                    tickCount++
                    // Hit target celebration!
                    if (cur == goal.targetMinutes * 60L) {
                        triggerConfetti()
                        soundEngine.playSfx(SfxType.LEVEL_UP)
                        _statusBanner.value = "GOAL COMPLETE!! Iconic energy!!"
                        profile?.let { repository.recordStreakCheckIn(it, minutesDelta = goal.targetMinutes) }
                    }
                    // Auto-sync every 20 seconds
                    if (tickCount % 20 == 0) {
                        repository.updateGoalProgress(goal.id, cur, today)
                    }
                }
            }
        }
    }

    fun stopAndPersistGoalTimer(goal: FocusGoal, profile: UserProfile?) {
        timerJob?.cancel()
        timerJob = null
        val elapsed = _liveElapsedSeconds.value[goal.id] ?: goal.elapsedSeconds
        _runningGoalId.value = null
        soundEngine.playSfx(SfxType.TAP)
        viewModelScope.launch {
            val deltaMin = ((elapsed - goal.elapsedSeconds).coerceAtLeast(0L)) / 60L
            repository.updateGoalProgress(goal.id, elapsed, todayIsoDate())
            if (profile != null && (elapsed >= 60L)) {
                repository.recordStreakCheckIn(profile, minutesDelta = deltaMin)
            }
        }
    }

    fun addQuickMinutes(goal: FocusGoal, minutes: Long, profile: UserProfile?) {
        val today = todayIsoDate()
        val current = if (goal.goalDate == today) {
            _liveElapsedSeconds.value[goal.id] ?: goal.elapsedSeconds
        } else 0L
        val updated = current + minutes * 60L
        _liveElapsedSeconds.value = _liveElapsedSeconds.value + (goal.id to updated)
        soundEngine.playSfx(SfxType.STREAK_UP)
        if (updated >= goal.targetMinutes * 60L && current < goal.targetMinutes * 60L) {
            triggerConfetti()
            _statusBanner.value = "SLAYED ${goal.title.uppercase()}!!"
        }
        viewModelScope.launch {
            repository.updateGoalProgress(goal.id, updated, today)
            profile?.let { repository.recordStreakCheckIn(it, minutesDelta = minutes) }
        }
    }

    fun resetGoalTimer(goal: FocusGoal) {
        if (_runningGoalId.value == goal.id) {
            timerJob?.cancel()
            _runningGoalId.value = null
        }
        _liveElapsedSeconds.value = _liveElapsedSeconds.value + (goal.id to 0L)
        soundEngine.playSfx(SfxType.DELETE)
        viewModelScope.launch {
            repository.updateGoalProgress(goal.id, 0L, todayIsoDate())
        }
    }

    fun deleteGoal(goalId: String) {
        if (_runningGoalId.value == goalId) {
            timerJob?.cancel()
            _runningGoalId.value = null
        }
        soundEngine.playSfx(SfxType.DELETE)
        viewModelScope.launch { repository.deleteGoal(goalId) }
    }

    // --- REMINDERS ---
    fun setNotificationIntensity(intensity: String, appName: String, times: List<String>, reminders: List<FunnyReminder>) {
        soundEngine.playSfx(SfxType.TAP)
        viewModelScope.launch {
            repository.updateProfileFields(mapOf("notificationIntensity" to intensity))
            val pool = reminders.filter { it.enabled }.map { it.message } + BlueCatalog.DEFAULT_MESSAGES[intensity].orEmpty()
            ReminderScheduler.scheduleDailyReminders(appContext, appName, times, pool)
        }
    }

    fun updateReminderTimes(times: List<String>, appName: String, intensity: String, reminders: List<FunnyReminder>) {
        soundEngine.playSfx(SfxType.CHECK)
        val clean = times.distinct().take(10)
        viewModelScope.launch {
            repository.updateProfileFields(mapOf("reminderTimes" to clean))
            val pool = reminders.filter { it.enabled }.map { it.message } + BlueCatalog.DEFAULT_MESSAGES[intensity].orEmpty()
            ReminderScheduler.scheduleDailyReminders(appContext, appName, clean, pool)
        }
    }

    fun addReminder(message: String, intensity: String) {
        if (message.isBlank()) return
        soundEngine.playSfx(SfxType.CHECK)
        viewModelScope.launch {
            repository.addReminder(message, intensity)
                .onFailure { _statusBanner.value = "Couldn't save reminder: ${it.localizedMessage}" }
        }
    }

    fun toggleReminder(reminder: FunnyReminder) {
        soundEngine.playSfx(SfxType.TAP)
        viewModelScope.launch {
            repository.updateReminder(reminder.id, reminder.message, reminder.intensity, !reminder.enabled)
        }
    }

    fun updateReminderText(reminder: FunnyReminder, newText: String) {
        if (newText.isBlank()) return
        soundEngine.playSfx(SfxType.CHECK)
        viewModelScope.launch {
            repository.updateReminder(reminder.id, newText, reminder.intensity, reminder.enabled)
        }
    }

    fun deleteReminder(reminderId: String) {
        soundEngine.playSfx(SfxType.DELETE)
        viewModelScope.launch { repository.deleteReminder(reminderId) }
    }

    fun generateReminderIdeas(intensity: String) {
        soundEngine.playSfx(SfxType.TAP)
        viewModelScope.launch {
            _reminderIdeasState.value = AiTaskState.Loading
            try {
                val ideas = aiService.generateReminderIdeas(intensity, "coding 2 hours, finishing daily to-dos")
                _reminderIdeasState.value = AiTaskState.Success(ideas)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Reminder idea generation failed", e)
                _reminderIdeasState.value = AiTaskState.Error(e.localizedMessage ?: "Couldn't cook ideas right now")
            }
        }
    }

    // --- LEARN SOMETHING NEW (GEMINI) ---
    fun toggleTopic(topic: String, currentTopics: List<String>) {
        soundEngine.playSfx(SfxType.TAP)
        val updated = if (topic in currentTopics) {
            (currentTopics - topic).ifEmpty { listOf(topic) }
        } else {
            (currentTopics + topic).take(12)
        }
        viewModelScope.launch {
            repository.updateProfileFields(mapOf("selectedTopics" to updated))
        }
    }

    fun generateDailyLearnCard(topics: List<String>, appName: String) {
        soundEngine.playSfx(SfxType.TAP)
        viewModelScope.launch {
            _learnAiState.value = AiTaskState.Loading
            try {
                val card = aiService.generateLearnCard(topics, appName)
                _learnAiState.value = AiTaskState.Success(card)
                repository.saveLearnCard(card)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Learn card failed", e)
                _learnAiState.value = AiTaskState.Error(e.localizedMessage ?: "Gemini tripped! Try again.")
            }
        }
    }

    fun toggleLearnCardSaved(card: LearnCard) {
        soundEngine.playSfx(SfxType.CHECK)
        viewModelScope.launch {
            if (card.id.isNotBlank()) {
                repository.toggleLearnCardSaved(card.id, !card.saved)
            } else {
                repository.saveLearnCard(card.copy(saved = true))
            }
        }
    }

    // --- STYLE LAB (GEMINI MULTIMODAL — PHOTO STAYS ON DEVICE ONLY) ---
    fun runStyleLab(description: String, photo: Bitmap?) {
        if (description.isBlank() && photo == null) {
            _statusBanner.value = "Drop a photo or describe your vibe first!!"
            return
        }
        soundEngine.playSfx(SfxType.TAP)
        viewModelScope.launch {
            _styleAiState.value = AiTaskState.Loading
            try {
                val cards = aiService.analyzeStyle(description, photo)
                _styleAiState.value = AiTaskState.Success(cards)
                soundEngine.playSfx(SfxType.LEVEL_UP)
                triggerConfetti()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Style Lab failed", e)
                _styleAiState.value = AiTaskState.Error(e.localizedMessage ?: "Style Lab glitch! Try again.")
            }
        }
    }

    fun saveStyleCard(card: StyleSuggestion) {
        soundEngine.playSfx(SfxType.CHECK)
        viewModelScope.launch {
            repository.saveStyleSuggestion(card)
                .onSuccess { _statusBanner.value = "Saved ${card.category} card!!" }
                .onFailure { _statusBanner.value = "Couldn't save style card: ${it.localizedMessage}" }
        }
    }

    fun deleteStyleSave(saveId: String) {
        soundEngine.playSfx(SfxType.DELETE)
        viewModelScope.launch { repository.deleteStyleSave(saveId) }
    }

    // --- CERTIFICATES ---
    fun buildMilestones(profile: UserProfile?): List<CertificateMilestone> {
        val best = maxOf(profile?.bestStreak ?: 0L, profile?.streakCount ?: 0L)
        val totalMins = profile?.totalFocusMinutes ?: 0L
        return listOf(
            CertificateMilestone(
                id = "streak_7",
                title = "7-Day Streak Icon",
                subtitle = "Showed up a whole week straight",
                badgeText = "7D",
                requiredDays = 7L,
                unlocked = best >= 7L,
                kind = "streak"
            ),
            CertificateMilestone(
                id = "streak_30",
                title = "30-Day Habit Legend",
                subtitle = "One entire month of locked-in energy",
                badgeText = "30D",
                requiredDays = 30L,
                unlocked = best >= 30L,
                kind = "streak"
            ),
            CertificateMilestone(
                id = "streak_100",
                title = "100-Day Final Boss",
                subtitle = "Unstoppable certified icon status",
                badgeText = "100D",
                requiredDays = 100L,
                unlocked = best >= 100L,
                kind = "streak"
            ),
            CertificateMilestone(
                id = "code_2h",
                title = "2-Hour Code Sprint",
                subtitle = "Cleared a full daily coding block",
                badgeText = "CODE",
                requiredDays = 120L,
                unlocked = totalMins >= 120L,
                kind = "code"
            )
        )
    }

    fun downloadCertificate(milestone: CertificateMilestone, profile: UserProfile?) {
        soundEngine.playSfx(SfxType.LEVEL_UP)
        triggerConfetti()
        viewModelScope.launch {
            val res = withContext(Dispatchers.IO) {
                val bmp = CertificateGenerator.renderCertificateBitmap(
                    context = appContext,
                    appName = profile?.appName ?: "BLUE",
                    recipientName = profile?.displayName ?: "BESTIE",
                    milestone = milestone
                )
                CertificateGenerator.saveAndShareCertificate(appContext, bmp, "${profile?.appName ?: "BLUE"}_${milestone.id}")
            }
            res.onSuccess {
                _statusBanner.value = "Certificate saved to Pictures/BLUE!!"
            }.onFailure {
                _statusBanner.value = "Couldn't export cert: ${it.localizedMessage}"
            }
        }
    }

    override fun onCleared() {
        timerJob?.cancel()
        soundEngine.releaseThemePlayer()
        super.onCleared()
    }
}
