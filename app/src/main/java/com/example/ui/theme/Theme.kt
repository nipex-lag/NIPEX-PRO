package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val NipexProLightColorScheme = lightColorScheme(
    primary = ProBlue,
    onPrimary = PureWhite,
    primaryContainer = ProBlueTint,
    onPrimaryContainer = ProBlueDark,
    secondary = CharcoalText,
    onSecondary = PureWhite,
    secondaryContainer = SectionGrey,
    onSecondaryContainer = CharcoalText,
    tertiary = SuccessEmerald,
    onTertiary = PureWhite,
    tertiaryContainer = SuccessTint,
    onTertiaryContainer = CharcoalText,
    background = PureWhite,
    onBackground = CharcoalText,
    surface = PureWhite,
    onSurface = CharcoalText,
    surfaceVariant = SectionGrey,
    onSurfaceVariant = SlateMuted,
    surfaceContainerLowest = PureWhite,
    surfaceContainerLow = SurfaceElevated,
    surfaceContainer = SectionGrey,
    surfaceContainerHigh = SectionGrey,
    surfaceContainerHighest = BorderSubtle,
    outline = BorderStrong,
    outlineVariant = BorderSubtle,
    error = ErrorRed,
    onError = PureWhite,
    errorContainer = ErrorTint,
    onErrorContainer = ErrorRed,
)

val NipexProShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp),
)

@Composable
fun NipexProTheme(
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = NipexProLightColorScheme,
        typography = Typography,
        shapes = NipexProShapes,
        content = content,
    )
}
