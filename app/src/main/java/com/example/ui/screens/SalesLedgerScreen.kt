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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Clear
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.FilterAlt
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.PointOfSale
import androidx.compose.material.icons.outlined.QrCodeScanner
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import androidx.compose.material.icons.outlined.Receipt
import androidx.compose.ui.platform.LocalContext
import com.example.core.constants.brandById
import com.example.core.constants.kBrands
import com.example.core.utils.Fmt
import com.example.core.utils.ReceiptGenerator
import com.example.data.model.DailySale
import com.example.ui.components.DailySaleCard
import com.example.ui.components.EmptyState
import com.example.ui.components.StatCard
import com.example.ui.theme.AppColors
import com.example.ui.viewmodel.TrackerUiState

import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.FilledTonalButton

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SalesLedgerScreen(
    state: TrackerUiState,
    scannedQuery: String? = null,
    onConsumeScannedQuery: () -> Unit = {},
    onScanSearch: () -> Unit = {},
    onBack: () -> Unit,
    onAddSale: () -> Unit,
    onAddMultiSale: () -> Unit = {},
    onEditSale: (String) -> Unit,
    onDeleteSale: (String) -> Unit,
    onExportCsv: () -> Unit
) {
    val context = LocalContext.current
    var selectedBrandId by remember { mutableStateOf<String?>(null) }
    var searchQuery by remember { mutableStateOf("") }
    LaunchedEffect(scannedQuery) {
        if (!scannedQuery.isNullOrBlank()) {
            searchQuery = scannedQuery
            onConsumeScannedQuery()
        }
    }
    var selectedSaleForMenu by remember { mutableStateOf<DailySale?>(null) }
    var deleteConfirmSale by remember { mutableStateOf<DailySale?>(null) }

    val filteredSales = remember(state.dailySales, selectedBrandId, searchQuery) {
        val needle = searchQuery.trim().lowercase()
        state.dailySales.filter { sale ->
            val matchesBrand = selectedBrandId == null || sale.brandId == selectedBrandId
            val matchesQuery = needle.isEmpty() ||
                sale.model.lowercase().contains(needle) ||
                sale.imei.lowercase().contains(needle) ||
                sale.customerName.lowercase().contains(needle) ||
                sale.customerPhone.lowercase().contains(needle) ||
                sale.paymentMethod.lowercase().contains(needle) ||
                brandById(sale.brandId).name.lowercase().contains(needle)
            matchesBrand && matchesQuery
        }
    }

    selectedSaleForMenu?.let { sale ->
        val brand = brandById(sale.brandId)
        AlertDialog(
            onDismissRequest = { selectedSaleForMenu = null },
            containerColor = AppColors.Surface,
            title = { Text(sale.model, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Text("ব্র্যান্ড: ${brand.name}", fontWeight = FontWeight.SemiBold)
                    Text("পরিমাণ: ${Fmt.qty(sale.quantity)} পিস • একক দাম: ${Fmt.taka(sale.unitPrice)}")
                    Text("মোট টাকা: ${Fmt.taka(sale.totalAmount)} (${sale.paymentMethod})", fontWeight = FontWeight.Bold)
                    if (sale.imei.isNotBlank()) Text("IMEI: ${sale.imei}")
                    if (sale.customerName.isNotBlank()) Text("ক্রেতা: ${sale.customerName}")
                    if (sale.customerPhone.isNotBlank()) Text("মোবাইল: ${sale.customerPhone}")
                    Text("তারিখ: ${Fmt.date(sale.saleDateMillis)}")
                    if (sale.note.isNotBlank()) Text("নোট: ${sale.note}", color = AppColors.TextSecondary)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        selectedSaleForMenu = null
                        onEditSale(sale.id)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AppColors.Primary)
                ) {
                    Text("এডিট")
                }
            },
            dismissButton = {
                Row {
                    TextButton(
                        onClick = {
                            runCatching {
                                val payload = ReceiptGenerator.fromDailySale(sale, state.shopProfile)
                                val file = ReceiptGenerator.writeReceiptPng(context, payload, state.shopProfile)
                                ReceiptGenerator.shareReceiptPng(
                                    context,
                                    file,
                                    "${state.shopProfile.shopName} — ${sale.model} রসিদ"
                                )
                            }
                            selectedSaleForMenu = null
                        },
                        modifier = Modifier.testTag("daily_sale_share_receipt_button")
                    ) {
                        Text("রসিদ (PNG)", color = AppColors.PrimaryDark)
                    }
                    TextButton(
                        onClick = {
                            selectedSaleForMenu = null
                            deleteConfirmSale = sale
                        }
                    ) {
                        Text("মুছুন", color = AppColors.Danger)
                    }
                    TextButton(onClick = { selectedSaleForMenu = null }) {
                        Text("বন্ধ")
                    }
                }
            }
        )
    }

    deleteConfirmSale?.let { sale ->
        AlertDialog(
            onDismissRequest = { deleteConfirmSale = null },
            containerColor = AppColors.Surface,
            title = { Text("বিক্রিটি মুছে ফেলবেন?", fontWeight = FontWeight.Bold) },
            text = { Text("\"${sale.model}\" (${Fmt.taka(sale.totalAmount)}) বিক্রি খাতা থেকে স্থায়ীভাবে মুছে যাবে।") },
            confirmButton = {
                Button(
                    onClick = {
                        deleteConfirmSale = null
                        onDeleteSale(sale.id)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AppColors.Danger)
                ) {
                    Text("মুছুন")
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteConfirmSale = null }) { Text("না") }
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
                        text = "দৈনিক বিক্রি খাতা",
                        fontWeight = FontWeight.Bold,
                        fontSize = 19.sp,
                        color = AppColors.TextPrimary
                    )
                },
                actions = {
                    IconButton(
                        onClick = onExportCsv,
                        enabled = state.dailySales.isNotEmpty(),
                        modifier = Modifier.testTag("daily_sales_csv_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Download,
                            contentDescription = stringResource(R.string.cd_export_csv),
                            tint = if (state.dailySales.isNotEmpty()) AppColors.TextPrimary else AppColors.TextSecondary.copy(alpha = 0.4f)
                        )
                    }
                }
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onAddSale,
                containerColor = AppColors.Primary,
                contentColor = Color.White,
                icon = { Icon(Icons.Outlined.Add, contentDescription = null) },
                text = { Text("নতুন বিক্রি", fontWeight = FontWeight.SemiBold) },
                modifier = Modifier.testTag("add_daily_sale_fab")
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
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    StatCard(
                        title = "মোট বিক্রি (পিস)",
                        value = "${Fmt.qty(state.totalDailySalesQty)} পিস (${state.totalDailySalesEntries} এন্ট্রি)",
                        icon = Icons.Outlined.PointOfSale,
                        color = AppColors.Primary,
                        modifier = Modifier.weight(1f)
                    )
                    StatCard(
                        title = "মোট নগদ/কার্ড বিক্রি",
                        value = Fmt.taka(state.totalDailySalesAmount),
                        icon = Icons.Outlined.Payments,
                        color = AppColors.Success,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            item {
                FilledTonalButton(
                    onClick = onAddMultiSale,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = AppColors.PrimarySoft,
                        contentColor = AppColors.PrimaryDark
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("sales_open_multi_sale_button")
                ) {
                    Icon(Icons.Outlined.QrCodeScanner, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("একসাথে অনেক প্রোডাক্ট স্ক্যান করে বিক্রি করুন", fontWeight = FontWeight.Bold, fontSize = 13.5.sp)
                }
            }

            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("মডেল, IMEI, ক্রেতা বা মাধ্যম দিয়ে খুঁজুন", fontSize = 13.5.sp) },
                    leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                    trailingIcon = {
                        Row {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = { searchQuery = "" }) {
                                    Icon(Icons.Outlined.Clear, contentDescription = "খোঁজ মুছুন")
                                }
                            }
                            IconButton(
                                onClick = onScanSearch,
                                modifier = Modifier.testTag("daily_sales_scan_button")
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
                        .testTag("daily_sales_search_input")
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
                        selected = selectedBrandId == null,
                        onClick = { selectedBrandId = null },
                        label = { Text("সব ব্র্যান্ড", fontSize = 12.sp, fontWeight = FontWeight.SemiBold) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = AppColors.PrimarySoft,
                            selectedLabelColor = AppColors.PrimaryDark
                        ),
                        border = null
                    )
                    kBrands.forEach { b ->
                        FilterChip(
                            selected = selectedBrandId == b.id,
                            onClick = { selectedBrandId = b.id },
                            label = { Text(b.name.substringBefore(" "), fontSize = 12.sp, fontWeight = FontWeight.SemiBold) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = b.color.copy(alpha = 0.14f),
                                selectedLabelColor = b.color
                            ),
                            border = null
                        )
                    }
                }
            }

            if (state.dailySales.isEmpty()) {
                item {
                    EmptyState(
                        title = "দৈনিক বিক্রি খাতা খালি",
                        subtitle = "দোকান থেকে নগদ, বিকাশ বা কার্ডে মোবাইল বিক্রি হলে এখানে যোগ করুন — ব্র্যান্ড টার্গেটের অর্জন ও টাকা নিজে থেকেই আপডেট হবে।",
                        icon = Icons.Outlined.PointOfSale
                    )
                }
            } else if (filteredSales.isEmpty()) {
                item {
                    EmptyState(
                        title = "কোনো বিক্রি পাওয়া যায়নি",
                        subtitle = "ব্র্যান্ড ফিল্টার বা খোঁজের শব্দ বদলে দেখুন",
                        icon = Icons.Outlined.FilterAlt
                    )
                }
            } else {
                items(filteredSales, key = { it.id }) { sale ->
                    DailySaleCard(
                        sale = sale,
                        onClick = { selectedSaleForMenu = sale }
                    )
                }
            }
        }
    }
}
