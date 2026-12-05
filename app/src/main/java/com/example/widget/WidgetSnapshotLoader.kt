package com.example.widget

import android.content.Context
import com.example.core.analytics.ProfitLossCalculator
import com.example.core.constants.brandById
import com.example.core.constants.kBrands
import com.example.core.security.AppPermission
import com.example.core.security.RoleAccessControl
import com.example.core.utils.Fmt
import com.example.data.model.AppPreferences
import com.example.data.model.CashEntryType
import com.example.data.model.ClaimStatus
import com.example.data.model.CloudSessionState
import com.example.data.model.CloudSyncStatus
import com.example.data.model.ShopProfile
import com.example.data.model.StockStatus
import com.example.data.model.UserRole
import com.example.data.repository.TrackerRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlin.math.abs

data class WidgetBrandTargetRow(
    val brandId: String,
    val brandName: String,
    val achievedQty: Int,
    val targetQty: Int,
    val progress: Float
)

data class WidgetInstallmentDueRow(
    val saleId: String,
    val customerName: String,
    val model: String,
    val outstandingAmount: Double,
    val isOverdue: Boolean,
    val daysSinceSale: Int
)

data class WidgetBrandStockRow(
    val brandId: String,
    val brandName: String,
    val inStockCount: Int
)

data class WidgetReminderRow(
    val id: String,
    val title: String,
    val brandName: String,
    val dueLabel: String,
    val completed: Boolean
)

data class WidgetSnapshot(
    val shopProfile: ShopProfile,
    val appPrefs: AppPreferences,
    val cloudSession: CloudSessionState,
    val pendingOutboxCount: Int,
    val isActiveAccount: Boolean,
    val canViewProfitLoss: Boolean,
    val canViewCashBook: Boolean,
    val maskSensitive: Boolean,
    // 1. Today Sales
    val todayDailyCount: Int,
    val todayDailyQty: Int,
    val todayDailyAmount: Double,
    val todayEmiCount: Int,
    val todayEmiAmount: Double,
    val todayCombinedAmount: Double,
    val allTimeDailyAmount: Double,
    // 2. Monthly Targets
    val totalAchievedQty: Int,
    val totalTargetQty: Int,
    val overallTargetProgress: Float,
    val totalAchievedAmount: Double,
    val totalTargetAmount: Double,
    val topBrandTargets: List<WidgetBrandTargetRow>,
    // 3. Scanner
    val totalScanCount: Int,
    val lastScanHeadline: String,
    val lastScanValue: String,
    val lastScanTimeLabel: String,
    // 4. P&L
    val netProfit: Double,
    val profitMarginPercent: Double,
    val grossProductProfit: Double,
    val liftingAdjustmentNet: Double,
    val actionDirectNet: Double,
    val missingCostEntriesCount: Int,
    // 5. Installment Alert
    val pendingInstallmentCount: Int,
    val overdueInstallmentCount: Int,
    val totalPartnerDue: Double,
    val totalPartnerReceived: Double,
    val totalPartnerOutstanding: Double,
    val urgentInstallments: List<WidgetInstallmentDueRow>,
    // 6. Cash Book
    val cashBookBalance: Double,
    val todayCashIn: Double,
    val todayCashOut: Double,
    val totalCashEntriesCount: Int,
    // 7. Stock Counter
    val inStockCount: Int,
    val soldStockCount: Int,
    val inStockValue: Double,
    val topStockBrands: List<WidgetBrandStockRow>,
    // 8. Incentives & Claims
    val autoEstimatedIncentive: Double,
    val pendingClaimsCount: Int,
    val pendingClaimsAmount: Double,
    val approvedClaimsAmount: Double,
    val paidClaimsAmount: Double,
    // 9. Reminders & Alerts
    val openCustomRemindersCount: Int,
    val totalAlertBadgeCount: Int,
    val upcomingReminders: List<WidgetReminderRow>,
    // 10. Sync & Metadata
    val updatedAtLabel: String
)

