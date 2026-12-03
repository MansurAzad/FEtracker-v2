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
import androidx.compose.material.icons.outlined.Clear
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
import com.example.data.model.OfferAction
import com.example.data.model.OfferActionCategory
import com.example.data.model.OfferActionStatus
import com.example.ui.components.FirozaCard
import com.example.ui.theme.AppColors
import com.example.ui.viewmodel.TrackerUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddEditOfferActionScreen(
    state: TrackerUiState,
    actionId: String? = null,
    initialBrandId: String? = null,
    onBack: () -> Unit,
    onSave: (OfferAction) -> Unit
) {
    val existing = remember(actionId, state.offerActions) {
        actionId?.let { id -> state.offerActions.firstOrNull { it.id == id } }
    }
    val existingPnL = remember(actionId, state.offerActionPnLs) {
        actionId?.let { id -> state.offerActionPnLs.firstOrNull { it.action.id == id } }
    }

    var brandId by remember(existing, initialBrandId) {
        mutableStateOf(existing?.brandId ?: initialBrandId ?: "vivo")
    }
    var brandExpanded by remember { mutableStateOf(false) }

    var category by remember(existing) {
        mutableStateOf(existing?.category ?: OfferActionCategory.salesSlab)
    }
    var categoryExpanded by remember { mutableStateOf(false) }

    var status by remember(existing) {
        mutableStateOf(existing?.status ?: OfferActionStatus.inProgress)
    }
    var statusExpanded by remember { mutableStateOf(false) }

    var title by remember(existing) { mutableStateOf(existing?.title.orEmpty()) }
    var periodLabel by remember(existing) {
        mutableStateOf(existing?.periodLabel ?: state.shopProfile.activeMonth)
    }
    var startDateMillis by remember(existing) {
        mutableLongStateOf(existing?.startDateMillis ?: System.currentTimeMillis())
    }
    var endDateMillis by remember(existing) { mutableStateOf(existing?.endDateMillis) }
    var showStartPicker by remember { mutableStateOf(false) }
    var showEndPicker by remember { mutableStateOf(false) }

    var targetQtyText by remember(existing) {
        mutableStateOf(existing?.targetQty?.takeIf { it > 0 }?.toString().orEmpty())
    }
    var achievedQtyOverrideText by remember(existing) {
        mutableStateOf(existing?.achievedQtyOverride?.takeIf { it > 0 }?.toString().orEmpty())
    }
    var targetAmountText by remember(existing) {
        mutableStateOf(existing?.targetAmount?.takeIf { it > 0.0 }?.let { Fmt.formatSimpleNumber(it) }.orEmpty())
    }
    var achievedAmountOverrideText by remember(existing) {
        mutableStateOf(existing?.achievedAmountOverride?.takeIf { it > 0.0 }?.let { Fmt.formatSimpleNumber(it) }.orEmpty())
    }
    var expectedRewardText by remember(existing) {
        mutableStateOf(existing?.expectedRewardAmount?.takeIf { it > 0.0 }?.let { Fmt.formatSimpleNumber(it) }.orEmpty())
    }
    var receivedRewardText by remember(existing) {
        mutableStateOf(existing?.receivedRewardAmount?.takeIf { it > 0.0 }?.let { Fmt.formatSimpleNumber(it) }.orEmpty())
    }
    var actionCostText by remember(existing) {
        mutableStateOf(existing?.actionCost?.takeIf { it > 0.0 }?.let { Fmt.formatSimpleNumber(it) }.orEmpty())
    }
    var whatHappenedNote by remember(existing) {
        mutableStateOf(existing?.whatHappenedNote.orEmpty())
    }
    var error by remember { mutableStateOf<String?>(null) }

    val targetQty = (targetQtyText.trim().toIntOrNull() ?: 0).coerceAtLeast(0)
    val achievedOverride = (achievedQtyOverrideText.trim().toIntOrNull() ?: 0).coerceAtLeast(0)
    val targetAmt = targetAmountText.trim().toDoubleOrNull() ?: 0.0
    val achievedAmtOverride = achievedAmountOverrideText.trim().toDoubleOrNull() ?: 0.0
    val expectedReward = expectedRewardText.trim().toDoubleOrNull() ?: 0.0
    val receivedReward = receivedRewardText.trim().toDoubleOrNull() ?: 0.0
    val actionCost = actionCostText.trim().toDoubleOrNull() ?: 0.0

    val linkedAutoQty = if (existingPnL != null) {
        if (category == OfferActionCategory.liftingTarget) existingPnL.linkedLiftedQty else existingPnL.linkedSoldQty
    } else 0
    val totalEffectiveQty = linkedAutoQty + achievedOverride
    val pct = if (targetQty > 0) (totalEffectiveQty.toDouble() / targetQty.toDouble()) * 100.0 else 0.0
    val directNet = receivedReward - actionCost
    val combinedNet = (existingPnL?.linkedSalesProfit ?: 0.0) + directNet

    if (showStartPicker) {
        val pickerState = rememberDatePickerState(initialSelectedDateMillis = startDateMillis)
        DatePickerDialog(
            onDismissRequest = { showStartPicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let { startDateMillis = it }
                        showStartPicker = false
                    }
                ) { Text("ঠিক আছে") }
            },
            dismissButton = {
                TextButton(onClick = { showStartPicker = false }) { Text("বাতিল") }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }

    if (showEndPicker) {
        val pickerState = rememberDatePickerState(initialSelectedDateMillis = endDateMillis ?: startDateMillis)
        DatePickerDialog(
            onDismissRequest = { showEndPicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let { endDateMillis = it }
                        showEndPicker = false
                    }
                ) { Text("ঠিক আছে") }
            },
            dismissButton = {
                TextButton(onClick = { showEndPicker = false }) { Text("বাতিল") }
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
                        text = if (existing == null) "নতুন অফার / অ্যাকশন" else "অ্যাকশন এডিট",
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

            ExposedDropdownMenuBox(
                expanded = categoryExpanded,
                onExpandedChange = { categoryExpanded = it }
            ) {
                OutlinedTextField(
                    value = category.labelBn,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("অ্যাকশনের ধরন") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = categoryExpanded) },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                )
                ExposedDropdownMenu(
                    expanded = categoryExpanded,
                    onDismissRequest = { categoryExpanded = false }
                ) {
                    OfferActionCategory.entries.forEach { cat ->
                        DropdownMenuItem(
                            text = { Text(cat.labelBn) },
                            onClick = {
                                category = cat
                                categoryExpanded = false
                            }
                        )
                    }
                }
            }

            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("অ্যাকশন / অফার শিরোনাম") },
                placeholder = { Text("যেমন: ২০ পিস সেলস স্ল্যাব বা ঈদ ক্যাম্পেইন") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("action_title_input")
            )

            OutlinedTextField(
                value = periodLabel,
                onValueChange = { periodLabel = it },
                label = { Text("মাস / ক্যাম্পেইন পিরিয়ড") },
                placeholder = { Text("যেমন: মে ২০২৬ বা ৭-দিন ক্যাম্পেইন") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = Fmt.date(startDateMillis),
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("শুরুর তারিখ") },
                    trailingIcon = {
                        IconButton(onClick = { showStartPicker = true }) {
                            Icon(Icons.Outlined.CalendarMonth, contentDescription = "শুরুর তারিখ")
                        }
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .clickable { showStartPicker = true }
                )
                OutlinedTextField(
                    value = endDateMillis?.let { Fmt.date(it) } ?: "চলমান",
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("শেষ তারিখ (ঐচ্ছিক)") },
                    trailingIcon = {
                        if (endDateMillis != null) {
                            IconButton(onClick = { endDateMillis = null }) {
                                Icon(Icons.Outlined.Clear, contentDescription = "তারিখ মুছুন")
                            }
                        } else {
                            IconButton(onClick = { showEndPicker = true }) {
                                Icon(Icons.Outlined.CalendarMonth, contentDescription = "শেষ তারিখ")
                            }
                        }
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .clickable { showEndPicker = true }
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = targetQtyText,
                    onValueChange = { targetQtyText = it },
                    label = { Text("টার্গেট (পিস)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = achievedQtyOverrideText,
                    onValueChange = { achievedQtyOverrideText = it },
                    label = { Text("সরাসরি অর্জন (পিস)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f)
                )
            }

            if (linkedAutoQty > 0) {
                Text(
                    text = "লিংকড লিফটিং/বিক্রি থেকে স্বয়ংক্রিয় গণনা: $linkedAutoQty পিস (+ সরাসরি $achievedOverride পিস)",
                    fontSize = 12.sp,
                    color = AppColors.PrimaryDark,
                    fontWeight = FontWeight.SemiBold
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = targetAmountText,
                    onValueChange = { targetAmountText = it },
                    label = { Text("টার্গেট টাকা (ঐচ্ছিক)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = achievedAmountOverrideText,
                    onValueChange = { achievedAmountOverrideText = it },
                    label = { Text("অর্জন টাকা (ঐচ্ছিক)") },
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
                    value = expectedRewardText,
                    onValueChange = { expectedRewardText = it },
                    label = { Text("প্রত্যাশিত বোনাস (৳)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = receivedRewardText,
                    onValueChange = { receivedRewardText = it },
                    label = { Text("প্রাপ্ত বোনাস (৳)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f)
                )
            }

            OutlinedTextField(
                value = actionCostText,
                onValueChange = { actionCostText = it },
                label = { Text("অ্যাকশন / প্রোমো খরচ (৳)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )

            ExposedDropdownMenuBox(
                expanded = statusExpanded,
                onExpandedChange = { statusExpanded = it }
            ) {
                OutlinedTextField(
                    value = status.labelBn,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("অ্যাকশনের বর্তমান অবস্থা") },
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
                    OfferActionStatus.entries.forEach { st ->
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

            OutlinedTextField(
                value = whatHappenedNote,
                onValueChange = { whatHappenedNote = it },
                label = { Text("মাস / অফার শেষে কী হয়েছে ও কী বাকি") },
                placeholder = { Text("যেমন: ১৮/২০ পিস অর্জন হয়েছে, ২ পিস কম থাকায় স্ল্যাব মিস হয়েছে বা বোনাস ক্রেডিট নোট এসেছে") },
                minLines = 3,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("action_note_input")
            )

            FirozaCard(containerColor = AppColors.InfoSoft) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Text(
                        text = "অ্যাকশন ফলাফল প্রিভিউ",
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 14.sp,
                        color = AppColors.Info
                    )
                    if (targetQty > 0) {
                        PnLMetricRow("অর্জন হার", "$totalEffectiveQty / $targetQty পিস (${Fmt.percent(pct)})")
                    }
                    PnLMetricRow(
                        "বোনাস - অ্যাকশন খরচ",
                        signedTakaStr(directNet),
                        signedColor(directNet)
                    )
                    if (existingPnL != null) {
                        PnLMetricRow(
                            "লিংকড লিফটিং/বিক্রিসহ নিট লাভ",
                            signedTakaStr(combinedNet),
                            signedColor(combinedNet),
                            bold = true
                        )
                    }
                }
            }

            error?.let {
                Text(text = it, color = AppColors.Danger, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            }

            Button(
                onClick = {
                    val trimmedTitle = title.trim()
                    if (trimmedTitle.isBlank()) {
                        error = "অ্যাকশন বা অফারের শিরোনাম লিখুন"
                        return@Button
                    }
                    if (!ValidationUtils.isValidNonNegativeAmount(targetAmountText) ||
                        !ValidationUtils.isValidNonNegativeAmount(achievedAmountOverrideText) ||
                        !ValidationUtils.isValidNonNegativeAmount(expectedRewardText) ||
                        !ValidationUtils.isValidNonNegativeAmount(receivedRewardText) ||
                        !ValidationUtils.isValidNonNegativeAmount(actionCostText)
                    ) {
                        error = "টাকার পরিমাণ শূন্য বা তার বেশি হতে হবে"
                        return@Button
                    }
                    onSave(
                        OfferAction(
                            id = existing?.id ?: IdGenerator.newId("act"),
                            brandId = brandId,
                            title = trimmedTitle,
                            category = category,
                            periodLabel = periodLabel.trim(),
                            startDateMillis = startDateMillis,
                            endDateMillis = endDateMillis,
                            targetQty = targetQty,
                            achievedQtyOverride = achievedOverride,
                            targetAmount = targetAmt,
                            achievedAmountOverride = achievedAmtOverride,
                            expectedRewardAmount = expectedReward,
                            receivedRewardAmount = receivedReward,
                            actionCost = actionCost,
                            status = status,
                            whatHappenedNote = whatHappenedNote.trim()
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
                    .testTag("save_action_button")
            ) {
                Text(
                    text = if (existing == null) "অ্যাকশন সেভ করুন" else "অ্যাকশন আপডেট করুন",
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp
                )
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}
