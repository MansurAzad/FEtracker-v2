package com.example.data.repository

import android.content.Context
import android.os.Build
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.core.constants.kBrands
import com.example.core.security.RoleAccessControl
import com.example.core.utils.IdGenerator
import com.example.core.utils.SecurityUtils
import com.example.data.local.AppDatabase
import com.example.data.local.AuditLogEntity
import com.example.data.local.SyncOutboxEntity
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
import com.example.data.model.CloudMemberProfile
import com.example.data.model.CloudSessionState
import com.example.data.model.CloudSyncStatus
import com.example.data.model.CustomerProfile
import com.example.data.model.DailySale
import com.example.data.model.DashboardMode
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
import com.example.data.remote.ShopJoinOutcome
import com.example.data.remote.SupabaseAuthSession
import com.example.data.remote.SupabaseClient
import com.example.data.remote.SupabaseConfig
import com.example.data.remote.SupabaseDtoMappers
import com.example.data.remote.SupabaseDtoMappers.toRemoteJson
import com.example.data.remote.SupabaseHttpException
import com.example.data.remote.SupabaseRealtimeClient
import com.example.data.remote.SupabaseTables
import com.example.widget.WidgetRefreshCoordinator
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(name = "firoza_prefs")

class TrackerRepository(
    private val context: Context,
    db: AppDatabase = AppDatabase.getInstance(context),
    private val supabaseClient: SupabaseClient = SupabaseClient(),
    val realtimeClient: SupabaseRealtimeClient = SupabaseRealtimeClient(),
    private val cloudConfiguredOverride: Boolean? = null
) {
    private val dao = db.trackerDao()
    private val extDao = db.extendedDao()
    private val json = Json { ignoreUnknownKeys = true; isLenient = true }
    private val syncMutex = Mutex()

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
    private val preferredDashboardModeKey = stringPreferencesKey("preferred_dashboard_mode")
    private val activeStaffPermissionsJsonKey = stringPreferencesKey("active_staff_permissions_json")
    private val activeUserIsActiveKey = booleanPreferencesKey("active_user_is_active")
    private val activeAssignedBrandIdKey = stringPreferencesKey("active_assigned_brand_id")
    private val widgetMaskSensitiveKey = booleanPreferencesKey("widget_mask_sensitive")

    // Cloud Session Keys
    private val cloudAccessTokenKey = stringPreferencesKey("cloud_access_token")
    private val cloudRefreshTokenKey = stringPreferencesKey("cloud_refresh_token")
    private val cloudUserIdKey = stringPreferencesKey("cloud_user_id")
    private val cloudUserEmailKey = stringPreferencesKey("cloud_user_email")
    private val cloudUserFullNameKey = stringPreferencesKey("cloud_user_full_name")
    private val cloudShopIdKey = stringPreferencesKey("cloud_shop_id")
    private val cloudShopNameKey = stringPreferencesKey("cloud_shop_name")
    private val cloudShopJoinCodeKey = stringPreferencesKey("cloud_shop_join_code")
    private val cloudRoleKey = stringPreferencesKey("cloud_role")
    private val cloudPermsJsonKey = stringPreferencesKey("cloud_perms_json")
    private val cloudAssignedBrandKey = stringPreferencesKey("cloud_assigned_brand")
    private val cloudBranchKey = stringPreferencesKey("cloud_branch")
    private val cloudIsActiveKey = booleanPreferencesKey("cloud_is_active")
    private val cloudDeviceTagKey = stringPreferencesKey("cloud_device_tag")
    private val cloudLastSyncMillisKey = longPreferencesKey("cloud_last_sync_millis")
    private val shopProfileDirtyKey = booleanPreferencesKey("shop_profile_dirty")

    private val _syncStatus = MutableStateFlow(CloudSyncStatus.IDLE)
    private val _lastSyncError = MutableStateFlow<String?>(null)
    private val _cloudTeamMembers = MutableStateFlow<List<CloudMemberProfile>>(emptyList())
    val cloudTeamMembers: StateFlow<List<CloudMemberProfile>> = _cloudTeamMembers.asStateFlow()

    val isCloudConfigured: Boolean
        get() = cloudConfiguredOverride ?: SupabaseConfig.isConfigured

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

    val pendingOutboxCount: Flow<Int> = extDao.observeOutboxCount()

    val appPreferences: Flow<AppPreferences> = context.settingsDataStore.data.map { prefs ->
        AppPreferences(
            themeMode = AppThemeMode.entries.firstOrNull { it.name == prefs[themeModeKey] } ?: AppThemeMode.SYSTEM,
            language = AppLanguage.entries.firstOrNull { it.name == prefs[languageKey] } ?: AppLanguage.BN,
            autoLockOnBackground = prefs[autoLockKey] ?: true,
            activeStaffName = prefs[activeStaffNameKey]?.takeIf { it.isNotBlank() } ?: "মালিক",
            activeRole = UserRole.entries.firstOrNull { it.name == prefs[activeRoleKey] } ?: UserRole.OWNER,
            lastSyncTransferAtMillis = prefs[lastSyncTransferKey],
            preferredDashboardMode = DashboardMode.entries.firstOrNull { it.name == prefs[preferredDashboardModeKey] } ?: DashboardMode.AUTO,
            activeStaffPermissionsJson = prefs[activeStaffPermissionsJsonKey].orEmpty(),
            activeUserIsActive = prefs[activeUserIsActiveKey] ?: true,
            activeAssignedBrandId = prefs[activeAssignedBrandIdKey].orEmpty(),
            widgetMaskSensitive = prefs[widgetMaskSensitiveKey] ?: false
        )
    }

    val cloudSessionState: Flow<CloudSessionState> = kotlinx.coroutines.flow.combine(
        context.settingsDataStore.data,
        _syncStatus,
        realtimeClient.connected,
        _lastSyncError,
        pendingOutboxCount
    ) { prefs, syncStatus, rtConnected, lastErr, outboxCnt ->
        val token = prefs[cloudAccessTokenKey].orEmpty()
        val uid = prefs[cloudUserIdKey].orEmpty()
        val shopId = prefs[cloudShopIdKey].orEmpty()
        val signedIn = token.isNotBlank() && uid.isNotBlank()
        val computedStatus = when {
            !isCloudConfigured -> CloudSyncStatus.NOT_CONFIGURED
            !signedIn -> CloudSyncStatus.SIGNED_OUT
            syncStatus == CloudSyncStatus.SYNCING -> CloudSyncStatus.SYNCING
            syncStatus == CloudSyncStatus.ERROR -> CloudSyncStatus.ERROR
            outboxCnt > 0 -> CloudSyncStatus.OFFLINE_QUEUED
            syncStatus == CloudSyncStatus.SYNCED -> CloudSyncStatus.SYNCED
            else -> CloudSyncStatus.IDLE
        }
        CloudSessionState(
            isConfigured = isCloudConfigured,
            isSignedIn = signedIn,
            userId = uid,
            email = prefs[cloudUserEmailKey].orEmpty(),
            fullName = prefs[cloudUserFullNameKey].orEmpty(),
            shopId = shopId,
            shopName = prefs[cloudShopNameKey].orEmpty().ifBlank { prefs[shopNameKey].orEmpty() },
            shopJoinCode = prefs[cloudShopJoinCodeKey].orEmpty(),
            role = UserRole.entries.firstOrNull { it.name == prefs[cloudRoleKey] } ?: UserRole.OWNER,
            permissions = RoleAccessControl.decodeOverridesJson(prefs[cloudPermsJsonKey]),
            assignedBrandId = prefs[cloudAssignedBrandKey].orEmpty(),
            branchOrShop = prefs[cloudBranchKey].orEmpty(),
            isActive = prefs[cloudIsActiveKey] ?: true,
            deviceTag = prefs[cloudDeviceTagKey]?.takeIf { it.isNotBlank() } ?: defaultDeviceTag(),
            lastCloudSyncMillis = prefs[cloudLastSyncMillisKey],
            syncStatus = computedStatus,
            realtimeConnected = rtConnected,
            lastSyncError = lastErr
        )
    }

    private fun defaultDeviceTag(): String {
        val manu = Build.MANUFACTURER.orEmpty().trim()
        val model = Build.MODEL.orEmpty().trim()
        return listOf(manu, model).filter { it.isNotBlank() }.joinToString(" ").ifBlank { "Android Device" }
    }

    private suspend fun getSessionMeta(): Triple<String, String, String> {
        val prefs = context.settingsDataStore.data.first()
        return Triple(
            prefs[cloudAccessTokenKey].orEmpty(),
            prefs[cloudShopIdKey].orEmpty(),
            prefs[cloudUserIdKey].orEmpty()
        )
    }

    private suspend fun enqueueUpsert(table: String, recordId: String, payload: JsonObject) {
        val (_, shopId, userId) = getSessionMeta()
        val prepared = if (shopId.isNotBlank()) {
            SupabaseDtoMappers.withShopId(payload, shopId, userId)
        } else {
            payload
        }
        extDao.upsertOutboxItem(
            SyncOutboxEntity(
                id = "${table}__${recordId}",
                tableName = table,
                recordId = recordId,
                operation = "UPSERT",
                payloadJson = prepared.toString(),
                createdAtMillis = System.currentTimeMillis()
            )
        )
        WidgetRefreshCoordinator.scheduleDebouncedRefresh(context)
    }

    private suspend fun enqueueDelete(table: String, recordId: String) {
        extDao.upsertOutboxItem(
            SyncOutboxEntity(
                id = "${table}__${recordId}",
                tableName = table,
                recordId = recordId,
                operation = "DELETE",
                payloadJson = "",
                createdAtMillis = System.currentTimeMillis()
            )
        )
        WidgetRefreshCoordinator.scheduleDebouncedRefresh(context)
    }

    private suspend fun logAudit(
        action: AuditActionType,
        entityType: String,
        entityId: String = "",
        summary: String,
        enqueueSync: Boolean = true
    ) {
        runCatching {
            val prefs = appPreferences.first()
            val entry = AuditLogEntity(
                id = IdGenerator.newId("audit"),
                actionType = action.name,
                entityType = entityType,
                entityId = entityId,
                summary = summary,
                actorName = prefs.activeStaffName,
                actorRole = prefs.activeRole.name,
                createdAtMillis = System.currentTimeMillis()
            )
            extDao.insertAuditLog(entry)
            if (enqueueSync) {
                val (_, shopId, userId) = getSessionMeta()
                enqueueUpsert(
                    SupabaseTables.AUDIT_LOGS,
                    entry.id,
                    entry.toDomain().toRemoteJson(shopId, userId)
                )
            }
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
        val (_, shopId, userId) = getSessionMeta()
        enqueueUpsert(SupabaseTables.BRAND_TARGETS, target.brandId, target.toRemoteJson(shopId, userId))
    }

    suspend fun adjustBrandTargetAchieved(brandId: String, qtyDelta: Int, amountDelta: Double) {
        val activeMonth = shopProfile.first().activeMonth
        dao.adjustTargetDelta(brandId, qtyDelta, amountDelta, activeMonth)
        val updated = dao.getTargetByBrandOnce(brandId)?.toDomain() ?: return
        val (_, shopId, userId) = getSessionMeta()
        enqueueUpsert(SupabaseTables.BRAND_TARGETS, brandId, updated.toRemoteJson(shopId, userId))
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
            )
        }

        val nextTargets = currentTargets.map { current ->
            BrandTarget(
                brandId = current.brandId,
                targetQty = if (carryOverTargets) current.targetQty else 0,
                achievedQty = 0,
                targetAmount = if (carryOverTargets) current.targetAmount else 0.0,
                achievedAmount = 0.0,
                month = nextLabel
            )
        }

        dao.archiveMonthAndReset(
            snapshots.map { it.toEntity() },
            nextTargets.map { it.toEntity() }
        )
        val (_, shopId, userId) = getSessionMeta()
        snapshots.forEach { snap ->
            enqueueUpsert(SupabaseTables.MONTHLY_TARGET_SNAPSHOTS, snap.id, snap.toRemoteJson(shopId, userId))
        }
        nextTargets.forEach { t ->
            enqueueUpsert(SupabaseTables.BRAND_TARGETS, t.brandId, t.toRemoteJson(shopId, userId))
        }

        val currentProfile = shopProfile.first()
        saveShopProfile(currentProfile.copy(activeMonth = nextLabel))
        logAudit(AuditActionType.ARCHIVE, "MonthlyTarget", labelToSave, "মাস আর্কাইভ: $labelToSave -> $nextLabel")
    }

    suspend fun deleteArchivedMonth(monthLabel: String) {
        val toDelete = dao.getMonthlyTargetSnapshotsOnce().filter { it.monthLabel == monthLabel }
        dao.deleteMonthlySnapshotsByLabel(monthLabel)
        toDelete.forEach { enqueueDelete(SupabaseTables.MONTHLY_TARGET_SNAPSHOTS, it.id) }
        logAudit(AuditActionType.DELETE, "MonthlyTarget", monthLabel, "আর্কাইভ মাস মোছা হয়েছে: $monthLabel")
    }

    suspend fun saveStockItem(item: StockItem) {
        dao.upsertStockItem(item.toEntity())
        val (_, shopId, userId) = getSessionMeta()
        enqueueUpsert(SupabaseTables.STOCK_ITEMS, item.id, item.toRemoteJson(shopId, userId))
        logAudit(AuditActionType.UPDATE, "StockItem", item.id, "স্টক আপডেট: ${item.model} (${item.imei.ifBlank { "No IMEI" }})")
    }

    suspend fun saveStockItemsBatch(items: List<StockItem>) {
        if (items.isEmpty()) return
        dao.saveStockItemsBatchAtomically(items.map { it.toEntity() })
        val (_, shopId, userId) = getSessionMeta()
        items.forEach { item ->
            enqueueUpsert(SupabaseTables.STOCK_ITEMS, item.id, item.toRemoteJson(shopId, userId))
        }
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
        enqueueDelete(SupabaseTables.STOCK_ITEMS, id)
        logAudit(AuditActionType.DELETE, "StockItem", id, "স্টক আইটেম মোছা হয়েছে")
    }

    suspend fun savePolicyNote(note: BrandPolicyNote) {
        dao.upsertPolicyNote(note.toEntity())
        val (_, shopId, userId) = getSessionMeta()
        enqueueUpsert(SupabaseTables.BRAND_POLICY_NOTES, note.brandId, note.toRemoteJson(shopId, userId))
    }

    suspend fun saveIncentive(rule: IncentiveRule) {
        dao.upsertIncentive(rule.toEntity())
        val (_, shopId, userId) = getSessionMeta()
        enqueueUpsert(SupabaseTables.INCENTIVE_RULES, rule.id, rule.toRemoteJson(shopId, userId))
    }

    suspend fun removeIncentive(id: String) {
        dao.deleteIncentive(id)
        enqueueDelete(SupabaseTables.INCENTIVE_RULES, id)
    }

    suspend fun saveClaim(claim: Claim) {
        dao.upsertClaim(claim.toEntity())
        val (_, shopId, userId) = getSessionMeta()
        enqueueUpsert(SupabaseTables.CLAIMS, claim.id, claim.toRemoteJson(shopId, userId))
        logAudit(AuditActionType.UPDATE, "Claim", claim.id, "ক্লেইম সেভ: ${claim.title} (${claim.amount})")
    }

    suspend fun setClaimStatus(id: String, status: ClaimStatus) {
        val current = claims.first().firstOrNull { it.id == id } ?: return
        val updated = current.copy(status = status)
        dao.upsertClaim(updated.toEntity())
        val (_, shopId, userId) = getSessionMeta()
        enqueueUpsert(SupabaseTables.CLAIMS, id, updated.toRemoteJson(shopId, userId))
        logAudit(AuditActionType.STATUS, "Claim", id, "ক্লেইম স্ট্যাটাস: ${current.title} -> ${status.name}")
    }

    suspend fun removeClaim(id: String) {
        dao.deleteClaim(id)
        enqueueDelete(SupabaseTables.CLAIMS, id)
        logAudit(AuditActionType.DELETE, "Claim", id, "ক্লেইম মোছা হয়েছে")
    }

    suspend fun saveDailySale(
        sale: DailySale,
        syncTarget: Boolean,
        stockIdHint: String? = null
    ) {
        val activeMonth = shopProfile.first().activeMonth
        val finalSale = sale.copy(syncedToTarget = syncTarget)
        dao.saveDailySaleAtomically(
            sale = finalSale.toEntity(),
            defaultMonth = activeMonth,
            stockIdHint = stockIdHint
        )
        val (_, shopId, userId) = getSessionMeta()
        enqueueUpsert(SupabaseTables.DAILY_SALES, finalSale.id, finalSale.toRemoteJson(shopId, userId))
        dao.getTargetByBrandOnce(finalSale.brandId)?.toDomain()?.let { updatedTarget ->
            enqueueUpsert(SupabaseTables.BRAND_TARGETS, updatedTarget.brandId, updatedTarget.toRemoteJson(shopId, userId))
        }
        dao.getStockItemsBySoldSaleIdOnce(finalSale.id).forEach { stk ->
            val domainStk = stk.toDomain()
            enqueueUpsert(SupabaseTables.STOCK_ITEMS, domainStk.id, domainStk.toRemoteJson(shopId, userId))
        }
        logAudit(AuditActionType.CREATE, "DailySale", sale.id, "বিক্রি সেভ: ${sale.model} (${sale.totalAmount})")
    }

    suspend fun saveDailySalesBatch(
        sales: List<DailySale>,
        syncTarget: Boolean,
        stockIdHintsBySaleId: Map<String, String> = emptyMap()
    ) {
        if (sales.isEmpty()) return
        val activeMonth = shopProfile.first().activeMonth
        val finalSales = sales.map { it.copy(syncedToTarget = syncTarget) }
        val entities = finalSales.map { it.toEntity() }
        dao.saveDailySalesBatchAtomically(
            sales = entities,
            defaultMonth = activeMonth,
            stockIdHintsBySaleId = stockIdHintsBySaleId
        )
        val (_, shopId, userId) = getSessionMeta()
        finalSales.forEach { s ->
            enqueueUpsert(SupabaseTables.DAILY_SALES, s.id, s.toRemoteJson(shopId, userId))
            dao.getStockItemsBySoldSaleIdOnce(s.id).forEach { stk ->
                val domainStk = stk.toDomain()
                enqueueUpsert(SupabaseTables.STOCK_ITEMS, domainStk.id, domainStk.toRemoteJson(shopId, userId))
            }
        }
        finalSales.map { it.brandId }.distinct().forEach { bId ->
            dao.getTargetByBrandOnce(bId)?.toDomain()?.let { updatedTarget ->
                enqueueUpsert(SupabaseTables.BRAND_TARGETS, updatedTarget.brandId, updatedTarget.toRemoteJson(shopId, userId))
            }
        }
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
        val previous = dao.getDailySaleByIdOnce(id)
        val previouslyLinkedStock = dao.getStockItemsBySoldSaleIdOnce(id)
        dao.deleteDailySaleAtomically(id, activeMonth)

        val (_, shopId, userId) = getSessionMeta()
        enqueueDelete(SupabaseTables.DAILY_SALES, id)
        previous?.brandId?.let { bId ->
            dao.getTargetByBrandOnce(bId)?.toDomain()?.let { updatedTarget ->
                enqueueUpsert(SupabaseTables.BRAND_TARGETS, updatedTarget.brandId, updatedTarget.toRemoteJson(shopId, userId))
            }
        }
        previouslyLinkedStock.forEach { oldStk ->
            dao.getStockItemByIdOnce(oldStk.id)?.toDomain()?.let { updatedStk ->
                enqueueUpsert(SupabaseTables.STOCK_ITEMS, updatedStk.id, updatedStk.toRemoteJson(shopId, userId))
            }
        }
        logAudit(AuditActionType.DELETE, "DailySale", id, "দৈনিক বিক্রি মোছা হয়েছে")
    }

    suspend fun saveInstallmentSale(
        sale: InstallmentSale,
        syncTarget: Boolean = false,
        stockIdHint: String? = null
    ) {
        val activeMonth = shopProfile.first().activeMonth
        val finalSale = sale.copy(syncedToTarget = syncTarget)
        val entity = finalSale.toEntity()
        val receipts = finalSale.receipts.map { it.toEntity(finalSale.id) }
        dao.saveInstallmentSaleAtomically(
            sale = entity,
            receipts = receipts,
            defaultMonth = activeMonth,
            stockIdHint = stockIdHint
        )
        val (_, shopId, userId) = getSessionMeta()
        enqueueUpsert(SupabaseTables.INSTALLMENT_SALES, finalSale.id, finalSale.toRemoteJson(shopId, userId))
        finalSale.receipts.forEach { rec ->
            enqueueUpsert(SupabaseTables.SETTLEMENT_RECEIPTS, rec.id, rec.toRemoteJson(shopId, finalSale.id, userId))
        }
        dao.getTargetByBrandOnce(finalSale.brandId)?.toDomain()?.let { updatedTarget ->
            enqueueUpsert(SupabaseTables.BRAND_TARGETS, updatedTarget.brandId, updatedTarget.toRemoteJson(shopId, userId))
        }
        dao.getStockItemsBySoldSaleIdOnce(finalSale.id).forEach { stk ->
            val domainStk = stk.toDomain()
            enqueueUpsert(SupabaseTables.STOCK_ITEMS, domainStk.id, domainStk.toRemoteJson(shopId, userId))
        }
        logAudit(AuditActionType.CREATE, "InstallmentSale", sale.id, "কিস্তি বিক্রি: ${sale.customerName} — ${sale.model}")
    }

    suspend fun removeInstallmentSale(id: String) {
        val activeMonth = shopProfile.first().activeMonth
        val previous = dao.getSaleWithReceiptsByIdOnce(id)
        val previouslyLinkedStock = dao.getStockItemsBySoldSaleIdOnce(id)
        dao.deleteInstallmentSaleAtomically(id, activeMonth)

        val (_, shopId, userId) = getSessionMeta()
        previous?.receipts?.forEach { rec ->
            enqueueDelete(SupabaseTables.SETTLEMENT_RECEIPTS, rec.id)
        }
        enqueueDelete(SupabaseTables.INSTALLMENT_SALES, id)
        previous?.sale?.brandId?.let { bId ->
            dao.getTargetByBrandOnce(bId)?.toDomain()?.let { updatedTarget ->
                enqueueUpsert(SupabaseTables.BRAND_TARGETS, updatedTarget.brandId, updatedTarget.toRemoteJson(shopId, userId))
            }
        }
        previouslyLinkedStock.forEach { oldStk ->
            dao.getStockItemByIdOnce(oldStk.id)?.toDomain()?.let { updatedStk ->
                enqueueUpsert(SupabaseTables.STOCK_ITEMS, updatedStk.id, updatedStk.toRemoteJson(shopId, userId))
            }
        }
        logAudit(AuditActionType.DELETE, "InstallmentSale", id, "কিস্তি বিক্রি মোছা হয়েছে")
    }

    suspend fun recordSettlementReceipt(saleId: String, receipt: SettlementReceipt) {
        val sale = installmentSales.first().firstOrNull { it.id == saleId } ?: return
        val updated = sale.copy(receipts = sale.receipts + receipt)
        dao.saveSaleWithReceipts(
            updated.toEntity(),
            updated.receipts.map { it.toEntity(updated.id) }
        )
        val (_, shopId, userId) = getSessionMeta()
        enqueueUpsert(SupabaseTables.SETTLEMENT_RECEIPTS, receipt.id, receipt.toRemoteJson(shopId, saleId, userId))
        logAudit(AuditActionType.CREATE, "SettlementReceipt", receipt.id, "রিসিট জমা: ${sale.customerName} (${receipt.amount})")
    }

    suspend fun removeSettlementReceipt(saleId: String, receiptId: String) {
        dao.deleteReceiptById(receiptId)
        enqueueDelete(SupabaseTables.SETTLEMENT_RECEIPTS, receiptId)
        logAudit(AuditActionType.DELETE, "SettlementReceipt", receiptId, "সেটেলমেন্ট রিসিট মোছা হয়েছে (বিক্রি: $saleId)")
    }

    suspend fun saveShopProfile(profile: ShopProfile) {
        val clean = profile.copy(
            shopName = profile.shopName.trim().ifBlank { "Firoza Enterprise" },
            ownerName = profile.ownerName.trim(),
            shopPhone = profile.shopPhone.trim(),
            activeMonth = profile.activeMonth.trim().ifBlank { "চলতি মাস" }
        )
        context.settingsDataStore.edit { prefs ->
            prefs[shopNameKey] = clean.shopName
            prefs[ownerNameKey] = clean.ownerName
            prefs[shopPhoneKey] = clean.shopPhone
            prefs[activeMonthKey] = clean.activeMonth
            prefs[cloudShopNameKey] = clean.shopName
            prefs[shopProfileDirtyKey] = true
        }
        val (token, shopId, _) = getSessionMeta()
        if (isCloudConfigured && token.isNotBlank() && shopId.isNotBlank()) {
            val pushed = runCatching {
                withFreshAccessToken { freshToken ->
                    supabaseClient.updateShopInfo(freshToken, shopId, clean).getOrThrow()
                }
            }
            if (pushed.isSuccess) {
                context.settingsDataStore.edit { prefs ->
                    prefs[shopProfileDirtyKey] = false
                }
            }
        }
        WidgetRefreshCoordinator.scheduleDebouncedRefresh(context)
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
        val (_, shopId, userId) = getSessionMeta()
        enqueueUpsert(SupabaseTables.SCAN_HISTORY, record.id, record.toRemoteJson(shopId, userId))
    }

    suspend fun removeScanRecord(id: String) {
        dao.deleteScanHistory(id)
        enqueueDelete(SupabaseTables.SCAN_HISTORY, id)
    }

    suspend fun clearScanHistory() {
        val current = dao.observeScanHistory().first()
        dao.clearAllScanHistory()
        current.forEach { enqueueDelete(SupabaseTables.SCAN_HISTORY, it.id) }
    }

    suspend fun saveLiftingBatch(batch: LiftingBatch) {
        dao.upsertLiftingBatch(batch.toEntity())
        val (_, shopId, userId) = getSessionMeta()
        enqueueUpsert(SupabaseTables.LIFTING_BATCHES, batch.id, batch.toRemoteJson(shopId, userId))
    }

    suspend fun removeLiftingBatch(id: String) {
        dao.deleteLiftingBatch(id)
        enqueueDelete(SupabaseTables.LIFTING_BATCHES, id)
    }

    suspend fun saveOfferAction(action: OfferAction) {
        dao.upsertOfferAction(action.toEntity())
        val (_, shopId, userId) = getSessionMeta()
        enqueueUpsert(SupabaseTables.OFFER_ACTIONS, action.id, action.toRemoteJson(shopId, userId))
    }

    suspend fun removeOfferAction(id: String) {
        dao.deleteOfferAction(id)
        enqueueDelete(SupabaseTables.OFFER_ACTIONS, id)
    }

    suspend fun saveCustomerProfile(profile: CustomerProfile) {
        extDao.upsertCustomer(profile.toEntity())
        val (_, shopId, userId) = getSessionMeta()
        enqueueUpsert(SupabaseTables.CUSTOMER_PROFILES, profile.id, profile.toRemoteJson(shopId, userId))
        logAudit(AuditActionType.UPDATE, "Customer", profile.id, "গ্রাহক প্রোফাইল: ${profile.name}")
    }

    suspend fun removeCustomerProfile(id: String) {
        extDao.deleteCustomer(id)
        enqueueDelete(SupabaseTables.CUSTOMER_PROFILES, id)
        logAudit(AuditActionType.DELETE, "Customer", id, "গ্রাহক প্রোফাইল মোছা হয়েছে")
    }

    suspend fun saveStaffMember(member: StaffMember) {
        extDao.upsertStaffMember(member.toEntity())
        val (_, shopId, userId) = getSessionMeta()
        enqueueUpsert(SupabaseTables.STAFF_MEMBERS, member.id, member.toRemoteJson(shopId, userId))
        logAudit(AuditActionType.UPDATE, "Staff", member.id, "স্টাফ/রিটেইলার: ${member.name} (${member.role.name})")
    }

    suspend fun removeStaffMember(id: String) {
        extDao.deleteStaffMember(id)
        enqueueDelete(SupabaseTables.STAFF_MEMBERS, id)
        logAudit(AuditActionType.DELETE, "Staff", id, "স্টাফ/রিটেইলার মোছা হয়েছে")
    }

    suspend fun savePolicyDocument(doc: PolicyDocument) {
        extDao.upsertPolicyDocument(doc.toEntity())
        val (_, shopId, userId) = getSessionMeta()
        enqueueUpsert(SupabaseTables.POLICY_DOCUMENTS, doc.id, doc.toRemoteJson(shopId, userId))
        logAudit(AuditActionType.UPDATE, "PolicyDocument", doc.id, "পলিসি: ${doc.title}")
    }

    suspend fun removePolicyDocument(id: String) {
        extDao.deletePolicyDocument(id)
        enqueueDelete(SupabaseTables.POLICY_DOCUMENTS, id)
        logAudit(AuditActionType.DELETE, "PolicyDocument", id, "পলিসি ডকুমেন্ট মোছা হয়েছে")
    }

    suspend fun saveBankReconciliation(entry: BankReconciliationEntry) {
        extDao.upsertBankReconciliation(entry.toEntity())
        val (_, shopId, userId) = getSessionMeta()
        enqueueUpsert(SupabaseTables.BANK_RECONCILIATIONS, entry.id, entry.toRemoteJson(shopId, userId))
        logAudit(AuditActionType.UPDATE, "BankReconciliation", entry.id, "ব্যাংক মিলান: ${entry.partnerOrBank} (${entry.status.name})")
    }

    suspend fun removeBankReconciliation(id: String) {
        extDao.deleteBankReconciliation(id)
        enqueueDelete(SupabaseTables.BANK_RECONCILIATIONS, id)
        logAudit(AuditActionType.DELETE, "BankReconciliation", id, "ব্যাংক মিলান এন্ট্রি মোছা হয়েছে")
    }

    suspend fun saveReminder(item: ReminderItem) {
        extDao.upsertReminder(item.toEntity())
        val (_, shopId, userId) = getSessionMeta()
        enqueueUpsert(SupabaseTables.REMINDERS, item.id, item.toRemoteJson(shopId, userId))
        logAudit(AuditActionType.UPDATE, "Reminder", item.id, "রিমাইন্ডার: ${item.title}")
    }

    suspend fun removeReminder(id: String) {
        extDao.deleteReminder(id)
        enqueueDelete(SupabaseTables.REMINDERS, id)
        logAudit(AuditActionType.DELETE, "Reminder", id, "রিমাইন্ডার মোছা হয়েছে")
    }

    suspend fun saveCashBookEntry(entry: CashBookEntry) {
        extDao.upsertCashBookEntry(entry.toEntity())
        val (_, shopId, userId) = getSessionMeta()
        enqueueUpsert(SupabaseTables.CASH_BOOK_ENTRIES, entry.id, entry.toRemoteJson(shopId, userId))
        logAudit(AuditActionType.CREATE, "CashBook", entry.id, "ক্যাশ বুক (${entry.type.name}): ${entry.category} ${entry.amount}")
    }

    suspend fun removeCashBookEntry(id: String) {
        extDao.deleteCashBookEntry(id)
        enqueueDelete(SupabaseTables.CASH_BOOK_ENTRIES, id)
        logAudit(AuditActionType.DELETE, "CashBook", id, "ক্যাশ বুক এন্ট্রি মোছা হয়েছে")
    }

    suspend fun clearAuditLogs() {
        val ids = extDao.getAllAuditLogIdsOnce()
        extDao.clearAllAuditLogs()
        ids.forEach { id ->
            enqueueDelete(SupabaseTables.AUDIT_LOGS, id)
        }
    }

    suspend fun updateAppPreferences(transform: (AppPreferences) -> AppPreferences) {
        val updated = transform(appPreferences.first())
        context.settingsDataStore.edit { prefs ->
            prefs[themeModeKey] = updated.themeMode.name
            prefs[languageKey] = updated.language.name
            prefs[autoLockKey] = updated.autoLockOnBackground
            prefs[activeStaffNameKey] = updated.activeStaffName.trim().ifBlank { "মালিক" }
            prefs[activeRoleKey] = updated.activeRole.name
            prefs[preferredDashboardModeKey] = updated.preferredDashboardMode.name
            prefs[activeStaffPermissionsJsonKey] = updated.activeStaffPermissionsJson
            prefs[activeUserIsActiveKey] = updated.activeUserIsActive
            prefs[activeAssignedBrandIdKey] = updated.activeAssignedBrandId
            prefs[widgetMaskSensitiveKey] = updated.widgetMaskSensitive
            if (updated.lastSyncTransferAtMillis != null) {
                prefs[lastSyncTransferKey] = updated.lastSyncTransferAtMillis
            }
        }
        WidgetRefreshCoordinator.scheduleDebouncedRefresh(context)
    }

    suspend fun markSyncTransferDone(summary: String, timestampMillis: Long = System.currentTimeMillis()) {
        updateAppPreferences { it.copy(lastSyncTransferAtMillis = timestampMillis) }
        logAudit(AuditActionType.SYNC, "SyncPackage", "local", summary)
    }

    // =========================================================================
    // SUPABASE CLOUD AUTH, MULTI-DEVICE WORKSPACE & BIDIRECTIONAL SYNC
    // =========================================================================

    suspend fun signUpWithSupabase(email: String, password: String, fullName: String): Result<CloudSessionState> {
        if (!isCloudConfigured) {
            return Result.failure(IllegalStateException("SUPABASE_URL ও SUPABASE_ANON_KEY Secrets প্যানেলে সেট করুন"))
        }
        return supabaseClient.signUp(email, password, fullName).map { session ->
            persistAuthSession(session)
            hydrateWorkspaceFromCloud(session.accessToken, session.userId)
            cloudSessionState.first()
        }
    }

    suspend fun signInWithSupabase(email: String, password: String): Result<CloudSessionState> {
        if (!isCloudConfigured) {
            return Result.failure(IllegalStateException("SUPABASE_URL ও SUPABASE_ANON_KEY Secrets প্যানেলে সেট করুন"))
        }
        return supabaseClient.signIn(email, password).map { session ->
            persistAuthSession(session)
            hydrateWorkspaceFromCloud(session.accessToken, session.userId)
            cloudSessionState.first()
        }
    }

    suspend fun createCloudShopWorkspace(shopName: String, ownerName: String, phone: String): Result<ShopJoinOutcome> {
        if (!isCloudConfigured) {
            return Result.failure(IllegalStateException("Supabase কনফিগার করা হয়নি"))
        }
        val activeMonth = shopProfile.first().activeMonth
        val deviceTag = defaultDeviceTag()
        return runCatching {
            val outcome = withFreshAccessToken { token ->
                supabaseClient.createShopAndClaimOwner(
                    accessToken = token,
                    shopName = shopName,
                    ownerName = ownerName,
                    phone = phone,
                    activeMonth = activeMonth,
                    deviceTag = deviceTag
                ).getOrThrow()
            }
            context.settingsDataStore.edit { prefs ->
                prefs[cloudShopIdKey] = outcome.shopId
                prefs[cloudShopNameKey] = outcome.shopName
                prefs[cloudShopJoinCodeKey] = outcome.joinCode
                prefs[cloudRoleKey] = outcome.role.name
                prefs[cloudIsActiveKey] = true
                prefs[cloudDeviceTagKey] = deviceTag
            }
            updateAppPreferences {
                it.copy(
                    activeStaffName = ownerName.ifBlank { it.activeStaffName },
                    activeRole = outcome.role,
                    activeUserIsActive = true
                )
            }
            saveShopProfile(
                ShopProfile(
                    shopName = shopName.ifBlank { "Firoza Enterprise" },
                    ownerName = ownerName,
                    shopPhone = phone,
                    activeMonth = activeMonth
                )
            )
            pushAllLocalDataToOutbox()
            syncNowWithSupabase().getOrThrow()
            outcome
        }
    }

    suspend fun joinCloudShopWorkspace(joinCode: String, fullName: String, phone: String): Result<ShopJoinOutcome> {
        if (!isCloudConfigured) {
            return Result.failure(IllegalStateException("Supabase কনফিগার করা হয়নি"))
        }
        val deviceTag = defaultDeviceTag()
        return runCatching {
            val outcome = withFreshAccessToken { token ->
                supabaseClient.joinShopByCode(
                    accessToken = token,
                    joinCode = joinCode,
                    fullName = fullName,
                    phone = phone,
                    deviceTag = deviceTag
                ).getOrThrow()
            }
            context.settingsDataStore.edit { prefs ->
                prefs[cloudShopIdKey] = outcome.shopId
                prefs[cloudShopNameKey] = outcome.shopName
                prefs[cloudShopJoinCodeKey] = outcome.joinCode
                prefs[cloudRoleKey] = outcome.role.name
                prefs[cloudDeviceTagKey] = deviceTag
            }
            extDao.clearSyncOutbox()
            syncNowWithSupabase(forceReplaceFromCloud = true).getOrThrow()
            outcome
        }
    }

    suspend fun adminUpdateCloudMemberAccess(
        targetUserId: String,
        role: UserRole,
        permissions: Map<String, Boolean>,
        assignedBrandId: String,
        branchOrShop: String,
        isActive: Boolean
    ): Result<Unit> {
        if (!isCloudConfigured) {
            return Result.failure(IllegalStateException("Supabase কনফিগার করা হয়নি"))
        }
        return runCatching {
            withFreshAccessToken { token ->
                supabaseClient.adminUpdateMemberAccess(
                    accessToken = token,
                    targetUserId = targetUserId,
                    role = role,
                    permissions = permissions,
                    assignedBrandId = assignedBrandId,
                    branchOrShop = branchOrShop,
                    isActive = isActive
                ).getOrThrow()
                val (_, shopId, _) = getSessionMeta()
                if (shopId.isNotBlank()) {
                    _cloudTeamMembers.value = supabaseClient.fetchShopTeamProfiles(token, shopId).getOrDefault(_cloudTeamMembers.value)
                }
            }
            logAudit(
                AuditActionType.SECURITY,
                "CloudMemberAccess",
                targetUserId,
                "অ্যাডমিন রুল আপডেট: রোল=${role.name}, সক্রিয়=$isActive"
            )
            Unit
        }
    }

    suspend fun signOutSupabase(): Result<Unit> {
        val (token, _, _) = getSessionMeta()
        realtimeClient.disconnect()
        if (isCloudConfigured && token.isNotBlank()) {
            runCatching { supabaseClient.signOut(token) }
        }
        context.settingsDataStore.edit { prefs ->
            prefs.remove(cloudAccessTokenKey)
            prefs.remove(cloudRefreshTokenKey)
            prefs.remove(cloudUserIdKey)
            prefs.remove(cloudUserEmailKey)
            prefs.remove(cloudUserFullNameKey)
            prefs.remove(cloudShopIdKey)
            prefs.remove(cloudShopNameKey)
            prefs.remove(cloudShopJoinCodeKey)
            prefs.remove(cloudRoleKey)
            prefs.remove(cloudPermsJsonKey)
            prefs.remove(cloudAssignedBrandKey)
            prefs.remove(cloudBranchKey)
            prefs.remove(cloudIsActiveKey)
            prefs.remove(cloudDeviceTagKey)
            prefs.remove(cloudLastSyncMillisKey)
            prefs.remove(shopProfileDirtyKey)
            prefs[activeUserIsActiveKey] = true
            prefs[activeRoleKey] = UserRole.OWNER.name
            prefs[activeStaffNameKey] = "মালিক"
            prefs[activeStaffPermissionsJsonKey] = ""
            prefs[activeAssignedBrandIdKey] = ""
        }
        _cloudTeamMembers.value = emptyList()
        _syncStatus.value = CloudSyncStatus.SIGNED_OUT
        _lastSyncError.value = null
        WidgetRefreshCoordinator.scheduleDebouncedRefresh(context)
        return Result.success(Unit)
    }

    suspend fun pushAllLocalDataToOutbox() {
        val (_, shopId, userId) = getSessionMeta()
        orderTargets(dao.getTargetsOnce().map { it.toDomain() }).forEach {
            enqueueUpsert(SupabaseTables.BRAND_TARGETS, it.brandId, it.toRemoteJson(shopId, userId))
        }
        dao.observePolicyNotes().first().map { it.toDomain() }.forEach {
            enqueueUpsert(SupabaseTables.BRAND_POLICY_NOTES, it.brandId, it.toRemoteJson(shopId, userId))
        }
        dao.observeIncentives().first().map { it.toDomain() }.forEach {
            enqueueUpsert(SupabaseTables.INCENTIVE_RULES, it.id, it.toRemoteJson(shopId, userId))
        }
        dao.observeClaims().first().map { it.toDomain() }.forEach {
            enqueueUpsert(SupabaseTables.CLAIMS, it.id, it.toRemoteJson(shopId, userId))
        }
        dao.observeLiftingBatches().first().map { it.toDomain() }.forEach {
            enqueueUpsert(SupabaseTables.LIFTING_BATCHES, it.id, it.toRemoteJson(shopId, userId))
        }
        dao.observeOfferActions().first().map { it.toDomain() }.forEach {
            enqueueUpsert(SupabaseTables.OFFER_ACTIONS, it.id, it.toRemoteJson(shopId, userId))
        }
        dao.observeDailySales().first().map { it.toDomain() }.forEach {
            enqueueUpsert(SupabaseTables.DAILY_SALES, it.id, it.toRemoteJson(shopId, userId))
        }
        dao.observeSalesWithReceipts().first().map { it.toDomain() }.forEach { sale ->
            enqueueUpsert(SupabaseTables.INSTALLMENT_SALES, sale.id, sale.toRemoteJson(shopId, userId))
            sale.receipts.forEach { rec ->
                enqueueUpsert(SupabaseTables.SETTLEMENT_RECEIPTS, rec.id, rec.toRemoteJson(shopId, sale.id, userId))
            }
        }
        dao.observeScanHistory().first().map { it.toDomain() }.forEach {
            enqueueUpsert(SupabaseTables.SCAN_HISTORY, it.id, it.toRemoteJson(shopId, userId))
        }
        dao.getMonthlyTargetSnapshotsOnce().map { it.toDomain() }.forEach {
            enqueueUpsert(SupabaseTables.MONTHLY_TARGET_SNAPSHOTS, it.id, it.toRemoteJson(shopId, userId))
        }
        dao.getStockItemsOnce().map { it.toDomain() }.forEach {
            enqueueUpsert(SupabaseTables.STOCK_ITEMS, it.id, it.toRemoteJson(shopId, userId))
        }
        extDao.observeCustomers().first().map { it.toDomain() }.forEach {
            enqueueUpsert(SupabaseTables.CUSTOMER_PROFILES, it.id, it.toRemoteJson(shopId, userId))
        }
        extDao.observeStaffMembers().first().map { it.toDomain() }.forEach {
            enqueueUpsert(SupabaseTables.STAFF_MEMBERS, it.id, it.toRemoteJson(shopId, userId))
        }
        extDao.observePolicyDocuments().first().map { it.toDomain() }.forEach {
            enqueueUpsert(SupabaseTables.POLICY_DOCUMENTS, it.id, it.toRemoteJson(shopId, userId))
        }
        extDao.observeBankReconciliations().first().map { it.toDomain() }.forEach {
            enqueueUpsert(SupabaseTables.BANK_RECONCILIATIONS, it.id, it.toRemoteJson(shopId, userId))
        }
        extDao.observeReminders().first().map { it.toDomain() }.forEach {
            enqueueUpsert(SupabaseTables.REMINDERS, it.id, it.toRemoteJson(shopId, userId))
        }
        extDao.observeCashBookEntries().first().map { it.toDomain() }.forEach {
            enqueueUpsert(SupabaseTables.CASH_BOOK_ENTRIES, it.id, it.toRemoteJson(shopId, userId))
        }
        extDao.observeAuditLogs().first().map { it.toDomain() }.take(100).forEach {
            enqueueUpsert(SupabaseTables.AUDIT_LOGS, it.id, it.toRemoteJson(shopId, userId))
        }
    }

    private fun tableSyncOrderIndex(tableName: String): Int {
        val idx = SupabaseTables.ORDERED_SYNC_TABLES.indexOf(tableName)
        return if (idx >= 0) idx else Int.MAX_VALUE
    }

    private suspend fun flushPendingOutboxInternal(
        token: String,
        shopId: String,
        userId: String
    ): Int {
        val pending = extDao.getPendingOutbox()
        if (pending.isEmpty()) return 0

        var flushedCount = 0
        val (deletes, upserts) = pending.partition { it.operation == "DELETE" }

        // Delete child rows before parent rows (reverse dependency order)
        deletes.sortedByDescending { tableSyncOrderIndex(it.tableName) }.forEach { item ->
            val res = supabaseClient.deleteRowAndTombstone(
                accessToken = token,
                table = item.tableName,
                shopId = shopId,
                recordId = item.recordId,
                userId = userId
            )
            if (res.isSuccess) {
                extDao.deleteOutboxById(item.id)
                flushedCount++
            } else {
                val err = res.exceptionOrNull()?.message.orEmpty()
                extDao.markOutboxRetryError(item.id, err)
                res.exceptionOrNull()?.let { throw it }
            }
        }

        // Upsert parent rows before child rows in table batches of up to 100 rows
        val groupedByTable = LinkedHashMap<String, MutableList<SyncOutboxEntity>>()
        upserts.sortedBy { tableSyncOrderIndex(it.tableName) }.forEach { item ->
            groupedByTable.getOrPut(item.tableName) { mutableListOf() }.add(item)
        }
        groupedByTable.forEach { (tableName, items) ->
            items.chunked(100).forEach { chunk ->
                val validItems = mutableListOf<Pair<SyncOutboxEntity, JsonObject>>()
                chunk.forEach { item ->
                    val obj = runCatching { json.parseToJsonElement(item.payloadJson) as? JsonObject }.getOrNull()
                    if (obj == null) {
                        extDao.deleteOutboxById(item.id)
                    } else {
                        validItems += item to SupabaseDtoMappers.withShopId(obj, shopId, userId)
                    }
                }
                if (validItems.isNotEmpty()) {
                    val res = supabaseClient.upsertRows(
                        accessToken = token,
                        table = tableName,
                        rows = validItems.map { it.second }
                    )
                    if (res.isSuccess) {
                        validItems.forEach { (item, _) ->
                            extDao.deleteOutboxById(item.id)
                            flushedCount++
                        }
                    } else {
                        val err = res.exceptionOrNull()?.message.orEmpty()
                        validItems.forEach { (item, _) ->
                            extDao.markOutboxRetryError(item.id, err)
                        }
                        res.exceptionOrNull()?.let { throw it }
                    }
                }
            }
        }
        return flushedCount
    }

    suspend fun flushOutboxToSupabase(): Result<Int> = syncMutex.withLock {
        if (!isCloudConfigured) return Result.success(0)
        val (_, shopId, userId) = getSessionMeta()
        if (shopId.isBlank()) return Result.success(0)

        return runCatching {
            val flushedCount = withFreshAccessToken { token ->
                flushPendingOutboxInternal(token, shopId, userId)
            }
            if (_syncStatus.value == CloudSyncStatus.ERROR) {
                _syncStatus.value = CloudSyncStatus.SYNCED
                _lastSyncError.value = null
            }
            flushedCount
        }.onFailure { err ->
            _lastSyncError.value = err.message
            _syncStatus.value = CloudSyncStatus.ERROR
        }
    }

    suspend fun syncNowWithSupabase(forceReplaceFromCloud: Boolean = false): Result<Unit> = syncMutex.withLock {
        if (!isCloudConfigured) {
            _syncStatus.value = CloudSyncStatus.NOT_CONFIGURED
            return Result.failure(IllegalStateException("Supabase কনফিগার করা হয়নি"))
        }
        val (rawToken, shopId, userId) = getSessionMeta()
        if (rawToken.isBlank() || userId.isBlank()) {
            _syncStatus.value = CloudSyncStatus.SIGNED_OUT
            return Result.failure(IllegalStateException("অনলাইন অ্যাকাউন্টে সাইন ইন করা নেই"))
        }
        if (shopId.isBlank()) {
            _syncStatus.value = CloudSyncStatus.IDLE
            return Result.failure(IllegalStateException("কোনো Shop Workspace যুক্ত করা হয়নি"))
        }

        _syncStatus.value = CloudSyncStatus.SYNCING
        _lastSyncError.value = null

        return runCatching {
            withFreshAccessToken { token ->
                // 1. Flush any pending offline mutations first (respecting FK dependency order)
                flushPendingOutboxInternal(token, shopId, userId)

                // 1b. Flush offline ShopProfile changes if dirty
                val currentPrefs = context.settingsDataStore.data.first()
                if (currentPrefs[shopProfileDirtyKey] == true) {
                    val localShopProfile = shopProfile.first()
                    val shopPush = supabaseClient.updateShopInfo(token, shopId, localShopProfile)
                    val err = shopPush.exceptionOrNull()
                    if (shopPush.isSuccess) {
                        context.settingsDataStore.edit { it[shopProfileDirtyKey] = false }
                    } else if (err is SupabaseHttpException && err.statusCode in listOf(401, 403)) {
                        // Non-owner cannot overwrite shop info on server; drop dirty flag
                        context.settingsDataStore.edit { it[shopProfileDirtyKey] = false }
                    } else if (err != null) {
                        throw err
                    }
                }

                // 2. Refresh user profile, team list, and shop metadata
                val myProfile = supabaseClient.fetchMyProfile(token, userId).getOrNull()
                if (myProfile != null) {
                    applyCloudProfileLocally(myProfile)
                }
                val team = supabaseClient.fetchShopTeamProfiles(token, shopId).getOrNull()
                if (team != null) {
                    _cloudTeamMembers.value = team
                }
                val shopInfo = supabaseClient.fetchShopInfo(token, shopId).getOrNull()
                if (shopInfo != null) {
                    context.settingsDataStore.edit { prefs ->
                        prefs[shopNameKey] = shopInfo.name
                        prefs[ownerNameKey] = shopInfo.ownerName
                        prefs[shopPhoneKey] = shopInfo.shopPhone
                        prefs[activeMonthKey] = shopInfo.activeMonth
                        prefs[cloudShopNameKey] = shopInfo.name
                        prefs[cloudShopJoinCodeKey] = shopInfo.joinCode
                        prefs[shopProfileDirtyKey] = false
                    }
                }

                // 3. Apply cloud delete tombstones locally
                val tombstones = supabaseClient.fetchTombstones(token, shopId).getOrDefault(emptyList())
                applyTombstonesLocally(tombstones)

                // 4. Pull all 19 tables
                val remoteTargets = supabaseClient.fetchTableRows(token, SupabaseTables.BRAND_TARGETS, shopId).getOrThrow()
                    .mapNotNull(SupabaseDtoMappers::remoteToBrandTarget)
                val remoteNotes = supabaseClient.fetchTableRows(token, SupabaseTables.BRAND_POLICY_NOTES, shopId).getOrThrow()
                    .mapNotNull(SupabaseDtoMappers::remoteToBrandPolicyNote)
                val remoteIncentives = supabaseClient.fetchTableRows(token, SupabaseTables.INCENTIVE_RULES, shopId).getOrThrow()
                    .mapNotNull(SupabaseDtoMappers::remoteToIncentiveRule)
                val remoteClaims = supabaseClient.fetchTableRows(token, SupabaseTables.CLAIMS, shopId).getOrThrow()
                    .mapNotNull(SupabaseDtoMappers::remoteToClaim)
                val remoteLiftings = supabaseClient.fetchTableRows(token, SupabaseTables.LIFTING_BATCHES, shopId).getOrThrow()
                    .mapNotNull(SupabaseDtoMappers::remoteToLiftingBatch)
                val remoteActions = supabaseClient.fetchTableRows(token, SupabaseTables.OFFER_ACTIONS, shopId).getOrThrow()
                    .mapNotNull(SupabaseDtoMappers::remoteToOfferAction)
                val remoteDaily = supabaseClient.fetchTableRows(token, SupabaseTables.DAILY_SALES, shopId).getOrThrow()
                    .mapNotNull(SupabaseDtoMappers::remoteToDailySale)
                val remoteReceiptsMap = supabaseClient.fetchTableRows(token, SupabaseTables.SETTLEMENT_RECEIPTS, shopId).getOrThrow()
                    .mapNotNull(SupabaseDtoMappers::remoteToReceiptPair)
                    .groupBy({ it.first }, { it.second })
                val remoteEmiSales = supabaseClient.fetchTableRows(token, SupabaseTables.INSTALLMENT_SALES, shopId).getOrThrow()
                    .mapNotNull { SupabaseDtoMappers.remoteToInstallmentSale(it, remoteReceiptsMap) }
                val remoteScans = supabaseClient.fetchTableRows(token, SupabaseTables.SCAN_HISTORY, shopId).getOrThrow()
                    .mapNotNull(SupabaseDtoMappers::remoteToScanHistory)
                val remoteSnaps = supabaseClient.fetchTableRows(token, SupabaseTables.MONTHLY_TARGET_SNAPSHOTS, shopId).getOrThrow()
                    .mapNotNull(SupabaseDtoMappers::remoteToMonthlyTargetSnapshot)
                val remoteStock = supabaseClient.fetchTableRows(token, SupabaseTables.STOCK_ITEMS, shopId).getOrThrow()
                    .mapNotNull(SupabaseDtoMappers::remoteToStockItem)
                val remoteCustomers = supabaseClient.fetchTableRows(token, SupabaseTables.CUSTOMER_PROFILES, shopId).getOrThrow()
                    .mapNotNull(SupabaseDtoMappers::remoteToCustomerProfile)
                val remoteStaff = supabaseClient.fetchTableRows(token, SupabaseTables.STAFF_MEMBERS, shopId).getOrThrow()
                    .mapNotNull(SupabaseDtoMappers::remoteToStaffMember)
                val remotePolicyDocs = supabaseClient.fetchTableRows(token, SupabaseTables.POLICY_DOCUMENTS, shopId).getOrThrow()
                    .mapNotNull(SupabaseDtoMappers::remoteToPolicyDocument)
                val remoteRecon = supabaseClient.fetchTableRows(token, SupabaseTables.BANK_RECONCILIATIONS, shopId).getOrThrow()
                    .mapNotNull(SupabaseDtoMappers::remoteToBankReconciliation)
                val remoteReminders = supabaseClient.fetchTableRows(token, SupabaseTables.REMINDERS, shopId).getOrThrow()
                    .mapNotNull(SupabaseDtoMappers::remoteToReminder)
                val remoteAuditLogs = supabaseClient.fetchTableRows(token, SupabaseTables.AUDIT_LOGS, shopId).getOrThrow()
                    .mapNotNull(SupabaseDtoMappers::remoteToAuditLog)
                val remoteCashBook = supabaseClient.fetchTableRows(token, SupabaseTables.CASH_BOOK_ENTRIES, shopId).getOrThrow()
                    .mapNotNull(SupabaseDtoMappers::remoteToCashBookEntry)

                val targetsToApply = if (remoteTargets.isNotEmpty()) {
                    orderTargets(remoteTargets)
                } else {
                    dao.getTargetsOnce().map { it.toDomain() }.ifEmpty { initialTargets() }
                }

                if (forceReplaceFromCloud) {
                    dao.importAll(
                        targets = targetsToApply.map { it.toEntity() },
                        incentives = remoteIncentives.map { it.toEntity() },
                        claims = remoteClaims.map { it.toEntity() },
                        sales = remoteEmiSales.map { it.toEntity() },
                        receipts = remoteEmiSales.flatMap { s -> s.receipts.map { r -> r.toEntity(s.id) } },
                        policyNotes = remoteNotes.map { it.toEntity() },
                        dailySales = remoteDaily.map { it.toEntity() },
                        scanHistory = remoteScans.map { it.toEntity() },
                        liftingBatches = remoteLiftings.map { it.toEntity() },
                        offerActions = remoteActions.map { it.toEntity() },
                        monthlyTargets = remoteSnaps.map { it.toEntity() },
                        stockItems = remoteStock.map { it.toEntity() }
                    )
                    extDao.replaceExtendedAll(
                        customers = remoteCustomers.map { it.toEntity() },
                        staff = remoteStaff.map { it.toEntity() },
                        policyDocs = remotePolicyDocs.map { it.toEntity() },
                        reconciliations = remoteRecon.map { it.toEntity() },
                        reminders = remoteReminders.map { it.toEntity() },
                        auditLogs = remoteAuditLogs.map { it.toEntity() },
                        cashBook = remoteCashBook.map { it.toEntity() }
                    )
                } else {
                    dao.mergeAll(
                        targets = targetsToApply.map { it.toEntity() },
                        incentives = remoteIncentives.map { it.toEntity() },
                        claims = remoteClaims.map { it.toEntity() },
                        sales = remoteEmiSales.map { it.toEntity() },
                        receipts = remoteEmiSales.flatMap { s -> s.receipts.map { r -> r.toEntity(s.id) } },
                        policyNotes = remoteNotes.map { it.toEntity() },
                        dailySales = remoteDaily.map { it.toEntity() },
                        scanHistory = remoteScans.map { it.toEntity() },
                        liftingBatches = remoteLiftings.map { it.toEntity() },
                        offerActions = remoteActions.map { it.toEntity() },
                        monthlyTargets = remoteSnaps.map { it.toEntity() },
                        stockItems = remoteStock.map { it.toEntity() }
                    )
                    extDao.mergeExtendedAll(
                        customers = remoteCustomers.map { it.toEntity() },
                        staff = remoteStaff.map { it.toEntity() },
                        policyDocs = remotePolicyDocs.map { it.toEntity() },
                        reconciliations = remoteRecon.map { it.toEntity() },
                        reminders = remoteReminders.map { it.toEntity() },
                        auditLogs = remoteAuditLogs.map { it.toEntity() },
                        cashBook = remoteCashBook.map { it.toEntity() }
                    )
                }

                // 5. Mark sync timestamp and connect realtime
                val now = System.currentTimeMillis()
                context.settingsDataStore.edit { prefs ->
                    prefs[cloudLastSyncMillisKey] = now
                    prefs[lastSyncTransferKey] = now
                }
                if (SupabaseConfig.isConfigured) {
                    realtimeClient.connect(
                        baseUrl = SupabaseConfig.supabaseUrl,
                        anonKey = SupabaseConfig.supabaseAnonKey,
                        accessToken = token,
                        shopId = shopId
                    )
                }
                _syncStatus.value = CloudSyncStatus.SYNCED
                WidgetRefreshCoordinator.scheduleDebouncedRefresh(context)
            }
        }.onFailure { err ->
            _lastSyncError.value = err.message ?: "সিংক ব্যর্থ হয়েছে"
            _syncStatus.value = CloudSyncStatus.ERROR
            WidgetRefreshCoordinator.scheduleDebouncedRefresh(context)
        }
    }

    private suspend fun applyTombstonesLocally(tombstones: List<Pair<String, String>>) {
        tombstones.forEach { (table, id) ->
            when (table) {
                SupabaseTables.DAILY_SALES -> dao.deleteDailySale(id)
                SupabaseTables.INSTALLMENT_SALES -> dao.deleteSaleById(id)
                SupabaseTables.SETTLEMENT_RECEIPTS -> dao.deleteReceiptById(id)
                SupabaseTables.STOCK_ITEMS -> dao.deleteStockItem(id)
                SupabaseTables.CLAIMS -> dao.deleteClaim(id)
                SupabaseTables.INCENTIVE_RULES -> dao.deleteIncentive(id)
                SupabaseTables.LIFTING_BATCHES -> dao.deleteLiftingBatch(id)
                SupabaseTables.OFFER_ACTIONS -> dao.deleteOfferAction(id)
                SupabaseTables.SCAN_HISTORY -> dao.deleteScanHistory(id)
                SupabaseTables.MONTHLY_TARGET_SNAPSHOTS -> dao.deleteMonthlySnapshotById(id)
                SupabaseTables.BRAND_POLICY_NOTES -> {
                    val brandId = id.substringAfter("__", id)
                    dao.deletePolicyNoteByBrand(brandId)
                }
                SupabaseTables.CUSTOMER_PROFILES -> extDao.deleteCustomer(id)
                SupabaseTables.STAFF_MEMBERS -> extDao.deleteStaffMember(id)
                SupabaseTables.POLICY_DOCUMENTS -> extDao.deletePolicyDocument(id)
                SupabaseTables.BANK_RECONCILIATIONS -> extDao.deleteBankReconciliation(id)
                SupabaseTables.REMINDERS -> extDao.deleteReminder(id)
                SupabaseTables.AUDIT_LOGS -> extDao.deleteAuditLogById(id)
                SupabaseTables.CASH_BOOK_ENTRIES -> extDao.deleteCashBookEntry(id)
            }
        }
    }

    private suspend fun hydrateWorkspaceFromCloud(accessToken: String, userId: String) {
        val profile = supabaseClient.fetchMyProfile(accessToken, userId).getOrNull() ?: return
        applyCloudProfileLocally(profile)
        if (profile.shopId.isNotBlank()) {
            val shop = supabaseClient.fetchShopInfo(accessToken, profile.shopId).getOrNull()
            if (shop != null) {
                context.settingsDataStore.edit { prefs ->
                    prefs[cloudShopNameKey] = shop.name
                    prefs[cloudShopJoinCodeKey] = shop.joinCode
                    prefs[shopNameKey] = shop.name
                    prefs[ownerNameKey] = shop.ownerName
                    prefs[shopPhoneKey] = shop.shopPhone
                    prefs[activeMonthKey] = shop.activeMonth
                    prefs[shopProfileDirtyKey] = false
                }
            }
            syncNowWithSupabase(forceReplaceFromCloud = false)
        }
    }

    private suspend fun applyCloudProfileLocally(profile: CloudMemberProfile) {
        val permsJson = RoleAccessControl.encodeOverridesJson(profile.permissions)
        context.settingsDataStore.edit { prefs ->
            prefs[cloudShopIdKey] = profile.shopId
            prefs[cloudRoleKey] = profile.role.name
            prefs[cloudPermsJsonKey] = permsJson
            prefs[cloudAssignedBrandKey] = profile.assignedBrandId
            prefs[cloudBranchKey] = profile.branchOrShop
            prefs[cloudIsActiveKey] = profile.isActive
            prefs[cloudUserFullNameKey] = profile.fullName
            prefs[activeStaffNameKey] = profile.fullName.ifBlank { "স্টাফ" }
            prefs[activeRoleKey] = profile.role.name
            prefs[activeStaffPermissionsJsonKey] = permsJson
            prefs[activeUserIsActiveKey] = profile.isActive
            prefs[activeAssignedBrandIdKey] = profile.assignedBrandId
        }
    }

    private suspend fun persistAuthSession(session: SupabaseAuthSession) {
        context.settingsDataStore.edit { prefs ->
            prefs[cloudAccessTokenKey] = session.accessToken
            if (session.refreshToken.isNotBlank()) {
                prefs[cloudRefreshTokenKey] = session.refreshToken
            }
            prefs[cloudUserIdKey] = session.userId
            if (session.email.isNotBlank()) {
                prefs[cloudUserEmailKey] = session.email
            }
            if (session.fullName.isNotBlank()) {
                prefs[cloudUserFullNameKey] = session.fullName
            }
            prefs[cloudDeviceTagKey] = defaultDeviceTag()
        }
    }

    private suspend fun <T> withFreshAccessToken(block: suspend (String) -> T): T {
        val prefs = context.settingsDataStore.data.first()
        val token = prefs[cloudAccessTokenKey].orEmpty()
        val refresh = prefs[cloudRefreshTokenKey].orEmpty()
        if (token.isBlank()) {
            throw IllegalStateException("অনলাইন সেশন পাওয়া যায়নি — আবার সাইন ইন করুন")
        }
        return try {
            block(token)
        } catch (ex: SupabaseHttpException) {
            if (ex.statusCode == 401 && refresh.isNotBlank()) {
                val refreshed = supabaseClient.refreshSession(refresh).getOrThrow()
                persistAuthSession(refreshed)
                block(refreshed.accessToken)
            } else {
                throw ex
            }
        }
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
        WidgetRefreshCoordinator.scheduleDebouncedRefresh(context)
    }

    suspend fun clearAllData() {
        extDao.clearSyncOutbox()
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
        WidgetRefreshCoordinator.scheduleDebouncedRefresh(context)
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