object WidgetSnapshotLoader {

    suspend fun load(
        context: Context,
        repo: TrackerRepository = TrackerRepository(context.applicationContext ?: context)
    ): WidgetSnapshot = withContext(Dispatchers.IO) {
        val targets = repo.targets.first()
        val stockItems = repo.stockItems.first()
        val incentives = repo.incentives.first()
        val claims = repo.claims.first()
        val dailySales = repo.dailySales.first()
        val installmentSales = repo.installmentSales.first()
        val scanHistory = repo.scanHistory.first()
        val liftingBatches = repo.liftingBatches.first()
        val offerActions = repo.offerActions.first()
        val reminders = repo.reminders.first()
        val cashEntries = repo.cashBookEntries.first()
        val shopProfile = repo.shopProfile.first()
        val appPrefs = repo.appPreferences.first()
        val cloudSession = repo.cloudSessionState.first()
        val pendingOutbox = repo.pendingOutboxCount.first()

        val overrides = RoleAccessControl.decodeOverridesJson(appPrefs.activeStaffPermissionsJson)
        val perms = RoleAccessControl.resolvePermissions(
            role = appPrefs.activeRole,
            overrides = overrides,
            isActive = appPrefs.activeUserIsActive
        )
        val isActiveAccount = appPrefs.activeUserIsActive
        val canViewPnL = isActiveAccount && (AppPermission.VIEW_PROFIT_LOSS in perms)
        val canViewCashBook = isActiveAccount && (AppPermission.VIEW_CASH_BOOK in perms)
        val maskSensitive = !isActiveAccount || appPrefs.widgetMaskSensitive

        val zone = ZoneId.systemDefault()
        val today = LocalDate.now(zone)
        val todayStartMillis = today.atStartOfDay(zone).toInstant().toEpochMilli()
        val tomorrowStartMillis = today.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()
        fun isToday(millis: Long): Boolean = millis in todayStartMillis until tomorrowStartMillis

        // 1. Today's Sales
        val todayDaily = dailySales.filter { isToday(it.saleDateMillis) }
        val todayEmi = installmentSales.filter { isToday(it.saleDateMillis) }
        val todayDailyAmt = todayDaily.sumOf { it.totalAmount }
        val todayEmiAmt = todayEmi.sumOf { it.totalPrice }

        // 2. Targets
        val totalAchQty = targets.sumOf { it.achievedQty }
        val totalTgtQty = targets.sumOf { it.targetQty }
        val overallProgress = if (totalTgtQty <= 0) 0f else (totalAchQty.toFloat() / totalTgtQty.toFloat()).coerceIn(0f, 1f)
        val sortedTargets = targets
            .sortedWith(compareByDescending<com.example.data.model.BrandTarget> { it.targetQty > 0 }
                .thenByDescending { it.achievedQty }
                .thenByDescending { it.targetQty })
            .map { t ->
                val b = brandById(t.brandId)
                WidgetBrandTargetRow(
                    brandId = t.brandId,
                    brandName = b.name,
                    achievedQty = t.achievedQty,
                    targetQty = t.targetQty,
                    progress = t.progress
                )
            }

        // 3. Scanner
        val lastScan = scanHistory.maxByOrNull { it.scannedAtMillis }

        // 4. P&L
        val saleItemsPnL = ProfitLossCalculator.computeSaleItems(dailySales, installmentSales, liftingBatches)
        val liftingPnLs = ProfitLossCalculator.computeLiftingPnLs(liftingBatches, saleItemsPnL)
        val actionPnLs = ProfitLossCalculator.computeOfferActionPnLs(offerActions, liftingPnLs)
        val pnlSummary = ProfitLossCalculator.computeOverallSummary(saleItemsPnL, claims, liftingPnLs, actionPnLs)

        // 5. Installments
        val nowMillis = System.currentTimeMillis()
        val pendingInstallments = installmentSales.filter { !it.isSettled }
        val overdueInstallments = pendingInstallments.filter { it.isOverdue(nowMillis) }
        val urgentInstallments = pendingInstallments
            .sortedWith(
                compareByDescending<com.example.data.model.InstallmentSale> { it.isOverdue(nowMillis) }
                    .thenByDescending { it.partnerOutstanding }
            )
            .take(4)
            .map { sale ->
                WidgetInstallmentDueRow(
                    saleId = sale.id,
                    customerName = sale.customerName.ifBlank { "অজ্ঞাত ক্রেতা" },
                    model = sale.model.ifBlank { brandById(sale.brandId).name },
                    outstandingAmount = sale.partnerOutstanding,
                    isOverdue = sale.isOverdue(nowMillis),
                    daysSinceSale = sale.daysSinceSale(nowMillis)
                )
            }

        // 6. Cash Book
        val totalIn = cashEntries.filter { it.type == CashEntryType.CASH_IN }.sumOf { it.amount }
        val totalOut = cashEntries.filter { it.type == CashEntryType.CASH_OUT }.sumOf { it.amount }
        val todayIn = cashEntries.filter { it.type == CashEntryType.CASH_IN && isToday(it.entryDateMillis) }.sumOf { it.amount }
        val todayOut = cashEntries.filter { it.type == CashEntryType.CASH_OUT && isToday(it.entryDateMillis) }.sumOf { it.amount }

        // 7. Stock
        val inStockList = stockItems.filter { it.status == StockStatus.inStock }
        val stockBrandMap = inStockList.groupingBy { it.brandId }.eachCount()
        val stockRows = kBrands
            .map { b -> WidgetBrandStockRow(b.id, b.name, stockBrandMap[b.id] ?: 0) }
            .filter { it.inStockCount > 0 }
            .sortedByDescending { it.inStockCount }
            .ifEmpty {
                kBrands.take(4).map { b -> WidgetBrandStockRow(b.id, b.name, 0) }
            }

        // 8. Incentives & Claims
        val targetMap = targets.associateBy { it.brandId }
        val estimatedIncentive = incentives.sumOf { rule ->
            val ach = targetMap[rule.brandId]?.achievedQty ?: 0
            rule.estimatedPayout(ach)
        }
        val pendingClaims = claims.filter { it.status == ClaimStatus.pending }
        val approvedClaims = claims.filter { it.status == ClaimStatus.approved }
        val paidClaims = claims.filter { it.status == ClaimStatus.paid }

        // 9. Reminders
        val openReminders = reminders
            .filter { !it.completed }
            .sortedBy { it.dueAtMillis }
        val reminderRows = reminders
            .sortedWith(compareBy<com.example.data.model.ReminderItem> { it.completed }.thenBy { it.dueAtMillis })
            .take(5)
            .map { r ->
                val bName = if (r.brandId.isNotBlank()) brandById(r.brandId).name else r.category.labelBn
                WidgetReminderRow(
                    id = r.id,
                    title = r.title,
                    brandName = bName,
                    dueLabel = Fmt.date(r.dueAtMillis),
                    completed = r.completed
                )
            }

        WidgetSnapshot(
            shopProfile = shopProfile,
            appPrefs = appPrefs,
            cloudSession = cloudSession,
            pendingOutboxCount = pendingOutbox,
            isActiveAccount = isActiveAccount,
            canViewProfitLoss = canViewPnL,
            canViewCashBook = canViewCashBook,
            maskSensitive = maskSensitive,
            todayDailyCount = todayDaily.size,
            todayDailyQty = todayDaily.sumOf { it.quantity.coerceAtLeast(1) },
            todayDailyAmount = todayDailyAmt,
            todayEmiCount = todayEmi.size,
            todayEmiAmount = todayEmiAmt,
            todayCombinedAmount = todayDailyAmt + todayEmiAmt,
            allTimeDailyAmount = dailySales.sumOf { it.totalAmount },
            totalAchievedQty = totalAchQty,
            totalTargetQty = totalTgtQty,
            overallTargetProgress = overallProgress,
            totalAchievedAmount = targets.sumOf { it.achievedAmount },
            totalTargetAmount = targets.sumOf { it.targetAmount },
            topBrandTargets = sortedTargets,
            totalScanCount = scanHistory.size,
            lastScanHeadline = lastScan?.headlineBn?.ifBlank { lastScan.semanticType } ?: "স্ক্যান ইতিহাস খালি",
            lastScanValue = lastScan?.rawValue ?: "প্রথম কোড স্ক্যান করুন",
            lastScanTimeLabel = lastScan?.let { Fmt.dateTime(it.scannedAtMillis) } ?: "",
            netProfit = pnlSummary.totalNetProfit,
            profitMarginPercent = pnlSummary.totalProfitMarginPercent,
            grossProductProfit = pnlSummary.grossProductProfit,
            liftingAdjustmentNet = pnlSummary.liftingUnlinkedNetContribution,
            actionDirectNet = pnlSummary.actionDirectNet,
            missingCostEntriesCount = pnlSummary.missingCostEntriesCount,
            pendingInstallmentCount = pendingInstallments.size,
            overdueInstallmentCount = overdueInstallments.size,
            totalPartnerDue = installmentSales.sumOf { it.partnerDue },
            totalPartnerReceived = installmentSales.sumOf { it.partnerReceived },
            totalPartnerOutstanding = installmentSales.sumOf { it.partnerOutstanding },
            urgentInstallments = urgentInstallments,
            cashBookBalance = totalIn - totalOut,
            todayCashIn = todayIn,
            todayCashOut = todayOut,
            totalCashEntriesCount = cashEntries.size,
            inStockCount = inStockList.size,
            soldStockCount = stockItems.count { it.status == StockStatus.sold },
            inStockValue = inStockList.sumOf { it.buyPrice.coerceAtLeast(0.0) },
            topStockBrands = stockRows,
            autoEstimatedIncentive = estimatedIncentive,
            pendingClaimsCount = pendingClaims.size,
            pendingClaimsAmount = pendingClaims.sumOf { it.amount },
            approvedClaimsAmount = approvedClaims.sumOf { it.amount },
            paidClaimsAmount = paidClaims.sumOf { it.amount },
            openCustomRemindersCount = openReminders.size,
            totalAlertBadgeCount = openReminders.size + overdueInstallments.size + pendingClaims.size,
            upcomingReminders = reminderRows,
            updatedAtLabel = Fmt.dateTime(Instant.now().toEpochMilli())
        )
    }

