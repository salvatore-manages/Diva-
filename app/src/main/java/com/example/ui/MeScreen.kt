package com.example.ui

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.data.AiTaskState
import com.example.data.BlueCatalog
import com.example.data.CertificateMilestone
import com.example.data.FunnyReminder
import com.example.data.LocalPrefsState
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.ui.components.BevelButton
import com.example.ui.components.GlassChip
import com.example.ui.components.GlitchTitleText
import com.example.ui.components.RetroOsWindow
import com.example.ui.components.StickerBadge
import com.example.ui.components.ThemePlayerBar
import com.example.ui.theme.CreamPaper
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.HotPink
import com.example.ui.theme.LimeSparkle
import com.example.ui.theme.MutedInk
import com.example.ui.theme.TulipRed
import com.example.ui.theme.Win95Ink

@Composable
fun MeScreen(
    profile: UserProfile?,
    localPrefs: LocalPrefsState,
    remindersState: UiState<List<FunnyReminder>>,
    reminderIdeasState: AiTaskState<List<String>>,
    milestones: List<CertificateMilestone>,
    themePlaying: Boolean,
    onUpdateAppName: (String) -> Unit,
    onUpdateDisplayName: (String) -> Unit,
    onSetWallpaperPreset: (String) -> Unit,
    onImportCustomWallpaper: (android.net.Uri) -> Unit,
    onToggleSfxMute: () -> Unit,
    onToggleThemePlay: () -> Unit,
    onToggleThemeMute: () -> Unit,
    onVolumeChange: (Float) -> Unit,
    onImportThemeAudio: (android.net.Uri, String) -> Unit,
    onDeleteThemeAudio: () -> Unit,
    onSetIntensity: (String) -> Unit,
    onUpdateReminderTimes: (List<String>) -> Unit,
    onAddReminder: (String, String) -> Unit,
    onToggleReminder: (FunnyReminder) -> Unit,
    onDeleteReminder: (String) -> Unit,
    onGenerateReminderIdeas: (String) -> Unit,
    onTestPopupAndNotify: () -> Unit,
    onDownloadCertificate: (CertificateMilestone) -> Unit,
    onSignOut: () -> Unit
) {
    val context = LocalContext.current
    val appName = profile?.appName?.ifBlank { "BLUE" } ?: localPrefs.cachedAppName.ifBlank { "BLUE" }
    val intensity = profile?.notificationIntensity ?: "sassy"
    val reminderTimes = profile?.reminderTimes ?: listOf("09:30", "15:00", "21:00")
    val reminders = (remindersState as? UiState.Success)?.data.orEmpty()

    var appNameDraft by remember(appName) { mutableStateOf(appName) }
    var displayNameDraft by remember(profile?.displayName) { mutableStateOf(profile?.displayName ?: "BESTIE") }
    var newReminderText by remember { mutableStateOf("") }
    var newTimeText by remember { mutableStateOf("20:30") }

    val wallpaperPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) onImportCustomWallpaper(uri)
    }

    val audioPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            val fileName = context.contentResolver.query(uri, null, null, null, null)?.use { c ->
                val idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (c.moveToFirst() && idx >= 0) c.getString(idx) else null
            } ?: "MyTheme.mp3"
            onImportThemeAudio(uri, fileName)
        }
    }

    val notifPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) onTestPopupAndNotify()
    }

    LaunchedEffect(profile?.appName) {
        if (!profile?.appName.isNullOrBlank()) appNameDraft = profile!!.appName
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 110.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                GlitchTitleText(
                    text = "ME & SETTINGS",
                    fontSize = 24.sp,
                    mainColor = if (localPrefs.wallpaperPreset == "cream_scrap") ElectricBlue else CreamPaper,
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = onSignOut,
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(CreamPaper)
                        .border(1.5.dp, Win95Ink, RoundedCornerShape(10.dp))
                        .testTag("sign_out_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = "Sign out", tint = TulipRed)
                }
            }
        }

        // IDENTITY & EDITABLE APP NAME
        item {
            RetroOsWindow(title = "IDENTITY.CFG", sticker = "heart") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = appNameDraft,
                            onValueChange = { if (it.length <= 20) appNameDraft = it },
                            label = { Text("App Name (default BLUE)") },
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("app_name_input")
                        )
                        BevelButton(
                            text = "SET",
                            containerColor = LimeSparkle,
                            onClick = { onUpdateAppName(appNameDraft) },
                            modifier = Modifier.testTag("save_app_name_button")
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = displayNameDraft,
                            onValueChange = { if (it.length <= 50) displayNameDraft = it },
                            label = { Text("Name on Certificates") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        BevelButton(
                            text = "SAVE",
                            onClick = { onUpdateDisplayName(displayNameDraft) }
                        )
                    }
                }
            }
        }

        // WALLPAPER & SFX
        item {
            RetroOsWindow(title = "WALLPAPER_&_SFX.SYS", sticker = "sparkle") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        BlueCatalog.WALLPAPERS.forEach { (key, label) ->
                            GlassChip(
                                label = label.uppercase(),
                                selected = localPrefs.wallpaperPreset == key,
                                onClick = {
                                    if (key == "custom") {
                                        wallpaperPicker.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    } else {
                                        onSetWallpaperPreset(key)
                                    }
                                }
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(
                                imageVector = if (localPrefs.sfxMuted) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                                contentDescription = "Sound effects toggle",
                                tint = ElectricBlue
                            )
                            Text("TAP & CONFETTI SFX", style = MaterialTheme.typography.labelLarge, color = Win95Ink)
                        }
                        Switch(
                            checked = !localPrefs.sfxMuted,
                            onCheckedChange = { onToggleSfxMute() }
                        )
                    }
                }
            }
        }

        // THEME SONG CONTROLS (UPLOAD / DELETE AUDIO OR MP4)
        item {
            ThemePlayerBar(
                appName = appName,
                trackName = localPrefs.customThemeAudioName.ifBlank { "BLUE.WAV — Y2K LOOP" },
                isPlaying = themePlaying,
                isMuted = localPrefs.themeMuted,
                volume = localPrefs.themeVolume,
                onTogglePlay = onToggleThemePlay,
                onToggleMute = onToggleThemeMute,
                onVolumeChange = onVolumeChange
            )
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                BevelButton(
                    text = "UPLOAD AUDIO/MP4",
                    containerColor = LimeSparkle,
                    onClick = { audioPicker.launch(arrayOf("audio/*", "video/mp4")) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("upload_theme_song_button")
                )
                if (localPrefs.customThemeAudioPath.isNotBlank()) {
                    BevelButton(
                        text = "DELETE",
                        containerColor = TulipRed,
                        contentColor = CreamPaper,
                        onClick = onDeleteThemeAudio
                    )
                }
            }
        }

        // FUNNY NOTIFICATIONS
        item {
            RetroOsWindow(title = "CHAOS_NOTIFS.EXE", sticker = "bang") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("INTENSITY", style = MaterialTheme.typography.labelLarge, color = MutedInk)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        BlueCatalog.INTENSITIES.forEach { lvl ->
                            GlassChip(
                                label = lvl.uppercase(),
                                selected = intensity == lvl,
                                onClick = { onSetIntensity(lvl) }
                            )
                        }
                    }

                    Text("SCHEDULED TIMES", style = MaterialTheme.typography.labelLarge, color = MutedInk)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        reminderTimes.forEach { t ->
                            GlassChip(
                                label = "$t ×",
                                selected = true,
                                onClick = {
                                    val next = reminderTimes - t
                                    onUpdateReminderTimes(next)
                                }
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = newTimeText,
                            onValueChange = { if (it.length <= 5) newTimeText = it },
                            label = { Text("HH:mm") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        BevelButton(
                            text = "+ TIME",
                            onClick = {
                                if (Regex("^\\d{2}:\\d{2}$").matches(newTimeText)) {
                                    onUpdateReminderTimes(reminderTimes + newTimeText)
                                }
                            }
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        BevelButton(
                            text = "TEST POPUP",
                            containerColor = LimeSparkle,
                            onClick = {
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    val granted = ContextCompat.checkSelfPermission(
                                        context,
                                        Manifest.permission.POST_NOTIFICATIONS
                                    ) == PackageManager.PERMISSION_GRANTED
                                    if (!granted) {
                                        notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                        return@BevelButton
                                    }
                                }
                                onTestPopupAndNotify()
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("test_notification_button")
                        )
                        BevelButton(
                            text = "AI IDEAS",
                            onClick = { onGenerateReminderIdeas(intensity) },
                            modifier = Modifier.testTag("generate_reminder_ideas_button")
                        )
                    }

                    if (reminderIdeasState is AiTaskState.Loading) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), color = ElectricBlue)
                            Text("cooking dramatic lines...", style = MaterialTheme.typography.bodySmall, color = MutedInk)
                        }
                    } else if (reminderIdeasState is AiTaskState.Error) {
                        Text(reminderIdeasState.message, color = TulipRed, style = MaterialTheme.typography.bodySmall)
                    } else if (reminderIdeasState is AiTaskState.Success) {
                        reminderIdeasState.data.forEach { idea ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(ElectricBlue.copy(alpha = 0.08f))
                                    .border(1.dp, ElectricBlue, RoundedCornerShape(10.dp))
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(idea, style = MaterialTheme.typography.bodySmall, color = Win95Ink, modifier = Modifier.weight(1f))
                                IconButton(onClick = { onAddReminder(idea, intensity) }) {
                                    Icon(Icons.Filled.Add, contentDescription = "Add AI reminder", tint = ElectricBlue)
                                }
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = newReminderText,
                            onValueChange = { if (it.length <= 240) newReminderText = it },
                            label = { Text("Add your own unhinged reminder...") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        BevelButton(
                            text = "ADD",
                            onClick = {
                                if (newReminderText.isNotBlank()) {
                                    onAddReminder(newReminderText, intensity)
                                    newReminderText = ""
                                }
                            }
                        )
                    }
                }
            }
        }

        items(reminders, key = { it.id }) { rem ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(CreamPaper)
                    .border(1.5.dp, Win95Ink, RoundedCornerShape(12.dp))
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Filled.NotificationsActive,
                    contentDescription = null,
                    tint = if (rem.enabled) HotPink else MutedInk,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(rem.message, style = MaterialTheme.typography.bodySmall, color = Win95Ink, fontWeight = FontWeight.SemiBold)
                    Text(rem.intensity.uppercase(), style = MaterialTheme.typography.labelSmall, color = ElectricBlue)
                }
                Switch(checked = rem.enabled, onCheckedChange = { onToggleReminder(rem) })
                IconButton(onClick = { onDeleteReminder(rem.id) }) {
                    Icon(Icons.Filled.Delete, contentDescription = "Delete reminder", tint = MutedInk)
                }
            }
        }

        // CUSTOM Y2K CERTIFICATES
        item {
            Spacer(Modifier.height(4.dp))
            GlitchTitleText(
                text = "CERTIFICATES",
                fontSize = 22.sp,
                mainColor = if (localPrefs.wallpaperPreset == "cream_scrap") ElectricBlue else CreamPaper
            )
        }

        items(milestones, key = { it.id }) { cert ->
            RetroOsWindow(
                title = "${cert.badgeText} // ${if (cert.unlocked) "UNLOCKED" else "PREVIEW"}",
                sticker = if (cert.unlocked) "star" else "tulip"
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StickerBadge(if (cert.unlocked) "star" else "tulip", modifier = Modifier.size(38.dp))
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(cert.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = Win95Ink)
                        Text(cert.subtitle, style = MaterialTheme.typography.bodySmall, color = MutedInk)
                    }
                    IconButton(
                        onClick = { onDownloadCertificate(cert) },
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(LimeSparkle)
                            .border(1.5.dp, Win95Ink, RoundedCornerShape(10.dp))
                            .testTag("download_cert_${cert.id}")
                    ) {
                        Icon(Icons.Filled.Download, contentDescription = "Download and share certificate", tint = Win95Ink)
                    }
                }
            }
        }
    }
}
