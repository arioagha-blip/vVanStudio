package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.HistoryFilter
import com.example.data.model.KasPeriod
import com.example.data.model.TreasurySummary
import com.example.ui.theme.DashboardCornerStyle
import com.example.ui.theme.DashboardHeroStyle
import com.example.ui.theme.DashboardLayoutStyle
import com.example.ui.theme.LocalDashboardTheme
import com.example.ui.theme.ObsidianBackground
import com.example.ui.theme.ObsidianSurfaceElevated
import com.example.ui.theme.TabularMoneyStyle
import com.example.util.ExportUtils
import kotlin.math.roundToInt

@Composable
fun DashboardAdaptiveHeroCard(
    summary: TreasurySummary,
    activePeriod: KasPeriod?,
    isOnline: Boolean,
    summaryScopeAllPeriods: Boolean,
    animatedProgress: Float,
    onToggleSummaryScope: (Boolean) -> Unit,
    onOpenIncomeHistory: () -> Unit,
    onOpenExpenseHistory: () -> Unit,
    onOpenThemeStudio: () -> Unit,
    modifier: Modifier = Modifier
) {
    val themePalette = LocalDashboardTheme.current
    val heroCorner = if (themePalette.cornerStyle == DashboardCornerStyle.CRISP) 10.dp else 24.dp
    val heroShape = RoundedCornerShape(heroCorner)
    val isDark = themePalette.isDark
    val isBrutal = themePalette.layoutStyle == DashboardLayoutStyle.BRUTAL

    val heroBrush = when {
        themePalette.layoutStyle == DashboardLayoutStyle.FLAT && isDark -> Brush.linearGradient(
            listOf(ObsidianSurfaceElevated, ObsidianSurfaceElevated)
        )
        isDark -> Brush.linearGradient(
            listOf(Color(0xFF0E1728), themePalette.primaryDeep.copy(alpha = 0.92f), themePalette.primary.copy(alpha = 0.85f))
        )
        else -> Brush.linearGradient(
            listOf(themePalette.primaryDeep, themePalette.primary, themePalette.heroGradientEnd)
        )
    }

    val heroBorder = when {
        isBrutal -> BorderStroke(2.dp, if (isDark) themePalette.accentHighlight else Color(0xFF0B1324))
        isDark -> BorderStroke(1.dp, themePalette.primary.copy(alpha = 0.42f))
        else -> null
    }

    val brutalModifier = if (isBrutal) {
        Modifier
            .padding(end = 4.dp, bottom = 4.dp)
            .drawBehind {
                val off = 4.dp.toPx()
                val r = heroCorner.toPx()
                drawRoundRect(
                    color = if (isDark) themePalette.accentHighlight.copy(alpha = 0.35f) else Color(0xFF0B1324),
                    topLeft = Offset(off, off),
                    size = size,
                    cornerRadius = CornerRadius(r, r)
                )
            }
    } else {
        Modifier
    }

    Card(
        shape = heroShape,
        border = heroBorder,
        elevation = CardDefaults.cardElevation(defaultElevation = if (isBrutal || themePalette.layoutStyle == DashboardLayoutStyle.FLAT) 0.dp else 8.dp),
        modifier = modifier
            .fillMaxWidth()
            .then(brutalModifier)
            .testTag("dashboard_hero_card")
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(brush = heroBrush)
                .drawBehind {
                    if (themePalette.layoutStyle != DashboardLayoutStyle.FLAT) {
                        drawCircle(
                            color = themePalette.accentHighlight.copy(alpha = if (isDark) 0.14f else 0.12f),
                            radius = size.height * 0.65f,
                            center = Offset(size.width * 0.92f, size.height * 0.14f)
                        )
                        drawCircle(
                            color = Color.White.copy(alpha = 0.05f),
                            radius = size.height * 0.42f,
                            center = Offset(size.width * 0.10f, size.height * 0.95f)
                        )
                    }
                }
                .padding(18.dp)
        ) {
            AnimatedContent(
                targetState = themePalette.heroStyle,
                transitionSpec = {
                    fadeIn(tween(220)) togetherWith fadeOut(tween(180))
                },
                label = "hero_style_transition"
            ) { style ->
                when (style) {
                    DashboardHeroStyle.CLASSIC -> ClassicHeroContent(
                        summary = summary,
                        activePeriod = activePeriod,
                        isOnline = isOnline,
                        summaryScopeAllPeriods = summaryScopeAllPeriods,
                        onToggleSummaryScope = onToggleSummaryScope,
                        onOpenIncomeHistory = onOpenIncomeHistory,
                        onOpenExpenseHistory = onOpenExpenseHistory,
                        onOpenThemeStudio = onOpenThemeStudio
                    )
                    DashboardHeroStyle.COMPACT -> CompactHeroContent(
                        summary = summary,
                        activePeriod = activePeriod,
                        isOnline = isOnline,
                        summaryScopeAllPeriods = summaryScopeAllPeriods,
                        onToggleSummaryScope = onToggleSummaryScope,
                        onOpenIncomeHistory = onOpenIncomeHistory,
                        onOpenExpenseHistory = onOpenExpenseHistory
                    )
                    DashboardHeroStyle.CHART_FOCUS -> ChartFocusHeroContent(
                        summary = summary,
                        activePeriod = activePeriod,
                        isOnline = isOnline,
                        summaryScopeAllPeriods = summaryScopeAllPeriods,
                        animatedProgress = animatedProgress,
                        onToggleSummaryScope = onToggleSummaryScope,
                        onOpenIncomeHistory = onOpenIncomeHistory,
                        onOpenExpenseHistory = onOpenExpenseHistory
                    )
                }
            }
        }
    }
}

