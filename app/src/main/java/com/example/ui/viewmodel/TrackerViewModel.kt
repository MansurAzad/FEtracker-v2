package com.example.ui.viewmodel

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.analytics.BrandPnLSummary
import com.example.core.analytics.LiftingPnL
import com.example.core.analytics.OfferActionPnL
import com.example.core.analytics.OverallPnLSummary
import com.example.core.analytics.PeriodPnLSummary
import com.example.core.analytics.ProductModelPnL
import com.example.core.analytics.ProfitLossCalculator
import com.example.core.analytics.SaleItemPnL
import com.example.core.constants.brandById
import com.example.core.utils.Fmt
import com.example.data.backup.BackupService
import com.example.data.backup.ParsedBackup
import com.example.data.model.BrandPolicyNote
import com.example.data.model.BrandTarget
import com.example.data.model.Claim
import com.example.data.model.ClaimStatus
import com.example.data.model.DailySale
import com.example.data.model.IncentiveRule
import com.example.data.model.InstallmentSale
import com.example.data.model.LiftingBatch
import com.example.data.model.OfferAction
import com.example.data.model.ScanHistoryRecord
import com.example.data.model.SettlementReceipt
import com.example.data.model.ShopProfile
import com.example.data.repository.TrackerRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class TrackerUiState(
    val targets: List<BrandTarget> = TrackerRepository.initialTargets(),
    val policyNotes: List<BrandPolicyNote> = emptyList(),
    val incentives: List<IncentiveRule> = emptyList(),
    val claims: List<Claim> = emptyList(),
    val dailySales: List<DailySale> = emptyList(),
    val installmentSales: List<InstallmentSale> = emptyList(),
    val scanHistory: List<ScanHistoryRecord> = emptyList(),
    val liftingBatches: List<LiftingBatch> = emptyList(),
    val offerActions: List<OfferAction> = emptyList(),
    val shopProfile: ShopProfile = ShopProfile(),
    val lastBackupAtMillis: Long? = null,
    val isLoading: Boolean = true,
    val databaseAvailable: Boolean = true,
    val isBusy: Boolean = false
) {
    val receiptCount: Int
        get() = installmentSales.sumOf { it.receipts.size }

    val totalRecordCount: Int
        get() = targets.size +
            incentives.size +
            claims.size +
            dailySales.size +
            installmentSales.size +
            receiptCount +
            scanHistory.size +
            liftingBatches.size +
            offerActions.size +
            policyNotes.count { it.note.isNotBlank() }

    val saleItemPnLs: List<SaleItemPnL> by lazy {
        ProfitLossCalculator.computeSaleItems(dailySales, installmentSales, liftingBatches)
    }

    val productModelPnLs: List<ProductModelPnL> by lazy {
        ProfitLossCalculator.computeProductModels(saleItemPnLs)
    }

    val liftingPnLs: List<LiftingPnL> by lazy {
        ProfitLossCalculator.computeLiftingPnLs(liftingBatches, saleItemPnLs)
    }

    val offerActionPnLs: List<OfferActionPnL> by lazy {
        ProfitLossCalculator.computeOfferActionPnLs(offerActions, liftingPnLs)
    }

    val pnlSummary: OverallPnLSummary by lazy {
        ProfitLossCalculator.computeOverallSummary(saleItemPnLs, claims, liftingPnLs, offerActionPnLs)
    }

    val brandPnLSummaries: List<BrandPnLSummary> by lazy {
        ProfitLossCalculator.computeBrandSummaries(saleItemPnLs, claims, liftingPnLs, offerActionPnLs)
    }

    val periodPnLSummaries: List<PeriodPnLSummary> by lazy {
        ProfitLossCalculator.computePeriodSummaries(saleItemPnLs, claims, liftingPnLs, offerActionPnLs)
    }

    fun brandPnL(brandId: String): BrandPnLSummary =
        brandPnLSummaries.firstOrNull { it.brandId == brandId } ?: BrandPnLSummary(
            brandId = brandId,
            soldQty = 0,
            missingCostCount = 0,
            revenue = 0.0,
            cost = 0.0,
            productProfit = 0.0,
            approvedPaidClaims = 0.0,
            liftingAdjustments = 0.0,
            actionNet = 0.0,
            netProfit = 0.0,
            activeActionsCount = 0,
            achievedActionsCount = 0,
            missedActionsCount = 0
        )

    val totalTargetAmount: Double
        get() = targets.sumOf { it.targetAmount }

    val totalAchievedAmount: Double
        get() = targets.sumOf { it.achievedAmount }

    val totalTargetQty: Int
        get() = targets.sumOf { it.targetQty }

    val totalAchievedQty: Int
        get() = targets.sumOf { it.achievedQty }

    val overallQtyProgress: Float
        get() = if (totalTargetQty <= 0) 0f else (totalAchievedQty.toFloat() / totalTargetQty.toFloat()).coerceIn(0f, 1f)

    val totalDailySalesEntries: Int
        get() = dailySales.size

    val totalDailySalesQty: Int
        get() = dailySales.sumOf { it.quantity }

    val totalDailySalesAmount: Double
        get() = dailySales.sumOf { it.totalAmount }

    val totalIncentiveEarned: Double
        get() = claims.filter { it.status != ClaimStatus.pending }.sumOf { it.amount }

    val totalPendingClaimsAmount: Double
        get() = claims.filter { it.status == ClaimStatus.pending }.sumOf { it.amount }

    val totalApprovedClaimsAmount: Double
        get() = claims.filter { it.status == ClaimStatus.approved }.sumOf { it.amount }

    val totalPaidClaimsAmount: Double
        get() = claims.filter { it.status == ClaimStatus.paid }.sumOf { it.amount }

    val pendingClaims: Int
        get() = claims.count { it.status == ClaimStatus.pending }

    val totalInstallmentSalesCount: Int
        get() = installmentSales.size

    val totalDownPaymentReceived: Double
        get() = installmentSales.sumOf { it.downPayment }

    val totalPartnerDue: Double
        get() = installmentSales.sumOf { it.partnerDue }

    val totalPartnerReceived: Double
        get() = installmentSales.sumOf { it.partnerReceived }

    val totalPartnerOutstanding: Double
        get() = installmentSales.sumOf { it.partnerOutstanding }

    val pendingSettlementCount: Int
        get() = installmentSales.count { !it.isSettled }

    val overdueSettlementCount: Int
        get() = installmentSales.count { it.isOverdue() }

    val partnerIdsWithSales: List<String>
        get() = installmentSales.map { it.partnerId }.distinct()

    fun targetForBrand(brandId: String): BrandTarget =
        targets.firstOrNull { it.brandId == brandId }
            ?: BrandTarget(brandId = brandId, month = shopProfile.activeMonth)

    fun policyNoteForBrand(brandId: String): String =
        policyNotes.firstOrNull { it.brandId == brandId }?.note.orEmpty()

    fun dailySalesForBrand(brandId: String): List<DailySale> =
        dailySales.filter { it.brandId == brandId }

    fun salesForBrand(brandId: String): List<InstallmentSale> =
        installmentSales.filter { it.brandId == brandId }

    fun claimsForBrand(brandId: String): List<Claim> =
        claims.filter { it.brandId == brandId }

    fun outstandingForBrand(brandId: String): Double =
        salesForBrand(brandId).sumOf { it.partnerOutstanding }

    fun outstandingForPartner(partnerId: String): Double =
        installmentSales.filter { it.partnerId == partnerId }.sumOf { it.partnerOutstanding }

    fun receivableForPartner(partnerId: String): Double =
        installmentSales.filter { it.partnerId == partnerId }.sumOf { it.partnerDue }

    fun receivedForPartner(partnerId: String): Double =
        installmentSales.filter { it.partnerId == partnerId }.sumOf { it.partnerReceived }

    fun downPaymentForPartner(partnerId: String): Double =
        installmentSales.filter { it.partnerId == partnerId }.sumOf { it.downPayment }

    fun averageSettlementDaysForPartner(partnerId: String): Double? {
        val settledDays = installmentSales
            .filter { it.partnerId == partnerId }
            .mapNotNull { it.settlementDays }
        if (settledDays.isEmpty()) return null
        return settledDays.average()
    }

    fun dailySalesCsv(): String {
        fun esc(v: String) = "\"${v.replace("\"", "\"\"")}\""
        val header = "Date,Brand,Model,IMEI,Qty,Unit Price,Total Amount,Payment Method,Customer,Phone,Note"
        val rows = mutableListOf(header)
        for (d in dailySales) {
            rows.add(
                listOf(
                    Fmt.dateShortIso(d.saleDateMillis),
                    brandById(d.brandId).name,
                    esc(d.model),
                    d.imei,
                    d.quantity.toString(),
                    Fmt.formatSimpleNumber(d.unitPrice),
                    Fmt.formatSimpleNumber(d.totalAmount),
                    esc(d.paymentMethod),
                    esc(d.customerName),
                    d.customerPhone,
                    esc(d.note)
                ).joinToString(",")
            )
        }
        return rows.joinToString("\n")
    }

    fun installmentCsv(): String {
        fun esc(v: String) = "\"${v.replace("\"", "\"\"")}\""
        val header = "Sale Date,Brand,Partner,Customer,Phone,Model,IMEI," +
            "Total Price,Down Payment,Receivable From Company," +
            "Received From Company,Still Pending,Status," +
            "Expected Settlement,Date Received,Bank Reference," +
            "Days Outstanding,Application ID"
        val rows = mutableListOf(header)
        for (s in installmentSales) {
            val lastRef = s.receipts.lastOrNull()?.bankReference.orEmpty()
            val lastDate = s.receipts.lastOrNull()?.let { Fmt.dateShortIso(it.dateMillis) }.orEmpty()
            val partnerLabel = if (s.partnerId == "other") s.customPartnerName else s.partnerId
            rows.add(
                listOf(
                    Fmt.dateShortIso(s.saleDateMillis),
                    s.brandId,
                    partnerLabel,
                    esc(s.customerName),
                    s.customerPhone,
                    esc(s.model),
                    s.imei,
                    Fmt.formatSimpleNumber(s.totalPrice),
                    Fmt.formatSimpleNumber(s.downPayment),
                    Fmt.formatSimpleNumber(s.partnerDue),
                    Fmt.formatSimpleNumber(s.partnerReceived),
                    Fmt.formatSimpleNumber(s.partnerOutstanding),
                    s.status().labelEn,
                    s.expectedSettlementDateMillis?.let { Fmt.dateShortIso(it) }.orEmpty(),
                    lastDate,
                    esc(lastRef),
                    if (s.isSettled) "0" else s.daysSinceSale().toString(),
                    esc(s.partnerApplicationId)
                ).joinToString(",")
            )
        }
        return rows.joinToString("\n")
    }

    fun scanHistoryCsv(): String {
        fun esc(v: String) = "\"${v.replace("\"", "\"\"")}\""
        val header = "Date,Code,Format,Type,Signal,Status,Detail"
        val rows = mutableListOf(header)
        for (item in scanHistory) {
            rows.add(
                listOf(
                    Fmt.dateShortIso(item.scannedAtMillis),
                    esc(item.rawValue),
                    esc(item.formatName),
                    esc(item.semanticType),
                    item.signalName,
                    esc(item.headlineBn),
                    esc(item.detailBn)
                ).joinToString(",")
            )
        }
        return rows.joinToString("\n")
    }

    fun profitLossCsv(): String {
        fun esc(v: String) = "\"${v.replace("\"", "\"\"")}\""
        val rows = mutableListOf<String>()
        rows.add("Section,Brand,Title/Model,Qty,Revenue/Expected,Cost/Invested,Bonus/Rebate,Net Profit/Loss,Status/Note")
        for (p in productModelPnLs) {
            rows.add(
                listOf(
                    "Product",
                    brandById(p.brandId).name,
                    esc(p.modelName),
                    p.totalQty.toString(),
                    Fmt.formatSimpleNumber(p.totalRevenue),
                    Fmt.formatSimpleNumber(p.totalCost),
                    "0",
                    Fmt.formatSimpleNumber(p.netProfit),
                    esc(if (p.missingCostQty > 0) "${p.missingCostQty} missing cost" else "Tracked")
                ).joinToString(",")
            )
        }
        for (l in liftingPnLs) {
            rows.add(
                listOf(
                    "Lifting",
                    brandById(l.batch.brandId).name,
                    esc(l.batch.title),
                    "${l.totalSoldQty}/${l.batch.liftedQty}",
                    Fmt.formatSimpleNumber(l.totalRevenue),
                    Fmt.formatSimpleNumber(l.batch.netInvestment),
                    Fmt.formatSimpleNumber(l.batch.instantRebate + l.batch.claimedBonus),
                    Fmt.formatSimpleNumber(l.soldUnitsNetProfit),
                    esc(l.batch.status.labelBn)
                ).joinToString(",")
            )
        }
        for (a in offerActionPnLs) {
            rows.add(
                listOf(
                    "Action",
                    brandById(a.action.brandId).name,
                    esc(a.action.title),
                    "${a.effectiveAchievedQty}/${a.action.targetQty}",
                    Fmt.formatSimpleNumber(a.action.expectedRewardAmount),
                    Fmt.formatSimpleNumber(a.action.actionCost),
                    Fmt.formatSimpleNumber(a.action.receivedRewardAmount),
                    Fmt.formatSimpleNumber(a.combinedActionNetProfit),
                    esc(a.outcomeSummaryBn)
                ).joinToString(",")
            )
        }
        return rows.joinToString("\n")
    }
}

