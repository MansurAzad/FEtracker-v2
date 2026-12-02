package com.example.ui.screens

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Clear
import androidx.compose.material.icons.outlined.QrCodeScanner
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.core.constants.brandById
import com.example.core.constants.kBrands
import com.example.core.utils.Fmt
import com.example.ui.components.BrandLogo
import com.example.ui.components.DailySaleCard
import com.example.ui.components.EmptyState
import com.example.ui.components.FirozaCard
import com.example.ui.components.InstallmentCard
import com.example.ui.theme.AppColors
import com.example.ui.viewmodel.TrackerUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GlobalSearchScreen(
    state: TrackerUiState,
    initialQuery: String? = null,
    scannedQuery: String? = null,
    onConsumeScannedQuery: () -> Unit = {},
    onScanSearch: () -> Unit = {},
    onBack: () -> Unit,
    onOpenBrand: (String) -> Unit,
    onOpenDailySales: () -> Unit,
    onOpenInstallment: (String) -> Unit,
    onOpenIncentives: () -> Unit,
    onOpenClaims: () -> Unit
) {
    var query by remember(initialQuery) { mutableStateOf(initialQuery.orEmpty()) }
    LaunchedEffect(scannedQuery) {
        if (!scannedQuery.isNullOrBlank()) {
            query = scannedQuery
            onConsumeScannedQuery()
        }
    }
    val needle = query.trim().lowercase()

    val matchedBrands = remember(needle) {
        if (needle.isEmpty()) emptyList()
        else kBrands.filter {
            it.name.lowercase().contains(needle) ||
                it.nameBn.lowercase().contains(needle) ||
                it.id.lowercase().contains(needle)
        }
    }
    val matchedDailySales = remember(needle, state.dailySales) {
        if (needle.isEmpty()) emptyList()
        else state.dailySales.filter {
            it.model.lowercase().contains(needle) ||
                it.imei.lowercase().contains(needle) ||
                it.customerName.lowercase().contains(needle) ||
                it.customerPhone.lowercase().contains(needle) ||
                brandById(it.brandId).name.lowercase().contains(needle)
        }
    }
    val matchedInstallments = remember(needle, state.installmentSales) {
        if (needle.isEmpty()) emptyList()
        else state.installmentSales.filter {
            it.model.lowercase().contains(needle) ||
                it.imei.lowercase().contains(needle) ||
                it.customerName.lowercase().contains(needle) ||
                it.customerPhone.lowercase().contains(needle) ||
                it.partnerApplicationId.lowercase().contains(needle) ||
                brandById(it.brandId).name.lowercase().contains(needle)
        }
    }
    val matchedIncentives = remember(needle, state.incentives) {
        if (needle.isEmpty()) emptyList()
        else state.incentives.filter {
            it.title.lowercase().contains(needle) ||
                it.policyNote.lowercase().contains(needle) ||
                brandById(it.brandId).name.lowercase().contains(needle)
        }
    }
    val matchedClaims = remember(needle, state.claims) {
        if (needle.isEmpty()) emptyList()
        else state.claims.filter {
            it.title.lowercase().contains(needle) ||
                brandById(it.brandId).name.lowercase().contains(needle)
        }
    }

    val hasResults = matchedBrands.isNotEmpty() ||
        matchedDailySales.isNotEmpty() ||
        matchedInstallments.isNotEmpty() ||
        matchedIncentives.isNotEmpty() ||
        matchedClaims.isNotEmpty()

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
                        text = "খোঁজ ও IMEI যাচাই",
                        fontWeight = FontWeight.Bold,
                        fontSize = 19.sp,
                        color = AppColors.TextPrimary
                    )
                }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("IMEI, মডেল, ক্রেতা, ফোন, ব্র্যান্ড বা ক্লেইম লিখুন", fontSize = 13.5.sp) },
                    leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                    trailingIcon = {
                        Row {
                            if (query.isNotEmpty()) {
                                IconButton(onClick = { query = "" }) {
                                    Icon(Icons.Outlined.Clear, contentDescription = "মুছুন")
                                }
                            }
                            IconButton(
                                onClick = onScanSearch,
                                modifier = Modifier.testTag("global_search_scan_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.QrCodeScanner,
                                    contentDescription = stringResource(R.string.cd_scan_barcode),
                                    tint = AppColors.PrimaryDark
                                )
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("global_search_input")
                )
            }

            if (needle.isEmpty()) {
                item {
                    EmptyState(
                        title = "যেকোনো তথ্য খুঁজুন",
                        subtitle = "মোবাইলের IMEI, মডেল, ক্রেতার নাম, ফোন নম্বর, লোন আইডি, ইনসেনটিভ বা ব্র্যান্ডের নাম লিখে দ্রুত খুঁজে বের করুন।",
                        icon = Icons.Outlined.Search
                    )
                }
            } else if (!hasResults) {
                item {
                    EmptyState(
                        title = "কোনো মিল পাওয়া যায়নি",
                        subtitle = "\"$query\"-এর জন্য কোনো ব্র্যান্ড, বিক্রি, কিস্তি, ইনসেনটিভ বা ক্লেইম নেই।",
                        icon = Icons.Outlined.Search
                    )
                }
            } else {
                if (matchedBrands.isNotEmpty()) {
                    item {
                        Text(
                            text = "ব্র্যান্ড (${matchedBrands.size})",
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 15.sp,
                            color = AppColors.TextPrimary
                        )
                    }
                    items(matchedBrands, key = { "search_brand_${it.id}" }) { brand ->
                        FirozaCard(onClick = { onOpenBrand(brand.id) }) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                BrandLogo(brand = brand, size = 48.dp)
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(brand.name, fontWeight = FontWeight.Bold, fontSize = 15.5.sp)
                                    Text("${brand.nameBn} • ${brand.tagline}", fontSize = 13.sp, color = AppColors.TextSecondary)
                                }
                            }
                        }
                    }
                }

                if (matchedDailySales.isNotEmpty()) {
                    item {
                        Text(
                            text = "দৈনিক বিক্রি (${matchedDailySales.size})",
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 15.sp,
                            color = AppColors.TextPrimary
                        )
                    }
                    items(matchedDailySales, key = { "search_daily_${it.id}" }) { sale ->
                        DailySaleCard(sale = sale, onClick = onOpenDailySales)
                    }
                }

                if (matchedInstallments.isNotEmpty()) {
                    item {
                        Text(
                            text = "কিস্তি বিক্রি (${matchedInstallments.size})",
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 15.sp,
                            color = AppColors.TextPrimary
                        )
                    }
                    items(matchedInstallments, key = { "search_emi_${it.id}" }) { sale ->
                        InstallmentCard(sale = sale, onClick = { onOpenInstallment(sale.id) })
                    }
                }

                if (matchedIncentives.isNotEmpty()) {
                    item {
                        Text(
                            text = "ইনসেনটিভ নিয়ম (${matchedIncentives.size})",
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 15.sp,
                            color = AppColors.TextPrimary
                        )
                    }
                    items(matchedIncentives, key = { "search_inc_${it.id}" }) { rule ->
                        val brand = brandById(rule.brandId)
                        FirozaCard(onClick = onOpenIncentives) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                BrandLogo(brand = brand, size = 46.dp)
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(rule.title, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                                    Text("${brand.name} • ${rule.type.labelBn}", fontSize = 13.sp, color = AppColors.TextSecondary)
                                }
                                Text(Fmt.taka(rule.amountPerUnit), fontWeight = FontWeight.Bold, color = AppColors.PrimaryDark)
                            }
                        }
                    }
                }

                if (matchedClaims.isNotEmpty()) {
                    item {
                        Text(
                            text = "ক্লেইম (${matchedClaims.size})",
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 15.sp,
                            color = AppColors.TextPrimary
                        )
                    }
                    items(matchedClaims, key = { "search_claim_${it.id}" }) { claim ->
                        val brand = brandById(claim.brandId)
                        FirozaCard(onClick = onOpenClaims) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                BrandLogo(brand = brand, size = 46.dp)
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(claim.title, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                                    Text("${brand.name} • ${claim.status.labelBn}", fontSize = 13.sp, color = AppColors.TextSecondary)
                                }
                                Text(Fmt.taka(claim.amount), fontWeight = FontWeight.Bold, color = AppColors.TextPrimary)
                            }
                        }
                    }
                }
            }
        }
    }
}
