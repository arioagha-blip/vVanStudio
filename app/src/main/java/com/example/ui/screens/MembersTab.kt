package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.GroupOff
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.ClassMember
import com.example.data.model.MemberBillingSlotRow
import com.example.data.model.MemberGenderFilter
import com.example.data.model.MemberPayment
import com.example.data.model.MemberStatusFilter
import com.example.data.model.PaymentMethod
import com.example.data.model.PaymentStatus
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.GlassCard
import com.example.ui.components.PaymentMethodBadge
import com.example.ui.components.PaymentStatusBadge
import com.example.ui.theme.AmberOnPendingContainer
import com.example.ui.theme.AmberPendingContainer
import com.example.ui.theme.CashGreen
import com.example.ui.theme.CashGreenContainer
import com.example.ui.theme.CashOnGreenContainer
import com.example.ui.theme.GlassSurfaceElevated
import com.example.ui.theme.TabularMoneyStyle
import com.example.ui.viewmodel.KasUiState
import com.example.util.ExportUtils

private enum class MembersSubMode(val label: String) {
    BILLING("Pencatatan Iuran"),
    DIRECTORY("Daftar Siswa")
}

/**
 * Page 3 — Daftar Siswa & Pencatatan Iuran Siswa
 * Supports gender filter pills (Total, Laki-laki, Perempuan), search FAB,
 * billing summary card with "+" button to create new bill sheet, and clickable month status chips.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MembersTab(
    state: KasUiState,
    onSearchChange: (String) -> Unit,
    onFilterSelect: (MemberStatusFilter) -> Unit,
    onGenderFilterSelect: (MemberGenderFilter) -> Unit = {},
    onPayQrisClick: (MemberPayment) -> Unit,
    onRecordCashClick: (MemberPayment) -> Unit,
    onToggleSlotPaid: (MemberPayment, Boolean) -> Unit = { _, _ -> },
    onOpenCreateBillSheet: () -> Unit = {},
    onOpenAddMember: () -> Unit = {},
    onOpenEditMember: (ClassMember) -> Unit = {},
    onDeleteMember: (ClassMember) -> Unit = {},
    onOpenReminderSheet: () -> Unit = {},
    onCopyWhatsAppReminder: () -> Unit,
    onShareWhatsAppReminder: () -> Unit,
    modifier: Modifier = Modifier
) {
    val activePeriod = state.activePeriod
    val filteredPayments = state.filteredMemberPayments
    val billingRows = state.billingSlotRows
    val filteredMembers = state.filteredMembersByGender
    val memberNumberMap = state.workspace.members.associate { it.id to it.studentNumber }
    val hasMultiMonthSlots = (activePeriod?.monthKeys?.size ?: 0) > 1

    var subMode by remember { mutableStateOf(MembersSubMode.BILLING) }
    var searchFocusedOrExpanded by remember { mutableStateOf(false) }

    Box(modifier = modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Sub-mode switcher: Pencatatan Iuran vs Daftar Siswa
                GlassCard(shape = RoundedCornerShape(16.dp), containerColor = GlassSurfaceElevated, elevation = 3.dp) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        MembersSubMode.entries.forEach { mode ->
                            val selected = subMode == mode
                            Surface(
                                color = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
                                contentColor = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(42.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { subMode = mode }
                                    .testTag("members_submode_${mode.name.lowercase()}")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(mode.label, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }

                // Active Bill Summary Card (when in Pencatatan Iuran)
                if (subMode == MembersSubMode.BILLING && activePeriod != null) {
                    GlassCard(shape = RoundedCornerShape(18.dp), containerColor = GlassSurfaceElevated) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = activePeriod.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Surface(
                                        color = MaterialTheme.colorScheme.primaryContainer,
                                        shape = RoundedCornerShape(50)
                                    ) {
                                        Text(
                                            text = activePeriod.periodScheme.label,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = "${ExportUtils.formatRupiah(activePeriod.targetAmount)} / periode • ${state.summary.paidCount}/${state.summary.totalMembers} lunas",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (state.isTreasurer) {
                                Surface(
                                    onClick = onOpenCreateBillSheet,
                                    color = MaterialTheme.colorScheme.primary,
                                    contentColor = Color.White,
                                    shape = CircleShape,
                                    modifier = Modifier.size(42.dp).testTag("members_add_bill_button")
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(Icons.Rounded.Add, contentDescription = "Buat tagihan kas baru")
                                    }
                                }
                            }
                        }
                    }
                }

                // Search Field (always available for instant filtering & Robolectric testing)
                OutlinedTextField(
                    value = state.searchQuery,
                    onValueChange = onSearchChange,
                    placeholder = { Text("Cari nama siswa...") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    trailingIcon = {
                        if (state.searchQuery.isNotEmpty()) {
                            IconButton(onClick = { onSearchChange("") }) {
                                Icon(Icons.Rounded.Clear, contentDescription = "Hapus pencarian")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("member_search_input")
                )

                // Gender Filter Pills (when in Directory mode or expanded)
                if (subMode == MembersSubMode.DIRECTORY) {
                    val totalCount = state.workspace.members.size
                    val maleCount = state.workspace.members.count { it.isMale }
                    val femaleCount = state.workspace.members.count { it.isFemale }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(MemberGenderFilter.entries) { gFilter ->
                            val cnt = when (gFilter) {
                                MemberGenderFilter.ALL -> totalCount
                                MemberGenderFilter.LAKI_LAKI -> maleCount
                                MemberGenderFilter.PEREMPUAN -> femaleCount
                            }
                            FilterChip(
                                selected = state.memberGenderFilter == gFilter,
                                onClick = { onGenderFilterSelect(gFilter) },
                                label = { Text("${gFilter.label} ($cnt)") },
                                modifier = Modifier.testTag("member_gender_filter_${gFilter.name.lowercase()}")
                            )
                        }
                    }
                } else {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(MemberStatusFilter.entries) { filter ->
                            FilterChip(
                                selected = state.memberFilter == filter,
                                onClick = { onFilterSelect(filter) },
                                label = { Text(filter.label) },
                                modifier = Modifier.testTag("member_filter_${filter.name.lowercase()}")
                            )
                        }
                    }
                }

                // WhatsApp & Email/App Reminder Strip (treasurer / full view only)
                if (!state.isMonitorOnly && subMode == MembersSubMode.BILLING) {
                    GlassCard(
                        shape = RoundedCornerShape(14.dp),
                        containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                        elevation = 1.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Pengingat Tagihan Kas",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "${state.summary.unpaidCount} belum bayar di ${activePeriod?.title ?: "periode ini"}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                IconButton(
                                    onClick = onShareWhatsAppReminder,
                                    modifier = Modifier
                                        .size(44.dp)
                                        .testTag("share_debtors_wa_button")
                                ) {
                                    Icon(Icons.Rounded.Share, contentDescription = "Bagikan pesan pengingat")
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = onCopyWhatsAppReminder,
                                    contentPadding = PaddingValues(horizontal = 10.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(44.dp)
                                        .testTag("copy_debtors_wa_button")
                                ) {
                                    Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Salin Daftar", fontSize = 12.sp, maxLines = 1, softWrap = false)
                                }
                                if (state.isTreasurer) {
                                    Button(
                                        onClick = onOpenReminderSheet,
                                        contentPadding = PaddingValues(horizontal = 10.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(44.dp)
                                            .testTag("members_send_reminder_button")
                                    ) {
                                        Icon(Icons.Rounded.NotificationsActive, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Email & App", fontSize = 12.sp, maxLines = 1, softWrap = false)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("members_lazy_column"),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 84.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (subMode == MembersSubMode.DIRECTORY) {
                    if (state.isTreasurer) {
                        item {
                            Button(
                                onClick = onOpenAddMember,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("directory_add_member_button")
                            ) {
                                Icon(Icons.Rounded.PersonAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Tambah Siswa Baru")
                            }
                        }
                    }
                    if (filteredMembers.isEmpty()) {
                        item {
                            EmptyStateCard(
                                icon = Icons.Rounded.GroupOff,
                                title = "Tidak Ada Siswa",
                                subtitle = "Tambahkan siswa atau ubah filter pencarian."
                            )
                        }
                    } else {
                        items(filteredMembers, key = { "dir_${it.id}" }) { member ->
                            GlassCard(
                                shape = RoundedCornerShape(16.dp),
                                containerColor = GlassSurfaceElevated,
                                elevation = 2.dp,
                                modifier = Modifier.fillMaxWidth().testTag("directory_member_${member.id}")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Surface(
                                        color = MaterialTheme.colorScheme.primaryContainer,
                                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                        shape = CircleShape,
                                        modifier = Modifier.size(40.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(
                                                text = member.name.take(2).uppercase(),
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = member.name,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = listOfNotNull(
                                                member.studentNumber.takeIf { it.isNotBlank() }?.let { "No. $it" },
                                                member.normalizedGenderLabel,
                                                member.email.takeIf { it.isNotBlank() }
                                            ).joinToString(" • "),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    if (state.isTreasurer) {
                                        IconButton(onClick = { onOpenEditMember(member) }) {
                                            Icon(Icons.Rounded.Edit, contentDescription = "Edit siswa")
                                        }
                                        IconButton(onClick = { onDeleteMember(member) }) {
                                            Icon(Icons.Rounded.Delete, contentDescription = "Hapus siswa", tint = MaterialTheme.colorScheme.error)
                                        }
                                    }
                                }
                            }
                        }
                    }
                } else if (hasMultiMonthSlots) {
                    if (billingRows.isEmpty()) {
                        item {
                            EmptyStateCard(
                                icon = Icons.Rounded.GroupOff,
                                title = "Tidak Ada Siswa Ditemukan",
                                subtitle = "Ubah kata kunci pencarian atau filter status untuk melihat siswa lainnya."
                            )
                        }
                    } else {
                        items(billingRows, key = { "row_${it.member.id}" }) { row ->
                            MultiMonthMemberBillingCard(
                                row = row,
                                isTreasurer = state.isTreasurer,
                                onToggleSlotPaid = onToggleSlotPaid,
                                onPayQris = onPayQrisClick,
                                onRecordCash = onRecordCashClick
                            )
                        }
                    }
                } else {
                    if (filteredPayments.isEmpty()) {
                        item {
                            EmptyStateCard(
                                icon = Icons.Rounded.GroupOff,
                                title = "Tidak Ada Anggota Ditemukan",
                                subtitle = "Ubah kata kunci pencarian atau filter status untuk melihat anggota lainnya."
                            )
                        }
                    } else {
                        items(filteredPayments, key = { it.id }) { payment ->
                            MemberPaymentCard(
                                payment = payment,
                                studentNumber = memberNumberMap[payment.memberId] ?: "",
                                isTreasurer = state.isTreasurer,
                                onPayQris = { onPayQrisClick(payment) },
                                onRecordCash = { onRecordCashClick(payment) }
                            )
                        }
                    }
                }
            }
        }

        // Floating Search / Quick Filter FAB
        FloatingActionButton(
            onClick = {
                searchFocusedOrExpanded = !searchFocusedOrExpanded
                if (!searchFocusedOrExpanded && state.searchQuery.isNotEmpty()) {
                    onSearchChange("")
                }
            },
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = Color.White,
            shape = CircleShape,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp)
                .testTag("members_search_fab")
        ) {
            Icon(
                imageVector = if (state.searchQuery.isNotEmpty()) Icons.Rounded.Clear else Icons.Rounded.Search,
                contentDescription = "Cari siswa"
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MultiMonthMemberBillingCard(
    row: MemberBillingSlotRow,
    isTreasurer: Boolean,
    onToggleSlotPaid: (MemberPayment, Boolean) -> Unit,
    onPayQris: (MemberPayment) -> Unit,
    onRecordCash: (MemberPayment) -> Unit
) {
    val firstUnpaid = row.slotPayments.firstOrNull { it.paymentStatus == PaymentStatus.UNPAID }
    val firstPendingOrUnpaid = row.slotPayments.firstOrNull { it.paymentStatus != PaymentStatus.PAID }

    GlassCard(
        shape = RoundedCornerShape(18.dp),
        containerColor = GlassSurfaceElevated,
        elevation = 3.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("member_card_${row.member.id}")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = row.member.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Terkumpul: ${ExportUtils.formatRupiah(row.totalPaid)} / ${ExportUtils.formatRupiah(row.totalTarget)}",
                        style = TabularMoneyStyle.copy(fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    )
                }
                val statusLabel = if (row.isFullyPaid) PaymentStatus.PAID else if (row.slotPayments.any { it.paymentStatus == PaymentStatus.PENDING_VERIFICATION }) PaymentStatus.PENDING_VERIFICATION else PaymentStatus.UNPAID
                PaymentStatusBadge(status = statusLabel)
            }

            // Month status chips (Des, Jan, Feb, ...)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                row.slotPayments.forEach { slot ->
                    val paid = slot.paymentStatus == PaymentStatus.PAID
                    val pending = slot.paymentStatus == PaymentStatus.PENDING_VERIFICATION
                    val chipBg = when {
                        paid -> CashGreenContainer
                        pending -> AmberPendingContainer
                        else -> Color.White.copy(alpha = 0.85f)
                    }
                    val chipFg = when {
                        paid -> CashOnGreenContainer
                        pending -> AmberOnPendingContainer
                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                    }
                    Surface(
                        color = chipBg,
                        contentColor = chipFg,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(
                            1.dp,
                            if (paid) CashGreen.copy(alpha = 0.4f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
                        ),
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(enabled = isTreasurer) {
                                onToggleSlotPaid(slot, !paid)
                            }
                            .testTag("slot_chip_${slot.id}")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            if (paid) {
                                Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(14.dp), tint = CashGreen)
                            } else if (pending) {
                                Icon(Icons.Rounded.Schedule, contentDescription = null, modifier = Modifier.size(14.dp))
                            }
                            Text(
                                text = slot.monthLabel ?: slot.periodId,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }

            if (firstPendingOrUnpaid != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (firstUnpaid != null) {
                        OutlinedButton(
                            onClick = { onPayQris(firstUnpaid) },
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp)
                                .testTag("pay_qris_btn_${row.member.id}")
                        ) {
                            Icon(Icons.Rounded.QrCode2, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Bayar via QRIS")
                        }
                    }
                    if (isTreasurer) {
                        Button(
                            onClick = { onRecordCash(firstPendingOrUnpaid) },
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp)
                                .testTag("record_cash_btn_${row.member.id}")
                        ) {
                            Icon(Icons.Rounded.Payments, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Catat Cash")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MemberPaymentCard(
    payment: MemberPayment,
    studentNumber: String,
    isTreasurer: Boolean,
    onPayQris: () -> Unit,
    onRecordCash: () -> Unit
) {
    val status = payment.paymentStatus
    val initials = payment.memberName
        .split(" ")
        .filter { it.isNotBlank() }
        .take(2)
        .joinToString("") { it.first().uppercase() }
        .ifBlank { "?" }

    GlassCard(
        shape = RoundedCornerShape(18.dp),
        containerColor = GlassSurfaceElevated,
        elevation = 3.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("member_card_${payment.memberId}")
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
                    color = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    shape = CircleShape,
                    modifier = Modifier.size(44.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = initials,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = payment.memberName,
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (studentNumber.isNotBlank()) {
                            Text(
                                text = "#$studentNumber",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    val amountText = if (payment.paidAmount > 0L && status != PaymentStatus.PAID) {
                        "Terkumpul ${ExportUtils.formatRupiah(payment.paidAmount)} / ${ExportUtils.formatRupiah(payment.targetAmount)}"
                    } else {
                        "Tagihan: ${ExportUtils.formatRupiah(payment.targetAmount)}"
                    }
                    Text(
                        text = amountText,
                        style = TabularMoneyStyle.copy(
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    )
                }

                Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    PaymentStatusBadge(status = status)
                    if (payment.paidAtLabel.isNotBlank() && payment.paidAtLabel != "-") {
                        Text(
                            text = payment.paidAtLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            if (payment.paymentMethod != PaymentMethod.NONE || !payment.rejectionReason.isNullOrBlank()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    PaymentMethodBadge(method = payment.paymentMethod)
                    if (!payment.rejectionReason.isNullOrBlank()) {
                        Text(
                            text = "Ditolak: ${payment.rejectionReason}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            if (status != PaymentStatus.PAID) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (status == PaymentStatus.UNPAID) {
                        OutlinedButton(
                            onClick = onPayQris,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("pay_qris_btn_${payment.memberId}")
                        ) {
                            Icon(Icons.Rounded.QrCode2, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Bayar via QRIS")
                        }
                    }
                    if (isTreasurer) {
                        Button(
                            onClick = onRecordCash,
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("record_cash_btn_${payment.memberId}")
                        ) {
                            Icon(Icons.Rounded.Payments, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Catat Bayar Cash")
                        }
                    }
                }
            }
        }
    }
}
