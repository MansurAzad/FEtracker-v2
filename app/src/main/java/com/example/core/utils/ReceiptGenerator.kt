package com.example.core.utils

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import androidx.core.content.FileProvider
import com.example.core.constants.brandById
import com.example.core.constants.partnerNameFor
import com.example.data.model.DailySale
import com.example.data.model.InstallmentSale
import com.example.data.model.ShopProfile
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import java.io.File
import java.io.FileOutputStream

data class ReceiptPayload(
    val receiptId: String,
    val title: String,
    val subtitle: String,
    val dateMillis: Long,
    val customerName: String,
    val customerPhone: String,
    val brandName: String,
    val model: String,
    val imei: String,
    val lines: List<Pair<String, String>>,
    val totalLabel: String,
    val totalValue: String,
    val footerNote: String
)

object ReceiptGenerator {

    fun fromDailySale(sale: DailySale, shopProfile: ShopProfile): ReceiptPayload {
        val brand = brandById(sale.brandId)
        val lines = buildList {
            add("পরিমাণ" to "${Fmt.qty(sale.quantity)} পিস")
            add("একক দাম" to Fmt.taka(sale.unitPrice))
            add("পেমেন্ট মাধ্যম" to sale.paymentMethod.ifBlank { "নগদ" })
            if (sale.note.isNotBlank()) add("নোট" to sale.note)
        }
        return ReceiptPayload(
            receiptId = sale.id,
            title = "বিক্রয় রসিদ (Cash / Card)",
            subtitle = shopProfile.shopName.ifBlank { "Firoza Enterprise" },
            dateMillis = sale.saleDateMillis,
            customerName = sale.customerName.ifBlank { "নগদ ক্রেতা" },
            customerPhone = sale.customerPhone,
            brandName = brand.name,
            model = sale.model,
            imei = sale.imei,
            lines = lines,
            totalLabel = "সর্বমোট পরিশোধিত",
            totalValue = Fmt.taka(sale.totalAmount),
            footerNote = "ধন্যবাদ! ওয়ারেন্টি ও সেবার জন্য এই রসিদ সংরক্ষণ করুন।"
        )
    }

    fun fromDailySaleBatch(sales: List<DailySale>, shopProfile: ShopProfile): ReceiptPayload {
        if (sales.size == 1) {
            return fromDailySale(sales.first(), shopProfile)
        }
        val first = sales.first()
        val totalQty = sales.sumOf { it.quantity }
        val totalAmount = sales.sumOf { it.totalAmount }
        val lines = buildList {
            sales.forEachIndexed { idx, s ->
                val bName = brandById(s.brandId).name.substringBefore(" ")
                val imeiTag = if (s.imei.isNotBlank()) " [${s.imei.takeLast(6)}]" else ""
                val left = "${idx + 1}. $bName ${s.model} x${s.quantity}$imeiTag".take(36)
                add(left to Fmt.taka(s.totalAmount))
            }
            add("মোট আইটেম ও পরিমাণ" to "${sales.size} পণ্য / $totalQty পিস")
            add("পেমেন্ট মাধ্যম" to first.paymentMethod.ifBlank { "নগদ" })
            if (first.note.isNotBlank()) add("নোট" to first.note.take(36))
        }
        val imeisSummary = sales.mapNotNull { it.imei.takeIf(String::isNotBlank) }
            .take(3)
            .joinToString(", ")
        return ReceiptPayload(
            receiptId = first.id,
            title = "মাল্টি-প্রোডাক্ট বিক্রয় রসিদ",
            subtitle = shopProfile.shopName.ifBlank { "Firoza Enterprise" },
            dateMillis = first.saleDateMillis,
            customerName = first.customerName.ifBlank { "নগদ ক্রেতা" },
            customerPhone = first.customerPhone,
            brandName = sales.map { brandById(it.brandId).name.substringBefore(" ") }.distinct().joinToString("/"),
            model = "${sales.size} টি প্রোডাক্ট ($totalQty পিস)",
            imei = imeisSummary,
            lines = lines,
            totalLabel = "সর্বমোট পরিশোধিত",
            totalValue = Fmt.taka(totalAmount),
            footerNote = "ধন্যবাদ! ওয়ারেন্টি ও সেবার জন্য এই রসিদ সংরক্ষণ করুন।"
        )
    }

