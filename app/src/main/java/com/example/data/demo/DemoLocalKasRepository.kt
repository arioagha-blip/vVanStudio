package com.example.data.demo

import com.example.data.ClassWorkspaceData
import com.example.data.KasBackupSnapshot
import com.example.data.KasRepository
import com.example.data.model.ActiveReportReminder
import com.example.data.model.ClassMember
import com.example.data.model.ClassRoom
import com.example.data.model.CoTreasurerEntry
import com.example.data.model.ConfirmationStatus
import com.example.data.model.KasExpense
import com.example.data.model.KasIncome
import com.example.data.model.KasPeriod
import com.example.data.model.KasReminder
import com.example.data.model.MemberPayment
import com.example.data.model.PaymentConfirmation
import com.example.data.model.PaymentMethod
import com.example.data.model.PaymentStatus
import com.example.data.model.PeriodScheme
import com.example.data.model.PeriodStatus
import com.example.data.model.PeriodType
import com.example.data.model.QrisSubmission
import com.example.data.model.SharedReport
import com.example.data.model.SharedReportMemberSummary
import com.example.data.model.SharedReportTransactionSummary
import com.example.data.model.SubmissionStatus
import com.example.data.model.TreasurySummary
import com.example.util.ExportUtils
import com.example.util.ImageUtils
import com.google.firebase.Timestamp
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.util.Date
import java.util.UUID

class DemoLocalKasRepository : KasRepository {

    private val _workspace = MutableStateFlow(createInitialDemoData())
    val workspace: StateFlow<ClassWorkspaceData> = _workspace.asStateFlow()

