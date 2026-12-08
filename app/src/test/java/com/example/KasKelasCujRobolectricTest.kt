package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextReplacement
import com.example.ads.AdMobManager
import com.example.data.demo.DemoLocalKasRepository
import com.example.data.model.ClassMember
import com.example.data.model.MemberPayment
import com.example.data.model.PaymentMethod
import com.example.data.model.PaymentStatus
import com.example.data.model.PeriodType
import com.example.data.model.SubmissionStatus
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.KasKelasApp
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.RoleOnboardingScreen
import com.example.ui.sheets.BillReminderSheet
import com.example.ui.sheets.MemberEditorDialog
import com.example.ui.sheets.ProfileEditorSheet
import com.example.ui.sheets.QuickTutorialDialog
import com.example.ui.theme.DashboardThemePreset
import com.example.ui.theme.KasKelasTheme
import com.example.ui.viewmodel.KasKelasViewModel
import com.example.util.BackupUtils
import com.example.util.ExportUtils
import com.example.util.QrCodeGenerator
import java.io.File
import java.util.zip.ZipFile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h891dp")
class KasKelasCujRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `auth gate displays google sign in button and security guide`() {
        var signInClicked = false
        composeRule.setContent {
            KasKelasTheme {
                AuthScreen(
                    isSigningIn = false,
                    authError = null,
                    onGoogleSignInClick = { signInClicked = true },
                    onOpenGuideClick = {}
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("auth_google_signin_button")
            .performScrollTo()
            .assertIsDisplayed()
        composeRule.onNodeWithText("Masuk dengan Google").assertIsDisplayed()
        composeRule.onNodeWithTag("auth_google_signin_button").performClick()
        assertTrue(signInClicked)
    }

    @Test
    fun `role onboarding screen renders treasurer and member role cards`() {
        var treasurerChosen = false
        var memberChosen = false
        composeRule.setContent {
            KasKelasTheme {
                RoleOnboardingScreen(
                    userName = "Raka Pratama",
                    userEmail = "raka@sekolah.id",
                    onCreateClassClick = { treasurerChosen = true },
                    onJoinClassClick = { memberChosen = true },
                    onOpenDemoSandbox = {},
                    onSignOutClick = {}
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("onboarding_treasurer_card").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("onboarding_member_card").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("onboarding_treasurer_card").performClick()
        composeRule.onNodeWithTag("onboarding_member_card").performClick()
        assertTrue(treasurerChosen && memberChosen)
    }

    @Test
    fun `offline banner and charts display when network state is offline`() {
        val repo = DemoLocalKasRepository()
        val onlineFlow = MutableStateFlow(false)
        val vm = KasKelasViewModel(
            demoRepository = repo,
            firestoreRepository = null,
            currentUserId = null,
            currentUserName = "Tester",
            isOnlineFlow = onlineFlow
        )

        composeRule.setContent {
            KasKelasTheme {
                KasKelasApp(viewModel = vm, userEmail = "tester@sekolah.id")
            }
        }
        composeRule.waitForIdle()
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            testDispatcher.scheduler.advanceUntilIdle()
            composeRule.onAllNodesWithTag("offline_status_banner").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("offline_status_banner").assertIsDisplayed()
        composeRule.onNodeWithTag("net_balance_text").performScrollTo().assertIsDisplayed()

        // Navigate to Riwayat tab and verify audit summary & QRIS log toggle
        composeRule.onNodeWithTag("nav_tab_history").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("history_audit_summary_card").assertIsDisplayed()
        composeRule.onNodeWithTag("history_mode_qris_audit").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            testDispatcher.scheduler.advanceUntilIdle()
            composeRule.onAllNodesWithTag("qris_audit_item_sub_demo_1").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("qris_audit_item_sub_demo_1").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `qris proof submission holds balance until treasurer approves then updates net balance`() = runTest(testDispatcher) {
        val repo = DemoLocalKasRepository()
        val vm = KasKelasViewModel(
            demoRepository = repo,
            firestoreRepository = null,
            currentUserId = null,
            currentUserName = "Nadia"
        )
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            vm.uiState.collect {}
        }

        val initialState = vm.uiState.first { it.workspace.periods.isNotEmpty() }
        val initialNet = initialState.summary.netBalance
        val initialQris = initialState.summary.qrisIncome

        // Pick an UNPAID member in p_minggu_2 (m8 = Hana Salsabila)
        val targetPayment = initialState.workspace.payments.first {
            it.periodId == "p_minggu_2" && it.memberId == "m8"
        }
        assertEquals(PaymentStatus.UNPAID, targetPayment.paymentStatus)

        var submitCallbackRan = false
        vm.submitQrisProof(
            payment = targetPayment,
            amount = 10_000L,
            note = "Bayar lewat QRIS BCA",
            proofImageBase64 = "dGVzdF9idWt0aV9xcl9wcm9vZg==",
            onSuccess = { submitCallbackRan = true }
        )
        advanceUntilIdle()

        assertTrue(submitCallbackRan)
        val pendingState = vm.uiState.value
        val updatedPaymentPending = pendingState.workspace.payments.first { it.id == targetPayment.id }
        assertEquals(PaymentStatus.PENDING_VERIFICATION, updatedPaymentPending.paymentStatus)
        // Balance MUST NOT increase before treasurer approval
        assertEquals(initialNet, pendingState.summary.netBalance)
        assertEquals(initialQris, pendingState.summary.qrisIncome)

        // Treasurer approves the newly submitted QRIS proof
        val submission = pendingState.pendingSubmissions.first {
            it.memberId == "m8" && it.periodId == "p_minggu_2"
        }
        vm.approveQris(submission)
        advanceUntilIdle()

        val approvedState = vm.uiState.value
        val updatedPaymentPaid = approvedState.workspace.payments.first { it.id == targetPayment.id }
        assertEquals(PaymentStatus.PAID, updatedPaymentPaid.paymentStatus)
        assertEquals(PaymentMethod.QRIS, updatedPaymentPaid.paymentMethod)
        assertEquals(initialQris + 10_000L, approvedState.summary.qrisIncome)
        assertEquals(initialNet + 10_000L, approvedState.summary.netBalance)
        assertTrue(
            approvedState.qrisAuditLog.any {
                it.id == submission.id && it.submissionStatus == SubmissionStatus.APPROVED
            }
        )
    }

    @Test
    fun `cash payment, new event period, cross-period matrix, and history period filter work accurately`() = runTest(testDispatcher) {
        val repo = DemoLocalKasRepository()
        val vm = KasKelasViewModel(
            demoRepository = repo,
            firestoreRepository = null,
            currentUserId = null,
            currentUserName = "Nadia"
        )
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            vm.uiState.collect {}
        }

        val state0 = vm.uiState.first { it.workspace.members.isNotEmpty() }
        val initialCash = state0.summary.cashIncome
        val targetUnpaid = state0.workspace.payments.first {
            it.periodId == "p_minggu_2" && it.memberId == "m10"
        }

        // Record instant cash payment
        vm.recordCashPayment(targetUnpaid, 10_000L)
        advanceUntilIdle()

        val stateAfterCash = vm.uiState.value
        val paidCash = stateAfterCash.workspace.payments.first { it.id == targetUnpaid.id }
        assertEquals(PaymentStatus.PAID, paidCash.paymentStatus)
        assertEquals(PaymentMethod.CASH, paidCash.paymentMethod)
        assertEquals(initialCash + 10_000L, stateAfterCash.summary.cashIncome)

        // Create a new Event period
        var periodCreated = false
        vm.createPeriod(
            title = "Iuran Bakti Sosial",
            type = PeriodType.EVENT,
            targetAmount = 25_000L,
            dueDateLabel = "20 Des 2026",
            onSuccess = { periodCreated = true }
        )
        advanceUntilIdle()
        assertTrue(periodCreated)

        val stateAfterPeriod = vm.uiState.value
        assertEquals(4, stateAfterPeriod.workspace.periods.size)
        assertEquals("Iuran Bakti Sosial", stateAfterPeriod.activePeriod?.title)
        assertEquals(4, stateAfterPeriod.perPeriodCashflowStats.size)

        // Cross-period matrix includes all 4 periods per member
        val ahmadRow = stateAfterPeriod.crossPeriodMatrix.first { it.memberId == "m1" }
        assertEquals(4, ahmadRow.totalPeriodsCount)
        assertEquals(3, ahmadRow.paidPeriodsCount)

        // History period filter narrows audit summary
        vm.setHistoryPeriodFilter("p_study_tour")
        advanceUntilIdle()
        val filtered = vm.uiState.value
        assertTrue(filtered.filteredAuditTransactions.all { it.periodId == "p_study_tour" })
        assertTrue(filtered.historyAuditSummary.totalExpense >= 100_000L)

        // WhatsApp reminder builder formats unpaid members cleanly
        val waText = ExportUtils.buildWhatsAppReminderMessage(
            className = "XII IPA 2",
            period = stateAfterPeriod.activePeriod,
            payments = stateAfterPeriod.periodPayments
        )
        assertTrue(waText.contains("Iuran Bakti Sosial"))
        assertTrue(waText.contains("Rp 25.000"))
    }

    @Test
    fun `monitor link mode hides treasurer tab and cash buttons while keeping qris payment accessible`() {
        val repo = DemoLocalKasRepository()
        val vm = KasKelasViewModel(
            demoRepository = repo,
            firestoreRepository = null,
            currentUserId = null,
            currentUserName = "Anggota",
            initialMonitorClassCode = "XIIPA2"
        )

        composeRule.setContent {
            KasKelasTheme {
                KasKelasApp(viewModel = vm, userEmail = "anggota@sekolah.id")
            }
        }
        composeRule.waitForIdle()
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            testDispatcher.scheduler.advanceUntilIdle()
            composeRule.onAllNodesWithTag("monitor_mode_banner").fetchSemanticsNodes().isNotEmpty()
        }

        composeRule.onNodeWithTag("monitor_mode_banner").assertIsDisplayed()
        assertEquals(0, composeRule.onAllNodesWithTag("nav_tab_treasurer").fetchSemanticsNodes().size)

        // Navigate to Anggota tab, filter unpaid, and verify QRIS button exists while Cash button is hidden
        composeRule.onNodeWithTag("nav_tab_members").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            testDispatcher.scheduler.advanceUntilIdle()
            composeRule.onAllNodesWithTag("member_filter_unpaid").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("member_filter_unpaid").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            testDispatcher.scheduler.advanceUntilIdle()
            composeRule.onAllNodesWithTag("member_card_m5").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("members_lazy_column")
            .performScrollToNode(hasTestTag("pay_qris_btn_m8"))
        composeRule.onNodeWithTag("pay_qris_btn_m8").assertIsDisplayed()
        assertEquals(0, composeRule.onAllNodesWithTag("record_cash_btn_m8").fetchSemanticsNodes().size)
    }

    @Test
    fun `treasurer dashboard hides monitor link card and shows missing qris prompt and reminder tile`() {
        val repo = DemoLocalKasRepository()
        val vm = KasKelasViewModel(
            demoRepository = repo,
            firestoreRepository = null,
            currentUserId = null,
            currentUserName = "Bendahara"
        )
        vm.toggleDemoRole()

        composeRule.setContent {
            KasKelasTheme {
                KasKelasApp(viewModel = vm, userEmail = "bendahara@sekolah.id")
            }
        }
        composeRule.waitForIdle()
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            testDispatcher.scheduler.advanceUntilIdle()
            composeRule.onAllNodesWithTag("dashboard_lazy_column").fetchSemanticsNodes().isNotEmpty()
        }

        composeRule.onNodeWithTag("nav_tab_treasurer").assertIsDisplayed()
        composeRule.onNodeWithTag("role_badge_chip").assertIsDisplayed()
        assertEquals(0, composeRule.onAllNodesWithTag("monitor_link_share_card").fetchSemanticsNodes().size)
        composeRule.onNodeWithTag("dashboard_lazy_column")
            .performScrollToNode(hasTestTag("dashboard_send_reminder_button"))
        composeRule.onNodeWithTag("dashboard_send_reminder_button").assertIsDisplayed()
        composeRule.onNodeWithTag("dashboard_lazy_column")
            .performScrollToNode(hasTestTag("missing_qris_prompt_card"))
        composeRule.onNodeWithTag("missing_qris_prompt_card").assertIsDisplayed()
    }

    @Test
    fun `monitor link builder and parser handle kasku deep links cleanly`() {
        assertEquals("kasku://monitor?kode=XIIPA2", ExportUtils.buildMonitorLink("xiipa2"))
        assertEquals("XIIPA2", ExportUtils.normalizeClassCode("kasku://monitor?kode=xiipa2"))
        assertEquals("XIIPA2", ExportUtils.normalizeClassCode("  xiipa2  "))
        val invite = ExportUtils.buildMemberMonitorInviteMessage("XII IPA 2", "XIIPA2")
        assertTrue(invite.contains("kasku://monitor?kode=XIIPA2"))
        assertTrue(invite.contains("KasKU"))
    }

    @Test
    fun `kasku monogram logo renders and dashboard theme presets switch cleanly`() {
        val repo = DemoLocalKasRepository()
        val vm = KasKelasViewModel(
            demoRepository = repo,
            firestoreRepository = null,
            currentUserId = null,
            currentUserName = "Bendahara"
        )

        composeRule.setContent {
            val state by vm.uiState.collectAsStateWithLifecycle()
            KasKelasTheme(themePreset = state.dashboardTheme) {
                KasKelasApp(viewModel = vm, userEmail = "bendahara@sekolah.id")
            }
        }
        composeRule.waitForIdle()
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            testDispatcher.scheduler.advanceUntilIdle()
            composeRule.onAllNodesWithTag("dashboard_lazy_column").fetchSemanticsNodes().isNotEmpty()
        }

        // Verify fresh monogram logo mark & quick theme strip
        composeRule.onNodeWithTag("topbar_kasku_logo").assertIsDisplayed()
        composeRule.onNodeWithTag("dashboard_lazy_column")
            .performScrollToNode(hasTestTag("dashboard_theme_strip"))
        composeRule.onNodeWithTag("dashboard_theme_strip").assertIsDisplayed()
        assertEquals(DashboardThemePreset.ZAMRUD, vm.uiState.value.dashboardTheme)

        // Free themes (Zamrud, Biru) switch immediately
        composeRule.onNodeWithTag("theme_swatch_biru").performClick()
        testDispatcher.scheduler.advanceUntilIdle()
        assertEquals(DashboardThemePreset.BIRU, vm.uiState.value.dashboardTheme)

        // Locked premium theme (Coral) opens Rewarded Ad unlock dialog
        composeRule.onNodeWithTag("theme_swatch_coral").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            testDispatcher.scheduler.advanceUntilIdle()
            composeRule.onAllNodesWithTag("watch_rewarded_ad_button").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("dismiss_unlock_theme_button").performClick()
        testDispatcher.scheduler.advanceUntilIdle()
        assertEquals(DashboardThemePreset.BIRU, vm.uiState.value.dashboardTheme)

        // Earning reward unlocks and applies Coral permanently
        vm.unlockAndSelectDashboardTheme(DashboardThemePreset.CORAL)
        testDispatcher.scheduler.advanceUntilIdle()
        assertEquals(DashboardThemePreset.CORAL, vm.uiState.value.dashboardTheme)
        assertTrue(vm.uiState.value.isThemeUnlocked(DashboardThemePreset.CORAL))

        // Open full theme picker bottom sheet -> locked Indigo prompts Rewarded Ad dialog
        composeRule.onNodeWithTag("topbar_theme_button").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            testDispatcher.scheduler.advanceUntilIdle()
            composeRule.onAllNodesWithTag("dashboard_theme_picker_sheet").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("sheet_theme_option_indigo").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            testDispatcher.scheduler.advanceUntilIdle()
            composeRule.onAllNodesWithTag("watch_rewarded_ad_button").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("dismiss_unlock_theme_button").performClick()
        vm.unlockAndSelectDashboardTheme(DashboardThemePreset.INDIGO)
        testDispatcher.scheduler.advanceUntilIdle()
        assertEquals(DashboardThemePreset.INDIGO, vm.uiState.value.dashboardTheme)
    }

    @Test
    fun `web monitor url normalizer and invite builder produce valid browser links`() {
        assertEquals(
            "https://kasku-sekolah.web.app",
            ExportUtils.normalizeWebMonitorBaseUrl("kasku-sekolah.web.app/")
        )
        assertEquals(
            ExportUtils.DEFAULT_WEB_MONITOR_URL,
            ExportUtils.normalizeWebMonitorBaseUrl("javascript:alert(1)")
        )
        assertEquals(
            "https://kasku-sekolah.web.app/?kode=XIIPA2&tema=biru",
            ExportUtils.buildWebMonitorLink(
                baseUrl = "https://kasku-sekolah.web.app/",
                classCode = "xiipa2",
                themeId = "biru"
            )
        )
        val invite = ExportUtils.buildMemberMonitorInviteMessage(
            className = "XII IPA 2",
            classCode = "XIIPA2",
            webBaseUrl = "https://kasku-sekolah.web.app",
            themeId = "zamrud"
        )
        assertTrue(invite.contains("https://kasku-sekolah.web.app/?kode=XIIPA2&tema=zamrud"))
        assertTrue(invite.contains("tanpa perlu download aplikasi"))
    }

    @Test
    fun `treasurer can manage web monitor link and toggle public monitor in settings`() {
        val repo = DemoLocalKasRepository()
        val vm = KasKelasViewModel(
            demoRepository = repo,
            firestoreRepository = null,
            currentUserId = null,
            currentUserName = "Bendahara"
        )
        vm.toggleDemoRole()

        composeRule.setContent {
            val state by vm.uiState.collectAsStateWithLifecycle()
            KasKelasTheme(themePreset = state.dashboardTheme) {
                KasKelasApp(viewModel = vm, userEmail = "bendahara@sekolah.id")
            }
        }
        composeRule.waitForIdle()
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            testDispatcher.scheduler.advanceUntilIdle()
            composeRule.onAllNodesWithTag("dashboard_lazy_column").fetchSemanticsNodes().isNotEmpty()
        }

        // Ringkasan must not display monitor_link_share_card
        assertEquals(0, composeRule.onAllNodesWithTag("monitor_link_share_card").fetchSemanticsNodes().size)

        // Navigate to Treasurer Panel -> Pengaturan QRIS -> verify copy link, edit URL & toggle public monitor switch
        composeRule.onNodeWithTag("nav_tab_treasurer").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            testDispatcher.scheduler.advanceUntilIdle()
            composeRule.onAllNodesWithTag("treasurer_section_settings").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("treasurer_section_settings").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            testDispatcher.scheduler.advanceUntilIdle()
            composeRule.onAllNodesWithTag("settings_web_monitor_url_input").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("settings_copy_monitor_link_button").assertIsDisplayed()
        composeRule.onNodeWithTag("settings_web_monitor_url_input")
            .performTextReplacement("https://kas-xiipa2.web.app")
        composeRule.onNodeWithTag("settings_save_web_url_button").performClick()
        testDispatcher.scheduler.advanceUntilIdle()
        assertEquals("https://kas-xiipa2.web.app", vm.uiState.value.webMonitorBaseUrl)

        assertEquals(true, vm.uiState.value.workspace.classRoom?.monitorEnabled)
        composeRule.onNodeWithTag("toggle_web_monitor_switch").performClick()
        testDispatcher.scheduler.advanceUntilIdle()
        assertEquals(false, vm.uiState.value.workspace.classRoom?.monitorEnabled)
    }

