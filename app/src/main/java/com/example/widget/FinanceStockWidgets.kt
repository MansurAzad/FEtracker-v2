package com.example.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.LocalSize
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import com.example.core.utils.Fmt

// =============================================================================
// ৪. লাইভ প্রফিট ও লস (P&L) সারসংক্ষেপ উইজেট
// =============================================================================
class ProfitLossWidget : GlanceAppWidget() {
    override val sizeMode: SizeMode = SizeMode.Exact

    override fun onCompositionError(
        context: Context,
        glanceId: GlanceId,
        appWidgetId: Int,
        throwable: Throwable
    ) {
        WidgetUiKit.showFallbackRemoteView(context, appWidgetId, "প্রফিট ও লস উইজেট লোড হয়নি")
    }

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val snap = WidgetSnapshotLoader.load(context)
        provideContent {
            ProfitLossContent(context, snap)
        }
    }
}

@Composable
private fun ProfitLossContent(context: Context, snap: WidgetSnapshot) {
    val palette = WidgetUiKit.palette(snap.appPrefs.themeMode)
    val openPnl = actionStartWidgetDestination(context, WidgetDestinations.PNL)

    WidgetShell(palette = palette) {
        WidgetHeaderRow(
            title = "লাইভ প্রফিট ও লস (P&L)",
            subtitle = snap.shopProfile.shopName,
            badgeText = if (snap.canViewProfitLoss && !snap.maskSensitive) {
                "মার্জিন ${Fmt.percent(snap.profitMarginPercent)}"
            } else {
                "সুরক্ষিত"
            },
            badgeColor = if (snap.canViewProfitLoss && !snap.maskSensitive) palette.success else palette.warning,
            badgeSoft = if (snap.canViewProfitLoss && !snap.maskSensitive) palette.successSoft else palette.warningSoft,
            palette = palette,
            onTitleClick = openPnl
        )
        Spacer(modifier = GlanceModifier.height(7.dp))

        if (!snap.canViewProfitLoss) {
            WidgetLockedCard(
                title = "রোল অনুমতি সীমিত",
                reason = "${snap.appPrefs.activeRole.labelBn} রোলে লাভ-ক্ষতির হিসাব দেখা অনুমোদিত নয়।",
                palette = palette,
                onOpenSettings = actionStartWidgetDestination(context, WidgetDestinations.CLOUD_SYNC)
            )
            return@WidgetShell
        }

        if (snap.maskSensitive) {
            WidgetLockedCard(
                title = "প্রাইভেসি মোড চালু (•••)",
                reason = "লাভের অঙ্ক লুকানো আছে — দেখতে উইজেট হাব থেকে মাস্ক বন্ধ করুন।",
                palette = palette,
                onOpenSettings = actionStartWidgetDestination(context, WidgetDestinations.WIDGET_HUB)
            )
            return@WidgetShell
        }

        val isLoss = snap.netProfit < -0.5
        Row(modifier = GlanceModifier.fillMaxWidth()) {
            WidgetMetricTile(
                label = if (isLoss) "নিট লস" else "নিট লাভ",
                value = Fmt.taka(snap.netProfit),
                valueColor = if (isLoss) palette.danger else palette.success,
                bgColor = if (isLoss) palette.dangerSoft else palette.successSoft,
                labelColor = palette.textSecondary,
                modifier = GlanceModifier.defaultWeight(),
                onClick = openPnl
            )
            Spacer(modifier = GlanceModifier.width(6.dp))
            WidgetMetricTile(
                label = "প্রোডাক্ট লাভ",
                value = WidgetSnapshotLoader.compactTaka(snap.grossProductProfit),
                valueColor = palette.primary,
                bgColor = palette.surface,
                labelColor = palette.textSecondary,
                modifier = GlanceModifier.defaultWeight(),
                onClick = openPnl
            )
        }
        Spacer(modifier = GlanceModifier.height(6.dp))
        Row(
            modifier = GlanceModifier
                .fillMaxWidth()
                .background(palette.surface)
                .cornerRadius(10.dp)
                .padding(horizontal = 9.dp, vertical = 6.dp)
                .clickable(openPnl),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "লিফটিং/অফার: ${WidgetSnapshotLoader.compactTaka(snap.liftingAdjustmentNet + snap.actionDirectNet)}",
                style = TextStyle(color = palette.textPrimary, fontSize = 10.sp, fontWeight = FontWeight.Bold),
                modifier = GlanceModifier.defaultWeight(),
                maxLines = 1
            )
            if (snap.missingCostEntriesCount > 0) {
                Text(
                    text = "কেনা দাম নেই: ${snap.missingCostEntriesCount}টি",
                    style = TextStyle(color = palette.warning, fontSize = 10.sp, fontWeight = FontWeight.Bold),
                    maxLines = 1
                )
            } else {
                Text(
                    text = "সব দাম যুক্ত ✓",
                    style = TextStyle(color = palette.success, fontSize = 10.sp, fontWeight = FontWeight.Bold),
                    maxLines = 1
                )
            }
        }
    }
}

class ProfitLossWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = ProfitLossWidget()
}

// =============================================================================
// ৫. কিস্তি (EMI) ও পার্টনার বকেয়া অ্যালার্ট উইজেট
// =============================================================================
class InstallmentAlertWidget : GlanceAppWidget() {
    override val sizeMode: SizeMode = SizeMode.Exact

    override fun onCompositionError(
        context: Context,
        glanceId: GlanceId,
        appWidgetId: Int,
        throwable: Throwable
    ) {
        WidgetUiKit.showFallbackRemoteView(context, appWidgetId, "কিস্তি বকেয়া উইজেট লোড হয়নি")
    }

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val snap = WidgetSnapshotLoader.load(context)
        provideContent {
            InstallmentAlertContent(context, snap)
        }
    }
}

@Composable
private fun InstallmentAlertContent(context: Context, snap: WidgetSnapshot) {
    val palette = WidgetUiKit.palette(snap.appPrefs.themeMode)
    val size = LocalSize.current
    val openInstallments = actionStartWidgetDestination(context, WidgetDestinations.INSTALLMENTS)
    val maxRows = if (size.height >= 190.dp) 2 else 1

    WidgetShell(palette = palette) {
        WidgetHeaderRow(
            title = "কিস্তি (EMI) ও পার্টনার অ্যালার্ট",
            subtitle = "অপেক্ষমাণ ফাইল: ${snap.pendingInstallmentCount}টি",
            badgeText = if (snap.overdueInstallmentCount > 0) "ওভারডিউ ${snap.overdueInstallmentCount}টি" else "স্বাভাবিক",
            badgeColor = if (snap.overdueInstallmentCount > 0) palette.danger else palette.success,
            badgeSoft = if (snap.overdueInstallmentCount > 0) palette.dangerSoft else palette.successSoft,
            palette = palette,
            onTitleClick = openInstallments
        )
        Spacer(modifier = GlanceModifier.height(7.dp))

        if (!snap.isActiveAccount) {
            WidgetLockedCard(
                title = "অ্যাকাউন্ট বন্ধ আছে",
                reason = "কিস্তি ও সেটেলমেন্ট দেখতে অ্যাকাউন্ট সক্রিয় করুন।",
                palette = palette,
                onOpenSettings = actionStartWidgetDestination(context, WidgetDestinations.CLOUD_SYNC)
            )
            return@WidgetShell
        }

        Row(modifier = GlanceModifier.fillMaxWidth()) {
            WidgetMetricTile(
                label = "বাকি পাওনা",
                value = WidgetSnapshotLoader.compactTaka(snap.totalPartnerOutstanding),
                valueColor = if (snap.overdueInstallmentCount > 0) palette.danger else palette.warning,
                bgColor = palette.surface,
                labelColor = palette.textSecondary,
                modifier = GlanceModifier.defaultWeight(),
                onClick = openInstallments
            )
            Spacer(modifier = GlanceModifier.width(5.dp))
            WidgetMetricTile(
                label = "ব্যাংক জমা",
                value = WidgetSnapshotLoader.compactTaka(snap.totalPartnerReceived),
                valueColor = palette.success,
                bgColor = palette.surface,
                labelColor = palette.textSecondary,
                modifier = GlanceModifier.defaultWeight(),
                onClick = openInstallments
            )
            Spacer(modifier = GlanceModifier.width(5.dp))
            WidgetMetricTile(
                label = "মোট পাওনা",
                value = WidgetSnapshotLoader.compactTaka(snap.totalPartnerDue),
                valueColor = palette.info,
                bgColor = palette.surface,
                labelColor = palette.textSecondary,
                modifier = GlanceModifier.defaultWeight(),
                onClick = openInstallments
            )
        }

        Spacer(modifier = GlanceModifier.height(6.dp))

        if (snap.urgentInstallments.isEmpty()) {
            BoxRowBanner(
                text = "কোনো বকেয়া পার্টনার সেটেলমেন্ট বাকি নেই ✓",
                textColor = palette.success,
                bgColor = palette.successSoft,
                onClick = openInstallments
            )
        } else {
            snap.urgentInstallments.take(maxRows).forEach { row ->
                Row(
                    modifier = GlanceModifier
                        .fillMaxWidth()
                        .background(if (row.isOverdue) palette.dangerSoft else palette.surface)
                        .cornerRadius(10.dp)
                        .padding(horizontal = 8.dp, vertical = 5.dp)
                        .clickable(openInstallments),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${row.customerName} (${row.model})",
                        style = TextStyle(
                            color = palette.textPrimary,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        modifier = GlanceModifier.defaultWeight(),
                        maxLines = 1
                    )
                    Spacer(modifier = GlanceModifier.width(6.dp))
                    Text(
                        text = WidgetSnapshotLoader.compactTaka(row.outstandingAmount),
                        style = TextStyle(
                            color = if (row.isOverdue) palette.danger else palette.warning,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        maxLines = 1
                    )
                }
                Spacer(modifier = GlanceModifier.height(4.dp))
            }
        }
    }
}

class InstallmentAlertWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = InstallmentAlertWidget()
}

