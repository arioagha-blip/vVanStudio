package com.example.ui.sheets

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Devices
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.ui.theme.GlassBorderLight
import com.example.ui.theme.GlassSheetBackground
import com.example.ui.theme.LocalDashboardTheme

private data class TutorialStep(
    val badge: String,
    val title: String,
    val description: String,
    val icon: ImageVector
)

private val TUTORIAL_STEPS = listOf(
    TutorialStep(
        badge = "Langkah 1 dari 4",
        title = "Selamat Datang di KasKU",
        description = "Catat iuran anggota, pemasukan, dan pengeluaran kelas secara transparan serta real-time di satu tempat.",
        icon = Icons.Rounded.AccountBalanceWallet
    ),
    TutorialStep(
        badge = "Langkah 2 dari 4",
        title = "Buat atau Gabung Ruang Kelas",
        description = "Masuk dengan akun Google untuk membuat ruang kas sebagai Bendahara, atau masukkan Kode Kelas untuk memantau kas sebagai Anggota.",
        icon = Icons.Rounded.Groups
    ),
    TutorialStep(
        badge = "Langkah 3 dari 4",
        title = "Bayar QRIS & Ekspor Laporan",
        description = "Anggota dapat membayar lewat QRIS dan mengunggah bukti transfer, sementara bendahara langsung mengekspor laporan PDF & Excel.",
        icon = Icons.Rounded.QrCode2
    ),
    TutorialStep(
        badge = "Langkah 4 dari 4",
        title = "Sinkronisasi Lintas Perangkat",
        description = "Bagikan tautan laporan publik ke grup kelas dan akses portal KasKU dari HP Android, iPhone, Windows, maupun macOS.",
        icon = Icons.Rounded.Devices
    )
)

@Composable
fun QuickTutorialDialog(
    onFinish: () -> Unit,
    onSkip: () -> Unit = onFinish
) {
    val themePalette = LocalDashboardTheme.current
    var stepIndex by remember { mutableIntStateOf(0) }
    val step = TUTORIAL_STEPS[stepIndex]
    val isLastStep = stepIndex == TUTORIAL_STEPS.lastIndex

    BackHandler {
        if (stepIndex > 0) {
            stepIndex -= 1
        } else {
            onSkip()
        }
    }

    Dialog(
        onDismissRequest = onSkip,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0x660F172A))
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 20.dp, vertical = 24.dp),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                color = themePalette.sheetSurface,
                shape = RoundedCornerShape(28.dp),
                border = BorderStroke(1.5.dp, themePalette.cardBorder),
                shadowElevation = 18.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 460.dp)
                    .testTag("tutorial_overlay_card")
            ) {
                Column(
                    modifier = Modifier.padding(22.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            color = themePalette.primaryContainer,
                            shape = RoundedCornerShape(50)
                        ) {
                            Text(
                                text = step.badge,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = themePalette.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                            )
                        }
                        TextButton(
                            onClick = onSkip,
                            modifier = Modifier.testTag("tutorial_skip_button")
                        ) {
                            Text(
                                text = "Lewati",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    AnimatedContent(
                        targetState = step,
                        transitionSpec = { fadeIn() togetherWith fadeOut() },
                        label = "tutorial_step_content"
                    ) { current ->
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(76.dp)
                                    .clip(CircleShape)
                                    .background(
                                        Brush.linearGradient(
                                            colors = listOf(
                                                themePalette.primaryDeep,
                                                themePalette.primary,
                                                themePalette.heroGradientEnd
                                            )
                                        )
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = current.icon,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(36.dp)
                                )
                            }

                            Text(
                                text = current.title,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.ExtraBold,
                                textAlign = TextAlign.Center,
                                color = MaterialTheme.colorScheme.onSurface
                            )

                            Text(
                                text = current.description,
                                style = MaterialTheme.typography.bodyMedium,
                                textAlign = TextAlign.Center,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 4.dp)
                            )
                        }
                    }

                    // Step indicator pills
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TUTORIAL_STEPS.indices.forEach { idx ->
                            val selected = idx == stepIndex
                            val pillWidth by animateDpAsState(
                                targetValue = if (selected) 24.dp else 8.dp,
                                label = "dot_w_$idx"
                            )
                            val pillColor by animateColorAsState(
                                targetValue = if (selected) themePalette.primary else MaterialTheme.colorScheme.outlineVariant,
                                label = "dot_c_$idx"
                            )
                            Box(
                                modifier = Modifier
                                    .padding(horizontal = 3.dp)
                                    .height(8.dp)
                                    .width(pillWidth)
                                    .clip(RoundedCornerShape(50))
                                    .background(pillColor)
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (stepIndex > 0) {
                            OutlinedButton(
                                onClick = { stepIndex -= 1 },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("tutorial_prev_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text("Kembali")
                            }
                        }

                        Button(
                            onClick = {
                                if (isLastStep) onFinish() else stepIndex += 1
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = themePalette.primary),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("tutorial_next_button")
                        ) {
                            Text(
                                text = if (isLastStep) "Mulai Pakai KasKU" else "Lanjut",
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(Modifier.width(6.dp))
                            Icon(
                                imageVector = if (isLastStep) Icons.Rounded.Check else Icons.AutoMirrored.Rounded.ArrowForward,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
