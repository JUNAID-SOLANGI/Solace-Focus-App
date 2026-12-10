package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val SolaceColorScheme = lightColorScheme(
    primary = SolaceLeaf,
    onPrimary = SolaceWhite,
    primaryContainer = SolacePillActive,
    onPrimaryContainer = SolaceForest,
    secondary = SolaceSun,
    onSecondary = SolaceWhite,
    secondaryContainer = SolaceWarmCream,
    onSecondaryContainer = SolaceGoldText,
    tertiary = MoodOnFireColor,
    onTertiary = SolaceWhite,
    background = SolaceSkyMid,
    onBackground = SolaceInk,
    surface = SolacePaper,
    onSurface = SolaceInk,
    surfaceVariant = SolaceBadgeBg,
    onSurfaceVariant = SolaceDim,
    outline = SolaceBorder,
    outlineVariant = SolaceBevel,
    error = MoodGoodColor,
    onError = SolaceWhite,
)

val SolaceShapes = Shapes(
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(22.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(32.dp),
)

@Composable
fun SolaceTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = SolaceColorScheme,
        typography = SolaceTypography,
        shapes = SolaceShapes,
        content = content,
    )
}
