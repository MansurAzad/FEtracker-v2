package com.example.data.remote

import com.example.core.security.RoleAccessControl
import com.example.core.utils.Fmt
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
import com.example.data.model.IncentiveRule
import com.example.data.model.IncentiveType
import com.example.data.model.InstallmentSale
import com.example.data.model.LiftingBatch
import com.example.data.model.LiftingStatus
import com.example.data.model.MonthlyTargetSnapshot
import com.example.data.model.OfferAction
import com.example.data.model.OfferActionCategory
import com.example.data.model.OfferActionStatus
import com.example.data.model.PolicyCategory
import com.example.data.model.PolicyDocument
import com.example.data.model.ReconciliationStatus
import com.example.data.model.ReminderCategory
import com.example.data.model.ReminderItem
import com.example.data.model.ScanHistoryRecord
import com.example.data.model.SettlementReceipt
import com.example.data.model.StaffMember
import com.example.data.model.StockItem
import com.example.data.model.StockStatus
import com.example.data.model.UserRole
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import kotlinx.serialization.json.put

object SupabaseTables {
    const val SHOPS = "shops"
    const val USER_PROFILES = "user_profiles"
    const val BRAND_TARGETS = "brand_targets"
    const val BRAND_POLICY_NOTES = "brand_policy_notes"
    const val INCENTIVE_RULES = "incentive_rules"
    const val CLAIMS = "claims"
    const val LIFTING_BATCHES = "lifting_batches"
    const val OFFER_ACTIONS = "offer_actions"
    const val DAILY_SALES = "daily_sales"
    const val INSTALLMENT_SALES = "installment_sales"
    const val SETTLEMENT_RECEIPTS = "settlement_receipts"
    const val SCAN_HISTORY = "scan_history"
    const val MONTHLY_TARGET_SNAPSHOTS = "monthly_target_snapshots"
    const val STOCK_ITEMS = "stock_items"
    const val CUSTOMER_PROFILES = "customer_profiles"
    const val STAFF_MEMBERS = "staff_members"
    const val POLICY_DOCUMENTS = "policy_documents"
    const val BANK_RECONCILIATIONS = "bank_reconciliations"
    const val REMINDERS = "reminders"
    const val AUDIT_LOGS = "audit_logs"
    const val CASH_BOOK_ENTRIES = "cash_book_entries"
    const val SYNC_TOMBSTONES = "sync_tombstones"

    val ORDERED_SYNC_TABLES: List<String> = listOf(
        BRAND_TARGETS,
        BRAND_POLICY_NOTES,
        INCENTIVE_RULES,
        CLAIMS,
        LIFTING_BATCHES,
        OFFER_ACTIONS,
        DAILY_SALES,
        INSTALLMENT_SALES,
        SETTLEMENT_RECEIPTS,
        SCAN_HISTORY,
        MONTHLY_TARGET_SNAPSHOTS,
        STOCK_ITEMS,
        CUSTOMER_PROFILES,
        STAFF_MEMBERS,
        POLICY_DOCUMENTS,
        BANK_RECONCILIATIONS,
        REMINDERS,
        AUDIT_LOGS,
        CASH_BOOK_ENTRIES
    )
}

object SupabaseDtoMappers {
    private fun JsonObject.str(key: String, default: String = ""): String {
        val el = this[key] ?: return default
        if (el is JsonNull) return default
        return runCatching { el.jsonPrimitive.content }.getOrDefault(default)
    }

    private fun JsonObject.strOrNull(key: String): String? {
        val el = this[key] ?: return null
        if (el is JsonNull) return null
        return runCatching { el.jsonPrimitive.content }.getOrNull()
    }

    private fun JsonObject.intVal(key: String, default: Int = 0): Int {
        val el = this[key] ?: return default
        if (el is JsonNull) return default
        return runCatching { el.jsonPrimitive.intOrNull ?: default }.getOrDefault(default)
    }

