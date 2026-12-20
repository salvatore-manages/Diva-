package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.CreamPaper
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.HotPink
import com.example.ui.theme.LimeSparkle
import com.example.ui.theme.TulipRed
import com.example.ui.theme.Win95Ink
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun WobbleBox(
    modifier: Modifier = Modifier,
    maxDegrees: Float = 5f,
    durationMs: Int = 2400,
    content: @Composable () -> Unit
) {
    val infinite = rememberInfiniteTransition(label = "wobble")
    val angle by infinite.animateFloat(
        initialValue = -maxDegrees,
        targetValue = maxDegrees,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMs, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "wobble_angle"
    )
    Box(
        modifier = modifier.graphicsLayer { rotationZ = angle },
        contentAlignment = Alignment.Center
    ) {
        content()
    }
}

@Composable
fun PixelHeartBar(
    progress: Float, // 0f..1f
    totalHearts: Int = 5,
    heartSize: Dp = 28.dp,
    modifier: Modifier = Modifier
) {
    val clamped = progress.coerceIn(0f, 1f)
    val scaled = clamped * totalHearts
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        for (i in 0 until totalHearts) {
            val heartFill = (scaled - i).coerceIn(0f, 1f)
            PixelHeart(fillFraction = heartFill, modifier = Modifier.size(heartSize))
        }
    }
}

@Composable
fun PixelHeart(
    fillFraction: Float,
    modifier: Modifier = Modifier,
    activeColor: Color = TulipRed
) {
    Canvas(modifier = modifier) {
        val cols = 9f
        val rows = 8f
        val px = minOf(size.width / cols, size.height / rows)
        val ox = (size.width - cols * px) / 2f
        val oy = (size.height - rows * px) / 2f

        val outlineMask = listOf(
            "001101100",
            "011111110",
            "111111111",
            "111111111",
            "011111110",
            "001111100",
            "000111000",
            "000010000"
        )
        val fillMask = listOf(
            "000000000",
            "001101100",
            "011111110",
            "011111110",
            "001111100",
            "000111000",
            "000010000",
            "000000000"
        )
        val filledCols = when {
            fillFraction >= 0.9f -> 9
            fillFraction >= 0.35f -> 5
            else -> 0
        }

        // Draw chunky black outline + 3D bottom drop pixel
        outlineMask.forEachIndexed { r, row ->
            row.forEachIndexed { c, ch ->
                if (ch == '1') {
                    drawRect(
                        color = Win95Ink,
                        topLeft = Offset(ox + c * px, oy + r * px),
                        size = Size(px + 0.6f, px + 0.6f)
                    )
                }
            }
        }
        // Draw interior cream/red
        fillMask.forEachIndexed { r, row ->
            row.forEachIndexed { c, ch ->
                if (ch == '1') {
                    val isFilled = c < filledCols
                    drawRect(
                        color = if (isFilled) activeColor else Color.White,
                        topLeft = Offset(ox + c * px, oy + r * px),
                        size = Size(px + 0.4f, px + 0.4f)
                    )
                }
            }
        }
        // Crisp retro specular pixel shine
        if (filledCols >= 3) {
            drawRect(
                color = Color.White,
                topLeft = Offset(ox + 2f * px, oy + 2f * px),
                size = Size(px, px)
            )
        }
    }
}

@Composable
fun StickerBadge(
    sticker: String,
    modifier: Modifier = Modifier.size(34.dp)
) {
    when (sticker) {
        "heart" -> PixelHeart(fillFraction = 1f, modifier = modifier)
        "star" -> ChromeStarSticker(modifier = modifier)
        "tulip" -> TulipBouquetSticker(modifier = modifier)
        "bang" -> HalftoneBangSticker(modifier = modifier)
        "lips" -> HalftoneLipsSticker(modifier = modifier)
        "sparkle" -> SparkleBurst(modifier = modifier)
        "bear" -> TeddySticker(modifier = modifier)
        "bandage" -> BandageSticker(modifier = modifier)
        else -> PixelHeart(fillFraction = 1f, modifier = modifier)
    }
}

@Composable
fun ChromeStarSticker(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val outerR = size.minDimension * 0.48f
        val innerR = size.minDimension * 0.19f
        val path = Path()
        for (i in 0 until 10) {
            val angle = -PI / 2.0 + i * (PI / 5.0) + (if (i == 0) 0.14 else 0.0)
            val r = if (i % 2 == 0) outerR * (if (i == 6) 1.06f else 1f) else innerR
            val x = cx + (cos(angle) * r).toFloat()
            val y = cy + (sin(angle) * r).toFloat()
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        path.close()

        // White die-cut border
        drawPath(
            path = path,
            color = Color.White,
            style = Stroke(width = size.minDimension * 0.14f, join = StrokeJoin.Round)
        )
        // Liquid chrome holographic fill
        drawPath(
            path = path,
            brush = Brush.linearGradient(
                colors = listOf(
                    Color(0xFFFFFFFF),
                    Color(0xFFA7B5FF),
                    Color(0xFFFF7DC8),
                    Color(0xFFDCFF4D),
                    Color(0xFF626BFF),
                    Color(0xFFEFF3FF)
                ),
                start = Offset(0f, 0f),
                end = Offset(size.width, size.height)
            )
        )
        drawPath(
            path = path,
            color = Win95Ink.copy(alpha = 0.7f),
            style = Stroke(width = size.minDimension * 0.045f, join = StrokeJoin.Round)
        )
    }
}

