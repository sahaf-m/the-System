package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val TrustQueueLightColors = lightColorScheme(
    primary = NavyPrimary,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFDCE6F4),
    onPrimaryContainer = NavyDeep,
    secondary = EmeraldAccent,
    onSecondary = Color.White,
    secondaryContainer = EmeraldSoft,
    onSecondaryContainer = EmeraldOnSoft,
    tertiary = AmberWarn,
    onTertiary = Color.White,
    tertiaryContainer = AmberSoft,
    onTertiaryContainer = AmberOnSoft,
    background = SlateBg,
    onBackground = SlateText,
    surface = CardWhite,
    onSurface = SlateText,
    surfaceVariant = Color(0xFFEAF0F7),
    onSurfaceVariant = SlateSubtle,
    outline = SlateBorder,
    outlineVariant = Color(0xFFE8EEF5),
    error = CrimsonAlert,
    onError = Color.White,
    errorContainer = CrimsonSoft,
    onErrorContainer = CrimsonOnSoft
)

private val TrustQueueDarkColors = darkColorScheme(
    primary = Color(0xFF8FB4E8),
    onPrimary = NavyDeep,
    primaryContainer = NavySurface,
    onPrimaryContainer = Color(0xFFE2ECFA),
    secondary = Color(0xFF34D399),
    onSecondary = Color(0xFF022C22),
    secondaryContainer = Color(0xFF064E3B),
    onSecondaryContainer = Color(0xFFA7F3D0),
    background = NavyDeep,
    onBackground = Color(0xFFF1F5F9),
    surface = NavyPrimary,
    onSurface = Color(0xFFF1F5F9),
    surfaceVariant = NavySurface,
    onSurfaceVariant = Color(0xFFCBD5E1),
    outline = NavyMuted,
    error = Color(0xFFF87171),
    onError = Color(0xFF450A0A)
)

val TrustQueueShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun TrustQueueTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) TrustQueueDarkColors else TrustQueueLightColors,
        typography = TrustQueueTypography,
        shapes = TrustQueueShapes,
        content = content
    )
}
