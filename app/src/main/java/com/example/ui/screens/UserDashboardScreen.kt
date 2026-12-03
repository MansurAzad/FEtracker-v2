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
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.CloudDone
import androidx.compose.material.icons.outlined.CloudSync
import androidx.compose.material.icons.outlined.CreditCard
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.PointOfSale
import androidx.compose.material.icons.outlined.QrCodeScanner
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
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
import com.example.core.constants.brandById
import com.example.core.security.AppPermission
import com.example.core.utils.Fmt
import com.example.ui.components.FirozaCard
import com.example.ui.components.StatCard
import com.example.ui.theme.AppColors
import com.example.ui.viewmodel.TrackerUiState

private data class UserWorkspaceAction(
    val tag: String,
    val label: String,
    val icon: ImageVector,
    val permission: AppPermission,
    val onClick: () -> Unit
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UserDashboardScreen(
    state: TrackerUiState,
    onBack: () -> Unit,
    onSyncNow: () -> Unit,
    onOpenAdminDashboard: () -> Unit,
    onOpenCloudSync: () -> Unit,
    onOpenScanner: () -> Unit,
    onAddDailySale: () -> Unit,
    onAddMultiSale: () -> Unit,
    onAddInstallmentSale: () -> Unit,
    onOpenStock: () -> Unit,
    onOpenBulkStock: () -> Unit,
    onOpenCustomers: () -> Unit,
    onOpenPolicies: () -> Unit,
    onOpenReminders: () -> Unit,
    onOpenTargets: () -> Unit,
    onShowMessage: (String) -> Unit
) {
    val assignedBrand = state.appPrefs.activeAssignedBrandId.takeIf { it.isNotBlank() }
    val scopedSales = remember(state.dailySales, assignedBrand) {
        if (assignedBrand == null) state.dailySales else state.dailySales.filter { it.brandId == assignedBrand }
    }
    val scopedStock = remember(state.inStockItems, assignedBrand) {
        if (assignedBrand == null) state.inStockItems else state.inStockItems.filter { it.brandId == assignedBrand }
    }
    val scopedTargets = remember(state.targets, assignedBrand) {
        if (assignedBrand == null) state.targets else state.targets.filter { it.brandId == assignedBrand }
    }
    val totalScopedTargetQty = scopedTargets.sumOf { it.targetQty }
    val totalScopedAchievedQty = scopedTargets.sumOf { it.achievedQty }
    val totalScopedSalesAmount = scopedSales.sumOf { it.totalAmount }

    val actions = listOf(
        UserWorkspaceAction("user_action_scan", "বারকোড স্ক্যান", Icons.Outlined.QrCodeScanner, AppPermission.USE_SCANNER, onOpenScanner),
        UserWorkspaceAction("user_action_daily_sale", "+ নগদ বিক্রি", Icons.Outlined.PointOfSale, AppPermission.MANAGE_SALES, onAddDailySale),
        UserWorkspaceAction("user_action_multi_sale", "মাল্টি বিক্রি", Icons.Outlined.QrCodeScanner, AppPermission.MANAGE_SALES, onAddMultiSale),
        UserWorkspaceAction("user_action_emi_sale", "নতুন কিস্তি", Icons.Outlined.CreditCard, AppPermission.MANAGE_SALES, onAddInstallmentSale),
        UserWorkspaceAction("user_action_stock", "স্টক দেখুন", Icons.Outlined.Inventory2, AppPermission.MANAGE_STOCK, onOpenStock),
        UserWorkspaceAction("user_action_bulk_stock", "ব্যাচ স্টক", Icons.Outlined.Inventory2, AppPermission.MANAGE_STOCK, onOpenBulkStock),
        UserWorkspaceAction("user_action_customers", "গ্রাহক তালিকা", Icons.Outlined.Groups, AppPermission.MANAGE_CUSTOMERS, onOpenCustomers)
    )

    Scaffold(
        containerColor = AppColors.Background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = AppColors.Background),
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = stringResource(R.string.cd_back), tint = AppColors.TextPrimary)
                    }
                },
                title = {
                    Column {
                        Text(
                            text = "ইউজার ও স্টাফ ড্যাশবোর্ড",
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 18.sp,
                            color = AppColors.TextPrimary
                        )
                        Text(
                            text = "${state.appPrefs.activeStaffName} • ${state.appPrefs.activeRole.labelBn}",
                            fontSize = 11.5.sp,
                            color = AppColors.TextSecondary
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = onSyncNow,
                        enabled = !state.isBusy,
                        modifier = Modifier.testTag("user_sync_now_button")
                    ) {
                        Icon(Icons.Outlined.CloudSync, contentDescription = "ক্লাউড সিংক", tint = AppColors.PrimaryDark)
                    }
                }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .testTag("user_dashboard_list"),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (!state.appPrefs.activeUserIsActive) {
                item {
                    FirozaCard(
                        containerColor = AppColors.DangerSoft,
                        modifier = Modifier.testTag("user_suspended_banner")
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Outlined.Lock, contentDescription = null, tint = AppColors.Danger)
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = "আপনার অ্যাকাউন্টটি অ্যাডমিন কর্তৃক সাময়িকভাবে স্থগিত (Suspended) করা হয়েছে।",
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                color = AppColors.Danger
                            )
                        }
                    }
                }
            }

            // 1. User Identity & Sync Status Banner
            item {
                FirozaCard(containerColor = AppColors.PrimarySoft) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(AppColors.Primary.copy(alpha = 0.16f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Outlined.VerifiedUser, contentDescription = null, tint = AppColors.PrimaryDark)
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${state.appPrefs.activeStaffName} (${state.appPrefs.activeRole.labelBn})",
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 15.sp,
                                    color = AppColors.TextPrimary
                                )
                                val brandLabel = assignedBrand?.let { "দায়িত্বপ্রাপ্ত ব্র্যান্ড: ${brandById(it).name}" } ?: "সকল ব্র্যান্ডের স্কোপ"
                                Text(
                                    text = "$brandLabel • ${state.cloudSession.syncStatus.labelBn}",
                                    fontSize = 12.sp,
                                    color = AppColors.PrimaryDark
                                )
                            }
                            if (state.cloudSession.hasWorkspace) {
                                Icon(
                                    imageVector = Icons.Outlined.CloudDone,
                                    contentDescription = "ক্লাউড যুক্ত",
                                    tint = AppColors.Success,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (state.isAdmin) {
                                OutlinedButton(
                                    onClick = onOpenAdminDashboard,
                                    modifier = Modifier.testTag("user_switch_to_admin_button")
                                ) {
                                    Icon(Icons.Outlined.AdminPanelSettings, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("অ্যাডমিন কন্ট্রোল")
                                }
                            }
                            OutlinedButton(onClick = onOpenCloudSync) {
                                Text("ক্লাউড ও রোল সেটিংস")
                            }
                        }
                    }
                }
            }

            // 2. Role-Scoped KPI Cards (No sensitive buy price/profit unless VIEW_PROFIT_LOSS allowed)
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        StatCard(
                            title = if (assignedBrand != null) "আপনার ব্র্যান্ড বিক্রি" else "নগদ বিক্রি (${scopedSales.size})",
                            value = Fmt.taka(totalScopedSalesAmount),
                            icon = Icons.Outlined.PointOfSale,
                            color = AppColors.Primary,
                            onClick = {
                                if (state.hasPermission(AppPermission.MANAGE_SALES)) onAddDailySale()
                                else onShowMessage("নগদ বিক্রি এন্ট্রির অনুমতি নেই")
                            },
                            modifier = Modifier.weight(1f)
                        )
                        StatCard(
                            title = "টার্গেট অর্জন",
                            value = "${Fmt.qty(totalScopedAchievedQty)} / ${Fmt.qty(totalScopedTargetQty)} পিস",
                            icon = Icons.Outlined.Flag,
                            color = AppColors.Success,
                            onClick = onOpenTargets,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        StatCard(
                            title = "স্টকে হ্যান্ডসেট",
                            value = "${Fmt.qty(scopedStock.size)} পিস",
                            icon = Icons.Outlined.Inventory2,
                            color = AppColors.Info,
                            onClick = onOpenStock,
                            modifier = Modifier.weight(1f)
                        )
                        StatCard(
                            title = "রিমাইন্ডার ও ফলোআপ",
                            value = "${state.pendingRemindersCount} টি",
                            icon = Icons.Outlined.NotificationsActive,
                            color = AppColors.Warning,
                            onClick = onOpenReminders,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            if (!state.hasPermission(AppPermission.VIEW_PROFIT_LOSS)) {
                item {
                    FirozaCard(
                        containerColor = AppColors.InfoSoft,
                        modifier = Modifier.testTag("user_restricted_profit_notice")
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Outlined.Lock, contentDescription = null, tint = AppColors.Info, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "প্রাইভেসি রুল: কেনা দাম ও নিট লাভ-ক্ষতির হিসাব শুধুমাত্র অনুমোদিত ম্যানেজার/অ্যাডমিনের জন্য দৃশ্যমান।",
                                fontSize = 12.sp,
                                color = AppColors.TextSecondary
                            )
                        }
                    }
                }
            }

            // 3. Permission-Gated Quick Actions
            item {
                Text(
                    text = "কাজের দ্রুত বাটন (অ্যাক্সেস অনুযায়ী)",
                    fontSize = 15.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = AppColors.TextPrimary
                )
            }

            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    actions.forEach { act ->
                        val allowed = state.hasPermission(act.permission)
                        FilledTonalButton(
                            onClick = {
                                if (allowed) {
                                    act.onClick()
                                } else {
                                    onShowMessage("অধিকার নেই: '${act.permission.labelBn}' অ্যাডমিন থেকে চালু করতে হবে")
                                }
                            },
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = if (allowed) AppColors.PrimarySoft else AppColors.Border.copy(alpha = 0.55f),
                                contentColor = if (allowed) AppColors.PrimaryDark else AppColors.TextSecondary
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.testTag(act.tag)
                        ) {
                            Icon(
                                imageVector = if (allowed) act.icon else Icons.Outlined.Lock,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(act.label, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }

            // 4. Active Permission Chips
            item {
                FirozaCard {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "আপনার অনুমোদিত অধিকার (${state.resolvedPermissions.size}/${AppPermission.entries.size})",
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = AppColors.TextPrimary
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            state.resolvedPermissions.forEach { perm ->
                                Row(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(AppColors.SuccessSoft)
                                        .padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Outlined.CheckCircle, contentDescription = null, tint = AppColors.Success, modifier = Modifier.size(14.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(perm.labelBn, fontSize = 11.5.sp, color = AppColors.Success, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    }
                }
            }

            // 5. Scoped Brand Targets Progress
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "টার্গেট অগ্রগতি",
                        fontSize = 15.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = AppColors.TextPrimary
                    )
                    TextButton(onClick = onOpenPolicies) {
                        Icon(Icons.Outlined.Description, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("পলিসি দেখুন")
                    }
                }
            }

            items(scopedTargets, key = { it.brandId }) { t ->
                val brand = brandById(t.brandId)
                FirozaCard(onClick = onOpenTargets, modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(brand.name, fontWeight = FontWeight.Bold, fontSize = 14.5.sp, color = AppColors.TextPrimary)
                            Text(
                                text = "${t.achievedQty} / ${t.targetQty} পিস",
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 13.sp,
                                color = AppColors.PrimaryDark
                            )
                        }
                        LinearProgressIndicator(
                            progress = { t.progress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(7.dp)
                                .clip(RoundedCornerShape(4.dp)),
                            color = AppColors.Primary,
                            trackColor = AppColors.PrimarySoft
                        )
                    }
                }
            }
        }
    }
}
