package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckBox
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CheckBox
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.BlueRepository
import com.example.data.GeminiAiService
import com.example.data.LocalPrefs
import com.example.data.SoundEngine
import com.example.data.UiState
import com.example.ui.components.ConfettiOverlay
import com.example.ui.components.FunnyPopupBanner
import com.example.ui.components.WallpaperBackdrop
import com.example.ui.theme.CreamPaper
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.GlassCream
import com.example.ui.theme.LimeSparkle
import com.example.ui.theme.MutedInk
import com.example.ui.theme.Win95Ink
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth

private data class BlueTab(
    val route: String,
    val label: String,
    val activeIcon: ImageVector,
    val inactiveIcon: ImageVector
)

private val BLUE_TABS = listOf(
    BlueTab("home", "Home", Icons.Filled.Home, Icons.Outlined.Home),
    BlueTab("tasks", "Tasks", Icons.Filled.CheckBox, Icons.Outlined.CheckBox),
    BlueTab("code", "Code", Icons.Filled.Code, Icons.Outlined.Code),
    BlueTab("style", "Style", Icons.Filled.AutoAwesome, Icons.Outlined.AutoAwesome),
    BlueTab("me", "Me", Icons.Filled.Person, Icons.Outlined.Person)
)

@Composable
fun BlueAppRoot() {
    val context = LocalContext.current
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    val localPrefs = remember(context) { LocalPrefs(context.applicationContext) }
    val prefsState by localPrefs.state.collectAsStateWithLifecycle(initialValue = com.example.data.LocalPrefsState())

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(
            appName = prefsState.cachedAppName,
            wallpaperPreset = prefsState.wallpaperPreset,
            customWallpaperPath = prefsState.customWallpaperPath,
            onAuthSuccess = { currentUser = Firebase.auth.currentUser }
        )
    } else {
        val uid = user.uid
        key(uid) {
            val viewModel: MainViewModel = viewModel(
                key = uid,
                factory = viewModelFactory {
                    addInitializer(MainViewModel::class) {
                        MainViewModel(
                            appContext = context.applicationContext,
                            repository = BlueRepository(context.applicationContext),
                            aiService = GeminiAiService(),
                            localPrefs = localPrefs,
                            soundEngine = SoundEngine(context.applicationContext)
                        )
                    }
                }
            )
            BlueMainShell(viewModel = viewModel)
        }
    }
}

