package com.example.util

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import com.example.data.model.CrossPeriodMemberRow
import com.example.data.model.KasPeriod
import com.example.data.model.LedgerItemType
import com.example.data.model.LedgerTransactionItem
import com.example.data.model.MemberPayment
import com.example.data.model.PaymentStatus
import com.example.data.model.TreasurySummary
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileOutputStream
import java.security.SecureRandom
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

object ExportUtils {

    private val shareRandom = SecureRandom()
    private const val SHARE_ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnopqrstuvwxyz23456789"

    private val idLocale = Locale("id", "ID")
    private val currencyFormat: NumberFormat = NumberFormat.getNumberInstance(idLocale)

    fun formatRupiah(amount: Long): String {
        val prefix = if (amount < 0) "-Rp " else "Rp "
        return prefix + currencyFormat.format(kotlin.math.abs(amount))
    }

    fun todayDateLabel(): String {
        val sdf = SimpleDateFormat("dd MMM yyyy", idLocale)
        return sdf.format(Date())
    }

    const val DEFAULT_WEB_MONITOR_URL = "https://gen-lang-client-0505445186.web.app"
    const val DEFAULT_DOWNLOAD_URL = "$DEFAULT_WEB_MONITOR_URL/download"

    private val EMAIL_REGEX = Regex("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$")

    fun isValidEmail(raw: String): Boolean {
        val trimmed = raw.trim()
        return trimmed.isNotEmpty() && trimmed.length <= 160 && EMAIL_REGEX.matches(trimmed)
    }

    fun normalizeClassCode(rawInput: String): String {
        val trimmed = rawInput.trim()
        val kodeParam = Regex("[?&](?:kode|code)=([A-Za-z0-9]+)", RegexOption.IGNORE_CASE)
            .find(trimmed)
            ?.groupValues
            ?.getOrNull(1)
        val candidate = kodeParam ?: trimmed
        return candidate.uppercase(Locale.ROOT).replace(Regex("[^A-Z0-9]"), "")
    }

    fun normalizeWebMonitorBaseUrl(rawUrl: String): String {
        val trimmed = rawUrl.trim().substringBefore('?').substringBefore('#').trimEnd('/')
        if (trimmed.isBlank()) return DEFAULT_WEB_MONITOR_URL
        val lower = trimmed.lowercase(Locale.ROOT)
        if (lower.startsWith("javascript:") || lower.startsWith("data:") || lower.startsWith("file:")) {
            return DEFAULT_WEB_MONITOR_URL
        }
        val withScheme = when {
            lower.startsWith("https://") || lower.startsWith("http://") -> trimmed
            else -> "https://$trimmed"
        }
        val host = runCatching { java.net.URI(withScheme).host }.getOrNull().orEmpty()
        return if (host.isBlank()) DEFAULT_WEB_MONITOR_URL else withScheme
    }

    fun buildMonitorLink(classCode: String): String {
        val normalized = normalizeClassCode(classCode)
        return "kasku://monitor?kode=$normalized"
    }

    fun buildWebMonitorLink(
        baseUrl: String = DEFAULT_WEB_MONITOR_URL,
        classCode: String,
        themeId: String? = null
    ): String {
        val cleanBase = normalizeWebMonitorBaseUrl(baseUrl)
        val normalizedCode = normalizeClassCode(classCode)
        val safeTheme = themeId?.trim()?.lowercase(Locale.ROOT)
            ?.takeIf { it in setOf("zamrud", "biru", "indigo", "amber", "coral") }
        return if (safeTheme != null) {
            "$cleanBase/?kode=$normalizedCode&tema=$safeTheme"
        } else {
            "$cleanBase/?kode=$normalizedCode"
        }
    }

