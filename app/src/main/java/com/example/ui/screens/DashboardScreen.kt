package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.CloudDone
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.CloudSync
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.PendingActions
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.outlined.PointOfSale
import androidx.compose.material.icons.outlined.QrCode2
import androidx.compose.material.icons.outlined.QrCodeScanner
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.TrendingDown
import androidx.compose.material.icons.outlined.TrendingUp
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.core.constants.kBrands
import com.example.core.security.AppPermission
import com.example.core.utils.Fmt
import com.example.data.model.CloudSyncStatus
import com.example.ui.components.BrandCard
import com.example.ui.components.FirozaCard
import com.example.ui.components.StatCard
import com.example.ui.theme.AppColors
import com.example.ui.viewmodel.TrackerUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    state: TrackerUiState,
    onOpenSettings: () -> Unit,
    onOpenSearch: () -> Unit,
    onOpenBrand: (String) -> Unit,
    onOpenTargets: () -> Unit,
    onOpenDailySales: () -> Unit,
    onAddDailySale: () -> Unit,
    onAddMultiSale: () -> Unit = {},
    onOpenIncentives: () -> Unit,
    onOpenCalculator: () -> Unit,
    onOpenClaims: (String?) -> Unit,
    onOpenInstallments: () -> Unit,
    onAddSale: () -> Unit,
    onAddClaim: () -> Unit,
    onOpenReports: () -> Unit,
    onOpenProfitLoss: () -> Unit,
    onOpenLiftings: () -> Unit,
    onOpenOfferActions: () -> Unit,
    onOpenScanner: () -> Unit,
    onOpenScanHistory: () -> Unit,
    onOpenStockInventory: () -> Unit = {},
    onOpenBulkStock: () -> Unit = {},
    onOpenCashBook: () -> Unit = {},
    onOpenCustomers: () -> Unit = {},
    onOpenAnalytics: () -> Unit = {},
    onOpenReminders: () -> Unit = {},
    onSyncNow: () -> Unit = {},
    onOpenCloudSync: () -> Unit = {},
    onOpenAdminDashboard: () -> Unit = {},
    onOpenUserDashboard: () -> Unit = {},
    onShowMessage: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    Scaffold(
        modifier = modifier,
        containerColor = AppColors.Background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = AppColors.Background),
                title = {
                    Column {
                        Text(
                            text = state.shopProfile.shopName.ifBlank { stringResource(R.string.brand_title) },
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 19.sp,
                            color = AppColors.TextPrimary
                        )
                        val monthPrefix = state.shopProfile.activeMonth.takeIf { it.isNotBlank() }?.let { "$it • " } ?: ""
                        Text(
                            text = "$monthPrefix${stringResource(R.string.brand_subtitle)}",
                            fontSize = 12.sp,
                            color = AppColors.TextSecondary
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = onOpenScanner,
                        modifier = Modifier.testTag("dashboard_scan_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.QrCodeScanner,
                            contentDescription = stringResource(R.string.cd_scan_barcode),
                            tint = AppColors.PrimaryDark
                        )
                    }
                    IconButton(
                        onClick = onOpenSearch,
                        modifier = Modifier.testTag("dashboard_search_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Search,
                            contentDescription = "খোঁজ ও IMEI যাচাই",
                            tint = AppColors.TextPrimary
                        )
                    }
                    IconButton(
                        onClick = onOpenSettings,
                        modifier = Modifier.testTag("dashboard_backup_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Backup,
                            contentDescription = stringResource(R.string.cd_backup),
                            tint = AppColors.TextPrimary
                        )
                    }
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
            if (state.overdueSettlementCount > 0) {
                item {
                    FirozaCard(
                        containerColor = AppColors.DangerSoft,
                        onClick = onOpenInstallments,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("dashboard_overdue_alert_card")
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(AppColors.Danger.copy(alpha = 0.14f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.WarningAmber,
                                    contentDescription = null,
                                    tint = AppColors.Danger,
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${state.overdueSettlementCount} টি কিস্তি বিক্রির টাকা আসার সময় পেরিয়ে গেছে!",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    color = AppColors.Danger
                                )
                                Text(
                                    text = "পার্টনারের কাছ থেকে ব্যাংক জমার রিসিট যাচাই করতে ট্যাপ করুন।",
                                    fontSize = 12.5.sp,
                                    color = AppColors.TextPrimary
                                )
                            }
                            Icon(
                                imageVector = Icons.Outlined.ChevronRight,
                                contentDescription = stringResource(R.string.cd_chevron_right),
                                tint = AppColors.Danger
                            )
                        }
                    }
                }
            }

            item {
                val cloud = state.cloudSession
                val syncIcon = when {
                    cloud.syncStatus == CloudSyncStatus.SYNCING -> Icons.Outlined.CloudSync
                    cloud.hasWorkspace -> Icons.Outlined.CloudDone
                    else -> Icons.Outlined.CloudOff
                }
                val syncTint = when {
                    cloud.syncStatus == CloudSyncStatus.ERROR -> AppColors.Danger
                    cloud.hasWorkspace -> AppColors.Success
                    cloud.isConfigured -> AppColors.PrimaryDark
                    else -> AppColors.TextSecondary
                }
                FirozaCard(
                    containerColor = AppColors.Surface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dashboard_cloud_role_card")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(syncTint.copy(alpha = 0.14f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = syncIcon,
                                    contentDescription = null,
                                    tint = syncTint,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${state.appPrefs.activeStaffName} • ${state.appPrefs.activeRole.labelBn}",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    color = AppColors.TextPrimary
                                )
                                val statusLine = buildString {
                                    if (cloud.hasWorkspace) {
                                        append("মাল্টি-ডিভাইস: ${cloud.shopName} (${cloud.syncStatus.labelBn})")
                                    } else if (cloud.isConfigured) {
                                        append("ক্লাউড সিংক প্রস্তুত — সাইন-ইন / ওয়ার্কস্পেস যুক্ত করুন")
                                    } else {
                                        append("অফলাইন মোড — ${cloud.syncStatus.labelBn}")
                                    }
                                    if (state.pendingOutboxCount > 0) {
                                        append(" • বাকি ${state.pendingOutboxCount} টি")
                                    }
                                }
                                Text(
                                    text = statusLine,
                                    fontSize = 12.sp,
                                    color = syncTint,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (cloud.hasWorkspace) {
                                FilledTonalButton(
                                    onClick = onSyncNow,
                                    enabled = !state.isBusy,
                                    shape = RoundedCornerShape(10.dp),
                                    colors = ButtonDefaults.filledTonalButtonColors(
                                        containerColor = AppColors.SuccessSoft,
                                        contentColor = AppColors.Success
                                    ),
                                    modifier = Modifier.testTag("dashboard_cloud_sync_button")
                                ) {
                                    Icon(Icons.Outlined.CloudSync, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(5.dp))
                                    Text("সিংক", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                            if (state.isAdmin) {
                                FilledTonalButton(
                                    onClick = onOpenAdminDashboard,
                                    shape = RoundedCornerShape(10.dp),
                                    colors = ButtonDefaults.filledTonalButtonColors(
                                        containerColor = AppColors.PrimarySoft,
                                        contentColor = AppColors.PrimaryDark
                                    ),
                                    modifier = Modifier.testTag("dashboard_open_admin_button")
                                ) {
                                    Icon(Icons.Outlined.AdminPanelSettings, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(5.dp))
                                    Text("অ্যাডমিন প্যানেল", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                            OutlinedButton(
                                onClick = onOpenUserDashboard,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.testTag("dashboard_open_user_button")
                            ) {
                                Icon(Icons.Outlined.PersonOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(5.dp))
                                Text("ইউজার ভিউ", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            }
                            OutlinedButton(
                                onClick = onOpenCloudSync,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.testTag("dashboard_cloud_setup_button")
                            ) {
                                Text("ক্লাউড ও রোল", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilledTonalButton(
                        onClick = onOpenScanner,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = AppColors.PrimarySoft,
                            contentColor = AppColors.PrimaryDark
                        ),
                        modifier = Modifier.testTag("dashboard_quick_scan")
                    ) {
                        Icon(Icons.Outlined.QrCodeScanner, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("বারকোড স্ক্যান", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                    }
                    FilledTonalButton(
                        onClick = onAddDailySale,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = AppColors.PrimarySoft,
                            contentColor = AppColors.PrimaryDark
                        ),
                        modifier = Modifier.testTag("dashboard_quick_add_daily_sale")
                    ) {
                        Icon(Icons.Outlined.PointOfSale, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("+ নগদ বিক্রি", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                    }
                    FilledTonalButton(
                        onClick = onAddMultiSale,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = AppColors.SuccessSoft,
                            contentColor = AppColors.Success
                        ),
                        modifier = Modifier.testTag("dashboard_quick_multi_sale")
                    ) {
                        Icon(Icons.Outlined.QrCodeScanner, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("মাল্টি বিক্রি", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                    }
                    FilledTonalButton(
                        onClick = onOpenBulkStock,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = AppColors.PrimarySoft,
                            contentColor = AppColors.PrimaryDark
                        ),
                        modifier = Modifier.testTag("dashboard_quick_bulk_stock")
                    ) {
                        Icon(Icons.Outlined.Inventory2, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("মাল্টি স্টক", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                    }
                    FilledTonalButton(
                        onClick = onAddSale,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = AppColors.InfoSoft,
                            contentColor = AppColors.Info
                        ),
                        modifier = Modifier.testTag("dashboard_quick_add_sale")
                    ) {
                        Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("নতুন কিস্তি", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                    }
                    FilledTonalButton(
                        onClick = onAddClaim,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = AppColors.WarningSoft,
                            contentColor = AppColors.Warning
                        ),
                        modifier = Modifier.testTag("dashboard_quick_add_claim")
                    ) {
                        Icon(Icons.Outlined.ReceiptLong, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("নতুন ক্লেইম", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                    }
                    FilledTonalButton(
                        onClick = onOpenCalculator,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = AppColors.SuccessSoft,
                            contentColor = AppColors.Success
                        ),
                        modifier = Modifier.testTag("dashboard_quick_calculator")
                    ) {
                        Icon(Icons.Outlined.Calculate, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("ক্যালকুলেটর", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                    }
                    FilledTonalButton(
                        onClick = onOpenScanHistory,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = AppColors.SuccessSoft,
                            contentColor = AppColors.Success
                        ),
                        modifier = Modifier.testTag("dashboard_quick_scan_history")
                    ) {
                        Icon(Icons.Outlined.QrCode2, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("স্ক্যান ও QR", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                    }
                    FilledTonalButton(
                        onClick = onOpenProfitLoss,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = AppColors.SuccessSoft,
                            contentColor = AppColors.Success
                        ),
                        modifier = Modifier.testTag("dashboard_quick_pnl")
                    ) {
                        Icon(Icons.Outlined.TrendingUp, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("লাভ-ক্ষতি", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                    }
                    FilledTonalButton(
                        onClick = onOpenStockInventory,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = AppColors.SuccessSoft,
                            contentColor = AppColors.Success
                        ),
                        modifier = Modifier.testTag("dashboard_quick_stock")
                    ) {
                        Icon(Icons.Outlined.Inventory2, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("স্টক (${state.inStockCount})", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                    }
                    FilledTonalButton(
                        onClick = onOpenOfferActions,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = AppColors.PrimarySoft,
                            contentColor = AppColors.PrimaryDark
                        ),
                        modifier = Modifier.testTag("dashboard_quick_actions")
                    ) {
                        Icon(Icons.Outlined.Inventory2, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("লিফটিং/অ্যাকশন", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                    }
                    FilledTonalButton(
                        onClick = onOpenReports,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = AppColors.InfoSoft,
                            contentColor = AppColors.Info
                        ),
                        modifier = Modifier.testTag("dashboard_quick_reports")
                    ) {
                        Icon(Icons.Outlined.BarChart, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("রিপোর্ট", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                    }
                    FilledTonalButton(
                        onClick = onOpenCashBook,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = AppColors.SuccessSoft,
                            contentColor = AppColors.Success
                        ),
                        modifier = Modifier.testTag("dashboard_quick_cashbook")
                    ) {
                        Icon(Icons.Outlined.AccountBalanceWallet, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("ক্যাশ বুক", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                    }
                    FilledTonalButton(
                        onClick = onOpenCustomers,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = AppColors.PrimarySoft,
                            contentColor = AppColors.PrimaryDark
                        ),
                        modifier = Modifier.testTag("dashboard_quick_customers")
                    ) {
                        Icon(Icons.Outlined.Groups, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("গ্রাহক", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                    }
                    FilledTonalButton(
                        onClick = onOpenAnalytics,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = AppColors.InfoSoft,
                            contentColor = AppColors.Info
                        ),
                        modifier = Modifier.testTag("dashboard_quick_analytics")
                    ) {
                        Icon(Icons.Outlined.Analytics, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("অ্যানালিটিক্স", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                    }
                    FilledTonalButton(
                        onClick = onOpenReminders,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = if (state.pendingRemindersCount > 0) AppColors.WarningSoft else AppColors.PrimarySoft,
                            contentColor = if (state.pendingRemindersCount > 0) AppColors.Warning else AppColors.PrimaryDark
                        ),
                        modifier = Modifier.testTag("dashboard_quick_reminders")
                    ) {
                        Icon(Icons.Outlined.NotificationsActive, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("রিমাইন্ডার (${state.pendingRemindersCount})", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                    }
                }
            }

            item {
                if (state.hasPermission(AppPermission.VIEW_PROFIT_LOSS)) {
                    val pnl = state.pnlSummary
                    val isNetPos = pnl.totalNetProfit >= 0.0
                    val tint = if (isNetPos) AppColors.Success else AppColors.Danger
                    val soft = if (isNetPos) AppColors.SuccessSoft else AppColors.DangerSoft
                    val activeActions = state.offerActionPnLs.count { it.action.status.name == "inProgress" }
                    val achievedActions = state.offerActionPnLs.count {
                        it.action.status.name == "achieved" || it.action.status.name == "settled"
                    }
                    FirozaCard(
                        containerColor = soft,
                        onClick = onOpenProfitLoss,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("dashboard_pnl_summary_card")
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(tint.copy(alpha = 0.16f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = if (isNetPos) Icons.Outlined.TrendingUp else Icons.Outlined.TrendingDown,
                                        contentDescription = null,
                                        tint = tint,
                                        modifier = Modifier.size(26.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "প্রফিট ও লস (P&L) সারসংক্ষেপ",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.5.sp,
                                        color = AppColors.TextSecondary
                                    )
                                    Text(
                                        text = signedTakaStr(pnl.totalNetProfit),
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 20.sp,
                                        color = tint
                                    )
                                }
                                Icon(
                                    imageVector = Icons.Outlined.ChevronRight,
                                    contentDescription = stringResource(R.string.cd_chevron_right),
                                    tint = tint
                                )
                            }
                            HorizontalDivider(color = tint.copy(alpha = 0.18f))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "প্রোডাক্ট: ${signedTakaStr(pnl.grossProductProfit)}",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = AppColors.TextPrimary
                                )
                                Text(
                                    text = "লিফটিং: ${signedTakaStr(pnl.totalLiftingSoldProfit)}",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = AppColors.TextPrimary
                                )
                                Text(
                                    text = "অ্যাকশন: $achievedActions/${state.offerActions.size}",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = AppColors.PrimaryDark
                                )
                            }
                            if (pnl.missingCostEntriesCount > 0 || activeActions > 0) {
                                val noteParts = mutableListOf<String>()
                                if (pnl.missingCostEntriesCount > 0) {
                                    noteParts.add("${pnl.missingCostEntriesCount} টি বিক্রিতে কেনা দাম বাকি")
                                }
                                if (activeActions > 0) {
                                    noteParts.add("$activeActions টি চলমান অফার/অ্যাকশন")
                                }
                                Text(
                                    text = noteParts.joinToString(" • "),
                                    fontSize = 11.5.sp,
                                    color = AppColors.TextSecondary
                                )
                            }
                        }
                    }
                } else {
                    FirozaCard(
                        containerColor = AppColors.WarningSoft,
                        onClick = {
                            onShowMessage("লাভ-ক্ষতি দেখার অনুমতি নেই (${state.appPrefs.activeRole.labelBn})")
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("dashboard_pnl_restricted_card")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Outlined.Lock, contentDescription = null, tint = AppColors.Warning, modifier = Modifier.size(26.dp))
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "প্রফিট ও লস (P&L) সংরক্ষিত",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    color = AppColors.TextPrimary
                                )
                                Text(
                                    text = "বর্তমান রোল (${state.appPrefs.activeRole.labelBn}) দিয়ে নিট লাভ-ক্ষতি ও ক্রয়মূল্য দেখার অনুমতি নেই।",
                                    fontSize = 12.sp,
                                    color = AppColors.TextSecondary
                                )
                            }
                        }
                    }
                }
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        StatCard(
                            title = "মোট টার্গেট (পিস)",
                            value = Fmt.qty(state.totalTargetQty),
                            icon = Icons.Outlined.Flag,
                            color = AppColors.Primary,
                            onClick = onOpenTargets,
                            modifier = Modifier.weight(1f)
                        )
                        StatCard(
                            title = "মোট অর্জন (পিস)",
                            value = Fmt.qty(state.totalAchievedQty),
                            icon = Icons.Outlined.CheckCircle,
                            color = AppColors.Success,
                            onClick = onOpenTargets,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        StatCard(
                            title = "দৈনিক বিক্রি (${Fmt.qty(state.totalDailySalesQty)} পিস)",
                            value = Fmt.taka(state.totalDailySalesAmount),
                            icon = Icons.Outlined.PointOfSale,
                            color = AppColors.PrimaryDark,
                            onClick = onOpenDailySales,
                            modifier = Modifier.weight(1f)
                        )
                        StatCard(
                            title = "মোট ইনসেনটিভ (অনুমোদিত+)",
                            value = Fmt.taka(state.totalIncentiveEarned),
                            icon = Icons.Outlined.Payments,
                            color = AppColors.Warning,
                            onClick = onOpenIncentives,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        StatCard(
                            title = "পেন্ডিং ক্লেইম",
                            value = "${state.pendingClaims} টি",
                            icon = Icons.Outlined.PendingActions,
                            color = AppColors.Danger,
                            onClick = { onOpenClaims("pending") },
                            modifier = Modifier.weight(1f)
                        )
                        StatCard(
                            title = if (state.hasPermission(AppPermission.VIEW_PROFIT_LOSS)) {
                                "স্টকে হ্যান্ডসেট (${Fmt.taka(state.inStockValue)})"
                            } else {
                                "স্টকে হ্যান্ডসেট"
                            },
                            value = "${Fmt.qty(state.inStockCount)} পিস",
                            icon = Icons.Outlined.Inventory2,
                            color = AppColors.Info,
                            onClick = onOpenStockInventory,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("dashboard_stock_card")
                        )
                    }
                }
            }

            item {
                Column {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "কিস্তি বিক্রি (EMI) — পার্টনার সেটেলমেন্ট",
                        fontSize = 17.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = AppColors.TextPrimary
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            StatCard(
                                title = "কিস্তি বিক্রি",
                                value = "${state.totalInstallmentSalesCount} টি",
                                icon = Icons.Outlined.PhoneAndroid,
                                color = AppColors.Primary,
                                onClick = onOpenInstallments,
                                modifier = Modifier.weight(1f)
                            )
                            StatCard(
                                title = "ডাউন পেমেন্ট পাওয়া",
                                value = Fmt.taka(state.totalDownPaymentReceived),
                                icon = Icons.Outlined.Payments,
                                color = AppColors.Success,
                                onClick = onOpenInstallments,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            StatCard(
                                title = "পার্টনার ব্যাংকে দিয়েছে",
                                value = Fmt.taka(state.totalPartnerReceived),
                                icon = Icons.Outlined.AccountBalance,
                                color = AppColors.Info,
                                onClick = onOpenInstallments,
                                modifier = Modifier.weight(1f)
                            )
                            val overdueSuffix = if (state.overdueSettlementCount > 0) {
                                " (মেয়াদোত্তীর্ণ ${state.overdueSettlementCount} টি)"
                            } else {
                                ""
                            }
                            StatCard(
                                title = "ব্যাংকে আসা বাকি$overdueSuffix",
                                value = Fmt.taka(state.totalPartnerOutstanding),
                                icon = Icons.Outlined.PendingActions,
                                color = if (state.overdueSettlementCount > 0) AppColors.Danger else AppColors.Warning,
                                onClick = onOpenInstallments,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            item {
                FirozaCard(
                    containerColor = AppColors.PrimarySoft,
                    onClick = onOpenSettings,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dashboard_data_safety_card")
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(AppColors.Primary.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Backup,
                                contentDescription = null,
                                tint = AppColors.PrimaryDark,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "ডেটা সুরক্ষা",
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                                color = AppColors.TextPrimary
                            )
                            val backupSub = state.lastBackupAtMillis?.let {
                                "সর্বশেষ ব্যাকআপ: ${Fmt.date(it)} — নিয়মিত ব্যাকআপ নিয়ে রাখুন।"
                            } ?: "সব ডেটা একটিমাত্র ডাটাবেজে সেভ থাকে। নিয়মিত ব্যাকআপ নিয়ে রাখুন।"
                            Text(
                                text = backupSub,
                                fontSize = 13.sp,
                                color = AppColors.TextSecondary
                            )
                        }
                        Icon(
                            imageVector = Icons.Outlined.ChevronRight,
                            contentDescription = stringResource(R.string.cd_chevron_right),
                            tint = AppColors.PrimaryDark
                        )
                    }
                }
            }

            item {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "ব্র্যান্ড অনুযায়ী অগ্রগতি",
                    fontSize = 17.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = AppColors.TextPrimary
                )
            }

            items(kBrands, key = { it.id }) { brand ->
                val target = state.targetForBrand(brand.id)
                BrandCard(
                    brand = brand,
                    target = target,
                    onClick = { onOpenBrand(brand.id) }
                )
            }
        }
    }
}
