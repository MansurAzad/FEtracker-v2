package com.example.data.model

import kotlinx.serialization.Serializable
import java.time.Instant
import java.time.ZoneId
import java.time.temporal.ChronoUnit

@Serializable
enum class IncentiveType {
    retailer,
    brandShop,
    dealer;

    val labelBn: String
        get() = when (this) {
            retailer -> "রিটেইলার"
            brandShop -> "ব্র্যান্ড শপ"
            dealer -> "ডিলার হাউস"
        }

    val labelEn: String
        get() = when (this) {
            retailer -> "Retailer"
            brandShop -> "Brand Shop"
            dealer -> "Dealer House"
        }
}

@Serializable
enum class ClaimStatus {
    pending,
    approved,
    paid;

    val labelBn: String
        get() = when (this) {
            pending -> "অপেক্ষমাণ"
            approved -> "অনুমোদিত"
            paid -> "পরিশোধিত"
        }
}

@Serializable
enum class SettlementStatus {
    pending,
    partial,
    received,
    overdue;

    val labelBn: String
        get() = when (this) {
            pending -> "জমা বাকি"
            partial -> "আংশিক জমা হয়েছে"
            received -> "পুরো জমা হয়েছে"
            overdue -> "সময় পেরিয়ে গেছে"
        }

    val labelEn: String
        get() = when (this) {
            pending -> "Pending"
            partial -> "Partial"
            received -> "Received"
            overdue -> "Overdue"
        }
}

data class BrandTarget(
    val brandId: String,
    val targetQty: Int = 0,
    val achievedQty: Int = 0,
    val targetAmount: Double = 0.0,
    val achievedAmount: Double = 0.0,
    val month: String = ""
) {
    val progress: Float
        get() = if (targetQty <= 0) 0f else (achievedQty.toFloat() / targetQty.toFloat()).coerceIn(0f, 1f)

    val amountProgress: Float
        get() = if (targetAmount <= 0.0) 0f else (achievedAmount / targetAmount).toFloat().coerceIn(0f, 1f)

    val remainingQty: Int
        get() = (targetQty - achievedQty).coerceAtLeast(0)
}

data class MonthlyTargetSnapshot(
    val id: String,
    val monthLabel: String,
    val brandId: String,
    val targetQty: Int = 0,
    val achievedQty: Int = 0,
    val targetAmount: Double = 0.0,
    val achievedAmount: Double = 0.0,
    val archivedAtMillis: Long = System.currentTimeMillis()
) {
    val progress: Float
        get() = if (targetQty <= 0) 0f else (achievedQty.toFloat() / targetQty.toFloat()).coerceIn(0f, 1f)

    val amountProgress: Float
        get() = if (targetAmount <= 0.0) 0f else (achievedAmount / targetAmount).toFloat().coerceIn(0f, 1f)
}

@Serializable
enum class StockStatus {
    inStock,
    sold,
    damaged,
    returned;

    val labelBn: String
        get() = when (this) {
            inStock -> "স্টকে আছে"
            sold -> "বিক্রি হয়েছে"
            damaged -> "ক্ষতিগ্রস্ত"
            returned -> "রিটার্নড"
        }
}

data class StockItem(
    val id: String,
    val brandId: String,
    val model: String,
    val variant: String = "",
    val imei: String = "",
    val buyPrice: Double = 0.0,
    val liftingId: String = "",
    val status: StockStatus = StockStatus.inStock,
    val soldSaleId: String = "",
    val note: String = "",
    val addedAtMillis: Long = System.currentTimeMillis(),
    val soldAtMillis: Long? = null
)

data class BrandPolicyNote(
    val brandId: String,
    val note: String = "",
    val updatedAtMillis: Long = System.currentTimeMillis()
)

data class ShopProfile(
    val shopName: String = "Firoza Enterprise",
    val ownerName: String = "",
    val shopPhone: String = "",
    val activeMonth: String = "চলতি মাস"
)

data class PinLockState(
    val enabled: Boolean = false,
    val failedAttempts: Int = 0,
    val lockoutUntilMillis: Long = 0L
) {
    fun isLockedOut(nowMillis: Long = System.currentTimeMillis()): Boolean =
        lockoutUntilMillis > nowMillis
}