    fun fromInstallmentSale(sale: InstallmentSale, shopProfile: ShopProfile): ReceiptPayload {
        val brand = brandById(sale.brandId)
        val partner = partnerNameFor(sale.partnerId, sale.customPartnerName)
        val lines = buildList {
            add("ফাইন্যান্স পার্টনার" to partner)
            add("কিস্তির মেয়াদ" to "${sale.tenureMonths} মাস")
            add("নগদ দাম" to Fmt.taka(sale.cashPrice))
            if (sale.emiPrice > 0.0 && sale.emiPrice != sale.cashPrice) {
                add("কিস্তি মূল্য" to Fmt.taka(sale.emiPrice))
            }
            add("ডাউন পেমেন্ট (${sale.downPaymentMethod})" to Fmt.taka(sale.downPayment))
            add("পার্টনার থেকে বাকি/পাওনা" to Fmt.taka(sale.partnerDue))
            add("সেটেলমেন্ট অবস্থা" to sale.status().labelBn)
            if (sale.partnerApplicationId.isNotBlank()) {
                add("আবেদন / লোন আইডি" to sale.partnerApplicationId)
            }
        }
        return ReceiptPayload(
            receiptId = sale.id,
            title = "কিস্তি বিক্রয় রসিদ (EMI)",
            subtitle = shopProfile.shopName.ifBlank { "Firoza Enterprise" },
            dateMillis = sale.saleDateMillis,
            customerName = sale.customerName.ifBlank { "ক্রেতা" },
            customerPhone = sale.customerPhone,
            brandName = brand.name,
            model = sale.model,
            imei = sale.imei,
            lines = lines,
            totalLabel = "মোট বিক্রি মূল্য",
            totalValue = Fmt.taka(sale.totalPrice),
            footerNote = "কিস্তি সংক্রান্ত তথ্যের জন্য পার্টনার ও দোকানের যোগাযোগ নম্বর সংরক্ষণ করুন।"
        )
    }

