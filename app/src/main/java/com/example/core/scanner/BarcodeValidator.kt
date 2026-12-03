package com.example.core.scanner

import com.example.core.constants.brandById
import com.example.core.utils.Fmt
import com.example.data.model.DailySale
import com.example.data.model.ImeiConflictFinder
import com.example.data.model.InstallmentSale
import com.example.data.model.StockItem
import com.example.data.model.StockStatus
import com.google.mlkit.vision.barcode.common.Barcode

enum class ScannerContext(val id: String, val labelBn: String) {
    GENERAL("GENERAL", "সাধারণ যাচাই"),
    FOR_STOCK("FOR_STOCK", "স্টক যোগ"),
    FOR_SALE("FOR_SALE", "বিক্রি / কার্ট");

    companion object {
        fun fromId(id: String?): ScannerContext =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: GENERAL
    }
}

enum class ScanSignalStatus(val labelBn: String) {
    VALID("সঠিক ও যাচাইকৃত"),
    WARNING("সতর্কতা / ডুপ্লিকেট"),
    INVALID("অবৈধ / ত্রুটিপূর্ণ")
}

enum class ScannerMode(val id: String, val labelBn: String) {
    ALL_360("ALL", "সব ৩৬০°"),
    IMEI_ONLY("IMEI", "শুধু IMEI"),
    PRODUCT_1D("PRODUCT", "প্রোডাক্ট ১ডি"),
    QR_2D("QR", "QR / ২ডি");

    companion object {
        fun fromId(id: String?): ScannerMode =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: ALL_360
    }
}

enum class BarcodeSemanticType(val labelBn: String) {
    IMEI("IMEI নম্বর"),
    PRODUCT("প্রোডাক্ট বারকোড"),
    SERIAL("সিরিয়াল / কোড"),
    URL("ওয়েব লিংক"),
    PHONE("ফোন নম্বর"),
    WIFI("Wi-Fi তথ্য"),
    TEXT("সাধারণ টেক্সট")
}

data class DuplicateSaleMatch(
    val sourceLabel: String,
    val title: String,
    val saleId: String,
    val isInstallment: Boolean
)

data class BarcodeValidationResult(
    val rawValue: String,
    val normalizedValue: String,
    val formatId: Int,
    val formatName: String,
    val semanticType: BarcodeSemanticType,
    val signal: ScanSignalStatus,
    val headlineBn: String,
    val detailBn: String,
    val checkDigitInfo: String? = null,
    val duplicateMatch: DuplicateSaleMatch? = null,
    val matchedInStockItem: StockItem? = null,
    val alreadyInQueue: Boolean = false,
    val scannedAtMillis: Long = System.currentTimeMillis()
)

object BarcodeValidator {

    fun formatDisplayName(format: Int): String = when (format) {
        Barcode.FORMAT_CODE_128 -> "Code 128"
        Barcode.FORMAT_CODE_39 -> "Code 39"
        Barcode.FORMAT_CODE_93 -> "Code 93"
        Barcode.FORMAT_CODABAR -> "Codabar"
        Barcode.FORMAT_EAN_13 -> "EAN-13"
        Barcode.FORMAT_EAN_8 -> "EAN-8"
        Barcode.FORMAT_ITF -> "ITF"
        Barcode.FORMAT_UPC_A -> "UPC-A"
        Barcode.FORMAT_UPC_E -> "UPC-E"
        Barcode.FORMAT_QR_CODE -> "QR Code"
        Barcode.FORMAT_DATA_MATRIX -> "Data Matrix"
        Barcode.FORMAT_PDF417 -> "PDF417"
        Barcode.FORMAT_AZTEC -> "Aztec"
        else -> "Barcode"
    }

