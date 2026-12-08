package com.example.ui

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.rounded.AddBusiness
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.GroupAdd
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Login
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ads.AdMobBannerBar
import com.example.ads.AdMobManager
import com.example.ads.PremiumThemeUnlockDialog
import com.example.data.firebase.onGoogleSignInClicked
import com.example.data.firebase.signOutGoogle
import com.example.data.model.AppMode
import com.example.data.model.ClassMember
import com.example.data.model.MemberPayment
import com.example.data.model.PaymentConfirmation
import com.example.data.model.QrisSubmission
import com.example.data.model.ReportBackgroundPreset
import com.example.data.model.SharedReport
import com.example.ui.components.DashboardThemePickerSheet
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.KasKuLogoMark
import com.example.ui.components.SoftGlassBackdrop
import com.example.ui.screens.DashboardTab
import com.example.ui.screens.HistoryTab
import com.example.ui.screens.MembersTab
import com.example.ui.screens.RoleOnboardingScreen
import com.example.ui.screens.TreasurerPanelTab
import com.example.ui.screens.TreasurerSection
import com.example.ui.sheets.BackupExportSheet
import com.example.ui.sheets.BillReminderSheet
import com.example.ui.sheets.CashPaymentDialog
import com.example.ui.sheets.ClassSelectorBottomSheet
import com.example.ui.sheets.CreateBillSheet
import com.example.ui.sheets.CreateLiveClassDialog
import com.example.ui.sheets.FirebaseGuideDialog
import com.example.ui.sheets.JoinLiveClassDialog
import com.example.ui.sheets.MemberEditorDialog
import com.example.ui.sheets.ProfileAvatarBadge
import com.example.ui.sheets.ProfileEditorSheet
import com.example.ui.sheets.QrisPaymentSheet
import com.example.ui.sheets.RecordCashflowSheet
import com.example.ui.sheets.RejectConfirmationDialog
import com.example.ui.sheets.RejectQrisDialog
import com.example.ui.sheets.ShareReportDialog
import com.example.ui.sheets.TimBendaharaSheet
import com.example.ui.theme.AmberOnPendingContainer
import com.example.ui.theme.AmberPending
import com.example.ui.theme.AmberPendingContainer
import com.example.ui.theme.DashboardThemePreset
import com.example.ui.theme.EmeraldMintContainer
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.GlassSurfaceElevated
import com.example.ui.viewmodel.KasKelasViewModel
import com.example.util.ExportUtils
import com.example.util.ReminderNotificationHelper

