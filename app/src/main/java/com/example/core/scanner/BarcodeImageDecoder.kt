package com.example.core.scanner

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.ImageDecoder
import android.graphics.Matrix
import android.graphics.Paint
import android.net.Uri
import android.os.Build
import com.google.mlkit.vision.barcode.BarcodeScannerOptions
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage
import com.google.zxing.BinaryBitmap
import com.google.zxing.DecodeHintType
import com.google.zxing.MultiFormatReader
import com.google.zxing.PlanarYUVLuminanceSource
import com.google.zxing.RGBLuminanceSource
import com.google.zxing.common.HybridBinarizer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlin.coroutines.resume

data class DecodedBarcodeHit(
    val rawValue: String,
    val formatId: Int,
    val formatName: String,
    val engineLabel: String
)

object BarcodeImageDecoder {

    private val mlKitScanner by lazy {
        val options = BarcodeScannerOptions.Builder()
            .setBarcodeFormats(Barcode.FORMAT_ALL_FORMATS)
            .enableAllPotentialBarcodes()
            .build()
        BarcodeScanning.getClient(options)
    }

    suspend fun decodeFromUri(context: Context, uri: Uri): DecodedBarcodeHit? = withContext(Dispatchers.IO) {
        val bitmap = loadScaledBitmap(context, uri) ?: return@withContext null
        try {
            decodeBitmapMultiPass(bitmap)
        } finally {
            bitmap.recycle()
        }
    }

    /**
     * Multi-pass precision pipeline engineered for tiny, blurry, faint, upside-down,
     * and inverted-polarity (white-on-black) barcodes.
     */
    suspend fun decodeBitmapMultiPass(source: Bitmap): DecodedBarcodeHit? = withContext(Dispatchers.Default) {
        val working = scaleForPrecision(source)

        try {
            // Pass 1: Original bitmap via ML Kit (handles 0, 90, 180, 270° naturally)
            runMlKitOnBitmap(working, "ML Kit")
                ?.let { return@withContext it }

            // Pass 2: Unsharp mask + high-contrast luminance enhancement for blurry / tiny barcodes
            val enhanced = sharpenAndBoostContrast(working)
            try {
                runMlKitOnBitmap(enhanced, "Sharp Boost + ML Kit")
                    ?.let { return@withContext it }

                // Pass 3: Polarity inversion for white-on-black / glossy negative stickers
                val inverted = invertBitmap(enhanced)
                try {
                    runMlKitOnBitmap(inverted, "Inverted + ML Kit")
                        ?.let { return@withContext it }

                    // Pass 4: ZXing TRY_HARDER engine across original, sharpened, inverted, and 90° rotated
                    decodeWithZxing(working, "ZXing Try-Harder")
                        ?.let { return@withContext it }
                    decodeWithZxing(enhanced, "ZXing Sharp Boost")
                        ?.let { return@withContext it }
                    decodeWithZxing(inverted, "ZXing Inverted")
                        ?.let { return@withContext it }

                    val rotated90 = rotateBitmap(enhanced, 90f)
                    try {
                        decodeWithZxing(rotated90, "ZXing 90° Sharp")
                            ?.let { return@withContext it }
                    } finally {
                        rotated90.recycle()
                    }
                } finally {
                    inverted.recycle()
                }
            } finally {
                enhanced.recycle()
            }
            null
        } finally {
            if (working !== source) {
                working.recycle()
            }
        }
    }

    private suspend fun runMlKitOnBitmap(bitmap: Bitmap, engineLabel: String): DecodedBarcodeHit? {
        val image = InputImage.fromBitmap(bitmap, 0)
        val barcodes = suspendCancellableCoroutine<List<Barcode>> { cont ->
            mlKitScanner.process(image)
                .addOnSuccessListener { list ->
                    if (cont.isActive) cont.resume(list)
                }
                .addOnFailureListener {
                    if (cont.isActive) cont.resume(emptyList())
                }
        }
        val best = barcodes.firstOrNull { !it.rawValue.isNullOrBlank() } ?: return null
        val raw = best.rawValue ?: return null
        return DecodedBarcodeHit(
            rawValue = raw,
            formatId = best.format,
            formatName = BarcodeValidator.formatDisplayName(best.format),
            engineLabel = engineLabel
        )
    }

    private fun decodeWithZxing(bitmap: Bitmap, engineLabel: String): DecodedBarcodeHit? {
        return runCatching {
            val width = bitmap.width
            val height = bitmap.height
            val pixels = IntArray(width * height)
            bitmap.getPixels(pixels, 0, width, 0, 0, width, height)

            val hints = mapOf(
                DecodeHintType.TRY_HARDER to true,
                DecodeHintType.ALSO_INVERTED to true,
                DecodeHintType.CHARACTER_SET to "UTF-8"
            )
            val reader = MultiFormatReader().apply { setHints(hints) }
            val source = RGBLuminanceSource(width, height, pixels)
            val binaryBitmap = BinaryBitmap(HybridBinarizer(source))
            val result = reader.decodeWithState(binaryBitmap)
            val (fmtId, fmtName) = BarcodeValidator.formatNameFromZxing(result.barcodeFormat)
            DecodedBarcodeHit(
                rawValue = result.text,
                formatId = fmtId,
                formatName = fmtName,
                engineLabel = engineLabel
            )
        }.getOrNull()
    }

