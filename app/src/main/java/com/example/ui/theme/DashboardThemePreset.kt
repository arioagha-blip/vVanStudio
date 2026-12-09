package com.example.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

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
    val darkPrimary: Color,
    val darkPrimaryContainer: Color,
    val darkOnPrimaryContainer: Color,
    val isPremium: Boolean = false
) {
    ZAMRUD(
        id = "zamrud",
        displayName = "Zamrud",
        subtitle = "Hijau finansial pro",
        primary = Color(0xFF047857),
        primaryDeep = Color(0xFF053B2E),
        heroGradientEnd = Color(0xFF0D9488),
        primaryContainer = Color(0xFFD1FAE5),
        onPrimaryContainer = Color(0xFF064E3B),
        secondary = Color(0xFF0F766E),
        secondaryContainer = Color(0xFFCCFBF1),
        onSecondaryContainer = Color(0xFF134E4A),
        accentHighlight = Color(0xFF34D399),
        darkPrimary = Color(0xFF10B981),
        darkPrimaryContainer = Color(0xFF0B3B2E),
        darkOnPrimaryContainer = Color(0xFFA7F3D0),
        isPremium = false
    ),
    BIRU(
        id = "biru",
        displayName = "Biru",
        subtitle = "Biru samudra tajam",
        primary = Color(0xFF1D4ED8),
        primaryDeep = Color(0xFF172554),
        heroGradientEnd = Color(0xFF0284C7),
        primaryContainer = Color(0xFFDBEAFE),
        onPrimaryContainer = Color(0xFF1E3A8A),
        secondary = Color(0xFF0369A1),
        secondaryContainer = Color(0xFFE0F2FE),
        onSecondaryContainer = Color(0xFF0C4A6E),
        accentHighlight = Color(0xFF60A5FA),
        darkPrimary = Color(0xFF3B82F6),
        darkPrimaryContainer = Color(0xFF132C5C),
        darkOnPrimaryContainer = Color(0xFFBFDBFE),
        isPremium = false
    ),
    INDIGO(
        id = "indigo",
        displayName = "Indigo",
        subtitle = "Indigo modern tegas",
        primary = Color(0xFF4338CA),
        primaryDeep = Color(0xFF1E1B4B),
        heroGradientEnd = Color(0xFF6D28D9),
        primaryContainer = Color(0xFFE0E7FF),
        onPrimaryContainer = Color(0xFF312E81),
        secondary = Color(0xFF5B21B6),
        secondaryContainer = Color(0xFFEDE9FE),
        onSecondaryContainer = Color(0xFF4C1D95),
        accentHighlight = Color(0xFFA5B4FC),
        darkPrimary = Color(0xFF818CF8),
        darkPrimaryContainer = Color(0xFF252159),
        darkOnPrimaryContainer = Color(0xFFE0E7FF),
        isPremium = false
    ),
    AMBER(
        id = "amber",
        displayName = "Amber",
        subtitle = "Emas hangat kontras",
        primary = Color(0xFFB45309),
        primaryDeep = Color(0xFF451A03),
        heroGradientEnd = Color(0xFFD97706),
        primaryContainer = Color(0xFFFEF3C7),
        onPrimaryContainer = Color(0xFF78350F),
        secondary = Color(0xFFC2410C),
        secondaryContainer = Color(0xFFFFEDD5),
        onSecondaryContainer = Color(0xFF7C2D12),
        accentHighlight = Color(0xFFFBBF24),
        darkPrimary = Color(0xFFF59E0B),
        darkPrimaryContainer = Color(0xFF422607),
        darkOnPrimaryContainer = Color(0xFFFDE68A),
        isPremium = false
    ),
    CORAL(
        id = "coral",
        displayName = "Coral",
        subtitle = "Koral cerah energik",
        primary = Color(0xFFBE123C),
        primaryDeep = Color(0xFF4C0519),
        heroGradientEnd = Color(0xFFE11D48),
        primaryContainer = Color(0xFFFFE4E6),
        onPrimaryContainer = Color(0xFF881337),
        secondary = Color(0xFFC026D3),
        secondaryContainer = Color(0xFFFAE8FF),
        onSecondaryContainer = Color(0xFF701A75),
        accentHighlight = Color(0xFFFB7185),
        darkPrimary = Color(0xFFF43F5E),
        darkPrimaryContainer = Color(0xFF4B1222),
        darkOnPrimaryContainer = Color(0xFFFECDD3),
        isPremium = false
    );

    companion object {
        fun fromId(raw: String?): DashboardThemePreset =
            entries.firstOrNull { it.id.equals(raw, ignoreCase = true) } ?: ZAMRUD

        fun defaultUnlockedIds(): Set<String> =
            entries.map { it.id }.toSet()
    }
}