    fun formatNameFromZxing(format: com.google.zxing.BarcodeFormat): Pair<Int, String> = when (format) {
        com.google.zxing.BarcodeFormat.CODE_128 -> Barcode.FORMAT_CODE_128 to "Code 128"
        com.google.zxing.BarcodeFormat.CODE_39 -> Barcode.FORMAT_CODE_39 to "Code 39"
        com.google.zxing.BarcodeFormat.CODE_93 -> Barcode.FORMAT_CODE_93 to "Code 93"
        com.google.zxing.BarcodeFormat.CODABAR -> Barcode.FORMAT_CODABAR to "Codabar"
        com.google.zxing.BarcodeFormat.EAN_13 -> Barcode.FORMAT_EAN_13 to "EAN-13"
        com.google.zxing.BarcodeFormat.EAN_8 -> Barcode.FORMAT_EAN_8 to "EAN-8"
        com.google.zxing.BarcodeFormat.ITF -> Barcode.FORMAT_ITF to "ITF"
        com.google.zxing.BarcodeFormat.UPC_A -> Barcode.FORMAT_UPC_A to "UPC-A"
        com.google.zxing.BarcodeFormat.UPC_E -> Barcode.FORMAT_UPC_E to "UPC-E"
        com.google.zxing.BarcodeFormat.QR_CODE -> Barcode.FORMAT_QR_CODE to "QR Code"
        com.google.zxing.BarcodeFormat.DATA_MATRIX -> Barcode.FORMAT_DATA_MATRIX to "Data Matrix"
        com.google.zxing.BarcodeFormat.PDF_417 -> Barcode.FORMAT_PDF417 to "PDF417"
        com.google.zxing.BarcodeFormat.AZTEC -> Barcode.FORMAT_AZTEC to "Aztec"
        else -> Barcode.FORMAT_UNKNOWN to format.name
    }

    fun is2DFormat(format: Int): Boolean = format in setOf(
        Barcode.FORMAT_QR_CODE,
        Barcode.FORMAT_DATA_MATRIX,
        Barcode.FORMAT_PDF417,
        Barcode.FORMAT_AZTEC
    )

    fun isProduct1DFormat(format: Int): Boolean = format in setOf(
        Barcode.FORMAT_EAN_13,
        Barcode.FORMAT_EAN_8,
        Barcode.FORMAT_UPC_A,
        Barcode.FORMAT_UPC_E
    )

    fun expectedLuhnCheckDigit(first14Digits: String): Int {
        var sum = 0
        for (i in 0 until first14Digits.length) {
            val d = first14Digits[i] - '0'
            if (i % 2 == 1) {
                val doubled = d * 2
                sum += if (doubled > 9) doubled - 9 else doubled
            } else {
                sum += d
            }
        }
        return (10 - (sum % 10)) % 10
    }

    fun isValidLuhn(digits: String): Boolean {
        if (digits.length < 2 || !digits.all { it.isDigit() }) return false
        var sum = 0
        var doubleNext = false
        for (i in digits.length - 1 downTo 0) {
            var d = digits[i] - '0'
            if (doubleNext) {
                d *= 2
                if (d > 9) d -= 9
            }
            sum += d
            doubleNext = !doubleNext
        }
        return sum % 10 == 0
    }

    fun expectedGs1CheckDigit(payloadWithoutCheck: String): Int {
        var sum = 0
        var weight = 3
        for (i in payloadWithoutCheck.length - 1 downTo 0) {
            val d = payloadWithoutCheck[i] - '0'
            sum += d * weight
            weight = if (weight == 3) 1 else 3
        }
        return (10 - (sum % 10)) % 10
    }

    fun isValidGs1CheckDigit(digits: String): Boolean {
        if (digits.length !in setOf(8, 12, 13, 14) || !digits.all { it.isDigit() }) return false
        val body = digits.dropLast(1)
        val actual = digits.last() - '0'
        return expectedGs1CheckDigit(body) == actual
    }

    fun expandUpcEToUpcA(upcE: String): String? {
        if (upcE.length != 8 || !upcE.all { it.isDigit() }) return null
        val ns = upcE[0]
        if (ns != '0' && ns != '1') return null
        val d1 = upcE[1]
        val d2 = upcE[2]
        val d3 = upcE[3]
        val d4 = upcE[4]
        val d5 = upcE[5]
        val d6 = upcE[6]
        val check = upcE[7]
        val body = when (d6) {
            '0', '1', '2' -> "${ns}${d1}${d2}${d6}0000${d3}${d4}${d5}"
            '3' -> "${ns}${d1}${d2}${d3}00000${d4}${d5}"
            '4' -> "${ns}${d1}${d2}${d3}${d4}00000${d5}"
            else -> "${ns}${d1}${d2}${d3}${d4}${d5}0000${d6}"
        }
        return body + check
    }

