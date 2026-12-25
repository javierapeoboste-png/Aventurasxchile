package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val LightColorScheme = lightColorScheme(
    primary = NavyPrimary,
    onPrimary = SnowWhite,
    primaryContainer = NavyContainer,
    onPrimaryContainer = OnNavyContainer,
    secondary = TurquoiseDark,
    onSecondary = SnowWhite,
    secondaryContainer = TurquoiseContainer,
    onSecondaryContainer = OnTurquoiseContainer,
    tertiary = SunYellow,
    onTertiary = OnSunYellow,
    tertiaryContainer = SunYellowContainer,
    onTertiaryContainer = OnSunYellow,
    background = IceBackground,
    onBackground = NavyPrimary,
    surface = SnowWhite,
    onSurface = NavyPrimary,
    surfaceVariant = MistSurfaceVariant,
    onSurfaceVariant = SlateText,
    outline = BorderMist,
    error = ErrorRed,
    onError = SnowWhite,
    errorContainer = ErrorRedLight,
    onErrorContainer = ErrorRed
)

private val DarkColorScheme = darkColorScheme(
    primary = TurquoiseBright,
    onPrimary = NavyDeep,
    primaryContainer = NavyMedium,
    onPrimaryContainer = SnowWhite,
    secondary = SunYellow,
    onSecondary = OnSunYellow,
    secondaryContainer = ColorTokens.DarkYellowContainer,
    onSecondaryContainer = SunYellowContainer,
    tertiary = TurquoiseAccent,
    onTertiary = NavyDeep,
    background = NavyDeep,
    onBackground = SnowWhite,
    surface = NavyPrimary,
    onSurface = SnowWhite,
    surfaceVariant = NavyMedium,
    onSurfaceVariant = NavyContainer,
    outline = NavyMedium,
    error = ErrorRedLight,
    onError = ErrorRed
)

private object ColorTokens {
    val DarkYellowContainer = androidx.compose.ui.graphics.Color(0xFF473900)
}

val AventurasShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun AventurasChileTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = AventurasTypography,
        shapes = AventurasShapes,
        content = content
    )
}
