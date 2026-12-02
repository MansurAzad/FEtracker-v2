package com.example.ui.screens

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.constants.kBrands
import com.example.core.utils.Fmt
import com.example.ui.components.BrandCard
import com.example.ui.components.FirozaCard
import com.example.ui.theme.AppColors
import com.example.ui.viewmodel.TrackerUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TargetsScreen(
    state: TrackerUiState,
    onEditTarget: (String) -> Unit,
    onQuickIncrement: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Scaffold(
        modifier = modifier,
        containerColor = AppColors.Background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = AppColors.Background),
                title = {
                    Column {
                        Text(
                            text = "টার্গেট",
                            fontWeight = FontWeight.Bold,
                            fontSize = 19.sp,
                            color = AppColors.TextPrimary
                        )
                        Text(
                            text = state.shopProfile.activeMonth,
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
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "মোট টার্গেট বনাম অর্জন",
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.5.sp,
                                color = AppColors.PrimaryDark
                            )
                            Text(
                                text = Fmt.percent((state.overallQtyProgress * 100f).toDouble()),
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 16.sp,
                                color = AppColors.PrimaryDark
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        LinearProgressIndicator(
                            progress = { state.overallQtyProgress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(99.dp)),
                            color = AppColors.Primary,
                            trackColor = AppColors.Primary.copy(alpha = 0.18f),
                            strokeCap = StrokeCap.Round
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "পিস: ${Fmt.qty(state.totalAchievedQty)} / ${Fmt.qty(state.totalTargetQty)}  •  " +
                                "টাকা: ${Fmt.taka(state.totalAchievedAmount)} / ${Fmt.taka(state.totalTargetAmount)}",
                            fontSize = 13.sp,
                            color = AppColors.TextPrimary,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }

            items(kBrands, key = { it.id }) { brand ->
                BrandCard(
                    brand = brand,
                    target = state.targetForBrand(brand.id),
                    onClick = { onEditTarget(brand.id) },
                    onQuickIncrement = { onQuickIncrement(brand.id) }
                )
            }
        }
    }
}
