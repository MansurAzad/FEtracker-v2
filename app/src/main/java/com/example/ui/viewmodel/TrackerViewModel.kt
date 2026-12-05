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
import com.example.core.security.AppPermission
import com.example.core.security.RoleAccessControl
import com.example.core.utils.CsvExporters
import com.example.core.utils.Fmt
import com.example.core.utils.SecurityUtils
import com.example.data.backup.BackupFileManager
import com.example.data.backup.BackupService
import com.example.data.backup.ParsedBackup
import com.example.data.model.AppLanguage
import com.example.data.model.AppPreferences
import com.example.data.model.AppThemeMode
import com.example.data.model.AuditLogEntry
import com.example.data.model.BankReconciliationEntry
import com.example.data.model.BrandPolicyNote
import com.example.data.model.BrandTarget
import com.example.data.model.CashBookEntry
import com.example.data.model.CashEntryType
import com.example.data.model.Claim
import com.example.data.model.ClaimStatus
import com.example.data.model.CloudMemberProfile
import com.example.data.model.CloudSessionState
import com.example.data.model.CustomerProfile
import com.example.data.model.DailySale
import com.example.data.model.DashboardMode
import com.example.data.model.ImeiConflict
import com.example.data.model.ImeiConflictFinder
import com.example.data.model.IncentiveRule
import com.example.data.model.InstallmentSale
import com.example.data.model.LiftingBatch
import com.example.data.model.LocalBackupFileInfo
import com.example.data.model.MonthlyTargetSnapshot
import com.example.data.model.OfferAction
import com.example.data.model.PinLockState
import com.example.data.model.PolicyDocument
import com.example.data.model.ReconciliationStatus
import com.example.data.model.ReminderItem
import com.example.data.model.RestoreMode
import com.example.data.model.ScanHistoryRecord
import com.example.data.model.SettlementReceipt
import com.example.data.model.ShopProfile
import com.example.data.model.StaffMember
import com.example.data.model.StockItem
import com.example.data.model.StockStatus
import com.example.data.model.UserRole
import com.example.data.remote.ShopJoinOutcome
import com.example.data.repository.TrackerRepository
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class TrackerUiState(
    val targets: List<BrandTarget> = TrackerRepository.initialTargets(),
    val monthlyTargetHistory: List<MonthlyTargetSnapshot> = emptyList(),
    val stockItems: List<StockItem> = emptyList(),
    val policyNotes: List<BrandPolicyNote> = emptyList(),
    val incentives: List<IncentiveRule> = emptyList(),
    val claims: List<Claim> = emptyList(),
    val dailySales: List<DailySale> = emptyList(),
    val installmentSales: List<InstallmentSale> = emptyList(),
    val scanHistory: List<ScanHistoryRecord> = emptyList(),
    val liftingBatches: List<LiftingBatch> = emptyList(),
    val offerActions: List<OfferAction> = emptyList(),
    val customers: List<CustomerProfile> = emptyList(),
    val staffMembers: List<StaffMember> = emptyList(),
    val policyDocuments: List<PolicyDocument> = emptyList(),
    val bankReconciliations: List<BankReconciliationEntry> = emptyList(),
    val reminders: List<ReminderItem> = emptyList(),
    val auditLogs: List<AuditLogEntry> = emptyList(),
    val cashBookEntries: List<CashBookEntry> = emptyList(),
    val appPrefs: AppPreferences = AppPreferences(),
    val cloudSession: CloudSessionState = CloudSessionState(),
    val pendingOutboxCount: Int = 0,
    val cloudTeamMembers: List<CloudMemberProfile> = emptyList(),
    val backupFiles: List<LocalBackupFileInfo> = emptyList(),
    val shopProfile: ShopProfile = ShopProfile(),
    val pinLockState: PinLockState = PinLockState(),
    val isUnlocked: Boolean = true,
    val lastBackupAtMillis: Long? = null,
    val hasSafetySnapshot: Boolean = false,
    val isLoading: Boolean = true,
    val databaseAvailable: Boolean = true,
    val isBusy: Boolean = false
) {
    val resolvedPermissions: Set<AppPermission> by lazy {
        val overrides = RoleAccessControl.decodeOverridesJson(appPrefs.activeStaffPermissionsJson)
        RoleAccessControl.resolvePermissions(
            role = appPrefs.activeRole,
            overrides = overrides,
            isActive = appPrefs.activeUserIsActive
        )
    }

    fun hasPermission(permission: AppPermission): Boolean = permission in resolvedPermissions

    val isAdmin: Boolean
        get() = appPrefs.activeUserIsActive &&
            (appPrefs.activeRole == UserRole.OWNER || hasPermission(AppPermission.ADMIN_DASHBOARD))

    val effectiveDashboardMode: DashboardMode
        get() = when (appPrefs.preferredDashboardMode) {
            DashboardMode.ADMIN -> if (isAdmin) DashboardMode.ADMIN else DashboardMode.USER
            DashboardMode.USER -> DashboardMode.USER
            DashboardMode.AUTO -> if (isAdmin) DashboardMode.ADMIN else DashboardMode.USER
        }

    val receiptCount: Int
        get() = installmentSales.sumOf { it.receipts.size }

    val totalRecordCount: Int
        get() = targets.size +
            monthlyTargetHistory.size +
            stockItems.size +
            incentives.size +
            claims.size +
            dailySales.size +
            installmentSales.size +
            receiptCount +
            scanHistory.size +
            liftingBatches.size +
            offerActions.size +
            customers.size +
            staffMembers.size +
            policyDocuments.size +
            bankReconciliations.size +
            reminders.size +
            cashBookEntries.size +
            policyNotes.count { it.note.isNotBlank() }

    val totalCashIn: Double
        get() = cashBookEntries.filter { it.type == CashEntryType.CASH_IN }.sumOf { it.amount }

    val totalCashOut: Double
        get() = cashBookEntries.filter { it.type == CashEntryType.CASH_OUT }.sumOf { it.amount }

    val cashBookBalance: Double
        get() = totalCashIn - totalCashOut

    val pendingRemindersCount: Int
        get() = reminders.count { !it.completed } + overdueSettlementCount + pendingClaims

    val reconciliationDiscrepancyCount: Int
        get() = bankReconciliations.count { it.status == ReconciliationStatus.DISCREPANCY }

    val inStockItems: List<StockItem>
        get() = stockItems.filter { it.status == StockStatus.inStock }

    val inStockCount: Int
        get() = inStockItems.size

    val soldStockCount: Int
        get() = stockItems.count { it.status == StockStatus.sold }

    val inStockValue: Double
        get() = inStockItems.sumOf { it.buyPrice.coerceAtLeast(0.0) }

    val archivedMonthLabels: List<String>
        get() = monthlyTargetHistory
            .groupBy { it.monthLabel }
            .entries
            .sortedByDescending { (_, list) -> list.maxOfOrNull { it.archivedAtMillis } ?: 0L }
            .map { it.key }

    fun snapshotsForMonth(monthLabel: String): List<MonthlyTargetSnapshot> {
        val list = monthlyTargetHistory.filter { it.monthLabel == monthLabel }
        return TrackerRepository.orderTargets(
            list.map {
                BrandTarget(
                    brandId = it.brandId,
                    targetQty = it.targetQty,
                    achievedQty = it.achievedQty,
                    targetAmount = it.targetAmount,
                    achievedAmount = it.achievedAmount,
                    month = it.monthLabel
                )
            }
        ).map { ordered ->
            list.firstOrNull { it.brandId == ordered.brandId } ?: MonthlyTargetSnapshot(
                id = "${monthLabel}_${ordered.brandId}",
                monthLabel = monthLabel,
                brandId = ordered.brandId,
                targetQty = 0,
                achievedQty = 0,
                targetAmount = 0.0,
                achievedAmount = 0.0
            )
        }
    }

    fun autoEstimatedForRule(rule: IncentiveRule): Double {
        val achieved = targetForBrand(rule.brandId).achievedQty
        return rule.estimatedPayout(achieved)
    }

    val totalAutoEstimatedIncentive: Double
        get() = incentives.sumOf { autoEstimatedForRule(it) }

    fun findSaleImeiConflict(imei: String, excludeSaleId: String? = null): ImeiConflict? =
        ImeiConflictFinder.findForSale(
            imei = imei,
            dailySales = dailySales,
            installmentSales = installmentSales,
            stockItems = stockItems,
            excludeSaleId = excludeSaleId
        )

    fun findStockImeiConflict(imei: String, excludeStockId: String? = null): ImeiConflict? =
        ImeiConflictFinder.findForStock(
            imei = imei,
            stockItems = stockItems,
            dailySales = dailySales,
            installmentSales = installmentSales,
            excludeStockId = excludeStockId
        )

    fun findMatchingInStockItem(imei: String): StockItem? =
        ImeiConflictFinder.findMatchingInStockItem(imei, stockItems)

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

    fun stockForBrand(brandId: String): List<StockItem> =
        stockItems.filter { it.brandId == brandId }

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

    fun dailySalesCsv(): String = CsvExporters.dailySalesCsv(dailySales)

    fun installmentCsv(): String = CsvExporters.installmentCsv(installmentSales)

    fun scanHistoryCsv(): String = CsvExporters.scanHistoryCsv(scanHistory)

    fun profitLossCsv(): String = CsvExporters.profitLossCsv(productModelPnLs, liftingPnLs, offerActionPnLs)

    fun cashBookCsv(includeSalesAuto: Boolean = true): String =
        CsvExporters.cashBookCsv(cashBookEntries, dailySales, installmentSales, includeSalesAuto)

    fun auditLogCsv(): String = CsvExporters.auditLogCsv(auditLogs)

    fun customersCsv(): String = CsvExporters.customersCsv(customers, dailySales, installmentSales)

    fun reconciliationCsv(): String = CsvExporters.reconciliationCsv(bankReconciliations)
}

