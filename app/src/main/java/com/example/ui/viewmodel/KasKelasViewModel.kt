package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ClassWorkspaceData
import com.example.data.KasBackupSnapshot
import com.example.data.KasRepository
import com.example.data.demo.DemoLocalKasRepository
import com.example.data.firebase.FirestoreKasRepository
import com.example.data.firebase.unwrapFirestoreMessage
import com.example.data.model.AppMode
import com.example.data.model.ClassMember
import com.example.data.model.ClassRoom
import com.example.data.model.ConfirmationStatus
import com.example.data.model.CrossPeriodCell
import com.example.data.model.CrossPeriodMemberRow
import com.example.data.model.HistoryAuditSummary
import com.example.data.model.HistoryFilter
import com.example.data.model.KasPeriod
import com.example.data.model.LedgerItemType
import com.example.data.model.LedgerTransactionItem
import com.example.data.model.MemberBillingSlotRow
import com.example.data.model.MemberGenderFilter
import com.example.data.model.MemberPayment
import com.example.data.model.MemberStatusFilter
import com.example.data.model.PaymentConfirmation
import com.example.data.model.PaymentMethod
import com.example.data.model.PaymentStatus
import com.example.data.model.PeriodCashflowStat
import com.example.data.model.PeriodScheme
import com.example.data.model.PeriodStatus
import com.example.data.model.PeriodType
import com.example.data.model.QrisSubmission
import com.example.data.model.SharedReport
import com.example.data.model.SharedReportMemberSummary
import com.example.data.model.SharedReportTransactionSummary
import com.example.data.model.SubmissionStatus
import com.example.data.model.TreasurySummary
import com.example.data.preferences.ThemePreferencesRepository
import com.example.ui.theme.DashboardAppearance
import com.example.ui.theme.DashboardCornerStyle
import com.example.ui.theme.DashboardHeroStyle
import com.example.ui.theme.DashboardLayoutStyle
import com.example.ui.theme.DashboardSignaturePreset
import com.example.ui.theme.DashboardThemePreset
import com.example.ui.theme.DashboardTypographyStyle
import com.example.util.ExportUtils
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.Locale

