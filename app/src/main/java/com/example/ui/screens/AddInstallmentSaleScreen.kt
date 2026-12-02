package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Clear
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import com.example.core.constants.PartnerVerification
import com.example.core.constants.brandById
import com.example.core.constants.kBrands
import com.example.core.constants.partnerById
import com.example.core.constants.partnersForBrand
import com.example.core.scanner.BarcodeValidator
import com.example.core.utils.Fmt
import com.example.data.model.InstallmentSale
import com.example.ui.theme.AppColors
import com.example.ui.viewmodel.TrackerUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddInstallmentSaleScreen(
    state: TrackerUiState,
    saleId: String? = null,
    initialBrandId: String? = null,
    initialPartnerId: String? = null,
    initialImei: String? = null,
    scannedImei: String? = null,
    onConsumeScannedImei: () -> Unit = {},
    onScanImei: () -> Unit = {},
    onBack: () -> Unit,
    onSave: (InstallmentSale, Boolean) -> Unit
) {
    val existing = remember(saleId, state.installmentSales) {
        saleId?.let { id -> state.installmentSales.firstOrNull { it.id == id } }
    }

    var brandId by remember(existing, initialBrandId) {
        mutableStateOf(existing?.brandId ?: initialBrandId ?: "xiaomi")
    }
    var brandExpanded by remember { mutableStateOf(false) }

    val availablePartners = remember(brandId) { partnersForBrand(brandId) }
    var partnerId by remember(existing, initialPartnerId) {
        mutableStateOf(existing?.partnerId ?: initialPartnerId ?: "halal_flex")
    }
    if (availablePartners.none { it.id == partnerId }) {
        partnerId = availablePartners.first().id
    }
    var partnerExpanded by remember { mutableStateOf(false) }

    var downMethod by remember(existing) {
        mutableStateOf(existing?.downPaymentMethod ?: "নগদ")
    }
    var downMethodExpanded by remember { mutableStateOf(false) }
    val downMethods = remember { listOf("নগদ", "বিকাশ", "নগদ + বিকাশ", "ব্যাংক", "কার্ড") }

    var tenure by remember(existing) { mutableIntStateOf(existing?.tenureMonths ?: 6) }
    var tenureExpanded by remember { mutableStateOf(false) }
    val tenureOptions = remember { listOf(3, 4, 6, 8, 9, 12, 18, 24, 36) }

    var saleDateMillis by remember(existing) {
        mutableLongStateOf(existing?.saleDateMillis ?: System.currentTimeMillis())
    }
    var expectedDateMillis by remember(existing) {
        mutableStateOf(existing?.expectedSettlementDateMillis)
    }
    var showSaleDatePicker by remember { mutableStateOf(false) }
    var showExpectedDatePicker by remember { mutableStateOf(false) }

    var customPartner by remember(existing) { mutableStateOf(existing?.customPartnerName.orEmpty()) }
    var customerName by remember(existing) { mutableStateOf(existing?.customerName.orEmpty()) }
    var customerPhone by remember(existing) { mutableStateOf(existing?.customerPhone.orEmpty()) }
    var model by remember(existing) { mutableStateOf(existing?.model.orEmpty()) }
    var imei by remember(existing, initialImei) { mutableStateOf(existing?.imei ?: initialImei.orEmpty()) }
    LaunchedEffect(scannedImei) {
        if (!scannedImei.isNullOrBlank()) {
            imei = scannedImei
            onConsumeScannedImei()
        }
    }
    var cashPriceText by remember(existing) {
        mutableStateOf(
            if (existing != null && existing.cashPrice > 0.0) Fmt.formatSimpleNumber(existing.cashPrice) else ""
        )
    }
    var emiPriceText by remember(existing) {
        mutableStateOf(
            if (existing != null && existing.emiPrice > 0.0) Fmt.formatSimpleNumber(existing.emiPrice) else ""
        )
    }
    var downPaymentText by remember(existing) {
        mutableStateOf(
            if (existing != null && existing.downPayment > 0.0) Fmt.formatSimpleNumber(existing.downPayment) else ""
        )
    }
    var appId by remember(existing) { mutableStateOf(existing?.partnerApplicationId.orEmpty()) }
    var note by remember(existing) { mutableStateOf(existing?.note.orEmpty()) }
    var syncTarget by remember(existing) { mutableStateOf(existing == null) }
    var error by remember { mutableStateOf<String?>(null) }

    val cash = cashPriceText.trim().toDoubleOrNull() ?: 0.0
    val emi = emiPriceText.trim().toDoubleOrNull() ?: 0.0
    val total = if (emi > 0.0) emi else cash
    val down = downPaymentText.trim().toDoubleOrNull() ?: 0.0
    val due = (total - down).coerceAtLeast(0.0)

    val partner = partnerById(partnerId)
    val showWarning = partner.verification == PartnerVerification.notFound ||
        partner.verification == PartnerVerification.notEmi

    if (showSaleDatePicker) {
        val pickerState = rememberDatePickerState(initialSelectedDateMillis = saleDateMillis)
        DatePickerDialog(
            onDismissRequest = { showSaleDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let { saleDateMillis = it }
                        showSaleDatePicker = false
                    }
                ) { Text("ঠিক আছে") }
            },
            dismissButton = {
                TextButton(onClick = { showSaleDatePicker = false }) { Text("বাতিল") }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }

    if (showExpectedDatePicker) {
        val initialMillis = expectedDateMillis ?: (saleDateMillis + 7L * 24 * 60 * 60 * 1000)
        val pickerState = rememberDatePickerState(initialSelectedDateMillis = initialMillis)
        DatePickerDialog(
            onDismissRequest = { showExpectedDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let { expectedDateMillis = it }
                        showExpectedDatePicker = false
                    }
                ) { Text("ঠিক আছে") }
            },
            dismissButton = {
                TextButton(onClick = { showExpectedDatePicker = false }) { Text("বাতিল") }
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
                        text = if (existing == null) "নতুন কিস্তি বিক্রি" else "কিস্তি বিক্রি এডিট",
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
                    label = { Text("ব্র্যান্ড শপ") },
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
                                val nextPartners = partnersForBrand(b.id)
                                if (nextPartners.none { it.id == partnerId }) {
                                    partnerId = nextPartners.first().id
                                }
                                brandExpanded = false
                            }
                        )
                    }
                }
            }

            ExposedDropdownMenuBox(
                expanded = partnerExpanded,
                onExpandedChange = { partnerExpanded = it }
            ) {
                OutlinedTextField(
                    value = partner.nameBn,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("ফাইন্যান্স পার্টনার") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = partnerExpanded) },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                )
                ExposedDropdownMenu(
                    expanded = partnerExpanded,
                    onDismissRequest = { partnerExpanded = false }
                ) {
                    availablePartners.forEach { p ->
                        DropdownMenuItem(
                            text = { Text(p.nameBn) },
                            onClick = {
                                partnerId = p.id
                                partnerExpanded = false
                            }
                        )
                    }
                }
            }

            Text(
                text = "${partner.downPaymentNote} • ${partner.tenureNote}",
                color = AppColors.TextSecondary,
                fontSize = 12.sp
            )

            if (showWarning) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = AppColors.AmberBg,
                    border = BorderStroke(1.dp, AppColors.AmberBorder)
                ) {
                    Text(
                        text = partner.feeNote,
                        fontSize = 12.sp,
                        color = AppColors.TextPrimary,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            if (partnerId == "other") {
                OutlinedTextField(
                    value = customPartner,
                    onValueChange = { customPartner = it },
                    label = { Text("পার্টনারের আসল নাম") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            OutlinedTextField(
                value = customerName,
                onValueChange = { customerName = it },
                label = { Text("ক্রেতার নাম") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("sale_customer_name_input")
            )

            OutlinedTextField(
                value = customerPhone,
                onValueChange = { customerPhone = it },
                label = { Text("ক্রেতার মোবাইল নম্বর") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = model,
                onValueChange = { model = it },
                label = { Text("মডেল") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("sale_model_input")
            )

            val imeiTrim = imei.trim()
            OutlinedTextField(
                value = imei,
                onValueChange = { imei = it },
                label = { Text("IMEI (স্ক্যান বা টাইপ করুন)") },
                trailingIcon = {
                    IconButton(
                        onClick = onScanImei,
                        modifier = Modifier.testTag("installment_scan_imei_button")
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
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = cashPriceText,
                    onValueChange = { cashPriceText = it },
                    label = { Text("নগদ দাম (৳)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("sale_cash_price_input")
                )
                OutlinedTextField(
                    value = emiPriceText,
                    onValueChange = { emiPriceText = it },
                    label = { Text("কিস্তির দাম (৳)") },
                    placeholder = { Text("সমান হলে খালি রাখুন", fontSize = 12.sp) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = downPaymentText,
                    onValueChange = { downPaymentText = it },
                    label = { Text("ডাউন পেমেন্ট (৳)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("sale_down_payment_input")
                )
                ExposedDropdownMenuBox(
                    expanded = downMethodExpanded,
                    onExpandedChange = { downMethodExpanded = it },
                    modifier = Modifier.weight(1f)
                ) {
                    OutlinedTextField(
                        value = downMethod,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("মাধ্যম") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = downMethodExpanded) },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                    )
                    ExposedDropdownMenu(
                        expanded = downMethodExpanded,
                        onDismissRequest = { downMethodExpanded = false }
                    ) {
                        downMethods.forEach { m ->
                            DropdownMenuItem(
                                text = { Text(m) },
                                onClick = {
                                    downMethod = m
                                    downMethodExpanded = false
                                }
                            )
                        }
                    }
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(AppColors.PrimarySoft)
                    .padding(14.dp)
            ) {
                val pctSuffix = if (total > 0.0) {
                    val pctText = if (down > 0.0) Fmt.percent(down / total * 100.0) else "0.0%"
                    "  •  ডাউন পেমেন্ট $pctText"
                } else {
                    ""
                }
                Text(
                    text = "ফাইন্যান্স কোম্পানির কাছ থেকে ব্যাংকে পাওনা: ${Fmt.taka(due)}$pctSuffix\n" +
                        "মনে রাখুন: ক্রেতার কাছ থেকে কিস্তি আদায় করা ফাইন্যান্স " +
                        "কোম্পানির দায়িত্ব — এই অ্যাপে ক্রেতার কিস্তি আদায় রাখা " +
                        "হয় না। এখানে শুধু দোকানের প্রাপ্তি রাখা হয়: ডাউন " +
                        "পেমেন্ট (সঙ্গে সঙ্গে) আর কোম্পানির ব্যাংক জমা।",
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.5.sp,
                    color = AppColors.TextPrimary
                )
            }

            ExposedDropdownMenuBox(
                expanded = tenureExpanded,
                onExpandedChange = { tenureExpanded = it }
            ) {
                OutlinedTextField(
                    value = "$tenure মাস",
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("ফাইন্যান্স কোম্পানির কিস্তির মেয়াদ (মাস) — শুধু চুক্তির তথ্য") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = tenureExpanded) },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                )
                ExposedDropdownMenu(
                    expanded = tenureExpanded,
                    onDismissRequest = { tenureExpanded = false }
                ) {
                    tenureOptions.forEach { m ->
                        DropdownMenuItem(
                            text = { Text("$m মাস") },
                            onClick = {
                                tenure = m
                                tenureExpanded = false
                            }
                        )
                    }
                }
            }

            OutlinedTextField(
                value = appId,
                onValueChange = { appId = it },
                label = { Text("পার্টনার অ্যাপ্লিকেশন / লোন আইডি (ঐচ্ছিক)") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { showSaleDatePicker = true }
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
                    .clickable { showExpectedDatePicker = true }
                    .padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("ব্যাংকে টাকা আসার সম্ভাব্য তারিখ", fontWeight = FontWeight.Medium, fontSize = 15.sp)
                    Text(
                        text = expectedDateMillis?.let { Fmt.date(it) }
                            ?: "বসানো হয়নি — কোনো পার্টনারই প্রকাশ্যে সময় জানায়নি; নিজের চুক্তি অনুযায়ী বসান",
                        color = AppColors.TextSecondary,
                        fontSize = 13.sp
                    )
                }
                if (expectedDateMillis != null) {
                    IconButton(onClick = { expectedDateMillis = null }) {
                        Icon(
                            imageVector = Icons.Outlined.Clear,
                            contentDescription = stringResource(R.string.cd_clear_date),
                            tint = AppColors.TextSecondary
                        )
                    }
                }
                Icon(
                    imageVector = Icons.Outlined.CalendarMonth,
                    contentDescription = stringResource(R.string.cd_pick_date),
                    tint = AppColors.TextSecondary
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

            if (existing == null) {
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
                        text = "ব্র্যান্ডের মাসিক টার্গেট অর্জনে (+১ পিস ও দাম) যোগ করুন",
                        fontSize = 13.5.sp,
                        color = AppColors.TextPrimary
                    )
                }
            }

            if (error != null) {
                Text(
                    text = error!!,
                    color = AppColors.Danger,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            Button(
                onClick = {
                    when {
                        customerName.trim().isEmpty() -> error = "ক্রেতার নাম লিখুন"
                        model.trim().isEmpty() -> error = "মোবাইলের মডেল লিখুন"
                        total <= 0.0 -> error = "মোবাইলের দাম লিখুন"
                        down < 0.0 || down > total -> error = "ডাউন পেমেন্ট মোট দামের বেশি হতে পারে না"
                        partnerId == "other" && customPartner.trim().isEmpty() -> error = "পার্টনারের আসল নাম লিখুন"
                        else -> {
                            error = null
                            onSave(
                                InstallmentSale(
                                    id = existing?.id ?: System.currentTimeMillis().toString(),
                                    brandId = brandId,
                                    partnerId = partnerId,
                                    customPartnerName = customPartner.trim(),
                                    customerName = customerName.trim(),
                                    customerPhone = customerPhone.trim(),
                                    model = model.trim(),
                                    imei = imei.trim(),
                                    saleDateMillis = saleDateMillis,
                                    cashPrice = cash,
                                    emiPrice = emi,
                                    downPayment = down,
                                    downPaymentMethod = downMethod,
                                    tenureMonths = tenure,
                                    partnerApplicationId = appId.trim(),
                                    expectedSettlementDateMillis = expectedDateMillis,
                                    receipts = existing?.receipts ?: emptyList(),
                                    note = note.trim()
                                ),
                                existing == null && syncTarget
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
                    .testTag("save_installment_sale_button")
            ) {
                Text("সংরক্ষণ করুন", fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}
