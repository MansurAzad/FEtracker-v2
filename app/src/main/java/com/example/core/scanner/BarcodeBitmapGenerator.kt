package com.example.core.scanner

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import com.example.data.backup.BackupService
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.MultiFormatWriter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

enum class GeneratorBarcodeType(val labelBn: String, val zxingFormat: BarcodeFormat) {
    CODE_128("Code 128 (IMEI / সিরিয়াল)", BarcodeFormat.CODE_128),
    QR_CODE("QR কোড (লিংক / তথ্য)", BarcodeFormat.QR_CODE),
    EAN_13("EAN-13 (১৩ ডিজিট প্রোডাক্ট)", BarcodeFormat.EAN_13)
}

object BarcodeBitmapGenerator {

    fun generate(
        content: String,
        type: GeneratorBarcodeType
    ): Result<Bitmap> = runCatching {
        val trimmed = content.trim()
        require(trimmed.isNotEmpty()) { "বারকোডের জন্য টেক্সট বা নম্বর লিখুন" }
        if (type == GeneratorBarcodeType.EAN_13) {
            require(trimmed.length in 12..13 && trimmed.all(Char::isDigit)) {
                "EAN-13-এর জন্য ১২ বা ১৩ ডিজিটের সংখ্যা দিন"
            }
        }
        val payload = if (type == GeneratorBarcodeType.EAN_13 && trimmed.length == 12) {
            trimmed + BarcodeValidator.expectedGs1CheckDigit(trimmed)
        } else {
            trimmed
        }

        val width = if (type == GeneratorBarcodeType.QR_CODE) 640 else 960
        val height = if (type == GeneratorBarcodeType.QR_CODE) 640 else 320
        val hints = mapOf(
            EncodeHintType.MARGIN to 2,
            EncodeHintType.CHARACTER_SET to "UTF-8"
        )
        val bitMatrix = MultiFormatWriter().encode(payload, type.zxingFormat, width, height, hints)
        val pixels = IntArray(width * height)
        for (y in 0 until height) {
            val offset = y * width
            for (x in 0 until width) {
                pixels[offset + x] = if (bitMatrix[x, y]) Color.BLACK else Color.WHITE
            }
        }
        Bitmap.createBitmap(pixels, width, height, Bitmap.Config.ARGB_8888)
    }

    suspend fun shareBarcodeImage(
        context: Context,
        bitmap: Bitmap,
        label: String
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val dir = File(context.filesDir, "backups").apply { if (!exists()) mkdirs() }
            val file = File(dir, "firoza_barcode_${System.currentTimeMillis()}.png")
            FileOutputStream(file).use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            }
            BackupService.shareFile(
                context = context,
                file = file,
                mimeType = "image/png",
                text = label
            )
        }
    }
}
