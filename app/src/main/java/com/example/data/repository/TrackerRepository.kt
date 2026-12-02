package com.example.data.repository

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.core.constants.kBrands
import com.example.data.local.AppDatabase
import com.example.data.local.toDomain
import com.example.data.local.toEntity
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
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(name = "firoza_prefs")

class TrackerRepository(private val context: Context) {
    private val dao = AppDatabase.getInstance(context).trackerDao()
    private val lastBackupKey = longPreferencesKey("last_backup_at")
    private val shopNameKey = stringPreferencesKey("shop_name")
    private val ownerNameKey = stringPreferencesKey("owner_name")
    private val shopPhoneKey = stringPreferencesKey("shop_phone")
    private val activeMonthKey = stringPreferencesKey("active_month")

    val targets: Flow<List<BrandTarget>> = dao.observeTargets().map { list ->
        orderTargets(list.map { it.toDomain() })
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

    suspend fun ensureInitialTargets() {
        val existing = dao.getTargetsOnce()
        if (existing.isEmpty()) {
            val defaults = initialTargets().map { it.toEntity() }
            dao.upsertTargets(defaults)
        }
    }

    suspend fun saveTarget(target: BrandTarget) {
        dao.upsertTarget(target.toEntity())
    }

    suspend fun adjustBrandTargetAchieved(brandId: String, qtyDelta: Int, amountDelta: Double) {
        val current = targets.first().firstOrNull { it.brandId == brandId }
            ?: BrandTarget(brandId = brandId, month = "চলতি মাস")
        val nextQty = (current.achievedQty + qtyDelta).coerceAtLeast(0)
        val nextAmount = (current.achievedAmount + amountDelta).coerceAtLeast(0.0)
        dao.upsertTarget(
            current.copy(
                achievedQty = nextQty,
                achievedAmount = nextAmount
            ).toEntity()
        )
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
    }

    suspend fun setClaimStatus(id: String, status: ClaimStatus) {
        val current = claims.first().firstOrNull { it.id == id } ?: return
        dao.upsertClaim(current.copy(status = status).toEntity())
    }

    suspend fun removeClaim(id: String) {
        dao.deleteClaim(id)
    }

    suspend fun saveDailySale(sale: DailySale, syncTarget: Boolean) {
        val previous = dailySales.first().firstOrNull { it.id == sale.id }
        dao.upsertDailySale(sale.toEntity())
        if (syncTarget) {
            if (previous == null) {
                adjustBrandTargetAchieved(sale.brandId, sale.quantity, sale.totalAmount)
            } else if (previous.brandId == sale.brandId) {
                adjustBrandTargetAchieved(
                    sale.brandId,
                    sale.quantity - previous.quantity,
                    sale.totalAmount - previous.totalAmount
                )
            } else {
                adjustBrandTargetAchieved(previous.brandId, -previous.quantity, -previous.totalAmount)
                adjustBrandTargetAchieved(sale.brandId, sale.quantity, sale.totalAmount)
            }
        }
    }

    suspend fun removeDailySale(id: String) {
        dao.deleteDailySale(id)
    }

    suspend fun saveInstallmentSale(sale: InstallmentSale, syncTarget: Boolean = false) {
        val isNew = installmentSales.first().none { it.id == sale.id }
        dao.saveSaleWithReceipts(
            sale.toEntity(),
            sale.receipts.map { it.toEntity(sale.id) }
        )
        if (syncTarget && isNew) {
            adjustBrandTargetAchieved(sale.brandId, 1, sale.totalPrice)
        }
    }

    suspend fun removeInstallmentSale(id: String) {
        dao.deleteSaleById(id)
    }

    suspend fun recordSettlementReceipt(saleId: String, receipt: SettlementReceipt) {
        val sale = installmentSales.first().firstOrNull { it.id == saleId } ?: return
        val updated = sale.copy(receipts = sale.receipts + receipt)
        dao.saveSaleWithReceipts(
            updated.toEntity(),
            updated.receipts.map { it.toEntity(updated.id) }
        )
    }

    suspend fun removeSettlementReceipt(saleId: String, receiptId: String) {
        dao.deleteReceiptById(receiptId)
    }

    suspend fun saveShopProfile(profile: ShopProfile) {
        context.settingsDataStore.edit { prefs ->
            prefs[shopNameKey] = profile.shopName.trim().ifBlank { "Firoza Enterprise" }
            prefs[ownerNameKey] = profile.ownerName.trim()
            prefs[shopPhoneKey] = profile.shopPhone.trim()
            prefs[activeMonthKey] = profile.activeMonth.trim().ifBlank { "চলতি মাস" }
        }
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

    suspend fun importAll(
        targets: List<BrandTarget>,
        incentives: List<IncentiveRule>,
        claims: List<Claim>,
        sales: List<InstallmentSale>,
        policyNotes: List<BrandPolicyNote> = emptyList(),
        dailySalesList: List<DailySale> = emptyList(),
        scanHistoryList: List<ScanHistoryRecord> = emptyList(),
        liftingBatchesList: List<LiftingBatch> = emptyList(),
        offerActionsList: List<OfferAction> = emptyList()
    ) {
        val orderedTargets = orderTargets(targets)
        val saleEntities = sales.map { it.toEntity() }
        val receiptEntities = sales.flatMap { s -> s.receipts.map { r -> r.toEntity(s.id) } }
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
            offerActions = offerActionsList.map { it.toEntity() }
        )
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
            offerActionsList = emptyList()
        )
    }

    suspend fun markBackupDone(timestampMillis: Long = System.currentTimeMillis()) {
        context.settingsDataStore.edit { prefs ->
            prefs[lastBackupKey] = timestampMillis
        }
    }

    companion object {
        fun initialTargets(): List<BrandTarget> =
            kBrands.map { BrandTarget(brandId = it.id, month = "চলতি মাস") }

        fun orderTargets(list: List<BrandTarget>): List<BrandTarget> {
            val order = kBrands.map { it.id }
            val byId = list.associateBy { it.brandId }.toMutableMap()
            return order.map { id ->
                byId[id] ?: BrandTarget(brandId = id, month = "চলতি মাস")
            }
        }
    }
}
