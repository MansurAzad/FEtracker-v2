package com.example.data.local

import androidx.room.ColumnInfo
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation
import com.example.core.utils.Fmt
import com.example.data.model.BrandPolicyNote
import com.example.data.model.BrandTarget
import com.example.data.model.Claim
import com.example.data.model.ClaimStatus
import com.example.data.model.DailySale
import com.example.data.model.IncentiveRule
import com.example.data.model.IncentiveType
import com.example.data.model.InstallmentSale
import com.example.data.model.ScanHistoryRecord
import com.example.data.model.SettlementReceipt

@Entity(tableName = "brand_targets")
data class BrandTargetEntity(
    @PrimaryKey @ColumnInfo(name = "brand_id") val brandId: String,
    @ColumnInfo(name = "target_qty") val targetQty: Int = 0,
    @ColumnInfo(name = "achieved_qty") val achievedQty: Int = 0,
    @ColumnInfo(name = "target_amount") val targetAmount: Double = 0.0,
    @ColumnInfo(name = "achieved_amount") val achievedAmount: Double = 0.0,
    @ColumnInfo(name = "month") val month: String = ""
)

@Entity(tableName = "brand_policy_notes")
data class BrandPolicyNoteEntity(
    @PrimaryKey @ColumnInfo(name = "brand_id") val brandId: String,
    @ColumnInfo(name = "note") val note: String = "",
    @ColumnInfo(name = "updated_at") val updatedAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "incentive_rules")
data class IncentiveRuleEntity(
    @PrimaryKey @ColumnInfo(name = "id") val id: String,
    @ColumnInfo(name = "brand_id") val brandId: String,
    @ColumnInfo(name = "title") val title: String,
    @ColumnInfo(name = "type") val type: String,
    @ColumnInfo(name = "amount_per_unit") val amountPerUnit: Double = 0.0,
    @ColumnInfo(name = "period") val period: String = "",
    @ColumnInfo(name = "policy_note") val policyNote: String = ""
)

@Entity(tableName = "claims")
data class ClaimEntity(
    @PrimaryKey @ColumnInfo(name = "id") val id: String,
    @ColumnInfo(name = "brand_id") val brandId: String,
    @ColumnInfo(name = "title") val title: String,
    @ColumnInfo(name = "amount") val amount: Double = 0.0,
    @ColumnInfo(name = "status") val status: String,
    @ColumnInfo(name = "date") val date: String
)

@Entity(tableName = "installment_sales")
data class InstallmentSaleEntity(
    @PrimaryKey @ColumnInfo(name = "id") val id: String,
    @ColumnInfo(name = "brand_id") val brandId: String,
    @ColumnInfo(name = "partner_id") val partnerId: String,
    @ColumnInfo(name = "custom_partner_name") val customPartnerName: String = "",
    @ColumnInfo(name = "customer_name") val customerName: String = "",
    @ColumnInfo(name = "customer_phone") val customerPhone: String = "",
    @ColumnInfo(name = "model") val model: String = "",
    @ColumnInfo(name = "imei") val imei: String = "",
    @ColumnInfo(name = "sale_date") val saleDate: String,
    @ColumnInfo(name = "cash_price") val cashPrice: Double = 0.0,
    @ColumnInfo(name = "emi_price") val emiPrice: Double = 0.0,
    @ColumnInfo(name = "down_payment") val downPayment: Double = 0.0,
    @ColumnInfo(name = "down_payment_method") val downPaymentMethod: String = "",
    @ColumnInfo(name = "tenure_months") val tenureMonths: Int = 6,
    @ColumnInfo(name = "partner_application_id") val partnerApplicationId: String = "",
    @ColumnInfo(name = "expected_settlement_date") val expectedSettlementDate: String? = null,
    @ColumnInfo(name = "note") val note: String = ""
)

