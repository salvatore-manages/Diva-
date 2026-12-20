package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.HotPink
import com.example.ui.theme.LimeSparkle
import com.example.ui.theme.MutedInk
import com.example.ui.theme.TulipRed
import com.example.ui.theme.Win95Grey
import com.example.ui.theme.Win95Ink

@Composable
fun ThemePlayerBar(
    appName: String,
    trackName: String,
    isPlaying: Boolean,
    isMuted: Boolean,
    volume: Float,
    onTogglePlay: () -> Unit,
    onToggleMute: () -> Unit,
    onVolumeChange: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val infinite = rememberInfiniteTransition(label = "cd_spin")
    val spin by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(4200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "cd_angle"
    )

    RetroOsWindow(
        title = "${appName.ifBlank { "BLUE" }}.EXE — THEME DECK",
        sticker = "star",
        modifier = modifier,
        contentPadding = PaddingValues(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Album square + spinning pixel CD disc inspired by Risocast.exe reference
            Box(modifier = Modifier.size(width = 66.dp, height = 48.dp), contentAlignment = Alignment.CenterStart) {
                Canvas(
                    modifier = Modifier
                        .size(44.dp)
                        .offset(x = 22.dp)
                        .graphicsLayer { rotationZ = if (isPlaying) spin else 0f }
                ) {
                    drawCircle(
                        brush = Brush.sweepGradient(
                            listOf(Color(0xFFEAECEF), HotPink, LimeSparkle, ElectricBlue, Color(0xFFD8DAE0), Color(0xFFEAECEF))
                        )
                    )
                    drawCircle(Color.White, radius = size.minDimension * 0.19f)
                    drawCircle(Win95Ink, radius = size.minDimension * 0.09f)
                    drawCircle(Win95Ink, radius = size.minDimension * 0.49f, style = androidx.compose.ui.graphics.drawscope.Stroke(2f))
                }
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(
                            Brush.linearGradient(listOf(ElectricBlue, TulipRed, HotPink))
                        )
                        .border(1.5.dp, Win95Ink, RoundedCornerShape(8.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    SparkleBurst(modifier = Modifier.size(28.dp))
                }
            }
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = trackName,
                    style = MaterialTheme.typography.titleLarge,
                    color = Win95Ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (isPlaying) "● SPINNING LIVE" else "○ TAP PLAY TO VIBE",
                    style = MaterialTheme.typography.labelMedium,
                    color = if (isPlaying) ElectricBlue else MutedInk,
                    maxLines = 1
                )
            }
            IconButton(
                onClick = onTogglePlay,
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(LimeSparkle)
                    .border(1.5.dp, Win95Ink, RoundedCornerShape(10.dp))
                    .testTag("theme_play_button")
            ) {
                Icon(
                    imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                    contentDescription = if (isPlaying) "Pause theme song" else "Play theme song",
                    tint = Win95Ink
                )
            }
            Spacer(Modifier.width(6.dp))
            IconButton(
                onClick = onToggleMute,
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(Win95Grey)
                    .border(1.5.dp, Win95Ink, RoundedCornerShape(10.dp))
                    .testTag("theme_mute_button")
            ) {
                Icon(
                    imageVector = if (isMuted) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                    contentDescription = if (isMuted) "Unmute theme song" else "Mute theme song",
                    tint = Win95Ink
                )
            }
        }
        Spacer(Modifier.height(4.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("VOL", style = MaterialTheme.typography.labelSmall, color = MutedInk)
            Spacer(Modifier.width(8.dp))
            Slider(
                value = if (isMuted) 0f else volume,
                onValueChange = onVolumeChange,
                colors = SliderDefaults.colors(
                    thumbColor = HotPink,
                    activeTrackColor = ElectricBlue,
                    inactiveTrackColor = Win95Grey
                ),
                modifier = Modifier
                    .weight(1f)
                    .testTag("theme_volume_slider")
            )
            Text(
                text = "${((if (isMuted) 0f else volume) * 100).toInt()}%",
                style = MaterialTheme.typography.labelSmall,
                color = Win95Ink
            )
        }
    }
}
