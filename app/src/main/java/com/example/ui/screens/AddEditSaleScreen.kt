package com.example.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.QrCodeScanner
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MenuAnchorType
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
import com.example.core.constants.brandById
import com.example.core.constants.kBrands
import com.example.core.scanner.BarcodeValidator
import com.example.core.security.AppPermission
import com.example.core.utils.Fmt
import com.example.data.model.DailySale
import com.example.ui.components.FirozaCard
import com.example.ui.theme.AppColors
import com.example.ui.viewmodel.TrackerUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddEditSaleScreen(
    state: TrackerUiState,
    saleId: String? = null,
    initialBrandId: String? = null,
    initialImei: String? = null,
    initialLiftingId: String? = null,
    initialModel: String? = null,
    initialCostPrice: Double? = null,
    initialStockId: String? = null,
    scannedImei: String? = null,
    onConsumeScannedImei: () -> Unit = {},
    onScanImei: () -> Unit = {},
    onBack: () -> Unit,
    onSave: (sale: DailySale, syncTarget: Boolean, stockIdHint: String?) -> Unit
) {
    val canViewPnl = state.hasPermission(AppPermission.VIEW_PROFIT_LOSS)
    val existing = remember(saleId, state.dailySales) {
        saleId?.let { id -> state.dailySales.firstOrNull { it.id == id } }
    }
    val initialLifting = remember(initialLiftingId, state.liftingBatches) {
        initialLiftingId?.let { id -> state.liftingBatches.firstOrNull { it.id == id } }
    }

    var brandId by remember(existing, initialBrandId, initialLifting) {
        mutableStateOf(existing?.brandId ?: initialLifting?.brandId ?: initialBrandId ?: "vivo")
    }
    var brandExpanded by remember { mutableStateOf(false) }

    var liftingId by remember(existing, initialLiftingId) {
        mutableStateOf(existing?.liftingId ?: initialLiftingId.orEmpty())
    }
    var liftingExpanded by remember { mutableStateOf(false) }
    val brandLiftings = remember(state.liftingBatches, brandId) {
        state.liftingBatches.filter { it.brandId == brandId }
    }

    var model by remember(existing, initialModel, initialLifting) {
        mutableStateOf(existing?.model ?: initialModel ?: initialLifting?.modelName.orEmpty())
    }
    var imei by remember(existing, initialImei) { mutableStateOf(existing?.imei ?: initialImei.orEmpty()) }
    LaunchedEffect(scannedImei) {
        if (!scannedImei.isNullOrBlank()) {
            imei = scannedImei
            onConsumeScannedImei()
        }
    }
    var quantityText by remember(existing) {
        mutableStateOf((existing?.quantity ?: 1).toString())
    }
    var unitPriceText by remember(existing) {
        mutableStateOf(
            if (existing != null && existing.unitPrice > 0.0) Fmt.formatSimpleNumber(existing.unitPrice) else ""
        )
    }
    var costPriceText by remember(existing, initialCostPrice, initialLifting) {
        val defaultCost = existing?.costPrice?.takeIf { it > 0.0 }
            ?: initialCostPrice?.takeIf { it > 0.0 }
            ?: initialLifting?.effectiveUnitCost?.takeIf { it > 0.0 }
        mutableStateOf(if (defaultCost != null) Fmt.formatSimpleNumber(defaultCost) else "")
    }
    var extraCostText by remember(existing) {
        mutableStateOf(
            if (existing != null && existing.extraCost > 0.0) Fmt.formatSimpleNumber(existing.extraCost) else ""
        )
    }

    var paymentMethod by remember(existing) {
        mutableStateOf(existing?.paymentMethod ?: "নগদ")
    }
    var paymentExpanded by remember { mutableStateOf(false) }
    val paymentMethods = remember { listOf("নগদ", "বিকাশ", "নগদ (Nagad)", "রকেট", "কার্ড / POS", "ব্যাংক ট্রান্সফার") }

    var customerName by remember(existing) { mutableStateOf(existing?.customerName.orEmpty()) }
    var customerPhone by remember(existing) { mutableStateOf(existing?.customerPhone.orEmpty()) }
    var saleDateMillis by remember(existing) {
        mutableLongStateOf(existing?.saleDateMillis ?: System.currentTimeMillis())
    }
    var showDatePicker by remember { mutableStateOf(false) }
    var note by remember(existing) { mutableStateOf(existing?.note.orEmpty()) }
    var syncTarget by remember(existing) { mutableStateOf(existing?.syncedToTarget ?: true) }
    var error by remember { mutableStateOf<String?>(null) }

    val qty = (quantityText.trim().toIntOrNull() ?: 1).coerceAtLeast(1)
    val unitPrice = unitPriceText.trim().toDoubleOrNull() ?: 0.0
    val calculatedTotal = qty * unitPrice
    val costPrice = costPriceText.trim().toDoubleOrNull() ?: 0.0
    val extraCost = extraCostText.trim().toDoubleOrNull() ?: 0.0
    val selectedLifting = remember(liftingId, state.liftingBatches) {
        state.liftingBatches.firstOrNull { it.id == liftingId }
    }
    val effectiveUnitCost = if (costPrice > 0.0) costPrice else (selectedLifting?.effectiveUnitCost ?: 0.0)
    val totalCostPreview = if (effectiveUnitCost > 0.0) (effectiveUnitCost * qty) + extraCost else 0.0
    val profitPreview = if (effectiveUnitCost > 0.0) calculatedTotal - totalCostPreview else 0.0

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
                        text = if (existing == null) "নতুন বিক্রি যোগ" else "বিক্রি এডিট",
                        fontWeight = FontWeight.Bold,
                        fontSize = 19.sp,
                        color = AppColors.TextPrimary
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
            ExposedDropdownMenuBox(
                expanded = brandExpanded,
                onExpandedChange = { brandExpanded = it }
            ) {
                OutlinedTextField(
                    value = brandById(brandId).name,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("ব্র্যান্ড") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = brandExpanded) },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                )
                ExposedDropdownMenu(
                    expanded = brandExpanded,
                    onDismissRequest = { brandExpanded = false }
                ) {
                    kBrands.forEach { b ->
                        DropdownMenuItem(
                            text = { Text(b.name) },
                            onClick = {
                                brandId = b.id
                                brandExpanded = false
                            }
                        )
                    }
                }
            }

            OutlinedTextField(
                value = model,
                onValueChange = { model = it },
                label = { Text("মোবাইলের মডেল") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("daily_sale_model_input")
            )

            val imeiTrim = imei.trim()
            val imeiConflict = remember(imeiTrim, existing?.id, state.dailySales, state.installmentSales, state.stockItems) {
                state.findSaleImeiConflict(imeiTrim, excludeSaleId = existing?.id)
            }
            OutlinedTextField(
                value = imei,
                onValueChange = { imei = it; error = null },
                label = { Text("IMEI নম্বর (স্ক্যান বা টাইপ করুন)") },
                trailingIcon = {
                    IconButton(
                        onClick = onScanImei,
                        modifier = Modifier.testTag("daily_sale_scan_imei_button")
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
                                "✕ IMEI চেক ডিজিট সঠিক নয় (সঠিক শেষ অঙ্ক: ${BarcodeValidator.expectedLuhnCheckDigit(imeiTrim.take(14))})",
                                color = AppColors.Danger,
                                fontWeight = FontWeight.SemiBold
                            )
                            imeiTrim.length < 15 -> Text(
                                "${imeiTrim.length}/15 ডিজিট হয়েছে",
                                color = AppColors.TextSecondary
                            )
                            else -> Text(
                                "IMEI সাধারণত ১৫ ডিজিটের হয় (${imeiTrim.length} ডিজিট)",
                                color = AppColors.Warning
                            )
                        }
                    }
                } else {
                    null
                },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("daily_sale_imei_input")
            )
            if (imeiConflict != null) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = AppColors.DangerSoft,
                    modifier = Modifier.testTag("daily_sale_imei_conflict_banner")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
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
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 12.5.sp
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = quantityText,
                    onValueChange = { quantityText = it },
                    label = { Text("সংখ্যা (পিস)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(0.9f)
                )
                OutlinedTextField(
                    value = unitPriceText,
                    onValueChange = { unitPriceText = it },
                    label = { Text("প্রতি পিস দাম (৳)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1.3f)
                        .testTag("daily_sale_price_input")
                )
            }

            FirozaCard(containerColor = AppColors.PrimarySoft) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "মোট বিক্রয় মূল্য",
                        fontWeight = FontWeight.SemiBold,
                        color = AppColors.PrimaryDark
                    )
                    Text(
                        text = Fmt.taka(calculatedTotal),
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 18.sp,
                        color = AppColors.PrimaryDark
                    )
                }
            }

            if (brandLiftings.isNotEmpty()) {
                ExposedDropdownMenuBox(
                    expanded = liftingExpanded,
                    onExpandedChange = { liftingExpanded = it }
                ) {
                    OutlinedTextField(
                        value = selectedLifting?.let {
                            if (canViewPnl) "${it.title} (${Fmt.taka(it.effectiveUnitCost)}/পিস)" else it.title
                        } ?: "কোনো লিফটিং ব্যাচের সাথে যুক্ত নয়",
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("লিফটিং ব্যাচ (ঐচ্ছিক — স্টক লিংক)") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = liftingExpanded) },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                    )
                    ExposedDropdownMenu(
                        expanded = liftingExpanded,
                        onDismissRequest = { liftingExpanded = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("কোনো লিফটিং-এর সাথে যুক্ত নয়") },
                            onClick = {
                                liftingId = ""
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
                                    liftingId = batch.id
                                    if (costPriceText.isBlank() && batch.effectiveUnitCost > 0.0) {
                                        costPriceText = Fmt.formatSimpleNumber(batch.effectiveUnitCost)
                                    }
                                    if (model.isBlank() && batch.modelName.isNotBlank()) {
                                        model = batch.modelName
                                    }
                                    liftingExpanded = false
                                }
                            )
                        }
                    }
                }
            }

            if (canViewPnl) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedTextField(
                        value = costPriceText,
                        onValueChange = { costPriceText = it },
                        label = { Text("প্রতি পিস কেনা দাম (৳)") },
                        placeholder = { Text("লাভ-ক্ষতির জন্য", fontSize = 12.sp) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1.2f)
                            .testTag("daily_sale_cost_input")
                    )
                    OutlinedTextField(
                        value = extraCostText,
                        onValueChange = { extraCostText = it },
                        label = { Text("অতিরিক্ত খরচ (৳)") },
                        placeholder = { Text("গিফট/ডিসকাউন্ট", fontSize = 11.5.sp) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f)
                    )
                }

                if (effectiveUnitCost > 0.0 && calculatedTotal > 0.0) {
                    val isProfit = profitPreview >= 0.0
                    val cardBg = if (isProfit) AppColors.SuccessSoft else AppColors.DangerSoft
                    val cardFg = if (isProfit) AppColors.Success else AppColors.Danger
                    val marginPct = if (totalCostPreview > 0.0) (profitPreview / totalCostPreview * 100.0) else 0.0
                    FirozaCard(containerColor = cardBg) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (isProfit) "আনুমানিক লাভ (Profit)" else "সতর্কতা — এই বিক্রিতে লস!",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.5.sp,
                                    color = cardFg
                                )
                                Text(
                                    text = "মোট খরচ: ${Fmt.taka(totalCostPreview)} • মার্জিন ${Fmt.percent(marginPct)}",
                                    fontSize = 12.sp,
                                    color = AppColors.TextSecondary
                                )
                            }
                            Text(
                                text = "${if (isProfit) "+" else "-"}${Fmt.taka(kotlin.math.abs(profitPreview))}",
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 17.sp,
                                color = cardFg
                            )
                        }
                    }
                }
            }

            ExposedDropdownMenuBox(
                expanded = paymentExpanded,
                onExpandedChange = { paymentExpanded = it }
            ) {
                OutlinedTextField(
                    value = paymentMethod,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("পেমেন্ট মাধ্যম") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = paymentExpanded) },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                )
                ExposedDropdownMenu(
                    expanded = paymentExpanded,
                    onDismissRequest = { paymentExpanded = false }
                ) {
                    paymentMethods.forEach { method ->
                        DropdownMenuItem(
                            text = { Text(method) },
                            onClick = {
                                paymentMethod = method
                                paymentExpanded = false
                            }
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = customerName,
                    onValueChange = { customerName = it },
                    label = { Text("ক্রেতার নাম (ঐচ্ছিক)") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = customerPhone,
                    onValueChange = { customerPhone = it },
                    label = { Text("মোবাইল (ঐচ্ছিক)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f)
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { showDatePicker = true }
                    .padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("বিক্রির তারিখ", fontWeight = FontWeight.Medium, fontSize = 15.sp)
                    Text(Fmt.date(saleDateMillis), color = AppColors.TextSecondary, fontSize = 13.sp)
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
                    text = "স্বয়ংক্রিয়ভাবে ব্র্যান্ড টার্গেটের অর্জনে যোগ করুন",
                    fontSize = 14.sp,
                    color = AppColors.TextPrimary
                )
            }

            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                label = { Text("নোট (ঐচ্ছিক)") },
                minLines = 2,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )

            if (error != null) {
                Text(
                    text = error!!,
                    color = AppColors.Danger,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp
                )
            }

            Spacer(modifier = Modifier.height(4.dp))

            Button(
                onClick = {
                    val parsedQty = quantityText.trim().toIntOrNull() ?: 0
                    val imeiFormatError = com.example.data.model.ImeiConflictFinder.validateImeiFormat(imeiTrim, requireNonBlank = false)
                    when {
                        model.trim().isEmpty() -> error = "মোবাইলের মডেল লিখুন"
                        parsedQty <= 0 -> error = "সঠিক সংখ্যা লিখুন"
                        unitPrice <= 0.0 -> error = "বিক্রয় মূল্য লিখুন"
                        imeiFormatError != null -> error = imeiFormatError
                        !com.example.core.utils.ValidationUtils.isValidPhoneOrBlank(customerPhone) ->
                            error = "সঠিক ক্রেতার মোবাইল নম্বর দিন (৬-১৫ সংখ্যা)"
                        imeiConflict != null -> error = imeiConflict.summary
                        else -> {
                            error = null
                            onSave(
                                DailySale(
                                    id = existing?.id ?: com.example.core.utils.IdGenerator.newId("sale"),
                                    brandId = brandId,
                                    model = model.trim(),
                                    imei = imeiTrim,
                                    quantity = parsedQty,
                                    unitPrice = unitPrice,
                                    totalAmount = parsedQty * unitPrice,
                                    paymentMethod = paymentMethod,
                                    customerName = customerName.trim(),
                                    customerPhone = customerPhone.trim(),
                                    saleDateMillis = saleDateMillis,
                                    note = note.trim(),
                                    costPrice = effectiveUnitCost,
                                    extraCost = extraCost,
                                    liftingId = liftingId,
                                    syncedToTarget = syncTarget
                                ),
                                syncTarget,
                                initialStockId
                            )
                            onBack()
                        }
                    }
                },
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = AppColors.Primary,
                    contentColor = Color.White
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("save_daily_sale_button")
            ) {
                Text("সংরক্ষণ করুন", fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
            }
        }
    }
}
