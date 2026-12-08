package com.example.ui.components

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddBusiness
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.GroupAdd
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.PaymentMethod
import com.example.data.model.PaymentStatus
import com.example.data.model.PeriodType
import com.example.ui.theme.AmberOnPendingContainer
import com.example.ui.theme.AmberPendingContainer
import com.example.ui.theme.CashGreenContainer
import com.example.ui.theme.CashOnGreenContainer
import com.example.ui.theme.EmeraldMintContainer
import com.example.ui.theme.EmeraldOnMintContainer
import com.example.ui.theme.IndigoEvent
import com.example.ui.theme.IndigoEventContainer
import com.example.ui.theme.RoseOnUnpaidContainer
import com.example.ui.theme.RoseUnpaidContainer
import com.example.ui.theme.TealOnQrisContainer
import com.example.ui.theme.TealQrisContainer
import com.example.util.ImageUtils

@Composable
fun StatusPillBadge(
    text: String,
    containerColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        color = containerColor,
        contentColor = contentColor,
        shape = RoundedCornerShape(50),
        modifier = modifier
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun PaymentStatusBadge(status: PaymentStatus, modifier: Modifier = Modifier) {
    when (status) {
        PaymentStatus.PAID -> StatusPillBadge(
            text = status.label,
            containerColor = EmeraldMintContainer,
            contentColor = EmeraldOnMintContainer,
            modifier = modifier
        )
        PaymentStatus.PENDING_VERIFICATION -> StatusPillBadge(
            text = status.label,
            containerColor = AmberPendingContainer,
            contentColor = AmberOnPendingContainer,
            modifier = modifier
        )
        PaymentStatus.UNPAID -> StatusPillBadge(
            text = status.label,
            containerColor = RoseUnpaidContainer,
            contentColor = RoseOnUnpaidContainer,
            modifier = modifier
        )
    }
}

@Composable
fun PaymentMethodBadge(method: PaymentMethod, modifier: Modifier = Modifier) {
    if (method == PaymentMethod.NONE) return
    val (bg, fg) = when (method) {
        PaymentMethod.QRIS -> TealQrisContainer to TealOnQrisContainer
        PaymentMethod.CASH -> CashGreenContainer to CashOnGreenContainer
        PaymentMethod.NONE -> Color.Transparent to Color.Transparent
    }
    StatusPillBadge(text = method.label, containerColor = bg, contentColor = fg, modifier = modifier)
}

@Composable
fun PeriodTypeBadge(type: PeriodType, modifier: Modifier = Modifier) {
    val (bg, fg) = when (type) {
        PeriodType.ROUTINE -> EmeraldMintContainer to EmeraldOnMintContainer
        PeriodType.EVENT -> IndigoEventContainer to IndigoEvent
    }
    StatusPillBadge(text = type.label, containerColor = bg, contentColor = fg, modifier = modifier)
}

@Composable
fun Base64ImagePreview(
    base64: String?,
    contentDescription: String,
    modifier: Modifier = Modifier,
    fallbackBitmap: Bitmap? = null,
    allowZoom: Boolean = true
) {
    val decoded = remember(base64) { ImageUtils.decodeBase64ToImageBitmap(base64) }
    val imageBitmap = decoded ?: remember(fallbackBitmap) { fallbackBitmap?.asImageBitmap() }
    var showZoomDialog by remember { mutableStateOf(false) }

    if (imageBitmap != null) {
        Box(
            modifier = modifier
                .clip(RoundedCornerShape(14.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant)
                .then(
                    if (allowZoom) Modifier.clickable { showZoomDialog = true } else Modifier
                )
        ) {
            Image(
                bitmap = imageBitmap,
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            if (allowZoom) {
                Surface(
                    color = Color.Black.copy(alpha = 0.55f),
                    contentColor = Color.White,
                    shape = CircleShape,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ZoomIn,
                        contentDescription = "Perbesar gambar",
                        modifier = Modifier
                            .padding(6.dp)
                            .size(16.dp)
                    )
                }
            }
        }

        if (showZoomDialog) {
            Dialog(
                onDismissRequest = { showZoomDialog = false },
                properties = DialogProperties(usePlatformDefaultWidth = false)
            ) {
                Surface(
                    color = Color.Black.copy(alpha = 0.92f),
                    modifier = Modifier.fillMaxSize()
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        Image(
                            bitmap = imageBitmap,
                            contentDescription = contentDescription,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(20.dp)
                        )
                        IconButton(
                            onClick = { showZoomDialog = false },
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(16.dp)
                                .size(48.dp)
                                .background(Color.White.copy(alpha = 0.16f), CircleShape)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Tutup pratinjau",
                                tint = Color.White
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun EmptyStateCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = MaterialTheme.shapes.medium,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 32.dp)
        ) {
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer,
                shape = CircleShape,
                modifier = Modifier.size(56.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(28.dp)
                    )
                }
            }
            Spacer(Modifier.height(14.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
fun LiveClassSetupCard(
    userName: String?,
    onCreateClassClick: () -> Unit,
    onJoinClassClick: () -> Unit,
    onSwitchToDemoClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = MaterialTheme.shapes.large,
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = "Halo, ${userName ?: "Sobat Kelas"}!",
                style = MaterialTheme.typography.headlineSmall
            )
            Text(
                text = "Akun Google Anda sudah terhubung ke Firebase. Buat ruang kas baru sebagai Bendahara, atau gabung ke kelas yang sudah ada menggunakan Kode Kelas.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Button(
                onClick = onCreateClassClick,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("create_live_class_button")
            ) {
                Icon(Icons.Rounded.AddBusiness, contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text("Buat Kelas Baru (Jadi Bendahara)")
            }

            OutlinedButton(
                onClick = onJoinClassClick,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("join_live_class_button")
            ) {
                Icon(Icons.Rounded.GroupAdd, contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text("Gabung Pakai Kode Kelas")
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center
            ) {
                TextButton(
                    onClick = onSwitchToDemoClick,
                    modifier = Modifier.testTag("fallback_demo_button")
                ) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Coba Mode Demo Lokal Dulu")
                }
            }
        }
    }
}