    fun buildMemberMonitorInviteMessage(
        className: String,
        classCode: String,
        webBaseUrl: String = DEFAULT_WEB_MONITOR_URL,
        themeId: String? = null
    ): String {
        val normalizedCode = normalizeClassCode(classCode)
        val webLink = buildWebMonitorLink(webBaseUrl, normalizedCode, themeId)
        val appLink = buildMonitorLink(normalizedCode)
        return buildString {
            append("*Link Web Monitor KasKU — $className*\n\n")
            append("Pantau saldo kas kelas, status iuran, riwayat pengeluaran, & bayar via QRIS langsung dari browser tanpa perlu download aplikasi:\n")
            append("Buka Web: $webLink\n")
            append("Kode Kelas: *$normalizedCode*\n\n")
            append("Jika sudah memakai aplikasi KasKU, bisa juga buka lewat: $appLink")
        }
    }

    fun generateShareId(length: Int = 20): String {
        val safeLen = length.coerceIn(16, 48)
        return buildString(safeLen) {
            repeat(safeLen) {
                append(SHARE_ALPHABET[shareRandom.nextInt(SHARE_ALPHABET.length)])
            }
        }
    }

    fun buildSharedReportUrl(
        baseUrl: String = DEFAULT_WEB_MONITOR_URL,
        shareId: String,
        themeId: String? = null
    ): String {
        val cleanBase = normalizeWebMonitorBaseUrl(baseUrl)
        val safeShareId = shareId.trim().replace(Regex("[^A-Za-z0-9_\\-]"), "")
        val safeTheme = themeId?.trim()?.lowercase(Locale.ROOT)
            ?.takeIf { it in setOf("zamrud", "biru", "indigo", "amber", "coral") }
        return if (safeTheme != null) {
            "$cleanBase/laporan/$safeShareId?tema=$safeTheme"
        } else {
            "$cleanBase/laporan/$safeShareId"
        }
    }

    fun buildSharedReportInviteMessage(
        className: String,
        periodTitle: String,
        netBalance: Long,
        shareUrl: String
    ): String {
        return buildString {
            append("*Laporan Keuangan KasKU — $className*\n")
            append("Periode: *$periodTitle*\n")
            append("Saldo Akhir: *${formatRupiah(netBalance)}*\n\n")
            append("Buka laporan lengkap, cek status pembayaran anggota, cetak PDF, & bayar kas via QRIS langsung di HP tanpa login:\n")
            append("$shareUrl\n\n")
            append("Setelah transfer QRIS, isi form *Konfirmasi Sudah Bayar* di halaman laporan tersebut.")
        }
    }

    fun buildWhatsAppReminderMessage(
        className: String,
        period: KasPeriod?,
        payments: List<MemberPayment>
    ): String {
        val unpaid = payments.filter { it.paymentStatus == PaymentStatus.UNPAID }
        val pending = payments.filter { it.paymentStatus == PaymentStatus.PENDING_VERIFICATION }
        val periodTitle = period?.title ?: "Periode Aktif"
        val sb = StringBuilder()
        sb.append("*Pengingat KasKU — $className*\n")
        sb.append("Periode: *$periodTitle* (${period?.periodType?.label ?: "Kas"})\n")
        if (!period?.dueDateLabel.isNullOrBlank()) {
            sb.append("Batas waktu: ${period?.dueDateLabel}\n")
        }
        sb.append("\n")
        if (unpaid.isEmpty()) {
            sb.append("Alhamdulillah, seluruh anggota sudah melunasi atau sedang menunggu verifikasi!")
        } else {
            sb.append("Daftar teman-teman yang belum bayar (${unpaid.size} orang):\n")
            unpaid.forEachIndexed { idx, p ->
                val due = p.remainingAmount.coerceAtLeast(1L)
                sb.append("${idx + 1}. ${p.memberName} — ${formatRupiah(due)}\n")
            }
            val totalOutstanding = unpaid.sumOf { it.remainingAmount }
            sb.append("\nTotal tagihan belum masuk: *${formatRupiah(totalOutstanding)}*")
            if (pending.isNotEmpty()) {
                sb.append("\n(${pending.size} pembayaran QRIS sedang menunggu verifikasi bendahara)")
            }
            sb.append("\n\nSilakan bayar via QRIS melalui Link Monitor KasKU atau Cash ke bendahara. Terima kasih!")
        }
        return sb.toString()
    }