enum class RestoreMode {
    REPLACE,
    MERGE
}

data class ImeiConflict(
    val imei: String,
    val sourceLabel: String,
    val recordId: String,
    val isInstallment: Boolean,
    val isStockItem: Boolean,
    val summary: String
)

data class IncentiveRule(
    val id: String,
    val brandId: String,
    val title: String,
    val type: IncentiveType,
    val amountPerUnit: Double = 0.0,
    val period: String = "",
    val policyNote: String = ""
) {
    fun estimatedPayout(achievedQty: Int): Double =
        (achievedQty.coerceAtLeast(0) * amountPerUnit).coerceAtLeast(0.0)
}

data class Claim(
    val id: String,
    val brandId: String,
    val title: String,
    val amount: Double,
    val status: ClaimStatus,
    val dateMillis: Long
)

data class SettlementReceipt(
    val id: String,
    val amount: Double,
    val dateMillis: Long,
    val bankReference: String = "",
    val note: String = ""
)

data class InstallmentSale(
    val id: String,
    val brandId: String,
    val partnerId: String,
    val customPartnerName: String = "",
    val customerName: String,
    val customerPhone: String = "",
    val model: String,
    val imei: String = "",
    val saleDateMillis: Long,
    val cashPrice: Double,
    val emiPrice: Double = 0.0,
    val downPayment: Double,
    val downPaymentMethod: String = "নগদ",
    val tenureMonths: Int = 6,
    val partnerApplicationId: String = "",
    val expectedSettlementDateMillis: Long? = null,
    val receipts: List<SettlementReceipt> = emptyList(),
    val note: String = "",
    val costPrice: Double = 0.0,
    val extraCost: Double = 0.0,
    val liftingId: String = "",
    val syncedToTarget: Boolean = true
) {
    val totalPrice: Double
        get() = if (emiPrice > 0.0) emiPrice else cashPrice

    val hasCostData: Boolean
        get() = costPrice > 0.0

    val totalCost: Double
        get() = (costPrice + extraCost).coerceAtLeast(0.0)

    val netProfit: Double
        get() = if (hasCostData) totalPrice - totalCost else 0.0

    val profitMarginPercent: Double
        get() = if (hasCostData && totalCost > 0.0) (netProfit / totalCost * 100.0) else 0.0

    val realizedCashIn: Double
        get() = downPayment + partnerReceived

    val realizedProfit: Double
        get() = if (hasCostData) realizedCashIn - totalCost else 0.0

    val partnerDue: Double
        get() = (totalPrice - downPayment).coerceAtLeast(0.0)

    val partnerReceived: Double
        get() = receipts.sumOf { it.amount }

    val partnerOutstanding: Double
        get() = (partnerDue - partnerReceived).coerceAtLeast(0.0)

    val isSettled: Boolean
        get() = partnerDue == 0.0 || partnerOutstanding <= 0.0

    val downPaymentPercent: Double
        get() = if (totalPrice == 0.0) 0.0 else (downPayment / totalPrice * 100.0)

    fun daysSinceSale(nowMillis: Long = System.currentTimeMillis()): Int {
        val zone = ZoneId.systemDefault()
        val saleDate = Instant.ofEpochMilli(saleDateMillis).atZone(zone).toLocalDate()
        val nowDate = Instant.ofEpochMilli(nowMillis).atZone(zone).toLocalDate()
        return ChronoUnit.DAYS.between(saleDate, nowDate).toInt().coerceAtLeast(0)
    }

    val settlementDays: Int?
        get() {
            if (!isSettled || receipts.isEmpty()) return null
            val lastMillis = receipts.maxOf { it.dateMillis }
            val zone = ZoneId.systemDefault()
            val saleDate = Instant.ofEpochMilli(saleDateMillis).atZone(zone).toLocalDate()
            val lastDate = Instant.ofEpochMilli(lastMillis).atZone(zone).toLocalDate()
            return ChronoUnit.DAYS.between(saleDate, lastDate).toInt().coerceAtLeast(0)
        }

    fun isOverdue(nowMillis: Long = System.currentTimeMillis()): Boolean {
        if (isSettled) return false
        val exp = expectedSettlementDateMillis ?: return false
        val zone = ZoneId.systemDefault()
        val today = Instant.ofEpochMilli(nowMillis).atZone(zone).toLocalDate()
        val expDay = Instant.ofEpochMilli(exp).atZone(zone).toLocalDate()
        return today.isAfter(expDay)
    }

    fun status(nowMillis: Long = System.currentTimeMillis()): SettlementStatus = when {
        isSettled -> SettlementStatus.received
        isOverdue(nowMillis) -> SettlementStatus.overdue
        partnerReceived > 0.0 -> SettlementStatus.partial
        else -> SettlementStatus.pending
    }
}

