package com.example

import com.example.core.utils.CsvExporters
import com.example.core.utils.IdGenerator
import com.example.core.utils.SecurityUtils
import com.example.core.utils.ValidationUtils
import com.example.data.backup.BackupDataDto
import com.example.data.backup.BackupEnvelopeDto
import com.example.data.backup.BackupService
import com.example.data.model.AppLanguage
import com.example.data.model.AppPreferences
import com.example.data.model.AppThemeMode
import com.example.data.model.AuditActionType
import com.example.data.model.AuditLogEntry
import com.example.data.model.BankReconciliationEntry
import com.example.data.model.BrandPolicyNote
import com.example.data.model.BrandTarget
import com.example.data.model.CashBookEntry
import com.example.data.model.CashEntryType
import com.example.data.model.Claim
import com.example.data.model.ClaimStatus
import com.example.data.model.CustomerProfile
import com.example.data.model.DailySale
import com.example.data.model.ImeiConflictFinder
import com.example.data.model.IncentiveRule
import com.example.data.model.IncentiveType
import com.example.data.model.InstallmentSale
import com.example.data.model.MonthlyTargetSnapshot
import com.example.data.model.PolicyCategory
import com.example.data.model.PolicyDocument
import com.example.data.model.ReconciliationStatus
import com.example.data.model.ReminderCategory
import com.example.data.model.ReminderItem
import com.example.data.model.ShopProfile
import com.example.data.model.StaffMember
import com.example.data.model.StockItem
import com.example.data.model.StockStatus
import com.example.data.model.UserRole
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TrackerCoreLogicTest {

    private val testJson = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    @Test
    fun imeiConflictFinder_detectsDuplicateDailyInstallmentAndSoldStock_allowsExcludedOrInStock() {
        val dailySales = listOf(
            DailySale(id = "d1", brandId = "vivo", model = "V40", imei = "356938035643809", quantity = 1, totalAmount = 40000.0)
        )
        val installmentSales = listOf(
            InstallmentSale(
                id = "e1",
                brandId = "oppo",
                partnerId = "palm_pay",
                customerName = "Rahim",
                model = "Reno 12",
                imei = "864521049876541",
                saleDateMillis = 1_700_000_000_000L,
                cashPrice = 35000.0,
                downPayment = 10000.0
            )
        )
        val stockItems = listOf(
            StockItem(id = "s_in", brandId = "samsung", model = "A55", imei = "111111111111118", status = StockStatus.inStock),
            StockItem(id = "s_sold", brandId = "xiaomi", model = "Note 13", imei = "222222222222225", status = StockStatus.sold, soldSaleId = "d99")
        )

        // Duplicate in daily sales blocked for a new sale
        val conflictDaily = ImeiConflictFinder.findForSale("356938035643809", dailySales, installmentSales, stockItems)
        assertNotNull(conflictDaily)
        assertEquals("দৈনিক বিক্রি", conflictDaily!!.sourceLabel)

        // Same daily sale excluded while editing is allowed
        val selfEditDaily = ImeiConflictFinder.findForSale("356938035643809", dailySales, installmentSales, stockItems, excludeSaleId = "d1")
        assertNull(selfEditDaily)

        // Duplicate in installment sales blocked
        val conflictEmi = ImeiConflictFinder.findForSale("864521049876541", dailySales, installmentSales, stockItems)
        assertNotNull(conflictEmi)
        assertTrue(conflictEmi!!.isInstallment)

        // In-stock item CAN be picked for a sale without blocking!
        val sellingInStock = ImeiConflictFinder.findForSale("111111111111118", dailySales, installmentSales, stockItems)
        assertNull(sellingInStock)

        // Already-sold stock item blocked for another sale
        val conflictSoldStock = ImeiConflictFinder.findForSale("222222222222225", dailySales, installmentSales, stockItems)
        assertNotNull(conflictSoldStock)
        assertTrue(conflictSoldStock!!.isStockItem)

        // When adding to stock inventory, ANY existing stock IMEI (even inStock) is blocked unless excluded
        val dupInStockAdd = ImeiConflictFinder.findForStock("111111111111118", stockItems, dailySales, installmentSales)
        assertNotNull(dupInStockAdd)
        val selfEditStock = ImeiConflictFinder.findForStock("111111111111118", stockItems, dailySales, installmentSales, excludeStockId = "s_in")
        assertNull(selfEditStock)
    }

    @Test
    fun incentiveRule_estimatedPayout_multipliesAchievedQtyAndClampsNegative() {
        val rule = IncentiveRule(
            id = "r1",
            brandId = "vivo",
            title = "Retail Bonus",
            type = IncentiveType.retailer,
            amountPerUnit = 350.0
        )
        assertEquals(3500.0, rule.estimatedPayout(10), 0.001)
        assertEquals(0.0, rule.estimatedPayout(0), 0.001)
        assertEquals(0.0, rule.estimatedPayout(-5), 0.001)
    }

    @Test
    fun securityUtils_pinHashingAndAesGcmBackupEncryptionRoundTrip() {
        val salt = SecurityUtils.generateSaltBase64()
        val hash = SecurityUtils.hashPin("4826", salt)
        assertTrue(SecurityUtils.verifyPin("4826", salt, hash))
        assertFalse(SecurityUtils.verifyPin("9999", salt, hash))
        assertFalse(SecurityUtils.verifyPin("", salt, hash))

        val plainPayload = """{"hello":"বাংলা ডেটা","count":42}"""
        val encrypted = SecurityUtils.encryptBackupJson(plainPayload, "secret123")
        assertTrue(SecurityUtils.isEncryptedBackup(encrypted))
        assertFalse(SecurityUtils.isEncryptedBackup(plainPayload))
        assertNotEquals(plainPayload, encrypted)

        val decrypted = SecurityUtils.decryptBackupJson(encrypted, "secret123")
        assertTrue(decrypted.isSuccess)
        assertEquals(plainPayload, decrypted.getOrNull())

        val wrongPass = SecurityUtils.decryptBackupJson(encrypted, "wrongpass")
        assertTrue(wrongPass.isFailure)
    }

    @Test
    fun backupService_v3RoundTrip_checksumTamperDetection_andEncryptedParse() {
        val envelope = BackupService.buildBackupEnvelope(
            targets = listOf(BrandTarget("vivo", targetQty = 20, achievedQty = 8, targetAmount = 500000.0, achievedAmount = 200000.0, month = "জানুয়ারি ২০২৬")),
            incentives = listOf(IncentiveRule("inc1", "vivo", "Per Set Bonus", IncentiveType.retailer, amountPerUnit = 500.0)),
            claims = listOf(Claim("cl1", "vivo", "Jan Claim", amount = 4000.0, status = ClaimStatus.approved, dateMillis = 1_700_000_000_000L)),
            sales = emptyList(),
            policyNotes = listOf(BrandPolicyNote("vivo", "30 units slab")),
            dailySales = listOf(
                DailySale(
                    id = "ds1",
                    brandId = "vivo",
                    model = "Y28",
                    imei = "356938035643809",
                    quantity = 1,
                    unitPrice = 22000.0,
                    totalAmount = 22000.0,
                    syncedToTarget = false
                )
            ),
            monthlyTargets = listOf(
                MonthlyTargetSnapshot(
                    id = "snap1",
                    monthLabel = "ডিসেম্বর ২০২৫",
                    brandId = "vivo",
                    targetQty = 15,
                    achievedQty = 15,
                    targetAmount = 300000.0,
                    achievedAmount = 320000.0,
                    archivedAtMillis = 1_700_000_000_000L
                )
            ),
            stockItems = listOf(
                StockItem(
                    id = "st1",
                    brandId = "vivo",
                    model = "V40 Lite",
                    variant = "8/256GB",
                    imei = "864521049876541",
                    buyPrice = 28500.0,
                    status = StockStatus.inStock
                )
            ),
            shopProfile = ShopProfile(shopName = "Firoza Mobile", ownerName = "Azad", activeMonth = "জানুয়ারি ২০২৬"),
            customers = listOf(CustomerProfile("cu1", "Jamal", "01711000000", "Mirpur", "123456")),
            staffMembers = listOf(StaffMember(id = "sf1", name = "Rafiq", phone = "01811000000", role = UserRole.MANAGER, branchOrShop = "Main", assignedBrandId = "vivo")),
            policyDocuments = listOf(PolicyDocument("pd1", "vivo", "Slab Policy", PolicyCategory.TARGET_SLAB, "Q1", "Sell 20+", pinned = true)),
            bankReconciliations = listOf(BankReconciliationEntry("br1", "EMI_RECEIPT", "r1", "PalmPay", "TXN99", 20000.0, 19800.0, ReconciliationStatus.DISCREPANCY)),
            reminders = listOf(ReminderItem("rm1", "Follow up", "Call PalmPay", ReminderCategory.EMI_SETTLEMENT, 1_700_000_000_000L, "vivo")),
            auditLogs = listOf(AuditLogEntry("au1", AuditActionType.CREATE, "DailySale", "ds1", "Added sale", "Azad", "OWNER")),
            cashBookEntries = listOf(CashBookEntry("cb1", CashEntryType.CASH_OUT, "Rent", 15000.0, "নগদ", "Landlord")),
            appPreferences = AppPreferences(AppThemeMode.DARK, AppLanguage.EN, autoLockOnBackground = false, activeStaffName = "Rafiq", activeRole = UserRole.MANAGER),
            appVersion = "1.5.0"
        )

        assertEquals(BackupService.BACKUP_FORMAT_VERSION, envelope.backupFormatVersion)
        assertFalse(envelope.checksum.isNullOrBlank())

        val jsonText = testJson.encodeToString(envelope)
        val parsed = BackupService.parseBackupText(jsonText).getOrThrow()
        assertFalse(parsed.wasEncrypted)
        assertEquals(1, parsed.stockItems.size)
        assertEquals("V40 Lite", parsed.stockItems.first().model)
        assertEquals(1, parsed.monthlyTargets.size)
        assertEquals("ডিসেম্বর ২০২৫", parsed.monthlyTargets.first().monthLabel)
        assertEquals("Firoza Mobile", parsed.shopProfile?.shopName)
        assertFalse(parsed.dailySales.first().syncedToTarget)
        assertEquals("Jamal", parsed.customers.first().name)
        assertEquals(UserRole.MANAGER, parsed.staffMembers.first().role)
        assertTrue(parsed.policyDocuments.first().pinned)
        assertEquals(-200.0, parsed.bankReconciliations.first().differenceAmount, 0.01)
        assertEquals(ReminderCategory.EMI_SETTLEMENT, parsed.reminders.first().category)
        assertEquals(AuditActionType.CREATE, parsed.auditLogs.first().actionType)
        assertEquals(15000.0, parsed.cashBookEntries.first().amount, 0.01)
        assertEquals(AppThemeMode.DARK, parsed.appPreferences?.themeMode)
        assertEquals(AppLanguage.EN, parsed.appPreferences?.language)

        // Encrypted round-trip
        val encrypted = SecurityUtils.encryptBackupJson(jsonText, "pass999")
        val missingPass = BackupService.parseBackupText(encrypted, password = null)
        assertTrue(missingPass.isFailure)
        val decryptedParsed = BackupService.parseBackupText(encrypted, password = "pass999").getOrThrow()
        assertTrue(decryptedParsed.wasEncrypted)
        assertEquals("864521049876541", decryptedParsed.stockItems.first().imei)

        // Checksum tamper rejection
        val tamperedEnvelope = envelope.copy(
            data = envelope.data!!.copy(
                claims = listOf(Claim("cl1", "vivo", "Jan Claim", amount = 999999.0, status = ClaimStatus.paid, dateMillis = 1_700_000_000_000L).let {
                    com.example.data.backup.ClaimDto(it.id, it.brandId, it.title, it.amount, it.status.name, "2025-01-01")
                })
            )
        )
        val tamperedResult = BackupService.parseBackupText(testJson.encodeToString(tamperedEnvelope))
        assertTrue(tamperedResult.isFailure)

        // Backward-compatible v1 JSON (no checksum, no Wave B collections)
        val v1Envelope = BackupEnvelopeDto(
            app = BackupService.APP_ID,
            backupFormatVersion = 1,
            appVersion = "1.0.0",
            checksum = null,
            data = BackupDataDto(
                targets = emptyList(),
                incentives = emptyList(),
                claims = emptyList(),
                installmentSales = emptyList()
            )
        )
        val v1Parsed = BackupService.parseBackupText(testJson.encodeToString(v1Envelope))
        assertTrue(v1Parsed.isSuccess)
        assertTrue(v1Parsed.getOrThrow().customers.isEmpty())
        assertTrue(v1Parsed.getOrThrow().cashBookEntries.isEmpty())
    }

    @Test
    fun idGenerator_and_validationUtils_behaveCorrectly() {
        val ids = (1..20).map { IdGenerator.newId("sale") }.toSet()
        assertEquals(20, ids.size)
        assertTrue(ids.all { it.startsWith("sale_") && it.length > 20 })

        assertTrue(ValidationUtils.isValidBdPhoneOrBlank(""))
        assertTrue(ValidationUtils.isValidBdPhoneOrBlank("01712345678"))
        assertTrue(ValidationUtils.isValidBdPhoneOrBlank("+8801712345678"))
        assertFalse(ValidationUtils.isValidBdPhoneOrBlank("abc"))
        assertFalse(ValidationUtils.isValidBdPhoneOrBlank("123"))

        assertEquals(0.0, ValidationUtils.parseNonNegativeDouble("0")!!, 0.001)
        assertNull(ValidationUtils.parseNonNegativeDouble("-10"))
        assertNull(ValidationUtils.parsePositiveDouble("0"))
        assertEquals(250.5, ValidationUtils.parsePositiveDouble("250.5")!!, 0.001)
    }

    @Test
    fun csvExporters_waveBFormatsProduceExpectedHeadersAndRows() {
        val cashCsv = CsvExporters.cashBookCsv(
            entries = listOf(CashBookEntry("cb1", CashEntryType.CASH_OUT, "Rent", 12000.0, "নগদ", "Owner")),
            dailySales = listOf(DailySale("ds1", "vivo", "Y28", quantity = 1, unitPrice = 22000.0, totalAmount = 22000.0)),
            installmentSales = emptyList(),
            includeSalesAuto = true
        )
        assertTrue(cashCsv.startsWith("Date,Source,Type,Category,Amount,Method,Party/Ref,Note"))
        assertTrue(cashCsv.contains("Manual,OUT,\"Rent\",12000"))
        assertTrue(cashCsv.contains("DailySale,IN,Handset Sale,22000"))

        val auditCsv = CsvExporters.auditLogCsv(
            listOf(AuditLogEntry("a1", AuditActionType.STATUS, "Claim", "c1", "Marked paid", "Azad", "OWNER"))
        )
        assertTrue(auditCsv.contains("STATUS,\"Claim\",\"c1\",\"Azad\",\"OWNER\",\"Marked paid\""))

        val custCsv = CsvExporters.customersCsv(
            profiles = listOf(CustomerProfile("cu1", "Karim", "01711111111", "Dhaka")),
            dailySales = listOf(DailySale("d1", "vivo", "V40", customerName = "Karim", customerPhone = "01711111111", totalAmount = 40000.0)),
            installmentSales = emptyList()
        )
        assertTrue(custCsv.contains("\"Karim\",\"01711111111\",\"Dhaka\""))
        assertTrue(custCsv.contains("40000"))

        val recCsv = CsvExporters.reconciliationCsv(
            listOf(BankReconciliationEntry("br1", "CLAIM", "c1", "Vivo", "REF1", 5000.0, 4800.0, ReconciliationStatus.DISCREPANCY))
        )
        assertTrue(recCsv.contains("DISCREPANCY"))
        assertTrue(recCsv.contains("-200"))
    }

    @Test
    fun imeiFormatAndBatchConflicts_detectFormatErrorsIntraBatchDuplicatesAndDbConflicts() {
        // Valid 15-digit Luhn IMEIs
        assertNull(ImeiConflictFinder.validateImeiFormat("356938035643809", requireNonBlank = true))
        assertNull(ImeiConflictFinder.validateImeiFormat("358910094218730", requireNonBlank = true))
        assertNull(ImeiConflictFinder.validateImeiFormat("861234050001232", requireNonBlank = true))

        // Invalid lengths, dummy digits, bad Luhn
        assertNotNull(ImeiConflictFinder.validateImeiFormat("", requireNonBlank = true))
        assertNull(ImeiConflictFinder.validateImeiFormat("", requireNonBlank = false))
        assertNotNull(ImeiConflictFinder.validateImeiFormat("12345", requireNonBlank = true))
        assertNotNull(ImeiConflictFinder.validateImeiFormat("111111111111118", requireNonBlank = true))
        assertNotNull(ImeiConflictFinder.validateImeiFormat("356938035643800", requireNonBlank = true))

        val stockItems = listOf(
            StockItem(id = "st_in", brandId = "vivo", model = "V40", imei = "356938035643809", status = StockStatus.inStock),
            StockItem(id = "st_sold", brandId = "oppo", model = "Reno 12", imei = "864521049876543", status = StockStatus.sold, soldSaleId = "ds_old")
        )
        val dailySales = listOf(
            DailySale(id = "ds_old", brandId = "oppo", model = "Reno 12", imei = "864521049876543", quantity = 1, totalAmount = 34000.0)
        )

        // Stock batch: catches intra-batch duplicate + DB existing stock
        val stockConflicts = ImeiConflictFinder.findStockBatchConflicts(
            draftImeis = listOf("358910094218730", "358910094218730", "356938035643809", "861234050001232"),
            stockItems = stockItems,
            dailySales = dailySales,
            installmentSales = emptyList()
        )
        assertTrue(stockConflicts.containsKey("358910094218730"))
        assertTrue(stockConflicts.containsKey("356938035643809"))
        assertFalse(stockConflicts.containsKey("861234050001232"))

        // Sale batch: allows in-stock IMEI, blocks sold/daily-sale IMEI & intra-batch duplicate
        val saleConflicts = ImeiConflictFinder.findSaleBatchConflicts(
            draftImeis = listOf("356938035643809", "864521049876543", "861234050001232", "861234050001232"),
            dailySales = dailySales,
            installmentSales = emptyList(),
            stockItems = stockItems
        )
        assertFalse(saleConflicts.containsKey("356938035643809"))
        assertTrue(saleConflicts.containsKey("864521049876543"))
        assertTrue(saleConflicts.containsKey("861234050001232"))
    }

    @Test
    fun barcodeValidator_supportsBatchQueueDeduplicationAndStockSaleContexts() {
        val inStock = StockItem(
            id = "st_vivo",
            brandId = "vivo",
            model = "V40 Lite",
            imei = "356938035643809",
            buyPrice = 27000.0,
            status = StockStatus.inStock
        )

        // Already in batch queue -> WARNING & alreadyInQueue = true
        val queuedResult = com.example.core.scanner.BarcodeValidator.validate(
            rawValue = "358910094218730",
            mode = com.example.core.scanner.ScannerMode.IMEI_ONLY,
            stockItems = listOf(inStock),
            queuedCodes = setOf("358910094218730"),
            scannerContext = com.example.core.scanner.ScannerContext.FOR_STOCK
        )
        assertEquals(com.example.core.scanner.ScanSignalStatus.WARNING, queuedResult.signal)
        assertTrue(queuedResult.alreadyInQueue)

        // FOR_STOCK context flags existing in-stock IMEI as WARNING
        val stockDupResult = com.example.core.scanner.BarcodeValidator.validate(
            rawValue = "356938035643809",
            mode = com.example.core.scanner.ScannerMode.IMEI_ONLY,
            stockItems = listOf(inStock),
            scannerContext = com.example.core.scanner.ScannerContext.FOR_STOCK
        )
        assertEquals(com.example.core.scanner.ScanSignalStatus.WARNING, stockDupResult.signal)

        // FOR_SALE context resolves in-stock IMEI as VALID and attaches matchedInStockItem
        val saleStockMatch = com.example.core.scanner.BarcodeValidator.validate(
            rawValue = "356938035643809",
            mode = com.example.core.scanner.ScannerMode.IMEI_ONLY,
            stockItems = listOf(inStock),
            scannerContext = com.example.core.scanner.ScannerContext.FOR_SALE
        )
        assertEquals(com.example.core.scanner.ScanSignalStatus.VALID, saleStockMatch.signal)
        assertNotNull(saleStockMatch.matchedInStockItem)
        assertEquals("st_vivo", saleStockMatch.matchedInStockItem!!.id)
    }

    @Test
    fun roleAccessControl_resolvesDefaultsOverridesAndInactiveUsers() {
        val ownerPerms = com.example.core.security.RoleAccessControl.resolvePermissions(UserRole.OWNER)
        assertEquals(com.example.core.security.AppPermission.entries.size, ownerPerms.size)

        val staffDefaults = com.example.core.security.RoleAccessControl.resolvePermissions(UserRole.STAFF)
        assertTrue(com.example.core.security.AppPermission.MANAGE_SALES in staffDefaults)
        assertTrue(com.example.core.security.AppPermission.USE_SCANNER in staffDefaults)
        assertFalse(com.example.core.security.AppPermission.VIEW_PROFIT_LOSS in staffDefaults)
        assertFalse(com.example.core.security.AppPermission.ADMIN_DASHBOARD in staffDefaults)
        assertFalse(com.example.core.security.AppPermission.MANAGE_STAFF_ROLES in staffDefaults)

        val overrides = mapOf(
            com.example.core.security.AppPermission.VIEW_PROFIT_LOSS.key to true,
            com.example.core.security.AppPermission.MANAGE_STOCK.key to false
        )
        val encoded = com.example.core.security.RoleAccessControl.encodeOverridesJson(overrides)
        val decoded = com.example.core.security.RoleAccessControl.decodeOverridesJson(encoded)
        assertEquals(overrides, decoded)

        val staffOverridden = com.example.core.security.RoleAccessControl.resolvePermissions(
            role = UserRole.STAFF,
            overrides = decoded,
            isActive = true
        )
        assertTrue(com.example.core.security.AppPermission.VIEW_PROFIT_LOSS in staffOverridden)
        assertFalse(com.example.core.security.AppPermission.MANAGE_STOCK in staffOverridden)

        val inactivePerms = com.example.core.security.RoleAccessControl.resolvePermissions(
            role = UserRole.MANAGER,
            overrides = mapOf(com.example.core.security.AppPermission.ADMIN_DASHBOARD.key to true),
            isActive = false
        )
        assertTrue(inactivePerms.isEmpty())
    }

    @Test
    fun supabaseDtoMappers_roundTripCoreAndCloudModels() {
        val shopId = "shop_abc"
        val userId = "user_1"
        with(com.example.data.remote.SupabaseDtoMappers) {
            val sale = DailySale(
                id = "ds_cloud_1",
                brandId = "vivo",
                model = "Vivo V40",
                imei = "356938035643809",
                quantity = 1,
                unitPrice = 38000.0,
                totalAmount = 38000.0,
                costPrice = 32000.0,
                syncedToTarget = true
            )
            val mappedSale = remoteToDailySale(sale.toRemoteJson(shopId, userId))!!
            assertEquals(sale.id, mappedSale.id)
            assertEquals(sale.imei, mappedSale.imei)
            assertEquals(32000.0, mappedSale.costPrice, 0.01)
            assertTrue(mappedSale.syncedToTarget)

            val receipt = com.example.data.model.SettlementReceipt(
                id = "rc_cloud_1",
                amount = 10000.0,
                dateMillis = 1_700_000_010_000L,
                bankReference = "BK99"
            )
            val emi = InstallmentSale(
                id = "emi_cloud_1",
                brandId = "oppo",
                partnerId = "palm_pay",
                customerName = "Karim",
                model = "Reno 12",
                imei = "358910094218730",
                saleDateMillis = 1_700_000_000_000L,
                cashPrice = 34000.0,
                emiPrice = 36000.0,
                downPayment = 10000.0,
                receipts = listOf(receipt)
            )
            val mappedReceipt = remoteToReceiptPair(receipt.toRemoteJson(shopId, emi.id, userId))!!.second
            val mappedEmi = remoteToInstallmentSale(
                emi.toRemoteJson(shopId, userId),
                mapOf(emi.id to listOf(mappedReceipt))
            )!!
            assertEquals("Karim", mappedEmi.customerName)
            assertEquals(1, mappedEmi.receipts.size)
            assertEquals("BK99", mappedEmi.receipts.first().bankReference)

            val stock = StockItem(
                id = "stk_cloud_1",
                brandId = "samsung",
                model = "A55",
                imei = "861234050001232",
                buyPrice = 41000.0,
                status = StockStatus.sold,
                soldSaleId = "ds_cloud_1"
            )
            val mappedStock = remoteToStockItem(stock.toRemoteJson(shopId, userId))!!
            assertEquals(StockStatus.sold, mappedStock.status)
            assertEquals("ds_cloud_1", mappedStock.soldSaleId)

            val staff = StaffMember(
                id = "st_cloud_1",
                name = "Kamal",
                phone = "01711223344",
                email = "kamal@shop.com",
                role = UserRole.STAFF,
                branchOrShop = "Main",
                assignedBrandId = "vivo",
                active = true,
                permissionsOverride = mapOf("VIEW_PROFIT_LOSS" to true),
                deviceTag = "Pixel-8"
            )
            val mappedStaff = remoteToStaffMember(staff.toRemoteJson(shopId, userId))!!
            assertEquals("kamal@shop.com", mappedStaff.email)
            assertEquals("Pixel-8", mappedStaff.deviceTag)
            assertEquals(true, mappedStaff.permissionsOverride["VIEW_PROFIT_LOSS"])

            val target = BrandTarget("vivo", targetQty = 20, achievedQty = 9, targetAmount = 500000.0, achievedAmount = 225000.0, month = "মার্চ ২০২৬")
            val mappedTarget = remoteToBrandTarget(target.toRemoteJson(shopId, userId))!!
            assertEquals("vivo", mappedTarget.brandId)
            assertEquals(9, mappedTarget.achievedQty)
        }
    }

    @Test
    fun roleAccessControl_managerExcludesAdminAndStaffRoles_andOwnerHasAll() {
        val managerDefaults = com.example.core.security.RoleAccessControl.defaultPermissionsFor(UserRole.MANAGER)
        assertFalse(com.example.core.security.AppPermission.ADMIN_DASHBOARD in managerDefaults)
        assertFalse(com.example.core.security.AppPermission.MANAGE_STAFF_ROLES in managerDefaults)
        assertTrue(com.example.core.security.AppPermission.VIEW_PROFIT_LOSS in managerDefaults)
        assertTrue(com.example.core.security.AppPermission.MANAGE_SALES in managerDefaults)

        val staffDefaults = com.example.core.security.RoleAccessControl.defaultPermissionsFor(UserRole.STAFF)
        assertFalse(com.example.core.security.AppPermission.VIEW_PROFIT_LOSS in staffDefaults)
        assertFalse(com.example.core.security.AppPermission.MANAGE_BACKUP_SYNC in staffDefaults)
        assertFalse(com.example.core.security.AppPermission.VIEW_AUDIT_LOG in staffDefaults)

        val ownerDefaults = com.example.core.security.RoleAccessControl.defaultPermissionsFor(UserRole.OWNER)
        assertEquals(com.example.core.security.AppPermission.entries.toSet(), ownerDefaults)
    }
}

