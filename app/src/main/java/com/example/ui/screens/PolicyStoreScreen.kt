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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.Search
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.core.constants.brandById
import com.example.core.constants.kBrands
import com.example.core.utils.Fmt
import com.example.core.utils.IdGenerator
import com.example.data.model.PolicyCategory
import com.example.data.model.PolicyDocument
import com.example.ui.components.EmptyState
import com.example.ui.components.FirozaCard
import com.example.ui.theme.AppColors
import com.example.ui.viewmodel.TrackerUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PolicyStoreScreen(
    state: TrackerUiState,
    onBack: () -> Unit,
    onSavePolicy: (PolicyDocument) -> Unit,
    onDeletePolicy: (String) -> Unit,
    onShowMessage: (String) -> Unit
) {
    var query by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf<PolicyCategory?>(null) }
    var selectedBrandId by remember { mutableStateOf<String?>(null) }
    var editing by remember { mutableStateOf<PolicyDocument?>(null) }
    var showForm by remember { mutableStateOf(false) }
    var pendingDelete by remember { mutableStateOf<PolicyDocument?>(null) }

    val filtered = remember(state.policyDocuments, query, selectedCategory, selectedBrandId) {
        val q = query.trim().lowercase()
        state.policyDocuments.filter { doc ->
            val matchCat = selectedCategory == null || doc.category == selectedCategory
            val matchBrand = selectedBrandId == null || doc.brandId == selectedBrandId
            val matchQ = q.isBlank() ||
                doc.title.lowercase().contains(q) ||
                doc.content.lowercase().contains(q) ||
                doc.period.lowercase().contains(q)
            matchCat && matchBrand && matchQ
        }
    }

    if (showForm) {
        BackHandler { showForm = false; editing = null }
        PolicyEditorForm(
            initial = editing,
            onCancel = { showForm = false; editing = null },
            onSave = { doc ->
                onSavePolicy(doc)
                onShowMessage("পলিসি ডকুমেন্ট সেভ হয়েছে")
                showForm = false
                editing = null
            }
        )
        return
    }

    pendingDelete?.let { doc ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            containerColor = AppColors.Surface,
            title = { Text("পলিসি ডকুমেন্ট মুছবেন?", fontWeight = FontWeight.Bold) },
            text = { Text("‘${doc.title}’ স্থায়ীভাবে মুছে যাবে।") },
            confirmButton = {
                Button(
                    onClick = {
                        onDeletePolicy(doc.id)
                        pendingDelete = null
                        onShowMessage("পলিসি মোছা হয়েছে")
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
                    Text(
                        text = "পলিসি স্টোর (${state.policyDocuments.size})",
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        color = AppColors.TextPrimary
                    )
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { editing = null; showForm = true },
                containerColor = AppColors.Primary,
                contentColor = Color.White,
                modifier = Modifier.testTag("add_policy_fab")
            ) {
                Icon(Icons.Outlined.Add, contentDescription = "নতুন পলিসি যোগ করুন")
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
                    placeholder = { Text("পলিসির নাম, স্ল্যাব বা নিয়ম খুঁজুন...") },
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
                    FilterChip(
                        selected = selectedCategory == null,
                        onClick = { selectedCategory = null },
                        label = { Text("সব ক্যাটাগরি") }
                    )
                    PolicyCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = selectedCategory == cat,
                            onClick = { selectedCategory = cat },
                            label = { Text(cat.labelBn) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = AppColors.PrimarySoft,
                                selectedLabelColor = AppColors.PrimaryDark
                            )
                        )
                    }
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
                        selected = selectedBrandId == null,
                        onClick = { selectedBrandId = null },
                        label = { Text("সব ব্র্যান্ড") }
                    )
                    kBrands.forEach { b ->
                        FilterChip(
                            selected = selectedBrandId == b.id,
                            onClick = { selectedBrandId = b.id },
                            label = { Text(b.name.substringBefore(" ")) }
                        )
                    }
                }
            }
            if (filtered.isEmpty()) {
                item {
                    EmptyState(
                        icon = Icons.Outlined.Description,
                        title = "কোনো পলিসি ডকুমেন্ট নেই",
                        subtitle = "ব্র্যান্ডের টার্গেট স্ল্যাব, প্রাইস প্রোটেকশন, ডেমো নিয়ম ও অফার সার্কুলার এখানে সাজিয়ে রাখুন।"
                    )
                }
            } else {
                items(filtered, key = { it.id }) { doc ->
                    val brandName = if (doc.brandId.isBlank()) "সাধারণ" else brandById(doc.brandId).name
                    FirozaCard(
                        containerColor = if (doc.pinned) AppColors.AmberBg else AppColors.Surface,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("policy_card_${doc.id}")
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(doc.title, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = AppColors.TextPrimary)
                                    Text(
                                        text = "$brandName • ${doc.category.labelBn}${if (doc.period.isNotBlank()) " • ${doc.period}" else ""}",
                                        fontSize = 12.sp,
                                        color = AppColors.Info,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        onSavePolicy(doc.copy(pinned = !doc.pinned, updatedAtMillis = System.currentTimeMillis()))
                                    }
                                ) {
                                    Icon(
                                        Icons.Outlined.PushPin,
                                        contentDescription = "পিন টগল",
                                        tint = if (doc.pinned) AppColors.Warning else AppColors.TextSecondary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                IconButton(onClick = { editing = doc; showForm = true }) {
                                    Icon(Icons.Outlined.Edit, contentDescription = "সম্পাদনা", tint = AppColors.Primary)
                                }
                                IconButton(onClick = { pendingDelete = doc }) {
                                    Icon(Icons.Outlined.DeleteOutline, contentDescription = "মুছুন", tint = AppColors.Danger)
                                }
                            }
                            if (doc.content.isNotBlank()) {
                                Text(doc.content, fontSize = 13.sp, color = AppColors.TextPrimary)
                            }
                            Text(
                                text = "আপডেট: ${Fmt.date(doc.updatedAtMillis)}",
                                fontSize = 11.5.sp,
                                color = AppColors.TextSecondary
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PolicyEditorForm(
    initial: PolicyDocument?,
    onCancel: () -> Unit,
    onSave: (PolicyDocument) -> Unit
) {
    var title by remember { mutableStateOf(initial?.title.orEmpty()) }
    var brandId by remember { mutableStateOf(initial?.brandId.orEmpty()) }
    var category by remember { mutableStateOf(initial?.category ?: PolicyCategory.TARGET_SLAB) }
    var period by remember { mutableStateOf(initial?.period.orEmpty()) }
    var content by remember { mutableStateOf(initial?.content.orEmpty()) }
    var pinned by remember { mutableStateOf(initial?.pinned ?: false) }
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
                title = { Text(if (initial == null) "নতুন পলিসি" else "পলিসি সম্পাদনা", fontWeight = FontWeight.Bold) }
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
                label = { Text("পলিসি শিরোনাম *") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("policy_title_input")
            )
            Text("ক্যাটাগরি", fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = AppColors.TextSecondary)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PolicyCategory.entries.forEach { cat ->
                    FilterChip(
                        selected = category == cat,
                        onClick = { category = cat },
                        label = { Text(cat.labelBn) }
                    )
                }
            }
            Text("ব্র্যান্ড", fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = AppColors.TextSecondary)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(selected = brandId.isBlank(), onClick = { brandId = "" }, label = { Text("সব / সাধারণ") })
                kBrands.forEach { b ->
                    FilterChip(
                        selected = brandId == b.id,
                        onClick = { brandId = b.id },
                        label = { Text(b.name.substringBefore(" ")) }
                    )
                }
            }
            OutlinedTextField(
                value = period,
                onValueChange = { period = it },
                label = { Text("সময়কাল / মাস (যেমন: চলতি মাস / Q2)") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = content,
                onValueChange = { content = it },
                label = { Text("বিস্তারিত শর্ত ও সার্কুলার নোট") },
                minLines = 4,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("উপরে পিন করে রাখুন", fontWeight = FontWeight.SemiBold)
                Switch(checked = pinned, onCheckedChange = { pinned = it })
            }
            error?.let { Text(it, color = AppColors.Danger, fontSize = 13.sp) }
            Button(
                onClick = {
                    val t = title.trim()
                    if (t.isBlank()) {
                        error = "শিরোনাম লিখুন"
                    } else {
                        onSave(
                            PolicyDocument(
                                id = initial?.id ?: IdGenerator.newId("pol"),
                                brandId = brandId,
                                title = t,
                                category = category,
                                period = period.trim(),
                                content = content.trim(),
                                pinned = pinned,
                                updatedAtMillis = System.currentTimeMillis()
                            )
                        )
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = AppColors.Primary),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("save_policy_button")
            ) { Text("পলিসি সেভ করুন", fontWeight = FontWeight.Bold) }
        }
    }
}