    private fun JsonObject.longVal(key: String, default: Long = 0L): Long {
        val el = this[key] ?: return default
        if (el is JsonNull) return default
        return runCatching { el.jsonPrimitive.longOrNull ?: default }.getOrDefault(default)
    }

    private fun JsonObject.longOrNullVal(key: String): Long? {
        val el = this[key] ?: return null
        if (el is JsonNull) return null
        return runCatching { el.jsonPrimitive.longOrNull }.getOrNull()
    }

    private fun JsonObject.doubleVal(key: String, default: Double = 0.0): Double {
        val el = this[key] ?: return default
        if (el is JsonNull) return default
        return runCatching { el.jsonPrimitive.doubleOrNull ?: default }.getOrDefault(default)
    }

    private fun JsonObject.boolVal(key: String, default: Boolean = false): Boolean {
        val el = this[key] ?: return default
        if (el is JsonNull) return default
        return runCatching { el.jsonPrimitive.booleanOrNull ?: default }.getOrDefault(default)
    }

    fun BrandTarget.toRemoteJson(shopId: String, userId: String?): JsonObject = buildJsonObject {
        put("id", "${shopId}__$brandId")
        put("shop_id", shopId)
        put("brand_id", brandId)
        put("target_qty", targetQty)
        put("achieved_qty", achievedQty)
        put("target_amount", targetAmount)
        put("achieved_amount", achievedAmount)
        put("month", month)
        if (!userId.isNullOrBlank()) put("updated_by", userId)
    }

    fun remoteToBrandTarget(obj: JsonObject): BrandTarget? {
        val brandId = obj.str("brand_id").takeIf { it.isNotBlank() } ?: return null
        return BrandTarget(
            brandId = brandId,
            targetQty = obj.intVal("target_qty"),
            achievedQty = obj.intVal("achieved_qty"),
            targetAmount = obj.doubleVal("target_amount"),
            achievedAmount = obj.doubleVal("achieved_amount"),
            month = obj.str("month", "চলতি মাস")
        )
    }

    fun BrandPolicyNote.toRemoteJson(shopId: String, userId: String?): JsonObject = buildJsonObject {
        put("id", "${shopId}__$brandId")
        put("shop_id", shopId)
        put("brand_id", brandId)
        put("note", note)
        put("updated_at_millis", updatedAtMillis)
        if (!userId.isNullOrBlank()) put("updated_by", userId)
    }

    fun remoteToBrandPolicyNote(obj: JsonObject): BrandPolicyNote? {
        val brandId = obj.str("brand_id").takeIf { it.isNotBlank() } ?: return null
        return BrandPolicyNote(
            brandId = brandId,
            note = obj.str("note"),
            updatedAtMillis = obj.longVal("updated_at_millis")
        )
    }

    fun IncentiveRule.toRemoteJson(shopId: String, userId: String?): JsonObject = buildJsonObject {
        put("id", id)
        put("shop_id", shopId)
        put("brand_id", brandId)
        put("title", title)
        put("type", type.name)
        put("amount_per_unit", amountPerUnit)
        put("period", period)
        put("policy_note", policyNote)
        if (!userId.isNullOrBlank()) put("updated_by", userId)
    }

    fun remoteToIncentiveRule(obj: JsonObject): IncentiveRule? {
        val id = obj.str("id").takeIf { it.isNotBlank() } ?: return null
        return IncentiveRule(
            id = id,
            brandId = obj.str("brand_id"),
            title = obj.str("title"),
            type = IncentiveType.entries.firstOrNull { it.name == obj.str("type") } ?: IncentiveType.retailer,
            amountPerUnit = obj.doubleVal("amount_per_unit"),
            period = obj.str("period"),
            policyNote = obj.str("policy_note")
        )
    }