    private fun createInitialDemoData(): ClassWorkspaceData {
        val now = System.currentTimeMillis()
        fun ts(offsetHours: Long) = Timestamp(Date(now - offsetHours * 3600_000L))

        val classRoom = ClassRoom(
            id = "demo_class",
            name = "XII IPA 2 • Angkatan 2026",
            classCode = "XIIPA2",
            treasurerUid = "demo_treasurer",
            treasurerName = "Nadia Putri (Bendahara)",
            coTreasurerUids = emptyList(),
            coTreasurers = emptyList(),
            merchantName = "Kas Bersama XII IPA 2",
            qrisImageBase64 = null,
            reportBackground = "emerald_glass",
            customCategories = listOf("Perlengkapan Kelas", "Akademik", "Acara & Transport", "Konsumsi", "Donasi & Hibah"),
            defaultFee = 10_000L,
            memberUids = listOf("demo_treasurer", "demo_member"),
            createdAt = ts(720),
            updatedAt = ts(1)
        )

        val periods = listOf(
            KasPeriod(
                id = "p_minggu_1",
                title = "Kas Minggu 1",
                type = PeriodType.ROUTINE.name,
                scheme = PeriodScheme.MINGGUAN.name,
                targetAmount = 10_000L,
                dueDateLabel = "Jumat, 13 Nov",
                status = PeriodStatus.ACTIVE.name,
                treasurerUid = "demo_treasurer",
                createdAt = ts(336),
                updatedAt = ts(200)
            ),
            KasPeriod(
                id = "p_minggu_2",
                title = "Kas Minggu 2",
                type = PeriodType.ROUTINE.name,
                scheme = PeriodScheme.MINGGUAN.name,
                targetAmount = 10_000L,
                dueDateLabel = "Jumat, 27 Nov",
                status = PeriodStatus.ACTIVE.name,
                treasurerUid = "demo_treasurer",
                createdAt = ts(168),
                updatedAt = ts(10)
            ),
            KasPeriod(
                id = "p_study_tour",
                title = "Iuran Study Tour",
                type = PeriodType.EVENT.name,
                scheme = PeriodScheme.SEKALI_BAYAR.name,
                targetAmount = 50_000L,
                dueDateLabel = "10 Des 2026",
                status = PeriodStatus.ACTIVE.name,
                treasurerUid = "demo_treasurer",
                createdAt = ts(72),
                updatedAt = ts(5)
            )
        )

        val members = listOf(
            ClassMember(id = "m1", name = "Ahmad Fauzan", studentNumber = "01", gender = "Laki-laki", createdAt = ts(700)),
            ClassMember(id = "m2", name = "Alya Kartika", studentNumber = "02", gender = "Perempuan", createdAt = ts(700)),
            ClassMember(id = "m3", name = "Bagas Pratama", studentNumber = "03", gender = "Laki-laki", createdAt = ts(700)),
            ClassMember(id = "m4", name = "Citra Lestari", studentNumber = "04", gender = "Perempuan", createdAt = ts(700)),
            ClassMember(id = "m5", name = "Dimas Saputra", studentNumber = "05", gender = "Laki-laki", createdAt = ts(700)),
            ClassMember(id = "m6", name = "Farah Nabila", studentNumber = "06", gender = "Perempuan", createdAt = ts(700)),
            ClassMember(id = "m7", name = "Gilang Ramadhan", studentNumber = "07", gender = "Laki-laki", createdAt = ts(700)),
            ClassMember(id = "m8", name = "Hana Salsabila", studentNumber = "08", gender = "Perempuan", createdAt = ts(700)),
            ClassMember(id = "m9", name = "Nadia Putri", studentNumber = "09", gender = "Perempuan", createdAt = ts(700)),
            ClassMember(id = "m10", name = "Rizky Mahendra", studentNumber = "10", gender = "Laki-laki", createdAt = ts(700))
        )

        val payments = mutableListOf<MemberPayment>()
        members.forEachIndexed { idx, m ->
            val isQris = idx % 2 == 0
            val status = if (idx < 8) PaymentStatus.PAID else PaymentStatus.UNPAID
            payments.add(
                MemberPayment(
                    id = "p_minggu_1__${m.id}",
                    periodId = "p_minggu_1",
                    memberId = m.id,
                    memberName = m.name,
                    targetAmount = 10_000L,
                    paidAmount = if (status == PaymentStatus.PAID) 10_000L else 0L,
                    status = status.name,
                    method = if (status == PaymentStatus.PAID) {
                        if (isQris) PaymentMethod.QRIS.name else PaymentMethod.CASH.name
                    } else PaymentMethod.NONE.name,
                    paidAtLabel = if (status == PaymentStatus.PAID) "13 Nov 2026" else "-",
                    createdAt = ts(300 - idx.toLong()),
                    updatedAt = ts(200 - idx.toLong())
                )
            )
        }

        members.forEachIndexed { idx, m ->
            val (status, method, paidAmt, dateLabel) = when (idx) {
                0, 1, 8 -> Quad(PaymentStatus.PAID, PaymentMethod.QRIS, 10_000L, "24 Nov 2026")
                2, 3 -> Quad(PaymentStatus.PAID, PaymentMethod.CASH, 10_000L, "25 Nov 2026")
                4 -> Quad(PaymentStatus.PENDING_VERIFICATION, PaymentMethod.NONE, 0L, "-")
                5 -> Quad(PaymentStatus.PENDING_VERIFICATION, PaymentMethod.NONE, 0L, "-")
                6 -> Quad(PaymentStatus.UNPAID, PaymentMethod.QRIS, 5_000L, "26 Nov 2026")
                else -> Quad(PaymentStatus.UNPAID, PaymentMethod.NONE, 0L, "-")
            }
            payments.add(
                MemberPayment(
                    id = "p_minggu_2__${m.id}",
                    periodId = "p_minggu_2",
                    memberId = m.id,
                    memberName = m.name,
                    targetAmount = 10_000L,
                    paidAmount = paidAmt,
                    status = status.name,
                    method = method.name,
                    paidAtLabel = dateLabel,
                    createdAt = ts(150 - idx.toLong()),
                    updatedAt = ts(20 - idx.toLong())
                )
            )
        }

        members.forEachIndexed { idx, m ->
            val (status, method, paidAmt, dateLabel) = when (idx) {
                0, 8 -> Quad(PaymentStatus.PAID, PaymentMethod.QRIS, 50_000L, "26 Nov 2026")
                1 -> Quad(PaymentStatus.PAID, PaymentMethod.CASH, 50_000L, "27 Nov 2026")
                2 -> Quad(PaymentStatus.UNPAID, PaymentMethod.QRIS, 25_000L, "27 Nov 2026")
                3 -> Quad(PaymentStatus.PENDING_VERIFICATION, PaymentMethod.NONE, 0L, "-")
                else -> Quad(PaymentStatus.UNPAID, PaymentMethod.NONE, 0L, "-")
            }
            payments.add(
                MemberPayment(
                    id = "p_study_tour__${m.id}",
                    periodId = "p_study_tour",
                    memberId = m.id,
                    memberName = m.name,
                    targetAmount = 50_000L,
                    paidAmount = paidAmt,
                    status = status.name,
                    method = method.name,
                    paidAtLabel = dateLabel,
                    createdAt = ts(60 - idx.toLong()),
                    updatedAt = ts(10 - idx.toLong())
                )
            )
        }

        val submissions = listOf(
            QrisSubmission(
                id = "sub_demo_1",
                periodId = "p_minggu_2",
                memberId = "m5",
                memberName = "Dimas Saputra",
                submittedByUid = "demo_member",
                amount = 10_000L,
                note = "Transfer QRIS via GoPay",
                proofImageBase64 = ImageUtils.generateSampleProofBase64("Dimas Saputra", "Rp 10.000"),
                status = SubmissionStatus.PENDING.name,
                treasurerUid = "demo_treasurer",
                createdAt = ts(4),
                updatedAt = ts(4)
            ),
            QrisSubmission(
                id = "sub_demo_2",
                periodId = "p_minggu_2",
                memberId = "m6",
                memberName = "Farah Nabila",
                submittedByUid = "demo_member",
                amount = 10_000L,
                note = "Lunas minggu 2 (BCA Mobile)",
                proofImageBase64 = ImageUtils.generateSampleProofBase64("Farah Nabila", "Rp 10.000"),
                status = SubmissionStatus.PENDING.name,
                treasurerUid = "demo_treasurer",
                createdAt = ts(2),
                updatedAt = ts(2)
            ),
            QrisSubmission(
                id = "sub_demo_3",
                periodId = "p_study_tour",
                memberId = "m4",
                memberName = "Citra Lestari",
                submittedByUid = "demo_member",
                amount = 25_000L,
                note = "Cicilan tahap 1 Study Tour",
                proofImageBase64 = ImageUtils.generateSampleProofBase64("Citra Lestari", "Rp 25.000"),
                status = SubmissionStatus.PENDING.name,
                treasurerUid = "demo_treasurer",
                createdAt = ts(1),
                updatedAt = ts(1)
            )
        )

        val incomes = listOf(
            KasIncome(
                id = "inc_demo_1",
                periodId = "p_minggu_1",
                title = "Saldo Awal Semester Ganjil",
                category = "Saldo Awal",
                amount = 150_000L,
                dateLabel = "10 Nov 2026",
                note = "Sisa kas periode semester sebelumnya",
                recordedByUid = "demo_treasurer",
                treasurerUid = "demo_treasurer",
                createdAt = ts(500),
                updatedAt = ts(500)
            )
        )

        val expenses = listOf(
            KasExpense(
                id = "exp_1",
                periodId = "p_minggu_1",
                title = "Spidol Boardmarker & Penghapus",
                category = "Perlengkapan Kelas",
                amount = 24_000L,
                dateLabel = "15 Nov 2026",
                recordedByUid = "demo_treasurer",
                createdAt = ts(240),
                updatedAt = ts(240)
            ),
            KasExpense(
                id = "exp_2",
                periodId = "p_minggu_2",
                title = "Fotokopi Modul Latihan UAS",
                category = "Akademik",
                amount = 35_000L,
                dateLabel = "25 Nov 2026",
                recordedByUid = "demo_treasurer",
                createdAt = ts(30),
                updatedAt = ts(30)
            ),
            KasExpense(
                id = "exp_3",
                periodId = "p_study_tour",
                title = "DP Sewa Bus Pariwisata",
                category = "Acara & Transport",
                amount = 100_000L,
                dateLabel = "27 Nov 2026",
                recordedByUid = "demo_treasurer",
                createdAt = ts(12),
                updatedAt = ts(12)
            )
        )

        val confirmations = listOf(
            PaymentConfirmation(
                id = "conf_demo_1",
                shareId = "DemoPublicReport01",
                classId = "demo_class",
                treasurerUid = "demo_treasurer",
                memberId = "m7",
                memberName = "Gilang Ramadhan",
                periodId = "p_minggu_2",
                periodTitle = "Kas Minggu 2",
                amount = 5_000L,
                note = "Pelunasan sisa via link laporan publik",
                proofImageBase64 = ImageUtils.generateSampleProofBase64("Gilang Ramadhan", "Rp 5.000"),
                status = ConfirmationStatus.PENDING.raw,
                createdAt = ts(1),
                updatedAt = ts(1)
            )
        )

        return ClassWorkspaceData(
            classRoom = classRoom,
            periods = periods,
            members = members,
            payments = payments,
            qrisSubmissions = submissions,
            incomes = incomes,
            expenses = expenses,
            sharedReports = emptyList(),
            paymentConfirmations = confirmations
        )
    }

