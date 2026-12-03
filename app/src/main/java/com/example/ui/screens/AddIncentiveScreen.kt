package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import com.example.data.model.IncentiveRule
import com.example.data.model.IncentiveType
import com.example.ui.theme.AppColors
import com.example.ui.viewmodel.TrackerUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddIncentiveScreen(
    state: TrackerUiState,
    ruleId: String? = null,
    initialBrandId: String? = null,
    onBack: () -> Unit,
    onSave: (IncentiveRule) -> Unit
) {
    val existing = remember(ruleId, state.incentives) {
        ruleId?.let { id -> state.incentives.firstOrNull { it.id == id } }
    }

    var brandId by remember(existing, initialBrandId) {
        mutableStateOf(existing?.brandId ?: initialBrandId ?: "tecno")
    }
    var brandExpanded by remember { mutableStateOf(false) }

    var type by remember(existing) {
        mutableStateOf(existing?.type ?: IncentiveType.retailer)
    }
    var typeExpanded by remember { mutableStateOf(false) }

    var title by remember(existing) { mutableStateOf(existing?.title.orEmpty()) }
    var amount by remember(existing) {
        mutableStateOf(
            if (existing != null && existing.amountPerUnit > 0.0) Fmt.formatSimpleNumber(existing.amountPerUnit) else ""
        )
    }
    var period by remember(existing) { mutableStateOf(existing?.period.orEmpty()) }
    var note by remember(existing) { mutableStateOf(existing?.policyNote.orEmpty()) }
    var error by remember { mutableStateOf<String?>(null) }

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
                        text = if (existing == null) "নতুন ইনসেনটিভ" else "ইনসেনটিভ এডিট",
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
                expanded = typeExpanded,
                onExpandedChange = { typeExpanded = it }
            ) {
                OutlinedTextField(
                    value = "${type.labelBn} (${type.labelEn})",
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("ধরন") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = typeExpanded) },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                )
                ExposedDropdownMenu(
                    expanded = typeExpanded,
                    onDismissRequest = { typeExpanded = false }
                ) {
                    IncentiveType.entries.forEach { t ->
                        DropdownMenuItem(
                            text = { Text("${t.labelBn} (${t.labelEn})") },
                            onClick = {
                                type = t
                                typeExpanded = false
                            }
                        )
                    }
                }
            }

            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("শিরোনাম") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("incentive_title_input")
            )

            OutlinedTextField(
                value = amount,
                onValueChange = { amount = it },
                label = { Text("প্রতি ইউনিটে টাকা (৳)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = period,
                onValueChange = { period = it },
                label = { Text("সময়কাল (যেমন: ডিসেম্বর ২০২৬)") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                label = { Text("পলিসি নোট") },
                minLines = 3,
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

            Spacer(modifier = Modifier.height(8.dp))

            Button(
                onClick = {
                    val trimmedAmount = amount.trim()
                    val parsedAmount = if (trimmedAmount.isEmpty()) 0.0 else trimmedAmount.toDoubleOrNull()
                    when {
                        title.trim().isEmpty() -> {
                            error = "ইনসেনটিভের শিরোনাম লিখুন"
                            return@Button
                        }
                        parsedAmount == null || !ValidationUtils.isValidNonNegativeAmount(trimmedAmount) -> {
                            error = "প্রতি ইউনিটে সঠিক টাকার পরিমাণ লিখুন (ঋণাত্মক নয়)"
                            return@Button
                        }
                    }
                    error = null
                    onSave(
                        IncentiveRule(
                            id = existing?.id ?: IdGenerator.newId("inc"),
                            brandId = brandId,
                            title = title.trim(),
                            type = type,
                            amountPerUnit = parsedAmount,
                            period = period.trim(),
                            policyNote = note.trim()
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
                    .height(50.dp)
                    .testTag("save_incentive_button")
            ) {
                Text("সংরক্ষণ করুন", fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
            }
        }
    }
}
