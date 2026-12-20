package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val BharatDriveColorScheme = darkColorScheme(
    primary = SaffronPrimary,
    onPrimary = ObsidianNight,
    primaryContainer = SaffronDarkContainer,
    onPrimaryContainer = SaffronBright,
    secondary = CyanElectric,
    onSecondary = ObsidianNight,
    secondaryContainer = CyanContainer,
    onSecondaryContainer = CyanElectric,
    tertiary = SignalEmerald,
    onTertiary = ObsidianNight,
    tertiaryContainer = SignalEmeraldDark,
    onTertiaryContainer = SignalEmerald,
    error = BrakeCrimson,
    onError = TextPrimary,
    errorContainer = BrakeCrimsonDark,
    onErrorContainer = BrakeCrimson,
    background = ObsidianNight,
    onBackground = TextPrimary,
    surface = AsphaltDark,
    onSurface = TextPrimary,
    surfaceVariant = GunmetalSurface,
    onSurfaceVariant = TextSecondary,
    outline = CardBorderSubtle,
)

private val BharatDriveShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(24.dp),
)

@Composable
fun BharatDriveTheme(
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = BharatDriveColorScheme,
        typography = AppTypography,
        shapes = BharatDriveShapes,
        content = content,
    )
}