    fun buildEmailAndAppReminderMessage(
        className: String,
        period: KasPeriod?,
        payments: List<MemberPayment>,
        reportUrl: String? = null,
        downloadUrl: String = DEFAULT_DOWNLOAD_URL
    ): String {
        val unpaid = payments.filter { it.paymentStatus == PaymentStatus.UNPAID }
        val periodTitle = period?.title ?: "Periode Aktif"
        val totalOutstanding = unpaid.sumOf { it.remainingAmount.coerceAtLeast(0L) }
        return buildString {
            append("Halo teman-teman $className,\n\n")
            append("Pengingat pembayaran iuran kas untuk periode \"$periodTitle\".\n")
            if (!period?.dueDateLabel.isNullOrBlank()) {
                append("Batas waktu: ${period?.dueDateLabel}\n")
            }
            if (unpaid.isNotEmpty()) {
                append("Saat ini terdapat ${unpaid.size} siswa yang belum melunasi iuran (total ${formatRupiah(totalOutstanding)}):\n")
                unpaid.take(15).forEachIndexed { idx, p ->
                    append("${idx + 1}. ${p.memberName} (${formatRupiah(p.remainingAmount.coerceAtLeast(1L))})\n")
                }
                if (unpaid.size > 15) {
                    append("...dan ${unpaid.size - 15} siswa lainnya.\n")
                }
            }
            append("\n")
            if (!reportUrl.isNullOrBlank()) {
                append("Cek status & bayar via QRIS langsung di web laporan (tanpa login):\n$reportUrl\n\n")
            }
            append("Atau unduh aplikasi KasKU di perangkat Anda:\n$downloadUrl\n\n")
            append("Terima kasih,\nBendahara $className")
        }
    }

