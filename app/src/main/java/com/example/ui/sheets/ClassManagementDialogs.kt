package com.example.ui.sheets

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.ClassMember
import com.example.data.model.MemberPayment
import com.example.data.model.PaymentConfirmation
import com.example.data.model.PeriodType
import com.example.data.model.QrisSubmission
import com.example.data.model.SharedReport
import com.example.ui.components.Base64ImagePreview
import com.example.ui.theme.TabularMoneyStyle
import com.example.util.ExportUtils
import com.example.util.ImageUtils
import kotlinx.coroutines.launch

@Composable
fun CreateLiveClassDialog(
    defaultTreasurerName: String,
    isMutating: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (
        className: String,
        treasurerName: String,
        merchantName: String,
        defaultFee: Long,
        rawMembers: String,
        qrisImageBase64: String?
    ) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var className by remember { mutableStateOf("") }
    var treasurerName by remember { mutableStateOf(defaultTreasurerName) }
    var merchantName by remember { mutableStateOf("") }
    var feeText by remember { mutableStateOf("10000") }
    var membersText by remember { mutableStateOf("Ahmad Fauzan\nAlya Kartika\nBagas Pratama\nCitra Lestari") }
    var qrisImageBase64 by remember { mutableStateOf<String?>(null) }
    var qrisError by remember { mutableStateOf<String?>(null) }

    val qrisPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                ImageUtils.uriToCompressedBase64(context, uri)
                    .onSuccess {
                        qrisImageBase64 = it
                        qrisError = null
                    }
                    .onFailure {
                        qrisError = it.localizedMessage ?: "Gagal memuat gambar QRIS dari galeri."
                    }
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Buat Ruang KasKU Baru") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    "Akun Google Anda otomatis ditetapkan sebagai Bendahara pengelola kelas ini.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = className,
                    onValueChange = { className = it.take(80) },
                    label = { Text("Nama Kelas (mis. XII IPA 2)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("create_class_name_input")
                )
                OutlinedTextField(
                    value = treasurerName,
                    onValueChange = { treasurerName = it.take(60) },
                    label = { Text("Nama Bendahara") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = merchantName,
                    onValueChange = { merchantName = it.take(80) },
                    label = { Text("Nama Penerima / Merchant QRIS") },
                    placeholder = { Text("Kas XII IPA 2") },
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

                // Gallery QRIS Picker
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    shape = MaterialTheme.shapes.small,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.QrCode2,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Gambar QRIS Resmi (Dari Galeri HP)",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        if (qrisImageBase64 != null) {
                            Base64ImagePreview(
                                base64 = qrisImageBase64,
                                contentDescription = stringResource(R.string.cd_qris_image),
                                modifier = Modifier.size(140.dp)
                            )
                        } else {
                            Text(
                                text = "Pilih gambar QRIS Anda dari galeri HP agar anggota bisa langsung scan atau unduh (dapat juga diunggah nanti di Panel Bendahara).",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (!qrisError.isNullOrBlank()) {
                            Text(
                                text = qrisError ?: "",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    qrisPicker.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(44.dp)
                                    .testTag("create_class_pick_qris_button")
                            ) {
                                Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(if (qrisImageBase64 == null) "Pilih QRIS Galeri" else "Ganti QRIS")
                            }
                            if (qrisImageBase64 != null) {
                                TextButton(onClick = { qrisImageBase64 = null }) {
                                    Text("Hapus")
                                }
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = membersText,
                    onValueChange = { membersText = it },
                    label = { Text("Daftar Anggota Awal (pisahkan baris)") },
                    minLines = 3,
                    maxLines = 5,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            val fee = feeText.toLongOrNull() ?: 0L
            Button(
                onClick = {
                    onConfirm(
                        className,
                        treasurerName,
                        merchantName.ifBlank { "Kas $className" },
                        fee,
                        membersText,
                        qrisImageBase64
                    )
                },
                enabled = !isMutating && className.trim().length >= 2 && fee > 0L,
                modifier = Modifier.testTag("confirm_create_class_button")
            ) {
                Text(if (isMutating) "Menyimpan..." else "Buat Kelas")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Batal") }
        }
    )
}

@Composable
fun JoinLiveClassDialog(
    isMutating: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (code: String) -> Unit
) {
    var rawInput by remember { mutableStateOf("") }
    val normalizedCode = ExportUtils.normalizeClassCode(rawInput)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Buka Mode Monitor Anggota") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "Tempel Link Monitor (kasku://monitor?kode=...) atau ketik Kode Kelas dari Bendahara untuk memantau saldo dan membayar via QRIS.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = rawInput,
                    onValueChange = { rawInput = it.take(120) },
                    label = { Text("Link Monitor atau Kode Kelas") },
                    placeholder = { Text("kasku://monitor?kode=XIIPA2") },
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.None),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("join_class_code_input")
                )
                if (normalizedCode.length in 4..16 && rawInput.contains("kasku://", ignoreCase = true)) {
                    Text(
                        text = "Kode kelas terdeteksi: $normalizedCode",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(normalizedCode) },
                enabled = !isMutating && normalizedCode.length in 4..16,
                modifier = Modifier.testTag("confirm_join_class_button")
            ) {
                Text(if (isMutating) "Membuka..." else "Buka Monitor")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Batal") }
        }
    )
}

@Composable
fun CashPaymentDialog(
    payment: MemberPayment,
    isMutating: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (amount: Long) -> Unit
) {
    val remaining = payment.remainingAmount.coerceAtLeast(1L)
    var amountText by remember { mutableStateOf(remaining.toString()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Catat Bayar Cash / Tunai") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "Catat pembayaran tunai dari ${payment.memberName}. Saldo kas bersih akan langsung bertambah.",
                    style = MaterialTheme.typography.bodyMedium
                )
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it.filter { ch -> ch.isDigit() } },
                    label = { Text("Nominal Tunai (Rp)") },
                    supportingText = { Text("Sisa tagihan: ${ExportUtils.formatRupiah(remaining)}") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("cash_amount_input")
                )
            }
        },
        confirmButton = {
            val amt = amountText.toLongOrNull() ?: 0L
            Button(
                onClick = { onConfirm(amt) },
                enabled = !isMutating && amt > 0L,
                modifier = Modifier.testTag("confirm_cash_button")
            ) {
                Text("Catat Lunas Cash")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Batal") }
        }
    )
}

@Composable
fun RejectQrisDialog(
    submission: QrisSubmission,
    isMutating: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (reason: String) -> Unit
) {
    var reason by remember { mutableStateOf("Nominal atau gambar bukti transfer belum sesuai.") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Tolak Bukti QRIS") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "Status ${submission.memberName} akan dikembalikan menjadi Belum Bayar.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = reason,
                    onValueChange = { reason = it.take(200) },
                    label = { Text("Alasan Penolakan") },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth().testTag("reject_reason_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(reason) },
                enabled = !isMutating && reason.trim().isNotEmpty(),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                modifier = Modifier.testTag("confirm_reject_qris_button")
            ) {
                Text("Tolak Pengajuan")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Batal") }
        }
    )
}

@Composable
fun CreatePeriodDialog(
    defaultFee: Long,
    isMutating: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (title: String, type: PeriodType, targetAmount: Long, dueDateLabel: String) -> Unit
) {
    CreateBillSheet(
        defaultFee = defaultFee,
        isMutating = isMutating,
        onDismiss = onDismiss,
        onConfirm = { title, type, fee, due, _, _, _, _, _ ->
            onConfirm(title, type, fee, due)
        }
    )
}

@Composable
fun CreateBillSheet(
    defaultFee: Long,
    isMutating: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (
        title: String,
        type: PeriodType,
        targetAmount: Long,
        dueDateLabel: String,
        scheme: com.example.data.model.PeriodScheme,
        startMonth: Int?,
        startYear: Int?,
        endMonth: Int?,
        endYear: Int?
    ) -> Unit
) {
    val months = listOf("Jan", "Feb", "Mar", "Apr", "Mei", "Jun", "Jul", "Agu", "Sep", "Okt", "Nov", "Des")
    val cal = remember { java.util.Calendar.getInstance() }
    val currentMonth = cal.get(java.util.Calendar.MONTH) + 1
    val currentYear = cal.get(java.util.Calendar.YEAR)

    var title by remember { mutableStateOf("") }
    var selectedScheme by remember { mutableStateOf(com.example.data.model.PeriodScheme.BULANAN) }
    var selectedType by remember { mutableStateOf(PeriodType.ROUTINE) }
    var feeText by remember { mutableStateOf(defaultFee.toString()) }
    var dueLabel by remember { mutableStateOf(ExportUtils.todayDateLabel()) }
    var startMonth by remember { mutableStateOf(currentMonth) }
    var startYear by remember { mutableStateOf(currentYear) }
    var endMonth by remember { mutableStateOf(((currentMonth + 2 - 1) % 12) + 1) }
    var endYear by remember { mutableStateOf(if (currentMonth + 2 > 12) currentYear + 1 else currentYear) }

    com.example.ui.components.GlassModalBottomSheet(
        onDismissRequest = onDismiss,
        modifier = Modifier.testTag("create_bill_bottom_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Buat Tagihan Kas Baru",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Pilih skema tagihan dan rentang periode untuk memantau lunas/belum siswa secara otomatis.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            OutlinedTextField(
                value = title,
                onValueChange = { title = it.take(60) },
                label = { Text("Nama Tagihan (mis. Kas Semester Genap)") },
                singleLine = true,
                shape = androidx.compose.foundation.shape.RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().testTag("new_period_title_input")
            )

            OutlinedTextField(
                value = feeText,
                onValueChange = { feeText = it.filter { ch -> ch.isDigit() } },
                label = { Text("Nominal per Periode (Rp)") },
                prefix = { Text("Rp ", style = TabularMoneyStyle) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                shape = androidx.compose.foundation.shape.RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().testTag("new_period_fee_input")
            )

            Text("Skema Periode", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
            androidx.compose.foundation.lazy.LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(com.example.data.model.PeriodScheme.entries.size) { idx ->
                    val scheme = com.example.data.model.PeriodScheme.entries[idx]
                    FilterChip(
                        selected = selectedScheme == scheme,
                        onClick = {
                            selectedScheme = scheme
                            selectedType = if (scheme == com.example.data.model.PeriodScheme.SEKALI_BAYAR ||
                                scheme == com.example.data.model.PeriodScheme.TABUNGAN
                            ) PeriodType.EVENT else PeriodType.ROUTINE
                        },
                        label = { Text(scheme.label) },
                        modifier = Modifier.testTag("bill_scheme_${scheme.name.lowercase()}")
                    )
                }
            }

            if (selectedScheme == com.example.data.model.PeriodScheme.BULANAN) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                    shape = androidx.compose.foundation.shape.RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("Rentang Bulan & Tahun", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Mulai:", style = MaterialTheme.typography.bodySmall, modifier = Modifier.width(52.dp))
                            OutlinedButton(
                                onClick = {
                                    if (startMonth == 1) {
                                        startMonth = 12
                                        startYear--
                                    } else startMonth--
                                },
                                modifier = Modifier.height(36.dp)
                            ) { Text("-") }
                            Text(
                                text = "${months[startMonth - 1]} $startYear",
                                style = MaterialTheme.typography.labelLarge,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedButton(
                                onClick = {
                                    if (startMonth == 12) {
                                        startMonth = 1
                                        startYear++
                                    } else startMonth++
                                },
                                modifier = Modifier.height(36.dp)
                            ) { Text("+") }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Sampai:", style = MaterialTheme.typography.bodySmall, modifier = Modifier.width(52.dp))
                            OutlinedButton(
                                onClick = {
                                    if (endMonth == 1) {
                                        endMonth = 12
                                        endYear--
                                    } else endMonth--
                                },
                                modifier = Modifier.height(36.dp)
                            ) { Text("-") }
                            Text(
                                text = "${months[endMonth - 1]} $endYear",
                                style = MaterialTheme.typography.labelLarge,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedButton(
                                onClick = {
                                    if (endMonth == 12) {
                                        endMonth = 1
                                        endYear++
                                    } else endMonth++
                                },
                                modifier = Modifier.height(36.dp)
                            ) { Text("+") }
                        }
                    }
                }
            }

            OutlinedTextField(
                value = dueLabel,
                onValueChange = { dueLabel = it.take(40) },
                label = { Text("Batas Waktu / Keterangan") },
                singleLine = true,
                shape = androidx.compose.foundation.shape.RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )

            val fee = feeText.toLongOrNull() ?: 0L
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    shape = androidx.compose.foundation.shape.RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f).height(50.dp)
                ) {
                    Text("Batal")
                }
                Button(
                    onClick = {
                        onConfirm(
                            title,
                            selectedType,
                            fee,
                            dueLabel,
                            selectedScheme,
                            if (selectedScheme == com.example.data.model.PeriodScheme.BULANAN) startMonth else null,
                            if (selectedScheme == com.example.data.model.PeriodScheme.BULANAN) startYear else null,
                            if (selectedScheme == com.example.data.model.PeriodScheme.BULANAN) endMonth else null,
                            if (selectedScheme == com.example.data.model.PeriodScheme.BULANAN) endYear else null
                        )
                    },
                    enabled = !isMutating && title.trim().length >= 2 && fee > 0L,
                    shape = androidx.compose.foundation.shape.RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1.4f)
                        .height(50.dp)
                        .testTag("confirm_create_period_button")
                ) {
                    Text("Simpan Tagihan", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
fun MemberEditorDialog(
    existingMember: ClassMember?,
    isMutating: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (name: String, studentNumber: String) -> Unit,
    onConfirmWithGender: ((name: String, studentNumber: String, gender: String) -> Unit)? = null,
    onConfirmWithDetails: ((name: String, studentNumber: String, gender: String, email: String) -> Unit)? = null
) {
    var name by remember { mutableStateOf(existingMember?.name ?: "") }
    var studentNumber by remember { mutableStateOf(existingMember?.studentNumber ?: "") }
    var gender by remember { mutableStateOf(existingMember?.gender ?: "") }
    var email by remember { mutableStateOf(existingMember?.email ?: "") }
    val cleanEmail = email.trim()
    val emailInvalid = cleanEmail.isNotEmpty() && !ExportUtils.isValidEmail(cleanEmail)

    com.example.ui.components.GlassModalBottomSheet(
        onDismissRequest = onDismiss,
        modifier = Modifier.testTag("member_editor_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = if (existingMember == null) "Tambah Siswa / Anggota" else "Edit Data Siswa",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            OutlinedTextField(
                value = name,
                onValueChange = { name = it.take(60) },
                label = { Text("Nama Lengkap Siswa") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().testTag("member_name_input")
            )
            OutlinedTextField(
                value = studentNumber,
                onValueChange = { studentNumber = it.take(30) },
                label = { Text("No. Absen / NIM (Opsional)") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().testTag("member_number_input")
            )
            OutlinedTextField(
                value = email,
                onValueChange = { email = it.take(160) },
                label = { Text("Email Siswa (Opsional)") },
                placeholder = { Text("siswa@sekolah.id") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                isError = emailInvalid,
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().testTag("member_email_input")
            )
            Text(
                text = if (emailInvalid) "Format email belum valid (contoh: siswa@sekolah.id)"
                else "Dipakai untuk pengingat tagihan kas via email.",
                style = MaterialTheme.typography.bodySmall,
                color = if (emailInvalid) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text("Jenis Kelamin", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("L" to "Laki-laki", "P" to "Perempuan").forEach { (code, label) ->
                    FilterChip(
                        selected = gender.equals(code, ignoreCase = true) || gender.equals(label, ignoreCase = true),
                        onClick = { gender = if (gender == code) "" else code },
                        label = { Text(label) }
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f).height(48.dp)
                ) {
                    Text("Batal")
                }
                Button(
                    onClick = {
                        when {
                            onConfirmWithDetails != null -> onConfirmWithDetails(name, studentNumber, gender, cleanEmail)
                            onConfirmWithGender != null -> onConfirmWithGender(name, studentNumber, gender)
                            else -> onConfirm(name, studentNumber)
                        }
                    },
                    enabled = !isMutating && name.trim().length >= 2 && !emailInvalid,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1.4f)
                        .height(48.dp)
                        .testTag("confirm_save_member_button")
                ) {
                    Text("Simpan", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
fun BillReminderSheet(
    className: String,
    period: com.example.data.model.KasPeriod?,
    payments: List<MemberPayment>,
    members: List<ClassMember>,
    reportUrl: String?,
    isMutating: Boolean,
    onSendAppNotification: (title: String, message: String, recipientMemberIds: List<String>) -> Unit,
    onSendEmail: (emails: List<String>, title: String, message: String, recipientMemberIds: List<String>) -> Unit,
    onCopyMessage: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val unpaidPayments = remember(payments) {
        payments.filter { it.paymentStatus == com.example.data.model.PaymentStatus.UNPAID }
    }
    val unpaidIds = remember(unpaidPayments) {
        unpaidPayments.map { it.memberId }.distinct()
    }
    val targetMembers = remember(members, unpaidIds) {
        val byId = members.associateBy { it.id }
        if (unpaidIds.isNotEmpty()) unpaidIds.mapNotNull { byId[it] } else members
    }
    val recipientIds = remember(members, unpaidIds) {
        if (unpaidIds.isNotEmpty()) unpaidIds else members.map { it.id }
    }
    val unpaidEmails = remember(targetMembers) {
        targetMembers.map { it.email.trim() }.filter { ExportUtils.isValidEmail(it) }.distinct()
    }
    val defaultTitle = remember(className, period?.id, period?.title) {
        "Pengingat Iuran Kas — ${period?.title ?: className}"
    }
    val defaultMessage = remember(className, period?.id, payments, reportUrl) {
        ExportUtils.buildEmailAndAppReminderMessage(
            className = className,
            period = period,
            payments = payments,
            reportUrl = reportUrl
        )
    }

    var title by remember(defaultTitle) { mutableStateOf(defaultTitle) }
    var message by remember(defaultMessage) { mutableStateOf(defaultMessage) }

    com.example.ui.components.GlassModalBottomSheet(
        onDismissRequest = onDismiss,
        modifier = Modifier.testTag("bill_reminder_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Kirim Pengingat Tagihan Kas",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Kirim notifikasi langsung ke aplikasi KasKU, tampilkan pengingat di web laporan tanpa login, atau buka email siswa yang belum melunasi.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = if (unpaidPayments.isNotEmpty()) {
                            "${unpaidPayments.size} siswa belum lunas • ${unpaidEmails.size} email tersimpan"
                        } else {
                            "Semua siswa periode ini lunas • ${unpaidEmails.size} email tersedia"
                        },
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    if (unpaidEmails.size < targetMembers.size) {
                        val missing = targetMembers.size - unpaidEmails.size
                        Text(
                            text = "$missing siswa belum memiliki email tersimpan. Pengingat App & Web tetap menjangkau semua siswa lewat aplikasi dan link laporan web.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            OutlinedTextField(
                value = title,
                onValueChange = { title = it.take(120) },
                label = { Text("Judul / Subjek Pengingat") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().testTag("reminder_title_input")
            )

            OutlinedTextField(
                value = message,
                onValueChange = { message = it.take(2000) },
                label = { Text("Isi Pesan Pengingat (beserta Link Laporan & Unduh)") },
                minLines = 5,
                maxLines = 8,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().testTag("reminder_message_input")
            )

            val canSend = !isMutating && title.trim().length >= 2 && message.trim().length >= 2

            Button(
                onClick = { onSendAppNotification(title, message, recipientIds) },
                enabled = canSend,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("send_app_reminder_button")
            ) {
                Icon(Icons.Rounded.NotificationsActive, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    text = if (isMutating) "Mengirim..." else "Kirim Notifikasi App & Web",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = { onSendEmail(unpaidEmails, title, message, recipientIds) },
                    enabled = canSend && unpaidEmails.isNotEmpty(),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1.35f)
                        .height(48.dp)
                        .testTag("send_email_reminder_button")
                ) {
                    Icon(Icons.Rounded.Email, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Email (${unpaidEmails.size})", maxLines = 1)
                }
                OutlinedButton(
                    onClick = { onCopyMessage(message) },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("copy_reminder_message_button")
                ) {
                    Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Salin", maxLines = 1)
                }
            }

            TextButton(
                onClick = onDismiss,
                modifier = Modifier.align(Alignment.CenterHorizontally)
            ) {
                Text("Tutup")
            }
        }
    }
}

@Composable
fun FirebaseGuideDialog(
    isSignedIn: Boolean,
    userEmail: String?,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Panduan Koneksi Firebase & Keamanan") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                    shape = MaterialTheme.shapes.small
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = if (isSignedIn) "Status: Terhubung (${userEmail ?: "Akun Google"})"
                            else "Status: Mode Demo Lokal (Belum Login)",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Aplikasi ini sudah terhubung dengan database Cloud Firestore & Google Sign-In.",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }

                GuideStep(
                    step = "1",
                    title = "Masuk & Kelola sebagai Bendahara KasKU",
                    desc = "Masuk dengan akun Google Anda lalu pilih 'Buat Ruang Kas Kelas'. Unggah gambar QRIS resmi dari galeri HP agar anggota bisa membayar."
                )
                GuideStep(
                    step = "2",
                    title = "Bagikan Link Monitor ke Anggota",
                    desc = "Salin atau bagikan Link Monitor (kasku://monitor?kode=...) dari Dashboard KasKU. Saat anggota membuka link, aplikasi terbuka khusus dalam Mode Monitor & Bayar QRIS."
                )
                GuideStep(
                    step = "3",
                    title = "Keamanan Aturan Firestore (firestore.rules)",
                    desc = "Aturan server memastikan anggota hanya dapat membaca transparansi kas dan mengirim bukti QRIS. Menyetujui QRIS, mencatat tunai, mengubah nominal, menambah pengeluaran, atau mengganti gambar QRIS hanya diizinkan untuk UID Bendahara atau Tim Bendahara."
                )
            }
        },
        confirmButton = {
            Button(onClick = onDismiss) { Text("Mengerti") }
        }
    )
}

@Composable
private fun GuideStep(step: String, title: String, desc: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Surface(
            color = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            shape = MaterialTheme.shapes.extraSmall
        ) {
            Text(
                text = step,
                style = MaterialTheme.typography.labelLarge,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Spacer(Modifier.height(2.dp))
            Text(
                desc,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun ClassSelectorBottomSheet(
    classes: List<com.example.data.model.ClassRoom>,
    activeClassId: String?,
    currentUserId: String?,
    isDemoMode: Boolean,
    onSelectClass: (String) -> Unit,
    onCreateClass: () -> Unit,
    onJoinClass: () -> Unit,
    onSwitchMode: (() -> Unit)? = null,
    onDismiss: () -> Unit
) {
    com.example.ui.components.GlassModalBottomSheet(
        onDismissRequest = onDismiss,
        modifier = Modifier.testTag("class_selector_bottom_sheet")
    ) {
        Text(
            text = "Pilih Kelas / Komunitas",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = if (isDemoMode) "Sedang dalam Mode Demo Lokal. Anda bisa membuat atau bergabung ke kelas Online."
            else "Beralih antar ruang kas kelas yang Anda kelola atau ikuti.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(14.dp))

        if (classes.isEmpty()) {
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                shape = androidx.compose.foundation.shape.RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "XII IPA 2 (Demo Lokal Aktif)",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(14.dp)
                )
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                classes.forEach { cls ->
                    val selected = cls.id == activeClassId
                    Surface(
                        onClick = {
                            onSelectClass(cls.id)
                            onDismiss()
                        },
                        color = if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                        else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                        shape = androidx.compose.foundation.shape.RoundedCornerShape(14.dp),
                        border = BorderStroke(
                            1.dp,
                            if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(cls.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text(
                                    text = "${cls.roleLabelFor(currentUserId)} • Kode ${cls.classCode}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (selected) {
                                Text(
                                    text = "Aktif",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(14.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = {
                    onDismiss()
                    onJoinClass()
                },
                shape = androidx.compose.foundation.shape.RoundedCornerShape(12.dp),
                modifier = Modifier.weight(1f).height(48.dp)
            ) {
                Text("Gabung Kode")
            }
            Button(
                onClick = {
                    onDismiss()
                    onCreateClass()
                },
                shape = androidx.compose.foundation.shape.RoundedCornerShape(12.dp),
                modifier = Modifier.weight(1f).height(48.dp)
            ) {
                Text("Buat Kelas Baru")
            }
        }
        if (onSwitchMode != null) {
            Spacer(Modifier.height(8.dp))
            TextButton(
                onClick = {
                    onDismiss()
                    onSwitchMode()
                },
                modifier = Modifier.align(Alignment.CenterHorizontally)
            ) {
                Text(if (isDemoMode) "Beralih ke Mode Online" else "Buka Sandbox Demo")
            }
        }
    }
}

@Composable
fun RejectConfirmationDialog(
    confirmation: PaymentConfirmation,
    isMutating: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (reason: String) -> Unit
) {
    var reason by remember { mutableStateOf("Bukti transfer atau nominal konfirmasi belum sesuai.") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Tolak Konfirmasi Pembayaran") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "Konfirmasi atas nama ${confirmation.memberName} (${ExportUtils.formatRupiah(confirmation.amount)}) akan ditandai Ditolak.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = reason,
                    onValueChange = { reason = it.take(200) },
                    label = { Text("Alasan Penolakan") },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth().testTag("reject_confirmation_reason_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(reason) },
                enabled = !isMutating && reason.trim().isNotEmpty(),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                modifier = Modifier.testTag("confirm_reject_confirmation_button")
            ) {
                Text("Tolak Konfirmasi")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Batal") }
        }
    )
}


