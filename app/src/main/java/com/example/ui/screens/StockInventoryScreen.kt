package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.clickable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ArrowDropDown
import androidx.compose.material.icons.outlined.Clear
import androidx.compose.material.icons.outlined.CreditCard
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.FilterAlt
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.PointOfSale
import androidx.compose.material.icons.outlined.QrCodeScanner
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Sell
import androidx.compose.material.icons.outlined.Wallet
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.core.constants.brandById
import com.example.core.constants.kBrands
import com.example.core.scanner.BarcodeValidator
import com.example.core.security.AppPermission
import com.example.core.utils.Fmt
import com.example.data.model.StockItem
import com.example.data.model.StockStatus
import com.example.ui.components.BrandLogo
import com.example.ui.components.EmptyState
import com.example.ui.components.FirozaCard
import com.example.ui.components.StatCard
import com.example.ui.theme.AppColors
import com.example.ui.viewmodel.TrackerUiState

private enum class StockFilterOption(val label: String, val status: StockStatus?) {
    ALL("সব", null),
    IN_STOCK("স্টকে আছে", StockStatus.inStock),
    SOLD("বিক্রি হয়েছে", StockStatus.sold),
    DAMAGED("ক্ষতিগ্রস্ত", StockStatus.damaged),
    RETURNED("রিটার্নড", StockStatus.returned)
}

