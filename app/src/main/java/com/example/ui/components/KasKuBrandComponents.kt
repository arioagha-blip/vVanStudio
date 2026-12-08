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
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import com.example.ui.theme.DashboardThemePreset
import com.example.ui.theme.LocalDashboardTheme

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

            // Sleek rounded wallet frame (open flap on top-right for coin)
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

            // Geometric K stem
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

            // Geometric K upper + lower arms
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

            // Golden coin tucked neatly at top-right corner of the wallet K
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

            // Small wallet clasp dot on right side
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
    modifier: Modifier = Modifier
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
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
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Palette,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Warna Tema Dashboard",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = RoundedCornerShape(50)
                ) {
                    Text(
                        text = selectedPreset.displayName,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                DashboardThemePreset.entries.forEach { preset ->
                    val isSelected = preset == selectedPreset
                    val isLocked = preset.isPremium && preset.id !in unlockedThemeIds
                    val chipBorder by animateColorAsState(
                        targetValue = if (isSelected) preset.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
                        label = "chip_border_${preset.id}"
                    )
                    Surface(
                        color = if (isSelected) preset.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(if (isSelected) 1.5.dp else 1.dp, chipBorder),
                        modifier = Modifier
                            .height(48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                if (isLocked) onRequestUnlockPreset(preset)
                                else onSelectPreset(preset)
                            }
                            .testTag("theme_swatch_${preset.id}")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(20.dp)
                                    .clip(CircleShape)
                                    .background(
                                        Brush.linearGradient(
                                            colors = listOf(preset.primaryDeep, preset.primary, preset.heroGradientEnd)
                                        )
                                    )
                                    .then(
                                        if (isSelected) Modifier.border(1.5.dp, Color.White, CircleShape)
                                        else Modifier
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                if (isSelected) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(13.dp)
                                    )
                                } else if (isLocked) {
                                    Icon(
                                        imageVector = Icons.Rounded.Lock,
                                        contentDescription = "Terkunci",
                                        tint = Color.White,
                                        modifier = Modifier.size(11.dp)
                                    )
                                }
                            }
                            Text(
                                text = preset.displayName,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = if (isSelected) preset.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (isLocked) {
                                Icon(
                                    imageVector = Icons.Rounded.PlayCircle,
                                    contentDescription = "Buka dengan iklan",
                                    tint = preset.primary,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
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
    onDismiss: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
                .testTag("dashboard_theme_picker_sheet"),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                KasKuLogoMark(size = 36.dp, cornerRadius = 10.dp)
                Column {
                    Text(
                        text = "Pilih Warna Dashboard",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Ubah nuansa kartu saldo & aksen visual agar paling nyaman di mata Anda.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(Modifier.height(4.dp))

            DashboardThemePreset.entries.forEach { preset ->
                val selected = preset == selectedPreset
                val isLocked = preset.isPremium && preset.id !in unlockedThemeIds
                Surface(
                    color = if (selected) preset.primaryContainer.copy(alpha = 0.65f) else MaterialTheme.colorScheme.surface,
                    shape = MaterialTheme.shapes.medium,
                    border = BorderStroke(
                        width = if (selected) 1.5.dp else 1.dp,
                        color = if (selected) preset.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(MaterialTheme.shapes.medium)
                        .clickable {
                            if (isLocked) {
                                onRequestUnlockPreset(preset)
                                onDismiss()
                            } else {
                                onSelectPreset(preset)
                                onDismiss()
                            }
                        }
                        .testTag("sheet_theme_option_${preset.id}")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    Brush.linearGradient(
                                        colors = listOf(preset.primaryDeep, preset.primary, preset.heroGradientEnd)
                                    )
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            if (selected) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = "Aktif",
                                    tint = Color.White,
                                    modifier = Modifier.size(20.dp)
                                )
                            } else if (isLocked) {
                                Icon(
                                    imageVector = Icons.Rounded.Lock,
                                    contentDescription = "Tema premium terkunci",
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = preset.displayName,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (selected) preset.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = preset.subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (selected) {
                            Surface(
                                color = preset.primary,
                                shape = RoundedCornerShape(50)
                            ) {
                                Text(
                                    text = "Aktif",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        } else if (isLocked) {
                            Surface(
                                color = preset.primaryContainer,
                                shape = RoundedCornerShape(50)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.PlayCircle,
                                        contentDescription = null,
                                        tint = preset.primary,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = "Buka dgn Iklan",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = preset.onPrimaryContainer,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
