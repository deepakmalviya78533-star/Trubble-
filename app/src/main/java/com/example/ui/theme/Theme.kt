package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val TrubbleObsidianScheme = darkColorScheme(
    primary = ElectricIndigo,
    onPrimary = PureSnow,
    primaryContainer = IndigoGlowTint,
    onPrimaryContainer = VividViolet,
    secondary = VividViolet,
    onSecondary = ObsidianBg,
    secondaryContainer = IndigoSoftWash,
    onSecondaryContainer = PureSnow,
    tertiary = SoftCyanAccent,
    onTertiary = ObsidianBg,
    tertiaryContainer = SoftTealTint,
    onTertiaryContainer = PureSnow,
    background = ObsidianBg,
    onBackground = PureSnow,
    surface = CharcoalSlate,
    onSurface = PureSnow,
    surfaceVariant = SoftGraphite,
    onSurfaceVariant = CoolZinc,
    outline = ObsidianBorder,
    outlineVariant = ObsidianDivider,
    error = EditorialError,
    onError = PureSnow
)

val TrubbleShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp)
)

@Composable
fun TrubbleTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = TrubbleObsidianScheme,
        typography = TrubbleTypography,
        shapes = TrubbleShapes,
        content = content
    )
}