private fun stockStatusColor(status: StockStatus): Color = when (status) {
    StockStatus.inStock -> AppColors.Success
    StockStatus.sold -> AppColors.Info
    StockStatus.damaged -> AppColors.Danger
    StockStatus.returned -> AppColors.Warning
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StockInventoryScreen(
    state: TrackerUiState,
    initialBrandId: String? = null,
    initialImei: String? = null,
    scannedSearchCode: String? = null,
    onConsumeScannedSearch: () -> Unit = {},
    onScanForSearch: () -> Unit = {},
    scannedFormImei: String? = null,
    onConsumeScannedFormImei: () -> Unit = {},
    onScanForFormImei: () -> Unit = {},
    onBack: () -> Unit,
    onSaveStock: (StockItem) -> Unit,
    onDeleteStock: (String) -> Unit,
    onSellCash: (StockItem) -> Unit,
    onSellInstallment: (StockItem) -> Unit,
    onOpenBulkStockAdd: () -> Unit = {},
    onOpenMultiSale: () -> Unit = {}
) {
    val canViewPnl = state.hasPermission(AppPermission.VIEW_PROFIT_LOSS)
    val canManageStock = state.hasPermission(AppPermission.MANAGE_STOCK)
    val canDeleteStock = state.hasPermission(AppPermission.DELETE_STOCK)
    val canManageSales = state.hasPermission(AppPermission.MANAGE_SALES)

    var selectedBrandId by rememberSaveable(initialBrandId) { mutableStateOf(initialBrandId) }
    var statusFilter by rememberSaveable { mutableStateOf(StockFilterOption.ALL) }
    var searchQuery by rememberSaveable { mutableStateOf("") }

    var showDialog by rememberSaveable { mutableStateOf(!initialImei.isNullOrBlank() && canManageStock) }
    var editingStockId by rememberSaveable { mutableStateOf<String?>(null) }
    var formBrandId by rememberSaveable { mutableStateOf(initialBrandId ?: "vivo") }
    var formModel by rememberSaveable { mutableStateOf("") }
    var formVariant by rememberSaveable { mutableStateOf("") }
    var formImei by rememberSaveable { mutableStateOf(initialImei.orEmpty()) }
    var formBuyPriceText by rememberSaveable { mutableStateOf("") }
    var formLiftingId by rememberSaveable { mutableStateOf("") }
    var formStatusName by rememberSaveable { mutableStateOf(StockStatus.inStock.name) }
    var formNote by rememberSaveable { mutableStateOf("") }
    var formError by rememberSaveable { mutableStateOf<String?>(null) }

    var deleteConfirmItem by remember { mutableStateOf<StockItem?>(null) }

    LaunchedEffect(scannedSearchCode) {
        if (!scannedSearchCode.isNullOrBlank()) {
            searchQuery = scannedSearchCode
            onConsumeScannedSearch()
        }
    }

    LaunchedEffect(scannedFormImei) {
        if (!scannedFormImei.isNullOrBlank()) {
            formImei = scannedFormImei
            formError = null
            showDialog = true
            onConsumeScannedFormImei()
        }
    }

    fun openAddDialog(keepBrandAndModel: Boolean = false) {
        editingStockId = null
        if (!keepBrandAndModel) {
            formBrandId = selectedBrandId ?: "vivo"
            formModel = ""
            formVariant = ""
            formBuyPriceText = ""
            formLiftingId = ""
        }
        formImei = ""
        formStatusName = StockStatus.inStock.name
        formNote = ""
        formError = null
        showDialog = true
    }

    fun openEditDialog(item: StockItem) {
        editingStockId = item.id
        formBrandId = item.brandId
        formModel = item.model
        formVariant = item.variant
        formImei = item.imei
        formBuyPriceText = if (item.buyPrice > 0.0) Fmt.formatSimpleNumber(item.buyPrice) else ""
        formLiftingId = item.liftingId
        formStatusName = item.status.name
        formNote = item.note
        formError = null
        showDialog = true
    }

    val filteredItems = remember(state.stockItems, selectedBrandId, statusFilter, searchQuery) {
        val needle = searchQuery.trim().lowercase()
        state.stockItems.filter { item ->
            val matchesBrand = selectedBrandId == null || item.brandId == selectedBrandId
            val matchesStatus = statusFilter.status == null || item.status == statusFilter.status
            val matchesQuery = needle.isEmpty() ||
                item.model.lowercase().contains(needle) ||
                item.imei.lowercase().contains(needle) ||
                item.variant.lowercase().contains(needle) ||
                item.note.lowercase().contains(needle) ||
                brandById(item.brandId).name.lowercase().contains(needle)
            matchesBrand && matchesStatus && matchesQuery
        }
    }

    deleteConfirmItem?.let { item ->
        AlertDialog(
            onDismissRequest = { deleteConfirmItem = null },
            containerColor = AppColors.Surface,
            title = { Text("স্টক আইটেম মুছবেন?", fontWeight = FontWeight.Bold) },
            text = { Text("\"${item.model}\"${if (item.imei.isNotBlank()) " (IMEI: ${item.imei})" else ""} স্টক তালিকা থেকে মুছে যাবে।") },
            confirmButton = {
                Button(
                    onClick = {
                        deleteConfirmItem = null
                        onDeleteStock(item.id)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AppColors.Danger)
                ) { Text("মুছুন") }
            },
            dismissButton = {
                TextButton(onClick = { deleteConfirmItem = null }) { Text("না") }
            }
        )
    }

    if (showDialog) {
        BackHandler { showDialog = false }
    }

    Scaffold(
        containerColor = AppColors.Background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = AppColors.Background),
                navigationIcon = {
                    IconButton(onClick = { if (showDialog) showDialog = false else onBack() }) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = stringResource(R.string.cd_back),
                            tint = AppColors.TextPrimary
                        )
                    }
                },
                title = {
                    Column {
                        Text(
                            text = if (showDialog) {
                                if (editingStockId == null) "নতুন স্টক / IMEI যোগ" else "স্টক এডিট করুন"
                            } else {
                                "স্টক ও IMEI ইনভেন্টরি"
                            },
                            fontWeight = FontWeight.Bold,
                            fontSize = 19.sp,
                            color = AppColors.TextPrimary
                        )
                        Text(
                            text = if (showDialog) {
                                "হ্যান্ডসেটের তথ্য ও IMEI নম্বর সংরক্ষণ করুন"
                            } else {
                                "মোট ${state.stockItems.size} টি হ্যান্ডসেট রেকর্ড"
                            },
                            fontSize = 12.sp,
                            color = AppColors.TextSecondary
                        )
                    }
                }
            )
        },
        floatingActionButton = {
            if (!showDialog && canManageStock) {
                ExtendedFloatingActionButton(
                    onClick = { openAddDialog() },
                    containerColor = AppColors.Primary,
                    contentColor = Color.White,
                    icon = { Icon(Icons.Outlined.Add, contentDescription = null) },
                    text = { Text("স্টক যোগ করুন", fontWeight = FontWeight.SemiBold) },
                    modifier = Modifier.testTag("add_stock_fab")
                )
            }
        }
    ) { innerPadding ->
        if (showDialog) {
            val existing = remember(editingStockId, state.stockItems) {
                editingStockId?.let { id -> state.stockItems.firstOrNull { it.id == id } }
            }
            val brandLiftings = remember(state.liftingBatches, formBrandId) {
                state.liftingBatches.filter { it.brandId == formBrandId }
            }
            val imeiTrim = formImei.trim()
            val imeiConflict = remember(imeiTrim, editingStockId, state.stockItems, state.dailySales, state.installmentSales) {
                state.findStockImeiConflict(imeiTrim, excludeStockId = editingStockId)
            }
            var brandExpanded by remember { mutableStateOf(false) }
            var liftingExpanded by remember { mutableStateOf(false) }
            val formStatus = runCatching { StockStatus.valueOf(formStatusName) }.getOrDefault(StockStatus.inStock)

            fun trySave(addAnother: Boolean) {
                val cleanModel = formModel.trim()
                val buyPrice = formBuyPriceText.trim().toDoubleOrNull() ?: 0.0
                val imeiFormatError = com.example.data.model.ImeiConflictFinder.validateImeiFormat(imeiTrim, requireNonBlank = false)
                when {
                    cleanModel.isEmpty() -> {
                        formError = "মোবাইলের মডেল লিখুন"
                        return
                    }
                    imeiFormatError != null -> {
                        formError = imeiFormatError
                        return
                    }
                    imeiConflict != null -> {
                        formError = imeiConflict.summary
                        return
                    }
                    formBuyPriceText.isNotBlank() && buyPrice < 0.0 -> {
                        formError = "সঠিক কেনা দাম লিখুন"
                        return
                    }
                }
                val now = System.currentTimeMillis()
                val saved = StockItem(
                    id = existing?.id ?: com.example.core.utils.IdGenerator.newId("stk"),
                    brandId = formBrandId,
                    model = cleanModel,
                    variant = formVariant.trim(),
                    imei = imeiTrim,
                    buyPrice = buyPrice,
                    liftingId = formLiftingId,
                    status = formStatus,
                    soldSaleId = if (formStatus == StockStatus.sold) existing?.soldSaleId.orEmpty() else "",
                    note = formNote.trim(),
                    addedAtMillis = existing?.addedAtMillis ?: now,
                    soldAtMillis = if (formStatus == StockStatus.sold) (existing?.soldAtMillis ?: now) else null
                )
                onSaveStock(saved)
                if (addAnother) {
                    openAddDialog(keepBrandAndModel = true)
                } else {
                    showDialog = false
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                FirozaCard {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(modifier = Modifier.fillMaxWidth()) {
                            OutlinedTextField(
                                value = brandById(formBrandId).name,
                                onValueChange = {},
                                readOnly = true,
                                label = { Text("ব্র্যান্ড") },
                                trailingIcon = { Icon(Icons.Outlined.ArrowDropDown, contentDescription = null) },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            )
                            Box(
                                modifier = Modifier
                                    .matchParentSize()
                                    .clickable { brandExpanded = true }
                            )
                            DropdownMenu(
                                expanded = brandExpanded,
                                onDismissRequest = { brandExpanded = false }
                            ) {
                                kBrands.forEach { b ->
                                    DropdownMenuItem(
                                        text = { Text(b.name) },
                                        onClick = {
                                            formBrandId = b.id
                                            formLiftingId = ""
                                            brandExpanded = false
                                        }
                                    )
                                }
                            }
                        }

                        if (brandLiftings.isNotEmpty()) {
                            val selectedBatch = brandLiftings.firstOrNull { it.id == formLiftingId }
                            Box(modifier = Modifier.fillMaxWidth()) {
                                OutlinedTextField(
                                    value = selectedBatch?.title ?: "লিফটিং ব্যাচ (ঐচ্ছিক)",
                                    onValueChange = {},
                                    readOnly = true,
                                    label = { Text("লিফটিং ব্যাচ") },
                                    trailingIcon = { Icon(Icons.Outlined.ArrowDropDown, contentDescription = null) },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Box(
                                    modifier = Modifier
                                        .matchParentSize()
                                        .clickable { liftingExpanded = true }
                                )
                                DropdownMenu(
                                    expanded = liftingExpanded,
                                    onDismissRequest = { liftingExpanded = false }
                                ) {
                                    DropdownMenuItem(
                                        text = { Text("কোনো ব্যাচের সাথে যুক্ত নয়") },
                                        onClick = {
                                            formLiftingId = ""
                                            liftingExpanded = false
                                        }
                                    )
                                    brandLiftings.forEach { batch ->
                                        DropdownMenuItem(
                                            text = {
                                                Text(
                                                    if (canViewPnl) "${batch.title} • ${Fmt.taka(batch.effectiveUnitCost)}" else batch.title
                                                )
                                            },
                                            onClick = {
                                                formLiftingId = batch.id
                                                if (formModel.isBlank() && batch.modelName.isNotBlank()) {
                                                    formModel = batch.modelName
                                                }
                                                if (formBuyPriceText.isBlank() && batch.effectiveUnitCost > 0.0) {
                                                    formBuyPriceText = Fmt.formatSimpleNumber(batch.effectiveUnitCost)
                                                }
                                                liftingExpanded = false
                                            }
                                        )
                                    }
                                }
                            }
                        }

                        OutlinedTextField(
                            value = formModel,
                            onValueChange = { formModel = it; formError = null },
                            label = { Text("মোবাইলের মডেল") },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("stock_model_input")
                        )

                        OutlinedTextField(
                            value = formVariant,
                            onValueChange = { formVariant = it },
                            label = { Text("ভ্যারিয়েন্ট / রঙ (যেমন 8/128GB)") },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        )

                        OutlinedTextField(
                            value = formImei,
                            onValueChange = { formImei = it; formError = null },
                            label = { Text("IMEI নম্বর (স্ক্যান বা টাইপ)") },
                            trailingIcon = {
                                IconButton(
                                    onClick = onScanForFormImei,
                                    modifier = Modifier.testTag("stock_form_scan_imei_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.QrCodeScanner,
                                        contentDescription = stringResource(R.string.cd_scan_barcode),
                                        tint = AppColors.PrimaryDark
                                    )
                                }
                            },
                            supportingText = if (imeiTrim.isNotEmpty() && imeiTrim.all(Char::isDigit)) {
                                {
                                    when {
                                        imeiTrim.length == 15 && BarcodeValidator.isValidLuhn(imeiTrim) -> Text(
                                            "✓ সঠিক ১৫ ডিজিট IMEI (Luhn যাচাইকৃত)",
                                            color = AppColors.Success,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        imeiTrim.length == 15 -> Text(
                                            "✕ চেক ডিজিট মিলছে না (সঠিক শেষ অঙ্ক: ${BarcodeValidator.expectedLuhnCheckDigit(imeiTrim.take(14))})",
                                            color = AppColors.Danger,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        else -> Text("${imeiTrim.length}/15 ডিজিট হয়েছে", color = AppColors.TextSecondary)
                                    }
                                }
                            } else null,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("stock_imei_input")
                        )

                        if (imeiConflict != null) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = AppColors.DangerSoft,
                                modifier = Modifier.testTag("stock_imei_conflict_banner")
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.ErrorOutline,
                                        contentDescription = null,
                                        tint = AppColors.Danger,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = imeiConflict.summary,
                                        color = AppColors.Danger,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }

                        if (canViewPnl) {
                            OutlinedTextField(
                                value = formBuyPriceText,
                                onValueChange = { formBuyPriceText = it },
                                label = { Text("কেনা দাম (৳)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("stock_buy_price_input")
                            )
                        }

                        Text("অবস্থা:", fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, color = AppColors.TextSecondary)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            StockStatus.entries.forEach { st ->
                                FilterChip(
                                    selected = formStatus == st,
                                    onClick = { formStatusName = st.name },
                                    label = { Text(st.labelBn, fontSize = 12.sp) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = stockStatusColor(st).copy(alpha = 0.14f),
                                        selectedLabelColor = stockStatusColor(st)
                                    ),
                                    border = null
                                )
                            }
                        }

                        OutlinedTextField(
                            value = formNote,
                            onValueChange = { formNote = it },
                            label = { Text("নোট (ঐচ্ছিক)") },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        )

                        formError?.let { msg ->
                            Text(
                                text = msg,
                                color = AppColors.Danger,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = { showDialog = false },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("বাতিল")
                            }
                            if (existing == null) {
                                FilledTonalButton(
                                    onClick = { trySave(addAnother = true) },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("সেভ + আরেকটি", fontSize = 12.sp)
                                }
                            }
                            Button(
                                onClick = { trySave(addAnother = false) },
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = AppColors.Primary),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("stock_save_button")
                            ) {
                                Text("সংরক্ষণ")
                            }
                        }
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 92.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    StatCard(
                        title = "স্টকে আছে",
                        value = "${Fmt.qty(state.inStockCount)} পিস",
                        icon = Icons.Outlined.Inventory2,
                        color = AppColors.Success,
                        onClick = { statusFilter = StockFilterOption.IN_STOCK },
                        modifier = Modifier.weight(1f)
                    )
                    if (canViewPnl) {
                        StatCard(
                            title = "স্টকের মোট দাম",
                            value = Fmt.taka(state.inStockValue),
                            icon = Icons.Outlined.Wallet,
                            color = AppColors.Primary,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    StatCard(
                        title = "বিক্রি হয়েছে",
                        value = "${Fmt.qty(state.soldStockCount)} পিস",
                        icon = Icons.Outlined.Sell,
                        color = AppColors.Info,
                        onClick = { statusFilter = StockFilterOption.SOLD },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            if (canManageStock || canManageSales) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (canManageStock) {
                            FilledTonalButton(
                                onClick = onOpenBulkStockAdd,
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.filledTonalButtonColors(
                                    containerColor = AppColors.PrimarySoft,
                                    contentColor = AppColors.PrimaryDark
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("stock_open_bulk_add_button")
                            ) {
                                Icon(Icons.Outlined.QrCodeScanner, contentDescription = null, modifier = Modifier.size(17.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("মাল্টি-IMEI যোগ", fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                            }
                        }
                        if (canManageSales) {
                            FilledTonalButton(
                                onClick = onOpenMultiSale,
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.filledTonalButtonColors(
                                    containerColor = AppColors.SuccessSoft,
                                    contentColor = AppColors.Success
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("stock_open_multi_sale_button")
                            ) {
                                Icon(Icons.Outlined.PointOfSale, contentDescription = null, modifier = Modifier.size(17.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("একসাথে বিক্রি", fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                            }
                        }
                    }
                }
            }

            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("মডেল, IMEI, ভ্যারিয়েন্ট বা নোট দিয়ে খুঁজুন", fontSize = 13.5.sp) },
                    leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                    trailingIcon = {
                        Row {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = { searchQuery = "" }) {
                                    Icon(Icons.Outlined.Clear, contentDescription = "খোঁজ মুছুন")
                                }
                            }
                            IconButton(
                                onClick = onScanForSearch,
                                modifier = Modifier.testTag("stock_scan_search_button")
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
                        .testTag("stock_search_input")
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
                        StockFilterOption.entries.forEach { option ->
                            FilterChip(
                                selected = statusFilter == option,
                                onClick = { statusFilter = option },
                                label = { Text(option.label, fontSize = 12.sp, fontWeight = FontWeight.SemiBold) },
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

            if (state.stockItems.isEmpty()) {
                item {
                    EmptyState(
                        title = "স্টক ইনভেন্টরি খালি",
                        subtitle = "দোকানে নতুন ফোন ও IMEI আসলে \"স্টক যোগ করুন\" বোতাম থেকে সেভ করুন — বিক্রির সময় স্বয়ংক্রিয়ভাবে স্টক আপডেট হবে।",
                        icon = Icons.Outlined.Inventory2
                    )
                }
            } else if (filteredItems.isEmpty()) {
                item {
                    EmptyState(
                        title = "এই ফিল্টারে কোনো স্টক নেই",
                        subtitle = "স্ট্যাটাস, ব্র্যান্ড বা সার্চ পরিবর্তন করে দেখুন",
                        icon = Icons.Outlined.FilterAlt
                    )
                }
            } else {
                items(filteredItems, key = { it.id }) { item ->
                    val brand = brandById(item.brandId)
                    val sColor = stockStatusColor(item.status)
                    val liftingTitle = remember(item.liftingId, state.liftingBatches) {
                        item.liftingId.takeIf { it.isNotBlank() }?.let { lid ->
                            state.liftingBatches.firstOrNull { it.id == lid }?.title
                        }
                    }

                    FirozaCard(modifier = Modifier.testTag("stock_item_card_${item.id}")) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                BrandLogo(brand = brand, size = 48.dp)
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (item.variant.isNotBlank()) "${item.model} (${item.variant})" else item.model,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 15.5.sp,
                                        color = AppColors.TextPrimary
                                    )
                                    Text(
                                        text = buildString {
                                            append(brand.name)
                                            if (canViewPnl && item.buyPrice > 0.0) append(" • কেনা ${Fmt.taka(item.buyPrice)}")
                                        },
                                        fontSize = 12.5.sp,
                                        color = AppColors.TextSecondary
                                    )
                                    if (item.imei.isNotBlank()) {
                                        Text(
                                            text = "IMEI: ${item.imei}",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = AppColors.PrimaryDark
                                        )
                                    }
                                    if (!liftingTitle.isNullOrBlank()) {
                                        Text(
                                            text = "লিফটিং: $liftingTitle",
                                            fontSize = 11.5.sp,
                                            color = AppColors.TextSecondary
                                        )
                                    }
                                    if (item.note.isNotBlank()) {
                                        Text(
                                            text = item.note,
                                            fontSize = 11.5.sp,
                                            color = AppColors.TextSecondary
                                        )
                                    }
                                }
                                Surface(
                                    shape = RoundedCornerShape(99.dp),
                                    color = sColor.copy(alpha = 0.14f)
                                ) {
                                    Text(
                                        text = item.status.labelBn,
                                        color = sColor,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    if (item.status == StockStatus.inStock && canManageSales) {
                                        FilledTonalButton(
                                            onClick = { onSellCash(item) },
                                            shape = RoundedCornerShape(10.dp),
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                            colors = ButtonDefaults.filledTonalButtonColors(
                                                containerColor = AppColors.SuccessSoft,
                                                contentColor = AppColors.Success
                                            ),
                                            modifier = Modifier
                                                .height(36.dp)
                                                .testTag("stock_sell_cash_${item.id}")
                                        ) {
                                            Icon(Icons.Outlined.PointOfSale, contentDescription = null, modifier = Modifier.size(15.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("নগদ বিক্রি", fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
                                        }
                                        FilledTonalButton(
                                            onClick = { onSellInstallment(item) },
                                            shape = RoundedCornerShape(10.dp),
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                            colors = ButtonDefaults.filledTonalButtonColors(
                                                containerColor = AppColors.InfoSoft,
                                                contentColor = AppColors.Info
                                            ),
                                            modifier = Modifier
                                                .height(36.dp)
                                                .testTag("stock_sell_emi_${item.id}")
                                        ) {
                                            Icon(Icons.Outlined.CreditCard, contentDescription = null, modifier = Modifier.size(15.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("কিস্তি বিক্রি", fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
                                        }
                                    } else {
                                        Text(
                                            text = item.soldAtMillis?.let { "বিক্রি: ${Fmt.date(it)}" } ?: Fmt.date(item.addedAtMillis),
                                            fontSize = 11.5.sp,
                                            color = AppColors.TextSecondary
                                        )
                                    }
                                }
                                Row {
                                    if (canManageStock) {
                                        IconButton(
                                            onClick = { openEditDialog(item) },
                                            modifier = Modifier.size(38.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.Edit,
                                                contentDescription = "এডিট",
                                                tint = AppColors.TextSecondary,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                    if (canDeleteStock) {
                                        IconButton(
                                            onClick = { deleteConfirmItem = item },
                                            modifier = Modifier.size(38.dp)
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
    }
}
