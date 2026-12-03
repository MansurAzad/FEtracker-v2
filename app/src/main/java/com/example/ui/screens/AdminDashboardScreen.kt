package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material.icons.outlined.CloudDone
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.CloudSync
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Devices
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.PendingActions
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material.icons.outlined.PointOfSale
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.outlined.TrendingUp
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.core.constants.brandById
import com.example.core.constants.kBrands
import com.example.core.security.AppPermission
import com.example.core.security.RoleAccessControl
import com.example.core.utils.Fmt
import com.example.data.model.CloudMemberProfile
import com.example.data.model.CloudSyncStatus
import com.example.data.model.StaffMember
import com.example.data.model.UserRole
import com.example.ui.components.FirozaCard
import com.example.ui.components.StatCard
import com.example.ui.theme.AppColors
import com.example.ui.viewmodel.TrackerUiState

private data class MemberRuleTarget(
    val id: String,
    val name: String,
    val emailOrPhone: String,
    val role: UserRole,
    val assignedBrandId: String,
    val branchOrShop: String,
    val isActive: Boolean,
    val deviceTag: String,
    val overrides: Map<String, Boolean>,
    val isCloudUser: Boolean,
    val sourceStaff: StaffMember? = null
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminDashboardScreen(
    state: TrackerUiState,
    onBack: () -> Unit,
    onSyncNow: () -> Unit,
    onPushAllToCloud: () -> Unit,
    onOpenCloudSyncSetup: () -> Unit,
    onOpenStaffShop: () -> Unit,
    onOpenProfitLoss: () -> Unit,
    onOpenAuditLog: () -> Unit,
    onOpenAnalytics: () -> Unit,
    onOpenBackupManager: () -> Unit,
    onOpenUserDashboard: () -> Unit,
    onSaveLocalStaffAccess: (StaffMember) -> Unit,
    onUpdateCloudMemberAccess: (
        targetUserId: String,
        role: UserRole,
        permissions: Map<String, Boolean>,
        assignedBrandId: String,
        branchOrShop: String,
        isActive: Boolean
    ) -> Unit,
    onShowMessage: (String) -> Unit
) {
    val clipboard = LocalClipboardManager.current
    var editingMember by remember { mutableStateOf<MemberRuleTarget?>(null) }
    var showMigrationDialog by remember { mutableStateOf(false) }

    if (!state.isAdmin) {
        Scaffold(
            containerColor = AppColors.Background,
            topBar = {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = AppColors.Background),
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = stringResource(R.string.cd_back))
                        }
                    },
                    title = { Text("অ্যাডমিন ড্যাশবোর্ড", fontWeight = FontWeight.Bold) }
                )
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                FirozaCard(containerColor = AppColors.DangerSoft) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Outlined.Lock, contentDescription = null, tint = AppColors.Danger, modifier = Modifier.size(40.dp))
                        Text("অ্যাডমিন অধিকার সংরক্ষিত", fontWeight = FontWeight.ExtraBold, fontSize = 17.sp, color = AppColors.TextPrimary)
                        Text(
                            text = "বর্তমান রোল (${state.appPrefs.activeRole.labelBn}) দিয়ে অ্যাডমিন কন্ট্রোল প্যানেল ব্যবহারের অনুমতি নেই।",
                            fontSize = 13.sp,
                            color = AppColors.TextSecondary
                        )
                        Button(
                            onClick = onOpenUserDashboard,
                            colors = ButtonDefaults.buttonColors(containerColor = AppColors.Primary),
                            modifier = Modifier.testTag("admin_denied_open_user_button")
                        ) {
                            Text("ইউজার ড্যাশবোর্ডে যান")
                        }
                    }
                }
            }
        }
        return
    }

    editingMember?.let { target ->
        MemberRuleEditorScreen(
            target = target,
            onDismiss = { editingMember = null },
            onConfirm = { nextRole, nextOverrides, nextBrand, nextBranch, nextActive ->
                if (target.isCloudUser) {
                    onUpdateCloudMemberAccess(target.id, nextRole, nextOverrides, nextBrand, nextBranch, nextActive)
                }
                val staffMatch = target.sourceStaff ?: state.staffMembers.firstOrNull {
                    (target.emailOrPhone.isNotBlank() && it.email.equals(target.emailOrPhone, ignoreCase = true)) ||
                        it.name.equals(target.name, ignoreCase = true)
                }
                if (staffMatch != null) {
                    onSaveLocalStaffAccess(
                        staffMatch.copy(
                            role = nextRole,
                            permissionsOverride = nextOverrides,
                            assignedBrandId = nextBrand,
                            branchOrShop = nextBranch,
                            active = nextActive
                        )
                    )
                } else if (!target.isCloudUser) {
                    onSaveLocalStaffAccess(
                        StaffMember(
                            id = target.id,
                            name = target.name,
                            role = nextRole,
                            assignedBrandId = nextBrand,
                            branchOrShop = nextBranch,
                            active = nextActive,
                            permissionsOverride = nextOverrides,
                            deviceTag = target.deviceTag
                        )
                    )
                }
                onShowMessage("${target.name}-এর অ্যাক্সেস রুল সংরক্ষণ হয়েছে")
                editingMember = null
            }
        )
        return
    }

    if (showMigrationDialog) {
        SupabaseMigrationGuideDialog(
            onDismiss = { showMigrationDialog = false },
            onCopySqlNote = { text ->
                clipboard.setText(AnnotatedString(text))
                onShowMessage("মাইগ্রেশন তথ্য কপি করা হয়েছে")
            }
        )
    }

    val cloudSyncColor = when (state.cloudSession.syncStatus) {
        CloudSyncStatus.SYNCED -> AppColors.Success
        CloudSyncStatus.SYNCING, CloudSyncStatus.IDLE -> AppColors.Info
        CloudSyncStatus.OFFLINE_QUEUED -> AppColors.Warning
        CloudSyncStatus.ERROR -> AppColors.Danger
        else -> AppColors.TextSecondary
    }
    val cloudSyncSoft = when (state.cloudSession.syncStatus) {
        CloudSyncStatus.SYNCED -> AppColors.SuccessSoft
        CloudSyncStatus.SYNCING, CloudSyncStatus.IDLE -> AppColors.InfoSoft
        CloudSyncStatus.OFFLINE_QUEUED -> AppColors.WarningSoft
        CloudSyncStatus.ERROR -> AppColors.DangerSoft
        else -> AppColors.PrimarySoft
    }

    val combinedTargets = remember(state.cloudTeamMembers, state.staffMembers) {
        val cloudTargets = state.cloudTeamMembers.map { m ->
            MemberRuleTarget(
                id = m.id,
                name = m.fullName,
                emailOrPhone = m.email.ifBlank { m.phone },
                role = m.role,
                assignedBrandId = m.assignedBrandId,
                branchOrShop = m.branchOrShop,
                isActive = m.isActive,
                deviceTag = m.deviceTag,
                overrides = m.permissions,
                isCloudUser = true,
                sourceStaff = state.staffMembers.firstOrNull {
                    m.email.isNotBlank() && it.email.equals(m.email, ignoreCase = true)
                }
            )
        }
        val cloudEmails = state.cloudTeamMembers.map { it.email.lowercase() }.filter { it.isNotBlank() }.toSet()
        val localOnlyTargets = state.staffMembers
            .filter { it.email.isBlank() || it.email.lowercase() !in cloudEmails }
            .map { s ->
                MemberRuleTarget(
                    id = s.id,
                    name = s.name,
                    emailOrPhone = s.email.ifBlank { s.phone },
                    role = s.role,
                    assignedBrandId = s.assignedBrandId,
                    branchOrShop = s.branchOrShop,
                    isActive = s.active,
                    deviceTag = s.deviceTag,
                    overrides = s.permissionsOverride,
                    isCloudUser = false,
                    sourceStaff = s
                )
            }
        cloudTargets + localOnlyTargets
    }

    val totalRevenue = state.totalDailySalesAmount + state.installmentSales.sumOf { it.totalPrice }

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
                            text = "অ্যাডমিন কন্ট্রোল ড্যাশবোর্ড",
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 18.sp,
                            color = AppColors.TextPrimary
                        )
                        Text(
                            text = "${state.shopProfile.shopName} • মাল্টি-ডিভাইস ও রুল কমান্ড",
                            fontSize = 11.5.sp,
                            color = AppColors.TextSecondary
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = onSyncNow,
                        enabled = !state.isBusy,
                        modifier = Modifier.testTag("admin_top_sync_button")
                    ) {
                        Icon(Icons.Outlined.CloudSync, contentDescription = "এখনই সিংক করুন", tint = AppColors.PrimaryDark)
                    }
                }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .testTag("admin_dashboard_list"),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // 1. Multi-Device Supabase Sync & Workspace Card
            item {
                FirozaCard(containerColor = cloudSyncSoft) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(46.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(cloudSyncColor.copy(alpha = 0.14f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = when {
                                        !state.cloudSession.isConfigured -> Icons.Outlined.CloudOff
                                        state.cloudSession.syncStatus == CloudSyncStatus.SYNCED -> Icons.Outlined.CloudDone
                                        else -> Icons.Outlined.CloudSync
                                    },
                                    contentDescription = null,
                                    tint = cloudSyncColor
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Supabase মাল্টি-ডিভাইস সিংক: ${state.cloudSession.syncStatus.labelBn}",
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 14.5.sp,
                                    color = AppColors.TextPrimary
                                )
                                val subtitle = buildString {
                                    if (state.cloudSession.hasWorkspace) {
                                        append("Workspace: ${state.cloudSession.shopName}")
                                        if (state.cloudSession.realtimeConnected) append(" • লাইভ রিয়েলটাইম চালু")
                                    } else if (state.cloudSession.isConfigured) {
                                        append("একই দোকানে একাধিক ফোন যুক্ত করতে সাইন ইন ও শপ তৈরি করুন")
                                    } else {
                                        append("AI Studio Secrets-এ SUPABASE_URL ও SUPABASE_ANON_KEY যোগ করুন")
                                    }
                                    if (state.pendingOutboxCount > 0) {
                                        append(" • কিউতে ${state.pendingOutboxCount} টি আপডেট")
                                    }
                                }
                                Text(text = subtitle, fontSize = 12.sp, color = AppColors.TextSecondary)
                            }
                        }

                        if (state.cloudSession.shopJoinCode.isNotBlank()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(AppColors.Surface)
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column {
                                    Text("অন্য ডিভাইস যুক্ত করার Join Code", fontSize = 11.5.sp, color = AppColors.TextSecondary)
                                    Text(
                                        text = state.cloudSession.shopJoinCode,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 18.sp,
                                        fontFamily = FontFamily.Monospace,
                                        color = AppColors.PrimaryDark
                                    )
                                }
                                OutlinedButton(
                                    onClick = {
                                        clipboard.setText(AnnotatedString(state.cloudSession.shopJoinCode))
                                        onShowMessage("Join Code কপি হয়েছে: ${state.cloudSession.shopJoinCode}")
                                    },
                                    modifier = Modifier.testTag("admin_copy_join_code_button")
                                ) {
                                    Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("কপি")
                                }
                            }
                        }

                        state.cloudSession.lastSyncError?.let { err ->
                            Text("ত্রুটি: $err", fontSize = 12.sp, color = AppColors.Danger, fontWeight = FontWeight.SemiBold)
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = onSyncNow,
                                enabled = !state.isBusy && state.cloudSession.hasWorkspace,
                                colors = ButtonDefaults.buttonColors(containerColor = AppColors.Primary),
                                modifier = Modifier.testTag("admin_sync_now_button")
                            ) {
                                Icon(Icons.Outlined.CloudSync, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("এখনই সিংক")
                            }
                            OutlinedButton(
                                onClick = onPushAllToCloud,
                                enabled = !state.isBusy && state.cloudSession.hasWorkspace,
                                modifier = Modifier.testTag("admin_push_all_button")
                            ) {
                                Text("সব ডেটা পুশ")
                            }
                            OutlinedButton(
                                onClick = onOpenCloudSyncSetup,
                                modifier = Modifier.testTag("admin_open_cloud_sync_button")
                            ) {
                                Text("ক্লাউড অ্যাকাউন্ট")
                            }
                            OutlinedButton(
                                onClick = { showMigrationDialog = true },
                                modifier = Modifier.testTag("admin_view_migrations_button")
                            ) {
                                Icon(Icons.Outlined.Storage, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("SQL স্কিমা")
                            }
                        }
                    }
                }
            }

            // 2. Executive KPI Overview
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "ব্যবসায়িক ওভারভিউ (Admin)",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = AppColors.TextPrimary
                    )
                    TextButton(
                        onClick = onOpenUserDashboard,
                        modifier = Modifier.testTag("admin_switch_to_user_view_button")
                    ) {
                        Icon(Icons.Outlined.PersonOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("ইউজার ড্যাশবোর্ড")
                    }
                }
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        StatCard(
                            title = "মোট বিক্রি",
                            value = Fmt.taka(totalRevenue),
                            icon = Icons.Outlined.PointOfSale,
                            color = AppColors.Primary,
                            onClick = onOpenAnalytics,
                            modifier = Modifier.weight(1f)
                        )
                        StatCard(
                            title = "নিট লাভ (P&L)",
                            value = Fmt.taka(state.pnlSummary.totalNetProfit),
                            icon = Icons.Outlined.TrendingUp,
                            color = if (state.pnlSummary.totalNetProfit >= 0.0) AppColors.Success else AppColors.Danger,
                            onClick = onOpenProfitLoss,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        StatCard(
                            title = "স্টকে হ্যান্ডসেট (${state.inStockCount} পিস)",
                            value = Fmt.taka(state.inStockValue),
                            icon = Icons.Outlined.Inventory2,
                            color = AppColors.Info,
                            onClick = onOpenAnalytics,
                            modifier = Modifier.weight(1f)
                        )
                        StatCard(
                            title = "বাকি / ক্লেইম পেন্ডিং",
                            value = "${Fmt.taka(state.totalPartnerOutstanding)} • ${state.pendingClaims} ক্লেইম",
                            icon = Icons.Outlined.PendingActions,
                            color = AppColors.Warning,
                            onClick = onOpenAuditLog,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // 3. Team, Devices & RBAC Rules Matrix
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "টিম, ডিভাইস ও ইউজার রোল/অ্যাক্সেস",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = AppColors.TextPrimary
                        )
                        Text(
                            text = "যেকোনো ইউজারের রোল, ব্র্যান্ড সীমা ও ফিচার অ্যাক্সেস নিয়ন্ত্রণ করুন",
                            fontSize = 12.sp,
                            color = AppColors.TextSecondary
                        )
                    }
                    OutlinedButton(onClick = onOpenStaffShop) {
                        Text("স্টাফ ফর্ম")
                    }
                }
            }

            if (combinedTargets.isEmpty()) {
                item {
                    FirozaCard {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text("কোনো অতিরিক্ত ইউজার/স্টাফ এখনো যুক্ত নেই", fontWeight = FontWeight.Bold, color = AppColors.TextPrimary)
                            Text(
                                text = "স্টাফ/রিটেইলার যোগ করতে 'স্টাফ ফর্ম' চাপুন অথবা অন্য ডিভাইস থেকে Join Code দিয়ে অ্যাকাউন্ট যুক্ত করুন।",
                                fontSize = 12.5.sp,
                                color = AppColors.TextSecondary
                            )
                        }
                    }
                }
            } else {
                items(combinedTargets, key = { "${it.isCloudUser}_${it.id}" }) { member ->
                    val effectivePerms = RoleAccessControl.resolvePermissions(member.role, member.overrides, member.isActive)
                    FirozaCard(
                        containerColor = if (member.isActive) AppColors.Surface else AppColors.DangerSoft,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_member_card_${member.id}")
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(42.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(if (member.isActive) AppColors.PrimarySoft else AppColors.Danger.copy(alpha = 0.14f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = if (member.isCloudUser) Icons.Outlined.Devices else Icons.Outlined.Badge,
                                        contentDescription = null,
                                        tint = if (member.isActive) AppColors.PrimaryDark else AppColors.Danger
                                    )
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${member.name}${if (!member.isActive) " (স্থগিত)" else ""}",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 15.sp,
                                        color = AppColors.TextPrimary
                                    )
                                    Text(
                                        text = buildString {
                                            append(member.role.labelBn)
                                            if (member.isCloudUser) append(" • ক্লাউড ইউজার")
                                            if (member.emailOrPhone.isNotBlank()) append(" • ${member.emailOrPhone}")
                                        },
                                        fontSize = 12.sp,
                                        color = AppColors.TextSecondary
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                val scopeText = buildString {
                                    append("${effectivePerms.size}/${AppPermission.entries.size} অনুমতি")
                                    if (member.assignedBrandId.isNotBlank()) {
                                        append(" • ${brandById(member.assignedBrandId).name.substringBefore(" ")}")
                                    }
                                    if (member.deviceTag.isNotBlank()) {
                                        append(" • ${member.deviceTag}")
                                    }
                                }
                                Text(
                                    text = scopeText,
                                    fontSize = 12.sp,
                                    color = AppColors.PrimaryDark,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.weight(1f)
                                )
                                Button(
                                    onClick = { editingMember = member },
                                    colors = ButtonDefaults.buttonColors(containerColor = AppColors.Primary),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.testTag("admin_edit_member_${member.id}")
                                ) {
                                    Icon(Icons.Outlined.Security, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("অ্যাক্সেস ও রুল")
                                }
                            }
                        }
                    }
                }
            }

            // 4. Quick Admin Management Shortcuts
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(onClick = onOpenProfitLoss) {
                        Icon(Icons.Outlined.TrendingUp, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("P&L বিশ্লেষণ")
                    }
                    OutlinedButton(onClick = onOpenAnalytics) {
                        Icon(Icons.Outlined.Analytics, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("অ্যানালিটিক্স")
                    }
                    OutlinedButton(onClick = onOpenBackupManager) {
                        Icon(Icons.Outlined.Backup, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("ব্যাকআপ ম্যানেজার")
                    }
                    OutlinedButton(onClick = onOpenAuditLog) {
                        Icon(Icons.Outlined.History, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("সম্পূর্ণ অডিট লগ")
                    }
                }
            }

            // 5. Recent Multi-Device Audit Activity
            item {
                Text(
                    text = "সাম্প্রতিক ডিভাইস ও অ্যাক্টিভিটি লগ",
                    fontSize = 15.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = AppColors.TextPrimary
                )
            }

            items(state.auditLogs.take(10), key = { it.id }) { log ->
                FirozaCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Outlined.VerifiedUser, contentDescription = null, tint = AppColors.PrimaryDark, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(log.summary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = AppColors.TextPrimary)
                            Text(
                                text = "${log.actorName.ifBlank { "System" }} (${log.actorRole.ifBlank { "-" }}) • ${Fmt.dateTime(log.createdAtMillis)}",
                                fontSize = 11.5.sp,
                                color = AppColors.TextSecondary
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MemberRuleEditorScreen(
    target: MemberRuleTarget,
    onDismiss: () -> Unit,
    onConfirm: (
        role: UserRole,
        overrides: Map<String, Boolean>,
        assignedBrandId: String,
        branchOrShop: String,
        isActive: Boolean
    ) -> Unit
) {
    BackHandler(onBack = onDismiss)

    var selectedRole by remember(target) { mutableStateOf(target.role) }
    var overrides by remember(target) { mutableStateOf(target.overrides) }
    var assignedBrand by remember(target) { mutableStateOf(target.assignedBrandId) }
    var branch by remember(target) { mutableStateOf(target.branchOrShop) }
    var isActive by remember(target) { mutableStateOf(target.isActive) }

    val resolved = remember(selectedRole, overrides, isActive) {
        RoleAccessControl.resolvePermissions(selectedRole, overrides, isActive)
    }

    Scaffold(
        containerColor = AppColors.Background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = AppColors.Background),
                navigationIcon = {
                    IconButton(onClick = onDismiss) {
                        Icon(
                            Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = stringResource(R.string.cd_back),
                            tint = AppColors.TextPrimary
                        )
                    }
                },
                title = {
                    Column {
                        Text(target.name, fontWeight = FontWeight.Bold, fontSize = 17.sp, color = AppColors.TextPrimary)
                        Text(
                            target.emailOrPhone.ifBlank { "লোকাল প্রোফাইল • রোল ও অ্যাক্সেস রুল" },
                            fontSize = 11.5.sp,
                            color = AppColors.TextSecondary
                        )
                    }
                }
            )
        },
        bottomBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(AppColors.Surface)
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                ) {
                    Text("বাতিল")
                }
                Button(
                    onClick = { onConfirm(selectedRole, overrides, assignedBrand, branch.trim(), isActive) },
                    colors = ButtonDefaults.buttonColors(containerColor = AppColors.Primary),
                    modifier = Modifier
                        .weight(1.4f)
                        .height(48.dp)
                        .testTag("rule_save_button")
                ) {
                    Text("সংরক্ষণ করুন", fontWeight = FontWeight.Bold)
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            FirozaCard {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("রোল নির্বাচন করুন", fontWeight = FontWeight.Bold, fontSize = 13.5.sp, color = AppColors.TextPrimary)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        UserRole.entries.forEach { r ->
                            FilterChip(
                                selected = selectedRole == r,
                                onClick = { selectedRole = r },
                                label = { Text(r.labelBn.substringBefore(" "), fontSize = 12.sp) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = AppColors.PrimarySoft,
                                    selectedLabelColor = AppColors.PrimaryDark
                                ),
                                modifier = Modifier.testTag("rule_role_chip_${r.name}")
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("অ্যাকাউন্ট সক্রিয় (Active)", fontWeight = FontWeight.SemiBold, fontSize = 13.5.sp, color = AppColors.TextPrimary)
                        Switch(
                            checked = isActive,
                            onCheckedChange = { isActive = it },
                            modifier = Modifier.testTag("rule_active_switch")
                        )
                    }

                    OutlinedTextField(
                        value = branch,
                        onValueChange = { branch = it },
                        label = { Text("শাখা / দোকান") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Text("নির্ধারিত ব্র্যান্ড স্কোপ", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = AppColors.TextPrimary)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FilterChip(
                            selected = assignedBrand.isBlank(),
                            onClick = { assignedBrand = "" },
                            label = { Text("সব ব্র্যান্ড") }
                        )
                        kBrands.forEach { b ->
                            FilterChip(
                                selected = assignedBrand == b.id,
                                onClick = { assignedBrand = b.id },
                                label = { Text(b.name.substringBefore(" ")) }
                            )
                        }
                    }
                }
            }

            FirozaCard {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("সুনির্দিষ্ট ফিচার অ্যাক্সেস রুল (Permissions)", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = AppColors.TextPrimary)

                    if (selectedRole == UserRole.OWNER) {
                        Text(
                            text = "মালিক (OWNER) রোলের জন্য সকল অধিকার সর্বদা সক্রিয় থাকে।",
                            fontSize = 12.5.sp,
                            color = AppColors.Success
                        )
                    } else {
                        AppPermission.entries.forEach { perm ->
                            val isPermEnabled = perm in resolved
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(end = 8.dp)
                                ) {
                                    Text(perm.labelBn, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = AppColors.TextPrimary)
                                    Text(perm.descriptionBn, fontSize = 11.sp, color = AppColors.TextSecondary)
                                }
                                Switch(
                                    checked = isPermEnabled,
                                    enabled = isActive,
                                    onCheckedChange = { checked ->
                                        val defaultHas = perm in RoleAccessControl.defaultPermissionsFor(selectedRole)
                                        val nextMap = overrides.toMutableMap()
                                        if (checked == defaultHas) {
                                            nextMap.remove(perm.key)
                                        } else {
                                            nextMap[perm.key] = checked
                                        }
                                        overrides = nextMap
                                    },
                                    modifier = Modifier.testTag("rule_perm_switch_${perm.key}")
                                )
                            }
                            HorizontalDivider(color = AppColors.Border.copy(alpha = 0.5f))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SupabaseMigrationGuideDialog(
    onDismiss: () -> Unit,
    onCopySqlNote: (String) -> Unit
) {
    val checklistText = remember {
        """
        1. supabase/migrations/202612030001_initial_schema.sql
        2. supabase/migrations/202612030002_rls_and_role_policies.sql
        3. AI Studio Secrets: SUPABASE_URL & SUPABASE_ANON_KEY
        """.trimIndent()
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = AppColors.Surface,
        title = { Text("Supabase ডাটাবেজ মাইগ্রেশন গাইড", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "প্রজেক্টের `supabase/migrations/` ফোল্ডারে সম্পূর্ণ ডাটাবেজ স্কিমা ও মাল্টি-ডিভাইস RLS রুল প্রস্তুত আছে:",
                    fontSize = 13.sp,
                    color = AppColors.TextPrimary
                )
                Text(
                    text = "• 202612030001_initial_schema.sql\n(shops, user_profiles, ১৯টি ব্যবসা টেবিল, sync_tombstones ও ট্রিগার)",
                    fontSize = 12.5.sp,
                    fontFamily = FontFamily.Monospace,
                    color = AppColors.PrimaryDark
                )
                Text(
                    text = "• 202612030002_rls_and_role_policies.sql\n(has_permission(), create_shop_and_claim_owner, join_shop_by_code, admin_update_member_access, RLS ও Realtime)",
                    fontSize = 12.5.sp,
                    fontFamily = FontFamily.Monospace,
                    color = AppColors.PrimaryDark
                )
                Text(
                    text = "Supabase SQL Editor অথবা `supabase db push` দিয়ে মাইগ্রেশন চালিয়ে AI Studio Secrets প্যানেলে SUPABASE_URL এবং SUPABASE_ANON_KEY যুক্ত করুন।",
                    fontSize = 12.5.sp,
                    color = AppColors.TextSecondary
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onCopySqlNote(checklistText) },
                colors = ButtonDefaults.buttonColors(containerColor = AppColors.Primary)
            ) {
                Text("তথ্য কপি করুন")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("বন্ধ করুন") }
        }
    )
}
