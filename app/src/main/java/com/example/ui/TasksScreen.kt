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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.RadioButtonUnchecked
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
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.BlueCatalog
import com.example.data.StickerTask
import com.example.data.UiState
import com.example.ui.components.BevelButton
import com.example.ui.components.EmptyScrapState
import com.example.ui.components.GlassChip
import com.example.ui.components.GlitchTitleText
import com.example.ui.components.PixelHeartBar
import com.example.ui.components.RetroOsWindow
import com.example.ui.components.StickerBadge
import com.example.ui.theme.CreamPaper
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.LimeSparkle
import com.example.ui.theme.MutedInk
import com.example.ui.theme.TulipRed
import com.example.ui.theme.Win95Ink

@Composable
fun TasksScreen(
    tasksState: UiState<List<StickerTask>>,
    wallpaperPreset: String,
    onAddTask: (title: String, startTime: String, endTime: String, sticker: String, category: String) -> Unit,
    onToggleTask: (StickerTask) -> Unit,
    onDeleteTask: (String) -> Unit
) {
    var selectedCategory by remember { mutableStateOf("All") }
    var showAddDialog by remember { mutableStateOf(false) }

    val allTasks = (tasksState as? UiState.Success)?.data.orEmpty()
    val filtered = remember(allTasks, selectedCategory) {
        if (selectedCategory == "All") allTasks else allTasks.filter { it.category == selectedCategory }
    }
    val completedCount = allTasks.count { it.completed }
    val completionPct = if (allTasks.isEmpty()) 0f else completedCount.toFloat() / allTasks.size

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 110.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                GlitchTitleText(
                    text = "STICKER TO-DO",
                    fontSize = 24.sp,
                    mainColor = if (wallpaperPreset == "cream_scrap") ElectricBlue else CreamPaper,
                    modifier = Modifier.weight(1f)
                )
                BevelButton(
                    text = "+ TASK",
                    containerColor = LimeSparkle,
                    onClick = { showAddDialog = true },
                    modifier = Modifier.testTag("add_task_open_button")
                )
            }
        }

        // Daily progress hearts
        item {
            RetroOsWindow(title = "DAILY_SLAY_BAR.EXE", sticker = "tulip") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = "$completedCount / ${allTasks.size} CHECKED",
                            style = MaterialTheme.typography.titleLarge,
                            color = Win95Ink
                        )
                        Text(
                            text = if (allTasks.isNotEmpty() && completedCount == allTasks.size) {
                                "ALL DONE!! MAIN CHARACTER ENERGY!!"
                            } else {
                                "tap to check off for confetti & blips"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = MutedInk
                        )
                    }
                    PixelHeartBar(progress = completionPct, totalHearts = 5, heartSize = 22.dp)
                }
            }
        }

        // Category chips
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                BlueCatalog.CATEGORIES.forEach { cat ->
                    GlassChip(
                        label = cat.uppercase(),
                        selected = selectedCategory == cat,
                        onClick = { selectedCategory = cat }
                    )
                }
            }
        }

        if (tasksState is UiState.Error) {
            item {
                RetroOsWindow(title = "ERROR.SYS", sticker = "bang") {
                    Text(tasksState.message, color = TulipRed, style = MaterialTheme.typography.bodyMedium)
                }
            }
        } else if (filtered.isEmpty()) {
            item {
                RetroOsWindow(title = "NO_TASKS.TXT", sticker = "bandage") {
                    EmptyScrapState(
                        title = "blank paper vibes...",
                        subtitle = "smash + TASK to add a cute time window & sticker!",
                        sticker = "bandage"
                    )
                }
            }
        } else {
            items(filtered, key = { it.id }) { task ->
                StickerTaskCard(
                    task = task,
                    onToggle = { onToggleTask(task) },
                    onDelete = { onDeleteTask(task.id) }
                )
            }
        }
    }

    if (showAddDialog) {
        AddTaskDialog(
            onDismiss = { showAddDialog = false },
            onSave = { title, start, end, sticker, cat ->
                onAddTask(title, start, end, sticker, cat)
                showAddDialog = false
            }
        )
    }
}

