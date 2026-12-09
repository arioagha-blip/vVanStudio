package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.DashboardAppearance
import com.example.ui.theme.DashboardCornerStyle
import com.example.ui.theme.DashboardHeroStyle
import com.example.ui.theme.DashboardLayoutStyle
import com.example.ui.theme.DashboardSignaturePreset
import com.example.ui.theme.DashboardThemePreset
import com.example.ui.theme.DashboardTypographyStyle
import com.example.ui.theme.LocalDashboardTheme
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianInkPrimary
import com.example.ui.theme.ObsidianInkSecondary
import com.example.ui.theme.ObsidianSurfaceElevated
import com.example.ui.theme.PureWhiteSurface
import com.example.ui.theme.SlateOutline
import com.example.ui.theme.TabularMoneyStyle

/**
 * Crisp vector-drawn KasKU brand mark: modern geometric K monogram framed inside
 * a sleek wallet silhouette with a golden coin accent at the top-right flap.
 */
@Composable
fun KasKuLogoMark(
    modifier: Modifier = Modifier,
    size: Dp = 38.dp,
    cornerRadius: Dp = 12.dp
) {
    val themePalette = LocalDashboardTheme.current
    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(cornerRadius))
            .background(
                Brush.linearGradient(
                    colors = listOf(themePalette.primaryDeep, themePalette.primary, themePalette.heroGradientEnd)
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(size * 0.72f)) {
            val w = this.size.width
            val h = this.size.height
            val strokeW = (w * 0.105f).coerceAtLeast(2.dp.toPx())

            val frameLeft = w * 0.10f
            val frameTop = h * 0.16f
            val frameRight = w * 0.88f
            val frameBottom = h * 0.88f
            val r = w * 0.14f

            val walletPath = Path().apply {
                moveTo(w * 0.58f, frameTop)
                lineTo(frameLeft + r, frameTop)
                quadraticTo(frameLeft, frameTop, frameLeft, frameTop + r)
                lineTo(frameLeft, frameBottom - r)
                quadraticTo(frameLeft, frameBottom, frameLeft + r, frameBottom)
                lineTo(frameRight - r, frameBottom)
                quadraticTo(frameRight, frameBottom, frameRight, frameBottom - r)
                lineTo(frameRight, h * 0.48f)
            }
            drawPath(
                path = walletPath,
                color = Color.White.copy(alpha = 0.94f),
                style = Stroke(width = strokeW, cap = StrokeCap.Round, join = StrokeJoin.Round)
            )

            val kLeft = w * 0.31f
            val kTop = h * 0.30f
            val kBottom = h * 0.74f
            drawLine(
                color = Color.White,
                start = Offset(kLeft, kTop),
                end = Offset(kLeft, kBottom),
                strokeWidth = strokeW,
                cap = StrokeCap.Round
            )

            val kMidX = w * 0.36f
            val kMidY = h * 0.53f
            val kRightX = w * 0.64f
            drawLine(
                color = Color.White,
                start = Offset(kRightX, kTop + h * 0.02f),
                end = Offset(kMidX, kMidY),
                strokeWidth = strokeW,
                cap = StrokeCap.Round
            )
            drawLine(
                color = Color.White,
                start = Offset(kMidX, kMidY),
                end = Offset(kRightX + w * 0.04f, kBottom - h * 0.01f),
                strokeWidth = strokeW,
                cap = StrokeCap.Round
            )

            val coinCenter = Offset(w * 0.77f, h * 0.24f)
            val coinRadius = w * 0.165f
            drawCircle(
                color = Color(0xFFFBBF24),
                radius = coinRadius,
                center = coinCenter
            )
            drawCircle(
                color = Color(0xFFFEF3C7),
                radius = coinRadius * 0.56f,
                center = coinCenter,
                style = Stroke(width = (strokeW * 0.48f))
            )

            drawRoundRect(
                color = Color.White.copy(alpha = 0.85f),
                topLeft = Offset(w * 0.74f, h * 0.57f),
                size = Size(w * 0.14f, h * 0.10f),
                cornerRadius = CornerRadius(4f, 4f)
            )
        }
    }
}

