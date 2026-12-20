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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.BlueCatalog
import com.example.data.FocusGoal
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.data.todayIsoDate
import com.example.ui.components.BevelButton
import com.example.ui.components.ChromeStarSticker
import com.example.ui.components.EmptyScrapState
import com.example.ui.components.GlitchTitleText
import com.example.ui.components.PixelHeartBar
import com.example.ui.components.RetroOsWindow
import com.example.ui.components.StickerBadge
import com.example.ui.components.WobbleBox
import com.example.ui.theme.CreamPaper
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.HotPink
import com.example.ui.theme.LimeSparkle
import com.example.ui.theme.MutedInk
import com.example.ui.theme.TulipRed
import com.example.ui.theme.Win95Ink

private fun formatDuration(totalSeconds: Long): String {
    val h = totalSeconds / 3600
    val m = (totalSeconds % 3600) / 60
    val s = totalSeconds % 60
    return if (h > 0) String.format("%d:%02d:%02d", h, m, s) else String.format("%02d:%02d", m, s)
}

@Composable
fun CodeScreen(
    profile: UserProfile?,
    goalsState: UiState<List<FocusGoal>>,
    runningGoalId: String?,
    liveElapsedSeconds: Map<String, Long>,
    wallpaperPreset: String,
    onToggleTimer: (FocusGoal) -> Unit,
    onAddQuickMinutes: (FocusGoal, Long) -> Unit,
    onResetTimer: (FocusGoal) -> Unit,
    onAddGoal: (String, Long, String) -> Unit,
    onDeleteGoal: (String) -> Unit
) {
    var showAddGoalDialog by remember { mutableStateOf(false) }
    val goals = (goalsState as? UiState.Success)?.data.orEmpty()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 110.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                GlitchTitleText(
                    text = "CODE & GOALS",
                    fontSize = 24.sp,
                    mainColor = if (wallpaperPreset == "cream_scrap") ElectricBlue else CreamPaper,
                    modifier = Modifier.weight(1f)
                )
                BevelButton(
                    text = "+ GOAL",
                    containerColor = LimeSparkle,
                    onClick = { showAddGoalDialog = true },
                    modifier = Modifier.testTag("add_goal_open_button")
                )
            }
        }

        // Lifetime stats mini-window
        item {
            RetroOsWindow(title = "STATS.LOG", sticker = "star") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    StatBlock(label = "STREAK", value = "${profile?.streakCount ?: 0}D", color = TulipRed)
                    StatBlock(label = "BEST", value = "${profile?.bestStreak ?: 0}D", color = HotPink)
                    StatBlock(label = "LOGGED", value = "${profile?.totalFocusMinutes ?: 0}m", color = ElectricBlue)
                }
            }
        }

        if (goals.isEmpty()) {
            item {
                RetroOsWindow(title = "NO_GOALS.EXE", sticker = "bear") {
                    EmptyScrapState(
                        title = "no coding timer yet?!",
                        subtitle = "tap + GOAL to add 'Learn to code 2 hours' or any custom grind!",
                        sticker = "star"
                    )
                }
            }
        } else {
            items(goals, key = { it.id }) { goal ->
                val isRunning = runningGoalId == goal.id
                val elapsed = if (goal.goalDate == todayIsoDate()) {
                    liveElapsedSeconds[goal.id] ?: goal.elapsedSeconds
                } else {
                    liveElapsedSeconds[goal.id] ?: 0L
                }
                val targetSecs = (goal.targetMinutes * 60L).coerceAtLeast(60L)
                val progress = (elapsed.toFloat() / targetSecs).coerceIn(0f, 1f)

                RetroOsWindow(
                    title = if (isRunning) "RUNNING ● ${goal.title}" else goal.title,
                    sticker = goal.sticker,
                    accentBar = isRunning
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            if (isRunning) {
                                WobbleBox(maxDegrees = 10f, durationMs = 900) {
                                    ChromeStarSticker(modifier = Modifier.size(34.dp))
                                }
                            }
                            Text(
                                text = formatDuration(elapsed),
                                style = MaterialTheme.typography.displayLarge.copy(fontSize = 30.sp),
                                color = if (progress >= 1f) TulipRed else ElectricBlue
                            )
                        }
                        Text(
                            text = "TARGET: ${goal.targetMinutes} MIN  •  ${(progress * 100).toInt()}%",
                            style = MaterialTheme.typography.labelMedium,
                            color = MutedInk
                        )
                        Spacer(Modifier.height(10.dp))
                        PixelHeartBar(
                            progress = progress,
                            totalHearts = 6,
                            heartSize = 32.dp
                        )
                        Spacer(Modifier.height(14.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            BevelButton(
                                text = if (isRunning) "PAUSE" else "START",
                                containerColor = if (isRunning) HotPink else LimeSparkle,
                                contentColor = if (isRunning) CreamPaper else Win95Ink,
                                showCursor = !isRunning,
                                onClick = { onToggleTimer(goal) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("goal_start_stop_button")
                            )
                            BevelButton(
                                text = "+15M",
                                onClick = { onAddQuickMinutes(goal, 15L) },
                                modifier = Modifier.testTag("goal_plus_15_button")
                            )
                            IconButton(
                                onClick = { onResetTimer(goal) },
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(CreamPaper)
                                    .border(1.5.dp, Win95Ink, RoundedCornerShape(8.dp))
                            ) {
                                Icon(Icons.Filled.RestartAlt, contentDescription = "Reset timer", tint = Win95Ink)
                            }
                            if (goal.id != "default_code_goal") {
                                IconButton(
                                    onClick = { onDeleteGoal(goal.id) },
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(CreamPaper)
                                        .border(1.5.dp, Win95Ink, RoundedCornerShape(8.dp))
                                ) {
                                    Icon(Icons.Filled.Delete, contentDescription = "Delete goal", tint = TulipRed)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddGoalDialog) {
        AddGoalDialog(
            onDismiss = { showAddGoalDialog = false },
            onSave = { title, mins, sticker ->
                onAddGoal(title, mins, sticker)
                showAddGoalDialog = false
            }
        )
    }
}

@Composable
private fun StatBlock(label: String, value: String, color: androidx.compose.ui.graphics.Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.headlineLarge, color = color)
        Text(label, style = MaterialTheme.typography.labelSmall, color = MutedInk)
    }
}

@Composable
private fun AddGoalDialog(
    onDismiss: () -> Unit,
    onSave: (String, Long, String) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var targetMinutes by remember { mutableStateOf("60") }
    var sticker by remember { mutableStateOf("star") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CreamPaper,
        title = { Text("NEW CUSTOM GOAL", style = MaterialTheme.typography.headlineMedium, color = Win95Ink) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { if (it.length <= 100) title = it },
                    label = { Text("e.g. Build portfolio, Read 30 mins") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = targetMinutes,
                    onValueChange = { targetMinutes = it.filter(Char::isDigit).take(3) },
                    label = { Text("Target minutes (1-720)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    BlueCatalog.STICKERS.forEach { st ->
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (sticker == st) LimeSparkle else CreamPaper)
                                .border(if (sticker == st) 2.dp else 1.dp, Win95Ink, RoundedCornerShape(10.dp))
                                .clickable(role = Role.Button) { sticker = st },
                            contentAlignment = Alignment.Center
                        ) {
                            StickerBadge(sticker = st, modifier = Modifier.size(28.dp))
                        }
                    }
                }
            }
        },
        confirmButton = {
            BevelButton(
                text = "LOCK IN",
                containerColor = LimeSparkle,
                onClick = {
                    val mins = targetMinutes.toLongOrNull()?.coerceIn(1L, 720L) ?: 60L
                    onSave(title, mins, sticker)
                },
                enabled = title.isNotBlank()
            )
        },
        dismissButton = { BevelButton(text = "NOPE", onClick = onDismiss) }
    )
}