@Composable
private fun HeroTopHeaderRow(
    isOnline: Boolean,
    summaryScopeAllPeriods: Boolean,
    activePeriod: KasPeriod?,
    onToggleSummaryScope: (Boolean) -> Unit,
    onOpenThemeStudio: (() -> Unit)? = null
) {
    val themePalette = LocalDashboardTheme.current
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
                imageVector = Icons.Rounded.AccountBalanceWallet,
                contentDescription = null,
                tint = themePalette.accentHighlight,
                modifier = Modifier.size(19.dp)
            )
            Text(
                text = "Saldo Kas",
                style = MaterialTheme.typography.labelLarge,
                color = Color.White,
                maxLines = 1
            )
            Surface(
                color = Color.White.copy(alpha = 0.16f),
                shape = RoundedCornerShape(50)
            ) {
                Text(
                    text = if (isOnline) "Online" else "Offline",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                )
            }
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (onOpenThemeStudio != null) {
                Surface(
                    color = Color.White.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(50),
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .clickable(onClick = onOpenThemeStudio)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Tune,
                        contentDescription = "Ubah tema dashboard",
                        tint = Color.White,
                        modifier = Modifier
                            .padding(6.dp)
                            .size(15.dp)
                    )
                }
            }
            Surface(
                color = Color.White.copy(alpha = 0.18f),
                shape = RoundedCornerShape(50),
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .clickable { onToggleSummaryScope(!summaryScopeAllPeriods) }
                    .testTag("toggle_balance_scope_pill")
            ) {
                Text(
                    text = if (summaryScopeAllPeriods) "Total Kelas" else (activePeriod?.title ?: "Periode"),
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                )
            }
        }
    }
}

