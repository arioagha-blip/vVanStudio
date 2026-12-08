package com.example.ui.theme

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

val KasShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun KasKelasTheme(
    themePreset: DashboardThemePreset = DashboardThemePreset.ZAMRUD,
    darkTheme: Boolean = false,
    content: @Composable () -> Unit
) {
    val animSpec = tween<Color>(durationMillis = 280)
    val primary by animateColorAsState(themePreset.primary, animationSpec = animSpec, label = "theme_primary")
    val primaryDeep by animateColorAsState(themePreset.primaryDeep, animationSpec = animSpec, label = "theme_primary_deep")
    val heroEnd by animateColorAsState(themePreset.heroGradientEnd, animationSpec = animSpec, label = "theme_hero_end")
    val primaryContainer by animateColorAsState(themePreset.primaryContainer, animationSpec = animSpec, label = "theme_primary_container")
    val onPrimaryContainer by animateColorAsState(themePreset.onPrimaryContainer, animationSpec = animSpec, label = "theme_on_primary_container")
    val secondary by animateColorAsState(themePreset.secondary, animationSpec = animSpec, label = "theme_secondary")
    val secondaryContainer by animateColorAsState(themePreset.secondaryContainer, animationSpec = animSpec, label = "theme_secondary_container")
    val onSecondaryContainer by animateColorAsState(themePreset.onSecondaryContainer, animationSpec = animSpec, label = "theme_on_secondary_container")
    val accentHighlight by animateColorAsState(themePreset.accentHighlight, animationSpec = animSpec, label = "theme_accent_highlight")

    val colorScheme = if (darkTheme) {
        darkColorScheme(
            primary = accentHighlight,
            onPrimary = primaryDeep,
            primaryContainer = primaryDeep,
            onPrimaryContainer = primaryContainer,
            secondary = accentHighlight,
            onSecondary = primaryDeep,
            secondaryContainer = Color(0xFF1E293B),
            onSecondaryContainer = secondaryContainer,
            tertiary = Color(0xFFA5B4FC),
            onTertiary = Color(0xFF1E1B4B),
            tertiaryContainer = Color(0xFF312E81),
            onTertiaryContainer = IndigoEventContainer,
            background = DarkEmeraldBackground,
            onBackground = DarkInkPrimary,
            surface = DarkEmeraldSurface,
            onSurface = DarkInkPrimary,
            surfaceVariant = DarkEmeraldSurfaceVariant,
            onSurfaceVariant = DarkInkSecondary,
            outline = DarkOutline,
            error = Color(0xFFFCA5A5),
            onError = Color(0xFF7F1D1D),
            errorContainer = Color(0xFF7F1D1D),
            onErrorContainer = RoseUnpaidContainer
        )
    } else {
        lightColorScheme(
            primary = primary,
            onPrimary = Color.White,
            primaryContainer = primaryContainer,
            onPrimaryContainer = onPrimaryContainer,
            secondary = secondary,
            onSecondary = Color.White,
            secondaryContainer = secondaryContainer,
            onSecondaryContainer = onSecondaryContainer,
            tertiary = IndigoEvent,
            onTertiary = Color.White,
            tertiaryContainer = IndigoEventContainer,
            onTertiaryContainer = IndigoEvent,
            background = AlabasterBackground,
            onBackground = InkPrimary,
            surface = PureWhiteSurface,
            onSurface = InkPrimary,
            surfaceVariant = SoftMintSurfaceVariant,
            onSurfaceVariant = InkSecondary,
            outline = SlateOutline,
            error = RoseUnpaid,
            onError = Color.White,
            errorContainer = RoseUnpaidContainer,
            onErrorContainer = RoseOnUnpaidContainer
        )
    }

    val palette = DashboardThemePalette(
        preset = themePreset,
        primary = primary,
        primaryDeep = primaryDeep,
        heroGradientEnd = heroEnd,
        primaryContainer = primaryContainer,
        onPrimaryContainer = onPrimaryContainer,
        accentHighlight = accentHighlight
    )

    CompositionLocalProvider(LocalDashboardTheme provides palette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            shapes = KasShapes,
            content = content
        )
    }
}
