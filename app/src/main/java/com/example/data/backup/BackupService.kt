package com.example.data.backup

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import com.example.core.utils.Fmt
import com.example.core.utils.SecurityUtils
import com.example.data.local.AppDatabase
import com.example.data.model.BrandPolicyNote
import com.example.data.model.BrandTarget
import com.example.data.model.Claim
import com.example.data.model.ClaimStatus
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
import com.example.data.model.ScanHistoryRecord
import com.example.data.model.SettlementReceipt
import com.example.data.model.ShopProfile
import com.example.data.model.StockItem
import com.example.data.model.StockStatus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

@Serializable
data class BrandTargetDto(
    val brandId: String,
    val targetQty: Int = 0,
    val achievedQty: Int = 0,
    val targetAmount: Double = 0.0,
    val achievedAmount: Double = 0.0,
    val month: String = ""
)

@Serializable
data class MonthlyTargetSnapshotDto(
    val id: String,
    val monthLabel: String,
    val brandId: String,
    val targetQty: Int = 0,
    val achievedQty: Int = 0,
    val targetAmount: Double = 0.0,
    val achievedAmount: Double = 0.0,
    val archivedAtMillis: Long = 0L
)

@Serializable
data class StockItemDto(
    val id: String,
    val brandId: String,
    val model: String = "",
    val variant: String = "",
    val imei: String = "",
    val buyPrice: Double = 0.0,
    val liftingId: String = "",
    val status: String = StockStatus.inStock.name,
    val soldSaleId: String = "",
    val note: String = "",
    val addedAtMillis: Long = 0L,
    val soldAtMillis: Long? = null
)

@Serializable
data class ShopProfileDto(
    val shopName: String = "Firoza Enterprise",
    val ownerName: String = "",
    val shopPhone: String = "",
    val activeMonth: String = "চলতি মাস"
)

@Serializable
data class BrandPolicyNoteDto(
    val brandId: String,
    val note: String = "",
    val updatedAtMillis: Long = 0L
)

@Serializable
data class IncentiveRuleDto(
    val id: String,
    val brandId: String,
    val title: String = "",
    val type: String = IncentiveType.retailer.name,
    val amountPerUnit: Double = 0.0,
    val period: String = "",
    val policyNote: String = ""
)

@Serializable
data class ClaimDto(
    val id: String,
    val brandId: String,
    val title: String = "",
    val amount: Double = 0.0,
    val status: String = ClaimStatus.pending.name,
    val date: String
)

@Serializable
data class DailySaleDto(
    val id: String,
    val brandId: String,
    val model: String = "",
    val imei: String = "",
    val quantity: Int = 1,
    val unitPrice: Double = 0.0,
    val totalAmount: Double = 0.0,
    val paymentMethod: String = "নগদ",
    val customerName: String = "",
    val customerPhone: String = "",
    val saleDate: String,
    val note: String = "",
    val costPrice: Double = 0.0,
    val extraCost: Double = 0.0,
    val liftingId: String = "",
    val syncedToTarget: Boolean = true
)

@Serializable
data class SettlementReceiptDto(
    val id: String,
    val amount: Double,
    val date: String,
    val bankReference: String = "",
    val note: String = ""
)

@Serializable
data class InstallmentSaleDto(
    val id: String,
    val brandId: String,
    val partnerId: String,
    val customPartnerName: String = "",
    val customerName: String = "",
    val customerPhone: String = "",
    val model: String = "",
    val imei: String = "",
    val saleDate: String,
    val cashPrice: Double,
    val emiPrice: Double = 0.0,
    val downPayment: Double,
    val downPaymentMethod: String = "নগদ",
    val tenureMonths: Int = 6,
    val partnerApplicationId: String = "",
    val expectedSettlementDate: String? = null,
    val receipts: List<SettlementReceiptDto> = emptyList(),
    val note: String = "",
    val costPrice: Double = 0.0,
    val extraCost: Double = 0.0,
    val liftingId: String = "",
    val syncedToTarget: Boolean = true
)

@Serializable
data class ScanHistoryDto(
    val id: String,
    val rawValue: String,
    val formatName: String = "",
    val semanticType: String = "",
    val signalName: String = "VALID",
    val headlineBn: String = "",
    val detailBn: String = "",
    val scannedAtMillis: Long = 0L
)

@Serializable
data class LiftingBatchDto(
    val id: String,
    val brandId: String,
    val title: String,
    val modelName: String = "",
    val supplierName: String = "",
    val liftingDate: String,
    val liftedQty: Int = 1,
    val unitBuyPrice: Double = 0.0,
    val totalBuyCost: Double = 0.0,
    val extraExpense: Double = 0.0,
    val instantRebate: Double = 0.0,
    val priceDropLoss: Double = 0.0,
    val soldQtyOverride: Int = 0,
    val directSalesRevenue: Double = 0.0,
    val claimedBonus: Double = 0.0,
    val actionId: String = "",
    val status: String = LiftingStatus.active.name,
    val note: String = ""
)