class TrackerViewModel(application: Application) : AndroidViewModel(application) {
    companion object {
        const val APP_VERSION = "1.4.0"
    }

    private val repository = TrackerRepository(application.applicationContext)
    private val initialized = MutableStateFlow(false)
    private val busy = MutableStateFlow(false)
    private val unlockedSession = MutableStateFlow(false)
    private val safetySnapshotAvailable = MutableStateFlow(false)
    private val backupFilesFlow = MutableStateFlow<List<LocalBackupFileInfo>>(emptyList())
    private var suppressAutoLockOnce: Boolean = false

    private val _errorEvents = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val errorEvents: SharedFlow<String> = _errorEvents.asSharedFlow()

    init {
        viewModelScope.launch {
            runCatching {
                repository.ensureInitialTargets()
                safetySnapshotAvailable.value = BackupService.hasSafetySnapshot(getApplication())
                backupFilesFlow.value = BackupFileManager.listBackupFiles(getApplication())
            }.onFailure { err ->
                _errorEvents.tryEmit("ডেটা লোড করতে সমস্যা হয়েছে: ${err.message ?: "অজানা ত্রুটি"}")
            }
            initialized.value = true
            // Attempt automatic cloud sync if previously signed into a Supabase shop workspace
            val cloud = runCatching { repository.cloudSessionState.first() }.getOrNull()
            if (cloud != null && cloud.isConfigured && cloud.hasWorkspace) {
                repository.syncNowWithSupabase(forceReplaceFromCloud = false)
            }
        }
        viewModelScope.launch {
            repository.realtimeClient.changes.collect {
                delay(450L)
                repository.syncNowWithSupabase(forceReplaceFromCloud = false)
            }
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
        repository.scanHistory,
        repository.monthlyTargetHistory,
        repository.stockItems
    ) { liftings, actions, scans, monthlyHistory, stockItems ->
        ExtraDataBundle(liftings, actions, scans, monthlyHistory, stockItems)
    }

    private val waveBPart1Flow = combine(
        repository.customers,
        repository.staffMembers,
        repository.policyDocuments,
        repository.bankReconciliations,
        repository.reminders
    ) { customers, staff, docs, recs, reminders ->
        WaveBPart1Bundle(customers, staff, docs, recs, reminders)
    }

    private val waveBPart2Flow = combine(
        repository.auditLogs,
        repository.cashBookEntries,
        repository.appPreferences,
        backupFilesFlow
    ) { logs, cash, appPrefs, files ->
        WaveBPart2Bundle(logs, cash, appPrefs, files)
    }

    private val cloudDataFlow = combine(
        repository.cloudSessionState,
        repository.pendingOutboxCount,
        repository.cloudTeamMembers
    ) { cloud, outboxCnt, team ->
        CloudBundle(cloud, outboxCnt, team)
    }

    private val securityAndPrefsFlow = combine(
        repository.shopProfile,
        repository.pinLockState,
        repository.lastBackupAtMillis,
        unlockedSession,
        safetySnapshotAvailable
    ) { profile, pinState, lastBackup, unlocked, hasSnap ->
        SecurityAndPrefsBundle(profile, pinState, lastBackup, unlocked, hasSnap)
    }

    val uiState: StateFlow<TrackerUiState> = combine(
        baseDataFlow,
        repository.installmentSales,
        extraDataFlow,
        waveBPart1Flow,
        waveBPart2Flow,
        securityAndPrefsFlow,
        cloudDataFlow,
        initialized,
        busy
    ) { values ->
        val data = values[0] as BaseDataBundle
        @Suppress("UNCHECKED_CAST")
        val sales = values[1] as List<InstallmentSale>
        val extra = values[2] as ExtraDataBundle
        val wb1 = values[3] as WaveBPart1Bundle
        val wb2 = values[4] as WaveBPart2Bundle
        val sec = values[5] as SecurityAndPrefsBundle
        val cloud = values[6] as CloudBundle
        val isInit = values[7] as Boolean
        val isBusy = values[8] as Boolean
        val isUnlocked = !sec.pinLockState.enabled || sec.unlockedSession
        TrackerUiState(
            targets = data.targets,
            monthlyTargetHistory = extra.monthlyHistory,
            stockItems = extra.stockItems,
            policyNotes = data.policyNotes,
            incentives = data.incentives,
            claims = data.claims,
            dailySales = data.dailySales,
            installmentSales = sales,
            scanHistory = extra.scanHistory,
            liftingBatches = extra.liftingBatches,
            offerActions = extra.offerActions,
            customers = wb1.customers,
            staffMembers = wb1.staffMembers,
            policyDocuments = wb1.policyDocuments,
            bankReconciliations = wb1.bankReconciliations,
            reminders = wb1.reminders,
            auditLogs = wb2.auditLogs,
            cashBookEntries = wb2.cashBookEntries,
            appPrefs = wb2.appPrefs,
            cloudSession = cloud.cloudSession,
            pendingOutboxCount = cloud.outboxCount,
            cloudTeamMembers = cloud.teamMembers,
            backupFiles = wb2.backupFiles,
            shopProfile = sec.shopProfile,
            pinLockState = sec.pinLockState,
            isUnlocked = isUnlocked,
            lastBackupAtMillis = sec.lastBackupAtMillis,
            hasSafetySnapshot = sec.hasSafetySnapshot,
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
        val scanHistory: List<ScanHistoryRecord>,
        val monthlyHistory: List<MonthlyTargetSnapshot>,
        val stockItems: List<StockItem>
    )

    private data class WaveBPart1Bundle(
        val customers: List<CustomerProfile>,
        val staffMembers: List<StaffMember>,
        val policyDocuments: List<PolicyDocument>,
        val bankReconciliations: List<BankReconciliationEntry>,
        val reminders: List<ReminderItem>
    )

    private data class WaveBPart2Bundle(
        val auditLogs: List<AuditLogEntry>,
        val cashBookEntries: List<CashBookEntry>,
        val appPrefs: AppPreferences,
        val backupFiles: List<LocalBackupFileInfo>
    )

    private data class SecurityAndPrefsBundle(
        val shopProfile: ShopProfile,
        val pinLockState: PinLockState,
        val lastBackupAtMillis: Long?,
        val unlockedSession: Boolean,
        val hasSafetySnapshot: Boolean
    )

    private data class CloudBundle(
        val cloudSession: CloudSessionState,
        val outboxCount: Int,
        val teamMembers: List<CloudMemberProfile>
    )

    private fun launchMutation(
        errorLabel: String = "কাজটি সম্পন্ন করা যায়নি",
        refreshSafetySnapshot: Boolean = false,
        block: suspend () -> Unit
    ) {
        viewModelScope.launch {
            runCatching {
                block()
                if (refreshSafetySnapshot) {
                    writeRollingSnapshot()
                }
                if (uiState.value.cloudSession.hasWorkspace) {
                    repository.flushOutboxToSupabase()
                }
            }.onFailure { err ->
                _errorEvents.tryEmit("$errorLabel: ${err.message ?: "ডাটাবেজ ত্রুটি"}")
            }
        }
    }

    private suspend fun writeRollingSnapshot(preRestore: Boolean = false) {
        val ctx = getApplication<Application>().applicationContext
        val s = uiState.value
        runCatching {
            BackupService.writeSafetySnapshotFile(
                context = ctx,
                targets = s.targets,
                incentives = s.incentives,
                claims = s.claims,
                sales = s.installmentSales,
                policyNotes = s.policyNotes,
                dailySales = s.dailySales,
                scanHistory = s.scanHistory,
                liftingBatches = s.liftingBatches,
                offerActions = s.offerActions,
                monthlyTargets = s.monthlyTargetHistory,
                stockItems = s.stockItems,
                shopProfile = s.shopProfile,
                customers = s.customers,
                staffMembers = s.staffMembers,
                policyDocuments = s.policyDocuments,
                bankReconciliations = s.bankReconciliations,
                reminders = s.reminders,
                auditLogs = s.auditLogs,
                cashBookEntries = s.cashBookEntries,
                appPreferences = s.appPrefs,
                appVersion = APP_VERSION,
                preRestore = preRestore
            )
            safetySnapshotAvailable.value = true
            backupFilesFlow.value = BackupFileManager.listBackupFiles(ctx)
        }
    }

    fun updateTarget(brandId: String, target: BrandTarget) {
        launchMutation("টার্গেট সেভ করা যায়নি") {
            repository.saveTarget(target.copy(brandId = brandId))
        }
    }

    fun incrementTargetAchieved(brandId: String, delta: Int = 1) {
        launchMutation("টার্গেট আপডেট করা যায়নি") {
            repository.adjustBrandTargetAchieved(brandId, delta, 0.0)
        }
    }

    fun archiveCurrentMonthAndStartNext(
        archivedMonthLabel: String,
        nextMonthLabel: String,
        carryOverTargets: Boolean,
        onDone: (Result<Unit>) -> Unit = {}
    ) {
        viewModelScope.launch {
            val res = runCatching {
                writeRollingSnapshot(preRestore = true)
                repository.archiveCurrentMonthAndStartNext(
                    archivedMonthLabel = archivedMonthLabel,
                    nextMonthLabel = nextMonthLabel,
                    carryOverTargets = carryOverTargets
                )
                if (uiState.value.cloudSession.hasWorkspace) {
                    repository.flushOutboxToSupabase()
                }
            }
            res.onFailure { _errorEvents.tryEmit("মাস সংরক্ষণ ব্যর্থ হয়েছে: ${it.message}") }
            onDone(res)
        }
    }

    fun deleteArchivedMonth(monthLabel: String) {
        launchMutation("পুরনো মাসের হিসাব মোছা যায়নি") {
            repository.deleteArchivedMonth(monthLabel)
        }
    }

    fun saveStockItem(item: StockItem) {
        launchMutation("স্টক সেভ করা যায়নি", refreshSafetySnapshot = true) {
            repository.saveStockItem(item)
        }
    }

    fun saveStockItemsBatch(
        items: List<StockItem>,
        onDone: (Result<Int>) -> Unit = {}
    ) {
        viewModelScope.launch {
            val res = runCatching {
                repository.saveStockItemsBatch(items)
                writeRollingSnapshot()
                if (uiState.value.cloudSession.hasWorkspace) {
                    repository.flushOutboxToSupabase()
                }
                items.size
            }
            res.onFailure { err ->
                _errorEvents.tryEmit("ব্যাচ স্টক সেভ করা যায়নি: ${err.message ?: "ডাটাবেজ ত্রুটি"}")
            }
            onDone(res)
        }
    }

    fun removeStockItem(id: String) {
        launchMutation("স্টক মোছা যায়নি") {
            repository.removeStockItem(id)
        }
    }

    fun saveBrandPolicyNote(brandId: String, note: String) {
        launchMutation("পলিসি নোট সেভ করা যায়নি") {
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
        launchMutation("ইনসেনটিভ নিয়ম সেভ করা যায়নি") {
            repository.saveIncentive(rule)
        }
    }

    fun removeIncentive(id: String) {
        launchMutation("ইনসেনটিভ নিয়ম মোছা যায়নি") {
            repository.removeIncentive(id)
        }
    }

    fun saveClaim(claim: Claim) {
        launchMutation("ক্লেইম সেভ করা যায়নি", refreshSafetySnapshot = true) {
            repository.saveClaim(claim)
        }
    }

    fun setClaimStatus(id: String, status: ClaimStatus) {
        launchMutation("ক্লেইম স্ট্যাটাস পরিবর্তন হয়নি") {
            repository.setClaimStatus(id, status)
        }
    }

    fun removeClaim(id: String) {
        launchMutation("ক্লেইম মোছা যায়নি") {
            repository.removeClaim(id)
        }
    }

    fun saveDailySale(
        sale: DailySale,
        syncTarget: Boolean = true,
        stockIdHint: String? = null
    ) {
        launchMutation("দৈনিক বিক্রি সেভ করা যায়নি", refreshSafetySnapshot = true) {
            repository.saveDailySale(sale, syncTarget, stockIdHint)
        }
    }

    fun saveDailySalesBatch(
        sales: List<DailySale>,
        syncTarget: Boolean = true,
        stockIdHintsBySaleId: Map<String, String> = emptyMap(),
        onDone: (Result<List<DailySale>>) -> Unit = {}
    ) {
        viewModelScope.launch {
            val res = runCatching {
                repository.saveDailySalesBatch(sales, syncTarget, stockIdHintsBySaleId)
                writeRollingSnapshot()
                if (uiState.value.cloudSession.hasWorkspace) {
                    repository.flushOutboxToSupabase()
                }
                sales
            }
            res.onFailure { err ->
                _errorEvents.tryEmit("মাল্টি প্রোডাক্ট বিক্রি সেভ হয়নি: ${err.message ?: "ডাটাবেজ ত্রুটি"}")
            }
            onDone(res)
        }
    }

    fun removeDailySale(id: String) {
        launchMutation("দৈনিক বিক্রি মোছা যায়নি", refreshSafetySnapshot = true) {
            repository.removeDailySale(id)
        }
    }

    fun saveInstallmentSale(
        sale: InstallmentSale,
        syncTarget: Boolean = false,
        stockIdHint: String? = null
    ) {
        launchMutation("কিস্তি বিক্রি সেভ করা যায়নি", refreshSafetySnapshot = true) {
            repository.saveInstallmentSale(sale, syncTarget, stockIdHint)
        }
    }

    fun removeInstallmentSale(id: String) {
        launchMutation("কিস্তি বিক্রি মোছা যায়নি", refreshSafetySnapshot = true) {
            repository.removeInstallmentSale(id)
        }
    }

    fun recordSettlementReceipt(saleId: String, receipt: SettlementReceipt) {
        launchMutation("রিসিট সেভ করা যায়নি", refreshSafetySnapshot = true) {
            repository.recordSettlementReceipt(saleId, receipt)
        }
    }

    fun removeSettlementReceipt(saleId: String, receiptId: String) {
        launchMutation("রিসিট মোছা যায়নি") {
            repository.removeSettlementReceipt(saleId, receiptId)
        }
    }

    fun saveShopProfile(profile: ShopProfile) {
        launchMutation("দোকানের প্রোফাইল সেভ করা যায়নি") {
            repository.saveShopProfile(profile)
        }
    }

    fun setPin(pin: String, onDone: (Result<Unit>) -> Unit) {
        viewModelScope.launch {
            val res = runCatching {
                repository.setPin(pin)
                unlockedSession.value = true
            }
            res.onFailure { _errorEvents.tryEmit("পিন সেট করা যায়নি: ${it.message}") }
            onDone(res)
        }
    }

    fun verifyPin(pin: String, onResult: (TrackerRepository.PinVerifyResult) -> Unit) {
        viewModelScope.launch {
            val res = runCatching {
                repository.verifyPin(pin)
            }.getOrElse {
                _errorEvents.tryEmit("পিন যাচাই করতে সমস্যা হয়েছে")
                TrackerRepository.PinVerifyResult.Invalid(0)
            }
            if (res is TrackerRepository.PinVerifyResult.Success) {
                unlockedSession.value = true
            }
            onResult(res)
        }
    }

    fun disablePin(onDone: (Result<Unit>) -> Unit = {}) {
        viewModelScope.launch {
            val res = runCatching {
                repository.disablePin()
                unlockedSession.value = true
            }
            res.onFailure { _errorEvents.tryEmit("পিন বন্ধ করা যায়নি: ${it.message}") }
            onDone(res)
        }
    }

    fun lockAppNow() {
        if (uiState.value.pinLockState.enabled) {
            unlockedSession.value = false
        }
    }

    fun suppressAutoLockOnce() {
        suppressAutoLockOnce = true
    }

    fun onAppBackgrounded() {
        val s = uiState.value
        if (s.pinLockState.enabled && s.appPrefs.autoLockOnBackground && !suppressAutoLockOnce) {
            unlockedSession.value = false
        }
        suppressAutoLockOnce = false
    }

    fun clearAllData(onDone: () -> Unit) {
        viewModelScope.launch {
            runCatching {
                writeRollingSnapshot(preRestore = true)
                repository.clearAllData()
                onDone()
            }.onFailure { err ->
                _errorEvents.tryEmit("রিসেট করা যায়নি: ${err.message}")
            }
        }
    }

    fun saveScanRecord(record: ScanHistoryRecord) {
        launchMutation("স্ক্যান রেকর্ড সেভ করা যায়নি") {
            repository.saveScanRecord(record)
        }
    }

    fun removeScanRecord(id: String) {
        launchMutation("স্ক্যান রেকর্ড মোছা যায়নি") {
            repository.removeScanRecord(id)
        }
    }

    fun clearScanHistory() {
        launchMutation("স্ক্যান হিস্ট্রি পরিষ্কার হয়নি") {
            repository.clearScanHistory()
        }
    }

    fun saveLiftingBatch(batch: LiftingBatch) {
        launchMutation("লিফটিং ব্যাচ সেভ করা যায়নি", refreshSafetySnapshot = true) {
            repository.saveLiftingBatch(batch)
        }
    }

    fun removeLiftingBatch(id: String) {
        launchMutation("লিফটিং ব্যাচ মোছা যায়নি") {
            repository.removeLiftingBatch(id)
        }
    }

    fun saveOfferAction(action: OfferAction) {
        launchMutation("অফার অ্যাকশন সেভ করা যায়নি") {
            repository.saveOfferAction(action)
        }
    }

    fun removeOfferAction(id: String) {
        launchMutation("অফার অ্যাকশন মোছা যায়নি") {
            repository.removeOfferAction(id)
        }
    }

    fun saveCustomerProfile(profile: CustomerProfile) {
        launchMutation("গ্রাহকের তথ্য সেভ করা যায়নি") {
            repository.saveCustomerProfile(profile)
        }
    }

    fun removeCustomerProfile(id: String) {
        launchMutation("গ্রাহকের প্রোফাইল মোছা যায়নি") {
            repository.removeCustomerProfile(id)
        }
    }

    fun saveStaffMember(member: StaffMember) {
        launchMutation("স্টাফ/রিটেইলার সেভ করা যায়নি") {
            repository.saveStaffMember(member)
        }
    }

    fun removeStaffMember(id: String) {
        launchMutation("স্টাফ/রিটেইলার মোছা যায়নি") {
            repository.removeStaffMember(id)
        }
    }

    fun savePolicyDocument(doc: PolicyDocument) {
        launchMutation("পলিসি সেভ করা যায়নি") {
            repository.savePolicyDocument(doc)
        }
    }

    fun removePolicyDocument(id: String) {
        launchMutation("পলিসি মোছা যায়নি") {
            repository.removePolicyDocument(id)
        }
    }

    fun saveBankReconciliation(entry: BankReconciliationEntry) {
        launchMutation("ব্যাংক মিলান সেভ করা যায়নি") {
            repository.saveBankReconciliation(entry)
        }
    }

    fun removeBankReconciliation(id: String) {
        launchMutation("ব্যাংক মিলান মোছা যায়নি") {
            repository.removeBankReconciliation(id)
        }
    }

    fun saveReminder(item: ReminderItem) {
        launchMutation("রিমাইন্ডার সেভ করা যায়নি") {
            repository.saveReminder(item)
        }
    }

    fun removeReminder(id: String) {
        launchMutation("রিমাইন্ডার মোছা যায়নি") {
            repository.removeReminder(id)
        }
    }

    fun saveCashBookEntry(entry: CashBookEntry) {
        launchMutation("ক্যাশ বুক এন্ট্রি সেভ করা যায়নি") {
            repository.saveCashBookEntry(entry)
        }
    }

    fun removeCashBookEntry(id: String) {
        launchMutation("ক্যাশ বুক এন্ট্রি মোছা যায়নি") {
            repository.removeCashBookEntry(id)
        }
    }

    fun clearAuditLogs() {
        launchMutation("অডিট লগ পরিষ্কার হয়নি") {
            repository.clearAuditLogs()
        }
    }

    fun setThemeMode(mode: AppThemeMode) {
        launchMutation("থিম পরিবর্তন করা যায়নি") {
            repository.updateAppPreferences { it.copy(themeMode = mode) }
        }
    }

    fun setLanguage(language: AppLanguage) {
        launchMutation("ভাষা পরিবর্তন করা যায়নি") {
            repository.updateAppPreferences { it.copy(language = language) }
        }
    }

    fun setAutoLockOnBackground(enabled: Boolean) {
        launchMutation("অটো-লক সেটিংস আপডেট হয়নি") {
            repository.updateAppPreferences { it.copy(autoLockOnBackground = enabled) }
        }
    }

    fun setWidgetMaskSensitive(enabled: Boolean) {
        launchMutation("উইজেট প্রাইভেসি সেটিংস আপডেট হয়নি") {
            repository.updateAppPreferences { it.copy(widgetMaskSensitive = enabled) }
        }
    }

    fun refreshAllWidgets() {
        com.example.widget.WidgetRefreshCoordinator.refreshAllWidgetsAsync(getApplication())
    }

    fun switchActiveStaffRole(
        staffName: String,
        role: UserRole,
        permissionsOverride: Map<String, Boolean> = emptyMap(),
        isActive: Boolean = true,
        assignedBrandId: String = ""
    ) {
        launchMutation("রোল পরিবর্তন করা যায়নি") {
            repository.updateAppPreferences {
                it.copy(
                    activeStaffName = staffName.trim().ifBlank { "মালিক" },
                    activeRole = role,
                    activeStaffPermissionsJson = RoleAccessControl.encodeOverridesJson(permissionsOverride),
                    activeUserIsActive = isActive,
                    activeAssignedBrandId = assignedBrandId
                )
            }
        }
    }

    fun setDashboardMode(mode: DashboardMode) {
        launchMutation("ড্যাশবোর্ড মোড পরিবর্তন হয়নি") {
            repository.updateAppPreferences { it.copy(preferredDashboardMode = mode) }
        }
    }

    fun signUpSupabase(
        email: String,
        password: String,
        fullName: String,
        onDone: (Result<CloudSessionState>) -> Unit
    ) {
        viewModelScope.launch {
            busy.value = true
            val res = repository.signUpWithSupabase(email, password, fullName)
            busy.value = false
            onDone(res)
        }
    }

    fun signInSupabase(
        email: String,
        password: String,
        onDone: (Result<CloudSessionState>) -> Unit
    ) {
        viewModelScope.launch {
            busy.value = true
            val res = repository.signInWithSupabase(email, password)
            busy.value = false
            onDone(res)
        }
    }

    fun createCloudShopWorkspace(
        shopName: String,
        ownerName: String,
        phone: String,
        onDone: (Result<ShopJoinOutcome>) -> Unit
    ) {
        viewModelScope.launch {
            busy.value = true
            val res = repository.createCloudShopWorkspace(shopName, ownerName, phone)
            busy.value = false
            onDone(res)
        }
    }

    fun joinCloudShopWorkspace(
        joinCode: String,
        fullName: String,
        phone: String,
        onDone: (Result<ShopJoinOutcome>) -> Unit
    ) {
        viewModelScope.launch {
            busy.value = true
            val res = repository.joinCloudShopWorkspace(joinCode, fullName, phone)
            busy.value = false
            onDone(res)
        }
    }

    fun syncNowWithSupabase(onDone: (Result<Unit>) -> Unit = {}) {
        viewModelScope.launch {
            busy.value = true
            val res = repository.syncNowWithSupabase(forceReplaceFromCloud = false)
            busy.value = false
            onDone(res)
        }
    }

    fun pushAllLocalToCloudAndSync(onDone: (Result<Unit>) -> Unit = {}) {
        viewModelScope.launch {
            busy.value = true
            val res = runCatching {
                repository.pushAllLocalDataToOutbox()
                repository.syncNowWithSupabase(forceReplaceFromCloud = false).getOrThrow()
            }
            busy.value = false
            onDone(res)
        }
    }

    fun signOutSupabase(onDone: () -> Unit = {}) {
        viewModelScope.launch {
            repository.signOutSupabase()
            onDone()
        }
    }

    fun adminUpdateCloudMemberAccess(
        targetUserId: String,
        role: UserRole,
        permissions: Map<String, Boolean>,
        assignedBrandId: String,
        branchOrShop: String,
        isActive: Boolean,
        onDone: (Result<Unit>) -> Unit
    ) {
        viewModelScope.launch {
            busy.value = true
            val res = repository.adminUpdateCloudMemberAccess(
                targetUserId = targetUserId,
                role = role,
                permissions = permissions,
                assignedBrandId = assignedBrandId,
                branchOrShop = branchOrShop,
                isActive = isActive
            )
            busy.value = false
            onDone(res)
        }
    }

    fun refreshBackupFiles() {
        val ctx = getApplication<Application>().applicationContext
        viewModelScope.launch {
            backupFilesFlow.value = BackupFileManager.listBackupFiles(ctx)
            safetySnapshotAvailable.value = BackupService.hasSafetySnapshot(ctx)
        }
    }

    fun deleteLocalBackupFile(path: String, onDone: (Boolean) -> Unit = {}) {
        val ctx = getApplication<Application>().applicationContext
        viewModelScope.launch {
            val ok = BackupFileManager.deleteFile(path)
            backupFilesFlow.value = BackupFileManager.listBackupFiles(ctx)
            safetySnapshotAvailable.value = BackupService.hasSafetySnapshot(ctx)
            onDone(ok)
        }
    }

    fun shareLocalBackupFile(path: String, mimeType: String = "application/json", title: String = "Firoza Backup") {
        val ctx = getApplication<Application>().applicationContext
        suppressAutoLockOnce()
        runCatching {
            BackupService.shareFile(ctx, java.io.File(path), mimeType, title)
        }.onFailure {
            _errorEvents.tryEmit("ফাইল শেয়ার করা যায়নি: ${it.message}")
        }
    }

    fun readBackupFromLocalPath(path: String, onOutcome: (Result<BackupReadOutcome>) -> Unit) {
        viewModelScope.launch {
            val res = runCatching {
                val text = BackupFileManager.readFileText(path)
                if (SecurityUtils.isEncryptedBackup(text)) {
                    BackupReadOutcome.PasswordRequired(text)
                } else {
                    val parsed = BackupService.parseAndValidateBackup(text, wasEncrypted = false).getOrThrow()
                    BackupReadOutcome.Ready(parsed)
                }
            }
            onOutcome(res)
        }
    }

    fun backupJson(password: String? = null, onResult: (Result<String>) -> Unit) {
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
                    monthlyTargets = state.monthlyTargetHistory,
                    stockItems = state.stockItems,
                    shopProfile = state.shopProfile,
                    customers = state.customers,
                    staffMembers = state.staffMembers,
                    policyDocuments = state.policyDocuments,
                    bankReconciliations = state.bankReconciliations,
                    reminders = state.reminders,
                    auditLogs = state.auditLogs,
                    cashBookEntries = state.cashBookEntries,
                    appPreferences = state.appPrefs,
                    appVersion = APP_VERSION,
                    password = password?.takeIf { it.isNotBlank() }
                )
                repository.markBackupDone()
                backupFilesFlow.value = BackupFileManager.listBackupFiles(ctx)
                val label = if (!password.isNullOrBlank()) {
                    "${state.shopProfile.shopName} — পাসওয়ার্ড-সুরক্ষিত ব্যাকআপ"
                } else {
                    "${state.shopProfile.shopName} — সম্পূর্ণ ডেটা ব্যাকআপ (এই ফাইল দিয়ে রিস্টোর করা যাবে)"
                }
                suppressAutoLockOnce()
                BackupService.shareFile(
                    context = ctx,
                    file = file,
                    mimeType = "application/json",
                    text = label
                )
                file.name
            }
            busy.value = false
            onResult(res)
        }
    }