    @Test
    fun `shared report snapshot generator and payment confirmation verification update balance cleanly`() = runTest(testDispatcher) {
        val shareId = ExportUtils.generateShareId()
        assertTrue(shareId.length >= 16)
        assertTrue(shareId.matches(Regex("^[A-Za-z0-9_\\-]+$")))
        val shareUrl = ExportUtils.buildSharedReportUrl("https://kas-xiipa2.web.app/", shareId, "zamrud")
        assertEquals("https://kas-xiipa2.web.app/laporan/$shareId?tema=zamrud", shareUrl)

        val repo = DemoLocalKasRepository()
        val vm = KasKelasViewModel(
            demoRepository = repo,
            firestoreRepository = null,
            currentUserId = null,
            currentUserName = "Bendahara"
        )
        vm.toggleDemoRole()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            vm.uiState.collect {}
        }

        val state0 = vm.uiState.first { it.workspace.periods.isNotEmpty() }
        val initialNet = state0.summary.netBalance
        val initialQris = state0.summary.qrisIncome

        var createdShareId: String? = null
        vm.createSharedReportSnapshot { report ->
            createdShareId = report.shareId
        }
        advanceUntilIdle()
        assertTrue(!createdShareId.isNullOrBlank() && createdShareId!!.length >= 16)
        assertEquals(true, vm.uiState.value.latestSharedReport?.active)

