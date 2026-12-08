package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.FactCheck
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.HistoryFilter
import com.example.data.model.LedgerItemType
import com.example.data.model.LedgerTransactionItem
import com.example.data.model.QrisSubmission
import com.example.data.model.SharedReport
import com.example.data.model.SubmissionStatus
import com.example.ui.components.Base64ImagePreview
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.StatusPillBadge
import com.example.ui.theme.AmberOnPendingContainer
import com.example.ui.theme.AmberPendingContainer
import com.example.ui.theme.CashGreen
import com.example.ui.theme.CashGreenContainer
import com.example.ui.theme.EmeraldMintContainer
import com.example.ui.theme.EmeraldOnMintContainer
import com.example.ui.theme.RoseOnUnpaidContainer
import com.example.ui.theme.RoseUnpaid
import com.example.ui.theme.RoseUnpaidContainer
import com.example.ui.theme.TabularMoneyStyle
import com.example.ui.theme.TealQris
import com.example.ui.theme.TealQrisContainer
import com.example.ui.viewmodel.KasUiState
import com.example.util.ExportUtils

@Composable
fun HistoryTab(
    state: KasUiState,
    onSelectFilter: (HistoryFilter) -> Unit,
    onSelectPeriodFilter: (String?) -> Unit,
    onToggleQrisAuditLog: (Boolean) -> Unit,
    onExportCsvClick: () -> Unit,
    onSharePublicReportClick: () -> Unit = {},
    onOpenExistingSharedReport: (SharedReport) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val transactions = state.filteredAuditTransactions
    val auditSummary = state.historyAuditSummary
    var selectedTransaction by remember { mutableStateOf<LedgerTransactionItem?>(null) }

    Column(modifier = modifier.fillMaxSize()) {
        // Audit Mode Switch: Buku Kas vs Log Verifikasi QRIS
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            FilterChip(
                selected = !state.showQrisAuditLog,
                onClick = { onToggleQrisAuditLog(false) },
                label = { Text("Buku Kas (${transactions.size})") },
                leadingIcon = { Icon(Icons.Rounded.ReceiptLong, contentDescription = null, modifier = Modifier.size(16.dp)) },
                modifier = Modifier.testTag("history_mode_ledger")
            )
            FilterChip(
                selected = state.showQrisAuditLog,
                onClick = { onToggleQrisAuditLog(true) },
                label = { Text("Log QRIS (${state.qrisAuditLog.size})") },
                leadingIcon = { Icon(Icons.Rounded.FactCheck, contentDescription = null, modifier = Modifier.size(16.dp)) },
                modifier = Modifier.testTag("history_mode_qris_audit")
            )
            Spacer(Modifier.weight(1f))
            if (!state.showQrisAuditLog) {
                Button(
                    onClick = onExportCsvClick,
                    enabled = transactions.isNotEmpty(),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("export_csv_button")
                ) {
                    Icon(Icons.Rounded.FileDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("CSV")
                }
            }
        }

        if (state.isTreasurer && !state.showQrisAuditLog) {
            val latestReport = state.latestSharedReport
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = onSharePublicReportClick,
                    enabled = !state.isMutating,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("share_public_report_button")
                ) {
                    Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Bagikan Laporan Publik")
                }
                if (latestReport != null) {
                    androidx.compose.material3.OutlinedButton(
                        onClick = { onOpenExistingSharedReport(latestReport) },
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("open_latest_shared_report_button")
                    ) {
                        Icon(Icons.Rounded.Public, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(if (latestReport.active) "Link Aktif" else "Nonaktif")
                    }
                }
            }
        }

        if (!state.showQrisAuditLog) {
            // Type Filter Chips
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(HistoryFilter.entries) { filter ->
                    FilterChip(
                        selected = state.historyFilter == filter,
                        onClick = { onSelectFilter(filter) },
                        label = { Text(filter.label) },
                        modifier = Modifier.testTag("history_filter_${filter.name.lowercase()}")
                    )
                }
            }

            // Period Filter Chips
            if (state.workspace.periods.isNotEmpty()) {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    item {
                        FilterChip(
                            selected = state.historyPeriodFilterId == null,
                            onClick = { onSelectPeriodFilter(null) },
                            label = { Text("Semua Periode") },
                            modifier = Modifier.testTag("history_period_filter_all")
                        )
                    }
                    items(state.workspace.periods, key = { it.id }) { period ->
                        FilterChip(
                            selected = state.historyPeriodFilterId == period.id,
                            onClick = { onSelectPeriodFilter(period.id) },
                            label = { Text(period.title) },
                            modifier = Modifier.testTag("history_period_filter_${period.id}")
                        )
                    }
                }
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        shape = MaterialTheme.shapes.medium,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("history_audit_summary_card")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            AuditStatColumn(
                                label = "Masuk",
                                amount = auditSummary.totalIncome,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.weight(1f)
                            )
                            AuditStatColumn(
                                label = "Keluar",
                                amount = auditSummary.totalExpense,
                                color = RoseUnpaid,
                                modifier = Modifier.weight(1f)
                            )
                            AuditStatColumn(
                                label = "Selisih (${auditSummary.transactionCount})",
                                amount = auditSummary.netFlow,
                                color = if (auditSummary.netFlow >= 0L) MaterialTheme.colorScheme.primary else RoseUnpaid,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                if (transactions.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Rounded.ReceiptLong,
                            title = "Riwayat Transaksi Kosong",
                            subtitle = "Belum ada pemasukan atau pengeluaran yang tercatat pada filter ini."
                        )
                    }
                } else {
                    items(transactions, key = { it.id }) { item ->
                        LedgerHistoryCard(
                            item = item,
                            onClick = { selectedTransaction = item }
                        )
                    }
                }
            }
        } else {
            // QRIS Verification Audit Log
            val qrisLogs = state.qrisAuditLog
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (qrisLogs.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Rounded.QrCode2,
                            title = "Log Verifikasi QRIS Kosong",
                            subtitle = "Pengajuan bukti transfer QRIS yang menunggu, disetujui, atau ditolak akan tercatat di sini."
                        )
                    }
                } else {
                    items(qrisLogs, key = { it.id }) { sub ->
                        val periodTitle = state.workspace.periods.firstOrNull { it.id == sub.periodId }?.title ?: "Periode Kas"
                        QrisAuditLogCard(submission = sub, periodTitle = periodTitle)
                    }
                }
            }
        }
    }

    val activeDetail = selectedTransaction
    if (activeDetail != null) {
        TransactionAuditDetailDialog(
            item = activeDetail,
            onDismiss = { selectedTransaction = null }
        )
    }
}

