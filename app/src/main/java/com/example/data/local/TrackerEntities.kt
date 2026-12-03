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
import com.example.data.model.LiftingBatch
import com.example.data.model.LiftingStatus
import com.example.data.model.MonthlyTargetSnapshot
import com.example.data.model.OfferAction
import com.example.data.model.OfferActionCategory
import com.example.data.model.OfferActionStatus
import com.example.data.model.ScanHistoryRecord
import com.example.data.model.SettlementReceipt
import com.example.data.model.StockItem
import com.example.data.model.StockStatus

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
    @ColumnInfo(name = "note") val note: String = "",
    @ColumnInfo(name = "cost_price") val costPrice: Double = 0.0,
    @ColumnInfo(name = "extra_cost") val extraCost: Double = 0.0,
    @ColumnInfo(name = "lifting_id") val liftingId: String = "",
    @ColumnInfo(name = "synced_to_target") val syncedToTarget: Boolean = true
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
    note = sale.note,
    costPrice = sale.costPrice,
    extraCost = sale.extraCost,
    liftingId = sale.liftingId,
    syncedToTarget = sale.syncedToTarget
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
    note = note,
    costPrice = costPrice,
    extraCost = extraCost,
    liftingId = liftingId,
    syncedToTarget = syncedToTarget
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
    @ColumnInfo(name = "note") val note: String = "",
    @ColumnInfo(name = "cost_price") val costPrice: Double = 0.0,
    @ColumnInfo(name = "extra_cost") val extraCost: Double = 0.0,
    @ColumnInfo(name = "lifting_id") val liftingId: String = "",
    @ColumnInfo(name = "synced_to_target") val syncedToTarget: Boolean = true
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
    note = note,
    costPrice = costPrice,
    extraCost = extraCost,
    liftingId = liftingId,
    syncedToTarget = syncedToTarget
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
    note = note,
    costPrice = costPrice,
    extraCost = extraCost,
    liftingId = liftingId,
    syncedToTarget = syncedToTarget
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

@Entity(tableName = "lifting_batches")
data class LiftingBatchEntity(
    @PrimaryKey @ColumnInfo(name = "id") val id: String,
    @ColumnInfo(name = "brand_id") val brandId: String,
    @ColumnInfo(name = "title") val title: String,
    @ColumnInfo(name = "model_name") val modelName: String = "",
    @ColumnInfo(name = "supplier_name") val supplierName: String = "",
    @ColumnInfo(name = "lifting_date") val liftingDate: String,
    @ColumnInfo(name = "lifted_qty") val liftedQty: Int = 1,
    @ColumnInfo(name = "unit_buy_price") val unitBuyPrice: Double = 0.0,
    @ColumnInfo(name = "total_buy_cost") val totalBuyCost: Double = 0.0,
    @ColumnInfo(name = "extra_expense") val extraExpense: Double = 0.0,
    @ColumnInfo(name = "instant_rebate") val instantRebate: Double = 0.0,
    @ColumnInfo(name = "price_drop_loss") val priceDropLoss: Double = 0.0,
    @ColumnInfo(name = "sold_qty_override") val soldQtyOverride: Int = 0,
    @ColumnInfo(name = "direct_sales_revenue") val directSalesRevenue: Double = 0.0,
    @ColumnInfo(name = "claimed_bonus") val claimedBonus: Double = 0.0,
    @ColumnInfo(name = "action_id") val actionId: String = "",
    @ColumnInfo(name = "status") val status: String = LiftingStatus.active.name,
    @ColumnInfo(name = "note") val note: String = ""
)

fun LiftingBatchEntity.toDomain() = LiftingBatch(
    id = id,
    brandId = brandId,
    title = title,
    modelName = modelName,
    supplierName = supplierName,
    liftingDateMillis = Fmt.parseIsoToMillis(liftingDate),
    liftedQty = liftedQty,
    unitBuyPrice = unitBuyPrice,
    totalBuyCost = totalBuyCost,
    extraExpense = extraExpense,
    instantRebate = instantRebate,
    priceDropLoss = priceDropLoss,
    soldQtyOverride = soldQtyOverride,
    directSalesRevenue = directSalesRevenue,
    claimedBonus = claimedBonus,
    actionId = actionId,
    status = LiftingStatus.entries.firstOrNull { it.name == status } ?: LiftingStatus.active,
    note = note
)

fun LiftingBatch.toEntity() = LiftingBatchEntity(
    id = id,
    brandId = brandId,
    title = title,
    modelName = modelName,
    supplierName = supplierName,
    liftingDate = Fmt.dateIso(liftingDateMillis),
    liftedQty = liftedQty,
    unitBuyPrice = unitBuyPrice,
    totalBuyCost = totalBuyCost,
    extraExpense = extraExpense,
    instantRebate = instantRebate,
    priceDropLoss = priceDropLoss,
    soldQtyOverride = soldQtyOverride,
    directSalesRevenue = directSalesRevenue,
    claimedBonus = claimedBonus,
    actionId = actionId,
    status = status.name,
    note = note
)

@Entity(tableName = "offer_actions")
data class OfferActionEntity(
    @PrimaryKey @ColumnInfo(name = "id") val id: String,
    @ColumnInfo(name = "brand_id") val brandId: String,
    @ColumnInfo(name = "title") val title: String,
    @ColumnInfo(name = "category") val category: String = OfferActionCategory.salesSlab.name,
    @ColumnInfo(name = "period_label") val periodLabel: String = "",
    @ColumnInfo(name = "start_date") val startDate: String,
    @ColumnInfo(name = "end_date") val endDate: String? = null,
    @ColumnInfo(name = "target_qty") val targetQty: Int = 0,
    @ColumnInfo(name = "achieved_qty_override") val achievedQtyOverride: Int = 0,
    @ColumnInfo(name = "target_amount") val targetAmount: Double = 0.0,
    @ColumnInfo(name = "achieved_amount_override") val achievedAmountOverride: Double = 0.0,
    @ColumnInfo(name = "expected_reward_amount") val expectedRewardAmount: Double = 0.0,
    @ColumnInfo(name = "received_reward_amount") val receivedRewardAmount: Double = 0.0,
    @ColumnInfo(name = "action_cost") val actionCost: Double = 0.0,
    @ColumnInfo(name = "status") val status: String = OfferActionStatus.inProgress.name,
    @ColumnInfo(name = "what_happened_note") val whatHappenedNote: String = ""
)

