package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.FolderCopy
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Handshake
import androidx.compose.material.icons.outlined.HelpOutline
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material.icons.outlined.PointOfSale
import androidx.compose.material.icons.outlined.QrCode2
import androidx.compose.material.icons.outlined.QrCodeScanner
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material.icons.outlined.SyncAlt
import androidx.compose.material.icons.outlined.TrendingUp
import androidx.compose.material.icons.outlined.Widgets
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.core.i18n.LocalAppStrings
import com.example.core.security.AppPermission
import com.example.data.model.ShopProfile
import com.example.ui.components.FirozaCard
import com.example.ui.theme.AppColors

private data class MoreMenuItem(
    val tag: String,
    val icon: ImageVector,
    val color: Color,
    val soft: Color,
    val title: String,
    val subtitle: String,
    val requiredPermission: AppPermission? = null,
    val onClick: () -> Unit
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MoreScreen(
    shopProfile: ShopProfile,
    inStockCount: Int = 0,
    isPinEnabled: Boolean = false,
    pendingRemindersCount: Int = 0,
    isAdmin: Boolean = true,
    cloudStatusLabel: String = "",
    hasPermission: (AppPermission) -> Boolean = { true },
    onOpenAdminDashboard: () -> Unit = {},
    onOpenUserDashboard: () -> Unit = {},
    onOpenScanner: () -> Unit,
    onOpenScanHistory: () -> Unit,
    onOpenStockInventory: () -> Unit = {},
    onOpenDailySales: () -> Unit,
    onOpenCashBook: () -> Unit = {},
    onOpenCustomers: () -> Unit = {},
    onOpenAnalytics: () -> Unit = {},
    onOpenReminders: () -> Unit = {},
    onOpenBankReconciliation: () -> Unit = {},
    onOpenPolicyStore: () -> Unit = {},
    onOpenStaffShop: () -> Unit = {},
    onOpenCloudSyncRoles: () -> Unit = {},
    onOpenAuditLog: () -> Unit = {},
    onOpenBackupManager: () -> Unit = {},
    onOpenSearch: () -> Unit,
    onOpenIncentives: () -> Unit,
    onOpenCalculator: () -> Unit,
    onOpenClaims: () -> Unit,
    onOpenReports: () -> Unit,
    onOpenProfitLoss: () -> Unit,
    onOpenLiftings: () -> Unit,
    onOpenOfferActions: () -> Unit,
    onOpenPartners: () -> Unit,
    onOpenPinSetup: () -> Unit = {},
    onOpenSettings: () -> Unit,
    onOpenShopProfile: () -> Unit,
    onOpenHelpGuide: () -> Unit,
    onOpenHomeWidgets: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val items = buildList {
        if (isAdmin) {
            add(
                MoreMenuItem(
                    tag = "more_admin_dashboard_card",
                    icon = Icons.Outlined.AdminPanelSettings,
                    color = AppColors.PrimaryDark,
                    soft = AppColors.PrimarySoft,
                    title = strings.adminDashboardTitle,
                    subtitle = "মাল্টি-ডিভাইস ক্লাউড টিম, রোল/পারমিশন রুল, SQL মাইগ্রেশন ও লাইভ অডিট",
                    requiredPermission = AppPermission.ADMIN_DASHBOARD,
                    onClick = onOpenAdminDashboard
                )
            )
        }
        add(
            MoreMenuItem(
                tag = "more_user_dashboard_card",
                icon = Icons.Outlined.PersonOutline,
                color = AppColors.Info,
                soft = AppColors.InfoSoft,
                title = strings.userDashboardTitle,
                subtitle = "আপনার রোল ও দায়িত্বপ্রাপ্ত ব্র্যান্ড অনুযায়ী কাজের প্যানেল ও সীমাবদ্ধতা",
                onClick = onOpenUserDashboard
            )
        )
        add(
            MoreMenuItem(
                tag = "more_cloud_sync_roles_card",
                icon = Icons.Outlined.SyncAlt,
                color = AppColors.Success,
                soft = AppColors.SuccessSoft,
                title = strings.cloudSyncRolesTitle,
                subtitle = cloudStatusLabel.ifBlank { "সুপাবেজ মাল্টি-ডিভাইস সিংক, ওয়ার্কস্পেস যোগদান ও রোল অ্যাক্সেস" },
                onClick = onOpenCloudSyncRoles
            )
        )
        add(
            MoreMenuItem(
                tag = "more_scanner_card",
                icon = Icons.Outlined.QrCodeScanner,
                color = AppColors.PrimaryDark,
                soft = AppColors.PrimarySoft,
                title = "৩৬০° বারকোড ও IMEI স্ক্যানার",
                subtitle = "ছোট, ঝাপসা বা উল্টানো বারকোড ও IMEI তাৎক্ষণিক স্ক্যান, Luhn যাচাই ও সতর্কতা টোন",
                onClick = onOpenScanner
            )
        )
        add(MoreMenuItem(
            tag = "more_scan_history_card",
            icon = Icons.Outlined.QrCode2,
            color = AppColors.Success,
            soft = AppColors.SuccessSoft,
            title = "স্ক্যান হিস্ট্রি ও বারকোড তৈরি",
            subtitle = "আগের স্ক্যান করা IMEI/কোড তালিকা, CSV এক্সপোর্ট ও নতুন Code-128 / QR কোড তৈরি",
            onClick = onOpenScanHistory
        ))
        add(MoreMenuItem(
            tag = "more_stock_card",
            icon = Icons.Outlined.Inventory2,
            color = AppColors.Primary,
            soft = AppColors.PrimarySoft,
            title = "স্টক ও IMEI ইনভেন্টরি ($inStockCount পিস)",
            subtitle = "দোকানের থাকা ফোনের IMEI, ভ্যারিয়েন্ট ও কেনা দাম সংরক্ষণ ও সরাসরি বিক্রি",
            requiredPermission = AppPermission.MANAGE_STOCK,
            onClick = onOpenStockInventory
        ))
        add(MoreMenuItem(
            tag = "more_pnl_card",
            icon = Icons.Outlined.TrendingUp,
            color = AppColors.Success,
            soft = AppColors.SuccessSoft,
            title = "প্রফিট ও লস (P&L) ট্র্যাকার",
            subtitle = "কোন প্রোডাক্টে কত লাভ বা লস এবং মাস শেষের সম্পূর্ণ নিট মুনাফা দেখুন",
            requiredPermission = AppPermission.VIEW_PROFIT_LOSS,
            onClick = onOpenProfitLoss
        ))
        add(MoreMenuItem(
            tag = "more_liftings_card",
            icon = Icons.Outlined.Inventory2,
            color = AppColors.PrimaryDark,
            soft = AppColors.PrimarySoft,
            title = "লিফটিং লাভ-লস হিসাব",
            subtitle = "স্টক লিফটিং খরচ, রিবেট, প্রাইস ড্রপ লস ও ব্যাচ-ভিত্তিক আয়-ব্যয়",
            requiredPermission = AppPermission.VIEW_PROFIT_LOSS,
            onClick = onOpenLiftings
        ))
        add(MoreMenuItem(
            tag = "more_offer_actions_card",
            icon = Icons.Outlined.Flag,
            color = AppColors.Info,
            soft = AppColors.InfoSoft,
            title = "মাস/অফার অ্যাকশন অবস্থা",
            subtitle = "মাস বা অফার শেষে কতটুকু অ্যাসিভ হলো, কী বাকি এবং কত লাভ হলো",
            requiredPermission = AppPermission.VIEW_PROFIT_LOSS,
            onClick = onOpenOfferActions
        ))
        add(MoreMenuItem(
            tag = "more_daily_sales_card",
            icon = Icons.Outlined.PointOfSale,
            color = AppColors.Primary,
            soft = AppColors.PrimarySoft,
            title = "দৈনিক বিক্রি খাতা",
            subtitle = "নগদ, বিকাশ, নগদ ও কার্ডের প্রতিদিনকার মোবাইল বিক্রি লিখুন ও CSV নিন",
            requiredPermission = AppPermission.MANAGE_SALES,
            onClick = onOpenDailySales
        ))
        add(MoreMenuItem(
            tag = "more_global_search_card",
            icon = Icons.Outlined.Search,
            color = AppColors.Info,
            soft = AppColors.InfoSoft,
            title = "খোঁজ ও IMEI যাচাই",
            subtitle = "ব্র্যান্ড, মডেল, IMEI, ক্রেতা বা ফোন নম্বর দিয়ে এক জায়গা থেকে খুঁজুন",
            onClick = onOpenSearch
        ))
        add(MoreMenuItem(
            tag = "more_incentives_card",
            icon = Icons.Outlined.Payments,
            color = AppColors.Primary,
            soft = AppColors.PrimarySoft,
            title = "ইনসেনটিভ",
            subtitle = "রিটেইলার, ব্র্যান্ড শপ ও ডিলার হাউসের ইনসেনটিভ নিয়ম",
            onClick = onOpenIncentives
        ))
        add(MoreMenuItem(
            tag = "more_calculator_card",
            icon = Icons.Outlined.Calculate,
            color = AppColors.Success,
            soft = AppColors.SuccessSoft,
            title = "ইনসেনটিভ ক্যালকুলেটর",
            subtitle = "বিক্রিত পিস ও স্ল্যাব বোনাস হিসাব করে এক ট্যাপে ক্লেইম বানান",
            onClick = onOpenCalculator
        ))
        add(MoreMenuItem(
            tag = "more_claims_card",
            icon = Icons.Outlined.ReceiptLong,
            color = AppColors.Warning,
            soft = AppColors.WarningSoft,
            title = "ক্লেইম",
            subtitle = "ইনসেনটিভ ক্লেইমের অবস্থা — অপেক্ষমাণ / অনুমোদিত / পরিশোধিত",
            onClick = onOpenClaims
        ))
        add(MoreMenuItem(
            tag = "more_reports_card",
            icon = Icons.Outlined.BarChart,
            color = AppColors.Info,
            soft = AppColors.InfoSoft,
            title = "রিপোর্ট",
            subtitle = "টার্গেট বনাম অর্জনের চার্ট, দৈনিক বিক্রি ও পার্টনার সেটেলমেন্ট রিপোর্ট",
            requiredPermission = AppPermission.VIEW_ANALYTICS_REPORTS,
            onClick = onOpenReports
        ))
        add(MoreMenuItem(
            tag = "more_partners_card",
            icon = Icons.Outlined.Handshake,
            color = AppColors.Success,
            soft = AppColors.SuccessSoft,
            title = "ফাইন্যান্স পার্টনার",
            subtitle = "কোন ব্র্যান্ডের জন্য কোন পার্টনার, শর্ত ও সতর্কতা",
            onClick = onOpenPartners
        ))
        add(MoreMenuItem(
            tag = "more_shop_profile_card",
            icon = Icons.Outlined.Storefront,
            color = AppColors.PrimaryDark,
            soft = AppColors.PrimarySoft,
            title = "দোকানের প্রোফাইল ও মাস",
            subtitle = "${shopProfile.shopName} • ${shopProfile.activeMonth}",
            onClick = onOpenShopProfile
        ))
        add(MoreMenuItem(
            tag = "more_pin_lock_card",
            icon = Icons.Outlined.Lock,
            color = if (isPinEnabled) AppColors.Success else AppColors.PrimaryDark,
            soft = if (isPinEnabled) AppColors.SuccessSoft else AppColors.PrimarySoft,
            title = "অ্যাপ পিন লক ও নিরাপত্তা",
            subtitle = if (isPinEnabled) "পিন লক চালু আছে — পরিবর্তন বা বন্ধ করুন" else "৪–৬ সংখ্যার পিন লক চালু করুন",
            onClick = onOpenPinSetup
        ))
        add(MoreMenuItem(
            tag = "more_cash_book_card",
            icon = Icons.Outlined.AccountBalanceWallet,
            color = AppColors.Success,
            soft = AppColors.SuccessSoft,
            title = strings.cashBookTitle,
            subtitle = "দৈনিক নগদ জমা-খরচ, বিক্রি থেকে স্বয়ংক্রিয় জমা ও হাতে থাকা ক্যাশ ব্যালেন্স",
            requiredPermission = AppPermission.VIEW_CASH_BOOK,
            onClick = onOpenCashBook
        ))
        add(MoreMenuItem(
            tag = "more_customers_card",
            icon = Icons.Outlined.Groups,
            color = AppColors.Primary,
            soft = AppColors.PrimarySoft,
            title = strings.customersTitle,
            subtitle = "সব নগদ ও কিস্তি ক্রেতার কেনাকাটার ইতিহাস, ফোন ও নোট",
            onClick = onOpenCustomers
        ))
        add(MoreMenuItem(
            tag = "more_analytics_card",
            icon = Icons.Outlined.Analytics,
            color = AppColors.Info,
            soft = AppColors.InfoSoft,
            title = strings.analyticsTitle,
            subtitle = "ব্র্যান্ডভিত্তিক আয় ও লাভ, পেমেন্ট ভাগ, সেরা মডেল এবং পার্টনার সেটেলমেন্ট গতি",
            requiredPermission = AppPermission.VIEW_ANALYTICS_REPORTS,
            onClick = onOpenAnalytics
        ))
        add(MoreMenuItem(
            tag = "more_reminders_card",
            icon = Icons.Outlined.NotificationsActive,
            color = if (pendingRemindersCount > 0) AppColors.Warning else AppColors.PrimaryDark,
            soft = if (pendingRemindersCount > 0) AppColors.WarningSoft else AppColors.PrimarySoft,
            title = "${strings.remindersTitle}${if (pendingRemindersCount > 0) " ($pendingRemindersCount)" else ""}",
            subtitle = "বকেয়া কিস্তি ও ক্লেইম অ্যালার্ট, নিজস্ব রিমাইন্ডার এবং সিস্টেম নোটিফিকেশন",
            onClick = onOpenReminders
        ))
        add(MoreMenuItem(
            tag = "more_reconciliation_card",
            icon = Icons.Outlined.AccountBalance,
            color = AppColors.PrimaryDark,
            soft = AppColors.PrimarySoft,
            title = strings.bankReconciliationTitle,
            subtitle = "EMI রিসিট ও ক্লেইমের টাকা ব্যাংক/MFS স্টেটমেন্টের সাথে মিলান",
            requiredPermission = AppPermission.MANAGE_BANK_RECONCILIATION,
            onClick = onOpenBankReconciliation
        ))
        add(MoreMenuItem(
            tag = "more_policy_store_card",
            icon = Icons.Outlined.Description,
            color = AppColors.Info,
            soft = AppColors.InfoSoft,
            title = strings.policyStoreTitle,
            subtitle = "ব্র্যান্ড সার্কুলার, স্ল্যাব, প্রাইস প্রোটেকশন ও ডেমো পলিসি সংরক্ষণ",
            onClick = onOpenPolicyStore
        ))
        add(MoreMenuItem(
            tag = "more_staff_shop_card",
            icon = Icons.Outlined.AdminPanelSettings,
            color = AppColors.Primary,
            soft = AppColors.PrimarySoft,
            title = strings.staffShopTitle,
            subtitle = "স্টাফ ও রিটেইলার তালিকা, শাখা এবং রোল ও পারমিশন পরিচালনা",
            requiredPermission = AppPermission.MANAGE_STAFF_ROLES,
            onClick = onOpenStaffShop
        ))
        add(MoreMenuItem(
            tag = "more_audit_log_card",
            icon = Icons.Outlined.History,
            color = AppColors.Warning,
            soft = AppColors.WarningSoft,
            title = strings.auditLogTitle,
            subtitle = "বিক্রি, রিসিট, স্টক ও সেটিংসের স্বয়ংক্রিয় অডিট ইতিহাস এবং CSV",
            requiredPermission = AppPermission.VIEW_AUDIT_LOG,
            onClick = onOpenAuditLog
        ))
        add(MoreMenuItem(
            tag = "more_backup_manager_card",
            icon = Icons.Outlined.FolderCopy,
            color = AppColors.PrimaryDark,
            soft = AppColors.PrimarySoft,
            title = strings.backupManagerTitle,
            subtitle = "ফোনে সেভ থাকা সব ব্যাকআপ, সেফটি স্ন্যাপশট ও CSV ফাইল পরিচালনা",
            requiredPermission = AppPermission.MANAGE_BACKUP_SYNC,
            onClick = onOpenBackupManager
        ))
        add(MoreMenuItem(
            tag = "more_settings_card",
            icon = Icons.Outlined.Backup,
            color = AppColors.PrimaryDark,
            soft = AppColors.PrimarySoft,
            title = strings.settingsTitle,
            subtitle = "ডার্ক মোড, ভাষা, পিন লক ও এনক্রিপ্টেড ব্যাকআপ / রিস্টোর",
            onClick = onOpenSettings
        ))
        add(MoreMenuItem(
            tag = "more_home_widgets_card",
            icon = Icons.Outlined.Widgets,
            color = AppColors.PrimaryDark,
            soft = AppColors.PrimarySoft,
            title = "হোম স্ক্রিন উইজেট (১০টি)",
            subtitle = "মোবাইলের হোম স্ক্রিনে ১-ট্যাপে উইজেট যোগ, লাইভ প্রিভিউ ও প্রাইভেসি মাস্ক",
            onClick = onOpenHomeWidgets
        ))
        add(MoreMenuItem(
            tag = "more_help_guide_card",
            icon = Icons.Outlined.HelpOutline,
            color = AppColors.Info,
            soft = AppColors.InfoSoft,
            title = "ব্যবহার নির্দেশিকা",
            subtitle = "বিক্রি খাতা, টার্গেট, ইনসেনটিভ, ক্লেইম, EMI হিসাব ও ব্যাকআপ নির্দেশিকা",
            onClick = onOpenHelpGuide
        ))
    }

    Scaffold(
        modifier = modifier,
        containerColor = AppColors.Background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = AppColors.Background),
                title = {
                    Text(
                        text = strings.moreTitle,
                        fontWeight = FontWeight.Bold,
                        fontSize = 19.sp,
                        color = AppColors.TextPrimary
                    )
                }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(items, key = { it.tag }) { item ->
                val permAllowed = item.requiredPermission == null || hasPermission(item.requiredPermission)
                FirozaCard(
                    onClick = item.onClick,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag(item.tag)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(52.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(item.soft),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = item.icon,
                                contentDescription = null,
                                tint = item.color,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = item.title,
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp,
                                color = AppColors.TextPrimary
                            )
                            Text(
                                text = item.subtitle,
                                fontSize = 13.5.sp,
                                color = AppColors.TextSecondary
                            )
                        }
                        if (!permAllowed) {
                            Icon(
                                imageVector = Icons.Outlined.Lock,
                                contentDescription = "অনুমতি সীমিত",
                                tint = AppColors.Warning,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                        }
                        Icon(
                            imageVector = Icons.Outlined.ChevronRight,
                            contentDescription = stringResource(R.string.cd_chevron_right),
                            tint = AppColors.TextSecondary
                        )
                    }
                }
            }
        }
    }
}
