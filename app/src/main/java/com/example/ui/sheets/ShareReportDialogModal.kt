package com.example.ui.sheets

import android.graphics.Bitmap
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.ReportBackgroundPreset
import com.example.data.model.SharedReport
import com.example.ui.theme.TabularMoneyStyle
import com.example.util.ExportUtils
import com.example.util.QrCodeGenerator

/**
 * Page 2 — Bagikan Laporan Kas
 * Displays scannable local QR code, copyable link box, Background Laporan presets,
 * editable Format Pesan WhatsApp, and "Salin Pesan Format WhatsApp" action button.
 */
@Composable
fun ShareReportDialog(
    report: SharedReport,
    webBaseUrl: String,
    themeId: String,
    isMutating: Boolean,
    onToggleActive: (Boolean) -> Unit,
    onCopyLink: (String) -> Unit,
    onShareWhatsApp: (String) -> Unit,
    onDismiss: () -> Unit,
    selectedBackgroundId: String = report.reportBackground ?: ReportBackgroundPreset.EMERALD_GLASS.id,
    onSelectBackground: (String) -> Unit = {},
    onCopyWhatsAppMessage: (String) -> Unit = {}
) {
    val shareUrl = ExportUtils.buildSharedReportUrl(
        baseUrl = webBaseUrl,
        shareId = report.shareId,
        themeId = themeId
    )
    val defaultWaText = remember(report.shareId, shareUrl) {
        report.whatsappMessage?.takeIf { it.isNotBlank() }
            ?: ExportUtils.buildSharedReportInviteMessage(
                className = report.className,
                periodTitle = report.periodTitle,
                netBalance = report.netBalance,
                shareUrl = shareUrl
            )
    }
    var waMessageDraft by remember(report.shareId, defaultWaText) { mutableStateOf(defaultWaText) }
    val qrBitmap: Bitmap? = remember(shareUrl) {
        runCatching { QrCodeGenerator.generateBitmap(shareUrl, sizePx = 420) }.getOrNull()
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFFF6FAF9),
        modifier = Modifier.testTag("share_report_dialog"),
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Public,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Text("Bagikan Laporan Kas", fontWeight = FontWeight.Bold)
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Scan kode QR atau buka tautan di browser HP tanpa login untuk memantau kas & bayar QRIS.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                // Scannable QR Code Card
                if (qrBitmap != null) {
                    Surface(
                        color = Color.White,
                        shape = RoundedCornerShape(18.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("share_report_qr_box")
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Image(
                                bitmap = qrBitmap.asImageBitmap(),
                                contentDescription = "Kode QR Laporan KasKU",
                                modifier = Modifier.size(164.dp)
                            )
                            Text(
                                text = "${report.className} • ${ExportUtils.formatRupiah(report.netBalance)}",
                                style = TabularMoneyStyle,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }

                // Link Box + Copy
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "Tautan Laporan",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = shareUrl,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.testTag("share_report_url_text")
                        )
                        OutlinedButton(
                            onClick = { onCopyLink(shareUrl) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(42.dp)
                                .testTag("copy_shared_report_link_button")
                        ) {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Salin Tautan Laporan")
                        }
                    }
                }

                // Background Laporan Preset Selector
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Background Laporan",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(ReportBackgroundPreset.entries) { preset ->
                            val isSelected = selectedBackgroundId == preset.id
                            val gradient = when (preset) {
                                ReportBackgroundPreset.EMERALD_GLASS -> listOf(Color(0xFF047857), Color(0xFF10B981))
                                ReportBackgroundPreset.SKY_GLASS -> listOf(Color(0xFF0284C7), Color(0xFF38BDF8))
                                ReportBackgroundPreset.LAVENDER_GLASS -> listOf(Color(0xFF6D28D9), Color(0xFFA78BFA))
                                ReportBackgroundPreset.AMBER_GLASS -> listOf(Color(0xFFD97706), Color(0xFFFBBF24))
                                ReportBackgroundPreset.MIDNIGHT_GLASS -> listOf(Color(0xFF0F172A), Color(0xFF334155))
                            }
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(
                                    width = if (isSelected) 2.dp else 1.dp,
                                    color = if (isSelected) MaterialTheme.colorScheme.primary else Color(0xFFCBD5E1)
                                ),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { onSelectBackground(preset.id) }
                                    .testTag("report_bg_option_${preset.id}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(18.dp)
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(Brush.linearGradient(gradient)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (isSelected) {
                                            Icon(Icons.Rounded.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(12.dp))
                                        }
                                    }
                                    Text(preset.label, style = MaterialTheme.typography.labelMedium)
                                }
                            }
                        }
                    }
                }

                // Editable WhatsApp message block
                OutlinedTextField(
                    value = waMessageDraft,
                    onValueChange = { waMessageDraft = it },
                    label = { Text("Format Pesan WhatsApp") },
                    minLines = 4,
                    maxLines = 6,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("share_report_wa_message_input")
                )

                Button(
                    onClick = {
                        onCopyWhatsAppMessage(waMessageDraft)
                        onCopyLink(waMessageDraft)
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("copy_wa_formatted_message_button")
                ) {
                    Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Salin Pesan Format WhatsApp", fontWeight = FontWeight.Bold)
                }

                OutlinedButton(
                    onClick = { onShareWhatsApp(waMessageDraft) },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp)
                        .testTag("share_shared_report_wa_button")
                ) {
                    Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Kirim Langsung via WhatsApp")
                }

                HorizontalDivider()

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (report.active) "Akses Link Aktif" else "Link Ditutup Sementara",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = if (report.active) "Publik dapat melihat laporan" else "Tautan dinonaktifkan",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = report.active,
                        onCheckedChange = onToggleActive,
                        enabled = !isMutating,
                        modifier = Modifier.testTag("share_report_active_switch")
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Tutup")
            }
        }
    )
}