data class DailySale(
    val id: String,
    val brandId: String,
    val model: String,
    val imei: String = "",
    val quantity: Int = 1,
    val unitPrice: Double = 0.0,
    val totalAmount: Double = 0.0,
    val paymentMethod: String = "নগদ",
    val customerName: String = "",
    val customerPhone: String = "",
    val saleDateMillis: Long = System.currentTimeMillis(),
    val note: String = "",
    val costPrice: Double = 0.0,
    val extraCost: Double = 0.0,
    val liftingId: String = "",
    val syncedToTarget: Boolean = true
) {
    val hasCostData: Boolean
        get() = costPrice > 0.0

    val totalCost: Double
        get() = ((costPrice * quantity.coerceAtLeast(1)) + extraCost).coerceAtLeast(0.0)

    val netProfit: Double
        get() = if (hasCostData) totalAmount - totalCost else 0.0

    val profitMarginPercent: Double
        get() = if (hasCostData && totalCost > 0.0) (netProfit / totalCost * 100.0) else 0.0
}

@Serializable
enum class LiftingStatus {
    active,
    completed,
    closedLoss;

    val labelBn: String
        get() = when (this) {
            active -> "চলমান"
            completed -> "বিক্রি সম্পন্ন"
            closedLoss -> "লসে ক্লোজড"
        }
}

data class LiftingBatch(
    val id: String,
    val brandId: String,
    val title: String,
    val modelName: String = "",
    val supplierName: String = "",
    val liftingDateMillis: Long = System.currentTimeMillis(),
    val liftedQty: Int = 1,
    val unitBuyPrice: Double = 0.0,
    val totalBuyCost: Double = 0.0,
    val extraExpense: Double = 0.0,
    val instantRebate: Double = 0.0,
    val priceDropLoss: Double = 0.0,
    val soldQtyOverride: Int = 0,
    val directSalesRevenue: Double = 0.0,
    val claimedBonus: Double = 0.0,
    val actionId: String = "",
    val status: LiftingStatus = LiftingStatus.active,
    val note: String = ""
) {
    val effectiveBuyTotal: Double
        get() = if (totalBuyCost > 0.0) totalBuyCost else (liftedQty.coerceAtLeast(1) * unitBuyPrice)

    val effectiveUnitCost: Double
        get() = when {
            unitBuyPrice > 0.0 -> unitBuyPrice
            liftedQty > 0 && effectiveBuyTotal > 0.0 -> effectiveBuyTotal / liftedQty.toDouble()
            else -> 0.0
        }

    val netInvestment: Double
        get() = (effectiveBuyTotal + extraExpense + priceDropLoss - instantRebate).coerceAtLeast(0.0)
}

@Serializable
enum class OfferActionCategory {
    liftingTarget,
    salesSlab,
    activationOffer,
    campaignPromo,
    priceSupport;

    val labelBn: String
        get() = when (this) {
            liftingTarget -> "লিফটিং টার্গেট"
            salesSlab -> "সেলস স্ল্যাব"
            activationOffer -> "অ্যাক্টিভেশন অফার"
            campaignPromo -> "ক্যাম্পেইন / প্রোমো"
            priceSupport -> "প্রাইস সাপোর্ট"
        }
}

@Serializable
enum class OfferActionStatus {
    inProgress,
    achieved,
    missed,
    settled;

