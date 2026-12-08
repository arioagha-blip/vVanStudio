package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FactCheck
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Receipt
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.AppMode
import com.example.data.model.ClassMember
import com.example.data.model.KasPeriod
import com.example.data.model.PaymentConfirmation
import com.example.data.model.PeriodStatus
import com.example.data.model.QrisSubmission
import com.example.ui.components.Base64ImagePreview
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.PeriodTypeBadge
import com.example.ui.components.StatusPillBadge
import com.example.ui.theme.EmeraldMintContainer
import com.example.ui.theme.EmeraldOnMintContainer
import com.example.ui.theme.TabularMoneyStyle
import com.example.ui.viewmodel.KasUiState
import com.example.util.ExportUtils
import com.example.util.ImageUtils
import kotlinx.coroutines.launch

enum class TreasurerSection(val label: String) {
    VERIFY_QRIS("Konfirmasi Masuk"),
    SETTINGS("Pengaturan QRIS"),
    PERIODS_MEMBERS("Periode & Anggota"),
    EXPENSES("Catat Pengeluaran")
}

@Composable
fun TreasurerPanelTab(
    state: KasUiState,
    initialSection: TreasurerSection = TreasurerSection.VERIFY_QRIS,
    onToggleDemoRole: () -> Unit,
    onApproveQris: (QrisSubmission) -> Unit,
    onRejectQrisClick: (QrisSubmission) -> Unit,
    onVerifyConfirmation: (PaymentConfirmation) -> Unit = {},
    onRejectConfirmationClick: (PaymentConfirmation) -> Unit = {},
    onSaveSettings: (className: String, merchantName: String, defaultFee: Long, qrisBase64: String?) -> Unit,
    onToggleMonitorEnabled: (Boolean) -> Unit = {},
    onUpdateWebMonitorUrl: (String) -> Unit = {},
    onOpenCreatePeriod: () -> Unit,
    onTogglePeriodStatus: (KasPeriod) -> Unit,
    onOpenAddMember: () -> Unit,
    onOpenEditMember: (ClassMember) -> Unit,
    onDeleteMember: (ClassMember) -> Unit,
    onOpenReminderSheet: () -> Unit = {},
    onRecordExpense: (periodId: String, title: String, category: String, amount: Long, dateLabel: String, receiptBase64: String?) -> Unit,
    onNotify: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var activeSection by remember(initialSection) { mutableStateOf(initialSection) }

    if (!state.isTreasurer) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .padding(20.dp),
            contentAlignment = Alignment.Center
        ) {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = MaterialTheme.shapes.large,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Lock,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(44.dp)
                    )
                    Text(
                        text = "Panel Khusus Bendahara",
                        style = MaterialTheme.typography.titleLarge
                    )
                    Text(
                        text = if (state.appMode == AppMode.DEMO_LOCAL) {
                            "Anda sedang melihat tampilan Anggota Kelas. Aktifkan simulasi Mode Bendahara untuk menyetujui QRIS, mencatat tunai, dan mengatur kas."
                        } else {
                            "Anda masuk sebagai Anggota Kelas. Hanya akun Bendahara pembuat kelas yang dapat mengubah status lunas, saldo, pengeluaran, dan gambar QRIS."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (state.appMode == AppMode.DEMO_LOCAL) {
                        Button(
                            onClick = onToggleDemoRole,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("switch_to_demo_treasurer_button")
                        ) {
                            Icon(Icons.Rounded.AdminPanelSettings, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("Masuk Mode Bendahara (Demo)")
                        }
                    }
                }
            }
        }
        return
    }

    Column(modifier = modifier.fillMaxSize()) {
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(TreasurerSection.entries) { section ->
                val label = if (section == TreasurerSection.VERIFY_QRIS) {
                    "${section.label} (${state.totalPendingVerificationCount})"
                } else {
                    section.label
                }
                FilterChip(
                    selected = activeSection == section,
                    onClick = { activeSection = section },
                    label = { Text(label) },
                    modifier = Modifier.testTag("treasurer_section_${section.name.lowercase()}")
                )
            }
        }

        when (activeSection) {
            TreasurerSection.VERIFY_QRIS -> VerifyQrisQueueSection(
                submissions = state.pendingSubmissions,
                confirmations = state.pendingConfirmations,
                periods = state.workspace.periods,
                isMutating = state.isMutating,
                onApprove = onApproveQris,
                onReject = onRejectQrisClick,
                onVerifyConfirmation = onVerifyConfirmation,
                onRejectConfirmation = onRejectConfirmationClick
            )
            TreasurerSection.SETTINGS -> QrisSettingsSection(
                state = state,
                onSaveSettings = onSaveSettings,
                onToggleMonitorEnabled = onToggleMonitorEnabled,
                onUpdateWebMonitorUrl = onUpdateWebMonitorUrl,
                onCopyCode = { code ->
                    ExportUtils.copyToClipboard(context, "Kode Kelas", code)
                    onNotify("Kode kelas $code disalin!")
                },
                onNotify = onNotify
            )
            TreasurerSection.PERIODS_MEMBERS -> PeriodsAndMembersSection(
                state = state,
                onOpenCreatePeriod = onOpenCreatePeriod,
                onTogglePeriodStatus = onTogglePeriodStatus,
                onOpenAddMember = onOpenAddMember,
                onOpenEditMember = onOpenEditMember,
                onDeleteMember = onDeleteMember,
                onOpenReminderSheet = onOpenReminderSheet
            )
            TreasurerSection.EXPENSES -> ExpenseEntrySection(
                state = state,
                onRecordExpense = onRecordExpense,
                onNotify = onNotify
            )
        }
    }
}

