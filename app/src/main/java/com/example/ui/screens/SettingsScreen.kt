package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.outlined.DeleteForever
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.outlined.TableView
import androidx.compose.material.icons.outlined.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.core.utils.Fmt
import com.example.data.backup.ParsedBackup
import com.example.ui.components.FirozaCard
import com.example.ui.theme.AppColors
import com.example.ui.viewmodel.TrackerUiState
import com.example.ui.viewmodel.TrackerViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    state: TrackerUiState,
    onBack: () -> Unit,
    onBackupJson: () -> Unit,
    onBackupDatabase: () -> Unit,
    onExportCsv: () -> Unit,
    onExportProfitLossCsv: () -> Unit = {},
    onPickRestoreUri: (Uri, (Result<ParsedBackup>) -> Unit) -> Unit,
    onConfirmRestore: (ParsedBackup) -> Unit,
    onClearAllData: () -> Unit,
    onShowMessage: (String) -> Unit
) {
    val clipboard = LocalClipboardManager.current
    var pendingRestore by remember { mutableStateOf<ParsedBackup?>(null) }
    var showResetConfirm by remember { mutableStateOf(false) }

    val openDocumentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            onPickRestoreUri(uri) { result ->
                result.onSuccess { parsed ->
                    pendingRestore = parsed
                }.onFailure { err ->
                    onShowMessage(err.message ?: "ফাইল পড়া যায়নি")
                }
            }
        }
    }

    pendingRestore?.let { parsed ->
        AlertDialog(
            onDismissRequest = { pendingRestore = null },
            containerColor = AppColors.Surface,
            title = { Text("ব্যাকআপ থেকে রিস্টোর করবেন?", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "এই ব্যাকআপে মোট ${parsed.totalRecords} টি রেকর্ড আছে। রিস্টোর করলে " +
                        "বর্তমান সব ডেটা মুছে ব্যাকআপের ডেটা বসবে।\n\n" +
                        "পরামর্শ: আগে নিজের বর্তমান ডেটার একটি ব্যাকআপ নিয়ে নিন।"
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        pendingRestore = null
                        onConfirmRestore(parsed)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AppColors.Primary)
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
                    "সতর্কতা: সব ইনসেনটিভ, ক্লেইম, কিস্তি বিক্রি, রিসিট, পলিসি নোট মুছে যাবে এবং টার্গেট ০-তে রিসেট হবে। প্রয়োজনে আগে ব্যাকআপ নিয়ে রাখুন।"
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
                        text = "ডেটা ও ব্যাকআপ",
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
            Text(
                text = "ব্যাকআপ",
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp,
                color = AppColors.TextPrimary
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "এক ট্যাপে পুরো ডেটার ব্যাকআপ ফাইল তৈরি হবে — তারপর শেয়ার শিট থেকে ফোনে ডাউনলোড, Google Drive, WhatsApp বা ইমেইলে পাঠিয়ে রাখতে পারবেন।",
                fontSize = 12.5.sp,
                color = AppColors.TextSecondary
            )
            Spacer(modifier = Modifier.height(12.dp))

            Button(
                onClick = onBackupJson,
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

            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "রিস্টোর ও রিসেট",
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp,
                color = AppColors.TextPrimary
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "আগের নেওয়া ব্যাকআপ (.json) ফাইল বেছে নিলে সব ডেটা সেখান থেকে ফিরে আসবে। রিস্টোরে বর্তমান ডেটা বদলে যাবে — তাই নিশ্চিত হয়ে করুন।",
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
                        text = "• সপ্তাহে অন্তত একবার ব্যাকআপ নিয়ে ফোনের বাইরে (Drive/ইমেইল) রেখে দিন — ফোন হারালেও ডেটা থাকবে।\n" +
                            "• ক্রেতার কাছ থেকে কিস্তি আদায় ফাইন্যান্স কোম্পানির দায়িত্ব — এই অ্যাপ শুধু দোকানের প্রাপ্তি (ডাউন পেমেন্ট + কোম্পানির ব্যাংক জমা) রাখে।\n" +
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