    fun Claim.toRemoteJson(shopId: String, userId: String?): JsonObject = buildJsonObject {
        put("id", id)
        put("shop_id", shopId)
        put("brand_id", brandId)
        put("title", title)
        put("amount", amount)
        put("status", status.name)
        put("date", Fmt.dateIso(dateMillis))
        if (!userId.isNullOrBlank()) put("updated_by", userId)
    }

    fun remoteToClaim(obj: JsonObject): Claim? {
        val id = obj.str("id").takeIf { it.isNotBlank() } ?: return null
        return Claim(
            id = id,
            brandId = obj.str("brand_id"),
            title = obj.str("title"),
            amount = obj.doubleVal("amount"),
            status = ClaimStatus.entries.firstOrNull { it.name == obj.str("status") } ?: ClaimStatus.pending,
            dateMillis = Fmt.parseIsoToMillis(obj.str("date"))
        )
    }

    fun LiftingBatch.toRemoteJson(shopId: String, userId: String?): JsonObject = buildJsonObject {
        put("id", id)
        put("shop_id", shopId)
        put("brand_id", brandId)
        put("title", title)
        put("model_name", modelName)
        put("supplier_name", supplierName)
        put("lifting_date", Fmt.dateIso(liftingDateMillis))
        put("lifted_qty", liftedQty)
        put("unit_buy_price", unitBuyPrice)
        put("total_buy_cost", totalBuyCost)
        put("extra_expense", extraExpense)
        put("instant_rebate", instantRebate)
        put("price_drop_loss", priceDropLoss)
        put("sold_qty_override", soldQtyOverride)
        put("direct_sales_revenue", directSalesRevenue)
        put("claimed_bonus", claimedBonus)
        put("action_id", actionId)
        put("status", status.name)
        put("note", note)
        if (!userId.isNullOrBlank()) put("updated_by", userId)
    }

    fun remoteToLiftingBatch(obj: JsonObject): LiftingBatch? {
        val id = obj.str("id").takeIf { it.isNotBlank() } ?: return null
        return LiftingBatch(
            id = id,
            brandId = obj.str("brand_id"),
            title = obj.str("title"),
            modelName = obj.str("model_name"),
            supplierName = obj.str("supplier_name"),
            liftingDateMillis = Fmt.parseIsoToMillis(obj.str("lifting_date")),
            liftedQty = obj.intVal("lifted_qty", 1),
            unitBuyPrice = obj.doubleVal("unit_buy_price"),
            totalBuyCost = obj.doubleVal("total_buy_cost"),
            extraExpense = obj.doubleVal("extra_expense"),
            instantRebate = obj.doubleVal("instant_rebate"),
            priceDropLoss = obj.doubleVal("price_drop_loss"),
            soldQtyOverride = obj.intVal("sold_qty_override"),
            directSalesRevenue = obj.doubleVal("direct_sales_revenue"),
            claimedBonus = obj.doubleVal("claimed_bonus"),
            actionId = obj.str("action_id"),
            status = LiftingStatus.entries.firstOrNull { it.name == obj.str("status") } ?: LiftingStatus.active,
            note = obj.str("note")
        )
    }

    fun OfferAction.toRemoteJson(shopId: String, userId: String?): JsonObject = buildJsonObject {
        put("id", id)
        put("shop_id", shopId)
        put("brand_id", brandId)
        put("title", title)
        put("category", category.name)
        put("period_label", periodLabel)
        put("start_date", Fmt.dateIso(startDateMillis))
        if (endDateMillis != null) put("end_date", Fmt.dateIso(endDateMillis)) else put("end_date", JsonNull)
        put("target_qty", targetQty)
        put("achieved_qty_override", achievedQtyOverride)
        put("target_amount", targetAmount)
        put("achieved_amount_override", achievedAmountOverride)
        put("expected_reward_amount", expectedRewardAmount)
        put("received_reward_amount", receivedRewardAmount)
        put("action_cost", actionCost)
        put("status", status.name)
        put("what_happened_note", whatHappenedNote)
        if (!userId.isNullOrBlank()) put("updated_by", userId)
    }

