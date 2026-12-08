package com.example.data.firebase

import android.content.Context
import com.example.data.ClassWorkspaceData
import com.example.data.KasBackupSnapshot
import com.example.data.KasRepository
import com.example.data.model.ClassMember
import com.example.data.model.ClassRoom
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
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.security.MessageDigest
import java.util.Locale
import java.util.UUID

class FirestoreKasRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) : KasRepository {

    constructor(context: Context) : this(
        FirestoreProvider.getInstance(context)
    )

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Pengguna harus login dengan Google sebelum mengakses Firestore.")

    private fun checkTreasurer(classRoom: ClassRoom, uid: String, message: String) {
        check(classRoom.hasTreasurerAccess(uid)) { message }
    }

    suspend fun syncUserProfileAndEmailLookup(uid: String, displayName: String?, email: String?) {
        val safeUid = uid.trim()
        if (safeUid.isBlank()) return
        val safeName = displayName?.trim()?.takeIf { it.isNotEmpty() }?.take(80)
            ?: email?.substringBefore("@")?.take(80)
            ?: "Pengguna KasKU"
        val cleanEmail = email?.trim()?.lowercase(Locale.ROOT)?.take(160)

        try {
            val profileRef = db.collection("userProfiles").document(safeUid)
            val existingProfile = profileRef.get().await()
            if (!existingProfile.exists()) {
                val payload = mutableMapOf<String, Any>(
                    "uid" to safeUid,
                    "displayName" to safeName,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (!cleanEmail.isNullOrBlank()) payload["email"] = cleanEmail
                profileRef.set(payload).await()
            } else {
                val existingCustomName = existingProfile.getString("displayName")?.trim()?.takeIf { it.isNotEmpty() }
                val updates = mutableMapOf<String, Any>(
                    "displayName" to (existingCustomName ?: safeName),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (!cleanEmail.isNullOrBlank()) updates["email"] = cleanEmail
                profileRef.update(updates).await()
            }

            if (!cleanEmail.isNullOrBlank()) {
                val hash = sha256Hex(cleanEmail)
                val lookupRef = db.collection("emailLookup").document(hash)
                val existingLookup = lookupRef.get().await()
                if (!existingLookup.exists()) {
                    lookupRef.set(
                        mapOf(
                            "uid" to safeUid,
                            "displayName" to safeName,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                } else if (existingLookup.getString("uid") == safeUid) {
                    lookupRef.update(
                        mapOf(
                            "displayName" to safeName,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "userProfiles/$safeUid")
        }
    }

    fun observeUserProfile(uid: String): Flow<Pair<String?, String?>> = flow {
        val safeUid = uid.trim()
        if (safeUid.isBlank()) {
            emit(null to null)
            return@flow
        }
        val path = "userProfiles/$safeUid"
        emitAll(
            db.collection("userProfiles")
                .document(safeUid)
                .snapshots()
                .map { snap ->
                    val name = snap.getString("displayName")?.trim()?.takeIf { it.isNotEmpty() }
                    val photo = snap.getString("photoBase64")?.trim()?.takeIf { it.isNotEmpty() }
                    name to photo
                }
                .catch { e ->
                    if (e is CancellationException) throw e
                    android.util.Log.w("FirestoreKasRepository", "observeUserProfile failed for $path", e)
                    emit(null to null)
                }
        )
    }

    suspend fun updateUserProfile(
        uid: String,
        displayName: String,
        email: String?,
        photoBase64: String?
    ): Result<Unit> {
        val safeUid = uid.trim()
        if (safeUid.isBlank()) {
            return Result.failure(IllegalStateException("Pengguna harus login terlebih dahulu."))
        }
        val safeName = displayName.trim().take(80)
        if (safeName.isBlank()) {
            return Result.failure(IllegalArgumentException("Nama profil tidak boleh kosong."))
        }
        val safePhoto = photoBase64?.trim()?.takeIf { it.isNotEmpty() }
        if (safePhoto != null && safePhoto.length > 200_000) {
            return Result.failure(IllegalArgumentException("Ukuran foto profil terlalu besar."))
        }
        val cleanEmail = email?.trim()?.lowercase(Locale.ROOT)?.take(160)
        val path = "userProfiles/$safeUid"

        return try {
            val profileRef = db.collection("userProfiles").document(safeUid)
            val existing = profileRef.get().await()
            if (!existing.exists()) {
                val payload = mutableMapOf<String, Any>(
                    "uid" to safeUid,
                    "displayName" to safeName,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (!cleanEmail.isNullOrBlank()) payload["email"] = cleanEmail
                if (safePhoto != null) payload["photoBase64"] = safePhoto
                profileRef.set(payload).await()
            } else {
                val updates = mutableMapOf<String, Any>(
                    "displayName" to safeName,
                    "updatedAt" to FieldValue.serverTimestamp(),
                    "photoBase64" to (safePhoto ?: FieldValue.delete())
                )
                if (!cleanEmail.isNullOrBlank()) updates["email"] = cleanEmail
                profileRef.update(updates).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    fun observeMyClasses(uid: String): Flow<List<ClassRoom>> = flow {
        if (uid.isBlank()) {
            emit(emptyList())
            return@flow
        }
        val path = "classes"
        emitAll(
            db.collection(path)
                .whereArrayContains("memberUids", uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(ClassRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    handleFlowError(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    fun observeWorkspace(
        classId: String,
        uid: String,
        isTreasurer: Boolean,
        isOwner: Boolean = isTreasurer
    ): Flow<ClassWorkspaceData> {
        val classRef = db.collection("classes").document(classId)

        val classFlow: Flow<ClassRoom?> = classRef.snapshots()
            .map { snap -> snap.toObject(ClassRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .catch { error ->
                handleFlowError(error, OperationType.GET, classRef.path, uid)
                throw error
            }

        val periodsFlow: Flow<List<KasPeriod>> = classRef.collection("periods")
            .whereArrayContains("memberUids", uid)
            .snapshots()
            .map { snap ->
                snap.toObjects(KasPeriod::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedBy { it.createdAt?.seconds ?: 0L }
            }
            .catch { error ->
                handleFlowError(error, OperationType.LIST, "${classRef.path}/periods", uid)
                throw error
            }

        val membersFlow: Flow<List<ClassMember>> = classRef.collection("members")
            .whereArrayContains("memberUids", uid)
            .snapshots()
            .map { snap ->
                snap.toObjects(ClassMember::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedBy { it.name.lowercase(Locale.ROOT) }
            }
            .catch { error ->
                handleFlowError(error, OperationType.LIST, "${classRef.path}/members", uid)
                throw error
            }

        val paymentsFlow: Flow<List<MemberPayment>> = classRef.collection("payments")
            .whereArrayContains("memberUids", uid)
            .snapshots()
            .map { snap ->
                snap.toObjects(MemberPayment::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
            .catch { error ->
                handleFlowError(error, OperationType.LIST, "${classRef.path}/payments", uid)
                throw error
            }

        val submissionsQuery = when {
            isOwner -> classRef.collection("qrisSubmissions").whereEqualTo("treasurerUid", uid)
            isTreasurer -> classRef.collection("qrisSubmissions").whereArrayContains("coTreasurerUids", uid)
            else -> classRef.collection("qrisSubmissions").whereEqualTo("submittedByUid", uid)
        }

        val submissionsFlow: Flow<List<QrisSubmission>> = submissionsQuery.snapshots()
            .map { snap ->
                snap.toObjects(QrisSubmission::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
            .catch { error ->
                handleFlowError(error, OperationType.LIST, "${classRef.path}/qrisSubmissions", uid)
                emit(emptyList())
            }

        val incomesFlow: Flow<List<KasIncome>> = classRef.collection("incomes")
            .whereArrayContains("memberUids", uid)
            .snapshots()
            .map { snap ->
                snap.toObjects(KasIncome::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
            .catch { error ->
                handleFlowError(error, OperationType.LIST, "${classRef.path}/incomes", uid)
                emit(emptyList())
            }

        val expensesFlow: Flow<List<KasExpense>> = classRef.collection("expenses")
            .whereArrayContains("memberUids", uid)
            .snapshots()
            .map { snap ->
                snap.toObjects(KasExpense::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
            .catch { error ->
                handleFlowError(error, OperationType.LIST, "${classRef.path}/expenses", uid)
                throw error
            }

        val sharedReportsFlow: Flow<List<SharedReport>> = if (isTreasurer) {
            val q = if (isOwner) {
                db.collection("shared_reports").whereEqualTo("treasurerUid", uid)
            } else {
                db.collection("shared_reports").whereArrayContains("coTreasurerUids", uid)
            }
            q.snapshots()
                .map { snap ->
                    snap.toObjects(SharedReport::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .filter { it.classId == classId }
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    handleFlowError(error, OperationType.LIST, "shared_reports", uid)
                    emit(emptyList())
                }
        } else {
            flowOf(emptyList())
        }

        val confirmationsFlow: Flow<List<PaymentConfirmation>> = if (isTreasurer) {
            val q = if (isOwner) {
                db.collection("payment_confirmations").whereEqualTo("treasurerUid", uid)
            } else {
                db.collection("payment_confirmations").whereArrayContains("coTreasurerUids", uid)
            }
            q.snapshots()
                .map { snap ->
                    snap.toObjects(PaymentConfirmation::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .filter { it.classId == classId }
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    handleFlowError(error, OperationType.LIST, "payment_confirmations", uid)
                    emit(emptyList())
                }
        } else {
            flowOf(emptyList())
        }

        val remindersFlow: Flow<List<KasReminder>> = classRef.collection("reminders")
            .whereArrayContains("memberUids", uid)
            .snapshots()
            .map { snap ->
                snap.toObjects(KasReminder::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
            .catch { error ->
                handleFlowError(error, OperationType.LIST, "${classRef.path}/reminders", uid)
                emit(emptyList())
            }

        val auxFlow = combine(
            submissionsFlow,
            incomesFlow,
            expensesFlow,
            sharedReportsFlow,
            confirmationsFlow
        ) { subs, incs, exps, reports, confs ->
            listOf(subs, incs, exps, reports, confs)
        }.combine(remindersFlow) { list, rems ->
            list + listOf(rems)
        }

        return combine(
            classFlow,
            periodsFlow,
            membersFlow,
            paymentsFlow,
            auxFlow
        ) { room, periods, members, payments, aux ->
            @Suppress("UNCHECKED_CAST")
            ClassWorkspaceData(
                classRoom = room,
                periods = periods,
                members = members,
                payments = payments,
                qrisSubmissions = aux[0] as List<QrisSubmission>,
                incomes = aux[1] as List<KasIncome>,
                expenses = aux[2] as List<KasExpense>,
                sharedReports = aux[3] as List<SharedReport>,
                paymentConfirmations = aux[4] as List<PaymentConfirmation>,
                reminders = aux[5] as List<KasReminder>
            )
        }
    }

    private fun handleFlowError(error: Throwable, op: OperationType, path: String, expectedUid: String) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == expectedUid) {
            handleFirestoreError(exceptionToLog, op, path)
        }
    }

    suspend fun createClassRoom(
        className: String,
        treasurerName: String,
        merchantName: String,
        defaultFee: Long,
        initialMemberNames: List<String>,
        qrisImageBase64: String? = null
    ): Result<ClassRoom> {
        val trimmedName = className.trim()
        val trimmedTreasurer = treasurerName.trim().ifBlank { "Bendahara" }
        val trimmedMerchant = merchantName.trim().ifBlank { trimmedName }
        val validQris = qrisImageBase64?.takeIf { it.isNotBlank() && it.length <= 350_000 }
        val classCode = generateClassCode(trimmedName)
        val classId = "cls_${UUID.randomUUID().toString().take(10)}"
        val path = "classes/$classId"
        return try {
            val uid = requireUserId()
            require(trimmedName.length in 2..80) { "Nama kelas harus 2-80 karakter." }
            require(defaultFee in 1L..100_000_000L) { "Nominal iuran harus lebih dari Rp 0." }
            if (qrisImageBase64 != null) {
                require(qrisImageBase64.length <= 350_000) { "Ukuran gambar QRIS maksimal 350KB." }
            }

            val defaultCats = listOf("Perlengkapan Kelas", "Akademik", "Acara & Transport", "Konsumsi", "Donasi & Hibah")
            val batch = db.batch()
            val classRef = db.collection("classes").document(classId)
            val codeRef = db.collection("classCodes").document(classCode)

            val classPayload = mapOf(
                "name" to trimmedName,
                "classCode" to classCode,
                "treasurerUid" to uid,
                "treasurerName" to trimmedTreasurer.take(60),
                "coTreasurerUids" to emptyList<String>(),
                "coTreasurers" to emptyList<Map<String, Any>>(),
                "merchantName" to trimmedMerchant.take(80),
                "qrisImageBase64" to validQris,
                "monitorEnabled" to true,
                "reportBackground" to "emerald_glass",
                "customCategories" to defaultCats,
                "defaultFee" to defaultFee,
                "memberUids" to listOf(uid),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null } as Map<String, Any>
            batch.set(classRef, classPayload)

            batch.set(
                codeRef,
                mapOf(
                    "classId" to classId,
                    "className" to trimmedName,
                    "treasurerUid" to uid,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )

            val periodId = "p_minggu_1"
            val periodRef = classRef.collection("periods").document(periodId)
            batch.set(
                periodRef,
                mapOf(
                    "title" to "Kas Minggu 1",
                    "type" to PeriodType.ROUTINE.name,
                    "scheme" to PeriodScheme.MINGGUAN.name,
                    "targetAmount" to defaultFee,
                    "dueDateLabel" to ExportUtils.todayDateLabel(),
                    "status" to PeriodStatus.ACTIVE.name,
                    "treasurerUid" to uid,
                    "memberUids" to listOf(uid),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )

            initialMemberNames.map { it.trim() }
                .filter { it.length >= 2 }
                .take(40)
                .forEachIndexed { idx, memberName ->
                    val memberId = "m_${idx + 1}"
                    val memberRef = classRef.collection("members").document(memberId)
                    batch.set(
                        memberRef,
                        mapOf(
                            "name" to memberName.take(60),
                            "studentNumber" to (idx + 1).toString().padStart(2, '0'),
                            "gender" to "",
                            "treasurerUid" to uid,
                            "memberUids" to listOf(uid),
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                    val paymentRef = classRef.collection("payments").document("${periodId}__$memberId")
                    batch.set(
                        paymentRef,
                        mapOf(
                            "periodId" to periodId,
                            "memberId" to memberId,
                            "memberName" to memberName.take(60),
                            "targetAmount" to defaultFee,
                            "paidAmount" to 0L,
                            "status" to PaymentStatus.UNPAID.name,
                            "method" to PaymentMethod.NONE.name,
                            "paidAtLabel" to "-",
                            "treasurerUid" to uid,
                            "memberUids" to listOf(uid),
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }

            batch.commit().await()
            Result.success(
                ClassRoom(
                    id = classId,
                    name = trimmedName,
                    classCode = classCode,
                    treasurerUid = uid,
                    treasurerName = trimmedTreasurer,
                    merchantName = trimmedMerchant,
                    qrisImageBase64 = validQris,
                    monitorEnabled = true,
                    reportBackground = "emerald_glass",
                    customCategories = defaultCats,
                    defaultFee = defaultFee,
                    memberUids = listOf(uid)
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun joinClassByCode(rawCode: String): Result<String> {
        val code = ExportUtils.normalizeClassCode(rawCode)
        var path = "classCodes/$code"
        return try {
            val uid = requireUserId()
            require(code.length in 4..16) { "Kode kelas harus 4-16 huruf/angka." }

            val codeSnap = db.collection("classCodes").document(code).get().await()
            if (!codeSnap.exists()) {
                return Result.failure(IllegalArgumentException("Kode kelas '$code' tidak ditemukan."))
            }
            val classId = codeSnap.getString("classId")
                ?: return Result.failure(IllegalStateException("Data kode kelas tidak valid."))

            path = "classes/$classId"
            db.collection("classes").document(classId).update(
                mapOf(
                    "memberUids" to FieldValue.arrayUnion(uid),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(classId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun syncMemberUidsToSubcollections(
        classRoom: ClassRoom,
        periods: List<KasPeriod>,
        members: List<ClassMember>,
        payments: List<MemberPayment>,
        incomes: List<KasIncome>,
        expenses: List<KasExpense>,
        reminders: List<KasReminder> = emptyList()
    ) {
        val uid = auth.currentUser?.uid ?: return
        if (!classRoom.hasTreasurerAccess(uid)) return
        val targetUids = classRoom.memberUids
        if (targetUids.isEmpty()) return

        val docsToUpdate = mutableListOf<DocumentReference>()
        val reminderRefs = mutableListOf<DocumentReference>()
        val classRef = db.collection("classes").document(classRoom.id)
        periods.filter { it.memberUids != targetUids }.forEach { docsToUpdate.add(classRef.collection("periods").document(it.id)) }
        members.filter { it.memberUids != targetUids }.forEach { docsToUpdate.add(classRef.collection("members").document(it.id)) }
        payments.filter { it.memberUids != targetUids }.forEach { docsToUpdate.add(classRef.collection("payments").document(it.id)) }
        incomes.filter { it.memberUids != targetUids }.forEach { docsToUpdate.add(classRef.collection("incomes").document(it.id)) }
        expenses.filter { it.memberUids != targetUids }.forEach { docsToUpdate.add(classRef.collection("expenses").document(it.id)) }
        reminders.filter { it.memberUids != targetUids }.forEach { reminderRefs.add(classRef.collection("reminders").document(it.id)) }

        if (docsToUpdate.isEmpty() && reminderRefs.isEmpty()) return
        try {
            docsToUpdate.chunked(400).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { ref ->
                    batch.update(ref, mapOf("memberUids" to targetUids, "updatedAt" to FieldValue.serverTimestamp()))
                }
                batch.commit().await()
            }
            reminderRefs.chunked(400).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { ref ->
                    // Reminder update rule strictly allows changing only memberUids
                    batch.update(ref, mapOf("memberUids" to targetUids))
                }
                batch.commit().await()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "classes/${classRoom.id}/syncMemberUids")
        }
    }

    override suspend fun submitQrisProof(
        classRoom: ClassRoom,
        payment: MemberPayment,
        amount: Long,
        note: String?,
        proofImageBase64: String,
        submittedByUid: String
    ): Result<Unit> {
        val subId = "sub_${UUID.randomUUID().toString().take(10)}"
        val path = "classes/${classRoom.id}/qrisSubmissions/$subId"
        return try {
            val uid = requireUserId()
            require(amount in 1L..100_000_000L) { "Nominal transfer tidak valid." }
            require(proofImageBase64.length in 10..350_000) { "Foto bukti transfer harus dipilih (maks. 350KB)." }

            val classRef = db.collection("classes").document(classRoom.id)
            val subRef = classRef.collection("qrisSubmissions").document(subId)
            val payRef = classRef.collection("payments").document(payment.id)

            val subPayload = mapOf(
                "periodId" to payment.periodId,
                "memberId" to payment.memberId,
                "memberName" to payment.memberName,
                "submittedByUid" to uid,
                "amount" to amount,
                "note" to note?.trim()?.take(200)?.takeIf { it.isNotEmpty() },
                "proofImageBase64" to proofImageBase64,
                "status" to SubmissionStatus.PENDING.name,
                "treasurerUid" to classRoom.treasurerUid,
                "coTreasurerUids" to classRoom.coTreasurerUids,
                "memberUids" to classRoom.memberUids,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null } as Map<String, Any>

            val batch = db.batch()
            batch.set(subRef, subPayload)
            batch.update(
                payRef,
                mapOf(
                    "status" to PaymentStatus.PENDING_VERIFICATION.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    override suspend fun approveQrisSubmission(
        classRoom: ClassRoom,
        submission: QrisSubmission,
        currentPayment: MemberPayment?
    ): Result<Unit> {
        val path = "classes/${classRoom.id}/qrisSubmissions/${submission.id}"
        return try {
            val uid = requireUserId()
            checkTreasurer(classRoom, uid, "Hanya Bendahara yang dapat menyetujui pembayaran.")
            val classRef = db.collection("classes").document(classRoom.id)
            val subRef = classRef.collection("qrisSubmissions").document(submission.id)
            val paymentId = currentPayment?.id ?: "${submission.periodId}__${submission.memberId}"
            val payRef = classRef.collection("payments").document(paymentId)

            val existingPaid = currentPayment?.paidAmount ?: 0L
            val targetAmt = currentPayment?.targetAmount ?: submission.amount
            val newPaid = (existingPaid + submission.amount).coerceAtMost(100_000_000L)
            val newStatus = if (newPaid >= targetAmt) PaymentStatus.PAID else PaymentStatus.UNPAID

            val batch = db.batch()
            batch.update(
                subRef,
                mapOf(
                    "status" to SubmissionStatus.APPROVED.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                payRef,
                mapOf(
                    "paidAmount" to newPaid,
                    "status" to newStatus.name,
                    "method" to PaymentMethod.QRIS.name,
                    "paidAtLabel" to ExportUtils.todayDateLabel(),
                    "recordedByUid" to uid,
                    "rejectionReason" to FieldValue.delete(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            syncActiveSharedReportsStatus(
                classRoom = classRoom,
                uid = uid,
                memberId = submission.memberId,
                memberName = submission.memberName,
                newStatus = newStatus.name,
                newPaidAmount = newPaid,
                paidDelta = submission.amount,
                incomeDelta = submission.amount,
                txEntry = mapOf(
                    "id" to "qris_${submission.id}",
                    "title" to "Iuran ${submission.memberName}",
                    "subtitle" to "QRIS Terverifikasi",
                    "periodId" to submission.periodId,
                    "periodTitle" to (currentPayment?.monthLabel ?: "Iuran Kas"),
                    "amount" to submission.amount,
                    "dateLabel" to ExportUtils.todayDateLabel(),
                    "type" to "INCOME_QRIS"
                )
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    override suspend fun rejectQrisSubmission(
        classRoom: ClassRoom,
        submission: QrisSubmission,
        currentPayment: MemberPayment?,
        reason: String
    ): Result<Unit> {
        val path = "classes/${classRoom.id}/qrisSubmissions/${submission.id}"
        return try {
            val uid = requireUserId()
            checkTreasurer(classRoom, uid, "Hanya Bendahara yang dapat menolak pengajuan.")
            val safeReason = reason.trim().ifBlank { "Bukti transfer belum sesuai." }.take(200)
            val classRef = db.collection("classes").document(classRoom.id)
            val subRef = classRef.collection("qrisSubmissions").document(submission.id)
            val paymentId = currentPayment?.id ?: "${submission.periodId}__${submission.memberId}"
            val payRef = classRef.collection("payments").document(paymentId)

            val existingPaid = currentPayment?.paidAmount ?: 0L
            val targetAmt = currentPayment?.targetAmount ?: submission.amount
            val revertedStatus = if (existingPaid >= targetAmt) PaymentStatus.PAID else PaymentStatus.UNPAID

            val batch = db.batch()
            batch.update(
                subRef,
                mapOf(
                    "status" to SubmissionStatus.REJECTED.name,
                    "rejectionReason" to safeReason,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                payRef,
                mapOf(
                    "status" to revertedStatus.name,
                    "rejectionReason" to safeReason,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            syncActiveSharedReportsStatus(
                classRoom = classRoom,
                uid = uid,
                memberId = submission.memberId,
                memberName = submission.memberName,
                newStatus = revertedStatus.name,
                newPaidAmount = existingPaid
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    override suspend fun recordCashPayment(
        classRoom: ClassRoom,
        payment: MemberPayment,
        amount: Long
    ): Result<Unit> {
        val path = "classes/${classRoom.id}/payments/${payment.id}"
        return try {
            val uid = requireUserId()
            checkTreasurer(classRoom, uid, "Hanya Bendahara yang dapat mencatat pembayaran tunai.")
            require(amount in 1L..100_000_000L) { "Nominal harus lebih dari Rp 0." }

            val newPaid = (payment.paidAmount + amount).coerceAtMost(100_000_000L)
            val newStatus = if (newPaid >= payment.targetAmount) PaymentStatus.PAID else PaymentStatus.UNPAID

            db.document(path).update(
                mapOf(
                    "paidAmount" to newPaid,
                    "status" to newStatus.name,
                    "method" to PaymentMethod.CASH.name,
                    "paidAtLabel" to ExportUtils.todayDateLabel(),
                    "recordedByUid" to uid,
                    "rejectionReason" to FieldValue.delete(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    override suspend fun toggleOrRecordSlotPayment(
        classRoom: ClassRoom,
        payment: MemberPayment,
        markAsPaid: Boolean,
        method: PaymentMethod,
        customAmount: Long?
    ): Result<Unit> {
        val path = "classes/${classRoom.id}/payments/${payment.id}"
        return try {
            val uid = requireUserId()
            checkTreasurer(classRoom, uid, "Hanya Bendahara yang dapat memperbarui status iuran.")
            val updates = if (markAsPaid) {
                val paid = (customAmount ?: payment.targetAmount).coerceIn(1L, 100_000_000L)
                val safeMethod = if (method == PaymentMethod.NONE) PaymentMethod.CASH else method
                mapOf(
                    "paidAmount" to paid,
                    "status" to PaymentStatus.PAID.name,
                    "method" to safeMethod.name,
                    "paidAtLabel" to ExportUtils.todayDateLabel(),
                    "recordedByUid" to uid,
                    "rejectionReason" to FieldValue.delete(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            } else {
                mapOf(
                    "paidAmount" to 0L,
                    "status" to PaymentStatus.UNPAID.name,
                    "method" to PaymentMethod.NONE.name,
                    "paidAtLabel" to "-",
                    "recordedByUid" to uid,
                    "rejectionReason" to FieldValue.delete(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            }
            db.document(path).update(updates).await()
            val newPaid = if (markAsPaid) (customAmount ?: payment.targetAmount).coerceIn(1L, 100_000_000L) else 0L
            val delta = newPaid - payment.paidAmount
            syncActiveSharedReportsStatus(
                classRoom = classRoom,
                uid = uid,
                memberId = payment.memberId,
                memberName = payment.memberName,
                newStatus = if (markAsPaid) PaymentStatus.PAID.name else PaymentStatus.UNPAID.name,
                newPaidAmount = newPaid,
                paidDelta = delta,
                incomeDelta = delta
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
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
        val periodId = "p_${UUID.randomUUID().toString().take(8)}"
        val path = "classes/${classRoom.id}/periods/$periodId"
        return try {
            val uid = requireUserId()
            checkTreasurer(classRoom, uid, "Hanya Bendahara yang dapat membuat tagihan kas.")
            val safeTitle = title.trim()
            require(safeTitle.length in 2..60) { "Nama tagihan harus 2-60 karakter." }
            require(targetAmount in 1L..100_000_000L) { "Nominal tagihan harus lebih dari Rp 0." }

            val ownerUid = classRoom.treasurerUid
            val classRef = db.collection("classes").document(classRoom.id)
            val periodPayload = mutableMapOf<String, Any>(
                "title" to safeTitle,
                "type" to type.name,
                "scheme" to scheme.name,
                "targetAmount" to targetAmount,
                "dueDateLabel" to dueDateLabel.trim().take(40),
                "status" to PeriodStatus.ACTIVE.name,
                "treasurerUid" to ownerUid,
                "memberUids" to classRoom.memberUids,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (startMonth != null) periodPayload["startMonth"] = startMonth
            if (startYear != null) periodPayload["startYear"] = startYear
            if (endMonth != null) periodPayload["endMonth"] = endMonth
            if (endYear != null) periodPayload["endYear"] = endYear
            if (monthKeys.isNotEmpty()) periodPayload["monthKeys"] = monthKeys.take(36)
            if (monthLabels.isNotEmpty()) periodPayload["monthLabels"] = monthLabels.take(36)

            val writes = mutableListOf<Pair<DocumentReference, Map<String, Any>>>()
            writes.add(classRef.collection("periods").document(periodId) to periodPayload)

            if (monthKeys.isEmpty()) {
                members.forEach { member ->
                    writes.add(
                        classRef.collection("payments").document("${periodId}__${member.id}") to mapOf(
                            "periodId" to periodId,
                            "memberId" to member.id,
                            "memberName" to member.name,
                            "targetAmount" to targetAmount,
                            "paidAmount" to 0L,
                            "status" to PaymentStatus.UNPAID.name,
                            "method" to PaymentMethod.NONE.name,
                            "paidAtLabel" to "-",
                            "treasurerUid" to ownerUid,
                            "memberUids" to classRoom.memberUids,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            } else {
                members.forEach { member ->
                    monthKeys.take(36).forEachIndexed { idx, mKey ->
                        val mLabel = monthLabels.getOrElse(idx) { mKey }
                        val payId = "${periodId}__${member.id}__${mKey.replace("-", "_")}"
                        writes.add(
                            classRef.collection("payments").document(payId) to mapOf(
                                "periodId" to periodId,
                                "memberId" to member.id,
                                "memberName" to member.name,
                                "monthKey" to mKey,
                                "monthLabel" to mLabel,
                                "targetAmount" to targetAmount,
                                "paidAmount" to 0L,
                                "status" to PaymentStatus.UNPAID.name,
                                "method" to PaymentMethod.NONE.name,
                                "paidAtLabel" to "-",
                                "treasurerUid" to ownerUid,
                                "memberUids" to classRoom.memberUids,
                                "createdAt" to FieldValue.serverTimestamp(),
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                    }
                }
            }

            writes.chunked(400).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { (ref, map) -> batch.set(ref, map) }
                batch.commit().await()
            }
            Result.success(periodId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    override suspend fun togglePeriodStatus(
        classRoom: ClassRoom,
        period: KasPeriod,
        newStatus: PeriodStatus
    ): Result<Unit> {
        val path = "classes/${classRoom.id}/periods/${period.id}"
        return try {
            val uid = requireUserId()
            checkTreasurer(classRoom, uid, "Hanya Bendahara yang dapat mengubah status periode.")
            db.document(path).update(
                mapOf(
                    "status" to newStatus.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    override suspend fun addMember(
        classRoom: ClassRoom,
        name: String,
        studentNumber: String,
        periods: List<KasPeriod>,
        gender: String,
        email: String
    ): Result<Unit> {
        val memberId = "m_${UUID.randomUUID().toString().take(8)}"
        val path = "classes/${classRoom.id}/members/$memberId"
        return try {
            val uid = requireUserId()
            checkTreasurer(classRoom, uid, "Hanya Bendahara yang dapat menambah siswa.")
            val safeName = name.trim()
            require(safeName.length in 2..60) { "Nama siswa harus 2-60 karakter." }
            val cleanEmail = email.trim().take(160)
            if (cleanEmail.isNotEmpty()) {
                require(ExportUtils.isValidEmail(cleanEmail)) { "Format email siswa tidak valid." }
            }
            val ownerUid = classRoom.treasurerUid

            val classRef = db.collection("classes").document(classRoom.id)
            val writes = mutableListOf<Pair<DocumentReference, Map<String, Any>>>()
            val memberPayload = mutableMapOf<String, Any>(
                "name" to safeName,
                "studentNumber" to studentNumber.trim().take(30),
                "gender" to gender.trim().take(20),
                "treasurerUid" to ownerUid,
                "memberUids" to classRoom.memberUids,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (cleanEmail.isNotEmpty()) {
                memberPayload["email"] = cleanEmail
            }
            writes.add(classRef.collection("members").document(memberId) to memberPayload)
            periods.forEach { period ->
                if (period.monthKeys.isEmpty()) {
                    writes.add(
                        classRef.collection("payments").document("${period.id}__$memberId") to mapOf(
                            "periodId" to period.id,
                            "memberId" to memberId,
                            "memberName" to safeName,
                            "targetAmount" to period.targetAmount,
                            "paidAmount" to 0L,
                            "status" to PaymentStatus.UNPAID.name,
                            "method" to PaymentMethod.NONE.name,
                            "paidAtLabel" to "-",
                            "treasurerUid" to ownerUid,
                            "memberUids" to classRoom.memberUids,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                } else {
                    period.monthKeys.take(36).forEachIndexed { idx, mKey ->
                        val mLabel = period.monthLabels.getOrElse(idx) { mKey }
                        writes.add(
                            classRef.collection("payments").document("${period.id}__${memberId}__${mKey.replace("-", "_")}") to mapOf(
                                "periodId" to period.id,
                                "memberId" to memberId,
                                "memberName" to safeName,
                                "monthKey" to mKey,
                                "monthLabel" to mLabel,
                                "targetAmount" to period.targetAmount,
                                "paidAmount" to 0L,
                                "status" to PaymentStatus.UNPAID.name,
                                "method" to PaymentMethod.NONE.name,
                                "paidAtLabel" to "-",
                                "treasurerUid" to ownerUid,
                                "memberUids" to classRoom.memberUids,
                                "createdAt" to FieldValue.serverTimestamp(),
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                    }
                }
            }
            writes.chunked(400).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { (ref, payload) -> batch.set(ref, payload) }
                batch.commit().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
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
        val path = "classes/${classRoom.id}/members/${member.id}"
        return try {
            val uid = requireUserId()
            checkTreasurer(classRoom, uid, "Hanya Bendahara yang dapat mengedit siswa.")
            val safeName = newName.trim()
            require(safeName.length in 2..60) { "Nama siswa harus 2-60 karakter." }
            val cleanEmail = newEmail.trim().take(160)
            if (cleanEmail.isNotEmpty()) {
                require(ExportUtils.isValidEmail(cleanEmail)) { "Format email siswa tidak valid." }
            }

            val classRef = db.collection("classes").document(classRoom.id)
            val updates = mutableListOf<Pair<DocumentReference, Map<String, Any>>>()
            updates.add(
                classRef.collection("members").document(member.id) to mapOf(
                    "name" to safeName,
                    "studentNumber" to newStudentNumber.trim().take(30),
                    "gender" to newGender.trim().take(20),
                    "email" to cleanEmail,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            relatedPayments.forEach { payment ->
                updates.add(
                    classRef.collection("payments").document(payment.id) to mapOf(
                        "memberName" to safeName,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            updates.chunked(400).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { (ref, payload) -> batch.update(ref, payload) }
                batch.commit().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    override suspend fun deleteMember(
        classRoom: ClassRoom,
        memberId: String,
        relatedPayments: List<MemberPayment>
    ): Result<Unit> {
        val path = "classes/${classRoom.id}/members/$memberId"
        return try {
            val uid = requireUserId()
            checkTreasurer(classRoom, uid, "Hanya Bendahara yang dapat menghapus siswa.")
            val classRef = db.collection("classes").document(classRoom.id)
            val deletes = mutableListOf<DocumentReference>()
            deletes.add(classRef.collection("members").document(memberId))
            relatedPayments.forEach { payment -> deletes.add(classRef.collection("payments").document(payment.id)) }
            deletes.chunked(400).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { ref -> batch.delete(ref) }
                batch.commit().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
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
        val incId = "inc_${UUID.randomUUID().toString().take(8)}"
        val path = "classes/${classRoom.id}/incomes/$incId"
        return try {
            val uid = requireUserId()
            checkTreasurer(classRoom, uid, "Hanya Bendahara yang dapat mencatat pemasukan kas.")
            val safeTitle = title.trim()
            val safeCat = category.trim().ifBlank { "Kas Masuk" }
            require(safeTitle.length in 2..80) { "Judul pemasukan harus 2-80 karakter." }
            require(amount in 1L..100_000_000L) { "Nominal pemasukan harus lebih dari Rp 0." }

            val payload = mapOf(
                "periodId" to periodId,
                "title" to safeTitle,
                "category" to safeCat.take(40),
                "amount" to amount,
                "dateLabel" to dateLabel.trim().ifBlank { ExportUtils.todayDateLabel() }.take(40),
                "note" to note?.trim()?.take(300)?.takeIf { it.isNotEmpty() },
                "receiptImageBase64" to receiptImageBase64?.takeIf { it.isNotBlank() && it.length <= 350_000 },
                "recordedByUid" to uid,
                "treasurerUid" to classRoom.treasurerUid,
                "memberUids" to classRoom.memberUids,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null } as Map<String, Any>

            db.document(path).set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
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
        val expId = "exp_${UUID.randomUUID().toString().take(8)}"
        val path = "classes/${classRoom.id}/expenses/$expId"
        return try {
            val uid = requireUserId()
            checkTreasurer(classRoom, uid, "Hanya Bendahara yang dapat mencatat pengeluaran.")
            val safeTitle = title.trim()
            val safeCat = category.trim().ifBlank { "Operasional" }
            require(safeTitle.length in 2..80) { "Keterangan pengeluaran harus 2-80 karakter." }
            require(amount in 1L..100_000_000L) { "Nominal pengeluaran harus lebih dari Rp 0." }

            val payload = mapOf(
                "periodId" to periodId,
                "title" to safeTitle,
                "category" to safeCat.take(40),
                "amount" to amount,
                "dateLabel" to dateLabel.trim().ifBlank { ExportUtils.todayDateLabel() }.take(40),
                "note" to note?.trim()?.take(300)?.takeIf { it.isNotEmpty() },
                "receiptImageBase64" to receiptImageBase64?.takeIf { it.isNotBlank() && it.length <= 350_000 },
                "recordedByUid" to uid,
                "treasurerUid" to classRoom.treasurerUid,
                "memberUids" to classRoom.memberUids,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null } as Map<String, Any>

            db.document(path).set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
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
        val path = "classes/${classRoom.id}"
        return try {
            val uid = requireUserId()
            checkTreasurer(classRoom, uid, "Hanya Bendahara yang dapat mengubah pengaturan kas.")
            val safeClass = newClassName.trim()
            val safeMerchant = newMerchantName.trim()
            require(safeClass.length in 2..80) { "Nama kelas harus 2-80 karakter." }
            require(safeMerchant.length in 1..80) { "Nama merchant QRIS tidak boleh kosong." }
            require(newDefaultFee in 1L..100_000_000L) { "Nominal iuran standar harus lebih dari Rp 0." }

            val updates = mutableMapOf<String, Any>(
                "name" to safeClass,
                "merchantName" to safeMerchant,
                "defaultFee" to newDefaultFee,
                "monitorEnabled" to monitorEnabled,
                "reportBackground" to reportBackground.take(30),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (newQrisImageBase64 != null) {
                updates["qrisImageBase64"] = newQrisImageBase64
            } else {
                updates["qrisImageBase64"] = FieldValue.delete()
            }
            val batch = db.batch()
            batch.update(db.document(path), updates)
            batch.update(
                db.collection("classCodes").document(classRoom.classCode),
                mapOf("className" to safeClass)
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    override suspend fun addCustomCategory(
        classRoom: ClassRoom,
        category: String
    ): Result<Unit> {
        val safeCat = category.trim().take(40)
        val path = "classes/${classRoom.id}"
        return try {
            val uid = requireUserId()
            checkTreasurer(classRoom, uid, "Hanya Bendahara yang dapat menambah kategori.")
            require(safeCat.length >= 2) { "Nama kategori minimal 2 karakter." }
            val merged = (classRoom.customCategories + safeCat).distinctBy { it.lowercase(Locale.ROOT) }.take(30)
            db.document(path).update(
                mapOf(
                    "customCategories" to merged,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    override suspend fun updateReportBackground(
        classRoom: ClassRoom,
        backgroundId: String
    ): Result<Unit> {
        val path = "classes/${classRoom.id}"
        return try {
            val uid = requireUserId()
            checkTreasurer(classRoom, uid, "Hanya Bendahara yang dapat mengubah background laporan.")
            db.document(path).update(
                mapOf(
                    "reportBackground" to backgroundId.take(30),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    override suspend fun addCoTreasurer(
        classRoom: ClassRoom,
        emailOrUid: String,
        fallbackName: String
    ): Result<Unit> {
        val path = "classes/${classRoom.id}"
        return try {
            val uid = requireUserId()
            check(classRoom.treasurerUid == uid) { "Hanya Bendahara Utama (Owner) yang dapat menambahkan anggota tim." }
            val cleaned = emailOrUid.trim()
            require(cleaned.length >= 3) { "Masukkan Email Google atau User ID yang valid." }

            var targetUid = cleaned
            var resolvedName = fallbackName.trim().ifBlank { "Bendahara Pendamping" }
            var resolvedEmail = ""

            if (cleaned.contains("@")) {
                resolvedEmail = cleaned.lowercase(Locale.ROOT)
                val hash = sha256Hex(resolvedEmail)
                val lookupSnap = db.collection("emailLookup").document(hash).get().await()
                if (!lookupSnap.exists()) {
                    return Result.failure(
                        IllegalArgumentException("Email $resolvedEmail belum terdaftar. Minta rekan Anda masuk Google di KasKU atau gunakan User ID.")
                    )
                }
                targetUid = lookupSnap.getString("uid").orEmpty()
                resolvedName = lookupSnap.getString("displayName")?.takeIf { it.isNotBlank() } ?: resolvedName
            }

            require(targetUid.matches(Regex("^[a-zA-Z0-9_\\-]{1,128}$"))) {
                "Format User ID tidak valid."
            }
            if (targetUid == classRoom.treasurerUid) {
                return Result.failure(IllegalArgumentException("Pengguna ini sudah menjadi Bendahara Utama."))
            }
            if (targetUid in classRoom.coTreasurerUids) {
                return Result.failure(IllegalArgumentException("Pengguna sudah tergabung di Tim Bendahara."))
            }

            val nextCoUids = (classRoom.coTreasurerUids + targetUid).take(20)
            val nextCoEntries = (classRoom.coTreasurers.map {
                mapOf(
                    "uid" to it.uid,
                    "name" to it.name,
                    "email" to it.email,
                    "role" to it.role,
                    "addedAtLabel" to it.addedAtLabel
                )
            } + mapOf(
                "uid" to targetUid,
                "name" to resolvedName.take(60),
                "email" to resolvedEmail.take(120),
                "role" to "Bendahara",
                "addedAtLabel" to ExportUtils.todayDateLabel()
            )).take(20)
            val nextMemberUids = (classRoom.memberUids + targetUid).distinct().take(100)

            db.document(path).update(
                mapOf(
                    "coTreasurerUids" to nextCoUids,
                    "coTreasurers" to nextCoEntries,
                    "memberUids" to nextMemberUids,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    override suspend fun removeCoTreasurer(
        classRoom: ClassRoom,
        targetUid: String
    ): Result<Unit> {
        val path = "classes/${classRoom.id}"
        return try {
            val uid = requireUserId()
            check(classRoom.treasurerUid == uid) { "Hanya Bendahara Utama (Owner) yang dapat menghapus anggota tim." }
            val nextCoUids = classRoom.coTreasurerUids.filterNot { it == targetUid }
            val nextCoEntries = classRoom.coTreasurers
                .filterNot { it.uid == targetUid }
                .map {
                    mapOf(
                        "uid" to it.uid,
                        "name" to it.name,
                        "email" to it.email,
                        "role" to it.role,
                        "addedAtLabel" to it.addedAtLabel
                    )
                }
            db.document(path).update(
                mapOf(
                    "coTreasurerUids" to nextCoUids,
                    "coTreasurers" to nextCoEntries,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    override suspend fun restoreBackupSnapshot(
        classRoom: ClassRoom,
        snapshot: KasBackupSnapshot
    ): Result<Unit> {
        val path = "classes/${classRoom.id}/restore"
        return try {
            val uid = requireUserId()
            checkTreasurer(classRoom, uid, "Hanya Bendahara yang dapat merestore backup.")
            val ownerUid = classRoom.treasurerUid
            val memberUids = classRoom.memberUids
            val classRef = db.collection("classes").document(classRoom.id)
            val writes = mutableListOf<Pair<DocumentReference, Map<String, Any>>>()

            snapshot.periods.forEach { p ->
                val pId = p.id.ifBlank { "p_${UUID.randomUUID().toString().take(8)}" }
                val map = mutableMapOf<String, Any>(
                    "title" to p.title.take(60),
                    "type" to p.type,
                    "scheme" to p.scheme,
                    "targetAmount" to p.targetAmount.coerceIn(1L, 100_000_000L),
                    "dueDateLabel" to p.dueDateLabel.take(40),
                    "status" to p.status,
                    "treasurerUid" to ownerUid,
                    "memberUids" to memberUids,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (p.startMonth != null) map["startMonth"] = p.startMonth
                if (p.startYear != null) map["startYear"] = p.startYear
                if (p.endMonth != null) map["endMonth"] = p.endMonth
                if (p.endYear != null) map["endYear"] = p.endYear
                if (p.monthKeys.isNotEmpty()) map["monthKeys"] = p.monthKeys.take(36)
                if (p.monthLabels.isNotEmpty()) map["monthLabels"] = p.monthLabels.take(36)
                writes.add(classRef.collection("periods").document(pId) to map)
            }

            snapshot.members.forEach { m ->
                val mId = m.id.ifBlank { "m_${UUID.randomUUID().toString().take(8)}" }
                val memberPayload = mutableMapOf<String, Any>(
                    "name" to m.name.take(60),
                    "studentNumber" to m.studentNumber.take(30),
                    "gender" to m.gender.take(20),
                    "treasurerUid" to ownerUid,
                    "memberUids" to memberUids,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (m.email.isNotBlank() && ExportUtils.isValidEmail(m.email)) {
                    memberPayload["email"] = m.email.trim().take(160)
                }
                writes.add(classRef.collection("members").document(mId) to memberPayload)
            }

            snapshot.payments.forEach { pay ->
                val payId = pay.id.ifBlank { "${pay.periodId}__${pay.memberId}" }
                val map = mutableMapOf<String, Any>(
                    "periodId" to pay.periodId,
                    "memberId" to pay.memberId,
                    "memberName" to pay.memberName.take(60),
                    "targetAmount" to pay.targetAmount.coerceIn(1L, 100_000_000L),
                    "paidAmount" to pay.paidAmount.coerceIn(0L, 100_000_000L),
                    "status" to pay.status,
                    "method" to pay.method,
                    "paidAtLabel" to pay.paidAtLabel.take(40),
                    "treasurerUid" to ownerUid,
                    "memberUids" to memberUids,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (!pay.monthKey.isNullOrBlank()) map["monthKey"] = pay.monthKey
                if (!pay.monthLabel.isNullOrBlank()) map["monthLabel"] = pay.monthLabel
                if (!pay.note.isNullOrBlank()) map["note"] = pay.note.take(200)
                writes.add(classRef.collection("payments").document(payId) to map)
            }

            snapshot.incomes.forEach { inc ->
                val incId = inc.id.ifBlank { "inc_${UUID.randomUUID().toString().take(8)}" }
                val map = mutableMapOf<String, Any>(
                    "periodId" to inc.periodId.ifBlank { "kas_umum" },
                    "title" to inc.title.take(80),
                    "category" to inc.category.ifBlank { "Kas Masuk" }.take(40),
                    "amount" to inc.amount.coerceIn(1L, 100_000_000L),
                    "dateLabel" to inc.dateLabel.ifBlank { ExportUtils.todayDateLabel() }.take(40),
                    "recordedByUid" to uid,
                    "treasurerUid" to ownerUid,
                    "memberUids" to memberUids,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (!inc.note.isNullOrBlank()) map["note"] = inc.note.take(300)
                writes.add(classRef.collection("incomes").document(incId) to map)
            }

            snapshot.expenses.forEach { exp ->
                val expId = exp.id.ifBlank { "exp_${UUID.randomUUID().toString().take(8)}" }
                val map = mutableMapOf<String, Any>(
                    "periodId" to exp.periodId.ifBlank { "kas_umum" },
                    "title" to exp.title.take(80),
                    "category" to exp.category.ifBlank { "Operasional" }.take(40),
                    "amount" to exp.amount.coerceIn(1L, 100_000_000L),
                    "dateLabel" to exp.dateLabel.ifBlank { ExportUtils.todayDateLabel() }.take(40),
                    "recordedByUid" to uid,
                    "treasurerUid" to ownerUid,
                    "memberUids" to memberUids,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (!exp.note.isNullOrBlank()) map["note"] = exp.note.take(300)
                writes.add(classRef.collection("expenses").document(expId) to map)
            }

            writes.chunked(380).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { (ref, payload) -> batch.set(ref, payload) }
                batch.commit().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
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
        val shareId = ExportUtils.generateShareId(20)
        val path = "shared_reports/$shareId"
        return try {
            val uid = requireUserId()
            checkTreasurer(classRoom, uid, "Hanya Bendahara yang dapat membuat laporan publik.")
            val safePeriodTitle = periodTitle.trim().ifBlank { "Semua Periode" }.take(80)
            val safeQris = classRoom.qrisImageBase64?.takeIf { it.isNotBlank() && it.length <= 350_000 }
            val limitedMembers = membersSummary.take(150)
            val limitedTransactions = transactionsSummary.take(250)

            val memberMaps = limitedMembers.map { m ->
                mapOf(
                    "memberId" to m.memberId,
                    "memberName" to m.memberName,
                    "studentNumber" to m.studentNumber,
                    "periodId" to m.periodId,
                    "periodTitle" to m.periodTitle,
                    "status" to m.status,
                    "paidAmount" to m.paidAmount,
                    "targetAmount" to m.targetAmount,
                    "totalPaid" to m.totalPaid,
                    "totalTarget" to m.totalTarget,
                    "arrearsAmount" to m.arrearsAmount,
                    "paidPeriodsCount" to m.paidPeriodsCount,
                    "totalPeriodsCount" to m.totalPeriodsCount
                )
            }
            val txMaps = limitedTransactions.map { t ->
                mapOf(
                    "id" to t.id,
                    "title" to t.title,
                    "subtitle" to t.subtitle,
                    "periodId" to t.periodId,
                    "periodTitle" to t.periodTitle,
                    "amount" to t.amount,
                    "dateLabel" to t.dateLabel,
                    "type" to t.type
                )
            }

            val payload = mutableMapOf<String, Any>(
                "shareId" to shareId,
                "classId" to classRoom.id,
                "className" to classRoom.name.take(80),
                "classCode" to classRoom.classCode,
                "treasurerUid" to classRoom.treasurerUid,
                "coTreasurerUids" to classRoom.coTreasurerUids,
                "treasurerName" to classRoom.treasurerName.take(60),
                "merchantName" to classRoom.merchantName.take(80),
                "reportBackground" to classRoom.reportBackground,
                "periodTitle" to safePeriodTitle,
                "defaultFee" to classRoom.defaultFee,
                "totalIncome" to summary.totalVerifiedIncome.coerceAtLeast(0L),
                "totalExpense" to summary.totalExpenses.coerceAtLeast(0L),
                "netBalance" to summary.netBalance,
                "isActive" to true,
                "membersSummary" to memberMaps,
                "transactionsSummary" to txMaps,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (safeQris != null) {
                payload["qrisImageBase64"] = safeQris
            }
            if (!whatsappMessage.isNullOrBlank()) {
                payload["whatsappMessage"] = whatsappMessage.take(1500)
            }
            if (weeklyMatrixSummary != null) {
                payload["weeklyMatrixSummary"] = weeklyMatrixSummary
            }

            db.collection("shared_reports").document(shareId).set(payload).await()
            Result.success(
                SharedReport(
                    id = shareId,
                    shareId = shareId,
                    classId = classRoom.id,
                    className = classRoom.name,
                    classCode = classRoom.classCode,
                    treasurerUid = classRoom.treasurerUid,
                    coTreasurerUids = classRoom.coTreasurerUids,
                    treasurerName = classRoom.treasurerName,
                    merchantName = classRoom.merchantName,
                    qrisImageBase64 = safeQris,
                    reportBackground = classRoom.reportBackground,
                    whatsappMessage = whatsappMessage,
                    periodTitle = safePeriodTitle,
                    defaultFee = classRoom.defaultFee,
                    totalIncome = summary.totalVerifiedIncome.coerceAtLeast(0L),
                    totalExpense = summary.totalExpenses.coerceAtLeast(0L),
                    netBalance = summary.netBalance,
                    active = true,
                    membersSummary = limitedMembers,
                    transactionsSummary = limitedTransactions
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    override suspend fun toggleSharedReportActive(
        classRoom: ClassRoom,
        shareId: String,
        isActive: Boolean
    ): Result<Unit> {
        val path = "shared_reports/$shareId"
        return try {
            val uid = requireUserId()
            checkTreasurer(classRoom, uid, "Hanya Bendahara yang dapat mengubah status link laporan.")
            db.collection("shared_reports").document(shareId).update(
                mapOf(
                    "isActive" to isActive,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    override suspend fun verifyPaymentConfirmation(
        classRoom: ClassRoom,
        confirmation: PaymentConfirmation,
        matchedPayment: MemberPayment?,
        fallbackPeriod: KasPeriod?
    ): Result<Unit> {
        val path = "payment_confirmations/${confirmation.id}"
        return try {
            val uid = requireUserId()
            checkTreasurer(classRoom, uid, "Hanya Bendahara yang dapat memverifikasi pembayaran.")

            val confRef = db.collection("payment_confirmations").document(confirmation.id)
            val classRef = db.collection("classes").document(classRoom.id)
            val batch = db.batch()
            batch.update(
                confRef,
                mapOf(
                    "status" to ConfirmationStatus.VERIFIED.raw,
                    "verifiedByUid" to uid,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )

            val today = ExportUtils.todayDateLabel()
            if (matchedPayment != null) {
                val newPaid = (matchedPayment.paidAmount + confirmation.amount).coerceAtMost(100_000_000L)
                val newStatus = if (newPaid >= matchedPayment.targetAmount) PaymentStatus.PAID else PaymentStatus.UNPAID
                batch.update(
                    classRef.collection("payments").document(matchedPayment.id),
                    mapOf(
                        "paidAmount" to newPaid,
                        "status" to newStatus.name,
                        "method" to PaymentMethod.QRIS.name,
                        "paidAtLabel" to today,
                        "recordedByUid" to uid,
                        "rejectionReason" to FieldValue.delete(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            } else if (fallbackPeriod != null || !confirmation.periodId.isNullOrBlank()) {
                val targetPeriodId = confirmation.periodId?.takeIf { it.isNotBlank() } ?: fallbackPeriod!!.id
                val payId = "pub_${confirmation.id}".take(120)
                val memberId = confirmation.memberId?.takeIf { it.isNotBlank() } ?: payId
                batch.set(
                    classRef.collection("payments").document(payId),
                    mapOf(
                        "periodId" to targetPeriodId,
                        "memberId" to memberId,
                        "memberName" to confirmation.memberName.trim().take(60),
                        "targetAmount" to confirmation.amount.coerceAtLeast(1L),
                        "paidAmount" to confirmation.amount.coerceAtLeast(1L),
                        "status" to PaymentStatus.PAID.name,
                        "method" to PaymentMethod.QRIS.name,
                        "paidAtLabel" to today,
                        "recordedByUid" to uid,
                        "treasurerUid" to classRoom.treasurerUid,
                        "memberUids" to classRoom.memberUids,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }

            batch.commit().await()
            val paidAfterVerify = (matchedPayment?.paidAmount ?: 0L) + confirmation.amount
            val targetAmtVerify = matchedPayment?.targetAmount ?: confirmation.amount
            val nextStatusVerify = if (paidAfterVerify >= targetAmtVerify) PaymentStatus.PAID else PaymentStatus.UNPAID
            syncActiveSharedReportsStatus(
                classRoom = classRoom,
                uid = uid,
                memberId = confirmation.memberId,
                memberName = confirmation.memberName,
                newStatus = nextStatusVerify.name,
                newPaidAmount = paidAfterVerify,
                paidDelta = confirmation.amount,
                incomeDelta = confirmation.amount,
                txEntry = mapOf(
                    "id" to "conf_${confirmation.id}",
                    "title" to "Iuran ${confirmation.memberName}",
                    "subtitle" to "QRIS Laporan Publik",
                    "periodId" to (confirmation.periodId ?: ""),
                    "periodTitle" to (confirmation.periodTitle ?: "Iuran Kas"),
                    "amount" to confirmation.amount,
                    "dateLabel" to ExportUtils.todayDateLabel(),
                    "type" to "INCOME_QRIS"
                )
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    override suspend fun rejectPaymentConfirmation(
        classRoom: ClassRoom,
        confirmation: PaymentConfirmation,
        reason: String
    ): Result<Unit> {
        val path = "payment_confirmations/${confirmation.id}"
        return try {
            val uid = requireUserId()
            checkTreasurer(classRoom, uid, "Hanya Bendahara yang dapat menolak konfirmasi.")
            val safeReason = reason.trim().ifBlank { "Bukti atau nominal belum sesuai." }.take(200)
            db.collection("payment_confirmations").document(confirmation.id).update(
                mapOf(
                    "status" to ConfirmationStatus.REJECTED.raw,
                    "rejectionReason" to safeReason,
                    "verifiedByUid" to uid,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            syncActiveSharedReportsStatus(
                classRoom = classRoom,
                uid = uid,
                memberId = confirmation.memberId,
                memberName = confirmation.memberName,
                newStatus = PaymentStatus.UNPAID.name,
                newPaidAmount = null
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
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
        val remId = "rem_${UUID.randomUUID().toString().take(10)}"
        val path = "classes/${classRoom.id}/reminders/$remId"
        return try {
            val uid = requireUserId()
            checkTreasurer(classRoom, uid, "Hanya Bendahara yang dapat mengirim pengingat kas.")
            val safeTitle = title.trim().take(100)
            val safeMessage = message.trim().take(1500)
            require(safeTitle.length >= 2) { "Judul pengingat minimal 2 karakter." }
            require(safeMessage.length >= 2) { "Pesan pengingat minimal 2 karakter." }
            val safePeriodTitle = periodTitle.trim().ifBlank { "Iuran Kas" }.take(80)
            val safeChannel = if (channel in setOf("APP", "EMAIL", "APP_AND_EMAIL")) channel else "APP_AND_EMAIL"
            val safeSenderName = senderName.trim().ifBlank { classRoom.treasurerName }.take(60)
            val safeRecipients = recipientMemberIds.filter { it.isNotBlank() }.take(150)

            val payload = mutableMapOf<String, Any>(
                "title" to safeTitle,
                "message" to safeMessage,
                "periodTitle" to safePeriodTitle,
                "recipientMemberIds" to safeRecipients,
                "recipientCount" to recipientCount.coerceIn(0, 150),
                "channel" to safeChannel,
                "sentByUid" to uid,
                "sentByName" to safeSenderName,
                "treasurerUid" to classRoom.treasurerUid,
                "memberUids" to classRoom.memberUids,
                "createdAt" to FieldValue.serverTimestamp()
            )
            val safePeriodId = periodId?.trim()?.takeIf { it.matches(Regex("^[a-zA-Z0-9_\\-]{1,128}$")) }
            if (safePeriodId != null) payload["periodId"] = safePeriodId
            val safeReportUrl = reportUrl?.trim()?.take(300)?.takeIf { it.isNotEmpty() }
            if (safeReportUrl != null) payload["reportUrl"] = safeReportUrl

            db.collection("classes").document(classRoom.id)
                .collection("reminders")
                .document(remId)
                .set(payload)
                .await()

            // Also broadcast banner to active public shared_reports for web viewers
            try {
                val query = if (classRoom.treasurerUid == uid) {
                    db.collection("shared_reports").whereEqualTo("treasurerUid", uid)
                } else {
                    db.collection("shared_reports").whereArrayContains("coTreasurerUids", uid)
                }
                val snaps = query.get().await()
                val activeReminderMap = mapOf(
                    "id" to remId,
                    "title" to safeTitle,
                    "message" to safeMessage,
                    "periodTitle" to safePeriodTitle,
                    "createdAtLabel" to ExportUtils.todayDateLabel()
                )
                snaps.documents
                    .filter { it.getString("classId") == classRoom.id && it.getBoolean("isActive") == true }
                    .forEach { doc ->
                        doc.reference.update(
                            mapOf(
                                "activeReminder" to activeReminderMap,
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        ).await()
                    }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                android.util.Log.w("FirestoreKasRepository", "Non-fatal activeReminder sync failed", e)
            }

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    private suspend fun syncActiveSharedReportsStatus(
        classRoom: ClassRoom,
        uid: String,
        memberId: String?,
        memberName: String,
        newStatus: String,
        newPaidAmount: Long?,
        paidDelta: Long = 0L,
        incomeDelta: Long = 0L,
        txEntry: Map<String, Any>? = null
    ) {
        try {
            val query = if (classRoom.treasurerUid == uid) {
                db.collection("shared_reports").whereEqualTo("treasurerUid", uid)
            } else {
                db.collection("shared_reports").whereArrayContains("coTreasurerUids", uid)
            }
            val snaps = query.get().await()
            val normalizedTarget = memberName.trim().lowercase(Locale.ROOT)
            snaps.documents
                .filter { it.getString("classId") == classRoom.id && it.getBoolean("isActive") == true }
                .forEach { doc ->
                    @Suppress("UNCHECKED_CAST")
                    val rawMembers = doc.get("membersSummary") as? List<Map<String, Any>> ?: emptyList()
                    var changed = false
                    val updatedMembers = rawMembers.map { entry ->
                        val entryId = entry["memberId"] as? String
                        val entryName = (entry["memberName"] as? String).orEmpty().trim().lowercase(Locale.ROOT)
                        val isMatch = (!memberId.isNullOrBlank() && entryId == memberId) ||
                            (normalizedTarget.isNotBlank() && entryName == normalizedTarget)
                        if (!isMatch) {
                            entry
                        } else {
                            changed = true
                            val mutable = entry.toMutableMap()
                            mutable["status"] = newStatus
                            if (newPaidAmount != null) {
                                mutable["paidAmount"] = newPaidAmount.coerceAtLeast(0L)
                            }
                            if (paidDelta != 0L) {
                                val oldTotalPaid = (mutable["totalPaid"] as? Number)?.toLong() ?: 0L
                                val oldTotalTarget = (mutable["totalTarget"] as? Number)?.toLong() ?: 0L
                                val nextTotalPaid = (oldTotalPaid + paidDelta).coerceAtLeast(0L)
                                mutable["totalPaid"] = nextTotalPaid
                                mutable["arrearsAmount"] = (oldTotalTarget - nextTotalPaid).coerceAtLeast(0L)
                            }
                            mutable.toMap()
                        }
                    }

                    val updates = mutableMapOf<String, Any>(
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                    if (changed) {
                        updates["membersSummary"] = updatedMembers
                    }
                    if (incomeDelta != 0L) {
                        val oldIncome = (doc.getLong("totalIncome") ?: 0L)
                        val oldNet = (doc.getLong("netBalance") ?: 0L)
                        updates["totalIncome"] = (oldIncome + incomeDelta).coerceAtLeast(0L)
                        updates["netBalance"] = oldNet + incomeDelta
                    }
                    if (txEntry != null) {
                        @Suppress("UNCHECKED_CAST")
                        val rawTxs = doc.get("transactionsSummary") as? List<Map<String, Any>> ?: emptyList()
                        updates["transactionsSummary"] = (listOf(txEntry) + rawTxs).take(250)
                    }
                    if (updates.size > 1) {
                        doc.reference.update(updates).await()
                    }
                }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            android.util.Log.w("FirestoreKasRepository", "Non-fatal shared_reports sync failed", e)
        }
    }

    private fun generateClassCode(className: String): String {
        val prefix = className.uppercase(Locale.ROOT)
            .replace(Regex("[^A-Z0-9]"), "")
            .take(5)
            .ifBlank { "KELAS" }
        val suffix = UUID.randomUUID().toString()
            .replace("-", "")
            .uppercase(Locale.ROOT)
            .take(4)
        return (prefix + suffix).take(10)
    }

    private fun sha256Hex(raw: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(raw.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }
}
