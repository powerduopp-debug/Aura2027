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

private val LightColors = lightColorScheme(
    primary = AuraRose,
    onPrimary = Color.White,
    primaryContainer = AuraSoftBlush,
    onPrimaryContainer = AuraRoseDeep,
    secondary = AuraLavender,
    onSecondary = Color.White,
    secondaryContainer = AuraSoftLilac,
    onSecondaryContainer = AuraInk,
    tertiary = AuraMatcha,
    onTertiary = Color.White,
    tertiaryContainer = AuraSoftMatcha,
    onTertiaryContainer = AuraInk,
    background = AuraCream,
    onBackground = AuraInk,
    surface = AuraCardLight,
    onSurface = AuraInk,
    surfaceVariant = Color(0xFFF3ECE6),
    onSurfaceVariant = AuraMutedInk,
    outline = AuraOutlineLight,
    outlineVariant = Color(0xFFEDE4DC),
    error = AuraError,
    onError = Color.White
)

private val DarkColors = darkColorScheme(
    primary = AuraRoseBright,
    onPrimary = Color(0xFF280513),
    primaryContainer = Color(0xFF4C162B),
    onPrimaryContainer = Color(0xFFFFD9E5),
    secondary = AuraLavenderLight,
    onSecondary = Color(0xFF1D1047),
    secondaryContainer = Color(0xFF33265A),
    onSecondaryContainer = Color(0xFFE9E2FF),
    tertiary = AuraMatchaLight,
    onTertiary = Color(0xFF002116),
    tertiaryContainer = Color(0xFF0F3D2D),
    onTertiaryContainer = Color(0xFFC2F7E2),
    background = AuraDarkCanvas,
    onBackground = AuraDarkInk,
    surface = AuraDarkSurface,
    onSurface = AuraDarkInk,
    surfaceVariant = AuraDarkSurfaceHigh,
    onSurfaceVariant = AuraDarkMuted,
    outline = AuraDarkOutline,
    outlineVariant = Color(0xFF2C2331),
    error = Color(0xFFFF6B87),
    onError = Color(0xFF2B000B)
)

val AuraShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(36.dp)
)

@Composable
fun Aura2027Theme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColors else LightColors
    MaterialTheme(
        colorScheme = colorScheme,
        typography = AuraTypography,
        shapes = AuraShapes,
        content = content
    )
}
