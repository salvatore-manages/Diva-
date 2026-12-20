package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val BlueColorScheme = lightColorScheme(
    primary = ElectricBlue,
    onPrimary = CreamPaperSoft,
    primaryContainer = ChromeTint,
    onPrimaryContainer = ElectricBlueDeep,
    secondary = HotPink,
    onSecondary = CreamPaperSoft,
    secondaryContainer = CreamPaper,
    onSecondaryContainer = Win95Ink,
    tertiary = TulipRed,
    onTertiary = CreamPaperSoft,
    tertiaryContainer = LimeSparkle,
    onTertiaryContainer = Win95Ink,
    background = ElectricBlue,
    onBackground = CreamPaperSoft,
    surface = GlassCream,
    onSurface = Win95Ink,
    surfaceVariant = Win95GreyLight,
    onSurfaceVariant = MutedInk,
    outline = Win95GreyDark,
    outlineVariant = ChromeSilver,
    error = TulipRed,
    onError = CreamPaperSoft
)

val BlueShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun BlueTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = BlueColorScheme,
        typography = AppTypography,
        shapes = BlueShapes,
        content = content
    )
}
