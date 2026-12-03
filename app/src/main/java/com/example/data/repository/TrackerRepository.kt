package com.example.data.repository

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.core.constants.kBrands
import com.example.core.utils.IdGenerator
import com.example.core.utils.SecurityUtils
import com.example.data.local.AppDatabase
import com.example.data.local.AuditLogEntity
import com.example.data.local.toDomain
import com.example.data.local.toEntity
import com.example.data.model.AppLanguage
import com.example.data.model.AppPreferences
import com.example.data.model.AppThemeMode
import com.example.data.model.AuditActionType
import com.example.data.model.AuditLogEntry
import com.example.data.model.BankReconciliationEntry
import com.example.data.model.BrandPolicyNote
import com.example.data.model.BrandTarget
import com.example.data.model.CashBookEntry
import com.example.data.model.Claim
import com.example.data.model.ClaimStatus
import com.example.data.model.CustomerProfile
import com.example.data.model.DailySale
import com.example.data.model.IncentiveRule
import com.example.data.model.InstallmentSale
import com.example.data.model.LiftingBatch
import com.example.data.model.MonthlyTargetSnapshot
import com.example.data.model.OfferAction
import com.example.data.model.PinLockState
import com.example.data.model.PolicyDocument
import com.example.data.model.ReminderItem
import com.example.data.model.RestoreMode
import com.example.data.model.ScanHistoryRecord
import com.example.data.model.SettlementReceipt
import com.example.data.model.ShopProfile
import com.example.data.model.StaffMember
import com.example.data.model.StockItem
import com.example.data.model.UserRole
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(name = "firoza_prefs")

