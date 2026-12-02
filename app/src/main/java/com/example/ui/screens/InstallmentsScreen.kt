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
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Clear
import androidx.compose.material.icons.outlined.CreditCard
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.FilterAlt
import androidx.compose.material.icons.outlined.Handshake
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.PendingActions
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.outlined.QrCodeScanner
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.AlertDialog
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
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.core.constants.brandById
import com.example.core.constants.partnerNameFor
import com.example.core.utils.Fmt
import com.example.data.model.InstallmentSale
import com.example.ui.components.EmptyState
import com.example.ui.components.FirozaCard
import com.example.ui.components.InstallmentCard
import com.example.ui.components.StatCard
import com.example.ui.theme.AppColors
import com.example.ui.viewmodel.TrackerUiState

private enum class InstallmentFilter(val label: String) {
    ALL("সব"),
    PENDING("জমা বাকি"),
    OVERDUE("সময় পেরিয়ে গেছে"),
    RECEIVED("পুরো জমা হয়েছে")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InstallmentsScreen(
    state: TrackerUiState,
    scannedQuery: String? = null,
    onConsumeScannedQuery: () -> Unit = {},
    onScanSearch: () -> Unit = {},
    onOpenPartners: () -> Unit,
    onAddSale: () -> Unit,
    onOpenSale: (String) -> Unit,
    onDownloadCsv: () -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var filter by remember { mutableStateOf(InstallmentFilter.ALL) }
    var searchQuery by remember { mutableStateOf("") }
    LaunchedEffect(scannedQuery) {
        if (!scannedQuery.isNullOrBlank()) {
            searchQuery = scannedQuery
            onConsumeScannedQuery()
        }
    }
    var showCsvDialog by remember { mutableStateOf(false) }
    val clipboard = LocalClipboardManager.current

    fun matchesStatus(s: InstallmentSale): Boolean = when (filter) {
        InstallmentFilter.ALL -> true
        InstallmentFilter.PENDING -> !s.isSettled
        InstallmentFilter.OVERDUE -> s.isOverdue()
        InstallmentFilter.RECEIVED -> s.isSettled
    }

    fun matchesQuery(s: InstallmentSale, q: String): Boolean {
        if (q.isBlank()) return true
        val needle = q.trim().lowercase()
        val partner = partnerNameFor(s.partnerId, s.customPartnerName).lowercase()
        val brand = brandById(s.brandId).name.lowercase()
        return s.customerName.lowercase().contains(needle) ||
            s.customerPhone.lowercase().contains(needle) ||
            s.model.lowercase().contains(needle) ||
            s.imei.lowercase().contains(needle) ||
            s.partnerApplicationId.lowercase().contains(needle) ||
            partner.contains(needle) ||
            brand.contains(needle)
    }

    val filteredSales = remember(state.installmentSales, filter, searchQuery) {
        state.installmentSales.filter { matchesStatus(it) && matchesQuery(it, searchQuery) }
    }

    if (showCsvDialog) {
        val csv = state.installmentCsv()
        AlertDialog(
            onDismissRequest = { showCsvDialog = false },
            containerColor = AppColors.Surface,
            title = { Text("CSV (Excel-এ খোলা যাবে)", fontWeight = FontWeight.Bold) },
            text = {
                SelectionContainer(
                    modifier = Modifier.verticalScroll(rememberScrollState())
                ) {
                    Text(text = csv, fontSize = 12.sp, color = AppColors.TextPrimary)
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showCsvDialog = false
                        onDownloadCsv()
                    }
                ) {
                    Text("ফাইল ডাউনলোড")
                }
            },
            dismissButton = {
                Row {
                    TextButton(
                        onClick = {
                            clipboard.setText(AnnotatedString(csv))
                            showCsvDialog = false
                            onShowMessage("CSV কপি হয়েছে — Excel/Sheets-এ পেস্ট করুন")
                        }
                    ) {
                        Text("কপি করুন")
                    }
                    TextButton(onClick = { showCsvDialog = false }) {
                        Text("বন্ধ করুন")
                    }
                }
            }
        )
    }