data class KasUiState(
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val isOnline: Boolean = true,
    val appMode: AppMode = AppMode.DEMO_LOCAL,
    val currentUserId: String? = null,
    val currentUserName: String? = null,
    val currentUserEmail: String? = null,
    val currentUserPhotoBase64: String? = null,
    val isTreasurer: Boolean = false,
    val isClassOwner: Boolean = false,
    val isMonitorLinkMode: Boolean = false,
    val monitorClassCode: String? = null,
    val myClasses: List<ClassRoom> = emptyList(),
    val workspace: ClassWorkspaceData = ClassWorkspaceData(),
    val selectedPeriodId: String? = null,
    val searchQuery: String = "",
    val memberFilter: MemberStatusFilter = MemberStatusFilter.ALL,
    val memberGenderFilter: MemberGenderFilter = MemberGenderFilter.ALL,
    val historyFilter: HistoryFilter = HistoryFilter.ALL,
    val historyPeriodFilterId: String? = null,
    val showQrisAuditLog: Boolean = false,
    val summaryScopeAllPeriods: Boolean = true,
    val isMutating: Boolean = false,
    val dashboardAppearance: DashboardAppearance = DashboardAppearance(),
    val dashboardTheme: DashboardThemePreset = DashboardThemePreset.ZAMRUD,
    val unlockedThemeIds: Set<String> = DashboardThemePreset.defaultUnlockedIds(),
    val webMonitorBaseUrl: String = ExportUtils.DEFAULT_WEB_MONITOR_URL
) {
    fun isThemeUnlocked(preset: DashboardThemePreset): Boolean = true

    val isMonitorOnly: Boolean
        get() = isMonitorLinkMode || (appMode == AppMode.FIREBASE_LIVE && workspace.classRoom != null && !isTreasurer)

    val activePeriod: KasPeriod?
        get() = workspace.periods.firstOrNull { it.id == selectedPeriodId }
            ?: workspace.periods.lastOrNull { it.periodStatus == PeriodStatus.ACTIVE }
            ?: workspace.periods.lastOrNull()

    val periodPayments: List<MemberPayment>
        get() {
            val pid = activePeriod?.id ?: return emptyList()
            return workspace.payments
                .filter { it.periodId == pid }
                .sortedBy { it.memberName.lowercase(Locale.ROOT) }
        }

    val filteredMembersByGender: List<ClassMember>
        get() {
            val q = searchQuery.trim().lowercase(Locale.ROOT)
            return workspace.members
                .filter { m ->
                    val matchesQ = q.isEmpty() ||
                        m.name.lowercase(Locale.ROOT).contains(q) ||
                        m.studentNumber.lowercase(Locale.ROOT).contains(q)
                    val matchesGender = when (memberGenderFilter) {
                        MemberGenderFilter.ALL -> true
                        MemberGenderFilter.LAKI_LAKI -> m.isMale
                        MemberGenderFilter.PEREMPUAN -> m.isFemale
                    }
                    matchesQ && matchesGender
                }
                .sortedBy { it.name.lowercase(Locale.ROOT) }
        }

    val filteredMemberPayments: List<MemberPayment>
        get() {
            val q = searchQuery.trim().lowercase(Locale.ROOT)
            val memberById = workspace.members.associateBy { it.id }
            return periodPayments.filter { p ->
                val matchesQuery = q.isEmpty() || p.memberName.lowercase(Locale.ROOT).contains(q)
                val matchesStatus = when (memberFilter) {
                    MemberStatusFilter.ALL -> true
                    MemberStatusFilter.PAID -> p.paymentStatus == PaymentStatus.PAID
                    MemberStatusFilter.PENDING -> p.paymentStatus == PaymentStatus.PENDING_VERIFICATION
                    MemberStatusFilter.UNPAID -> p.paymentStatus == PaymentStatus.UNPAID
                }
                val member = memberById[p.memberId]
                val matchesGender = when (memberGenderFilter) {
                    MemberGenderFilter.ALL -> true
                    MemberGenderFilter.LAKI_LAKI -> member?.isMale == true
                    MemberGenderFilter.PEREMPUAN -> member?.isFemale == true
                }
                matchesQuery && matchesStatus && matchesGender
            }
        }

    val billingSlotRows: List<MemberBillingSlotRow>
        get() {
            val pid = activePeriod?.id ?: return emptyList()
            val q = searchQuery.trim().lowercase(Locale.ROOT)
            val periodPaymentsForBill = workspace.payments.filter { it.periodId == pid }
            val byMember = periodPaymentsForBill.groupBy { it.memberId }
            val orderedMembers = workspace.members.sortedBy { it.name.lowercase(Locale.ROOT) }
            return orderedMembers.mapNotNull { member ->
                val matchesQ = q.isEmpty() ||
                    member.name.lowercase(Locale.ROOT).contains(q) ||
                    member.studentNumber.lowercase(Locale.ROOT).contains(q)
                val matchesGender = when (memberGenderFilter) {
                    MemberGenderFilter.ALL -> true
                    MemberGenderFilter.LAKI_LAKI -> member.isMale
                    MemberGenderFilter.PEREMPUAN -> member.isFemale
                }
                if (!matchesQ || !matchesGender) return@mapNotNull null
                val slots = byMember[member.id]
                    .orEmpty()
                    .sortedBy { it.monthKey ?: it.id }
                val matchesStatus = when (memberFilter) {
                    MemberStatusFilter.ALL -> true
                    MemberStatusFilter.PAID -> slots.isNotEmpty() && slots.all { it.paymentStatus == PaymentStatus.PAID }
                    MemberStatusFilter.PENDING -> slots.any { it.paymentStatus == PaymentStatus.PENDING_VERIFICATION }
                    MemberStatusFilter.UNPAID -> slots.isEmpty() || slots.any { it.paymentStatus == PaymentStatus.UNPAID }
                }
                if (!matchesStatus) return@mapNotNull null
                MemberBillingSlotRow(
                    member = member,
                    slotPayments = slots,
                    totalPaid = slots.sumOf { it.paidAmount },
                    totalTarget = slots.sumOf { it.targetAmount }
                )
            }
        }

    val availableCategories: List<String>
        get() {
            val defaults = listOf(
                "Kas / Iuran",
                "Perlengkapan Kelas",
                "Akademik",
                "Acara & Transport",
                "Konsumsi",
                "Donasi / Sumbangan",
                "Lainnya"
            )
            val custom = workspace.classRoom?.customCategories.orEmpty()
            return (defaults + custom).distinct()
        }

    val pendingSubmissions: List<QrisSubmission>
        get() = workspace.qrisSubmissions.filter { it.submissionStatus == SubmissionStatus.PENDING }

    val pendingConfirmations: List<PaymentConfirmation>
        get() = workspace.paymentConfirmations.filter { it.confirmationStatus == ConfirmationStatus.PENDING }

    val totalPendingVerificationCount: Int
        get() = pendingSubmissions.size + pendingConfirmations.size

    val latestSharedReport: SharedReport?
        get() = workspace.sharedReports.firstOrNull()

    val qrisAuditLog: List<QrisSubmission>
        get() = workspace.qrisSubmissions.sortedByDescending {
            it.updatedAt?.toDate()?.time ?: it.createdAt?.toDate()?.time ?: 0L
        }

    val summary: TreasurySummary
        get() {
            val pid = activePeriod?.id
            val scopedPayments = if (summaryScopeAllPeriods || pid == null) {
                workspace.payments
            } else {
                workspace.payments.filter { it.periodId == pid }
            }
            val scopedIncomes = if (summaryScopeAllPeriods || pid == null) {
                workspace.incomes
            } else {
                workspace.incomes.filter { it.periodId == pid }
            }
            val scopedExpenses = if (summaryScopeAllPeriods || pid == null) {
                workspace.expenses
            } else {
                workspace.expenses.filter { it.periodId == pid }
            }
            val qrisIncome = scopedPayments
                .filter { it.paymentMethod == PaymentMethod.QRIS }
                .sumOf { it.paidAmount }
            val cashIncome = scopedPayments
                .filter { it.paymentMethod == PaymentMethod.CASH }
                .sumOf { it.paidAmount }
            val otherIncome = scopedIncomes.sumOf { it.amount }
            val totalIncome = qrisIncome + cashIncome + otherIncome
            val totalExp = scopedExpenses.sumOf { it.amount }

            val activePayments = periodPayments
            val paidCount = activePayments.count { it.paymentStatus == PaymentStatus.PAID }
            val pendingCount = activePayments.count { it.paymentStatus == PaymentStatus.PENDING_VERIFICATION }
            val unpaidCount = activePayments.count { it.paymentStatus == PaymentStatus.UNPAID }

            return TreasurySummary(
                netBalance = totalIncome - totalExp,
                totalVerifiedIncome = totalIncome,
                qrisIncome = qrisIncome,
                cashIncome = cashIncome,
                otherIncome = otherIncome,
                totalExpenses = totalExp,
                paidCount = paidCount,
                pendingCount = pendingCount,
                unpaidCount = unpaidCount,
                totalMembers = activePayments.size
            )
        }

    val perPeriodCashflowStats: List<PeriodCashflowStat>
        get() = workspace.periods.map { period ->
            val pPayments = workspace.payments.filter { it.periodId == period.id }
            val qris = pPayments.filter { it.paymentMethod == PaymentMethod.QRIS }.sumOf { it.paidAmount }
            val cash = pPayments.filter { it.paymentMethod == PaymentMethod.CASH }.sumOf { it.paidAmount }
            val other = workspace.incomes.filter { it.periodId == period.id }.sumOf { it.amount }
            val exp = workspace.expenses.filter { it.periodId == period.id }.sumOf { it.amount }
            PeriodCashflowStat(
                periodId = period.id,
                periodTitle = period.title,
                periodType = period.periodType,
                qrisIncome = qris,
                cashIncome = cash + other,
                totalIncome = qris + cash + other,
                totalExpense = exp
            )
        }

    val crossPeriodMatrix: List<CrossPeriodMemberRow>
        get() {
            val periods = workspace.periods
            val paymentByPeriodAndMember = workspace.payments.groupBy { "${it.periodId}__${it.memberId}" }
            return workspace.members
                .sortedBy { it.name.lowercase(Locale.ROOT) }
                .map { member ->
                    val cells = periods.map { period ->
                        val group = paymentByPeriodAndMember["${period.id}__${member.id}"].orEmpty()
                        val paidSum = group.sumOf { it.paidAmount }
                        val targetSum = group.sumOf { it.targetAmount }.takeIf { it > 0L } ?: period.targetAmount
                        val status = when {
                            group.isEmpty() -> PaymentStatus.UNPAID
                            group.all { it.paymentStatus == PaymentStatus.PAID } -> PaymentStatus.PAID
                            group.any { it.paymentStatus == PaymentStatus.PENDING_VERIFICATION } -> PaymentStatus.PENDING_VERIFICATION
                            else -> PaymentStatus.UNPAID
                        }
                        CrossPeriodCell(
                            periodId = period.id,
                            periodTitle = period.title,
                            periodType = period.periodType,
                            status = status,
                            paidAmount = paidSum,
                            targetAmount = targetSum
                        )
                    }
                    CrossPeriodMemberRow(
                        memberId = member.id,
                        memberName = member.name,
                        studentNumber = member.studentNumber,
                        cells = cells,
                        totalPaid = cells.sumOf { it.paidAmount },
                        totalTarget = cells.sumOf { it.targetAmount },
                        paidPeriodsCount = cells.count { it.status == PaymentStatus.PAID },
                        totalPeriodsCount = cells.size
                    )
                }
        }

    val allLedgerTransactions: List<LedgerTransactionItem>
        get() {
            val periodTitleMap = workspace.periods.associate { it.id to it.title }
            val paymentIncomeItems = workspace.payments
                .filter { it.paidAmount > 0L && it.paymentMethod != PaymentMethod.NONE }
                .map { p ->
                    val type = if (p.paymentMethod == PaymentMethod.QRIS) {
                        LedgerItemType.INCOME_QRIS
                    } else {
                        LedgerItemType.INCOME_CASH
                    }
                    val monthSuffix = if (!p.monthLabel.isNullOrBlank()) " (${p.monthLabel})" else ""
                    val detail = "Status: ${p.paymentStatus.label} (${ExportUtils.formatRupiah(p.paidAmount)} / ${ExportUtils.formatRupiah(p.targetAmount)})"
                    LedgerTransactionItem(
                        id = "inc_${p.id}",
                        title = "Iuran ${p.memberName}$monthSuffix",
                        subtitle = p.paymentMethod.label,
                        periodId = p.periodId,
                        periodTitle = periodTitleMap[p.periodId] ?: "Periode Kas",
                        amount = p.paidAmount,
                        dateLabel = p.paidAtLabel,
                        type = type,
                        sortEpochMillis = p.updatedAt?.toDate()?.time ?: p.createdAt?.toDate()?.time ?: 0L,
                        detailNote = detail
                    )
                }

            val generalIncomeItems = workspace.incomes.map { inc ->
                LedgerTransactionItem(
                    id = "gen_${inc.id}",
                    title = inc.title,
                    subtitle = inc.category,
                    periodId = inc.periodId,
                    periodTitle = periodTitleMap[inc.periodId] ?: "Kas Umum",
                    amount = inc.amount,
                    dateLabel = inc.dateLabel,
                    type = LedgerItemType.INCOME_OTHER,
                    sortEpochMillis = inc.createdAt?.toDate()?.time ?: 0L,
                    receiptImageBase64 = inc.receiptImageBase64,
                    detailNote = inc.note?.takeIf { it.isNotBlank() } ?: "Kategori pemasukan: ${inc.category}"
                )
            }

            val expenseItems = workspace.expenses.map { e ->
                LedgerTransactionItem(
                    id = "exp_${e.id}",
                    title = e.title,
                    subtitle = e.category,
                    periodId = e.periodId,
                    periodTitle = periodTitleMap[e.periodId] ?: "Kas Umum",
                    amount = e.amount,
                    dateLabel = e.dateLabel,
                    type = LedgerItemType.EXPENSE,
                    sortEpochMillis = e.createdAt?.toDate()?.time ?: 0L,
                    receiptImageBase64 = e.receiptImageBase64,
                    detailNote = e.note?.takeIf { it.isNotBlank() } ?: "Kategori pengeluaran: ${e.category}"
                )
            }

            return (paymentIncomeItems + generalIncomeItems + expenseItems)
                .sortedByDescending { it.sortEpochMillis }
        }

    val ledgerTransactions: List<LedgerTransactionItem>
        get() = when (historyFilter) {
            HistoryFilter.ALL -> allLedgerTransactions
            HistoryFilter.INCOME -> allLedgerTransactions.filter { it.type != LedgerItemType.EXPENSE }
            HistoryFilter.EXPENSE -> allLedgerTransactions.filter { it.type == LedgerItemType.EXPENSE }
        }

    val filteredAuditTransactions: List<LedgerTransactionItem>
        get() {
            val pid = historyPeriodFilterId
            return ledgerTransactions.filter { pid == null || it.periodId == pid }
        }

    val historyAuditSummary: HistoryAuditSummary
        get() {
            val items = filteredAuditTransactions
            val income = items.filter { it.type != LedgerItemType.EXPENSE }.sumOf { it.amount }
            val expense = items.filter { it.type == LedgerItemType.EXPENSE }.sumOf { it.amount }
            return HistoryAuditSummary(
                totalIncome = income,
                totalExpense = expense,
                netFlow = income - expense,
                transactionCount = items.size
            )
        }
}

