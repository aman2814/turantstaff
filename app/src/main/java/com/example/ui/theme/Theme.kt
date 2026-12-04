package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val LightShiftColorScheme = lightColorScheme(
    primary = ShiftRoyalBlue,
    onPrimary = Color.White,
    primaryContainer = ShiftBlueTint,
    onPrimaryContainer = ShiftRoyalBlue,
    secondary = ShiftEmeraldGreen,
    onSecondary = Color.White,
    secondaryContainer = ShiftGreenTint,
    onSecondaryContainer = ShiftEmeraldGreen,
    tertiary = ShiftUrgentRed,
    onTertiary = Color.White,
    tertiaryContainer = ShiftRedTint,
    onTertiaryContainer = ShiftUrgentRed,
    background = PureWhiteCard,
    onBackground = SlateTextPrimary,
    surface = PureWhiteCard,
    onSurface = SlateTextPrimary,
    surfaceVariant = OffWhiteBackground,
    onSurfaceVariant = SlateTextSecondary,
    outline = SlateBorder,
    error = ShiftUrgentRed,
    onError = Color.White,
    errorContainer = ShiftRedTint,
    onErrorContainer = ShiftUrgentRed
)

private val DarkShiftColorScheme = darkColorScheme(
    primary = ShiftRoyalBlueLight,
    onPrimary = Color.White,
    primaryContainer = Color(0xFF1E3A8A),
    onPrimaryContainer = Color.White,
    secondary = ShiftEmeraldGreen,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFF14532D),
    onSecondaryContainer = ShiftGreenTint,
    tertiary = ShiftUrgentRed,
    onTertiary = Color.White,
    background = Color(0xFF0F172A),
    onBackground = Color(0xFFF8FAFC),
    surface = Color(0xFF1E293B),
    onSurface = Color(0xFFF8FAFC),
    surfaceVariant = Color(0xFF334155),
    onSurfaceVariant = Color(0xFFCBD5E1),
    outline = Color(0xFF334155),
    error = ShiftUrgentRed,
    onError = Color.White
)

val ShiftBuddyShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun ShiftBuddyTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkShiftColorScheme else LightShiftColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = ShiftBuddyTypography,
        shapes = ShiftBuddyShapes,
        content = content
    )
}
