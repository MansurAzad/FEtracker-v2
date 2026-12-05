package com.example.widget

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import androidx.glance.GlanceId
import androidx.glance.action.Action
import androidx.glance.action.ActionParameters
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.updateAll
import com.example.MainActivity
import com.example.data.local.AppDatabase
import com.example.data.repository.TrackerRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

object WidgetDestinations {
    const val EXTRA_DESTINATION = "firoza_widget_destination"
    const val EXTRA_BRAND_ID = "firoza_widget_brand_id"

    const val DASHBOARD = "dashboard"
    const val SCANNER = "scanner"
    const val SCANNER_MULTI_SALE = "scanner_multi_sale"
    const val SCANNER_MULTI_STOCK = "scanner_multi_stock"
    const val ADD_DAILY_SALE = "add_daily_sale"
    const val MULTI_SALE = "multi_sale"
    const val ADD_INSTALLMENT = "add_installment"
    const val TARGETS = "targets"
    const val BRAND_DETAIL = "brand_detail"
    const val PNL = "pnl"
    const val INSTALLMENTS = "installments"
    const val CASH_BOOK = "cashbook"
    const val STOCK = "stock"
    const val BULK_STOCK = "bulk_stock"
    const val INCENTIVES = "incentives"
    const val CALCULATOR = "calculator"
    const val CLAIMS = "claims"
    const val REMINDERS = "reminders"
    const val CLOUD_SYNC = "cloud_sync"
    const val SEARCH = "search"
    const val WIDGET_HUB = "widget_hub"
}

enum class FirozaWidgetSpec(
    val id: String,
    val titleBn: String,
    val subtitleBn: String,
    val defaultSizeLabel: String,
    val receiverClassName: String,
    val previewDestination: String
) {
    TODAY_SALES(
        id = "today_sales",
        titleBn = "১. আজকের বিক্রি ও কুইক অ্যাকশন",
        subtitleBn = "আজকের নগদ/EMI বিক্রি ও ১-ট্যাপে স্ক্যান, বিক্রি এবং কিস্তি বাটন",
        defaultSizeLabel = "4×2",
        receiverClassName = "com.example.widget.TodaySalesQuickWidgetReceiver",
        previewDestination = WidgetDestinations.ADD_DAILY_SALE
    ),
    MONTHLY_TARGET(
        id = "monthly_target",
        titleBn = "২. মাসিক ব্র্যান্ড টার্গেট ট্র্যাকার",
        subtitleBn = "মোট অর্জন প্রগ্রেস বার ও শীর্ষ ব্র্যান্ডগুলোর লক্ষ্যমাত্রা অবস্থা",
        defaultSizeLabel = "4×2",
        receiverClassName = "com.example.widget.MonthlyTargetWidgetReceiver",
        previewDestination = WidgetDestinations.TARGETS
    ),
    SCANNER_LAUNCHER(
        id = "scanner_launcher",
        titleBn = "৩. ৩৬০° বারকোড ও IMEI স্ক্যানার",
        subtitleBn = "সিঙ্গেল স্ক্যান, মাল্টি বিক্রি, মাল্টি স্টক ও সর্বশেষ স্ক্যান ফলাফল",
        defaultSizeLabel = "3×2",
        receiverClassName = "com.example.widget.ScannerLauncherWidgetReceiver",
        previewDestination = WidgetDestinations.SCANNER
    ),
    PROFIT_LOSS(
        id = "profit_loss",
        titleBn = "৪. লাইভ প্রফিট ও লস (P&L) সারসংক্ষেপ",
        subtitleBn = "নিট লাভ/লস, মার্জিন % ও কেনা দাম বাকি সতর্কতা (রোল-সুরক্ষিত)",
        defaultSizeLabel = "4×2",
        receiverClassName = "com.example.widget.ProfitLossWidgetReceiver",
        previewDestination = WidgetDestinations.PNL
    ),
    INSTALLMENT_ALERT(
        id = "installment_alert",
        titleBn = "৫. কিস্তি (EMI) ও পার্টনার বকেয়া অ্যালার্ট",
        subtitleBn = "মেয়াদোত্তীর্ণ সেটেলমেন্ট সতর্কতা, মোট পাওনা, জমা ও বাকি হিসাব",
        defaultSizeLabel = "4×2",
        receiverClassName = "com.example.widget.InstallmentAlertWidgetReceiver",
        previewDestination = WidgetDestinations.INSTALLMENTS
    ),
    CASH_BOOK(
        id = "cash_book",
        titleBn = "৬. ক্যাশ বুক ও হাতে থাকা নগদ",
        subtitleBn = "বর্তমান ক্যাশ ব্যালেন্স, আজকের জমা-খরচ ও দ্রুত এন্ট্রি বাটন",
        defaultSizeLabel = "3×2",
        receiverClassName = "com.example.widget.CashBookWidgetReceiver",
        previewDestination = WidgetDestinations.CASH_BOOK
    ),
    STOCK_COUNTER(
        id = "stock_counter",
        titleBn = "৭. লাইভ স্টক ও ইনভেন্টরি কাউন্টার",
        subtitleBn = "ইন-স্টক ফোন সংখ্যা, ব্র্যান্ড বিভাজন ও অনুমোদিত স্টক মূল্য",
        defaultSizeLabel = "3×2",
        receiverClassName = "com.example.widget.StockCounterWidgetReceiver",
        previewDestination = WidgetDestinations.STOCK
    ),
    INCENTIVE_CLAIM(
        id = "incentive_claim",
        titleBn = "৮. ইনসেনটিভ ও পেন্ডিং ক্লেইম",
        subtitleBn = "অর্জন থেকে আনুমানিক প্রাপ্য বোনাস, অপেক্ষমাণ ও পরিশোধিত ক্লেইম",
        defaultSizeLabel = "3×2",
        receiverClassName = "com.example.widget.IncentiveClaimWidgetReceiver",
        previewDestination = WidgetDestinations.CLAIMS
    ),
    REMINDERS(
        id = "reminders",
        titleBn = "৯. রিমাইন্ডার ও জরুরি করণীয়",
        subtitleBn = "বকেয়া ফলো-আপ ও কাস্টম রিমাইন্ডার চেকলিস্ট (সরাসরি সম্পন্ন চিহ্ন)",
        defaultSizeLabel = "4×2",
        receiverClassName = "com.example.widget.RemindersChecklistWidgetReceiver",
        previewDestination = WidgetDestinations.REMINDERS
    ),
    CLOUD_SYNC(
        id = "cloud_sync",
        titleBn = "১০. মাল্টি-ডিভাইস সিংক, রোল ও সার্চ",
        subtitleBn = "ইউজার রোল, সিংক স্ট্যাটাস, ১-ট্যাপে সিংক ও তাৎক্ষণিক IMEI সার্চ",
        defaultSizeLabel = "4×2",
        receiverClassName = "com.example.widget.CloudSyncSearchWidgetReceiver",
        previewDestination = WidgetDestinations.CLOUD_SYNC
    );

    fun componentName(context: Context): ComponentName =
        ComponentName(context.packageName, receiverClassName)
}

