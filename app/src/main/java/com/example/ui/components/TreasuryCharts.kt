package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.CrossPeriodCell
import com.example.data.model.CrossPeriodMemberRow
import com.example.data.model.KasPeriod
import com.example.data.model.PaymentStatus
import com.example.data.model.PeriodCashflowStat
import com.example.data.model.PeriodType
import com.example.ui.theme.AmberPending
import com.example.ui.theme.AmberPendingContainer
import com.example.ui.theme.EmeraldMintContainer
import com.example.ui.theme.EmeraldOnMintContainer
import com.example.ui.theme.RoseUnpaid
import com.example.ui.theme.RoseUnpaidContainer
import com.example.ui.theme.TabularMoneyStyle
import com.example.ui.theme.TealQris
import com.example.ui.theme.TealQrisContainer
import com.example.util.ExportUtils
import kotlin.math.max

@Composable
fun PerPeriodCashflowChart(
    stats: List<PeriodCashflowStat>,
    selectedPeriodId: String?,
    onSelectPeriod: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    if (stats.isEmpty()) return

    val maxVal = remember(stats) {
        max(1L, stats.maxOf { max(it.totalIncome, it.totalExpense) })
    }
    val selectedStat = stats.firstOrNull { it.periodId == selectedPeriodId } ?: stats.last()
    val outlineColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)
    val highlightBg = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.42f)
    val primaryColor = MaterialTheme.colorScheme.primary

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("per_period_cashflow_chart")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.BarChart,
                        contentDescription = null,
                        tint = primaryColor,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "Arus Kas per Periode",
                        style = MaterialTheme.typography.titleMedium
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ChartLegendDot(color = primaryColor, label = "Masuk")
                    ChartLegendDot(color = RoseUnpaid, label = "Keluar")
                }
            }

            // Grouped bar chart Canvas
            val visibleStats = stats.takeLast(6)
            val selectedIdx = visibleStats.indexOfFirst { it.periodId == selectedStat.periodId }

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(144.dp)
                    .padding(top = 4.dp)
            ) {
                val count = visibleStats.size.coerceAtLeast(1)
                val gridLines = 3
                val dashEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f), 0f)
                for (i in 0..gridLines) {
                    val y = size.height * (i.toFloat() / gridLines.toFloat())
                    drawLine(
                        color = outlineColor,
                        start = Offset(0f, y),
                        end = Offset(size.width, y),
                        strokeWidth = 1.dp.toPx(),
                        pathEffect = if (i == gridLines) null else dashEffect
                    )
                }

                val slotWidth = size.width / count.toFloat()
                val barWidth = (slotWidth * 0.24f).coerceIn(10.dp.toPx(), 26.dp.toPx())
                val gap = 4.dp.toPx()

                visibleStats.forEachIndexed { idx, stat ->
                    val centerX = slotWidth * idx + slotWidth / 2f
                    if (idx == selectedIdx) {
                        drawRoundRect(
                            color = highlightBg,
                            topLeft = Offset(slotWidth * idx + 4.dp.toPx(), 0f),
                            size = Size(slotWidth - 8.dp.toPx(), size.height),
                            cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx())
                        )
                    }

                    val incomeH = (stat.totalIncome.toFloat() / maxVal.toFloat()) * (size.height - 10.dp.toPx())
                    val expenseH = (stat.totalExpense.toFloat() / maxVal.toFloat()) * (size.height - 10.dp.toPx())

                    val minVisibleH = 4.dp.toPx()
                    val drawIncH = if (stat.totalIncome > 0L) max(incomeH, minVisibleH) else 2.dp.toPx()
                    val drawExpH = if (stat.totalExpense > 0L) max(expenseH, minVisibleH) else 2.dp.toPx()

                    drawRoundRect(
                        color = primaryColor,
                        topLeft = Offset(centerX - barWidth - gap / 2f, size.height - drawIncH),
                        size = Size(barWidth, drawIncH),
                        cornerRadius = CornerRadius(5.dp.toPx(), 5.dp.toPx())
                    )
                    drawRoundRect(
                        color = RoseUnpaid,
                        topLeft = Offset(centerX + gap / 2f, size.height - drawExpH),
                        size = Size(barWidth, drawExpH),
                        cornerRadius = CornerRadius(5.dp.toPx(), 5.dp.toPx())
                    )
                }
            }

            // Interactive period selector labels aligned with bar groups
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                visibleStats.forEach { stat ->
                    val isSel = stat.periodId == selectedStat.periodId
                    Surface(
                        color = if (isSel) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { onSelectPeriod(stat.periodId) }
                            .padding(vertical = 4.dp, horizontal = 2.dp)
                    ) {
                        Text(
                            text = stat.periodTitle,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium,
                            color = if (isSel) MaterialTheme.colorScheme.onPrimaryContainer
                            else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }

            // Selected period numeric breakdown
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = selectedStat.periodTitle,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "QRIS ${ExportUtils.formatRupiah(selectedStat.qrisIncome)} • Cash ${ExportUtils.formatRupiah(selectedStat.cashIncome)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = "+${ExportUtils.formatRupiah(selectedStat.totalIncome)}",
                            style = TabularMoneyStyle.copy(fontSize = 12.sp, color = primaryColor)
                        )
                        Text(
                            text = "-${ExportUtils.formatRupiah(selectedStat.totalExpense)}",
                            style = TabularMoneyStyle.copy(fontSize = 12.sp, color = RoseUnpaid)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ChartLegendDot(color: Color, label: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .background(color, CircleShape)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
fun CrossPeriodMemberMatrixCard(
    rows: List<CrossPeriodMemberRow>,
    periods: List<KasPeriod>,
    onOpenMembers: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (rows.isEmpty() || periods.isEmpty()) return

    var expanded by remember { mutableStateOf(false) }
    val visibleRows = if (expanded || rows.size <= 5) rows else rows.take(5)
    val horizontalScrollState = rememberScrollState()

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("cross_period_matrix_card")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.TableChart,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Column {
                        Text(
                            text = "Rekap Pembayaran Lintas Periode",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = "Kepatuhan ${rows.size} anggota di ${periods.size} periode kas & acara",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                TextButton(onClick = onOpenMembers) {
                    Text("Kelola")
                }
            }

            // Legend row
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                MatrixLegendItem(color = EmeraldMintContainer, tint = EmeraldOnMintContainer, text = "Lunas")
                MatrixLegendItem(color = TealQrisContainer, tint = TealQris, text = "Cicilan")
                MatrixLegendItem(color = AmberPendingContainer, tint = AmberPending, text = "Proses")
                MatrixLegendItem(color = RoseUnpaidContainer, tint = RoseUnpaid, text = "Belum")
            }

            // Matrix table (horizontally scrollable for many periods)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(horizontalScrollState),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Header row
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(bottom = 2.dp)
                ) {
                    Text(
                        text = "Anggota",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.width(128.dp)
                    )
                    periods.forEach { period ->
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.width(72.dp)
                        ) {
                            Text(
                                text = period.title,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (period.periodType == PeriodType.EVENT) "Acara" else "Rutin",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Text(
                        text = "Kepatuhan",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.End,
                        modifier = Modifier.width(88.dp)
                    )
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))

                visibleRows.forEach { row ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .padding(vertical = 2.dp)
                            .testTag("matrix_row_${row.memberId}")
                    ) {
                        Column(modifier = Modifier.width(128.dp)) {
                            Text(
                                text = row.memberName,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = ExportUtils.formatRupiah(row.totalPaid),
                                style = TabularMoneyStyle.copy(
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            )
                        }

                        row.cells.forEach { cell ->
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.width(72.dp)
                            ) {
                                MatrixStatusCellPill(cell = cell)
                            }
                        }

                        Column(
                            horizontalAlignment = Alignment.End,
                            modifier = Modifier.width(88.dp)
                        ) {
                            Text(
                                text = "${row.paidPeriodsCount}/${row.totalPeriodsCount} (${row.compliancePercent}%)",
                                style = TabularMoneyStyle.copy(
                                    fontSize = 12.sp,
                                    color = if (row.compliancePercent >= 80) MaterialTheme.colorScheme.primary
                                    else if (row.compliancePercent >= 40) AmberPending
                                    else RoseUnpaid
                                )
                            )
                        }
                    }
                }
            }

            if (rows.size > 5) {
                TextButton(
                    onClick = { expanded = !expanded },
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .testTag("matrix_toggle_expand_button")
                ) {
                    Text(
                        if (expanded) "Tampilkan Ringkas"
                        else "Lihat Semua Anggota (${rows.size})"
                    )
                    Spacer(Modifier.width(4.dp))
                    Icon(
                        imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun MatrixStatusCellPill(cell: CrossPeriodCell) {
    val isPartial = cell.status == PaymentStatus.UNPAID && cell.paidAmount > 0L
    when {
        cell.status == PaymentStatus.PAID -> {
            Surface(
                color = EmeraldMintContainer,
                shape = CircleShape,
                modifier = Modifier.size(28.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = "${cell.periodTitle}: Sudah Bayar",
                        tint = EmeraldOnMintContainer,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
        cell.status == PaymentStatus.PENDING_VERIFICATION -> {
            Surface(
                color = AmberPendingContainer,
                shape = CircleShape,
                modifier = Modifier.size(28.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.Schedule,
                        contentDescription = "${cell.periodTitle}: Menunggu Verifikasi",
                        tint = AmberPending,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
        isPartial -> {
            val pct = ((cell.paidAmount * 100L) / cell.targetAmount.coerceAtLeast(1L)).toInt().coerceIn(1, 99)
            Surface(
                color = TealQrisContainer,
                shape = RoundedCornerShape(50),
                modifier = Modifier.height(26.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.padding(horizontal = 8.dp)
                ) {
                    Text(
                        text = "$pct%",
                        style = TabularMoneyStyle.copy(fontSize = 10.sp, color = TealQris)
                    )
                }
            }
        }
        else -> {
            Surface(
                color = RoseUnpaidContainer,
                shape = CircleShape,
                modifier = Modifier.size(28.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "${cell.periodTitle}: Belum Bayar",
                        tint = RoseUnpaid,
                        modifier = Modifier.size(15.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun MatrixLegendItem(color: Color, tint: Color, text: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .background(color, CircleShape)
        ) {
            Box(
                modifier = Modifier
                    .size(4.dp)
                    .align(Alignment.Center)
                    .background(tint, CircleShape)
            )
        }
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
