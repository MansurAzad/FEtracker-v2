package com.example

import android.content.Context
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AppDatabase
import com.example.data.model.BrandTarget
import com.example.data.model.Claim
import com.example.data.model.ClaimStatus
import com.example.data.model.DailySale
import com.example.data.model.IncentiveRule
import com.example.data.model.IncentiveType
import com.example.data.model.InstallmentSale
import com.example.data.model.RestoreMode
import com.example.data.model.StockItem
import com.example.data.model.StockStatus
import com.example.data.model.UserRole
import com.example.data.remote.SupabaseClient
import com.example.data.remote.SupabaseTables
import com.example.data.repository.TrackerRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import okhttp3.mockwebserver.Dispatcher
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okhttp3.mockwebserver.RecordedRequest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class TrackerRepositoryRobolectricTest {

    private lateinit var context: Context
    private lateinit var db: AppDatabase
    private lateinit var repo: TrackerRepository

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repo = TrackerRepository(context, db)
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun atomicDailySaleLifecycle_updatesTargetsAndSyncsReleasesStock() = runTest {
        repo.ensureInitialTargets()
        repo.saveTarget(BrandTarget(brandId = "vivo", targetQty = 10, achievedQty = 2, targetAmount = 200000.0, achievedAmount = 40000.0, month = "চলতি মাস"))

        val stock = StockItem(
            id = "stk_1",
            brandId = "vivo",
            model = "Vivo V40",
            imei = "356938035643809",
            buyPrice = 32000.0,
            status = StockStatus.inStock
        )
        repo.saveStockItem(stock)

        // 1. Add daily sale synced to target & matching IMEI -> target +1, stock becomes sold
        val sale = DailySale(
            id = "sale_1",
            brandId = "vivo",
            model = "Vivo V40",
            imei = "356938035643809",
            quantity = 1,
            unitPrice = 38000.0,
            totalAmount = 38000.0,
            syncedToTarget = true
        )
        repo.saveDailySale(sale, syncTarget = true)

        var vivoTarget = repo.targets.first().first { it.brandId == "vivo" }
        assertEquals(3, vivoTarget.achievedQty)
        assertEquals(78000.0, vivoTarget.achievedAmount, 0.01)

        var updatedStock = repo.stockItems.first().first { it.id == "stk_1" }
        assertEquals(StockStatus.sold, updatedStock.status)
        assertEquals("sale_1", updatedStock.soldSaleId)

        // 2. Edit sale quantity 1 -> 2 & amount 38000 -> 76000 -> target reflects exact diff (not double counted)
        repo.saveDailySale(sale.copy(quantity = 2, totalAmount = 76000.0), syncTarget = true)
        vivoTarget = repo.targets.first().first { it.brandId == "vivo" }
        assertEquals(4, vivoTarget.achievedQty)
        assertEquals(116000.0, vivoTarget.achievedAmount, 0.01)

        // 3. Delete sale -> reverts target back to 2 & 40000 AND releases stock back to inStock!
        repo.removeDailySale("sale_1")
        vivoTarget = repo.targets.first().first { it.brandId == "vivo" }
        assertEquals(2, vivoTarget.achievedQty)
        assertEquals(40000.0, vivoTarget.achievedAmount, 0.01)

        updatedStock = repo.stockItems.first().first { it.id == "stk_1" }
        assertEquals(StockStatus.inStock, updatedStock.status)
        assertEquals("", updatedStock.soldSaleId)
        assertNull(updatedStock.soldAtMillis)
    }

    @Test
    fun atomicInstallmentSaleLifecycle_updatesTargetAndReleasesStockOnDelete() = runTest {
        repo.ensureInitialTargets()
        repo.saveTarget(BrandTarget(brandId = "oppo", targetQty = 5, achievedQty = 0, targetAmount = 150000.0, achievedAmount = 0.0, month = "চলতি মাস"))

        val stock = StockItem(
            id = "stk_emi",
            brandId = "oppo",
            model = "Reno 12",
            imei = "864521049876541",
            buyPrice = 28000.0,
            status = StockStatus.inStock
        )
        repo.saveStockItem(stock)

        val emi = InstallmentSale(
            id = "emi_1",
            brandId = "oppo",
            partnerId = "palm_pay",
            customerName = "Karim",
            model = "Reno 12",
            imei = "864521049876541",
            saleDateMillis = 1_700_000_000_000L,
            cashPrice = 34000.0,
            emiPrice = 36000.0,
            downPayment = 10000.0,
            syncedToTarget = true
        )
        repo.saveInstallmentSale(emi, syncTarget = true)

        var oppoTarget = repo.targets.first().first { it.brandId == "oppo" }
        assertEquals(1, oppoTarget.achievedQty)
        assertEquals(36000.0, oppoTarget.achievedAmount, 0.01)
        assertEquals(StockStatus.sold, repo.stockItems.first().first { it.id == "stk_emi" }.status)

        repo.removeInstallmentSale("emi_1")
        oppoTarget = repo.targets.first().first { it.brandId == "oppo" }
        assertEquals(0, oppoTarget.achievedQty)
        assertEquals(0.0, oppoTarget.achievedAmount, 0.01)
        assertEquals(StockStatus.inStock, repo.stockItems.first().first { it.id == "stk_emi" }.status)
    }

    @Test
    fun archiveMonthAndReset_storesSnapshotsAndResetsOrCarriesOverTargets() = runTest {
        repo.ensureInitialTargets()
        repo.saveTarget(BrandTarget("samsung", targetQty = 12, achievedQty = 9, targetAmount = 360000.0, achievedAmount = 270000.0, month = "জানুয়ারি ২০২৬"))

        repo.archiveCurrentMonthAndStartNext(
            archivedMonthLabel = "জানুয়ারি ২০২৬",
            nextMonthLabel = "ফেব্রুয়ারি ২০২৬",
            carryOverTargets = true
        )

        val snapshots = repo.monthlyTargetHistory.first()
        val samsungSnap = snapshots.firstOrNull { it.monthLabel == "জানুয়ারি ২০২৬" && it.brandId == "samsung" }
        assertNotNull(samsungSnap)
        assertEquals(12, samsungSnap!!.targetQty)
        assertEquals(9, samsungSnap.achievedQty)
        assertEquals(270000.0, samsungSnap.achievedAmount, 0.01)

        val currentSamsung = repo.targets.first().first { it.brandId == "samsung" }
        assertEquals(12, currentSamsung.targetQty)
        assertEquals(0, currentSamsung.achievedQty)
        assertEquals("ফেব্রুয়ারি ২০২৬", currentSamsung.month)
        assertEquals("ফেব্রুয়ারি ২০২৬", repo.shopProfile.first().activeMonth)

        // Reset again without carrying over targets
        repo.archiveCurrentMonthAndStartNext(
            archivedMonthLabel = "ফেব্রুয়ারি ২০২৬",
            nextMonthLabel = "মার্চ ২০২৬",
            carryOverTargets = false
        )
        val marchSamsung = repo.targets.first().first { it.brandId == "samsung" }
        assertEquals(0, marchSamsung.targetQty)
        assertEquals(0, marchSamsung.achievedQty)
    }

    @Test
    fun claimStatusTransitions_supportsBidirectionalUpdates() = runTest {
        val claim = Claim("c1", "xiaomi", "Q1 Claim", 15000.0, ClaimStatus.pending, 1_700_000_000_000L)
        repo.saveClaim(claim)
        assertEquals(ClaimStatus.pending, repo.claims.first().first().status)

        repo.setClaimStatus("c1", ClaimStatus.approved)
        assertEquals(ClaimStatus.approved, repo.claims.first().first().status)

        repo.setClaimStatus("c1", ClaimStatus.paid)
        assertEquals(ClaimStatus.paid, repo.claims.first().first().status)

        // Bidirectional revert back to pending
        repo.setClaimStatus("c1", ClaimStatus.pending)
        assertEquals(ClaimStatus.pending, repo.claims.first().first().status)
    }

    @Test
    fun importAll_mergeKeepsExistingRecordsWhileAddingIncoming_replaceClearsFirst() = runTest {
        repo.ensureInitialTargets()
        repo.saveClaim(Claim("existing_claim", "vivo", "Local Claim", 2000.0, ClaimStatus.pending, 1_700_000_000_000L))
        repo.saveIncentive(IncentiveRule("existing_rule", "vivo", "Local Rule", IncentiveType.retailer, 200.0))

        // MERGE keeps existing records AND imports incoming records
        repo.importAll(
            targets = TrackerRepository.initialTargets(),
            incentives = emptyList(),
            claims = listOf(Claim("backup_claim", "oppo", "Backup Claim", 3500.0, ClaimStatus.paid, 1_700_000_100_000L)),
            sales = emptyList(),
            restoreMode = RestoreMode.MERGE
        )
        val mergedClaims = repo.claims.first()
        assertEquals(2, mergedClaims.size)
        assertTrue(mergedClaims.any { it.id == "existing_claim" })
        assertTrue(mergedClaims.any { it.id == "backup_claim" })
        assertEquals(1, repo.incentives.first().size)

        // REPLACE wipes existing and keeps only backup items
        repo.importAll(
            targets = TrackerRepository.initialTargets(),
            incentives = emptyList(),
            claims = listOf(Claim("backup_claim", "oppo", "Backup Claim", 3500.0, ClaimStatus.paid, 1_700_000_100_000L)),
            sales = emptyList(),
            restoreMode = RestoreMode.REPLACE
        )
        val replacedClaims = repo.claims.first()
        assertEquals(1, replacedClaims.size)
        assertEquals("backup_claim", replacedClaims.first().id)
        assertEquals(0, repo.incentives.first().size)
    }

    @Test
    fun pinSecurity_setsVerifiesAndEnforcesFiveAttemptLockout() = runTest {
        try {
            repo.setPin("2580")
            assertTrue(repo.pinLockState.first().enabled)

            // Valid PIN succeeds
            assertEquals(TrackerRepository.PinVerifyResult.Success, repo.verifyPin("2580", nowMillis = 100_000L))

            // 4 wrong attempts decrement remaining attempts
            for (attempt in 1..4) {
                val res = repo.verifyPin("0000", nowMillis = 200_000L + attempt)
                assertTrue(res is TrackerRepository.PinVerifyResult.Invalid)
                assertEquals(5 - attempt, (res as TrackerRepository.PinVerifyResult.Invalid).remainingAttempts)
            }

            // 5th wrong attempt triggers 30s lockout
            val fifth = repo.verifyPin("0000", nowMillis = 200_010L)
            assertTrue(fifth is TrackerRepository.PinVerifyResult.LockedOut)
            assertEquals(230_010L, (fifth as TrackerRepository.PinVerifyResult.LockedOut).lockoutUntilMillis)

            // Even correct PIN is rejected while locked out
            val duringLockout = repo.verifyPin("2580", nowMillis = 210_000L)
            assertTrue(duringLockout is TrackerRepository.PinVerifyResult.LockedOut)

            // After lockout expires, correct PIN succeeds
            val afterLockout = repo.verifyPin("2580", nowMillis = 240_000L)
            assertEquals(TrackerRepository.PinVerifyResult.Success, afterLockout)
        } finally {
            repo.disablePin()
        }
    }

    @Test
    fun migration5To6_preservesV5RowsAndAddsNewTables() = runTest {
        val dbName = "migration_5_6_test_${System.currentTimeMillis()}.db"
        // Create v5 schema manually and insert v5 rows
        val helperConfig = SupportSQLiteOpenHelper.Configuration.builder(context)
            .name(dbName)
            .callback(object : SupportSQLiteOpenHelper.Callback(5) {
                override fun onCreate(db: SupportSQLiteDatabase) {
                    db.execSQL("CREATE TABLE IF NOT EXISTS brand_targets (brand_id TEXT NOT NULL PRIMARY KEY, target_qty INTEGER NOT NULL, achieved_qty INTEGER NOT NULL, target_amount REAL NOT NULL, achieved_amount REAL NOT NULL, month TEXT NOT NULL)")
                    db.execSQL("CREATE TABLE IF NOT EXISTS brand_policy_notes (brand_id TEXT NOT NULL PRIMARY KEY, note TEXT NOT NULL, updated_at INTEGER NOT NULL)")
                    db.execSQL("CREATE TABLE IF NOT EXISTS incentive_rules (id TEXT NOT NULL PRIMARY KEY, brand_id TEXT NOT NULL, title TEXT NOT NULL, type TEXT NOT NULL, amount_per_unit REAL NOT NULL, period TEXT NOT NULL, policy_note TEXT NOT NULL)")
                    db.execSQL("CREATE TABLE IF NOT EXISTS claims (id TEXT NOT NULL PRIMARY KEY, brand_id TEXT NOT NULL, title TEXT NOT NULL, amount REAL NOT NULL, status TEXT NOT NULL, date TEXT NOT NULL)")
                    db.execSQL("CREATE TABLE IF NOT EXISTS daily_sales (id TEXT NOT NULL PRIMARY KEY, brand_id TEXT NOT NULL, model TEXT NOT NULL, imei TEXT NOT NULL, quantity INTEGER NOT NULL, unit_price REAL NOT NULL, total_amount REAL NOT NULL, payment_method TEXT NOT NULL, customer_name TEXT NOT NULL, customer_phone TEXT NOT NULL, sale_date TEXT NOT NULL, note TEXT NOT NULL, cost_price REAL NOT NULL DEFAULT 0.0, extra_cost REAL NOT NULL DEFAULT 0.0, lifting_id TEXT NOT NULL DEFAULT '')")
                    db.execSQL("CREATE TABLE IF NOT EXISTS installment_sales (id TEXT NOT NULL PRIMARY KEY, brand_id TEXT NOT NULL, partner_id TEXT NOT NULL, custom_partner_name TEXT NOT NULL, customer_name TEXT NOT NULL, customer_phone TEXT NOT NULL, model TEXT NOT NULL, imei TEXT NOT NULL, sale_date TEXT NOT NULL, cash_price REAL NOT NULL, emi_price REAL NOT NULL, down_payment REAL NOT NULL, down_payment_method TEXT NOT NULL, tenure_months INTEGER NOT NULL, partner_application_id TEXT NOT NULL, expected_settlement_date TEXT, note TEXT NOT NULL, cost_price REAL NOT NULL DEFAULT 0.0, extra_cost REAL NOT NULL DEFAULT 0.0, lifting_id TEXT NOT NULL DEFAULT '')")
                    db.execSQL("CREATE TABLE IF NOT EXISTS settlement_receipts (id TEXT NOT NULL PRIMARY KEY, sale_id TEXT NOT NULL, amount REAL NOT NULL, date TEXT NOT NULL, bank_reference TEXT NOT NULL, note TEXT NOT NULL, FOREIGN KEY(sale_id) REFERENCES installment_sales(id) ON DELETE CASCADE)")
                    db.execSQL("CREATE INDEX IF NOT EXISTS index_settlement_receipts_sale_id ON settlement_receipts(sale_id)")
                    db.execSQL("CREATE TABLE IF NOT EXISTS scan_history (id TEXT NOT NULL PRIMARY KEY, raw_value TEXT NOT NULL, format_name TEXT NOT NULL, semantic_type TEXT NOT NULL, signal_name TEXT NOT NULL, headline_bn TEXT NOT NULL, detail_bn TEXT NOT NULL, scanned_at INTEGER NOT NULL)")
                    db.execSQL("CREATE TABLE IF NOT EXISTS lifting_batches (id TEXT NOT NULL PRIMARY KEY, brand_id TEXT NOT NULL, title TEXT NOT NULL, model_name TEXT NOT NULL, supplier_name TEXT NOT NULL, lifting_date TEXT NOT NULL, lifted_qty INTEGER NOT NULL, unit_buy_price REAL NOT NULL, total_buy_cost REAL NOT NULL, extra_expense REAL NOT NULL, instant_rebate REAL NOT NULL, price_drop_loss REAL NOT NULL, sold_qty_override INTEGER NOT NULL, direct_sales_revenue REAL NOT NULL, claimed_bonus REAL NOT NULL, action_id TEXT NOT NULL, status TEXT NOT NULL, note TEXT NOT NULL)")
                    db.execSQL("CREATE TABLE IF NOT EXISTS offer_actions (id TEXT NOT NULL PRIMARY KEY, brand_id TEXT NOT NULL, title TEXT NOT NULL, category TEXT NOT NULL, period_label TEXT NOT NULL, start_date TEXT NOT NULL, end_date TEXT, target_qty INTEGER NOT NULL, achieved_qty_override INTEGER NOT NULL, target_amount REAL NOT NULL, achieved_amount_override REAL NOT NULL, expected_reward_amount REAL NOT NULL, received_reward_amount REAL NOT NULL, action_cost REAL NOT NULL, status TEXT NOT NULL, what_happened_note TEXT NOT NULL)")

                    db.execSQL("INSERT INTO daily_sales VALUES ('v5_ds', 'vivo', 'Y100', '356938035643809', 1, 25000.0, 25000.0, 'নগদ', 'Jamal', '01700000000', '2026-01-05T10:00:00', '', 21000.0, 0.0, '')")
                }

                override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
            })
            .build()
        val helper = FrameworkSQLiteOpenHelperFactory().create(helperConfig)
        helper.writableDatabase.close()
        helper.close()

        val migratedDb = Room.databaseBuilder(context, AppDatabase::class.java, dbName)
            .addMigrations(AppDatabase.MIGRATION_5_6, AppDatabase.MIGRATION_6_7, AppDatabase.MIGRATION_7_8)
            .allowMainThreadQueries()
            .build()
        try {
            val migratedDaily = migratedDb.trackerDao().getDailySaleByIdOnce("v5_ds")
            assertNotNull(migratedDaily)
            assertEquals("Y100", migratedDaily!!.model)
            assertTrue(migratedDaily.syncedToTarget)

            // Verify new tables in v6 and v7 accept queries/inserts
            assertEquals(0, migratedDb.trackerDao().getStockItemsOnce().size)
            assertEquals(0, migratedDb.trackerDao().getMonthlyTargetSnapshotsOnce().size)
            assertEquals(0, migratedDb.extendedDao().observeCustomers().first().size)
            assertEquals(0, migratedDb.extendedDao().observeCashBookEntries().first().size)
            assertEquals(0, migratedDb.extendedDao().observeAuditLogs().first().size)
        } finally {
            migratedDb.close()
            context.deleteDatabase(dbName)
        }
    }

    @Test
    fun waveBExtendedCrud_autoAuditLog_andPreferencesPersistence() = runTest {
        repo.saveCustomerProfile(
            com.example.data.model.CustomerProfile(
                id = "c_test",
                name = "Sabbir Ahmed",
                phone = "01799000111",
                address = "Uttara"
            )
        )
        repo.saveCashBookEntry(
            com.example.data.model.CashBookEntry(
                id = "cb_test",
                type = com.example.data.model.CashEntryType.CASH_OUT,
                category = "Electricity",
                amount = 3200.0
            )
        )
        repo.saveStaffMember(
            com.example.data.model.StaffMember(
                id = "st_test",
                name = "Noman",
                role = com.example.data.model.UserRole.MANAGER
            )
        )
        repo.updateAppPreferences {
            it.copy(
                themeMode = com.example.data.model.AppThemeMode.DARK,
                language = com.example.data.model.AppLanguage.EN,
                autoLockOnBackground = false,
                activeStaffName = "Noman",
                activeRole = com.example.data.model.UserRole.MANAGER
            )
        }

        assertEquals(1, repo.customers.first().size)
        assertEquals(3200.0, repo.cashBookEntries.first().first().amount, 0.01)
        assertEquals("Noman", repo.staffMembers.first().first().name)

        val logs = repo.auditLogs.first()
        assertTrue(logs.any { it.entityType == "Customer" && it.entityId == "c_test" })
        assertTrue(logs.any { it.entityType == "CashBook" && it.entityId == "cb_test" })

        val prefs = repo.appPreferences.first()
        assertEquals(com.example.data.model.AppThemeMode.DARK, prefs.themeMode)
        assertEquals(com.example.data.model.AppLanguage.EN, prefs.language)
        assertEquals(false, prefs.autoLockOnBackground)
        assertEquals(com.example.data.model.UserRole.MANAGER, prefs.activeRole)
    }

    @Test
    fun receiptGenerator_writesNonEmptyPngFileWithQr() {
        val sale = DailySale(
            id = "sale_qr_1",
            brandId = "vivo",
            model = "V40 Lite",
            imei = "356938035643809",
            quantity = 1,
            unitPrice = 32000.0,
            totalAmount = 32000.0,
            customerName = "Tariq"
        )
        val profile = com.example.data.model.ShopProfile(shopName = "Firoza Enterprise", ownerName = "Azad")
        val payload = com.example.core.utils.ReceiptGenerator.fromDailySale(sale, profile)
        val file = com.example.core.utils.ReceiptGenerator.writeReceiptPng(context, payload, profile)
        try {
            assertTrue(file.exists())
            assertTrue(file.length() > 100L)
        } finally {
            file.delete()
        }
    }

    @Test
    fun batchStockAndMultiProductSale_updatesTargetsAndMarksAllStockSoldAtomically() = runTest {
        repo.ensureInitialTargets()
        repo.saveTarget(BrandTarget("vivo", targetQty = 10, achievedQty = 1, targetAmount = 300000.0, achievedAmount = 25000.0, month = "চলতি মাস"))
        repo.saveTarget(BrandTarget("oppo", targetQty = 10, achievedQty = 0, targetAmount = 300000.0, achievedAmount = 0.0, month = "চলতি মাস"))

        val batchStock = listOf(
            StockItem(
                id = "bs_1",
                brandId = "vivo",
                model = "Vivo V40",
                imei = "356938035643809",
                buyPrice = 32000.0,
                status = StockStatus.inStock
            ),
            StockItem(
                id = "bs_2",
                brandId = "oppo",
                model = "Oppo Reno 12",
                imei = "358910094218730",
                buyPrice = 30000.0,
                status = StockStatus.inStock
            )
        )
        repo.saveStockItemsBatch(batchStock)
        assertEquals(2, repo.stockItems.first().size)

        val multiSales = listOf(
            DailySale(
                id = "ms_1",
                brandId = "vivo",
                model = "Vivo V40",
                imei = "356938035643809",
                quantity = 1,
                unitPrice = 38000.0,
                totalAmount = 38000.0,
                costPrice = 32000.0,
                customerName = "Mahmud",
                syncedToTarget = true
            ),
            DailySale(
                id = "ms_2",
                brandId = "oppo",
                model = "Oppo Reno 12",
                imei = "358910094218730",
                quantity = 1,
                unitPrice = 35000.0,
                totalAmount = 35000.0,
                costPrice = 30000.0,
                customerName = "Mahmud",
                syncedToTarget = true
            )
        )
        repo.saveDailySalesBatch(
            sales = multiSales,
            syncTarget = true,
            stockIdHintsBySaleId = mapOf("ms_1" to "bs_1", "ms_2" to "bs_2")
        )

        val targets = repo.targets.first()
        val vivo = targets.first { it.brandId == "vivo" }
        val oppo = targets.first { it.brandId == "oppo" }
        assertEquals(2, vivo.achievedQty)
        assertEquals(63000.0, vivo.achievedAmount, 0.01)
        assertEquals(1, oppo.achievedQty)
        assertEquals(35000.0, oppo.achievedAmount, 0.01)

        val stockAfter = repo.stockItems.first()
        assertEquals(StockStatus.sold, stockAfter.first { it.id == "bs_1" }.status)
        assertEquals("ms_1", stockAfter.first { it.id == "bs_1" }.soldSaleId)
        assertEquals(StockStatus.sold, stockAfter.first { it.id == "bs_2" }.status)
        assertEquals("ms_2", stockAfter.first { it.id == "bs_2" }.soldSaleId)

        val profile = com.example.data.model.ShopProfile(shopName = "Firoza Enterprise", ownerName = "Azad")
        val batchPayload = com.example.core.utils.ReceiptGenerator.fromDailySaleBatch(multiSales, profile)
        assertTrue(batchPayload.lines.any { it.first.startsWith("1.") })
        assertTrue(batchPayload.lines.any { it.first.startsWith("2.") })
        val png = com.example.core.utils.ReceiptGenerator.writeReceiptPng(context, batchPayload, profile)
        try {
            assertTrue(png.exists())
            assertTrue(png.length() > 100L)
        } finally {
            png.delete()
        }
    }

    @Test
    fun migration7To8_preservesStaffRowsAndCreatesSyncOutbox() = runTest {
        val dbName = "migration_7_8_test_${System.currentTimeMillis()}.db"
        val helperConfig = SupportSQLiteOpenHelper.Configuration.builder(context)
            .name(dbName)
            .callback(object : SupportSQLiteOpenHelper.Callback(7) {
                override fun onCreate(db: SupportSQLiteDatabase) {
                    db.execSQL("CREATE TABLE IF NOT EXISTS brand_targets (brand_id TEXT NOT NULL PRIMARY KEY, target_qty INTEGER NOT NULL, achieved_qty INTEGER NOT NULL, target_amount REAL NOT NULL, achieved_amount REAL NOT NULL, month TEXT NOT NULL)")
                    db.execSQL("CREATE TABLE IF NOT EXISTS brand_policy_notes (brand_id TEXT NOT NULL PRIMARY KEY, note TEXT NOT NULL, updated_at INTEGER NOT NULL)")
                    db.execSQL("CREATE TABLE IF NOT EXISTS incentive_rules (id TEXT NOT NULL PRIMARY KEY, brand_id TEXT NOT NULL, title TEXT NOT NULL, type TEXT NOT NULL, amount_per_unit REAL NOT NULL, period TEXT NOT NULL, policy_note TEXT NOT NULL)")
                    db.execSQL("CREATE TABLE IF NOT EXISTS claims (id TEXT NOT NULL PRIMARY KEY, brand_id TEXT NOT NULL, title TEXT NOT NULL, amount REAL NOT NULL, status TEXT NOT NULL, date TEXT NOT NULL)")
                    db.execSQL("CREATE TABLE IF NOT EXISTS daily_sales (id TEXT NOT NULL PRIMARY KEY, brand_id TEXT NOT NULL, model TEXT NOT NULL, imei TEXT NOT NULL, quantity INTEGER NOT NULL, unit_price REAL NOT NULL, total_amount REAL NOT NULL, payment_method TEXT NOT NULL, customer_name TEXT NOT NULL, customer_phone TEXT NOT NULL, sale_date TEXT NOT NULL, note TEXT NOT NULL, cost_price REAL NOT NULL DEFAULT 0.0, extra_cost REAL NOT NULL DEFAULT 0.0, lifting_id TEXT NOT NULL DEFAULT '')")
                    db.execSQL("CREATE TABLE IF NOT EXISTS installment_sales (id TEXT NOT NULL PRIMARY KEY, brand_id TEXT NOT NULL, partner_id TEXT NOT NULL, custom_partner_name TEXT NOT NULL, customer_name TEXT NOT NULL, customer_phone TEXT NOT NULL, model TEXT NOT NULL, imei TEXT NOT NULL, sale_date TEXT NOT NULL, cash_price REAL NOT NULL, emi_price REAL NOT NULL, down_payment REAL NOT NULL, down_payment_method TEXT NOT NULL, tenure_months INTEGER NOT NULL, partner_application_id TEXT NOT NULL, expected_settlement_date TEXT, note TEXT NOT NULL, cost_price REAL NOT NULL DEFAULT 0.0, extra_cost REAL NOT NULL DEFAULT 0.0, lifting_id TEXT NOT NULL DEFAULT '')")
                    db.execSQL("CREATE TABLE IF NOT EXISTS settlement_receipts (id TEXT NOT NULL PRIMARY KEY, sale_id TEXT NOT NULL, amount REAL NOT NULL, date TEXT NOT NULL, bank_reference TEXT NOT NULL, note TEXT NOT NULL, FOREIGN KEY(sale_id) REFERENCES installment_sales(id) ON DELETE CASCADE)")
                    db.execSQL("CREATE INDEX IF NOT EXISTS index_settlement_receipts_sale_id ON settlement_receipts(sale_id)")
                    db.execSQL("CREATE TABLE IF NOT EXISTS scan_history (id TEXT NOT NULL PRIMARY KEY, raw_value TEXT NOT NULL, format_name TEXT NOT NULL, semantic_type TEXT NOT NULL, signal_name TEXT NOT NULL, headline_bn TEXT NOT NULL, detail_bn TEXT NOT NULL, scanned_at INTEGER NOT NULL)")
                    db.execSQL("CREATE TABLE IF NOT EXISTS lifting_batches (id TEXT NOT NULL PRIMARY KEY, brand_id TEXT NOT NULL, title TEXT NOT NULL, model_name TEXT NOT NULL, supplier_name TEXT NOT NULL, lifting_date TEXT NOT NULL, lifted_qty INTEGER NOT NULL, unit_buy_price REAL NOT NULL, total_buy_cost REAL NOT NULL, extra_expense REAL NOT NULL, instant_rebate REAL NOT NULL, price_drop_loss REAL NOT NULL, sold_qty_override INTEGER NOT NULL, direct_sales_revenue REAL NOT NULL, claimed_bonus REAL NOT NULL, action_id TEXT NOT NULL, status TEXT NOT NULL, note TEXT NOT NULL)")
                    db.execSQL("CREATE TABLE IF NOT EXISTS offer_actions (id TEXT NOT NULL PRIMARY KEY, brand_id TEXT NOT NULL, title TEXT NOT NULL, category TEXT NOT NULL, period_label TEXT NOT NULL, start_date TEXT NOT NULL, end_date TEXT, target_qty INTEGER NOT NULL, achieved_qty_override INTEGER NOT NULL, target_amount REAL NOT NULL, achieved_amount_override REAL NOT NULL, expected_reward_amount REAL NOT NULL, received_reward_amount REAL NOT NULL, action_cost REAL NOT NULL, status TEXT NOT NULL, what_happened_note TEXT NOT NULL)")
                    AppDatabase.MIGRATION_5_6.migrate(db)
                    AppDatabase.MIGRATION_6_7.migrate(db)
                    db.execSQL("INSERT INTO staff_members VALUES ('st_v7', 'Hasan', '01711111111', 'MANAGER', 'Main', 'vivo', 1, 'Senior', 1700000000000)")
                }

                override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
            })
            .build()
        val helper = FrameworkSQLiteOpenHelperFactory().create(helperConfig)
        helper.writableDatabase.close()
        helper.close()

        val migratedDb = Room.databaseBuilder(context, AppDatabase::class.java, dbName)
            .addMigrations(AppDatabase.MIGRATION_7_8)
            .allowMainThreadQueries()
            .build()
        try {
            val staff = migratedDb.extendedDao().observeStaffMembers().first()
            assertEquals(1, staff.size)
            assertEquals("Hasan", staff.first().name)
            assertEquals("", staff.first().email)
            assertEquals("", staff.first().permissionsJson)

            assertEquals(0, migratedDb.extendedDao().observeOutboxCount().first())
            migratedDb.extendedDao().upsertOutboxItem(
                com.example.data.local.SyncOutboxEntity(
                    id = "out_1",
                    tableName = SupabaseTables.DAILY_SALES,
                    recordId = "ds_1",
                    operation = "UPSERT",
                    payloadJson = "{}",
                    createdAtMillis = 1_700_000_000_000L
                )
            )
            assertEquals(1, migratedDb.extendedDao().observeOutboxCount().first())
        } finally {
            migratedDb.close()
            context.deleteDatabase(dbName)
        }
    }

    @Test
    fun supabaseClient_handlesAuthWorkspaceRbacAndSyncEndpoints() = runTest {
        val server = MockWebServer()
        server.start()
        try {
            server.enqueue(
                MockResponse().setResponseCode(200).setBody(
                    """{"access_token":"tok_1","refresh_token":"ref_1","user":{"id":"u_1","email":"owner@firoza.com","user_metadata":{"full_name":"Azad"}}}"""
                )
            )
            server.enqueue(
                MockResponse().setResponseCode(200).setBody(
                    """{"shop_id":"shop_99","join_code":"FIROZ1","role":"OWNER"}"""
                )
            )
            server.enqueue(
                MockResponse().setResponseCode(200).setBody("""{}""")
            )
            server.enqueue(
                MockResponse().setResponseCode(201).setBody("")
            )
            server.enqueue(
                MockResponse().setResponseCode(200).setBody(
                    """[{"id":"ds_1","shop_id":"shop_99","brand_id":"vivo","model":"V40","imei":"356938035643809","quantity":1,"unit_price":38000.0,"total_amount":38000.0,"payment_method":"নগদ","customer_name":"Rahim","customer_phone":"01700000000","sale_date":"2026-03-01T10:00:00","note":"","cost_price":32000.0,"extra_cost":0.0,"lifting_id":"","synced_to_target":true,"updated_at_millis":1700000000000}]"""
                )
            )
            server.enqueue(MockResponse().setResponseCode(204).setBody(""))
            server.enqueue(MockResponse().setResponseCode(201).setBody(""))

            val client = SupabaseClient(
                baseUrl = server.url("/").toString().trimEnd('/'),
                anonKey = "test-anon-key"
            )

            val session = client.signIn("owner@firoza.com", "secret123").getOrThrow()
            assertEquals("u_1", session.userId)
            assertEquals("tok_1", session.accessToken)
            val req1 = server.takeRequest()
            assertEquals("/auth/v1/token?grant_type=password", req1.path)

            val shop = client.createShopAndClaimOwner(
                accessToken = session.accessToken,
                shopName = "Firoza Mobile",
                ownerName = "Azad",
                phone = "01711000000",
                activeMonth = "মার্চ ২০২৬",
                deviceTag = "Pixel"
            ).getOrThrow()
            assertEquals("shop_99", shop.shopId)
            assertEquals("FIROZ1", shop.joinCode)
            assertEquals(UserRole.OWNER, shop.role)
            assertEquals("/rest/v1/rpc/create_shop_and_claim_owner", server.takeRequest().path)

            client.adminUpdateMemberAccess(
                accessToken = session.accessToken,
                targetUserId = "u_2",
                role = UserRole.STAFF,
                permissions = mapOf("VIEW_PROFIT_LOSS" to true),
                assignedBrandId = "vivo",
                branchOrShop = "Main",
                isActive = true
            ).getOrThrow()
            assertEquals("/rest/v1/rpc/admin_update_member_access", server.takeRequest().path)

            val row = buildJsonObject {
                put("id", "ds_1")
                put("shop_id", "shop_99")
            }
            client.upsertRows(session.accessToken, SupabaseTables.DAILY_SALES, listOf(row)).getOrThrow()
            assertEquals("/rest/v1/daily_sales?on_conflict=id", server.takeRequest().path)

            val fetched = client.fetchTableRows(session.accessToken, SupabaseTables.DAILY_SALES, "shop_99").getOrThrow()
            assertEquals(1, fetched.size)
            assertEquals("/rest/v1/daily_sales?shop_id=eq.shop_99&select=*&limit=2500", server.takeRequest().path)

            client.deleteRowAndTombstone(session.accessToken, SupabaseTables.DAILY_SALES, "shop_99", "ds_1", "u_1").getOrThrow()
            assertEquals("/rest/v1/daily_sales?shop_id=eq.shop_99&id=eq.ds_1", server.takeRequest().path)
            assertEquals("/rest/v1/sync_tombstones?on_conflict=id", server.takeRequest().path)
        } finally {
            server.shutdown()
        }
    }

    @Test
    fun offlineMutationsEnqueueOutbox_andSyncNowFlushesAndPullsFromSupabase() = runTest {
        val server = MockWebServer()
        val upsertedPaths = mutableListOf<String>()
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                val path = request.path.orEmpty()
                return when {
                    path.startsWith("/auth/v1/token") -> MockResponse().setResponseCode(200).setBody(
                        """{"access_token":"tok_sync","refresh_token":"ref_sync","user":{"id":"u_owner","email":"owner@shop.com","user_metadata":{"full_name":"Azad"}}}"""
                    )
                    path == "/rest/v1/rpc/create_shop_and_claim_owner" -> MockResponse().setResponseCode(200).setBody(
                        """{"shop_id":"shop_sync_1","join_code":"ABCD12","role":"OWNER"}"""
                    )
                    path.startsWith("/rest/v1/user_profiles") -> MockResponse().setResponseCode(200).setBody(
                        """[{"id":"u_owner","shop_id":"shop_sync_1","full_name":"Azad","email":"owner@shop.com","phone":"01711","role":"OWNER","permissions":{},"assigned_brand_id":"","branch_or_shop":"Main","is_active":true,"device_tag":"Test"}]"""
                    )
                    path.startsWith("/rest/v1/shops") -> MockResponse().setResponseCode(200).setBody(
                        """[{"id":"shop_sync_1","name":"Firoza Telecom","owner_name":"Azad","shop_phone":"01711","active_month":"মার্চ ২০২৬","join_code":"ABCD12"}]"""
                    )
                    path.startsWith("/rest/v1/sync_tombstones") -> MockResponse().setResponseCode(200).setBody("[]")
                    request.method == "POST" -> {
                        upsertedPaths.add(path)
                        MockResponse().setResponseCode(201).setBody("")
                    }
                    path.startsWith("/rest/v1/claims") -> MockResponse().setResponseCode(200).setBody(
                        """[{"id":"cl_remote_1","shop_id":"shop_sync_1","brand_id":"vivo","title":"Remote Cloud Claim","amount":4500.0,"status":"approved","date":"2026-03-02T10:00:00"}]"""
                    )
                    else -> MockResponse().setResponseCode(200).setBody("[]")
                }
            }
        }
        server.start()
        try {
            val client = SupabaseClient(
                baseUrl = server.url("/").toString().trimEnd('/'),
                anonKey = "test-anon"
            )
            val cloudRepo = TrackerRepository(
                context = context,
                db = db,
                supabaseClient = client,
                cloudConfiguredOverride = true
            )
            cloudRepo.ensureInitialTargets()
            cloudRepo.signInWithSupabase("owner@shop.com", "pass1234").getOrThrow()
            cloudRepo.createCloudShopWorkspace("Firoza Telecom", "Azad", "01711").getOrThrow()

            // Offline/local mutation immediately enqueues outbox rows
            cloudRepo.saveDailySale(
                DailySale(
                    id = "ds_sync_1",
                    brandId = "vivo",
                    model = "V40 Lite",
                    imei = "356938035643809",
                    quantity = 1,
                    unitPrice = 32000.0,
                    totalAmount = 32000.0,
                    costPrice = 27000.0,
                    syncedToTarget = true
                ),
                syncTarget = true
            )
            assertTrue(cloudRepo.pendingOutboxCount.first() > 0)

            // Sync flushes outbox to Supabase AND pulls remote claim into local Room DB
            cloudRepo.syncNowWithSupabase().getOrThrow()
            assertEquals(0, cloudRepo.pendingOutboxCount.first())
            assertTrue(upsertedPaths.any { it.contains("daily_sales") })
            assertTrue(cloudRepo.claims.first().any { it.id == "cl_remote_1" && it.title == "Remote Cloud Claim" })
        } finally {
            server.shutdown()
        }
    }

    @Test
    fun syncOutbox_enforcesParentChildOrder_appliesExtendedTombstones_andResetsOnSignOut() = runTest {
        val server = MockWebServer()
        val requestLog = mutableListOf<String>()
        var failShopPatch = false
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                val path = request.path.orEmpty()
                val method = request.method.orEmpty()
                requestLog.add("$method $path")
                return when {
                    path.startsWith("/auth/v1/token") -> MockResponse().setResponseCode(200).setBody(
                        """{"access_token":"tok_order","refresh_token":"ref_order","user":{"id":"u_owner","email":"owner@shop.com","user_metadata":{"full_name":"Azad"}}}"""
                    )
                    path == "/auth/v1/logout" -> MockResponse().setResponseCode(204).setBody("")
                    path == "/rest/v1/rpc/create_shop_and_claim_owner" -> MockResponse().setResponseCode(200).setBody(
                        """{"shop_id":"shop_ord_1","shop_name":"Firoza Telecom","join_code":"ORD123","role":"OWNER"}"""
                    )
                    path.startsWith("/rest/v1/user_profiles") -> MockResponse().setResponseCode(200).setBody(
                        """[{"id":"u_owner","shop_id":"shop_ord_1","full_name":"Azad","email":"owner@shop.com","phone":"01711","role":"OWNER","permissions":{},"assigned_brand_id":"","branch_or_shop":"Main","is_active":true,"device_tag":"Test"}]"""
                    )
                    method == "PATCH" && path.startsWith("/rest/v1/shops") -> {
                        if (failShopPatch) MockResponse().setResponseCode(503).setBody("offline")
                        else MockResponse().setResponseCode(204).setBody("")
                    }
                    path.startsWith("/rest/v1/shops") -> MockResponse().setResponseCode(200).setBody(
                        """[{"id":"shop_ord_1","name":"Offline Updated Shop","owner_name":"Azad","shop_phone":"01799","active_month":"এপ্রিল ২০২৬","join_code":"ORD123"}]"""
                    )
                    method == "GET" && path.startsWith("/rest/v1/sync_tombstones") -> MockResponse().setResponseCode(200).setBody(
                        """[{"id":"t1","shop_id":"shop_ord_1","table_name":"monthly_target_snapshots","record_id":"snap_del_1","deleted_at_millis":1700000000000},{"id":"t2","shop_id":"shop_ord_1","table_name":"brand_policy_notes","record_id":"shop_ord_1__vivo","deleted_at_millis":1700000000000}]"""
                    )
                    method == "DELETE" -> MockResponse().setResponseCode(204).setBody("")
                    method == "POST" -> MockResponse().setResponseCode(201).setBody("")
                    else -> MockResponse().setResponseCode(200).setBody("[]")
                }
            }
        }
        server.start()
        try {
            val client = SupabaseClient(
                baseUrl = server.url("/").toString().trimEnd('/'),
                anonKey = "test-anon"
            )
            val cloudRepo = TrackerRepository(
                context = context,
                db = db,
                supabaseClient = client,
                cloudConfiguredOverride = true
            )
            cloudRepo.ensureInitialTargets()
            cloudRepo.signInWithSupabase("owner@shop.com", "pass1234").getOrThrow()
            cloudRepo.createCloudShopWorkspace("Firoza Telecom", "Azad", "01711").getOrThrow()

            // Seed local snapshot + brand policy note that cloud tombstones should delete
            db.trackerDao().upsertMonthlyTargetSnapshots(
                listOf(
                    com.example.data.model.MonthlyTargetSnapshot(
                        id = "snap_del_1",
                        monthLabel = "মার্চ ২০২৬",
                        brandId = "vivo",
                        targetQty = 10,
                        achievedQty = 8,
                        targetAmount = 200000.0,
                        achievedAmount = 160000.0,
                        archivedAtMillis = 1_700_000_000_000L
                    ).let {
                        com.example.data.local.MonthlyTargetSnapshotEntity(
                            id = it.id,
                            monthLabel = it.monthLabel,
                            brandId = it.brandId,
                            targetQty = it.targetQty,
                            achievedQty = it.achievedQty,
                            targetAmount = it.targetAmount,
                            achievedAmount = it.achievedAmount,
                            archivedAtMillis = it.archivedAtMillis
                        )
                    }
                )
            )
            cloudRepo.savePolicyNote(com.example.data.model.BrandPolicyNote("vivo", "Old note"))

            // Offline ShopProfile edit fails PATCH initially -> leaves dirty flag true
            failShopPatch = true
            cloudRepo.saveShopProfile(
                com.example.data.model.ShopProfile(
                    shopName = "Offline Updated Shop",
                    ownerName = "Azad",
                    shopPhone = "01799",
                    activeMonth = "এপ্রিল ২০২৬"
                )
            )
            failShopPatch = false

            // Seed an installment sale + receipt, then create another out-of-order outbox pair
            val emiDelete = InstallmentSale(
                id = "emi_del_1",
                brandId = "oppo",
                partnerId = "palm_pay",
                customerName = "Karim",
                model = "Reno 12",
                saleDateMillis = 1_700_000_000_000L,
                cashPrice = 34000.0,
                downPayment = 10000.0,
                receipts = listOf(
                    com.example.data.model.SettlementReceipt(
                        id = "rec_del_1",
                        amount = 5000.0,
                        dateMillis = 1_700_010_000_000L
                    )
                )
            )
            cloudRepo.saveInstallmentSale(emiDelete, syncTarget = false)
            cloudRepo.removeInstallmentSale("emi_del_1")

            // Out-of-order upserts: enqueue child receipt BEFORE parent installment sale
            db.extendedDao().clearSyncOutbox()
            db.extendedDao().upsertOutboxItem(
                com.example.data.local.SyncOutboxEntity(
                    id = "out_child_rec",
                    tableName = SupabaseTables.SETTLEMENT_RECEIPTS,
                    recordId = "rec_ord_1",
                    operation = "UPSERT",
                    payloadJson = """{"id":"rec_ord_1","sale_id":"emi_ord_1","amount":5000.0,"date":"2026-03-01"}""",
                    createdAtMillis = 1L
                )
            )
            db.extendedDao().upsertOutboxItem(
                com.example.data.local.SyncOutboxEntity(
                    id = "out_parent_emi",
                    tableName = SupabaseTables.INSTALLMENT_SALES,
                    recordId = "emi_ord_1",
                    operation = "UPSERT",
                    payloadJson = """{"id":"emi_ord_1","brand_id":"vivo","customer_name":"Test","model":"V40"}""",
                    createdAtMillis = 2L
                )
            )
            db.extendedDao().upsertOutboxItem(
                com.example.data.local.SyncOutboxEntity(
                    id = "out_del_parent",
                    tableName = SupabaseTables.INSTALLMENT_SALES,
                    recordId = "emi_del_x",
                    operation = "DELETE",
                    payloadJson = "",
                    createdAtMillis = 3L
                )
            )
            db.extendedDao().upsertOutboxItem(
                com.example.data.local.SyncOutboxEntity(
                    id = "out_del_child",
                    tableName = SupabaseTables.SETTLEMENT_RECEIPTS,
                    recordId = "rec_del_x",
                    operation = "DELETE",
                    payloadJson = "",
                    createdAtMillis = 4L
                )
            )

            requestLog.clear()
            cloudRepo.syncNowWithSupabase().getOrThrow()

            val deleteChildIdx = requestLog.indexOfFirst { it.startsWith("DELETE /rest/v1/settlement_receipts") }
            val deleteParentIdx = requestLog.indexOfFirst { it.startsWith("DELETE /rest/v1/installment_sales") }
            assertTrue(deleteChildIdx in 0 until deleteParentIdx)

            val upsertParentIdx = requestLog.indexOfFirst { it.startsWith("POST /rest/v1/installment_sales") }
            val upsertChildIdx = requestLog.indexOfFirst { it.startsWith("POST /rest/v1/settlement_receipts") }
            assertTrue(upsertParentIdx in 0 until upsertChildIdx)

            val patchShopIdx = requestLog.indexOfFirst { it.startsWith("PATCH /rest/v1/shops") }
            val getShopIdx = requestLog.indexOfFirst { it.startsWith("GET /rest/v1/shops") }
            assertTrue(patchShopIdx in 0 until getShopIdx)

            // Tombstones removed snapshot and prefixed brand_policy_notes row locally
            assertFalse(cloudRepo.monthlyTargetHistory.first().any { it.id == "snap_del_1" })
            assertFalse(cloudRepo.policyNotes.first().any { it.brandId == "vivo" })

            // Sign out resets role, active flag, and cloud session cleanly
            cloudRepo.signOutSupabase().getOrThrow()
            val afterSignOutSession = cloudRepo.cloudSessionState.first()
            val afterSignOutPrefs = cloudRepo.appPreferences.first()
            assertFalse(afterSignOutSession.isSignedIn)
            assertEquals("", afterSignOutSession.shopId)
            assertEquals(UserRole.OWNER, afterSignOutPrefs.activeRole)
            assertTrue(afterSignOutPrefs.activeUserIsActive)
        } finally {
            server.shutdown()
        }
    }

    @Test
    fun widgets_allTenSpecsAndReceiversExistAndWidgetSnapshotRespectsDataRbacAndPrivacyMask() = runTest {
        assertEquals(10, com.example.widget.FirozaWidgetSpec.entries.size)
        com.example.widget.FirozaWidgetSpec.entries.forEach { spec ->
            val clazz = Class.forName(spec.receiverClassName)
            assertTrue(android.appwidget.AppWidgetProvider::class.java.isAssignableFrom(clazz))
        }

        repo.ensureInitialTargets()
        repo.saveTarget(
            BrandTarget(
                brandId = "vivo",
                targetQty = 20,
                achievedQty = 5,
                targetAmount = 500000.0,
                achievedAmount = 125000.0,
                month = "চলতি মাস"
            )
        )
        repo.saveDailySale(
            DailySale(
                id = "w_ds_1",
                brandId = "vivo",
                model = "V40 Lite",
                quantity = 1,
                unitPrice = 32000.0,
                totalAmount = 32000.0,
                costPrice = 27000.0,
                saleDateMillis = System.currentTimeMillis()
            ),
            syncTarget = false
        )
        repo.saveInstallmentSale(
            InstallmentSale(
                id = "w_emi_1",
                brandId = "oppo",
                partnerId = "palm_pay",
                customerName = "Jamal",
                model = "Reno 12",
                saleDateMillis = System.currentTimeMillis() - 86_400_000L * 5,
                cashPrice = 35000.0,
                downPayment = 10000.0,
                expectedSettlementDateMillis = System.currentTimeMillis() - 86_400_000L,
                syncedToTarget = false
            ),
            syncTarget = false
        )
        repo.saveCashBookEntry(
            com.example.data.model.CashBookEntry(
                id = "w_cb_1",
                type = com.example.data.model.CashEntryType.CASH_IN,
                category = "ক্যাশ জমা",
                amount = 18000.0,
                entryDateMillis = System.currentTimeMillis()
            )
        )
        repo.saveReminder(
            com.example.data.model.ReminderItem(
                id = "w_rem_1",
                title = "ব্যাংক কল করুন",
                brandId = "vivo",
                completed = false
            )
        )
        repo.saveClaim(
            Claim(
                id = "w_clm_1",
                brandId = "vivo",
                title = "Vivo Bonus",
                amount = 4500.0,
                status = ClaimStatus.pending,
                dateMillis = System.currentTimeMillis()
            )
        )

        val ownerSnap = com.example.widget.WidgetSnapshotLoader.load(context, repo)
        assertTrue(ownerSnap.canViewProfitLoss)
        assertTrue(ownerSnap.canViewCashBook)
        assertFalse(ownerSnap.maskSensitive)
        assertEquals(32000.0, ownerSnap.todayDailyAmount, 0.01)
        assertEquals(5, ownerSnap.totalAchievedQty)
        assertEquals(20, ownerSnap.totalTargetQty)
        assertEquals(5000.0, ownerSnap.netProfit, 0.01)
        assertEquals(1, ownerSnap.overdueInstallmentCount)
        assertEquals(25000.0, ownerSnap.totalPartnerOutstanding, 0.01)
        assertEquals(18000.0, ownerSnap.cashBookBalance, 0.01)
        assertEquals(1, ownerSnap.pendingClaimsCount)
        assertEquals(1, ownerSnap.openCustomRemindersCount)

        // Enabling privacy mask hides sensitive numbers
        repo.updateAppPreferences { it.copy(widgetMaskSensitive = true) }
        val maskedSnap = com.example.widget.WidgetSnapshotLoader.load(context, repo)
        assertTrue(maskedSnap.maskSensitive)

        // Switching to STAFF denies Profit/Loss and CashBook permissions
        repo.updateAppPreferences {
            it.copy(
                widgetMaskSensitive = false,
                activeRole = UserRole.STAFF,
                activeStaffName = "Staff A"
            )
        }
        val staffSnap = com.example.widget.WidgetSnapshotLoader.load(context, repo)
        assertFalse(staffSnap.canViewProfitLoss)
        assertFalse(staffSnap.canViewCashBook)
        assertFalse(staffSnap.maskSensitive)
    }
}