fun widgetLaunchIntent(
    context: Context,
    destination: String,
    brandId: String? = null
): Intent = Intent(context, MainActivity::class.java).apply {
    action = "com.example.ACTION_WIDGET_OPEN_${destination.uppercase()}"
    flags = Intent.FLAG_ACTIVITY_NEW_TASK or
        Intent.FLAG_ACTIVITY_CLEAR_TOP or
        Intent.FLAG_ACTIVITY_SINGLE_TOP
    putExtra(WidgetDestinations.EXTRA_DESTINATION, destination)
    if (!brandId.isNullOrBlank()) {
        putExtra(WidgetDestinations.EXTRA_BRAND_ID, brandId)
    }
}

fun actionStartWidgetDestination(
    context: Context,
    destination: String,
    brandId: String? = null
): Action = actionStartActivity(widgetLaunchIntent(context, destination, brandId))

object WidgetRefreshCoordinator {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    @Volatile
    private var debouncedJob: Job? = null

    fun scheduleDebouncedRefresh(context: Context, delayMillis: Long = 250L) {
        val appCtx = context.applicationContext ?: return
        debouncedJob?.cancel()
        debouncedJob = scope.launch {
            delay(delayMillis)
            refreshAllWidgets(appCtx)
        }
    }

    fun refreshAllWidgetsAsync(context: Context) {
        val appCtx = context.applicationContext ?: return
        scope.launch {
            refreshAllWidgets(appCtx)
        }
    }

    suspend fun refreshAllWidgets(context: Context) {
        val appCtx = context.applicationContext ?: context
        val widgets = listOf(
            TodaySalesQuickWidget(),
            MonthlyTargetWidget(),
            ScannerLauncherWidget(),
            ProfitLossWidget(),
            InstallmentAlertWidget(),
            CashBookWidget(),
            StockCounterWidget(),
            IncentiveClaimWidget(),
            RemindersChecklistWidget(),
            CloudSyncSearchWidget()
        )
        widgets.forEach { widget ->
            runCatching { widget.updateAll(appCtx) }
        }
    }

    fun installedInstanceCounts(context: Context): Map<FirozaWidgetSpec, Int> {
        val manager = runCatching { AppWidgetManager.getInstance(context) }.getOrNull() ?: return emptyMap()
        return FirozaWidgetSpec.entries.associateWith { spec ->
            runCatching { manager.getAppWidgetIds(spec.componentName(context)).size }.getOrDefault(0)
        }
    }

    fun canRequestPin(context: Context): Boolean {
        val manager = runCatching { AppWidgetManager.getInstance(context) }.getOrNull() ?: return false
        return runCatching { manager.isRequestPinAppWidgetSupported }.getOrDefault(false)
    }

    fun requestPinWidget(context: Context, spec: FirozaWidgetSpec): Boolean {
        val manager = runCatching { AppWidgetManager.getInstance(context) }.getOrNull() ?: return false
        if (!runCatching { manager.isRequestPinAppWidgetSupported }.getOrDefault(false)) return false
        return runCatching {
            manager.requestPinAppWidget(spec.componentName(context), null, null)
        }.getOrDefault(false)
    }
}

class RefreshAllWidgetsAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters
    ) {
        WidgetRefreshCoordinator.refreshAllWidgets(context)
    }
}

class TriggerCloudSyncAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters
    ) {
        runCatching {
            val repo = TrackerRepository(context.applicationContext)
            repo.syncNowWithSupabase()
        }
        WidgetRefreshCoordinator.refreshAllWidgets(context)
    }
}

class ToggleReminderDoneAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters
    ) {
        val reminderId = parameters[KEY_REMINDER_ID] ?: return
        runCatching {
            val repo = TrackerRepository(context.applicationContext)
            val current = repo.reminders.first().firstOrNull { it.id == reminderId } ?: return@runCatching
            repo.saveReminder(current.copy(completed = !current.completed))
        }
        WidgetRefreshCoordinator.refreshAllWidgets(context)
    }

    companion object {
        val KEY_REMINDER_ID = ActionParameters.Key<String>("reminder_id")
    }
}
