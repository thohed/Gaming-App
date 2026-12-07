package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val EsportsDarkColorScheme = darkColorScheme(
    primary = NeonPurple,
    onPrimary = Color.White,
    primaryContainer = NeonPurpleContainer,
    onPrimaryContainer = NeonPurpleBright,
    secondary = ElectricBlue,
    onSecondary = EsportsBlack,
    secondaryContainer = ElectricBlueContainer,
    onSecondaryContainer = ElectricBlueBright,
    tertiary = ChampionshipGold,
    onTertiary = EsportsBlack,
    background = EsportsBlack,
    onBackground = TextPrimary,
    surface = EsportsDeepNavy,
    onSurface = TextPrimary,
    surfaceVariant = EsportsCardSurface,
    onSurfaceVariant = TextSecondary,
    outline = EsportsBorderSubtle,
    error = CrimsonAlert,
    onError = Color.White
)

@Composable
fun MyApplicationTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = EsportsDarkColorScheme,
        typography = Typography,
        content = content
    )
}