@Serializable
data class OfferActionDto(
    val id: String,
    val brandId: String,
    val title: String,
    val category: String = OfferActionCategory.salesSlab.name,
    val periodLabel: String = "",
    val startDate: String,
    val endDate: String? = null,
    val targetQty: Int = 0,
    val achievedQtyOverride: Int = 0,
    val targetAmount: Double = 0.0,
    val achievedAmountOverride: Double = 0.0,
    val expectedRewardAmount: Double = 0.0,
    val receivedRewardAmount: Double = 0.0,
    val actionCost: Double = 0.0,
    val status: String = OfferActionStatus.inProgress.name,
    val whatHappenedNote: String = ""
)

@Serializable
data class BackupDataDto(
    val targets: List<BrandTargetDto>? = null,
    val incentives: List<IncentiveRuleDto>? = null,
    val claims: List<ClaimDto>? = null,
    val installmentSales: List<InstallmentSaleDto>? = null,
    val policyNotes: List<BrandPolicyNoteDto>? = null,
    val dailySales: List<DailySaleDto>? = null,
    val scanHistory: List<ScanHistoryDto>? = null,
    val liftingBatches: List<LiftingBatchDto>? = null,
    val offerActions: List<OfferActionDto>? = null,
    val monthlyTargets: List<MonthlyTargetSnapshotDto>? = null,
    val stockItems: List<StockItemDto>? = null,
    val shopProfile: ShopProfileDto? = null,
    val customers: List<CustomerProfileDto>? = null,
    val staffMembers: List<StaffMemberDto>? = null,
    val policyDocuments: List<PolicyDocumentDto>? = null,
    val bankReconciliations: List<BankReconciliationDto>? = null,
    val reminders: List<ReminderItemDto>? = null,
    val auditLogs: List<AuditLogDto>? = null,
    val cashBookEntries: List<CashBookEntryDto>? = null,
    val appPreferences: AppPreferencesDto? = null
)

@Serializable
data class BackupEnvelopeDto(
    val app: String? = null,
    val backupFormatVersion: Int? = null,
    val appVersion: String? = null,
    val exportedAt: String? = null,
    val counts: Map<String, Int>? = null,
    val checksum: String? = null,
    val data: BackupDataDto? = null
)

data class ParsedBackup(
    val targets: List<BrandTarget>,
    val incentives: List<IncentiveRule>,
    val claims: List<Claim>,
    val installmentSales: List<InstallmentSale>,
    val policyNotes: List<BrandPolicyNote>,
    val dailySales: List<DailySale>,
    val scanHistory: List<ScanHistoryRecord>,
    val liftingBatches: List<LiftingBatch>,
    val offerActions: List<OfferAction>,
    val monthlyTargets: List<MonthlyTargetSnapshot> = emptyList(),
    val stockItems: List<StockItem> = emptyList(),
    val shopProfile: ShopProfile? = null,
    val customers: List<com.example.data.model.CustomerProfile> = emptyList(),
    val staffMembers: List<com.example.data.model.StaffMember> = emptyList(),
    val policyDocuments: List<com.example.data.model.PolicyDocument> = emptyList(),
    val bankReconciliations: List<com.example.data.model.BankReconciliationEntry> = emptyList(),
    val reminders: List<com.example.data.model.ReminderItem> = emptyList(),
    val auditLogs: List<com.example.data.model.AuditLogEntry> = emptyList(),
    val cashBookEntries: List<com.example.data.model.CashBookEntry> = emptyList(),
    val appPreferences: com.example.data.model.AppPreferences? = null,
    val totalRecords: Int,
    val wasEncrypted: Boolean = false
)

object BackupService {
    const val APP_ID = "firoza_incentive_tracker"
    const val BACKUP_FORMAT_VERSION = 3
    private const val AUTO_LATEST_FILE = "auto_latest_backup.json"

