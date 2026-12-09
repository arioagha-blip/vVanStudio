package com.example.ui.sheets

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.EmeraldMintContainer
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.GlassBorderLight
import com.example.ui.theme.GlassSheetBackground
import com.example.ui.theme.GlassSurfaceSubtle
import com.example.ui.theme.LocalDashboardTheme
import com.example.util.ExportUtils
import com.example.util.ImageUtils
import kotlinx.coroutines.launch

@Composable
fun ProfileAvatarBadge(
    displayName: String?,
    photoBase64: String?,
    modifier: Modifier = Modifier,
    size: Dp = 36.dp,
    borderColor: Color = EmeraldPrimary.copy(alpha = 0.4f),
    textStyle: TextStyle = MaterialTheme.typography.labelLarge
) {
    val decodedPhoto = remember(photoBase64) { ImageUtils.decodeBase64ToImageBitmap(photoBase64) }
    val initial = (displayName?.trim()?.takeIf { it.isNotEmpty() } ?: "K").take(1).uppercase()

    Surface(
        color = EmeraldMintContainer,
        shape = CircleShape,
        border = BorderStroke(1.5.dp, borderColor),
        modifier = modifier.size(size)
    ) {
        if (decodedPhoto != null) {
            Image(
                bitmap = decodedPhoto,
                contentDescription = "Foto profil ${displayName ?: "Pengguna"}",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .clip(CircleShape)
            )
        } else {
            Box(contentAlignment = Alignment.Center) {
                Text(
                    text = initial,
                    style = textStyle,
                    fontWeight = FontWeight.ExtraBold,
                    color = EmeraldPrimary
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileEditorSheet(
    displayName: String?,
    userEmail: String?,
    userUid: String?,
    photoBase64: String?,
    isSaving: Boolean,
    onSaveProfile: (name: String, photoBase64: String?, onDone: () -> Unit) -> Unit,
    onOpenTeamSheet: (() -> Unit)? = null,
    onNotify: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val themePalette = LocalDashboardTheme.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var nameInput by remember(displayName, userEmail) {
        mutableStateOf(
            displayName?.trim()?.takeIf { it.isNotEmpty() }
                ?: userEmail?.substringBefore("@")
                ?: "Pengguna KasKU"
        )
    }
    var editedPhotoBase64 by remember(photoBase64) { mutableStateOf(photoBase64) }
    var isProcessingPhoto by remember { mutableStateOf(false) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            isProcessingPhoto = true
            scope.launch {
                val res = ImageUtils.uriToCompressedAvatarBase64(context, uri)
                res.onSuccess { encoded ->
                    editedPhotoBase64 = encoded
                    onNotify("Foto siap disimpan. Ketuk Simpan Profil.")
                }.onFailure { err ->
                    onNotify(err.localizedMessage ?: "Gagal memproses foto dari galeri.")
                }
                isProcessingPhoto = false
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = themePalette.sheetSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
                .testTag("profile_editor_sheet"),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = "Profil & Foto Akun",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Ubah foto profil dari galeri atau file perangkat serta sesuaikan nama tampilan Anda.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            // Avatar Preview + Camera Badge
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(contentAlignment = Alignment.BottomEnd) {
                    ProfileAvatarBadge(
                        displayName = nameInput,
                        photoBase64 = editedPhotoBase64,
                        size = 92.dp,
                        borderColor = themePalette.primary.copy(alpha = 0.65f),
                        textStyle = MaterialTheme.typography.headlineMedium,
                        modifier = Modifier.testTag("profile_editor_avatar_preview")
                    )
                    Surface(
                        color = themePalette.primary,
                        shape = CircleShape,
                        border = BorderStroke(2.dp, Color.White),
                        onClick = {
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        modifier = Modifier.size(34.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            if (isProcessingPhoto) {
                                CircularProgressIndicator(
                                    color = Color.White,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(16.dp)
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.CameraAlt,
                                    contentDescription = "Ganti foto profil",
                                    tint = Color.White,
                                    modifier = Modifier.size(17.dp)
                                )
                            }
                        }
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = {
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        enabled = !isProcessingPhoto && !isSaving,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("profile_pick_photo_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PhotoLibrary,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (editedPhotoBase64.isNullOrBlank()) "Pilih Foto dari Galeri / File"
                            else "Ganti Foto",
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    if (!editedPhotoBase64.isNullOrBlank()) {
                        TextButton(
                            onClick = { editedPhotoBase64 = null },
                            enabled = !isProcessingPhoto && !isSaving,
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("profile_remove_photo_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = "Hapus",
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            }

            OutlinedTextField(
                value = nameInput,
                onValueChange = { if (it.length <= 80) nameInput = it },
                label = { Text("Nama Tampilan") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("profile_name_input")
            )

            // Account email & User ID info card
            Surface(
                color = themePalette.cardSurface,
                shape = RoundedCornerShape(themePalette.smallCornerRadius),
                border = BorderStroke(1.dp, themePalette.cardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Badge,
                        contentDescription = null,
                        tint = themePalette.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        if (!userEmail.isNullOrBlank()) {
                            Text(
                                text = userEmail,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (!userUid.isNullOrBlank()) {
                            Text(
                                text = "ID: $userUid",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    if (!userUid.isNullOrBlank()) {
                        IconButton(
                            onClick = {
                                ExportUtils.copyToClipboard(context, "User ID KasKU", userUid)
                                onNotify("User ID disalin!")
                            },
                            modifier = Modifier.testTag("profile_copy_uid_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ContentCopy,
                                contentDescription = "Salin User ID",
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            if (onOpenTeamSheet != null) {
                OutlinedButton(
                    onClick = {
                        onDismiss()
                        onOpenTeamSheet()
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("profile_open_team_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Groups,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("Kelola Tim Bendahara")
                }
            }

            Button(
                onClick = {
                    onSaveProfile(nameInput, editedPhotoBase64) {
                        onDismiss()
                    }
                },
                enabled = nameInput.trim().isNotEmpty() && !isProcessingPhoto && !isSaving,
                colors = ButtonDefaults.buttonColors(containerColor = themePalette.primary),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("profile_save_button")
            ) {
                if (isSaving) {
                    CircularProgressIndicator(
                        color = Color.White,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("Menyimpan...")
                } else {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("Simpan Profil", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
