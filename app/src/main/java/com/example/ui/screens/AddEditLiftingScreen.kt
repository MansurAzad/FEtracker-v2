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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import com.example.core.utils.Fmt
import com.example.core.utils.IdGenerator
import com.example.core.utils.ValidationUtils
import com.example.data.model.LiftingBatch
import com.example.data.model.LiftingStatus
import com.example.ui.components.FirozaCard
import com.example.ui.theme.AppColors
import com.example.ui.viewmodel.TrackerUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddEditLiftingScreen(
    state: TrackerUiState,
    liftingId: String? = null,
    initialBrandId: String? = null,
    onBack: () -> Unit,
    onSave: (LiftingBatch) -> Unit
) {
    val existing = remember(liftingId, state.liftingBatches) {
        liftingId?.let { id -> state.liftingBatches.firstOrNull { it.id == id } }
    }

    var brandId by remember(existing, initialBrandId) {
        mutableStateOf(existing?.brandId ?: initialBrandId ?: "vivo")
    }
    var brandExpanded by remember { mutableStateOf(false) }

    var actionId by remember(existing) { mutableStateOf(existing?.actionId.orEmpty()) }
    var actionExpanded by remember { mutableStateOf(false) }
    val brandActions = remember(state.offerActions, brandId) {
        state.offerActions.filter { it.brandId == brandId }
    }

    var title by remember(existing) { mutableStateOf(existing?.title.orEmpty()) }
    var modelName by remember(existing) { mutableStateOf(existing?.modelName.orEmpty()) }
    var supplierName by remember(existing) { mutableStateOf(existing?.supplierName.orEmpty()) }
    var liftingDateMillis by remember(existing) {
        mutableLongStateOf(existing?.liftingDateMillis ?: System.currentTimeMillis())
    }
    var showDatePicker by remember { mutableStateOf(false) }

    var liftedQtyText by remember(existing) {
        mutableStateOf((existing?.liftedQty ?: 1).toString())
    }
    var unitBuyText by remember(existing) {
        mutableStateOf(existing?.unitBuyPrice?.takeIf { it > 0.0 }?.let { Fmt.formatSimpleNumber(it) }.orEmpty())
    }
    var totalBuyText by remember(existing) {
        mutableStateOf(existing?.totalBuyCost?.takeIf { it > 0.0 }?.let { Fmt.formatSimpleNumber(it) }.orEmpty())
    }
    var extraExpenseText by remember(existing) {
        mutableStateOf(existing?.extraExpense?.takeIf { it > 0.0 }?.let { Fmt.formatSimpleNumber(it) }.orEmpty())
    }
    var instantRebateText by remember(existing) {
        mutableStateOf(existing?.instantRebate?.takeIf { it > 0.0 }?.let { Fmt.formatSimpleNumber(it) }.orEmpty())
    }
    var priceDropLossText by remember(existing) {
        mutableStateOf(existing?.priceDropLoss?.takeIf { it > 0.0 }?.let { Fmt.formatSimpleNumber(it) }.orEmpty())
    }
    var soldQtyOverrideText by remember(existing) {
        mutableStateOf(existing?.soldQtyOverride?.takeIf { it > 0 }?.toString().orEmpty())
    }
    var directSalesRevenueText by remember(existing) {
        mutableStateOf(existing?.directSalesRevenue?.takeIf { it > 0.0 }?.let { Fmt.formatSimpleNumber(it) }.orEmpty())
    }
    var claimedBonusText by remember(existing) {
        mutableStateOf(existing?.claimedBonus?.takeIf { it > 0.0 }?.let { Fmt.formatSimpleNumber(it) }.orEmpty())
    }
    var status by remember(existing) { mutableStateOf(existing?.status ?: LiftingStatus.active) }
    var statusExpanded by remember { mutableStateOf(false) }
    var note by remember(existing) { mutableStateOf(existing?.note.orEmpty()) }
    var error by remember { mutableStateOf<String?>(null) }

    val qty = (liftedQtyText.trim().toIntOrNull() ?: 1).coerceAtLeast(1)
    val unitBuy = unitBuyText.trim().toDoubleOrNull() ?: 0.0
    val totalBuy = totalBuyText.trim().toDoubleOrNull() ?: 0.0
    val extraExp = extraExpenseText.trim().toDoubleOrNull() ?: 0.0
    val rebate = instantRebateText.trim().toDoubleOrNull() ?: 0.0
    val priceDrop = priceDropLossText.trim().toDoubleOrNull() ?: 0.0
    val soldOverride = (soldQtyOverrideText.trim().toIntOrNull() ?: 0).coerceAtLeast(0)
    val directRev = directSalesRevenueText.trim().toDoubleOrNull() ?: 0.0
    val claimedBonus = claimedBonusText.trim().toDoubleOrNull() ?: 0.0

    val previewBatch = LiftingBatch(
        id = existing?.id ?: "",
        brandId = brandId,
        title = title,
        liftedQty = qty,
        unitBuyPrice = unitBuy,
        totalBuyCost = totalBuy,
        extraExpense = extraExp,
        instantRebate = rebate,
        priceDropLoss = priceDrop,
        soldQtyOverride = soldOverride,
        directSalesRevenue = directRev,
        claimedBonus = claimedBonus,
        status = status
    )

    val linkedSalesCount = remember(existing, state.saleItemPnLs) {
        if (existing == null) 0 else state.saleItemPnLs.count { it.liftingId == existing.id }
    }

    if (showDatePicker) {
        val pickerState = rememberDatePickerState(initialSelectedDateMillis = liftingDateMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let { liftingDateMillis = it }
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
                        text = if (existing == null) "নতুন লিফটিং ব্যাচ" else "লিফটিং ব্যাচ এডিট",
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
                                if (brandActions.none { it.id == actionId }) actionId = ""
                                brandExpanded = false
                            }
                        )
                    }
                }
            }

            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("লিফটিং শিরোনাম / চালান নাম") },
                placeholder = { Text("যেমন: Vivo Y28 লট #১ বা এপ্রিল প্রথম লিফটিং") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("lifting_title_input")
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = modelName,
                    onValueChange = { modelName = it },
                    label = { Text("মডেল (ঐচ্ছিক)") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = supplierName,
                    onValueChange = { supplierName = it },
                    label = { Text("ডিলার / সাপ্লায়ার") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f)
                )
            }

            OutlinedTextField(
                value = Fmt.date(liftingDateMillis),
                onValueChange = {},
                readOnly = true,
                label = { Text("লিফটিং তারিখ") },
                trailingIcon = {
                    IconButton(onClick = { showDatePicker = true }) {
                        Icon(Icons.Outlined.CalendarMonth, contentDescription = "তারিখ নির্বাচন")
                    }
                },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { showDatePicker = true }
            )

            if (brandActions.isNotEmpty()) {
                val selectedAction = brandActions.firstOrNull { it.id == actionId }
                ExposedDropdownMenuBox(
                    expanded = actionExpanded,
                    onExpandedChange = { actionExpanded = it }
                ) {
                    OutlinedTextField(
                        value = selectedAction?.title ?: "কোনো অফার/অ্যাকশন লিংক নেই",
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("সংশ্লিষ্ট অফার / অ্যাকশন (ঐচ্ছিক)") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = actionExpanded) },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                    )
                    ExposedDropdownMenu(
                        expanded = actionExpanded,
                        onDismissRequest = { actionExpanded = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("কোনো অ্যাকশন লিংক নেই") },
                            onClick = {
                                actionId = ""
                                actionExpanded = false
                            }
                        )
                        brandActions.forEach { act ->
                            DropdownMenuItem(
                                text = { Text("${act.title} (${act.periodLabel.ifBlank { act.category.labelBn }})") },
                                onClick = {
                                    actionId = act.id
                                    actionExpanded = false
                                }
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = liftedQtyText,
                    onValueChange = { liftedQtyText = it },
                    label = { Text("লিফটিং পরিমাণ (পিস)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("lifting_qty_input")
                )
                OutlinedTextField(
                    value = unitBuyText,
                    onValueChange = { unitBuyText = it },
                    label = { Text("পিস-প্রতি কেনা দাম (৳)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("lifting_unit_buy_input")
                )
            }

            OutlinedTextField(
                value = totalBuyText,
                onValueChange = { totalBuyText = it },
                label = { Text("মোট কেনা বিল (৳) — ফাঁকা রাখলে পিস × দাম হিসাব হবে") },
                placeholder = { Text(Fmt.formatSimpleNumber(qty * unitBuy)) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = extraExpenseText,
                    onValueChange = { extraExpenseText = it },
                    label = { Text("পরিবহন / অন্যান্য খরচ (৳)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = instantRebateText,
                    onValueChange = { instantRebateText = it },
                    label = { Text("তাৎক্ষণিক ডিসকাউন্ট/রিবেট (৳)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = priceDropLossText,
                    onValueChange = { priceDropLossText = it },
                    label = { Text("দাম কমা / ড্যামেজ লস (৳)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = claimedBonusText,
                    onValueChange = { claimedBonusText = it },
                    label = { Text("লিফটিং বোনাস প্রাপ্তি (৳)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f)
                )
            }

            Text(
                text = "বিক্রি হিসাব (অ্যাপে আলাদা লিংকড বিক্রি: $linkedSalesCount টি + সরাসরি বিক্রি নিচে লিখুন)",
                fontSize = 12.5.sp,
                color = AppColors.TextSecondary,
                fontWeight = FontWeight.Medium
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = soldQtyOverrideText,
                    onValueChange = { soldQtyOverrideText = it },
                    label = { Text("সরাসরি বিক্রি (পিস)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = directSalesRevenueText,
                    onValueChange = { directSalesRevenueText = it },
                    label = { Text("সরাসরি বিক্রির টাকা (৳)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f)
                )
            }

            ExposedDropdownMenuBox(
                expanded = statusExpanded,
                onExpandedChange = { statusExpanded = it }
            ) {
                OutlinedTextField(
                    value = status.labelBn,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("ব্যাচের অবস্থা") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = statusExpanded) },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                )
                ExposedDropdownMenu(
                    expanded = statusExpanded,
                    onDismissRequest = { statusExpanded = false }
                ) {
                    LiftingStatus.entries.forEach { st ->
                        DropdownMenuItem(
                            text = { Text(st.labelBn) },
                            onClick = {
                                status = st
                                statusExpanded = false
                            }
                        )
                    }
                }
            }

            FirozaCard(containerColor = AppColors.PrimarySoft) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Text(
                        text = "লাইভ লিফটিং হিসাব প্রিভিউ",
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 14.sp,
                        color = AppColors.PrimaryDark
                    )
                    PnLMetricRow("মোট নিট বিনিয়োগ", Fmt.taka(previewBatch.netInvestment), bold = true)
                    PnLMetricRow("প্রতি পিস কার্যকর কেনা দাম", Fmt.taka(previewBatch.effectiveUnitCost))
                    val directProfit = if (soldOverride > 0 || directRev > 0.0) {
                        (directRev - (soldOverride * previewBatch.effectiveUnitCost)) + rebate + claimedBonus - extraExp - priceDrop
                    } else {
                        rebate + claimedBonus - extraExp - priceDrop
                    }
                    PnLMetricRow(
                        "সরাসরি সমন্বয় ও রিবেট নিট",
                        signedTakaStr(directProfit),
                        signedColor(directProfit),
                        bold = true
                    )
                }
            }

            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                label = { Text("নোট (ঐচ্ছিক)") },
                minLines = 2,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )

            error?.let {
                Text(text = it, color = AppColors.Danger, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            }

            Button(
                onClick = {
                    val trimmedTitle = title.trim().ifBlank {
                        if (modelName.isNotBlank()) "${brandById(brandId).name} ${modelName.trim()}" else ""
                    }
                    if (trimmedTitle.isBlank()) {
                        error = "লিফটিং শিরোনাম অথবা মডেল লিখুন"
                        return@Button
                    }
                    if (!ValidationUtils.isValidNonNegativeAmount(unitBuyText) ||
                        !ValidationUtils.isValidNonNegativeAmount(totalBuyText) ||
                        !ValidationUtils.isValidNonNegativeAmount(extraExpenseText) ||
                        !ValidationUtils.isValidNonNegativeAmount(instantRebateText) ||
                        !ValidationUtils.isValidNonNegativeAmount(priceDropLossText) ||
                        !ValidationUtils.isValidNonNegativeAmount(directSalesRevenueText) ||
                        !ValidationUtils.isValidNonNegativeAmount(claimedBonusText)
                    ) {
                        error = "টাকার পরিমাণ শূন্য বা তার বেশি হতে হবে"
                        return@Button
                    }
                    if (previewBatch.effectiveBuyTotal <= 0.0) {
                        error = "কেনা দাম বা মোট কেনা বিল লিখুন"
                        return@Button
                    }
                    onSave(
                        LiftingBatch(
                            id = existing?.id ?: IdGenerator.newId("lift"),
                            brandId = brandId,
                            title = trimmedTitle,
                            modelName = modelName.trim(),
                            supplierName = supplierName.trim(),
                            liftingDateMillis = liftingDateMillis,
                            liftedQty = qty,
                            unitBuyPrice = unitBuy,
                            totalBuyCost = totalBuy,
                            extraExpense = extraExp,
                            instantRebate = rebate,
                            priceDropLoss = priceDrop,
                            soldQtyOverride = soldOverride,
                            directSalesRevenue = directRev,
                            claimedBonus = claimedBonus,
                            actionId = actionId,
                            status = status,
                            note = note.trim()
                        )
                    )
                    onBack()
                },
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = AppColors.Primary,
                    contentColor = Color.White
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("save_lifting_button")
            ) {
                Text(
                    text = if (existing == null) "লিফটিং ব্যাচ সেভ করুন" else "লিফটিং আপডেট করুন",
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp
                )
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}