    fun remoteToOfferAction(obj: JsonObject): OfferAction? {
        val id = obj.str("id").takeIf { it.isNotBlank() } ?: return null
        return OfferAction(
            id = id,
            brandId = obj.str("brand_id"),
            title = obj.str("title"),
            category = OfferActionCategory.entries.firstOrNull { it.name == obj.str("category") } ?: OfferActionCategory.salesSlab,
            periodLabel = obj.str("period_label"),
            startDateMillis = Fmt.parseIsoToMillis(obj.str("start_date")),
            endDateMillis = obj.strOrNull("end_date")?.let { Fmt.parseIsoToMillis(it) },
            targetQty = obj.intVal("target_qty"),
            achievedQtyOverride = obj.intVal("achieved_qty_override"),
            targetAmount = obj.doubleVal("target_amount"),
            achievedAmountOverride = obj.doubleVal("achieved_amount_override"),
            expectedRewardAmount = obj.doubleVal("expected_reward_amount"),
            receivedRewardAmount = obj.doubleVal("received_reward_amount"),
            actionCost = obj.doubleVal("action_cost"),
            status = OfferActionStatus.entries.firstOrNull { it.name == obj.str("status") } ?: OfferActionStatus.inProgress,
            whatHappenedNote = obj.str("what_happened_note")
        )
    }

    fun DailySale.toRemoteJson(shopId: String, userId: String?): JsonObject = buildJsonObject {
        put("id", id)
        put("shop_id", shopId)
        put("brand_id", brandId)
        put("model", model)
        put("imei", imei)
        put("quantity", quantity)
        put("unit_price", unitPrice)
        put("total_amount", totalAmount)
        put("payment_method", paymentMethod)
        put("customer_name", customerName)
        put("customer_phone", customerPhone)
        put("sale_date", Fmt.dateIso(saleDateMillis))
        put("note", note)
        put("cost_price", costPrice)
        put("extra_cost", extraCost)
        put("lifting_id", liftingId)
        put("synced_to_target", syncedToTarget)
        if (!userId.isNullOrBlank()) put("updated_by", userId)
    }

    fun remoteToDailySale(obj: JsonObject): DailySale? {
        val id = obj.str("id").takeIf { it.isNotBlank() } ?: return null
        return DailySale(
            id = id,
            brandId = obj.str("brand_id"),
            model = obj.str("model"),
            imei = obj.str("imei"),
            quantity = obj.intVal("quantity", 1),
            unitPrice = obj.doubleVal("unit_price"),
            totalAmount = obj.doubleVal("total_amount"),
            paymentMethod = obj.str("payment_method", "নগদ"),
            customerName = obj.str("customer_name"),
            customerPhone = obj.str("customer_phone"),
            saleDateMillis = Fmt.parseIsoToMillis(obj.str("sale_date")),
            note = obj.str("note"),
            costPrice = obj.doubleVal("cost_price"),
            extraCost = obj.doubleVal("extra_cost"),
            liftingId = obj.str("lifting_id"),
            syncedToTarget = obj.boolVal("synced_to_target", true)
        )
    }

    fun InstallmentSale.toRemoteJson(shopId: String, userId: String?): JsonObject = buildJsonObject {
        put("id", id)
        put("shop_id", shopId)
        put("brand_id", brandId)
        put("partner_id", partnerId)
        put("custom_partner_name", customPartnerName)
        put("customer_name", customerName)
        put("customer_phone", customerPhone)
        put("model", model)
        put("imei", imei)
        put("sale_date", Fmt.dateIso(saleDateMillis))
        put("cash_price", cashPrice)
        put("emi_price", emiPrice)
        put("down_payment", downPayment)
        put("down_payment_method", downPaymentMethod)
        put("tenure_months", tenureMonths)
        put("partner_application_id", partnerApplicationId)
        if (expectedSettlementDateMillis != null) {
            put("expected_settlement_date", Fmt.dateIso(expectedSettlementDateMillis))
        } else {
            put("expected_settlement_date", JsonNull)
        }
        put("note", note)
        put("cost_price", costPrice)
        put("extra_cost", extraCost)
        put("lifting_id", liftingId)
        put("synced_to_target", syncedToTarget)
        if (!userId.isNullOrBlank()) put("updated_by", userId)
    }