    val labelBn: String
        get() = when (this) {
            inProgress -> "চলমান"
            achieved -> "অর্জিত (Achieved)"
            missed -> "মিসড / অসম্পূর্ণ"
            settled -> "বোনাস প্রাপ্ত"
        }
}

data class OfferAction(
    val id: String,
    val brandId: String,
    val title: String,
    val category: OfferActionCategory = OfferActionCategory.salesSlab,
    val periodLabel: String = "",
    val startDateMillis: Long = System.currentTimeMillis(),
    val endDateMillis: Long? = null,
    val targetQty: Int = 0,
    val achievedQtyOverride: Int = 0,
    val targetAmount: Double = 0.0,
    val achievedAmountOverride: Double = 0.0,
    val expectedRewardAmount: Double = 0.0,
    val receivedRewardAmount: Double = 0.0,
    val actionCost: Double = 0.0,
    val status: OfferActionStatus = OfferActionStatus.inProgress,
    val whatHappenedNote: String = ""
)

data class ScanHistoryRecord(
    val id: String,
    val rawValue: String,
    val formatName: String,
    val semanticType: String,
    val signalName: String,
    val headlineBn: String,
    val detailBn: String = "",
    val scannedAtMillis: Long = System.currentTimeMillis()
)

object ImeiConflictFinder {
    fun findForSale(
        imei: String,
        dailySales: List<DailySale>,
        installmentSales: List<InstallmentSale>,
        stockItems: List<StockItem>,
        excludeSaleId: String? = null
    ): ImeiConflict? {
        val clean = imei.trim()
        if (clean.isEmpty()) return null
        val dupDaily = dailySales.firstOrNull {
            it.id != excludeSaleId && it.imei.trim().equals(clean, ignoreCase = true)
        }
        if (dupDaily != null) {
            val buyer = dupDaily.customerName.ifBlank { "অজ্ঞাত ক্রেতা" }
            return ImeiConflict(
                imei = clean,
                sourceLabel = "দৈনিক বিক্রি",
                recordId = dupDaily.id,
                isInstallment = false,
                isStockItem = false,
                summary = "এই IMEI ইতিমধ্যেই দৈনিক বিক্রিতে (${dupDaily.model} • $buyer) রেকর্ড আছে।"
            )
        }
        val dupEmi = installmentSales.firstOrNull {
            it.id != excludeSaleId && it.imei.trim().equals(clean, ignoreCase = true)
        }
        if (dupEmi != null) {
            val buyer = dupEmi.customerName.ifBlank { "অজ্ঞাত ক্রেতা" }
            return ImeiConflict(
                imei = clean,
                sourceLabel = "কিস্তি বিক্রি",
                recordId = dupEmi.id,
                isInstallment = true,
                isStockItem = false,
                summary = "এই IMEI ইতিমধ্যেই কিস্তি বিক্রিতে (${dupEmi.model} • $buyer) রেকর্ড আছে।"
            )
        }
        val soldStock = stockItems.firstOrNull {
            it.imei.trim().equals(clean, ignoreCase = true) &&
                it.status == StockStatus.sold &&
                it.soldSaleId.isNotBlank() &&
                it.soldSaleId != excludeSaleId
        }
        if (soldStock != null) {
            return ImeiConflict(
                imei = clean,
                sourceLabel = "স্টক (বিক্রি সম্পন্ন)",
                recordId = soldStock.id,
                isInstallment = false,
                isStockItem = true,
                summary = "এই IMEI স্টকে আগে থেকেই 'বিক্রি হয়েছে' অবস্থায় আছে (${soldStock.model})।"
            )
        }
        return null
    }

    fun findForStock(
        imei: String,
        stockItems: List<StockItem>,
        dailySales: List<DailySale>,
        installmentSales: List<InstallmentSale>,
        excludeStockId: String? = null
    ): ImeiConflict? {
        val clean = imei.trim()
        if (clean.isEmpty()) return null
        val existingStock = stockItems.firstOrNull {
            it.id != excludeStockId && it.imei.trim().equals(clean, ignoreCase = true)
        }
        if (existingStock != null) {
            return ImeiConflict(
                imei = clean,
                sourceLabel = "স্টক ইনভেন্টরি (${existingStock.status.labelBn})",
                recordId = existingStock.id,
                isInstallment = false,
                isStockItem = true,
                summary = "এই IMEI ইতিমধ্যেই স্টকে (${existingStock.model} • ${existingStock.status.labelBn}) যুক্ত আছে।"
            )
        }
        return findForSale(
            imei = clean,
            dailySales = dailySales,
            installmentSales = installmentSales,
            stockItems = emptyList(),
            excludeSaleId = null
        )
    }