    fun extractImeiDigits(raw: String): String? {
        val cleaned = raw.trim()
        if (cleaned.all { it.isDigit() } && cleaned.length in 14..16) {
            return cleaned
        }
        val imeiRegex = Regex("(?:IMEI\\d?[:=\\s]*)?(\\d{15})")
        return imeiRegex.find(cleaned)?.groupValues?.getOrNull(1)
    }

    fun validate(
        rawValue: String,
        formatId: Int = Barcode.FORMAT_UNKNOWN,
        mode: ScannerMode = ScannerMode.ALL_360,
        dailySales: List<DailySale> = emptyList(),
        installmentSales: List<InstallmentSale> = emptyList(),
        explicitFormatName: String? = null,
        stockItems: List<StockItem> = emptyList(),
        queuedCodes: Set<String> = emptySet(),
        scannerContext: ScannerContext = ScannerContext.GENERAL
    ): BarcodeValidationResult {
        val trimmed = rawValue.trim()
        val formatName = explicitFormatName ?: formatDisplayName(formatId)

        if (trimmed.isEmpty()) {
            return BarcodeValidationResult(
                rawValue = rawValue,
                normalizedValue = "",
                formatId = formatId,
                formatName = formatName,
                semanticType = BarcodeSemanticType.TEXT,
                signal = ScanSignalStatus.INVALID,
                headlineBn = "খালি বা অস্পষ্ট বারকোড",
                detailBn = "বারকোড থেকে কোনো বৈধ অক্ষর পাওয়া যায়নি।"
            )
        }

        if (trimmed.any { it.code < 32 && it != '\n' && it != '\r' && it != '\t' }) {
            return BarcodeValidationResult(
                rawValue = rawValue,
                normalizedValue = trimmed,
                formatId = formatId,
                formatName = formatName,
                semanticType = BarcodeSemanticType.TEXT,
                signal = ScanSignalStatus.INVALID,
                headlineBn = "অবৈধ / নষ্ট বারকোড ডেটা",
                detailBn = "স্ক্যান করা কোডে অপাঠ্য ক্যারেক্টার পাওয়া গেছে। আবার ফোকাস করে স্ক্যান করুন।"
            )
        }

        val extractedImei = extractImeiDigits(trimmed)
        val semanticType = when {
            extractedImei != null -> BarcodeSemanticType.IMEI
            isProduct1DFormat(formatId) -> BarcodeSemanticType.PRODUCT
            trimmed.startsWith("http://", ignoreCase = true) ||
                trimmed.startsWith("https://", ignoreCase = true) -> BarcodeSemanticType.URL
            trimmed.startsWith("tel:", ignoreCase = true) ||
                Regex("^\\+?\\d{10,14}$").matches(trimmed) -> BarcodeSemanticType.PHONE
            trimmed.startsWith("WIFI:", ignoreCase = true) -> BarcodeSemanticType.WIFI
            is2DFormat(formatId) -> BarcodeSemanticType.TEXT
            else -> BarcodeSemanticType.SERIAL
        }

        val normalized = when {
            semanticType == BarcodeSemanticType.IMEI && extractedImei != null -> extractedImei
            else -> trimmed
        }

        // Check duplicate in existing shop records & queue
        val duplicateMatch = findDuplicateSale(normalized, dailySales, installmentSales)
        val stockMatchAny = if (normalized.length >= 5) {
            stockItems.firstOrNull { it.imei.trim().equals(normalized, ignoreCase = true) }
        } else null
        val matchedInStock = stockMatchAny?.takeIf { it.status == StockStatus.inStock }
        val isQueuedAlready = queuedCodes.any { it.trim().equals(normalized, ignoreCase = true) }

        // Enforce active scanner mode filter
        when (mode) {
            ScannerMode.IMEI_ONLY -> {
                if (semanticType != BarcodeSemanticType.IMEI || extractedImei == null) {
                    return BarcodeValidationResult(
                        rawValue = rawValue,
                        normalizedValue = normalized,
                        formatId = formatId,
                        formatName = formatName,
                        semanticType = semanticType,
                        signal = ScanSignalStatus.INVALID,
                        headlineBn = "এটি IMEI বারকোড নয়",
                        detailBn = "IMEI মোডে ১৫ ডিজিটের IMEI প্রত্যাশিত, কিন্তু $formatName (${trimmed.take(22)}) পাওয়া গেছে।",
                        duplicateMatch = duplicateMatch
                    )
                }
            }
            ScannerMode.PRODUCT_1D -> {
                if (!isProduct1DFormat(formatId) && !(trimmed.all { it.isDigit() } && trimmed.length in setOf(8, 12, 13))) {
                    return BarcodeValidationResult(
                        rawValue = rawValue,
                        normalizedValue = normalized,
                        formatId = formatId,
                        formatName = formatName,
                        semanticType = semanticType,
                        signal = ScanSignalStatus.INVALID,
                        headlineBn = "প্রোডাক্ট বারকোড নয়",
                        detailBn = "প্রোডাক্ট মোডে EAN-13 / EAN-8 / UPC প্রত্যাশিত, পাওয়া গেছে $formatName।",
                        duplicateMatch = duplicateMatch
                    )
                }
            }
            ScannerMode.QR_2D -> {
                if (formatId != Barcode.FORMAT_UNKNOWN && !is2DFormat(formatId)) {
                    return BarcodeValidationResult(
                        rawValue = rawValue,
                        normalizedValue = normalized,
                        formatId = formatId,
                        formatName = formatName,
                        semanticType = semanticType,
                        signal = ScanSignalStatus.INVALID,
                        headlineBn = "২ডি / QR কোড নয়",
                        detailBn = "QR মোডে ২ডি কোড প্রত্যাশিত, কিন্তু ১ডি $formatName পাওয়া গেছে।",
                        duplicateMatch = duplicateMatch
                    )
                }
            }
            ScannerMode.ALL_360 -> Unit
        }

        // 1. IMEI Verification
        if (semanticType == BarcodeSemanticType.IMEI && extractedImei != null) {
            if (extractedImei.toSet().size == 1) {
                return BarcodeValidationResult(
                    rawValue = rawValue,
                    normalizedValue = extractedImei,
                    formatId = formatId,
                    formatName = formatName,
                    semanticType = BarcodeSemanticType.IMEI,
                    signal = ScanSignalStatus.INVALID,
                    headlineBn = "ভুয়া / ডামি IMEI নম্বর",
                    detailBn = "সব সংখ্যা একই ($extractedImei) — এটি বৈধ ডিভাইস IMEI হতে পারে না।",
                    checkDigitInfo = "Dummy Pattern Detected",
                    duplicateMatch = duplicateMatch
                )
            }
            if (extractedImei.length == 14) {
                val expected = expectedLuhnCheckDigit(extractedImei)
                return BarcodeValidationResult(
                    rawValue = rawValue,
                    normalizedValue = extractedImei,
                    formatId = formatId,
                    formatName = formatName,
                    semanticType = BarcodeSemanticType.IMEI,
                    signal = ScanSignalStatus.WARNING,
                    headlineBn = "১৪ ডিজিটের অসম্পূর্ণ IMEI",
                    detailBn = "পূর্ণ ১৫ ডিজিটের IMEI হতে শেষ অঙ্ক '$expected' হওয়া উচিত: $extractedImei$expected",
                    checkDigitInfo = "সম্ভাব্য ১৫তম অঙ্ক: $expected",
                    duplicateMatch = duplicateMatch
                )
            }
            if (extractedImei.length == 16) {
                return BarcodeValidationResult(
                    rawValue = rawValue,
                    normalizedValue = extractedImei,
                    formatId = formatId,
                    formatName = formatName,
                    semanticType = BarcodeSemanticType.IMEI,
                    signal = ScanSignalStatus.WARNING,
                    headlineBn = "১৬ ডিজিট IMEISV কোড",
                    detailBn = "প্রথম ১৪ ডিজিট TAC+SNR ও শেষ ২ ডিজিট সফটওয়্যার ভার্সন (IMEISV)।",
                    checkDigitInfo = "IMEISV-16",
                    duplicateMatch = duplicateMatch
                )
            }
            val luhnValid = isValidLuhn(extractedImei)
            if (!luhnValid) {
                val expected = expectedLuhnCheckDigit(extractedImei.take(14))
                val actual = extractedImei.last() - '0'
                return BarcodeValidationResult(
                    rawValue = rawValue,
                    normalizedValue = extractedImei,
                    formatId = formatId,
                    formatName = formatName,
                    semanticType = BarcodeSemanticType.IMEI,
                    signal = ScanSignalStatus.INVALID,
                    headlineBn = "অবৈধ IMEI (চেক ডিজিট ভুল!)",
                    detailBn = "Luhn ভ্যালিডেশন ব্যর্থ: শেষ ডিজিট '$actual', কিন্তু সঠিক ডিজিট '$expected' হওয়া উচিত।",
                    checkDigitInfo = "Luhn ✕ (পাওয়া $actual, উচিত $expected)",
                    duplicateMatch = duplicateMatch
                )
            }

            if (isQueuedAlready) {
                return BarcodeValidationResult(
                    rawValue = rawValue,
                    normalizedValue = extractedImei,
                    formatId = formatId,
                    formatName = formatName,
                    semanticType = BarcodeSemanticType.IMEI,
                    signal = ScanSignalStatus.WARNING,
                    headlineBn = "তালিকায় আগেই যুক্ত আছে!",
                    detailBn = "IMEI $extractedImei ইতিমধ্যেই বর্তমান ব্যাচে যোগ করা হয়েছে — পরবর্তী হ্যান্ডসেট স্ক্যান করুন।",
                    checkDigitInfo = "Luhn ✓ • ব্যাচ ডুপ্লিকেট",
                    duplicateMatch = duplicateMatch,
                    matchedInStockItem = matchedInStock,
                    alreadyInQueue = true
                )
            }

            if (scannerContext == ScannerContext.FOR_STOCK) {
                val stockConflict = ImeiConflictFinder.findForStock(
                    imei = extractedImei,
                    stockItems = stockItems,
                    dailySales = dailySales,
                    installmentSales = installmentSales
                )
                if (stockConflict != null) {
                    return BarcodeValidationResult(
                        rawValue = rawValue,
                        normalizedValue = extractedImei,
                        formatId = formatId,
                        formatName = formatName,
                        semanticType = BarcodeSemanticType.IMEI,
                        signal = ScanSignalStatus.WARNING,
                        headlineBn = "সতর্কতা: স্টক/বিক্রিতে আগেই আছে!",
                        detailBn = stockConflict.summary,
                        checkDigitInfo = "Luhn ✓ • ${stockConflict.sourceLabel}",
                        duplicateMatch = duplicateMatch
                    )
                }
            }

            if (duplicateMatch != null) {
                return BarcodeValidationResult(
                    rawValue = rawValue,
                    normalizedValue = extractedImei,
                    formatId = formatId,
                    formatName = formatName,
                    semanticType = BarcodeSemanticType.IMEI,
                    signal = ScanSignalStatus.WARNING,
                    headlineBn = "সতর্কতা: এই IMEI আগেই বিক্রি হয়েছে!",
                    detailBn = "Luhn সঠিক, তবে এটি ${duplicateMatch.sourceLabel}-এ (${duplicateMatch.title}) নথিভুক্ত আছে।",
                    checkDigitInfo = "Luhn ✓ • ডুপ্লিকেট এন্ট্রি",
                    duplicateMatch = duplicateMatch
                )
            }

            if (stockMatchAny != null && stockMatchAny.status == StockStatus.sold) {
                return BarcodeValidationResult(
                    rawValue = rawValue,
                    normalizedValue = extractedImei,
                    formatId = formatId,
                    formatName = formatName,
                    semanticType = BarcodeSemanticType.IMEI,
                    signal = ScanSignalStatus.WARNING,
                    headlineBn = "সতর্কতা: স্টকে 'বিক্রি হয়েছে' অবস্থায় আছে!",
                    detailBn = "${brandById(stockMatchAny.brandId).name} ${stockMatchAny.model} আগেই বিক্রি হিসেবে চিহ্নিত।",
                    checkDigitInfo = "Luhn ✓ • স্টকে বিক্রি সম্পন্ন"
                )
            }

            if (matchedInStock != null && scannerContext == ScannerContext.FOR_SALE) {
                val brandName = brandById(matchedInStock.brandId).name
                val buyStr = if (matchedInStock.buyPrice > 0.0) " • কেনা ${Fmt.taka(matchedInStock.buyPrice)}" else ""
                return BarcodeValidationResult(
                    rawValue = rawValue,
                    normalizedValue = extractedImei,
                    formatId = formatId,
                    formatName = formatName,
                    semanticType = BarcodeSemanticType.IMEI,
                    signal = ScanSignalStatus.VALID,
                    headlineBn = "স্টক থেকে পাওয়া গেছে • বিক্রির জন্য প্রস্তুত",
                    detailBn = "$brandName ${matchedInStock.model}$buyStr — স্বয়ংক্রিয়ভাবে কার্টে যুক্ত হবে।",
                    checkDigitInfo = "Luhn ✓ • স্টকে আছে",
                    matchedInStockItem = matchedInStock
                )
            }

            return BarcodeValidationResult(
                rawValue = rawValue,
                normalizedValue = extractedImei,
                formatId = formatId,
                formatName = formatName,
                semanticType = BarcodeSemanticType.IMEI,
                signal = ScanSignalStatus.VALID,
                headlineBn = "সঠিক ও যাচাইকৃত IMEI",
                detailBn = if (matchedInStock != null) {
                    "স্টকে আছে: ${brandById(matchedInStock.brandId).name} ${matchedInStock.model} • ১৫ ডিজিট GSMA Luhn যাচাইকৃত।"
                } else {
                    "১৫ ডিজিট GSMA Luhn চেক ডিজিট শতভাগ সঠিক • ব্যবহারের জন্য প্রস্তুত।"
                },
                checkDigitInfo = "Luhn ✓ (TAC: ${extractedImei.take(8)})",
                matchedInStockItem = matchedInStock
            )
        }

        // 2. GS1 Product 1D Checksum Verification (EAN-13, EAN-8, UPC-A, UPC-E)
        if (isProduct1DFormat(formatId) || (trimmed.all { it.isDigit() } && trimmed.length in setOf(8, 12, 13))) {
            val digitsForCheck = if (formatId == Barcode.FORMAT_UPC_E && trimmed.length == 8) {
                expandUpcEToUpcA(trimmed)
            } else {
                trimmed
            }
            if (digitsForCheck == null || !isValidGs1CheckDigit(digitsForCheck)) {
                val expected = digitsForCheck?.dropLast(1)?.takeIf { it.all(Char::isDigit) }
                    ?.let { expectedGs1CheckDigit(it) }
                return BarcodeValidationResult(
                    rawValue = rawValue,
                    normalizedValue = trimmed,
                    formatId = formatId,
                    formatName = formatName,
                    semanticType = BarcodeSemanticType.PRODUCT,
                    signal = ScanSignalStatus.INVALID,
                    headlineBn = "ত্রুটিপূর্ণ প্রোডাক্ট বারকোড",
                    detailBn = if (expected != null) {
                        "$formatName চেকসাম মেলেনি — সঠিক শেষ অঙ্ক '$expected' হওয়া উচিত।"
                    } else {
                        "$formatName ফরম্যাটের চেক ডিজিট সঠিক নয়।"
                    },
                    checkDigitInfo = "GS1 Checksum ✕",
                    duplicateMatch = duplicateMatch
                )
            }
            if (duplicateMatch != null) {
                return BarcodeValidationResult(
                    rawValue = rawValue,
                    normalizedValue = trimmed,
                    formatId = formatId,
                    formatName = formatName,
                    semanticType = BarcodeSemanticType.PRODUCT,
                    signal = ScanSignalStatus.WARNING,
                    headlineBn = "সতর্কতা: পূর্বে সংরক্ষিত কোড!",
                    detailBn = "বারকোড চেকসাম সঠিক, তবে এটি ${duplicateMatch.sourceLabel}-এ (${duplicateMatch.title}) আগে থেকে আছে।",
                    checkDigitInfo = "GS1 ✓ • ডুপ্লিকেট",
                    duplicateMatch = duplicateMatch
                )
            }
            return BarcodeValidationResult(
                rawValue = rawValue,
                normalizedValue = trimmed,
                formatId = formatId,
                formatName = formatName,
                semanticType = BarcodeSemanticType.PRODUCT,
                signal = ScanSignalStatus.VALID,
                headlineBn = "সঠিক $formatName বারকোড",
                detailBn = "GS1 চেক ডিজিট যাচাই সফল হয়েছে।",
                checkDigitInfo = "GS1 Checksum ✓"
            )
        }

        // 3. Other valid 1D/2D Barcodes (Code128, Serial, URL, Phone, QR)
        if (trimmed.length < 3) {
            return BarcodeValidationResult(
                rawValue = rawValue,
                normalizedValue = trimmed,
                formatId = formatId,
                formatName = formatName,
                semanticType = semanticType,
                signal = ScanSignalStatus.WARNING,
                headlineBn = "খুব ছোট বা আংশিক স্ক্যান",
                detailBn = "মাত্র ${trimmed.length} অক্ষর পড়া গেছে। ঝাপসা হলে আবার কাছ থেকে স্ক্যান করুন।",
                duplicateMatch = duplicateMatch
            )
        }

        if (isQueuedAlready) {
            return BarcodeValidationResult(
                rawValue = rawValue,
                normalizedValue = trimmed,
                formatId = formatId,
                formatName = formatName,
                semanticType = semanticType,
                signal = ScanSignalStatus.WARNING,
                headlineBn = "তালিকায় আগেই যুক্ত আছে!",
                detailBn = "এই কোডটি ইতিমধ্যেই বর্তমান ব্যাচে যোগ করা হয়েছে।",
                duplicateMatch = duplicateMatch,
                alreadyInQueue = true
            )
        }

        if (duplicateMatch != null) {
            return BarcodeValidationResult(
                rawValue = rawValue,
                normalizedValue = trimmed,
                formatId = formatId,
                formatName = formatName,
                semanticType = semanticType,
                signal = ScanSignalStatus.WARNING,
                headlineBn = "সতর্কতা: পূর্বে ব্যবহৃত কোড",
                detailBn = "এই কোডটি ইতিমধ্যেই ${duplicateMatch.sourceLabel}-এ (${duplicateMatch.title}) সংরক্ষিত আছে।",
                duplicateMatch = duplicateMatch
            )
        }

        return BarcodeValidationResult(
            rawValue = rawValue,
            normalizedValue = trimmed,
            formatId = formatId,
            formatName = formatName,
            semanticType = semanticType,
            signal = ScanSignalStatus.VALID,
            headlineBn = "${semanticType.labelBn} যাচাইকৃত",
            detailBn = "$formatName ফরম্যাটে ${trimmed.length} অক্ষরের তথ্য সঠিকভাবে পড়া হয়েছে।",
            checkDigitInfo = formatName
        )
    }

    private fun findDuplicateSale(
        code: String,
        dailySales: List<DailySale>,
        installmentSales: List<InstallmentSale>
    ): DuplicateSaleMatch? {
        val needle = code.trim()
        if (needle.length < 5) return null
        installmentSales.firstOrNull {
            it.imei.trim().equals(needle, ignoreCase = true) ||
                it.partnerApplicationId.trim().equals(needle, ignoreCase = true)
        }?.let { sale ->
            return DuplicateSaleMatch(
                sourceLabel = "কিস্তি বিক্রি",
                title = "${brandById(sale.brandId).name} ${sale.model} (${sale.customerName})",
                saleId = sale.id,
                isInstallment = true
            )
        }
        dailySales.firstOrNull {
            it.imei.trim().equals(needle, ignoreCase = true)
        }?.let { sale ->
            return DuplicateSaleMatch(
                sourceLabel = "দৈনিক বিক্রি খাতা",
                title = "${brandById(sale.brandId).name} ${sale.model}",
                saleId = sale.id,
                isInstallment = false
            )
        }
        return null
    }
}
