package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val NexusLightColorScheme = lightColorScheme(
    primary = SparkTealPrimary,
    onPrimary = Color.White,
    primaryContainer = SparkNavActivePill,
    onPrimaryContainer = SparkHeaderNavy,
    secondary = SparkHeaderBlue,
    onSecondary = Color.White,
    secondaryContainer = SparkAquaCard,
    onSecondaryContainer = SparkInk,
    tertiary = SparkMintCard,
    onTertiary = SparkInk,
    background = SparkSurfaceWhite,
    onBackground = SparkInk,
    surface = SparkSurfaceWhite,
    onSurface = SparkInk,
    surfaceVariant = SparkNavBarBg,
    onSurfaceVariant = SparkMutedInk,
    outline = SparkOutline
)

@Composable
fun NexusTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = NexusLightColorScheme,
        typography = NexusTypography,
        content = content
    )
}