    override suspend fun submitQrisProof(
        classRoom: ClassRoom,
        payment: MemberPayment,
        amount: Long,
        note: String?,
        proofImageBase64: String,
        submittedByUid: String
    ): Result<Unit> {
        val now = Timestamp.now()
        val subId = "sub_${UUID.randomUUID().toString().take(8)}"
        _workspace.update { state ->
            val newSubmission = QrisSubmission(
                id = subId,
                periodId = payment.periodId,
                memberId = payment.memberId,
                memberName = payment.memberName,
                submittedByUid = submittedByUid,
                amount = amount,
                note = note?.takeIf { it.isNotBlank() },
                proofImageBase64 = proofImageBase64,
                status = SubmissionStatus.PENDING.name,
                treasurerUid = classRoom.treasurerUid,
                createdAt = now,
                updatedAt = now
            )
            val updatedPayments = state.payments.map {
                if (it.id == payment.id) {
                    it.copy(
                        status = PaymentStatus.PENDING_VERIFICATION.name,
                        rejectionReason = null,
                        updatedAt = now
                    )
                } else it
            }
            state.copy(
                payments = updatedPayments,
                qrisSubmissions = listOf(newSubmission) + state.qrisSubmissions
            )
        }
        return Result.success(Unit)
    }

    override suspend fun approveQrisSubmission(
        classRoom: ClassRoom,
        submission: QrisSubmission,
        currentPayment: MemberPayment?
    ): Result<Unit> {
        val now = Timestamp.now()
        val today = ExportUtils.todayDateLabel()
        _workspace.update { state ->
            val updatedSubs = state.qrisSubmissions.map {
                if (it.id == submission.id) it.copy(status = SubmissionStatus.APPROVED.name, updatedAt = now)
                else it
            }
            val updatedPayments = state.payments.map {
                val matchesTarget = if (currentPayment != null) {
                    it.id == currentPayment.id
                } else {
                    it.periodId == submission.periodId && it.memberId == submission.memberId
                }
                if (matchesTarget) {
                    val newPaid = it.paidAmount + submission.amount
                    val newStatus = if (newPaid >= it.targetAmount) PaymentStatus.PAID else PaymentStatus.UNPAID
                    it.copy(
                        paidAmount = newPaid,
                        status = newStatus.name,
                        method = PaymentMethod.QRIS.name,
                        paidAtLabel = today,
                        rejectionReason = null,
                        updatedAt = now
                    )
                } else it
            }
            state.copy(qrisSubmissions = updatedSubs, payments = updatedPayments)
        }
        return Result.success(Unit)
    }