fun OfferActionEntity.toDomain() = OfferAction(
    id = id,
    brandId = brandId,
    title = title,
    category = OfferActionCategory.entries.firstOrNull { it.name == category } ?: OfferActionCategory.salesSlab,
    periodLabel = periodLabel,
    startDateMillis = Fmt.parseIsoToMillis(startDate),
    endDateMillis = endDate?.let { Fmt.parseIsoToMillis(it) },
    targetQty = targetQty,
    achievedQtyOverride = achievedQtyOverride,
    targetAmount = targetAmount,
    achievedAmountOverride = achievedAmountOverride,
    expectedRewardAmount = expectedRewardAmount,
    receivedRewardAmount = receivedRewardAmount,
    actionCost = actionCost,
    status = OfferActionStatus.entries.firstOrNull { it.name == status } ?: OfferActionStatus.inProgress,
    whatHappenedNote = whatHappenedNote
)

fun OfferAction.toEntity() = OfferActionEntity(
    id = id,
    brandId = brandId,
    title = title,
    category = category.name,
    periodLabel = periodLabel,
    startDate = Fmt.dateIso(startDateMillis),
    endDate = endDateMillis?.let { Fmt.dateIso(it) },
    targetQty = targetQty,
    achievedQtyOverride = achievedQtyOverride,
    targetAmount = targetAmount,
    achievedAmountOverride = achievedAmountOverride,
    expectedRewardAmount = expectedRewardAmount,
    receivedRewardAmount = receivedRewardAmount,
    actionCost = actionCost,
    status = status.name,
    whatHappenedNote = whatHappenedNote
)

@Entity(
    tableName = "monthly_target_snapshots",
    indices = [Index(value = ["month_label"]), Index(value = ["brand_id"])]
)
data class MonthlyTargetSnapshotEntity(
    @PrimaryKey @ColumnInfo(name = "id") val id: String,
    @ColumnInfo(name = "month_label") val monthLabel: String,
    @ColumnInfo(name = "brand_id") val brandId: String,
    @ColumnInfo(name = "target_qty") val targetQty: Int = 0,
    @ColumnInfo(name = "achieved_qty") val achievedQty: Int = 0,
    @ColumnInfo(name = "target_amount") val targetAmount: Double = 0.0,
    @ColumnInfo(name = "achieved_amount") val achievedAmount: Double = 0.0,
    @ColumnInfo(name = "archived_at") val archivedAtMillis: Long = System.currentTimeMillis()
)

fun MonthlyTargetSnapshotEntity.toDomain() = MonthlyTargetSnapshot(
    id = id,
    monthLabel = monthLabel,
    brandId = brandId,
    targetQty = targetQty,
    achievedQty = achievedQty,
    targetAmount = targetAmount,
    achievedAmount = achievedAmount,
    archivedAtMillis = archivedAtMillis
)

fun MonthlyTargetSnapshot.toEntity() = MonthlyTargetSnapshotEntity(
    id = id,
    monthLabel = monthLabel,
    brandId = brandId,
    targetQty = targetQty,
    achievedQty = achievedQty,
    targetAmount = targetAmount,
    achievedAmount = achievedAmount,
    archivedAtMillis = archivedAtMillis
)

@Entity(
    tableName = "stock_items",
    indices = [Index(value = ["brand_id"]), Index(value = ["imei"])]
)
data class StockItemEntity(
    @PrimaryKey @ColumnInfo(name = "id") val id: String,
    @ColumnInfo(name = "brand_id") val brandId: String,
    @ColumnInfo(name = "model") val model: String,
    @ColumnInfo(name = "variant") val variant: String = "",
    @ColumnInfo(name = "imei") val imei: String = "",
    @ColumnInfo(name = "buy_price") val buyPrice: Double = 0.0,
    @ColumnInfo(name = "lifting_id") val liftingId: String = "",
    @ColumnInfo(name = "status") val status: String = StockStatus.inStock.name,
    @ColumnInfo(name = "sold_sale_id") val soldSaleId: String = "",
    @ColumnInfo(name = "note") val note: String = "",
    @ColumnInfo(name = "added_at") val addedAtMillis: Long = System.currentTimeMillis(),
    @ColumnInfo(name = "sold_at") val soldAtMillis: Long? = null
)

fun StockItemEntity.toDomain() = StockItem(
    id = id,
    brandId = brandId,
    model = model,
    variant = variant,
    imei = imei,
    buyPrice = buyPrice,
    liftingId = liftingId,
    status = StockStatus.entries.firstOrNull { it.name == status } ?: StockStatus.inStock,
    soldSaleId = soldSaleId,
    note = note,
    addedAtMillis = addedAtMillis,
    soldAtMillis = soldAtMillis
)

fun StockItem.toEntity() = StockItemEntity(
    id = id,
    brandId = brandId,
    model = model,
    variant = variant,
    imei = imei,
    buyPrice = buyPrice,
    liftingId = liftingId,
    status = status.name,
    soldSaleId = soldSaleId,
    note = note,
    addedAtMillis = addedAtMillis,
    soldAtMillis = soldAtMillis
)