@Composable
private fun VerifyQrisQueueSection(
    submissions: List<QrisSubmission>,
    confirmations: List<PaymentConfirmation>,
    periods: List<KasPeriod>,
    isMutating: Boolean,
    onApprove: (QrisSubmission) -> Unit,
    onReject: (QrisSubmission) -> Unit,
    onVerifyConfirmation: (PaymentConfirmation) -> Unit,
    onRejectConfirmation: (PaymentConfirmation) -> Unit
) {
    val periodTitles = periods.associate { it.id to it.title }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (submissions.isEmpty() && confirmations.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Rounded.FactCheck,
                    title = "Antrean Verifikasi Kosong",
                    subtitle = "Semua bukti transfer QRIS & konfirmasi laporan publik sudah diperiksa."
                )
            }
        } else {
            if (confirmations.isNotEmpty()) {
                item {
                    Text(
                        text = "Konfirmasi dari Laporan Publik (${confirmations.size})",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                items(confirmations, key = { "conf_${it.id}" }) { conf ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        shape = MaterialTheme.shapes.medium,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("payment_confirmation_card_${conf.id}")
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    StatusPillBadge(
                                        text = "Laporan Publik QRIS",
                                        containerColor = EmeraldMintContainer,
                                        contentColor = EmeraldOnMintContainer
                                    )
                                    Text(conf.memberName, style = MaterialTheme.typography.titleMedium)
                                    val targetLabel = conf.periodTitle?.takeIf { it.isNotBlank() }
                                        ?: periodTitles[conf.periodId]
                                        ?: "Pembayaran Kas"
                                    Text(
                                        text = targetLabel,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    text = ExportUtils.formatRupiah(conf.amount),
                                    style = TabularMoneyStyle.copy(
                                        fontSize = 16.sp,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                )
                            }

                            if (!conf.note.isNullOrBlank()) {
                                Text(
                                    text = "Catatan: ${conf.note}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            if (!conf.proofImageBase64.isNullOrBlank()) {
                                Base64ImagePreview(
                                    base64 = conf.proofImageBase64,
                                    contentDescription = stringResource(R.string.cd_proof_image),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(170.dp)
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                OutlinedButton(
                                    onClick = { onRejectConfirmation(conf) },
                                    enabled = !isMutating,
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("reject_confirmation_btn_${conf.id}")
                                ) {
                                    Icon(Icons.Rounded.Close, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Tolak")
                                }
                                Button(
                                    onClick = { onVerifyConfirmation(conf) },
                                    enabled = !isMutating,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("verify_confirmation_btn_${conf.id}")
                                ) {
                                    Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Terima")
                                }
                            }
                        }
                    }
                }
            }

            if (submissions.isNotEmpty()) {
                item {
                    Text(
                        text = "Bukti QRIS Anggota (${submissions.size})",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            items(submissions, key = { it.id }) { sub ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = MaterialTheme.shapes.medium,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("qris_submission_card_${sub.id}")
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(sub.memberName, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    text = periodTitles[sub.periodId] ?: "Periode Kas",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = ExportUtils.formatRupiah(sub.amount),
                                style = TabularMoneyStyle.copy(
                                    fontSize = 16.sp,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            )
                        }

                        if (!sub.note.isNullOrBlank()) {
                            Text(
                                text = "Catatan: ${sub.note}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Base64ImagePreview(
                            base64 = sub.proofImageBase64,
                            contentDescription = stringResource(R.string.cd_proof_image),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(170.dp)
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = { onReject(sub) },
                                enabled = !isMutating,
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("reject_qris_btn_${sub.id}")
                            ) {
                                Icon(Icons.Rounded.Close, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Tolak")
                            }
                            Button(
                                onClick = { onApprove(sub) },
                                enabled = !isMutating,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("approve_qris_btn_${sub.id}")
                            ) {
                                Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Setujui")
                            }
                        }
                    }
                }
            }
            }
        }
    }
}

@Composable
private fun QrisSettingsSection(
    state: KasUiState,
    onSaveSettings: (className: String, merchantName: String, defaultFee: Long, qrisBase64: String?) -> Unit,
    onToggleMonitorEnabled: (Boolean) -> Unit,
    onUpdateWebMonitorUrl: (String) -> Unit,
    onCopyCode: (String) -> Unit,
    onNotify: (String) -> Unit
) {
    val room = state.workspace.classRoom ?: return
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var className by remember(room.id, room.name) { mutableStateOf(room.name) }
    var merchantName by remember(room.id, room.merchantName) { mutableStateOf(room.merchantName) }
    var feeText by remember(room.id, room.defaultFee) { mutableStateOf(room.defaultFee.toString()) }
    var qrisBase64 by remember(room.id, room.qrisImageBase64) { mutableStateOf(room.qrisImageBase64) }
    var webUrlInput by remember(state.webMonitorBaseUrl) { mutableStateOf(state.webMonitorBaseUrl) }

    val qrisPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                ImageUtils.uriToCompressedBase64(context, uri)
                    .onSuccess { qrisBase64 = it }
                    .onFailure { onNotify(it.localizedMessage ?: "Gagal memuat gambar QRIS.") }
            }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = MaterialTheme.shapes.medium,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("QRIS Resmi (Galeri HP)", style = MaterialTheme.typography.titleMedium)
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shape = MaterialTheme.shapes.extraSmall
                        ) {
                            TextButton(
                                onClick = { onCopyCode(room.classCode) },
                                modifier = Modifier.testTag("settings_copy_code_button")
                            ) {
                                Text("Kode: ${room.classCode}")
                                Spacer(Modifier.width(4.dp))
                                Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                            }
                        }
                    }

                    if (!qrisBase64.isNullOrBlank()) {
                        Base64ImagePreview(
                            base64 = qrisBase64,
                            contentDescription = stringResource(R.string.cd_qris_image),
                            modifier = Modifier.size(210.dp)
                        )
                    } else {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                            shape = MaterialTheme.shapes.medium,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("empty_qris_upload_card")
                        ) {
                            Column(
                                modifier = Modifier.padding(20.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AddPhotoAlternate,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(36.dp)
                                )
                                Text(
                                    text = "Belum Ada Gambar QRIS",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Unggah gambar QRIS milik Bendahara dari galeri HP agar anggota bisa memindai dan membayar via Link Monitor.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = {
                                qrisPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("upload_qris_image_button")
                        ) {
                            Icon(Icons.Rounded.QrCode2, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (qrisBase64.isNullOrBlank()) "Unggah QRIS dari Galeri" else "Ganti QRIS")
                        }
                        if (qrisBase64 != null) {
                            TextButton(
                                onClick = { qrisBase64 = null },
                                modifier = Modifier.height(48.dp)
                            ) {
                                Text("Hapus")
                            }
                        }
                    }

                    // Shareable Member Web Monitor Link & Access Control Box
                    val webMonitorLink = ExportUtils.buildWebMonitorLink(
                        baseUrl = state.webMonitorBaseUrl,
                        classCode = room.classCode,
                        themeId = state.dashboardTheme.id
                    )
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Akses Web Monitor Tanpa Login",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = if (room.monitorEnabled) {
                                            "Aktif — anggota bisa pantau & bayar QRIS dari browser."
                                        } else {
                                            "Dijeda — link web tidak dapat dibuka sementara."
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Switch(
                                    checked = room.monitorEnabled,
                                    onCheckedChange = onToggleMonitorEnabled,
                                    enabled = !state.isMutating,
                                    modifier = Modifier.testTag("toggle_web_monitor_switch")
                                )
                            }

                            Text(
                                text = webMonitorLink,
                                style = TabularMoneyStyle.copy(
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedTextField(
                                    value = webUrlInput,
                                    onValueChange = { webUrlInput = it.take(160) },
                                    label = { Text("URL Host Web") },
                                    singleLine = true,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("settings_web_monitor_url_input")
                                )
                                OutlinedButton(
                                    onClick = { onUpdateWebMonitorUrl(webUrlInput) },
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("settings_save_web_url_button")
                                ) {
                                    Text("Simpan URL")
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        ExportUtils.copyToClipboard(context, "Link Web Monitor KasKU", webMonitorLink)
                                        onNotify("Link Web Monitor disalin!")
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(44.dp)
                                        .testTag("settings_copy_monitor_link_button")
                                ) {
                                    Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Salin Link Web")
                                }
                                OutlinedButton(
                                    onClick = {
                                        val invite = ExportUtils.buildMemberMonitorInviteMessage(
                                            className = room.name,
                                            classCode = room.classCode,
                                            webBaseUrl = state.webMonitorBaseUrl,
                                            themeId = state.dashboardTheme.id
                                        )
                                        ExportUtils.shareText(
                                            context = context,
                                            subject = "Link Web Monitor KasKU — ${room.name}",
                                            text = invite,
                                            chooserTitle = "Bagikan Link Web Monitor"
                                        )
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(44.dp)
                                        .testTag("settings_share_monitor_link_button")
                                ) {
                                    Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Bagikan")
                                }
                            }
                        }
                    }

                    OutlinedTextField(
                        value = className,
                        onValueChange = { className = it.take(80) },
                        label = { Text("Nama Kelas") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = merchantName,
                        onValueChange = { merchantName = it.take(80) },
                        label = { Text("Nama Penerima / Merchant QRIS") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = feeText,
                        onValueChange = { feeText = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Nominal Iuran Standar (Rp)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    val parsedFee = feeText.toLongOrNull() ?: 0L
                    Button(
                        onClick = { onSaveSettings(className, merchantName, parsedFee, qrisBase64) },
                        enabled = !state.isMutating && className.trim().length >= 2 && merchantName.isNotBlank() && parsedFee > 0L,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("save_qris_settings_button")
                    ) {
                        Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Simpan Pengaturan Kas")
                    }
                }
            }
        }
    }
}