@Composable
fun HalftoneBangSticker(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val pad = w * 0.08f
        // Die-cut backing polygon
        drawRoundRect(
            color = Color.White,
            topLeft = Offset(pad, pad),
            size = Size(w - pad * 2, h - pad * 2),
            cornerRadius = CornerRadius(w * 0.18f, w * 0.18f)
        )
        val strokes = listOf(0.26f to 0.44f, 0.54f to 0.74f)
        strokes.forEachIndexed { idx, (l, r) ->
            val slant = if (idx == 0) -0.04f else 0.05f
            val bar = Path().apply {
                moveTo(w * (l + slant), h * 0.16f)
                lineTo(w * (r + slant), h * 0.14f)
                lineTo(w * (r - slant * 0.5f), h * 0.62f)
                lineTo(w * (l - slant * 0.5f), h * 0.62f)
                close()
            }
            drawPath(bar, Color.White)
            drawPath(bar, Win95Ink, style = Stroke(width = w * 0.06f, join = StrokeJoin.Round))
            // Halftone dots inside
            val dotR = w * 0.025f
            for (dy in 0..5) {
                for (dx in 0..1) {
                    drawCircle(
                        color = Win95Ink,
                        radius = dotR,
                        center = Offset(
                            w * (l + 0.06f + dx * 0.075f),
                            h * (0.22f + dy * 0.065f)
                        )
                    )
                }
            }
            // Dot below
            drawCircle(
                color = Win95Ink,
                radius = w * 0.085f,
                center = Offset(w * ((l + r) / 2f), h * (0.78f + idx * 0.03f))
            )
            drawCircle(
                color = Color.White,
                radius = w * 0.03f,
                center = Offset(w * ((l + r) / 2f - 0.02f), h * (0.76f + idx * 0.03f))
            )
        }
    }
}

@Composable
fun HalftoneLipsSticker(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val lipsPath = Path().apply {
            moveTo(w * 0.08f, h * 0.52f)
            cubicTo(w * 0.24f, h * 0.22f, w * 0.42f, h * 0.20f, w * 0.50f, h * 0.34f)
            cubicTo(w * 0.58f, h * 0.20f, w * 0.76f, h * 0.22f, w * 0.92f, h * 0.52f)
            cubicTo(w * 0.74f, h * 0.84f, w * 0.26f, h * 0.84f, w * 0.08f, h * 0.52f)
            close()
        }
        drawPath(
            lipsPath,
            color = Color.White,
            style = Stroke(width = w * 0.14f, join = StrokeJoin.Round)
        )
        drawPath(lipsPath, color = Win95Ink)
        // Glossy halftone dots on lower lip + white teeth line
        val teethPath = Path().apply {
            moveTo(w * 0.24f, h * 0.52f)
            quadraticTo(w * 0.50f, h * 0.44f, w * 0.76f, h * 0.52f)
            quadraticTo(w * 0.50f, h * 0.58f, w * 0.24f, h * 0.52f)
            close()
        }
        drawPath(teethPath, color = Color.White)
        for (i in 0..4) {
            drawCircle(
                color = Color.White.copy(alpha = 0.85f),
                radius = w * (0.018f + (if (i == 2) 0.012f else 0f)),
                center = Offset(w * (0.30f + i * 0.10f), h * 0.67f)
            )
        }
    }
}

@Composable
fun TulipBouquetSticker(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        // Kraft paper wrap
        val paper = Path().apply {
            moveTo(w * 0.14f, h * 0.40f)
            lineTo(w * 0.50f, h * 0.92f)
            lineTo(w * 0.86f, h * 0.40f)
            lineTo(w * 0.50f, h * 0.20f)
            close()
        }
        drawPath(paper, color = Color.White, style = Stroke(width = w * 0.10f, join = StrokeJoin.Round))
        drawPath(paper, color = Color(0xFFDCC9AF))
        // Stems
        val stemColors = Color(0xFF2D6A4F)
        drawLine(stemColors, Offset(w * 0.36f, h * 0.38f), Offset(w * 0.50f, h * 0.72f), strokeWidth = w * 0.045f, cap = StrokeCap.Round)
        drawLine(stemColors, Offset(w * 0.50f, h * 0.30f), Offset(w * 0.50f, h * 0.74f), strokeWidth = w * 0.045f, cap = StrokeCap.Round)
        drawLine(stemColors, Offset(w * 0.64f, h * 0.38f), Offset(w * 0.50f, h * 0.72f), strokeWidth = w * 0.045f, cap = StrokeCap.Round)
        // Red tulip buds
        listOf(
            Offset(w * 0.34f, h * 0.34f),
            Offset(w * 0.50f, h * 0.25f),
            Offset(w * 0.66f, h * 0.34f)
        ).forEach { c ->
            drawOval(
                color = TulipRed,
                topLeft = Offset(c.x - w * 0.11f, c.y - h * 0.13f),
                size = Size(w * 0.22f, h * 0.24f)
            )
            drawCircle(
                color = HotPink.copy(alpha = 0.65f),
                radius = w * 0.035f,
                center = Offset(c.x - w * 0.03f, c.y - h * 0.05f)
            )
        }
        // Ribbon bow
        drawRoundRect(
            color = CreamPaper,
            topLeft = Offset(w * 0.34f, h * 0.62f),
            size = Size(w * 0.32f, h * 0.10f),
            cornerRadius = CornerRadius(8f, 8f)
        )
        drawCircle(color = Win95Ink, radius = w * 0.04f, center = Offset(w * 0.50f, h * 0.67f))
    }
}