    fun isValidLuhn15(imei: String): Boolean {
        val clean = imei.trim()
        if (clean.length != 15 || !clean.all(Char::isDigit)) return false
        if (clean.toSet().size == 1) return false
        var sum = 0
        var doubleNext = false
        for (i in clean.length - 1 downTo 0) {
            var d = clean[i] - '0'
            if (doubleNext) {
                d *= 2
                if (d > 9) d -= 9
            }
            sum += d
            doubleNext = !doubleNext
        }
        return sum % 10 == 0
    }

    fun validateImeiFormat(imei: String, requireNonBlank: Boolean = false): String? {
        val clean = imei.trim()
        if (clean.isEmpty()) {
            return if (requireNonBlank) "IMEI নম্বর দিন" else null
        }
        if (!clean.all(Char::isDigit)) {
            return "IMEI শুধু সংখ্যা হতে হবে"
        }
        if (clean.length != 15) {
            return "IMEI ঠিক ১৫ ডিজিটের হতে হবে (এখন ${clean.length} ডিজিট)"
        }
        if (clean.toSet().size == 1) {
            return "ভুয়া / ডামি IMEI অনুমোদিত নয়"
        }
        if (!isValidLuhn15(clean)) {
            return "IMEI চেক ডিজিট (Luhn) সঠিক নয়"
        }
        return null
    }

    fun findMatchingInStockItem(imei: String, stockItems: List<StockItem>): StockItem? {
        val clean = imei.trim()
        if (clean.isEmpty()) return null
        return stockItems.firstOrNull {
            it.status == StockStatus.inStock && it.imei.trim().equals(clean, ignoreCase = true)
        }
    }

    fun findBatchDuplicates(imeis: List<String>): Set<String> {
        val counts = mutableMapOf<String, Int>()
        imeis.forEach { raw ->
            val key = raw.trim().lowercase()
            if (key.isNotEmpty()) {
                counts[key] = (counts[key] ?: 0) + 1
            }
        }
        return counts.filterValues { it > 1 }.keys
    }

    fun findStockBatchConflicts(
        draftImeis: List<String>,
        stockItems: List<StockItem>,
        dailySales: List<DailySale>,
        installmentSales: List<InstallmentSale>
    ): Map<String, String> {
        val duplicates = findBatchDuplicates(draftImeis)
        val result = mutableMapOf<String, String>()
        draftImeis.forEach { raw ->
            val clean = raw.trim()
            if (clean.isEmpty()) return@forEach
            val key = clean.lowercase()
            if (key in duplicates) {
                result[key] = "একই ব্যাচে এই IMEI একাধিকবার যুক্ত হয়েছে"
            } else {
                val dbConflict = findForStock(clean, stockItems, dailySales, installmentSales)
                if (dbConflict != null) {
                    result[key] = dbConflict.summary
                }
            }
        }
        return result
    }

    fun findSaleBatchConflicts(
        draftImeis: List<String>,
        dailySales: List<DailySale>,
        installmentSales: List<InstallmentSale>,
        stockItems: List<StockItem>
    ): Map<String, String> {
        val duplicates = findBatchDuplicates(draftImeis)
        val result = mutableMapOf<String, String>()
        draftImeis.forEach { raw ->
            val clean = raw.trim()
            if (clean.isEmpty()) return@forEach
            val key = clean.lowercase()
            if (key in duplicates) {
                result[key] = "একই বিক্রির তালিকায় এই IMEI একাধিকবার আছে"
            } else {
                val dbConflict = findForSale(clean, dailySales, installmentSales, stockItems)
                if (dbConflict != null) {
                    result[key] = dbConflict.summary
                }
            }
        }
        return result
    }
}