@OptIn(ExperimentalCoroutinesApi::class)
class KasKelasViewModel(
    private val demoRepository: DemoLocalKasRepository,
    private val firestoreRepository: FirestoreKasRepository?,
    private val currentUserId: String?,
    private val currentUserName: String?,
    isOnlineFlow: Flow<Boolean> = flowOf(true),
    initialMonitorClassCode: String? = null,
    private val themePreferencesRepository: ThemePreferencesRepository? = null,
    private val currentUserEmail: String? = null
) : ViewModel() {

    private val _snackbarEvents = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val snackbarEvents: SharedFlow<String> = _snackbarEvents.asSharedFlow()

    private val initialNormalizedMonitorCode = initialMonitorClassCode
        ?.let { ExportUtils.normalizeClassCode(it) }
        ?.takeIf { it.length in 4..16 }

    private val _selectedMode = MutableStateFlow(
        if (currentUserId != null && firestoreRepository != null) AppMode.FIREBASE_LIVE else AppMode.DEMO_LOCAL
    )
    private val _demoTreasurerMode = MutableStateFlow(false)
    private val _isMonitorLinkMode = MutableStateFlow(initialNormalizedMonitorCode != null)
    private val _pendingMonitorCode = MutableStateFlow(initialNormalizedMonitorCode)
    private var lastHandledMonitorCode: String? = null
    private val _selectedClassId = MutableStateFlow<String?>(null)
    private val _selectedPeriodId = MutableStateFlow<String?>(null)
    private val _searchQuery = MutableStateFlow("")
    private val _memberFilter = MutableStateFlow(MemberStatusFilter.ALL)
    private val _memberGenderFilter = MutableStateFlow(MemberGenderFilter.ALL)
    private val _historyFilter = MutableStateFlow(HistoryFilter.ALL)
    private val _historyPeriodFilterId = MutableStateFlow<String?>(null)
    private val _showQrisAuditLog = MutableStateFlow(false)
    private val _summaryScopeAll = MutableStateFlow(true)
    private val _isMutating = MutableStateFlow(false)
    private val _fallbackAppearance = MutableStateFlow(DashboardAppearance())
    private val _fallbackUnlockedThemeIds = MutableStateFlow(DashboardThemePreset.defaultUnlockedIds())
    private val _fallbackWebMonitorUrl = MutableStateFlow(ExportUtils.DEFAULT_WEB_MONITOR_URL)
    private val _fallbackProfilePhoto = MutableStateFlow<String?>(null)
    private val _fallbackProfileName = MutableStateFlow(currentUserName)
    private val activeAppearanceFlow: Flow<DashboardAppearance> =
        themePreferencesRepository?.dashboardAppearance ?: _fallbackAppearance
    private val unlockedThemeIdsFlow: Flow<Set<String>> =
        themePreferencesRepository?.unlockedThemeIds ?: _fallbackUnlockedThemeIds
    private val activeWebMonitorUrlFlow: Flow<String> =
        themePreferencesRepository?.webMonitorBaseUrl ?: _fallbackWebMonitorUrl
    private val remoteProfileFlow: Flow<Pair<String?, String?>> =
        if (currentUserId != null && firestoreRepository != null) {
            firestoreRepository.observeUserProfile(currentUserId)
        } else {
            flowOf(null to null)
        }
    private val localProfilePhotoFlow: Flow<String?> =
        themePreferencesRepository?.profilePhotoForUser(currentUserId ?: "demo_local") ?: _fallbackProfilePhoto
    private val localProfileNameFlow: Flow<String?> =
        themePreferencesRepository?.profileNameForUser(currentUserId ?: "demo_local") ?: _fallbackProfileName
    private val activeProfileFlow: Flow<Pair<String?, String?>> = combine(
        remoteProfileFlow,
        localProfilePhotoFlow,
        localProfileNameFlow
    ) { remote, localPhoto, localName ->
        val resolvedName = remote.first ?: localName ?: currentUserName
        val resolvedPhoto = remote.second ?: localPhoto
        resolvedName to resolvedPhoto
    }
    private val displayPrefsFlow: Flow<Quad<DashboardAppearance, Set<String>, String, Pair<String?, String?>>> = combine(
        activeAppearanceFlow,
        unlockedThemeIdsFlow,
        activeWebMonitorUrlFlow,
        activeProfileFlow
    ) { appearance, unlockedIds, webUrl, profile -> Quad(appearance, unlockedIds, webUrl, profile) }

    init {
        if (currentUserId != null && firestoreRepository != null) {
            viewModelScope.launch {
                firestoreRepository.syncUserProfileAndEmailLookup(
                    uid = currentUserId,
                    displayName = currentUserName,
                    email = currentUserEmail
                )
            }
            viewModelScope.launch {
                combine(
                    firestoreRepository.observeMyClasses(currentUserId),
                    _pendingMonitorCode
                ) { classes, pendingCode ->
                    classes to pendingCode
                }.collect { (classes, pendingCode) ->
                    if (pendingCode != null && pendingCode != lastHandledMonitorCode) {
                        lastHandledMonitorCode = pendingCode
                        val existing = classes.firstOrNull { it.classCode.equals(pendingCode, ignoreCase = true) }
                        if (existing != null) {
                            _selectedClassId.value = existing.id
                            _selectedMode.value = AppMode.FIREBASE_LIVE
                            _isMonitorLinkMode.value = true
                            _pendingMonitorCode.value = null
                            emitSnackbar("Membuka Mode Monitor untuk ${existing.name}")
                        } else {
                            _isMutating.value = true
                            try {
                                firestoreRepository.joinClassByCode(pendingCode)
                                    .onSuccess { joinedId ->
                                        _selectedClassId.value = joinedId
                                        _selectedMode.value = AppMode.FIREBASE_LIVE
                                        _isMonitorLinkMode.value = true
                                        _pendingMonitorCode.value = null
                                        emitSnackbar("Terhubung ke Mode Monitor kelas ($pendingCode)")
                                    }
                                    .onFailure { err ->
                                        _pendingMonitorCode.value = null
                                        emitSnackbar(unwrapFirestoreMessage(err, "Kode monitor '$pendingCode' tidak ditemukan."))
                                    }
                            } finally {
                                _isMutating.value = false
                            }
                        }
                    }
                }
            }
        }
    }

    private sealed interface RemoteLoadState {
        data object Loading : RemoteLoadState
        data class Ready(val classes: List<ClassRoom>, val workspace: ClassWorkspaceData) : RemoteLoadState
        data class Error(val message: String) : RemoteLoadState
    }

    private val remoteStateFlow = combine(_selectedMode, _selectedClassId) { mode, selectedClassId ->
        mode to selectedClassId
    }.flatMapLatest { (mode, selectedClassId) ->
        if (mode != AppMode.FIREBASE_LIVE || currentUserId.isNullOrBlank() || firestoreRepository == null) {
            flowOf<RemoteLoadState>(RemoteLoadState.Ready(emptyList(), ClassWorkspaceData()))
        } else {
            firestoreRepository.observeMyClasses(currentUserId)
                .flatMapLatest { classes ->
                    val targetClass = classes.firstOrNull { it.id == selectedClassId } ?: classes.firstOrNull()
                    if (targetClass == null) {
                        flowOf<RemoteLoadState>(RemoteLoadState.Ready(classes, ClassWorkspaceData()))
                    } else {
                        val isOwner = targetClass.treasurerUid == currentUserId
                        val hasTreasurerAccess = targetClass.hasTreasurerAccess(currentUserId)
                        firestoreRepository.observeWorkspace(
                            classId = targetClass.id,
                            uid = currentUserId,
                            isTreasurer = hasTreasurerAccess,
                            isOwner = isOwner
                        )
                            .map<ClassWorkspaceData, RemoteLoadState> { ws ->
                                if (hasTreasurerAccess && ws.classRoom != null) {
                                    viewModelScope.launch {
                                        firestoreRepository.syncMemberUidsToSubcollections(
                                            ws.classRoom,
                                            ws.periods,
                                            ws.members,
                                            ws.payments,
                                            ws.incomes,
                                            ws.expenses,
                                            ws.reminders
                                        )
                                    }
                                }
                                RemoteLoadState.Ready(classes, ws)
                            }
                            .catch { error ->
                                val firestoreError = generateSequence(error) { it.cause }
                                    .filterIsInstance<FirebaseFirestoreException>()
                                    .firstOrNull()
                                if (firestoreError == null && error is CancellationException) throw error
                                Log.w(TAG, "Error observing live workspace", firestoreError ?: error)
                                emit(
                                    RemoteLoadState.Error(
                                        unwrapFirestoreMessage(error, "Gagal memuat data kelas dari Firebase.")
                                    )
                                )
                            }
                    }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    Log.w(TAG, "Error observing my classes", firestoreError ?: error)
                    emit(
                        RemoteLoadState.Error(
                            unwrapFirestoreMessage(error, "Gagal memuat daftar kelas dari Firebase.")
                        )
                    )
                }
        }
    }

    private data class UiPrefs(
        val mode: AppMode,
        val demoTreasurer: Boolean,
        val isMonitorLinkMode: Boolean,
        val pendingMonitorCode: String?,
        val periodId: String?,
        val search: String,
        val memberFilter: MemberStatusFilter,
        val memberGenderFilter: MemberGenderFilter,
        val historyFilter: HistoryFilter,
        val historyPeriodFilterId: String?,
        val showQrisAuditLog: Boolean,
        val scopeAll: Boolean,
        val isMutating: Boolean
    )

    private val prefsFlow = combine(
        combine(_selectedMode, _demoTreasurerMode, _selectedPeriodId, _searchQuery) { m, dt, pid, q ->
            Quad(m, dt, pid, q)
        },
        combine(_memberFilter, _memberGenderFilter, _historyFilter, _summaryScopeAll) { mf, gf, hf, sa ->
            Quad(mf, gf, hf, sa)
        },
        combine(_historyPeriodFilterId, _showQrisAuditLog, _isMonitorLinkMode, _pendingMonitorCode) { hp, audit, mon, monCode ->
            Quad(hp, audit, mon, monCode)
        },
        _isMutating
    ) { left, right, monitorTuple, mutating ->
        UiPrefs(
            mode = left.a,
            demoTreasurer = left.b,
            isMonitorLinkMode = monitorTuple.c,
            pendingMonitorCode = monitorTuple.d,
            periodId = left.c,
            search = left.d,
            memberFilter = right.a,
            memberGenderFilter = right.b,
            historyFilter = right.c,
            historyPeriodFilterId = monitorTuple.a,
            showQrisAuditLog = monitorTuple.b,
            scopeAll = right.d,
            isMutating = mutating
        )
    }

    val uiState: StateFlow<KasUiState> = combine(
        demoRepository.workspace,
        remoteStateFlow,
        prefsFlow,
        isOnlineFlow,
        displayPrefsFlow
    ) { demoWs, remoteState, prefs, online, displayQuad ->
        val appearance = displayQuad.a
        val themePreset = appearance.colorPreset
        val unlockedIds = displayQuad.b
        val webMonitorUrl = displayQuad.c
        val resolvedUserName = displayQuad.d.first ?: currentUserName
        val resolvedPhotoBase64 = displayQuad.d.second
        val isLive = prefs.mode == AppMode.FIREBASE_LIVE && currentUserId != null && firestoreRepository != null
        if (!isLive) {
            val owner = prefs.demoTreasurer
            KasUiState(
                isLoading = false,
                errorMessage = null,
                isOnline = online,
                appMode = AppMode.DEMO_LOCAL,
                currentUserId = currentUserId,
                currentUserName = resolvedUserName,
                currentUserEmail = currentUserEmail,
                currentUserPhotoBase64 = resolvedPhotoBase64,
                isTreasurer = owner && !prefs.isMonitorLinkMode,
                isClassOwner = owner,
                isMonitorLinkMode = prefs.isMonitorLinkMode,
                monitorClassCode = prefs.pendingMonitorCode,
                myClasses = emptyList(),
                workspace = demoWs,
                selectedPeriodId = prefs.periodId,
                searchQuery = prefs.search,
                memberFilter = prefs.memberFilter,
                memberGenderFilter = prefs.memberGenderFilter,
                historyFilter = prefs.historyFilter,
                historyPeriodFilterId = prefs.historyPeriodFilterId,
                showQrisAuditLog = prefs.showQrisAuditLog,
                summaryScopeAllPeriods = prefs.scopeAll,
                isMutating = prefs.isMutating,
                dashboardAppearance = appearance,
                dashboardTheme = themePreset,
                unlockedThemeIds = unlockedIds,
                webMonitorBaseUrl = webMonitorUrl
            )
        } else {
            when (remoteState) {
                is RemoteLoadState.Loading -> KasUiState(
                    isLoading = true,
                    isOnline = online,
                    appMode = AppMode.FIREBASE_LIVE,
                    currentUserId = currentUserId,
                    currentUserName = resolvedUserName,
                    currentUserEmail = currentUserEmail,
                    currentUserPhotoBase64 = resolvedPhotoBase64,
                    isMonitorLinkMode = prefs.isMonitorLinkMode,
                    monitorClassCode = prefs.pendingMonitorCode,
                    selectedPeriodId = prefs.periodId,
                    searchQuery = prefs.search,
                    memberFilter = prefs.memberFilter,
                    memberGenderFilter = prefs.memberGenderFilter,
                    historyFilter = prefs.historyFilter,
                    historyPeriodFilterId = prefs.historyPeriodFilterId,
                    showQrisAuditLog = prefs.showQrisAuditLog,
                    summaryScopeAllPeriods = prefs.scopeAll,
                    isMutating = prefs.isMutating,
                    dashboardAppearance = appearance,
                    dashboardTheme = themePreset,
                    unlockedThemeIds = unlockedIds,
                    webMonitorBaseUrl = webMonitorUrl
                )
                is RemoteLoadState.Error -> KasUiState(
                    isLoading = false,
                    errorMessage = remoteState.message,
                    isOnline = online,
                    appMode = AppMode.FIREBASE_LIVE,
                    currentUserId = currentUserId,
                    currentUserName = resolvedUserName,
                    currentUserEmail = currentUserEmail,
                    currentUserPhotoBase64 = resolvedPhotoBase64,
                    isMonitorLinkMode = prefs.isMonitorLinkMode,
                    monitorClassCode = prefs.pendingMonitorCode,
                    selectedPeriodId = prefs.periodId,
                    searchQuery = prefs.search,
                    memberFilter = prefs.memberFilter,
                    memberGenderFilter = prefs.memberGenderFilter,
                    historyFilter = prefs.historyFilter,
                    historyPeriodFilterId = prefs.historyPeriodFilterId,
                    showQrisAuditLog = prefs.showQrisAuditLog,
                    summaryScopeAllPeriods = prefs.scopeAll,
                    isMutating = prefs.isMutating,
                    dashboardAppearance = appearance,
                    dashboardTheme = themePreset,
                    unlockedThemeIds = unlockedIds,
                    webMonitorBaseUrl = webMonitorUrl
                )
                is RemoteLoadState.Ready -> {
                    val room = remoteState.workspace.classRoom
                    val isOwner = room != null && room.treasurerUid == currentUserId
                    val hasTreasurerAccess = room != null && room.hasTreasurerAccess(currentUserId)
                    KasUiState(
                        isLoading = false,
                        errorMessage = null,
                        isOnline = online,
                        appMode = AppMode.FIREBASE_LIVE,
                        currentUserId = currentUserId,
                        currentUserName = resolvedUserName,
                        currentUserEmail = currentUserEmail,
                        currentUserPhotoBase64 = resolvedPhotoBase64,
                        isTreasurer = hasTreasurerAccess && !prefs.isMonitorLinkMode,
                        isClassOwner = isOwner,
                        isMonitorLinkMode = prefs.isMonitorLinkMode,
                        monitorClassCode = prefs.pendingMonitorCode ?: room?.classCode,
                        myClasses = remoteState.classes,
                        workspace = remoteState.workspace,
                        selectedPeriodId = prefs.periodId,
                        searchQuery = prefs.search,
                        memberFilter = prefs.memberFilter,
                        memberGenderFilter = prefs.memberGenderFilter,
                        historyFilter = prefs.historyFilter,
                        historyPeriodFilterId = prefs.historyPeriodFilterId,
                        showQrisAuditLog = prefs.showQrisAuditLog,
                        summaryScopeAllPeriods = prefs.scopeAll,
                        isMutating = prefs.isMutating,
                        dashboardAppearance = appearance,
                        dashboardTheme = themePreset,
                        unlockedThemeIds = unlockedIds,
                        webMonitorBaseUrl = webMonitorUrl
                    )
                }
            }
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = KasUiState(
            appMode = if (currentUserId != null && firestoreRepository != null) AppMode.FIREBASE_LIVE else AppMode.DEMO_LOCAL,
            currentUserId = currentUserId,
            currentUserName = currentUserName,
            currentUserEmail = currentUserEmail,
            isMonitorLinkMode = initialNormalizedMonitorCode != null,
            monitorClassCode = initialNormalizedMonitorCode,
            workspace = demoRepository.workspace.value
        )
    )

    private fun activeRepo(): KasRepository =
        if (uiState.value.appMode == AppMode.FIREBASE_LIVE && firestoreRepository != null) {
            firestoreRepository
        } else {
            demoRepository
        }

    fun switchMode(mode: AppMode) {
        if (mode == AppMode.FIREBASE_LIVE && currentUserId == null) {
            emitSnackbar("Silakan login dengan akun Google terlebih dahulu untuk mode Online.")
            return
        }
        _selectedMode.value = mode
        _selectedPeriodId.value = null
        _historyPeriodFilterId.value = null
    }

    fun toggleDemoRole() {
        if (uiState.value.appMode == AppMode.DEMO_LOCAL) {
            _demoTreasurerMode.value = !_demoTreasurerMode.value
            val roleLabel = if (_demoTreasurerMode.value) "Bendahara (Admin)" else "Anggota Kelas"
            emitSnackbar("Simulasi Demo beralih ke peran $roleLabel.")
        }
    }

    fun selectClass(classId: String) {
        _selectedClassId.value = classId
        _selectedPeriodId.value = null
        _historyPeriodFilterId.value = null
        _isMonitorLinkMode.value = false
    }

    fun setMonitorClassCode(rawCode: String?) {
        val normalized = rawCode?.let { ExportUtils.normalizeClassCode(it) }?.takeIf { it.length in 4..16 }
            ?: return
        _isMonitorLinkMode.value = true
        if (normalized != lastHandledMonitorCode) {
            _pendingMonitorCode.value = normalized
        }
    }

    fun exitMonitorLinkMode() {
        val state = uiState.value
        val hasTreasurerAccess = state.workspace.classRoom?.hasTreasurerAccess(currentUserId) == true
        if (state.isClassOwner || hasTreasurerAccess || state.appMode == AppMode.DEMO_LOCAL) {
            _isMonitorLinkMode.value = false
            _pendingMonitorCode.value = null
            emitSnackbar("Kembali ke tampilan penuh Bendahara.")
        }
    }

    fun selectPeriod(periodId: String) {
        _selectedPeriodId.value = periodId
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun selectMemberFilter(filter: MemberStatusFilter) {
        _memberFilter.value = filter
    }

    fun selectMemberGenderFilter(filter: MemberGenderFilter) {
        _memberGenderFilter.value = filter
    }

    fun selectHistoryFilter(filter: HistoryFilter) {
        _historyFilter.value = filter
    }

    fun setHistoryPeriodFilter(periodId: String?) {
        _historyPeriodFilterId.value = periodId
    }

    fun setShowQrisAuditLog(show: Boolean) {
        _showQrisAuditLog.value = show
    }

    fun setSummaryScopeAll(allPeriods: Boolean) {
        _summaryScopeAll.value = allPeriods
    }

    fun updateDashboardAppearance(next: DashboardAppearance, toastMessage: String? = null) {
        _fallbackAppearance.value = next
        if (themePreferencesRepository != null) {
            viewModelScope.launch {
                themePreferencesRepository.setAppearance(next)
            }
        }
        if (!toastMessage.isNullOrBlank()) {
            emitSnackbar(toastMessage)
        }
    }

    fun applySignaturePreset(signature: DashboardSignaturePreset) {
        updateDashboardAppearance(signature.appearance, "Tema ${signature.displayName} diterapkan!")
    }

    fun setDashboardLayoutStyle(style: DashboardLayoutStyle) {
        updateDashboardAppearance(
            uiState.value.dashboardAppearance.copy(layoutStyle = style),
            "Tata letak: ${style.displayName}"
        )
    }

    fun setDashboardHeroStyle(heroStyle: DashboardHeroStyle) {
        updateDashboardAppearance(
            uiState.value.dashboardAppearance.copy(heroStyle = heroStyle),
            "Hero saldo: ${heroStyle.displayName}"
        )
    }

    fun setDashboardTypographyStyle(typographyStyle: DashboardTypographyStyle) {
        updateDashboardAppearance(
            uiState.value.dashboardAppearance.copy(typographyStyle = typographyStyle),
            "Tipografi: ${typographyStyle.displayName}"
        )
    }

    fun setDashboardCornerStyle(cornerStyle: DashboardCornerStyle) {
        updateDashboardAppearance(
            uiState.value.dashboardAppearance.copy(cornerStyle = cornerStyle),
            "Gaya sudut: ${cornerStyle.displayName}"
        )
    }

    fun setDashboardDarkMode(isDark: Boolean) {
        updateDashboardAppearance(
            uiState.value.dashboardAppearance.copy(isDarkMode = isDark),
            if (isDark) "Mode Gelap Pro aktif" else "Mode Terang Bersih aktif"
        )
    }

    fun selectDashboardTheme(preset: DashboardThemePreset) {
        updateDashboardAppearance(
            uiState.value.dashboardAppearance.copy(colorPreset = preset),
            "Warna aksen: ${preset.displayName}"
        )
    }

    fun unlockAndSelectDashboardTheme(preset: DashboardThemePreset) {
        selectDashboardTheme(preset)
    }

    fun updateWebMonitorBaseUrl(rawUrl: String) {
        val normalized = ExportUtils.normalizeWebMonitorBaseUrl(rawUrl)
        _fallbackWebMonitorUrl.value = normalized
        if (themePreferencesRepository != null) {
            viewModelScope.launch {
                themePreferencesRepository.setWebMonitorBaseUrl(normalized)
            }
        }
        emitSnackbar("URL Web Monitor disimpan: $normalized")
    }

    fun emitSnackbar(message: String) {
        _snackbarEvents.tryEmit(message)
    }

    private fun buildAuthDebugState(): String {
        val firebaseUser = runCatching { Firebase.auth.currentUser }.getOrNull()
        val firebaseUid = firebaseUser?.uid
        val providers = firebaseUser?.providerData
            ?.mapNotNull { it.providerId.takeIf { id -> id.isNotBlank() } }
            ?.joinToString(",")
            ?.ifBlank { "none" }
            ?: "none"
        val uidMatch = when {
            currentUserId == null && firebaseUid == null -> "both_null"
            currentUserId == firebaseUid -> "match"
            else -> "MISMATCH(vm=$currentUserId,fb=$firebaseUid)"
        }
        return "vmUid=$currentUserId, fbUid=$firebaseUid, uidMatch=$uidMatch, " +
            "isSignedIn=${firebaseUser != null}, isAnonymous=${firebaseUser?.isAnonymous}, " +
            "emailVerified=${firebaseUser?.isEmailVerified}, providers=[$providers], " +
            "appMode=${_selectedMode.value.name}, isOnline=${uiState.value.isOnline}, " +
            "hasFirestoreRepo=${firestoreRepository != null}"
    }

    fun createLiveClass(
        className: String,
        treasurerName: String,
        merchantName: String,
        defaultFee: Long,
        rawMemberNames: String,
        qrisImageBase64: String? = null,
        onSuccess: () -> Unit
    ) {
        val authBeforeRequest = buildAuthDebugState()
        val repo = firestoreRepository
        if (repo == null) {
            Log.w(TAG, "createLiveClass aborted: firestoreRepository is null | authState=[$authBeforeRequest]")
            emitSnackbar("Koneksi Firebase belum aktif. Silakan masuk ulang dengan akun Google.")
            return
        }
        val safeName = className.trim()
        if (safeName.length !in 2..80) {
            emitSnackbar("Nama kelas harus 2–80 karakter.")
            return
        }
        if (defaultFee !in 1L..100_000_000L) {
            emitSnackbar("Nominal iuran harus antara Rp 1 dan Rp 100.000.000.")
            return
        }
        val names = rawMemberNames.split("\n", ",")
            .map { it.trim() }
            .filter { it.length >= 2 }

        runMutation("Kelas KasKU berhasil dibuat!") {
            repo.createClassRoom(safeName, treasurerName, merchantName, defaultFee, names, qrisImageBase64)
                .onFailure { err ->
                    val firestoreEx = generateSequence(err) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    Log.e(TAG, "createLiveClass failed: ${firestoreEx?.message ?: err.message}", err)
                }
                .map { created ->
                    _isMonitorLinkMode.value = false
                    _selectedClassId.value = created.id
                    _selectedMode.value = AppMode.FIREBASE_LIVE
                    onSuccess()
                }
        }
    }

    fun joinLiveClass(classCode: String, asMonitorMode: Boolean = true, onSuccess: () -> Unit) {
        val repo = firestoreRepository ?: return
        val normalized = ExportUtils.normalizeClassCode(classCode)
        if (normalized.length !in 4..16) {
            emitSnackbar("Kode kelas harus 4–16 huruf/angka.")
            return
        }
        runMutation("Terhubung ke kelas dalam Mode Monitor!") {
            repo.joinClassByCode(normalized).map { joinedId ->
                _isMonitorLinkMode.value = asMonitorMode
                _selectedClassId.value = joinedId
                _selectedMode.value = AppMode.FIREBASE_LIVE
                onSuccess()
            }
        }
    }

    fun submitQrisProof(
        payment: MemberPayment,
        amount: Long,
        note: String?,
        proofImageBase64: String,
        onSuccess: () -> Unit
    ) {
        val room = uiState.value.workspace.classRoom ?: return
        if (amount !in 1L..100_000_000L) {
            emitSnackbar("Nominal transfer harus lebih dari Rp 0.")
            return
        }
        if (proofImageBase64.length !in 10..350_000) {
            emitSnackbar("Foto bukti transfer tidak valid atau melebihi 350KB.")
            return
        }
        val submitUid = currentUserId ?: "demo_member"
        runMutation("Bukti transfer QRIS dikirim! Menunggu verifikasi bendahara.") {
            activeRepo().submitQrisProof(room, payment, amount, note, proofImageBase64, submitUid)
                .onSuccess { onSuccess() }
        }
    }

    fun approveQris(submission: QrisSubmission) {
        val state = uiState.value
        val room = state.workspace.classRoom ?: return
        val payment = state.workspace.payments.firstOrNull {
            it.periodId == submission.periodId && it.memberId == submission.memberId
        }
        runMutation("Pembayaran ${submission.memberName} disetujui & saldo diperbarui.") {
            activeRepo().approveQrisSubmission(room, submission, payment)
        }
    }

    fun rejectQris(submission: QrisSubmission, reason: String) {
        val state = uiState.value
        val room = state.workspace.classRoom ?: return
        val payment = state.workspace.payments.firstOrNull {
            it.periodId == submission.periodId && it.memberId == submission.memberId
        }
        runMutation("Pengajuan ${submission.memberName} ditolak.") {
            activeRepo().rejectQrisSubmission(room, submission, payment, reason)
        }
    }

    fun recordCashPayment(payment: MemberPayment, amount: Long) {
        val room = uiState.value.workspace.classRoom ?: return
        if (amount !in 1L..100_000_000L) {
            emitSnackbar("Nominal tunai harus lebih dari Rp 0.")
            return
        }
        runMutation("Pembayaran tunai ${payment.memberName} berhasil dicatat.") {
            activeRepo().recordCashPayment(room, payment, amount)
        }
    }

    fun toggleSlotPayment(
        payment: MemberPayment,
        markAsPaid: Boolean,
        method: PaymentMethod = PaymentMethod.CASH,
        customAmount: Long? = null
    ) {
        val room = uiState.value.workspace.classRoom ?: return
        val label = if (markAsPaid) {
            "${payment.memberName}${payment.monthLabel?.let { " ($it)" } ?: ""} ditandai Lunas."
        } else {
            "Status ${payment.memberName}${payment.monthLabel?.let { " ($it)" } ?: ""} dikembalikan Belum Bayar."
        }
        runMutation(label) {
            activeRepo().toggleOrRecordSlotPayment(room, payment, markAsPaid, method, customAmount)
        }
    }

    fun createPeriod(
        title: String,
        type: PeriodType,
        targetAmount: Long,
        dueDateLabel: String,
        onSuccess: () -> Unit
    ) {
        createBillPeriod(
            title = title,
            type = type,
            targetAmount = targetAmount,
            dueDateLabel = dueDateLabel,
            scheme = if (type == PeriodType.EVENT) PeriodScheme.SEKALI_BAYAR else PeriodScheme.BULANAN,
            startMonth = null,
            startYear = null,
            endMonth = null,
            endYear = null,
            onSuccess = onSuccess
        )
    }

    fun createBillPeriod(
        title: String,
        type: PeriodType,
        targetAmount: Long,
        dueDateLabel: String,
        scheme: PeriodScheme = PeriodScheme.BULANAN,
        startMonth: Int? = null,
        startYear: Int? = null,
        endMonth: Int? = null,
        endYear: Int? = null,
        onSuccess: () -> Unit
    ) {
        val state = uiState.value
        val room = state.workspace.classRoom ?: return
        val safeTitle = title.trim()
        if (safeTitle.length !in 2..60) {
            emitSnackbar("Nama tagihan harus 2–60 karakter.")
            return
        }
        if (targetAmount !in 1L..100_000_000L) {
            emitSnackbar("Nominal tagihan tidak valid.")
            return
        }
        val (monthKeys, monthLabels) = buildMonthRange(scheme, startMonth, startYear, endMonth, endYear)
        runMutation("Tagihan \"$safeTitle\" berhasil ditambahkan.") {
            activeRepo().createPeriod(
                classRoom = room,
                title = safeTitle,
                type = type,
                targetAmount = targetAmount,
                dueDateLabel = dueDateLabel,
                members = state.workspace.members,
                scheme = scheme,
                startMonth = startMonth,
                startYear = startYear,
                endMonth = endMonth,
                endYear = endYear,
                monthKeys = monthKeys,
                monthLabels = monthLabels
            ).map { newId ->
                _selectedPeriodId.value = newId
                onSuccess()
            }
        }
    }

    fun togglePeriodStatus(period: KasPeriod) {
        val room = uiState.value.workspace.classRoom ?: return
        val next = if (period.periodStatus == PeriodStatus.ACTIVE) PeriodStatus.ARCHIVED else PeriodStatus.ACTIVE
        runMutation("Status tagihan diubah menjadi ${next.label}.") {
            activeRepo().togglePeriodStatus(room, period, next)
        }
    }

    fun addMember(name: String, studentNumber: String, onSuccess: () -> Unit) {
        addMember(name, studentNumber, "", "", onSuccess)
    }

    fun addMember(name: String, studentNumber: String, gender: String, onSuccess: () -> Unit) {
        addMember(name, studentNumber, gender, "", onSuccess)
    }

    fun addMember(
        name: String,
        studentNumber: String,
        gender: String,
        email: String,
        onSuccess: () -> Unit
    ) {
        val state = uiState.value
        val room = state.workspace.classRoom ?: return
        val safeName = name.trim()
        if (safeName.length !in 2..60) {
            emitSnackbar("Nama anggota harus 2–60 karakter.")
            return
        }
        val cleanEmail = email.trim()
        if (cleanEmail.isNotEmpty() && !ExportUtils.isValidEmail(cleanEmail)) {
            emitSnackbar("Format email siswa tidak valid.")
            return
        }
        runMutation("Siswa \"$safeName\" berhasil ditambahkan.") {
            activeRepo().addMember(room, safeName, studentNumber, state.workspace.periods, gender, cleanEmail)
                .onSuccess { onSuccess() }
        }
    }

    fun updateMember(member: ClassMember, newName: String, newStudentNumber: String, onSuccess: () -> Unit) {
        updateMember(member, newName, newStudentNumber, member.gender, member.email, onSuccess)
    }

    fun updateMember(
        member: ClassMember,
        newName: String,
        newStudentNumber: String,
        newGender: String,
        onSuccess: () -> Unit
    ) {
        updateMember(member, newName, newStudentNumber, newGender, member.email, onSuccess)
    }

    fun updateMember(
        member: ClassMember,
        newName: String,
        newStudentNumber: String,
        newGender: String,
        newEmail: String,
        onSuccess: () -> Unit
    ) {
        val state = uiState.value
        val room = state.workspace.classRoom ?: return
        val safeName = newName.trim()
        if (safeName.length !in 2..60) {
            emitSnackbar("Nama anggota harus 2–60 karakter.")
            return
        }
        val cleanEmail = newEmail.trim()
        if (cleanEmail.isNotEmpty() && !ExportUtils.isValidEmail(cleanEmail)) {
            emitSnackbar("Format email siswa tidak valid.")
            return
        }
        val related = state.workspace.payments.filter { it.memberId == member.id }
        runMutation("Data siswa diperbarui.") {
            activeRepo().updateMember(room, member, safeName, newStudentNumber, related, newGender, cleanEmail)
                .onSuccess { onSuccess() }
        }
    }

    fun sendBillReminder(
        title: String,
        message: String,
        channel: String,
        reportUrl: String?,
        recipientMemberIds: List<String>,
        onSuccess: () -> Unit = {}
    ) {
        val state = uiState.value
        val room = state.workspace.classRoom ?: return
        val safeTitle = title.trim()
        val safeMessage = message.trim()
        if (safeTitle.length < 2 || safeMessage.length < 2) {
            emitSnackbar("Judul dan pesan pengingat wajib diisi.")
            return
        }
        val period = state.activePeriod
        val senderName = state.currentUserName ?: room.treasurerName.ifBlank { "Bendahara" }
        val actionLabel = if (channel == "EMAIL") {
            "Riwayat pengingat email dicatat!"
        } else {
            "Notifikasi pengingat kas dikirim ke anggota!"
        }
        runMutation(actionLabel) {
            activeRepo().sendBillReminder(
                classRoom = room,
                title = safeTitle,
                message = safeMessage,
                periodId = period?.id,
                periodTitle = period?.title ?: "Iuran Kas",
                reportUrl = reportUrl,
                recipientMemberIds = recipientMemberIds,
                recipientCount = recipientMemberIds.size,
                channel = channel,
                senderName = senderName
            ).onSuccess { onSuccess() }
        }
    }

    fun deleteMember(member: ClassMember) {
        val state = uiState.value
        val room = state.workspace.classRoom ?: return
        val related = state.workspace.payments.filter { it.memberId == member.id }
        runMutation("Siswa \"${member.name}\" dihapus.") {
            activeRepo().deleteMember(room, member.id, related)
        }
    }

    fun recordGeneralIncome(
        periodId: String,
        title: String,
        category: String,
        amount: Long,
        dateLabel: String,
        note: String? = null,
        receiptImageBase64: String? = null,
        onSuccess: () -> Unit
    ) {
        val room = uiState.value.workspace.classRoom ?: return
        val safeTitle = title.trim()
        if (safeTitle.length !in 2..80) {
            emitSnackbar("Judul pemasukan harus 2–80 karakter.")
            return
        }
        if (amount !in 1L..100_000_000L) {
            emitSnackbar("Nominal pemasukan harus lebih dari Rp 0.")
            return
        }
        val safePeriodId = periodId.ifBlank { uiState.value.activePeriod?.id ?: "kas_umum" }
        runMutation("Pemasukan \"$safeTitle\" dicatat & menambah saldo kas.") {
            activeRepo().recordGeneralIncome(room, safePeriodId, safeTitle, category, amount, dateLabel, note, receiptImageBase64)
                .onSuccess { onSuccess() }
        }
    }

    fun recordExpense(
        periodId: String,
        title: String,
        category: String,
        amount: Long,
        dateLabel: String,
        receiptImageBase64: String?,
        onSuccess: () -> Unit
    ) {
        recordExpense(periodId, title, category, amount, dateLabel, receiptImageBase64, null, onSuccess)
    }

    fun recordExpense(
        periodId: String,
        title: String,
        category: String,
        amount: Long,
        dateLabel: String,
        receiptImageBase64: String?,
        note: String?,
        onSuccess: () -> Unit
    ) {
        val room = uiState.value.workspace.classRoom ?: return
        val safeTitle = title.trim()
        if (safeTitle.length !in 2..80) {
            emitSnackbar("Keterangan pengeluaran harus 2–80 karakter.")
            return
        }
        if (amount !in 1L..100_000_000L) {
            emitSnackbar("Nominal pengeluaran harus lebih dari Rp 0.")
            return
        }
        val safePeriodId = periodId.ifBlank { uiState.value.activePeriod?.id ?: "kas_umum" }
        runMutation("Pengeluaran \"$safeTitle\" dicatat.") {
            activeRepo().recordExpense(room, safePeriodId, safeTitle, category, amount, dateLabel, receiptImageBase64, note)
                .onSuccess { onSuccess() }
        }
    }

    fun addCustomCategory(category: String, onSuccess: () -> Unit = {}) {
        val room = uiState.value.workspace.classRoom ?: return
        val clean = category.trim()
        if (clean.length !in 2..36) {
            emitSnackbar("Nama kategori harus 2–36 karakter.")
            return
        }
        runMutation("Kategori \"$clean\" ditambahkan.") {
            activeRepo().addCustomCategory(room, clean)
                .onSuccess { onSuccess() }
        }
    }

    fun updateReportBackground(backgroundId: String) {
        val room = uiState.value.workspace.classRoom ?: return
        runMutation("Tampilan background laporan diperbarui.") {
            activeRepo().updateReportBackground(room, backgroundId)
        }
    }

    fun addCoTreasurer(emailOrUid: String, fallbackName: String = "", onSuccess: () -> Unit = {}) {
        val room = uiState.value.workspace.classRoom ?: return
        if (emailOrUid.trim().length < 4) {
            emitSnackbar("Masukkan Email Google atau User ID yang valid.")
            return
        }
        runMutation("Bendahara pendamping berhasil ditambahkan!") {
            activeRepo().addCoTreasurer(room, emailOrUid, fallbackName)
                .onSuccess { onSuccess() }
        }
    }

    fun removeCoTreasurer(targetUid: String) {
        val room = uiState.value.workspace.classRoom ?: return
        runMutation("Bendahara pendamping dihapus dari pengelola.") {
            activeRepo().removeCoTreasurer(room, targetUid)
        }
    }

    fun restoreBackupSnapshot(snapshot: KasBackupSnapshot, onSuccess: () -> Unit = {}) {
        val room = uiState.value.workspace.classRoom ?: return
        runMutation("Data backup (${snapshot.members.size} siswa, ${snapshot.periods.size} tagihan) berhasil dipulihkan!") {
            activeRepo().restoreBackupSnapshot(room, snapshot)
                .onSuccess { onSuccess() }
        }
    }

    fun togglePublicMonitorEnabled(enabled: Boolean) {
        val room = uiState.value.workspace.classRoom ?: return
        val statusMsg = if (enabled) "Akses Web Monitor publik diaktifkan." else "Akses Web Monitor publik dijeda."
        runMutation(statusMsg) {
            activeRepo().updateClassSettings(
                classRoom = room,
                newClassName = room.name,
                newMerchantName = room.merchantName,
                newDefaultFee = room.defaultFee,
                newQrisImageBase64 = room.qrisImageBase64,
                monitorEnabled = enabled
            )
        }
    }

    fun updateClassSettings(
        newClassName: String,
        newMerchantName: String,
        newDefaultFee: Long,
        newQrisImageBase64: String?,
        monitorEnabled: Boolean = uiState.value.workspace.classRoom?.monitorEnabled ?: true,
        onSuccess: () -> Unit
    ) {
        val room = uiState.value.workspace.classRoom ?: return
        if (newClassName.trim().length !in 2..80) {
            emitSnackbar("Nama kelas harus 2–80 karakter.")
            return
        }
        if (newMerchantName.trim().isEmpty()) {
            emitSnackbar("Nama merchant QRIS tidak boleh kosong.")
            return
        }
        if (newDefaultFee !in 1L..100_000_000L) {
            emitSnackbar("Nominal iuran standar tidak valid.")
            return
        }
        runMutation("Pengaturan QRIS & Web Monitor disimpan.") {
            activeRepo().updateClassSettings(
                classRoom = room,
                newClassName = newClassName,
                newMerchantName = newMerchantName,
                newDefaultFee = newDefaultFee,
                newQrisImageBase64 = newQrisImageBase64,
                monitorEnabled = monitorEnabled
            ).onSuccess { onSuccess() }
        }
    }

    fun createSharedReportSnapshot(onSuccess: (SharedReport) -> Unit) {
        createSharedReportSnapshot(whatsappMessage = null, onSuccess = onSuccess)
    }

    fun createSharedReportSnapshot(whatsappMessage: String? = null, onSuccess: (SharedReport) -> Unit) {
        val state = uiState.value
        val room = state.workspace.classRoom ?: return
        val activePeriod = state.activePeriod
        val periodTitle = if (state.summaryScopeAllPeriods && state.workspace.periods.isNotEmpty()) {
            "Semua Periode (${state.workspace.periods.size} Periode)"
        } else {
            activePeriod?.title ?: "Laporan Kas"
        }

        val activePaymentByMember = state.periodPayments.associateBy { it.memberId }
        val membersSummary = state.crossPeriodMatrix.map { row ->
            val currentPay = activePaymentByMember[row.memberId]
            val arrears = (row.totalTarget - row.totalPaid).coerceAtLeast(0L)
            SharedReportMemberSummary(
                memberId = row.memberId,
                memberName = row.memberName,
                studentNumber = row.studentNumber,
                periodId = currentPay?.periodId ?: activePeriod?.id.orEmpty(),
                periodTitle = activePeriod?.title ?: periodTitle,
                status = currentPay?.status ?: if (arrears == 0L && row.totalPeriodsCount > 0) {
                    PaymentStatus.PAID.name
                } else {
                    PaymentStatus.UNPAID.name
                },
                paidAmount = currentPay?.paidAmount ?: row.totalPaid,
                targetAmount = currentPay?.targetAmount ?: row.totalTarget,
                totalPaid = row.totalPaid,
                totalTarget = row.totalTarget,
                arrearsAmount = arrears,
                paidPeriodsCount = row.paidPeriodsCount,
                totalPeriodsCount = row.totalPeriodsCount
            )
        }

        val transactionsSummary = state.allLedgerTransactions.take(250).map { tx ->
            SharedReportTransactionSummary(
                id = tx.id,
                title = tx.title,
                subtitle = tx.subtitle,
                periodId = tx.periodId,
                periodTitle = tx.periodTitle,
                amount = tx.amount,
                dateLabel = tx.dateLabel,
                type = tx.type.name
            )
        }

        val matrixWeeks = state.workspace.periods.map { p ->
            mapOf("key" to p.id, "label" to p.title, "amountDue" to p.targetAmount)
        }
        val matrixRows = state.crossPeriodMatrix.take(150).map { row ->
            mapOf(
                "memberId" to row.memberId,
                "name" to row.memberName,
                "arrearsAmount" to (row.totalTarget - row.totalPaid).coerceAtLeast(0L),
                "paidPeriodsCount" to row.paidPeriodsCount,
                "totalPeriodsCount" to row.totalPeriodsCount,
                "statuses" to row.cells.map { c ->
                    when (c.status) {
                        PaymentStatus.PAID -> "paid"
                        PaymentStatus.PENDING_VERIFICATION -> "pending"
                        PaymentStatus.UNPAID -> "unpaid"
                    }
                }
            )
        }
        val weeklyMatrixSummary = mapOf<String, Any>(
            "weeks" to matrixWeeks,
            "rows" to matrixRows
        )

        runMutation("Link laporan publik berhasil dibuat!") {
            activeRepo().createSharedReportSnapshot(
                classRoom = room,
                periodTitle = periodTitle,
                summary = state.summary,
                membersSummary = membersSummary,
                transactionsSummary = transactionsSummary,
                weeklyMatrixSummary = weeklyMatrixSummary,
                whatsappMessage = whatsappMessage
            ).map { created ->
                onSuccess(created)
            }
        }
    }

    fun toggleSharedReportActive(shareId: String, isActive: Boolean) {
        val room = uiState.value.workspace.classRoom ?: return
        val msg = if (isActive) "Link laporan publik diaktifkan." else "Link laporan publik dinonaktifkan."
        runMutation(msg) {
            activeRepo().toggleSharedReportActive(room, shareId, isActive)
        }
    }

    fun verifyPaymentConfirmation(confirmation: PaymentConfirmation) {
        val state = uiState.value
        val room = state.workspace.classRoom ?: return
        val normalizedName = confirmation.memberName.trim().lowercase(Locale.ROOT)
        val matchedPayment = state.workspace.payments.firstOrNull { p ->
            !confirmation.periodId.isNullOrBlank() &&
                !confirmation.memberId.isNullOrBlank() &&
                p.periodId == confirmation.periodId &&
                p.memberId == confirmation.memberId
        } ?: state.periodPayments.firstOrNull { p ->
            (!confirmation.memberId.isNullOrBlank() && p.memberId == confirmation.memberId) ||
                p.memberName.trim().lowercase(Locale.ROOT) == normalizedName
        } ?: state.workspace.payments.firstOrNull { p ->
            p.paymentStatus != PaymentStatus.PAID &&
                ((!confirmation.memberId.isNullOrBlank() && p.memberId == confirmation.memberId) ||
                    p.memberName.trim().lowercase(Locale.ROOT) == normalizedName)
        }
        val fallbackPeriod = state.workspace.periods.firstOrNull { it.id == confirmation.periodId }
            ?: state.activePeriod
            ?: state.workspace.periods.lastOrNull()

        runMutation("Konfirmasi pembayaran ${confirmation.memberName} diverifikasi & dicatat!") {
            activeRepo().verifyPaymentConfirmation(room, confirmation, matchedPayment, fallbackPeriod)
        }
    }

    fun rejectPaymentConfirmation(confirmation: PaymentConfirmation, reason: String) {
        val room = uiState.value.workspace.classRoom ?: return
        runMutation("Konfirmasi ${confirmation.memberName} ditolak.") {
            activeRepo().rejectPaymentConfirmation(room, confirmation, reason)
        }
    }

    fun updateUserProfile(
        displayName: String,
        photoBase64: String?,
        onSaved: () -> Unit = {}
    ) {
        val cleanName = displayName.trim().take(80)
        if (cleanName.isBlank()) {
            emitSnackbar("Nama profil tidak boleh kosong.")
            return
        }
        val uid = currentUserId ?: "demo_local"
        viewModelScope.launch {
            _isMutating.value = true
            try {
                _fallbackProfileName.value = cleanName
                _fallbackProfilePhoto.value = photoBase64
                themePreferencesRepository?.saveLocalProfile(uid, cleanName, photoBase64)

                if (currentUserId != null && firestoreRepository != null) {
                    val res = firestoreRepository.updateUserProfile(
                        uid = currentUserId,
                        displayName = cleanName,
                        email = currentUserEmail,
                        photoBase64 = photoBase64
                    )
                    res.onSuccess {
                        emitSnackbar("Foto & profil akun berhasil diperbarui.")
                        onSaved()
                    }.onFailure { err ->
                        emitSnackbar(unwrapFirestoreMessage(err, "Profil tersimpan lokal, gagal sinkron ke cloud."))
                    }
                } else {
                    emitSnackbar("Profil tersimpan.")
                    onSaved()
                }
            } finally {
                _isMutating.value = false
            }
        }
    }

    private fun runMutation(successMessage: String, block: suspend () -> Result<Unit>) {
        viewModelScope.launch {
            _isMutating.value = true
            try {
                val res = block()
                res.onSuccess {
                    val offlineNote = if (!uiState.value.isOnline && uiState.value.appMode == AppMode.FIREBASE_LIVE) {
                        " (Disimpan lokal, sinkron saat online)"
                    } else ""
                    emitSnackbar(successMessage + offlineNote)
                }.onFailure { err ->
                    emitSnackbar(unwrapFirestoreMessage(err, err.localizedMessage ?: "Operasi gagal."))
                }
            } finally {
                _isMutating.value = false
            }
        }
    }

    private fun buildMonthRange(
        scheme: PeriodScheme,
        startMonth: Int?,
        startYear: Int?,
        endMonth: Int?,
        endYear: Int?
    ): Pair<List<String>, List<String>> {
        if (scheme != PeriodScheme.BULANAN || startMonth == null || startYear == null || endMonth == null || endYear == null) {
            return emptyList<String>() to emptyList()
        }
        val shortNames = listOf("Jan", "Feb", "Mar", "Apr", "Mei", "Jun", "Jul", "Agu", "Sep", "Okt", "Nov", "Des")
        val keys = mutableListOf<String>()
        val labels = mutableListOf<String>()
        var y = startYear
        var m = startMonth.coerceIn(1, 12)
        val targetYm = endYear * 12 + endMonth.coerceIn(1, 12)
        var guard = 0
        while (y * 12 + m <= targetYm && guard < 18) {
            keys += String.format(Locale.US, "%04d-%02d", y, m)
            labels += "${shortNames[m - 1]} ${y % 100}"
            m++
            if (m > 12) {
                m = 1
                y++
            }
            guard++
        }
        return keys to labels
    }

    private data class Quad<A, B, C, D>(val a: A, val b: B, val c: C, val d: D)

    private companion object {
        const val TAG = "KasKelasVM"
    }
}
