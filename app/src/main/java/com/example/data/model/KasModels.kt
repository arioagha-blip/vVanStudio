package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.PropertyName

enum class PeriodType(val label: String) {
    ROUTINE("Kas Rutin"),
    EVENT("Iuran Acara");

    companion object {
        fun fromRaw(raw: String?): PeriodType =
            entries.firstOrNull { it.name == raw } ?: ROUTINE
    }
}

enum class PeriodScheme(val label: String) {
    MINGGUAN("Mingguan"),
    BULANAN("Bulanan"),
    SEKALI_BAYAR("Sekali Bayar"),
    TABUNGAN("Tabungan");

    companion object {
        fun fromRaw(raw: String?): PeriodScheme =
            entries.firstOrNull { it.name == raw } ?: BULANAN
    }
}

enum class PeriodStatus(val label: String) {
    ACTIVE("Aktif"),
    ARCHIVED("Arsip");

    companion object {
        fun fromRaw(raw: String?): PeriodStatus =
            entries.firstOrNull { it.name == raw } ?: ACTIVE
    }
}

enum class PaymentStatus(val label: String) {
    PAID("Sudah Bayar"),
    PENDING_VERIFICATION("Menunggu Verifikasi"),
    UNPAID("Belum Bayar");

    companion object {
        fun fromRaw(raw: String?): PaymentStatus =
            entries.firstOrNull { it.name == raw } ?: UNPAID
    }
}

enum class PaymentMethod(val label: String) {
    NONE("-"),
    QRIS("QRIS"),
    CASH("Cash");

    companion object {
        fun fromRaw(raw: String?): PaymentMethod =
            entries.firstOrNull { it.name == raw } ?: NONE
    }
}

enum class SubmissionStatus(val label: String) {
    PENDING("Menunggu"),
    APPROVED("Disetujui"),
    REJECTED("Ditolak");

    companion object {
        fun fromRaw(raw: String?): SubmissionStatus =
            entries.firstOrNull { it.name == raw } ?: PENDING
    }
}

enum class MemberGenderFilter(val label: String) {
    ALL("Total"),
    LAKI_LAKI("Laki-laki"),
    PEREMPUAN("Perempuan")
}

@Keep
@IgnoreExtraProperties
data class CoTreasurerEntry(
    val uid: String = "",
    val name: String = "",
    val email: String = "",
    val role: String = "Bendahara Pendamping",
    val addedAtLabel: String = ""
)

@Keep
@IgnoreExtraProperties
data class ClassRoom(
    @DocumentId val id: String = "",
    val name: String = "",
    val classCode: String = "",
    val treasurerUid: String = "",
    val treasurerName: String = "",
    val coTreasurerUids: List<String> = emptyList(),
    val coTreasurers: List<CoTreasurerEntry> = emptyList(),
    val merchantName: String = "",
    val qrisImageBase64: String? = null,
    val monitorEnabled: Boolean = true,
    val reportBackground: String = "emerald_glass",
    val customCategories: List<String> = emptyList(),
    val defaultFee: Long = 10_000L,
    val memberUids: List<String> = emptyList(),
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    fun hasTreasurerAccess(uid: String?): Boolean =
        !uid.isNullOrBlank() && (treasurerUid == uid || uid in coTreasurerUids)

    fun roleLabelFor(uid: String?): String = when {
        uid != null && treasurerUid == uid -> "Bendahara Utama"
        uid != null && uid in coTreasurerUids -> "Bendahara"
        else -> "Anggota"
    }
}

@Keep
@IgnoreExtraProperties
data class KasPeriod(
    @DocumentId val id: String = "",
    val title: String = "",
    val type: String = PeriodType.ROUTINE.name,
    val scheme: String = PeriodScheme.BULANAN.name,
    val startMonth: Int? = null,
    val startYear: Int? = null,
    val endMonth: Int? = null,
    val endYear: Int? = null,
    val monthKeys: List<String> = emptyList(),
    val monthLabels: List<String> = emptyList(),
    val targetAmount: Long = 10_000L,
    val dueDateLabel: String = "",
    val status: String = PeriodStatus.ACTIVE.name,
    val treasurerUid: String = "",
    val memberUids: List<String> = emptyList(),
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    val periodType: PeriodType get() = PeriodType.fromRaw(type)
    val periodScheme: PeriodScheme get() = PeriodScheme.fromRaw(scheme)
    val periodStatus: PeriodStatus get() = PeriodStatus.fromRaw(status)
}

@Keep
@IgnoreExtraProperties
data class ClassMember(
    @DocumentId val id: String = "",
    val name: String = "",
    val studentNumber: String = "",
    val gender: String = "",
    val email: String = "",
    val nim: String? = null,
    val telegramUsername: String? = null,
    val joinedWeekKey: String? = null,
    val totalExpectedWeeks: Int = 0,
    val paidWeeksCount: Int = 0,
    val arrearsWeeksCount: Int = 0,
    val arrearsAmount: Long = 0L,
    val lastSyncedAt: Timestamp? = null,
    val linkedUid: String? = null,
    val treasurerUid: String = "",
    val memberUids: List<String> = emptyList(),
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    val isMale: Boolean
        get() = gender.equals("L", ignoreCase = true) || gender.equals("Laki-laki", ignoreCase = true)
    val isFemale: Boolean
        get() = gender.equals("P", ignoreCase = true) || gender.equals("Perempuan", ignoreCase = true)
    val normalizedGenderLabel: String
        get() = when {
            isMale -> "Laki-laki"
            isFemale -> "Perempuan"
            else -> "Belum diisi"
        }
}

