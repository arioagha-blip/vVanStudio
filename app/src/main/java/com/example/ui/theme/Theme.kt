package com.example.ui.theme

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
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
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

val KasCrispShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(6.dp),
    medium = RoundedCornerShape(8.dp),
    large = RoundedCornerShape(10.dp),
    extraLarge = RoundedCornerShape(14.dp)
)

@Composable
fun KasKelasTheme(
    themePreset: DashboardThemePreset = DashboardThemePreset.ZAMRUD,
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    KasKelasTheme(
        appearance = DashboardAppearance(
            colorPreset = themePreset,
            isDarkMode = darkTheme
        ),
        content = content
    )
}

@Composable
fun KasKelasTheme(
    appearance: DashboardAppearance = DashboardAppearance(),
    content: @Composable () -> Unit
) {
    val themePreset = appearance.colorPreset
    val darkTheme = appearance.isDarkMode
    val layoutStyle = appearance.layoutStyle
    val cornerStyle = appearance.cornerStyle
    val animSpec = tween<Color>(durationMillis = 260)

    val primary by animateColorAsState(
        targetValue = if (darkTheme) themePreset.darkPrimary else themePreset.primary,
        animationSpec = animSpec,
        label = "theme_primary"
    )
    val primaryDeep by animateColorAsState(themePreset.primaryDeep, animationSpec = animSpec, label = "theme_primary_deep")
    val heroEnd by animateColorAsState(themePreset.heroGradientEnd, animationSpec = animSpec, label = "theme_hero_end")
    val primaryContainer by animateColorAsState(
        targetValue = if (darkTheme) themePreset.darkPrimaryContainer else themePreset.primaryContainer,
        animationSpec = animSpec,
        label = "theme_primary_container"
    )
    val onPrimaryContainer by animateColorAsState(
        targetValue = if (darkTheme) themePreset.darkOnPrimaryContainer else themePreset.onPrimaryContainer,
        animationSpec = animSpec,
        label = "theme_on_primary_container"
    )
    val secondary by animateColorAsState(
        targetValue = if (darkTheme) themePreset.accentHighlight else themePreset.secondary,
        animationSpec = animSpec,
        label = "theme_secondary"
    )
    val secondaryContainer by animateColorAsState(
        targetValue = if (darkTheme) ObsidianSurfaceBright else themePreset.secondaryContainer,
        animationSpec = animSpec,
        label = "theme_secondary_container"
    )
    val onSecondaryContainer by animateColorAsState(
        targetValue = if (darkTheme) themePreset.darkOnPrimaryContainer else themePreset.onSecondaryContainer,
        animationSpec = animSpec,
        label = "theme_on_secondary_container"
    )
    val accentHighlight by animateColorAsState(themePreset.accentHighlight, animationSpec = animSpec, label = "theme_accent_highlight")

    val targetCardSurface = when {
        darkTheme && layoutStyle == DashboardLayoutStyle.GLASS -> DarkGlassSurface
        darkTheme && layoutStyle == DashboardLayoutStyle.BRUTAL -> ObsidianSurfaceElevated
        darkTheme -> ObsidianSurface
        layoutStyle == DashboardLayoutStyle.GLASS -> GlassSurfaceLight
        else -> PureWhiteSurface
    }
    val targetCardSurfaceElevated = when {
        darkTheme && layoutStyle == DashboardLayoutStyle.GLASS -> DarkGlassSurfaceElevated
        darkTheme && layoutStyle == DashboardLayoutStyle.BRUTAL -> ObsidianSurfaceBright
        darkTheme && layoutStyle == DashboardLayoutStyle.FLAT -> ObsidianSurface
        darkTheme -> ObsidianSurfaceElevated
        layoutStyle == DashboardLayoutStyle.GLASS -> GlassSurfaceElevated
        else -> PureWhiteSurface
    }
    val targetCardBorder = when {
        darkTheme && layoutStyle == DashboardLayoutStyle.BRUTAL -> themePreset.accentHighlight
        darkTheme && layoutStyle == DashboardLayoutStyle.GLASS -> DarkGlassBorder
        darkTheme -> ObsidianBorder
        layoutStyle == DashboardLayoutStyle.BRUTAL -> InkPrimary
        layoutStyle == DashboardLayoutStyle.GLASS -> GlassBorderLight
        else -> SlateOutline
    }
    val targetChromeSurface = when {
        darkTheme && layoutStyle == DashboardLayoutStyle.GLASS -> DarkGlassSurfaceElevated
        darkTheme && layoutStyle == DashboardLayoutStyle.FLAT -> ObsidianBackground
        darkTheme -> ObsidianSurface
        layoutStyle == DashboardLayoutStyle.GLASS -> GlassSurfaceElevated
        layoutStyle == DashboardLayoutStyle.FLAT -> AlabasterBackground
        else -> PureWhiteSurface
    }
    val targetSheetSurface = when {
        darkTheme -> ObsidianSheetBackground
        layoutStyle == DashboardLayoutStyle.GLASS -> GlassSheetBackground
        else -> PureWhiteSurface
    }

    val cardSurface by animateColorAsState(targetCardSurface, animSpec, label = "card_surface")
    val cardSurfaceElevated by animateColorAsState(targetCardSurfaceElevated, animSpec, label = "card_surface_elevated")
    val cardBorder by animateColorAsState(targetCardBorder, animSpec, label = "card_border")
    val chromeSurface by animateColorAsState(targetChromeSurface, animSpec, label = "chrome_surface")
    val sheetSurface by animateColorAsState(targetSheetSurface, animSpec, label = "sheet_surface")

    val cardCornerRadius by animateDpAsState(
        targetValue = if (cornerStyle == DashboardCornerStyle.CRISP) 8.dp else 20.dp,
        label = "card_corner"
    )
    val smallCornerRadius by animateDpAsState(
        targetValue = if (cornerStyle == DashboardCornerStyle.CRISP) 6.dp else 14.dp,
        label = "small_corner"
    )
    val borderWidth by animateDpAsState(
        targetValue = if (layoutStyle == DashboardLayoutStyle.BRUTAL) 2.dp else 1.dp,
        label = "card_border_width"
    )
    val brutalOffset by animateDpAsState(
        targetValue = if (layoutStyle == DashboardLayoutStyle.BRUTAL) 4.dp else 0.dp,
        label = "brutal_offset"
    )

    val colorScheme = if (darkTheme) {
        darkColorScheme(
            primary = primary,
            onPrimary = Color(0xFF03130E),
            primaryContainer = primaryContainer,
            onPrimaryContainer = onPrimaryContainer,
            secondary = secondary,
            onSecondary = Color(0xFF041310),
            secondaryContainer = secondaryContainer,
            onSecondaryContainer = onSecondaryContainer,
            tertiary = Color(0xFFA5B4FC),
            onTertiary = Color(0xFF1E1B4B),
            tertiaryContainer = Color(0xFF282461),
            onTertiaryContainer = IndigoEventContainer,
            background = ObsidianBackground,
            onBackground = ObsidianInkPrimary,
            surface = ObsidianSurface,
            onSurface = ObsidianInkPrimary,
            surfaceVariant = ObsidianSurfaceElevated,
            onSurfaceVariant = ObsidianInkSecondary,
            outline = ObsidianBorder,
            error = Color(0xFFFCA5A5),
            onError = Color(0xFF450A0A),
            errorContainer = Color(0xFF5C1919),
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
            background = if (layoutStyle == DashboardLayoutStyle.GLASS) GlassCanvasMint else AlabasterBackground,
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
        appearance = appearance,
        primary = primary,
        primaryDeep = primaryDeep,
        heroGradientEnd = heroEnd,
        primaryContainer = primaryContainer,
        onPrimaryContainer = onPrimaryContainer,
        accentHighlight = accentHighlight,
        isDark = darkTheme,
        layoutStyle = layoutStyle,
        heroStyle = appearance.heroStyle,
        typographyStyle = appearance.typographyStyle,
        cornerStyle = cornerStyle,
        cardSurface = cardSurface,
        cardSurfaceElevated = cardSurfaceElevated,
        cardBorder = cardBorder,
        cardBorderWidth = borderWidth,
        sheetSurface = sheetSurface,
        chromeSurface = chromeSurface,
        cardCornerRadius = cardCornerRadius,
        smallCornerRadius = smallCornerRadius,
        brutalOffsetShadow = brutalOffset
    )

    val activeTypography = typographyForStyle(appearance.typographyStyle)
    val activeShapes = if (cornerStyle == DashboardCornerStyle.CRISP) KasCrispShapes else KasShapes

    CompositionLocalProvider(LocalDashboardTheme provides palette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = activeTypography,
            shapes = activeShapes,
            content = content
        )
    }
}
