package com.example.util

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import java.nio.charset.StandardCharsets

/**
 * Pure Kotlin ISO/IEC 18004 QR Code encoder (Byte mode, ECC Level M, Versions 1..12)
 * with zero third-party dependencies.
 */
object QrCodeGenerator {

    private data class VersionSpec(
        val version: Int,
        val totalDataCodewords: Int,
        val ecPerBlock: Int,
        val g1Blocks: Int,
        val g1Data: Int,
        val g2Blocks: Int,
        val g2Data: Int,
        val alignmentCenters: IntArray
    ) {
        val size: Int get() = 17 + version * 4
    }

    // ECC Level M specification table for Versions 1..12 (supports up to ~287 UTF-8 bytes)
    private val SPECS = listOf(
        VersionSpec(1, 16, 10, 1, 16, 0, 0, intArrayOf()),
        VersionSpec(2, 28, 16, 1, 28, 0, 0, intArrayOf(6, 18)),
        VersionSpec(3, 44, 26, 1, 44, 0, 0, intArrayOf(6, 22)),
        VersionSpec(4, 64, 18, 2, 32, 0, 0, intArrayOf(6, 26)),
        VersionSpec(5, 86, 24, 2, 43, 0, 0, intArrayOf(6, 30)),
        VersionSpec(6, 108, 16, 4, 27, 0, 0, intArrayOf(6, 34)),
        VersionSpec(7, 124, 18, 4, 31, 0, 0, intArrayOf(6, 22, 38)),
        VersionSpec(8, 154, 22, 2, 38, 2, 39, intArrayOf(6, 24, 42)),
        VersionSpec(9, 182, 22, 3, 36, 2, 37, intArrayOf(6, 26, 46)),
        VersionSpec(10, 216, 26, 4, 43, 1, 44, intArrayOf(6, 28, 50)),
        VersionSpec(11, 254, 30, 1, 50, 4, 51, intArrayOf(6, 30, 54)),
        VersionSpec(12, 290, 22, 6, 36, 2, 37, intArrayOf(6, 32, 58))
    )

    fun encodeMatrix(text: String): Array<BooleanArray> {
        val bytes = text.toByteArray(StandardCharsets.UTF_8)
        val spec = SPECS.firstOrNull { spec ->
            val countBits = if (spec.version <= 9) 8 else 16
            val headerBits = 4 + countBits
            val requiredBits = headerBits + bytes.size * 8
            requiredBits <= spec.totalDataCodewords * 8
        } ?: throw IllegalArgumentException("Teks terlalu panjang untuk kode QR (${bytes.size} byte)")

        val dataCodewords = buildDataCodewords(bytes, spec)
        val finalStream = buildInterleavedCodewords(dataCodewords, spec)

        var bestMask = 0
        var bestPenalty = Int.MAX_VALUE
        var bestMatrix: Array<BooleanArray>? = null

        for (mask in 0..7) {
            val (modules, isFunction) = buildBaseMatrix(spec)
            drawCodewords(modules, isFunction, finalStream)
            applyMask(modules, isFunction, mask)
            drawFormatBits(modules, mask)
            if (spec.version >= 7) {
                drawVersionBits(modules, spec.version)
            }
            val penalty = computePenalty(modules)
            if (penalty < bestPenalty) {
                bestPenalty = penalty
                bestMask = mask
                bestMatrix = modules
            }
        }
        return bestMatrix!!
    }

    fun generateBitmap(
        text: String,
        sizePx: Int = 512,
        darkColor: Int = Color.parseColor("#0B1324"),
        lightColor: Int = Color.WHITE,
        quietZoneModules: Int = 3
    ): Bitmap {
        val matrix = encodeMatrix(text)
        val modules = matrix.size
        val totalModules = modules + quietZoneModules * 2
        val bmp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        canvas.drawColor(lightColor)
        val paint = Paint().apply {
            color = darkColor
            style = Paint.Style.FILL
            isAntiAlias = false
        }
        val cell = sizePx.toFloat() / totalModules.toFloat()
        for (y in 0 until modules) {
            for (x in 0 until modules) {
                if (matrix[y][x]) {
                    val left = (x + quietZoneModules) * cell
                    val top = (y + quietZoneModules) * cell
                    val right = (x + quietZoneModules + 1) * cell
                    val bottom = (y + quietZoneModules + 1) * cell
                    canvas.drawRect(left, top, right, bottom, paint)
                }
            }
        }
        return bmp
    }

