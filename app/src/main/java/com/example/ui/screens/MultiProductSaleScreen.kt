package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ArrowDropDown
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.PointOfSale
import androidx.compose.material.icons.outlined.QrCodeScanner
import androidx.compose.material.icons.outlined.Receipt
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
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
import androidx.compose.ui.text.font.FontFamily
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
import com.example.core.utils.IdGenerator
import com.example.core.utils.ReceiptGenerator
import com.example.core.utils.ValidationUtils
import com.example.data.model.DailySale
import com.example.data.model.ImeiConflictFinder
import com.example.data.model.StockItem
import com.example.ui.components.BrandLogo
import com.example.ui.components.FirozaCard
import com.example.ui.theme.AppColors
import com.example.ui.viewmodel.TrackerUiState
import kotlin.math.abs

data class MultiSaleCartLine(
    val lineId: String = IdGenerator.newId("cart"),
    val stockId: String? = null,
    val brandId: String = "vivo",
    val model: String = "",
    val imei: String = "",
    val quantityText: String = "1",
    val unitPriceText: String = "",
    val costPriceText: String = "",
    val extraCostText: String = "",
    val liftingId: String = "",
    val matchedFromStock: Boolean = false
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MultiProductSaleScreen(
    state: TrackerUiState,
    initialBrandId: String? = null,
    initialImeis: List<String> = emptyList(),
    scannedBatchImeis: List<String>? = null,
    onConsumeScannedBatchImeis: () -> Unit = {},
    onScanBatchImeis: () -> Unit = {},
    onBack: () -> Unit,
    onCheckoutBatch: (
        sales: List<DailySale>,
        syncTarget: Boolean,
        stockIdHintsBySaleId: Map<String, String>,
        onDone: (Result<List<DailySale>>) -> Unit
    ) -> Unit,
    onShowMessage: (String) -> Unit = {}
) {
    val context = LocalContext.current
    val canViewPnl = state.hasPermission(AppPermission.VIEW_PROFIT_LOSS)

    fun makeLineFromCode(rawCode: String): MultiSaleCartLine {
        val clean = rawCode.trim()
        val matched = state.findMatchingInStockItem(clean)
        return if (matched != null) {
            MultiSaleCartLine(
                stockId = matched.id,
                brandId = matched.brandId,
                model = matched.model,
                imei = matched.imei.ifBlank { clean },
                quantityText = "1",
                costPriceText = if (matched.buyPrice > 0.0) Fmt.formatSimpleNumber(matched.buyPrice) else "",
                liftingId = matched.liftingId,
                matchedFromStock = true
            )
        } else {
            MultiSaleCartLine(
                brandId = initialBrandId ?: "vivo",
                imei = clean,
                quantityText = "1"
            )
        }
    }

    val cartLines = remember {
        mutableStateListOf<MultiSaleCartLine>().apply {
            initialImeis
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .distinctBy { it.lowercase() }
                .forEach { add(makeLineFromCode(it)) }
        }
    }

    LaunchedEffect(scannedBatchImeis) {
        if (!scannedBatchImeis.isNullOrEmpty()) {
            val existingImeis = cartLines.mapNotNull { it.imei.trim().takeIf(String::isNotEmpty)?.lowercase() }.toMutableSet()
            val existingStockIds = cartLines.mapNotNull { it.stockId }.toMutableSet()
            scannedBatchImeis.forEach { raw ->
                val clean = raw.trim()
                if (clean.isNotEmpty() && existingImeis.add(clean.lowercase())) {
                    val line = makeLineFromCode(clean)
                    if (line.stockId == null || existingStockIds.add(line.stockId)) {
                        cartLines.add(line)
                    }
                }
            }
            onConsumeScannedBatchImeis()
        }
    }

    val paymentMethods = remember { listOf("নগদ", "বিকাশ", "নগদ (Nagad)", "রকেট", "কার্ড / POS", "ব্যাংক ট্রান্সফার") }
    var paymentMethod by remember { mutableStateOf("নগদ") }
    var paymentMenuOpen by remember { mutableStateOf(false) }

    var customerName by remember { mutableStateOf("") }
    var customerPhone by remember { mutableStateOf("") }
    var saleDateMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var showDatePicker by remember { mutableStateOf(false) }
    var note by remember { mutableStateOf("") }
    var syncTarget by remember { mutableStateOf(true) }
    var checkoutError by remember { mutableStateOf<String?>(null) }
    var isSaving by remember { mutableStateOf(false) }

    var showStockPickerDialog by remember { mutableStateOf(false) }
    var savedBatchForReceipt by remember { mutableStateOf<List<DailySale>?>(null) }

    val saleConflicts = remember(
        cartLines.toList(),
        state.dailySales,
        state.installmentSales,
        state.stockItems
    ) {
        ImeiConflictFinder.findSaleBatchConflicts(
            draftImeis = cartLines.map { it.imei },
            dailySales = state.dailySales,
            installmentSales = state.installmentSales,
            stockItems = state.stockItems
        )
    }

    fun validateLine(line: MultiSaleCartLine): String? {
        if (line.model.trim().isEmpty()) return "মোবাইল/পণ্যের মডেল লিখুন"
        val cleanCode = line.imei.trim()
        if (cleanCode.isNotEmpty()) {
            val isNumeric = cleanCode.all(Char::isDigit)
            if (isNumeric && cleanCode.length in setOf(8, 12, 13)) {
                if (!BarcodeValidator.isValidGs1CheckDigit(cleanCode)) {
                    return "প্রোডাক্ট বারকোড চেক ডিজিট ভুল"
                }
            } else {
                val syntaxErr = ImeiConflictFinder.validateImeiFormat(cleanCode, requireNonBlank = false)
                if (syntaxErr != null) return syntaxErr
            }
            val conflict = saleConflicts[cleanCode.lowercase()]
            if (conflict != null) return conflict
        }
        val parsedQty = line.quantityText.trim().toIntOrNull()
        if (parsedQty == null || parsedQty <= 0) return "সঠিক পরিমাণ (১+) দিন"
        if (cleanCode.isNotEmpty() && parsedQty != 1) return "নির্দিষ্ট IMEI-এর পরিমাণ ১ পিস হতে হবে"
        val price = ValidationUtils.parsePositiveDouble(line.unitPriceText)
        if (price == null) return "বিক্রয় মূল্য (৳) লিখুন"
        if (line.costPriceText.isNotBlank() && ValidationUtils.parseNonNegativeDouble(line.costPriceText) == null) {
            return "সঠিক কেনা দাম দিন"
        }
        if (line.extraCostText.isNotBlank() && ValidationUtils.parseNonNegativeDouble(line.extraCostText) == null) {
            return "সঠিক অতিরিক্ত খরচ দিন"
        }
        return null
    }

    val lineErrors = cartLines.associate { it.lineId to validateLine(it) }
    val errorCount = lineErrors.values.count { it != null }

    val totalQty = cartLines.sumOf { (it.quantityText.trim().toIntOrNull() ?: 1).coerceAtLeast(1) }
    val grandTotal = cartLines.sumOf { line ->
        val q = (line.quantityText.trim().toIntOrNull() ?: 1).coerceAtLeast(1)
        val p = ValidationUtils.parseNonNegativeDouble(line.unitPriceText) ?: 0.0
        q * p
    }
    val totalKnownCost = cartLines.sumOf { line ->
        val q = (line.quantityText.trim().toIntOrNull() ?: 1).coerceAtLeast(1)
        val c = ValidationUtils.parseNonNegativeDouble(line.costPriceText) ?: 0.0
        val e = ValidationUtils.parseNonNegativeDouble(line.extraCostText) ?: 0.0
        if (c > 0.0) (c * q) + e else 0.0
    }
    val hasCostForAny = cartLines.any { (ValidationUtils.parseNonNegativeDouble(it.costPriceText) ?: 0.0) > 0.0 }
    val grandProfitPreview = cartLines.sumOf { line ->
        val q = (line.quantityText.trim().toIntOrNull() ?: 1).coerceAtLeast(1)
        val p = ValidationUtils.parseNonNegativeDouble(line.unitPriceText) ?: 0.0
        val c = ValidationUtils.parseNonNegativeDouble(line.costPriceText) ?: 0.0
        val e = ValidationUtils.parseNonNegativeDouble(line.extraCostText) ?: 0.0
        if (c > 0.0 && p > 0.0) (q * p) - ((c * q) + e) else 0.0
    }

    if (showDatePicker) {
        val pickerState = rememberDatePickerState(initialSelectedDateMillis = saleDateMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let { saleDateMillis = it }
                        showDatePicker = false
                    }
                ) { Text("ঠিক আছে") }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("বাতিল") }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }

    if (showStockPickerDialog) {
        StockPickerDialog(
            inStockItems = state.inStockItems,
            alreadySelectedIds = cartLines.mapNotNull { it.stockId }.toSet(),
            alreadySelectedImeis = cartLines.mapNotNull { it.imei.trim().takeIf(String::isNotEmpty)?.lowercase() }.toSet(),
            canViewPnl = canViewPnl,
            onDismiss = { showStockPickerDialog = false },
            onAddSelected = { pickedItems ->
                pickedItems.forEach { stock ->
                    cartLines.add(
                        MultiSaleCartLine(
                            stockId = stock.id,
                            brandId = stock.brandId,
                            model = stock.model,
                            imei = stock.imei,
                            quantityText = "1",
                            costPriceText = if (stock.buyPrice > 0.0) Fmt.formatSimpleNumber(stock.buyPrice) else "",
                            liftingId = stock.liftingId,
                            matchedFromStock = true
                        )
                    )
                }
                checkoutError = null
                showStockPickerDialog = false
            }
        )
    }

    savedBatchForReceipt?.let { savedSales ->
        val totalSoldAmt = savedSales.sumOf { it.totalAmount }
        val totalSoldQty = savedSales.sumOf { it.quantity }
        AlertDialog(
            onDismissRequest = {
                savedBatchForReceipt = null
                onBack()
            },
            containerColor = AppColors.Surface,
            title = { Text("বিক্রি সম্পন্ন হয়েছে!", fontWeight = FontWeight.ExtraBold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("${savedSales.size} টি প্রোডাক্ট ($totalSoldQty পিস) সফলভাবে বিক্রি খাতায় সংরক্ষিত হয়েছে।")
                    Text("সর্বমোট বিল: ${Fmt.taka(totalSoldAmt)}", fontWeight = FontWeight.Bold, color = AppColors.PrimaryDark)
                    Text("চাইলে এখনই ক্রেতাকে কাস্টমাইজড রসিদ (PNG + QR) শেয়ার করতে পারেন।", fontSize = 12.5.sp, color = AppColors.TextSecondary)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        runCatching {
                            val payload = ReceiptGenerator.fromDailySaleBatch(savedSales, state.shopProfile)
                            val file = ReceiptGenerator.writeReceiptPng(context, payload, state.shopProfile)
                            ReceiptGenerator.shareReceiptPng(
                                context,
                                file,
                                "${state.shopProfile.shopName} — মাল্টি-প্রোডাক্ট রসিদ (${Fmt.taka(totalSoldAmt)})"
                            )
                        }.onFailure {
                            onShowMessage("রসিদ তৈরি করা যায়নি: ${it.message}")
                        }
                        savedBatchForReceipt = null
                        onBack()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AppColors.Primary),
                    modifier = Modifier.testTag("multi_sale_share_receipt_button")
                ) {
                    Icon(Icons.Outlined.Receipt, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("রসিদ শেয়ার")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        savedBatchForReceipt = null
                        onBack()
                    }
                ) {
                    Text("সম্পন্ন")
                }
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
                    Column {
                        Text(
                            text = "মাল্টি-প্রোডাক্ট বিক্রি",
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp,
                            color = AppColors.TextPrimary
                        )
                        Text(
                            text = "একসাথে অনেক পণ্য স্ক্যান বা বাছাই করে বিল করুন",
                            fontSize = 11.5.sp,
                            color = AppColors.TextSecondary
                        )
                    }
                }
            )
        },
        bottomBar = {
            Surface(
                color = AppColors.Surface,
                shadowElevation = 6.dp,
                modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "মোট ${cartLines.size} টি প্রোডাক্ট ($totalQty পিস)",
                                fontSize = 12.5.sp,
                                color = AppColors.TextSecondary,
                                fontWeight = FontWeight.SemiBold
                            )
                            if (canViewPnl && hasCostForAny && grandTotal > 0.0) {
                                val pos = grandProfitPreview >= 0.0
                                Text(
                                    text = "লাভ/ক্ষতি: ${if (pos) "+" else "-"}${Fmt.taka(abs(grandProfitPreview))}",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (pos) AppColors.Success else AppColors.Danger
                                )
                            }
                        }
                        Text(
                            text = Fmt.taka(grandTotal),
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 19.sp,
                            color = AppColors.PrimaryDark
                        )
                    }
                    Button(
                        onClick = {
                            checkoutError = null
                            when {
                                cartLines.isEmpty() -> {
                                    checkoutError = "কার্টে কমপক্ষে ১টি প্রোডাক্ট যোগ করুন"
                                    return@Button
                                }
                                errorCount > 0 -> {
                                    val firstErr = lineErrors.values.firstNotNullOfOrNull { it }
                                    checkoutError = firstErr ?: "তালিকায় ত্রুটি আছে — লাল চিহ্নিত পণ্য ঠিক করুন"
                                    return@Button
                                }
                                !ValidationUtils.isValidPhoneOrBlank(customerPhone) -> {
                                    checkoutError = "সঠিক ক্রেতার মোবাইল নম্বর দিন (৬-১৫ সংখ্যা)"
                                    return@Button
                                }
                            }
                            isSaving = true
                            val hints = mutableMapOf<String, String>()
                            val batchOrderTag = if (cartLines.size > 1) "[অর্ডার #${IdGenerator.newId("ord").takeLast(6).uppercase()}]" else ""
                            val combinedNote = listOfNotNull(batchOrderTag.takeIf { it.isNotBlank() }, note.trim().takeIf { it.isNotBlank() })
                                .joinToString(" ")
                            val sales = cartLines.mapIndexed { idx, line ->
                                val saleId = IdGenerator.newId("sale")
                                if (!line.stockId.isNullOrBlank()) {
                                    hints[saleId] = line.stockId
                                }
                                val qty = (line.quantityText.trim().toIntOrNull() ?: 1).coerceAtLeast(1)
                                val unitPrice = ValidationUtils.parsePositiveDouble(line.unitPriceText) ?: 0.0
                                val cost = ValidationUtils.parseNonNegativeDouble(line.costPriceText) ?: 0.0
                                val extra = ValidationUtils.parseNonNegativeDouble(line.extraCostText) ?: 0.0
                                DailySale(
                                    id = saleId,
                                    brandId = line.brandId,
                                    model = line.model.trim(),
                                    imei = line.imei.trim(),
                                    quantity = qty,
                                    unitPrice = unitPrice,
                                    totalAmount = qty * unitPrice,
                                    paymentMethod = paymentMethod,
                                    customerName = customerName.trim(),
                                    customerPhone = customerPhone.trim(),
                                    saleDateMillis = saleDateMillis + idx,
                                    note = combinedNote,
                                    costPrice = cost,
                                    extraCost = extra,
                                    liftingId = line.liftingId,
                                    syncedToTarget = syncTarget
                                )
                            }
                            onCheckoutBatch(sales, syncTarget, hints) { res ->
                                isSaving = false
                                res.onSuccess { saved ->
                                    savedBatchForReceipt = saved
                                }.onFailure { err ->
                                    checkoutError = "বিক্রি সংরক্ষণ ব্যর্থ হয়েছে: ${err.message}"
                                }
                            }
                        },
                        enabled = cartLines.isNotEmpty() && !isSaving,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (errorCount == 0) AppColors.Success else AppColors.Danger,
                            contentColor = Color.White
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("multi_sale_checkout_button")
                    ) {
                        Icon(Icons.Outlined.PointOfSale, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (errorCount > 0) "ত্রুটি ঠিক করুন ($errorCount টি)" else "বিক্রি সম্পন্ন করুন (${cartLines.size} পণ্য)",
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.5.sp
                        )
                    }
                }
            }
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
                FirozaCard {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "কার্টে পণ্য যোগ করুন",
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            color = AppColors.TextPrimary
                        )
                        Button(
                            onClick = onScanBatchImeis,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = AppColors.Primary,
                                contentColor = Color.White
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("multi_sale_scan_batch_button")
                        ) {
                            Icon(Icons.Outlined.QrCodeScanner, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("ধারাবাহিক বারকোড / IMEI স্ক্যান", fontWeight = FontWeight.Bold, fontSize = 13.5.sp)
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilledTonalButton(
                                onClick = { showStockPickerDialog = true },
                                enabled = state.inStockItems.isNotEmpty(),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.filledTonalButtonColors(
                                    containerColor = AppColors.PrimarySoft,
                                    contentColor = AppColors.PrimaryDark
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("multi_sale_pick_stock_button")
                            ) {
                                Icon(Icons.Outlined.Inventory2, contentDescription = null, modifier = Modifier.size(17.dp))
                                Spacer(modifier = Modifier.width(5.dp))
                                Text("স্টক থেকে বাছাই (${state.inStockCount})", fontWeight = FontWeight.SemiBold, fontSize = 12.5.sp)
                            }
                            OutlinedButton(
                                onClick = {
                                    cartLines.add(MultiSaleCartLine(brandId = initialBrandId ?: "vivo"))
                                    checkoutError = null
                                },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("multi_sale_add_manual_button")
                            ) {
                                Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(17.dp))
                                Spacer(modifier = Modifier.width(5.dp))
                                Text("ম্যানুয়াল পণ্য", fontWeight = FontWeight.SemiBold, fontSize = 12.5.sp)
                            }
                        }
                    }
                }
            }

            if (cartLines.isEmpty()) {
                item {
                    FirozaCard {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.PointOfSale,
                                contentDescription = null,
                                tint = AppColors.TextSecondary,
                                modifier = Modifier.size(34.dp)
                            )
                            Text("বিক্রির কার্ট খালি", fontWeight = FontWeight.Bold, color = AppColors.TextPrimary)
                            Text(
                                text = "উপরের \"ধারাবাহিক বারকোড / IMEI স্ক্যান\" বা \"স্টক থেকে বাছাই\" দিয়ে একসাথে একাধিক ফোন যোগ করুন।",
                                fontSize = 12.5.sp,
                                color = AppColors.TextSecondary
                            )
                        }
                    }
                }
            } else {
                itemsIndexed(cartLines, key = { _, line -> line.lineId }) { index, line ->
                    val err = lineErrors[line.lineId]
                    val brand = brandById(line.brandId)
                    var brandMenuOpen by remember { mutableStateOf(false) }

                    val qty = (line.quantityText.trim().toIntOrNull() ?: 1).coerceAtLeast(1)
                    val unitPrice = ValidationUtils.parseNonNegativeDouble(line.unitPriceText) ?: 0.0
                    val costPrice = ValidationUtils.parseNonNegativeDouble(line.costPriceText) ?: 0.0
                    val extraCost = ValidationUtils.parseNonNegativeDouble(line.extraCostText) ?: 0.0
                    val lineTotal = qty * unitPrice
                    val lineProfit = if (costPrice > 0.0 && unitPrice > 0.0) lineTotal - ((costPrice * qty) + extraCost) else null

                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = AppColors.Surface,
                        border = BorderStroke(
                            width = if (err != null) 1.5.dp else 1.dp,
                            color = if (err != null) AppColors.Danger else AppColors.Border
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("multi_sale_line_$index")
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                BrandLogo(brand = brand, size = 36.dp)
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Box {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .clickable { brandMenuOpen = true }
                                                    .padding(vertical = 2.dp, horizontal = 4.dp)
                                            ) {
                                                Text(
                                                    text = "#${index + 1} • ${brand.name}",
                                                    fontSize = 12.sp,
                                                    color = AppColors.PrimaryDark,
                                                    fontWeight = FontWeight.Bold
                                                )
                                                Icon(
                                                    imageVector = Icons.Outlined.ArrowDropDown,
                                                    contentDescription = "ব্র্যান্ড বদলান",
                                                    tint = AppColors.PrimaryDark,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                            DropdownMenu(
                                                expanded = brandMenuOpen,
                                                onDismissRequest = { brandMenuOpen = false }
                                            ) {
                                                kBrands.forEach { b ->
                                                    DropdownMenuItem(
                                                        text = { Text(b.name) },
                                                        onClick = {
                                                            cartLines[index] = line.copy(brandId = b.id)
                                                            brandMenuOpen = false
                                                        }
                                                    )
                                                }
                                            }
                                        }
                                        if (line.matchedFromStock) {
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Surface(
                                                shape = RoundedCornerShape(99.dp),
                                                color = AppColors.SuccessSoft
                                            ) {
                                                Text(
                                                    text = "স্টক যুক্ত",
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = AppColors.Success,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                    }
                                    if (lineTotal > 0.0) {
                                        val profitSuffix = if (canViewPnl && lineProfit != null) {
                                            " • ${if (lineProfit >= 0) "লাভ +${Fmt.taka(lineProfit)}" else "লস -${Fmt.taka(abs(lineProfit))}"}"
                                        } else ""
                                        Text(
                                            text = "মোট: ${Fmt.taka(lineTotal)}$profitSuffix",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (canViewPnl && lineProfit != null && lineProfit < 0) AppColors.Danger else AppColors.PrimaryDark
                                        )
                                    }
                                }
                                IconButton(
                                    onClick = { cartLines.removeAt(index) },
                                    modifier = Modifier
                                        .size(40.dp)
                                        .testTag("multi_sale_remove_$index")
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Delete,
                                        contentDescription = stringResource(R.string.cd_delete),
                                        tint = AppColors.Danger
                                    )
                                }
                            }

                            OutlinedTextField(
                                value = line.model,
                                onValueChange = { v -> cartLines[index] = line.copy(model = v) },
                                label = { Text("মোবাইল / পণ্যের মডেল *") },
                                singleLine = true,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("multi_sale_model_$index")
                            )

                            OutlinedTextField(
                                value = line.imei,
                                onValueChange = { v ->
                                    val trimmed = v.trim()
                                    val matched = if (trimmed.length == 15) state.findMatchingInStockItem(trimmed) else null
                                    cartLines[index] = if (matched != null && line.stockId == null) {
                                        line.copy(
                                            imei = v,
                                            stockId = matched.id,
                                            brandId = matched.brandId,
                                            model = line.model.ifBlank { matched.model },
                                            quantityText = "1",
                                            costPriceText = line.costPriceText.ifBlank {
                                                if (matched.buyPrice > 0.0) Fmt.formatSimpleNumber(matched.buyPrice) else ""
                                            },
                                            liftingId = line.liftingId.ifBlank { matched.liftingId },
                                            matchedFromStock = true
                                        )
                                    } else {
                                        line.copy(
                                            imei = v,
                                            quantityText = if (trimmed.isNotEmpty()) "1" else line.quantityText
                                        )
                                    }
                                },
                                label = { Text("IMEI / বারকোড (ঐচ্ছিক)") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("multi_sale_imei_$index")
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedTextField(
                                    value = if (line.imei.trim().isNotEmpty()) "1" else line.quantityText,
                                    onValueChange = { v ->
                                        if (line.imei.trim().isEmpty()) {
                                            cartLines[index] = line.copy(quantityText = v)
                                        }
                                    },
                                    enabled = line.imei.trim().isEmpty(),
                                    label = { Text("পিস") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true,
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.weight(0.6f)
                                )
                                OutlinedTextField(
                                    value = line.unitPriceText,
                                    onValueChange = { v -> cartLines[index] = line.copy(unitPriceText = v) },
                                    label = { Text("বিক্রি দাম *") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true,
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .weight(1.1f)
                                        .testTag("multi_sale_price_$index")
                                )
                                if (canViewPnl) {
                                    OutlinedTextField(
                                        value = line.costPriceText,
                                        onValueChange = { v -> cartLines[index] = line.copy(costPriceText = v) },
                                        label = { Text("কেনা দাম") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        singleLine = true,
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }

                            if (err != null) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(AppColors.DangerSoft)
                                        .padding(horizontal = 10.dp, vertical = 6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.ErrorOutline,
                                        contentDescription = null,
                                        tint = AppColors.Danger,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = err,
                                        color = AppColors.Danger,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item {
                FirozaCard {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "বিল, ক্রেতা ও পেমেন্ট তথ্য",
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            color = AppColors.TextPrimary
                        )

                        Box(modifier = Modifier.fillMaxWidth()) {
                            OutlinedTextField(
                                value = paymentMethod,
                                onValueChange = {},
                                readOnly = true,
                                label = { Text("পেমেন্ট মাধ্যম") },
                                trailingIcon = { Icon(Icons.Outlined.ArrowDropDown, contentDescription = null) },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            )
                            Box(
                                modifier = Modifier
                                    .matchParentSize()
                                    .clickable { paymentMenuOpen = true }
                            )
                            DropdownMenu(
                                expanded = paymentMenuOpen,
                                onDismissRequest = { paymentMenuOpen = false }
                            ) {
                                paymentMethods.forEach { method ->
                                    DropdownMenuItem(
                                        text = { Text(method) },
                                        onClick = {
                                            paymentMethod = method
                                            paymentMenuOpen = false
                                        }
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedTextField(
                                value = customerName,
                                onValueChange = { customerName = it },
                                label = { Text("ক্রেতার নাম (ঐচ্ছিক)") },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = customerPhone,
                                onValueChange = { customerPhone = it; checkoutError = null },
                                label = { Text("মোবাইল (ঐচ্ছিক)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f)
                            )
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { showDatePicker = true }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("বিক্রির তারিখ", fontWeight = FontWeight.Medium, fontSize = 14.sp)
                                Text(Fmt.date(saleDateMillis), color = AppColors.TextSecondary, fontSize = 12.5.sp)
                            }
                            Icon(
                                imageVector = Icons.Outlined.CalendarMonth,
                                contentDescription = stringResource(R.string.cd_pick_date),
                                tint = AppColors.TextSecondary
                            )
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { syncTarget = !syncTarget },
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = syncTarget,
                                onCheckedChange = { syncTarget = it },
                                colors = CheckboxDefaults.colors(checkedColor = AppColors.Primary)
                            )
                            Text(
                                text = "সব পণ্যের ব্র্যান্ড টার্গেটের অর্জনে স্বয়ংক্রিয়ভাবে যোগ করুন",
                                fontSize = 13.5.sp,
                                color = AppColors.TextPrimary
                            )
                        }

                        OutlinedTextField(
                            value = note,
                            onValueChange = { note = it },
                            label = { Text("নোট (ঐচ্ছিক)") },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        )

                        checkoutError?.let { msg ->
                            Text(
                                text = msg,
                                color = AppColors.Danger,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StockPickerDialog(
    inStockItems: List<StockItem>,
    alreadySelectedIds: Set<String>,
    alreadySelectedImeis: Set<String>,
    canViewPnl: Boolean = true,
    onDismiss: () -> Unit,
    onAddSelected: (List<StockItem>) -> Unit
) {
    var query by remember { mutableStateOf("") }
    val selectedIds = remember { mutableStateListOf<String>() }

    val available = remember(inStockItems, alreadySelectedIds, alreadySelectedImeis, query) {
        val needle = query.trim().lowercase()
        inStockItems.filter { item ->
            val notAdded = item.id !in alreadySelectedIds &&
                (item.imei.isBlank() || item.imei.trim().lowercase() !in alreadySelectedImeis)
            val matches = needle.isEmpty() ||
                item.model.lowercase().contains(needle) ||
                item.imei.lowercase().contains(needle) ||
                brandById(item.brandId).name.lowercase().contains(needle)
            notAdded && matches
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = AppColors.Surface,
        title = { Text("স্টক থেকে একাধিক ফোন বাছাই", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("মডেল, ব্র্যান্ড বা IMEI খুঁজুন", fontSize = 13.sp) },
                    leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                HorizontalDivider(color = AppColors.Border)
                if (available.isEmpty()) {
                    Text(
                        text = "বাছাই করার মতো কোনো স্টক আইটেম পাওয়া যায়নি",
                        fontSize = 13.sp,
                        color = AppColors.TextSecondary,
                        modifier = Modifier.padding(vertical = 12.dp)
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 300.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(available, key = { it.id }) { item ->
                            val isChecked = item.id in selectedIds
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (isChecked) AppColors.PrimarySoft else AppColors.Background,
                                border = BorderStroke(1.dp, if (isChecked) AppColors.Primary else AppColors.Border),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        if (isChecked) selectedIds.remove(item.id) else selectedIds.add(item.id)
                                    }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Checkbox(
                                        checked = isChecked,
                                        onCheckedChange = { checked ->
                                            if (checked) selectedIds.add(item.id) else selectedIds.remove(item.id)
                                        },
                                        colors = CheckboxDefaults.colors(checkedColor = AppColors.Primary)
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "${brandById(item.brandId).name} ${item.model}",
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 13.5.sp
                                        )
                                        if (item.imei.isNotBlank()) {
                                            Text(
                                                text = "IMEI: ${item.imei}",
                                                fontSize = 11.5.sp,
                                                fontFamily = FontFamily.Monospace,
                                                color = AppColors.PrimaryDark
                                            )
                                        }
                                        if (canViewPnl && item.buyPrice > 0.0) {
                                            Text(
                                                text = "কেনা: ${Fmt.taka(item.buyPrice)}",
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
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val chosen = available.filter { it.id in selectedIds }
                    onAddSelected(chosen)
                },
                enabled = selectedIds.isNotEmpty(),
                colors = ButtonDefaults.buttonColors(containerColor = AppColors.Primary),
                modifier = Modifier.testTag("stock_picker_confirm_button")
            ) {
                Text("কার্টে যোগ (${selectedIds.size})")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("বাতিল") }
        }
    )
}