    fun remoteToInstallmentSale(
        obj: JsonObject,
        receiptsBySaleId: Map<String, List<SettlementReceipt>>
    ): InstallmentSale? {
        val id = obj.str("id").takeIf { it.isNotBlank() } ?: return null
        return InstallmentSale(
            id = id,
            brandId = obj.str("brand_id"),
            partnerId = obj.str("partner_id"),
            customPartnerName = obj.str("custom_partner_name"),
            customerName = obj.str("customer_name"),
            customerPhone = obj.str("customer_phone"),
            model = obj.str("model"),
            imei = obj.str("imei"),
            saleDateMillis = Fmt.parseIsoToMillis(obj.str("sale_date")),
            cashPrice = obj.doubleVal("cash_price"),
            emiPrice = obj.doubleVal("emi_price"),
            downPayment = obj.doubleVal("down_payment"),
            downPaymentMethod = obj.str("down_payment_method", "নগদ"),
            tenureMonths = obj.intVal("tenure_months", 6),
            partnerApplicationId = obj.str("partner_application_id"),
            expectedSettlementDateMillis = obj.strOrNull("expected_settlement_date")?.let { Fmt.parseIsoToMillis(it) },
            receipts = receiptsBySaleId[id].orEmpty(),
            note = obj.str("note"),
            costPrice = obj.doubleVal("cost_price"),
            extraCost = obj.doubleVal("extra_cost"),
            liftingId = obj.str("lifting_id"),
            syncedToTarget = obj.boolVal("synced_to_target", true)
        )
    }

    fun SettlementReceipt.toRemoteJson(shopId: String, saleId: String, userId: String?): JsonObject = buildJsonObject {
        put("id", id)
        put("shop_id", shopId)
        put("sale_id", saleId)
        put("amount", amount)
        put("date", Fmt.dateIso(dateMillis))
        put("bank_reference", bankReference)
        put("note", note)
        if (!userId.isNullOrBlank()) put("updated_by", userId)
    }

    fun remoteToReceiptPair(obj: JsonObject): Pair<String, SettlementReceipt>? {
        val id = obj.str("id").takeIf { it.isNotBlank() } ?: return null
        val saleId = obj.str("sale_id").takeIf { it.isNotBlank() } ?: return null
        return saleId to SettlementReceipt(
            id = id,
            amount = obj.doubleVal("amount"),
            dateMillis = Fmt.parseIsoToMillis(obj.str("date")),
            bankReference = obj.str("bank_reference"),
            note = obj.str("note")
        )
    }

    fun ScanHistoryRecord.toRemoteJson(shopId: String, userId: String?): JsonObject = buildJsonObject {
        put("id", id)
        put("shop_id", shopId)
        put("raw_value", rawValue)
        put("format_name", formatName)
        put("semantic_type", semanticType)
        put("signal_name", signalName)
        put("headline_bn", headlineBn)
        put("detail_bn", detailBn)
        put("scanned_at", scannedAtMillis)
        if (!userId.isNullOrBlank()) put("updated_by", userId)
    }

    fun remoteToScanHistory(obj: JsonObject): ScanHistoryRecord? {
        val id = obj.str("id").takeIf { it.isNotBlank() } ?: return null
        return ScanHistoryRecord(
            id = id,
            rawValue = obj.str("raw_value"),
            formatName = obj.str("format_name"),
            semanticType = obj.str("semantic_type"),
            signalName = obj.str("signal_name", "VALID"),
            headlineBn = obj.str("headline_bn"),
            detailBn = obj.str("detail_bn"),
            scannedAtMillis = obj.longVal("scanned_at")
        )
    }

