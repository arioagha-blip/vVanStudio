package com.example.data

import com.example.data.model.ClassMember
import com.example.data.model.ClassRoom
import com.example.data.model.KasExpense
import com.example.data.model.KasIncome
import com.example.data.model.KasPeriod
import com.example.data.model.KasReminder
import com.example.data.model.MemberPayment
import com.example.data.model.PaymentConfirmation
import com.example.data.model.PaymentMethod
import com.example.data.model.PeriodScheme
import com.example.data.model.PeriodStatus
import com.example.data.model.PeriodType
import com.example.data.model.QrisSubmission
import com.example.data.model.SharedReport
import com.example.data.model.SharedReportMemberSummary
import com.example.data.model.SharedReportTransactionSummary
import com.example.data.model.TreasurySummary

data class ClassWorkspaceData(
    val classRoom: ClassRoom? = null,
    val periods: List<KasPeriod> = emptyList(),
    val members: List<ClassMember> = emptyList(),
    val payments: List<MemberPayment> = emptyList(),
    val qrisSubmissions: List<QrisSubmission> = emptyList(),
    val incomes: List<KasIncome> = emptyList(),
    val expenses: List<KasExpense> = emptyList(),
    val sharedReports: List<SharedReport> = emptyList(),
    val paymentConfirmations: List<PaymentConfirmation> = emptyList(),
    val reminders: List<KasReminder> = emptyList()
)

data class KasBackupSnapshot(
    val formatVersion: Int = 1,
    val exportedAt: String = "",
    val className: String = "",
    val classCode: String = "",
    val defaultFee: Long = 10_000L,
    val merchantName: String = "",
    val customCategories: List<String> = emptyList(),
    val periods: List<KasPeriod> = emptyList(),
    val members: List<ClassMember> = emptyList(),
    val payments: List<MemberPayment> = emptyList(),
    val incomes: List<KasIncome> = emptyList(),
    val expenses: List<KasExpense> = emptyList()
)

interface KasRepository {
    suspend fun submitQrisProof(
        classRoom: ClassRoom,
        payment: MemberPayment,
        amount: Long,
        note: String?,
        proofImageBase64: String,
        submittedByUid: String
    ): Result<Unit>

    suspend fun approveQrisSubmission(
        classRoom: ClassRoom,
        submission: QrisSubmission,
        currentPayment: MemberPayment?
    ): Result<Unit>

    suspend fun rejectQrisSubmission(
        classRoom: ClassRoom,
        submission: QrisSubmission,
        currentPayment: MemberPayment?,
        reason: String
    ): Result<Unit>

    suspend fun recordCashPayment(
        classRoom: ClassRoom,
        payment: MemberPayment,
        amount: Long
    ): Result<Unit>

    suspend fun toggleOrRecordSlotPayment(
        classRoom: ClassRoom,
        payment: MemberPayment,
        markAsPaid: Boolean,
        method: PaymentMethod = PaymentMethod.CASH,
        customAmount: Long? = null
    ): Result<Unit>

    suspend fun createPeriod(
        classRoom: ClassRoom,
        title: String,
        type: PeriodType,
        targetAmount: Long,
        dueDateLabel: String,
        members: List<ClassMember>,
        scheme: PeriodScheme = PeriodScheme.BULANAN,
        startMonth: Int? = null,
        startYear: Int? = null,
        endMonth: Int? = null,
        endYear: Int? = null,
        monthKeys: List<String> = emptyList(),
        monthLabels: List<String> = emptyList()
    ): Result<String>

    suspend fun togglePeriodStatus(
        classRoom: ClassRoom,
        period: KasPeriod,
        newStatus: PeriodStatus
    ): Result<Unit>

    suspend fun addMember(
        classRoom: ClassRoom,
        name: String,
        studentNumber: String,
        periods: List<KasPeriod>,
        gender: String = "",
        email: String = ""
    ): Result<Unit>

    suspend fun updateMember(
        classRoom: ClassRoom,
        member: ClassMember,
        newName: String,
        newStudentNumber: String,
        relatedPayments: List<MemberPayment>,
        newGender: String = member.gender,
        newEmail: String = member.email
    ): Result<Unit>

    suspend fun deleteMember(
        classRoom: ClassRoom,
        memberId: String,
        relatedPayments: List<MemberPayment>
    ): Result<Unit>

    suspend fun recordGeneralIncome(
        classRoom: ClassRoom,
        periodId: String,
        title: String,
        category: String,
        amount: Long,
        dateLabel: String,
        note: String? = null,
        receiptImageBase64: String? = null
    ): Result<Unit>

    suspend fun recordExpense(
        classRoom: ClassRoom,
        periodId: String,
        title: String,
        category: String,
        amount: Long,
        dateLabel: String,
        receiptImageBase64: String?,
        note: String? = null
    ): Result<Unit>

    suspend fun updateClassSettings(
        classRoom: ClassRoom,
        newClassName: String,
        newMerchantName: String,
        newDefaultFee: Long,
        newQrisImageBase64: String?,
        monitorEnabled: Boolean = classRoom.monitorEnabled,
        reportBackground: String = classRoom.reportBackground
    ): Result<Unit>

    suspend fun addCustomCategory(
        classRoom: ClassRoom,
        category: String
    ): Result<Unit>

    suspend fun updateReportBackground(
        classRoom: ClassRoom,
        backgroundId: String
    ): Result<Unit>

    suspend fun addCoTreasurer(
        classRoom: ClassRoom,
        emailOrUid: String,
        fallbackName: String = ""
    ): Result<Unit>

    suspend fun removeCoTreasurer(
        classRoom: ClassRoom,
        targetUid: String
    ): Result<Unit>

    suspend fun restoreBackupSnapshot(
        classRoom: ClassRoom,
        snapshot: KasBackupSnapshot
    ): Result<Unit>

    suspend fun createSharedReportSnapshot(
        classRoom: ClassRoom,
        periodTitle: String,
        summary: TreasurySummary,
        membersSummary: List<SharedReportMemberSummary>,
        transactionsSummary: List<SharedReportTransactionSummary>,
        weeklyMatrixSummary: Map<String, Any>? = null,
        whatsappMessage: String? = null
    ): Result<SharedReport>

    suspend fun toggleSharedReportActive(
        classRoom: ClassRoom,
        shareId: String,
        isActive: Boolean
    ): Result<Unit>

    suspend fun verifyPaymentConfirmation(
        classRoom: ClassRoom,
        confirmation: PaymentConfirmation,
        matchedPayment: MemberPayment?,
        fallbackPeriod: KasPeriod?
    ): Result<Unit>

    suspend fun rejectPaymentConfirmation(
        classRoom: ClassRoom,
        confirmation: PaymentConfirmation,
        reason: String
    ): Result<Unit>

    suspend fun sendBillReminder(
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
    ): Result<Unit>
}
