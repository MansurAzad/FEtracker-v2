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
// ১. আজকের বিক্রি ও কুইক অ্যাকশন উইজেট
// =============================================================================
class TodaySalesQuickWidget : GlanceAppWidget() {
    override val sizeMode: SizeMode = SizeMode.Exact

    override fun onCompositionError(
        context: Context,
        glanceId: GlanceId,
        appWidgetId: Int,
        throwable: Throwable
    ) {
        WidgetUiKit.showFallbackRemoteView(context, appWidgetId, "আজকের বিক্রি উইজেট লোড হয়নি")
    }

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val snap = WidgetSnapshotLoader.load(context)
        provideContent {
            TodaySalesQuickContent(context, snap)
        }
    }
}

@Composable
private fun TodaySalesQuickContent(context: Context, snap: WidgetSnapshot) {
    val palette = WidgetUiKit.palette(snap.appPrefs.themeMode)
    val size = LocalSize.current
    val compact = size.height < 130.dp

    WidgetShell(palette = palette) {
        WidgetHeaderRow(
            title = "আজকের বিক্রি ও কুইক অ্যাকশন",
            subtitle = snap.shopProfile.shopName,
            badgeText = "মোট ${WidgetSnapshotLoader.compactTaka(snap.todayCombinedAmount)}",
            badgeColor = palette.primary,
            badgeSoft = palette.primarySoft,
            palette = palette,
            onTitleClick = actionStartWidgetDestination(context, WidgetDestinations.DASHBOARD)
        )
        Spacer(modifier = GlanceModifier.height(8.dp))

        if (!snap.isActiveAccount) {
            WidgetLockedCard(
                title = "অ্যাকাউন্ট সাময়িকভাবে বন্ধ",
                reason = "অ্যাডমিন অ্যাকাউন্টটি পুনরায় চালু করলে ডেটা দেখা যাবে।",
                palette = palette,
                onOpenSettings = actionStartWidgetDestination(context, WidgetDestinations.CLOUD_SYNC)
            )
            return@WidgetShell
        }

        Row(modifier = GlanceModifier.fillMaxWidth()) {
            WidgetMetricTile(
                label = "আজকের নগদ (${snap.todayDailyQty} পিস)",
                value = Fmt.taka(snap.todayDailyAmount),
                valueColor = palette.success,
                bgColor = palette.surface,
                labelColor = palette.textSecondary,
                modifier = GlanceModifier.defaultWeight(),
                onClick = actionStartWidgetDestination(context, WidgetDestinations.ADD_DAILY_SALE)
            )
            Spacer(modifier = GlanceModifier.width(6.dp))
            WidgetMetricTile(
                label = "আজকের কিস্তি (${snap.todayEmiCount}টি)",
                value = Fmt.taka(snap.todayEmiAmount),
                valueColor = palette.info,
                bgColor = palette.surface,
                labelColor = palette.textSecondary,
                modifier = GlanceModifier.defaultWeight(),
                onClick = actionStartWidgetDestination(context, WidgetDestinations.INSTALLMENTS)
            )
        }

        if (!compact) {
            Spacer(modifier = GlanceModifier.height(8.dp))
        } else {
            Spacer(modifier = GlanceModifier.height(6.dp))
        }

        Row(modifier = GlanceModifier.fillMaxWidth()) {
            WidgetActionPill(
                label = "স্ক্যান",
                bgColor = palette.primary,
                textColor = palette.onPrimary,
                onClick = actionStartWidgetDestination(context, WidgetDestinations.SCANNER),
                modifier = GlanceModifier.defaultWeight()
            )
            Spacer(modifier = GlanceModifier.width(5.dp))
            WidgetActionPill(
                label = "+ বিক্রি",
                bgColor = palette.successSoft,
                textColor = palette.success,
                onClick = actionStartWidgetDestination(context, WidgetDestinations.ADD_DAILY_SALE),
                modifier = GlanceModifier.defaultWeight()
            )
            Spacer(modifier = GlanceModifier.width(5.dp))
            WidgetActionPill(
                label = "মাল্টি",
                bgColor = palette.infoSoft,
                textColor = palette.info,
                onClick = actionStartWidgetDestination(context, WidgetDestinations.MULTI_SALE),
                modifier = GlanceModifier.defaultWeight()
            )
            Spacer(modifier = GlanceModifier.width(5.dp))
            WidgetActionPill(
                label = "+ কিস্তি",
                bgColor = palette.warningSoft,
                textColor = palette.warning,
                onClick = actionStartWidgetDestination(context, WidgetDestinations.ADD_INSTALLMENT),
                modifier = GlanceModifier.defaultWeight()
            )
        }
    }
}

class TodaySalesQuickWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = TodaySalesQuickWidget()
}

// =============================================================================
// ২. মাসিক ব্র্যান্ড টার্গেট ট্র্যাকার উইজেট
// =============================================================================
class MonthlyTargetWidget : GlanceAppWidget() {
    override val sizeMode: SizeMode = SizeMode.Exact

    override fun onCompositionError(
        context: Context,
        glanceId: GlanceId,
        appWidgetId: Int,
        throwable: Throwable
    ) {
        WidgetUiKit.showFallbackRemoteView(context, appWidgetId, "মাসিক টার্গেট উইজেট লোড হয়নি")
    }

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val snap = WidgetSnapshotLoader.load(context)
        provideContent {
            MonthlyTargetContent(context, snap)
        }
    }
}

@Composable
private fun MonthlyTargetContent(context: Context, snap: WidgetSnapshot) {
    val palette = WidgetUiKit.palette(snap.appPrefs.themeMode)
    val size = LocalSize.current
    val maxBrands = when {
        size.height >= 220.dp -> 4
        size.height >= 155.dp -> 3
        else -> 2
    }

    val pctText = if (snap.totalTargetQty > 0) {
        Fmt.percent(snap.overallTargetProgress * 100.0)
    } else {
        "০%"
    }

    WidgetShell(palette = palette) {
        WidgetHeaderRow(
            title = "মাসিক টার্গেট ট্র্যাকার",
            subtitle = snap.shopProfile.activeMonth,
            badgeText = "$pctText (${snap.totalAchievedQty}/${snap.totalTargetQty})",
            badgeColor = palette.primary,
            badgeSoft = palette.primarySoft,
            palette = palette,
            onTitleClick = actionStartWidgetDestination(context, WidgetDestinations.TARGETS)
        )
        Spacer(modifier = GlanceModifier.height(6.dp))

        if (!snap.isActiveAccount) {
            WidgetLockedCard(
                title = "অ্যাকাউন্ট লক করা",
                reason = "টার্গেট ডেটা দেখতে অ্যাকাউন্ট সক্রিয় থাকতে হবে।",
                palette = palette,
                onOpenSettings = actionStartWidgetDestination(context, WidgetDestinations.CLOUD_SYNC)
            )
            return@WidgetShell
        }

        Column(
            modifier = GlanceModifier
                .fillMaxWidth()
                .background(palette.surface)
                .cornerRadius(12.dp)
                .padding(horizontal = 10.dp, vertical = 7.dp)
                .clickable(actionStartWidgetDestination(context, WidgetDestinations.TARGETS))
        ) {
            Row(
                modifier = GlanceModifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "মোট অর্জন: ${Fmt.qty(snap.totalAchievedQty)} / ${Fmt.qty(snap.totalTargetQty)} পিস",
                    style = TextStyle(color = palette.textPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold),
                    modifier = GlanceModifier.defaultWeight(),
                    maxLines = 1
                )
                Text(
                    text = WidgetSnapshotLoader.compactTaka(snap.totalAchievedAmount),
                    style = TextStyle(color = palette.primary, fontSize = 11.sp, fontWeight = FontWeight.Bold),
                    maxLines = 1
                )
            }
            Spacer(modifier = GlanceModifier.height(5.dp))
            WidgetProgressBar(
                progress = snap.overallTargetProgress,
                color = palette.primary,
                trackColor = palette.primarySoft
            )
        }

        Spacer(modifier = GlanceModifier.height(6.dp))

        snap.topBrandTargets.take(maxBrands).forEach { row ->
            Row(
                modifier = GlanceModifier
                    .fillMaxWidth()
                    .background(palette.surface)
                    .cornerRadius(10.dp)
                    .padding(horizontal = 8.dp, vertical = 5.dp)
                    .clickable(
                        actionStartWidgetDestination(
                            context = context,
                            destination = WidgetDestinations.BRAND_DETAIL,
                            brandId = row.brandId
                        )
                    ),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = row.brandName,
                    style = TextStyle(color = palette.textPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold),
                    modifier = GlanceModifier.width(68.dp),
                    maxLines = 1
                )
                Column(modifier = GlanceModifier.defaultWeight()) {
                    WidgetProgressBar(
                        progress = row.progress,
                        color = if (row.progress >= 1f) palette.success else palette.primary,
                        trackColor = palette.surfaceAlt,
                        height = 6.dp
                    )
                }
                Spacer(modifier = GlanceModifier.width(8.dp))
                Text(
                    text = "${row.achievedQty}/${row.targetQty}",
                    style = TextStyle(color = palette.textSecondary, fontSize = 10.sp, fontWeight = FontWeight.Bold),
                    maxLines = 1
                )
            }
            Spacer(modifier = GlanceModifier.height(4.dp))
        }
    }
}

class MonthlyTargetWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = MonthlyTargetWidget()
}

// =============================================================================
// ৩. ৩৬০° বারকোড ও IMEI স্ক্যানার লঞ্চার উইজেট
// =============================================================================
class ScannerLauncherWidget : GlanceAppWidget() {
    override val sizeMode: SizeMode = SizeMode.Exact

    override fun onCompositionError(
        context: Context,
        glanceId: GlanceId,
        appWidgetId: Int,
        throwable: Throwable
    ) {
        WidgetUiKit.showFallbackRemoteView(context, appWidgetId, "IMEI স্ক্যানার উইজেট লোড হয়নি")
    }

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val snap = WidgetSnapshotLoader.load(context)
        provideContent {
            ScannerLauncherContent(context, snap)
        }
    }
}

@Composable
private fun ScannerLauncherContent(context: Context, snap: WidgetSnapshot) {
    val palette = WidgetUiKit.palette(snap.appPrefs.themeMode)

    WidgetShell(palette = palette) {
        WidgetHeaderRow(
            title = "৩৬০° IMEI স্ক্যানার",
            subtitle = "মোট স্ক্যান: ${Fmt.qty(snap.totalScanCount)}টি",
            badgeText = "স্ক্যান হিস্ট্রি",
            badgeColor = palette.info,
            badgeSoft = palette.infoSoft,
            palette = palette,
            onTitleClick = actionStartWidgetDestination(context, WidgetDestinations.SCANNER)
        )
        Spacer(modifier = GlanceModifier.height(7.dp))

        Row(modifier = GlanceModifier.fillMaxWidth()) {
            WidgetActionPill(
                label = "সিঙ্গেল স্ক্যান",
                bgColor = palette.primary,
                textColor = palette.onPrimary,
                onClick = actionStartWidgetDestination(context, WidgetDestinations.SCANNER),
                modifier = GlanceModifier.defaultWeight(),
                verticalPadding = 9.dp
            )
            Spacer(modifier = GlanceModifier.width(6.dp))
            WidgetActionPill(
                label = "মাল্টি বিক্রি",
                bgColor = palette.successSoft,
                textColor = palette.success,
                onClick = actionStartWidgetDestination(context, WidgetDestinations.SCANNER_MULTI_SALE),
                modifier = GlanceModifier.defaultWeight(),
                verticalPadding = 9.dp
            )
            Spacer(modifier = GlanceModifier.width(6.dp))
            WidgetActionPill(
                label = "মাল্টি স্টক",
                bgColor = palette.infoSoft,
                textColor = palette.info,
                onClick = actionStartWidgetDestination(context, WidgetDestinations.SCANNER_MULTI_STOCK),
                modifier = GlanceModifier.defaultWeight(),
                verticalPadding = 9.dp
            )
        }

        Spacer(modifier = GlanceModifier.height(7.dp))

        Column(
            modifier = GlanceModifier
                .fillMaxWidth()
                .background(palette.surface)
                .cornerRadius(12.dp)
                .padding(horizontal = 10.dp, vertical = 7.dp)
                .clickable(actionStartWidgetDestination(context, WidgetDestinations.SEARCH))
        ) {
            Text(
                text = "সর্বশেষ: ${snap.lastScanHeadline}",
                style = TextStyle(color = palette.textPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold),
                maxLines = 1
            )
            Spacer(modifier = GlanceModifier.height(2.dp))
            Text(
                text = if (snap.lastScanTimeLabel.isNotBlank()) "${snap.lastScanValue} • ${snap.lastScanTimeLabel}" else snap.lastScanValue,
                style = TextStyle(color = palette.textSecondary, fontSize = 10.sp),
                maxLines = 1
            )
        }
    }
}

class ScannerLauncherWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = ScannerLauncherWidget()
}
