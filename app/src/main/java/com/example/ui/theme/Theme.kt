package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Immutable
data class EngineeringStatusColors(
    val pass: Color,
    val passContainer: Color,
    val warn: Color,
    val warnContainer: Color,
    val alert: Color,
    val alertContainer: Color,
    val royalStart: Color,
    val royalEnd: Color,
    val royalGold: Color,
    val royalGoldSoft: Color
)

val LocalEngineeringColors = staticCompositionLocalOf {
    EngineeringStatusColors(
        pass = PassEmerald,
        passContainer = PassEmeraldContainer,
        warn = WarnAmber,
        warnContainer = WarnAmberContainer,
        alert = AlertRed,
        alertContainer = AlertRedContainer,
        royalStart = RoyalGradientStart,
        royalEnd = RoyalGradientEnd,
        royalGold = ChampagneGoldAccent,
        royalGoldSoft = ChampagneGoldLightSoft
    )
}

private val LightColorScheme = lightColorScheme(
    primary = SteelNavy,
    onPrimary = OnSteelNavy,
    primaryContainer = SteelNavyContainer,
    onPrimaryContainer = OnSteelNavyContainer,
    secondary = AirflowCyan,
    onSecondary = OnAirflowCyan,
    secondaryContainer = AirflowCyanContainer,
    onSecondaryContainer = OnAirflowCyanContainer,
    tertiary = ThermalAmber,
    onTertiary = OnThermalAmber,
    tertiaryContainer = ThermalAmberContainer,
    onTertiaryContainer = OnThermalAmberContainer,
    background = PaperBackground,
    onBackground = InkPrimary,
    surface = SurfaceCard,
    onSurface = InkPrimary,
    surfaceVariant = SurfacePanel,
    onSurfaceVariant = InkSecondary,
    surfaceContainerLow = SurfaceContainerLow,
    surfaceContainerHigh = SurfaceContainerHigh,
    outline = GridOutline,
    outlineVariant = GridOutlineVariant,
    error = AlertRed,
    onError = Color.White,
    errorContainer = AlertRedContainer,
    onErrorContainer = AlertRed
)

private val DarkColorScheme = darkColorScheme(
    primary = DarkPrimary,
    onPrimary = DarkOnPrimary,
    primaryContainer = DarkPrimaryContainer,
    onPrimaryContainer = DarkOnPrimaryContainer,
    secondary = DarkSecondary,
    onSecondary = DarkOnSecondary,
    secondaryContainer = DarkSecondaryContainer,
    onSecondaryContainer = DarkOnSecondaryContainer,
    tertiary = DarkTertiary,
    onTertiary = DarkOnTertiary,
    tertiaryContainer = DarkTertiaryContainer,
    onTertiaryContainer = DarkOnTertiaryContainer,
    background = DarkBackground,
    onBackground = DarkInkPrimary,
    surface = DarkSurface,
    onSurface = DarkInkPrimary,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkInkSecondary,
    surfaceContainerLow = DarkSurface,
    surfaceContainerHigh = DarkSurfaceHigh,
    outline = DarkOutline,
    outlineVariant = DarkOutlineVariant,
    error = DarkAlertRed,
    onError = Color.Black,
    errorContainer = DarkAlertRedContainer,
    onErrorContainer = DarkAlertRed
)

val HoodFlowShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun HoodFlowTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val statusColors = if (darkTheme) {
        EngineeringStatusColors(
            pass = DarkPassEmerald,
            passContainer = DarkPassEmeraldContainer,
            warn = DarkWarnAmber,
            warnContainer = DarkWarnAmberContainer,
            alert = DarkAlertRed,
            alertContainer = DarkAlertRedContainer,
            royalStart = RoyalGradientStart,
            royalEnd = RoyalGradientEnd,
            royalGold = DarkTertiary,
            royalGoldSoft = ChampagneGoldDarkSoft
        )
    } else {
        EngineeringStatusColors(
            pass = PassEmerald,
            passContainer = PassEmeraldContainer,
            warn = WarnAmber,
            warnContainer = WarnAmberContainer,
            alert = AlertRed,
            alertContainer = AlertRedContainer,
            royalStart = RoyalGradientStart,
            royalEnd = RoyalGradientEnd,
            royalGold = ChampagneGoldAccent,
            royalGoldSoft = ChampagneGoldLightSoft
        )
    }

    CompositionLocalProvider(LocalEngineeringColors provides statusColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AppTypography,
            shapes = HoodFlowShapes,
            content = content
        )
    }
}
