package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface TrackerDao {
    // ---- Targets ----
    @Query("SELECT * FROM brand_targets")
    fun observeTargets(): Flow<List<BrandTargetEntity>>

    @Query("SELECT * FROM brand_targets")
    suspend fun getTargetsOnce(): List<BrandTargetEntity>

    @Query("SELECT * FROM brand_targets WHERE brand_id = :brandId LIMIT 1")
    suspend fun getTargetByBrandOnce(brandId: String): BrandTargetEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTarget(target: BrandTargetEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTargets(targets: List<BrandTargetEntity>)

    // ---- Monthly Target Snapshots ----
    @Query("SELECT * FROM monthly_target_snapshots ORDER BY archived_at DESC")
    fun observeMonthlyTargetSnapshots(): Flow<List<MonthlyTargetSnapshotEntity>>

    @Query("SELECT * FROM monthly_target_snapshots ORDER BY archived_at DESC")
    suspend fun getMonthlyTargetSnapshotsOnce(): List<MonthlyTargetSnapshotEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMonthlyTargetSnapshot(snapshot: MonthlyTargetSnapshotEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMonthlyTargetSnapshots(snapshots: List<MonthlyTargetSnapshotEntity>)

    @Query("DELETE FROM monthly_target_snapshots WHERE month_label = :monthLabel")
    suspend fun deleteMonthlySnapshotsByLabel(monthLabel: String)

    @Query("DELETE FROM monthly_target_snapshots")
    suspend fun clearAllMonthlyTargetSnapshots()

    // ---- Stock & IMEI Inventory ----
    @Query("SELECT * FROM stock_items ORDER BY added_at DESC")
    fun observeStockItems(): Flow<List<StockItemEntity>>

    @Query("SELECT * FROM stock_items ORDER BY added_at DESC")
    suspend fun getStockItemsOnce(): List<StockItemEntity>

    @Query("SELECT * FROM stock_items WHERE id = :id LIMIT 1")
    suspend fun getStockItemByIdOnce(id: String): StockItemEntity?

    @Query("SELECT * FROM stock_items WHERE LOWER(TRIM(imei)) = LOWER(TRIM(:imei)) LIMIT 1")
    suspend fun getStockItemByImeiOnce(imei: String): StockItemEntity?

    @Query("SELECT * FROM stock_items WHERE sold_sale_id = :saleId")
    suspend fun getStockItemsBySoldSaleIdOnce(saleId: String): List<StockItemEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertStockItem(item: StockItemEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertStockItems(items: List<StockItemEntity>)

    @Query("DELETE FROM stock_items WHERE id = :id")
    suspend fun deleteStockItem(id: String)

    @Query("DELETE FROM stock_items")
    suspend fun clearAllStockItems()

    // ---- Policy Notes ----
    @Query("SELECT * FROM brand_policy_notes")
    fun observePolicyNotes(): Flow<List<BrandPolicyNoteEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPolicyNote(note: BrandPolicyNoteEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPolicyNotes(notes: List<BrandPolicyNoteEntity>)

    // ---- Incentives ----
    @Query("SELECT * FROM incentive_rules")
    fun observeIncentives(): Flow<List<IncentiveRuleEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertIncentive(rule: IncentiveRuleEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertIncentives(rules: List<IncentiveRuleEntity>)

    @Query("DELETE FROM incentive_rules WHERE id = :id")
    suspend fun deleteIncentive(id: String)

    // ---- Claims ----
    @Query("SELECT * FROM claims ORDER BY date DESC")
    fun observeClaims(): Flow<List<ClaimEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertClaim(claim: ClaimEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertClaims(claims: List<ClaimEntity>)

    @Query("DELETE FROM claims WHERE id = :id")
    suspend fun deleteClaim(id: String)

    // ---- Daily Cash / Regular Sales ----
    @Query("SELECT * FROM daily_sales ORDER BY sale_date DESC")
    fun observeDailySales(): Flow<List<DailySaleEntity>>

    @Query("SELECT * FROM daily_sales WHERE id = :id LIMIT 1")
    suspend fun getDailySaleByIdOnce(id: String): DailySaleEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDailySale(sale: DailySaleEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDailySales(sales: List<DailySaleEntity>)

    @Query("DELETE FROM daily_sales WHERE id = :id")
    suspend fun deleteDailySale(id: String)

    // ---- Scan History ----
    @Query("SELECT * FROM scan_history ORDER BY scanned_at DESC LIMIT 300")
    fun observeScanHistory(): Flow<List<ScanHistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertScanHistory(item: ScanHistoryEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertScanHistoryList(items: List<ScanHistoryEntity>)

    @Query("DELETE FROM scan_history WHERE id = :id")
    suspend fun deleteScanHistory(id: String)

    @Query("DELETE FROM scan_history")
    suspend fun clearAllScanHistory()

    // ---- Lifting Batches ----
    @Query("SELECT * FROM lifting_batches ORDER BY lifting_date DESC")
    fun observeLiftingBatches(): Flow<List<LiftingBatchEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertLiftingBatch(batch: LiftingBatchEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertLiftingBatches(batches: List<LiftingBatchEntity>)

    @Query("DELETE FROM lifting_batches WHERE id = :id")
    suspend fun deleteLiftingBatch(id: String)

    @Query("DELETE FROM lifting_batches")
    suspend fun clearAllLiftingBatches()

    // ---- Offer Actions ----
    @Query("SELECT * FROM offer_actions ORDER BY start_date DESC")
    fun observeOfferActions(): Flow<List<OfferActionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertOfferAction(action: OfferActionEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertOfferActions(actions: List<OfferActionEntity>)

    @Query("DELETE FROM offer_actions WHERE id = :id")
    suspend fun deleteOfferAction(id: String)

    @Query("DELETE FROM offer_actions")
    suspend fun clearAllOfferActions()

    // ---- Installment Sales & Receipts ----
    @Transaction
    @Query("SELECT * FROM installment_sales ORDER BY sale_date DESC")
    fun observeSalesWithReceipts(): Flow<List<SaleWithReceipts>>

    @Transaction
    @Query("SELECT * FROM installment_sales WHERE id = :id LIMIT 1")
    suspend fun getSaleWithReceiptsByIdOnce(id: String): SaleWithReceipts?

    @Query("SELECT * FROM installment_sales WHERE id = :id LIMIT 1")
    suspend fun getSaleByIdOnce(id: String): InstallmentSaleEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSale(sale: InstallmentSaleEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertReceipts(receipts: List<SettlementReceiptEntity>)

    @Query("DELETE FROM settlement_receipts WHERE sale_id = :saleId")
    suspend fun deleteReceiptsForSale(saleId: String)

    @Query("DELETE FROM settlement_receipts WHERE id = :receiptId")
    suspend fun deleteReceiptById(receiptId: String)

    @Query("DELETE FROM installment_sales WHERE id = :id")
    suspend fun deleteSaleById(id: String)

    @Transaction
    suspend fun saveSaleWithReceipts(
        sale: InstallmentSaleEntity,
        receipts: List<SettlementReceiptEntity>
    ) {
        upsertSale(sale)
        deleteReceiptsForSale(sale.id)
        if (receipts.isNotEmpty()) {
            upsertReceipts(receipts)
        }
    }

    // ---- Atomic Target + Stock Sync Helpers ----
    suspend fun adjustTargetDelta(
        brandId: String,
        qtyDelta: Int,
        amountDelta: Double,
        defaultMonth: String = "চলতি মাস"
    ) {
        if (qtyDelta == 0 && amountDelta == 0.0) return
        val current = getTargetByBrandOnce(brandId)
            ?: BrandTargetEntity(brandId = brandId, month = defaultMonth)
        val nextQty = (current.achievedQty + qtyDelta).coerceAtLeast(0)
        val nextAmount = (current.achievedAmount + amountDelta).coerceAtLeast(0.0)
        upsertTarget(
            current.copy(
                achievedQty = nextQty,
                achievedAmount = nextAmount
            )
        )
    }

    suspend fun syncStockForSale(
        saleId: String,
        imei: String,
        soldAtMillis: Long,
        stockIdHint: String? = null
    ) {
        val previouslyLinked = getStockItemsBySoldSaleIdOnce(saleId)
        val cleanImei = imei.trim()
        val matched = when {
            !stockIdHint.isNullOrBlank() -> getStockItemByIdOnce(stockIdHint)
            cleanImei.isNotEmpty() -> getStockItemByImeiOnce(cleanImei)
            else -> null
        }

        // Revert any old stock item no longer associated with this sale
        previouslyLinked.forEach { oldItem ->
            if (matched == null || oldItem.id != matched.id) {
                upsertStockItem(
                    oldItem.copy(
                        status = "inStock",
                        soldSaleId = "",
                        soldAtMillis = null
                    )
                )
            }
        }

        if (matched != null) {
            upsertStockItem(
                matched.copy(
                    status = "sold",
                    soldSaleId = saleId,
                    soldAtMillis = soldAtMillis
                )
            )
        }
    }

    suspend fun releaseStockForDeletedSale(saleId: String) {
        val linked = getStockItemsBySoldSaleIdOnce(saleId)
        linked.forEach { item ->
            upsertStockItem(
                item.copy(
                    status = "inStock",
                    soldSaleId = "",
                    soldAtMillis = null
                )
            )
        }
    }

    @Transaction
    suspend fun saveDailySaleAtomically(
        sale: DailySaleEntity,
        defaultMonth: String = "চলতি মাস",
        stockIdHint: String? = null
    ) {
        val previous = getDailySaleByIdOnce(sale.id)
        upsertDailySale(sale)

        if (previous != null && previous.syncedToTarget) {
            adjustTargetDelta(previous.brandId, -previous.quantity, -previous.totalAmount, defaultMonth)
        }
        if (sale.syncedToTarget) {
            adjustTargetDelta(sale.brandId, sale.quantity, sale.totalAmount, defaultMonth)
        }
        syncStockForSale(
            saleId = sale.id,
            imei = sale.imei,
            soldAtMillis = System.currentTimeMillis(),
            stockIdHint = stockIdHint
        )
    }

    @Transaction
    suspend fun saveStockItemsBatchAtomically(items: List<StockItemEntity>) {
        if (items.isNotEmpty()) {
            upsertStockItems(items)
        }
    }

    @Transaction
    suspend fun saveDailySalesBatchAtomically(
        sales: List<DailySaleEntity>,
        defaultMonth: String = "চলতি মাস",
        stockIdHintsBySaleId: Map<String, String> = emptyMap()
    ) {
        sales.forEach { sale ->
            saveDailySaleAtomically(
                sale = sale,
                defaultMonth = defaultMonth,
                stockIdHint = stockIdHintsBySaleId[sale.id]
            )
        }
    }

    @Transaction
    suspend fun deleteDailySaleAtomically(
        id: String,
        defaultMonth: String = "চলতি মাস"
    ) {
        val previous = getDailySaleByIdOnce(id) ?: return
        deleteDailySale(id)
        if (previous.syncedToTarget) {
            adjustTargetDelta(previous.brandId, -previous.quantity, -previous.totalAmount, defaultMonth)
        }
        releaseStockForDeletedSale(id)
    }

    @Transaction
    suspend fun saveInstallmentSaleAtomically(
        sale: InstallmentSaleEntity,
        receipts: List<SettlementReceiptEntity>,
        defaultMonth: String = "চলতি মাস",
        stockIdHint: String? = null
    ) {
        val previous = getSaleByIdOnce(sale.id)
        saveSaleWithReceipts(sale, receipts)

        if (previous != null && previous.syncedToTarget) {
            val prevPrice = if (previous.emiPrice > 0.0) previous.emiPrice else previous.cashPrice
            adjustTargetDelta(previous.brandId, -1, -prevPrice, defaultMonth)
        }
        if (sale.syncedToTarget) {
            val nextPrice = if (sale.emiPrice > 0.0) sale.emiPrice else sale.cashPrice
            adjustTargetDelta(sale.brandId, 1, nextPrice, defaultMonth)
        }
        syncStockForSale(
            saleId = sale.id,
            imei = sale.imei,
            soldAtMillis = System.currentTimeMillis(),
            stockIdHint = stockIdHint
        )
    }

    @Transaction
    suspend fun deleteInstallmentSaleAtomically(
        id: String,
        defaultMonth: String = "চলতি মাস"
    ) {
        val previous = getSaleByIdOnce(id) ?: return
        deleteSaleById(id)
        if (previous.syncedToTarget) {
            val prevPrice = if (previous.emiPrice > 0.0) previous.emiPrice else previous.cashPrice
            adjustTargetDelta(previous.brandId, -1, -prevPrice, defaultMonth)
        }
        releaseStockForDeletedSale(id)
    }

    @Transaction
    suspend fun archiveMonthAndReset(
        snapshots: List<MonthlyTargetSnapshotEntity>,
        nextTargets: List<BrandTargetEntity>
    ) {
        if (snapshots.isNotEmpty()) {
            upsertMonthlyTargetSnapshots(snapshots)
        }
        if (nextTargets.isNotEmpty()) {
            upsertTargets(nextTargets)
        }
    }

    // ---- Clear & Import All ----
    @Query("DELETE FROM settlement_receipts")
    suspend fun clearAllReceipts()

    @Query("DELETE FROM installment_sales")
    suspend fun clearAllSales()

    @Query("DELETE FROM daily_sales")
    suspend fun clearAllDailySales()

    @Query("DELETE FROM claims")
    suspend fun clearAllClaims()

    @Query("DELETE FROM incentive_rules")
    suspend fun clearAllIncentives()

    @Query("DELETE FROM brand_targets")
    suspend fun clearAllTargets()

    @Query("DELETE FROM brand_policy_notes")
    suspend fun clearAllPolicyNotes()

    @Transaction
    suspend fun importAll(
        targets: List<BrandTargetEntity>,
        incentives: List<IncentiveRuleEntity>,
        claims: List<ClaimEntity>,
        sales: List<InstallmentSaleEntity>,
        receipts: List<SettlementReceiptEntity>,
        policyNotes: List<BrandPolicyNoteEntity>,
        dailySales: List<DailySaleEntity>,
        scanHistory: List<ScanHistoryEntity> = emptyList(),
        liftingBatches: List<LiftingBatchEntity> = emptyList(),
        offerActions: List<OfferActionEntity> = emptyList(),
        monthlyTargets: List<MonthlyTargetSnapshotEntity> = emptyList(),
        stockItems: List<StockItemEntity> = emptyList()
    ) {
        clearAllReceipts()
        clearAllSales()
        clearAllDailySales()
        clearAllClaims()
        clearAllIncentives()
        clearAllTargets()
        clearAllPolicyNotes()
        clearAllScanHistory()
        clearAllLiftingBatches()
        clearAllOfferActions()
        clearAllMonthlyTargetSnapshots()
        clearAllStockItems()

        if (targets.isNotEmpty()) upsertTargets(targets)
        if (incentives.isNotEmpty()) upsertIncentives(incentives)
        if (claims.isNotEmpty()) upsertClaims(claims)
        if (sales.isNotEmpty()) {
            sales.forEach { upsertSale(it) }
        }
        if (receipts.isNotEmpty()) upsertReceipts(receipts)
        if (policyNotes.isNotEmpty()) upsertPolicyNotes(policyNotes)
        if (dailySales.isNotEmpty()) upsertDailySales(dailySales)
        if (scanHistory.isNotEmpty()) upsertScanHistoryList(scanHistory)
        if (liftingBatches.isNotEmpty()) upsertLiftingBatches(liftingBatches)
        if (offerActions.isNotEmpty()) upsertOfferActions(offerActions)
        if (monthlyTargets.isNotEmpty()) upsertMonthlyTargetSnapshots(monthlyTargets)
        if (stockItems.isNotEmpty()) upsertStockItems(stockItems)
    }

    @Query("DELETE FROM monthly_target_snapshots WHERE id = :id")
    suspend fun deleteMonthlySnapshotById(id: String)

    @Query("DELETE FROM brand_policy_notes WHERE brand_id = :brandId")
    suspend fun deletePolicyNoteByBrand(brandId: String)

    @Transaction
    suspend fun mergeAll(
        targets: List<BrandTargetEntity>,
        incentives: List<IncentiveRuleEntity>,
        claims: List<ClaimEntity>,
        sales: List<InstallmentSaleEntity>,
        receipts: List<SettlementReceiptEntity>,
        policyNotes: List<BrandPolicyNoteEntity>,
        dailySales: List<DailySaleEntity>,
        scanHistory: List<ScanHistoryEntity> = emptyList(),
        liftingBatches: List<LiftingBatchEntity> = emptyList(),
        offerActions: List<OfferActionEntity> = emptyList(),
        monthlyTargets: List<MonthlyTargetSnapshotEntity> = emptyList(),
        stockItems: List<StockItemEntity> = emptyList()
    ) {
        val existingTargets = getTargetsOnce().associateBy { it.brandId }
        val mergedTargets = targets.map { incoming ->
            val current = existingTargets[incoming.brandId]
            if (current == null || (current.targetQty == 0 && current.achievedQty == 0 && current.targetAmount == 0.0 && current.achievedAmount == 0.0)) {
                incoming
            } else {
                current
            }
        }
        if (mergedTargets.isNotEmpty()) upsertTargets(mergedTargets)
        if (incentives.isNotEmpty()) upsertIncentives(incentives)
        if (claims.isNotEmpty()) upsertClaims(claims)
        if (sales.isNotEmpty()) {
            sales.forEach { sale ->
                upsertSale(sale)
                val saleReceipts = receipts.filter { it.saleId == sale.id }
                if (saleReceipts.isNotEmpty()) upsertReceipts(saleReceipts)
            }
        }
        if (policyNotes.isNotEmpty()) {
            upsertPolicyNotes(policyNotes.filter { it.note.isNotBlank() })
        }
        if (dailySales.isNotEmpty()) upsertDailySales(dailySales)
        if (scanHistory.isNotEmpty()) upsertScanHistoryList(scanHistory)
        if (liftingBatches.isNotEmpty()) upsertLiftingBatches(liftingBatches)
        if (offerActions.isNotEmpty()) upsertOfferActions(offerActions)
        if (monthlyTargets.isNotEmpty()) upsertMonthlyTargetSnapshots(monthlyTargets)
        if (stockItems.isNotEmpty()) upsertStockItems(stockItems)
    }
}
