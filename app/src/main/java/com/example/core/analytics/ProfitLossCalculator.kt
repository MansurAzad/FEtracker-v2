package com.example.core.analytics

import com.example.core.constants.kBrands
import com.example.data.model.Claim
import com.example.data.model.ClaimStatus
import com.example.data.model.DailySale
import com.example.data.model.InstallmentSale
import com.example.data.model.LiftingBatch
import com.example.data.model.LiftingStatus
import com.example.data.model.OfferAction
import com.example.data.model.OfferActionCategory
import com.example.data.model.OfferActionStatus
import java.time.Instant
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

enum class SalePnLStatus {
    PROFIT,
    LOSS,
    BREAKEVEN,
    MISSING_COST;

    val labelBn: String
        get() = when (this) {
            PROFIT -> "লাভ"
            LOSS -> "লস"
            BREAKEVEN -> "সমান-সমান"
            MISSING_COST -> "কেনা দাম নেই"
        }
}

data class SaleItemPnL(
    val id: String,
    val isInstallment: Boolean,
    val brandId: String,
    val model: String,
    val imei: String,
    val customerName: String,
    val paymentOrPartner: String,
    val dateMillis: Long,
    val quantity: Int,
    val revenue: Double,
    val effectiveUnitCost: Double,
    val extraCost: Double,
    val totalCost: Double,
    val netProfit: Double,
    val marginPercent: Double,
    val realizedCashIn: Double,
    val realizedProfit: Double,
    val liftingId: String,
    val status: SalePnLStatus
)

data class ProductModelPnL(
    val key: String,
    val brandId: String,
    val modelName: String,
    val dailyQty: Int,
    val emiQty: Int,
    val totalQty: Int,
    val costTrackedQty: Int,
    val missingCostQty: Int,
    val totalRevenue: Double,
    val trackedRevenue: Double,
    val totalCost: Double,
    val netProfit: Double,
    val avgProfitPerUnit: Double,
    val marginPercent: Double
) {
    val hasCostTracking: Boolean
        get() = costTrackedQty > 0
}

data class LiftingPnL(
    val batch: LiftingBatch,
    val linkedDailyCount: Int,
    val linkedEmiCount: Int,
    val linkedSoldQty: Int,
    val totalSoldQty: Int,
    val remainingQty: Int,
    val linkedRevenue: Double,
    val totalRevenue: Double,
    val soldUnitsCost: Double,
    val batchAdjustmentsNet: Double,
    val soldUnitsNetProfit: Double,
    val batchCashflowNet: Double,
    val remainingStockValue: Double,
    val projectedBatchProfit: Double,
    val roiPercent: Double
) {
    val isLoss: Boolean
        get() = soldUnitsNetProfit < -0.5 || batch.status == LiftingStatus.closedLoss
}

data class OfferActionPnL(
    val action: OfferAction,
    val linkedLiftingsCount: Int,
    val linkedLiftedQty: Int,
    val linkedSoldQty: Int,
    val effectiveAchievedQty: Int,
    val remainingQty: Int,
    val effectiveAchievedAmount: Double,
    val qtyProgress: Float,
    val achievementPercent: Double,
    val linkedSalesRevenue: Double,
    val linkedSalesProfit: Double,
    val directActionNet: Double,
    val combinedActionNetProfit: Double,
    val rewardPending: Double,
    val outcomeSummaryBn: String
)

data class BrandPnLSummary(
    val brandId: String,
    val soldQty: Int,
    val missingCostCount: Int,
    val revenue: Double,
    val cost: Double,
    val productProfit: Double,
    val approvedPaidClaims: Double,
    val liftingAdjustments: Double,
    val actionNet: Double,
    val netProfit: Double,
    val activeActionsCount: Int,
    val achievedActionsCount: Int,
    val missedActionsCount: Int
)

data class PeriodPnLSummary(
    val monthKey: String,
    val monthLabelBn: String,
    val soldQty: Int,
    val revenue: Double,
    val cost: Double,
    val productProfit: Double,
    val approvedPaidClaims: Double,
    val liftingNetAdjustment: Double,
    val actionNet: Double,
    val netProfit: Double,
    val totalActions: Int,
    val achievedActions: Int,
    val missedActions: Int
)

