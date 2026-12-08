package com.example.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

enum class DashboardThemePreset(
    val id: String,
    val displayName: String,
    val subtitle: String,
    val primary: Color,
    val primaryDeep: Color,
    val heroGradientEnd: Color,
    val primaryContainer: Color,
    val onPrimaryContainer: Color,
    val secondary: Color,
    val secondaryContainer: Color,
    val onSecondaryContainer: Color,
    val accentHighlight: Color,
    val isPremium: Boolean = false
) {
    ZAMRUD(
        id = "zamrud",
        displayName = "Zamrud",
        subtitle = "Hijau finansial segar",
        primary = Color(0xFF047857),
        primaryDeep = Color(0xFF064E3B),
        heroGradientEnd = Color(0xFF0D9488),
        primaryContainer = Color(0xFFD1FAE5),
        onPrimaryContainer = Color(0xFF064E3B),
        secondary = Color(0xFF0F766E),
        secondaryContainer = Color(0xFFCCFBF1),
        onSecondaryContainer = Color(0xFF134E4A),
        accentHighlight = Color(0xFF6EE7B7),
        isPremium = false
    ),
    BIRU(
        id = "biru",
        displayName = "Biru",
        subtitle = "Biru samudra bersih",
        primary = Color(0xFF1D4ED8),
        primaryDeep = Color(0xFF1E3A8A),
        heroGradientEnd = Color(0xFF0284C7),
        primaryContainer = Color(0xFFDBEAFE),
        onPrimaryContainer = Color(0xFF1E3A8A),
        secondary = Color(0xFF0369A1),
        secondaryContainer = Color(0xFFE0F2FE),
        onSecondaryContainer = Color(0xFF0C4A6E),
        accentHighlight = Color(0xFF93C5FD),
        isPremium = false
    ),
    INDIGO(
        id = "indigo",
        displayName = "Indigo",
        subtitle = "Indigo modern tegas",
        primary = Color(0xFF4338CA),
        primaryDeep = Color(0xFF312E81),
        heroGradientEnd = Color(0xFF6D28D9),
        primaryContainer = Color(0xFFE0E7FF),
        onPrimaryContainer = Color(0xFF312E81),
        secondary = Color(0xFF5B21B6),
        secondaryContainer = Color(0xFFEDE9FE),
        onSecondaryContainer = Color(0xFF4C1D95),
        accentHighlight = Color(0xFFA5B4FC),
        isPremium = true
    ),
    AMBER(
        id = "amber",
        displayName = "Amber",
        subtitle = "Emas hangat kontras",
        primary = Color(0xFFB45309),
        primaryDeep = Color(0xFF78350F),
        heroGradientEnd = Color(0xFFD97706),
        primaryContainer = Color(0xFFFEF3C7),
        onPrimaryContainer = Color(0xFF78350F),
        secondary = Color(0xFFC2410C),
        secondaryContainer = Color(0xFFFFEDD5),
        onSecondaryContainer = Color(0xFF7C2D12),
        accentHighlight = Color(0xFFFDE68A),
        isPremium = true
    ),
    CORAL(
        id = "coral",
        displayName = "Coral",
        subtitle = "Koral cerah energik",
        primary = Color(0xFFBE123C),
        primaryDeep = Color(0xFF881337),
        heroGradientEnd = Color(0xFFE11D48),
        primaryContainer = Color(0xFFFFE4E6),
        onPrimaryContainer = Color(0xFF881337),
        secondary = Color(0xFFC026D3),
        secondaryContainer = Color(0xFFFAE8FF),
        onSecondaryContainer = Color(0xFF701A75),
        accentHighlight = Color(0xFFFDA4AF),
        isPremium = true
    );

    companion object {
        fun fromId(raw: String?): DashboardThemePreset =
            entries.firstOrNull { it.id.equals(raw, ignoreCase = true) } ?: ZAMRUD

        fun defaultUnlockedIds(): Set<String> =
            entries.filter { !it.isPremium }.map { it.id }.toSet()
    }
}

@Immutable
data class DashboardThemePalette(
    val preset: DashboardThemePreset = DashboardThemePreset.ZAMRUD,
    val primary: Color = DashboardThemePreset.ZAMRUD.primary,
    val primaryDeep: Color = DashboardThemePreset.ZAMRUD.primaryDeep,
    val heroGradientEnd: Color = DashboardThemePreset.ZAMRUD.heroGradientEnd,
    val primaryContainer: Color = DashboardThemePreset.ZAMRUD.primaryContainer,
    val onPrimaryContainer: Color = DashboardThemePreset.ZAMRUD.onPrimaryContainer,
    val accentHighlight: Color = DashboardThemePreset.ZAMRUD.accentHighlight
)

val LocalDashboardTheme = staticCompositionLocalOf { DashboardThemePalette() }