    override suspend fun rejectQrisSubmission(
        classRoom: ClassRoom,
        submission: QrisSubmission,
        currentPayment: MemberPayment?,
        reason: String
    ): Result<Unit> {
        val now = Timestamp.now()
        _workspace.update { state ->
            val updatedSubs = state.qrisSubmissions.map {
                if (it.id == submission.id) {
                    it.copy(
                        status = SubmissionStatus.REJECTED.name,
                        rejectionReason = reason,
                        updatedAt = now
                    )
                } else it
            }
            val updatedPayments = state.payments.map {
                val matchesTarget = if (currentPayment != null) {
                    it.id == currentPayment.id
                } else {
                    it.periodId == submission.periodId && it.memberId == submission.memberId
                }
                if (matchesTarget) {
                    val newStatus = if (it.paidAmount >= it.targetAmount) PaymentStatus.PAID else PaymentStatus.UNPAID
                    it.copy(
                        status = newStatus.name,
                        rejectionReason = reason,
                        updatedAt = now
                    )
                } else it
            }
            state.copy(qrisSubmissions = updatedSubs, payments = updatedPayments)
        }
        return Result.success(Unit)
    }

    override suspend fun recordCashPayment(
        classRoom: ClassRoom,
        payment: MemberPayment,
        amount: Long
    ): Result<Unit> {
        val now = Timestamp.now()
        val today = ExportUtils.todayDateLabel()
        _workspace.update { state ->
            val updatedPayments = state.payments.map {
                if (it.id == payment.id) {
                    val newPaid = it.paidAmount + amount
                    val newStatus = if (newPaid >= it.targetAmount) PaymentStatus.PAID else PaymentStatus.UNPAID
                    it.copy(
                        paidAmount = newPaid,
                        status = newStatus.name,
                        method = PaymentMethod.CASH.name,
                        paidAtLabel = today,
                        rejectionReason = null,
                        updatedAt = now
                    )
                } else it
            }
            state.copy(payments = updatedPayments)
        }
        return Result.success(Unit)
    }

    override suspend fun toggleOrRecordSlotPayment(
        classRoom: ClassRoom,
        payment: MemberPayment,
        markAsPaid: Boolean,
        method: PaymentMethod,
        customAmount: Long?
    ): Result<Unit> {
        val now = Timestamp.now()
        val today = ExportUtils.todayDateLabel()
        _workspace.update { state ->
            val updated = state.payments.map {
                if (it.id == payment.id) {
                    if (markAsPaid) {
                        val target = (customAmount ?: it.targetAmount).coerceAtLeast(1L)
                        it.copy(
                            paidAmount = target,
                            status = PaymentStatus.PAID.name,
                            method = (if (method == PaymentMethod.NONE) PaymentMethod.CASH else method).name,
                            paidAtLabel = today,
                            rejectionReason = null,
                            updatedAt = now
                        )
                    } else {
                        it.copy(
                            paidAmount = 0L,
                            status = PaymentStatus.UNPAID.name,
                            method = PaymentMethod.NONE.name,
                            paidAtLabel = "-",
                            rejectionReason = null,
                            updatedAt = now
                        )
                    }
                } else it
            }
            state.copy(payments = updated)
        }
        return Result.success(Unit)
    }