@Composable
private fun ClassicHeroContent(
    summary: TreasurySummary,
    activePeriod: KasPeriod?,
    isOnline: Boolean,
    summaryScopeAllPeriods: Boolean,
    onToggleSummaryScope: (Boolean) -> Unit,
    onOpenIncomeHistory: () -> Unit,
    onOpenExpenseHistory: () -> Unit,
    onOpenThemeStudio: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        HeroTopHeaderRow(
            isOnline = isOnline,
            summaryScopeAllPeriods = summaryScopeAllPeriods,
            activePeriod = activePeriod,
            onToggleSummaryScope = onToggleSummaryScope,
            onOpenThemeStudio = onOpenThemeStudio
        )

        Text(
            text = ExportUtils.formatRupiah(summary.netBalance),
            style = TabularMoneyStyle.copy(
                fontSize = 33.sp,
                lineHeight = 39.sp,
                color = Color.White
            ),
            modifier = Modifier.testTag("net_balance_text")
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            HeroMiniStat(
                label = "Pemasukan",
                value = ExportUtils.formatRupiah(summary.totalVerifiedIncome),
                icon = Icons.Rounded.ArrowDownward,
                onClick = onOpenIncomeHistory,
                modifier = Modifier
                    .weight(1f)
                    .testTag("hero_income_stat")
            )
            HeroMiniStat(
                label = "Pengeluaran",
                value = ExportUtils.formatRupiah(summary.totalExpenses),
                icon = Icons.Rounded.ArrowUpward,
                onClick = onOpenExpenseHistory,
                modifier = Modifier
                    .weight(1f)
                    .testTag("hero_expense_stat")
            )
        }
    }
}