    fun renderBitmap(payload: ReceiptPayload, shopProfile: ShopProfile): Bitmap {
        val width = 920
        val lineHeight = 52
        val baseHeight = 820 + (payload.lines.size * lineHeight)
        val bitmap = Bitmap.createBitmap(width, baseHeight, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawColor(Color.WHITE)

        val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0F766E")
            style = Paint.Style.FILL
        }
        canvas.drawRoundRect(RectF(28f, 28f, width - 28f, 210f), 28f, 28f, headerPaint)

        val shopPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 42f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText(shopProfile.shopName.ifBlank { "Firoza Enterprise" }, 60f, 98f, shopPaint)

        val subHeaderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#E6F4F1")
            textSize = 26f
        }
        val ownerPhone = listOfNotNull(
            shopProfile.ownerName.takeIf { it.isNotBlank() },
            shopProfile.shopPhone.takeIf { it.isNotBlank() }
        ).joinToString(" • ")
        if (ownerPhone.isNotBlank()) {
            canvas.drawText(ownerPhone, 60f, 138f, subHeaderPaint)
        }
        canvas.drawText(payload.title, 60f, 182f, subHeaderPaint)

        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#64748B")
            textSize = 26f
        }
        val valuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0F172A")
            textSize = 27f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val rightValuePaint = Paint(valuePaint).apply {
            textAlign = Paint.Align.RIGHT
        }
        val dividerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#E2E8F0")
            strokeWidth = 2f
        }

        var y = 266f
        canvas.drawText("রসিদ নং: ${payload.receiptId.take(12).uppercase()}", 48f, y, labelPaint)
        canvas.drawText("তারিখ: ${Fmt.date(payload.dateMillis)}", width - 48f, y, Paint(labelPaint).apply {
            textAlign = Paint.Align.RIGHT
        })
        y += 38f
        canvas.drawText("ক্রেতা: ${payload.customerName}", 48f, y, valuePaint)
        if (payload.customerPhone.isNotBlank()) {
            canvas.drawText(payload.customerPhone, width - 48f, y, rightValuePaint)
        }
        y += 38f
        canvas.drawText("ডিভাইস: ${payload.brandName} • ${payload.model}", 48f, y, valuePaint)
        y += 34f
        if (payload.imei.isNotBlank()) {
            canvas.drawText("IMEI / সিরিয়াল: ${payload.imei}", 48f, y, labelPaint)
            y += 32f
        }
        canvas.drawLine(48f, y, width - 48f, y, dividerPaint)
        y += 46f

        payload.lines.forEach { (k, v) ->
            canvas.drawText(k, 48f, y, labelPaint)
            canvas.drawText(v, width - 48f, y, rightValuePaint)
            y += lineHeight
        }

        canvas.drawLine(48f, y - 10f, width - 48f, y - 10f, dividerPaint)
        y += 42f

        val totalBoxPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#E6F4F1")
            style = Paint.Style.FILL
        }
        canvas.drawRoundRect(RectF(40f, y - 38f, width - 40f, y + 36f), 18f, 18f, totalBoxPaint)
        val totalTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#115E59")
            textSize = 32f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText(payload.totalLabel, 64f, y + 8f, totalTextPaint)
        canvas.drawText(
            payload.totalValue,
            width - 64f,
            y + 8f,
            Paint(totalTextPaint).apply { textAlign = Paint.Align.RIGHT }
        )

        y += 84f

        // Render verification QR code via ZXing
        val qrContent = buildString {
            append("FIROZA|${payload.receiptId}|${payload.brandName}|${payload.model}")
            if (payload.imei.isNotBlank()) append("|IMEI:${payload.imei}")
            append("|${payload.totalValue}")
        }
        val qrBitmap = createQrBitmap(qrContent, 180)
        if (qrBitmap != null) {
            canvas.drawBitmap(qrBitmap, 48f, y, null)
            qrBitmap.recycle()
        }

        val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#475569")
            textSize = 23f
        }
        canvas.drawText("ভেরিফাইড ডিজিটাল রসিদ", 252f, y + 54f, valuePaint)
        canvas.drawText(payload.footerNote.take(54), 252f, y + 96f, footerPaint)
        if (payload.footerNote.length > 54) {
            canvas.drawText(payload.footerNote.drop(54), 252f, y + 130f, footerPaint)
        }

        return bitmap
    }

    private fun createQrBitmap(content: String, sizePx: Int): Bitmap? = runCatching {
        val hints = mapOf(EncodeHintType.MARGIN to 1)
        val matrix = QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, sizePx, sizePx, hints)
        val bmp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        for (x in 0 until sizePx) {
            for (y in 0 until sizePx) {
                bmp.setPixel(x, y, if (matrix[x, y]) Color.BLACK else Color.WHITE)
            }
        }
        bmp
    }.getOrNull()

    fun writeReceiptPng(
        context: Context,
        payload: ReceiptPayload,
        shopProfile: ShopProfile
    ): File {
        val bmp = renderBitmap(payload, shopProfile)
        val safeId = payload.receiptId.replace(Regex("[^A-Za-z0-9_-]"), "").take(20).ifBlank { "sale" }
        val file = File(context.cacheDir, "receipt_$safeId.png")
        FileOutputStream(file).use { out ->
            bmp.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
        bmp.recycle()
        return file
    }

    fun shareReceiptPng(context: Context, file: File, caption: String) {
        val authority = "${context.packageName}.fileprovider"
        val uri = FileProvider.getUriForFile(context, authority, file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_TEXT, caption)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(intent, "ডিজিটাল রসিদ শেয়ার করুন").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
    }
}
