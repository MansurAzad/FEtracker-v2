package com.example.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.TableView
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.core.security.AppPermission
import com.example.core.utils.Fmt
import com.example.data.model.AuditActionType
import com.example.ui.components.EmptyState
import com.example.ui.components.FirozaCard
import com.example.ui.theme.AppColors
import com.example.ui.viewmodel.TrackerUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AuditLogScreen(
    state: TrackerUiState,
    onBack: () -> Unit,
    onClearLogs: () -> Unit,
    onExportCsv: () -> Unit,
    onShowMessage: (String) -> Unit
) {
    var query by remember { mutableStateOf("") }
    var actionFilter by remember { mutableStateOf<AuditActionType?>(null) }
    var showClearConfirm by remember { mutableStateOf(false) }

    val filtered = remember(state.auditLogs, query, actionFilter) {
        val q = query.trim().lowercase()
        state.auditLogs.filter { log ->
            val matchType = actionFilter == null || log.actionType == actionFilter
            val matchQ = q.isBlank() ||
                log.summary.lowercase().contains(q) ||
                log.entityType.lowercase().contains(q) ||
                log.actorName.lowercase().contains(q)
            matchType && matchQ
        }
    }

    if (showClearConfirm) {
        AlertDialog(
            onDismissRequest = { showClearConfirm = false },
            containerColor = AppColors.Surface,
            title = { Text("অডিট লগ পরিষ্কার করবেন?", fontWeight = FontWeight.Bold) },
            text = { Text("ইতিহাসের সব অডিট লগ এন্ট্রি মুছে যাবে (মূল হিসাব অক্ষত থাকবে)।") },
            confirmButton = {
                Button(
                    onClick = {
                        showClearConfirm = false
                        onClearLogs()
                        onShowMessage("অডিট লগ পরিষ্কার হয়েছে")
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AppColors.Danger)
                ) { Text("পরিষ্কার করুন") }
            },
            dismissButton = {
                TextButton(onClick = { showClearConfirm = false }) { Text("বাতিল") }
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
                    Text("অডিট লগ (${state.auditLogs.size})", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = AppColors.TextPrimary)
                },
                actions = {
                    IconButton(onClick = onExportCsv, modifier = Modifier.testTag("audit_export_csv_button")) {
                        Icon(Icons.Outlined.TableView, contentDescription = "CSV ডাউনলোড", tint = AppColors.PrimaryDark)
                    }
                    if (state.auditLogs.isNotEmpty() && state.hasPermission(AppPermission.ADMIN_DASHBOARD)) {
                        IconButton(onClick = { showClearConfirm = true }, modifier = Modifier.testTag("audit_clear_button")) {
                            Icon(Icons.Outlined.DeleteSweep, contentDescription = "সব লগ পরিষ্কার", tint = AppColors.Danger)
                        }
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
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("অডিট লগ খুঁজুন (বিক্রি, রিসিট, স্টাফ)...") },
                    leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(selected = actionFilter == null, onClick = { actionFilter = null }, label = { Text("সব (${state.auditLogs.size})") })
                    AuditActionType.entries.forEach { t ->
                        FilterChip(
                            selected = actionFilter == t,
                            onClick = { actionFilter = t },
                            label = { Text(t.labelBn) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = AppColors.PrimarySoft,
                                selectedLabelColor = AppColors.PrimaryDark
                            )
                        )
                    }
                }
            }

            if (filtered.isEmpty()) {
                item {
                    EmptyState(
                        icon = Icons.Outlined.History,
                        title = "কোনো অডিট লগ নেই",
                        subtitle = "অ্যাপে যেকোনো বিক্রি, রিসিট, স্টক পরিবর্তন, ক্লেইম বা রিস্টোর করলে তা স্বয়ংক্রিয়ভাবে এখানে রেকর্ড হবে।"
                    )
                }
            } else {
                items(filtered, key = { it.id }) { log ->
                    val badgeColor = when (log.actionType) {
                        AuditActionType.DELETE -> AppColors.Danger
                        AuditActionType.CREATE -> AppColors.Success
                        AuditActionType.SECURITY, AuditActionType.RESTORE -> AppColors.Warning
                        AuditActionType.SYNC -> AppColors.Info
                        else -> AppColors.Primary
                    }
                    FirozaCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("audit_log_card_${log.id}")
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${log.actionType.labelBn} • ${log.entityType}",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = badgeColor
                                )
                                Text(
                                    text = Fmt.dateTime(log.createdAtMillis),
                                    fontSize = 11.5.sp,
                                    color = AppColors.TextSecondary
                                )
                            }
                            Text(log.summary, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = AppColors.TextPrimary)
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "ইউজার: ${log.actorName.ifBlank { "মালিক" }}",
                                    fontSize = 12.sp,
                                    color = AppColors.TextSecondary
                                )
                                if (log.actorRole.isNotBlank()) {
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("(${log.actorRole})", fontSize = 11.5.sp, color = AppColors.Info)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
