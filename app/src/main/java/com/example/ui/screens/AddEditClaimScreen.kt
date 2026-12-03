package com.example.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
import com.example.core.utils.Fmt
import com.example.core.utils.IdGenerator
import com.example.data.model.Claim
import com.example.data.model.ClaimStatus
import com.example.ui.theme.AppColors
import com.example.ui.viewmodel.TrackerUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddEditClaimScreen(
    state: TrackerUiState,
    claimId: String? = null,
    initialBrandId: String? = null,
    prefillTitle: String? = null,
    prefillAmount: Double? = null,
    onBack: () -> Unit,
    onSave: (Claim) -> Unit
) {
    val existing = remember(claimId, state.claims) {
        claimId?.let { id -> state.claims.firstOrNull { it.id == id } }
    }

    var brandId by remember(existing, initialBrandId) {
        mutableStateOf(existing?.brandId ?: initialBrandId ?: "vivo")
    }
    var brandExpanded by remember { mutableStateOf(false) }

    var title by remember(existing, prefillTitle) {
        mutableStateOf(existing?.title ?: prefillTitle.orEmpty())
    }
    var amountText by remember(existing, prefillAmount) {
        mutableStateOf(
            when {
                existing != null -> Fmt.formatSimpleNumber(existing.amount)
                prefillAmount != null && prefillAmount > 0.0 -> Fmt.formatSimpleNumber(prefillAmount)
                else -> ""
            }
        )
    }
    var status by remember(existing) {
        mutableStateOf(existing?.status ?: ClaimStatus.pending)
    }
    var statusExpanded by remember { mutableStateOf(false) }
    var dateMillis by remember(existing) {
        mutableLongStateOf(existing?.dateMillis ?: System.currentTimeMillis())
    }
    var showDatePicker by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    val brandRules = remember(brandId, state.incentives) {
        state.incentives.filter { it.brandId == brandId }
    }
    val brandTarget = state.targetForBrand(brandId)

    if (showDatePicker) {
        val pickerState = rememberDatePickerState(initialSelectedDateMillis = dateMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let { dateMillis = it }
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
                        text = if (existing == null) "নতুন ক্লেইম" else "ক্লেইম এডিট",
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

            if (brandRules.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "এই ব্র্যান্ডের ইনসেনটিভ নিয়ম থেকে দ্রুত বসান (অর্জন: ${brandTarget.achievedQty} পিস):",
                        fontSize = 12.5.sp,
                        color = AppColors.TextSecondary
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        brandRules.forEach { rule ->
                            val qty = brandTarget.achievedQty.coerceAtLeast(1)
                            val calcAmount = rule.amountPerUnit * qty
                            FilterChip(
                                selected = false,
                                onClick = {
                                    title = "${rule.title} (${qty} পিস)"
                                    if (calcAmount > 0.0) {
                                        amountText = Fmt.formatSimpleNumber(calcAmount)
                                    }
                                },
                                label = { Text(rule.title, fontSize = 12.sp) },
                                colors = FilterChipDefaults.filterChipColors(
                                    containerColor = AppColors.PrimarySoft,
                                    labelColor = AppColors.PrimaryDark
                                ),
                                border = null
                            )
                        }
                    }
                }
            }

            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("ক্লেইমের শিরোনাম") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("claim_title_input")
            )

            OutlinedTextField(
                value = amountText,
                onValueChange = { amountText = it },
                label = { Text("ক্লেইমের পরিমাণ (৳)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("claim_amount_input")
            )

            ExposedDropdownMenuBox(
                expanded = statusExpanded,
                onExpandedChange = { statusExpanded = it }
            ) {
                OutlinedTextField(
                    value = status.labelBn,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("স্ট্যাটাস") },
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
                    ClaimStatus.entries.forEach { s ->
                        DropdownMenuItem(
                            text = { Text(s.labelBn) },
                            onClick = {
                                status = s
                                statusExpanded = false
                            }
                        )
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { showDatePicker = true }
                    .padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("তারিখ", fontWeight = FontWeight.Medium, fontSize = 15.sp)
                    Text(Fmt.date(dateMillis), color = AppColors.TextSecondary, fontSize = 13.sp)
                }
                Icon(
                    imageVector = Icons.Outlined.CalendarMonth,
                    contentDescription = stringResource(R.string.cd_pick_date),
                    tint = AppColors.TextSecondary
                )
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
                    val amt = amountText.trim().toDoubleOrNull() ?: 0.0
                    when {
                        title.trim().isEmpty() -> error = "ক্লেইমের শিরোনাম লিখুন"
                        amt <= 0.0 -> error = "সঠিক টাকার পরিমাণ লিখুন"
                        else -> {
                            error = null
                            onSave(
                                Claim(
                                    id = existing?.id ?: IdGenerator.newId("clm"),
                                    brandId = brandId,
                                    title = title.trim(),
                                    amount = amt,
                                    status = status,
                                    dateMillis = dateMillis
                                )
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
                    .testTag("save_claim_button")
            ) {
                Text("সংরক্ষণ করুন", fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
            }
        }
    }
}
