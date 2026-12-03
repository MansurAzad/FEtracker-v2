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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.TableView
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.core.utils.Fmt
import com.example.core.utils.IdGenerator
import com.example.core.utils.ValidationUtils
import com.example.data.model.CashBookEntry
import com.example.data.model.CashEntryType
import com.example.ui.components.EmptyState
import com.example.ui.components.FirozaCard
import com.example.ui.components.StatCard
import com.example.ui.theme.AppColors
import com.example.ui.viewmodel.TrackerUiState

private data class UnifiedCashRow(
    val id: String,
    val isManual: Boolean,
    val manualEntry: CashBookEntry? = null,
    val type: CashEntryType,
    val title: String,
    val subtitle: String,
    val amount: Double,
    val dateMillis: Long
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CashBookScreen(
    state: TrackerUiState,
    onBack: () -> Unit,
    onSaveEntry: (CashBookEntry) -> Unit,
    onDeleteEntry: (String) -> Unit,
    onExportCsv: (Boolean) -> Unit,
    onShowMessage: (String) -> Unit
) {
    var includeAutoSales by remember { mutableStateOf(true) }
    var typeFilter by remember { mutableStateOf<CashEntryType?>(null) }
    var showForm by remember { mutableStateOf(false) }
    var pendingDelete by remember { mutableStateOf<CashBookEntry?>(null) }

    val rows = remember(state.cashBookEntries, state.dailySales, state.installmentSales, includeAutoSales) {
        val list = mutableListOf<UnifiedCashRow>()
        state.cashBookEntries.forEach { e ->
            list.add(
                UnifiedCashRow(
                    id = e.id,
                    isManual = true,
                    manualEntry = e,
                    type = e.type,
                    title = e.category.ifBlank { e.type.labelBn },
                    subtitle = listOf(e.paymentMethod, e.partyOrRef, e.note).filter { it.isNotBlank() }.joinToString(" • "),
                    amount = e.amount,
                    dateMillis = e.entryDateMillis
                )
            )
        }
        if (includeAutoSales) {
            state.dailySales.forEach { d ->
                list.add(
                    UnifiedCashRow(
                        id = "auto_daily_${d.id}",
                        isManual = false,
                        type = CashEntryType.CASH_IN,
                        title = "দৈনিক বিক্রি: ${d.model}",
                        subtitle = "${d.paymentMethod} • ${d.customerName.ifBlank { "${d.quantity} পিস" }}",
                        amount = d.totalAmount,
                        dateMillis = d.saleDateMillis
                    )
                )
            }
            state.installmentSales.forEach { s ->
                if (s.downPayment > 0) {
                    list.add(
                        UnifiedCashRow(
                            id = "auto_emi_down_${s.id}",
                            isManual = false,
                            type = CashEntryType.CASH_IN,
                            title = "EMI ডাউন পেমেন্ট: ${s.customerName}",
                            subtitle = "${s.downPaymentMethod} • ${s.model}",
                            amount = s.downPayment,
                            dateMillis = s.saleDateMillis
                        )
                    )
                }
                s.receipts.forEach { r ->
                    list.add(
                        UnifiedCashRow(
                            id = "auto_emi_rec_${r.id}",
                            isManual = false,
                            type = CashEntryType.CASH_IN,
                            title = "পার্টনার সেটেলমেন্ট: ${s.customerName}",
                            subtitle = r.bankReference.ifBlank { s.model },
                            amount = r.amount,
                            dateMillis = r.dateMillis
                        )
                    )
                }
            }
        }
        list.sortedByDescending { it.dateMillis }
    }

    val totalIn = remember(rows) { rows.filter { it.type == CashEntryType.CASH_IN }.sumOf { it.amount } }
    val totalOut = remember(rows) { rows.filter { it.type == CashEntryType.CASH_OUT }.sumOf { it.amount } }
    val balance = totalIn - totalOut

    val filtered = remember(rows, typeFilter) {
        rows.filter { typeFilter == null || it.type == typeFilter }
    }

    if (showForm) {
        BackHandler { showForm = false }
        CashBookEditorForm(
            onCancel = { showForm = false },
            onSave = { entry ->
                onSaveEntry(entry)
                onShowMessage("ক্যাশ বুক এন্ট্রি সেভ হয়েছে")
                showForm = false
            }
        )
        return
    }

    pendingDelete?.let { entry ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            containerColor = AppColors.Surface,
            title = { Text("এন্ট্রি মুছবেন?", fontWeight = FontWeight.Bold) },
            text = { Text("${entry.category} (${Fmt.taka(entry.amount)}) মুছে যাবে।") },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteEntry(entry.id)
                        pendingDelete = null
                        onShowMessage("ক্যাশ বুক এন্ট্রি মোছা হয়েছে")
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
                    Text("ক্যাশ বুক (জমা-খরচ)", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = AppColors.TextPrimary)
                },
                actions = {
                    IconButton(
                        onClick = { onExportCsv(includeAutoSales) },
                        modifier = Modifier.testTag("cashbook_export_csv_button")
                    ) {
                        Icon(Icons.Outlined.TableView, contentDescription = "CSV এক্সপোর্ট", tint = AppColors.PrimaryDark)
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showForm = true },
                containerColor = AppColors.Primary,
                contentColor = Color.White,
                modifier = Modifier.testTag("add_cashbook_fab")
            ) {
                Icon(Icons.Outlined.Add, contentDescription = "নতুন জমা বা খরচ")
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
                FirozaCard(containerColor = if (balance >= 0) AppColors.SuccessSoft else AppColors.DangerSoft) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text("হাতে থাকা নিট ক্যাশ ব্যালেন্স", fontSize = 13.sp, color = AppColors.TextSecondary, fontWeight = FontWeight.SemiBold)
                        Text(
                            text = Fmt.taka(balance),
                            fontSize = 24.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (balance >= 0) AppColors.Success else AppColors.Danger
                        )
                    }
                }
            }
            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StatCard(
                        title = "মোট জমা (Cash In)",
                        value = Fmt.taka(totalIn),
                        icon = Icons.Outlined.ArrowDownward,
                        color = AppColors.Success,
                        modifier = Modifier.weight(1f)
                    )
                    StatCard(
                        title = "মোট খরচ (Cash Out)",
                        value = Fmt.taka(totalOut),
                        icon = Icons.Outlined.ArrowUpward,
                        color = AppColors.Danger,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
            item {
                FirozaCard {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("বিক্রি ও EMI স্বয়ংক্রিয় জমা দেখান", fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = AppColors.TextPrimary)
                            Text("বন্ধ করলে শুধু ম্যানুয়াল জমা-খরচ দেখাবে", fontSize = 12.sp, color = AppColors.TextSecondary)
                        }
                        Switch(checked = includeAutoSales, onCheckedChange = { includeAutoSales = it })
                    }
                }
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = typeFilter == null, onClick = { typeFilter = null }, label = { Text("সব (${rows.size})") })
                    CashEntryType.entries.forEach { t ->
                        FilterChip(
                            selected = typeFilter == t,
                            onClick = { typeFilter = t },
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
                        icon = Icons.Outlined.AccountBalanceWallet,
                        title = "ক্যাশ বুক খালি",
                        subtitle = "+ বাটনে ট্যাপ করে দোকান ভাড়া, স্টাফ বেতন, যাতায়াত বা অন্যান্য জমা-খরচ লিখুন।"
                    )
                }
            } else {
                items(filtered, key = { it.id }) { row ->
                    val isIn = row.type == CashEntryType.CASH_IN
                    val tint = if (isIn) AppColors.Success else AppColors.Danger
                    FirozaCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("cashbook_row_${row.id}")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(row.title, fontWeight = FontWeight.Bold, fontSize = 14.5.sp, color = AppColors.TextPrimary)
                                if (row.subtitle.isNotBlank()) {
                                    Text(row.subtitle, fontSize = 12.sp, color = AppColors.TextSecondary)
                                }
                                Text(
                                    text = "${if (row.isManual) "ম্যানুয়াল" else "অটো-লিংকড"} • ${Fmt.date(row.dateMillis)}",
                                    fontSize = 11.5.sp,
                                    color = AppColors.TextSecondary
                                )
                            }
                            Text(
                                text = "${if (isIn) "+" else "-"}${Fmt.taka(row.amount)}",
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 15.sp,
                                color = tint
                            )
                            if (row.isManual && row.manualEntry != null) {
                                IconButton(onClick = { pendingDelete = row.manualEntry }) {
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CashBookEditorForm(
    onCancel: () -> Unit,
    onSave: (CashBookEntry) -> Unit
) {
    var type by remember { mutableStateOf(CashEntryType.CASH_OUT) }
    var category by remember { mutableStateOf("") }
    var amountStr by remember { mutableStateOf("") }
    var method by remember { mutableStateOf("নগদ") }
    var partyOrRef by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    val quickCategories = if (type == CashEntryType.CASH_OUT) {
        listOf("দোকান ভাড়া", "স্টাফ বেতন", "বিদ্যুৎ/ইন্টারনেট", "স্টক কেনা", "যাতায়াত/আপ্যায়ন")
    } else {
        listOf("মূলধন জমা", "বকেয়া আদায়", "বোনাস জমা", "অন্যান্য আয়")
    }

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
                title = { Text("নতুন জমা / খরচ", fontWeight = FontWeight.Bold) }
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
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CashEntryType.entries.forEach { t ->
                    FilterChip(
                        selected = type == t,
                        onClick = { type = t },
                        label = { Text(t.labelBn) },
                        modifier = Modifier.testTag("cash_type_${t.name.lowercase()}")
                    )
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                quickCategories.forEach { cat ->
                    FilterChip(selected = category == cat, onClick = { category = cat }, label = { Text(cat) })
                }
            }
            OutlinedTextField(
                value = category,
                onValueChange = { category = it; error = null },
                label = { Text("খাত / ক্যাটাগরি *") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("cash_category_input")
            )
            OutlinedTextField(
                value = amountStr,
                onValueChange = { amountStr = it; error = null },
                label = { Text("টাকার পরিমাণ *") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("cash_amount_input")
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("নগদ", "বিকাশ", "নগদ (MFS)", "ব্যাংক").forEach { m ->
                    FilterChip(selected = method == m, onClick = { method = m }, label = { Text(m) })
                }
            }
            OutlinedTextField(
                value = partyOrRef,
                onValueChange = { partyOrRef = it },
                label = { Text("ব্যক্তি / রেফারেন্স (ঐচ্ছিক)") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                label = { Text("মন্তব্য") },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            )
            error?.let { Text(it, color = AppColors.Danger, fontSize = 13.sp) }
            Button(
                onClick = {
                    val amt = ValidationUtils.parsePositiveDouble(amountStr)
                    when {
                        category.isBlank() -> error = "খাত বা ক্যাটাগরি লিখুন"
                        amt == null -> error = "সঠিক টাকার পরিমাণ দিন"
                        else -> onSave(
                            CashBookEntry(
                                id = IdGenerator.newId("cash"),
                                type = type,
                                category = category.trim(),
                                amount = amt,
                                paymentMethod = method,
                                partyOrRef = partyOrRef.trim(),
                                note = note.trim(),
                                entryDateMillis = System.currentTimeMillis()
                            )
                        )
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = AppColors.Primary),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("save_cash_entry_button")
            ) { Text("এন্ট্রি সেভ করুন", fontWeight = FontWeight.Bold) }
        }
    }
}
