package com.example.ui.sheets

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.ClassRoom
import com.example.data.model.KasPeriod
import com.example.data.model.MemberPayment
import com.example.ui.components.Base64ImagePreview
import com.example.ui.theme.TabularMoneyStyle
import com.example.util.ExportUtils
import com.example.util.ImageUtils
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QrisPaymentSheet(
    classRoom: ClassRoom,
    period: KasPeriod,
    payment: MemberPayment,
    isMutating: Boolean,
    onDismiss: () -> Unit,
    onSubmitProof: (amount: Long, note: String?, proofBase64: String) -> Unit,
    onNotify: (String) -> Unit
) {
    BackHandler(onBack = onDismiss)
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val remaining = payment.remainingAmount.coerceAtLeast(1L)
    var payFull by remember { mutableStateOf(true) }
    var customAmountText by remember { mutableStateOf(remaining.toString()) }
    var noteText by remember { mutableStateOf("") }
    var proofBase64 by remember { mutableStateOf<String?>(null) }
    var isProcessingImage by remember { mutableStateOf(false) }

    val hasOfficialQris = !classRoom.qrisImageBase64.isNullOrBlank()

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            isProcessingImage = true
            scope.launch {
                val res = ImageUtils.uriToCompressedBase64(context, uri)
                isProcessingImage = false
                res.onSuccess { encoded ->
                    proofBase64 = encoded
                }.onFailure { err ->
                    onNotify(err.localizedMessage ?: "Gagal memproses foto bukti.")
                }
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Bayar Kas via QRIS",
                        style = MaterialTheme.typography.titleLarge
                    )
                    Text(
                        text = "${payment.memberName} • ${period.title}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Tutup modal QRIS")
                }
            }

            // Official Merchant QRIS Card
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.QrCode2,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary
                        )
                        Text(
                            text = classRoom.merchantName,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    if (hasOfficialQris) {
                        Base64ImagePreview(
                            base64 = classRoom.qrisImageBase64,
                            contentDescription = stringResource(R.string.cd_qris_image),
                            modifier = Modifier
                                .size(230.dp)
                                .clip(RoundedCornerShape(14.dp))
                        )
                    } else {
                        Surface(
                            color = com.example.ui.theme.AmberPendingContainer,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("qris_not_uploaded_notice")
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.QrCode2,
                                    contentDescription = null,
                                    tint = com.example.ui.theme.AmberPending,
                                    modifier = Modifier.size(32.dp)
                                )
                                Text(
                                    text = "Gambar QRIS Belum Diunggah Bendahara",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = com.example.ui.theme.AmberOnPendingContainer
                                )
                                Text(
                                    text = "Minta Bendahara mengunggah gambar QRIS resmi dari galeri HP di menu Pengaturan QRIS sebelum melakukan transfer.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = com.example.ui.theme.AmberOnPendingContainer
                                )
                            }
                        }
                    }

                    Text(
                        text = "Tagihan tersisa: ${ExportUtils.formatRupiah(remaining)}",
                        style = TabularMoneyStyle.copy(
                            color = MaterialTheme.colorScheme.primary,
                            fontSize = MaterialTheme.typography.titleMedium.fontSize
                        )
                    )

                    if (hasOfficialQris) {
                        OutlinedButton(
                            onClick = {
                                scope.launch {
                                    val bmpToSave = ImageUtils.decodeBase64ToBitmap(classRoom.qrisImageBase64)
                                    if (bmpToSave == null) {
                                        onNotify("Gambar QRIS tidak valid.")
                                        return@launch
                                    }
                                    val safeFile = "QRIS_${classRoom.classCode}"
                                    ImageUtils.saveBitmapToGallery(context, bmpToSave, safeFile)
                                        .onSuccess { msg -> onNotify(msg) }
                                        .onFailure { err -> onNotify(err.localizedMessage ?: "Gagal mengunduh QRIS.") }
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("download_qris_button")
                        ) {
                            Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Unduh Gambar QRIS ke Galeri")
                        }
                    }
                }
            }

            // Full vs Installment Toggle
            Text("Pilih Nominal Pembayaran", style = MaterialTheme.typography.titleSmall)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                FilterChip(
                    selected = payFull,
                    onClick = {
                        payFull = true
                        customAmountText = remaining.toString()
                    },
                    label = { Text("Bayar Penuh (${ExportUtils.formatRupiah(remaining)})") },
                    modifier = Modifier.testTag("qris_full_chip")
                )
                FilterChip(
                    selected = !payFull,
                    onClick = {
                        payFull = false
                        customAmountText = (remaining / 2).coerceAtLeast(1000L).toString()
                    },
                    label = { Text("Cicilan / Sebagian") },
                    modifier = Modifier.testTag("qris_partial_chip")
                )
            }

            if (!payFull) {
                OutlinedTextField(
                    value = customAmountText,
                    onValueChange = { input ->
                        customAmountText = input.filter { it.isDigit() }
                    },
                    label = { Text("Nominal Transfer (Rp)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("qris_custom_amount_input")
                )
            }

            // Proof Upload
            Text("Unggah Bukti Transfer", style = MaterialTheme.typography.titleSmall)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = {
                        photoPicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    enabled = !isProcessingImage,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("pick_proof_photo_button")
                ) {
                    Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        when {
                            isProcessingImage -> "Memproses..."
                            proofBase64 != null -> "Ganti Foto Bukti"
                            else -> "Pilih Foto Screenshot"
                        }
                    )
                }

                // Quick sample proof button in Demo/Testing or if user wants to preview quickly?
                // Keep real Photo Picker as primary! If user already uploaded one, show green check badge.
                if (proofBase64 != null) {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                "Siap",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                }
            }

            if (proofBase64 != null) {
                val previewBmp = remember(proofBase64) { ImageUtils.decodeBase64ToImageBitmap(proofBase64) }
                if (previewBmp != null) {
                    Image(
                        bitmap = previewBmp,
                        contentDescription = stringResource(R.string.cd_proof_image),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(160.dp)
                            .clip(RoundedCornerShape(12.dp))
                    )
                }
            }

            OutlinedTextField(
                value = noteText,
                onValueChange = { noteText = it.take(200) },
                label = { Text("Catatan Opsional (mis. via Dana / BCA)") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("qris_note_input")
            )

            val parsedAmount = if (payFull) remaining else (customAmountText.toLongOrNull() ?: 0L)
            val canSubmit = !isMutating && !isProcessingImage && parsedAmount > 0L && proofBase64 != null

            Button(
                onClick = {
                    val proof = proofBase64 ?: return@Button
                    onSubmitProof(parsedAmount, noteText.trim().ifBlank { null }, proof)
                },
                enabled = canSubmit,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("submit_qris_proof_button")
            ) {
                Icon(Icons.Rounded.Send, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    if (isMutating) "Mengirim..." else "Kirim Bukti (${ExportUtils.formatRupiah(parsedAmount)})"
                )
            }

            Text(
                text = "Saldo kas baru bertambah setelah bukti diverifikasi dan disetujui oleh Bendahara.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
