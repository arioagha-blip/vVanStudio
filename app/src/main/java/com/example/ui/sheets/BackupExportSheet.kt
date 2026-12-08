package com.example.ui.sheets

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.KasBackupSnapshot
import com.example.ui.components.GlassCard
import com.example.ui.components.SoftGlassBackdrop
import com.example.ui.theme.CashGreen
import com.example.ui.theme.CashGreenContainer
import com.example.ui.theme.IndigoEvent
import com.example.ui.theme.IndigoEventContainer
import com.example.ui.theme.RoseUnpaid
import com.example.ui.theme.RoseUnpaidContainer
import com.example.ui.theme.TealQris
import com.example.ui.theme.TealQrisContainer
import com.example.ui.viewmodel.KasUiState
import com.example.util.BackupUtils
import com.example.util.ExportUtils

/**
 * Page 5 — Backup & Export
 * Real client-side PDF (.pdf), Excel (.xlsx), Backup (.kasbackup), and Import & Restore Data.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BackupExportSheet(
    state: KasUiState,
    onRestoreSnapshot: (KasBackupSnapshot) -> Unit,
    onNotify: (String) -> Unit,
    onDismiss: () -> Unit
) {
    BackHandler(onBack = onDismiss)
    val context = LocalContext.current
    val classRoom = state.workspace.classRoom
    val className = classRoom?.name ?: "KasKU Kelas"
    val treasurerName = classRoom?.treasurerName ?: state.currentUserName ?: "Bendahara"

    var pendingRestore by remember { mutableStateOf<KasBackupSnapshot?>(null) }

    val restorePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        runCatching {
            val raw = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                ?: error("File tidak dapat dibaca.")
            BackupUtils.fromJson(raw).getOrThrow()
        }.onSuccess { snapshot ->
            pendingRestore = snapshot
        }.onFailure { err ->
            onNotify(err.localizedMessage ?: "File backup tidak valid.")
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        SoftGlassBackdrop(modifier = Modifier.fillMaxSize()) {
            Scaffold(
                containerColor = Color.Transparent,
                topBar = {
                    TopAppBar(
                        colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
                        navigationIcon = {
                            IconButton(onClick = onDismiss) {
                                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Kembali")
                            }
                        },
                        title = {
                            Column {
                                Text(
                                    text = "Backup & Ekspor Data",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "$className • ${state.allLedgerTransactions.size} transaksi",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    )
                }
            ) { innerPadding ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    ExportActionGlassCard(
                        title = "Export Laporan PDF (.pdf)",
                        subtitle = "Dokumen laporan rapi A4 lengkap dengan ringkasan saldo, mutasi kas, dan status iuran siswa.",
                        buttonText = "Buat & Bagikan PDF",
                        icon = Icons.Rounded.PictureAsPdf,
                        iconTint = RoseUnpaid,
                        iconBg = RoseUnpaidContainer,
                        onClick = {
                            ExportUtils.exportLedgerPdfAndShare(
                                context = context,
                                className = className,
                                treasurerName = treasurerName,
                                summary = state.summary,
                                items = state.allLedgerTransactions,
                                memberRows = state.crossPeriodMatrix
                            ).onSuccess(onNotify)
                                .onFailure { onNotify(it.localizedMessage ?: "Gagal membuat PDF.") }
                        },
                        testTag = "export_pdf_action_card"
                    )

                    ExportActionGlassCard(
                        title = "Export Laporan Excel (.xlsx)",
                        subtitle = "Spreadsheet multi-sheet (.xlsx) siap buka di Microsoft Excel, LibreOffice, & Google Sheets.",
                        buttonText = "Buat & Bagikan Excel (.xlsx)",
                        icon = Icons.Rounded.TableChart,
                        iconTint = CashGreen,
                        iconBg = CashGreenContainer,
                        onClick = {
                            ExportUtils.exportLedgerXlsxAndShare(
                                context = context,
                                className = className,
                                summary = state.summary,
                                items = state.allLedgerTransactions,
                                memberRows = state.crossPeriodMatrix
                            ).onSuccess(onNotify)
                                .onFailure { onNotify(it.localizedMessage ?: "Gagal membuat file Excel.") }
                        },
                        testTag = "export_xlsx_action_card"
                    )

                    ExportActionGlassCard(
                        title = "Buat File Backup (.kasbackup)",
                        subtitle = "Cadangkan seluruh data siswa, tagihan iuran, pembayaran, pemasukan & pengeluaran dalam 1 file.",
                        buttonText = "Unduh / Bagikan Backup",
                        icon = Icons.Rounded.Backup,
                        iconTint = TealQris,
                        iconBg = TealQrisContainer,
                        onClick = {
                            BackupUtils.exportBackupAndShare(context, state.workspace)
                                .onSuccess(onNotify)
                                .onFailure { onNotify(it.localizedMessage ?: "Gagal membuat file backup.") }
                        },
                        testTag = "export_backup_action_card"
                    )

                    ExportActionGlassCard(
                        title = "Import & Restore Data",
                        subtitle = "Pulihkan data kelas dari file .kasbackup atau .json hasil cadangan sebelumnya.",
                        buttonText = "Pilih File Backup (.kasbackup)",
                        icon = Icons.Rounded.Restore,
                        iconTint = IndigoEvent,
                        iconBg = IndigoEventContainer,
                        isPrimaryButton = false,
                        enabled = state.isTreasurer && !state.isMutating,
                        onClick = {
                            restorePicker.launch(arrayOf("application/json", "text/plain", "*/*"))
                        },
                        testTag = "import_restore_action_card"
                    )

                    val preview = pendingRestore
                    if (preview != null) {
                        GlassCard {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(Icons.Rounded.Description, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                    Text(
                                        text = "Pratinjau Backup: ${preview.className}",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Text(
                                    text = "${preview.members.size} siswa • ${preview.periods.size} tagihan • ${preview.incomes.size} pemasukan • ${preview.expenses.size} pengeluaran",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = { pendingRestore = null },
                                        modifier = Modifier.weight(1f).height(46.dp)
                                    ) {
                                        Text("Batal")
                                    }
                                    Button(
                                        onClick = {
                                            onRestoreSnapshot(preview)
                                            pendingRestore = null
                                        },
                                        enabled = !state.isMutating,
                                        modifier = Modifier.weight(1f).height(46.dp)
                                    ) {
                                        Text("Pulihkan Sekarang")
                                    }
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(18.dp))
                }
            }
        }
    }
}

@Composable
private fun ExportActionGlassCard(
    title: String,
    subtitle: String,
    buttonText: String,
    icon: ImageVector,
    iconTint: Color,
    iconBg: Color,
    onClick: () -> Unit,
    testTag: String,
    isPrimaryButton: Boolean = true,
    enabled: Boolean = true
) {
    GlassCard(modifier = Modifier.fillMaxWidth().testTag(testTag)) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    color = iconBg,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.size(46.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(24.dp))
                    }
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            if (isPrimaryButton) {
                Button(
                    onClick = onClick,
                    enabled = enabled,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Text(buttonText, fontWeight = FontWeight.SemiBold)
                }
            } else {
                OutlinedButton(
                    onClick = onClick,
                    enabled = enabled,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Text(buttonText, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}
