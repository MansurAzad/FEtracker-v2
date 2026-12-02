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
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.constants.kBrands
import com.example.core.utils.Fmt
import com.example.ui.components.BrandCard
import com.example.ui.components.FirozaCard
import com.example.ui.theme.AppColors
import com.example.ui.viewmodel.TrackerUiState

private enum class BrandSort(val label: String) {
    DEFAULT("সব ব্র্যান্ড"),
    HIGH_PROGRESS("অগ্রগতি বেশি"),
    LOW_PROGRESS("পিছিয়ে থাকা"),
    HIGH_EMI_DUE("EMI বাকি বেশি")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BrandsScreen(
    state: TrackerUiState,
    onOpenBrand: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var sort by remember { mutableStateOf(BrandSort.DEFAULT) }

    val sortedBrands = remember(sort, state.targets, state.installmentSales) {
        when (sort) {
            BrandSort.DEFAULT -> kBrands
            BrandSort.HIGH_PROGRESS -> kBrands.sortedByDescending { state.targetForBrand(it.id).progress }
            BrandSort.LOW_PROGRESS -> kBrands.sortedBy { state.targetForBrand(it.id).progress }
            BrandSort.HIGH_EMI_DUE -> kBrands.sortedByDescending { state.outstandingForBrand(it.id) }
        }
    }

    Scaffold(
        modifier = modifier,
        containerColor = AppColors.Background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = AppColors.Background),
                title = {
                    Column {
                        Text(
                            text = "সব ব্র্যান্ড (৮টি)",
                            fontWeight = FontWeight.Bold,
                            fontSize = 19.sp,
                            color = AppColors.TextPrimary
                        )
                        Text(
                            text = "${state.shopProfile.activeMonth} • যেকোনো ব্র্যান্ডে ট্যাপ করুন",
                            fontSize = 12.sp,
                            color = AppColors.TextSecondary
                        )
                    }
                }
            )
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
                FirozaCard(containerColor = AppColors.PrimarySoft) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            text = "মাসিক সারসংক্ষেপ — ${state.shopProfile.activeMonth}",
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.5.sp,
                            color = AppColors.PrimaryDark
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "অর্জন: ${Fmt.qty(state.totalAchievedQty)} / ${Fmt.qty(state.totalTargetQty)} পিস  •  " +
                                "ইনসেনটিভ নিয়ম: ${state.incentives.size} টি  •  " +
                                "EMI বাকি: ${Fmt.taka(state.totalPartnerOutstanding)}",
                            fontSize = 12.5.sp,
                            color = AppColors.TextPrimary
                        )
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    BrandSort.entries.forEach { s ->
                        FilterChip(
                            selected = sort == s,
                            onClick = { sort = s },
                            label = { Text(s.label, fontSize = 12.sp, fontWeight = FontWeight.SemiBold) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = AppColors.PrimarySoft,
                                selectedLabelColor = AppColors.PrimaryDark
                            ),
                            border = null
                        )
                    }
                }
            }

            items(sortedBrands, key = { it.id }) { brand ->
                BrandCard(
                    brand = brand,
                    target = state.targetForBrand(brand.id),
                    onClick = { onOpenBrand(brand.id) }
                )
            }
        }
    }
}
