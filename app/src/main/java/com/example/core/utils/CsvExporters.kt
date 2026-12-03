package com.example.core.utils

import com.example.core.analytics.LiftingPnL
import com.example.core.analytics.OfferActionPnL
import com.example.core.analytics.ProductModelPnL
import com.example.core.constants.brandById
import com.example.data.model.AuditLogEntry
import com.example.data.model.BankReconciliationEntry
import com.example.data.model.CashBookEntry
import com.example.data.model.CashEntryType
import com.example.data.model.CustomerProfile
import com.example.data.model.DailySale
import com.example.data.model.InstallmentSale
import com.example.data.model.ScanHistoryRecord

object CsvExporters {
    private fun esc(v: String): String = "\"${v.replace("\"", "\"\"")}\""

    fun dailySalesCsv(dailySales: List<DailySale>): String {
        val header = "Date,Brand,Model,IMEI,Qty,Unit Price,Total Amount,Payment Method,Customer,Phone,Note"
        val rows = mutableListOf(header)
        for (d in dailySales) {
            rows.add(
                listOf(
                    Fmt.dateShortIso(d.saleDateMillis),
                    brandById(d.brandId).name,
                    esc(d.model),
                    d.imei,
                    d.quantity.toString(),
                    Fmt.formatSimpleNumber(d.unitPrice),
                    Fmt.formatSimpleNumber(d.totalAmount),
                    esc(d.paymentMethod),
                    esc(d.customerName),
                    d.customerPhone,
                    esc(d.note)
                ).joinToString(",")
            )
        }
        return rows.joinToString("\n")
    }

    fun installmentCsv(installmentSales: List<InstallmentSale>): String {
        val header = "Sale Date,Brand,Partner,Customer,Phone,Model,IMEI," +
            "Total Price,Down Payment,Receivable From Company," +
            "Received From Company,Still Pending,Status," +
            "Expected Settlement,Date Received,Bank Reference," +
            "Days Outstanding,Application ID"
        val rows = mutableListOf(header)
        for (s in installmentSales) {
            val lastRef = s.receipts.lastOrNull()?.bankReference.orEmpty()
            val lastDate = s.receipts.lastOrNull()?.let { Fmt.dateShortIso(it.dateMillis) }.orEmpty()
            val partnerLabel = if (s.partnerId == "other") s.customPartnerName else s.partnerId
            rows.add(
                listOf(
                    Fmt.dateShortIso(s.saleDateMillis),
                    s.brandId,
                    partnerLabel,
                    esc(s.customerName),
                    s.customerPhone,
                    esc(s.model),
                    s.imei,
                    Fmt.formatSimpleNumber(s.totalPrice),
                    Fmt.formatSimpleNumber(s.downPayment),
                    Fmt.formatSimpleNumber(s.partnerDue),
                    Fmt.formatSimpleNumber(s.partnerReceived),
                    Fmt.formatSimpleNumber(s.partnerOutstanding),
                    s.status().labelEn,
                    s.expectedSettlementDateMillis?.let { Fmt.dateShortIso(it) }.orEmpty(),
                    lastDate,
                    esc(lastRef),
                    if (s.isSettled) "0" else s.daysSinceSale().toString(),
                    esc(s.partnerApplicationId)
                ).joinToString(",")
            )
        }
        return rows.joinToString("\n")
    }

    fun scanHistoryCsv(scanHistory: List<ScanHistoryRecord>): String {
        val header = "Date,Code,Format,Type,Signal,Status,Detail"
        val rows = mutableListOf(header)
        for (item in scanHistory) {
            rows.add(
                listOf(
                    Fmt.dateShortIso(item.scannedAtMillis),
                    esc(item.rawValue),
                    esc(item.formatName),
                    esc(item.semanticType),
                    item.signalName,
                    esc(item.headlineBn),
                    esc(item.detailBn)
                ).joinToString(",")
            )
        }
        return rows.joinToString("\n")
    }

    fun profitLossCsv(
        productModelPnLs: List<ProductModelPnL>,
        liftingPnLs: List<LiftingPnL>,
        offerActionPnLs: List<OfferActionPnL>
    ): String {
        val rows = mutableListOf<String>()
        rows.add("Section,Brand,Title/Model,Qty,Revenue/Expected,Cost/Invested,Bonus/Rebate,Net Profit/Loss,Status/Note")
        for (p in productModelPnLs) {
            rows.add(
                listOf(
                    "Product",
                    brandById(p.brandId).name,
                    esc(p.modelName),
                    p.totalQty.toString(),
                    Fmt.formatSimpleNumber(p.totalRevenue),
                    Fmt.formatSimpleNumber(p.totalCost),
                    "0",
                    Fmt.formatSimpleNumber(p.netProfit),
                    esc(if (p.missingCostQty > 0) "${p.missingCostQty} missing cost" else "Tracked")
                ).joinToString(",")
            )
        }
        for (l in liftingPnLs) {
            rows.add(
                listOf(
                    "Lifting",
                    brandById(l.batch.brandId).name,
                    esc(l.batch.title),
                    "${l.totalSoldQty}/${l.batch.liftedQty}",
                    Fmt.formatSimpleNumber(l.totalRevenue),
                    Fmt.formatSimpleNumber(l.batch.netInvestment),
                    Fmt.formatSimpleNumber(l.batch.instantRebate + l.batch.claimedBonus),
                    Fmt.formatSimpleNumber(l.soldUnitsNetProfit),
                    esc(l.batch.status.labelBn)
                ).joinToString(",")
            )
        }
        for (a in offerActionPnLs) {
            rows.add(
                listOf(
                    "Action",
                    brandById(a.action.brandId).name,
                    esc(a.action.title),
                    "${a.effectiveAchievedQty}/${a.action.targetQty}",
                    Fmt.formatSimpleNumber(a.action.expectedRewardAmount),
                    Fmt.formatSimpleNumber(a.action.actionCost),
                    Fmt.formatSimpleNumber(a.action.receivedRewardAmount),
                    Fmt.formatSimpleNumber(a.combinedActionNetProfit),
                    esc(a.outcomeSummaryBn)
                ).joinToString(",")
            )
        }
        return rows.joinToString("\n")
    }

    fun cashBookCsv(
        entries: List<CashBookEntry>,
        dailySales: List<DailySale>,
        installmentSales: List<InstallmentSale>,
        includeSalesAuto: Boolean = true
    ): String {
        val rows = mutableListOf("Date,Source,Type,Category,Amount,Method,Party/Ref,Note")
        entries.forEach { e ->
            rows.add(
                listOf(
                    Fmt.dateShortIso(e.entryDateMillis),
                    "Manual",
                    if (e.type == CashEntryType.CASH_IN) "IN" else "OUT",
                    esc(e.category),
                    Fmt.formatSimpleNumber(e.amount),
                    esc(e.paymentMethod),
                    esc(e.partyOrRef),
                    esc(e.note)
                ).joinToString(",")
            )
        }
        if (includeSalesAuto) {
            dailySales.forEach { d ->
                rows.add(
                    listOf(
                        Fmt.dateShortIso(d.saleDateMillis),
                        "DailySale",
                        "IN",
                        "Handset Sale",
                        Fmt.formatSimpleNumber(d.totalAmount),
                        esc(d.paymentMethod),
                        esc(d.customerName.ifBlank { d.model }),
                        esc(d.model)
                    ).joinToString(",")
                )
            }
            installmentSales.forEach { s ->
                if (s.downPayment > 0) {
                    rows.add(
                        listOf(
                            Fmt.dateShortIso(s.saleDateMillis),
                            "EMIDown",
                            "IN",
                            "EMI Down Payment",
                            Fmt.formatSimpleNumber(s.downPayment),
                            esc(s.downPaymentMethod),
                            esc(s.customerName),
                            esc(s.model)
                        ).joinToString(",")
                    )
                }
                s.receipts.forEach { r ->
                    rows.add(
                        listOf(
                            Fmt.dateShortIso(r.dateMillis),
                            "EMISettlement",
                            "IN",
                            "Partner Settlement",
                            Fmt.formatSimpleNumber(r.amount),
                            "Bank/MFS",
                            esc(r.bankReference.ifBlank { s.customerName }),
                            esc(r.note)
                        ).joinToString(",")
                    )
                }
            }
        }
        return rows.joinToString("\n")
    }

    fun auditLogCsv(logs: List<AuditLogEntry>): String {
        val rows = mutableListOf("Timestamp,Action,Entity,EntityId,Actor,Role,Summary")
        logs.forEach { log ->
            rows.add(
                listOf(
                    Fmt.dateTime(log.createdAtMillis),
                    log.actionType.name,
                    esc(log.entityType),
                    esc(log.entityId),
                    esc(log.actorName),
                    esc(log.actorRole),
                    esc(log.summary)
                ).joinToString(",")
            )
        }
        return rows.joinToString("\n")
    }

    fun customersCsv(
        profiles: List<CustomerProfile>,
        dailySales: List<DailySale>,
        installmentSales: List<InstallmentSale>
    ): String {
        val rows = mutableListOf("Name,Phone,Address,NID/ID,Purchase Count,Total Spent,Pending EMI,Note")
        val phoneToDaily = dailySales.groupBy { it.customerPhone.trim().ifBlank { it.customerName.trim().lowercase() } }
        val phoneToEmi = installmentSales.groupBy { it.customerPhone.trim().ifBlank { it.customerName.trim().lowercase() } }
        val keys = (profiles.map { it.phone.trim().ifBlank { it.name.trim().lowercase() } } +
            phoneToDaily.keys + phoneToEmi.keys).filter { it.isNotBlank() }.distinct()
        keys.forEach { k ->
            val p = profiles.firstOrNull {
                (it.phone.trim().isNotBlank() && it.phone.trim() == k) || it.name.trim().lowercase() == k
            }
            val ds = phoneToDaily[k].orEmpty()
            val es = phoneToEmi[k].orEmpty()
            val name = p?.name?.takeIf { it.isNotBlank() }
                ?: ds.firstOrNull()?.customerName?.takeIf { it.isNotBlank() }
                ?: es.firstOrNull()?.customerName.orEmpty()
            val phone = p?.phone?.takeIf { it.isNotBlank() }
                ?: ds.firstOrNull()?.customerPhone?.takeIf { it.isNotBlank() }
                ?: es.firstOrNull()?.customerPhone.orEmpty()
            val totalSpent = ds.sumOf { it.totalAmount } + es.sumOf { it.totalPrice }
            val pending = es.sumOf { it.partnerOutstanding }
            rows.add(
                listOf(
                    esc(name),
                    esc(phone),
                    esc(p?.address.orEmpty()),
                    esc(p?.nidOrId.orEmpty()),
                    (ds.size + es.size).toString(),
                    Fmt.formatSimpleNumber(totalSpent),
                    Fmt.formatSimpleNumber(pending),
                    esc(p?.creditNote.orEmpty())
                ).joinToString(",")
            )
        }
        return rows.joinToString("\n")
    }

    fun reconciliationCsv(entries: List<BankReconciliationEntry>): String {
        val rows = mutableListOf("Date,SourceType,Partner/Bank,BankRef,Expected,BankAmount,Difference,Status,Note")
        entries.forEach { e ->
            rows.add(
                listOf(
                    Fmt.dateShortIso(e.entryDateMillis),
                    esc(e.sourceType),
                    esc(e.partnerOrBank),
                    esc(e.bankReference),
                    Fmt.formatSimpleNumber(e.expectedAmount),
                    Fmt.formatSimpleNumber(e.bankAmount),
                    Fmt.formatSimpleNumber(e.differenceAmount),
                    e.status.name,
                    esc(e.note)
                ).joinToString(",")
            )
        }
        return rows.joinToString("\n")
    }
}