    Scaffold(
        modifier = modifier,
        containerColor = AppColors.Background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = AppColors.Background),
                title = {
                    Text(
                        text = "কিস্তি বিক্রি (EMI)",
                        fontWeight = FontWeight.Bold,
                        fontSize = 19.sp,
                        color = AppColors.TextPrimary
                    )
                },
                actions = {
                    IconButton(
                        onClick = onOpenPartners,
                        modifier = Modifier.testTag("installments_partners_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Handshake,
                            contentDescription = stringResource(R.string.cd_partners),
                            tint = AppColors.TextPrimary
                        )
                    }
                    IconButton(
                        onClick = { showCsvDialog = true },
                        enabled = state.installmentSales.isNotEmpty(),
                        modifier = Modifier.testTag("installments_csv_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Download,
                            contentDescription = stringResource(R.string.cd_export_csv),
                            tint = if (state.installmentSales.isNotEmpty()) AppColors.TextPrimary else AppColors.TextSecondary.copy(alpha = 0.4f)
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
                text = { Text("নতুন কিস্তি বিক্রি", fontWeight = FontWeight.SemiBold) },
                modifier = Modifier.testTag("add_installment_sale_fab")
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
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        StatCard(
                            title = "মোট কিস্তি বিক্রি",
                            value = "${state.totalInstallmentSalesCount} টি",
                            icon = Icons.Outlined.PhoneAndroid,
                            color = AppColors.Primary,
                            modifier = Modifier.weight(1f),
                            onClick = { filter = InstallmentFilter.ALL }
                        )
                        StatCard(
                            title = "ডাউন পেমেন্ট পাওয়া (সঙ্গে সঙ্গে)",
                            value = Fmt.taka(state.totalDownPaymentReceived),
                            icon = Icons.Outlined.Payments,
                            color = AppColors.Success,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        StatCard(
                            title = "পার্টনার ব্যাংকে জমা দিয়েছে",
                            value = Fmt.taka(state.totalPartnerReceived),
                            icon = Icons.Outlined.AccountBalance,
                            color = AppColors.Info,
                            modifier = Modifier.weight(1f),
                            onClick = { filter = InstallmentFilter.RECEIVED }
                        )
                        val overdueSuffix = if (state.overdueSettlementCount > 0) {
                            " (মেয়াদোত্তীর্ণ ${state.overdueSettlementCount} টি)"
                        } else {
                            ""
                        }
                        StatCard(
                            title = "ব্যাংকে আসা বাকি$overdueSuffix",
                            value = Fmt.taka(state.totalPartnerOutstanding),
                            icon = Icons.Outlined.PendingActions,
                            color = if (state.overdueSettlementCount > 0) AppColors.Danger else AppColors.Warning,
                            modifier = Modifier.weight(1f),
                            onClick = {
                                filter = if (state.overdueSettlementCount > 0) {
                                    InstallmentFilter.OVERDUE
                                } else {
                                    InstallmentFilter.PENDING
                                }
                            }
                        )
                    }
                }
            }

            item {
                Text(
                    text = "দায়িত্বের সীমানা: ক্রেতার কাছ থেকে কিস্তি আদায় করা " +
                        "ফাইন্যান্স কোম্পানির দায়িত্ব, Firoza-র নয়। এই স্ক্রিনে " +
                        "শুধু দোকানের প্রাপ্তি রাখা হয় — সঙ্গে সঙ্গে পাওয়া ডাউন " +
                        "পেমেন্ট, আর কোম্পানির কাছ থেকে ব্যাংকে আসা টাকা।",
                    color = AppColors.TextSecondary,
                    fontSize = 12.sp
                )
            }

            if (state.installmentSales.isNotEmpty()) {
                item {
                    Column {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "কোম্পানি অনুযায়ী মোট হিসাব",
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 16.sp,
                            color = AppColors.TextPrimary
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "ডাউন পেমেন্টের মোট আলাদা দেখানো হয়েছে — এটি কোম্পানির ব্যাংক জমার সঙ্গে মেশানো হয়নি।",
                            color = AppColors.TextSecondary,
                            fontSize = 12.sp
                        )
                    }
                }

                items(state.partnerIdsWithSales, key = { "partner_summary_$it" }) { id ->
                    val firstSale = state.installmentSales.first { it.partnerId == id }
                    val name = partnerNameFor(id, firstSale.customPartnerName)
                    FirozaCard {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Text(
                                text = name,
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                                color = AppColors.TextPrimary
                            )
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text = "কোম্পানির কাছ থেকে মোট পাওনা: ${Fmt.taka(state.receivableForPartner(id))}",
                                fontSize = 13.5.sp
                            )
                            Text(
                                text = "কোম্পানি ব্যাংকে দিয়েছে: ${Fmt.taka(state.receivedForPartner(id))}",
                                fontSize = 13.5.sp
                            )
                            Text(
                                text = "কোম্পানির কাছে এখনো বাকি: ${Fmt.taka(state.outstandingForPartner(id))}",
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.5.sp
                            )
                            Text(
                                text = "আলাদা হিসাব — ডাউন পেমেন্ট পাওয়া (ক্রেতার কাছ থেকে, সঙ্গে সঙ্গে): ${Fmt.taka(state.downPaymentForPartner(id))}",
                                color = AppColors.TextSecondary,
                                fontSize = 13.sp
                            )
                        }
                    }
                }

                item {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("নাম, ফোন, মডেল বা IMEI দিয়ে খুঁজুন", fontSize = 13.5.sp) },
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
                                    modifier = Modifier.testTag("installments_scan_button")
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
                            .testTag("installments_search_input")
                    )
                }
            }

            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    InstallmentFilter.entries.forEach { f ->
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
            }

            if (state.installmentSales.isEmpty()) {
                item {
                    EmptyState(
                        title = "এখনো কোনো কিস্তি বিক্রি যোগ হয়নি",
                        subtitle = "ব্র্যান্ড শপ থেকে ফাইন্যান্স পার্টনারের মাধ্যমে কিস্তিতে মোবাইল বিক্রি হলে এখানে যোগ করুন। ডাউন পেমেন্ট সঙ্গে সঙ্গে পাবেন, বাকি টাকা পার্টনার ব্যাংকে জমা দিলে রিসিট যোগ করে হিসাব মেলাতে পারবেন।",
                        icon = Icons.Outlined.CreditCard
                    )
                }
            } else if (filteredSales.isEmpty()) {
                item {
                    EmptyState(
                        title = "কোনো বিক্রি পাওয়া যায়নি",
                        subtitle = "খোঁজের শব্দ বা স্ট্যাটাস ফিল্টার বদলে দেখুন",
                        icon = Icons.Outlined.FilterAlt
                    )
                }
            } else {
                items(filteredSales, key = { it.id }) { sale ->
                    InstallmentCard(
                        sale = sale,
                        onClick = { onOpenSale(sale.id) }
                    )
                }
            }
        }
    }
}
