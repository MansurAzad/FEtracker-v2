package com.example.ui.screens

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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.Clear
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.FilterAlt
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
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
import com.example.data.model.IncentiveRule
import com.example.data.model.IncentiveType
import com.example.ui.components.BrandLogo
import com.example.ui.components.EmptyState
import com.example.ui.components.FirozaCard
import com.example.ui.theme.AppColors
import com.example.ui.viewmodel.TrackerUiState

private enum class IncentiveFilter(val label: String, val type: IncentiveType?) {
    ALL("সব", null),
    RETAILER("রিটেইলার", IncentiveType.retailer),
    BRAND_SHOP("ব্র্যান্ড শপ", IncentiveType.brandShop),
    DEALER("ডিলার হাউস", IncentiveType.dealer)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun IncentivesScreen(
    state: TrackerUiState,
    onBack: () -> Unit,
    onOpenCalculator: () -> Unit,
    onAddIncentive: () -> Unit,
    onEditIncentive: (String) -> Unit,
    onDeleteIncentive: (String) -> Unit,
    onCreateClaimFromRule: (IncentiveRule) -> Unit
) {
    var filter by remember { mutableStateOf(IncentiveFilter.ALL) }
    var selectedBrandId by remember { mutableStateOf<String?>(null) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedRule by remember { mutableStateOf<IncentiveRule?>(null) }
    var deleteConfirmRule by remember { mutableStateOf<IncentiveRule?>(null) }

    val filtered = remember(state.incentives, filter, selectedBrandId, searchQuery) {
        val needle = searchQuery.trim().lowercase()
        state.incentives.filter { rule ->
            val matchesType = filter.type == null || rule.type == filter.type
            val matchesBrand = selectedBrandId == null || rule.brandId == selectedBrandId
            val matchesQuery = needle.isEmpty() ||
                rule.title.lowercase().contains(needle) ||
                rule.policyNote.lowercase().contains(needle) ||
                rule.period.lowercase().contains(needle) ||
                brandById(rule.brandId).name.lowercase().contains(needle)
            matchesType && matchesBrand && matchesQuery
        }
    }

    selectedRule?.let { rule ->
        val brand = brandById(rule.brandId)
        val achieved = state.targetForBrand(rule.brandId).achievedQty
        val autoEstimated = state.autoEstimatedForRule(rule)
        AlertDialog(
            onDismissRequest = { selectedRule = null },
            containerColor = AppColors.Surface,
            title = { Text(rule.title, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("ব্র্যান্ড: ${brand.name}", fontWeight = FontWeight.SemiBold)
                    Text("ধরন: ${rule.type.labelBn} (${rule.type.labelEn})")
                    Text("প্রতি ইউনিট: ${Fmt.taka(rule.amountPerUnit)}")
                    Text("চলতি ব্র্যান্ড অর্জন: ${Fmt.qty(achieved)} পিস")
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = AppColors.SuccessSoft
                    ) {
                        Text(
                            text = "অটো হিসাবকৃত মোট প্রাপ্য: ${Fmt.taka(autoEstimated)}",
                            fontWeight = FontWeight.Bold,
                            color = AppColors.Success,
                            fontSize = 13.5.sp,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                    if (rule.period.isNotBlank()) Text("সময়কাল: ${rule.period}")
                    if (rule.policyNote.isNotBlank()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "পলিসি নোট: ${rule.policyNote}",
                            color = AppColors.TextSecondary,
                            fontSize = 13.5.sp
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        selectedRule = null
                        onCreateClaimFromRule(rule)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AppColors.Primary)
                ) {
                    Text("ক্লেইম তৈরি করুন")
                }
            },
            dismissButton = {
                Row {
                    TextButton(
                        onClick = {
                            selectedRule = null
                            onEditIncentive(rule.id)
                        }
                    ) { Text("এডিট") }
                    TextButton(onClick = { selectedRule = null }) { Text("বন্ধ") }
                }
            }
        )
    }

    deleteConfirmRule?.let { rule ->
        AlertDialog(
            onDismissRequest = { deleteConfirmRule = null },
            containerColor = AppColors.Surface,
            title = { Text("ইনসেনটিভ নিয়ম মুছবেন?", fontWeight = FontWeight.Bold) },
            text = { Text("\"${rule.title}\" নিয়মটি স্থায়ীভাবে মুছে যাবে।") },
            confirmButton = {
                Button(
                    onClick = {
                        deleteConfirmRule = null
                        onDeleteIncentive(rule.id)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AppColors.Danger)
                ) {
                    Text("মুছুন")
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteConfirmRule = null }) { Text("না") }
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
                        text = "ইনসেনটিভ (${state.incentives.size} টি)",
                        fontWeight = FontWeight.Bold,
                        fontSize = 19.sp,
                        color = AppColors.TextPrimary
                    )
                },
                actions = {
                    IconButton(
                        onClick = onOpenCalculator,
                        modifier = Modifier.testTag("incentives_calculator_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Calculate,
                            contentDescription = "ইনসেনটিভ ক্যালকুলেটর",
                            tint = AppColors.TextPrimary
                        )
                    }
                }
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onAddIncentive,
                containerColor = AppColors.Primary,
                contentColor = Color.White,
                icon = { Icon(Icons.Outlined.Add, contentDescription = null) },
                text = { Text("যোগ করুন", fontWeight = FontWeight.SemiBold) },
                modifier = Modifier.testTag("add_incentive_fab")
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 88.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (state.incentives.isNotEmpty()) {
                item {
                    FirozaCard(
                        containerColor = AppColors.SuccessSoft,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("incentives_auto_summary_card")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.AutoAwesome,
                                contentDescription = null,
                                tint = AppColors.Success,
                                modifier = Modifier.size(28.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "চলতি অর্জনে অটো হিসাবকৃত সম্ভাব্য ইনসেনটিভ",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    color = AppColors.TextPrimary
                                )
                                Text(
                                    text = "${state.incentives.size} টি নিয়মে ব্র্যান্ড অনুযায়ী প্রতি ইউনিট × অর্জন",
                                    fontSize = 11.5.sp,
                                    color = AppColors.TextSecondary
                                )
                            }
                            Text(
                                text = Fmt.taka(state.totalAutoEstimatedIncentive),
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 18.sp,
                                color = AppColors.Success
                            )
                        }
                    }
                }
            }

            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("নিয়মের নাম, ব্র্যান্ড বা সময়কাল খুঁজুন", fontSize = 13.5.sp) },
                    leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Outlined.Clear, contentDescription = "খোঁজ মুছুন")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("incentives_search_input")
                )
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        IncentiveFilter.entries.forEach { f ->
                            FilterChip(
                                selected = filter == f,
                                onClick = { filter = f },
                                label = { Text(f.label, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = AppColors.PrimarySoft,
                                    selectedLabelColor = AppColors.PrimaryDark
                                ),
                                border = null
                            )
                        }
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = selectedBrandId == null,
                            onClick = { selectedBrandId = null },
                            label = { Text("সব ব্র্যান্ড", fontSize = 12.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = AppColors.InfoSoft,
                                selectedLabelColor = AppColors.Info
                            ),
                            border = null
                        )
                        kBrands.forEach { b ->
                            FilterChip(
                                selected = selectedBrandId == b.id,
                                onClick = { selectedBrandId = b.id },
                                label = { Text(b.name.substringBefore(" "), fontSize = 12.sp) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = b.color.copy(alpha = 0.14f),
                                    selectedLabelColor = b.color
                                ),
                                border = null
                            )
                        }
                    }
                }
            }

            if (state.incentives.isEmpty()) {
                item {
                    EmptyState(
                        title = "কোনো ইনসেনটিভ যোগ হয়নি",
                        subtitle = "রিটেইলার, ব্র্যান্ড শপ বা ডিলার হাউসের ইনসেনটিভ যোগ করুন"
                    )
                }
            } else if (filtered.isEmpty()) {
                item {
                    EmptyState(
                        title = "এই ফিল্টারে কোনো ইনসেনটিভ নেই",
                        subtitle = "অন্য ধরন, ব্র্যান্ড বা সার্চ শব্দ বেছে দেখুন",
                        icon = Icons.Outlined.FilterAlt
                    )
                }
            } else {
                items(filtered, key = { it.id }) { rule ->
                    val brand = brandById(rule.brandId)
                    val achievedQty = state.targetForBrand(rule.brandId).achievedQty
                    val estimatedTotal = state.autoEstimatedForRule(rule)
                    FirozaCard(
                        onClick = { selectedRule = rule },
                        modifier = Modifier.testTag("incentive_rule_card_${rule.id}")
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                BrandLogo(brand = brand, size = 48.dp)
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = rule.title,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 15.5.sp,
                                        color = AppColors.TextPrimary
                                    )
                                    Text(
                                        text = "${brand.name} • ${rule.type.labelBn}${if (rule.period.isNotBlank()) " • ${rule.period}" else ""}",
                                        fontSize = 13.sp,
                                        color = AppColors.TextSecondary
                                    )
                                }
                                Surface(
                                    shape = RoundedCornerShape(99.dp),
                                    color = AppColors.PrimarySoft
                                ) {
                                    Text(
                                        text = "${Fmt.taka(rule.amountPerUnit)}/পিস",
                                        color = AppColors.PrimaryDark,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.5.sp,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (estimatedTotal > 0.0) AppColors.SuccessSoft else AppColors.Background
                            ) {
                                Text(
                                    text = "অর্জন ${Fmt.qty(achievedQty)} পিস × ${Fmt.taka(rule.amountPerUnit)} = অটো প্রাপ্য ${Fmt.taka(estimatedTotal)}",
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (estimatedTotal > 0.0) AppColors.Success else AppColors.TextSecondary,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                            if (rule.policyNote.isNotBlank()) {
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = rule.policyNote,
                                    color = AppColors.TextSecondary,
                                    fontSize = 12.5.sp
                                )
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                FilledTonalButton(
                                    onClick = { onCreateClaimFromRule(rule) },
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                    colors = ButtonDefaults.filledTonalButtonColors(
                                        containerColor = AppColors.PrimarySoft,
                                        contentColor = AppColors.PrimaryDark
                                    ),
                                    modifier = Modifier.height(34.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.ReceiptLong,
                                        contentDescription = null,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("ক্লেইম করুন", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                }
                                Row {
                                    IconButton(
                                        onClick = { onEditIncentive(rule.id) },
                                        modifier = Modifier.size(36.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Edit,
                                            contentDescription = "এডিট",
                                            tint = AppColors.TextSecondary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    IconButton(
                                        onClick = { deleteConfirmRule = rule },
                                        modifier = Modifier.size(36.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Delete,
                                            contentDescription = stringResource(R.string.cd_delete),
                                            tint = AppColors.Danger,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