    override suspend fun createPeriod(
        classRoom: ClassRoom,
        title: String,
        type: PeriodType,
        targetAmount: Long,
        dueDateLabel: String,
        members: List<ClassMember>,
        scheme: PeriodScheme,
        startMonth: Int?,
        startYear: Int?,
        endMonth: Int?,
        endYear: Int?,
        monthKeys: List<String>,
        monthLabels: List<String>
    ): Result<String> {
        val now = Timestamp.now()
        val periodId = "p_${UUID.randomUUID().toString().take(8)}"
        _workspace.update { state ->
            val newPeriod = KasPeriod(
                id = periodId,
                title = title,
                type = type.name,
                scheme = scheme.name,
                startMonth = startMonth,
                startYear = startYear,
                endMonth = endMonth,
                endYear = endYear,
                monthKeys = monthKeys,
                monthLabels = monthLabels,
                targetAmount = targetAmount,
                dueDateLabel = dueDateLabel,
                status = PeriodStatus.ACTIVE.name,
                treasurerUid = classRoom.treasurerUid,
                createdAt = now,
                updatedAt = now
            )
            val newPayments = mutableListOf<MemberPayment>()
            if (monthKeys.isEmpty()) {
                members.forEach { m ->
                    newPayments.add(
                        MemberPayment(
                            id = "${periodId}__${m.id}",
                            periodId = periodId,
                            memberId = m.id,
                            memberName = m.name,
                            targetAmount = targetAmount,
                            paidAmount = 0L,
                            status = PaymentStatus.UNPAID.name,
                            method = PaymentMethod.NONE.name,
                            paidAtLabel = "-",
                            treasurerUid = classRoom.treasurerUid,
                            createdAt = now,
                            updatedAt = now
                        )
                    )
                }
            } else {
                members.forEach { m ->
                    monthKeys.forEachIndexed { idx, mKey ->
                        val mLabel = monthLabels.getOrElse(idx) { mKey }
                        newPayments.add(
                            MemberPayment(
                                id = "${periodId}__${m.id}__${mKey.replace("-", "_")}",
                                periodId = periodId,
                                memberId = m.id,
                                memberName = m.name,
                                monthKey = mKey,
                                monthLabel = mLabel,
                                targetAmount = targetAmount,
                                paidAmount = 0L,
                                status = PaymentStatus.UNPAID.name,
                                method = PaymentMethod.NONE.name,
                                paidAtLabel = "-",
                                treasurerUid = classRoom.treasurerUid,
                                createdAt = now,
                                updatedAt = now
                            )
                        )
                    }
                }
            }
            state.copy(
                periods = state.periods + newPeriod,
                payments = state.payments + newPayments
            )
        }
        return Result.success(periodId)
    }

    override suspend fun togglePeriodStatus(
        classRoom: ClassRoom,
        period: KasPeriod,
        newStatus: PeriodStatus
    ): Result<Unit> {
        val now = Timestamp.now()
        _workspace.update { state ->
            state.copy(
                periods = state.periods.map {
                    if (it.id == period.id) it.copy(status = newStatus.name, updatedAt = now) else it
                }
            )
        }
        return Result.success(Unit)
    }

    override suspend fun addMember(
        classRoom: ClassRoom,
        name: String,
        studentNumber: String,
        periods: List<KasPeriod>,
        gender: String,
        email: String
    ): Result<Unit> {
        val now = Timestamp.now()
        val memberId = "m_${UUID.randomUUID().toString().take(8)}"
        _workspace.update { state ->
            val newMember = ClassMember(
                id = memberId,
                name = name,
                studentNumber = studentNumber,
                gender = gender,
                email = email.trim(),
                treasurerUid = classRoom.treasurerUid,
                createdAt = now,
                updatedAt = now
            )
            val newPayments = periods.flatMap { p ->
                if (p.monthKeys.isEmpty()) {
                    listOf(
                        MemberPayment(
                            id = "${p.id}__$memberId",
                            periodId = p.id,
                            memberId = memberId,
                            memberName = name,
                            targetAmount = p.targetAmount,
                            paidAmount = 0L,
                            status = PaymentStatus.UNPAID.name,
                            method = PaymentMethod.NONE.name,
                            paidAtLabel = "-",
                            treasurerUid = classRoom.treasurerUid,
                            createdAt = now,
                            updatedAt = now
                        )
                    )
                } else {
                    p.monthKeys.mapIndexed { idx, mKey ->
                        MemberPayment(
                            id = "${p.id}__${memberId}__${mKey.replace("-", "_")}",
                            periodId = p.id,
                            memberId = memberId,
                            memberName = name,
                            monthKey = mKey,
                            monthLabel = p.monthLabels.getOrElse(idx) { mKey },
                            targetAmount = p.targetAmount,
                            paidAmount = 0L,
                            status = PaymentStatus.UNPAID.name,
                            method = PaymentMethod.NONE.name,
                            paidAtLabel = "-",
                            treasurerUid = classRoom.treasurerUid,
                            createdAt = now,
                            updatedAt = now
                        )
                    }
                }
            }
            state.copy(
                members = (state.members + newMember).sortedBy { it.name },
                payments = state.payments + newPayments
            )
        }
        return Result.success(Unit)
    }