    private val jsonCodec = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    private val canonicalCodec = Json {
        prettyPrint = false
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    private fun stamp(): String =
        LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss"))

    private fun backupDir(context: Context): File {
        val dir = File(context.filesDir, "backups")
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    fun computeDataChecksum(data: BackupDataDto): String =
        SecurityUtils.sha256Hex(canonicalCodec.encodeToString(data))

    fun buildBackupEnvelope(
        targets: List<BrandTarget>,
        incentives: List<IncentiveRule>,
        claims: List<Claim>,
        sales: List<InstallmentSale>,
        policyNotes: List<BrandPolicyNote>,
        dailySales: List<DailySale>,
        scanHistory: List<ScanHistoryRecord> = emptyList(),
        liftingBatches: List<LiftingBatch> = emptyList(),
        offerActions: List<OfferAction> = emptyList(),
        monthlyTargets: List<MonthlyTargetSnapshot> = emptyList(),
        stockItems: List<StockItem> = emptyList(),
        shopProfile: ShopProfile? = null,
        customers: List<com.example.data.model.CustomerProfile> = emptyList(),
        staffMembers: List<com.example.data.model.StaffMember> = emptyList(),
        policyDocuments: List<com.example.data.model.PolicyDocument> = emptyList(),
        bankReconciliations: List<com.example.data.model.BankReconciliationEntry> = emptyList(),
        reminders: List<com.example.data.model.ReminderItem> = emptyList(),
        auditLogs: List<com.example.data.model.AuditLogEntry> = emptyList(),
        cashBookEntries: List<com.example.data.model.CashBookEntry> = emptyList(),
        appPreferences: com.example.data.model.AppPreferences? = null,
        appVersion: String
    ): BackupEnvelopeDto {
        val data = BackupDataDto(
            targets = targets.map {
                BrandTargetDto(
                    brandId = it.brandId,
                    targetQty = it.targetQty,
                    achievedQty = it.achievedQty,
                    targetAmount = it.targetAmount,
                    achievedAmount = it.achievedAmount,
                    month = it.month
                )
            },
            incentives = incentives.map {
                IncentiveRuleDto(
                    id = it.id,
                    brandId = it.brandId,
                    title = it.title,
                    type = it.type.name,
                    amountPerUnit = it.amountPerUnit,
                    period = it.period,
                    policyNote = it.policyNote
                )
            },
            claims = claims.map {
                ClaimDto(
                    id = it.id,
                    brandId = it.brandId,
                    title = it.title,
                    amount = it.amount,
                    status = it.status.name,
                    date = Fmt.dateIso(it.dateMillis)
                )
            },
            installmentSales = sales.map { s ->
                InstallmentSaleDto(
                    id = s.id,
                    brandId = s.brandId,
                    partnerId = s.partnerId,
                    customPartnerName = s.customPartnerName,
                    customerName = s.customerName,
                    customerPhone = s.customerPhone,
                    model = s.model,
                    imei = s.imei,
                    saleDate = Fmt.dateIso(s.saleDateMillis),
                    cashPrice = s.cashPrice,
                    emiPrice = s.emiPrice,
                    downPayment = s.downPayment,
                    downPaymentMethod = s.downPaymentMethod,
                    tenureMonths = s.tenureMonths,
                    partnerApplicationId = s.partnerApplicationId,
                    expectedSettlementDate = s.expectedSettlementDateMillis?.let { Fmt.dateIso(it) },
                    receipts = s.receipts.map { r ->
                        SettlementReceiptDto(
                            id = r.id,
                            amount = r.amount,
                            date = Fmt.dateIso(r.dateMillis),
                            bankReference = r.bankReference,
                            note = r.note
                        )
                    },
                    note = s.note,
                    costPrice = s.costPrice,
                    extraCost = s.extraCost,
                    liftingId = s.liftingId,
                    syncedToTarget = s.syncedToTarget
                )
            },
            policyNotes = policyNotes.map {
                BrandPolicyNoteDto(
                    brandId = it.brandId,
                    note = it.note,
                    updatedAtMillis = it.updatedAtMillis
                )
            },
            dailySales = dailySales.map { d ->
                DailySaleDto(
                    id = d.id,
                    brandId = d.brandId,
                    model = d.model,
                    imei = d.imei,
                    quantity = d.quantity,
                    unitPrice = d.unitPrice,
                    totalAmount = d.totalAmount,
                    paymentMethod = d.paymentMethod,
                    customerName = d.customerName,
                    customerPhone = d.customerPhone,
                    saleDate = Fmt.dateIso(d.saleDateMillis),
                    note = d.note,
                    costPrice = d.costPrice,
                    extraCost = d.extraCost,
                    liftingId = d.liftingId,
                    syncedToTarget = d.syncedToTarget
                )
            },
            scanHistory = scanHistory.map { s ->
                ScanHistoryDto(
                    id = s.id,
                    rawValue = s.rawValue,
                    formatName = s.formatName,
                    semanticType = s.semanticType,
                    signalName = s.signalName,
                    headlineBn = s.headlineBn,
                    detailBn = s.detailBn,
                    scannedAtMillis = s.scannedAtMillis
                )
            },
            liftingBatches = liftingBatches.map { l ->
                LiftingBatchDto(
                    id = l.id,
                    brandId = l.brandId,
                    title = l.title,
                    modelName = l.modelName,
                    supplierName = l.supplierName,
                    liftingDate = Fmt.dateIso(l.liftingDateMillis),
                    liftedQty = l.liftedQty,
                    unitBuyPrice = l.unitBuyPrice,
                    totalBuyCost = l.totalBuyCost,
                    extraExpense = l.extraExpense,
                    instantRebate = l.instantRebate,
                    priceDropLoss = l.priceDropLoss,
                    soldQtyOverride = l.soldQtyOverride,
                    directSalesRevenue = l.directSalesRevenue,
                    claimedBonus = l.claimedBonus,
                    actionId = l.actionId,
                    status = l.status.name,
                    note = l.note
                )
            },
            offerActions = offerActions.map { a ->
                OfferActionDto(
                    id = a.id,
                    brandId = a.brandId,
                    title = a.title,
                    category = a.category.name,
                    periodLabel = a.periodLabel,
                    startDate = Fmt.dateIso(a.startDateMillis),
                    endDate = a.endDateMillis?.let { Fmt.dateIso(it) },
                    targetQty = a.targetQty,
                    achievedQtyOverride = a.achievedQtyOverride,
                    targetAmount = a.targetAmount,
                    achievedAmountOverride = a.achievedAmountOverride,
                    expectedRewardAmount = a.expectedRewardAmount,
                    receivedRewardAmount = a.receivedRewardAmount,
                    actionCost = a.actionCost,
                    status = a.status.name,
                    whatHappenedNote = a.whatHappenedNote
                )
            },
            monthlyTargets = monthlyTargets.map { m ->
                MonthlyTargetSnapshotDto(
                    id = m.id,
                    monthLabel = m.monthLabel,
                    brandId = m.brandId,
                    targetQty = m.targetQty,
                    achievedQty = m.achievedQty,
                    targetAmount = m.targetAmount,
                    achievedAmount = m.achievedAmount,
                    archivedAtMillis = m.archivedAtMillis
                )
            },
            stockItems = stockItems.map { st ->
                StockItemDto(
                    id = st.id,
                    brandId = st.brandId,
                    model = st.model,
                    variant = st.variant,
                    imei = st.imei,
                    buyPrice = st.buyPrice,
                    liftingId = st.liftingId,
                    status = st.status.name,
                    soldSaleId = st.soldSaleId,
                    note = st.note,
                    addedAtMillis = st.addedAtMillis,
                    soldAtMillis = st.soldAtMillis
                )
            },
            shopProfile = shopProfile?.let {
                ShopProfileDto(
                    shopName = it.shopName,
                    ownerName = it.ownerName,
                    shopPhone = it.shopPhone,
                    activeMonth = it.activeMonth
                )
            },
            customers = customers.map { it.toDto() },
            staffMembers = staffMembers.map { it.toDto() },
            policyDocuments = policyDocuments.map { it.toDto() },
            bankReconciliations = bankReconciliations.map { it.toDto() },
            reminders = reminders.map { it.toDto() },
            auditLogs = auditLogs.map { it.toDto() },
            cashBookEntries = cashBookEntries.map { it.toDto() },
            appPreferences = appPreferences?.toDto()
        )

        val counts = mapOf(
            "targets" to targets.size,
            "incentives" to incentives.size,
            "claims" to claims.size,
            "installmentSales" to sales.size,
            "policyNotes" to policyNotes.size,
            "dailySales" to dailySales.size,
            "scanHistory" to scanHistory.size,
            "liftingBatches" to liftingBatches.size,
            "offerActions" to offerActions.size,
            "monthlyTargets" to monthlyTargets.size,
            "stockItems" to stockItems.size,
            "customers" to customers.size,
            "staffMembers" to staffMembers.size,
            "policyDocuments" to policyDocuments.size,
            "bankReconciliations" to bankReconciliations.size,
            "reminders" to reminders.size,
            "auditLogs" to auditLogs.size,
            "cashBookEntries" to cashBookEntries.size
        )

        return BackupEnvelopeDto(
            app = APP_ID,
            backupFormatVersion = BACKUP_FORMAT_VERSION,
            appVersion = appVersion,
            exportedAt = Fmt.dateIso(System.currentTimeMillis()),
            counts = counts,
            checksum = computeDataChecksum(data),
            data = data
        )
    }

    fun parseBackupText(rawText: String, password: String? = null): Result<ParsedBackup> = runCatching {
        val isEncrypted = SecurityUtils.isEncryptedBackup(rawText)
        val plainJson = if (isEncrypted) {
            SecurityUtils.decryptBackupJson(rawText, password.orEmpty()).getOrThrow()
        } else {
            rawText
        }
        parseAndValidateBackup(plainJson, wasEncrypted = isEncrypted).getOrThrow()
    }

    fun parseAndValidateBackup(rawJson: String, wasEncrypted: Boolean = false): Result<ParsedBackup> = runCatching {
        val envelope = jsonCodec.decodeFromString<BackupEnvelopeDto>(rawJson)
        if (envelope.app != APP_ID) {
            throw IllegalArgumentException("এটি এই অ্যাপের ব্যাকআপ ফাইল নয়।")
        }
        val version = envelope.backupFormatVersion
        if (version == null || version > BACKUP_FORMAT_VERSION) {
            throw IllegalArgumentException("ব্যাকআপের সংস্করণ মিলছে না — অ্যাপ আপডেট করে আবার চেষ্টা করুন।")
        }
        val data = envelope.data
            ?: throw IllegalArgumentException("ব্যাকআপ ফাইলে ডেটা পাওয়া যায়নি।")

        if (!envelope.checksum.isNullOrBlank()) {
            val expected = computeDataChecksum(data)
            if (!expected.equals(envelope.checksum, ignoreCase = true)) {
                throw IllegalArgumentException("ব্যাকআপ ফাইলের নিরাপত্তা চেকসাম (Checksum) মেলেনি — ফাইলটি ক্ষতিগ্রস্ত বা পরিবর্তিত।")
            }
        }

        val targetsDto = data.targets
            ?: throw IllegalArgumentException("ব্যাকআপ ফাইলে \"targets\" অংশটি নেই বা নষ্ট।")
        val incentivesDto = data.incentives
            ?: throw IllegalArgumentException("ব্যাকআপ ফাইলে \"incentives\" অংশটি নেই বা নষ্ট।")
        val claimsDto = data.claims
            ?: throw IllegalArgumentException("ব্যাকআপ ফাইলে \"claims\" অংশটি নেই বা নষ্ট।")
        val salesDto = data.installmentSales
            ?: throw IllegalArgumentException("ব্যাকআপ ফাইলে \"installmentSales\" অংশটি নেই বা নষ্ট।")
        val notesDto = data.policyNotes.orEmpty()
        val dailyDto = data.dailySales.orEmpty()
        val scanDto = data.scanHistory.orEmpty()
        val liftingDto = data.liftingBatches.orEmpty()
        val actionDto = data.offerActions.orEmpty()
        val monthlyDto = data.monthlyTargets.orEmpty()
        val stockDto = data.stockItems.orEmpty()

        val targets = targetsDto.map {
            BrandTarget(
                brandId = it.brandId,
                targetQty = it.targetQty,
                achievedQty = it.achievedQty,
                targetAmount = it.targetAmount,
                achievedAmount = it.achievedAmount,
                month = it.month
            )
        }
        val incentives = incentivesDto.map {
            IncentiveRule(
                id = it.id,
                brandId = it.brandId,
                title = it.title,
                type = IncentiveType.entries.firstOrNull { t -> t.name == it.type }
                    ?: IncentiveType.retailer,
                amountPerUnit = it.amountPerUnit,
                period = it.period,
                policyNote = it.policyNote
            )
        }
        val claims = claimsDto.map {
            Claim(
                id = it.id,
                brandId = it.brandId,
                title = it.title,
                amount = it.amount,
                status = ClaimStatus.entries.firstOrNull { s -> s.name == it.status }
                    ?: ClaimStatus.pending,
                dateMillis = Fmt.parseIsoToMillis(it.date)
            )
        }
        val sales = salesDto.map { s ->
            InstallmentSale(
                id = s.id,
                brandId = s.brandId,
                partnerId = s.partnerId,
                customPartnerName = s.customPartnerName,
                customerName = s.customerName,
                customerPhone = s.customerPhone,
                model = s.model,
                imei = s.imei,
                saleDateMillis = Fmt.parseIsoToMillis(s.saleDate),
                cashPrice = s.cashPrice,
                emiPrice = s.emiPrice,
                downPayment = s.downPayment,
                downPaymentMethod = s.downPaymentMethod.ifBlank { "নগদ" },
                tenureMonths = s.tenureMonths,
                partnerApplicationId = s.partnerApplicationId,
                expectedSettlementDateMillis = s.expectedSettlementDate?.let { Fmt.parseIsoToMillis(it) },
                receipts = s.receipts.map { r ->
                    SettlementReceipt(
                        id = r.id,
                        amount = r.amount,
                        dateMillis = Fmt.parseIsoToMillis(r.date),
                        bankReference = r.bankReference,
                        note = r.note
                    )
                },
                note = s.note,
                costPrice = s.costPrice,
                extraCost = s.extraCost,
                liftingId = s.liftingId,
                syncedToTarget = s.syncedToTarget
            )
        }
        val policyNotes = notesDto.map {
            BrandPolicyNote(
                brandId = it.brandId,
                note = it.note,
                updatedAtMillis = it.updatedAtMillis
            )
        }
        val dailySales = dailyDto.map { d ->
            DailySale(
                id = d.id,
                brandId = d.brandId,
                model = d.model,
                imei = d.imei,
                quantity = d.quantity.coerceAtLeast(1),
                unitPrice = d.unitPrice,
                totalAmount = d.totalAmount,
                paymentMethod = d.paymentMethod.ifBlank { "নগদ" },
                customerName = d.customerName,
                customerPhone = d.customerPhone,
                saleDateMillis = Fmt.parseIsoToMillis(d.saleDate),
                note = d.note,
                costPrice = d.costPrice,
                extraCost = d.extraCost,
                liftingId = d.liftingId,
                syncedToTarget = d.syncedToTarget
            )
        }

        val scanHistory = scanDto.map { s ->
            ScanHistoryRecord(
                id = s.id,
                rawValue = s.rawValue,
                formatName = s.formatName,
                semanticType = s.semanticType,
                signalName = s.signalName,
                headlineBn = s.headlineBn,
                detailBn = s.detailBn,
                scannedAtMillis = s.scannedAtMillis
            )
        }

        val liftingBatches = liftingDto.map { l ->
            LiftingBatch(
                id = l.id,
                brandId = l.brandId,
                title = l.title,
                modelName = l.modelName,
                supplierName = l.supplierName,
                liftingDateMillis = Fmt.parseIsoToMillis(l.liftingDate),
                liftedQty = l.liftedQty.coerceAtLeast(1),
                unitBuyPrice = l.unitBuyPrice,
                totalBuyCost = l.totalBuyCost,
                extraExpense = l.extraExpense,
                instantRebate = l.instantRebate,
                priceDropLoss = l.priceDropLoss,
                soldQtyOverride = l.soldQtyOverride,
                directSalesRevenue = l.directSalesRevenue,
                claimedBonus = l.claimedBonus,
                actionId = l.actionId,
                status = LiftingStatus.entries.firstOrNull { st -> st.name == l.status } ?: LiftingStatus.active,
                note = l.note
            )
        }

        val offerActions = actionDto.map { a ->
            OfferAction(
                id = a.id,
                brandId = a.brandId,
                title = a.title,
                category = OfferActionCategory.entries.firstOrNull { c -> c.name == a.category }
                    ?: OfferActionCategory.salesSlab,
                periodLabel = a.periodLabel,
                startDateMillis = Fmt.parseIsoToMillis(a.startDate),
                endDateMillis = a.endDate?.let { Fmt.parseIsoToMillis(it) },
                targetQty = a.targetQty,
                achievedQtyOverride = a.achievedQtyOverride,
                targetAmount = a.targetAmount,
                achievedAmountOverride = a.achievedAmountOverride,
                expectedRewardAmount = a.expectedRewardAmount,
                receivedRewardAmount = a.receivedRewardAmount,
                actionCost = a.actionCost,
                status = OfferActionStatus.entries.firstOrNull { st -> st.name == a.status }
                    ?: OfferActionStatus.inProgress,
                whatHappenedNote = a.whatHappenedNote
            )
        }

        val monthlyTargets = monthlyDto.map { m ->
            MonthlyTargetSnapshot(
                id = m.id,
                monthLabel = m.monthLabel,
                brandId = m.brandId,
                targetQty = m.targetQty,
                achievedQty = m.achievedQty,
                targetAmount = m.targetAmount,
                achievedAmount = m.achievedAmount,
                archivedAtMillis = m.archivedAtMillis
            )
        }

        val stockItems = stockDto.map { st ->
            StockItem(
                id = st.id,
                brandId = st.brandId,
                model = st.model,
                variant = st.variant,
                imei = st.imei,
                buyPrice = st.buyPrice,
                liftingId = st.liftingId,
                status = StockStatus.entries.firstOrNull { s -> s.name == st.status } ?: StockStatus.inStock,
                soldSaleId = st.soldSaleId,
                note = st.note,
                addedAtMillis = st.addedAtMillis,
                soldAtMillis = st.soldAtMillis
            )
        }

        val profile = data.shopProfile?.let {
            ShopProfile(
                shopName = it.shopName.ifBlank { "Firoza Enterprise" },
                ownerName = it.ownerName,
                shopPhone = it.shopPhone,
                activeMonth = it.activeMonth.ifBlank { "চলতি মাস" }
            )
        }

        val customers = data.customers.orEmpty().map { it.toDomain() }
        val staffMembers = data.staffMembers.orEmpty().map { it.toDomain() }
        val policyDocuments = data.policyDocuments.orEmpty().map { it.toDomain() }
        val bankReconciliations = data.bankReconciliations.orEmpty().map { it.toDomain() }
        val reminders = data.reminders.orEmpty().map { it.toDomain() }
        val auditLogs = data.auditLogs.orEmpty().map { it.toDomain() }
        val cashBookEntries = data.cashBookEntries.orEmpty().map { it.toDomain() }
        val appPreferences = data.appPreferences?.toDomain()

        val total = targets.size + incentives.size + claims.size + sales.size +
            policyNotes.size + dailySales.size + scanHistory.size + liftingBatches.size +
            offerActions.size + monthlyTargets.size + stockItems.size +
            customers.size + staffMembers.size + policyDocuments.size +
            bankReconciliations.size + reminders.size + cashBookEntries.size
        ParsedBackup(
            targets = targets,
            incentives = incentives,
            claims = claims,
            installmentSales = sales,
            policyNotes = policyNotes,
            dailySales = dailySales,
            scanHistory = scanHistory,
            liftingBatches = liftingBatches,
            offerActions = offerActions,
            monthlyTargets = monthlyTargets,
            stockItems = stockItems,
            shopProfile = profile,
            customers = customers,
            staffMembers = staffMembers,
            policyDocuments = policyDocuments,
            bankReconciliations = bankReconciliations,
            reminders = reminders,
            auditLogs = auditLogs,
            cashBookEntries = cashBookEntries,
            appPreferences = appPreferences,
            totalRecords = total,
            wasEncrypted = wasEncrypted
        )
    }

    suspend fun createJsonBackupFile(
        context: Context,
        targets: List<BrandTarget>,
        incentives: List<IncentiveRule>,
        claims: List<Claim>,
        sales: List<InstallmentSale>,
        policyNotes: List<BrandPolicyNote>,
        dailySales: List<DailySale>,
        scanHistory: List<ScanHistoryRecord> = emptyList(),
        liftingBatches: List<LiftingBatch> = emptyList(),
        offerActions: List<OfferAction> = emptyList(),
        monthlyTargets: List<MonthlyTargetSnapshot> = emptyList(),
        stockItems: List<StockItem> = emptyList(),
        shopProfile: ShopProfile? = null,
        customers: List<com.example.data.model.CustomerProfile> = emptyList(),
        staffMembers: List<com.example.data.model.StaffMember> = emptyList(),
        policyDocuments: List<com.example.data.model.PolicyDocument> = emptyList(),
        bankReconciliations: List<com.example.data.model.BankReconciliationEntry> = emptyList(),
        reminders: List<com.example.data.model.ReminderItem> = emptyList(),
        auditLogs: List<com.example.data.model.AuditLogEntry> = emptyList(),
        cashBookEntries: List<com.example.data.model.CashBookEntry> = emptyList(),
        appPreferences: com.example.data.model.AppPreferences? = null,
        appVersion: String,
        password: String? = null
    ): File = withContext(Dispatchers.IO) {
        val envelope = buildBackupEnvelope(
            targets = targets,
            incentives = incentives,
            claims = claims,
            sales = sales,
            policyNotes = policyNotes,
            dailySales = dailySales,
            scanHistory = scanHistory,
            liftingBatches = liftingBatches,
            offerActions = offerActions,
            monthlyTargets = monthlyTargets,
            stockItems = stockItems,
            shopProfile = shopProfile,
            customers = customers,
            staffMembers = staffMembers,
            policyDocuments = policyDocuments,
            bankReconciliations = bankReconciliations,
            reminders = reminders,
            auditLogs = auditLogs,
            cashBookEntries = cashBookEntries,
            appPreferences = appPreferences,
            appVersion = appVersion
        )
        val plain = jsonCodec.encodeToString(envelope)
        val isEnc = !password.isNullOrBlank()
        val finalContent = if (isEnc) SecurityUtils.encryptBackupJson(plain, password!!) else plain
        val prefix = if (isEnc) "firoza_secure_backup" else "firoza_backup"
        val file = File(backupDir(context), "${prefix}_${stamp()}.json")
        file.writeText(finalContent, Charsets.UTF_8)
        file
    }

    suspend fun createSyncPackageFile(
        context: Context,
        targets: List<BrandTarget>,
        incentives: List<IncentiveRule>,
        claims: List<Claim>,
        sales: List<InstallmentSale>,
        policyNotes: List<BrandPolicyNote>,
        dailySales: List<DailySale>,
        scanHistory: List<ScanHistoryRecord> = emptyList(),
        liftingBatches: List<LiftingBatch> = emptyList(),
        offerActions: List<OfferAction> = emptyList(),
        monthlyTargets: List<MonthlyTargetSnapshot> = emptyList(),
        stockItems: List<StockItem> = emptyList(),
        shopProfile: ShopProfile? = null,
        customers: List<com.example.data.model.CustomerProfile> = emptyList(),
        staffMembers: List<com.example.data.model.StaffMember> = emptyList(),
        policyDocuments: List<com.example.data.model.PolicyDocument> = emptyList(),
        bankReconciliations: List<com.example.data.model.BankReconciliationEntry> = emptyList(),
        reminders: List<com.example.data.model.ReminderItem> = emptyList(),
        auditLogs: List<com.example.data.model.AuditLogEntry> = emptyList(),
        cashBookEntries: List<com.example.data.model.CashBookEntry> = emptyList(),
        appPreferences: com.example.data.model.AppPreferences? = null,
        appVersion: String
    ): File = withContext(Dispatchers.IO) {
        val envelope = buildBackupEnvelope(
            targets = targets,
            incentives = incentives,
            claims = claims,
            sales = sales,
            policyNotes = policyNotes,
            dailySales = dailySales,
            scanHistory = scanHistory,
            liftingBatches = liftingBatches,
            offerActions = offerActions,
            monthlyTargets = monthlyTargets,
            stockItems = stockItems,
            shopProfile = shopProfile,
            customers = customers,
            staffMembers = staffMembers,
            policyDocuments = policyDocuments,
            bankReconciliations = bankReconciliations,
            reminders = reminders,
            auditLogs = auditLogs,
            cashBookEntries = cashBookEntries,
            appPreferences = appPreferences,
            appVersion = appVersion
        )
        val plain = jsonCodec.encodeToString(envelope)
        val file = File(backupDir(context), "firoza_sync_package_${stamp()}.json")
        file.writeText(plain, Charsets.UTF_8)
        file
    }

    suspend fun writeSafetySnapshotFile(
        context: Context,
        targets: List<BrandTarget>,
        incentives: List<IncentiveRule>,
        claims: List<Claim>,
        sales: List<InstallmentSale>,
        policyNotes: List<BrandPolicyNote>,
        dailySales: List<DailySale>,
        scanHistory: List<ScanHistoryRecord>,
        liftingBatches: List<LiftingBatch>,
        offerActions: List<OfferAction>,
        monthlyTargets: List<MonthlyTargetSnapshot>,
        stockItems: List<StockItem>,
        shopProfile: ShopProfile,
        customers: List<com.example.data.model.CustomerProfile> = emptyList(),
        staffMembers: List<com.example.data.model.StaffMember> = emptyList(),
        policyDocuments: List<com.example.data.model.PolicyDocument> = emptyList(),
        bankReconciliations: List<com.example.data.model.BankReconciliationEntry> = emptyList(),
        reminders: List<com.example.data.model.ReminderItem> = emptyList(),
        auditLogs: List<com.example.data.model.AuditLogEntry> = emptyList(),
        cashBookEntries: List<com.example.data.model.CashBookEntry> = emptyList(),
        appPreferences: com.example.data.model.AppPreferences? = null,
        appVersion: String,
        preRestore: Boolean
    ): File = withContext(Dispatchers.IO) {
        val envelope = buildBackupEnvelope(
            targets = targets,
            incentives = incentives,
            claims = claims,
            sales = sales,
            policyNotes = policyNotes,
            dailySales = dailySales,
            scanHistory = scanHistory,
            liftingBatches = liftingBatches,
            offerActions = offerActions,
            monthlyTargets = monthlyTargets,
            stockItems = stockItems,
            shopProfile = shopProfile,
            customers = customers,
            staffMembers = staffMembers,
            policyDocuments = policyDocuments,
            bankReconciliations = bankReconciliations,
            reminders = reminders,
            auditLogs = auditLogs,
            cashBookEntries = cashBookEntries,
            appPreferences = appPreferences,
            appVersion = appVersion
        )
        val content = jsonCodec.encodeToString(envelope)
        val dir = backupDir(context)
        val latest = File(dir, AUTO_LATEST_FILE)
        latest.writeText(content, Charsets.UTF_8)
        if (preRestore) {
            val preFile = File(dir, "pre_restore_snapshot_${stamp()}.json")
            preFile.writeText(content, Charsets.UTF_8)
            preFile
        } else {
            latest
        }
    }

    suspend fun getLatestSafetySnapshotText(context: Context): String? = withContext(Dispatchers.IO) {
        val dir = backupDir(context)
        val latest = File(dir, AUTO_LATEST_FILE)
        if (latest.exists() && latest.length() > 10L) {
            return@withContext latest.readText(Charsets.UTF_8)
        }
        val fallback = dir.listFiles { f ->
            f.isFile && f.name.startsWith("pre_restore_snapshot_") && f.name.endsWith(".json")
        }?.maxByOrNull { it.lastModified() }
        fallback?.takeIf { it.length() > 10L }?.readText(Charsets.UTF_8)
    }

    suspend fun hasSafetySnapshot(context: Context): Boolean = withContext(Dispatchers.IO) {
        val dir = backupDir(context)
        val latest = File(dir, AUTO_LATEST_FILE)
        if (latest.exists() && latest.length() > 10L) return@withContext true
        dir.listFiles { f ->
            f.isFile && f.name.startsWith("pre_restore_snapshot_") && f.name.endsWith(".json")
        }?.any { it.length() > 10L } == true
    }

    suspend fun createDatabaseCopyFile(context: Context): File = withContext(Dispatchers.IO) {
        val db = AppDatabase.getInstance(context)
        runCatching {
            val writable = db.openHelper.writableDatabase
            writable.query("PRAGMA wal_checkpoint(FULL)").close()
        }
        val dbFile = context.getDatabasePath(AppDatabase.DB_FILE_NAME)
        val dest = File(backupDir(context), "firoza_database_${stamp()}.db")
        if (dbFile.exists()) {
            dbFile.copyTo(dest, overwrite = true)
        } else {
            dest.createNewFile()
        }
        dest
    }

    suspend fun createCsvFile(
        context: Context,
        name: String,
        content: String
    ): File = withContext(Dispatchers.IO) {
        val file = File(backupDir(context), "${name}_${stamp()}.csv")
        file.writeText(content, Charsets.UTF_8)
        file
    }

    suspend fun readTextFromUri(context: Context, uri: Uri): String = withContext(Dispatchers.IO) {
        context.contentResolver.openInputStream(uri)?.use { stream ->
            stream.bufferedReader(Charsets.UTF_8).readText()
        } ?: throw IllegalStateException("ফাইলটি পড়া যায়নি।")
    }

    fun shareFile(
        context: Context,
        file: File,
        mimeType: String,
        text: String
    ) {
        val authority = "${context.packageName}.fileprovider"
        val uri = FileProvider.getUriForFile(context, authority, file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_TEXT, text)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(intent, text).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
    }
}