    fun copyToClipboard(context: Context, label: String, text: String) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText(label, text))
    }

    fun shareText(context: Context, subject: String, text: String, chooserTitle: String = "Bagikan Info KasKU") {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, subject)
            putExtra(Intent.EXTRA_TEXT, text)
        }
        context.startActivity(Intent.createChooser(intent, chooserTitle))
    }

    fun exportLedgerCsvAndShare(
        context: Context,
        className: String,
        items: List<LedgerTransactionItem>
    ): Result<String> {
        return try {
            val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
            val safeName = sanitizeSlug(className)
            val file = File(exportDir, "laporan_${safeName}.csv")

            val sb = StringBuilder()
            sb.append("Tanggal,Jenis,Kategori/Metode,Periode,Keterangan,Nominal (IDR)\n")
            items.forEach { item ->
                val jenis = if (item.type == LedgerItemType.EXPENSE) "Pengeluaran" else "Pemasukan"
                val signedAmount = if (item.type == LedgerItemType.EXPENSE) -item.amount else item.amount
                sb.append(
                    listOf(
                        csvEscape(item.dateLabel),
                        csvEscape(jenis),
                        csvEscape(item.subtitle),
                        csvEscape(item.periodTitle),
                        csvEscape(item.title),
                        signedAmount.toString()
                    ).joinToString(",")
                )
                sb.append("\n")
            }
            file.writeText(sb.toString(), Charsets.UTF_8)

            shareExportFile(context, file, "text/csv", "Laporan Kas $className", "Ekspor CSV ke Excel / Google Sheets")
            Result.success("Laporan CSV siap dibagikan (${items.size} transaksi).")
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun buildPdfFile(
        outputFile: File,
        className: String,
        treasurerName: String,
        summary: TreasurySummary,
        items: List<LedgerTransactionItem>,
        memberRows: List<CrossPeriodMemberRow>
    ): File {
        outputFile.parentFile?.mkdirs()
        val nativeSuccess = runCatching {
            val doc = PdfDocument()
            val pageWidth = 595
            val pageHeight = 842
            val margin = 36f
            val contentWidth = pageWidth - margin * 2

            val headerBgPaint = Paint().apply { color = Color.parseColor("#047857") }
            val titlePaint = Paint().apply {
                color = Color.WHITE
                textSize = 18f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                isAntiAlias = true
            }
            val subtitlePaint = Paint().apply {
                color = Color.parseColor("#D1FAE5")
                textSize = 10.5f
                isAntiAlias = true
            }
            val sectionPaint = Paint().apply {
                color = Color.parseColor("#0B1324")
                textSize = 12.5f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                isAntiAlias = true
            }
            val bodyPaint = Paint().apply {
                color = Color.parseColor("#1E293B")
                textSize = 9.5f
                isAntiAlias = true
            }
            val mutedPaint = Paint().apply {
                color = Color.parseColor("#64748B")
                textSize = 9f
                isAntiAlias = true
            }
            val linePaint = Paint().apply {
                color = Color.parseColor("#E2E8F0")
                strokeWidth = 1f
            }
            val positivePaint = Paint().apply {
                color = Color.parseColor("#047857")
                textSize = 9.5f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                isAntiAlias = true
            }
            val negativePaint = Paint().apply {
                color = Color.parseColor("#DC2626")
                textSize = 9.5f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                isAntiAlias = true
            }

            var pageNum = 1
            var page = doc.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create())
            var canvas = page.canvas

            canvas.drawRoundRect(margin, margin, pageWidth - margin, margin + 68f, 12f, 12f, headerBgPaint)
            canvas.drawText("Laporan Keuangan KasKU — $className", margin + 16f, margin + 28f, titlePaint)
            canvas.drawText(
                "Bendahara: ${treasurerName.ifBlank { "Pengelola" }}  •  Dicetak: ${todayDateLabel()}",
                margin + 16f,
                margin + 48f,
                subtitlePaint
            )

            var y = margin + 92f
            canvas.drawText("Ringkasan Saldo & Arus Kas", margin, y, sectionPaint)
            y += 18f
            canvas.drawText("Saldo Kas Saat Ini: ${formatRupiah(summary.netBalance)}", margin, y, positivePaint)
            canvas.drawText("Total Pemasukan: ${formatRupiah(summary.totalVerifiedIncome)}", margin + 220f, y, bodyPaint)
            y += 15f
            canvas.drawText("Total Pengeluaran: ${formatRupiah(summary.totalExpenses)}", margin, y, negativePaint)
            canvas.drawText("Siswa Terdaftar: ${memberRows.size} anggota", margin + 220f, y, bodyPaint)
            y += 14f
            canvas.drawLine(margin, y, pageWidth - margin, y, linePaint)
            y += 20f

            fun nextPageIfNeeded(neededHeight: Float) {
                if (y + neededHeight > pageHeight - margin) {
                    doc.finishPage(page)
                    pageNum++
                    page = doc.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create())
                    canvas = page.canvas
                    y = margin + 20f
                    canvas.drawText("Laporan KasKU — $className (Hal. $pageNum)", margin, y, mutedPaint)
                    y += 18f
                }
            }

            canvas.drawText("Riwayat Mutasi Kas (${items.size} transaksi)", margin, y, sectionPaint)
            y += 16f
            canvas.drawText("Tanggal", margin, y, mutedPaint)
            canvas.drawText("Keterangan", margin + 84f, y, mutedPaint)
            canvas.drawText("Kategori/Periode", margin + 275f, y, mutedPaint)
            canvas.drawText("Nominal", margin + contentWidth - 78f, y, mutedPaint)
            y += 8f
            canvas.drawLine(margin, y, pageWidth - margin, y, linePaint)
            y += 14f

            items.take(120).forEach { tx ->
                nextPageIfNeeded(18f)
                val isExp = tx.type == LedgerItemType.EXPENSE
                val sign = if (isExp) "-" else "+"
                canvas.drawText(tx.dateLabel.take(12), margin, y, bodyPaint)
                canvas.drawText(tx.title.take(30), margin + 84f, y, bodyPaint)
                canvas.drawText("${tx.subtitle} • ${tx.periodTitle}".take(24), margin + 275f, y, mutedPaint)
                canvas.drawText(
                    "$sign${formatRupiah(tx.amount)}",
                    margin + contentWidth - 88f,
                    y,
                    if (isExp) negativePaint else positivePaint
                )
                y += 16f
            }

            y += 10f
            nextPageIfNeeded(44f)
            canvas.drawText("Rekap Pembayaran Siswa (${memberRows.size} siswa)", margin, y, sectionPaint)
            y += 16f
            memberRows.take(100).forEachIndexed { idx, row ->
                nextPageIfNeeded(18f)
                val arrears = (row.totalTarget - row.totalPaid).coerceAtLeast(0L)
                canvas.drawText("${idx + 1}. ${row.memberName.take(28)}", margin, y, bodyPaint)
                canvas.drawText(
                    "Terkumpul: ${formatRupiah(row.totalPaid)} / ${formatRupiah(row.totalTarget)}",
                    margin + 210f,
                    y,
                    mutedPaint
                )
                canvas.drawText(
                    if (arrears == 0L) "Lunas" else "Sisa ${formatRupiah(arrears)}",
                    margin + contentWidth - 95f,
                    y,
                    if (arrears == 0L) positivePaint else negativePaint
                )
                y += 16f
            }

            doc.finishPage(page)
            FileOutputStream(outputFile).use { fos ->
                doc.writeTo(fos)
            }
            doc.close()
        }.isSuccess

        if (!nativeSuccess) {
            writeFallbackPdf(outputFile, className, treasurerName, summary, items, memberRows)
        }
        return outputFile
    }

    private fun writeFallbackPdf(
        outputFile: File,
        className: String,
        treasurerName: String,
        summary: TreasurySummary,
        items: List<LedgerTransactionItem>,
        memberRows: List<CrossPeriodMemberRow>
    ) {
        fun escPdf(raw: String): String = raw
            .replace("\\", "\\\\")
            .replace("(", "\\(")
            .replace(")", "\\)")
            .replace(Regex("[^\\x20-\\x7E]"), " ")

        val lines = buildList {
            add("Laporan Keuangan KasKU - $className")
            add("Bendahara: ${treasurerName.ifBlank { "Pengelola" }} | Dicetak: ${todayDateLabel()}")
            add("Saldo Saat Ini: ${formatRupiah(summary.netBalance)}")
            add("Total Pemasukan: ${formatRupiah(summary.totalVerifiedIncome)} | Pengeluaran: ${formatRupiah(summary.totalExpenses)}")
            add("------------------------------------------------------------")
            items.take(28).forEach { tx ->
                val sign = if (tx.type == LedgerItemType.EXPENSE) "-" else "+"
                add("${tx.dateLabel.take(12)} | ${tx.title.take(28)} | $sign${formatRupiah(tx.amount)}")
            }
            if (memberRows.isNotEmpty()) {
                add("------------------------------------------------------------")
                memberRows.take(20).forEachIndexed { idx, row ->
                    val arrears = (row.totalTarget - row.totalPaid).coerceAtLeast(0L)
                    add("${idx + 1}. ${row.memberName.take(26)} | ${formatRupiah(row.totalPaid)} / ${formatRupiah(row.totalTarget)} (${if (arrears == 0L) "Lunas" else "Belum"})")
                }
            }
        }

        val streamContent = buildString {
            append("BT\n/F1 11 Tf\n42 790 Td\n16 TL\n")
            lines.forEachIndexed { idx, line ->
                if (idx == 0) append("(${escPdf(line)}) Tj\n")
                else append("T* (${escPdf(line)}) Tj\n")
            }
            append("ET\n")
        }
        val streamBytes = streamContent.toByteArray(Charsets.US_ASCII)

        val objects = listOf(
            "1 0 obj\n<< /Type /Catalog /Pages 2 0 R >>\nendobj\n",
            "2 0 obj\n<< /Type /Pages /Kids [3 0 R] /Count 1 >>\nendobj\n",
            "3 0 obj\n<< /Type /Page /Parent 2 0 R /MediaBox [0 0 595 842] /Contents 4 0 R /Resources << /Font << /F1 5 0 R >> >> >>\nendobj\n",
            "4 0 obj\n<< /Length ${streamBytes.size} >>\nstream\n$streamContent\nendstream\nendobj\n",
            "5 0 obj\n<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica >>\nendobj\n"
        )

        val pdf = StringBuilder("%PDF-1.4\n")
        val offsets = mutableListOf<Int>()
        objects.forEach { obj ->
            offsets += pdf.length
            pdf.append(obj)
        }
        val xrefOffset = pdf.length
        pdf.append("xref\n0 ${objects.size + 1}\n0000000000 65535 f \n")
        offsets.forEach { off ->
            pdf.append(String.format(Locale.US, "%010d 00000 n \n", off))
        }
        pdf.append("trailer\n<< /Size ${objects.size + 1} /Root 1 0 R >>\nstartxref\n$xrefOffset\n%%EOF\n")
        outputFile.writeBytes(pdf.toString().toByteArray(Charsets.US_ASCII))
    }

    fun exportLedgerPdfAndShare(
        context: Context,
        className: String,
        treasurerName: String,
        summary: TreasurySummary,
        items: List<LedgerTransactionItem>,
        memberRows: List<CrossPeriodMemberRow>
    ): Result<String> {
        return runCatching {
            val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
            val file = File(exportDir, "laporan_${sanitizeSlug(className)}.pdf")
            buildPdfFile(file, className, treasurerName, summary, items, memberRows)
            shareExportFile(context, file, "application/pdf", "Laporan PDF KasKU — $className", "Simpan atau Bagikan PDF")
            "Laporan PDF ${file.name} berhasil dibuat."
        }
    }

    fun buildXlsxFile(
        outputFile: File,
        className: String,
        summary: TreasurySummary,
        items: List<LedgerTransactionItem>,
        memberRows: List<CrossPeriodMemberRow>
    ): File {
        outputFile.parentFile?.mkdirs()
        ZipOutputStream(BufferedOutputStream(FileOutputStream(outputFile))).use { zip ->
            fun putEntry(path: String, xml: String) {
                zip.putNextEntry(ZipEntry(path))
                zip.write(xml.toByteArray(Charsets.UTF_8))
                zip.closeEntry()
            }

            putEntry(
                "[Content_Types].xml",
                """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">
  <Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>
  <Default Extension="xml" ContentType="application/xml"/>
  <Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/>
  <Override PartName="/xl/worksheets/sheet1.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>
  <Override PartName="/xl/worksheets/sheet2.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>
  <Override PartName="/xl/styles.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.styles+xml"/>
</Types>"""
            )

            putEntry(
                "_rels/.rels",
                """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="xl/workbook.xml"/>
</Relationships>"""
            )

            putEntry(
                "xl/_rels/workbook.xml.rels",
                """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet1.xml"/>
  <Relationship Id="rId2" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet2.xml"/>
  <Relationship Id="rId3" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles" Target="styles.xml"/>
</Relationships>"""
            )

            putEntry(
                "xl/styles.xml",
                """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<styleSheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">
  <fonts count="2">
    <font><sz val="11"/><name val="Calibri"/></font>
    <font><b/><sz val="11"/><name val="Calibri"/></font>
  </fonts>
  <fills count="2"><fill><patternFill patternType="none"/></fill><fill><patternFill patternType="gray125"/></fill></fills>
  <borders count="1"><border><left/><right/><top/><bottom/><diagonal/></border></borders>
  <cellStyleXfs count="1"><xf numFmtId="0" fontId="0" fillId="0" borderId="0"/></cellStyleXfs>
  <cellXfs count="2">
    <xf numFmtId="0" fontId="0" fillId="0" borderId="0" xfId="0"/>
    <xf numFmtId="0" fontId="1" fillId="0" borderId="0" xfId="0" applyFont="1"/>
  </cellXfs>
</styleSheet>"""
            )

            putEntry(
                "xl/workbook.xml",
                """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships">
  <sheets>
    <sheet name="Mutasi Kas" sheetId="1" r:id="rId1"/>
    <sheet name="Rekap Siswa" sheetId="2" r:id="rId2"/>
  </sheets>
</workbook>"""
            )

            val sheet1Rows = buildList<List<Any?>> {
                add(listOf("Laporan KasKU — $className", "Dicetak", todayDateLabel()))
                add(listOf("Saldo Kas", summary.netBalance, "Pemasukan", summary.totalVerifiedIncome, "Pengeluaran", summary.totalExpenses))
                add(emptyList())
                add(listOf("Tanggal", "Jenis", "Kategori/Metode", "Tagihan/Periode", "Judul/Keterangan", "Nominal (IDR)", "Catatan"))
                items.forEach { tx ->
                    val jenis = if (tx.type == LedgerItemType.EXPENSE) "Pengeluaran" else "Pemasukan"
                    val signed = if (tx.type == LedgerItemType.EXPENSE) -tx.amount else tx.amount
                    add(listOf(tx.dateLabel, jenis, tx.subtitle, tx.periodTitle, tx.title, signed, tx.detailNote ?: ""))
                }
            }
            putEntry("xl/worksheets/sheet1.xml", buildWorksheetXml(sheet1Rows, boldRowIndices = setOf(0, 3)))

            val sheet2Rows = buildList<List<Any?>> {
                add(listOf("No", "Nama Siswa", "No. Absen / NIM", "Periode Lunas", "Total Dibayar (IDR)", "Total Target (IDR)", "Tunggakan (IDR)", "Persentase (%)"))
                memberRows.forEachIndexed { idx, row ->
                    val arrears = (row.totalTarget - row.totalPaid).coerceAtLeast(0L)
                    add(
                        listOf(
                            idx + 1,
                            row.memberName,
                            row.studentNumber,
                            "${row.paidPeriodsCount}/${row.totalPeriodsCount}",
                            row.totalPaid,
                            row.totalTarget,
                            arrears,
                            row.compliancePercent
                        )
                    )
                }
            }
            putEntry("xl/worksheets/sheet2.xml", buildWorksheetXml(sheet2Rows, boldRowIndices = setOf(0)))
        }
        return outputFile
    }

    fun exportLedgerXlsxAndShare(
        context: Context,
        className: String,
        summary: TreasurySummary,
        items: List<LedgerTransactionItem>,
        memberRows: List<CrossPeriodMemberRow>
    ): Result<String> {
        return runCatching {
            val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
            val file = File(exportDir, "laporan_${sanitizeSlug(className)}.xlsx")
            buildXlsxFile(file, className, summary, items, memberRows)
            shareExportFile(
                context,
                file,
                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                "Laporan Excel KasKU — $className",
                "Ekspor Excel (.xlsx)"
            )
            "Laporan Excel ${file.name} berhasil dibuat."
        }
    }

    private fun buildWorksheetXml(rows: List<List<Any?>>, boldRowIndices: Set<Int>): String {
        val sb = StringBuilder()
        sb.append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
        sb.append("""<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main"><sheetData>""")
        rows.forEachIndexed { rIdx, cols ->
            val rNum = rIdx + 1
            val style = if (rIdx in boldRowIndices) " s=\"1\"" else ""
            sb.append("<row r=\"$rNum\">")
            cols.forEachIndexed { cIdx, value ->
                if (value != null) {
                    val colRef = "${colName(cIdx)}$rNum"
                    when (value) {
                        is Number -> sb.append("<c r=\"$colRef\"$style><v>$value</v></c>")
                        else -> sb.append("<c r=\"$colRef\" t=\"inlineStr\"$style><is><t>${xmlEscape(value.toString())}</t></is></c>")
                    }
                }
            }
            sb.append("</row>")
        }
        sb.append("</sheetData></worksheet>")
        return sb.toString()
    }

    private fun colName(index: Int): String {
        var idx = index
        val sb = StringBuilder()
        while (idx >= 0) {
            sb.insert(0, ('A' + (idx % 26)))
            idx = idx / 26 - 1
        }
        return sb.toString()
    }

    private fun xmlEscape(raw: String): String =
        raw.replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;")
            .replace("'", "&apos;")

    private fun sanitizeSlug(raw: String): String =
        raw.lowercase(Locale.ROOT)
            .replace(Regex("[^a-z0-9]+"), "_")
            .trim('_')
            .ifBlank { "kas_kelas" }

    private fun shareExportFile(
        context: Context,
        file: File,
        mimeType: String,
        subject: String,
        chooserTitle: String
    ) {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_SUBJECT, subject)
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, chooserTitle))
    }

    private fun csvEscape(raw: String): String {
        val escaped = raw.replace("\"", "\"\"")
        return "\"$escaped\""
    }
}
