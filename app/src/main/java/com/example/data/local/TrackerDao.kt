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

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTarget(target: BrandTargetEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTargets(targets: List<BrandTargetEntity>)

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
        offerActions: List<OfferActionEntity> = emptyList()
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
    }
}
