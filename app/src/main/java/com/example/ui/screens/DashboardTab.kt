package com.example.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.FactCheck
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.TrendingDown
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.AppMode
import com.example.data.model.HistoryFilter
import com.example.data.model.LedgerItemType
import com.example.ui.components.CrossPeriodMemberMatrixCard
import com.example.ui.components.DashboardAdaptiveHeroCard
import com.example.ui.components.DashboardThemeQuickStrip
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassMenuTile
import com.example.ui.components.GlassQuickActionTile
import com.example.ui.components.MetricMiniCard
import com.example.ui.components.PerPeriodCashflowChart
import com.example.ui.components.PeriodChipCard
import com.example.ui.components.PeriodTypeBadge
import com.example.ui.theme.AmberOnPendingContainer
import com.example.ui.theme.AmberPending
import com.example.ui.theme.AmberPendingContainer
import com.example.ui.theme.CashGreen
import com.example.ui.theme.CashGreenContainer
import com.example.ui.theme.DashboardHeroStyle
import com.example.ui.theme.DashboardLayoutStyle
import com.example.ui.theme.DashboardSignaturePreset
import com.example.ui.theme.DashboardThemePreset
import com.example.ui.theme.EmeraldMintContainer
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.IndigoEvent
import com.example.ui.theme.IndigoEventContainer
import com.example.ui.theme.LocalDashboardTheme
import com.example.ui.theme.RoseUnpaid
import com.example.ui.theme.RoseUnpaidContainer
import com.example.ui.theme.TabularMoneyStyle
import com.example.ui.theme.TealQris
import com.example.ui.theme.TealQrisContainer
import com.example.ui.viewmodel.KasUiState
import com.example.util.ExportUtils
import kotlin.math.roundToInt

/**
 * Page 1 — Beranda / Dashboard Kas (Adaptive Pro Wallet & Multi-Theme Layout)
 */