@Composable
private fun AuditStatColumn(
    label: String,
    amount: Long,
    color: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = ExportUtils.formatRupiah(amount),
            style = TabularMoneyStyle.copy(fontSize = 13.sp, color = color),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun LedgerHistoryCard(
    item: LedgerTransactionItem,
    onClick: () -> Unit
) {
    val isExpense = item.type == LedgerItemType.EXPENSE
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)),
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .clickable(onClick = onClick)
            .testTag("ledger_item_${item.id}")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    color = when (item.type) {
                        LedgerItemType.INCOME_QRIS -> TealQrisContainer
                        LedgerItemType.INCOME_CASH, LedgerItemType.INCOME_OTHER -> CashGreenContainer
                        LedgerItemType.EXPENSE -> RoseUnpaidContainer
                    },
                    shape = CircleShape,
                    modifier = Modifier.size(42.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = when (item.type) {
                                LedgerItemType.INCOME_QRIS -> Icons.Rounded.QrCode2
                                LedgerItemType.INCOME_CASH, LedgerItemType.INCOME_OTHER -> Icons.Rounded.Payments
                                LedgerItemType.EXPENSE -> Icons.Rounded.ShoppingBag
                            },
                            contentDescription = null,
                            tint = when (item.type) {
                                LedgerItemType.INCOME_QRIS -> TealQris
                                LedgerItemType.INCOME_CASH, LedgerItemType.INCOME_OTHER -> CashGreen
                                LedgerItemType.EXPENSE -> RoseUnpaid
                            },
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.title,
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${item.subtitle} • ${item.periodTitle}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = item.dateLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Text(
                    text = (if (isExpense) "-" else "+") + ExportUtils.formatRupiah(item.amount),
                    style = TabularMoneyStyle.copy(
                        fontSize = 15.sp,
                        color = if (isExpense) RoseUnpaid else MaterialTheme.colorScheme.primary
                    )
                )
            }

            if (!item.receiptImageBase64.isNullOrBlank()) {
                Base64ImagePreview(
                    base64 = item.receiptImageBase64,
                    contentDescription = stringResource(R.string.cd_receipt_image),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(130.dp)
                )
            }
        }
    }
}

