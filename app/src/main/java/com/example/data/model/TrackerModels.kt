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

data class IncentiveRule(
    val id: String,
    val brandId: String,
    val title: String,
    val type: IncentiveType,
    val amountPerUnit: Double = 0.0,
    val period: String = "",
    val policyNote: String = ""
)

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
    val note: String = ""
) {
    val totalPrice: Double
        get() = if (emiPrice > 0.0) emiPrice else cashPrice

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
    val note: String = ""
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