@Composable
fun DashboardTab(
    state: KasUiState,
    onSelectPeriod: (String) -> Unit,
    onToggleSummaryScope: (Boolean) -> Unit,
    onSelectThemePreset: (DashboardThemePreset) -> Unit = {},
    onRequestUnlockTheme: (DashboardThemePreset) -> Unit = onSelectThemePreset,
    onApplySignaturePreset: (DashboardSignaturePreset) -> Unit = {},
    onToggleDarkMode: (Boolean) -> Unit = {},
    onOpenThemePicker: () -> Unit = {},
    onUpdateWebMonitorUrl: (String) -> Unit = {},
    onOpenCreatePeriod: () -> Unit,
    onGoToMembers: () -> Unit,
    onGoToTreasurerQueue: () -> Unit,
    onGoToQrisSettings: () -> Unit = {},
    onGoToHistory: () -> Unit,
    onGoToHistoryWithFilter: (HistoryFilter) -> Unit = { onGoToHistory() },
    onSharePublicReport: () -> Unit = {},
    onOpenClassSelector: () -> Unit = {},
    onOpenCashInSheet: () -> Unit = {},
    onOpenCashOutSheet: () -> Unit = {},
    onOpenTeamSheet: () -> Unit = {},
    onOpenBackupSheet: () -> Unit = {},
    onOpenReminderSheet: () -> Unit = {},
    onCopyWhatsApp: () -> Unit,
    onNotify: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val themePalette = LocalDashboardTheme.current
    val classRoom = state.workspace.classRoom
    val summary = state.summary
    val activePeriod = state.activePeriod
    val latestReminder = state.workspace.reminders.firstOrNull()
    val isDark = themePalette.isDark
    val isBento = themePalette.layoutStyle == DashboardLayoutStyle.BENTO

    val animatedProgress by animateFloatAsState(
        targetValue = summary.progressFraction,
        animationSpec = spring(stiffness = 300f),
        label = "period_progress"
    )

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("dashboard_lazy_column"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Class / Community Switcher + Period Picker
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (classRoom != null) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        GlassCard(
                            shape = RoundedCornerShape(themePalette.smallCornerRadius),
                            elevation = 3.dp,
                            onClick = onOpenClassSelector,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("dashboard_class_dropdown_button")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Surface(
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    shape = CircleShape,
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = classRoom.name.take(2).uppercase(),
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer
                                        )
                                    }
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(
                                            text = classRoom.name,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f, fill = false)
                                        )
                                        Icon(
                                            imageVector = Icons.Rounded.ExpandMore,
                                            contentDescription = "Pilih kelas",
                                            modifier = Modifier.size(18.dp),
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    val roleLabel = when {
                                        state.isMonitorOnly -> "Mode Monitor"
                                        state.appMode == AppMode.DEMO_LOCAL -> if (state.isTreasurer) "Bendahara • Demo" else "Anggota • Demo"
                                        else -> classRoom.roleLabelFor(state.currentUserId)
                                    }
                                    Text(
                                        text = "$roleLabel • ${classRoom.treasurerName}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }

                        Spacer(Modifier.width(8.dp))

                        GlassCard(
                            shape = RoundedCornerShape(themePalette.smallCornerRadius),
                            elevation = 3.dp,
                            onClick = {
                                ExportUtils.copyToClipboard(context, "Kode Kelas", classRoom.classCode)
                                onNotify("Kode kelas ${classRoom.classCode} disalin!")
                            },
                            modifier = Modifier
                                .heightIn(min = 54.dp)
                                .testTag("copy_class_code_badge")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Text(
                                    text = classRoom.classCode,
                                    style = TabularMoneyStyle.copy(fontSize = 12.sp),
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Icon(
                                    imageVector = Icons.Rounded.ContentCopy,
                                    contentDescription = "Salin kode kelas",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Tagihan & Periode Kas",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (state.isTreasurer) {
                        TextButton(
                            onClick = onOpenCreatePeriod,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("dashboard_add_period_button")
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Periode Baru")
                        }
                    }
                }

                if (state.workspace.periods.isNotEmpty()) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(state.workspace.periods, key = { it.id }) { period ->
                            PeriodChipCard(
                                period = period,
                                selected = period.id == activePeriod?.id,
                                onClick = { onSelectPeriod(period.id) }
                            )
                        }
                    }
                }
            }
        }

        // Adaptive Hero Card (Classic / Compact / Chart Focus)
        item {
            DashboardAdaptiveHeroCard(
                summary = summary,
                activePeriod = activePeriod,
                isOnline = state.isOnline,
                summaryScopeAllPeriods = state.summaryScopeAllPeriods,
                animatedProgress = animatedProgress,
                onToggleSummaryScope = onToggleSummaryScope,
                onOpenIncomeHistory = { onGoToHistoryWithFilter(HistoryFilter.INCOME) },
                onOpenExpenseHistory = { onGoToHistoryWithFilter(HistoryFilter.EXPENSE) },
                onOpenThemeStudio = onOpenThemePicker
            )
        }

        // Quick Actions (Bento 2x2 Grid vs Horizontal Row)
        item {
            if (state.isMonitorOnly) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    FilledTonalButton(
                        onClick = onGoToMembers,
                        shape = RoundedCornerShape(themePalette.smallCornerRadius),
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("dashboard_pay_qris_button")
                    ) {
                        Icon(Icons.Rounded.QrCode2, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Bayar via QRIS", maxLines = 1)
                    }
                    FilledTonalButton(
                        onClick = onGoToHistory,
                        shape = RoundedCornerShape(themePalette.smallCornerRadius),
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("dashboard_view_history_button")
                    ) {
                        Icon(Icons.Rounded.ReceiptLong, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Audit Riwayat", maxLines = 1)
                    }
                }
            } else if (isBento) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        GlassQuickActionTile(
                            label = "Bayar Iuran",
                            icon = Icons.Rounded.QrCode2,
                            iconTint = MaterialTheme.colorScheme.primary,
                            iconContainer = TealQrisContainer,
                            onClick = onGoToMembers,
                            modifier = Modifier.weight(1f).testTag("quick_action_bayar_iuran")
                        )
                        GlassQuickActionTile(
                            label = "Kas Masuk",
                            icon = Icons.Rounded.ArrowDownward,
                            iconTint = CashGreen,
                            iconContainer = CashGreenContainer,
                            onClick = {
                                if (state.isTreasurer) onOpenCashInSheet()
                                else onNotify("Aktifkan Mode Bendahara untuk mencatat Kas Masuk.")
                            },
                            modifier = Modifier.weight(1f).testTag("quick_action_kas_masuk")
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        GlassQuickActionTile(
                            label = "Kas Keluar",
                            icon = Icons.Rounded.ArrowUpward,
                            iconTint = RoseUnpaid,
                            iconContainer = RoseUnpaidContainer,
                            onClick = {
                                if (state.isTreasurer) onOpenCashOutSheet()
                                else onNotify("Aktifkan Mode Bendahara untuk mencatat Kas Keluar.")
                            },
                            modifier = Modifier.weight(1f).testTag("quick_action_kas_keluar")
                        )
                        GlassQuickActionTile(
                            label = "Studio Tema",
                            icon = Icons.Rounded.Palette,
                            iconTint = if (isDark) themePalette.accentHighlight else IndigoEvent,
                            iconContainer = IndigoEventContainer,
                            onClick = onOpenThemePicker,
                            modifier = Modifier.weight(1f).testTag("quick_action_studio_tema")
                        )
                    }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    GlassQuickActionTile(
                        label = "Bayar Iuran",
                        icon = Icons.Rounded.QrCode2,
                        iconTint = TealQris,
                        iconContainer = TealQrisContainer,
                        onClick = onGoToMembers,
                        modifier = Modifier.weight(1f).testTag("quick_action_bayar_iuran")
                    )
                    GlassQuickActionTile(
                        label = "Kas Masuk",
                        icon = Icons.Rounded.ArrowDownward,
                        iconTint = CashGreen,
                        iconContainer = CashGreenContainer,
                        onClick = {
                            if (state.isTreasurer) onOpenCashInSheet()
                            else onNotify("Aktifkan Mode Bendahara untuk mencatat Kas Masuk.")
                        },
                        modifier = Modifier.weight(1f).testTag("quick_action_kas_masuk")
                    )
                    GlassQuickActionTile(
                        label = "Kas Keluar",
                        icon = Icons.Rounded.ArrowUpward,
                        iconTint = RoseUnpaid,
                        iconContainer = RoseUnpaidContainer,
                        onClick = {
                            if (state.isTreasurer) onOpenCashOutSheet()
                            else onNotify("Aktifkan Mode Bendahara untuk mencatat Kas Keluar.")
                        },
                        modifier = Modifier.weight(1f).testTag("quick_action_kas_keluar")
                    )
                }
            }
        }

        // Breakdown Cards: QRIS vs Cash vs Pengeluaran
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MetricMiniCard(
                    title = "Masuk QRIS",
                    amount = summary.qrisIncome,
                    icon = Icons.Rounded.QrCode2,
                    iconBg = MaterialTheme.colorScheme.secondaryContainer,
                    iconTint = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.weight(1f)
                )
                MetricMiniCard(
                    title = "Cash & Lain",
                    amount = summary.cashIncome + summary.otherIncome,
                    icon = Icons.Rounded.Payments,
                    iconBg = CashGreenContainer,
                    iconTint = CashGreen,
                    modifier = Modifier.weight(1f)
                )
                MetricMiniCard(
                    title = "Keluar Kas",
                    amount = summary.totalExpenses,
                    icon = Icons.Rounded.TrendingDown,
                    iconBg = RoseUnpaidContainer,
                    iconTint = RoseUnpaid,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Multi-Dimensional Theme Quick Customizer (Free for everyone)
        item {
            DashboardThemeQuickStrip(
                selectedPreset = state.dashboardTheme,
                unlockedThemeIds = state.unlockedThemeIds,
                onSelectPreset = onSelectThemePreset,
                onRequestUnlockPreset = onRequestUnlockTheme,
                appearance = state.dashboardAppearance,
                onApplySignature = onApplySignaturePreset,
                onToggleDarkMode = onToggleDarkMode,
                onOpenThemeStudio = onOpenThemePicker
            )
        }

        // Active Period Payment Progress Card (skipped only if Chart-Focus Hero already displays it inline)
        if (themePalette.heroStyle != DashboardHeroStyle.CHART_FOCUS) {
            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Progress ${activePeriod?.title ?: "Periode Aktif"}",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                if (activePeriod != null) {
                                    Text(
                                        text = "Tagihan ${ExportUtils.formatRupiah(activePeriod.targetAmount)} • Tenggat ${activePeriod.dueDateLabel}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            if (activePeriod != null) {
                                PeriodTypeBadge(type = activePeriod.periodType)
                            }
                        }

                        LinearProgressIndicator(
                            progress = { animatedProgress.coerceIn(0f, 1f) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(10.dp)
                                .clip(RoundedCornerShape(50)),
                            color = MaterialTheme.colorScheme.primary,
                            trackColor = MaterialTheme.colorScheme.surfaceVariant
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val pct = (summary.progressFraction * 100f).roundToInt()
                            Text(
                                text = "${summary.paidCount}/${summary.totalMembers} Lunas ($pct%)",
                                style = TabularMoneyStyle.copy(
                                    fontSize = 13.sp,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            )
                            Text(
                                text = "${summary.pendingCount} Menunggu • ${summary.unpaidCount} Belum",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        // Active Bill Reminder Notice Banner
        if (latestReminder != null) {
            val bannerBg = if (isDark) AmberPending.copy(alpha = 0.16f) else AmberPendingContainer.copy(alpha = 0.85f)
            val bannerFg = if (isDark) Color(0xFFFDE68A) else AmberOnPendingContainer
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = bannerBg),
                    shape = RoundedCornerShape(themePalette.smallCornerRadius),
                    border = BorderStroke(1.dp, AmberPending.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dashboard_latest_reminder_card")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.NotificationsActive,
                            contentDescription = null,
                            tint = AmberPending,
                            modifier = Modifier.size(22.dp)
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = latestReminder.title.ifBlank { "Pengingat Tagihan Kas" },
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = bannerFg
                            )
                            Text(
                                text = latestReminder.message,
                                style = MaterialTheme.typography.bodySmall,
                                color = bannerFg,
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (latestReminder.sentByName.isNotBlank() || latestReminder.periodTitle.isNotBlank()) {
                                Text(
                                    text = listOfNotNull(
                                        latestReminder.periodTitle.takeIf { it.isNotBlank() },
                                        latestReminder.sentByName.takeIf { it.isNotBlank() }?.let { "Oleh $it" }
                                    ).joinToString(" • "),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = bannerFg.copy(alpha = 0.85f)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Missing QRIS Reminder
        if (classRoom != null && state.isTreasurer && classRoom.qrisImageBase64.isNullOrBlank()) {
            val qrisBg = if (isDark) AmberPending.copy(alpha = 0.16f) else AmberPendingContainer.copy(alpha = 0.9f)
            val qrisFg = if (isDark) Color(0xFFFDE68A) else AmberOnPendingContainer
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = qrisBg),
                    shape = RoundedCornerShape(themePalette.smallCornerRadius),
                    border = BorderStroke(1.dp, AmberPending.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("missing_qris_prompt_card")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AddPhotoAlternate,
                            contentDescription = null,
                            tint = AmberPending,
                            modifier = Modifier.size(24.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "QRIS Belum Diunggah",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = qrisFg
                            )
                            Text(
                                text = "Unggah gambar QRIS dari galeri HP Anda agar anggota dapat transfer.",
                                style = MaterialTheme.typography.bodySmall,
                                color = qrisFg
                            )
                        }
                        TextButton(
                            onClick = onGoToQrisSettings,
                            modifier = Modifier.testTag("dashboard_upload_qris_button")
                        ) {
                            Text("Unggah", color = if (isDark) Color(0xFFFBBF24) else AmberPending)
                        }
                    }
                }
            }
        }

        // Verification Queue & WhatsApp Reminder Buttons for Treasurer
        if (!state.isMonitorOnly) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    FilledTonalButton(
                        onClick = onCopyWhatsApp,
                        shape = RoundedCornerShape(themePalette.smallCornerRadius),
                        contentPadding = PaddingValues(horizontal = 10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("dashboard_copy_wa_button")
                    ) {
                        Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = "Salin Tagihan WA",
                            fontSize = 12.sp,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (state.isTreasurer) {
                        FilledTonalButton(
                            onClick = onGoToTreasurerQueue,
                            shape = RoundedCornerShape(themePalette.smallCornerRadius),
                            contentPadding = PaddingValues(horizontal = 10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("dashboard_verify_queue_button")
                        ) {
                            Icon(Icons.Rounded.FactCheck, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = "Verifikasi (${state.totalPendingVerificationCount})",
                                fontSize = 12.sp,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        // Menu Pengelolaan Section
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Menu Pengelolaan",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                GlassMenuTile(
                    title = "Daftar Siswa & Iuran",
                    subtitle = "${state.workspace.members.size} siswa • ${summary.paidCount} lunas periode aktif",
                    icon = Icons.Rounded.Group,
                    iconTint = MaterialTheme.colorScheme.primary,
                    iconContainer = EmeraldMintContainer,
                    onClick = onGoToMembers,
                    trailing = { Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    modifier = Modifier.testTag("menu_daftar_siswa")
                )
                GlassMenuTile(
                    title = "Laporan & Buku Kas",
                    subtitle = "${state.allLedgerTransactions.size} mutasi • ${state.totalPendingVerificationCount} menunggu verifikasi",
                    icon = Icons.Rounded.ReceiptLong,
                    iconTint = TealQris,
                    iconContainer = TealQrisContainer,
                    onClick = onGoToHistory,
                    trailing = { Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    modifier = Modifier.testTag("menu_laporan")
                )
                GlassMenuTile(
                    title = "Tim Bendahara",
                    subtitle = "${1 + (classRoom?.coTreasurers?.size ?: 0)} pengelola aktif • Kelola akses bendahara",
                    icon = Icons.Rounded.Groups,
                    iconTint = if (isDark) Color(0xFFA5B4FC) else IndigoEvent,
                    iconContainer = IndigoEventContainer,
                    onClick = onOpenTeamSheet,
                    trailing = { Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    modifier = Modifier.testTag("menu_tim_bendahara")
                )
                if (state.isTreasurer) {
                    GlassMenuTile(
                        title = "Bagikan Link / QR Laporan",
                        subtitle = "Buat kode QR, pilih background laporan & format WhatsApp",
                        icon = Icons.Rounded.Share,
                        iconTint = MaterialTheme.colorScheme.primary,
                        iconContainer = EmeraldMintContainer,
                        onClick = onSharePublicReport,
                        trailing = { Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp)) },
                        modifier = Modifier.testTag("dashboard_share_public_report_button")
                    )
                    GlassMenuTile(
                        title = "Kirim Pengingat Email & App",
                        subtitle = "${summary.unpaidCount} belum lunas • Notifikasi aplikasi, web & email",
                        icon = Icons.Rounded.NotificationsActive,
                        iconTint = AmberPending,
                        iconContainer = AmberPendingContainer,
                        onClick = onOpenReminderSheet,
                        trailing = { Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp)) },
                        modifier = Modifier.testTag("dashboard_send_reminder_button")
                    )
                }
                GlassMenuTile(
                    title = "Backup & Ekspor",
                    subtitle = "Export PDF (.pdf), Excel (.xlsx), File Backup (.kasbackup) & Restore",
                    icon = Icons.Rounded.Backup,
                    iconTint = AmberPending,
                    iconContainer = AmberPendingContainer,
                    onClick = onOpenBackupSheet,
                    trailing = { Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    modifier = Modifier.testTag("menu_backup_ekspor")
                )
            }
        }

        // Per-Period Cashflow Chart
        if (state.perPeriodCashflowStats.isNotEmpty()) {
            item {
                PerPeriodCashflowChart(
                    stats = state.perPeriodCashflowStats,
                    selectedPeriodId = activePeriod?.id,
                    onSelectPeriod = onSelectPeriod
                )
            }
        }

        // Cross-Period Member Payment Summary Matrix
        if (state.crossPeriodMatrix.isNotEmpty() && state.workspace.periods.isNotEmpty()) {
            item {
                CrossPeriodMemberMatrixCard(
                    rows = state.crossPeriodMatrix,
                    periods = state.workspace.periods,
                    onOpenMembers = onGoToMembers
                )
            }
        }

        // Transaksi Terbaru Section
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Transaksi Terbaru", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                TextButton(onClick = onGoToHistory) {
                    Text("Lihat Semua")
                    Spacer(Modifier.width(4.dp))
                    Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, modifier = Modifier.size(16.dp))
                }
            }
        }

        val recentItems = state.ledgerTransactions.take(5)
        if (recentItems.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Rounded.ReceiptLong,
                    title = "Belum Ada Transaksi",
                    subtitle = "Pembayaran QRIS terverifikasi, tunai, pemasukan & pengeluaran kas akan muncul di sini."
                )
            }
        } else {
            items(recentItems, key = { it.id }) { item ->
                val isExpense = item.type == LedgerItemType.EXPENSE
                val rawIconBg = when (item.type) {
                    LedgerItemType.INCOME_QRIS -> MaterialTheme.colorScheme.secondaryContainer
                    LedgerItemType.INCOME_CASH, LedgerItemType.INCOME_OTHER -> CashGreenContainer
                    LedgerItemType.EXPENSE -> RoseUnpaidContainer
                }
                val iconTint = when (item.type) {
                    LedgerItemType.INCOME_QRIS -> MaterialTheme.colorScheme.secondary
                    LedgerItemType.INCOME_CASH, LedgerItemType.INCOME_OTHER -> CashGreen
                    LedgerItemType.EXPENSE -> RoseUnpaid
                }
                val iconBg = if (isDark) iconTint.copy(alpha = 0.16f) else rawIconBg

                GlassCard(
                    shape = RoundedCornerShape(themePalette.smallCornerRadius),
                    elevation = 2.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Surface(
                            color = iconBg,
                            shape = CircleShape,
                            modifier = Modifier.size(40.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = when (item.type) {
                                        LedgerItemType.INCOME_QRIS -> Icons.Rounded.QrCode2
                                        LedgerItemType.INCOME_CASH -> Icons.Rounded.Payments
                                        LedgerItemType.INCOME_OTHER -> Icons.Rounded.ArrowDownward
                                        LedgerItemType.EXPENSE -> Icons.Rounded.ShoppingBag
                                    },
                                    contentDescription = null,
                                    tint = iconTint,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = item.title,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${item.subtitle} • ${item.dateLabel}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            text = (if (isExpense) "-" else "+") + ExportUtils.formatRupiah(item.amount),
                            style = TabularMoneyStyle.copy(
                                fontSize = 14.sp,
                                color = if (isExpense) RoseUnpaid else MaterialTheme.colorScheme.primary
                            )
                        )
                    }
                }
            }
        }
    }
}