data class OverallPnLSummary(
    val totalDailySalesRevenue: Double,
    val totalDailySalesCost: Double,
    val dailySalesProfit: Double,
    val totalInstallmentRevenue: Double,
    val totalInstallmentCost: Double,
    val installmentProfit: Double,
    val installmentRealizedProfit: Double,
    val totalSalesRevenue: Double,
    val totalProductCost: Double,
    val grossProductProfit: Double,
    val missingCostEntriesCount: Int,
    val costTrackedEntriesCount: Int,
    val approvedPaidClaimsBonus: Double,
    val pendingClaimsPotential: Double,
    val totalLiftingInvestment: Double,
    val totalLiftingSoldProfit: Double,
    val totalLiftingRemainingStockValue: Double,
    val liftingUnlinkedNetContribution: Double,
    val totalExpectedActionRewards: Double,
    val totalReceivedActionRewards: Double,
    val totalActionCosts: Double,
    val actionDirectNet: Double,
    val totalNetProfit: Double,
    val totalProfitMarginPercent: Double
)

object ProfitLossCalculator {

    fun computeSaleItems(
        dailySales: List<DailySale>,
        installmentSales: List<InstallmentSale>,
        liftingBatches: List<LiftingBatch>
    ): List<SaleItemPnL> {
        val batchMap = liftingBatches.associateBy { it.id }

        val dailyItems = dailySales.map { sale ->
            val batch = batchMap[sale.liftingId]
            val unitCost = if (sale.costPrice > 0.0) sale.costPrice else (batch?.effectiveUnitCost ?: 0.0)
            val hasCost = unitCost > 0.0
            val qty = sale.quantity.coerceAtLeast(1)
            val totalCost = if (hasCost) (unitCost * qty) + sale.extraCost else 0.0
            val profit = if (hasCost) sale.totalAmount - totalCost else 0.0
            val margin = if (hasCost && totalCost > 0.0) (profit / totalCost * 100.0) else 0.0
            val status = when {
                !hasCost -> SalePnLStatus.MISSING_COST
                profit > 0.5 -> SalePnLStatus.PROFIT
                profit < -0.5 -> SalePnLStatus.LOSS
                else -> SalePnLStatus.BREAKEVEN
            }
            SaleItemPnL(
                id = sale.id,
                isInstallment = false,
                brandId = sale.brandId,
                model = sale.model,
                imei = sale.imei,
                customerName = sale.customerName,
                paymentOrPartner = sale.paymentMethod,
                dateMillis = sale.saleDateMillis,
                quantity = qty,
                revenue = sale.totalAmount,
                effectiveUnitCost = unitCost,
                extraCost = sale.extraCost,
                totalCost = totalCost,
                netProfit = profit,
                marginPercent = margin,
                realizedCashIn = sale.totalAmount,
                realizedProfit = profit,
                liftingId = sale.liftingId,
                status = status
            )
        }

        val emiItems = installmentSales.map { sale ->
            val batch = batchMap[sale.liftingId]
            val unitCost = if (sale.costPrice > 0.0) sale.costPrice else (batch?.effectiveUnitCost ?: 0.0)
            val hasCost = unitCost > 0.0
            val totalCost = if (hasCost) unitCost + sale.extraCost else 0.0
            val profit = if (hasCost) sale.totalPrice - totalCost else 0.0
            val margin = if (hasCost && totalCost > 0.0) (profit / totalCost * 100.0) else 0.0
            val realizedProfit = if (hasCost) sale.realizedCashIn - totalCost else 0.0
            val status = when {
                !hasCost -> SalePnLStatus.MISSING_COST
                profit > 0.5 -> SalePnLStatus.PROFIT
                profit < -0.5 -> SalePnLStatus.LOSS
                else -> SalePnLStatus.BREAKEVEN
            }
            SaleItemPnL(
                id = sale.id,
                isInstallment = true,
                brandId = sale.brandId,
                model = sale.model,
                imei = sale.imei,
                customerName = sale.customerName,
                paymentOrPartner = if (sale.partnerId == "other") sale.customPartnerName.ifBlank { "অন্যান্য" } else sale.partnerId,
                dateMillis = sale.saleDateMillis,
                quantity = 1,
                revenue = sale.totalPrice,
                effectiveUnitCost = unitCost,
                extraCost = sale.extraCost,
                totalCost = totalCost,
                netProfit = profit,
                marginPercent = margin,
                realizedCashIn = sale.realizedCashIn,
                realizedProfit = realizedProfit,
                liftingId = sale.liftingId,
                status = status
            )
        }

        return (dailyItems + emiItems).sortedByDescending { it.dateMillis }
    }