@Composable
private fun BlueMainShell(viewModel: MainViewModel) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val profileState by viewModel.profileState.collectAsStateWithLifecycle()
    val tasksState by viewModel.tasksState.collectAsStateWithLifecycle()
    val goalsState by viewModel.goalsState.collectAsStateWithLifecycle()
    val remindersState by viewModel.remindersState.collectAsStateWithLifecycle()
    val learnCardsState by viewModel.learnCardsState.collectAsStateWithLifecycle()
    val styleSavesState by viewModel.styleSavesState.collectAsStateWithLifecycle()
    val localPrefs by viewModel.localPrefsState.collectAsStateWithLifecycle()

    val themePlaying by viewModel.themePlaying.collectAsStateWithLifecycle()
    val confettiCount by viewModel.confettiCount.collectAsStateWithLifecycle()
    val popupMessage by viewModel.popupMessage.collectAsStateWithLifecycle()
    val statusBanner by viewModel.statusBanner.collectAsStateWithLifecycle()
    val runningGoalId by viewModel.runningGoalId.collectAsStateWithLifecycle()
    val liveElapsedSeconds by viewModel.liveElapsedSeconds.collectAsStateWithLifecycle()
    val learnAiState by viewModel.learnAiState.collectAsStateWithLifecycle()
    val styleAiState by viewModel.styleAiState.collectAsStateWithLifecycle()
    val reminderIdeasState by viewModel.reminderIdeasState.collectAsStateWithLifecycle()

    val profile = (profileState as? UiState.Success)?.data
    val reminders = (remindersState as? UiState.Success)?.data.orEmpty()
    val milestones = remember(profile) { viewModel.buildMilestones(profile) }
    val appName = profile?.appName?.ifBlank { "BLUE" } ?: localPrefs.cachedAppName.ifBlank { "BLUE" }

    var currentTab by remember { mutableStateOf("home") }
    val snackbarHostState = remember { SnackbarHostState() }

    if (currentTab != "home") {
        BackHandler { currentTab = "home" }
    }

    LaunchedEffect(statusBanner) {
        val msg = statusBanner
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearStatusBanner()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = { viewModel.onFirstUserTap() }
            )
    ) {
        WallpaperBackdrop(
            preset = localPrefs.wallpaperPreset,
            customPath = localPrefs.customWallpaperPath
        )

        Scaffold(
            containerColor = Color.Transparent,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color.Transparent)
                ) {
                    NavigationBar(
                        containerColor = GlassCream,
                        contentColor = Win95Ink,
                        windowInsets = WindowInsets.navigationBars,
                        tonalElevation = 8.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(width = 1.5.dp, color = Win95Ink)
                    ) {
                        BLUE_TABS.forEach { tab ->
                            val selected = currentTab == tab.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = {
                                    viewModel.onFirstUserTap()
                                    currentTab = tab.route
                                },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.activeIcon else tab.inactiveIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = {
                                    Text(
                                        text = tab.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        maxLines = 1
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = Win95Ink,
                                    selectedTextColor = ElectricBlue,
                                    indicatorColor = LimeSparkle,
                                    unselectedIconColor = MutedInk,
                                    unselectedTextColor = MutedInk
                                ),
                                modifier = Modifier.testTag("tab_${tab.route}")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .padding(bottom = innerPadding.calculateBottomPadding()),
                contentAlignment = Alignment.TopCenter
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 600.dp)
                ) {
                    when (currentTab) {
                        "home" -> HomeScreen(
                            profile = profile,
                            localPrefs = localPrefs,
                            tasksState = tasksState,
                            goalsState = goalsState,
                            reminders = reminders,
                            learnCardsState = learnCardsState,
                            learnAiState = learnAiState,
                            themePlaying = themePlaying,
                            liveElapsedSeconds = liveElapsedSeconds,
                            onToggleThemePlay = { viewModel.toggleThemePlayback() },
                            onToggleThemeMute = { viewModel.toggleThemeMute() },
                            onVolumeChange = { viewModel.setThemeVolume(it) },
                            onToggleTask = { viewModel.toggleTask(it, profile) },
                            onToggleTopic = { viewModel.toggleTopic(it, profile?.selectedTopics ?: listOf("coding", "AI", "design")) },
                            onGenerateLearnCard = { viewModel.generateDailyLearnCard(profile?.selectedTopics ?: listOf("coding", "AI", "design"), appName) },
                            onToggleSaveLearnCard = { viewModel.toggleLearnCardSaved(it) },
                            onTestFunnyPopup = { viewModel.showRandomFunnyPopup(profile, reminders, alsoNotifySystem = false) },
                            onGoToTab = { tab ->
                                viewModel.onFirstUserTap()
                                currentTab = tab
                            }
                        )
                        "tasks" -> TasksScreen(
                            tasksState = tasksState,
                            wallpaperPreset = localPrefs.wallpaperPreset,
                            onAddTask = { t, s, e, st, c -> viewModel.addTask(t, s, e, st, c) },
                            onToggleTask = { viewModel.toggleTask(it, profile) },
                            onDeleteTask = { viewModel.deleteTask(it) }
                        )
                        "code" -> CodeScreen(
                            profile = profile,
                            goalsState = goalsState,
                            runningGoalId = runningGoalId,
                            liveElapsedSeconds = liveElapsedSeconds,
                            wallpaperPreset = localPrefs.wallpaperPreset,
                            onToggleTimer = { viewModel.toggleGoalTimer(it, profile) },
                            onAddQuickMinutes = { g, m -> viewModel.addQuickMinutes(g, m, profile) },
                            onResetTimer = { viewModel.resetGoalTimer(it) },
                            onAddGoal = { t, m, st -> viewModel.addGoal(t, m, st) },
                            onDeleteGoal = { viewModel.deleteGoal(it) }
                        )
                        "style" -> StyleScreen(
                            styleAiState = styleAiState,
                            styleSavesState = styleSavesState,
                            wallpaperPreset = localPrefs.wallpaperPreset,
                            onAnalyzeStyle = { desc, bmp -> viewModel.runStyleLab(desc, bmp) },
                            onSaveStyleCard = { viewModel.saveStyleCard(it) },
                            onDeleteStyleSave = { viewModel.deleteStyleSave(it) }
                        )
                        "me" -> MeScreen(
                            profile = profile,
                            localPrefs = localPrefs,
                            remindersState = remindersState,
                            reminderIdeasState = reminderIdeasState,
                            milestones = milestones,
                            themePlaying = themePlaying,
                            onUpdateAppName = { viewModel.updateAppName(it) },
                            onUpdateDisplayName = { viewModel.updateDisplayName(it) },
                            onSetWallpaperPreset = { viewModel.setWallpaperPreset(it) },
                            onImportCustomWallpaper = { viewModel.importCustomWallpaper(it) },
                            onToggleSfxMute = { viewModel.toggleSfxMute() },
                            onToggleThemePlay = { viewModel.toggleThemePlayback() },
                            onToggleThemeMute = { viewModel.toggleThemeMute() },
                            onVolumeChange = { viewModel.setThemeVolume(it) },
                            onImportThemeAudio = { uri, name -> viewModel.importCustomThemeSong(uri, name) },
                            onDeleteThemeAudio = { viewModel.deleteCustomThemeSong() },
                            onSetIntensity = {
                                viewModel.setNotificationIntensity(
                                    it,
                                    appName,
                                    profile?.reminderTimes ?: listOf("09:30", "15:00", "21:00"),
                                    reminders
                                )
                            },
                            onUpdateReminderTimes = {
                                viewModel.updateReminderTimes(it, appName, profile?.notificationIntensity ?: "sassy", reminders)
                            },
                            onAddReminder = { msg, inten -> viewModel.addReminder(msg, inten) },
                            onToggleReminder = { viewModel.toggleReminder(it) },
                            onDeleteReminder = { viewModel.deleteReminder(it) },
                            onGenerateReminderIdeas = { viewModel.generateReminderIdeas(it) },
                            onTestPopupAndNotify = { viewModel.showRandomFunnyPopup(profile, reminders, alsoNotifySystem = true) },
                            onDownloadCertificate = { viewModel.downloadCertificate(it, profile) },
                            onSignOut = {
                                viewModel.soundEngine.releaseThemePlayer()
                                signOutUser(credentialManager, scope)
                            }
                        )
                    }
                }
            }
        }

        // In-app floating chaotic reminder alert banner
        FunnyPopupBanner(
            visible = popupMessage != null,
            appName = appName,
            message = popupMessage.orEmpty(),
            onDismiss = { viewModel.dismissPopup() },
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = 12.dp)
                .widthIn(max = 520.dp)
        )

        // Global confetti burst overlay
        ConfettiOverlay(triggerCount = confettiCount)
    }
}
