package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val ApexDarkColorScheme = darkColorScheme(
    primary = ApexCoral,
    onPrimary = TitaniumWhite,
    primaryContainer = ApexCoralDark,
    onPrimaryContainer = TitaniumWhite,
    secondary = NitroCyan,
    onSecondary = CarbonAbyss,
    secondaryContainer = NitroCyanDim,
    onSecondaryContainer = TitaniumWhite,
    tertiary = ApexAmber,
    onTertiary = CarbonAbyss,
    background = CarbonAbyss,
    onBackground = TitaniumWhite,
    surface = AsphaltSurface,
    onSurface = TitaniumWhite,
    surfaceVariant = AsphaltCard,
    onSurfaceVariant = TitaniumMuted,
    outline = AsphaltOutline,
    error = DangerCrimson,
    onError = TitaniumWhite,
)

val ApexShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun ApexDriftTheme(
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = ApexDarkColorScheme,
        typography = AppTypography,
        shapes = ApexShapes,
        content = content,
    )
}
