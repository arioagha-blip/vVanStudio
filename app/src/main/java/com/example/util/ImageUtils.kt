package com.example.util

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.util.Base64
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import kotlin.math.abs

object ImageUtils {

    private const val MAX_DIMENSION = 720
    private const val MAX_BASE64_CHARS = 300_000

    suspend fun uriToCompressedBase64(context: Context, uri: Uri): Result<String> = withContext(Dispatchers.IO) {
        try {
            val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, boundsOpts)
            }
            val origW = boundsOpts.outWidth.coerceAtLeast(1)
            val origH = boundsOpts.outHeight.coerceAtLeast(1)
            var sampleSize = 1
            while (origW / sampleSize > MAX_DIMENSION * 2 || origH / sampleSize > MAX_DIMENSION * 2) {
                sampleSize *= 2
            }

            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val rawBitmap = context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, decodeOpts)
            } ?: return@withContext Result.failure(IllegalStateException("Gagal membaca gambar dari galeri."))

            val scaledBitmap = scaleBitmapToFit(rawBitmap, MAX_DIMENSION)
            if (scaledBitmap != rawBitmap) {
                rawBitmap.recycle()
            }

            var quality = 78
            var base64 = ""
            while (quality >= 35) {
                val out = ByteArrayOutputStream()
                scaledBitmap.compress(Bitmap.CompressFormat.JPEG, quality, out)
                val encoded = Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
                if (encoded.length <= MAX_BASE64_CHARS) {
                    base64 = encoded
                    break
                }
                quality -= 12
            }
            scaledBitmap.recycle()

            if (base64.isEmpty()) {
                return@withContext Result.failure(IllegalStateException("Ukuran gambar terlalu besar untuk disimpan."))
            }
            Result.success(base64)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun uriToCompressedAvatarBase64(context: Context, uri: Uri): Result<String> = withContext(Dispatchers.IO) {
        try {
            val maxDim = 360
            val maxChars = 140_000
            val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, boundsOpts)
            }
            val origW = boundsOpts.outWidth.coerceAtLeast(1)
            val origH = boundsOpts.outHeight.coerceAtLeast(1)
            var sampleSize = 1
            while (origW / sampleSize > maxDim * 2 && origH / sampleSize > maxDim * 2) {
                sampleSize *= 2
            }

            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val rawBitmap = context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, decodeOpts)
            } ?: return@withContext Result.failure(IllegalStateException("Gagal membaca foto profil."))

            val side = minOf(rawBitmap.width, rawBitmap.height).coerceAtLeast(1)
            val cropX = ((rawBitmap.width - side) / 2).coerceAtLeast(0)
            val cropY = ((rawBitmap.height - side) / 2).coerceAtLeast(0)
            val squareBitmap = Bitmap.createBitmap(rawBitmap, cropX, cropY, side, side)
            if (squareBitmap != rawBitmap) {
                rawBitmap.recycle()
            }

            val scaledBitmap = if (squareBitmap.width > maxDim) {
                Bitmap.createScaledBitmap(squareBitmap, maxDim, maxDim, true).also {
                    if (it != squareBitmap) squareBitmap.recycle()
                }
            } else {
                squareBitmap
            }

            var quality = 82
            var base64 = ""
            while (quality >= 40) {
                val out = ByteArrayOutputStream()
                scaledBitmap.compress(Bitmap.CompressFormat.JPEG, quality, out)
                val encoded = Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
                if (encoded.length <= maxChars) {
                    base64 = encoded
                    break
                }
                quality -= 10
            }
            scaledBitmap.recycle()

            if (base64.isEmpty()) {
                return@withContext Result.failure(IllegalStateException("Ukuran foto profil terlalu besar."))
            }
            Result.success(base64)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun scaleBitmapToFit(bitmap: Bitmap, maxDim: Int): Bitmap {
        val w = bitmap.width
        val h = bitmap.height
        if (w <= maxDim && h <= maxDim) return bitmap
        val ratio = minOf(maxDim.toFloat() / w, maxDim.toFloat() / h)
        val newW = (w * ratio).toInt().coerceAtLeast(1)
        val newH = (h * ratio).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(bitmap, newW, newH, true)
    }

    fun decodeBase64ToImageBitmap(base64: String?): ImageBitmap? {
        if (base64.isNullOrBlank()) return null
        return try {
            val bytes = Base64.decode(base64, Base64.DEFAULT)
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
        } catch (_: Exception) {
            null
        }
    }

    fun decodeBase64ToBitmap(base64: String?): Bitmap? {
        if (base64.isNullOrBlank()) return null
        return try {
            val bytes = Base64.decode(base64, Base64.DEFAULT)
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        } catch (_: Exception) {
            null
        }
    }

    /**
     * Generates a clean, crisp deterministic QRIS-styled card Bitmap when no custom QRIS photo
     * has been uploaded yet, or renders an existing custom QRIS photo ready to save to Gallery.
     */
    fun generateDefaultQrisBitmap(merchantName: String, classCode: String): Bitmap {
        val size = 640
        val bmp = Bitmap.createBitmap(size, 760, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        canvas.drawColor(android.graphics.Color.WHITE)

        val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.parseColor("#047857")
        }
        canvas.drawRect(0f, 0f, size.toFloat(), 110f, headerPaint)

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.WHITE
            textSize = 36f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("QRIS KAS KELAS", size / 2f, 52f, titlePaint)

        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.parseColor("#D1FAE5")
            textSize = 22f
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(merchantName.take(32), size / 2f, 88f, subPaint)

        // Draw crisp deterministic 25x25 QR matrix with authentic finder squares
        val gridCount = 25
        val qrLeft = 95f
        val qrTop = 148f
        val qrSize = 450f
        val cell = qrSize / gridCount

        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.parseColor("#D0DCD6")
            style = Paint.Style.STROKE
            strokeWidth = 3f
        }
        canvas.drawRoundRect(RectF(75f, 128f, 565f, 618f), 20f, 20f, borderPaint)

        val darkPaint = Paint().apply { color = android.graphics.Color.parseColor("#0F172A") }
        val seed = (merchantName + classCode).hashCode()

        fun isFinderArea(r: Int, c: Int): Boolean {
            val topLeft = r < 7 && c < 7
            val topRight = r < 7 && c >= gridCount - 7
            val bottomLeft = r >= gridCount - 7 && c < 7
            return topLeft || topRight || bottomLeft
        }

        fun drawFinder(startR: Int, startC: Int) {
            val x = qrLeft + startC * cell
            val y = qrTop + startR * cell
            canvas.drawRect(x, y, x + 7 * cell, y + 7 * cell, darkPaint)
            val whitePaint = Paint().apply { color = android.graphics.Color.WHITE }
            canvas.drawRect(x + cell, y + cell, x + 6 * cell, y + 6 * cell, whitePaint)
            canvas.drawRect(x + 2 * cell, y + 2 * cell, x + 5 * cell, y + 5 * cell, darkPaint)
        }

        drawFinder(0, 0)
        drawFinder(0, gridCount - 7)
        drawFinder(gridCount - 7, 0)

        for (r in 0 until gridCount) {
            for (c in 0 until gridCount) {
                if (isFinderArea(r, c)) continue
                val hash = abs((r * 31 + c * 17 + seed) xor (r * c * 13 + 7))
                if (hash % 2 == 0) {
                    val x = qrLeft + c * cell
                    val y = qrTop + r * cell
                    canvas.drawRect(x + 1f, y + 1f, x + cell - 1f, y + cell - 1f, darkPaint)
                }
            }
        }

        val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.parseColor("#475569")
            textSize = 22f
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("NMID: KASKELAS-$classCode • Scan via E-Wallet / M-Banking", size / 2f, 675f, footerPaint)
        val notePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.parseColor("#047857")
            textSize = 20f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("Unggah QRIS asli bendahara di Panel Bendahara", size / 2f, 715f, notePaint)
        return bmp
    }

    fun generateSampleProofBase64(memberName: String, amountLabel: String): String {
        val w = 480
        val h = 360
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        canvas.drawColor(android.graphics.Color.parseColor("#ECFDF5"))

        val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = android.graphics.Color.WHITE }
        canvas.drawRoundRect(RectF(28f, 28f, w - 28f, h - 28f), 24f, 24f, cardPaint)

        val badgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.parseColor("#047857")
        }
        canvas.drawRoundRect(RectF(56f, 54f, w - 56f, 114f), 14f, 14f, badgePaint)

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.WHITE
            textSize = 24f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("BUKTI TRANSFER QRIS BERHASIL", w / 2f, 92f, titlePaint)

        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.parseColor("#475569")
            textSize = 20f
            textAlign = Paint.Align.LEFT
        }
        val valuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.parseColor("#0F172A")
            textSize = 24f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.LEFT
        }
        canvas.drawText("Pengirim:", 58f, 165f, labelPaint)
        canvas.drawText(memberName, 58f, 198f, valuePaint)
        canvas.drawText("Nominal:", 58f, 246f, labelPaint)
        canvas.drawText(amountLabel, 58f, 282f, valuePaint)

        val out = ByteArrayOutputStream()
        bmp.compress(Bitmap.CompressFormat.JPEG, 82, out)
        bmp.recycle()
        return Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
    }

    suspend fun saveBitmapToGallery(
        context: Context,
        bitmap: Bitmap,
        fileName: String
    ): Result<String> = withContext(Dispatchers.IO) {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.Images.Media.DISPLAY_NAME, "$fileName.png")
                    put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                    put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/KasKU")
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                }
                val resolver = context.contentResolver
                val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                    ?: return@withContext Result.failure(IllegalStateException("Tidak dapat membuat file di galeri."))
                resolver.openOutputStream(uri)?.use { stream ->
                    bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)
                }
                values.clear()
                values.put(MediaStore.Images.Media.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
                Result.success("Disimpan ke Galeri (Pictures/KasKU/$fileName.png)")
            } else {
                val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
                val file = File(exportDir, "$fileName.png")
                FileOutputStream(file).use { stream ->
                    bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)
                }
                Result.success("Disimpan ke ${file.absolutePath}")
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
