package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Search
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
import androidx.compose.ui.platform.LocalContext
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
import com.example.data.model.CustomerProfile
import com.example.ui.components.EmptyState
import com.example.ui.components.FirozaCard
import com.example.ui.theme.AppColors
import com.example.ui.viewmodel.TrackerUiState

private data class CustomerAggregate(
    val key: String,
    val profile: CustomerProfile?,
    val name: String,
    val phone: String,
    val address: String,
    val nidOrId: String,
    val creditNote: String,
    val purchaseCount: Int,
    val totalSpent: Double,
    val pendingPartnerDue: Double
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomersScreen(
    state: TrackerUiState,
    onBack: () -> Unit,
    onSaveCustomer: (CustomerProfile) -> Unit,
    onDeleteCustomer: (String) -> Unit,
    onExportCsv: () -> Unit,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    var query by remember { mutableStateOf("") }
    var onlyPending by remember { mutableStateOf(false) }
    var editingProfile by remember { mutableStateOf<CustomerProfile?>(null) }
    var showForm by remember { mutableStateOf(false) }
    var pendingDelete by remember { mutableStateOf<CustomerProfile?>(null) }

    val aggregated = remember(state.customers, state.dailySales, state.installmentSales) {
        val map = linkedMapOf<String, CustomerAggregate>()
        state.customers.forEach { p ->
            val key = p.phone.trim().ifBlank { p.name.trim().lowercase() }.ifBlank { p.id }
            map[key] = CustomerAggregate(
                key = key,
                profile = p,
                name = p.name,
                phone = p.phone,
                address = p.address,
                nidOrId = p.nidOrId,
                creditNote = p.creditNote,
                purchaseCount = 0,
                totalSpent = 0.0,
                pendingPartnerDue = 0.0
            )
        }
        state.dailySales.forEach { d ->
            val key = d.customerPhone.trim().ifBlank { d.customerName.trim().lowercase() }
            if (key.isNotBlank()) {
                val cur = map[key]
                map[key] = (cur ?: CustomerAggregate(
                    key = key,
                    profile = null,
                    name = d.customerName.ifBlank { d.phoneFallback() },
                    phone = d.customerPhone,
                    address = "",
                    nidOrId = "",
                    creditNote = "",
                    purchaseCount = 0,
                    totalSpent = 0.0,
                    pendingPartnerDue = 0.0
                )).let {
                    it.copy(
                        purchaseCount = it.purchaseCount + d.quantity,
                        totalSpent = it.totalSpent + d.totalAmount
                    )
                }
            }
        }
        state.installmentSales.forEach { s ->
            val key = s.customerPhone.trim().ifBlank { s.customerName.trim().lowercase() }
            if (key.isNotBlank()) {
                val cur = map[key]
                map[key] = (cur ?: CustomerAggregate(
                    key = key,
                    profile = null,
                    name = s.customerName.ifBlank { s.customerPhone },
                    phone = s.customerPhone,
                    address = "",
                    nidOrId = "",
                    creditNote = "",
                    purchaseCount = 0,
                    totalSpent = 0.0,
                    pendingPartnerDue = 0.0
                )).let {
                    it.copy(
                        purchaseCount = it.purchaseCount + 1,
                        totalSpent = it.totalSpent + s.totalPrice,
                        pendingPartnerDue = it.pendingPartnerDue + s.partnerOutstanding
                    )
                }
            }
        }
        map.values.sortedByDescending { it.totalSpent }
    }

    val filtered = remember(aggregated, query, onlyPending) {
        val q = query.trim().lowercase()
        aggregated.filter { item ->
            val matchPending = !onlyPending || item.pendingPartnerDue > 0.5
            val matchQ = q.isBlank() ||
                item.name.lowercase().contains(q) ||
                item.phone.lowercase().contains(q) ||
                item.address.lowercase().contains(q)
            matchPending && matchQ
        }
    }

    if (showForm) {
        BackHandler { showForm = false; editingProfile = null }
        CustomerEditorForm(
            initial = editingProfile,
            onCancel = { showForm = false; editingProfile = null },
            onSave = { profile ->
                onSaveCustomer(profile)
                onShowMessage("গ্রাহক প্রোফাইল সেভ হয়েছে")
                showForm = false
                editingProfile = null
            }
        )
        return
    }

    pendingDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            containerColor = AppColors.Surface,
            title = { Text("গ্রাহক প্রোফাইল মুছবেন?", fontWeight = FontWeight.Bold) },
            text = { Text("${target.name}-এর সেভ করা প্রোফাইল মুছে যাবে (বিক্রির রেকর্ড অক্ষত থাকবে)।") },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteCustomer(target.id)
                        pendingDelete = null
                        onShowMessage("গ্রাহক প্রোফাইল মোছা হয়েছে")
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AppColors.Danger),
                    modifier = Modifier.testTag("confirm_delete_customer_button")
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
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = stringResource(R.string.cd_back),
                            tint = AppColors.TextPrimary
                        )
                    }
                },
                title = {
                    Text(
                        text = "গ্রাহক তালিকা ও লেজার (${aggregated.size})",
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        color = AppColors.TextPrimary
                    )
                },
                actions = {
                    IconButton(
                        onClick = onExportCsv,
                        modifier = Modifier.testTag("customers_export_csv_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.TableView,
                            contentDescription = "CSV এক্সপোর্ট",
                            tint = AppColors.PrimaryDark
                        )
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { editingProfile = null; showForm = true },
                containerColor = AppColors.Primary,
                contentColor = Color.White,
                modifier = Modifier.testTag("add_customer_fab")
            ) {
                Icon(Icons.Outlined.Add, contentDescription = "নতুন গ্রাহক যোগ করুন")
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
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("গ্রাহকের নাম, ফোন বা ঠিকানা খুঁজুন...") },
                    leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("customers_search_input")
                )
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = !onlyPending,
                        onClick = { onlyPending = false },
                        label = { Text("সব গ্রাহক (${aggregated.size})") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = AppColors.PrimarySoft,
                            selectedLabelColor = AppColors.PrimaryDark
                        )
                    )
                    FilterChip(
                        selected = onlyPending,
                        onClick = { onlyPending = true },
                        label = { Text("বাকি/EMI চলমান (${aggregated.count { it.pendingPartnerDue > 0.5 }})") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = AppColors.WarningSoft,
                            selectedLabelColor = AppColors.Warning
                        )
                    )
                }
            }
            if (filtered.isEmpty()) {
                item {
                    EmptyState(
                        icon = Icons.Outlined.Groups,
                        title = "কোনো গ্রাহক পাওয়া যায়নি",
                        subtitle = "দৈনিক বিক্রি বা কিস্তি বিক্রি যোগ করলে গ্রাহক তালিকা স্বয়ংক্রিয়ভাবে তৈরি হবে, অথবা + বাটনে নতুন গ্রাহক যোগ করুন।"
                    )
                }
            } else {
                items(filtered, key = { it.key }) { c ->
                    FirozaCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("customer_card_${c.key}")
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(AppColors.PrimarySoft),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = c.name.take(1).uppercase().ifBlank { "গ" },
                                        fontWeight = FontWeight.ExtraBold,
                                        color = AppColors.PrimaryDark,
                                        fontSize = 16.sp
                                    )
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = c.name.ifBlank { "অজানা গ্রাহক" },
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 15.sp,
                                        color = AppColors.TextPrimary
                                    )
                                    if (c.phone.isNotBlank()) {
                                        Text(c.phone, fontSize = 13.sp, color = AppColors.TextSecondary)
                                    }
                                }
                                if (c.phone.isNotBlank()) {
                                    IconButton(
                                        onClick = {
                                            runCatching {
                                                context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:${c.phone}")))
                                            }
                                        }
                                    ) {
                                        Icon(Icons.Outlined.Call, contentDescription = "কল করুন", tint = AppColors.Success)
                                    }
                                }
                                IconButton(
                                    onClick = {
                                        editingProfile = c.profile ?: CustomerProfile(
                                            id = IdGenerator.newId("cust"),
                                            name = c.name,
                                            phone = c.phone
                                        )
                                        showForm = true
                                    }
                                ) {
                                    Icon(Icons.Outlined.Edit, contentDescription = "সম্পাদনা", tint = AppColors.Primary)
                                }
                                if (c.profile != null) {
                                    IconButton(onClick = { pendingDelete = c.profile }) {
                                        Icon(Icons.Outlined.DeleteOutline, contentDescription = "মুছুন", tint = AppColors.Danger)
                                    }
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "মোট কেনা: ${c.purchaseCount} পিস • ${Fmt.taka(c.totalSpent)}",
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = AppColors.TextPrimary
                                )
                                if (c.pendingPartnerDue > 0.5) {
                                    Text(
                                        text = "EMI বাকি: ${Fmt.taka(c.pendingPartnerDue)}",
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = AppColors.Warning
                                    )
                                }
                            }
                            if (c.address.isNotBlank()) {
                                Text("ঠিকানা: ${c.address}", fontSize = 12.sp, color = AppColors.TextSecondary)
                            }
                            if (c.nidOrId.isNotBlank()) {
                                Text("NID/ID: ${c.nidOrId}", fontSize = 12.sp, color = AppColors.TextSecondary)
                            }
                            if (c.creditNote.isNotBlank()) {
                                Text("নোট: ${c.creditNote}", fontSize = 12.sp, color = AppColors.Info)
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun com.example.data.model.DailySale.phoneFallback(): String =
    customerPhone.ifBlank { "গ্রাহক" }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CustomerEditorForm(
    initial: CustomerProfile?,
    onCancel: () -> Unit,
    onSave: (CustomerProfile) -> Unit
) {
    var name by remember { mutableStateOf(initial?.name.orEmpty()) }
    var phone by remember { mutableStateOf(initial?.phone.orEmpty()) }
    var address by remember { mutableStateOf(initial?.address.orEmpty()) }
    var nid by remember { mutableStateOf(initial?.nidOrId.orEmpty()) }
    var note by remember { mutableStateOf(initial?.creditNote.orEmpty()) }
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
                title = {
                    Text(
                        text = if (initial == null) "নতুন গ্রাহক যোগ" else "গ্রাহক তথ্য আপডেট",
                        fontWeight = FontWeight.Bold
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
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it; error = null },
                label = { Text("গ্রাহকের নাম *") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("customer_name_input")
            )
            OutlinedTextField(
                value = phone,
                onValueChange = { phone = it; error = null },
                label = { Text("মোবাইল নম্বর") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("customer_phone_input")
            )
            OutlinedTextField(
                value = address,
                onValueChange = { address = it },
                label = { Text("ঠিকানা / এলাকা") },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = nid,
                onValueChange = { nid = it },
                label = { Text("NID বা আইডি নম্বর (ঐচ্ছিক)") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                label = { Text("ক্রেডিট নোট / মন্তব্য") },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            )
            error?.let {
                Text(it, color = AppColors.Danger, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            }
            Button(
                onClick = {
                    val cleanName = name.trim()
                    val cleanPhone = phone.trim()
                    when {
                        cleanName.isBlank() -> error = "গ্রাহকের নাম লিখুন"
                        !ValidationUtils.isValidBdPhoneOrBlank(cleanPhone) -> error = "সঠিক মোবাইল নম্বর দিন"
                        else -> {
                            onSave(
                                CustomerProfile(
                                    id = initial?.id ?: IdGenerator.newId("cust"),
                                    name = cleanName,
                                    phone = cleanPhone,
                                    address = address.trim(),
                                    nidOrId = nid.trim(),
                                    creditNote = note.trim(),
                                    updatedAtMillis = System.currentTimeMillis()
                                )
                            )
                        }
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = AppColors.Primary),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("save_customer_button")
            ) {
                Text("গ্রাহক সেভ করুন", fontWeight = FontWeight.Bold)
            }
        }
    }
}