    fun MonthlyTargetSnapshot.toRemoteJson(shopId: String, userId: String?): JsonObject = buildJsonObject {
        put("id", id)
        put("shop_id", shopId)
        put("month_label", monthLabel)
        put("brand_id", brandId)
        put("target_qty", targetQty)
        put("achieved_qty", achievedQty)
        put("target_amount", targetAmount)
        put("achieved_amount", achievedAmount)
        put("archived_at", archivedAtMillis)
        if (!userId.isNullOrBlank()) put("updated_by", userId)
    }

    fun remoteToMonthlyTargetSnapshot(obj: JsonObject): MonthlyTargetSnapshot? {
        val id = obj.str("id").takeIf { it.isNotBlank() } ?: return null
        return MonthlyTargetSnapshot(
            id = id,
            monthLabel = obj.str("month_label"),
            brandId = obj.str("brand_id"),
            targetQty = obj.intVal("target_qty"),
            achievedQty = obj.intVal("achieved_qty"),
            targetAmount = obj.doubleVal("target_amount"),
            achievedAmount = obj.doubleVal("achieved_amount"),
            archivedAtMillis = obj.longVal("archived_at")
        )
    }

    fun StockItem.toRemoteJson(shopId: String, userId: String?): JsonObject = buildJsonObject {
        put("id", id)
        put("shop_id", shopId)
        put("brand_id", brandId)
        put("model", model)
        put("variant", variant)
        put("imei", imei)
        put("buy_price", buyPrice)
        put("lifting_id", liftingId)
        put("status", status.name)
        put("sold_sale_id", soldSaleId)
        put("note", note)
        put("added_at", addedAtMillis)
        if (soldAtMillis != null) put("sold_at", soldAtMillis) else put("sold_at", JsonNull)
        if (!userId.isNullOrBlank()) put("updated_by", userId)
    }

    fun remoteToStockItem(obj: JsonObject): StockItem? {
        val id = obj.str("id").takeIf { it.isNotBlank() } ?: return null
        return StockItem(
            id = id,
            brandId = obj.str("brand_id"),
            model = obj.str("model"),
            variant = obj.str("variant"),
            imei = obj.str("imei"),
            buyPrice = obj.doubleVal("buy_price"),
            liftingId = obj.str("lifting_id"),
            status = StockStatus.entries.firstOrNull { it.name == obj.str("status") } ?: StockStatus.inStock,
            soldSaleId = obj.str("sold_sale_id"),
            note = obj.str("note"),
            addedAtMillis = obj.longVal("added_at"),
            soldAtMillis = obj.longOrNullVal("sold_at")
        )
    }

    fun CustomerProfile.toRemoteJson(shopId: String, userId: String?): JsonObject = buildJsonObject {
        put("id", id)
        put("shop_id", shopId)
        put("name", name)
        put("phone", phone)
        put("address", address)
        put("nid_or_id", nidOrId)
        put("credit_note", creditNote)
        put("updated_at_millis", updatedAtMillis)
        if (!userId.isNullOrBlank()) put("updated_by", userId)
    }

    fun remoteToCustomerProfile(obj: JsonObject): CustomerProfile? {
        val id = obj.str("id").takeIf { it.isNotBlank() } ?: return null
        return CustomerProfile(
            id = id,
            name = obj.str("name"),
            phone = obj.str("phone"),
            address = obj.str("address"),
            nidOrId = obj.str("nid_or_id"),
            creditNote = obj.str("credit_note"),
            updatedAtMillis = obj.longVal("updated_at_millis")
        )
    }

