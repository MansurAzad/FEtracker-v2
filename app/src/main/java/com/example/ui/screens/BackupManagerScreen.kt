package com.example.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.FolderCopy
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.core.utils.Fmt
import com.example.data.backup.ParsedBackup
import com.example.data.model.BackupFileKind
import com.example.data.model.LocalBackupFileInfo
import com.example.data.model.RestoreMode
import com.example.ui.components.EmptyState
import com.example.ui.components.FirozaCard
import com.example.ui.theme.AppColors
import com.example.ui.viewmodel.TrackerUiState
import com.example.ui.viewmodel.TrackerViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BackupManagerScreen(
    state: TrackerUiState,
    onBack: () -> Unit,
    onRefresh: () -> Unit,
    onCreateBackupNow: () -> Unit,
    onReadLocalFile: (String, (Result<TrackerViewModel.BackupReadOutcome>) -> Unit) -> Unit,
    onUnlockEncrypted: (String, String, (Result<ParsedBackup>) -> Unit) -> Unit,
    onConfirmRestore: (ParsedBackup, RestoreMode) -> Unit,
    onShareFile: (LocalBackupFileInfo) -> Unit,
    onDeleteFile: (LocalBackupFileInfo) -> Unit,
    onShowMessage: (String) -> Unit
) {
    LaunchedEffect(Unit) { onRefresh() }

    var pendingDelete by remember { mutableStateOf<LocalBackupFileInfo?>(null) }
    var pendingRestore by remember { mutableStateOf<ParsedBackup?>(null) }
    var restoreMode by remember { mutableStateOf(RestoreMode.MERGE) }
    var pendingEncryptedRaw by remember { mutableStateOf<String?>(null) }
    var decryptPassword by remember { mutableStateOf("") }
    var decryptError by remember { mutableStateOf<String?>(null) }

    pendingEncryptedRaw?.let { raw ->
        AlertDialog(
            onDismissRequest = { pendingEncryptedRaw = null },
            containerColor = AppColors.Surface,
            title = { Text("এনক্রিপ্টেড ব্যাকআপ আনলক", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = decryptPassword,
                        onValueChange = { decryptPassword = it; decryptError = null },
                        label = { Text("পাসওয়ার্ড দিন") },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    decryptError?.let { Text(it, color = AppColors.Danger, fontSize = 12.5.sp) }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onUnlockEncrypted(raw, decryptPassword) { res ->
                            res.onSuccess {
                                pendingEncryptedRaw = null
                                restoreMode = RestoreMode.MERGE
                                pendingRestore = it
                            }.onFailure {
                                decryptError = it.message ?: "পাসওয়ার্ড ভুল"
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AppColors.Primary)
                ) { Text("আনলক") }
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
            title = { Text("রিস্টোর নিশ্চিত করুন (${parsed.totalRecords} রেকর্ড)", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { restoreMode = RestoreMode.MERGE },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(selected = restoreMode == RestoreMode.MERGE, onClick = { restoreMode = RestoreMode.MERGE })
                        Text("Merge (আগের ডেটা রেখে যোগ/আপডেট)", fontSize = 13.5.sp)
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { restoreMode = RestoreMode.REPLACE },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(selected = restoreMode == RestoreMode.REPLACE, onClick = { restoreMode = RestoreMode.REPLACE })
                        Text("Replace (সম্পূর্ণ প্রতিস্থাপন)", fontSize = 13.5.sp)
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val m = restoreMode
                        pendingRestore = null
                        onConfirmRestore(parsed, m)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AppColors.Primary)
                ) { Text("রিস্টোর করুন") }
            },
            dismissButton = {
                TextButton(onClick = { pendingRestore = null }) { Text("বাতিল") }
            }
        )
    }

    pendingDelete?.let { f ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            containerColor = AppColors.Surface,
            title = { Text("ব্যাকআপ ফাইল মুছবেন?", fontWeight = FontWeight.Bold) },
            text = { Text("${f.fileName} স্থায়ীভাবে মুছে যাবে।") },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteFile(f)
                        pendingDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AppColors.Danger)
                ) { Text("মুছুন") }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) { Text("বাতিল") }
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
                    Text("ব্যাকআপ ম্যানেজার (${state.backupFiles.size})", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = AppColors.TextPrimary)
                },
                actions = {
                    IconButton(onClick = onRefresh, modifier = Modifier.testTag("refresh_backups_button")) {
                        Icon(Icons.Outlined.Refresh, contentDescription = "রিফ্রেশ", tint = AppColors.PrimaryDark)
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
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                FilledTonalButton(
                    onClick = onCreateBackupNow,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = AppColors.PrimarySoft,
                        contentColor = AppColors.PrimaryDark
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("backup_manager_create_now_button")
                ) {
                    Icon(Icons.Outlined.Backup, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("নতুন JSON ব্যাকআপ তৈরি ও শেয়ার করুন", fontWeight = FontWeight.SemiBold)
                }
            }

            if (state.backupFiles.isEmpty()) {
                item {
                    EmptyState(
                        icon = Icons.Outlined.FolderCopy,
                        title = "কোনো লোকাল ব্যাকআপ ফাইল নেই",
                        subtitle = "উপরের বাটনে ক্লিক করে ব্যাকআপ নিলে বা ডেটা সেভ করলে এখানে স্বয়ংক্রিয় স্ন্যাপশট ও ব্যাকআপ ফাইল দেখাবে।"
                    )
                }
            } else {
                items(state.backupFiles, key = { it.path }) { f ->
                    val canRestore = f.kind == BackupFileKind.JSON_BACKUP ||
                        f.kind == BackupFileKind.ENCRYPTED_BACKUP ||
                        f.kind == BackupFileKind.SYNC_PACKAGE ||
                        f.kind == BackupFileKind.SAFETY_SNAPSHOT
                    val sizeKb = (f.sizeBytes / 1024.0).coerceAtLeast(0.1)
                    FirozaCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("backup_file_card_${f.fileName}")
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(f.fileName, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = AppColors.TextPrimary)
                            Text(
                                text = "${f.kind.labelBn} • ${String.format("%.1f", sizeKb)} KB • ${Fmt.dateTime(f.modifiedAtMillis)}",
                                fontSize = 12.sp,
                                color = AppColors.TextSecondary
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (canRestore) {
                                    TextButton(
                                        onClick = {
                                            onReadLocalFile(f.path) { res ->
                                                res.onSuccess { outcome ->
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
                                        },
                                        modifier = Modifier.testTag("restore_local_${f.fileName}")
                                    ) {
                                        Icon(Icons.Outlined.Restore, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("রিস্টোর")
                                    }
                                }
                                TextButton(onClick = { onShareFile(f) }) {
                                    Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("শেয়ার")
                                }
                                Spacer(modifier = Modifier.weight(1f))
                                IconButton(onClick = { pendingDelete = f }) {
                                    Icon(Icons.Outlined.DeleteOutline, contentDescription = "মুছুন", tint = AppColors.Danger)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
