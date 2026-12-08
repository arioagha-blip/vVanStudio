package com.example.ui.sheets

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.ui.components.GlassCard
import com.example.ui.components.SoftGlassBackdrop
import com.example.ui.theme.CashGreen
import com.example.ui.theme.GlassBorderLight
import com.example.ui.theme.GlassSurfaceElevated
import com.example.ui.theme.RoseUnpaid
import com.example.ui.theme.TabularMoneyStyle
import com.example.util.ExportUtils

/**
 * Page 4 — Catat Pemasukan / Pengeluaran Kas
 * Segmented control Pemasukan (+) / Pengeluaran (-), Nominal Rp, Judul/Keperluan,
 * Kategori + "+ Tambah" custom category inline, Tanggal Transaksi, Catatan Tambahan.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun RecordCashflowSheet(
    initialIsIncome: Boolean,
    periodId: String,
    periodTitle: String,
    categories: List<String>,
    isMutating: Boolean,
    onAddCustomCategory: (String) -> Unit,
    onSaveIncome: (periodId: String, title: String, category: String, amount: Long, dateLabel: String, note: String?) -> Unit,
    onSaveExpense: (periodId: String, title: String, category: String, amount: Long, dateLabel: String, note: String?) -> Unit,
    onDismiss: () -> Unit
) {
    BackHandler(onBack = onDismiss)

    var isIncome by remember(initialIsIncome) { mutableStateOf(initialIsIncome) }
    var amountText by remember { mutableStateOf("") }
    var title by remember { mutableStateOf("") }
    var selectedCategory by remember(categories) {
        mutableStateOf(
            if (initialIsIncome) categories.firstOrNull() ?: "Kas / Iuran"
            else categories.getOrElse(1) { categories.firstOrNull() ?: "Perlengkapan Kelas" }
        )
    }
    var showNewCatInput by remember { mutableStateOf(false) }
    var newCategoryDraft by remember { mutableStateOf("") }
    var dateLabel by remember { mutableStateOf(ExportUtils.todayDateLabel()) }
    var note by remember { mutableStateOf("") }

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
                                    text = "Catat Transaksi Kas",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Periode: $periodTitle",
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
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Segmented control Pemasukan (+) vs Pengeluaran (-)
                    GlassCard(shape = RoundedCornerShape(18.dp), containerColor = GlassSurfaceElevated) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(6.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            SegmentPill(
                                label = "Pemasukan (+)",
                                icon = Icons.Rounded.ArrowDownward,
                                selected = isIncome,
                                activeColor = CashGreen,
                                onClick = { isIncome = true },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("cashflow_segment_income")
                            )
                            SegmentPill(
                                label = "Pengeluaran (-)",
                                icon = Icons.Rounded.ArrowUpward,
                                selected = !isIncome,
                                activeColor = RoseUnpaid,
                                onClick = { isIncome = false },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("cashflow_segment_expense")
                            )
                        }
                    }

                    // Form Card
                    GlassCard {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            OutlinedTextField(
                                value = amountText,
                                onValueChange = { amountText = it.filter(Char::isDigit).take(10) },
                                label = { Text("Nominal Transaksi (Rp)") },
                                prefix = { Text("Rp ", style = TabularMoneyStyle) },
                                textStyle = TabularMoneyStyle.copy(fontSize = 20.sp),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("cashflow_amount_input")
                            )

                            OutlinedTextField(
                                value = title,
                                onValueChange = { title = it.take(80) },
                                label = {
                                    Text(
                                        if (isIncome) "Judul / Sumber Pemasukan"
                                        else "Judul / Keperluan Pengeluaran"
                                    )
                                },
                                placeholder = {
                                    Text(
                                        if (isIncome) "Contoh: Dana Usaha Kelas / Donasi Wali Kelas"
                                        else "Contoh: Beli Spidol & Penghapus Papan"
                                    )
                                },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("cashflow_title_input")
                            )

                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("Kategori", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    OutlinedButton(
                                        onClick = { showNewCatInput = !showNewCatInput },
                                        shape = RoundedCornerShape(50),
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
                                        modifier = Modifier.height(36.dp).testTag("cashflow_add_category_toggle")
                                    ) {
                                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Tambah", style = MaterialTheme.typography.labelMedium)
                                    }
                                }

                                if (showNewCatInput) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        OutlinedTextField(
                                            value = newCategoryDraft,
                                            onValueChange = { newCategoryDraft = it.take(32) },
                                            label = { Text("Nama Kategori Baru") },
                                            singleLine = true,
                                            modifier = Modifier.weight(1f).testTag("cashflow_new_category_input")
                                        )
                                        Button(
                                            onClick = {
                                                val clean = newCategoryDraft.trim()
                                                if (clean.length >= 2) {
                                                    onAddCustomCategory(clean)
                                                    selectedCategory = clean
                                                    newCategoryDraft = ""
                                                    showNewCatInput = false
                                                }
                                            },
                                            enabled = newCategoryDraft.trim().length >= 2,
                                            modifier = Modifier.height(50.dp)
                                        ) {
                                            Icon(Icons.Rounded.Check, contentDescription = "Simpan kategori")
                                        }
                                    }
                                }

                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    categories.forEach { cat ->
                                        FilterChip(
                                            selected = selectedCategory == cat,
                                            onClick = { selectedCategory = cat },
                                            label = { Text(cat) }
                                        )
                                    }
                                }
                            }

                            OutlinedTextField(
                                value = dateLabel,
                                onValueChange = { dateLabel = it.take(36) },
                                label = { Text("Tanggal Transaksi") },
                                leadingIcon = { Icon(Icons.Rounded.CalendarMonth, contentDescription = null) },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            )

                            OutlinedTextField(
                                value = note,
                                onValueChange = { note = it.take(200) },
                                label = { Text("Catatan Tambahan (Opsional)") },
                                minLines = 2,
                                maxLines = 4,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }

                    val amount = amountText.toLongOrNull() ?: 0L
                    Button(
                        onClick = {
                            val cleanNote = note.trim().ifBlank { null }
                            if (isIncome) {
                                onSaveIncome(periodId, title, selectedCategory, amount, dateLabel, cleanNote)
                            } else {
                                onSaveExpense(periodId, title, selectedCategory, amount, dateLabel, cleanNote)
                            }
                        },
                        enabled = !isMutating && title.trim().length >= 2 && amount > 0L,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isIncome) CashGreen else RoseUnpaid
                        ),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("cashflow_save_button")
                    ) {
                        Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (isIncome) "Simpan Pemasukan Kas" else "Simpan Pengeluaran Kas",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(Modifier.height(16.dp))
                }
            }
        }
    }
}

@Composable
private fun SegmentPill(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    activeColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = if (selected) activeColor else Color.Transparent,
        contentColor = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
        shape = RoundedCornerShape(14.dp),
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.fillMaxSize().padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(label, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
        }
    }
}