    fun StaffMember.toRemoteJson(shopId: String, userId: String?): JsonObject = buildJsonObject {
        put("id", id)
        put("shop_id", shopId)
        put("name", name)
        put("phone", phone)
        put("email", email)
        put("role", role.name)
        put("branch_or_shop", branchOrShop)
        put("assigned_brand_id", assignedBrandId)
        put("active", active)
        put("note", note)
        put("permissions_json", RoleAccessControl.encodeOverridesJson(permissionsOverride))
        put("device_tag", deviceTag)
        put("created_at_millis", createdAtMillis)
        if (!userId.isNullOrBlank()) put("updated_by", userId)
    }

    fun remoteToStaffMember(obj: JsonObject): StaffMember? {
        val id = obj.str("id").takeIf { it.isNotBlank() } ?: return null
        return StaffMember(
            id = id,
            name = obj.str("name"),
            phone = obj.str("phone"),
            email = obj.str("email"),
            role = UserRole.entries.firstOrNull { it.name == obj.str("role") } ?: UserRole.STAFF,
            branchOrShop = obj.str("branch_or_shop"),
            assignedBrandId = obj.str("assigned_brand_id"),
            active = obj.boolVal("active", true),
            note = obj.str("note"),
            permissionsOverride = RoleAccessControl.decodeOverridesJson(obj.str("permissions_json")),
            deviceTag = obj.str("device_tag"),
            createdAtMillis = obj.longVal("created_at_millis")
        )
    }

    fun PolicyDocument.toRemoteJson(shopId: String, userId: String?): JsonObject = buildJsonObject {
        put("id", id)
        put("shop_id", shopId)
        put("brand_id", brandId)
        put("title", title)
        put("category", category.name)
        put("period", period)
        put("content", content)
        put("pinned", pinned)
        put("updated_at_millis", updatedAtMillis)
        if (!userId.isNullOrBlank()) put("updated_by", userId)
    }

    fun remoteToPolicyDocument(obj: JsonObject): PolicyDocument? {
        val id = obj.str("id").takeIf { it.isNotBlank() } ?: return null
        return PolicyDocument(
            id = id,
            brandId = obj.str("brand_id"),
            title = obj.str("title"),
            category = PolicyCategory.entries.firstOrNull { it.name == obj.str("category") } ?: PolicyCategory.GENERAL,
            period = obj.str("period"),
            content = obj.str("content"),
            pinned = obj.boolVal("pinned", false),
            updatedAtMillis = obj.longVal("updated_at_millis")
        )
    }

    fun BankReconciliationEntry.toRemoteJson(shopId: String, userId: String?): JsonObject = buildJsonObject {
        put("id", id)
        put("shop_id", shopId)
        put("source_type", sourceType)
        put("source_id", sourceId)
        put("partner_or_bank", partnerOrBank)
        put("bank_reference", bankReference)
        put("expected_amount", expectedAmount)
        put("bank_amount", bankAmount)
        put("status", status.name)
        put("entry_date_millis", entryDateMillis)
        put("note", note)
        if (!userId.isNullOrBlank()) put("updated_by", userId)
    }

    fun remoteToBankReconciliation(obj: JsonObject): BankReconciliationEntry? {
        val id = obj.str("id").takeIf { it.isNotBlank() } ?: return null
        return BankReconciliationEntry(
            id = id,
            sourceType = obj.str("source_type", "EMI_RECEIPT"),
            sourceId = obj.str("source_id"),
            partnerOrBank = obj.str("partner_or_bank"),
            bankReference = obj.str("bank_reference"),
            expectedAmount = obj.doubleVal("expected_amount"),
            bankAmount = obj.doubleVal("bank_amount"),
            status = ReconciliationStatus.entries.firstOrNull { it.name == obj.str("status") } ?: ReconciliationStatus.PENDING,
            entryDateMillis = obj.longVal("entry_date_millis"),
            note = obj.str("note")
        )
    }