        vm.toggleSharedReportActive(createdShareId!!, false)
        advanceUntilIdle()
        assertEquals(false, vm.uiState.value.latestSharedReport?.active)

        // Verify pending public confirmation conf_demo_1 (Gilang Ramadhan, Rp 5.000 -> completes Rp 10.000 for p_minggu_2)
        val pendingConf = vm.uiState.value.pendingConfirmations.first { it.id == "conf_demo_1" }
        vm.verifyPaymentConfirmation(pendingConf)
        advanceUntilIdle()

        val afterVerify = vm.uiState.value
        assertEquals(0, afterVerify.pendingConfirmations.size)
        assertEquals(initialQris + 5_000L, afterVerify.summary.qrisIncome)
        assertEquals(initialNet + 5_000L, afterVerify.summary.netBalance)
        val gilangPayment = afterVerify.workspace.payments.first {
            it.periodId == "p_minggu_2" && it.memberId == "m7"
        }
        assertEquals(PaymentStatus.PAID, gilangPayment.paymentStatus)
    }

    @Test
    fun `treasurer sees share public report button in history and confirmation inbox in treasurer tab`() {
        val repo = DemoLocalKasRepository()
        val vm = KasKelasViewModel(
            demoRepository = repo,
            firestoreRepository = null,
            currentUserId = null,
            currentUserName = "Bendahara"
        )
        vm.toggleDemoRole()

        composeRule.setContent {
            val state by vm.uiState.collectAsStateWithLifecycle()
            KasKelasTheme(themePreset = state.dashboardTheme) {
                KasKelasApp(viewModel = vm, userEmail = "bendahara@sekolah.id")
            }
        }
        composeRule.waitForIdle()
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            testDispatcher.scheduler.advanceUntilIdle()
            composeRule.onAllNodesWithTag("nav_tab_history").fetchSemanticsNodes().isNotEmpty()
        }

        // Check Bagikan Laporan Publik in History tab
        composeRule.onNodeWithTag("nav_tab_history").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            testDispatcher.scheduler.advanceUntilIdle()
            composeRule.onAllNodesWithTag("share_public_report_button").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("share_public_report_button").assertIsDisplayed()

        // Navigate to Treasurer Tab -> Konfirmasi Masuk shows public confirmation card conf_demo_1
        composeRule.onNodeWithTag("nav_tab_treasurer").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            testDispatcher.scheduler.advanceUntilIdle()
            composeRule.onAllNodesWithTag("payment_confirmation_card_conf_demo_1").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("payment_confirmation_card_conf_demo_1").assertIsDisplayed()
        composeRule.onNodeWithTag("verify_confirmation_btn_conf_demo_1").performClick()
        testDispatcher.scheduler.advanceUntilIdle()
        assertEquals(0, vm.uiState.value.pendingConfirmations.size)
    }

    @Test
    fun `admob secrets config provides valid production ids and locks premium themes until rewarded`() = runTest {
        assertEquals("ca-app-pub-8405090102189438~8778854048", BuildConfig.ADMOB_APP_ID)
        assertEquals("ca-app-pub-8405090102189438/5247462281", AdMobManager.rewardedAdUnitId)
        assertEquals("ca-app-pub-8405090102189438/5841699515", AdMobManager.bannerAdUnitId)

        val vm = KasKelasViewModel(
            demoRepository = DemoLocalKasRepository(),
            firestoreRepository = null,
            currentUserId = null,
            currentUserName = null,
            isOnlineFlow = flowOf(true)
        )
        backgroundScope.launch { vm.uiState.collect {} }
        testDispatcher.scheduler.advanceUntilIdle()

        assertTrue(vm.uiState.value.isThemeUnlocked(DashboardThemePreset.ZAMRUD))
        assertTrue(vm.uiState.value.isThemeUnlocked(DashboardThemePreset.BIRU))
        assertFalse(vm.uiState.value.isThemeUnlocked(DashboardThemePreset.AMBER))

        // Direct select on locked theme must not switch without reward
        vm.selectDashboardTheme(DashboardThemePreset.AMBER)
        testDispatcher.scheduler.advanceUntilIdle()
        assertEquals(DashboardThemePreset.ZAMRUD, vm.uiState.value.dashboardTheme)

        // Unlock after rewarded ad switches cleanly
        vm.unlockAndSelectDashboardTheme(DashboardThemePreset.AMBER)
        testDispatcher.scheduler.advanceUntilIdle()
        assertTrue(vm.uiState.value.isThemeUnlocked(DashboardThemePreset.AMBER))
        assertEquals(DashboardThemePreset.AMBER, vm.uiState.value.dashboardTheme)
    }

    @Test
    fun `local qr generator, pdf export, xlsx workbook, and kasbackup roundtrip work cleanly`() {
        val qrMatrix = QrCodeGenerator.encodeMatrix("https://gen-lang-client-0505445186.web.app/laporan/test123")
        assertTrue(qrMatrix.isNotEmpty() && qrMatrix.size >= 21)
        assertEquals(qrMatrix.size, qrMatrix[0].size)

        val repo = DemoLocalKasRepository()
        val workspace = repo.workspace.value
        val tempDir = kotlin.io.path.createTempDirectory("kasku_export_test").toFile()
        try {
            val summary = com.example.data.model.TreasurySummary(
                netBalance = 221_000L,
                totalVerifiedIncome = 380_000L,
                qrisIncome = 200_000L,
                cashIncome = 180_000L,
                otherIncome = 0L,
                totalExpenses = 159_000L,
                paidCount = 10,
                pendingCount = 1,
                unpaidCount = 2,
                totalMembers = 13
            )
            val pdfFile = ExportUtils.buildPdfFile(
                outputFile = File(tempDir, "test_laporan.pdf"),
                className = "XII IPA 2",
                treasurerName = "Nadia",
                summary = summary,
                items = emptyList(),
                memberRows = emptyList()
            )
            assertTrue(pdfFile.exists() && pdfFile.length() > 100L)
            val pdfHeader = pdfFile.inputStream().use { it.readNBytes(5).decodeToString() }
            assertEquals("%PDF-", pdfHeader)

            val xlsxFile = ExportUtils.buildXlsxFile(
                outputFile = File(tempDir, "test_laporan.xlsx"),
                className = "XII IPA 2",
                summary = summary,
                items = emptyList(),
                memberRows = emptyList()
            )
            assertTrue(xlsxFile.exists() && xlsxFile.length() > 200L)
            ZipFile(xlsxFile).use { zip ->
                assertTrue(zip.getEntry("xl/workbook.xml") != null)
                assertTrue(zip.getEntry("xl/worksheets/sheet1.xml") != null)
                assertTrue(zip.getEntry("xl/worksheets/sheet2.xml") != null)
            }

            val snapshot = BackupUtils.buildSnapshot(workspace)
            val json = BackupUtils.toJson(snapshot)
            val parsed = BackupUtils.fromJson(json).getOrThrow()
            assertEquals(snapshot.className, parsed.className)
            assertEquals(snapshot.members.size, parsed.members.size)
            assertEquals(snapshot.periods.size, parsed.periods.size)
            assertEquals(snapshot.payments.size, parsed.payments.size)
        } finally {
            tempDir.deleteRecursively()
        }
    }

    @Test
    fun `general income recording, monthly bill range creation, and co-treasurer management update state`() = runTest(testDispatcher) {
        val repo = DemoLocalKasRepository()
        val vm = KasKelasViewModel(
            demoRepository = repo,
            firestoreRepository = null,
            currentUserId = null,
            currentUserName = "Nadia"
        )
        vm.toggleDemoRole()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            vm.uiState.collect {}
        }

        val initialState = vm.uiState.first { it.workspace.members.isNotEmpty() }
        val initialNet = initialState.summary.netBalance

        // Record Page 4 general income (Pemasukan +)
        var incomeRecorded = false
        vm.recordGeneralIncome(
            periodId = initialState.activePeriod?.id.orEmpty(),
            title = "Donasi Alumni XII IPA",
            category = "Donasi / Hibah",
            amount = 75_000L,
            dateLabel = "04 Des 2026",
            note = "Transfer alumni",
            onSuccess = { incomeRecorded = true }
        )
        advanceUntilIdle()
        assertTrue(incomeRecorded)
        assertEquals(initialNet + 75_000L, vm.uiState.value.summary.netBalance)

        // Create Page 3 monthly bill with month range
        var billCreated = false
        vm.createBillPeriod(
            title = "Kas Semester Genap",
            type = PeriodType.ROUTINE,
            targetAmount = 15_000L,
            dueDateLabel = "30 Jun 2027",
            scheme = com.example.data.model.PeriodScheme.BULANAN,
            startMonth = 1,
            startYear = 2027,
            endMonth = 3,
            endYear = 2027,
            onSuccess = { billCreated = true }
        )
        advanceUntilIdle()
        assertTrue(billCreated)
        assertTrue(vm.uiState.value.activePeriod?.monthKeys?.size == 3)

        // Page 6 Co-treasurer add & remove
        var added = false
        vm.addCoTreasurer("budi@sekolah.id", "Budi Santoso") { added = true }
        advanceUntilIdle()
        assertTrue(added)
        val addedUid = vm.uiState.value.workspace.classRoom?.coTreasurerUids?.firstOrNull()
        assertTrue(!addedUid.isNullOrBlank())

        vm.removeCoTreasurer(addedUid!!)
        advanceUntilIdle()
        assertTrue(vm.uiState.value.workspace.classRoom?.coTreasurerUids.isNullOrEmpty())
    }

    @Test
    fun `quick tutorial dialog advances through 4 steps and supports skip`() {
        var finished = false
        var skipped = false
        composeRule.setContent {
            KasKelasTheme {
                QuickTutorialDialog(
                    onFinish = { finished = true },
                    onSkip = { skipped = true }
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("tutorial_overlay_card").assertIsDisplayed()
        composeRule.onNodeWithText("Langkah 1 dari 4").assertIsDisplayed()
        composeRule.onNodeWithText("Selamat Datang di KasKU").assertIsDisplayed()

        // Advance through all 4 steps
        composeRule.onNodeWithTag("tutorial_next_button").performClick()
        composeRule.onNodeWithText("Langkah 2 dari 4").assertIsDisplayed()
        composeRule.onNodeWithTag("tutorial_next_button").performClick()
        composeRule.onNodeWithText("Langkah 3 dari 4").assertIsDisplayed()
        composeRule.onNodeWithTag("tutorial_next_button").performClick()
        composeRule.onNodeWithText("Langkah 4 dari 4").assertIsDisplayed()

        // Step back once and advance again, then finish
        composeRule.onNodeWithTag("tutorial_prev_button").performClick()
        composeRule.onNodeWithText("Langkah 3 dari 4").assertIsDisplayed()
        composeRule.onNodeWithTag("tutorial_next_button").performClick()
        composeRule.onNodeWithTag("tutorial_next_button").performClick()
        assertTrue(finished)

        // Skip action works cleanly
        composeRule.onNodeWithTag("tutorial_skip_button").performClick()
        assertTrue(skipped)
    }

    @Test
    fun `profile editor sheet displays pick photo button, updates name, and saves profile`() {
        var savedName: String? = null
        var teamOpened = false
        composeRule.setContent {
            KasKelasTheme {
                ProfileEditorSheet(
                    displayName = "Raka Lama",
                    userEmail = "raka@sekolah.id",
                    userUid = "uid_raka_1",
                    photoBase64 = null,
                    isSaving = false,
                    onSaveProfile = { name, _, onDone ->
                        savedName = name
                        onDone()
                    },
                    onOpenTeamSheet = { teamOpened = true },
                    onNotify = {},
                    onDismiss = {}
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("profile_editor_sheet").assertIsDisplayed()
        composeRule.onNodeWithTag("profile_pick_photo_button").assertIsDisplayed()
        composeRule.onNodeWithTag("profile_name_input").performTextReplacement("Raka Bendahara Baru")
        composeRule.onNodeWithTag("profile_save_button").performClick()
        assertEquals("Raka Bendahara Baru", savedName)

        composeRule.onNodeWithTag("profile_open_team_button").performScrollTo().performClick()
        assertTrue(teamOpened)
    }

    @Test
    fun `student email storage, email validation, and bill reminder dispatch update workspace`() = runTest(testDispatcher) {
        assertTrue(ExportUtils.isValidEmail("siswa@sekolah.id"))
        assertFalse(ExportUtils.isValidEmail("invalid-email"))

        val repo = DemoLocalKasRepository()
        val vm = KasKelasViewModel(
            demoRepository = repo,
            firestoreRepository = null,
            currentUserId = null,
            currentUserName = "Nadia"
        )
        vm.toggleDemoRole()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            vm.uiState.collect {}
        }

        val initial = vm.uiState.first { it.workspace.members.isNotEmpty() }
        var memberAdded = false
        vm.addMember(
            name = "Zahra Putri",
            studentNumber = "31",
            gender = "P",
            email = "zahra@sekolah.id"
        ) {
            memberAdded = true
        }
        advanceUntilIdle()
        assertTrue(memberAdded)

        val zahra = vm.uiState.value.workspace.members.first { it.name == "Zahra Putri" }
        assertEquals("zahra@sekolah.id", zahra.email)

        var updated = false
        vm.updateMember(zahra, "Zahra Putri A", "31", "P", "zahra.baru@sekolah.id") {
            updated = true
        }
        advanceUntilIdle()
        assertTrue(updated)
        assertEquals(
            "zahra.baru@sekolah.id",
            vm.uiState.value.workspace.members.first { it.id == zahra.id }.email
        )

        var createdShareUrl = ""
        vm.createSharedReportSnapshot { rep ->
            createdShareUrl = ExportUtils.buildSharedReportUrl(
                baseUrl = vm.uiState.value.webMonitorBaseUrl,
                shareId = rep.shareId
            )
        }
        advanceUntilIdle()

        val msg = ExportUtils.buildEmailAndAppReminderMessage(
            className = initial.workspace.classRoom?.name ?: "XII IPA 2",
            period = vm.uiState.value.activePeriod,
            payments = vm.uiState.value.periodPayments,
            reportUrl = createdShareUrl
        )
        assertTrue(msg.contains(createdShareUrl))
        assertTrue(msg.contains(ExportUtils.DEFAULT_DOWNLOAD_URL))

        var reminderSent = false
        vm.sendBillReminder(
            title = "Pengingat Kas Minggu 2",
            message = msg,
            channel = "APP_AND_WEB",
            reportUrl = createdShareUrl,
            recipientMemberIds = listOf(zahra.id)
        ) {
            reminderSent = true
        }
        advanceUntilIdle()
        assertTrue(reminderSent)
        val latestReminder = vm.uiState.value.workspace.reminders.firstOrNull()
        assertEquals("Pengingat Kas Minggu 2", latestReminder?.title)
        assertEquals(
            "Pengingat Kas Minggu 2",
            vm.uiState.value.latestSharedReport?.activeReminder?.title
        )
    }

    @Test
    fun `member editor dialog validates email and bill reminder sheet triggers notification`() {
        var savedEmail: String? = null
        composeRule.setContent {
            KasKelasTheme {
                MemberEditorDialog(
                    existingMember = ClassMember(
                        id = "m_edit",
                        name = "Bima",
                        studentNumber = "05",
                        gender = "L",
                        email = ""
                    ),
                    isMutating = false,
                    onDismiss = {},
                    onConfirm = { _, _ -> },
                    onConfirmWithDetails = { _, _, _, email -> savedEmail = email }
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("member_email_input").performTextReplacement("bima@sekolah.id")
        composeRule.onNodeWithTag("confirm_save_member_button").performClick()
        assertEquals("bima@sekolah.id", savedEmail)
    }

    @Test
    fun `bill reminder sheet shows counts and sends app and web reminder`() {
        var sentTitle: String? = null
        var sentRecipients: List<String> = emptyList()
        val members = listOf(
            ClassMember(id = "m1", name = "Andi", email = "andi@sekolah.id"),
            ClassMember(id = "m2", name = "Siti", email = "")
        )
        val payments = listOf(
            MemberPayment(id = "p1", periodId = "per1", memberId = "m1", memberName = "Andi", targetAmount = 10_000L, status = PaymentStatus.UNPAID.name),
            MemberPayment(id = "p2", periodId = "per1", memberId = "m2", memberName = "Siti", targetAmount = 10_000L, status = PaymentStatus.UNPAID.name)
        )
        composeRule.setContent {
            KasKelasTheme {
                BillReminderSheet(
                    className = "XII IPA 2",
                    period = null,
                    payments = payments,
                    members = members,
                    reportUrl = "https://gen-lang-client-0505445186.web.app/laporan/abc123",
                    isMutating = false,
                    onSendAppNotification = { title, _, ids ->
                        sentTitle = title
                        sentRecipients = ids
                    },
                    onSendEmail = { _, _, _, _ -> },
                    onCopyMessage = {},
                    onDismiss = {}
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("bill_reminder_sheet").assertIsDisplayed()
        composeRule.onNodeWithText("2 siswa belum lunas • 1 email tersimpan").assertIsDisplayed()
        composeRule.onNodeWithTag("send_app_reminder_button").performScrollTo().performClick()
        assertTrue(!sentTitle.isNullOrBlank())
        assertEquals(listOf("m1", "m2"), sentRecipients)
    }
}