    override suspend fun updateMember(
        classRoom: ClassRoom,
        member: ClassMember,
        newName: String,
        newStudentNumber: String,
        relatedPayments: List<MemberPayment>,
        newGender: String,
        newEmail: String
    ): Result<Unit> {
        val now = Timestamp.now()
        _workspace.update { state ->
            state.copy(
                members = state.members.map {
                    if (it.id == member.id) {
                        it.copy(
                            name = newName,
                            studentNumber = newStudentNumber,
                            gender = newGender,
                            email = newEmail.trim(),
                            updatedAt = now
                        )
                    } else it
                },
                payments = state.payments.map {
                    if (it.memberId == member.id) it.copy(memberName = newName, updatedAt = now)
                    else it
                }
            )
        }
        return Result.success(Unit)
    }

    override suspend fun deleteMember(
        classRoom: ClassRoom,
        memberId: String,
        relatedPayments: List<MemberPayment>
    ): Result<Unit> {
        _workspace.update { state ->
            state.copy(
                members = state.members.filterNot { it.id == memberId },
                payments = state.payments.filterNot { it.memberId == memberId }
            )
        }
        return Result.success(Unit)
    }

    override suspend fun recordGeneralIncome(
        classRoom: ClassRoom,
        periodId: String,
        title: String,
        category: String,
        amount: Long,
        dateLabel: String,
        note: String?,
        receiptImageBase64: String?
    ): Result<Unit> {
        val now = Timestamp.now()
        val incId = "inc_${UUID.randomUUID().toString().take(8)}"
        _workspace.update { state ->
            val newIncome = KasIncome(
                id = incId,
                periodId = periodId,
                title = title,
                category = category,
                amount = amount,
                dateLabel = dateLabel,
                note = note?.takeIf { it.isNotBlank() },
                receiptImageBase64 = receiptImageBase64,
                recordedByUid = classRoom.treasurerUid,
                treasurerUid = classRoom.treasurerUid,
                createdAt = now,
                updatedAt = now
            )
            state.copy(incomes = listOf(newIncome) + state.incomes)
        }
        return Result.success(Unit)
    }

    override suspend fun recordExpense(
        classRoom: ClassRoom,
        periodId: String,
        title: String,
        category: String,
        amount: Long,
        dateLabel: String,
        receiptImageBase64: String?,
        note: String?
    ): Result<Unit> {
        val now = Timestamp.now()
        val expId = "exp_${UUID.randomUUID().toString().take(8)}"
        _workspace.update { state ->
            val newExpense = KasExpense(
                id = expId,
                periodId = periodId,
                title = title,
                category = category,
                amount = amount,
                dateLabel = dateLabel,
                note = note?.takeIf { it.isNotBlank() },
                receiptImageBase64 = receiptImageBase64,
                recordedByUid = classRoom.treasurerUid,
                treasurerUid = classRoom.treasurerUid,
                createdAt = now,
                updatedAt = now
            )
            state.copy(expenses = listOf(newExpense) + state.expenses)
        }
        return Result.success(Unit)
    }

    override suspend fun updateClassSettings(
        classRoom: ClassRoom,
        newClassName: String,
        newMerchantName: String,
        newDefaultFee: Long,
        newQrisImageBase64: String?,
        monitorEnabled: Boolean,
        reportBackground: String
    ): Result<Unit> {
        val now = Timestamp.now()
        _workspace.update { state ->
            state.copy(
                classRoom = state.classRoom?.copy(
                    name = newClassName,
                    merchantName = newMerchantName,
                    defaultFee = newDefaultFee,
                    qrisImageBase64 = newQrisImageBase64,
                    monitorEnabled = monitorEnabled,
                    reportBackground = reportBackground,
                    updatedAt = now
                )
            )
        }
        return Result.success(Unit)
    }

    override suspend fun addCustomCategory(
        classRoom: ClassRoom,
        category: String
    ): Result<Unit> {
        val safe = category.trim().take(40)
        if (safe.length < 2) return Result.failure(IllegalArgumentException("Nama kategori minimal 2 karakter."))
        _workspace.update { state ->
            val current = state.classRoom?.customCategories ?: emptyList()
            val merged = (current + safe).distinctBy { it.lowercase() }.take(30)
            state.copy(classRoom = state.classRoom?.copy(customCategories = merged, updatedAt = Timestamp.now()))
        }
        return Result.success(Unit)
    }

    override suspend fun updateReportBackground(
        classRoom: ClassRoom,
        backgroundId: String
    ): Result<Unit> {
        _workspace.update { state ->
            state.copy(classRoom = state.classRoom?.copy(reportBackground = backgroundId, updatedAt = Timestamp.now()))
        }
        return Result.success(Unit)
    }