enum class DashboardLayoutStyle(
    val id: String,
    val displayName: String,
    val subtitle: String
) {
    BENTO("bento", "Bento Grid", "Kisi terstruktur 2 kolom"),
    GLASS("glass", "Glass", "Lapisan frosted transparan"),
    FLAT("flat", "Flat Minimal", "Permukaan datar garis tipis"),
    BRUTAL("brutal", "Neo-Brutal", "Border tegas & bayangan solid");

    companion object {
        fun fromId(raw: String?): DashboardLayoutStyle =
            entries.firstOrNull { it.id.equals(raw, ignoreCase = true) } ?: BENTO
    }
}

enum class DashboardHeroStyle(
    val id: String,
    val displayName: String,
    val subtitle: String
) {
    CLASSIC("classic", "Klasik", "Kartu saldo penuh + statistik"),
    COMPACT("compact", "Ringkas", "Bilah kompak fokus cepat"),
    CHART_FOCUS("chart_focus", "Fokus Grafik", "Saldo terpadu progres & tren");

    companion object {
        fun fromId(raw: String?): DashboardHeroStyle =
            entries.firstOrNull { it.id.equals(raw, ignoreCase = true) } ?: CLASSIC
    }
}

enum class DashboardTypographyStyle(
    val id: String,
    val displayName: String,
    val subtitle: String
) {
    FINTECH_SANS("fintech_sans", "Fintech Sans", "Plus Jakarta + Inter bersih"),
    EDITORIAL("editorial", "Editorial", "Newsreader + Jakarta elegan"),
    MONO_TECH("mono_tech", "Mono Tech", "Space Grotesk + JetBrains");

    companion object {
        fun fromId(raw: String?): DashboardTypographyStyle =
            entries.firstOrNull { it.id.equals(raw, ignoreCase = true) } ?: FINTECH_SANS
    }
}

enum class DashboardCornerStyle(
    val id: String,
    val displayName: String,
    val subtitle: String
) {
    ROUNDED("rounded", "Membulat", "Sudut halus ergonomis"),
    CRISP("crisp", "Tegas", "Sudut presisi minimalis");

    companion object {
        fun fromId(raw: String?): DashboardCornerStyle =
            entries.firstOrNull { it.id.equals(raw, ignoreCase = true) } ?: ROUNDED
    }
}