    fun exportSyncPackage(onResult: (Result<String>) -> Unit) {
        if (busy.value) return
        val ctx = getApplication<Application>().applicationContext
        val state = uiState.value
        viewModelScope.launch {
            busy.value = true
            val res = runCatching {
                val file = BackupService.createSyncPackageFile(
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
                    monthlyTargets = state.monthlyTargetHistory,
                    stockItems = state.stockItems,
                    shopProfile = state.shopProfile,
                    customers = state.customers,
                    staffMembers = state.staffMembers,
                    policyDocuments = state.policyDocuments,
                    bankReconciliations = state.bankReconciliations,
                    reminders = state.reminders,
                    auditLogs = state.auditLogs,
                    cashBookEntries = state.cashBookEntries,
                    appPreferences = state.appPrefs,
                    appVersion = APP_VERSION
                )
                repository.markSyncTransferDone("সিংক প্যাকেজ তৈরি: ${file.name}")
                backupFilesFlow.value = BackupFileManager.listBackupFiles(ctx)
                suppressAutoLockOnce()
                BackupService.shareFile(
                    context = ctx,
                    file = file,
                    mimeType = "application/json",
                    text = "${state.shopProfile.shopName} — ডিভাইস-টু-ডিভাইস সিংক প্যাকেজ"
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
                backupFilesFlow.value = BackupFileManager.listBackupFiles(ctx)
                suppressAutoLockOnce()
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

    private fun launchCsvShare(
        prefix: String,
        title: String,
        csvBuilder: (TrackerUiState) -> String,
        onResult: (Result<String>) -> Unit
    ) {
        if (busy.value) return
        val ctx = getApplication<Application>().applicationContext
        val csv = csvBuilder(uiState.value)
        viewModelScope.launch {
            busy.value = true
            val res = runCatching {
                val file = BackupService.createCsvFile(ctx, prefix, csv)
                backupFilesFlow.value = BackupFileManager.listBackupFiles(ctx)
                suppressAutoLockOnce()
                BackupService.shareFile(
                    context = ctx,
                    file = file,
                    mimeType = "text/csv",
                    text = title
                )
                file.name
            }
            busy.value = false
            onResult(res)
        }
    }

    fun exportDailySalesCsv(onResult: (Result<String>) -> Unit) =
        launchCsvShare("firoza_daily_sales", "দৈনিক বিক্রি খাতা (CSV)", { it.dailySalesCsv() }, onResult)

    fun exportCsv(onResult: (Result<String>) -> Unit) =
        launchCsvShare("firoza_installments", "কিস্তি বিক্রির হিসাব (CSV)", { it.installmentCsv() }, onResult)

    fun exportScanHistoryCsv(onResult: (Result<String>) -> Unit) =
        launchCsvShare("firoza_scan_history", "বারকোড ও IMEI স্ক্যান হিস্ট্রি (CSV)", { it.scanHistoryCsv() }, onResult)

    fun exportProfitLossCsv(onResult: (Result<String>) -> Unit) =
        launchCsvShare("firoza_profit_loss", "লাভ-ক্ষতি, লিফটিং ও অফার অ্যাকশন রিপোর্ট (CSV)", { it.profitLossCsv() }, onResult)

    fun exportCashBookCsv(includeSalesAuto: Boolean = true, onResult: (Result<String>) -> Unit) =
        launchCsvShare("firoza_cashbook", "ক্যাশ বুক লেজার (CSV)", { it.cashBookCsv(includeSalesAuto) }, onResult)

    fun exportAuditLogCsv(onResult: (Result<String>) -> Unit) =
        launchCsvShare("firoza_audit_log", "অডিট লগ (CSV)", { it.auditLogCsv() }, onResult)

    fun exportCustomersCsv(onResult: (Result<String>) -> Unit) =
        launchCsvShare("firoza_customers", "গ্রাহক তালিকা ও লেজার (CSV)", { it.customersCsv() }, onResult)

    fun exportReconciliationCsv(onResult: (Result<String>) -> Unit) =
        launchCsvShare("firoza_bank_reconciliation", "ব্যাংক-মিলান রিপোর্ট (CSV)", { it.reconciliationCsv() }, onResult)

    sealed interface BackupReadOutcome {
        data class Ready(val backup: ParsedBackup) : BackupReadOutcome
        data class PasswordRequired(val rawEncryptedText: String) : BackupReadOutcome
    }

    fun readBackupFromUri(uri: Uri, onOutcome: (Result<BackupReadOutcome>) -> Unit) {
        val ctx = getApplication<Application>().applicationContext
        viewModelScope.launch {
            val res = runCatching {
                val text = BackupService.readTextFromUri(ctx, uri)
                if (SecurityUtils.isEncryptedBackup(text)) {
                    BackupReadOutcome.PasswordRequired(text)
                } else {
                    val parsed = BackupService.parseAndValidateBackup(text, wasEncrypted = false).getOrThrow()
                    BackupReadOutcome.Ready(parsed)
                }
            }
            onOutcome(res)
        }
    }

    fun unlockEncryptedBackup(rawText: String, password: String, onResult: (Result<ParsedBackup>) -> Unit) {
        viewModelScope.launch {
            val res = BackupService.parseBackupText(rawText, password)
            onResult(res)
        }
    }

    fun restoreParsedBackup(
        backup: ParsedBackup,
        restoreMode: RestoreMode = RestoreMode.MERGE,
        onDone: (Result<Unit>) -> Unit
    ) {
        if (busy.value) return
        viewModelScope.launch {
            busy.value = true
            val res = runCatching {
                writeRollingSnapshot(preRestore = true)
                repository.importAll(
                    targets = backup.targets,
                    incentives = backup.incentives,
                    claims = backup.claims,
                    sales = backup.installmentSales,
                    policyNotes = backup.policyNotes,
                    dailySalesList = backup.dailySales,
                    scanHistoryList = backup.scanHistory,
                    liftingBatchesList = backup.liftingBatches,
                    offerActionsList = backup.offerActions,
                    monthlyTargetsList = backup.monthlyTargets,
                    stockItemsList = backup.stockItems,
                    shopProfileToRestore = backup.shopProfile,
                    customersList = backup.customers,
                    staffList = backup.staffMembers,
                    policyDocsList = backup.policyDocuments,
                    reconciliationsList = backup.bankReconciliations,
                    remindersList = backup.reminders,
                    auditLogsList = backup.auditLogs,
                    cashBookList = backup.cashBookEntries,
                    appPrefsToRestore = backup.appPreferences,
                    restoreMode = restoreMode
                )
                if (uiState.value.cloudSession.hasWorkspace) {
                    repository.pushAllLocalDataToOutbox()
                    repository.flushOutboxToSupabase()
                }
            }
            busy.value = false
            onDone(res)
        }
    }

    fun loadLatestSafetySnapshot(onParsed: (Result<ParsedBackup>) -> Unit) {
        val ctx = getApplication<Application>().applicationContext
        viewModelScope.launch {
            val res = runCatching {
                val text = BackupService.getLatestSafetySnapshotText(ctx)
                    ?: throw IllegalStateException("কোনো অটো সেফটি স্ন্যাপশট পাওয়া যায়নি।")
                BackupService.parseAndValidateBackup(text).getOrThrow()
            }
            onParsed(res)
        }
    }
}