@Composable
private fun QrisAuditLogCard(
    submission: QrisSubmission,
    periodTitle: String
) {
    val (bg, fg) = when (submission.submissionStatus) {
        SubmissionStatus.APPROVED -> EmeraldMintContainer to EmeraldOnMintContainer
        SubmissionStatus.PENDING -> AmberPendingContainer to AmberOnPendingContainer
        SubmissionStatus.REJECTED -> RoseUnpaidContainer to RoseOnUnpaidContainer
    }
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("qris_audit_item_${submission.id}")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = submission.memberName,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "$periodTitle • ${ExportUtils.formatRupiah(submission.amount)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                StatusPillBadge(
                    text = submission.submissionStatus.label,
                    containerColor = bg,
                    contentColor = fg
                )
            }

            if (!submission.note.isNullOrBlank()) {
                Text(
                    text = "Catatan anggota: \"${submission.note}\"",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (!submission.rejectionReason.isNullOrBlank()) {
                Surface(
                    color = RoseUnpaidContainer.copy(alpha = 0.7f),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Alasan penolakan: ${submission.rejectionReason}",
                        style = MaterialTheme.typography.bodySmall,
                        color = RoseOnUnpaidContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                    )
                }
            }

            if (submission.proofImageBase64.isNotBlank()) {
                Base64ImagePreview(
                    base64 = submission.proofImageBase64,
                    contentDescription = stringResource(R.string.cd_proof_image),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(120.dp)
                )
            }
        }
    }
}

@Composable
private fun TransactionAuditDetailDialog(
    item: LedgerTransactionItem,
    onDismiss: () -> Unit
) {
    val isExpense = item.type == LedgerItemType.EXPENSE
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Detail Audit Transaksi") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = (if (isExpense) "-" else "+") + ExportUtils.formatRupiah(item.amount),
                    style = TabularMoneyStyle.copy(
                        fontSize = 24.sp,
                        color = if (isExpense) RoseUnpaid else MaterialTheme.colorScheme.primary
                    )
                )
                HorizontalDivider()
                AuditDetailRow("Keterangan", item.title)
                AuditDetailRow("Jenis", if (isExpense) "Pengeluaran Kas" else "Pemasukan Terverifikasi")
                AuditDetailRow("Metode / Kategori", item.subtitle)
                AuditDetailRow("Periode", item.periodTitle)
                AuditDetailRow("Tanggal", item.dateLabel)
                AuditDetailRow("ID Referensi", item.id)
                if (!item.detailNote.isNullOrBlank()) {
                    AuditDetailRow("Rincian Audit", item.detailNote)
                }
                if (!item.receiptImageBase64.isNullOrBlank()) {
                    Text("Lampiran Nota:", style = MaterialTheme.typography.labelLarge)
                    Base64ImagePreview(
                        base64 = item.receiptImageBase64,
                        contentDescription = stringResource(R.string.cd_receipt_image),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(180.dp)
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Tutup") }
        }
    )
}

@Composable
private fun AuditDetailRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(0.42f)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.weight(0.58f)
        )
    }
}