    override suspend fun addCoTreasurer(
        classRoom: ClassRoom,
        emailOrUid: String,
        fallbackName: String
    ): Result<Unit> {
        val cleaned = emailOrUid.trim()
        if (cleaned.length < 3) {
            return Result.failure(IllegalArgumentException("Masukkan email atau User ID bendahara yang valid."))
        }
        val uid = if (cleaned.contains("@")) {
            "co_${cleaned.substringBefore("@").replace(Regex("[^a-zA-Z0-9_]"), "").take(12)}"
        } else cleaned
        val displayName = fallbackName.ifBlank {
            if (cleaned.contains("@")) cleaned.substringBefore("@") else "Bendahara $uid"
        }
        val entry = CoTreasurerEntry(
            uid = uid,
            name = displayName,
            email = if (cleaned.contains("@")) cleaned else "",
            role = "Bendahara",
            addedAtLabel = ExportUtils.todayDateLabel()
        )
        _workspace.update { state ->
            val room = state.classRoom ?: return@update state
            if (uid in room.coTreasurerUids || uid == room.treasurerUid) return@update state
            state.copy(
                classRoom = room.copy(
                    coTreasurerUids = room.coTreasurerUids + uid,
                    coTreasurers = room.coTreasurers + entry,
                    memberUids = (room.memberUids + uid).distinct(),
                    updatedAt = Timestamp.now()
                )
            )
        }
        return Result.success(Unit)
    }

    override suspend fun removeCoTreasurer(
        classRoom: ClassRoom,
        targetUid: String
    ): Result<Unit> {
        _workspace.update { state ->
            val room = state.classRoom ?: return@update state
            state.copy(
                classRoom = room.copy(
                    coTreasurerUids = room.coTreasurerUids.filterNot { it == targetUid },
                    coTreasurers = room.coTreasurers.filterNot { it.uid == targetUid },
                    updatedAt = Timestamp.now()
                )
            )
        }
        return Result.success(Unit)
    }

    override suspend fun restoreBackupSnapshot(
        classRoom: ClassRoom,
        snapshot: KasBackupSnapshot
    ): Result<Unit> {
        val now = Timestamp.now()
        _workspace.update { state ->
            val room = state.classRoom ?: return@update state
            state.copy(
                classRoom = room.copy(
                    name = snapshot.className.ifBlank { room.name },
                    merchantName = snapshot.merchantName.ifBlank { room.merchantName },
                    defaultFee = snapshot.defaultFee.coerceAtLeast(1000L),
                    customCategories = snapshot.customCategories.ifEmpty { room.customCategories },
                    updatedAt = now
                ),
                periods = snapshot.periods.ifEmpty { state.periods },
                members = snapshot.members.ifEmpty { state.members },
                payments = snapshot.payments.ifEmpty { state.payments },
                incomes = snapshot.incomes,
                expenses = snapshot.expenses
            )
        }
        return Result.success(Unit)
    }

    override suspend fun createSharedReportSnapshot(
        classRoom: ClassRoom,
        periodTitle: String,
        summary: TreasurySummary,
        membersSummary: List<SharedReportMemberSummary>,
        transactionsSummary: List<SharedReportTransactionSummary>,
        weeklyMatrixSummary: Map<String, Any>?,
        whatsappMessage: String?
    ): Result<SharedReport> {
        val now = Timestamp.now()
        val shareId = ExportUtils.generateShareId(20)
        val report = SharedReport(
            id = shareId,
            shareId = shareId,
            classId = classRoom.id,
            className = classRoom.name,
            classCode = classRoom.classCode,
            treasurerUid = classRoom.treasurerUid,
            coTreasurerUids = classRoom.coTreasurerUids,
            treasurerName = classRoom.treasurerName,
            merchantName = classRoom.merchantName,
            qrisImageBase64 = classRoom.qrisImageBase64,
            reportBackground = classRoom.reportBackground,
            whatsappMessage = whatsappMessage,
            periodTitle = periodTitle,
            defaultFee = classRoom.defaultFee,
            totalIncome = summary.totalVerifiedIncome,
            totalExpense = summary.totalExpenses,
            netBalance = summary.netBalance,
            active = true,
            membersSummary = membersSummary.take(150),
            transactionsSummary = transactionsSummary.take(250),
            createdAt = now,
            updatedAt = now
        )
        _workspace.update { state ->
            state.copy(sharedReports = listOf(report) + state.sharedReports)
        }
        return Result.success(report)
    }

    override suspend fun toggleSharedReportActive(
        classRoom: ClassRoom,
        shareId: String,
        isActive: Boolean
    ): Result<Unit> {
        val now = Timestamp.now()
        _workspace.update { state ->
            state.copy(
                sharedReports = state.sharedReports.map {
                    if (it.shareId == shareId) it.copy(active = isActive, updatedAt = now) else it
                }
            )
        }
        return Result.success(Unit)
    }

