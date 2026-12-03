package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.DeleteForever
import androidx.compose.material.icons.outlined.EnhancedEncryption
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.outlined.SyncAlt
import androidx.compose.material.icons.outlined.TableView
import androidx.compose.material.icons.outlined.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.core.i18n.LocalAppStrings
import com.example.core.security.AppPermission
import com.example.core.utils.Fmt
import com.example.data.backup.ParsedBackup
import com.example.data.model.AppLanguage
import com.example.data.model.AppThemeMode
import com.example.data.model.RestoreMode
import com.example.ui.components.FirozaCard
import com.example.ui.theme.AppColors
import com.example.ui.viewmodel.TrackerUiState
import com.example.ui.viewmodel.TrackerViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    state: TrackerUiState,
    onBack: () -> Unit,
    onBackupJson: (password: String?) -> Unit,
    onBackupDatabase: () -> Unit,
    onExportCsv: () -> Unit,
    onExportProfitLossCsv: () -> Unit = {},
    onPickRestoreUri: (Uri, (Result<TrackerViewModel.BackupReadOutcome>) -> Unit) -> Unit,
    onUnlockEncryptedBackup: (rawText: String, password: String, (Result<ParsedBackup>) -> Unit) -> Unit = { _, _, _ -> },
    onConfirmRestore: (ParsedBackup, RestoreMode) -> Unit,
    onLoadSafetySnapshot: ((Result<ParsedBackup>) -> Unit) -> Unit = {},
    onOpenPinSetup: () -> Unit = {},
    onLockNow: () -> Unit = {},
    onThemeModeChange: (AppThemeMode) -> Unit = {},
    onLanguageChange: (AppLanguage) -> Unit = {},
    onAutoLockChange: (Boolean) -> Unit = {},
    onOpenBackupManager: () -> Unit = {},
    onOpenAuditLog: () -> Unit = {},
    onOpenCloudSyncRoles: () -> Unit = {},
    onClearAllData: () -> Unit,
    onShowMessage: (String) -> Unit
) {
    val strings = LocalAppStrings.current
    val clipboard = LocalClipboardManager.current
    val canViewPnl = state.hasPermission(AppPermission.VIEW_PROFIT_LOSS)
    val canViewReports = state.hasPermission(AppPermission.VIEW_ANALYTICS_REPORTS)
    val canManageBackup = state.hasPermission(AppPermission.MANAGE_BACKUP_SYNC)
    val canViewAudit = state.hasPermission(AppPermission.VIEW_AUDIT_LOG)
    var pendingRestore by remember { mutableStateOf<ParsedBackup?>(null) }
    var restoreMode by remember { mutableStateOf(RestoreMode.MERGE) }
    var pendingEncryptedRaw by remember { mutableStateOf<String?>(null) }
    var decryptPassword by remember { mutableStateOf("") }
    var decryptError by remember { mutableStateOf<String?>(null) }

    var showEncryptBackupDialog by remember { mutableStateOf(false) }
    var encryptPassword by remember { mutableStateOf("") }
    var encryptConfirm by remember { mutableStateOf("") }
    var encryptError by remember { mutableStateOf<String?>(null) }

    var showResetConfirm by remember { mutableStateOf(false) }

    val openDocumentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            onPickRestoreUri(uri) { result ->
                result.onSuccess { outcome ->
                    when (outcome) {
                        is TrackerViewModel.BackupReadOutcome.Ready -> {
                            restoreMode = RestoreMode.MERGE
                            pendingRestore = outcome.backup
                        }
                        is TrackerViewModel.BackupReadOutcome.PasswordRequired -> {
                            decryptPassword = ""
                            decryptError = null
                            pendingEncryptedRaw = outcome.rawEncryptedText
                        }
                    }
                }.onFailure { err ->
                    onShowMessage(err.message ?: "ফাইল পড়া যায়নি")
                }
            }
        }
    }

    if (showEncryptBackupDialog) {
        AlertDialog(
            onDismissRequest = { showEncryptBackupDialog = false },
            containerColor = AppColors.Surface,
            title = { Text("পাসওয়ার্ড-সুরক্ষিত ব্যাকআপ", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "এই ব্যাকআপ ফাইল AES-256 এনক্রিপ্টেড থাকবে। রিস্টোর করার সময় একই পাসওয়ার্ড লাগবে।",
                        fontSize = 13.sp,
                        color = AppColors.TextSecondary
                    )
                    OutlinedTextField(
                        value = encryptPassword,
                        onValueChange = { encryptPassword = it; encryptError = null },
                        label = { Text("পাসওয়ার্ড (কমপক্ষে ৪ অক্ষর)") },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("backup_encrypt_password_input")
                    )
                    OutlinedTextField(
                        value = encryptConfirm,
                        onValueChange = { encryptConfirm = it; encryptError = null },
                        label = { Text("পাসওয়ার্ড নিশ্চিত করুন") },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("backup_encrypt_confirm_input")
                    )
                    encryptError?.let { msg ->
                        Text(text = msg, color = AppColors.Danger, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        when {
                            encryptPassword.length < 4 -> encryptError = "পাসওয়ার্ড কমপক্ষে ৪ অক্ষরের দিন"
                            encryptPassword != encryptConfirm -> encryptError = "দুইটি পাসওয়ার্ড মেলেনি"
                            else -> {
                                val pass = encryptPassword
                                showEncryptBackupDialog = false
                                onBackupJson(pass)
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AppColors.Primary),
                    modifier = Modifier.testTag("confirm_encrypted_backup_button")
                ) { Text("এনক্রিপ্টেড ব্যাকআপ নিন") }
            },
            dismissButton = {
                TextButton(onClick = { showEncryptBackupDialog = false }) { Text("বাতিল") }
            }
        )
    }

    pendingEncryptedRaw?.let { rawEncrypted ->
        AlertDialog(
            onDismissRequest = { pendingEncryptedRaw = null },
            containerColor = AppColors.Surface,
            title = { Text("এনক্রিপ্টেড ব্যাকআপ আনলক করুন", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "এই ব্যাকআপ ফাইলটি পাসওয়ার্ড দিয়ে সুরক্ষিত। রিস্টোর করতে পাসওয়ার্ড দিন।",
                        fontSize = 13.sp,
                        color = AppColors.TextSecondary
                    )
                    OutlinedTextField(
                        value = decryptPassword,
                        onValueChange = { decryptPassword = it; decryptError = null },
                        label = { Text("ব্যাকআপের পাসওয়ার্ড") },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("encrypted_restore_password_input")
                    )
                    decryptError?.let { msg ->
                        Text(text = msg, color = AppColors.Danger, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (decryptPassword.isEmpty()) {
                            decryptError = "পাসওয়ার্ড লিখুন"
                            return@Button
                        }
                        onUnlockEncryptedBackup(rawEncrypted, decryptPassword) { res ->
                            res.onSuccess { parsed ->
                                pendingEncryptedRaw = null
                                restoreMode = RestoreMode.MERGE
                                pendingRestore = parsed
                            }.onFailure { err ->
                                decryptError = err.message ?: "পাসওয়ার্ড ভুল হয়েছে"
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AppColors.Primary),
                    modifier = Modifier.testTag("unlock_encrypted_backup_button")
                ) { Text("আনলক ও যাচাই করুন") }
            },
            dismissButton = {
                TextButton(onClick = { pendingEncryptedRaw = null }) { Text("বাতিল") }
            }
        )
    }

    pendingRestore?.let { parsed ->
        AlertDialog(
            onDismissRequest = { pendingRestore = null },
            containerColor = AppColors.Surface,
            title = { Text("ব্যাকআপ থেকে রিস্টোর করবেন?", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "এই ব্যাকআপে মোট ${parsed.totalRecords} টি রেকর্ড আছে${if (parsed.wasEncrypted) " (পাসওয়ার্ড যাচাইকৃত)" else ""}।",
                        fontSize = 13.5.sp,
                        color = AppColors.TextPrimary
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { restoreMode = RestoreMode.MERGE },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = restoreMode == RestoreMode.MERGE,
                            onClick = { restoreMode = RestoreMode.MERGE },
                            colors = RadioButtonDefaults.colors(selectedColor = AppColors.Primary)
                        )
                        Column {
                            Text("একীভূত করুন (Merge — প্রস্তাবিত)", fontWeight = FontWeight.SemiBold, fontSize = 13.5.sp)
                            Text("বর্তমান ডেটা অক্ষত রেখে ব্যাকআপের নতুন রেকর্ড যোগ/আপডেট হবে।", fontSize = 12.sp, color = AppColors.TextSecondary)
                        }
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { restoreMode = RestoreMode.REPLACE },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = restoreMode == RestoreMode.REPLACE,
                            onClick = { restoreMode = RestoreMode.REPLACE },
                            colors = RadioButtonDefaults.colors(selectedColor = AppColors.Danger)
                        )
                        Column {
                            Text("সম্পূর্ণ প্রতিস্থাপন (Replace)", fontWeight = FontWeight.SemiBold, fontSize = 13.5.sp)
                            Text("বর্তমান ডেটা বাদ দিয়ে শুধু ব্যাকআপের ডেটা বসবে (আগে সেফটি স্ন্যাপশট অটো সেভ হবে)।", fontSize = 12.sp, color = AppColors.TextSecondary)
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val mode = restoreMode
                        pendingRestore = null
                        onConfirmRestore(parsed, mode)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AppColors.Primary),
                    modifier = Modifier.testTag("confirm_restore_button")
                ) {
                    Text("রিস্টোর করুন")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingRestore = null }) {
                    Text("বাতিল")
                }
            }
        )
    }

    if (showResetConfirm) {
        AlertDialog(
            onDismissRequest = { showResetConfirm = false },
            containerColor = AppColors.Surface,
            title = { Text("সব ডেটা মুছে ফেলবেন?", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "সতর্কতা: সব ইনসেনটিভ, ক্লেইম, স্টক, কিস্তি বিক্রি, রিসিট, পলিসি নোট মুছে যাবে এবং টার্গেট ০-তে রিসেট হবে। তবে রিসেটের আগে একটি অটো সেফটি স্ন্যাপশট সেভ থাকবে।"
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showResetConfirm = false
                        onClearAllData()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AppColors.Danger)
                ) {
                    Text("সব মুছুন")
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirm = false }) {
                    Text("বাতিল")
                }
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
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = stringResource(R.string.cd_back),
                            tint = AppColors.TextPrimary
                        )
                    }
                },
                title = {
                    Text(
                        text = strings.settingsTitle,
                        fontWeight = FontWeight.Bold,
                        fontSize = 19.sp,
                        color = AppColors.TextPrimary
                    )
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp)
        ) {
            FirozaCard {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(52.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(AppColors.PrimarySoft),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Storage,
                                contentDescription = null,
                                tint = AppColors.PrimaryDark,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "একটিমাত্র ডাটাবেজ",
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 16.sp,
                                color = AppColors.TextPrimary
                            )
                            Text(
                                text = if (state.databaseAvailable) {
                                    "সব ডেটা firoza_tracker.db ফাইলে সেভ থাকে — অ্যাপ বন্ধ করলেও ডেটা থেকে যায়।"
                                } else {
                                    "ডাটাবেজ এখন পাওয়া যাচ্ছে না — ডেটা আপাতত মেমরিতে আছে।"
                                },
                                fontSize = 12.5.sp,
                                color = AppColors.TextSecondary
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    HorizontalDivider(color = AppColors.Border)
                    Spacer(modifier = Modifier.height(6.dp))

                    DbStatRow("টার্গেট (ব্র্যান্ড)", "${state.targets.size} টি")
                    DbStatRow("পুরনো মাসের টার্গেট", "${state.archivedMonthLabels.size} মাস")
                    DbStatRow("স্টক ও IMEI ইনভেন্টরি", "${state.stockItems.size} টি (${state.inStockCount} স্টকে)")
                    DbStatRow("দৈনিক বিক্রি", "${state.dailySales.size} টি")
                    DbStatRow("ব্র্যান্ড পলিসি নোট", "${state.policyNotes.count { it.note.isNotBlank() }} টি")
                    DbStatRow("ইনসেনটিভ নিয়ম", "${state.incentives.size} টি")
                    DbStatRow("ক্লেইম", "${state.claims.size} টি")
                    DbStatRow("কিস্তি বিক্রি", "${state.installmentSales.size} টি")
                    DbStatRow("ব্যাংক রিসিট", "${state.receiptCount} টি")
                    DbStatRow("লিফটিং ব্যাচ", "${state.liftingBatches.size} টি")
                    DbStatRow("অফার ও অ্যাকশন", "${state.offerActions.size} টি")
                    DbStatRow("স্ক্যান হিস্ট্রি", "${state.scanHistory.size} টি")

                    Spacer(modifier = Modifier.height(6.dp))
                    HorizontalDivider(color = AppColors.Border)
                    Spacer(modifier = Modifier.height(6.dp))

                    DbStatRow("মোট রেকর্ড", "${state.totalRecordCount} টি", bold = true)

                    state.lastBackupAtMillis?.let { ts ->
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Outlined.Verified,
                                contentDescription = null,
                                tint = AppColors.Success,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "সর্বশেষ ব্যাকআপ: ${Fmt.date(ts)}",
                                color = AppColors.Success,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 13.5.sp
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            FirozaCard(
                containerColor = if (state.pinLockState.enabled) AppColors.SuccessSoft else AppColors.Surface
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(
                                    if (state.pinLockState.enabled) AppColors.Success.copy(alpha = 0.16f)
                                    else AppColors.PrimarySoft
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Shield,
                                contentDescription = null,
                                tint = if (state.pinLockState.enabled) AppColors.Success else AppColors.PrimaryDark,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (state.pinLockState.enabled) "অ্যাপ পিন লক চালু আছে" else "অ্যাপ পিন লক বন্ধ আছে",
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.5.sp,
                                color = AppColors.TextPrimary
                            )
                            Text(
                                text = "৪–৬ সংখ্যার পিন দিলে আপনার দোকানের হিসাব ও ক্রেতার তথ্য সুরক্ষিত থাকবে।",
                                fontSize = 12.5.sp,
                                color = AppColors.TextSecondary
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = onOpenPinSetup,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = AppColors.Primary),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("settings_pin_setup_button")
                        ) {
                            Text(
                                text = if (state.pinLockState.enabled) "পিন পরিবর্তন / বন্ধ" else "পিন সেট করুন",
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 13.5.sp
                            )
                        }
                        if (state.pinLockState.enabled) {
                            OutlinedButton(
                                onClick = onLockNow,
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, AppColors.Primary),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("settings_lock_now_button")
                            ) {
                                Icon(Icons.Outlined.Lock, contentDescription = null, modifier = Modifier.size(17.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("এখনই লক", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                            }
                        }
                    }

                    if (state.pinLockState.enabled) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = strings.autoLockLabel,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 13.5.sp,
                                    color = AppColors.TextPrimary
                                )
                                Text(
                                    text = strings.autoLockSubtitle,
                                    fontSize = 12.sp,
                                    color = AppColors.TextSecondary
                                )
                            }
                            Switch(
                                checked = state.appPrefs.autoLockOnBackground,
                                onCheckedChange = onAutoLockChange,
                                modifier = Modifier.testTag("settings_auto_lock_switch")
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            FirozaCard {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = strings.appearanceLanguageSection,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        color = AppColors.TextPrimary
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.DarkMode, contentDescription = null, tint = AppColors.Primary, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(strings.themeModeLabel, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, color = AppColors.TextSecondary)
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AppThemeMode.entries.forEach { mode ->
                            val selected = state.appPrefs.themeMode == mode
                            FilterChip(
                                selected = selected,
                                onClick = { onThemeModeChange(mode) },
                                label = {
                                    Text(
                                        text = if (state.appPrefs.language == AppLanguage.EN) mode.labelEn else mode.labelBn,
                                        fontSize = 12.5.sp
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = AppColors.PrimarySoft,
                                    selectedLabelColor = AppColors.PrimaryDark
                                ),
                                modifier = Modifier.testTag("theme_mode_${mode.name.lowercase()}")
                            )
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.Language, contentDescription = null, tint = AppColors.Primary, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(strings.languageLabel, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, color = AppColors.TextSecondary)
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AppLanguage.entries.forEach { lang ->
                            val selected = state.appPrefs.language == lang
                            FilterChip(
                                selected = selected,
                                onClick = { onLanguageChange(lang) },
                                label = { Text(lang.labelBn, fontSize = 13.sp) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = AppColors.PrimarySoft,
                                    selectedLabelColor = AppColors.PrimaryDark
                                ),
                                modifier = Modifier.testTag("language_${lang.code}")
                            )
                        }
                    }

                    if (canManageBackup || canViewAudit) {
                        HorizontalDivider(color = AppColors.Border)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (canManageBackup) {
                                OutlinedButton(
                                    onClick = onOpenBackupManager,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("settings_open_backup_manager_button")
                                ) {
                                    Icon(Icons.Outlined.FolderOpen, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("ব্যাকআপ তালিকা (${state.backupFiles.size})", fontSize = 12.sp)
                                }
                            }
                            if (canViewAudit) {
                                OutlinedButton(
                                    onClick = onOpenAuditLog,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("settings_open_audit_log_button")
                                ) {
                                    Icon(Icons.Outlined.ReceiptLong, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("অডিট লগ (${state.auditLogs.size})", fontSize = 12.sp)
                                }
                            }
                        }
                    }
                    OutlinedButton(
                        onClick = onOpenCloudSyncRoles,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_open_sync_roles_button")
                    ) {
                        Icon(Icons.Outlined.SyncAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("ডিভাইস-টু-ডিভাইস সিংক ও ইউজার রোল", fontSize = 12.5.sp)
                    }
                }
            }

            if (canManageBackup || canViewReports || canViewPnl) {
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = if (canManageBackup) "ব্যাকআপ ও এক্সপোর্ট" else "ডেটা এক্সপোর্ট",
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    color = AppColors.TextPrimary
                )
                if (canManageBackup) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "এক ট্যাপে পুরো ডেটার ব্যাকআপ ফাইল তৈরি হবে — সাধারণ অথবা পাসওয়ার্ড-সুরক্ষিত AES-256 ব্যাকআপ নিতে পারবেন।",
                        fontSize = 12.5.sp,
                        color = AppColors.TextSecondary
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    Button(
                        onClick = { onBackupJson(null) },
                        enabled = !state.isBusy,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = AppColors.Primary,
                            contentColor = Color.White
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("backup_json_button")
                    ) {
                        if (state.isBusy) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = Color.White
                            )
                        } else {
                            Icon(Icons.Outlined.Backup, contentDescription = null)
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("এখনই ব্যাকআপ নিন (সব ডেটা)", fontWeight = FontWeight.SemiBold)
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    OutlinedButton(
                        onClick = {
                            encryptPassword = ""
                            encryptConfirm = ""
                            encryptError = null
                            showEncryptBackupDialog = true
                        },
                        enabled = !state.isBusy,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, AppColors.PrimaryDark),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = AppColors.PrimaryDark),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("backup_encrypted_json_button")
                    ) {
                        Icon(Icons.Outlined.EnhancedEncryption, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("পাসওয়ার্ড-সুরক্ষিত ব্যাকআপ (AES-256)", fontWeight = FontWeight.SemiBold)
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    OutlinedButton(
                        onClick = onBackupDatabase,
                        enabled = !state.isBusy,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, AppColors.Primary),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = AppColors.Primary),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("backup_db_button")
                    ) {
                        Icon(Icons.Outlined.FileDownload, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("ডাটাবেজ ফাইল (.db) ডাউনলোড", fontWeight = FontWeight.SemiBold)
                    }
                }

                if (canViewReports) {
                    Spacer(modifier = Modifier.height(10.dp))

                    OutlinedButton(
                        onClick = onExportCsv,
                        enabled = !state.isBusy,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, AppColors.Primary),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = AppColors.Primary),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("export_csv_button")
                    ) {
                        Icon(Icons.Outlined.TableView, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("কিস্তি হিসাব CSV ডাউনলোড", fontWeight = FontWeight.SemiBold)
                    }
                }

                if (canViewPnl) {
                    Spacer(modifier = Modifier.height(10.dp))

                    OutlinedButton(
                        onClick = onExportProfitLossCsv,
                        enabled = !state.isBusy,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, AppColors.Primary),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = AppColors.Primary),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("export_pnl_csv_button")
                    ) {
                        Icon(Icons.Outlined.TableView, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("লাভ-ক্ষতি ও লিফটিং CSV ডাউনলোড", fontWeight = FontWeight.SemiBold)
                    }
                }

                if (canViewReports) {
                    Spacer(modifier = Modifier.height(4.dp))

                    TextButton(
                        onClick = {
                            clipboard.setText(AnnotatedString(state.installmentCsv()))
                            onShowMessage("CSV কপি হয়েছে — Excel/Sheets-এ পেস্ট করুন")
                        },
                        modifier = Modifier.testTag("copy_csv_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.ContentCopy,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("কিস্তি CSV কপি করুন", fontWeight = FontWeight.SemiBold)
                    }
                }
            }

            if (canManageBackup) {
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = "রিস্টোর ও রিসেট",
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    color = AppColors.TextPrimary
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "ব্যাকআপ (.json) ফাইল থেকে Merge (বর্তমান ডেটা বজায় রেখে) বা Replace (সম্পূর্ণ প্রতিস্থাপন) মোডে রিস্টোর করুন। রিস্টোরের আগে স্বয়ংক্রিয় সেফটি স্ন্যাপশট সেভ হয়।",
                    fontSize = 12.5.sp,
                    color = AppColors.TextSecondary
                )
                Spacer(modifier = Modifier.height(12.dp))

                OutlinedButton(
                    onClick = {
                        openDocumentLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                    },
                    enabled = !state.isBusy,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, AppColors.Primary),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = AppColors.Primary),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("restore_backup_button")
                ) {
                    Icon(Icons.Outlined.Restore, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("ব্যাকআপ থেকে রিস্টোর করুন", fontWeight = FontWeight.SemiBold)
                }

                if (state.hasSafetySnapshot) {
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = {
                            onLoadSafetySnapshot { res ->
                                res.onSuccess { parsed ->
                                    restoreMode = RestoreMode.MERGE
                                    pendingRestore = parsed
                                }.onFailure { err ->
                                    onShowMessage(err.message ?: "অটো-স্ন্যাপশট লোড করা যায়নি")
                                }
                            }
                        },
                        enabled = !state.isBusy,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, AppColors.Info),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = AppColors.Info),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("restore_safety_snapshot_button")
                    ) {
                        Icon(Icons.Outlined.History, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("সর্বশেষ অটো-সেফটি স্ন্যাপশট থেকে উদ্ধার", fontWeight = FontWeight.SemiBold)
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                OutlinedButton(
                    onClick = { showResetConfirm = true },
                    enabled = !state.isBusy,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, AppColors.Danger),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = AppColors.Danger),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("reset_all_data_button")
                ) {
                    Icon(Icons.Outlined.DeleteForever, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("সব ডেটা রিসেট করুন", fontWeight = FontWeight.SemiBold)
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            FirozaCard(containerColor = AppColors.InfoSoft) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "মনে রাখবেন",
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 16.sp,
                        color = AppColors.TextPrimary
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "• সপ্তাহে অন্তত একবার পাসওয়ার্ড-সুরক্ষিত ব্যাকআপ নিয়ে Drive/ইমেইলে রাখুন।\n" +
                            "• প্রতিটি ব্যাকআপের SHA-256 চেকসাম যাচাই করা হয়, ফলে নষ্ট বা অসম্পূর্ণ ফাইলে ডেটা মুছবে না।\n" +
                            "• অ্যাপ সংস্করণ: ${TrackerViewModel.APP_VERSION}",
                        fontSize = 13.5.sp,
                        color = AppColors.TextPrimary
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun DbStatRow(label: String, value: String, bold: Boolean = false) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = label, color = AppColors.TextSecondary, fontSize = 14.sp)
        Text(
            text = value,
            fontWeight = if (bold) FontWeight.ExtraBold else FontWeight.SemiBold,
            fontSize = 14.sp,
            color = AppColors.TextPrimary
        )
    }
}