@Keep
@IgnoreExtraProperties
data class MemberPayment(
    @DocumentId val id: String = "",
    val periodId: String = "",
    val memberId: String = "",
    val memberName: String = "",
    val monthKey: String? = null,
    val monthLabel: String? = null,
    val targetAmount: Long = 10_000L,
    val paidAmount: Long = 0L,
    val status: String = PaymentStatus.UNPAID.name,
    val method: String = PaymentMethod.NONE.name,
    val paidAtLabel: String = "-",
    val note: String? = null,
    val recordedByUid: String? = null,
    val rejectionReason: String? = null,
    val treasurerUid: String = "",
    val memberUids: List<String> = emptyList(),
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    val paymentStatus: PaymentStatus get() = PaymentStatus.fromRaw(status)
    val paymentMethod: PaymentMethod get() = PaymentMethod.fromRaw(method)
    val remainingAmount: Long get() = (targetAmount - paidAmount).coerceAtLeast(0L)
}

@Keep
@IgnoreExtraProperties
data class QrisSubmission(
    @DocumentId val id: String = "",
    val periodId: String = "",
    val memberId: String = "",
    val memberName: String = "",
    val submittedByUid: String = "",
    val amount: Long = 0L,
    val note: String? = null,
    val proofImageBase64: String = "",
    val status: String = SubmissionStatus.PENDING.name,
    val rejectionReason: String? = null,
    val coTreasurerUids: List<String> = emptyList(),
    val treasurerUid: String = "",
    val memberUids: List<String> = emptyList(),
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    val submissionStatus: SubmissionStatus get() = SubmissionStatus.fromRaw(status)
}