    private fun buildDataCodewords(bytes: ByteArray, spec: VersionSpec): IntArray {
        val bitCap = spec.totalDataCodewords * 8
        val bits = ArrayList<Int>(bitCap)
        fun appendBits(value: Int, length: Int) {
            for (i in (length - 1) downTo 0) {
                bits.add((value ushr i) and 1)
            }
        }
        // Byte mode: 0100
        appendBits(0b0100, 4)
        val countBits = if (spec.version <= 9) 8 else 16
        appendBits(bytes.size, countBits)
        for (b in bytes) {
            appendBits(b.toInt() and 0xFF, 8)
        }
        // Terminator up to 4 bits
        val termLen = minOf(4, bitCap - bits.size)
        appendBits(0, termLen)
        // Byte alignment
        while (bits.size % 8 != 0) {
            bits.add(0)
        }
        // Pad codewords alternating 0xEC, 0x11
        var padByte = 0xEC
        while (bits.size < bitCap) {
            appendBits(padByte, 8)
            padByte = if (padByte == 0xEC) 0x11 else 0xEC
        }

        val out = IntArray(spec.totalDataCodewords)
        for (i in out.indices) {
            var v = 0
            for (b in 0 until 8) {
                v = (v shl 1) or bits[i * 8 + b]
            }
            out[i] = v
        }
        return out
    }

    private fun buildInterleavedCodewords(data: IntArray, spec: VersionSpec): IntArray {
        val totalBlocks = spec.g1Blocks + spec.g2Blocks
        val dataBlocks = ArrayList<IntArray>(totalBlocks)
        val eccBlocks = ArrayList<IntArray>(totalBlocks)
        val genPoly = reedSolomonGenerator(spec.ecPerBlock)

        var offset = 0
        for (b in 0 until totalBlocks) {
            val len = if (b < spec.g1Blocks) spec.g1Data else spec.g2Data
            val block = data.copyOfRange(offset, offset + len)
            offset += len
            dataBlocks.add(block)
            eccBlocks.add(computeReedSolomon(block, genPoly, spec.ecPerBlock))
        }

        val maxDataLen = maxOf(spec.g1Data, spec.g2Data)
        val out = ArrayList<Int>(spec.totalDataCodewords + totalBlocks * spec.ecPerBlock)
        for (i in 0 until maxDataLen) {
            for (block in dataBlocks) {
                if (i < block.size) out.add(block[i])
            }
        }
        for (i in 0 until spec.ecPerBlock) {
            for (ecc in eccBlocks) {
                out.add(ecc[i])
            }
        }
        return out.toIntArray()
    }

    private fun reedSolomonGenerator(degree: Int): IntArray {
        var poly = IntArray(degree)
        poly[degree - 1] = 1
        var root = 1
        for (i in 0 until degree) {
            for (j in poly.indices) {
                poly[j] = gfMul(poly[j], root)
                if (j + 1 < poly.size) {
                    poly[j] = poly[j] xor poly[j + 1]
                }
            }
            root = gfMul(root, 0x02)
        }
        return poly
    }

    private fun computeReedSolomon(data: IntArray, genPoly: IntArray, ecLen: Int): IntArray {
        val rem = IntArray(ecLen)
        for (b in data) {
            val factor = b xor rem[0]
            System.arraycopy(rem, 1, rem, 0, ecLen - 1)
            rem[ecLen - 1] = 0
            for (i in 0 until ecLen) {
                rem[i] = rem[i] xor gfMul(genPoly[i], factor)
            }
        }
        return rem
    }