@Composable
private fun PeriodsAndMembersSection(
    state: KasUiState,
    onOpenCreatePeriod: () -> Unit,
    onTogglePeriodStatus: (KasPeriod) -> Unit,
    onOpenAddMember: () -> Unit,
    onOpenEditMember: (ClassMember) -> Unit,
    onDeleteMember: (ClassMember) -> Unit,
    onOpenReminderSheet: () -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Daftar Periode Kas", style = MaterialTheme.typography.titleMedium)
                Button(
                    onClick = onOpenCreatePeriod,
                    modifier = Modifier.height(48.dp).testTag("panel_add_period_button")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Periode")
                }
            }
        }

        items(state.workspace.periods, key = { "per_${it.id}" }) { period ->
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = MaterialTheme.shapes.small,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(period.title, style = MaterialTheme.typography.titleSmall)
                            PeriodTypeBadge(type = period.periodType)
                        }
                        Text(
                            text = "${ExportUtils.formatRupiah(period.targetAmount)} • ${period.dueDateLabel}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    TextButton(onClick = { onTogglePeriodStatus(period) }) {
                        Text(if (period.periodStatus == PeriodStatus.ACTIVE) "Arsipkan" else "Aktifkan")
                    }
                }
            }
        }

        if (state.workspace.members.isNotEmpty()) {
            item {
                OutlinedButton(
                    onClick = onOpenReminderSheet,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("panel_send_reminder_button")
                ) {
                    Icon(Icons.Rounded.NotificationsActive, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Kirim Pengingat Email & Notifikasi")
                }
            }
        }

        item {
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Daftar Anggota (${state.workspace.members.size})", style = MaterialTheme.typography.titleMedium)
                Button(
                    onClick = onOpenAddMember,
                    modifier = Modifier.height(48.dp).testTag("panel_add_member_button")
                ) {
                    Icon(Icons.Rounded.PersonAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Anggota")
                }
            }
        }

        items(state.workspace.members, key = { "mem_${it.id}" }) { member ->
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = MaterialTheme.shapes.small,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 14.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(member.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                        val metaLine = listOfNotNull(
                            member.studentNumber.takeIf { it.isNotBlank() }?.let { "No. Absen / NIM: $it" },
                            member.email.takeIf { it.isNotBlank() }
                        ).joinToString(" • ")
                        if (metaLine.isNotBlank()) {
                            Text(
                                text = metaLine,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    IconButton(onClick = { onOpenEditMember(member) }) {
                        Icon(Icons.Rounded.Edit, contentDescription = "Edit anggota")
                    }
                    IconButton(onClick = { onDeleteMember(member) }) {
                        Icon(
                            Icons.Rounded.Delete,
                            contentDescription = "Hapus anggota",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ExpenseEntrySection(
    state: KasUiState,
    onRecordExpense: (periodId: String, title: String, category: String, amount: Long, dateLabel: String, receiptBase64: String?) -> Unit,
    onNotify: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val categories = listOf("Perlengkapan Kelas", "Akademik", "Acara & Transport", "Konsumsi", "Lainnya")

    var title by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf(categories.first()) }
    var amountText by remember { mutableStateOf("") }
    var dateLabel by remember { mutableStateOf(ExportUtils.todayDateLabel()) }
    var receiptBase64 by remember { mutableStateOf<String?>(null) }

    val receiptPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                ImageUtils.uriToCompressedBase64(context, uri)
                    .onSuccess { receiptBase64 = it }
                    .onFailure { onNotify(it.localizedMessage ?: "Gagal memuat foto nota.") }
            }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = MaterialTheme.shapes.medium,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("Catat Pengeluaran Kas", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Pengeluaran langsung mengurangi Saldo Kas Bersih dan tampil di tab Riwayat publik.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it.take(80) },
                        label = { Text("Keperluan Pengeluaran") },
                        placeholder = { Text("mis. Beli spidol & penghapus papan") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("expense_title_input")
                    )

                    Text("Kategori", style = MaterialTheme.typography.labelLarge)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(categories) { cat ->
                            FilterChip(
                                selected = selectedCategory == cat,
                                onClick = { selectedCategory = cat },
                                label = { Text(cat) }
                            )
                        }
                    }

                    OutlinedTextField(
                        value = amountText,
                        onValueChange = { amountText = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Nominal Pengeluaran (Rp)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("expense_amount_input")
                    )

                    OutlinedTextField(
                        value = dateLabel,
                        onValueChange = { dateLabel = it.take(40) },
                        label = { Text("Tanggal Pengeluaran") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedButton(
                        onClick = {
                            receiptPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("pick_expense_receipt_button")
                    ) {
                        Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(if (receiptBase64 == null) "Lampirkan Foto Nota (Opsional)" else "Ganti Foto Nota")
                    }

                    if (receiptBase64 != null) {
                        Base64ImagePreview(
                            base64 = receiptBase64,
                            contentDescription = stringResource(R.string.cd_receipt_image),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(150.dp)
                        )
                    }

                    val parsedAmount = amountText.toLongOrNull() ?: 0L
                    val periodId = state.activePeriod?.id ?: state.workspace.periods.firstOrNull()?.id ?: "general"

                    Button(
                        onClick = {
                            onRecordExpense(
                                periodId,
                                title,
                                selectedCategory,
                                parsedAmount,
                                dateLabel,
                                receiptBase64
                            )
                            title = ""
                            amountText = ""
                            receiptBase64 = null
                        },
                        enabled = !state.isMutating && title.trim().length >= 2 && parsedAmount > 0L,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("submit_expense_button")
                    ) {
                        Icon(Icons.Rounded.Receipt, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Simpan Pengeluaran")
                    }
                }
            }
        }
    }
}
