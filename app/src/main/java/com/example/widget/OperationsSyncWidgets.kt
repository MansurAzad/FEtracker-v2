package com.example.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.ColorFilter
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalSize
import androidx.glance.action.actionParametersOf
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.actionRunCallback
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
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import com.example.R

// =============================================================================
// ৮. ইনসেনটিভ ও পেন্ডিং ক্লেইম উইজেট
// =============================================================================
class IncentiveClaimWidget : GlanceAppWidget() {
    override val sizeMode: SizeMode = SizeMode.Exact

    override fun onCompositionError(
        context: Context,
        glanceId: GlanceId,
        appWidgetId: Int,
        throwable: Throwable
    ) {
        WidgetUiKit.showFallbackRemoteView(context, appWidgetId, "ইনসেনটিভ ও ক্লেইম উইজেট লোড হয়নি")
    }

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val snap = WidgetSnapshotLoader.load(context)
        provideContent {
            IncentiveClaimContent(context, snap)
        }
    }
}

@Composable
private fun IncentiveClaimContent(context: Context, snap: WidgetSnapshot) {
    val palette = WidgetUiKit.palette(snap.appPrefs.themeMode)
    val openClaims = actionStartWidgetDestination(context, WidgetDestinations.CLAIMS)

    WidgetShell(palette = palette) {
        WidgetHeaderRow(
            title = "ইনসেনটিভ ও ক্লেইম",
            subtitle = "অপেক্ষমাণ ক্লেইম: ${snap.pendingClaimsCount}টি",
            badgeText = if (snap.pendingClaimsCount > 0) "${snap.pendingClaimsCount} বাকি" else "হালনাগাদ",
            badgeColor = if (snap.pendingClaimsCount > 0) palette.warning else palette.success,
            badgeSoft = if (snap.pendingClaimsCount > 0) palette.warningSoft else palette.successSoft,
            palette = palette,
            onTitleClick = openClaims
        )
        Spacer(modifier = GlanceModifier.height(6.dp))

        if (!snap.isActiveAccount) {
            WidgetLockedCard(
                title = "অ্যাকাউন্ট বন্ধ আছে",
                reason = "ইনসেনটিভ ও ক্লেইম দেখতে অ্যাকাউন্ট সক্রিয় থাকতে হবে।",
                palette = palette,
                onOpenSettings = actionStartWidgetDestination(context, WidgetDestinations.CLOUD_SYNC)
            )
            return@WidgetShell
        }

        Row(modifier = GlanceModifier.fillMaxWidth()) {
            WidgetMetricTile(
                label = "অটো ইনসেনটিভ",
                value = WidgetSnapshotLoader.compactTaka(snap.autoEstimatedIncentive),
                valueColor = palette.primary,
                bgColor = palette.surface,
                labelColor = palette.textSecondary,
                modifier = GlanceModifier.defaultWeight(),
                onClick = actionStartWidgetDestination(context, WidgetDestinations.INCENTIVES)
            )
            Spacer(modifier = GlanceModifier.width(5.dp))
            WidgetMetricTile(
                label = "পেন্ডিং ক্লেইম",
                value = WidgetSnapshotLoader.compactTaka(snap.pendingClaimsAmount),
                valueColor = palette.warning,
                bgColor = palette.surface,
                labelColor = palette.textSecondary,
                modifier = GlanceModifier.defaultWeight(),
                onClick = openClaims
            )
        }

        Spacer(modifier = GlanceModifier.height(6.dp))

        Row(modifier = GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "পরিশোধিত: ${WidgetSnapshotLoader.compactTaka(snap.paidClaimsAmount)}",
                style = TextStyle(color = palette.success, fontSize = 10.sp, fontWeight = FontWeight.Bold),
                modifier = GlanceModifier.defaultWeight(),
                maxLines = 1
            )
            WidgetActionPill(
                label = "ক্যালকুলেটর",
                bgColor = palette.primarySoft,
                textColor = palette.primary,
                onClick = actionStartWidgetDestination(context, WidgetDestinations.CALCULATOR),
                verticalPadding = 5.dp
            )
            Spacer(modifier = GlanceModifier.width(4.dp))
            WidgetActionPill(
                label = "ক্লেইম",
                bgColor = palette.warningSoft,
                textColor = palette.warning,
                onClick = openClaims,
                verticalPadding = 5.dp
            )
        }
    }
}

class IncentiveClaimWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = IncentiveClaimWidget()
}

// =============================================================================
// ৯. রিমাইন্ডার ও জরুরি করণীয় চেকলিস্ট উইজেট (ইন্টারঅ্যাক্টিভ)
// =============================================================================
class RemindersChecklistWidget : GlanceAppWidget() {
    override val sizeMode: SizeMode = SizeMode.Exact

    override fun onCompositionError(
        context: Context,
        glanceId: GlanceId,
        appWidgetId: Int,
        throwable: Throwable
    ) {
        WidgetUiKit.showFallbackRemoteView(context, appWidgetId, "রিমাইন্ডার উইজেট লোড হয়নি")
    }

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val snap = WidgetSnapshotLoader.load(context)
        provideContent {
            RemindersChecklistContent(context, snap)
        }
    }
}

@Composable
private fun RemindersChecklistContent(context: Context, snap: WidgetSnapshot) {
    val palette = WidgetUiKit.palette(snap.appPrefs.themeMode)
    val size = LocalSize.current
    val openReminders = actionStartWidgetDestination(context, WidgetDestinations.REMINDERS)
    val maxItems = when {
        size.height >= 210.dp -> 4
        size.height >= 155.dp -> 3
        else -> 2
    }

    WidgetShell(palette = palette) {
        WidgetHeaderRow(
            title = "রিমাইন্ডার ও অ্যালার্ট",
            subtitle = "কাস্টম বাকি ${snap.openCustomRemindersCount} • ওভারডিউ ${snap.overdueInstallmentCount}",
            badgeText = "মোট ${snap.totalAlertBadgeCount}",
            badgeColor = if (snap.totalAlertBadgeCount > 0) palette.warning else palette.success,
            badgeSoft = if (snap.totalAlertBadgeCount > 0) palette.warningSoft else palette.successSoft,
            palette = palette,
            onTitleClick = openReminders
        )
        Spacer(modifier = GlanceModifier.height(7.dp))

        if (!snap.isActiveAccount) {
            WidgetLockedCard(
                title = "অ্যাকাউন্ট লক করা",
                reason = "রিমাইন্ডার দেখতে অ্যাকাউন্ট সক্রিয় করুন।",
                palette = palette,
                onOpenSettings = actionStartWidgetDestination(context, WidgetDestinations.CLOUD_SYNC)
            )
            return@WidgetShell
        }

        if (snap.upcomingReminders.isEmpty()) {
            Column(
                modifier = GlanceModifier
                    .fillMaxWidth()
                    .background(palette.surface)
                    .cornerRadius(12.dp)
                    .padding(10.dp)
                    .clickable(openReminders)
            ) {
                Text(
                    text = "কোনো কাস্টম রিমাইন্ডার যোগ করা হয়নি",
                    style = TextStyle(color = palette.textPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold),
                    maxLines = 1
                )
                Spacer(modifier = GlanceModifier.height(2.dp))
                Text(
                    text = "নতুন রিমাইন্ডার যোগ করতে ট্যাপ করুন।",
                    style = TextStyle(color = palette.textSecondary, fontSize = 10.sp),
                    maxLines = 1
                )
            }
        } else {
            snap.upcomingReminders.take(maxItems).forEach { item ->
                Row(
                    modifier = GlanceModifier
                        .fillMaxWidth()
                        .background(palette.surface)
                        .cornerRadius(10.dp)
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Image(
                        provider = ImageProvider(
                            if (item.completed) R.drawable.ic_widget_check else R.drawable.ic_widget_box_empty
                        ),
                        contentDescription = if (item.completed) "সম্পন্ন" else "বাকি",
                        colorFilter = ColorFilter.tint(
                            if (item.completed) palette.success else palette.primary
                        ),
                        modifier = GlanceModifier
                            .size(20.dp)
                            .clickable(
                                actionRunCallback<ToggleReminderDoneAction>(
                                    actionParametersOf(ToggleReminderDoneAction.KEY_REMINDER_ID to item.id)
                                )
                            )
                    )
                    Spacer(modifier = GlanceModifier.width(7.dp))
                    Column(
                        modifier = GlanceModifier
                            .defaultWeight()
                            .clickable(openReminders)
                    ) {
                        Text(
                            text = item.title,
                            style = TextStyle(
                                color = if (item.completed) palette.textSecondary else palette.textPrimary,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            maxLines = 1
                        )
                        Text(
                            text = "${item.brandName} • ${item.dueLabel}",
                            style = TextStyle(color = palette.textSecondary, fontSize = 9.sp),
                            maxLines = 1
                        )
                    }
                }
                Spacer(modifier = GlanceModifier.height(4.dp))
            }
        }
    }
}

class RemindersChecklistWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = RemindersChecklistWidget()
}