    private fun gfMul(x: Int, y: Int): Int {
        var z = 0
        var a = x
        var b = y
        for (bit in 7 downTo 0) {
            z = (z shl 1) xor ((z ushr 7) * 0x11D)
            if (((b ushr bit) and 1) != 0) {
                z = z xor a
            }
        }
        return z and 0xFF
    }

    private fun buildBaseMatrix(spec: VersionSpec): Pair<Array<BooleanArray>, Array<BooleanArray>> {
        val n = spec.size
        val modules = Array(n) { BooleanArray(n) }
        val isFunc = Array(n) { BooleanArray(n) }

        fun setFunc(x: Int, y: Int, black: Boolean) {
            if (x in 0 until n && y in 0 until n) {
                modules[y][x] = black
                isFunc[y][x] = true
            }
        }

        // Timing patterns
        for (i in 0 until n) {
            setFunc(6, i, i % 2 == 0)
            setFunc(i, 6, i % 2 == 0)
        }

        // Finder patterns + separators
        fun drawFinder(cx: Int, cy: Int) {
            for (dy in -4..4) {
                for (dx in -4..4) {
                    val dist = maxOf(kotlin.math.abs(dx), kotlin.math.abs(dy))
                    setFunc(cx + dx, cy + dy, dist != 2 && dist != 4)
                }
            }
        }
        drawFinder(3, 3)
        drawFinder(n - 4, 3)
        drawFinder(3, n - 4)

        // Alignment patterns
        val centers = spec.alignmentCenters
        for (cy in centers) {
            for (cx in centers) {
                val nearTopLeft = cx <= 8 && cy <= 8
                val nearTopRight = cx >= n - 9 && cy <= 8
                val nearBottomLeft = cx <= 8 && cy >= n - 9
                if (nearTopLeft || nearTopRight || nearBottomLeft) continue
                for (dy in -2..2) {
                    for (dx in -2..2) {
                        val dist = maxOf(kotlin.math.abs(dx), kotlin.math.abs(dy))
                        setFunc(cx + dx, cy + dy, dist != 1)
                    }
                }
            }
        }

        // Dark module
        setFunc(8, n - 8, true)

        // Reserve format info areas
        for (i in 0..8) {
            if (i != 6) {
                setFunc(8, i, false)
                setFunc(i, 8, false)
            }
        }
        for (i in 0..7) {
            setFunc(n - 1 - i, 8, false)
            setFunc(8, n - 1 - i, false)
        }

        // Reserve version info areas (v >= 7)
        if (spec.version >= 7) {
            for (i in 0 until 6) {
                for (j in 0 until 3) {
                    setFunc(n - 11 + j, i, false)
                    setFunc(i, n - 11 + j, false)
                }
            }
        }
        return modules to isFunc
    }

    private fun drawCodewords(
        modules: Array<BooleanArray>,
        isFunc: Array<BooleanArray>,
        codewords: IntArray
    ) {
        val n = modules.size
        var bitIdx = 0
        val totalBits = codewords.size * 8
        var right = n - 1
        while (right >= 1) {
            if (right == 6) right = 5
            for (vert in 0 until n) {
                val upward = ((right + 1) and 2) == 0
                val y = if (upward) n - 1 - vert else vert
                for (j in 0 until 2) {
                    val x = right - j
                    if (!isFunc[y][x]) {
                        val bit = if (bitIdx < totalBits) {
                            ((codewords[bitIdx ushr 3] ushr (7 - (bitIdx and 7))) and 1) != 0
                        } else {
                            false
                        }
                        modules[y][x] = bit
                        bitIdx++
                    }
                }
            }
            right -= 2
        }
    }