    /**
     * Also supports fast YUV grayscale decoding directly from still frames if needed.
     */
    fun decodeYuvWithZxing(
        yuvData: ByteArray,
        width: Int,
        height: Int
    ): DecodedBarcodeHit? = runCatching {
        val hints = mapOf(
            DecodeHintType.TRY_HARDER to true,
            DecodeHintType.ALSO_INVERTED to true
        )
        val reader = MultiFormatReader().apply { setHints(hints) }
        val source = PlanarYUVLuminanceSource(yuvData, width, height, 0, 0, width, height, false)
        val result = reader.decodeWithState(BinaryBitmap(HybridBinarizer(source)))
        val (fmtId, fmtName) = BarcodeValidator.formatNameFromZxing(result.barcodeFormat)
        DecodedBarcodeHit(
            rawValue = result.text,
            formatId = fmtId,
            formatName = fmtName,
            engineLabel = "ZXing YUV"
        )
    }.getOrNull()

    private fun scaleForPrecision(source: Bitmap): Bitmap {
        val maxDim = maxOf(source.width, source.height)
        if (maxDim in 900..1600) return source
        val targetMax = 1400f
        val scale = targetMax / maxDim.toFloat().coerceAtLeast(1f)
        val w = (source.width * scale).toInt().coerceAtLeast(1)
        val h = (source.height * scale).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(source, w, h, true)
    }

    private fun sharpenAndBoostContrast(source: Bitmap): Bitmap {
        val w = source.width
        val h = source.height
        val gray = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(gray)
        val contrastMatrix = ColorMatrix().apply {
            setSaturation(0f)
            val c = 1.65f
            val t = (-0.5f * c + 0.5f) * 255f
            postConcat(
                ColorMatrix(
                    floatArrayOf(
                        c, 0f, 0f, 0f, t,
                        0f, c, 0f, 0f, t,
                        0f, 0f, c, 0f, t,
                        0f, 0f, 0f, 1f, 0f
                    )
                )
            )
        }
        val paint = Paint().apply {
            colorFilter = ColorMatrixColorFilter(contrastMatrix)
        }
        canvas.drawBitmap(source, 0f, 0f, paint)

        // Apply crisp 3x3 unsharp kernel [0,-1,0; -1,5,-1; 0,-1,0]
        val pixels = IntArray(w * h)
        val out = IntArray(w * h)
        gray.getPixels(pixels, 0, w, 0, 0, w, h)
        gray.recycle()

        for (y in 0 until h) {
            val rowOffset = y * w
            if (y == 0 || y == h - 1) {
                System.arraycopy(pixels, rowOffset, out, rowOffset, w)
                continue
            }
            out[rowOffset] = pixels[rowOffset]
            out[rowOffset + w - 1] = pixels[rowOffset + w - 1]
            for (x in 1 until w - 1) {
                val idx = rowOffset + x
                val c = pixels[idx] and 0xFF
                val top = pixels[idx - w] and 0xFF
                val bottom = pixels[idx + w] and 0xFF
                val left = pixels[idx - 1] and 0xFF
                val right = pixels[idx + 1] and 0xFF
                val sharp = (5 * c - top - bottom - left - right).coerceIn(0, 255)
                out[idx] = (0xFF shl 24) or (sharp shl 16) or (sharp shl 8) or sharp
            }
        }
        return Bitmap.createBitmap(out, w, h, Bitmap.Config.ARGB_8888)
    }

    private fun invertBitmap(source: Bitmap): Bitmap {
        val out = Bitmap.createBitmap(source.width, source.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val invertMatrix = ColorMatrix(
            floatArrayOf(
                -1f, 0f, 0f, 0f, 255f,
                0f, -1f, 0f, 0f, 255f,
                0f, 0f, -1f, 0f, 255f,
                0f, 0f, 0f, 1f, 0f
            )
        )
        val paint = Paint().apply { colorFilter = ColorMatrixColorFilter(invertMatrix) }
        canvas.drawBitmap(source, 0f, 0f, paint)
        return out
    }

    private fun rotateBitmap(source: Bitmap, degrees: Float): Bitmap {
        val m = Matrix().apply { postRotate(degrees) }
        return Bitmap.createBitmap(source, 0, 0, source.width, source.height, m, true)
    }

    private fun loadScaledBitmap(context: Context, uri: Uri): Bitmap? = runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val src = ImageDecoder.createSource(context.contentResolver, uri)
            ImageDecoder.decodeBitmap(src) { decoder, info, _ ->
                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                val maxSide = maxOf(info.size.width, info.size.height)
                if (maxSide > 1600) {
                    val ratio = 1600f / maxSide.toFloat()
                    decoder.setTargetSize(
                        (info.size.width * ratio).toInt().coerceAtLeast(1),
                        (info.size.height * ratio).toInt().coerceAtLeast(1)
                    )
                }
            }
        } else {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream)
            }
        }
    }.getOrNull()
}
