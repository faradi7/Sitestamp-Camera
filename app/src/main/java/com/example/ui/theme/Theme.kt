package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val SiteStampDarkColorScheme = darkColorScheme(
    primary = SafetyAmber,
    onPrimary = OnSafetyAmber,
    primaryContainer = SafetyAmberContainer,
    onPrimaryContainer = SafetyAmber,
    secondary = SurveyTeal,
    onSecondary = AsphaltBlack,
    secondaryContainer = SurveyTealContainer,
    onSecondaryContainer = SurveyTeal,
    tertiary = SignalEmerald,
    onTertiary = AsphaltBlack,
    tertiaryContainer = SignalEmeraldContainer,
    onTertiaryContainer = SignalEmerald,
    background = AsphaltBlack,
    onBackground = ChalkWhite,
    surface = ObsidianSurface,
    onSurface = ChalkWhite,
    surfaceVariant = GraphiteCard,
    onSurfaceVariant = SurveyorSilver,
    surfaceContainerLowest = AsphaltBlack,
    surfaceContainerLow = ObsidianSurface,
    surfaceContainer = GraphiteCard,
    surfaceContainerHigh = SlateElevated,
    surfaceContainerHighest = SlateOutline,
    outline = SlateOutline,
    outlineVariant = SlateOutlineSubtle,
    error = HazardRed,
    onError = ChalkWhite,
    errorContainer = HazardRedContainer,
    onErrorContainer = HazardRed,
)

private val SiteStampLightColorScheme = lightColorScheme(
    primary = AmberLightPrimary,
    onPrimary = PaperWhite,
    primaryContainer = AmberLightContainer,
    onPrimaryContainer = DeepSlateInk,
    secondary = SurveyTeal,
    onSecondary = DeepSlateInk,
    background = ConcreteLight,
    onBackground = DeepSlateInk,
    surface = PaperWhite,
    onSurface = DeepSlateInk,
    surfaceVariant = LightCard,
    onSurfaceVariant = LightMutedInk,
    outline = LightOutline,
    error = HazardRed,
    onError = PaperWhite,
)

val SiteStampShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp),
)

@Composable
fun SiteStampTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) SiteStampDarkColorScheme else SiteStampLightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = SiteStampTypography,
        shapes = SiteStampShapes,
        content = content,
    )
}