    fun ReminderItem.toRemoteJson(shopId: String, userId: String?): JsonObject = buildJsonObject {
        put("id", id)
        put("shop_id", shopId)
        put("title", title)
        put("description", description)
        put("category", category.name)
        put("due_at", dueAtMillis)
        put("brand_id", brandId)
        put("completed", completed)
        if (!userId.isNullOrBlank()) put("updated_by", userId)
    }

    fun remoteToReminder(obj: JsonObject): ReminderItem? {
        val id = obj.str("id").takeIf { it.isNotBlank() } ?: return null
        return ReminderItem(
            id = id,
            title = obj.str("title"),
            description = obj.str("description"),
            category = ReminderCategory.entries.firstOrNull { it.name == obj.str("category") } ?: ReminderCategory.GENERAL,
            dueAtMillis = obj.longVal("due_at"),
            brandId = obj.str("brand_id"),
            completed = obj.boolVal("completed", false)
        )
    }

    fun AuditLogEntry.toRemoteJson(shopId: String, userId: String?): JsonObject = buildJsonObject {
        put("id", id)
        put("shop_id", shopId)
        put("action_type", actionType.name)
        put("entity_type", entityType)
        put("entity_id", entityId)
        put("summary", summary)
        put("actor_name", actorName)
        put("actor_role", actorRole)
        put("created_at_millis", createdAtMillis)
        if (!userId.isNullOrBlank()) put("updated_by", userId)
    }

    fun remoteToAuditLog(obj: JsonObject): AuditLogEntry? {
        val id = obj.str("id").takeIf { it.isNotBlank() } ?: return null
        return AuditLogEntry(
            id = id,
            actionType = AuditActionType.entries.firstOrNull { it.name == obj.str("action_type") } ?: AuditActionType.UPDATE,
            entityType = obj.str("entity_type"),
            entityId = obj.str("entity_id"),
            summary = obj.str("summary"),
            actorName = obj.str("actor_name"),
            actorRole = obj.str("actor_role"),
            createdAtMillis = obj.longVal("created_at_millis")
        )
    }

    fun CashBookEntry.toRemoteJson(shopId: String, userId: String?): JsonObject = buildJsonObject {
        put("id", id)
        put("shop_id", shopId)
        put("type", type.name)
        put("category", category)
        put("amount", amount)
        put("payment_method", paymentMethod)
        put("party_or_ref", partyOrRef)
        put("note", note)
        put("entry_date_millis", entryDateMillis)
        if (!userId.isNullOrBlank()) put("updated_by", userId)
    }

    fun remoteToCashBookEntry(obj: JsonObject): CashBookEntry? {
        val id = obj.str("id").takeIf { it.isNotBlank() } ?: return null
        return CashBookEntry(
            id = id,
            type = CashEntryType.entries.firstOrNull { it.name == obj.str("type") } ?: CashEntryType.CASH_IN,
            category = obj.str("category"),
            amount = obj.doubleVal("amount"),
            paymentMethod = obj.str("payment_method", "নগদ"),
            partyOrRef = obj.str("party_or_ref"),
            note = obj.str("note"),
            entryDateMillis = obj.longVal("entry_date_millis")
        )
    }

    fun parseTombstone(obj: JsonObject): Pair<String, String>? {
        val table = obj.str("table_name").takeIf { it.isNotBlank() } ?: return null
        val recordId = obj.str("record_id").takeIf { it.isNotBlank() } ?: return null
        return table to recordId
    }

    fun withShopId(obj: JsonObject, shopId: String, userId: String?): JsonObject {
        return buildJsonObject {
            obj.forEach { (k, v) -> put(k, v) }
            put("shop_id", JsonPrimitive(shopId))
            if (!userId.isNullOrBlank() && !obj.containsKey("updated_by")) {
                put("updated_by", JsonPrimitive(userId))
            }
        }
    }

    fun parseJsonArrayObjects(array: JsonArray): List<JsonObject> =
        array.mapNotNull { it as? JsonObject }
}
