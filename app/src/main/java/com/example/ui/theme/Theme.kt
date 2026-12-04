package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val LightColorScheme = lightColorScheme(
    primary = CrimsonPrimary,
    onPrimary = Color.White,
    primaryContainer = CrimsonContainer,
    onPrimaryContainer = OnCrimsonContainer,
    secondary = SaffronSecondary,
    onSecondary = Color.White,
    secondaryContainer = SaffronContainer,
    onSecondaryContainer = OnSaffronContainer,
    tertiary = TealTertiary,
    onTertiary = Color.White,
    tertiaryContainer = TealContainer,
    onTertiaryContainer = OnTealContainer,
    background = CreamBackground,
    onBackground = EspressoInk,
    surface = IvorySurface,
    onSurface = EspressoInk,
    surfaceVariant = WarmPaperVariant,
    onSurfaceVariant = MutedSepia,
    outline = WarmOutline
)

private val DarkColorScheme = darkColorScheme(
    primary = RosePrimaryDark,
    onPrimary = Color(0xFF47081B),
    primaryContainer = CrimsonContainerDark,
    onPrimaryContainer = Color(0xFFFFD9E1),
    secondary = AmberSecondaryDark,
    onSecondary = Color(0xFF3E2400),
    secondaryContainer = AmberContainerDark,
    onSecondaryContainer = Color(0xFFFEF3C7),
    tertiary = TealDark,
    onTertiary = Color(0xFF003733),
    tertiaryContainer = TealContainerDark,
    onTertiaryContainer = Color(0xFFCCFBF1),
    background = DarkEspressoBg,
    onBackground = CreamInkDark,
    surface = DarkMaroonSurface,
    onSurface = CreamInkDark,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = MutedSandDark,
    outline = WarmOutlineDark
)

val AiReelsShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp)
)

@Composable
fun AiReelsTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = AiReelsTypography,
        shapes = AiReelsShapes,
        content = content
    )
}