@Entity(
    tableName = "settlement_receipts",
    foreignKeys = [
        ForeignKey(
            entity = InstallmentSaleEntity::class,
            parentColumns = ["id"],
            childColumns = ["sale_id"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["sale_id"])]
)
data class SettlementReceiptEntity(
    @PrimaryKey @ColumnInfo(name = "id") val id: String,
    @ColumnInfo(name = "sale_id") val saleId: String,
    @ColumnInfo(name = "amount") val amount: Double = 0.0,
    @ColumnInfo(name = "date") val date: String,
    @ColumnInfo(name = "bank_reference") val bankReference: String = "",
    @ColumnInfo(name = "note") val note: String = ""
)

data class SaleWithReceipts(
    @Embedded val sale: InstallmentSaleEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "sale_id"
    )
    val receipts: List<SettlementReceiptEntity>
)

fun BrandTargetEntity.toDomain() = BrandTarget(
    brandId = brandId,
    targetQty = targetQty,
    achievedQty = achievedQty,
    targetAmount = targetAmount,
    achievedAmount = achievedAmount,
    month = month
)

fun BrandTarget.toEntity() = BrandTargetEntity(
    brandId = brandId,
    targetQty = targetQty,
    achievedQty = achievedQty,
    targetAmount = targetAmount,
    achievedAmount = achievedAmount,
    month = month
)

fun BrandPolicyNoteEntity.toDomain() = BrandPolicyNote(
    brandId = brandId,
    note = note,
    updatedAtMillis = updatedAtMillis
)

fun BrandPolicyNote.toEntity() = BrandPolicyNoteEntity(
    brandId = brandId,
    note = note,
    updatedAtMillis = updatedAtMillis
)

fun IncentiveRuleEntity.toDomain() = IncentiveRule(
    id = id,
    brandId = brandId,
    title = title,
    type = IncentiveType.entries.firstOrNull { it.name == type } ?: IncentiveType.retailer,
    amountPerUnit = amountPerUnit,
    period = period,
    policyNote = policyNote
)

fun IncentiveRule.toEntity() = IncentiveRuleEntity(
    id = id,
    brandId = brandId,
    title = title,
    type = type.name,
    amountPerUnit = amountPerUnit,
    period = period,
    policyNote = policyNote
)

fun ClaimEntity.toDomain() = Claim(
    id = id,
    brandId = brandId,
    title = title,
    amount = amount,
    status = ClaimStatus.entries.firstOrNull { it.name == status } ?: ClaimStatus.pending,
    dateMillis = Fmt.parseIsoToMillis(date)
)

fun Claim.toEntity() = ClaimEntity(
    id = id,
    brandId = brandId,
    title = title,
    amount = amount,
    status = status.name,
    date = Fmt.dateIso(dateMillis)
)

fun SettlementReceiptEntity.toDomain() = SettlementReceipt(
    id = id,
    amount = amount,
    dateMillis = Fmt.parseIsoToMillis(date),
    bankReference = bankReference,
    note = note
)

fun SettlementReceipt.toEntity(saleId: String) = SettlementReceiptEntity(
    id = id,
    saleId = saleId,
    amount = amount,
    date = Fmt.dateIso(dateMillis),
    bankReference = bankReference,
    note = note
)

fun SaleWithReceipts.toDomain() = InstallmentSale(
    id = sale.id,
    brandId = sale.brandId,
    partnerId = sale.partnerId,
    customPartnerName = sale.customPartnerName,
    customerName = sale.customerName,
    customerPhone = sale.customerPhone,
    model = sale.model,
    imei = sale.imei,
    saleDateMillis = Fmt.parseIsoToMillis(sale.saleDate),
    cashPrice = sale.cashPrice,
    emiPrice = sale.emiPrice,
    downPayment = sale.downPayment,
    downPaymentMethod = sale.downPaymentMethod.ifBlank { "নগদ" },
    tenureMonths = sale.tenureMonths,
    partnerApplicationId = sale.partnerApplicationId,
    expectedSettlementDateMillis = sale.expectedSettlementDate?.let { Fmt.parseIsoToMillis(it) },
    receipts = receipts.map { it.toDomain() },
    note = sale.note
)

