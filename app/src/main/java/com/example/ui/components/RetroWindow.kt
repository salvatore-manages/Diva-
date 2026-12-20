package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.ui.theme.CreamPaper
import com.example.ui.theme.CreamPaperSoft
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.GlassCream
import com.example.ui.theme.HotPink
import com.example.ui.theme.LimeSparkle
import com.example.ui.theme.SoftShadow
import com.example.ui.theme.TulipRed
import com.example.ui.theme.Win95Grey
import com.example.ui.theme.Win95GreyDark
import com.example.ui.theme.Win95GreyLight
import com.example.ui.theme.Win95Ink
import com.example.ui.theme.Win95TitleEnd
import com.example.ui.theme.Win95TitleStart
import java.io.File
import kotlin.random.Random

@Composable
fun WallpaperBackdrop(
    preset: String,
    customPath: String,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    Box(modifier = modifier.fillMaxSize()) {
        if (preset == "custom" && customPath.isNotBlank() && File(customPath).exists()) {
            AsyncImage(
                model = ImageRequest.Builder(context)
                    .data(File(customPath))
                    .crossfade(true)
                    .build(),
                contentDescription = "Custom wallpaper background",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            // Soft readability scrim for frosted glass cards
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(ElectricBlue.copy(alpha = 0.22f))
            )
        } else {
            val drawableRes = when (preset) {
                "cream_scrap" -> R.drawable.img_wallpaper_cream_scrap
                "chrome_y2k" -> R.drawable.img_wallpaper_chrome_y2k
                else -> R.drawable.img_wallpaper_blue_grain
            }
            Image(
                painter = painterResource(id = drawableRes),
                contentDescription = "App wallpaper",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

@Composable
fun RetroOsWindow(
    title: String,
    modifier: Modifier = Modifier,
    sticker: String? = null,
    accentBar: Boolean = true,
    onCloseClick: (() -> Unit)? = null,
    contentPadding: PaddingValues = PaddingValues(14.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(18.dp)
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .shadow(14.dp, shape, ambientColor = SoftShadow, spotColor = SoftShadow)
            .clip(shape)
            .border(1.5.dp, GlassBorder, shape),
        shape = shape,
        color = GlassCream
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Retro Win95 Title Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 6.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(
                        if (accentBar) {
                            Brush.horizontalGradient(listOf(Win95TitleStart, Win95TitleEnd))
                        } else {
                            Brush.horizontalGradient(listOf(Win95GreyDark, Win95Grey))
                        }
                    )
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (sticker != null) {
                    StickerBadge(sticker = sticker, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                }
                Text(
                    text = title.uppercase(),
                    style = MaterialTheme.typography.labelLarge,
                    color = CreamPaperSoft,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(6.dp))
                // _ □ X classic window chrome (purely decorative unless onCloseClick supplied)
                Row(horizontalArrangement = Arrangement.spacedBy(3.dp), verticalAlignment = Alignment.CenterVertically) {
                    WinMiniGlyph("_")
                    WinMiniGlyph("□")
                    if (onCloseClick != null) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(3.dp))
                                .background(Win95Grey)
                                .border(1.dp, Win95Ink, RoundedCornerShape(3.dp))
                                .clickable(role = Role.Button, onClick = onCloseClick)
                                .padding(horizontal = 6.dp, vertical = 2.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("X", style = MaterialTheme.typography.labelSmall, color = Win95Ink, fontWeight = FontWeight.Bold)
                        }
                    } else {
                        WinMiniGlyph("X")
                    }
                }
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(contentPadding),
                content = content
            )
        }
    }
}

@Composable
private fun WinMiniGlyph(glyph: String) {
    Box(
        modifier = Modifier
            .size(18.dp)
            .clip(RoundedCornerShape(3.dp))
            .background(Win95Grey)
            .border(1.dp, Win95Ink, RoundedCornerShape(3.dp)),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = glyph,
            style = MaterialTheme.typography.labelSmall,
            color = Win95Ink,
            fontSize = 9.sp
        )
    }
}

@Composable
fun BevelButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color = Win95Grey,
    contentColor: Color = Win95Ink,
    showCursor: Boolean = false,
    enabled: Boolean = true
) {
    val shape = RoundedCornerShape(8.dp)
    Box(
        modifier = modifier
            .height(48.dp)
            .clip(shape)
            .background(if (enabled) containerColor else containerColor.copy(alpha = 0.5f))
            .border(2.dp, Win95Ink, shape)
            .padding(2.dp)
            .border(1.dp, Win95GreyLight, RoundedCornerShape(6.dp))
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = 14.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge,
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (showCursor) {
                Spacer(Modifier.width(6.dp))
                PixelHandCursor(modifier = Modifier.size(18.dp))
            }
        }
    }
}