@Keep
@IgnoreExtraProperties
data class KasIncome(
    @DocumentId val id: String = "",
    val periodId: String = "",
    val title: String = "",
    val category: String = "",
    val amount: Long = 0L,
    val dateLabel: String = "",
    val note: String? = null,
    val receiptImageBase64: String? = null,
    val recordedByUid: String = "",
    val treasurerUid: String = "",
    val memberUids: List<String> = emptyList(),
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class KasExpense(
    @DocumentId val id: String = "",
    val periodId: String = "",
    val title: String = "",
    val category: String = "",
    val amount: Long = 0L,
    val dateLabel: String = "",
    val note: String? = null,
    val receiptImageBase64: String? = null,
    val recordedByUid: String = "",
    val treasurerUid: String = "",
    val memberUids: List<String> = emptyList(),
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
)

data class TreasurySummary(
    val netBalance: Long = 0L,
    val totalVerifiedIncome: Long = 0L,
    val qrisIncome: Long = 0L,
    val cashIncome: Long = 0L,
    val otherIncome: Long = 0L,
    val totalExpenses: Long = 0L,
    val paidCount: Int = 0,
    val pendingCount: Int = 0,
    val unpaidCount: Int = 0,
    val totalMembers: Int = 0
) {
    val progressFraction: Float
        get() = if (totalMembers <= 0) 0f else paidCount.toFloat() / totalMembers.toFloat()
}

enum class LedgerItemType {
    INCOME_QRIS,
    INCOME_CASH,
    INCOME_OTHER,
    EXPENSE
}

data class LedgerTransactionItem(
    val id: String,
    val title: String,
    val subtitle: String,
    val periodId: String,
    val periodTitle: String,
    val amount: Long,
    val dateLabel: String,
    val type: LedgerItemType,
    val sortEpochMillis: Long,
    val receiptImageBase64: String? = null,
    val detailNote: String? = null
)

data class PeriodCashflowStat(
    val periodId: String,
    val periodTitle: String,
    val periodType: PeriodType,
    val qrisIncome: Long,
    val cashIncome: Long,
    val totalIncome: Long,
    val totalExpense: Long
)

data class CrossPeriodCell(
    val periodId: String,
    val periodTitle: String,
    val periodType: PeriodType,
    val status: PaymentStatus,
    val paidAmount: Long,
    val targetAmount: Long
)

data class CrossPeriodMemberRow(
    val memberId: String,
    val memberName: String,
    val studentNumber: String,
    val cells: List<CrossPeriodCell>,
    val totalPaid: Long,
    val totalTarget: Long,
    val paidPeriodsCount: Int,
    val totalPeriodsCount: Int
) {
    val compliancePercent: Int
        get() = if (totalTarget <= 0L) 0 else ((totalPaid * 100L) / totalTarget).toInt().coerceIn(0, 100)
}

data class MemberBillingSlotRow(
    val member: ClassMember,
    val slotPayments: List<MemberPayment>,
    val totalPaid: Long,
    val totalTarget: Long
) {
    val isFullyPaid: Boolean
        get() = slotPayments.isNotEmpty() && slotPayments.all { it.paymentStatus == PaymentStatus.PAID }
}

data class HistoryAuditSummary(
    val totalIncome: Long = 0L,
    val totalExpense: Long = 0L,
    val netFlow: Long = 0L,
    val transactionCount: Int = 0
)

enum class AppMode {
    DEMO_LOCAL,
    FIREBASE_LIVE
}

enum class MemberStatusFilter(val label: String) {
    ALL("Semua"),
    PAID("Sudah Bayar"),
    PENDING("Menunggu"),
    UNPAID("Belum Bayar")
}

enum class HistoryFilter(val label: String) {
    ALL("Semua"),
    INCOME("Pemasukan"),
    EXPENSE("Pengeluaran")
}

enum class ConfirmationStatus(val raw: String, val label: String) {
    PENDING("pending", "Menunggu"),
    VERIFIED("verified", "Terverifikasi"),
    REJECTED("rejected", "Ditolak");

    companion object {
        fun fromRaw(raw: String?): ConfirmationStatus =
            entries.firstOrNull { it.raw.equals(raw, ignoreCase = true) } ?: PENDING
    }
}

enum class ReportBackgroundPreset(val id: String, val label: String) {
    EMERALD_GLASS("emerald_glass", "Mint Zamrud"),
    SKY_GLASS("sky_glass", "Biru Pastel"),
    LAVENDER_GLASS("lavender_glass", "Lavender"),
    AMBER_GLASS("amber_glass", "Emas Hangat"),
    MIDNIGHT_GLASS("midnight_glass", "Gelap Elegan");

    companion object {
        fun fromId(id: String?): ReportBackgroundPreset =
            entries.firstOrNull { it.id == id } ?: EMERALD_GLASS
    }
}

@Keep
@IgnoreExtraProperties
data class SharedReportMemberSummary(
    val memberId: String = "",
    val memberName: String = "",
    val studentNumber: String = "",
    val periodId: String = "",
    val periodTitle: String = "",
    val status: String = PaymentStatus.UNPAID.name,
    val paidAmount: Long = 0L,
    val targetAmount: Long = 0L,
    val totalPaid: Long = 0L,
    val totalTarget: Long = 0L,
    val arrearsAmount: Long = 0L,
    val paidPeriodsCount: Int = 0,
    val totalPeriodsCount: Int = 0
)

@Keep
@IgnoreExtraProperties
data class SharedReportTransactionSummary(
    val id: String = "",
    val title: String = "",
    val subtitle: String = "",
    val periodId: String = "",
    val periodTitle: String = "",
    val amount: Long = 0L,
    val dateLabel: String = "",
    val type: String = LedgerItemType.INCOME_QRIS.name
)

@Keep
@IgnoreExtraProperties
data class ActiveReportReminder(
    val id: String = "",
    val title: String = "",
    val message: String = "",
    val periodTitle: String = "",
    val createdAtLabel: String = ""
)

@Keep
@IgnoreExtraProperties
data class SharedReport(
    @DocumentId val id: String = "",
    val shareId: String = "",
    val classId: String = "",
    val className: String = "",
    val classCode: String = "",
    val treasurerUid: String = "",
    val coTreasurerUids: List<String> = emptyList(),
    val treasurerName: String = "",
    val merchantName: String = "",
    val qrisImageBase64: String? = null,
    val reportBackground: String? = null,
    val whatsappMessage: String? = null,
    val activeReminder: ActiveReportReminder? = null,
    val periodTitle: String = "",
    val defaultFee: Long = 10_000L,
    val totalIncome: Long = 0L,
    val totalExpense: Long = 0L,
    val netBalance: Long = 0L,
    @get:PropertyName("isActive") @field:PropertyName("isActive")
    val active: Boolean = true,
    val membersSummary: List<SharedReportMemberSummary> = emptyList(),
    val transactionsSummary: List<SharedReportTransactionSummary> = emptyList(),
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class KasReminder(
    @DocumentId val id: String = "",
    val title: String = "",
    val message: String = "",
    val periodId: String? = null,
    val periodTitle: String = "",
    val reportUrl: String? = null,
    val recipientMemberIds: List<String> = emptyList(),
    val recipientCount: Int = 0,
    val channel: String = "APP_AND_EMAIL",
    val sentByUid: String = "",
    val sentByName: String = "",
    val treasurerUid: String = "",
    val memberUids: List<String> = emptyList(),
    val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PaymentConfirmation(
    @DocumentId val id: String = "",
    val shareId: String = "",
    val classId: String = "",
    val treasurerUid: String = "",
    val coTreasurerUids: List<String> = emptyList(),
    val memberId: String? = null,
    val memberName: String = "",
    val periodId: String? = null,
    val periodTitle: String? = null,
    val amount: Long = 0L,
    val note: String? = null,
    val proofImageBase64: String? = null,
    val status: String = ConfirmationStatus.PENDING.raw,
    val rejectionReason: String? = null,
    val verifiedByUid: String? = null,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    val confirmationStatus: ConfirmationStatus get() = ConfirmationStatus.fromRaw(status)
}
