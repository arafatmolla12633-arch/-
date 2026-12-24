package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.unit.dp

private val LightColorScheme = lightColorScheme(
    primary = PaddyEmerald,
    onPrimary = OnPaddyEmerald,
    primaryContainer = MistLeafContainer,
    onPrimaryContainer = OnMistLeafContainer,
    secondary = TerracottaClay,
    onSecondary = OnTerracottaClay,
    secondaryContainer = SoftTerracottaContainer,
    onSecondaryContainer = OnSoftTerracottaContainer,
    tertiary = HarvestOchre,
    onTertiary = OnHarvestOchre,
    tertiaryContainer = GoldenStrawContainer,
    onTertiaryContainer = OnGoldenStrawContainer,
    error = EmergencyCrimson,
    onError = OnEmergencyCrimson,
    errorContainer = EmergencyBlushContainer,
    onErrorContainer = OnEmergencyBlushContainer,
    background = IvoryBackground,
    onBackground = OnIvoryBackground,
    surface = IvorySurface,
    onSurface = OnIvoryBackground,
    surfaceVariant = IvorySurfaceDefault,
    onSurfaceVariant = MutedForestText,
    surfaceContainerLowest = IvorySurfaceLowest,
    surfaceContainerLow = IvorySurfaceLow,
    surfaceContainer = IvorySurfaceDefault,
    surfaceContainerHigh = IvorySurfaceHigh,
    surfaceContainerHighest = IvorySurfaceHighest,
    outline = SageOutline,
    outlineVariant = SageOutlineVariant,
)

private val DarkColorScheme = darkColorScheme(
    primary = DarkEmerald,
    onPrimary = OnDarkEmerald,
    primaryContainer = DarkEmeraldContainer,
    onPrimaryContainer = OnDarkEmeraldContainer,
    secondary = DarkTerracotta,
    onSecondary = OnDarkTerracotta,
    secondaryContainer = DarkTerracottaContainer,
    onSecondaryContainer = OnDarkTerracottaContainer,
    tertiary = DarkOchre,
    onTertiary = OnDarkOchre,
    tertiaryContainer = DarkOchreContainer,
    onTertiaryContainer = OnDarkOchreContainer,
    error = DarkEmergencyRed,
    onError = OnDarkEmergencyRed,
    errorContainer = DarkEmergencyContainer,
    onErrorContainer = OnDarkEmergencyContainer,
    background = NightForestBackground,
    onBackground = OnNightForestBackground,
    surface = NightForestBackground,
    onSurface = OnNightForestBackground,
    surfaceVariant = NightForestDefault,
    onSurfaceVariant = NightMutedText,
    surfaceContainerLowest = NightForestLowest,
    surfaceContainerLow = NightForestLow,
    surfaceContainer = NightForestDefault,
    surfaceContainerHigh = NightForestHigh,
    surfaceContainerHighest = NightForestHighest,
    outline = NightOutline,
    outlineVariant = NightOutlineVariant,
)

val AmarGramShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun AmarGramTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val extendedColors = if (darkTheme) DarkAmarGramExtendedColors else LightAmarGramExtendedColors

    CompositionLocalProvider(LocalAmarGramColors provides extendedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AppTypography,
            shapes = AmarGramShapes,
            content = content,
        )
    }
}