    fun computeProductModels(saleItems: List<SaleItemPnL>): List<ProductModelPnL> {
        return saleItems
            .groupBy { "${it.brandId}::${it.model.trim().lowercase(Locale.getDefault())}" }
            .map { (key, items) ->
                val first = items.first()
                val dailyQty = items.filter { !it.isInstallment }.sumOf { it.quantity }
                val emiQty = items.filter { it.isInstallment }.sumOf { it.quantity }
                val totalQty = dailyQty + emiQty
                val tracked = items.filter { it.status != SalePnLStatus.MISSING_COST }
                val costTrackedQty = tracked.sumOf { it.quantity }
                val missingCostQty = (totalQty - costTrackedQty).coerceAtLeast(0)
                val totalRevenue = items.sumOf { it.revenue }
                val trackedRevenue = tracked.sumOf { it.revenue }
                val totalCost = tracked.sumOf { it.totalCost }
                val netProfit = tracked.sumOf { it.netProfit }
                val avgProfit = if (costTrackedQty > 0) netProfit / costTrackedQty else 0.0
                val margin = if (totalCost > 0.0) (netProfit / totalCost * 100.0) else 0.0

                ProductModelPnL(
                    key = key,
                    brandId = first.brandId,
                    modelName = first.model.trim().ifBlank { "অনির্দিষ্ট মডেল" },
                    dailyQty = dailyQty,
                    emiQty = emiQty,
                    totalQty = totalQty,
                    costTrackedQty = costTrackedQty,
                    missingCostQty = missingCostQty,
                    totalRevenue = totalRevenue,
                    trackedRevenue = trackedRevenue,
                    totalCost = totalCost,
                    netProfit = netProfit,
                    avgProfitPerUnit = avgProfit,
                    marginPercent = margin
                )
            }
            .sortedWith(compareByDescending<ProductModelPnL> { it.hasCostTracking }.thenByDescending { it.netProfit })
    }

    fun computeLiftingPnLs(
        liftingBatches: List<LiftingBatch>,
        saleItems: List<SaleItemPnL>
    ): List<LiftingPnL> {
        val byLifting = saleItems.filter { it.liftingId.isNotBlank() }.groupBy { it.liftingId }
        return liftingBatches.map { batch ->
            val linked = byLifting[batch.id].orEmpty()
            val linkedDailyCount = linked.count { !it.isInstallment }
            val linkedEmiCount = linked.count { it.isInstallment }
            val linkedSoldQty = linked.sumOf { it.quantity }
            val totalSoldQty = linkedSoldQty + batch.soldQtyOverride.coerceAtLeast(0)
            val remainingQty = (batch.liftedQty - totalSoldQty).coerceAtLeast(0)

            val linkedRevenue = linked.sumOf { it.revenue }
            val totalRevenue = linkedRevenue + batch.directSalesRevenue
            val linkedCost = linked.sumOf { it.totalCost }
            val directSoldCost = batch.soldQtyOverride.coerceAtLeast(0) * batch.effectiveUnitCost
            val soldUnitsCost = linkedCost + directSoldCost

            val batchAdjustmentsNet = batch.instantRebate + batch.claimedBonus - batch.extraExpense - batch.priceDropLoss
            val soldUnitsNetProfit = (totalRevenue - soldUnitsCost) + batchAdjustmentsNet

            val batchCashflowNet = (totalRevenue + batch.claimedBonus) - batch.netInvestment
            val remainingStockValue = remainingQty * batch.effectiveUnitCost
            val projectedBatchProfit = batchCashflowNet + remainingStockValue
            val roi = if (batch.netInvestment > 0.0) (projectedBatchProfit / batch.netInvestment * 100.0) else 0.0

            LiftingPnL(
                batch = batch,
                linkedDailyCount = linkedDailyCount,
                linkedEmiCount = linkedEmiCount,
                linkedSoldQty = linkedSoldQty,
                totalSoldQty = totalSoldQty,
                remainingQty = remainingQty,
                linkedRevenue = linkedRevenue,
                totalRevenue = totalRevenue,
                soldUnitsCost = soldUnitsCost,
                batchAdjustmentsNet = batchAdjustmentsNet,
                soldUnitsNetProfit = soldUnitsNetProfit,
                batchCashflowNet = batchCashflowNet,
                remainingStockValue = remainingStockValue,
                projectedBatchProfit = projectedBatchProfit,
                roiPercent = roi
            )
        }.sortedByDescending { it.batch.liftingDateMillis }
    }

