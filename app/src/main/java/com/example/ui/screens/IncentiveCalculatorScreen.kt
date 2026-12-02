package com.example.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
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
import com.example.ui.components.BrandLogo
import com.example.ui.components.FirozaCard
import com.example.ui.theme.AppColors
import com.example.ui.viewmodel.TrackerUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun IncentiveCalculatorScreen(
    state: TrackerUiState,
    initialBrandId: String? = null,
    onBack: () -> Unit,
    onCreateClaim: (brandId: String, title: String, amount: Double) -> Unit
) {
    var brandId by remember(initialBrandId) { mutableStateOf(initialBrandId ?: "vivo") }
    var brandExpanded by remember { mutableStateOf(false) }

    val brand = brandById(brandId)
    val target = state.targetForBrand(brandId)
    val brandRules = remember(brandId, state.incentives) {
        state.incentives.filter { it.brandId == brandId }
    }

    var qtyText by remember(brandId, target.achievedQty) {
        mutableStateOf(target.achievedQty.coerceAtLeast(1).toString())
    }
    var rateText by remember(brandId, brandRules) {
        mutableStateOf(
            brandRules.firstOrNull()?.let {
                if (it.amountPerUnit > 0.0) Fmt.formatSimpleNumber(it.amountPerUnit) else ""
            } ?: "500"
        )
    }
    var selectedRuleTitle by remember(brandId, brandRules) {
        mutableStateOf(brandRules.firstOrNull()?.title ?: "${brand.name} ইনসেনটিভ")
    }
    var slabTargetText by remember { mutableStateOf("0") }
    var slabBonusText by remember { mutableStateOf("0") }

    val qty = (qtyText.trim().toIntOrNull() ?: 0).coerceAtLeast(0)
    val rate = (rateText.trim().toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0)
    val slabTarget = (slabTargetText.trim().toIntOrNull() ?: 0).coerceAtLeast(0)
    val slabBonus = (slabBonusText.trim().toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0)

    val unitTotal = qty * rate
    val slabUnlocked = slabTarget > 0 && qty >= slabTarget
    val bonusEarned = if (slabUnlocked) slabBonus else 0.0
    val grandTotal = unitTotal + bonusEarned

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
                        text = "ইনসেনটিভ ক্যালকুলেটর",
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
            FirozaCard {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    BrandLogo(brand = brand, size = 54.dp)
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${brand.name} (${brand.nameBn})",
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                            color = AppColors.TextPrimary
                        )
                        Text(
                            text = "বর্তমান টার্গেট: ${Fmt.qty(target.achievedQty)} / ${Fmt.qty(target.targetQty)} পিস",
                            fontSize = 13.sp,
                            color = AppColors.TextSecondary
                        )
                    }
                    Icon(
                        imageVector = Icons.Outlined.Calculate,
                        contentDescription = null,
                        tint = AppColors.Primary
                    )
                }
            }

            ExposedDropdownMenuBox(
                expanded = brandExpanded,
                onExpandedChange = { brandExpanded = it }
            ) {
                OutlinedTextField(
                    value = brand.name,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("ব্র্যান্ড বাছুন") },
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
                        text = "সেভ করা নিয়ম থেকে হার বসান:",
                        fontSize = 13.sp,
                        color = AppColors.TextSecondary
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        brandRules.forEach { rule ->
                            FilterChip(
                                selected = selectedRuleTitle == rule.title,
                                onClick = {
                                    selectedRuleTitle = rule.title
                                    rateText = if (rule.amountPerUnit > 0.0) {
                                        Fmt.formatSimpleNumber(rule.amountPerUnit)
                                    } else {
                                        "0"
                                    }
                                },
                                label = { Text("${rule.title} (${Fmt.taka(rule.amountPerUnit)})", fontSize = 12.sp) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = AppColors.PrimarySoft,
                                    selectedLabelColor = AppColors.PrimaryDark
                                ),
                                border = null
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = qtyText,
                    onValueChange = { qtyText = it },
                    label = { Text("বিক্রিত পিস") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("calc_qty_input")
                )
                OutlinedTextField(
                    value = rateText,
                    onValueChange = { rateText = it },
                    label = { Text("প্রতি পিস ইনসেনটিভ (৳)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1.2f)
                        .testTag("calc_rate_input")
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = slabTargetText,
                    onValueChange = { slabTargetText = it },
                    label = { Text("স্ল্যাব লক্ষ্য (পিস, ঐচ্ছিক)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = slabBonusText,
                    onValueChange = { slabBonusText = it },
                    label = { Text("স্ল্যাব বোনাস (৳)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f)
                )
            }

            FirozaCard(containerColor = AppColors.PrimarySoft) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "হিসাবের ফলাফল",
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 16.sp,
                        color = AppColors.PrimaryDark
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("প্রতি পিস ($qty × ${Fmt.taka(rate)})", fontSize = 14.sp)
                        Text(Fmt.taka(unitTotal), fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    }
                    if (slabTarget > 0) {
                        val slabMsg = if (slabUnlocked) {
                            "স্ল্যাব বোনাস (লক্ষ্য পূর্ণ হয়েছে)"
                        } else {
                            "স্ল্যাব বাকি (${slabTarget - qty} পিস)"
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(slabMsg, fontSize = 14.sp, color = if (slabUnlocked) AppColors.Success else AppColors.TextSecondary)
                            Text(Fmt.taka(bonusEarned), fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        }
                    }
                    HorizontalDivider(color = AppColors.Primary.copy(alpha = 0.25f))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "মোট প্রাপ্য ইনসেনটিভ",
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 16.sp,
                            color = AppColors.PrimaryDark
                        )
                        Text(
                            text = Fmt.taka(grandTotal),
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 19.sp,
                            color = AppColors.PrimaryDark
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            Button(
                onClick = {
                    val title = "${selectedRuleTitle.ifBlank { "${brand.name} ইনসেনটিভ" }} ($qty পিস)"
                    onCreateClaim(brandId, title, grandTotal)
                },
                enabled = grandTotal > 0.0,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = AppColors.Primary,
                    contentColor = Color.White
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("calc_create_claim_button")
            ) {
                Icon(Icons.Outlined.ReceiptLong, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("এই হিসাব থেকে ক্লেইম তৈরি করুন", fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
            }
        }
    }
}