@Composable
fun GlitchTitleText(
    text: String,
    fontSize: TextUnit = 30.sp,
    mainColor: Color = CreamPaper,
    modifier: Modifier = Modifier
) {
    Box(modifier = modifier) {
        Text(
            text = text,
            style = MaterialTheme.typography.displayLarge.copy(fontSize = fontSize),
            color = HotPink.copy(alpha = 0.72f),
            modifier = Modifier.offset(x = 3.dp, y = 2.dp),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = text,
            style = MaterialTheme.typography.displayLarge.copy(fontSize = fontSize),
            color = LimeSparkle.copy(alpha = 0.65f),
            modifier = Modifier.offset(x = (-2).dp, y = 1.dp),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = text,
            style = MaterialTheme.typography.displayLarge.copy(fontSize = fontSize),
            color = mainColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

private data class ConfettiPiece(
    val xFrac: Float,
    val speed: Float,
    val wobble: Float,
    val sizeDp: Float,
    val color: Color
)

@Composable
fun ConfettiOverlay(
    triggerCount: Int,
    modifier: Modifier = Modifier
) {
    if (triggerCount <= 0) return
    val progress = remember(triggerCount) { Animatable(0f) }
    val pieces = remember(triggerCount) {
        val colors = listOf(LimeSparkle, HotPink, TulipRed, CreamPaper, ElectricBlue, Color(0xFF8C92FF))
        List(44) {
            ConfettiPiece(
                xFrac = Random.nextFloat(),
                speed = 0.65f + Random.nextFloat() * 0.9f,
                wobble = (Random.nextFloat() - 0.5f) * 140f,
                sizeDp = 7f + Random.nextFloat() * 9f,
                color = colors[it % colors.size]
            )
        }
    }

    LaunchedEffect(triggerCount) {
        progress.snapTo(0f)
        progress.animateTo(1f, tween(durationMillis = 1500, easing = LinearEasing))
    }

    if (progress.value < 0.99f) {
        Canvas(modifier = modifier.fillMaxSize()) {
            val p = progress.value
            val alpha = (1f - p * 0.9f).coerceIn(0f, 1f)
            pieces.forEach { piece ->
                val x = piece.xFrac * size.width + piece.wobble * p
                val y = (-40f + p * piece.speed * (size.height * 0.95f))
                drawRect(
                    color = piece.color.copy(alpha = alpha),
                    topLeft = Offset(x, y),
                    size = Size(piece.sizeDp.dp.toPx(), (piece.sizeDp * 0.6f).dp.toPx())
                )
            }
        }
    }
}

@Composable
fun FunnyPopupBanner(
    visible: Boolean,
    appName: String,
    message: String,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = visible,
        enter = slideInVertically(initialOffsetY = { -it }) + fadeIn(),
        exit = slideOutVertically(targetOffsetY = { -it }) + fadeOut(),
        modifier = modifier
    ) {
        RetroOsWindow(
            title = "$appName!! ALERT",
            sticker = "bang",
            onCloseClick = onDismiss,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
            contentPadding = PaddingValues(14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                WobbleBox(maxDegrees = 9f, durationMs = 700) {
                    HalftoneBangSticker(modifier = Modifier.size(44.dp))
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = message,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = Win95Ink
                    )
                    Spacer(Modifier.height(6.dp))
                    BevelButton(
                        text = "OKAY FINE!!",
                        onClick = onDismiss,
                        containerColor = LimeSparkle,
                        showCursor = true,
                        modifier = Modifier.height(48.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun GlassChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    sticker: String? = null
) {
    val shape = RoundedCornerShape(12.dp)
    Box(
        modifier = modifier
            .height(48.dp)
            .clip(shape)
            .background(if (selected) LimeSparkle else GlassCream)
            .border(if (selected) 2.dp else 1.2.dp, if (selected) Win95Ink else GlassBorder, shape)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 14.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            if (sticker != null) {
                StickerBadge(sticker = sticker, modifier = Modifier.size(18.dp))
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = Win95Ink,
                maxLines = 1
            )
        }
    }
}

@Composable
fun EmptyScrapState(
    title: String,
    subtitle: String,
    sticker: String = "tulip",
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        WobbleBox {
            StickerBadge(sticker = sticker, modifier = Modifier.size(64.dp))
        }
        Spacer(Modifier.height(10.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = Win95Ink
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = Win95Ink.copy(alpha = 0.72f)
        )
    }
}