    fun computeOfferActionPnLs(
        offerActions: List<OfferAction>,
        liftingPnLs: List<LiftingPnL>
    ): List<OfferActionPnL> {
        val liftingsByAction = liftingPnLs.filter { it.batch.actionId.isNotBlank() }.groupBy { it.batch.actionId }
        return offerActions.map { action ->
            val linked = liftingsByAction[action.id].orEmpty()
            val linkedLiftedQty = linked.sumOf { it.batch.liftedQty }
            val linkedSoldQty = linked.sumOf { it.totalSoldQty }
            val linkedRevenue = linked.sumOf { it.totalRevenue }
            val linkedProfit = linked.sumOf { it.soldUnitsNetProfit }

            val effectiveQty = when (action.category) {
                OfferActionCategory.liftingTarget -> linkedLiftedQty + action.achievedQtyOverride
                else -> linkedSoldQty + action.achievedQtyOverride
            }
            val remainingQty = if (action.targetQty > 0) (action.targetQty - effectiveQty).coerceAtLeast(0) else 0
            val effectiveAmount = linkedRevenue + action.achievedAmountOverride

            val progress = when {
                action.targetQty > 0 -> (effectiveQty.toFloat() / action.targetQty.toFloat()).coerceIn(0f, 1f)
                action.targetAmount > 0.0 -> (effectiveAmount / action.targetAmount).toFloat().coerceIn(0f, 1f)
                else -> if (action.status == OfferActionStatus.achieved || action.status == OfferActionStatus.settled) 1f else 0f
            }
            val pct = when {
                action.targetQty > 0 -> (effectiveQty.toDouble() / action.targetQty.toDouble()) * 100.0
                action.targetAmount > 0.0 -> (effectiveAmount / action.targetAmount) * 100.0
                else -> if (action.status == OfferActionStatus.achieved || action.status == OfferActionStatus.settled) 100.0 else 0.0
            }

            val directNet = action.receivedRewardAmount - action.actionCost
            val combinedNet = linkedProfit + directNet
            val rewardPending = (action.expectedRewardAmount - action.receivedRewardAmount).coerceAtLeast(0.0)

            val outcomeSummary = buildString {
                if (action.targetQty > 0) {
                    if (effectiveQty >= action.targetQty) {
                        append("টার্গেট অর্জিত ($effectiveQty/${action.targetQty} পিস)")
                    } else {
                        append("আরও $remainingQty পিস বাকি ($effectiveQty/${action.targetQty})")
                    }
                } else {
                    append(action.status.labelBn)
                }
                if (rewardPending > 0.0) {
                    append(" • বোনাস বাকি")
                } else if (action.receivedRewardAmount > 0.0) {
                    append(" • বোনাস প্রাপ্ত")
                }
                if (action.whatHappenedNote.isNotBlank()) {
                    append(" — ${action.whatHappenedNote}")
                }
            }

            OfferActionPnL(
                action = action,
                linkedLiftingsCount = linked.size,
                linkedLiftedQty = linkedLiftedQty,
                linkedSoldQty = linkedSoldQty,
                effectiveAchievedQty = effectiveQty,
                remainingQty = remainingQty,
                effectiveAchievedAmount = effectiveAmount,
                qtyProgress = progress,
                achievementPercent = pct,
                linkedSalesRevenue = linkedRevenue,
                linkedSalesProfit = linkedProfit,
                directActionNet = directNet,
                combinedActionNetProfit = combinedNet,
                rewardPending = rewardPending,
                outcomeSummaryBn = outcomeSummary
            )
        }.sortedByDescending { it.action.startDateMillis }
    }