@Composable
fun SparkleBurst(
    modifier: Modifier = Modifier,
    primaryColor: Color = LimeSparkle,
    accentColor: Color = HotPink
) {
    Canvas(modifier = modifier) {
        fun draw4Point(cx: Float, cy: Float, r: Float, color: Color) {
            val p = Path().apply {
                moveTo(cx, cy - r)
                quadraticTo(cx, cy, cx + r, cy)
                quadraticTo(cx, cy, cx, cy + r)
                quadraticTo(cx, cy, cx - r, cy)
                quadraticTo(cx, cy, cx, cy - r)
                close()
            }
            drawPath(p, color)
        }
        draw4Point(size.width * 0.45f, size.height * 0.48f, size.minDimension * 0.42f, primaryColor)
        draw4Point(size.width * 0.78f, size.height * 0.24f, size.minDimension * 0.20f, accentColor)
        drawCircle(TulipRed, radius = size.minDimension * 0.08f, center = Offset(size.width * 0.20f, size.height * 0.78f))
    }
}

@Composable
fun TeddySticker(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val fur = Color(0xFFC68B59)
        val inner = Color(0xFFEED3B1)
        // Ears
        drawCircle(Color.White, w * 0.18f, Offset(w * 0.26f, h * 0.26f))
        drawCircle(Color.White, w * 0.18f, Offset(w * 0.74f, h * 0.26f))
        drawCircle(fur, w * 0.13f, Offset(w * 0.26f, h * 0.26f))
        drawCircle(fur, w * 0.13f, Offset(w * 0.74f, h * 0.26f))
        // Head
        drawCircle(Color.White, w * 0.36f, Offset(w * 0.50f, h * 0.54f))
        drawCircle(fur, w * 0.31f, Offset(w * 0.50f, h * 0.54f))
        // Snout
        drawOval(inner, Offset(w * 0.34f, h * 0.53f), Size(w * 0.32f, h * 0.21f))
        // Eyes + nose
        drawCircle(Win95Ink, w * 0.045f, Offset(w * 0.38f, h * 0.46f))
        drawCircle(Win95Ink, w * 0.045f, Offset(w * 0.62f, h * 0.46f))
        drawCircle(Win95Ink, w * 0.055f, Offset(w * 0.50f, h * 0.59f))
    }
}

@Composable
fun BandageSticker(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        drawRoundRect(
            color = Color.White,
            topLeft = Offset(w * 0.05f, h * 0.24f),
            size = Size(w * 0.90f, h * 0.52f),
            cornerRadius = CornerRadius(h * 0.26f, h * 0.26f)
        )
        drawRoundRect(
            color = Color(0xFFFFC1D6),
            topLeft = Offset(w * 0.10f, h * 0.30f),
            size = Size(w * 0.80f, h * 0.40f),
            cornerRadius = CornerRadius(h * 0.20f, h * 0.20f)
        )
        drawRoundRect(
            color = CreamPaper,
            topLeft = Offset(w * 0.34f, h * 0.32f),
            size = Size(w * 0.32f, h * 0.36f),
            cornerRadius = CornerRadius(6f, 6f)
        )
        // Little cute red heart on bandage
        drawCircle(TulipRed, w * 0.05f, Offset(w * 0.46f, h * 0.48f))
        drawCircle(TulipRed, w * 0.05f, Offset(w * 0.54f, h * 0.48f))
        val tri = Path().apply {
            moveTo(w * 0.415f, h * 0.50f)
            lineTo(w * 0.585f, h * 0.50f)
            lineTo(w * 0.50f, h * 0.62f)
            close()
        }
        drawPath(tri, TulipRed)
    }
}

@Composable
fun PixelHandCursor(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val px = size.minDimension / 12f
        val rows = listOf(
            "000110000000",
            "001221000000",
            "001221000000",
            "001221111000",
            "001221221100",
            "111222222210",
            "122222222210",
            "012222222210",
            "001222222100",
            "000111111000"
        )
        rows.forEachIndexed { r, row ->
            row.forEachIndexed { c, ch ->
                when (ch) {
                    '1' -> drawRect(Win95Ink, Offset(c * px, r * px + px), Size(px + 0.5f, px + 0.5f))
                    '2' -> drawRect(Color.White, Offset(c * px, r * px + px), Size(px + 0.5f, px + 0.5f))
                }
            }
        }
    }
}