@Composable
fun DashboardThemeQuickStrip(
    selectedPreset: DashboardThemePreset,
    unlockedThemeIds: Set<String> = DashboardThemePreset.defaultUnlockedIds(),
    onSelectPreset: (DashboardThemePreset) -> Unit,
    onRequestUnlockPreset: (DashboardThemePreset) -> Unit = onSelectPreset,
    appearance: DashboardAppearance = DashboardAppearance(colorPreset = selectedPreset),
    onApplySignature: (DashboardSignaturePreset) -> Unit = {},
    onToggleDarkMode: (Boolean) -> Unit = {},
    onOpenThemeStudio: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val palette = LocalDashboardTheme.current
    val activeSignature = appearance.matchingSignaturePreset()

    GlassCard(
        shape = RoundedCornerShape(palette.cardCornerRadius),
        modifier = modifier
            .fillMaxWidth()
            .testTag("dashboard_theme_strip")
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Palette,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Column {
                        Text(
                            text = "Tema & Tata Letak",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${appearance.layoutStyle.displayName} • ${appearance.heroStyle.displayName} • ${if (appearance.isDarkMode) "Gelap" else "Terang"}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(palette.smallCornerRadius),
                        modifier = Modifier
                            .clip(RoundedCornerShape(palette.smallCornerRadius))
                            .clickable { onToggleDarkMode(!appearance.isDarkMode) }
                            .testTag("quick_toggle_dark_mode")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = if (appearance.isDarkMode) Icons.Rounded.DarkMode else Icons.Rounded.LightMode,
                                contentDescription = "Ganti mode gelap atau terang",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = if (appearance.isDarkMode) "Gelap" else "Terang",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = RoundedCornerShape(palette.smallCornerRadius),
                        modifier = Modifier
                            .clip(RoundedCornerShape(palette.smallCornerRadius))
                            .clickable(onClick = onOpenThemeStudio)
                            .testTag("open_theme_studio_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Tune,
                                contentDescription = "Buka Studio Tema",
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "Studio",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                }
            }

            // 1-tap Signature Presets
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                DashboardSignaturePreset.entries.forEach { sig ->
                    val selected = sig == activeSignature
                    val sigColor = if (sig.appearance.isDarkMode) {
                        sig.appearance.colorPreset.darkPrimary
                    } else {
                        sig.appearance.colorPreset.primary
                    }
                    Surface(
                        color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                        shape = RoundedCornerShape(palette.smallCornerRadius),
                        border = BorderStroke(
                            width = if (selected) 1.5.dp else 1.dp,
                            color = if (selected) sigColor else MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
                        ),
                        modifier = Modifier
                            .height(44.dp)
                            .clip(RoundedCornerShape(palette.smallCornerRadius))
                            .clickable { onApplySignature(sig) }
                            .testTag("signature_preset_${sig.id}")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 11.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(16.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (sig.appearance.isDarkMode) Color(0xFF0F172A) else Color(0xFFF8FAFC)
                                    )
                                    .border(2.dp, sigColor, CircleShape)
                            )
                            Text(
                                text = sig.displayName,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            // Quick accent colors (all unlocked & free)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                DashboardThemePreset.entries.forEach { preset ->
                    val isSelected = preset == appearance.colorPreset
                    val chipColor = if (palette.isDark) preset.darkPrimary else preset.primary
                    val chipBorder by animateColorAsState(
                        targetValue = if (isSelected) chipColor else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f),
                        label = "chip_border_${preset.id}"
                    )
                    Surface(
                        color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(if (isSelected) 1.5.dp else 1.dp, chipBorder),
                        modifier = Modifier
                            .height(36.dp)
                            .clip(RoundedCornerShape(50))
                            .clickable { onSelectPreset(preset) }
                            .testTag("theme_swatch_${preset.id}")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(14.dp)
                                    .clip(CircleShape)
                                    .background(
                                        Brush.linearGradient(
                                            colors = listOf(preset.primaryDeep, chipColor, preset.heroGradientEnd)
                                        )
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                if (isSelected) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(10.dp)
                                    )
                                }
                            }
                            Text(
                                text = preset.displayName,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardThemePickerSheet(
    selectedPreset: DashboardThemePreset,
    unlockedThemeIds: Set<String> = DashboardThemePreset.defaultUnlockedIds(),
    onSelectPreset: (DashboardThemePreset) -> Unit,
    onRequestUnlockPreset: (DashboardThemePreset) -> Unit = onSelectPreset,
    appearance: DashboardAppearance = DashboardAppearance(colorPreset = selectedPreset),
    onUpdateAppearance: (DashboardAppearance) -> Unit = { next -> onSelectPreset(next.colorPreset) },
    onApplySignature: (DashboardSignaturePreset) -> Unit = { sig -> onUpdateAppearance(sig.appearance) },
    onDismiss: () -> Unit
) {
    val palette = LocalDashboardTheme.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val activeSignature = appearance.matchingSignaturePreset()

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = palette.sheetSurface,
        contentColor = MaterialTheme.colorScheme.onSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 32.dp)
                .testTag("dashboard_theme_picker_sheet"),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                KasKuLogoMark(size = 38.dp, cornerRadius = 11.dp)
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Studio Tema KasKU",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Ubah tata letak, mode gelap/terang, gaya saldo, tipografi, sudut, dan warna — semua gratis.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Live Mini Preview Card
            ThemeLivePreviewCard(appearance = appearance)

            // 1. Signature Presets
            StudioSectionHeader(title = "Paket Tema Siap Pakai", icon = Icons.Rounded.AutoAwesome)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                DashboardSignaturePreset.entries.forEach { sig ->
                    val selected = sig == activeSignature
                    val accent = if (sig.appearance.isDarkMode) sig.appearance.colorPreset.darkPrimary else sig.appearance.colorPreset.primary
                    Surface(
                        color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        shape = RoundedCornerShape(palette.smallCornerRadius),
                        border = BorderStroke(
                            width = if (selected) 1.5.dp else 1.dp,
                            color = if (selected) accent else MaterialTheme.colorScheme.outline
                        ),
                        modifier = Modifier
                            .width(156.dp)
                            .clip(RoundedCornerShape(palette.smallCornerRadius))
                            .clickable { onApplySignature(sig) }
                            .testTag("sheet_signature_${sig.id}")
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(14.dp)
                                        .clip(CircleShape)
                                        .background(accent)
                                )
                                Text(
                                    text = sig.displayName,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Text(
                                text = sig.subtitle,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            // 2. Dark / Light Mode
            StudioSectionHeader(
                title = "Mode Tampilan",
                icon = if (appearance.isDarkMode) Icons.Rounded.DarkMode else Icons.Rounded.LightMode
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                StudioChoiceChip(
                    title = "Gelap Pro",
                    subtitle = "Obsidian kontras tinggi",
                    selected = appearance.isDarkMode,
                    onClick = { onUpdateAppearance(appearance.copy(isDarkMode = true)) },
                    modifier = Modifier.weight(1f).testTag("theme_mode_dark")
                )
                StudioChoiceChip(
                    title = "Terang Bersih",
                    subtitle = "Latar cerah presisi",
                    selected = !appearance.isDarkMode,
                    onClick = { onUpdateAppearance(appearance.copy(isDarkMode = false)) },
                    modifier = Modifier.weight(1f).testTag("theme_mode_light")
                )
            }

            // 3. Layout & Card Style
            StudioSectionHeader(title = "Gaya Kartu & Tata Letak")
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                DashboardLayoutStyle.entries.chunked(2).forEach { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        pair.forEach { layout ->
                            StudioChoiceChip(
                                title = layout.displayName,
                                subtitle = layout.subtitle,
                                selected = appearance.layoutStyle == layout,
                                onClick = { onUpdateAppearance(appearance.copy(layoutStyle = layout)) },
                                modifier = Modifier.weight(1f).testTag("theme_layout_${layout.id}")
                            )
                        }
                    }
                }
            }

            // 4. Hero Saldo Style
            StudioSectionHeader(title = "Gaya Hero Saldo")
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                DashboardHeroStyle.entries.forEach { hero ->
                    StudioChoiceChip(
                        title = hero.displayName,
                        subtitle = hero.subtitle,
                        selected = appearance.heroStyle == hero,
                        onClick = { onUpdateAppearance(appearance.copy(heroStyle = hero)) },
                        modifier = Modifier.weight(1f).testTag("theme_hero_${hero.id}")
                    )
                }
            }

            // 5. Typography & Corner Style
            StudioSectionHeader(title = "Tipografi & Sudut Kartu")
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                DashboardTypographyStyle.entries.forEach { typo ->
                    StudioChoiceChip(
                        title = typo.displayName,
                        subtitle = typo.subtitle,
                        selected = appearance.typographyStyle == typo,
                        onClick = { onUpdateAppearance(appearance.copy(typographyStyle = typo)) },
                        modifier = Modifier.weight(1f).testTag("theme_typo_${typo.id}")
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                DashboardCornerStyle.entries.forEach { corner ->
                    StudioChoiceChip(
                        title = "Sudut ${corner.displayName}",
                        subtitle = corner.subtitle,
                        selected = appearance.cornerStyle == corner,
                        onClick = { onUpdateAppearance(appearance.copy(cornerStyle = corner)) },
                        modifier = Modifier.weight(1f).testTag("theme_corner_${corner.id}")
                    )
                }
            }

            // 6. Accent Color
            StudioSectionHeader(title = "Warna Aksen Finansial")
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                DashboardThemePreset.entries.forEach { preset ->
                    val selected = preset == appearance.colorPreset
                    val colorTint = if (appearance.isDarkMode) preset.darkPrimary else preset.primary
                    Surface(
                        color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        shape = RoundedCornerShape(palette.smallCornerRadius),
                        border = BorderStroke(
                            width = if (selected) 1.5.dp else 1.dp,
                            color = if (selected) colorTint else MaterialTheme.colorScheme.outline
                        ),
                        modifier = Modifier
                            .height(50.dp)
                            .clip(RoundedCornerShape(palette.smallCornerRadius))
                            .clickable {
                                onUpdateAppearance(appearance.copy(colorPreset = preset))
                            }
                            .testTag("sheet_theme_option_${preset.id}")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(22.dp)
                                    .clip(CircleShape)
                                    .background(
                                        Brush.linearGradient(
                                            listOf(preset.primaryDeep, colorTint, preset.heroGradientEnd)
                                        )
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                if (selected) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = "Aktif",
                                        tint = Color.White,
                                        modifier = Modifier.size(13.dp)
                                    )
                                }
                            }
                            Text(
                                text = preset.displayName,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ThemeLivePreviewCard(appearance: DashboardAppearance) {
    val isDark = appearance.isDarkMode
    val preset = appearance.colorPreset
    val accent = if (isDark) preset.darkPrimary else preset.primary
    val bg = if (isDark) ObsidianSurfaceElevated else PureWhiteSurface
    val fg = if (isDark) ObsidianInkPrimary else Color(0xFF0B1324)
    val sub = if (isDark) ObsidianInkSecondary else Color(0xFF475569)
    val borderColor = when {
        appearance.layoutStyle == DashboardLayoutStyle.BRUTAL -> if (isDark) preset.accentHighlight else Color(0xFF0B1324)
        isDark -> ObsidianBorder
        else -> SlateOutline
    }
    val radius = if (appearance.cornerStyle == DashboardCornerStyle.CRISP) 8.dp else 18.dp
    val borderWidth = if (appearance.layoutStyle == DashboardLayoutStyle.BRUTAL) 2.dp else 1.dp

    Surface(
        color = bg,
        shape = RoundedCornerShape(radius),
        border = BorderStroke(borderWidth, borderColor),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = "PRATINJAU • ${appearance.layoutStyle.displayName.uppercase()}",
                    style = MaterialTheme.typography.labelSmall,
                    color = accent,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Rp 2.450.000",
                    style = TabularMoneyStyle.copy(fontSize = 20.sp, color = fg)
                )
                Text(
                    text = "${appearance.heroStyle.displayName} • ${appearance.typographyStyle.displayName}",
                    style = MaterialTheme.typography.labelSmall,
                    color = sub
                )
            }
            Surface(
                color = accent,
                shape = RoundedCornerShape(if (appearance.cornerStyle == DashboardCornerStyle.CRISP) 4.dp else 999.dp)
            ) {
                Text(
                    text = if (isDark) "Dark Pro" else "Light",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = if (isDark) Color(0xFF04130E) else Color.White,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                )
            }
        }
    }
}

@Composable
private fun StudioSectionHeader(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector? = null
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(16.dp)
            )
        }
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun StudioChoiceChip(
    title: String,
    subtitle: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalDashboardTheme.current
    Surface(
        color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
        shape = RoundedCornerShape(palette.smallCornerRadius),
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.65f)
        ),
        modifier = modifier
            .clip(RoundedCornerShape(palette.smallCornerRadius))
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f) else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