enum class DashboardSignaturePreset(
    val id: String,
    val displayName: String,
    val subtitle: String,
    val appearance: DashboardAppearance
) {
    OBSIDIAN_BENTO(
        id = "obsidian_bento",
        displayName = "Obsidian Bento",
        subtitle = "Dark pro kontras tinggi",
        appearance = DashboardAppearance(
            colorPreset = DashboardThemePreset.ZAMRUD,
            layoutStyle = DashboardLayoutStyle.BENTO,
            heroStyle = DashboardHeroStyle.CLASSIC,
            typographyStyle = DashboardTypographyStyle.FINTECH_SANS,
            cornerStyle = DashboardCornerStyle.ROUNDED,
            isDarkMode = true
        )
    ),
    NEOBRUTAL_PRO(
        id = "neobrutal_pro",
        displayName = "Neo-Brutal Pro",
        subtitle = "Border tegas & fokus grafik",
        appearance = DashboardAppearance(
            colorPreset = DashboardThemePreset.ZAMRUD,
            layoutStyle = DashboardLayoutStyle.BRUTAL,
            heroStyle = DashboardHeroStyle.CHART_FOCUS,
            typographyStyle = DashboardTypographyStyle.MONO_TECH,
            cornerStyle = DashboardCornerStyle.CRISP,
            isDarkMode = true
        )
    ),
    AMBER_EDITORIAL(
        id = "amber_editorial",
        displayName = "Amber Editorial",
        subtitle = "Emas hangat & tipografi serif",
        appearance = DashboardAppearance(
            colorPreset = DashboardThemePreset.AMBER,
            layoutStyle = DashboardLayoutStyle.BENTO,
            heroStyle = DashboardHeroStyle.CHART_FOCUS,
            typographyStyle = DashboardTypographyStyle.EDITORIAL,
            cornerStyle = DashboardCornerStyle.ROUNDED,
            isDarkMode = true
        )
    ),
    FROSTED_GLASS(
        id = "frosted_glass",
        displayName = "Frosted Glass",
        subtitle = "Pastel lembut transparan",
        appearance = DashboardAppearance(
            colorPreset = DashboardThemePreset.BIRU,
            layoutStyle = DashboardLayoutStyle.GLASS,
            heroStyle = DashboardHeroStyle.CLASSIC,
            typographyStyle = DashboardTypographyStyle.FINTECH_SANS,
            cornerStyle = DashboardCornerStyle.ROUNDED,
            isDarkMode = false
        )
    ),
    PAPER_FLAT(
        id = "paper_flat",
        displayName = "Paper Flat",
        subtitle = "Putih datar ringkas & presisi",
        appearance = DashboardAppearance(
            colorPreset = DashboardThemePreset.INDIGO,
            layoutStyle = DashboardLayoutStyle.FLAT,
            heroStyle = DashboardHeroStyle.COMPACT,
            typographyStyle = DashboardTypographyStyle.EDITORIAL,
            cornerStyle = DashboardCornerStyle.CRISP,
            isDarkMode = false
        )
    );
}

@Immutable
data class DashboardAppearance(
    val colorPreset: DashboardThemePreset = DashboardThemePreset.ZAMRUD,
    val layoutStyle: DashboardLayoutStyle = DashboardLayoutStyle.BENTO,
    val heroStyle: DashboardHeroStyle = DashboardHeroStyle.CLASSIC,
    val typographyStyle: DashboardTypographyStyle = DashboardTypographyStyle.FINTECH_SANS,
    val cornerStyle: DashboardCornerStyle = DashboardCornerStyle.ROUNDED,
    val isDarkMode: Boolean = true
) {
    fun matchingSignaturePreset(): DashboardSignaturePreset? =
        DashboardSignaturePreset.entries.firstOrNull { it.appearance == this }
}

@Immutable
data class DashboardThemePalette(
    val preset: DashboardThemePreset = DashboardThemePreset.ZAMRUD,
    val appearance: DashboardAppearance = DashboardAppearance(),
    val primary: Color = DashboardThemePreset.ZAMRUD.darkPrimary,
    val primaryDeep: Color = DashboardThemePreset.ZAMRUD.primaryDeep,
    val heroGradientEnd: Color = DashboardThemePreset.ZAMRUD.heroGradientEnd,
    val primaryContainer: Color = DashboardThemePreset.ZAMRUD.darkPrimaryContainer,
    val onPrimaryContainer: Color = DashboardThemePreset.ZAMRUD.darkOnPrimaryContainer,
    val accentHighlight: Color = DashboardThemePreset.ZAMRUD.accentHighlight,
    val isDark: Boolean = true,
    val layoutStyle: DashboardLayoutStyle = DashboardLayoutStyle.BENTO,
    val heroStyle: DashboardHeroStyle = DashboardHeroStyle.CLASSIC,
    val typographyStyle: DashboardTypographyStyle = DashboardTypographyStyle.FINTECH_SANS,
    val cornerStyle: DashboardCornerStyle = DashboardCornerStyle.ROUNDED,
    val cardSurface: Color = ObsidianSurface,
    val cardSurfaceElevated: Color = ObsidianSurfaceElevated,
    val cardBorder: Color = ObsidianBorder,
    val cardBorderWidth: Dp = 1.dp,
    val sheetSurface: Color = ObsidianSheetBackground,
    val chromeSurface: Color = ObsidianSurface,
    val cardCornerRadius: Dp = 20.dp,
    val smallCornerRadius: Dp = 14.dp,
    val brutalOffsetShadow: Dp = 0.dp
)

val LocalDashboardTheme = staticCompositionLocalOf { DashboardThemePalette() }
