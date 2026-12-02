package com.example.data.backup

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import com.example.core.utils.Fmt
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
import com.example.data.model.OfferAction
import com.example.data.model.OfferActionCategory
import com.example.data.model.OfferActionStatus
import com.example.data.model.ScanHistoryRecord
import com.example.data.model.SettlementReceipt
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
    val liftingId: String = ""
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
    val liftingId: String = ""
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
    val offerActions: List<OfferActionDto>? = null
)

@Serializable
data class BackupEnvelopeDto(
    val app: String? = null,
    val backupFormatVersion: Int? = null,
    val appVersion: String? = null,
    val exportedAt: String? = null,
    val counts: Map<String, Int>? = null,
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
    val totalRecords: Int
)

object BackupService {
    const val APP_ID = "firoza_incentive_tracker"
    const val BACKUP_FORMAT_VERSION = 1

    private val jsonCodec = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    private fun stamp(): String =
        LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmm"))

    private fun backupDir(context: Context): File {
        val dir = File(context.filesDir, "backups")
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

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
                    liftingId = s.liftingId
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
                    liftingId = d.liftingId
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
            }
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
            "offerActions" to offerActions.size
        )

        return BackupEnvelopeDto(
            app = APP_ID,
            backupFormatVersion = BACKUP_FORMAT_VERSION,
            appVersion = appVersion,
            exportedAt = Fmt.dateIso(System.currentTimeMillis()),
            counts = counts,
            data = data
        )
    }

    fun parseAndValidateBackup(rawJson: String): Result<ParsedBackup> = runCatching {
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
                liftingId = s.liftingId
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
                liftingId = d.liftingId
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

        val total = targets.size + incentives.size + claims.size + sales.size +
            policyNotes.size + dailySales.size + scanHistory.size + liftingBatches.size + offerActions.size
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
            totalRecords = total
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
            appVersion = appVersion
        )
        val content = jsonCodec.encodeToString(envelope)
        val file = File(backupDir(context), "firoza_backup_${stamp()}.json")
        file.writeText(content, Charsets.UTF_8)
        file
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
