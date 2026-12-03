package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.SyncAlt
import androidx.compose.material.icons.outlined.Upload
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.core.utils.Fmt
import com.example.data.backup.ParsedBackup
import com.example.data.model.RestoreMode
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
    onShowMessage: (String) -> Unit
) {
    var pendingSyncPackage by remember { mutableStateOf<ParsedBackup?>(null) }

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
                    Text("ডিভাইস সিংক ও ইউজার রোল", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = AppColors.TextPrimary)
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
                FirozaCard(containerColor = AppColors.InfoSoft) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Outlined.CloudOff, contentDescription = null, tint = AppColors.Info)
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("অফলাইন লোকাল সিংক মোড", fontWeight = FontWeight.Bold, fontSize = 14.5.sp, color = AppColors.TextPrimary)
                            Text(
                                text = "এই অ্যাপে ক্লাউড সার্ভার সংযুক্ত নয়। তবে নিরাপদ SHA-256 চেকসামযুক্ত ডিভাইস-টু-ডিভাইস সিংক প্যাকেজ দিয়ে অন্য ফোনে ডেটা পাঠিয়ে মার্জ করতে পারবেন।",
                                fontSize = 12.5.sp,
                                color = AppColors.TextSecondary
                            )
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
                            Text("ডিভাইস-টু-ডিভাইস ডেটা ট্রান্সফার", fontWeight = FontWeight.Bold, fontSize = 15.5.sp, color = AppColors.TextPrimary)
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
                            Text("সক্রিয় ইউজার ও রোল", fontWeight = FontWeight.Bold, fontSize = 15.5.sp, color = AppColors.TextPrimary)
                        }
                        Text(
                            text = "বর্তমান সেশন: ${state.appPrefs.activeStaffName} • ${state.appPrefs.activeRole.labelBn}",
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = AppColors.PrimaryDark
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            UserRole.entries.forEach { role ->
                                FilterChip(
                                    selected = state.appPrefs.activeRole == role,
                                    onClick = {
                                        val defaultName = when (role) {
                                            UserRole.OWNER -> state.shopProfile.ownerName.ifBlank { "মালিক" }
                                            else -> role.labelBn.substringBefore(" ")
                                        }
                                        onSwitchRole(defaultName, role)
                                        onShowMessage("রোল পরিবর্তন হয়েছে: ${role.labelBn}")
                                    },
                                    label = { Text(role.labelBn.substringBefore(" "), fontSize = 12.sp) }
                                )
                            }
                        }
                        HorizontalDivider(color = AppColors.Border)
                        Text("রোল অনুযায়ী অধিকার (Role Matrix)", fontWeight = FontWeight.Bold, fontSize = 13.5.sp, color = AppColors.TextPrimary)
                        Text("• Owner: পূর্ণ নিয়ন্ত্রণ — বিক্রি, লাভ-ক্ষতি, ব্যাকআপ/রিসেট, পিন ও অডিট।", fontSize = 12.5.sp, color = AppColors.TextSecondary)
                        Text("• Manager: দৈনিক অপারেশন — বিক্রি, স্টক, কিস্তি রিসিট, ব্যাংক মিলান ও ক্লেইম।", fontSize = 12.5.sp, color = AppColors.TextSecondary)
                        Text("• Sales Staff: নতুন নগদ ও কিস্তি বিক্রি এন্ট্রি এবং IMEI স্ক্যানিং।", fontSize = 12.5.sp, color = AppColors.TextSecondary)
                        Text("• Retailer: পলিসি ডকুমেন্ট, টার্গেট ও লিফটিং স্ট্যাটাস দেখা।", fontSize = 12.5.sp, color = AppColors.TextSecondary)
                        OutlinedButton(onClick = onOpenStaffShop, shape = RoundedCornerShape(10.dp)) {
                            Text("স্টাফ ও রিটেইলার তালিকা পরিচালনা করুন")
                        }
                    }
                }
            }
        }
    }
}