enum class AppTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    DASHBOARD("Ringkasan", Icons.Rounded.Dashboard, Icons.Outlined.Dashboard),
    MEMBERS("Anggota", Icons.Rounded.Group, Icons.Outlined.Group),
    HISTORY("Riwayat", Icons.Rounded.ReceiptLong, Icons.Outlined.ReceiptLong),
    TREASURER("Bendahara", Icons.Rounded.AdminPanelSettings, Icons.Outlined.AdminPanelSettings)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KasKelasApp(
    viewModel: KasKelasViewModel,
    userEmail: String?,
    onOpenTutorial: () -> Unit = {}
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val adState by AdMobManager.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(viewModel) {
        viewModel.snackbarEvents.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    val showTreasurerTab = !state.isMonitorOnly &&
        (state.isTreasurer || state.appMode == AppMode.DEMO_LOCAL)
    val visibleTabs = remember(showTreasurerTab) {
        if (showTreasurerTab) AppTab.entries
        else listOf(AppTab.DASHBOARD, AppTab.MEMBERS, AppTab.HISTORY)
    }

    var currentTab by remember { mutableStateOf(AppTab.DASHBOARD) }
    var treasurerInitialSection by remember { mutableStateOf(TreasurerSection.VERIFY_QRIS) }
    var isSigningIn by remember { mutableStateOf(false) }

    LaunchedEffect(showTreasurerTab) {
        if (!showTreasurerTab && currentTab == AppTab.TREASURER) {
            currentTab = AppTab.DASHBOARD
        }
    }

    // Modal / Page / Bottom Sheet states
    var qrisPaymentTarget by remember { mutableStateOf<MemberPayment?>(null) }
    var cashPaymentTarget by remember { mutableStateOf<MemberPayment?>(null) }
    var rejectSubmissionTarget by remember { mutableStateOf<QrisSubmission?>(null) }
    var rejectConfirmationTarget by remember { mutableStateOf<PaymentConfirmation?>(null) }
    var activeShareReportTarget by remember { mutableStateOf<SharedReport?>(null) }
    var showCreatePeriodDialog by remember { mutableStateOf(false) }
    var memberEditorTarget by remember { mutableStateOf<Pair<Boolean, ClassMember?>?>(null) }
    var showCreateLiveClassDialog by remember { mutableStateOf(false) }
    var showJoinLiveClassDialog by remember { mutableStateOf(false) }
    var showGuideDialog by remember { mutableStateOf(false) }
    var showThemePickerSheet by remember { mutableStateOf(false) }
    var unlockThemeTarget by remember { mutableStateOf<DashboardThemePreset?>(null) }
    var showOverflowMenu by remember { mutableStateOf(false) }
    var showClassSelectorSheet by remember { mutableStateOf(false) }
    var cashflowSheetIsIncome by remember { mutableStateOf<Boolean?>(null) }
    var showBackupExportSheet by remember { mutableStateOf(false) }
    var showTeamSheet by remember { mutableStateOf(false) }
    var showProfileSheet by remember { mutableStateOf(false) }
    var showReminderSheet by remember { mutableStateOf(false) }
    var pendingNotificationAction by remember { mutableStateOf<(() -> Unit)?>(null) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { _ ->
        pendingNotificationAction?.invoke()
        pendingNotificationAction = null
    }

    LaunchedEffect(state.workspace.reminders.firstOrNull()?.id, state.currentUserId) {
        val latest = state.workspace.reminders.firstOrNull() ?: return@LaunchedEffect
        ReminderNotificationHelper.ensureChannel(context)
        val shouldNotify = ReminderNotificationHelper.markReminderSeenAndCheckShouldNotify(context, latest.id)
        if (shouldNotify && latest.channel != "EMAIL" && latest.sentByUid != state.currentUserId) {
            ReminderNotificationHelper.postReminderNotification(
                context = context,
                reminderId = latest.id,
                title = latest.title,
                body = latest.message
            )
        }
    }

    BackHandler(enabled = currentTab != AppTab.DASHBOARD) {
        currentTab = AppTab.DASHBOARD
    }

    val startGoogleSignIn: () -> Unit = {
        isSigningIn = true
        onGoogleSignInClicked(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = {
                isSigningIn = false
                viewModel.emitSnackbar("Berhasil masuk dengan akun Google!")
            },
            onAuthError = { err ->
                isSigningIn = false
                viewModel.emitSnackbar(err)
            },
            scope = scope,
            onAuthCancelled = {
                isSigningIn = false
                viewModel.emitSnackbar("Login Google dibatalkan.")
            }
        )
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        SoftGlassBackdrop(modifier = Modifier.fillMaxSize()) {
            Scaffold(
                containerColor = Color.Transparent,
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                topBar = {
                    TopAppBar(
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = GlassSurfaceElevated,
                            titleContentColor = MaterialTheme.colorScheme.onSurface
                        ),
                        title = {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                KasKuLogoMark(
                                    size = 32.dp,
                                    cornerRadius = 10.dp,
                                    modifier = Modifier.testTag("topbar_kasku_logo")
                                )
                                Column {
                                    Text(
                                        text = "KasKU",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        val isLive = state.appMode == AppMode.FIREBASE_LIVE
                                        Surface(
                                            color = if (isLive) MaterialTheme.colorScheme.primaryContainer
                                            else MaterialTheme.colorScheme.surfaceVariant,
                                            shape = RoundedCornerShape(50),
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(50))
                                                .clickable {
                                                    if (state.currentUserId != null) {
                                                        viewModel.switchMode(
                                                            if (isLive) AppMode.DEMO_LOCAL else AppMode.FIREBASE_LIVE
                                                        )
                                                    } else {
                                                        showGuideDialog = true
                                                    }
                                                }
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                                            ) {
                                                Icon(
                                                    imageVector = if (isLive) Icons.Rounded.CloudDone else Icons.Rounded.CloudOff,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(11.dp),
                                                    tint = if (isLive) MaterialTheme.colorScheme.primary
                                                    else MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                                Text(
                                                    text = if (isLive) "Online" else "Demo",
                                                    style = MaterialTheme.typography.labelSmall.copy(
                                                        fontSize = 10.sp,
                                                        letterSpacing = 0.sp
                                                    ),
                                                    fontWeight = FontWeight.SemiBold,
                                                    maxLines = 1,
                                                    softWrap = false
                                                )
                                            }
                                        }

                                        // Role chip (tap in Demo Mode to toggle Anggota/Bendahara)
                                        Surface(
                                            color = when {
                                                state.isMonitorOnly -> com.example.ui.theme.TealQrisContainer
                                                state.isTreasurer -> MaterialTheme.colorScheme.secondaryContainer
                                                else -> MaterialTheme.colorScheme.surfaceVariant
                                            },
                                            shape = RoundedCornerShape(50),
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(50))
                                                .clickable(enabled = state.appMode == AppMode.DEMO_LOCAL && !state.isMonitorOnly) {
                                                    viewModel.toggleDemoRole()
                                                }
                                                .testTag("role_badge_chip")
                                        ) {
                                            Text(
                                                text = when {
                                                    state.isMonitorOnly -> "Monitor"
                                                    state.isTreasurer -> "Bendahara"
                                                    else -> "Anggota"
                                                },
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontSize = 10.sp,
                                                    letterSpacing = 0.sp
                                                ),
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 1,
                                                softWrap = false,
                                                color = when {
                                                    state.isMonitorOnly -> com.example.ui.theme.TealOnQrisContainer
                                                    state.isTreasurer -> MaterialTheme.colorScheme.onSecondaryContainer
                                                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                                                },
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        },
                        actions = {
                            if (state.currentUserId == null) {
                                TextButton(
                                    onClick = startGoogleSignIn,
                                    enabled = !isSigningIn,
                                    modifier = Modifier.testTag("login_bendahara_button")
                                ) {
                                    if (isSigningIn) {
                                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                    } else {
                                        Icon(Icons.Rounded.Login, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Login Google")
                                    }
                                }
                            } else {
                                // Profile Avatar Button (48dp minimum touch target)
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(CircleShape)
                                        .clickable(onClickLabel = "Edit foto & profil akun") {
                                            showProfileSheet = true
                                        }
                                        .testTag("topbar_profile_avatar")
                                ) {
                                    ProfileAvatarBadge(
                                        displayName = state.currentUserName ?: userEmail,
                                        photoBase64 = state.currentUserPhotoBase64,
                                        size = 34.dp,
                                        borderColor = EmeraldPrimary.copy(alpha = 0.4f)
                                    )
                                }
                            }

                            IconButton(
                                onClick = { showThemePickerSheet = true },
                                modifier = Modifier.testTag("topbar_theme_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Palette,
                                    contentDescription = "Pilih warna tema dashboard",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }

                            Box {
                                IconButton(
                                    onClick = { showOverflowMenu = true },
                                    modifier = Modifier.testTag("topbar_menu_button")
                                ) {
                                    Icon(Icons.Rounded.MoreVert, contentDescription = "Menu lainnya")
                                }
                                DropdownMenu(
                                    expanded = showOverflowMenu,
                                    onDismissRequest = { showOverflowMenu = false }
                                ) {
                                    if (state.currentUserId != null) {
                                        DropdownMenuItem(
                                            text = { Text("Edit Profil & Foto") },
                                            leadingIcon = { Icon(Icons.Rounded.Person, contentDescription = null) },
                                            onClick = {
                                                showOverflowMenu = false
                                                showProfileSheet = true
                                            }
                                        )
                                    }
                                    DropdownMenuItem(
                                        text = { Text("Ganti Warna Dashboard (${state.dashboardTheme.displayName})") },
                                        leadingIcon = {
                                            Icon(
                                                Icons.Rounded.Palette,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary
                                            )
                                        },
                                        onClick = {
                                            showOverflowMenu = false
                                            showThemePickerSheet = true
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Tim Bendahara") },
                                        leadingIcon = { Icon(Icons.Rounded.Groups, contentDescription = null) },
                                        onClick = {
                                            showOverflowMenu = false
                                            showTeamSheet = true
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Backup & Ekspor (PDF/Excel)") },
                                        leadingIcon = { Icon(Icons.Rounded.Backup, contentDescription = null) },
                                        onClick = {
                                            showOverflowMenu = false
                                            showBackupExportSheet = true
                                        }
                                    )
                                    if (state.appMode == AppMode.DEMO_LOCAL) {
                                        DropdownMenuItem(
                                            text = {
                                                Text(
                                                    if (state.isTreasurer) "Simulasi: Beralih ke Anggota"
                                                    else "Simulasi: Beralih ke Bendahara"
                                                )
                                            },
                                            leadingIcon = { Icon(Icons.Rounded.SwapHoriz, contentDescription = null) },
                                            onClick = {
                                                showOverflowMenu = false
                                                viewModel.toggleDemoRole()
                                            }
                                        )
                                    }
                                    if (state.currentUserId != null) {
                                        DropdownMenuItem(
                                            text = {
                                                Text(
                                                    if (state.appMode == AppMode.FIREBASE_LIVE) "Buka Mode Demo Lokal"
                                                    else "Kembali ke Kelas Online"
                                                )
                                            },
                                            leadingIcon = { Icon(Icons.Rounded.SwapHoriz, contentDescription = null) },
                                            onClick = {
                                                showOverflowMenu = false
                                                viewModel.switchMode(
                                                    if (state.appMode == AppMode.FIREBASE_LIVE) AppMode.DEMO_LOCAL
                                                    else AppMode.FIREBASE_LIVE
                                                )
                                            }
                                        )
                                        DropdownMenuItem(
                                            text = { Text("Buat Kelas Online Baru") },
                                            leadingIcon = { Icon(Icons.Rounded.AddBusiness, contentDescription = null) },
                                            onClick = {
                                                showOverflowMenu = false
                                                showCreateLiveClassDialog = true
                                            }
                                        )
                                        DropdownMenuItem(
                                            text = { Text("Buka Link / Kode Monitor") },
                                            leadingIcon = { Icon(Icons.Rounded.GroupAdd, contentDescription = null) },
                                            onClick = {
                                                showOverflowMenu = false
                                                showJoinLiveClassDialog = true
                                            }
                                        )
                                        if (state.isMonitorLinkMode && state.isClassOwner) {
                                            DropdownMenuItem(
                                                text = { Text("Kembali ke Panel Bendahara") },
                                                leadingIcon = { Icon(Icons.Rounded.AdminPanelSettings, contentDescription = null) },
                                                onClick = {
                                                    showOverflowMenu = false
                                                    viewModel.exitMonitorLinkMode()
                                                }
                                            )
                                        }
                                        if (state.myClasses.size > 1) {
                                            HorizontalDivider()
                                            state.myClasses.forEach { cls ->
                                                DropdownMenuItem(
                                                    text = { Text("Kelas: ${cls.name}") },
                                                    onClick = {
                                                        showOverflowMenu = false
                                                        viewModel.selectClass(cls.id)
                                                    }
                                                )
                                            }
                                        }
                                        HorizontalDivider()
                                        DropdownMenuItem(
                                            text = { Text("Keluar Akun Google") },
                                            leadingIcon = { Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null) },
                                            onClick = {
                                                showOverflowMenu = false
                                                signOutGoogle(credentialManager, scope) {
                                                    viewModel.emitSnackbar("Anda telah keluar dari akun Google.")
                                                }
                                            }
                                        )
                                    }
                                    DropdownMenuItem(
                                        text = { Text("Tutorial Singkat KasKU") },
                                        leadingIcon = { Icon(Icons.Rounded.School, contentDescription = null) },
                                        onClick = {
                                            showOverflowMenu = false
                                            onOpenTutorial()
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Panduan Firebase & Keamanan") },
                                        leadingIcon = { Icon(Icons.AutoMirrored.Rounded.HelpOutline, contentDescription = null) },
                                        onClick = {
                                            showOverflowMenu = false
                                            showGuideDialog = true
                                        }
                                    )
                                    val privacyUrl = stringResource(com.example.R.string.privacy_policy_url)
                                    val privacyLabel = stringResource(com.example.R.string.menu_privacy_policy)
                                    DropdownMenuItem(
                                        text = { Text(privacyLabel) },
                                        leadingIcon = { Icon(Icons.Rounded.PrivacyTip, contentDescription = null) },
                                        onClick = {
                                            showOverflowMenu = false
                                            runCatching {
                                                context.startActivity(
                                                    Intent(Intent.ACTION_VIEW, Uri.parse(privacyUrl))
                                                )
                                            }.onFailure {
                                                viewModel.emitSnackbar("Buka $privacyUrl di browser perangkat Anda.")
                                            }
                                        }
                                    )
                                    if (adState.isPrivacyOptionsRequired) {
                                        DropdownMenuItem(
                                            text = { Text("Preferensi Privasi Iklan") },
                                            leadingIcon = { Icon(Icons.Rounded.PrivacyTip, contentDescription = null) },
                                            onClick = {
                                                showOverflowMenu = false
                                                val activity = context.findActivity()
                                                if (activity != null) {
                                                    AdMobManager.showPrivacyOptionsForm(activity) { errMsg ->
                                                        if (errMsg != null) {
                                                            viewModel.emitSnackbar("Gagal membuka opsi privasi: $errMsg")
                                                        }
                                                    }
                                                }
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    )
                },
                bottomBar = {
                    if (!useRail) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            AdMobBannerBar(
                                isOnline = state.isOnline,
                                adState = adState
                            )
                            NavigationBar(
                                containerColor = GlassSurfaceElevated,
                                windowInsets = WindowInsets.navigationBars
                            ) {
                                visibleTabs.forEach { tab ->
                                    val selected = currentTab == tab
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = { currentTab = tab },
                                        icon = {
                                            TabIconWithBadge(
                                                tab = tab,
                                                selected = selected,
                                                pendingCount = state.totalPendingVerificationCount,
                                                showBadge = state.isTreasurer
                                            )
                                        },
                                        label = { Text(tab.label, maxLines = 1) },
                                        modifier = Modifier.testTag("nav_tab_${tab.name.lowercase()}")
                                    )
                                }
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    if (useRail) {
                        NavigationRail(
                            containerColor = GlassSurfaceElevated,
                            modifier = Modifier.fillMaxHeight()
                        ) {
                            Spacer(Modifier.height(12.dp))
                            visibleTabs.forEach { tab ->
                                val selected = currentTab == tab
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { currentTab = tab },
                                    icon = {
                                        TabIconWithBadge(
                                            tab = tab,
                                            selected = selected,
                                            pendingCount = state.totalPendingVerificationCount,
                                            showBadge = state.isTreasurer
                                        )
                                    },
                                    label = { Text(tab.label) },
                                    modifier = Modifier.testTag("rail_tab_${tab.name.lowercase()}")
                                )
                            }
                        }
                    }

                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.TopCenter
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .widthIn(max = 840.dp)
                        ) {
                            Column(modifier = Modifier.fillMaxSize()) {
                                if (!state.isOnline) {
                                    Surface(
                                        color = AmberPendingContainer,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("offline_status_banner")
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 16.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.CloudOff,
                                                contentDescription = null,
                                                tint = AmberPending,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Text(
                                                text = "Mode Offline — Data cache tersedia, perubahan akan sinkron otomatis saat terhubung.",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = AmberOnPendingContainer,
                                                fontWeight = FontWeight.Medium
                                            )
                                        }
                                    }
                                }

                                if (state.isMonitorOnly && state.workspace.classRoom != null) {
                                    Surface(
                                        color = com.example.ui.theme.TealQrisContainer,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("monitor_mode_banner")
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 16.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Visibility,
                                                contentDescription = null,
                                                tint = com.example.ui.theme.TealQris,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Text(
                                                text = "Mode Monitor Anggota — Hanya pemantauan & pembayaran QRIS",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = com.example.ui.theme.TealOnQrisContainer,
                                                fontWeight = FontWeight.Medium,
                                                modifier = Modifier.weight(1f)
                                            )
                                            if (state.isClassOwner || (state.appMode == AppMode.DEMO_LOCAL && state.isMonitorLinkMode)) {
                                                TextButton(
                                                    onClick = viewModel::exitMonitorLinkMode,
                                                    modifier = Modifier.testTag("exit_monitor_mode_button")
                                                ) {
                                                    Text("Panel Bendahara", style = MaterialTheme.typography.labelSmall)
                                                }
                                            }
                                        }
                                    }
                                }

                                Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                                    when {
                                        state.isLoading -> {
                                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                                Column(
                                                    horizontalAlignment = Alignment.CenterHorizontally,
                                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                                ) {
                                                    CircularProgressIndicator()
                                                    Text("Menyinkronkan data kas kelas...", style = MaterialTheme.typography.bodyMedium)
                                                }
                                            }
                                        }
                                        state.errorMessage != null -> {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .padding(20.dp),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                                    EmptyStateCard(
                                                        icon = Icons.Rounded.ErrorOutline,
                                                        title = "Gagal Memuat Data Cloud",
                                                        subtitle = state.errorMessage ?: "Terjadi kesalahan jaringan."
                                                    )
                                                    TextButton(
                                                        onClick = { viewModel.switchMode(AppMode.DEMO_LOCAL) },
                                                        modifier = Modifier.align(Alignment.CenterHorizontally)
                                                    ) {
                                                        Text("Beralih ke Mode Demo Lokal")
                                                    }
                                                }
                                            }
                                        }
                                        state.appMode == AppMode.FIREBASE_LIVE && state.workspace.classRoom == null -> {
                                            RoleOnboardingScreen(
                                                userName = state.currentUserName,
                                                userEmail = userEmail,
                                                userPhotoBase64 = state.currentUserPhotoBase64,
                                                onEditProfileClick = { showProfileSheet = true },
                                                onCreateClassClick = { showCreateLiveClassDialog = true },
                                                onJoinClassClick = { showJoinLiveClassDialog = true },
                                                onOpenDemoSandbox = { viewModel.switchMode(AppMode.DEMO_LOCAL) },
                                                onSignOutClick = {
                                                    signOutGoogle(credentialManager, scope) {
                                                        viewModel.emitSnackbar("Anda telah keluar dari akun Google.")
                                                    }
                                                }
                                            )
                                        }
                                        else -> {
                                            when (currentTab) {
                                                AppTab.DASHBOARD -> DashboardTab(
                                                    state = state,
                                                    onSelectPeriod = viewModel::selectPeriod,
                                                    onToggleSummaryScope = viewModel::setSummaryScopeAll,
                                                    onSelectThemePreset = viewModel::selectDashboardTheme,
                                                    onRequestUnlockTheme = { preset -> unlockThemeTarget = preset },
                                                    onOpenThemePicker = { showThemePickerSheet = true },
                                                    onUpdateWebMonitorUrl = viewModel::updateWebMonitorBaseUrl,
                                                    onOpenCreatePeriod = { showCreatePeriodDialog = true },
                                                    onGoToMembers = { currentTab = AppTab.MEMBERS },
                                                    onGoToTreasurerQueue = {
                                                        treasurerInitialSection = TreasurerSection.VERIFY_QRIS
                                                        currentTab = AppTab.TREASURER
                                                    },
                                                    onGoToQrisSettings = {
                                                        treasurerInitialSection = TreasurerSection.SETTINGS
                                                        currentTab = AppTab.TREASURER
                                                    },
                                                    onGoToHistory = { currentTab = AppTab.HISTORY },
                                                    onGoToHistoryWithFilter = { filter ->
                                                        viewModel.selectHistoryFilter(filter)
                                                        currentTab = AppTab.HISTORY
                                                    },
                                                    onSharePublicReport = {
                                                        viewModel.createSharedReportSnapshot { created ->
                                                            activeShareReportTarget = created
                                                        }
                                                    },
                                                    onOpenClassSelector = { showClassSelectorSheet = true },
                                                    onOpenCashInSheet = { cashflowSheetIsIncome = true },
                                                    onOpenCashOutSheet = { cashflowSheetIsIncome = false },
                                                    onOpenTeamSheet = { showTeamSheet = true },
                                                    onOpenBackupSheet = { showBackupExportSheet = true },
                                                    onOpenReminderSheet = { showReminderSheet = true },
                                                    onCopyWhatsApp = {
                                                        val className = state.workspace.classRoom?.name ?: "Kas Kelas"
                                                        val msg = ExportUtils.buildWhatsAppReminderMessage(
                                                            className,
                                                            state.activePeriod,
                                                            state.periodPayments
                                                        )
                                                        ExportUtils.copyToClipboard(context, "Tagihan Kas WA", msg)
                                                        viewModel.emitSnackbar("Daftar penunggak disalin siap tempel ke WhatsApp!")
                                                    },
                                                    onNotify = viewModel::emitSnackbar
                                                )
                                                AppTab.MEMBERS -> MembersTab(
                                                    state = state,
                                                    onSearchChange = viewModel::updateSearchQuery,
                                                    onFilterSelect = viewModel::selectMemberFilter,
                                                    onGenderFilterSelect = viewModel::selectMemberGenderFilter,
                                                    onPayQrisClick = { payment -> qrisPaymentTarget = payment },
                                                    onRecordCashClick = { payment -> cashPaymentTarget = payment },
                                                    onToggleSlotPaid = { payment, markPaid ->
                                                        viewModel.toggleSlotPayment(payment, markPaid)
                                                    },
                                                    onOpenCreateBillSheet = { showCreatePeriodDialog = true },
                                                    onOpenAddMember = { memberEditorTarget = false to null },
                                                    onOpenEditMember = { m -> memberEditorTarget = true to m },
                                                    onDeleteMember = viewModel::deleteMember,
                                                    onOpenReminderSheet = { showReminderSheet = true },
                                                    onCopyWhatsAppReminder = {
                                                        val className = state.workspace.classRoom?.name ?: "Kas Kelas"
                                                        val msg = ExportUtils.buildWhatsAppReminderMessage(
                                                            className,
                                                            state.activePeriod,
                                                            state.periodPayments
                                                        )
                                                        ExportUtils.copyToClipboard(context, "Tagihan Kas WA", msg)
                                                        viewModel.emitSnackbar("Pesan pengingat WhatsApp disalin!")
                                                    },
                                                    onShareWhatsAppReminder = {
                                                        val className = state.workspace.classRoom?.name ?: "Kas Kelas"
                                                        val msg = ExportUtils.buildWhatsAppReminderMessage(
                                                            className,
                                                            state.activePeriod,
                                                            state.periodPayments
                                                        )
                                                        ExportUtils.shareText(context, "Pengingat Kas $className", msg)
                                                    }
                                                )
                                                AppTab.HISTORY -> HistoryTab(
                                                    state = state,
                                                    onSelectFilter = viewModel::selectHistoryFilter,
                                                    onSelectPeriodFilter = viewModel::setHistoryPeriodFilter,
                                                    onToggleQrisAuditLog = viewModel::setShowQrisAuditLog,
                                                    onExportCsvClick = {
                                                        val className = state.workspace.classRoom?.name ?: "Kas Kelas"
                                                        ExportUtils.exportLedgerCsvAndShare(
                                                            context = context,
                                                            className = className,
                                                            items = state.filteredAuditTransactions
                                                        ).onSuccess { msg -> viewModel.emitSnackbar(msg) }
                                                            .onFailure { err ->
                                                                viewModel.emitSnackbar(err.localizedMessage ?: "Gagal mengekspor CSV.")
                                                            }
                                                    },
                                                    onSharePublicReportClick = {
                                                        viewModel.createSharedReportSnapshot { created ->
                                                            activeShareReportTarget = created
                                                        }
                                                    },
                                                    onOpenExistingSharedReport = { existingReport ->
                                                        activeShareReportTarget = existingReport
                                                    }
                                                )
                                                AppTab.TREASURER -> TreasurerPanelTab(
                                                    state = state,
                                                    initialSection = treasurerInitialSection,
                                                    onToggleDemoRole = viewModel::toggleDemoRole,
                                                    onApproveQris = viewModel::approveQris,
                                                    onRejectQrisClick = { sub -> rejectSubmissionTarget = sub },
                                                    onVerifyConfirmation = viewModel::verifyPaymentConfirmation,
                                                    onRejectConfirmationClick = { conf -> rejectConfirmationTarget = conf },
                                                    onSaveSettings = { clsName, merch, fee, qris ->
                                                        viewModel.updateClassSettings(clsName, merch, fee, qris) {}
                                                    },
                                                    onToggleMonitorEnabled = viewModel::togglePublicMonitorEnabled,
                                                    onUpdateWebMonitorUrl = viewModel::updateWebMonitorBaseUrl,
                                                    onOpenCreatePeriod = { showCreatePeriodDialog = true },
                                                    onTogglePeriodStatus = viewModel::togglePeriodStatus,
                                                    onOpenAddMember = { memberEditorTarget = false to null },
                                                    onOpenEditMember = { m -> memberEditorTarget = true to m },
                                                    onDeleteMember = viewModel::deleteMember,
                                                    onOpenReminderSheet = { showReminderSheet = true },
                                                    onRecordExpense = { pid, title, cat, amt, dateLbl, receipt ->
                                                        viewModel.recordExpense(pid, title, cat, amt, dateLbl, receipt) {}
                                                    },
                                                    onNotify = viewModel::emitSnackbar
                                                )
                                            }
                                        }
                                    }
                                }
                                if (useRail) {
                                    AdMobBannerBar(
                                        isOnline = state.isOnline,
                                        adState = adState
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Active Sheets & Dialogs
    val activeQrisPayment = qrisPaymentTarget
    val activeRoom = state.workspace.classRoom
    val activePeriod = state.activePeriod
    if (activeQrisPayment != null && activeRoom != null && activePeriod != null) {
        QrisPaymentSheet(
            classRoom = activeRoom,
            period = activePeriod,
            payment = activeQrisPayment,
            isMutating = state.isMutating,
            onDismiss = { qrisPaymentTarget = null },
            onSubmitProof = { amt, note, proofBase64 ->
                viewModel.submitQrisProof(activeQrisPayment, amt, note, proofBase64) {
                    qrisPaymentTarget = null
                }
            },
            onNotify = viewModel::emitSnackbar
        )
    }

    val activeCashTarget = cashPaymentTarget
    if (activeCashTarget != null) {
        CashPaymentDialog(
            payment = activeCashTarget,
            isMutating = state.isMutating,
            onDismiss = { cashPaymentTarget = null },
            onConfirm = { amt ->
                viewModel.recordCashPayment(activeCashTarget, amt)
                cashPaymentTarget = null
            }
        )
    }

    val activeRejectSub = rejectSubmissionTarget
    if (activeRejectSub != null) {
        RejectQrisDialog(
            submission = activeRejectSub,
            isMutating = state.isMutating,
            onDismiss = { rejectSubmissionTarget = null },
            onConfirm = { reason ->
                viewModel.rejectQris(activeRejectSub, reason)
                rejectSubmissionTarget = null
            }
        )
    }

    if (showCreatePeriodDialog) {
        CreateBillSheet(
            defaultFee = state.workspace.classRoom?.defaultFee ?: 10_000L,
            isMutating = state.isMutating,
            onDismiss = { showCreatePeriodDialog = false },
            onConfirm = { title, type, fee, due, scheme, sM, sY, eM, eY ->
                viewModel.createBillPeriod(
                    title = title,
                    type = type,
                    targetAmount = fee,
                    dueDateLabel = due,
                    scheme = scheme,
                    startMonth = sM,
                    startYear = sY,
                    endMonth = eM,
                    endYear = eY
                ) {
                    showCreatePeriodDialog = false
                }
            }
        )
    }

    val memberEditor = memberEditorTarget
    if (memberEditor != null) {
        val (isEdit, existing) = memberEditor
        MemberEditorDialog(
            existingMember = if (isEdit) existing else null,
            isMutating = state.isMutating,
            onDismiss = { memberEditorTarget = null },
            onConfirm = { name, num ->
                if (isEdit && existing != null) {
                    viewModel.updateMember(existing, name, num) { memberEditorTarget = null }
                } else {
                    viewModel.addMember(name, num) { memberEditorTarget = null }
                }
            },
            onConfirmWithGender = { name, num, gender ->
                if (isEdit && existing != null) {
                    viewModel.updateMember(existing, name, num, gender) { memberEditorTarget = null }
                } else {
                    viewModel.addMember(name, num, gender) { memberEditorTarget = null }
                }
            },
            onConfirmWithDetails = { name, num, gender, email ->
                if (isEdit && existing != null) {
                    viewModel.updateMember(existing, name, num, gender, email) { memberEditorTarget = null }
                } else {
                    viewModel.addMember(name, num, gender, email) { memberEditorTarget = null }
                }
            }
        )
    }

    if (showReminderSheet && activeRoom != null) {
        val activeReport = state.workspace.sharedReports.firstOrNull { it.active }
            ?: state.latestSharedReport?.takeIf { it.active }
        val shareUrl = if (activeReport != null) {
            ExportUtils.buildSharedReportUrl(
                baseUrl = state.webMonitorBaseUrl,
                shareId = activeReport.shareId,
                themeId = state.dashboardTheme.id
            )
        } else {
            ExportUtils.buildWebMonitorLink(
                baseUrl = state.webMonitorBaseUrl,
                classCode = activeRoom.classCode,
                themeId = state.dashboardTheme.id
            )
        }
        BillReminderSheet(
            className = activeRoom.name,
            period = state.activePeriod,
            payments = state.periodPayments,
            members = state.workspace.members,
            reportUrl = shareUrl,
            isMutating = state.isMutating,
            onSendAppNotification = { title, message, recipientIds ->
                val sendBlock = {
                    viewModel.sendBillReminder(
                        title = title,
                        message = message,
                        channel = "APP_AND_WEB",
                        reportUrl = shareUrl,
                        recipientMemberIds = recipientIds,
                        onSuccess = {
                            ReminderNotificationHelper.postReminderNotification(
                                context = context,
                                reminderId = "local_${System.currentTimeMillis()}",
                                title = title,
                                body = message
                            )
                            showReminderSheet = false
                        }
                    )
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                    !ReminderNotificationHelper.hasNotificationPermission(context)
                ) {
                    pendingNotificationAction = sendBlock
                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                } else {
                    sendBlock()
                }
            },
            onSendEmail = { emails, title, message, recipientIds ->
                ReminderNotificationHelper.openEmailReminderComposer(
                    context = context,
                    emails = emails,
                    subject = title,
                    body = message
                ).onSuccess {
                    viewModel.sendBillReminder(
                        title = title,
                        message = message,
                        channel = "EMAIL",
                        reportUrl = shareUrl,
                        recipientMemberIds = recipientIds,
                        onSuccess = { showReminderSheet = false }
                    )
                }.onFailure { err ->
                    viewModel.emitSnackbar(err.localizedMessage ?: "Tidak dapat membuka aplikasi email.")
                }
            },
            onCopyMessage = { msg ->
                ExportUtils.copyToClipboard(context, "Pengingat KasKU", msg)
                viewModel.emitSnackbar("Pesan pengingat kas disalin ke clipboard!")
            },
            onDismiss = { showReminderSheet = false }
        )
    }

    if (showCreateLiveClassDialog) {
        CreateLiveClassDialog(
            defaultTreasurerName = state.currentUserName ?: "Bendahara",
            isMutating = state.isMutating,
            onDismiss = { showCreateLiveClassDialog = false },
            onConfirm = { clsName, treasName, merch, fee, membersRaw, qrisBase64 ->
                viewModel.createLiveClass(clsName, treasName, merch, fee, membersRaw, qrisBase64) {
                    showCreateLiveClassDialog = false
                }
            }
        )
    }

    if (showJoinLiveClassDialog) {
        JoinLiveClassDialog(
            isMutating = state.isMutating,
            onDismiss = { showJoinLiveClassDialog = false },
            onConfirm = { code ->
                viewModel.joinLiveClass(code, asMonitorMode = true) {
                    showJoinLiveClassDialog = false
                }
            }
        )
    }

    if (showGuideDialog) {
        FirebaseGuideDialog(
            isSignedIn = state.currentUserId != null,
            userEmail = userEmail,
            onDismiss = { showGuideDialog = false }
        )
    }

    if (showThemePickerSheet) {
        DashboardThemePickerSheet(
            selectedPreset = state.dashboardTheme,
            unlockedThemeIds = state.unlockedThemeIds,
            onSelectPreset = viewModel::selectDashboardTheme,
            onRequestUnlockPreset = { preset -> unlockThemeTarget = preset },
            onDismiss = { showThemePickerSheet = false }
        )
    }

    val pendingUnlockTheme = unlockThemeTarget
    if (pendingUnlockTheme != null) {
        PremiumThemeUnlockDialog(
            preset = pendingUnlockTheme,
            isLoadingAd = adState.isRewardedAdLoading,
            onWatchAdClick = {
                val activity = context.findActivity()
                if (activity == null) {
                    viewModel.emitSnackbar("Aktivitas layar tidak tersedia untuk menampilkan iklan.")
                } else {
                    AdMobManager.showRewardedAd(
                        activity = activity,
                        onRewardEarned = {
                            viewModel.unlockAndSelectDashboardTheme(pendingUnlockTheme)
                            unlockThemeTarget = null
                        },
                        onUnavailable = { msg ->
                            viewModel.emitSnackbar(msg)
                        }
                    )
                }
            },
            onDismiss = { unlockThemeTarget = null }
        )
    }

    val activeRejectConf = rejectConfirmationTarget
    if (activeRejectConf != null) {
        RejectConfirmationDialog(
            confirmation = activeRejectConf,
            isMutating = state.isMutating,
            onDismiss = { rejectConfirmationTarget = null },
            onConfirm = { reason ->
                viewModel.rejectPaymentConfirmation(activeRejectConf, reason)
                rejectConfirmationTarget = null
            }
        )
    }

    val activeShareDialog = activeShareReportTarget
    if (activeShareDialog != null) {
        val syncedReport = state.workspace.sharedReports.firstOrNull { it.shareId == activeShareDialog.shareId }
            ?: activeShareDialog
        ShareReportDialog(
            report = syncedReport,
            webBaseUrl = state.webMonitorBaseUrl,
            themeId = state.dashboardTheme.id,
            isMutating = state.isMutating,
            selectedBackgroundId = state.workspace.classRoom?.reportBackground
                ?: syncedReport.reportBackground
                ?: ReportBackgroundPreset.EMERALD_GLASS.id,
            onSelectBackground = viewModel::updateReportBackground,
            onToggleActive = { nextActive ->
                viewModel.toggleSharedReportActive(syncedReport.shareId, nextActive)
            },
            onCopyLink = { url ->
                ExportUtils.copyToClipboard(context, "Link Laporan Publik KasKU", url)
                viewModel.emitSnackbar("Disalin ke clipboard!")
            },
            onCopyWhatsAppMessage = { formatted ->
                ExportUtils.copyToClipboard(context, "Pesan Laporan WhatsApp", formatted)
                viewModel.emitSnackbar("Pesan format WhatsApp disalin!")
            },
            onShareWhatsApp = { formatted ->
                ExportUtils.shareText(
                    context = context,
                    subject = "Laporan KasKU — ${syncedReport.className}",
                    text = formatted,
                    chooserTitle = "Bagikan Laporan ke WhatsApp"
                )
            },
            onDismiss = { activeShareReportTarget = null }
        )
    }

    if (showClassSelectorSheet) {
        ClassSelectorBottomSheet(
            classes = state.myClasses,
            activeClassId = state.workspace.classRoom?.id,
            currentUserId = state.currentUserId,
            isDemoMode = state.appMode == AppMode.DEMO_LOCAL,
            onSelectClass = viewModel::selectClass,
            onCreateClass = { showCreateLiveClassDialog = true },
            onJoinClass = { showJoinLiveClassDialog = true },
            onSwitchMode = if (state.currentUserId != null) {
                {
                    viewModel.switchMode(
                        if (state.appMode == AppMode.FIREBASE_LIVE) AppMode.DEMO_LOCAL else AppMode.FIREBASE_LIVE
                    )
                }
            } else null,
            onDismiss = { showClassSelectorSheet = false }
        )
    }

    val initialIsIncome = cashflowSheetIsIncome
    if (initialIsIncome != null) {
        RecordCashflowSheet(
            initialIsIncome = initialIsIncome,
            periodId = state.activePeriod?.id ?: state.workspace.periods.firstOrNull()?.id ?: "kas_umum",
            periodTitle = state.activePeriod?.title ?: "Kas Umum",
            categories = state.availableCategories,
            isMutating = state.isMutating,
            onAddCustomCategory = { cat -> viewModel.addCustomCategory(cat) },
            onSaveIncome = { pid, title, cat, amt, dateLbl, note ->
                viewModel.recordGeneralIncome(pid, title, cat, amt, dateLbl, note) {
                    cashflowSheetIsIncome = null
                }
            },
            onSaveExpense = { pid, title, cat, amt, dateLbl, note ->
                viewModel.recordExpense(pid, title, cat, amt, dateLbl, null, note) {
                    cashflowSheetIsIncome = null
                }
            },
            onDismiss = { cashflowSheetIsIncome = null }
        )
    }

    if (showBackupExportSheet) {
        BackupExportSheet(
            state = state,
            onRestoreSnapshot = { snapshot ->
                viewModel.restoreBackupSnapshot(snapshot)
            },
            onNotify = viewModel::emitSnackbar,
            onDismiss = { showBackupExportSheet = false }
        )
    }

    if (showTeamSheet) {
        TimBendaharaSheet(
            state = state,
            onAddCoTreasurer = { identifier, onDone ->
                viewModel.addCoTreasurer(identifier, "", onDone)
            },
            onRemoveCoTreasurer = viewModel::removeCoTreasurer,
            onNotify = viewModel::emitSnackbar,
            onDismiss = { showTeamSheet = false }
        )
    }

    if (showProfileSheet && state.currentUserId != null) {
        ProfileEditorSheet(
            displayName = state.currentUserName,
            userEmail = userEmail,
            userUid = state.currentUserId,
            photoBase64 = state.currentUserPhotoBase64,
            isSaving = state.isMutating,
            onSaveProfile = { name, photo, onDone ->
                viewModel.updateUserProfile(
                    displayName = name,
                    photoBase64 = photo,
                    onSaved = onDone
                )
            },
            onOpenTeamSheet = { showTeamSheet = true },
            onNotify = viewModel::emitSnackbar,
            onDismiss = { showProfileSheet = false }
        )
    }
}

@Composable
private fun TabIconWithBadge(
    tab: AppTab,
    selected: Boolean,
    pendingCount: Int,
    showBadge: Boolean
) {
    val icon = if (selected) tab.selectedIcon else tab.unselectedIcon
    if (tab == AppTab.TREASURER && showBadge && pendingCount > 0) {
        BadgedBox(
            badge = {
                Badge {
                    Text(pendingCount.coerceAtMost(99).toString())
                }
            }
        ) {
            Icon(imageVector = icon, contentDescription = tab.label)
        }
    } else {
        Icon(imageVector = icon, contentDescription = tab.label)
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