@Composable
private fun StickerTaskCard(
    task: StickerTask,
    onToggle: () -> Unit,
    onDelete: () -> Unit
) {
    val shape = RoundedCornerShape(16.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(if (task.completed) CreamPaper.copy(alpha = 0.85f) else CreamPaper)
            .border(2.dp, if (task.completed) ElectricBlue else Win95Ink, shape)
            .clickable(onClick = onToggle)
            .padding(horizontal = 10.dp, vertical = 10.dp)
            .testTag("task_item_card"),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = onToggle) {
            Icon(
                imageVector = if (task.completed) Icons.Filled.CheckCircle else Icons.Filled.RadioButtonUnchecked,
                contentDescription = if (task.completed) "Completed" else "Complete task",
                tint = if (task.completed) TulipRed else ElectricBlue,
                modifier = Modifier.size(28.dp)
            )
        }
        StickerBadge(sticker = task.sticker, modifier = Modifier.size(34.dp))
        Spacer(Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = task.title,
                style = MaterialTheme.typography.titleMedium,
                color = Win95Ink,
                textDecoration = if (task.completed) TextDecoration.LineThrough else TextDecoration.None,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = "${task.startTime} → ${task.endTime}  •  ${task.category.uppercase()}",
                style = MaterialTheme.typography.labelMedium,
                color = if (task.completed) ElectricBlue else MutedInk
            )
        }
        IconButton(
            onClick = onDelete,
            modifier = Modifier.testTag("delete_task_button")
        ) {
            Icon(
                imageVector = Icons.Filled.Delete,
                contentDescription = "Delete task",
                tint = MutedInk,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
private fun AddTaskDialog(
    onDismiss: () -> Unit,
    onSave: (String, String, String, String, String) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var startTime by remember { mutableStateOf("18:00") }
    var endTime by remember { mutableStateOf("19:30") }
    var selectedSticker by remember { mutableStateOf("heart") }
    var selectedCategory by remember { mutableStateOf("Code") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CreamPaper,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StickerBadge(selectedSticker, modifier = Modifier.size(28.dp))
                Text("NEW STICKER TASK", style = MaterialTheme.typography.headlineMedium, color = Win95Ink)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { if (it.length <= 120) title = it },
                    label = { Text("What are we slaying?") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("task_title_input")
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = startTime,
                        onValueChange = { if (it.length <= 10) startTime = it },
                        label = { Text("From") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = endTime,
                        onValueChange = { if (it.length <= 10) endTime = it },
                        label = { Text("To") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Text("PICK A STICKER", style = MaterialTheme.typography.labelLarge, color = MutedInk)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    BlueCatalog.STICKERS.forEach { st ->
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (selectedSticker == st) LimeSparkle else CreamPaper)
                                .border(
                                    if (selectedSticker == st) 2.dp else 1.dp,
                                    Win95Ink,
                                    RoundedCornerShape(10.dp)
                                )
                                .clickable(role = Role.Button) { selectedSticker = st },
                            contentAlignment = Alignment.Center
                        ) {
                            StickerBadge(sticker = st, modifier = Modifier.size(28.dp))
                        }
                    }
                }
                Text("CATEGORY", style = MaterialTheme.typography.labelLarge, color = MutedInk)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    BlueCatalog.TASK_CATEGORIES.forEach { cat ->
                        GlassChip(
                            label = cat.uppercase(),
                            selected = selectedCategory == cat,
                            onClick = { selectedCategory = cat }
                        )
                    }
                }
            }
        },
        confirmButton = {
            BevelButton(
                text = "SLAP IT ON",
                containerColor = LimeSparkle,
                onClick = { onSave(title, startTime, endTime, selectedSticker, selectedCategory) },
                enabled = title.isNotBlank(),
                modifier = Modifier.testTag("save_task_button")
            )
        },
        dismissButton = {
            BevelButton(text = "CANCEL", onClick = onDismiss)
        }
    )
}