    private fun applyMask(modules: Array<BooleanArray>, isFunc: Array<BooleanArray>, mask: Int) {
        val n = modules.size
        for (y in 0 until n) {
            for (x in 0 until n) {
                if (isFunc[y][x]) continue
                val invert = when (mask) {
                    0 -> (x + y) % 2 == 0
                    1 -> y % 2 == 0
                    2 -> x % 3 == 0
                    3 -> (x + y) % 3 == 0
                    4 -> ((x / 3) + (y / 2)) % 2 == 0
                    5 -> (x * y) % 2 + (x * y) % 3 == 0
                    6 -> ((x * y) % 2 + (x * y) % 3) % 2 == 0
                    7 -> ((x + y) % 2 + (x * y) % 3) % 2 == 0
                    else -> false
                }
                if (invert) {
                    modules[y][x] = !modules[y][x]
                }
            }
        }
    }

    private fun drawFormatBits(modules: Array<BooleanArray>, mask: Int) {
        val n = modules.size
        // ECC Level M = 0b00
        val data = (0b00 shl 3) or mask
        var rem = data
        repeat(10) {
            rem = (rem shl 1) xor ((rem ushr 9) * 0x537)
        }
        val bits = ((data shl 10) or rem) xor 0x5412

        // First copy: around top-left finder
        for (i in 0..5) modules[8][i] = ((bits ushr i) and 1) != 0
        modules[8][7] = ((bits ushr 6) and 1) != 0
        modules[8][8] = ((bits ushr 7) and 1) != 0
        modules[7][8] = ((bits ushr 8) and 1) != 0
        for (i in 9..14) modules[14 - i][8] = ((bits ushr i) and 1) != 0

        // Second copy: bottom-left & top-right
        for (i in 0..7) modules[n - 1 - i][8] = ((bits ushr i) and 1) != 0
        for (i in 8..14) modules[8][n - 15 + i] = ((bits ushr i) and 1) != 0
        modules[8][n - 8] = true
    }

    private fun drawVersionBits(modules: Array<BooleanArray>, version: Int) {
        val n = modules.size
        var rem = version
        repeat(12) {
            rem = (rem shl 1) xor ((rem ushr 11) * 0x1F25)
        }
        val bits = (version shl 12) or rem
        for (i in 0 until 18) {
            val bit = ((bits ushr i) and 1) != 0
            val a = n - 11 + (i % 3)
            val b = i / 3
            modules[b][a] = bit
            modules[a][b] = bit
        }
    }

    private fun computePenalty(modules: Array<BooleanArray>): Int {
        val n = modules.size
        var penalty = 0

        // Rule 1: 5+ consecutive same-color modules in rows/cols
        for (y in 0 until n) {
            var runColor = modules[y][0]
            var runLen = 1
            for (x in 1 until n) {
                if (modules[y][x] == runColor) {
                    runLen++
                } else {
                    if (runLen >= 5) penalty += 3 + (runLen - 5)
                    runColor = modules[y][x]
                    runLen = 1
                }
            }
            if (runLen >= 5) penalty += 3 + (runLen - 5)
        }
        for (x in 0 until n) {
            var runColor = modules[0][x]
            var runLen = 1
            for (y in 1 until n) {
                if (modules[y][x] == runColor) {
                    runLen++
                } else {
                    if (runLen >= 5) penalty += 3 + (runLen - 5)
                    runColor = modules[y][x]
                    runLen = 1
                }
            }
            if (runLen >= 5) penalty += 3 + (runLen - 5)
        }

        // Rule 2: 2x2 blocks of same color
        for (y in 0 until n - 1) {
            for (x in 0 until n - 1) {
                val c = modules[y][x]
                if (c == modules[y][x + 1] && c == modules[y + 1][x] && c == modules[y + 1][x + 1]) {
                    penalty += 3
                }
            }
        }

        // Rule 4: dark ratio balance
        var darkCount = 0
        for (y in 0 until n) {
            for (x in 0 until n) {
                if (modules[y][x]) darkCount++
            }
        }
        val total = n * n
        val k = kotlin.math.abs(darkCount * 20 - total * 10) / total
        penalty += k * 10

        return penalty
    }
}