// =============================================================================
// ১০. মাল্টি-ডিভাইস ক্লাউড সিংক, রোল ও কুইক সার্চ উইজেট
// =============================================================================
class CloudSyncSearchWidget : GlanceAppWidget() {
    override val sizeMode: SizeMode = SizeMode.Exact

    override fun onCompositionError(
        context: Context,
        glanceId: GlanceId,
        appWidgetId: Int,
        throwable: Throwable
    ) {
        WidgetUiKit.showFallbackRemoteView(context, appWidgetId, "ক্লাউড সিংক ও সার্চ উইজেট লোড হয়নি")
    }

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val snap = WidgetSnapshotLoader.load(context)
        provideContent {
            CloudSyncSearchContent(context, snap)
        }
    }
}

@Composable
private fun CloudSyncSearchContent(context: Context, snap: WidgetSnapshot) {
    val palette = WidgetUiKit.palette(snap.appPrefs.themeMode)
    val roleBadge = WidgetSnapshotLoader.roleShortLabel(snap.appPrefs.activeRole)
    val syncLabel = WidgetSnapshotLoader.syncStatusSummaryBn(snap.cloudSession, snap.pendingOutboxCount)
    val openSync = actionStartWidgetDestination(context, WidgetDestinations.CLOUD_SYNC)

    WidgetShell(palette = palette) {
        WidgetHeaderRow(
            title = snap.shopProfile.shopName,
            subtitle = "${snap.appPrefs.activeStaffName} • $roleBadge",
            badgeText = roleBadge,
            badgeColor = palette.info,
            badgeSoft = palette.infoSoft,
            palette = palette,
            onTitleClick = openSync
        )
        Spacer(modifier = GlanceModifier.height(6.dp))

        Row(
            modifier = GlanceModifier
                .fillMaxWidth()
                .background(palette.surface)
                .cornerRadius(12.dp)
                .padding(horizontal = 9.dp, vertical = 7.dp)
                .clickable(openSync),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = GlanceModifier.defaultWeight()) {
                Text(
                    text = syncLabel,
                    style = TextStyle(
                        color = if (snap.pendingOutboxCount > 0) palette.warning else palette.success,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    maxLines = 1
                )
                Text(
                    text = "আপডেট: ${snap.updatedAtLabel}",
                    style = TextStyle(color = palette.textSecondary, fontSize = 9.sp),
                    maxLines = 1
                )
            }
            Spacer(modifier = GlanceModifier.width(6.dp))
            WidgetActionPill(
                label = "সিংক করুন",
                bgColor = palette.primary,
                textColor = palette.onPrimary,
                onClick = actionRunCallback<TriggerCloudSyncAction>(),
                verticalPadding = 6.dp
            )
        }

        Spacer(modifier = GlanceModifier.height(6.dp))

        Row(modifier = GlanceModifier.fillMaxWidth()) {
            WidgetActionPill(
                label = "খোঁজ ও IMEI যাচাই",
                bgColor = palette.infoSoft,
                textColor = palette.info,
                onClick = actionStartWidgetDestination(context, WidgetDestinations.SEARCH),
                modifier = GlanceModifier.defaultWeight(),
                verticalPadding = 7.dp
            )
            Spacer(modifier = GlanceModifier.width(6.dp))
            WidgetActionPill(
                label = "উইজেট হাব",
                bgColor = palette.surface,
                textColor = palette.textPrimary,
                onClick = actionStartWidgetDestination(context, WidgetDestinations.WIDGET_HUB),
                verticalPadding = 7.dp
            )
        }
    }
}

class CloudSyncSearchWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = CloudSyncSearchWidget()
}