    fun compactTaka(value: Double): String {
        val absVal = abs(value)
        val sign = if (value < -0.5) "-" else ""
        return when {
            absVal >= 10_00_000 -> "${sign}৳%.1fM".format(absVal / 1_000_000.0)
            absVal >= 1_00_000 -> "${sign}৳%.1fL".format(absVal / 1_00_000.0)
            else -> Fmt.taka(value)
        }
    }

    fun syncStatusSummaryBn(session: CloudSessionState, outboxCount: Int): String = when {
        !session.isConfigured -> "ক্লাউড সেটআপ বাকি"
        !session.isSignedIn -> "সাইন-ইন করা নেই (অফলাইন)"
        !session.hasWorkspace -> "শপ ওয়ার্কস্পেস যুক্ত করুন"
        outboxCount > 0 -> "অফলাইন কিউ: $outboxCount বাকি"
        session.syncStatus == CloudSyncStatus.SYNCING -> "সিংক চলছে..."
        session.syncStatus == CloudSyncStatus.ERROR -> "সিংক ত্রুটি — আবার চেষ্টা করুন"
        session.realtimeConnected -> "লাইভ রিয়েলটাইম সিংক চালু"
        else -> session.syncStatus.labelBn
    }

    fun roleShortLabel(role: UserRole): String = when (role) {
        UserRole.OWNER -> "Owner"
        UserRole.MANAGER -> "Manager"
        UserRole.STAFF -> "Staff"
        UserRole.RETAILER -> "Retailer"
    }
}
