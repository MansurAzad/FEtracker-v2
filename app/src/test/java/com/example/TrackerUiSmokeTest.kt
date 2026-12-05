package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import com.example.core.security.AppPermission
import com.example.data.model.AppLanguage
import com.example.data.model.AppPreferences
import com.example.data.model.AppThemeMode
import com.example.data.model.AuditActionType
import com.example.data.model.AuditLogEntry
import com.example.data.model.BrandTarget
import com.example.data.model.CashBookEntry
import com.example.data.model.CashEntryType
import com.example.data.model.Claim
import com.example.data.model.ClaimStatus
import com.example.data.model.CloudSessionState
import com.example.data.model.CloudSyncStatus
import com.example.data.model.DailySale
import com.example.data.model.IncentiveRule
import com.example.data.model.IncentiveType
import com.example.data.model.InstallmentSale
import com.example.data.model.MonthlyTargetSnapshot
import com.example.data.model.PinLockState
import com.example.data.model.SettlementReceipt
import com.example.data.model.ShopProfile
import com.example.data.model.StaffMember
import com.example.data.model.StockItem
import com.example.data.model.StockStatus
import com.example.data.model.UserRole
import com.example.data.repository.TrackerRepository
import com.example.ui.screens.AdminDashboardScreen
import com.example.ui.screens.AuditLogScreen
import com.example.ui.screens.BulkStockAddScreen
import com.example.ui.screens.CashBookScreen
import com.example.ui.screens.ClaimsScreen
import com.example.ui.screens.CloudSyncRolesScreen
import com.example.ui.screens.CustomersScreen
import com.example.ui.screens.HomeWidgetsScreen
import com.example.ui.screens.IncentivesScreen
import com.example.ui.screens.InstallmentDetailScreen
import com.example.ui.screens.MultiProductSaleScreen
import com.example.ui.screens.PinLockScreen
import com.example.ui.screens.PinScreenMode
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.StockInventoryScreen
import com.example.ui.screens.TargetsScreen
import com.example.ui.screens.UserDashboardScreen
import com.example.ui.theme.FirozaTheme
import com.example.ui.viewmodel.TrackerUiState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-xxhdpi")
class TrackerUiSmokeTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun pinLockScreen_enteringDigitsAndSubmittingInvokesVerifyPin() {
        var verifiedPin: String? = null
        composeTestRule.setContent {
            FirozaTheme {
                PinLockScreen(
                    mode = PinScreenMode.UNLOCK,
                    shopName = "Firoza Enterprise",
                    pinLockState = PinLockState(enabled = true),
                    onVerifyPin = { pin, onResult ->
                        verifiedPin = pin
                        onResult(TrackerRepository.PinVerifyResult.Success)
                    }
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("pin_key_1").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("pin_key_2").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("pin_key_3").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("pin_key_4").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("pin_submit_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        assertEquals("1234", verifiedPin)
    }

    @Test
    fun pinLockSetupScreen_whenEnabled_requiresCurrentPinVerificationBeforeNewPin() {
        var checkedExistingPin: String? = null
        composeTestRule.setContent {
            FirozaTheme {
                PinLockScreen(
                    mode = PinScreenMode.SETUP,
                    shopName = "Firoza Enterprise",
                    pinLockState = PinLockState(enabled = true),
                    onVerifyPin = { pin, onResult ->
                        checkedExistingPin = pin
                        onResult(TrackerRepository.PinVerifyResult.Success)
                    }
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("বর্তমান পিন যাচাই করুন").assertIsDisplayed()
        composeTestRule.onNodeWithTag("pin_key_1").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("pin_key_2").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("pin_key_3").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("pin_key_4").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("pin_submit_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        assertEquals("1234", checkedExistingPin)
        composeTestRule.onNodeWithText("৪–৬ সংখ্যার নতুন পিন দিন").assertIsDisplayed()
        composeTestRule.onNodeWithTag("pin_disable_button").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun stockInventoryScreen_displaysStockAndShowsDuplicateImeiWarningBanner() {
        val state = TrackerUiState(
            stockItems = listOf(
                StockItem(
                    id = "st_1",
                    brandId = "vivo",
                    model = "V40 Lite",
                    variant = "8/256GB",
                    imei = "356938035643809",
                    buyPrice = 29000.0,
                    status = StockStatus.inStock
                )
            ),
            isLoading = false
        )

        composeTestRule.setContent {
            FirozaTheme {
                StockInventoryScreen(
                    state = state,
                    onBack = {},
                    onSaveStock = {},
                    onDeleteStock = {},
                    onSellCash = {},
                    onSellInstallment = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("V40 Lite (8/256GB)").assertIsDisplayed()
        composeTestRule.onNodeWithTag("add_stock_fab").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("stock_imei_input").performScrollTo().performTextInput("356938035643809")
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("stock_imei_conflict_banner").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun targetsScreen_switchingToHistoryTabShowsArchivedMonthSnapshots() {
        val state = TrackerUiState(
            targets = listOf(BrandTarget("vivo", targetQty = 10, achievedQty = 3, month = "ফেব্রুয়ারি ২০২৬")),
            monthlyTargetHistory = listOf(
                MonthlyTargetSnapshot(
                    id = "snap_jan",
                    monthLabel = "জানুয়ারি ২০২৬",
                    brandId = "vivo",
                    targetQty = 20,
                    achievedQty = 18,
                    targetAmount = 500000.0,
                    achievedAmount = 460000.0,
                    archivedAtMillis = 1_700_000_000_000L
                )
            ),
            shopProfile = ShopProfile(activeMonth = "ফেব্রুয়ারি ২০২৬"),
            isLoading = false
        )

        composeTestRule.setContent {
            FirozaTheme {
                TargetsScreen(
                    state = state,
                    onEditTarget = {},
                    onQuickIncrement = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("targets_tab_history").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onAllNodesWithText("জানুয়ারি ২০২৬").onFirst().assertIsDisplayed()
        composeTestRule.onNodeWithText("অর্জন: 18 / টার্গেট: 20 পিস").assertIsDisplayed()
    }

    @Test
    fun incentivesScreen_displaysAutoCalculatedIncentiveTotalFromRules() {
        val state = TrackerUiState(
            targets = listOf(BrandTarget("vivo", targetQty = 15, achievedQty = 6, month = "চলতি মাস")),
            incentives = listOf(
                IncentiveRule(
                    id = "inc_1",
                    brandId = "vivo",
                    title = "Vivo Retail Bonus",
                    type = IncentiveType.retailer,
                    amountPerUnit = 400.0
                )
            ),
            isLoading = false
        )

        composeTestRule.setContent {
            FirozaTheme {
                IncentivesScreen(
                    state = state,
                    onBack = {},
                    onOpenCalculator = {},
                    onAddIncentive = {},
                    onEditIncentive = {},
                    onDeleteIncentive = {},
                    onCreateClaimFromRule = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("incentives_auto_summary_card").assertIsDisplayed()
        composeTestRule.onNodeWithText("Vivo Retail Bonus").assertIsDisplayed()
    }

    @Test
    fun claimsScreen_clickingStatusChipUpdatesStatus() {
        var changedTo: Pair<String, ClaimStatus>? = null
        val state = TrackerUiState(
            claims = listOf(
                Claim(
                    id = "c_1",
                    brandId = "oppo",
                    title = "Oppo Monthly Claim",
                    amount = 8500.0,
                    status = ClaimStatus.pending,
                    dateMillis = 1_700_000_000_000L
                )
            ),
            isLoading = false
        )

        composeTestRule.setContent {
            FirozaTheme {
                ClaimsScreen(
                    state = state,
                    onBack = {},
                    onAddClaim = {},
                    onEditClaim = {},
                    onChangeStatus = { id, status -> changedTo = id to status },
                    onDeleteClaim = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("claim_status_c_1_paid").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        assertEquals("c_1" to ClaimStatus.paid, changedTo)
    }

    @Test
    fun installmentDetailScreen_receiptDeleteRequiresConfirmationDialog() {
        var deletedReceipt: Pair<String, String>? = null
        val sale = InstallmentSale(
            id = "emi_det_1",
            brandId = "vivo",
            partnerId = "palm_pay",
            customerName = "Imran",
            model = "V40",
            saleDateMillis = 1_700_000_000_000L,
            cashPrice = 30000.0,
            downPayment = 10000.0,
            receipts = listOf(
                SettlementReceipt(id = "rec_1", amount = 5000.0, dateMillis = 1_700_100_000_000L, bankReference = "REF12")
            )
        )
        val state = TrackerUiState(installmentSales = listOf(sale), isLoading = false)

        composeTestRule.setContent {
            FirozaTheme {
                InstallmentDetailScreen(
                    saleId = "emi_det_1",
                    state = state,
                    onBack = {},
                    onEditSale = {},
                    onDeleteSale = {},
                    onRecordReceipt = {},
                    onDeleteReceipt = { sId, rId -> deletedReceipt = sId to rId },
                    onOpenPartners = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("delete_receipt_button_rec_1").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        // Must NOT delete immediately before confirmation
        assertNull(deletedReceipt)
        composeTestRule.onNodeWithTag("confirm_delete_receipt_button").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()

        assertEquals("emi_det_1" to "rec_1", deletedReceipt)
    }

    private fun sampleRichState(): TrackerUiState = TrackerUiState(
        dailySales = listOf(
            DailySale("ds_1", "vivo", "Y28", customerName = "Rashed", customerPhone = "01712345678", totalAmount = 22000.0)
        ),
        cashBookEntries = listOf(
            CashBookEntry("cb_1", CashEntryType.CASH_OUT, "দোকান ভাড়া", 10000.0)
        ),
        auditLogs = listOf(
            AuditLogEntry("au_1", AuditActionType.CREATE, "DailySale", "ds_1", "বিক্রি: Y28", "মালিক", "OWNER")
        ),
        appPrefs = AppPreferences(themeMode = AppThemeMode.LIGHT, language = AppLanguage.BN),
        isLoading = false
    )

    @Test
    fun cashBookScreen_displaysManualCashEntry() {
        composeTestRule.setContent {
            FirozaTheme {
                CashBookScreen(
                    state = sampleRichState(),
                    onBack = {},
                    onSaveEntry = {},
                    onDeleteEntry = {},
                    onExportCsv = {},
                    onShowMessage = {}
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("cashbook_row_cb_1").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun customersScreen_aggregatesAndDisplaysCustomer() {
        composeTestRule.setContent {
            FirozaTheme {
                CustomersScreen(
                    state = sampleRichState(),
                    onBack = {},
                    onSaveCustomer = {},
                    onDeleteCustomer = {},
                    onExportCsv = {},
                    onShowMessage = {}
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Rashed").assertIsDisplayed()
    }

    @Test
    fun auditLogScreen_displaysRecordedAuditEntry() {
        composeTestRule.setContent {
            FirozaTheme {
                AuditLogScreen(
                    state = sampleRichState(),
                    onBack = {},
                    onClearLogs = {},
                    onExportCsv = {},
                    onShowMessage = {}
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("audit_log_card_au_1").assertIsDisplayed()
    }

    @Test
    fun settingsScreen_themeAndLanguageChipsInvokeCallbacks() {
        var selectedTheme: AppThemeMode? = null
        var selectedLang: AppLanguage? = null
        composeTestRule.setContent {
            FirozaTheme {
                SettingsScreen(
                    state = sampleRichState(),
                    onBack = {},
                    onBackupJson = {},
                    onBackupDatabase = {},
                    onExportCsv = {},
                    onPickRestoreUri = { _, _ -> },
                    onConfirmRestore = { _, _ -> },
                    onThemeModeChange = { selectedTheme = it },
                    onLanguageChange = { selectedLang = it },
                    onClearAllData = {},
                    onShowMessage = {}
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("theme_mode_dark").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("language_en").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        assertEquals(AppThemeMode.DARK, selectedTheme)
        assertEquals(AppLanguage.EN, selectedLang)
    }

    @Test
    fun bulkStockAddScreen_queuesMultipleImeisAndSavesValidBatch() {
        var savedItems: List<StockItem>? = null
        val state = TrackerUiState(isLoading = false)

        composeTestRule.setContent {
            FirozaTheme {
                BulkStockAddScreen(
                    state = state,
                    initialImeis = listOf("356938035643809", "358910094218730"),
                    onBack = {},
                    onSaveStockBatch = { savedItems = it }
                )
            }
        }
        composeTestRule.waitForIdle()

        // Both initial IMEIs should appear in the batch list
        composeTestRule.onNodeWithTag("bulk_stock_list").performScrollToNode(hasTestTag("bulk_stock_row_0"))
        composeTestRule.onNodeWithTag("bulk_stock_row_0").assertIsDisplayed()
        composeTestRule.onNodeWithTag("bulk_stock_list").performScrollToNode(hasTestTag("bulk_stock_row_1"))
        composeTestRule.onNodeWithTag("bulk_stock_row_1").assertIsDisplayed()

        // Saving without model must block and NOT invoke callback
        composeTestRule.onNodeWithTag("bulk_stock_save_all_button").performClick()
        composeTestRule.waitForIdle()
        assertNull(savedItems)

        // Scroll back to header inputs, enter model & buy price, apply to all rows, then save all
        composeTestRule.onNodeWithTag("bulk_stock_list").performScrollToNode(hasTestTag("bulk_stock_model_input"))
        composeTestRule.onNodeWithTag("bulk_stock_model_input").performScrollTo().performTextInput("Vivo V40 Lite")
        composeTestRule.onNodeWithTag("bulk_stock_list").performScrollToNode(hasTestTag("bulk_stock_buy_price_input"))
        composeTestRule.onNodeWithTag("bulk_stock_buy_price_input").performScrollTo().performTextInput("28000")
        composeTestRule.onNodeWithTag("bulk_stock_list").performScrollToNode(hasTestTag("bulk_stock_apply_model_button"))
        composeTestRule.onNodeWithTag("bulk_stock_apply_model_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("bulk_stock_save_all_button").performClick()
        composeTestRule.waitForIdle()

        assertEquals(2, savedItems?.size)
        assertEquals("Vivo V40 Lite", savedItems?.first()?.model)
        assertEquals(28000.0, savedItems?.first()?.buyPrice ?: 0.0, 0.01)
    }

    @Test
    fun multiProductSaleScreen_autoMatchesInStockImeisAndChecksOutBatch() {
        var checkedOutSales: List<DailySale>? = null
        var checkedOutHints: Map<String, String>? = null
        val state = TrackerUiState(
            stockItems = listOf(
                StockItem(
                    id = "st_vivo_1",
                    brandId = "vivo",
                    model = "V40 Lite",
                    imei = "356938035643809",
                    buyPrice = 28000.0,
                    status = StockStatus.inStock
                ),
                StockItem(
                    id = "st_oppo_1",
                    brandId = "oppo",
                    model = "Reno 12",
                    imei = "358910094218730",
                    buyPrice = 31000.0,
                    status = StockStatus.inStock
                )
            ),
            isLoading = false
        )

        composeTestRule.setContent {
            FirozaTheme {
                MultiProductSaleScreen(
                    state = state,
                    initialImeis = listOf("356938035643809", "358910094218730"),
                    onBack = {},
                    onCheckoutBatch = { sales, _, hints, onDone ->
                        checkedOutSales = sales
                        checkedOutHints = hints
                        onDone(Result.success(sales))
                    }
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("multi_sale_line_0").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("multi_sale_line_1").performScrollTo().assertIsDisplayed()

        // Checkout before unit prices fails validation
        composeTestRule.onNodeWithTag("multi_sale_checkout_button").performClick()
        composeTestRule.waitForIdle()
        assertNull(checkedOutSales)

        // Enter prices for both lines and checkout
        composeTestRule.onNodeWithTag("multi_sale_price_0").performScrollTo().performTextInput("32500")
        composeTestRule.onNodeWithTag("multi_sale_price_1").performScrollTo().performTextInput("36000")
        composeTestRule.onNodeWithTag("multi_sale_checkout_button").performClick()
        composeTestRule.waitForIdle()

        assertEquals(2, checkedOutSales?.size)
        assertEquals(2, checkedOutHints?.size)
        assertEquals("V40 Lite", checkedOutSales?.get(0)?.model)
        assertEquals("Reno 12", checkedOutSales?.get(1)?.model)
    }

    @Test
    fun adminDashboardScreen_ownerCanEditStaffRoleAndPermissionRuleOverrides() {
        var savedStaff: StaffMember? = null
        val staffMember = StaffMember(
            id = "staff_1",
            name = "Rafiq",
            phone = "01712345678",
            role = UserRole.STAFF,
            branchOrShop = "Main",
            active = true
        )
        val state = TrackerUiState(
            staffMembers = listOf(staffMember),
            appPrefs = AppPreferences(activeStaffName = "মালিক", activeRole = UserRole.OWNER),
            cloudSession = CloudSessionState(
                isConfigured = true,
                isSignedIn = true,
                shopId = "shop_1",
                shopName = "Firoza Telecom",
                shopJoinCode = "FZ1234",
                role = UserRole.OWNER,
                syncStatus = CloudSyncStatus.SYNCED
            ),
            isLoading = false
        )

        composeTestRule.setContent {
            FirozaTheme {
                AdminDashboardScreen(
                    state = state,
                    onBack = {},
                    onSyncNow = {},
                    onPushAllToCloud = {},
                    onOpenCloudSyncSetup = {},
                    onOpenStaffShop = {},
                    onOpenProfitLoss = {},
                    onOpenAuditLog = {},
                    onOpenAnalytics = {},
                    onOpenBackupManager = {},
                    onOpenUserDashboard = {},
                    onSaveLocalStaffAccess = { savedStaff = it },
                    onUpdateCloudMemberAccess = { _, _, _, _, _, _ -> },
                    onShowMessage = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("admin_dashboard_list")
            .performScrollToNode(hasTestTag("admin_edit_member_staff_1"))
        composeTestRule.onNodeWithTag("admin_edit_member_staff_1").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("rule_perm_switch_${AppPermission.VIEW_PROFIT_LOSS.key}")
            .performScrollTo()
            .performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("rule_save_button").performClick()
        composeTestRule.waitForIdle()

        assertEquals(true, savedStaff?.permissionsOverride?.get(AppPermission.VIEW_PROFIT_LOSS.key))
    }

    @Test
    fun adminDashboardScreen_deniesAccessForNonAdminStaffRole() {
        var switchedToUser = false
        val state = TrackerUiState(
            appPrefs = AppPreferences(activeStaffName = "Sajib", activeRole = UserRole.STAFF),
            isLoading = false
        )

        composeTestRule.setContent {
            FirozaTheme {
                AdminDashboardScreen(
                    state = state,
                    onBack = {},
                    onSyncNow = {},
                    onPushAllToCloud = {},
                    onOpenCloudSyncSetup = {},
                    onOpenStaffShop = {},
                    onOpenProfitLoss = {},
                    onOpenAuditLog = {},
                    onOpenAnalytics = {},
                    onOpenBackupManager = {},
                    onOpenUserDashboard = { switchedToUser = true },
                    onSaveLocalStaffAccess = {},
                    onUpdateCloudMemberAccess = { _, _, _, _, _, _ -> },
                    onShowMessage = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("admin_denied_open_user_button").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()
        assertEquals(true, switchedToUser)
    }

    @Test
    fun userDashboardScreen_hidesProfitNoticeAndBlocksUnauthorizedActionsForRetailer() {
        var openedSaleScreen = false
        var lastMessage = ""
        val state = TrackerUiState(
            appPrefs = AppPreferences(
                activeStaffName = "Imran Retailer",
                activeRole = UserRole.RETAILER,
                activeAssignedBrandId = "vivo"
            ),
            isLoading = false
        )

        composeTestRule.setContent {
            FirozaTheme {
                UserDashboardScreen(
                    state = state,
                    onBack = {},
                    onSyncNow = {},
                    onOpenAdminDashboard = {},
                    onOpenCloudSync = {},
                    onOpenScanner = {},
                    onAddDailySale = { openedSaleScreen = true },
                    onAddMultiSale = {},
                    onAddInstallmentSale = {},
                    onOpenStock = {},
                    onOpenBulkStock = {},
                    onOpenCustomers = {},
                    onOpenPolicies = {},
                    onOpenReminders = {},
                    onOpenTargets = {},
                    onShowMessage = { lastMessage = it }
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("user_restricted_profit_notice").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("user_action_daily_sale").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        assertEquals(false, openedSaleScreen)
        org.junit.Assert.assertTrue(lastMessage.contains("অধিকার নেই"))
    }

    @Test
    fun cloudSyncRolesScreen_submitsSupabaseSignInCredentials() {
        var capturedAuth: Pair<String, String>? = null
        val state = TrackerUiState(
            cloudSession = CloudSessionState(
                isConfigured = true,
                isSignedIn = false,
                syncStatus = CloudSyncStatus.SIGNED_OUT
            ),
            isLoading = false
        )

        composeTestRule.setContent {
            FirozaTheme {
                CloudSyncRolesScreen(
                    state = state,
                    onBack = {},
                    onExportSyncPackage = {},
                    onImportSyncUri = { _, _ -> },
                    onConfirmSyncMerge = {},
                    onSwitchRole = { _, _ -> },
                    onOpenStaffShop = {},
                    onSignInSupabase = { email, pass -> capturedAuth = email to pass },
                    onShowMessage = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("cloud_email_input").performScrollTo().performTextInput("admin@firoza.com")
        composeTestRule.onNodeWithTag("cloud_password_input").performScrollTo().performTextInput("secret123")
        composeTestRule.onNodeWithTag("cloud_auth_submit_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        assertEquals("admin@firoza.com" to "secret123", capturedAuth)
    }

    @Test
    fun stockInventoryScreen_hidesBuyCostAndStockValueForStaffWithoutPnlPermission() {
        val state = TrackerUiState(
            stockItems = listOf(
                StockItem(
                    id = "st_priv_1",
                    brandId = "vivo",
                    model = "V40 Pro",
                    imei = "356938035643809",
                    buyPrice = 49500.0,
                    status = StockStatus.inStock
                )
            ),
            appPrefs = AppPreferences(
                activeStaffName = "Karim Staff",
                activeRole = UserRole.STAFF
            ),
            isLoading = false
        )

        composeTestRule.setContent {
            FirozaTheme {
                StockInventoryScreen(
                    state = state,
                    onBack = {},
                    onSaveStock = {},
                    onDeleteStock = {},
                    onSellCash = {},
                    onSellInstallment = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("V40 Pro").assertIsDisplayed()
        assertEquals(0, composeTestRule.onAllNodesWithText("49,500", substring = true).fetchSemanticsNodes().size)
        assertEquals(0, composeTestRule.onAllNodesWithText("স্টক মূল্য", substring = true).fetchSemanticsNodes().size)
    }

    @Test
    fun homeWidgetsScreen_displaysAllTenWidgetsAndTogglesPrivacyMask() {
        var maskUpdated: Boolean? = null
        var openedDestination: String? = null
        val state = sampleRichState()

        composeTestRule.setContent {
            FirozaTheme {
                HomeWidgetsScreen(
                    state = state,
                    onBack = {},
                    onToggleMaskSensitive = { maskUpdated = it },
                    onRefreshAllWidgets = {},
                    onOpenWidgetDestination = { openedDestination = it },
                    onShowMessage = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("home_widgets_list")
            .performScrollToNode(hasTestTag("home_widgets_privacy_switch"))
        composeTestRule.onNodeWithTag("home_widgets_privacy_switch").performClick()
        composeTestRule.waitForIdle()
        assertEquals(true, maskUpdated)

        com.example.widget.FirozaWidgetSpec.entries.forEach { spec ->
            composeTestRule.onNodeWithTag("home_widgets_list")
                .performScrollToNode(hasTestTag("widget_hub_card_${spec.id}"))
            composeTestRule.onNodeWithTag("widget_hub_card_${spec.id}").assertIsDisplayed()
        }

        composeTestRule.onNodeWithTag("home_widgets_list")
            .performScrollToNode(hasTestTag("open_widget_dest_btn_today_sales"))
        composeTestRule.onNodeWithTag("open_widget_dest_btn_today_sales").performClick()
        composeTestRule.waitForIdle()
        assertEquals(com.example.widget.WidgetDestinations.ADD_DAILY_SALE, openedDestination)
    }
}