// =============================================================================
// ৬. ক্যাশ বুক ও হাতে থাকা নগদ উইজেট
// =============================================================================
class CashBookWidget : GlanceAppWidget() {
    override val sizeMode: SizeMode = SizeMode.Exact

    override fun onCompositionError(
        context: Context,
        glanceId: GlanceId,
        appWidgetId: Int,
        throwable: Throwable
    ) {
        WidgetUiKit.showFallbackRemoteView(context, appWidgetId, "ক্যাশ বুক উইজেট লোড হয়নি")
    }

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val snap = WidgetSnapshotLoader.load(context)
        provideContent {
            CashBookContent(context, snap)
        }
    }
}

@Composable
private fun CashBookContent(context: Context, snap: WidgetSnapshot) {
    val palette = WidgetUiKit.palette(snap.appPrefs.themeMode)
    val openCashBook = actionStartWidgetDestination(context, WidgetDestinations.CASH_BOOK)

    WidgetShell(palette = palette) {
        WidgetHeaderRow(
            title = "ক্যাশ বুক ও নগদ",
            subtitle = "মোট এন্ট্রি: ${snap.totalCashEntriesCount}টি",
            badgeText = "+ এন্ট্রি",
            badgeColor = palette.onPrimary,
            badgeSoft = palette.primary,
            palette = palette,
            onTitleClick = openCashBook
        )
        Spacer(modifier = GlanceModifier.height(7.dp))

        if (!snap.canViewCashBook) {
            WidgetLockedCard(
                title = "ক্যাশ বুক অনুমতি নেই",
                reason = "${snap.appPrefs.activeRole.labelBn} রোলে ক্যাশ বুক দেখা অনুমোদিত নয়।",
                palette = palette,
                onOpenSettings = actionStartWidgetDestination(context, WidgetDestinations.CLOUD_SYNC)
            )
            return@WidgetShell
        }

        if (snap.maskSensitive) {
            WidgetLockedCard(
                title = "ব্যালেন্স গোপন (•••)",
                reason = "প্রাইভেসি মোড চালু আছে — উইজেট হাব থেকে আনলক করুন।",
                palette = palette,
                onOpenSettings = actionStartWidgetDestination(context, WidgetDestinations.WIDGET_HUB)
            )
            return@WidgetShell
        }

        Column(
            modifier = GlanceModifier
                .fillMaxWidth()
                .background(palette.primarySoft)
                .cornerRadius(12.dp)
                .padding(horizontal = 10.dp, vertical = 7.dp)
                .clickable(openCashBook)
        ) {
            Text(
                text = "হাতে থাকা ক্যাশ ব্যালেন্স",
                style = TextStyle(color = palette.textSecondary, fontSize = 10.sp),
                maxLines = 1
            )
            Text(
                text = Fmt.taka(snap.cashBookBalance),
                style = TextStyle(
                    color = if (snap.cashBookBalance < 0) palette.danger else palette.primary,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                ),
                maxLines = 1
            )
        }

        Spacer(modifier = GlanceModifier.height(6.dp))

        Row(modifier = GlanceModifier.fillMaxWidth()) {
            WidgetMetricTile(
                label = "আজ জমা (+)",
                value = WidgetSnapshotLoader.compactTaka(snap.todayCashIn),
                valueColor = palette.success,
                bgColor = palette.surface,
                labelColor = palette.textSecondary,
                modifier = GlanceModifier.defaultWeight(),
                onClick = openCashBook
            )
            Spacer(modifier = GlanceModifier.width(6.dp))
            WidgetMetricTile(
                label = "আজ খরচ (-)",
                value = WidgetSnapshotLoader.compactTaka(snap.todayCashOut),
                valueColor = palette.danger,
                bgColor = palette.surface,
                labelColor = palette.textSecondary,
                modifier = GlanceModifier.defaultWeight(),
                onClick = openCashBook
            )
        }
    }
}

class CashBookWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = CashBookWidget()
}

// =============================================================================
// ৭. লাইভ স্টক ও ইনভেন্টরি কাউন্টার উইজেট
// =============================================================================
class StockCounterWidget : GlanceAppWidget() {
    override val sizeMode: SizeMode = SizeMode.Exact

    override fun onCompositionError(
        context: Context,
        glanceId: GlanceId,
        appWidgetId: Int,
        throwable: Throwable
    ) {
        WidgetUiKit.showFallbackRemoteView(context, appWidgetId, "স্টক কাউন্টার উইজেট লোড হয়নি")
    }

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val snap = WidgetSnapshotLoader.load(context)
        provideContent {
            StockCounterContent(context, snap)
        }
    }
}

@Composable
private fun StockCounterContent(context: Context, snap: WidgetSnapshot) {
    val palette = WidgetUiKit.palette(snap.appPrefs.themeMode)
    val openStock = actionStartWidgetDestination(context, WidgetDestinations.STOCK)

    WidgetShell(palette = palette) {
        WidgetHeaderRow(
            title = "লাইভ স্টক ও IMEI",
            subtitle = "বিক্রি: ${Fmt.qty(snap.soldStockCount)} পিস",
            badgeText = "${Fmt.qty(snap.inStockCount)} পিস",
            badgeColor = palette.primary,
            badgeSoft = palette.primarySoft,
            palette = palette,
            onTitleClick = openStock
        )
        Spacer(modifier = GlanceModifier.height(6.dp))

        if (!snap.isActiveAccount) {
            WidgetLockedCard(
                title = "অ্যাকাউন্ট লক করা",
                reason = "স্টক দেখতে অ্যাকাউন্ট সক্রিয় থাকতে হবে।",
                palette = palette,
                onOpenSettings = actionStartWidgetDestination(context, WidgetDestinations.CLOUD_SYNC)
            )
            return@WidgetShell
        }

        Row(modifier = GlanceModifier.fillMaxWidth()) {
            WidgetMetricTile(
                label = "ইন-স্টক",
                value = "${Fmt.qty(snap.inStockCount)} পিস",
                valueColor = palette.primary,
                bgColor = palette.surface,
                labelColor = palette.textSecondary,
                modifier = GlanceModifier.defaultWeight(),
                onClick = openStock
            )
            Spacer(modifier = GlanceModifier.width(6.dp))
            WidgetMetricTile(
                label = if (snap.canViewProfitLoss && !snap.maskSensitive) "স্টক মূল্য" else "বিক্রি সম্পন্ন",
                value = if (snap.canViewProfitLoss && !snap.maskSensitive) {
                    WidgetSnapshotLoader.compactTaka(snap.inStockValue)
                } else {
                    "${Fmt.qty(snap.soldStockCount)} পিস"
                },
                valueColor = palette.info,
                bgColor = palette.surface,
                labelColor = palette.textSecondary,
                modifier = GlanceModifier.defaultWeight(),
                onClick = openStock
            )
        }

        Spacer(modifier = GlanceModifier.height(6.dp))

        val topBrandLine = snap.topStockBrands
            .take(3)
            .joinToString(" • ") { "${it.brandName}: ${it.inStockCount}" }

        Row(modifier = GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = topBrandLine.ifBlank { "স্টক খালি" },
                style = TextStyle(color = palette.textSecondary, fontSize = 10.sp),
                modifier = GlanceModifier.defaultWeight(),
                maxLines = 1
            )
            Spacer(modifier = GlanceModifier.width(6.dp))
            WidgetActionPill(
                label = "+ মাল্টি স্টক",
                bgColor = palette.primarySoft,
                textColor = palette.primary,
                onClick = actionStartWidgetDestination(context, WidgetDestinations.BULK_STOCK),
                verticalPadding = 5.dp
            )
        }
    }
}

class StockCounterWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = StockCounterWidget()
}

@Composable
private fun BoxRowBanner(
    text: String,
    textColor: androidx.glance.unit.ColorProvider,
    bgColor: androidx.glance.unit.ColorProvider,
    onClick: androidx.glance.action.Action
) {
    Row(
        modifier = GlanceModifier
            .fillMaxWidth()
            .background(bgColor)
            .cornerRadius(10.dp)
            .padding(horizontal = 9.dp, vertical = 6.dp)
            .clickable(onClick)
    ) {
        Text(
            text = text,
            style = TextStyle(color = textColor, fontSize = 11.sp, fontWeight = FontWeight.Bold),
            maxLines = 1
        )
    }
}
