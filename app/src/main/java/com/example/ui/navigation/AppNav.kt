package com.example.ui.navigation

import kotlinx.serialization.Serializable

sealed interface AppRoute {
    @Serializable
    data object Dashboard : AppRoute

    @Serializable
    data object Brands : AppRoute

    @Serializable
    data object Targets : AppRoute

    @Serializable
    data object Installments : AppRoute

    @Serializable
    data object More : AppRoute

    @Serializable
    data class BrandDetail(val brandId: String) : AppRoute

    @Serializable
    data class EditTarget(val brandId: String) : AppRoute

    @Serializable
    data object DailySales : AppRoute

    @Serializable
    data class AddEditSale(
        val saleId: String? = null,
        val initialBrandId: String? = null,
        val initialImei: String? = null,
        val initialLiftingId: String? = null,
        val initialModel: String? = null,
        val initialCostPrice: Double? = null,
        val initialStockId: String? = null
    ) : AppRoute

    @Serializable
    data class StockInventory(
        val initialBrandId: String? = null,
        val initialImei: String? = null
    ) : AppRoute

    @Serializable
    data class BulkStockAdd(
        val initialBrandId: String? = null,
        val initialImeisJoined: String? = null
    ) : AppRoute

    @Serializable
    data class MultiProductSale(
        val initialBrandId: String? = null,
        val initialImeisJoined: String? = null
    ) : AppRoute

    @Serializable
    data object Incentives : AppRoute

    @Serializable
    data class AddEditIncentive(
        val ruleId: String? = null,
        val initialBrandId: String? = null
    ) : AppRoute

    @Serializable
    data class IncentiveCalculator(
        val initialBrandId: String? = null
    ) : AppRoute

    @Serializable
    data class Claims(val initialStatus: String? = null) : AppRoute

    @Serializable
    data class AddEditClaim(
        val claimId: String? = null,
        val initialBrandId: String? = null,
        val prefillTitle: String? = null,
        val prefillAmount: Double? = null
    ) : AppRoute

    @Serializable
    data class InstallmentDetail(val saleId: String) : AppRoute

    @Serializable
    data class AddEditInstallmentSale(
        val saleId: String? = null,
        val initialBrandId: String? = null,
        val initialPartnerId: String? = null,
        val initialImei: String? = null,
        val initialLiftingId: String? = null,
        val initialModel: String? = null,
        val initialCostPrice: Double? = null,
        val initialStockId: String? = null
    ) : AppRoute

    @Serializable
    data class RecordReceipt(val saleId: String) : AppRoute

    @Serializable
    data object Partners : AppRoute

    @Serializable
    data object Reports : AppRoute

    @Serializable
    data object Settings : AppRoute

    @Serializable
    data object PinSetup : AppRoute

    @Serializable
    data object ShopProfile : AppRoute

    @Serializable
    data object HelpGuide : AppRoute

    @Serializable
    data class GlobalSearch(val initialQuery: String? = null) : AppRoute

    @Serializable
    data class BarcodeScanner(
        val mode: String = "ALL",
        val returnKey: String? = null,
        val multiReturnKey: String? = null,
        val scannerContext: String = "GENERAL"
    ) : AppRoute

    @Serializable
    data class ScanHistory(val initialTab: Int = 0) : AppRoute

    @Serializable
    data class ProfitLoss(
        val initialTab: Int = 0,
        val brandId: String? = null
    ) : AppRoute

    @Serializable
    data class AddEditLifting(
        val liftingId: String? = null,
        val initialBrandId: String? = null
    ) : AppRoute

    @Serializable
    data class AddEditOfferAction(
        val actionId: String? = null,
        val initialBrandId: String? = null
    ) : AppRoute

    @Serializable
    data object Customers : AppRoute

    @Serializable
    data object StaffShop : AppRoute

    @Serializable
    data object PolicyStore : AppRoute

    @Serializable
    data object BankReconciliation : AppRoute

    @Serializable
    data object Reminders : AppRoute

    @Serializable
    data object AuditLog : AppRoute

    @Serializable
    data object BackupManager : AppRoute

    @Serializable
    data object CashBook : AppRoute

    @Serializable
    data object Analytics : AppRoute

    @Serializable
    data object CloudSyncRoles : AppRoute

    @Serializable
    data object AdminDashboard : AppRoute

    @Serializable
    data object UserDashboard : AppRoute

    @Serializable
    data object HomeWidgets : AppRoute
}
