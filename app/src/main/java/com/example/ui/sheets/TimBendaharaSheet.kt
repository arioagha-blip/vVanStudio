package com.example.ui.sheets

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassModalBottomSheet
import com.example.ui.components.SoftGlassBackdrop
import com.example.ui.components.StatusPillBadge
import com.example.ui.theme.EmeraldMintContainer
import com.example.ui.theme.EmeraldOnMintContainer
import com.example.ui.theme.IndigoEvent
import com.example.ui.theme.IndigoEventContainer
import com.example.ui.viewmodel.KasUiState
import com.example.util.ExportUtils

/**
 * Page 6 — Tim Bendahara
 * Copyable "User ID Anda" card, Anggota Pengelola list (Owner + Co-Treasurers),
 * and frosted bottom sheet "Tambah Bendahara" (Email or User ID input).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TimBendaharaSheet(
    state: KasUiState,
    onAddCoTreasurer: (emailOrUid: String, onSuccess: () -> Unit) -> Unit,
    onRemoveCoTreasurer: (targetUid: String) -> Unit,
    onNotify: (String) -> Unit,
    onDismiss: () -> Unit
) {
    BackHandler(onBack = onDismiss)
    val context = LocalContext.current
    val classRoom = state.workspace.classRoom
    val myUid = state.currentUserId ?: "demo-treasurer-uid"
    var showAddSheet by remember { mutableStateOf(false) }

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
                                Text("Tim Bendahara", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                                Text(
                                    text = classRoom?.name ?: "Pengelola Kas",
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
                    // User ID Anda card
                    GlassCard(modifier = Modifier.fillMaxWidth().testTag("user_id_card")) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Rounded.Badge, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Text("User ID Anda", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            }
                            Text(
                                text = "Bagikan User ID atau email akun Google Anda kepada Bendahara Utama untuk ditambahkan sebagai pengelola bersama.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = myUid,
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.testTag("my_user_id_text")
                                        )
                                        if (!state.currentUserEmail.isNullOrBlank()) {
                                            Text(
                                                text = state.currentUserEmail,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            ExportUtils.copyToClipboard(context, "User ID KasKU", myUid)
                                            onNotify("User ID disalin!")
                                        },
                                        modifier = Modifier.height(42.dp).testTag("copy_my_user_id_button")
                                    ) {
                                        Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Salin")
                                    }
                                }
                            }
                        }
                    }

                    // Anggota Pengelola List
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Anggota Pengelola",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                if (state.isClassOwner) {
                                    Button(
                                        onClick = { showAddSheet = true },
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.height(42.dp).testTag("open_add_treasurer_sheet_button")
                                    ) {
                                        Icon(Icons.Rounded.PersonAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Tambah")
                                    }
                                }
                            }

                            // Owner row
                            Surface(
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.48f),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Surface(
                                        color = MaterialTheme.colorScheme.primary,
                                        contentColor = Color.White,
                                        shape = CircleShape,
                                        modifier = Modifier.size(40.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(Icons.Rounded.AdminPanelSettings, contentDescription = null, modifier = Modifier.size(20.dp))
                                        }
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = classRoom?.treasurerName?.ifBlank { "Bendahara Utama" } ?: "Bendahara Utama",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "ID: ${classRoom?.treasurerUid ?: myUid}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    StatusPillBadge(
                                        text = "Owner",
                                        containerColor = EmeraldMintContainer,
                                        contentColor = EmeraldOnMintContainer
                                    )
                                }
                            }

                            val coList = classRoom?.coTreasurers.orEmpty()
                            if (coList.isEmpty()) {
                                Text(
                                    text = "Belum ada Bendahara Pendamping. Tambahkan rekan pengelola agar bisa ikut mencatat kas bersama.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            } else {
                                coList.forEach { co ->
                                    Surface(
                                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f),
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier.fillMaxWidth().testTag("co_treasurer_row_${co.uid}")
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Surface(
                                                color = IndigoEventContainer,
                                                contentColor = IndigoEvent,
                                                shape = CircleShape,
                                                modifier = Modifier.size(38.dp)
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Text(
                                                        text = (co.name.ifBlank { co.email.ifBlank { "B" } }).take(1).uppercase(),
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                }
                                            }
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = co.name.ifBlank { co.email.ifBlank { co.uid } },
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontWeight = FontWeight.SemiBold
                                                )
                                                Text(
                                                    text = co.email.ifBlank { "ID: ${co.uid}" },
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            if (state.isClassOwner) {
                                                IconButton(
                                                    onClick = { onRemoveCoTreasurer(co.uid) },
                                                    enabled = !state.isMutating,
                                                    modifier = Modifier.testTag("remove_co_treasurer_${co.uid}")
                                                ) {
                                                    Icon(
                                                        Icons.Rounded.Delete,
                                                        contentDescription = "Hapus bendahara",
                                                        tint = MaterialTheme.colorScheme.error
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddSheet) {
        var identifier by remember { mutableStateOf("") }
        GlassModalBottomSheet(
            onDismissRequest = { showAddSheet = false },
            modifier = Modifier.testTag("add_treasurer_bottom_sheet")
        ) {
            Text("Tambah Bendahara", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(6.dp))
            Text(
                text = "Masukkan Email akun Google rekan Anda atau User ID KasKU-nya.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(14.dp))
            OutlinedTextField(
                value = identifier,
                onValueChange = { identifier = it.take(120) },
                label = { Text("Email Google atau User ID") },
                placeholder = { Text("nama@gmail.com atau uid...") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().testTag("add_treasurer_input")
            )
            Spacer(Modifier.height(14.dp))
            Button(
                onClick = {
                    onAddCoTreasurer(identifier) {
                        showAddSheet = false
                    }
                },
                enabled = !state.isMutating && identifier.trim().length >= 4,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().height(50.dp).testTag("confirm_add_treasurer_button")
            ) {
                Text(
                    text = if (state.isMutating) "Menambahkan..." else "Tambahkan Bendahara",
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}
