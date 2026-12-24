package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val UltronDarkColorScheme = darkColorScheme(
    primary = UltronCrimson,
    onPrimary = PlatinumWhite,
    primaryContainer = CrimsonContainer,
    onPrimaryContainer = OnCrimsonContainer,
    secondary = MoltenOrange,
    onSecondary = ObsidianVoid,
    secondaryContainer = OrangeContainer,
    onSecondaryContainer = OnOrangeContainer,
    tertiary = ReactorAmber,
    onTertiary = ObsidianVoid,
    tertiaryContainer = AmberContainer,
    onTertiaryContainer = PlatinumWhite,
    background = ObsidianVoid,
    onBackground = PlatinumWhite,
    surface = TitaniumDark,
    onSurface = PlatinumWhite,
    surfaceVariant = GunmetalSurface,
    onSurfaceVariant = CoolSteel,
    surfaceContainerLowest = ObsidianVoid,
    surfaceContainerLow = TitaniumDark,
    surfaceContainer = GunmetalSurface,
    surfaceContainerHigh = AlloySurfaceHigh,
    surfaceContainerHighest = AlloySurfaceHighest,
    outline = HudHairline,
    outlineVariant = HudHairlineGlow,
    error = TelemetryRed,
    onError = PlatinumWhite,
    errorContainer = CrimsonContainer,
    onErrorContainer = OnCrimsonContainer
)

val UltronShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun UltronTheme(
    content: @Composable () -> Unit
) {
    // Ultron AI uses a dedicated dark metallic & glowing crimson HUD theme.
    MaterialTheme(
        colorScheme = UltronDarkColorScheme,
        typography = UltronTypography,
        shapes = UltronShapes,
        content = content
    )
}