    fun computeOverallSummary(
        saleItems: List<SaleItemPnL>,
        claims: List<Claim>,
        liftingPnLs: List<LiftingPnL>,
        actionPnLs: List<OfferActionPnL>
    ): OverallPnLSummary {
        val dailyTracked = saleItems.filter { !it.isInstallment && it.status != SalePnLStatus.MISSING_COST }
        val emiTracked = saleItems.filter { it.isInstallment && it.status != SalePnLStatus.MISSING_COST }

        val dailyRevAll = saleItems.filter { !it.isInstallment }.sumOf { it.revenue }
        val emiRevAll = saleItems.filter { it.isInstallment }.sumOf { it.revenue }
        val totalRev = dailyRevAll + emiRevAll

        val dailyCost = dailyTracked.sumOf { it.totalCost }
        val dailyProfit = dailyTracked.sumOf { it.netProfit }
        val emiCost = emiTracked.sumOf { it.totalCost }
        val emiProfit = emiTracked.sumOf { it.netProfit }
        val emiRealizedProfit = emiTracked.sumOf { it.realizedProfit }

        val totalCost = dailyCost + emiCost
        val grossProductProfit = dailyProfit + emiProfit

        val missingCost = saleItems.count { it.status == SalePnLStatus.MISSING_COST }
        val trackedCount = saleItems.size - missingCost

        val approvedPaidClaims = claims.filter { it.status != ClaimStatus.pending }.sumOf { it.amount }
        val pendingClaims = claims.filter { it.status == ClaimStatus.pending }.sumOf { it.amount }

        val liftingInvestment = liftingPnLs.sumOf { it.batch.netInvestment }
        val liftingSoldProfit = liftingPnLs.sumOf { it.soldUnitsNetProfit }
        val liftingRemStock = liftingPnLs.sumOf { it.remainingStockValue }
        val liftingUnlinkedContribution = liftingPnLs.sumOf { pnl ->
            val directCost = pnl.batch.soldQtyOverride.coerceAtLeast(0) * pnl.batch.effectiveUnitCost
            (pnl.batch.directSalesRevenue - directCost) + pnl.batchAdjustmentsNet
        }

        val expectedRewards = actionPnLs.sumOf { it.action.expectedRewardAmount }
        val receivedRewards = actionPnLs.sumOf { it.action.receivedRewardAmount }
        val actionCosts = actionPnLs.sumOf { it.action.actionCost }
        val actionDirectNet = receivedRewards - actionCosts

        val totalNetProfit = grossProductProfit + approvedPaidClaims + liftingUnlinkedContribution + actionDirectNet
        val totalTrackedDenominator = totalCost + actionCosts + liftingPnLs.sumOf {
            it.batch.soldQtyOverride.coerceAtLeast(0) * it.batch.effectiveUnitCost + it.batch.extraExpense + it.batch.priceDropLoss
        }
        val marginPct = if (totalTrackedDenominator > 0.0) (totalNetProfit / totalTrackedDenominator * 100.0) else 0.0

        return OverallPnLSummary(
            totalDailySalesRevenue = dailyRevAll,
            totalDailySalesCost = dailyCost,
            dailySalesProfit = dailyProfit,
            totalInstallmentRevenue = emiRevAll,
            totalInstallmentCost = emiCost,
            installmentProfit = emiProfit,
            installmentRealizedProfit = emiRealizedProfit,
            totalSalesRevenue = totalRev,
            totalProductCost = totalCost,
            grossProductProfit = grossProductProfit,
            missingCostEntriesCount = missingCost,
            costTrackedEntriesCount = trackedCount,
            approvedPaidClaimsBonus = approvedPaidClaims,
            pendingClaimsPotential = pendingClaims,
            totalLiftingInvestment = liftingInvestment,
            totalLiftingSoldProfit = liftingSoldProfit,
            totalLiftingRemainingStockValue = liftingRemStock,
            liftingUnlinkedNetContribution = liftingUnlinkedContribution,
            totalExpectedActionRewards = expectedRewards,
            totalReceivedActionRewards = receivedRewards,
            totalActionCosts = actionCosts,
            actionDirectNet = actionDirectNet,
            totalNetProfit = totalNetProfit,
            totalProfitMarginPercent = marginPct
        )
    }

    fun computeBrandSummaries(
        saleItems: List<SaleItemPnL>,
        claims: List<Claim>,
        liftingPnLs: List<LiftingPnL>,
        actionPnLs: List<OfferActionPnL>
    ): List<BrandPnLSummary> {
        return kBrands.map { brand ->
            val bSales = saleItems.filter { it.brandId == brand.id }
            val bTracked = bSales.filter { it.status != SalePnLStatus.MISSING_COST }
            val bClaims = claims.filter { it.brandId == brand.id && it.status != ClaimStatus.pending }.sumOf { it.amount }
            val bLiftings = liftingPnLs.filter { it.batch.brandId == brand.id }
            val bLiftingAdj = bLiftings.sumOf { pnl ->
                val directCost = pnl.batch.soldQtyOverride.coerceAtLeast(0) * pnl.batch.effectiveUnitCost
                (pnl.batch.directSalesRevenue - directCost) + pnl.batchAdjustmentsNet
            }
            val bActions = actionPnLs.filter { it.action.brandId == brand.id }
            val bActionNet = bActions.sumOf { it.directActionNet }
            val productProfit = bTracked.sumOf { it.netProfit }
            val netProfit = productProfit + bClaims + bLiftingAdj + bActionNet

            BrandPnLSummary(
                brandId = brand.id,
                soldQty = bSales.sumOf { it.quantity },
                missingCostCount = bSales.count { it.status == SalePnLStatus.MISSING_COST },
                revenue = bSales.sumOf { it.revenue },
                cost = bTracked.sumOf { it.totalCost },
                productProfit = productProfit,
                approvedPaidClaims = bClaims,
                liftingAdjustments = bLiftingAdj,
                actionNet = bActionNet,
                netProfit = netProfit,
                activeActionsCount = bActions.count { it.action.status == OfferActionStatus.inProgress },
                achievedActionsCount = bActions.count {
                    it.action.status == OfferActionStatus.achieved || it.action.status == OfferActionStatus.settled
                },
                missedActionsCount = bActions.count { it.action.status == OfferActionStatus.missed }
            )
        }
    }

