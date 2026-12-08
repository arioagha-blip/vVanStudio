package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.ads.AdMobManager
import com.example.data.demo.DemoLocalKasRepository
import com.example.data.firebase.FirestoreKasRepository
import com.example.data.firebase.FirestoreProvider
import com.example.data.firebase.attemptAutoSignIn
import com.example.data.firebase.authStateFlow
import com.example.data.firebase.onGoogleSignInClicked
import com.example.data.preferences.ThemePreferencesRepository
import com.example.ui.KasKelasApp
import com.example.ui.screens.AuthScreen
import com.example.ui.sheets.FirebaseGuideDialog
import com.example.ui.sheets.QuickTutorialDialog
import com.example.ui.theme.DashboardThemePreset
import com.example.ui.theme.KasKelasTheme
import com.example.ui.viewmodel.KasKelasViewModel
import com.example.util.ExportUtils
import com.example.util.NetworkMonitor
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private val _monitorClassCode = MutableStateFlow<String?>(null)
    private val monitorClassCode: StateFlow<String?> = _monitorClassCode.asStateFlow()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        _monitorClassCode.value = extractMonitorClassCode(intent)
        enableEdgeToEdge()
        AdMobManager.gatherConsentAndInitialize(this)
        setContent {
            val themePrefs = remember(applicationContext) { ThemePreferencesRepository(applicationContext) }
            val activeThemePreset by themePrefs.selectedThemePreset.collectAsStateWithLifecycle(
                initialValue = DashboardThemePreset.ZAMRUD
            )
            KasKelasTheme(themePreset = activeThemePreset) {
                val pendingCode by monitorClassCode.collectAsStateWithLifecycle()
                AppNavigation(
                    monitorClassCode = pendingCode,
                    themePreferencesRepository = themePrefs
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        extractMonitorClassCode(intent)?.let { code ->
            _monitorClassCode.value = code
        }
    }

    private fun extractMonitorClassCode(intent: Intent?): String? {
        val data = intent?.data ?: return null
        if (!data.scheme.equals("kasku", ignoreCase = true) ||
            !data.host.equals("monitor", ignoreCase = true)
        ) {
            return null
        }
        val raw = data.getQueryParameter("kode") ?: data.getQueryParameter("code") ?: return null
        val normalized = ExportUtils.normalizeClassCode(raw)
        return normalized.takeIf { it.length in 4..16 }
    }
}

@Composable
private fun AppNavigation(
    monitorClassCode: String?,
    themePreferencesRepository: ThemePreferencesRepository
) {
    val context = LocalContext.current
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val demoRepository = remember { DemoLocalKasRepository() }
    val networkMonitor = remember(context) { NetworkMonitor(context) }
    val auth = remember { Firebase.auth }
    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)
    val scope = rememberCoroutineScope()

    val tutorialState by themePreferencesRepository.onboardingTutorialState.collectAsStateWithLifecycle(
        initialValue = false to true
    )
    var isSigningIn by remember { mutableStateOf(false) }
    var authError by remember { mutableStateOf<String?>(null) }
    var showGuideDialog by remember { mutableStateOf(false) }
    var showManualTutorial by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        if (auth.currentUser == null) {
            attemptAutoSignIn(
                context = context,
                credentialManager = credentialManager,
                onAuthSuccess = { authError = null },
                onUnauthenticated = {},
                scope = this
            )
        }
    }

    val uid = currentUser?.uid
    if (uid == null) {
        AuthScreen(
            isSigningIn = isSigningIn,
            authError = authError,
            monitorClassCode = monitorClassCode,
            onGoogleSignInClick = {
                isSigningIn = true
                authError = null
                onGoogleSignInClicked(
                    context = context,
                    credentialManager = credentialManager,
                    onAuthSuccess = {
                        isSigningIn = false
                        authError = null
                    },
                    onAuthError = { err ->
                        isSigningIn = false
                        authError = err
                    },
                    scope = scope,
                    onAuthCancelled = {
                        isSigningIn = false
                        authError = context.getString(R.string.error_sign_in_cancelled)
                    }
                )
            },
            onOpenGuideClick = { showGuideDialog = true }
        )
        if (showGuideDialog) {
            FirebaseGuideDialog(
                isSignedIn = false,
                userEmail = null,
                onDismiss = { showGuideDialog = false }
            )
        }
    } else {
        key(uid) {
            val liveVm: KasKelasViewModel = viewModel(
                key = uid,
                factory = viewModelFactory {
                    initializer {
                        val app = checkNotNull(this[APPLICATION_KEY]) {
                            "APPLICATION_KEY missing from CreationExtras"
                        }
                        val db = FirestoreProvider.getInstance(app)
                        KasKelasViewModel(
                            demoRepository = demoRepository,
                            firestoreRepository = FirestoreKasRepository(db),
                            currentUserId = uid,
                            currentUserName = currentUser?.displayName ?: currentUser?.email?.substringBefore("@"),
                            isOnlineFlow = networkMonitor.isOnline,
                            initialMonitorClassCode = monitorClassCode,
                            themePreferencesRepository = themePreferencesRepository,
                            currentUserEmail = currentUser?.email
                        )
                    }
                }
            )
            LaunchedEffect(monitorClassCode) {
                if (monitorClassCode != null) {
                    liveVm.setMonitorClassCode(monitorClassCode)
                }
            }
            KasKelasApp(
                viewModel = liveVm,
                userEmail = currentUser?.email,
                onOpenTutorial = { showManualTutorial = true }
            )
        }
    }

    val (isTutorialLoaded, hasCompletedTutorial) = tutorialState
    if ((isTutorialLoaded && !hasCompletedTutorial) || showManualTutorial) {
        val completeTutorial: () -> Unit = {
            showManualTutorial = false
            scope.launch {
                themePreferencesRepository.markOnboardingTutorialCompleted()
            }
        }
        QuickTutorialDialog(
            onFinish = completeTutorial,
            onSkip = completeTutorial
        )
    }
}