class TrackerRepository(
    private val context: Context,
    db: AppDatabase = AppDatabase.getInstance(context)
) {
    private val dao = db.trackerDao()
    private val extDao = db.extendedDao()
    private val lastBackupKey = longPreferencesKey("last_backup_at")
    private val shopNameKey = stringPreferencesKey("shop_name")
    private val ownerNameKey = stringPreferencesKey("owner_name")
    private val shopPhoneKey = stringPreferencesKey("shop_phone")
    private val activeMonthKey = stringPreferencesKey("active_month")

    private val pinEnabledKey = booleanPreferencesKey("pin_enabled")
    private val pinSaltKey = stringPreferencesKey("pin_salt")
    private val pinHashKey = stringPreferencesKey("pin_hash")
    private val pinFailedAttemptsKey = intPreferencesKey("pin_failed_attempts")
    private val pinLockoutUntilKey = longPreferencesKey("pin_lockout_until")

    private val themeModeKey = stringPreferencesKey("app_theme_mode")
    private val languageKey = stringPreferencesKey("app_language")
    private val autoLockKey = booleanPreferencesKey("auto_lock_on_background")
    private val activeStaffNameKey = stringPreferencesKey("active_staff_name")
    private val activeRoleKey = stringPreferencesKey("active_user_role")
    private val lastSyncTransferKey = longPreferencesKey("last_sync_transfer_at")

    val targets: Flow<List<BrandTarget>> = dao.observeTargets().map { list ->
        orderTargets(list.map { it.toDomain() })
    }

    val monthlyTargetHistory: Flow<List<MonthlyTargetSnapshot>> = dao.observeMonthlyTargetSnapshots().map { list ->
        list.map { it.toDomain() }
    }

    val stockItems: Flow<List<StockItem>> = dao.observeStockItems().map { list ->
        list.map { it.toDomain() }
    }

    val policyNotes: Flow<List<BrandPolicyNote>> = dao.observePolicyNotes().map { list ->
        list.map { it.toDomain() }
    }

    val incentives: Flow<List<IncentiveRule>> = dao.observeIncentives().map { list ->
        list.map { it.toDomain() }
    }

    val claims: Flow<List<Claim>> = dao.observeClaims().map { list ->
        list.map { it.toDomain() }
    }

    val dailySales: Flow<List<DailySale>> = dao.observeDailySales().map { list ->
        list.map { it.toDomain() }
    }

    val installmentSales: Flow<List<InstallmentSale>> = dao.observeSalesWithReceipts().map { list ->
        list.map { it.toDomain() }
    }

    val scanHistory: Flow<List<ScanHistoryRecord>> = dao.observeScanHistory().map { list ->
        list.map { it.toDomain() }
    }

    val liftingBatches: Flow<List<LiftingBatch>> = dao.observeLiftingBatches().map { list ->
        list.map { it.toDomain() }
    }

    val offerActions: Flow<List<OfferAction>> = dao.observeOfferActions().map { list ->
        list.map { it.toDomain() }
    }

    val lastBackupAtMillis: Flow<Long?> = context.settingsDataStore.data.map { prefs ->
        prefs[lastBackupKey]
    }

    val shopProfile: Flow<ShopProfile> = context.settingsDataStore.data.map { prefs ->
        ShopProfile(
            shopName = prefs[shopNameKey]?.takeIf { it.isNotBlank() } ?: "Firoza Enterprise",
            ownerName = prefs[ownerNameKey] ?: "",
            shopPhone = prefs[shopPhoneKey] ?: "",
            activeMonth = prefs[activeMonthKey]?.takeIf { it.isNotBlank() } ?: "চলতি মাস"
        )
    }

    val pinLockState: Flow<PinLockState> = context.settingsDataStore.data.map { prefs ->
        PinLockState(
            enabled = (prefs[pinEnabledKey] == true) &&
                !prefs[pinSaltKey].isNullOrBlank() &&
                !prefs[pinHashKey].isNullOrBlank(),
            failedAttempts = prefs[pinFailedAttemptsKey] ?: 0,
            lockoutUntilMillis = prefs[pinLockoutUntilKey] ?: 0L
        )
    }

    val customers: Flow<List<CustomerProfile>> = extDao.observeCustomers().map { list ->
        list.map { it.toDomain() }
    }

    val staffMembers: Flow<List<StaffMember>> = extDao.observeStaffMembers().map { list ->
        list.map { it.toDomain() }
    }

    val policyDocuments: Flow<List<PolicyDocument>> = extDao.observePolicyDocuments().map { list ->
        list.map { it.toDomain() }
    }

    val bankReconciliations: Flow<List<BankReconciliationEntry>> = extDao.observeBankReconciliations().map { list ->
        list.map { it.toDomain() }
    }

    val reminders: Flow<List<ReminderItem>> = extDao.observeReminders().map { list ->
        list.map { it.toDomain() }
    }

    val auditLogs: Flow<List<AuditLogEntry>> = extDao.observeAuditLogs().map { list ->
        list.map { it.toDomain() }
    }

    val cashBookEntries: Flow<List<CashBookEntry>> = extDao.observeCashBookEntries().map { list ->
        list.map { it.toDomain() }
    }

    val appPreferences: Flow<AppPreferences> = context.settingsDataStore.data.map { prefs ->
        AppPreferences(
            themeMode = AppThemeMode.entries.firstOrNull { it.name == prefs[themeModeKey] } ?: AppThemeMode.SYSTEM,
            language = AppLanguage.entries.firstOrNull { it.name == prefs[languageKey] } ?: AppLanguage.BN,
            autoLockOnBackground = prefs[autoLockKey] ?: true,
            activeStaffName = prefs[activeStaffNameKey]?.takeIf { it.isNotBlank() } ?: "মালিক",
            activeRole = UserRole.entries.firstOrNull { it.name == prefs[activeRoleKey] } ?: UserRole.OWNER,
            lastSyncTransferAtMillis = prefs[lastSyncTransferKey]
        )
    }

    private suspend fun logAudit(
        action: AuditActionType,
        entityType: String,
        entityId: String = "",
        summary: String
    ) {
        runCatching {
            val prefs = appPreferences.first()
            extDao.insertAuditLog(
                AuditLogEntity(
                    id = IdGenerator.newId("audit"),
                    actionType = action.name,
                    entityType = entityType,
                    entityId = entityId,
                    summary = summary,
                    actorName = prefs.activeStaffName,
                    actorRole = prefs.activeRole.name,
                    createdAtMillis = System.currentTimeMillis()
                )
            )
        }
    }

    suspend fun ensureInitialTargets() {
        val existing = dao.getTargetsOnce()
        if (existing.isEmpty()) {
            val activeMonth = shopProfile.first().activeMonth
            val defaults = initialTargets(activeMonth).map { it.toEntity() }
            dao.upsertTargets(defaults)
        }
    }

    suspend fun saveTarget(target: BrandTarget) {
        dao.upsertTarget(target.toEntity())
    }

    suspend fun adjustBrandTargetAchieved(brandId: String, qtyDelta: Int, amountDelta: Double) {
        val activeMonth = shopProfile.first().activeMonth
        dao.adjustTargetDelta(brandId, qtyDelta, amountDelta, activeMonth)
    }

    suspend fun archiveCurrentMonthAndStartNext(
        archivedMonthLabel: String,
        nextMonthLabel: String,
        carryOverTargets: Boolean
    ) {
        val now = System.currentTimeMillis()
        val labelToSave = archivedMonthLabel.trim().ifBlank { "আগের মাস" }
        val nextLabel = nextMonthLabel.trim().ifBlank { "চলতি মাস" }
        val currentTargets = orderTargets(dao.getTargetsOnce().map { it.toDomain() })

        val snapshots = currentTargets.map { target ->
            MonthlyTargetSnapshot(
                id = "${labelToSave}__${target.brandId}__$now",
                monthLabel = labelToSave,
                brandId = target.brandId,
                targetQty = target.targetQty,
                achievedQty = target.achievedQty,
                targetAmount = target.targetAmount,
                achievedAmount = target.achievedAmount,
                archivedAtMillis = now
            ).toEntity()
        }

        val nextTargets = currentTargets.map { current ->
            BrandTarget(
                brandId = current.brandId,
                targetQty = if (carryOverTargets) current.targetQty else 0,
                achievedQty = 0,
                targetAmount = if (carryOverTargets) current.targetAmount else 0.0,
                achievedAmount = 0.0,
                month = nextLabel
            ).toEntity()
        }

        dao.archiveMonthAndReset(snapshots, nextTargets)
        val currentProfile = shopProfile.first()
        saveShopProfile(currentProfile.copy(activeMonth = nextLabel))
        logAudit(AuditActionType.ARCHIVE, "MonthlyTarget", labelToSave, "মাস আর্কাইভ: $labelToSave -> $nextLabel")
    }

    suspend fun deleteArchivedMonth(monthLabel: String) {
        dao.deleteMonthlySnapshotsByLabel(monthLabel)
        logAudit(AuditActionType.DELETE, "MonthlyTarget", monthLabel, "আর্কাইভ মাস মোছা হয়েছে: $monthLabel")
    }

    suspend fun saveStockItem(item: StockItem) {
        dao.upsertStockItem(item.toEntity())
        logAudit(AuditActionType.UPDATE, "StockItem", item.id, "স্টক আপডেট: ${item.model} (${item.imei.ifBlank { "No IMEI" }})")
    }

    suspend fun saveStockItemsBatch(items: List<StockItem>) {
        if (items.isEmpty()) return
        dao.saveStockItemsBatchAtomically(items.map { it.toEntity() })
        val summaryModels = items.map { it.model }.distinct().take(3).joinToString(", ")
        logAudit(
            AuditActionType.CREATE,
            "StockBatch",
            items.first().id,
            "ব্যাচ স্টক যোগ: ${items.size} পিস ($summaryModels)"
        )
    }

    suspend fun removeStockItem(id: String) {
        dao.deleteStockItem(id)
        logAudit(AuditActionType.DELETE, "StockItem", id, "স্টক আইটেম মোছা হয়েছে")
    }

    suspend fun savePolicyNote(note: BrandPolicyNote) {
        dao.upsertPolicyNote(note.toEntity())
    }

    suspend fun saveIncentive(rule: IncentiveRule) {
        dao.upsertIncentive(rule.toEntity())
    }

    suspend fun removeIncentive(id: String) {
        dao.deleteIncentive(id)
    }

    suspend fun saveClaim(claim: Claim) {
        dao.upsertClaim(claim.toEntity())
        logAudit(AuditActionType.UPDATE, "Claim", claim.id, "ক্লেইম সেভ: ${claim.title} (${claim.amount})")
    }

    suspend fun setClaimStatus(id: String, status: ClaimStatus) {
        val current = claims.first().firstOrNull { it.id == id } ?: return
        dao.upsertClaim(current.copy(status = status).toEntity())
        logAudit(AuditActionType.STATUS, "Claim", id, "ক্লেইম স্ট্যাটাস: ${current.title} -> ${status.name}")
    }

    suspend fun removeClaim(id: String) {
        dao.deleteClaim(id)
        logAudit(AuditActionType.DELETE, "Claim", id, "ক্লেইম মোছা হয়েছে")
    }

    suspend fun saveDailySale(
        sale: DailySale,
        syncTarget: Boolean,
        stockIdHint: String? = null
    ) {
        val activeMonth = shopProfile.first().activeMonth
        dao.saveDailySaleAtomically(
            sale = sale.copy(syncedToTarget = syncTarget).toEntity(),
            defaultMonth = activeMonth,
            stockIdHint = stockIdHint
        )
        logAudit(AuditActionType.CREATE, "DailySale", sale.id, "বিক্রি সেভ: ${sale.model} (${sale.totalAmount})")
    }

    suspend fun saveDailySalesBatch(
        sales: List<DailySale>,
        syncTarget: Boolean,
        stockIdHintsBySaleId: Map<String, String> = emptyMap()
    ) {
        if (sales.isEmpty()) return
        val activeMonth = shopProfile.first().activeMonth
        val entities = sales.map { it.copy(syncedToTarget = syncTarget).toEntity() }
        dao.saveDailySalesBatchAtomically(
            sales = entities,
            defaultMonth = activeMonth,
            stockIdHintsBySaleId = stockIdHintsBySaleId
        )
        val totalQty = sales.sumOf { it.quantity }
        val totalAmt = sales.sumOf { it.totalAmount }
        logAudit(
            AuditActionType.CREATE,
            "DailySaleBatch",
            sales.first().id,
            "মাল্টি প্রোডাক্ট বিক্রি: ${sales.size} লাইন ($totalQty পিস), মোট $totalAmt"
        )
    }

    suspend fun removeDailySale(id: String) {
        val activeMonth = shopProfile.first().activeMonth
        dao.deleteDailySaleAtomically(id, activeMonth)
        logAudit(AuditActionType.DELETE, "DailySale", id, "দৈনিক বিক্রি মোছা হয়েছে")
    }

    suspend fun saveInstallmentSale(
        sale: InstallmentSale,
        syncTarget: Boolean = false,
        stockIdHint: String? = null
    ) {
        val activeMonth = shopProfile.first().activeMonth
        val entity = sale.copy(syncedToTarget = syncTarget).toEntity()
        val receipts = sale.receipts.map { it.toEntity(sale.id) }
        dao.saveInstallmentSaleAtomically(
            sale = entity,
            receipts = receipts,
            defaultMonth = activeMonth,
            stockIdHint = stockIdHint
        )
        logAudit(AuditActionType.CREATE, "InstallmentSale", sale.id, "কিস্তি বিক্রি: ${sale.customerName} — ${sale.model}")
    }

    suspend fun removeInstallmentSale(id: String) {
        val activeMonth = shopProfile.first().activeMonth
        dao.deleteInstallmentSaleAtomically(id, activeMonth)
        logAudit(AuditActionType.DELETE, "InstallmentSale", id, "কিস্তি বিক্রি মোছা হয়েছে")
    }

    suspend fun recordSettlementReceipt(saleId: String, receipt: SettlementReceipt) {
        val sale = installmentSales.first().firstOrNull { it.id == saleId } ?: return
        val updated = sale.copy(receipts = sale.receipts + receipt)
        dao.saveSaleWithReceipts(
            updated.toEntity(),
            updated.receipts.map { it.toEntity(updated.id) }
        )
        logAudit(AuditActionType.CREATE, "SettlementReceipt", receipt.id, "রিসিট জমা: ${sale.customerName} (${receipt.amount})")
    }

    suspend fun removeSettlementReceipt(saleId: String, receiptId: String) {
        dao.deleteReceiptById(receiptId)
        logAudit(AuditActionType.DELETE, "SettlementReceipt", receiptId, "সেটেলমেন্ট রিসিট মোছা হয়েছে (বিক্রি: $saleId)")
    }

    suspend fun saveShopProfile(profile: ShopProfile) {
        context.settingsDataStore.edit { prefs ->
            prefs[shopNameKey] = profile.shopName.trim().ifBlank { "Firoza Enterprise" }
            prefs[ownerNameKey] = profile.ownerName.trim()
            prefs[shopPhoneKey] = profile.shopPhone.trim()
            prefs[activeMonthKey] = profile.activeMonth.trim().ifBlank { "চলতি মাস" }
        }
    }

    suspend fun setPin(pin: String) {
        val clean = pin.trim()
        require(clean.length in 4..6 && clean.all(Char::isDigit)) {
            "পিন ৪ থেকে ৬ সংখ্যার হতে হবে।"
        }
        val salt = SecurityUtils.generateSaltBase64()
        val hash = SecurityUtils.hashPin(clean, salt)
        context.settingsDataStore.edit { prefs ->
            prefs[pinEnabledKey] = true
            prefs[pinSaltKey] = salt
            prefs[pinHashKey] = hash
            prefs[pinFailedAttemptsKey] = 0
            prefs[pinLockoutUntilKey] = 0L
        }
        logAudit(AuditActionType.SECURITY, "Security", "pin", "অ্যাপ পিন লক চালু/পরিবর্তন করা হয়েছে")
    }

    suspend fun verifyPin(pin: String, nowMillis: Long = System.currentTimeMillis()): PinVerifyResult {
        val prefs = context.settingsDataStore.data.first()
        val enabled = prefs[pinEnabledKey] == true
        val salt = prefs[pinSaltKey].orEmpty()
        val expectedHash = prefs[pinHashKey].orEmpty()
        if (!enabled || salt.isBlank() || expectedHash.isBlank()) {
            return PinVerifyResult.Success
        }
        val lockoutUntil = prefs[pinLockoutUntilKey] ?: 0L
        if (lockoutUntil > nowMillis) {
            return PinVerifyResult.LockedOut(lockoutUntil)
        }
        val ok = SecurityUtils.verifyPin(pin.trim(), salt, expectedHash)
        return if (ok) {
            context.settingsDataStore.edit { mutable ->
                mutable[pinFailedAttemptsKey] = 0
                mutable[pinLockoutUntilKey] = 0L
            }
            PinVerifyResult.Success
        } else {
            val attempts = (prefs[pinFailedAttemptsKey] ?: 0) + 1
            val lockUntil = if (attempts >= MAX_PIN_ATTEMPTS) {
                nowMillis + LOCKOUT_DURATION_MILLIS
            } else {
                0L
            }
            context.settingsDataStore.edit { mutable ->
                mutable[pinFailedAttemptsKey] = attempts
                mutable[pinLockoutUntilKey] = lockUntil
            }
            if (lockUntil > nowMillis) {
                PinVerifyResult.LockedOut(lockUntil)
            } else {
                PinVerifyResult.Invalid(remainingAttempts = (MAX_PIN_ATTEMPTS - attempts).coerceAtLeast(0))
            }
        }
    }

    suspend fun disablePin() {
        context.settingsDataStore.edit { prefs ->
            prefs[pinEnabledKey] = false
            prefs.remove(pinSaltKey)
            prefs.remove(pinHashKey)
            prefs[pinFailedAttemptsKey] = 0
            prefs[pinLockoutUntilKey] = 0L
        }
        logAudit(AuditActionType.SECURITY, "Security", "pin", "অ্যাপ পিন লক বন্ধ করা হয়েছে")
    }

    suspend fun saveScanRecord(record: ScanHistoryRecord) {
        dao.upsertScanHistory(record.toEntity())
    }

    suspend fun removeScanRecord(id: String) {
        dao.deleteScanHistory(id)
    }

    suspend fun clearScanHistory() {
        dao.clearAllScanHistory()
    }

    suspend fun saveLiftingBatch(batch: LiftingBatch) {
        dao.upsertLiftingBatch(batch.toEntity())
    }

    suspend fun removeLiftingBatch(id: String) {
        dao.deleteLiftingBatch(id)
    }

    suspend fun saveOfferAction(action: OfferAction) {
        dao.upsertOfferAction(action.toEntity())
    }

    suspend fun removeOfferAction(id: String) {
        dao.deleteOfferAction(id)
    }

    suspend fun saveCustomerProfile(profile: CustomerProfile) {
        extDao.upsertCustomer(profile.toEntity())
        logAudit(AuditActionType.UPDATE, "Customer", profile.id, "গ্রাহক প্রোফাইল: ${profile.name}")
    }

    suspend fun removeCustomerProfile(id: String) {
        extDao.deleteCustomer(id)
        logAudit(AuditActionType.DELETE, "Customer", id, "গ্রাহক প্রোফাইল মোছা হয়েছে")
    }

    suspend fun saveStaffMember(member: StaffMember) {
        extDao.upsertStaffMember(member.toEntity())
        logAudit(AuditActionType.UPDATE, "Staff", member.id, "স্টাফ/রিটেইলার: ${member.name} (${member.role.name})")
    }

    suspend fun removeStaffMember(id: String) {
        extDao.deleteStaffMember(id)
        logAudit(AuditActionType.DELETE, "Staff", id, "স্টাফ/রিটেইলার মোছা হয়েছে")
    }

    suspend fun savePolicyDocument(doc: PolicyDocument) {
        extDao.upsertPolicyDocument(doc.toEntity())
        logAudit(AuditActionType.UPDATE, "PolicyDocument", doc.id, "পলিসি: ${doc.title}")
    }

    suspend fun removePolicyDocument(id: String) {
        extDao.deletePolicyDocument(id)
        logAudit(AuditActionType.DELETE, "PolicyDocument", id, "পলিসি ডকুমেন্ট মোছা হয়েছে")
    }

    suspend fun saveBankReconciliation(entry: BankReconciliationEntry) {
        extDao.upsertBankReconciliation(entry.toEntity())
        logAudit(AuditActionType.UPDATE, "BankReconciliation", entry.id, "ব্যাংক মিলান: ${entry.partnerOrBank} (${entry.status.name})")
    }

    suspend fun removeBankReconciliation(id: String) {
        extDao.deleteBankReconciliation(id)
        logAudit(AuditActionType.DELETE, "BankReconciliation", id, "ব্যাংক মিলান এন্ট্রি মোছা হয়েছে")
    }

    suspend fun saveReminder(item: ReminderItem) {
        extDao.upsertReminder(item.toEntity())
        logAudit(AuditActionType.UPDATE, "Reminder", item.id, "রিমাইন্ডার: ${item.title}")
    }

    suspend fun removeReminder(id: String) {
        extDao.deleteReminder(id)
        logAudit(AuditActionType.DELETE, "Reminder", id, "রিমাইন্ডার মোছা হয়েছে")
    }

    suspend fun saveCashBookEntry(entry: CashBookEntry) {
        extDao.upsertCashBookEntry(entry.toEntity())
        logAudit(AuditActionType.CREATE, "CashBook", entry.id, "ক্যাশ বুক (${entry.type.name}): ${entry.category} ${entry.amount}")
    }

    suspend fun removeCashBookEntry(id: String) {
        extDao.deleteCashBookEntry(id)
        logAudit(AuditActionType.DELETE, "CashBook", id, "ক্যাশ বুক এন্ট্রি মোছা হয়েছে")
    }

    suspend fun clearAuditLogs() {
        extDao.clearAllAuditLogs()
    }

    suspend fun updateAppPreferences(transform: (AppPreferences) -> AppPreferences) {
        val updated = transform(appPreferences.first())
        context.settingsDataStore.edit { prefs ->
            prefs[themeModeKey] = updated.themeMode.name
            prefs[languageKey] = updated.language.name
            prefs[autoLockKey] = updated.autoLockOnBackground
            prefs[activeStaffNameKey] = updated.activeStaffName.trim().ifBlank { "মালিক" }
            prefs[activeRoleKey] = updated.activeRole.name
            if (updated.lastSyncTransferAtMillis != null) {
                prefs[lastSyncTransferKey] = updated.lastSyncTransferAtMillis
            }
        }
    }

    suspend fun markSyncTransferDone(summary: String, timestampMillis: Long = System.currentTimeMillis()) {
        updateAppPreferences { it.copy(lastSyncTransferAtMillis = timestampMillis) }
        logAudit(AuditActionType.SYNC, "SyncPackage", "local", summary)
    }

    suspend fun importAll(
        targets: List<BrandTarget>,
        incentives: List<IncentiveRule>,
        claims: List<Claim>,
        sales: List<InstallmentSale>,
        policyNotes: List<BrandPolicyNote> = emptyList(),
        dailySalesList: List<DailySale> = emptyList(),
        scanHistoryList: List<ScanHistoryRecord> = emptyList(),
        liftingBatchesList: List<LiftingBatch> = emptyList(),
        offerActionsList: List<OfferAction> = emptyList(),
        monthlyTargetsList: List<MonthlyTargetSnapshot> = emptyList(),
        stockItemsList: List<StockItem> = emptyList(),
        shopProfileToRestore: ShopProfile? = null,
        customersList: List<CustomerProfile> = emptyList(),
        staffList: List<StaffMember> = emptyList(),
        policyDocsList: List<PolicyDocument> = emptyList(),
        reconciliationsList: List<BankReconciliationEntry> = emptyList(),
        remindersList: List<ReminderItem> = emptyList(),
        auditLogsList: List<AuditLogEntry> = emptyList(),
        cashBookList: List<CashBookEntry> = emptyList(),
        appPrefsToRestore: AppPreferences? = null,
        restoreMode: RestoreMode = RestoreMode.REPLACE
    ) {
        val orderedTargets = orderTargets(targets)
        val saleEntities = sales.map { it.toEntity() }
        val receiptEntities = sales.flatMap { s -> s.receipts.map { r -> r.toEntity(s.id) } }
        when (restoreMode) {
            RestoreMode.REPLACE -> {
                dao.importAll(
                    targets = orderedTargets.map { it.toEntity() },
                    incentives = incentives.map { it.toEntity() },
                    claims = claims.map { it.toEntity() },
                    sales = saleEntities,
                    receipts = receiptEntities,
                    policyNotes = policyNotes.map { it.toEntity() },
                    dailySales = dailySalesList.map { it.toEntity() },
                    scanHistory = scanHistoryList.map { it.toEntity() },
                    liftingBatches = liftingBatchesList.map { it.toEntity() },
                    offerActions = offerActionsList.map { it.toEntity() },
                    monthlyTargets = monthlyTargetsList.map { it.toEntity() },
                    stockItems = stockItemsList.map { it.toEntity() }
                )
                extDao.replaceExtendedAll(
                    customers = customersList.map { it.toEntity() },
                    staff = staffList.map { it.toEntity() },
                    policyDocs = policyDocsList.map { it.toEntity() },
                    reconciliations = reconciliationsList.map { it.toEntity() },
                    reminders = remindersList.map { it.toEntity() },
                    auditLogs = auditLogsList.map { it.toEntity() },
                    cashBook = cashBookList.map { it.toEntity() }
                )
                if (shopProfileToRestore != null) {
                    saveShopProfile(shopProfileToRestore)
                }
                if (appPrefsToRestore != null) {
                    updateAppPreferences { appPrefsToRestore }
                }
                logAudit(AuditActionType.RESTORE, "Backup", restoreMode.name, "ব্যাকআপ রিস্টোর (REPLACE)")
            }
            RestoreMode.MERGE -> {
                dao.mergeAll(
                    targets = orderedTargets.map { it.toEntity() },
                    incentives = incentives.map { it.toEntity() },
                    claims = claims.map { it.toEntity() },
                    sales = saleEntities,
                    receipts = receiptEntities,
                    policyNotes = policyNotes.map { it.toEntity() },
                    dailySales = dailySalesList.map { it.toEntity() },
                    scanHistory = scanHistoryList.map { it.toEntity() },
                    liftingBatches = liftingBatchesList.map { it.toEntity() },
                    offerActions = offerActionsList.map { it.toEntity() },
                    monthlyTargets = monthlyTargetsList.map { it.toEntity() },
                    stockItems = stockItemsList.map { it.toEntity() }
                )
                extDao.mergeExtendedAll(
                    customers = customersList.map { it.toEntity() },
                    staff = staffList.map { it.toEntity() },
                    policyDocs = policyDocsList.map { it.toEntity() },
                    reconciliations = reconciliationsList.map { it.toEntity() },
                    reminders = remindersList.map { it.toEntity() },
                    auditLogs = auditLogsList.map { it.toEntity() },
                    cashBook = cashBookList.map { it.toEntity() }
                )
                logAudit(AuditActionType.RESTORE, "Backup", restoreMode.name, "ব্যাকআপ মার্জ সম্পন্ন (MERGE)")
            }
        }
    }

    suspend fun clearAllData() {
        importAll(
            targets = initialTargets(),
            incentives = emptyList(),
            claims = emptyList(),
            sales = emptyList(),
            policyNotes = emptyList(),
            dailySalesList = emptyList(),
            scanHistoryList = emptyList(),
            liftingBatchesList = emptyList(),
            offerActionsList = emptyList(),
            monthlyTargetsList = emptyList(),
            stockItemsList = emptyList(),
            customersList = emptyList(),
            staffList = emptyList(),
            policyDocsList = emptyList(),
            reconciliationsList = emptyList(),
            remindersList = emptyList(),
            auditLogsList = emptyList(),
            cashBookList = emptyList(),
            restoreMode = RestoreMode.REPLACE
        )
    }

    suspend fun markBackupDone(timestampMillis: Long = System.currentTimeMillis()) {
        context.settingsDataStore.edit { prefs ->
            prefs[lastBackupKey] = timestampMillis
        }
    }

    sealed interface PinVerifyResult {
        data object Success : PinVerifyResult
        data class Invalid(val remainingAttempts: Int) : PinVerifyResult
        data class LockedOut(val lockoutUntilMillis: Long) : PinVerifyResult
    }

    companion object {
        const val MAX_PIN_ATTEMPTS = 5
        const val LOCKOUT_DURATION_MILLIS = 30_000L

        fun initialTargets(month: String = "চলতি মাস"): List<BrandTarget> =
            kBrands.map { BrandTarget(brandId = it.id, month = month) }

        fun orderTargets(list: List<BrandTarget>): List<BrandTarget> {
            val order = kBrands.map { it.id }
            val byId = list.associateBy { it.brandId }.toMutableMap()
            return order.map { id ->
                byId[id] ?: BrandTarget(brandId = id, month = "চলতি মাস")
            }
        }
    }
}
