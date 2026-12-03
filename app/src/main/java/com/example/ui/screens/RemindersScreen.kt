package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.core.constants.brandById
import com.example.core.constants.kBrands
import com.example.core.utils.Fmt
import com.example.core.utils.IdGenerator
import com.example.core.utils.NotificationHelper
import com.example.data.model.ClaimStatus
import com.example.data.model.ReminderCategory
import com.example.data.model.ReminderItem
import com.example.ui.components.EmptyState
import com.example.ui.components.FirozaCard
import com.example.ui.theme.AppColors
import com.example.ui.viewmodel.TrackerUiState
import java.util.concurrent.TimeUnit

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RemindersScreen(
    state: TrackerUiState,
    onBack: () -> Unit,
    onSaveReminder: (ReminderItem) -> Unit,
    onDeleteReminder: (String) -> Unit,
    onOpenInstallment: (String) -> Unit,
    onOpenClaims: () -> Unit,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    var showForm by remember { mutableStateOf(false) }
    var pendingNotificationPayload by remember { mutableStateOf<Pair<String, String>?>(null) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        val payload = pendingNotificationPayload
        pendingNotificationPayload = null
        if (granted && payload != null) {
            NotificationHelper.showReminderNotification(context, payload.first, payload.second)
            onShowMessage("নোটিফিকেশন পাঠানো হয়েছে")
        } else {
            onShowMessage("নোটিফিকেশন অনুমতি দেওয়া হয়নি")
        }
    }

    fun sendTestOrItemNotification(title: String, body: String) {
        if (NotificationHelper.hasNotificationPermission(context)) {
            NotificationHelper.showReminderNotification(context, title, body)
            onShowMessage("নোটিফিকেশন পাঠানো হয়েছে")
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pendingNotificationPayload = title to body
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    val overdueEmis = remember(state.installmentSales) {
        state.installmentSales.filter { it.isOverdue() }
    }
    val pendingClaims = remember(state.claims) {
        state.claims.filter { it.status == ClaimStatus.pending }
    }

    if (showForm) {
        BackHandler { showForm = false }
        ReminderEditorForm(
            onCancel = { showForm = false },
            onSave = { item ->
                onSaveReminder(item)
                onShowMessage("রিমাইন্ডার সেভ হয়েছে")
                showForm = false
            }
        )
        return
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
                    Text("রিমাইন্ডার ও অ্যালার্ট (${state.pendingRemindersCount})", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = AppColors.TextPrimary)
                },
                actions = {
                    IconButton(
                        onClick = {
                            sendTestOrItemNotification(
                                "Firoza Tracker অ্যালার্ট",
                                "${overdueEmis.size} টি বকেয়া কিস্তি ও ${pendingClaims.size} টি অপেক্ষমাণ ক্লেইম আছে।"
                            )
                        },
                        modifier = Modifier.testTag("send_reminder_notification_button")
                    ) {
                        Icon(
                            Icons.Outlined.NotificationsActive,
                            contentDescription = stringResource(R.string.cd_notifications),
                            tint = AppColors.PrimaryDark
                        )
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showForm = true },
                containerColor = AppColors.Primary,
                contentColor = Color.White,
                modifier = Modifier.testTag("add_reminder_fab")
            ) {
                Icon(Icons.Outlined.Add, contentDescription = "নতুন রিমাইন্ডার")
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (overdueEmis.isNotEmpty() || pendingClaims.isNotEmpty()) {
                item {
                    Text(
                        text = "স্বয়ংক্রিয় জরুরি অ্যালার্ট",
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 15.sp,
                        color = AppColors.Danger
                    )
                }
                items(overdueEmis, key = { "auto_emi_${it.id}" }) { s ->
                    FirozaCard(
                        containerColor = AppColors.DangerSoft,
                        onClick = { onOpenInstallment(s.id) }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Outlined.WarningAmber, contentDescription = null, tint = AppColors.Danger)
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("বকেয়া EMI: ${s.customerName} (${s.model})", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = AppColors.Danger)
                                Text("বাকি ${Fmt.taka(s.partnerOutstanding)} • ${s.daysSinceSale()} দিন পার হয়েছে", fontSize = 12.5.sp, color = AppColors.TextPrimary)
                            }
                        }
                    }
                }
                if (pendingClaims.isNotEmpty()) {
                    item {
                        FirozaCard(
                            containerColor = AppColors.WarningSoft,
                            onClick = onOpenClaims
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Outlined.NotificationsActive, contentDescription = null, tint = AppColors.Warning)
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${pendingClaims.size} টি ইনসেনটিভ ক্লেইম অপেক্ষমাণ", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = AppColors.Warning)
                                    Text("মোট দাবি: ${Fmt.taka(state.totalPendingClaimsAmount)} — স্ট্যাটাস যাচাই করতে ট্যাপ করুন", fontSize = 12.5.sp, color = AppColors.TextPrimary)
                                }
                            }
                        }
                    }
                }
            }

            item {
                Text(
                    text = "নিজস্ব রিমাইন্ডার (${state.reminders.size})",
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 15.sp,
                    color = AppColors.TextPrimary
                )
            }

            if (state.reminders.isEmpty()) {
                item {
                    EmptyState(
                        icon = Icons.Outlined.NotificationsActive,
                        title = "কোনো নিজস্ব রিমাইন্ডার নেই",
                        subtitle = "+ বাটনে ট্যাপ করে ব্যাংক ফলোআপ, স্টক অর্ডার বা ডিলার কলের রিমাইন্ডার সেট করুন।"
                    )
                }
            } else {
                items(state.reminders, key = { it.id }) { item ->
                    FirozaCard(
                        containerColor = if (item.completed) AppColors.Background else AppColors.Surface,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("reminder_card_${item.id}")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = item.completed,
                                onCheckedChange = { checked ->
                                    onSaveReminder(item.copy(completed = checked))
                                }
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(item.title, fontWeight = FontWeight.Bold, fontSize = 14.5.sp, color = AppColors.TextPrimary)
                                val brandLabel = if (item.brandId.isNotBlank()) " • ${brandById(item.brandId).name}" else ""
                                Text(
                                    text = "${item.category.labelBn}$brandLabel • ${Fmt.date(item.dueAtMillis)}",
                                    fontSize = 12.sp,
                                    color = AppColors.TextSecondary
                                )
                                if (item.description.isNotBlank()) {
                                    Text(item.description, fontSize = 12.5.sp, color = AppColors.TextPrimary)
                                }
                            }
                            OutlinedButton(
                                onClick = { sendTestOrItemNotification(item.title, item.description.ifBlank { item.category.labelBn }) },
                                shape = RoundedCornerShape(8.dp)
                            ) { Text("অ্যালার্ট", fontSize = 11.sp) }
                            IconButton(onClick = { onDeleteReminder(item.id) }) {
                                Icon(Icons.Outlined.DeleteOutline, contentDescription = "মুছুন", tint = AppColors.Danger)
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ReminderEditorForm(
    onCancel: () -> Unit,
    onSave: (ReminderItem) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var category by remember { mutableStateOf(ReminderCategory.GENERAL) }
    var brandId by remember { mutableStateOf("") }
    var daysLaterStr by remember { mutableStateOf("1") }
    var error by remember { mutableStateOf<String?>(null) }

    Scaffold(
        containerColor = AppColors.Background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = AppColors.Background),
                navigationIcon = {
                    IconButton(onClick = onCancel) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = stringResource(R.string.cd_back))
                    }
                },
                title = { Text("নতুন রিমাইন্ডার", fontWeight = FontWeight.Bold) }
            )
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
            OutlinedTextField(
                value = title,
                onValueChange = { title = it; error = null },
                label = { Text("রিমাইন্ডার শিরোনাম *") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("reminder_title_input")
            )
            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                label = { Text("বিবরণ / করণীয়") },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = daysLaterStr,
                onValueChange = { daysLaterStr = it.filter(Char::isDigit) },
                label = { Text("কত দিন পর (০ = আজ)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            )
            Text("ধরন", fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = AppColors.TextSecondary)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ReminderCategory.entries.forEach { cat ->
                    FilterChip(selected = category == cat, onClick = { category = cat }, label = { Text(cat.labelBn) })
                }
            }
            Text("ব্র্যান্ড (ঐচ্ছিক)", fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = AppColors.TextSecondary)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(selected = brandId.isBlank(), onClick = { brandId = "" }, label = { Text("সব") })
                kBrands.forEach { b ->
                    FilterChip(selected = brandId == b.id, onClick = { brandId = b.id }, label = { Text(b.name.substringBefore(" ")) })
                }
            }
            error?.let { Text(it, color = AppColors.Danger, fontSize = 13.sp) }
            Button(
                onClick = {
                    val t = title.trim()
                    if (t.isBlank()) {
                        error = "শিরোনাম লিখুন"
                    } else {
                        val days = daysLaterStr.toLongOrNull() ?: 1L
                        onSave(
                            ReminderItem(
                                id = IdGenerator.newId("rem"),
                                title = t,
                                description = description.trim(),
                                category = category,
                                dueAtMillis = System.currentTimeMillis() + TimeUnit.DAYS.toMillis(days),
                                brandId = brandId,
                                completed = false
                            )
                        )
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = AppColors.Primary),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("save_reminder_button")
            ) { Text("রিমাইন্ডার সেভ করুন", fontWeight = FontWeight.Bold) }
        }
    }
}