    fun computePeriodSummaries(
        saleItems: List<SaleItemPnL>,
        claims: List<Claim>,
        liftingPnLs: List<LiftingPnL>,
        actionPnLs: List<OfferActionPnL>
    ): List<PeriodPnLSummary> {
        val zone = ZoneId.systemDefault()
        fun ym(millis: Long): YearMonth = Instant.ofEpochMilli(millis).atZone(zone).toLocalDate().let {
            YearMonth.of(it.year, it.month)
        }

        val months = mutableSetOf<YearMonth>()
        saleItems.forEach { months += ym(it.dateMillis) }
        claims.forEach { months += ym(it.dateMillis) }
        liftingPnLs.forEach { months += ym(it.batch.liftingDateMillis) }
        actionPnLs.forEach { months += ym(it.action.endDateMillis ?: it.action.startDateMillis) }

        val formatter = DateTimeFormatter.ofPattern("MMMM yyyy", Locale.ENGLISH)

        return months.sortedDescending().map { month ->
            val mSales = saleItems.filter { ym(it.dateMillis) == month }
            val mTracked = mSales.filter { it.status != SalePnLStatus.MISSING_COST }
            val mClaims = claims.filter { ym(it.dateMillis) == month && it.status != ClaimStatus.pending }.sumOf { it.amount }
            val mLiftings = liftingPnLs.filter { ym(it.batch.liftingDateMillis) == month }
            val mLiftingAdj = mLiftings.sumOf { pnl ->
                val directCost = pnl.batch.soldQtyOverride.coerceAtLeast(0) * pnl.batch.effectiveUnitCost
                (pnl.batch.directSalesRevenue - directCost) + pnl.batchAdjustmentsNet
            }
            val mActions = actionPnLs.filter { ym(it.action.endDateMillis ?: it.action.startDateMillis) == month }
            val mActionNet = mActions.sumOf { it.directActionNet }
            val productProfit = mTracked.sumOf { it.netProfit }
            val netProfit = productProfit + mClaims + mLiftingAdj + mActionNet

            PeriodPnLSummary(
                monthKey = month.toString(),
                monthLabelBn = banglaMonthLabel(month, formatter),
                soldQty = mSales.sumOf { it.quantity },
                revenue = mSales.sumOf { it.revenue },
                cost = mTracked.sumOf { it.totalCost },
                productProfit = productProfit,
                approvedPaidClaims = mClaims,
                liftingNetAdjustment = mLiftingAdj,
                actionNet = mActionNet,
                netProfit = netProfit,
                totalActions = mActions.size,
                achievedActions = mActions.count {
                    it.action.status == OfferActionStatus.achieved || it.action.status == OfferActionStatus.settled
                },
                missedActions = mActions.count { it.action.status == OfferActionStatus.missed }
            )
        }
    }

    private fun banglaMonthLabel(ym: YearMonth, fallback: DateTimeFormatter): String {
        val monthBn = when (ym.monthValue) {
            1 -> "জানুয়ারি"
            2 -> "ফেব্রুয়ারি"
            3 -> "মার্চ"
            4 -> "এপ্রিল"
            5 -> "মে"
            6 -> "জুন"
            7 -> "জুলাই"
            8 -> "আগস্ট"
            9 -> "সেপ্টেম্বর"
            10 -> "অক্টোবর"
            11 -> "নভেম্বর"
            12 -> "ডিসেম্বর"
            else -> ym.format(fallback)
        }
        return "$monthBn ${ym.year}"
    }
}
