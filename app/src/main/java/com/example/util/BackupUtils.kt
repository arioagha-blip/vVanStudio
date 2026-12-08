package com.example.util

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import com.example.data.ClassWorkspaceData
import com.example.data.KasBackupSnapshot
import com.example.data.model.ClassMember
import com.example.data.model.KasExpense
import com.example.data.model.KasIncome
import com.example.data.model.KasPeriod
import com.example.data.model.MemberPayment
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object BackupUtils {

    fun buildSnapshot(workspace: ClassWorkspaceData): KasBackupSnapshot {
        val room = workspace.classRoom
        val exportedAt = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US).format(Date())
        return KasBackupSnapshot(
            formatVersion = 1,
            exportedAt = exportedAt,
            className = room?.name ?: "KasKU Kelas",
            classCode = room?.classCode ?: "KASKU",
            defaultFee = room?.defaultFee ?: 10_000L,
            merchantName = room?.merchantName ?: "",
            customCategories = room?.customCategories ?: emptyList(),
            periods = workspace.periods,
            members = workspace.members,
            payments = workspace.payments,
            incomes = workspace.incomes,
            expenses = workspace.expenses
        )
    }

    fun toJson(snapshot: KasBackupSnapshot): String {
        val root = JSONObject()
        root.put("format", "KASKU_BACKUP_V1")
        root.put("formatVersion", snapshot.formatVersion)
        root.put("exportedAt", snapshot.exportedAt)
        root.put("className", snapshot.className)
        root.put("classCode", snapshot.classCode)
        root.put("defaultFee", snapshot.defaultFee)
        root.put("merchantName", snapshot.merchantName)
        root.put("customCategories", JSONArray(snapshot.customCategories))

        val periodsArr = JSONArray()
        snapshot.periods.forEach { p ->
            periodsArr.put(
                JSONObject().apply {
                    put("id", p.id)
                    put("title", p.title)
                    put("type", p.type)
                    put("scheme", p.scheme)
                    if (p.startMonth != null) put("startMonth", p.startMonth)
                    if (p.startYear != null) put("startYear", p.startYear)
                    if (p.endMonth != null) put("endMonth", p.endMonth)
                    if (p.endYear != null) put("endYear", p.endYear)
                    put("monthKeys", JSONArray(p.monthKeys))
                    put("monthLabels", JSONArray(p.monthLabels))
                    put("targetAmount", p.targetAmount)
                    put("dueDateLabel", p.dueDateLabel)
                    put("status", p.status)
                }
            )
        }
        root.put("periods", periodsArr)

        val membersArr = JSONArray()
        snapshot.members.forEach { m ->
            membersArr.put(
                JSONObject().apply {
                    put("id", m.id)
                    put("name", m.name)
                    put("studentNumber", m.studentNumber)
                    put("gender", m.gender)
                }
            )
        }
        root.put("members", membersArr)

        val paymentsArr = JSONArray()
        snapshot.payments.forEach { pay ->
            paymentsArr.put(
                JSONObject().apply {
                    put("id", pay.id)
                    put("periodId", pay.periodId)
                    put("memberId", pay.memberId)
                    put("memberName", pay.memberName)
                    if (!pay.monthKey.isNullOrBlank()) put("monthKey", pay.monthKey)
                    if (!pay.monthLabel.isNullOrBlank()) put("monthLabel", pay.monthLabel)
                    put("targetAmount", pay.targetAmount)
                    put("paidAmount", pay.paidAmount)
                    put("status", pay.status)
                    put("method", pay.method)
                    put("paidAtLabel", pay.paidAtLabel)
                    if (!pay.note.isNullOrBlank()) put("note", pay.note)
                }
            )
        }
        root.put("payments", paymentsArr)

        val incomesArr = JSONArray()
        snapshot.incomes.forEach { inc ->
            incomesArr.put(
                JSONObject().apply {
                    put("id", inc.id)
                    put("periodId", inc.periodId)
                    put("title", inc.title)
                    put("category", inc.category)
                    put("amount", inc.amount)
                    put("dateLabel", inc.dateLabel)
                    if (!inc.note.isNullOrBlank()) put("note", inc.note)
                }
            )
        }
        root.put("incomes", incomesArr)

        val expensesArr = JSONArray()
        snapshot.expenses.forEach { exp ->
            expensesArr.put(
                JSONObject().apply {
                    put("id", exp.id)
                    put("periodId", exp.periodId)
                    put("title", exp.title)
                    put("category", exp.category)
                    put("amount", exp.amount)
                    put("dateLabel", exp.dateLabel)
                    if (!exp.note.isNullOrBlank()) put("note", exp.note)
                }
            )
        }
        root.put("expenses", expensesArr)

        return root.toString(2)
    }

    fun fromJson(rawJson: String): Result<KasBackupSnapshot> {
        return runCatching {
            val root = JSONObject(rawJson)
            val customCategories = mutableListOf<String>()
            root.optJSONArray("customCategories")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val cat = arr.optString(i).trim()
                    if (cat.isNotBlank()) customCategories += cat
                }
            }

            val periods = mutableListOf<KasPeriod>()
            root.optJSONArray("periods")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val monthKeys = mutableListOf<String>()
                    o.optJSONArray("monthKeys")?.let { mk ->
                        for (k in 0 until mk.length()) monthKeys += mk.optString(k)
                    }
                    val monthLabels = mutableListOf<String>()
                    o.optJSONArray("monthLabels")?.let { ml ->
                        for (k in 0 until ml.length()) monthLabels += ml.optString(k)
                    }
                    periods += KasPeriod(
                        id = o.optString("id"),
                        title = o.optString("title"),
                        type = o.optString("type", "ROUTINE"),
                        scheme = o.optString("scheme", "BULANAN"),
                        startMonth = if (o.has("startMonth")) o.optInt("startMonth") else null,
                        startYear = if (o.has("startYear")) o.optInt("startYear") else null,
                        endMonth = if (o.has("endMonth")) o.optInt("endMonth") else null,
                        endYear = if (o.has("endYear")) o.optInt("endYear") else null,
                        monthKeys = monthKeys,
                        monthLabels = monthLabels,
                        targetAmount = o.optLong("targetAmount", 10_000L),
                        dueDateLabel = o.optString("dueDateLabel"),
                        status = o.optString("status", "ACTIVE")
                    )
                }
            }

            val members = mutableListOf<ClassMember>()
            root.optJSONArray("members")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    members += ClassMember(
                        id = o.optString("id"),
                        name = o.optString("name"),
                        studentNumber = o.optString("studentNumber"),
                        gender = o.optString("gender")
                    )
                }
            }

            val payments = mutableListOf<MemberPayment>()
            root.optJSONArray("payments")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    payments += MemberPayment(
                        id = o.optString("id"),
                        periodId = o.optString("periodId"),
                        memberId = o.optString("memberId"),
                        memberName = o.optString("memberName"),
                        monthKey = o.optString("monthKey").ifBlank { null },
                        monthLabel = o.optString("monthLabel").ifBlank { null },
                        targetAmount = o.optLong("targetAmount", 10_000L),
                        paidAmount = o.optLong("paidAmount", 0L),
                        status = o.optString("status", "UNPAID"),
                        method = o.optString("method", "NONE"),
                        paidAtLabel = o.optString("paidAtLabel", "-"),
                        note = o.optString("note").ifBlank { null }
                    )
                }
            }

            val incomes = mutableListOf<KasIncome>()
            root.optJSONArray("incomes")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    incomes += KasIncome(
                        id = o.optString("id"),
                        periodId = o.optString("periodId", "kas_umum"),
                        title = o.optString("title"),
                        category = o.optString("category", "Lainnya"),
                        amount = o.optLong("amount", 0L),
                        dateLabel = o.optString("dateLabel"),
                        note = o.optString("note").ifBlank { null }
                    )
                }
            }

            val expenses = mutableListOf<KasExpense>()
            root.optJSONArray("expenses")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    expenses += KasExpense(
                        id = o.optString("id"),
                        periodId = o.optString("periodId", "kas_umum"),
                        title = o.optString("title"),
                        category = o.optString("category", "Lainnya"),
                        amount = o.optLong("amount", 0L),
                        dateLabel = o.optString("dateLabel"),
                        note = o.optString("note").ifBlank { null }
                    )
                }
            }

            require(members.isNotEmpty() || periods.isNotEmpty() || incomes.isNotEmpty() || expenses.isNotEmpty()) {
                "File backup kosong atau format tidak dikenali."
            }

            KasBackupSnapshot(
                formatVersion = root.optInt("formatVersion", 1),
                exportedAt = root.optString("exportedAt"),
                className = root.optString("className", "KasKU"),
                classCode = root.optString("classCode"),
                defaultFee = root.optLong("defaultFee", 10_000L),
                merchantName = root.optString("merchantName"),
                customCategories = customCategories,
                periods = periods,
                members = members,
                payments = payments,
                incomes = incomes,
                expenses = expenses
            )
        }
    }

    fun exportBackupAndShare(
        context: Context,
        workspace: ClassWorkspaceData
    ): Result<String> {
        return runCatching {
            val snapshot = buildSnapshot(workspace)
            val json = toJson(snapshot)
            val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
            val safeName = snapshot.className.lowercase(Locale.ROOT)
                .replace(Regex("[^a-z0-9]+"), "_")
                .trim('_')
                .ifBlank { "kasku" }
            val file = File(exportDir, "backup_${safeName}.kasbackup")
            file.writeText(json, Charsets.UTF_8)

            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "application/json"
                putExtra(Intent.EXTRA_SUBJECT, "Backup KasKU — ${snapshot.className}")
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(intent, "Simpan atau Bagikan File .kasbackup"))
            "File backup ${file.name} berhasil dibuat."
        }
    }
}
