package com.example.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AiTaskState
import com.example.data.BlueCatalog
import com.example.data.FocusGoal
import com.example.data.FunnyReminder
import com.example.data.LearnCard
import com.example.data.LocalPrefsState
import com.example.data.StickerTask
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.data.todayIsoDate
import com.example.ui.components.BevelButton
import com.example.ui.components.ChromeStarSticker
import com.example.ui.components.EmptyScrapState
import com.example.ui.components.GlassChip
import com.example.ui.components.GlitchTitleText
import com.example.ui.components.HalftoneBangSticker
import com.example.ui.components.PixelHeartBar
import com.example.ui.components.RetroOsWindow
import com.example.ui.components.SparkleBurst
import com.example.ui.components.StickerBadge
import com.example.ui.components.ThemePlayerBar
import com.example.ui.components.TulipBouquetSticker
import com.example.ui.components.WobbleBox
import com.example.ui.theme.CreamPaper
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.HotPink
import com.example.ui.theme.LimeSparkle
import com.example.ui.theme.MutedInk
import com.example.ui.theme.TulipRed
import com.example.ui.theme.Win95Ink

@Composable
fun HomeScreen(
    profile: UserProfile?,
    localPrefs: LocalPrefsState,
    tasksState: UiState<List<StickerTask>>,
    goalsState: UiState<List<FocusGoal>>,
    reminders: List<FunnyReminder>,
    learnCardsState: UiState<List<LearnCard>>,
    learnAiState: AiTaskState<LearnCard>,
    themePlaying: Boolean,
    liveElapsedSeconds: Map<String, Long>,
    onToggleThemePlay: () -> Unit,
    onToggleThemeMute: () -> Unit,
    onVolumeChange: (Float) -> Unit,
    onToggleTask: (StickerTask) -> Unit,
    onToggleTopic: (String) -> Unit,
    onGenerateLearnCard: () -> Unit,
    onToggleSaveLearnCard: (LearnCard) -> Unit,
    onTestFunnyPopup: () -> Unit,
    onGoToTab: (String) -> Unit
) {
    val appName = profile?.appName?.ifBlank { "BLUE" } ?: localPrefs.cachedAppName.ifBlank { "BLUE" }
    val streak = profile?.streakCount ?: 0L
    val best = profile?.bestStreak ?: 0L
    val selectedTopics = profile?.selectedTopics ?: listOf("coding", "AI", "design")
    val trackName = localPrefs.customThemeAudioName.ifBlank { "BLUE.WAV — Y2K LOOP" }

    val tasks = (tasksState as? UiState.Success)?.data.orEmpty()
    val goals = (goalsState as? UiState.Success)?.data.orEmpty()
    val learnCards = (learnCardsState as? UiState.Success)?.data.orEmpty()
    val featuredLearn = (learnAiState as? AiTaskState.Success)?.data ?: learnCards.firstOrNull()
    val primaryGoal = goals.firstOrNull()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 110.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // HERO HEADER
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "GM ${(profile?.displayName ?: "BESTIE").uppercase()}!!",
                            style = MaterialTheme.typography.labelLarge,
                            color = if (localPrefs.wallpaperPreset == "cream_scrap") Win95Ink else LimeSparkle
                        )
                        SparkleBurst(modifier = Modifier.size(18.dp))
                    }
                    GlitchTitleText(
                        text = appName.uppercase(),
                        fontSize = 32.sp,
                        mainColor = if (localPrefs.wallpaperPreset == "cream_scrap") ElectricBlue else CreamPaper
                    )
                }
                WobbleBox(maxDegrees = 8f, durationMs = 2400) {
                    TulipBouquetSticker(modifier = Modifier.size(54.dp))
                }
                Spacer(Modifier.width(4.dp))
                IconButton(
                    onClick = onTestFunnyPopup,
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(LimeSparkle)
                        .border(2.dp, Win95Ink, RoundedCornerShape(12.dp))
                        .testTag("home_funny_alert_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.NotificationsActive,
                        contentDescription = "Trigger funny reminder popup",
                        tint = Win95Ink
                    )
                }
            }
        }

        // STREAK HEART BAR WINDOW
        item {
            RetroOsWindow(title = "STREAK_HP.SYS", sticker = "heart") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "$streak DAY STREAK",
                            style = MaterialTheme.typography.headlineLarge,
                            color = TulipRed
                        )
                        Text(
                            text = "BEST: $best DAYS • NEXT CERT: ${when { best < 7 -> 7; best < 30 -> 30; else -> 100 }}D",
                            style = MaterialTheme.typography.labelMedium,
                            color = MutedInk
                        )
                        Spacer(Modifier.height(10.dp))
                        PixelHeartBar(
                            progress = (streak.coerceAtLeast(0L) % 7L).let { if (streak > 0 && it == 0L) 1f else it / 7f },
                            totalHearts = 5,
                            heartSize = 30.dp
                        )
                    }
                    WobbleBox(maxDegrees = 6f, durationMs = 2600) {
                        ChromeStarSticker(modifier = Modifier.size(58.dp))
                    }
                }
            }
        }

        // THEME SONG DECK
        item {
            ThemePlayerBar(
                appName = appName,
                trackName = trackName,
                isPlaying = themePlaying,
                isMuted = localPrefs.themeMuted,
                volume = localPrefs.themeVolume,
                onTogglePlay = onToggleThemePlay,
                onToggleMute = onToggleThemeMute,
                onVolumeChange = onVolumeChange
            )
        }

        // PRIMARY DAILY CODE GOAL SNAPSHOT
        if (primaryGoal != null) {
            item {
                val secs = if (primaryGoal.goalDate == todayIsoDate()) {
                    liveElapsedSeconds[primaryGoal.id] ?: primaryGoal.elapsedSeconds
                } else 0L
                val pct = (secs.toFloat() / (primaryGoal.targetMinutes * 60f).coerceAtLeast(1f)).coerceIn(0f, 1f)
                RetroOsWindow(title = "DAILY_CODE.EXE", sticker = primaryGoal.sticker) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(primaryGoal.title, style = MaterialTheme.typography.titleLarge, color = Win95Ink)
                            Text(
                                text = "${secs / 60}m / ${primaryGoal.targetMinutes}m logged today",
                                style = MaterialTheme.typography.labelMedium,
                                color = ElectricBlue
                            )
                            Spacer(Modifier.height(8.dp))
                            PixelHeartBar(progress = pct, totalHearts = 5, heartSize = 24.dp)
                        }
                        Spacer(Modifier.width(8.dp))
                        BevelButton(
                            text = "OPEN",
                            containerColor = LimeSparkle,
                            onClick = { onGoToTab("code") },
                            showCursor = true,
                            modifier = Modifier.testTag("home_open_code_button")
                        )
                    }
                }
            }
        }

        // DAILY "LEARN THIS" GEMINI CARD
        item {
            RetroOsWindow(title = "LEARN_THIS.AI — GEMINI", sticker = "bang") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    BlueCatalog.TOPICS.forEach { topic ->
                        GlassChip(
                            label = topic.uppercase(),
                            selected = topic in selectedTopics,
                            onClick = { onToggleTopic(topic) }
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))

                when {
                    learnAiState is AiTaskState.Loading -> {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.padding(vertical = 12.dp)
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(24.dp), color = ElectricBlue)
                            Text("cooking your brain food...", style = MaterialTheme.typography.bodyMedium, color = MutedInk)
                        }
                    }
                    learnAiState is AiTaskState.Error -> {
                        Text(
                            text = "oops: ${learnAiState.message}",
                            style = MaterialTheme.typography.bodySmall,
                            color = TulipRed
                        )
                    }
                    featuredLearn != null -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(ElectricBlue.copy(alpha = 0.08f))
                                .border(1.5.dp, ElectricBlue, RoundedCornerShape(14.dp))
                                .padding(12.dp)
                        ) {
                            Column {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = "#${featuredLearn.topic.uppercase()}",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = HotPink,
                                        modifier = Modifier.weight(1f)
                                    )
                                    IconButton(
                                        onClick = { onToggleSaveLearnCard(featuredLearn) },
                                        modifier = Modifier.testTag("learn_card_save_button")
                                    ) {
                                        Icon(
                                            imageVector = if (featuredLearn.saved) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder,
                                            contentDescription = "Save learn card",
                                            tint = ElectricBlue
                                        )
                                    }
                                }
                                Text(
                                    text = featuredLearn.headline,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = Win95Ink
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = featuredLearn.tldr,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Win95Ink
                                )
                                if (featuredLearn.funFact.isNotBlank()) {
                                    Spacer(Modifier.height(6.dp))
                                    Text(
                                        text = "PLOT TWIST: ${featuredLearn.funFact}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = ElectricBlue
                                    )
                                }
                                if (featuredLearn.tryThis.isNotBlank()) {
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = "TRY RN: ${featuredLearn.tryThis}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = TulipRed
                                    )
                                }
                            }
                        }
                    }
                    else -> {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            HalftoneBangSticker(modifier = Modifier.size(36.dp))
                            Text(
                                text = "pick topics above & smash DROP KNOWLEDGE for your daily Gen Z brain snack!",
                                style = MaterialTheme.typography.bodyMedium,
                                color = Win95Ink
                            )
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))
                BevelButton(
                    text = if (featuredLearn == null) "DROP KNOWLEDGE" else "ANOTHER CARD",
                    containerColor = LimeSparkle,
                    showCursor = true,
                    onClick = onGenerateLearnCard,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("generate_learn_card_button")
                )
            }
        }

        // TODAY'S STICKER TO-DO PEEK
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "TODAY'S STICKERS (${tasks.count { it.completed }}/${tasks.size})",
                    style = MaterialTheme.typography.headlineMedium,
                    color = if (localPrefs.wallpaperPreset == "cream_scrap") Win95Ink else CreamPaper
                )
                BevelButton(
                    text = "ALL TASKS",
                    onClick = { onGoToTab("tasks") },
                    modifier = Modifier.testTag("home_all_tasks_button")
                )
            }
        }

        if (tasks.isEmpty()) {
            item {
                RetroOsWindow(title = "EMPTY.TXT", sticker = "bear") {
                    EmptyScrapState(
                        title = "zero tasks?? suspicious.",
                        subtitle = "tap ALL TASKS and slap a sticker goal on today!",
                        sticker = "bear"
                    )
                }
            }
        } else {
            items(tasks.take(4), key = { it.id }) { task ->
                HomeTaskPreviewRow(task = task, onToggle = { onToggleTask(task) })
            }
        }
    }
}

@Composable
private fun HomeTaskPreviewRow(task: StickerTask, onToggle: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(CreamPaper)
            .border(1.5.dp, Win95Ink, RoundedCornerShape(14.dp))
            .clickable(onClick = onToggle)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = if (task.completed) Icons.Filled.CheckCircle else Icons.Filled.RadioButtonUnchecked,
            contentDescription = if (task.completed) "Task completed" else "Mark task complete",
            tint = if (task.completed) TulipRed else ElectricBlue,
            modifier = Modifier.size(26.dp)
        )
        Spacer(Modifier.width(10.dp))
        StickerBadge(sticker = task.sticker, modifier = Modifier.size(28.dp))
        Spacer(Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = task.title,
                style = MaterialTheme.typography.titleMedium,
                color = Win95Ink,
                textDecoration = if (task.completed) TextDecoration.LineThrough else TextDecoration.None,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "${task.startTime}–${task.endTime} • ${task.category.uppercase()}",
                style = MaterialTheme.typography.labelMedium,
                color = MutedInk
            )
        }
    }
}