@Composable
private fun CompactHeroContent(
    summary: TreasurySummary,
    activePeriod: KasPeriod?,
    isOnline: Boolean,
    summaryScopeAllPeriods: Boolean,
    onToggleSummaryScope: (Boolean) -> Unit,
    onOpenIncomeHistory: () -> Unit,
    onOpenExpenseHistory: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        HeroTopHeaderRow(
            isOnline = isOnline,
            summaryScopeAllPeriods = summaryScopeAllPeriods,
            activePeriod = activePeriod,
            onToggleSummaryScope = onToggleSummaryScope
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom
        ) {
            Text(
                text = ExportUtils.formatRupiah(summary.netBalance),
                style = TabularMoneyStyle.copy(
                    fontSize = 27.sp,
                    lineHeight = 32.sp,
                    color = Color.White
                ),
                modifier = Modifier.testTag("net_balance_text")
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Surface(
                    color = Color.White.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(onClick = onOpenIncomeHistory)
                        .testTag("hero_income_stat")
                ) {
                    Text(
                        text = "+${ExportUtils.formatRupiah(summary.totalVerifiedIncome)}",
                        style = TabularMoneyStyle.copy(fontSize = 11.sp, color = Color(0xFFA7F3D0)),
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                    )
                }
                Surface(
                    color = Color.White.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(onClick = onOpenExpenseHistory)
                        .testTag("hero_expense_stat")
                ) {
                    Text(
                        text = "-${ExportUtils.formatRupiah(summary.totalExpenses)}",
                        style = TabularMoneyStyle.copy(fontSize = 11.sp, color = Color(0xFFFECDD3)),
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun ChartFocusHeroContent(
    summary: TreasurySummary,
    activePeriod: KasPeriod?,
    isOnline: Boolean,
    summaryScopeAllPeriods: Boolean,
    animatedProgress: Float,
    onToggleSummaryScope: (Boolean) -> Unit,
    onOpenIncomeHistory: () -> Unit,
    onOpenExpenseHistory: () -> Unit
) {
    val pct = (summary.progressFraction * 100f).roundToInt()
    val themePalette = LocalDashboardTheme.current
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        HeroTopHeaderRow(
            isOnline = isOnline,
            summaryScopeAllPeriods = summaryScopeAllPeriods,
            activePeriod = activePeriod,
            onToggleSummaryScope = onToggleSummaryScope
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = ExportUtils.formatRupiah(summary.netBalance),
                style = TabularMoneyStyle.copy(
                    fontSize = 30.sp,
                    lineHeight = 35.sp,
                    color = Color.White
                ),
                modifier = Modifier.testTag("net_balance_text")
            )
            Surface(
                color = themePalette.accentHighlight.copy(alpha = 0.24f),
                shape = RoundedCornerShape(50)
            ) {
                Text(
                    text = "$pct% Lunas",
                    style = TabularMoneyStyle.copy(fontSize = 12.sp, color = Color.White),
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            LinearProgressIndicator(
                progress = { animatedProgress.coerceIn(0f, 1f) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(50)),
                color = themePalette.accentHighlight,
                trackColor = Color.White.copy(alpha = 0.18f)
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "${summary.paidCount}/${summary.totalMembers} siswa lunas",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.85f)
                )
                Text(
                    text = "${summary.pendingCount} verif • ${summary.unpaidCount} belum",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.85f)
                )
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            HeroMiniStat(
                label = "Pemasukan",
                value = ExportUtils.formatRupiah(summary.totalVerifiedIncome),
                icon = Icons.Rounded.ArrowDownward,
                onClick = onOpenIncomeHistory,
                modifier = Modifier
                    .weight(1f)
                    .testTag("hero_income_stat")
            )
            HeroMiniStat(
                label = "Pengeluaran",
                value = ExportUtils.formatRupiah(summary.totalExpenses),
                icon = Icons.Rounded.ArrowUpward,
                onClick = onOpenExpenseHistory,
                modifier = Modifier
                    .weight(1f)
                    .testTag("hero_expense_stat")
            )
        }
    }
}

@Composable
fun HeroMiniStat(
    label: String,
    value: String,
    icon: ImageVector? = null,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val themePalette = LocalDashboardTheme.current
    val corner = if (themePalette.cornerStyle == DashboardCornerStyle.CRISP) 6.dp else 14.dp
    Surface(
        color = Color.White.copy(alpha = 0.14f),
        shape = RoundedCornerShape(corner),
        modifier = modifier
            .clip(RoundedCornerShape(corner))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (icon != null) {
                Surface(
                    color = Color.White.copy(alpha = 0.14f),
                    shape = CircleShape,
                    modifier = Modifier.size(26.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.82f)
                )
                Text(
                    text = value,
                    style = TabularMoneyStyle.copy(fontSize = 13.sp, color = Color.White),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun PeriodChipCard(
    period: KasPeriod,
    selected: Boolean,
    onClick: () -> Unit
) {
    val themePalette = LocalDashboardTheme.current
    val bg = if (selected) MaterialTheme.colorScheme.primary else themePalette.cardSurfaceElevated
    val fg = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
    val border = if (selected) null else BorderStroke(themePalette.cardBorderWidth, themePalette.cardBorder)
    val shape = RoundedCornerShape(themePalette.smallCornerRadius)

    Surface(
        color = bg,
        contentColor = fg,
        border = border,
        shape = shape,
        modifier = Modifier
            .clip(shape)
            .clickable(onClick = onClick)
            .testTag("period_chip_${period.id}")
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = period.title,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "${period.periodScheme.label} • ${ExportUtils.formatRupiah(period.targetAmount)}",
                style = MaterialTheme.typography.labelSmall,
                color = if (selected) fg.copy(alpha = 0.85f) else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun MetricMiniCard(
    title: String,
    amount: Long,
    icon: ImageVector,
    iconBg: Color,
    iconTint: Color,
    modifier: Modifier = Modifier
) {
    val themePalette = LocalDashboardTheme.current
    val resolvedBg = if (themePalette.isDark) iconTint.copy(alpha = 0.16f) else iconBg
    val iconShape = if (themePalette.cornerStyle == DashboardCornerStyle.CRISP) {
        RoundedCornerShape(themePalette.smallCornerRadius)
    } else {
        CircleShape
    }

    GlassCard(
        shape = RoundedCornerShape(themePalette.smallCornerRadius),
        elevation = 3.dp,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                color = resolvedBg,
                shape = iconShape,
                modifier = Modifier.size(32.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(18.dp))
                }
            }
            Text(
                text = title,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
            Text(
                text = ExportUtils.formatRupiah(amount),
                style = TabularMoneyStyle.copy(fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurface),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
