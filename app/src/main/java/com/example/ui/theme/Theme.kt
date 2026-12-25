package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

private val JadeIranColorScheme = darkColorScheme(
    primary = Firoozeh,
    onPrimary = AsphaltDeep,
    primaryContainer = FiroozehDark,
    onPrimaryContainer = TextPrimary,
    secondary = SaffronGold,
    onSecondary = AsphaltDeep,
    secondaryContainer = SaffronDark,
    onSecondaryContainer = TextPrimary,
    tertiary = BrakeRed,
    onTertiary = TextPrimary,
    background = AsphaltDeep,
    onBackground = TextPrimary,
    surface = AsphaltSurface,
    onSurface = TextPrimary,
    surfaceVariant = AsphaltElevated,
    onSurfaceVariant = TextSecondary,
    outline = AsphaltStroke,
    error = BrakeRed,
    onError = TextPrimary,
)

private val JadeIranShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun JadeIranTheme(
    content: @Composable () -> Unit,
) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        MaterialTheme(
            colorScheme = JadeIranColorScheme,
            typography = AppTypography,
            shapes = JadeIranShapes,
            content = content,
        )
    }
}
