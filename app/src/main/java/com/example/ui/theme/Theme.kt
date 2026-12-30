package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val MeowStackColorScheme = darkColorScheme(
    primary = TabbyOrange,
    onPrimary = PlumOutline,
    primaryContainer = TabbyOrangeDark,
    onPrimaryContainer = CreamMilk,
    secondary = MintLeaf,
    onSecondary = PlumOutline,
    secondaryContainer = MintLeafDark,
    onSecondaryContainer = CreamMilk,
    tertiary = ButterGold,
    onTertiary = PlumOutline,
    tertiaryContainer = BubblegumPink,
    onTertiaryContainer = CreamMilk,
    background = PlumDeep,
    onBackground = CreamMilk,
    surface = PlumPanel,
    onSurface = CreamMilk,
    surfaceVariant = PlumSurface,
    onSurfaceVariant = CreamWarm,
    outline = PlumOutline,
    outlineVariant = PlumSoft,
    error = TomatoRed,
    onError = CreamMilk
)

private val RetroShapes = Shapes(
    extraSmall = RoundedCornerShape(0.dp),
    small = RoundedCornerShape(2.dp),
    medium = RoundedCornerShape(4.dp),
    large = RoundedCornerShape(4.dp),
    extraLarge = RoundedCornerShape(6.dp)
)

@Composable
fun MeowStackTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = MeowStackColorScheme,
        typography = Typography,
        shapes = RetroShapes,
        content = content
    )
}