class TrackerViewModel(application: Application) : AndroidViewModel(application) {
    companion object {
        const val APP_VERSION = "1.3.0"
    }

    private val repository = TrackerRepository(application.applicationContext)
    private val initialized = MutableStateFlow(false)
    private val busy = MutableStateFlow(false)

    init {
        viewModelScope.launch {
            repository.ensureInitialTargets()
            initialized.value = true
        }
    }

    private val baseDataFlow = combine(
        repository.targets,
        repository.policyNotes,
        repository.incentives,
        repository.claims,
        repository.dailySales
    ) { targets, policyNotes, incentives, claims, dailySales ->
        BaseDataBundle(targets, policyNotes, incentives, claims, dailySales)
    }

    private val extraDataFlow = combine(
        repository.liftingBatches,
        repository.offerActions,
        repository.scanHistory
    ) { liftings, actions, scans ->
        ExtraDataBundle(liftings, actions, scans)
    }

    val uiState: StateFlow<TrackerUiState> = combine(
        baseDataFlow,
        repository.installmentSales,
        extraDataFlow,
        repository.shopProfile,
        repository.lastBackupAtMillis,
        initialized,
        busy
    ) { values ->
        val data = values[0] as BaseDataBundle
        @Suppress("UNCHECKED_CAST")
        val sales = values[1] as List<InstallmentSale>
        val extra = values[2] as ExtraDataBundle
        val profile = values[3] as ShopProfile
        val lastBackup = values[4] as Long?
        val isInit = values[5] as Boolean
        val isBusy = values[6] as Boolean
        TrackerUiState(
            targets = data.targets,
            policyNotes = data.policyNotes,
            incentives = data.incentives,
            claims = data.claims,
            dailySales = data.dailySales,
            installmentSales = sales,
            scanHistory = extra.scanHistory,
            liftingBatches = extra.liftingBatches,
            offerActions = extra.offerActions,
            shopProfile = profile,
            lastBackupAtMillis = lastBackup,
            isLoading = !isInit,
            databaseAvailable = true,
            isBusy = isBusy
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = TrackerUiState(isLoading = true)
    )

    private data class BaseDataBundle(
        val targets: List<BrandTarget>,
        val policyNotes: List<BrandPolicyNote>,
        val incentives: List<IncentiveRule>,
        val claims: List<Claim>,
        val dailySales: List<DailySale>
    )

    private data class ExtraDataBundle(
        val liftingBatches: List<LiftingBatch>,
        val offerActions: List<OfferAction>,
        val scanHistory: List<ScanHistoryRecord>
    )

    fun updateTarget(brandId: String, target: BrandTarget) {
        viewModelScope.launch {
            repository.saveTarget(target.copy(brandId = brandId))
        }
    }

    fun incrementTargetAchieved(brandId: String, delta: Int = 1) {
        viewModelScope.launch {
            repository.adjustBrandTargetAchieved(brandId, delta, 0.0)
        }
    }

    fun saveBrandPolicyNote(brandId: String, note: String) {
        viewModelScope.launch {
            repository.savePolicyNote(
                BrandPolicyNote(
                    brandId = brandId,
                    note = note.trim(),
                    updatedAtMillis = System.currentTimeMillis()
                )
            )
        }
    }

    fun saveIncentive(rule: IncentiveRule) {
        viewModelScope.launch {
            repository.saveIncentive(rule)
        }
    }

    fun removeIncentive(id: String) {
        viewModelScope.launch {
            repository.removeIncentive(id)
        }
    }

    fun saveClaim(claim: Claim) {
        viewModelScope.launch {
            repository.saveClaim(claim)
        }
    }

    fun setClaimStatus(id: String, status: ClaimStatus) {
        viewModelScope.launch {
            repository.setClaimStatus(id, status)
        }
    }

    fun removeClaim(id: String) {
        viewModelScope.launch {
            repository.removeClaim(id)
        }
    }

    fun saveDailySale(sale: DailySale, syncTarget: Boolean = true) {
        viewModelScope.launch {
            repository.saveDailySale(sale, syncTarget)
        }
    }

    fun removeDailySale(id: String) {
        viewModelScope.launch {
            repository.removeDailySale(id)
        }
    }

    fun saveInstallmentSale(sale: InstallmentSale, syncTarget: Boolean = false) {
        viewModelScope.launch {
            repository.saveInstallmentSale(sale, syncTarget)
        }
    }

    fun removeInstallmentSale(id: String) {
        viewModelScope.launch {
            repository.removeInstallmentSale(id)
        }
    }

    fun recordSettlementReceipt(saleId: String, receipt: SettlementReceipt) {
        viewModelScope.launch {
            repository.recordSettlementReceipt(saleId, receipt)
        }
    }

    fun removeSettlementReceipt(saleId: String, receiptId: String) {
        viewModelScope.launch {
            repository.removeSettlementReceipt(saleId, receiptId)
        }
    }

    fun saveShopProfile(profile: ShopProfile) {
        viewModelScope.launch {
            repository.saveShopProfile(profile)
        }
    }

    fun clearAllData(onDone: () -> Unit) {
        viewModelScope.launch {
            repository.clearAllData()
            onDone()
        }
    }

    fun saveScanRecord(record: ScanHistoryRecord) {
        viewModelScope.launch {
            repository.saveScanRecord(record)
        }
    }

    fun removeScanRecord(id: String) {
        viewModelScope.launch {
            repository.removeScanRecord(id)
        }
    }

    fun clearScanHistory() {
        viewModelScope.launch {
            repository.clearScanHistory()
        }
    }

    fun saveLiftingBatch(batch: LiftingBatch) {
        viewModelScope.launch {
            repository.saveLiftingBatch(batch)
        }
    }

    fun removeLiftingBatch(id: String) {
        viewModelScope.launch {
            repository.removeLiftingBatch(id)
        }
    }

    fun saveOfferAction(action: OfferAction) {
        viewModelScope.launch {
            repository.saveOfferAction(action)
        }
    }

    fun removeOfferAction(id: String) {
        viewModelScope.launch {
            repository.removeOfferAction(id)
        }
    }

    fun backupJson(onResult: (Result<String>) -> Unit) {
        if (busy.value) return
        val ctx = getApplication<Application>().applicationContext
        val state = uiState.value
        viewModelScope.launch {
            busy.value = true
            val res = runCatching {
                val file = BackupService.createJsonBackupFile(
                    context = ctx,
                    targets = state.targets,
                    incentives = state.incentives,
                    claims = state.claims,
                    sales = state.installmentSales,
                    policyNotes = state.policyNotes,
                    dailySales = state.dailySales,
                    scanHistory = state.scanHistory,
                    liftingBatches = state.liftingBatches,
                    offerActions = state.offerActions,
                    appVersion = APP_VERSION
                )
                repository.markBackupDone()
                BackupService.shareFile(
                    context = ctx,
                    file = file,
                    mimeType = "application/json",
                    text = "${state.shopProfile.shopName} — সম্পূর্ণ ডেটা ব্যাকআপ (এই ফাইল দিয়ে রিস্টোর করা যাবে)"
                )
                file.name
            }
            busy.value = false
            onResult(res)
        }
    }

    fun backupDatabase(onResult: (Result<String>) -> Unit) {
        if (busy.value) return
        val ctx = getApplication<Application>().applicationContext
        val shopName = uiState.value.shopProfile.shopName
        viewModelScope.launch {
            busy.value = true
            val res = runCatching {
                val file = BackupService.createDatabaseCopyFile(ctx)
                repository.markBackupDone()
                BackupService.shareFile(
                    context = ctx,
                    file = file,
                    mimeType = "application/octet-stream",
                    text = "$shopName — ডাটাবেজ ফাইলের কপি"
                )
                file.name
            }
            busy.value = false
            onResult(res)
        }
    }

    fun exportDailySalesCsv(onResult: (Result<String>) -> Unit) {
        if (busy.value) return
        val ctx = getApplication<Application>().applicationContext
        val csv = uiState.value.dailySalesCsv()
        viewModelScope.launch {
            busy.value = true
            val res = runCatching {
                val file = BackupService.createCsvFile(ctx, "firoza_daily_sales", csv)
                BackupService.shareFile(
                    context = ctx,
                    file = file,
                    mimeType = "text/csv",
                    text = "দৈনিক বিক্রি খাতা (CSV)"
                )
                file.name
            }
            busy.value = false
            onResult(res)
        }
    }

    fun exportCsv(onResult: (Result<String>) -> Unit) {
        if (busy.value) return
        val ctx = getApplication<Application>().applicationContext
        val csv = uiState.value.installmentCsv()
        viewModelScope.launch {
            busy.value = true
            val res = runCatching {
                val file = BackupService.createCsvFile(ctx, "firoza_installments", csv)
                BackupService.shareFile(
                    context = ctx,
                    file = file,
                    mimeType = "text/csv",
                    text = "কিস্তি বিক্রির হিসাব (CSV)"
                )
                file.name
            }
            busy.value = false
            onResult(res)
        }
    }

    fun exportScanHistoryCsv(onResult: (Result<String>) -> Unit) {
        if (busy.value) return
        val ctx = getApplication<Application>().applicationContext
        val csv = uiState.value.scanHistoryCsv()
        viewModelScope.launch {
            busy.value = true
            val res = runCatching {
                val file = BackupService.createCsvFile(ctx, "firoza_scan_history", csv)
                BackupService.shareFile(
                    context = ctx,
                    file = file,
                    mimeType = "text/csv",
                    text = "বারকোড ও IMEI স্ক্যান হিস্ট্রি (CSV)"
                )
                file.name
            }
            busy.value = false
            onResult(res)
        }
    }

    fun exportProfitLossCsv(onResult: (Result<String>) -> Unit) {
        if (busy.value) return
        val ctx = getApplication<Application>().applicationContext
        val csv = uiState.value.profitLossCsv()
        viewModelScope.launch {
            busy.value = true
            val res = runCatching {
                val file = BackupService.createCsvFile(ctx, "firoza_profit_loss", csv)
                BackupService.shareFile(
                    context = ctx,
                    file = file,
                    mimeType = "text/csv",
                    text = "লাভ-ক্ষতি, লিফটিং ও অফার অ্যাকশন রিপোর্ট (CSV)"
                )
                file.name
            }
            busy.value = false
            onResult(res)
        }
    }

    fun readBackupFromUri(uri: Uri, onParsed: (Result<ParsedBackup>) -> Unit) {
        val ctx = getApplication<Application>().applicationContext
        viewModelScope.launch {
            val res = runCatching {
                val text = BackupService.readTextFromUri(ctx, uri)
                BackupService.parseAndValidateBackup(text).getOrThrow()
            }
            onParsed(res)
        }
    }

    fun restoreParsedBackup(backup: ParsedBackup, onDone: (Result<Unit>) -> Unit) {
        if (busy.value) return
        viewModelScope.launch {
            busy.value = true
            val res = runCatching {
                repository.importAll(
                    targets = backup.targets,
                    incentives = backup.incentives,
                    claims = backup.claims,
                    sales = backup.installmentSales,
                    policyNotes = backup.policyNotes,
                    dailySalesList = backup.dailySales,
                    scanHistoryList = backup.scanHistory,
                    liftingBatchesList = backup.liftingBatches,
                    offerActionsList = backup.offerActions
                )
            }
            busy.value = false
            onDone(res)
        }
    }
}
