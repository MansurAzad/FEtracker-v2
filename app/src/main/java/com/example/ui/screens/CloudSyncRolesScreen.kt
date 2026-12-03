package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.CloudDone
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.CloudSync
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.GroupAdd
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material.icons.outlined.SyncAlt
import androidx.compose.material.icons.outlined.Upload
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
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.core.security.AppPermission
import com.example.core.utils.Fmt
import com.example.data.backup.ParsedBackup
import com.example.data.model.CloudSyncStatus
import com.example.data.model.UserRole
import com.example.ui.components.FirozaCard
import com.example.ui.theme.AppColors
import com.example.ui.viewmodel.TrackerUiState
import com.example.ui.viewmodel.TrackerViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CloudSyncRolesScreen(
    state: TrackerUiState,
    onBack: () -> Unit,
    onExportSyncPackage: () -> Unit,
    onImportSyncUri: (Uri, (Result<TrackerViewModel.BackupReadOutcome>) -> Unit) -> Unit,
    onConfirmSyncMerge: (ParsedBackup) -> Unit,
    onSwitchRole: (String, UserRole) -> Unit,
    onOpenStaffShop: () -> Unit,
    onOpenAdminDashboard: () -> Unit = {},
    onOpenUserDashboard: () -> Unit = {},
    onSignInSupabase: (String, String) -> Unit = { _, _ -> },
    onSignUpSupabase: (String, String, String) -> Unit = { _, _, _ -> },
    onCreateShopWorkspace: (String, String, String) -> Unit = { _, _, _ -> },
    onJoinShopWorkspace: (String, String, String) -> Unit = { _, _, _ -> },
    onSyncNow: () -> Unit = {},
    onPushAllToCloud: () -> Unit = {},
    onSignOutSupabase: () -> Unit = {},
    onShowMessage: (String) -> Unit
) {
    val clipboard = LocalClipboardManager.current
    var pendingSyncPackage by remember { mutableStateOf<ParsedBackup?>(null) }

    var isSignUpMode by remember { mutableStateOf(false) }
    var authName by remember { mutableStateOf(state.shopProfile.ownerName) }
    var authEmail by remember { mutableStateOf("") }
    var authPassword by remember { mutableStateOf("") }

    var isJoinMode by remember { mutableStateOf(false) }
    var newShopName by remember { mutableStateOf(state.shopProfile.shopName) }
    var ownerFullName by remember { mutableStateOf(state.cloudSession.fullName.ifBlank { state.shopProfile.ownerName }) }
    var ownerPhone by remember { mutableStateOf(state.shopProfile.shopPhone) }
    var joinCodeInput by remember { mutableStateOf("") }

    val importSyncLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            onImportSyncUri(uri) { res ->
                res.onSuccess { outcome ->
                    when (outcome) {
                        is TrackerViewModel.BackupReadOutcome.Ready -> pendingSyncPackage = outcome.backup
                        is TrackerViewModel.BackupReadOutcome.PasswordRequired ->
                            onShowMessage("পাসওয়ার্ড-সুরক্ষিত ব্যাকআপ Settings থেকে আনলক করুন")
                    }
                }.onFailure { err ->
                    onShowMessage(err.message ?: "সিংক প্যাকেজ পড়া যায়নি")
                }
            }
        }
    }

    pendingSyncPackage?.let { pkg ->
        AlertDialog(
            onDismissRequest = { pendingSyncPackage = null },
            containerColor = AppColors.Surface,
            title = { Text("সিংক প্যাকেজ মার্জ করবেন?", fontWeight = FontWeight.Bold) },
            text = {
                Text("এই প্যাকেজে ${pkg.totalRecords} টি রেকর্ড আছে। Merge করলে বর্তমান ডেটার সাথে নতুন রেকর্ডগুলো একীভূত হবে।")
            },
            confirmButton = {
                Button(
                    onClick = {
                        pendingSyncPackage = null
                        onConfirmSyncMerge(pkg)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AppColors.Primary),
                    modifier = Modifier.testTag("confirm_sync_merge_button")
                ) { Text("মার্জ করুন") }
            },
            dismissButton = {
                TextButton(onClick = { pendingSyncPackage = null }) { Text("বাতিল") }
            }
        )
    }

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
                    Text("ক্লাউড সিংক ও ইউজার রোল", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = AppColors.TextPrimary)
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
            item {
                val cloud = state.cloudSession
                val headerSoft = when {
                    !cloud.isConfigured -> AppColors.WarningSoft
                    cloud.syncStatus == CloudSyncStatus.ERROR -> AppColors.DangerSoft
                    cloud.hasWorkspace -> AppColors.SuccessSoft
                    else -> AppColors.InfoSoft
                }
                val headerTint = when {
                    !cloud.isConfigured -> AppColors.Warning
                    cloud.syncStatus == CloudSyncStatus.ERROR -> AppColors.Danger
                    cloud.hasWorkspace -> AppColors.Success
                    else -> AppColors.Info
                }
                FirozaCard(
                    containerColor = headerSoft,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("cloud_supabase_status_card")
                ) {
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
                                    .background(headerTint.copy(alpha = 0.14f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = when {
                                        cloud.syncStatus == CloudSyncStatus.SYNCING -> Icons.Outlined.CloudSync
                                        cloud.hasWorkspace -> Icons.Outlined.CloudDone
                                        else -> Icons.Outlined.CloudOff
                                    },
                                    contentDescription = null,
                                    tint = headerTint
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = when {
                                        !cloud.isConfigured -> "সুপাবেজ (Supabase) কনফিগার করা বাকি"
                                        cloud.hasWorkspace -> "মাল্টি-ডিভাইস ক্লাউড সংযুক্ত (${cloud.shopName})"
                                        cloud.isSignedIn -> "লগইন সম্পন্ন — ওয়ার্কস্পেস যুক্ত করুন"
                                        else -> "সুপাবেজ (Supabase) মাল্টি-ডিভাইস সিংক"
                                    },
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 15.sp,
                                    color = AppColors.TextPrimary
                                )
                                Text(
                                    text = when {
                                        !cloud.isConfigured ->
                                            "AI Studio Secrets প্যানেল অথবা .env ফাইলে SUPABASE_URL এবং SUPABASE_ANON_KEY যুক্ত করে অ্যাপ বিল্ড করলে সব ডিভাইসে রিয়েলটাইম সিংক চালু হবে।"
                                        cloud.hasWorkspace ->
                                            "স্ট্যাটাস: ${cloud.syncStatus.labelBn} • রোল: ${cloud.role.labelBn} • বাকি সিংক: ${state.pendingOutboxCount} টি"
                                        cloud.isSignedIn ->
                                            "ইমেইল: ${cloud.email} • নতুন দোকান তৈরি করুন অথবা অন্য ডিভাইসের Join Code দিন।"
                                        else ->
                                            "ইমেইল-পাসওয়ার্ড দিয়ে লগইন করলে আপনার সব ডিভাইস থেকে ডেটা রিয়েলটাইমে সিংক ও নিয়ন্ত্রণ হবে।"
                                    },
                                    fontSize = 12.5.sp,
                                    color = AppColors.TextSecondary
                                )
                            }
                        }
                        if (!cloud.lastSyncError.isNullOrBlank()) {
                            Text(
                                text = "সর্বশেষ ত্রুটি: ${cloud.lastSyncError}",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = AppColors.Danger
                            )
                        }
                    }
                }
            }

            if (state.cloudSession.isConfigured && !state.cloudSession.isSignedIn) {
                item {
                    FirozaCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("cloud_auth_card")
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                FilterChip(
                                    selected = !isSignUpMode,
                                    onClick = { isSignUpMode = false },
                                    label = { Text("লগইন") },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = AppColors.PrimarySoft,
                                        selectedLabelColor = AppColors.PrimaryDark
                                    ),
                                    modifier = Modifier.testTag("cloud_auth_signin_tab")
                                )
                                FilterChip(
                                    selected = isSignUpMode,
                                    onClick = { isSignUpMode = true },
                                    label = { Text("নতুন অ্যাকাউন্ট") },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = AppColors.PrimarySoft,
                                        selectedLabelColor = AppColors.PrimaryDark
                                    ),
                                    modifier = Modifier.testTag("cloud_auth_signup_tab")
                                )
                            }
                            if (isSignUpMode) {
                                OutlinedTextField(
                                    value = authName,
                                    onValueChange = { authName = it },
                                    label = { Text("পূর্ণ নাম *") },
                                    singleLine = true,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("cloud_name_input")
                                )
                            }
                            OutlinedTextField(
                                value = authEmail,
                                onValueChange = { authEmail = it },
                                label = { Text("ইমেইল *") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("cloud_email_input")
                            )
                            OutlinedTextField(
                                value = authPassword,
                                onValueChange = { authPassword = it },
                                label = { Text("পাসওয়ার্ড (কমপক্ষে ৬ অক্ষর) *") },
                                visualTransformation = PasswordVisualTransformation(),
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("cloud_password_input")
                            )
                            Button(
                                onClick = {
                                    val cleanEmail = authEmail.trim()
                                    if (cleanEmail.isBlank() || authPassword.length < 6) {
                                        onShowMessage("সঠিক ইমেইল এবং কমপক্ষে ৬ অক্ষরের পাসওয়ার্ড দিন")
                                    } else if (isSignUpMode) {
                                        onSignUpSupabase(cleanEmail, authPassword, authName.trim().ifBlank { cleanEmail.substringBefore("@") })
                                    } else {
                                        onSignInSupabase(cleanEmail, authPassword)
                                    }
                                },
                                enabled = !state.isBusy,
                                colors = ButtonDefaults.buttonColors(containerColor = AppColors.Primary),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("cloud_auth_submit_button")
                            ) {
                                Text(
                                    text = if (isSignUpMode) "সাইন-আপ করুন" else "সুপাবেজে লগইন করুন",
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            } else if (state.cloudSession.isSignedIn && !state.cloudSession.hasWorkspace) {
                item {
                    FirozaCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("cloud_workspace_setup_card")
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("দোকান ওয়ার্কস্পেস সেটআপ", fontWeight = FontWeight.Bold, fontSize = 15.5.sp, color = AppColors.TextPrimary)
                                TextButton(
                                    onClick = onSignOutSupabase,
                                    modifier = Modifier.testTag("cloud_signout_button")
                                ) {
                                    Text("সাইন আউট", color = AppColors.Danger)
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                FilterChip(
                                    selected = !isJoinMode,
                                    onClick = { isJoinMode = false },
                                    label = { Text("নতুন দোকান তৈরি (Owner)") },
                                    modifier = Modifier.testTag("workspace_mode_create_chip")
                                )
                                FilterChip(
                                    selected = isJoinMode,
                                    onClick = { isJoinMode = true },
                                    label = { Text("কোড দিয়ে যোগ দিন") },
                                    modifier = Modifier.testTag("workspace_mode_join_chip")
                                )
                            }
                            if (!isJoinMode) {
                                OutlinedTextField(
                                    value = newShopName,
                                    onValueChange = { newShopName = it },
                                    label = { Text("দোকানের নাম *") },
                                    singleLine = true,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("create_shop_name_input")
                                )
                                OutlinedTextField(
                                    value = ownerFullName,
                                    onValueChange = { ownerFullName = it },
                                    label = { Text("মালিকের নাম") },
                                    singleLine = true,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth()
                                )
                                OutlinedTextField(
                                    value = ownerPhone,
                                    onValueChange = { ownerPhone = it },
                                    label = { Text("মোবাইল নম্বর") },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Button(
                                    onClick = {
                                        if (newShopName.isBlank()) {
                                            onShowMessage("দোকানের নাম লিখুন")
                                        } else {
                                            onCreateShopWorkspace(newShopName.trim(), ownerFullName.trim(), ownerPhone.trim())
                                        }
                                    },
                                    enabled = !state.isBusy,
                                    colors = ButtonDefaults.buttonColors(containerColor = AppColors.Primary),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("create_shop_button")
                                ) {
                                    Icon(Icons.Outlined.Storefront, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("দোকান ওয়ার্কস্পেস তৈরি করুন", fontWeight = FontWeight.Bold)
                                }
                            } else {
                                OutlinedTextField(
                                    value = joinCodeInput,
                                    onValueChange = { joinCodeInput = it.uppercase() },
                                    label = { Text("৬ অক্ষরের Join Code *") },
                                    singleLine = true,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("join_code_input")
                                )
                                OutlinedTextField(
                                    value = ownerFullName,
                                    onValueChange = { ownerFullName = it },
                                    label = { Text("আপনার নাম") },
                                    singleLine = true,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth()
                                )
                                OutlinedTextField(
                                    value = ownerPhone,
                                    onValueChange = { ownerPhone = it },
                                    label = { Text("মোবাইল নম্বর") },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Button(
                                    onClick = {
                                        if (joinCodeInput.trim().length < 4) {
                                            onShowMessage("সঠিক Join Code দিন")
                                        } else {
                                            onJoinShopWorkspace(joinCodeInput.trim(), ownerFullName.trim(), ownerPhone.trim())
                                        }
                                    },
                                    enabled = !state.isBusy,
                                    colors = ButtonDefaults.buttonColors(containerColor = AppColors.Primary),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("join_shop_button")
                                ) {
                                    Icon(Icons.Outlined.GroupAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("দোকানে যুক্ত হন", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            } else if (state.cloudSession.hasWorkspace) {
                item {
                    val cloud = state.cloudSession
                    FirozaCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("cloud_active_workspace_card")
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(cloud.shopName, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp, color = AppColors.TextPrimary)
                                    Text(
                                        text = "${cloud.fullName.ifBlank { cloud.email }} • ${cloud.role.labelBn}",
                                        fontSize = 12.5.sp,
                                        color = AppColors.PrimaryDark,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                                if (cloud.shopJoinCode.isNotBlank()) {
                                    OutlinedButton(
                                        onClick = {
                                            clipboard.setText(AnnotatedString(cloud.shopJoinCode))
                                            onShowMessage("Join Code কপি হয়েছে: ${cloud.shopJoinCode}")
                                        },
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.testTag("cloud_copy_join_code_button")
                                    ) {
                                        Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(15.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(cloud.shopJoinCode, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                    }
                                }
                            }
                            cloud.lastCloudSyncMillis?.let { ts ->
                                Text("সর্বশেষ ক্লাউড সিংক: ${Fmt.dateTime(ts)}", fontSize = 12.sp, color = AppColors.Success, fontWeight = FontWeight.SemiBold)
                            }
                            Button(
                                onClick = onSyncNow,
                                enabled = !state.isBusy,
                                colors = ButtonDefaults.buttonColors(containerColor = AppColors.Primary),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("cloud_sync_now_button")
                            ) {
                                Icon(Icons.Outlined.CloudSync, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("এখনই মাল্টি-ডিভাইস সিংক করুন", fontWeight = FontWeight.Bold)
                            }
                            OutlinedButton(
                                onClick = onPushAllToCloud,
                                enabled = !state.isBusy,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(46.dp)
                                    .testTag("cloud_push_all_button")
                            ) {
                                Icon(Icons.Outlined.CloudUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("সব লোকাল রেকর্ড ক্লাউডে পুশ করুন", fontWeight = FontWeight.SemiBold)
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (state.isAdmin) {
                                    OutlinedButton(
                                        onClick = onOpenAdminDashboard,
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.testTag("cloud_open_admin_button")
                                    ) {
                                        Icon(Icons.Outlined.AdminPanelSettings, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(5.dp))
                                        Text("অ্যাডমিন ড্যাশবোর্ড")
                                    }
                                }
                                OutlinedButton(
                                    onClick = onOpenUserDashboard,
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.testTag("cloud_open_user_button")
                                ) {
                                    Icon(Icons.Outlined.PersonOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(5.dp))
                                    Text("ইউজার ড্যাশবোর্ড")
                                }
                                OutlinedButton(
                                    onClick = onSignOutSupabase,
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.testTag("cloud_signout_button")
                                ) {
                                    Icon(Icons.AutoMirrored.Outlined.Logout, contentDescription = null, modifier = Modifier.size(16.dp), tint = AppColors.Danger)
                                    Spacer(modifier = Modifier.width(5.dp))
                                    Text("সাইন আউট", color = AppColors.Danger)
                                }
                            }
                        }
                    }
                }
            }

            item {
                FirozaCard {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Outlined.SyncAlt, contentDescription = null, tint = AppColors.Primary)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("অফলাইন ডিভাইস-টু-ডিভাইস ডেটা ট্রান্সফার", fontWeight = FontWeight.Bold, fontSize = 15.5.sp, color = AppColors.TextPrimary)
                        }
                        state.appPrefs.lastSyncTransferAtMillis?.let { ts ->
                            Text("সর্বশেষ সিংক প্যাকেজ: ${Fmt.dateTime(ts)}", fontSize = 12.5.sp, color = AppColors.Success, fontWeight = FontWeight.SemiBold)
                        }
                        Button(
                            onClick = onExportSyncPackage,
                            enabled = !state.isBusy,
                            colors = ButtonDefaults.buttonColors(containerColor = AppColors.Primary),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("export_sync_package_button")
                        ) {
                            Icon(Icons.Outlined.Upload, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("সিংক প্যাকেজ তৈরি ও শেয়ার করুন", fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(
                            onClick = { importSyncLauncher.launch(arrayOf("application/json", "*/*")) },
                            enabled = !state.isBusy,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("import_sync_package_button")
                        ) {
                            Icon(Icons.Outlined.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("অন্য ডিভাইসের সিংক প্যাকেজ মার্জ করুন", fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }

            item {
                val isCloudNonAdmin = state.cloudSession.hasWorkspace && !state.isAdmin
                FirozaCard {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Outlined.AdminPanelSettings, contentDescription = null, tint = AppColors.PrimaryDark)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("সক্রিয় ইউজার ও রোল (Role Access)", fontWeight = FontWeight.Bold, fontSize = 15.5.sp, color = AppColors.TextPrimary)
                        }
                        Text(
                            text = "বর্তমান সেশন: ${state.appPrefs.activeStaffName} • ${state.appPrefs.activeRole.labelBn}",
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = AppColors.PrimaryDark
                        )
                        if (isCloudNonAdmin) {
                            Text(
                                text = "ক্লাউড ওয়ার্কস্পেসে শুধুমাত্র অ্যাডমিন (Owner) রোল পরিবর্তন করতে পারবেন।",
                                fontSize = 12.sp,
                                color = AppColors.TextSecondary
                            )
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            UserRole.entries.forEach { role ->
                                FilterChip(
                                    selected = state.appPrefs.activeRole == role,
                                    enabled = !isCloudNonAdmin,
                                    onClick = {
                                        if (isCloudNonAdmin) {
                                            onShowMessage("ক্লাউড ওয়ার্কস্পেসে শুধু Owner রোল পরিবর্তন করতে পারবেন")
                                        } else {
                                            val defaultName = when (role) {
                                                UserRole.OWNER -> state.shopProfile.ownerName.ifBlank { "মালিক" }
                                                else -> role.labelBn.substringBefore(" ")
                                            }
                                            onSwitchRole(defaultName, role)
                                            onShowMessage("রোল পরিবর্তন হয়েছে: ${role.labelBn}")
                                        }
                                    },
                                    label = { Text(role.labelBn.substringBefore(" "), fontSize = 12.sp) },
                                    modifier = Modifier.testTag("role_chip_${role.name.lowercase()}")
                                )
                            }
                        }
                        HorizontalDivider(color = AppColors.Border)
                        Text("রোল অনুযায়ী অধিকার (Role Matrix)", fontWeight = FontWeight.Bold, fontSize = 13.5.sp, color = AppColors.TextPrimary)
                        Text("• Owner / Admin: পূর্ণ নিয়ন্ত্রণ — অ্যাডমিন ড্যাশবোর্ড, লাভ-ক্ষতি, ব্যাকআপ, স্টাফ ও রোল রুল।", fontSize = 12.5.sp, color = AppColors.TextSecondary)
                        Text("• Manager: দৈনিক অপারেশন — বিক্রি, স্টক, কিস্তি রিসিট, ব্যাংক মিলান, রিপোর্ট ও ক্লেইম।", fontSize = 12.5.sp, color = AppColors.TextSecondary)
                        Text("• Sales Staff: নতুন নগদ ও কিস্তি বিক্রি এন্ট্রি, গ্রাহক ও IMEI স্ক্যানিং।", fontSize = 12.5.sp, color = AppColors.TextSecondary)
                        Text("• Retailer: পলিসি ডকুমেন্ট, টার্গেট ও লিফটিং স্ট্যাটাস দেখা।", fontSize = 12.5.sp, color = AppColors.TextSecondary)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (state.hasPermission(AppPermission.MANAGE_STAFF_ROLES)) {
                                OutlinedButton(
                                    onClick = onOpenStaffShop,
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("স্টাফ ও রিটেইলার পরিচালনা", fontSize = 12.sp)
                                }
                            }
                            if (state.isAdmin) {
                                OutlinedButton(
                                    onClick = onOpenAdminDashboard,
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("অ্যাডমিন প্যানেল", fontSize = 12.sp)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
