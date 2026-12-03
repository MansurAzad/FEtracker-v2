package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material.icons.outlined.TableView
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.core.constants.partnerNameFor
import com.example.core.utils.Fmt
import com.example.core.utils.IdGenerator
import com.example.core.utils.ValidationUtils
import com.example.data.model.BankReconciliationEntry
import com.example.data.model.ClaimStatus
import com.example.data.model.ReconciliationStatus
import com.example.ui.components.EmptyState
import com.example.ui.components.FirozaCard
import com.example.ui.components.StatCard
import com.example.ui.theme.AppColors
import com.example.ui.viewmodel.TrackerUiState
import kotlin.math.abs

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BankReconciliationScreen(
    state: TrackerUiState,
    onBack: () -> Unit,
    onSaveEntry: (BankReconciliationEntry) -> Unit,
    onDeleteEntry: (String) -> Unit,
    onExportCsv: () -> Unit,
    onShowMessage: (String) -> Unit
) {
    var statusFilter by remember { mutableStateOf<ReconciliationStatus?>(null) }
    var editing by remember { mutableStateOf<BankReconciliationEntry?>(null) }
    var showForm by remember { mutableStateOf(false) }
    var pendingDelete by remember { mutableStateOf<BankReconciliationEntry?>(null) }

    val filtered = remember(state.bankReconciliations, statusFilter) {
        state.bankReconciliations.filter { statusFilter == null || it.status == statusFilter }
    }

    val matchedTotal = remember(state.bankReconciliations) {
        state.bankReconciliations.filter { it.status == ReconciliationStatus.MATCHED }.sumOf { it.bankAmount }
    }
    val pendingTotal = remember(state.bankReconciliations) {
        state.bankReconciliations.filter { it.status == ReconciliationStatus.PENDING }.sumOf { it.expectedAmount }
    }

    if (showForm) {
        BackHandler { showForm = false; editing = null }
        ReconciliationEditorForm(
            initial = editing,
            onCancel = { showForm = false; editing = null },
            onSave = { entry ->
                onSaveEntry(entry)
                onShowMessage("ব্যাংক মিলান এন্ট্রি সেভ হয়েছে")
                showForm = false
                editing = null
            }
        )
        return
    }

    pendingDelete?.let { item ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            containerColor = AppColors.Surface,
            title = { Text("এন্ট্রি মুছবেন?", fontWeight = FontWeight.Bold) },
            text = { Text("${item.partnerOrBank}-এর ব্যাংক মিলান রেকর্ড মুছে যাবে।") },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteEntry(item.id)
                        pendingDelete = null
                        onShowMessage("এন্ট্রি মোছা হয়েছে")
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AppColors.Danger)
                ) { Text("মুছে ফেলুন") }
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
                    Text("ব্যাংক ও MFS মিলান", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = AppColors.TextPrimary)
                },
                actions = {
                    IconButton(
                        onClick = onExportCsv,
                        modifier = Modifier.testTag("reconciliation_export_csv_button")
                    ) {
                        Icon(Icons.Outlined.TableView, contentDescription = "CSV ডাউনলোড", tint = AppColors.PrimaryDark)
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { editing = null; showForm = true },
                containerColor = AppColors.Primary,
                contentColor = Color.White,
                modifier = Modifier.testTag("add_reconciliation_fab")
            ) {
                Icon(Icons.Outlined.Add, contentDescription = "নতুন এন্ট্রি")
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
            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StatCard(
                        title = "মিলেছে (Matched)",
                        value = Fmt.taka(matchedTotal),
                        icon = Icons.Outlined.AccountBalance,
                        color = AppColors.Success,
                        modifier = Modifier.weight(1f)
                    )
                    StatCard(
                        title = "অপেক্ষমাণ / গড়মিল",
                        value = "${state.reconciliationDiscrepancyCount} গড়মিল • ${Fmt.taka(pendingTotal)}",
                        icon = Icons.Outlined.Sync,
                        color = if (state.reconciliationDiscrepancyCount > 0) AppColors.Danger else AppColors.Warning,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            item {
                FilledTonalButton(
                    onClick = {
                        val existingSources = state.bankReconciliations.map { it.sourceId }.toSet()
                        var added = 0
                        state.installmentSales.forEach { s ->
                            val partner = partnerNameFor(s.partnerId, s.customPartnerName)
                            s.receipts.forEach { r ->
                                if (r.id !in existingSources) {
                                    onSaveEntry(
                                        BankReconciliationEntry(
                                            id = IdGenerator.newId("rec"),
                                            sourceType = "EMI_RECEIPT",
                                            sourceId = r.id,
                                            partnerOrBank = "$partner — ${s.customerName}",
                                            bankReference = r.bankReference,
                                            expectedAmount = r.amount,
                                            bankAmount = r.amount,
                                            status = if (r.bankReference.isNotBlank()) ReconciliationStatus.MATCHED else ReconciliationStatus.PENDING,
                                            entryDateMillis = r.dateMillis,
                                            note = s.model
                                        )
                                    )
                                    added++
                                }
                            }
                        }
                        state.claims.filter { it.status == ClaimStatus.paid || it.status == ClaimStatus.approved }.forEach { c ->
                            if (c.id !in existingSources) {
                                onSaveEntry(
                                    BankReconciliationEntry(
                                        id = IdGenerator.newId("rec"),
                                        sourceType = "CLAIM",
                                        sourceId = c.id,
                                        partnerOrBank = c.title,
                                        bankReference = "",
                                        expectedAmount = c.amount,
                                        bankAmount = if (c.status == ClaimStatus.paid) c.amount else 0.0,
                                        status = if (c.status == ClaimStatus.paid) ReconciliationStatus.MATCHED else ReconciliationStatus.PENDING,
                                        entryDateMillis = c.dateMillis,
                                        note = "ক্লেইম (${c.status.labelBn})"
                                    )
                                )
                                added++
                            }
                        }
                        onShowMessage(if (added > 0) "$added টি নতুন রিসিট/ক্লেইম সিংক হয়েছে" else "সব রিসিট ও ক্লেইম আগেই সিংক করা আছে")
                    },
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = AppColors.PrimarySoft,
                        contentColor = AppColors.PrimaryDark
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("sync_reconciliation_button")
                ) {
                    Icon(Icons.Outlined.Sync, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("EMI রিসিট ও পরিশোধিত ক্লেইম স্বয়ংক্রিয় আনুন", fontWeight = FontWeight.SemiBold)
                }
            }

            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = statusFilter == null,
                        onClick = { statusFilter = null },
                        label = { Text("সব (${state.bankReconciliations.size})") }
                    )
                    ReconciliationStatus.entries.forEach { st ->
                        FilterChip(
                            selected = statusFilter == st,
                            onClick = { statusFilter = st },
                            label = { Text("${st.labelBn} (${state.bankReconciliations.count { it.status == st }})") },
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
                        icon = Icons.Outlined.AccountBalance,
                        title = "ব্যাংক মিলানের কোনো এন্ট্রি নেই",
                        subtitle = "উপরের বাটনে ট্যাপ করে কিস্তির রিসিট ও ক্লেইম আনুন অথবা + বাটনে ম্যানুয়াল স্টেটমেন্ট এন্ট্রি যোগ করুন।"
                    )
                }
            } else {
                items(filtered, key = { it.id }) { e ->
                    val statusColor = when (e.status) {
                        ReconciliationStatus.MATCHED -> AppColors.Success
                        ReconciliationStatus.PENDING -> AppColors.Warning
                        ReconciliationStatus.DISCREPANCY -> AppColors.Danger
                    }
                    FirozaCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("reconciliation_card_${e.id}")
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(e.partnerOrBank.ifBlank { e.sourceType }, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = AppColors.TextPrimary)
                                    Text(
                                        text = "${e.status.labelBn} • ${Fmt.date(e.entryDateMillis)}",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = statusColor
                                    )
                                }
                                IconButton(onClick = { editing = e; showForm = true }) {
                                    Icon(Icons.Outlined.Edit, contentDescription = "সম্পাদনা", tint = AppColors.Primary)
                                }
                                IconButton(onClick = { pendingDelete = e }) {
                                    Icon(Icons.Outlined.DeleteOutline, contentDescription = "মুছুন", tint = AppColors.Danger)
                                }
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("প্রত্যাশিত: ${Fmt.taka(e.expectedAmount)}", fontSize = 13.sp, color = AppColors.TextSecondary)
                                Text("ব্যাংকে: ${Fmt.taka(e.bankAmount)}", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = AppColors.TextPrimary)
                            }
                            if (abs(e.differenceAmount) > 0.5) {
                                Text(
                                    text = "পার্থক্য: ${if (e.differenceAmount >= 0) "+" else ""}${Fmt.taka(e.differenceAmount)}",
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = AppColors.Danger
                                )
                            }
                            if (e.bankReference.isNotBlank()) {
                                Text("রেফারেন্স: ${e.bankReference}", fontSize = 12.sp, color = AppColors.Info)
                            }
                            if (e.note.isNotBlank()) {
                                Text(e.note, fontSize = 12.sp, color = AppColors.TextSecondary)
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
private fun ReconciliationEditorForm(
    initial: BankReconciliationEntry?,
    onCancel: () -> Unit,
    onSave: (BankReconciliationEntry) -> Unit
) {
    var partner by remember { mutableStateOf(initial?.partnerOrBank.orEmpty()) }
    var bankRef by remember { mutableStateOf(initial?.bankReference.orEmpty()) }
    var expectedStr by remember { mutableStateOf(initial?.expectedAmount?.takeIf { it > 0 }?.toLong()?.toString().orEmpty()) }
    var bankStr by remember { mutableStateOf(initial?.bankAmount?.takeIf { it > 0 }?.toLong()?.toString().orEmpty()) }
    var status by remember { mutableStateOf(initial?.status ?: ReconciliationStatus.PENDING) }
    var note by remember { mutableStateOf(initial?.note.orEmpty()) }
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
                title = { Text(if (initial == null) "নতুন ব্যাংক মিলান" else "ব্যাংক মিলান আপডেট", fontWeight = FontWeight.Bold) }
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
                value = partner,
                onValueChange = { partner = it; error = null },
                label = { Text("পার্টনার / ব্যাংক / MFS *") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("reconciliation_partner_input")
            )
            OutlinedTextField(
                value = bankRef,
                onValueChange = { bankRef = it },
                label = { Text("ব্যাংক রেফারেন্স / TrxID") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            )
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = expectedStr,
                    onValueChange = { expectedStr = it; error = null },
                    label = { Text("প্রত্যাশিত টাকা *") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = bankStr,
                    onValueChange = { bankStr = it; error = null },
                    label = { Text("ব্যাংকে প্রাপ্ত টাকা") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                )
            }
            Text("স্ট্যাটাস", fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = AppColors.TextSecondary)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ReconciliationStatus.entries.forEach { st ->
                    FilterChip(
                        selected = status == st,
                        onClick = { status = st },
                        label = { Text(st.labelBn) }
                    )
                }
            }
            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                label = { Text("মন্তব্য / নোট") },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            )
            error?.let { Text(it, color = AppColors.Danger, fontSize = 13.sp) }
            Button(
                onClick = {
                    val exp = ValidationUtils.parseNonNegativeDouble(expectedStr)
                    val bank = if (bankStr.isBlank()) 0.0 else ValidationUtils.parseNonNegativeDouble(bankStr)
                    when {
                        partner.isBlank() -> error = "পার্টনার বা ব্যাংকের নাম লিখুন"
                        exp == null -> error = "সঠিক প্রত্যাশিত টাকা দিন"
                        bank == null -> error = "ব্যাংকে প্রাপ্ত টাকা ০ বা তার বেশি দিন"
                        else -> onSave(
                            BankReconciliationEntry(
                                id = initial?.id ?: IdGenerator.newId("rec"),
                                sourceType = initial?.sourceType ?: "MANUAL",
                                sourceId = initial?.sourceId.orEmpty(),
                                partnerOrBank = partner.trim(),
                                bankReference = bankRef.trim(),
                                expectedAmount = exp,
                                bankAmount = bank,
                                status = status,
                                entryDateMillis = initial?.entryDateMillis ?: System.currentTimeMillis(),
                                note = note.trim()
                            )
                        )
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = AppColors.Primary),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("save_reconciliation_button")
            ) { Text("সেভ করুন", fontWeight = FontWeight.Bold) }
        }
    }
}