    override suspend fun verifyPaymentConfirmation(
        classRoom: ClassRoom,
        confirmation: PaymentConfirmation,
        matchedPayment: MemberPayment?,
        fallbackPeriod: KasPeriod?
    ): Result<Unit> {
        val now = Timestamp.now()
        val today = ExportUtils.todayDateLabel()
        _workspace.update { state ->
            val updatedConfs = state.paymentConfirmations.map {
                if (it.id == confirmation.id) {
                    it.copy(
                        status = ConfirmationStatus.VERIFIED.raw,
                        verifiedByUid = classRoom.treasurerUid,
                        updatedAt = now
                    )
                } else it
            }
            val updatedPayments = when {
                matchedPayment != null -> state.payments.map {
                    if (it.id == matchedPayment.id) {
                        val newPaid = it.paidAmount + confirmation.amount
                        val newStatus = if (newPaid >= it.targetAmount) PaymentStatus.PAID else PaymentStatus.UNPAID
                        it.copy(
                            paidAmount = newPaid,
                            status = newStatus.name,
                            method = PaymentMethod.QRIS.name,
                            paidAtLabel = today,
                            rejectionReason = null,
                            updatedAt = now
                        )
                    } else it
                }
                fallbackPeriod != null -> {
                    val pubPayment = MemberPayment(
                        id = "pub_${confirmation.id}",
                        periodId = confirmation.periodId ?: fallbackPeriod.id,
                        memberId = confirmation.memberId ?: "pub_${confirmation.id}",
                        memberName = confirmation.memberName,
                        targetAmount = confirmation.amount,
                        paidAmount = confirmation.amount,
                        status = PaymentStatus.PAID.name,
                        method = PaymentMethod.QRIS.name,
                        paidAtLabel = today,
                        treasurerUid = classRoom.treasurerUid,
                        memberUids = classRoom.memberUids,
                        createdAt = now,
                        updatedAt = now
                    )
                    state.payments + pubPayment
                }
                else -> state.payments
            }
            state.copy(paymentConfirmations = updatedConfs, payments = updatedPayments)
        }
        return Result.success(Unit)
    }

    override suspend fun rejectPaymentConfirmation(
        classRoom: ClassRoom,
        confirmation: PaymentConfirmation,
        reason: String
    ): Result<Unit> {
        val now = Timestamp.now()
        val safeReason = reason.trim().ifBlank { "Bukti atau nominal belum sesuai." }.take(200)
        _workspace.update { state ->
            state.copy(
                paymentConfirmations = state.paymentConfirmations.map {
                    if (it.id == confirmation.id) {
                        it.copy(
                            status = ConfirmationStatus.REJECTED.raw,
                            rejectionReason = safeReason,
                            verifiedByUid = classRoom.treasurerUid,
                            updatedAt = now
                        )
                    } else it
                }
            )
        }
        return Result.success(Unit)
    }

    override suspend fun sendBillReminder(
        classRoom: ClassRoom,
        title: String,
        message: String,
        periodId: String?,
        periodTitle: String,
        reportUrl: String?,
        recipientMemberIds: List<String>,
        recipientCount: Int,
        channel: String,
        senderName: String
    ): Result<Unit> {
        val now = Timestamp.now()
        val remId = "rem_${UUID.randomUUID().toString().take(8)}"
        val reminder = KasReminder(
            id = remId,
            title = title.trim().take(100),
            message = message.trim().take(1500),
            periodId = periodId,
            periodTitle = periodTitle.trim().take(80),
            reportUrl = reportUrl?.trim()?.take(300)?.takeIf { it.isNotEmpty() },
            recipientMemberIds = recipientMemberIds.take(150),
            recipientCount = recipientCount.coerceIn(0, 150),
            channel = channel,
            sentByUid = classRoom.treasurerUid,
            sentByName = senderName.trim().ifBlank { classRoom.treasurerName }.take(60),
            treasurerUid = classRoom.treasurerUid,
            memberUids = classRoom.memberUids,
            createdAt = now
        )
        val activeReportRem = ActiveReportReminder(
            id = remId,
            title = reminder.title,
            message = reminder.message,
            periodTitle = reminder.periodTitle,
            createdAtLabel = ExportUtils.todayDateLabel()
        )
        _workspace.update { state ->
            state.copy(
                reminders = listOf(reminder) + state.reminders,
                sharedReports = state.sharedReports.map { report ->
                    if (report.active) report.copy(activeReminder = activeReportRem, updatedAt = now)
                    else report
                }
            )
        }
        return Result.success(Unit)
    }

    private data class Quad<A, B, C, D>(val a: A, val b: B, val c: C, val d: D)
}