fun InstallmentSale.toEntity() = InstallmentSaleEntity(
    id = id,
    brandId = brandId,
    partnerId = partnerId,
    customPartnerName = customPartnerName,
    customerName = customerName,
    customerPhone = customerPhone,
    model = model,
    imei = imei,
    saleDate = Fmt.dateIso(saleDateMillis),
    cashPrice = cashPrice,
    emiPrice = emiPrice,
    downPayment = downPayment,
    downPaymentMethod = downPaymentMethod,
    tenureMonths = tenureMonths,
    partnerApplicationId = partnerApplicationId,
    expectedSettlementDate = expectedSettlementDateMillis?.let { Fmt.dateIso(it) },
    note = note
)

@Entity(tableName = "daily_sales")
data class DailySaleEntity(
    @PrimaryKey @ColumnInfo(name = "id") val id: String,
    @ColumnInfo(name = "brand_id") val brandId: String,
    @ColumnInfo(name = "model") val model: String,
    @ColumnInfo(name = "imei") val imei: String = "",
    @ColumnInfo(name = "quantity") val quantity: Int = 1,
    @ColumnInfo(name = "unit_price") val unitPrice: Double = 0.0,
    @ColumnInfo(name = "total_amount") val totalAmount: Double = 0.0,
    @ColumnInfo(name = "payment_method") val paymentMethod: String = "নগদ",
    @ColumnInfo(name = "customer_name") val customerName: String = "",
    @ColumnInfo(name = "customer_phone") val customerPhone: String = "",
    @ColumnInfo(name = "sale_date") val saleDate: String,
    @ColumnInfo(name = "note") val note: String = ""
)

fun DailySaleEntity.toDomain() = DailySale(
    id = id,
    brandId = brandId,
    model = model,
    imei = imei,
    quantity = quantity,
    unitPrice = unitPrice,
    totalAmount = totalAmount,
    paymentMethod = paymentMethod.ifBlank { "নগদ" },
    customerName = customerName,
    customerPhone = customerPhone,
    saleDateMillis = Fmt.parseIsoToMillis(saleDate),
    note = note
)

fun DailySale.toEntity() = DailySaleEntity(
    id = id,
    brandId = brandId,
    model = model,
    imei = imei,
    quantity = quantity,
    unitPrice = unitPrice,
    totalAmount = totalAmount,
    paymentMethod = paymentMethod,
    customerName = customerName,
    customerPhone = customerPhone,
    saleDate = Fmt.dateIso(saleDateMillis),
    note = note
)

@Entity(tableName = "scan_history")
data class ScanHistoryEntity(
    @PrimaryKey @ColumnInfo(name = "id") val id: String,
    @ColumnInfo(name = "raw_value") val rawValue: String,
    @ColumnInfo(name = "format_name") val formatName: String,
    @ColumnInfo(name = "semantic_type") val semanticType: String,
    @ColumnInfo(name = "signal_name") val signalName: String,
    @ColumnInfo(name = "headline_bn") val headlineBn: String,
    @ColumnInfo(name = "detail_bn") val detailBn: String = "",
    @ColumnInfo(name = "scanned_at") val scannedAtMillis: Long = System.currentTimeMillis()
)

fun ScanHistoryEntity.toDomain() = ScanHistoryRecord(
    id = id,
    rawValue = rawValue,
    formatName = formatName,
    semanticType = semanticType,
    signalName = signalName,
    headlineBn = headlineBn,
    detailBn = detailBn,
    scannedAtMillis = scannedAtMillis
)

fun ScanHistoryRecord.toEntity() = ScanHistoryEntity(
    id = id,
    rawValue = rawValue,
    formatName = formatName,
    semanticType = semanticType,
    signalName = signalName,
    headlineBn = headlineBn,
    detailBn = detailBn,
    scannedAtMillis = scannedAtMillis
)
