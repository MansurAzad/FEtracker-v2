package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.TrendingUp
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.core.constants.brandById
import com.example.core.constants.kBrands
import com.example.core.constants.partnerNameFor
import com.example.core.security.AppPermission
import com.example.core.utils.Fmt
import com.example.ui.components.EmptyState
import com.example.ui.components.FirozaCard
import com.example.ui.components.StatCard
import com.example.ui.theme.AppColors
import com.example.ui.viewmodel.TrackerUiState
import java.util.Locale
import kotlin.math.max

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AnalyticsScreen(
    state: TrackerUiState,
    onBack: () -> Unit
) {
    val canViewPnl = state.hasPermission(AppPermission.VIEW_PROFIT_LOSS)
    val pnl = state.pnlSummary
    val brandSummaries = state.brandPnLSummaries
    val maxBrandRev = remember(brandSummaries, canViewPnl) {
        brandSummaries.maxOfOrNull {
            if (canViewPnl) max(it.revenue, max(it.netProfit, 0.0)) else it.revenue
        }?.toFloat()?.coerceAtLeast(1f) ?: 1f
    }
    val topModels = remember(state.productModelPnLs, canViewPnl) {
        if (canViewPnl) state.productModelPnLs.sortedByDescending { it.netProfit }.take(6)
        else state.productModelPnLs.sortedByDescending { it.totalRevenue }.take(6)
    }
    val partnerSpeed = remember(state.installmentSales) {
        state.partnerIdsWithSales.mapNotNull { id ->
            val avg = state.averageSettlementDaysForPartner(id)
            val sales = state.installmentSales.filter { it.partnerId == id }
            if (sales.isEmpty()) null
            else Triple(
                partnerNameFor(id, sales.first().customPartnerName),
                avg,
                state.outstandingForPartner(id)
            )
        }.sortedBy { it.second ?: 999.0 }
    }

    val cashSaleTotal = state.totalDailySalesAmount
    val emiDownTotal = state.totalDownPaymentReceived
    val emiPartnerCollected = state.totalPartnerReceived
    val emiOutstanding = state.totalPartnerOutstanding
    val totalFlow = (cashSaleTotal + emiDownTotal + emiPartnerCollected + emiOutstanding).coerceAtLeast(1.0)

    Scaffold(
        containerColor = AppColors.Background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = AppColors.Background),
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = stringResource(R.string.cd_back), tint = AppColors.TextPrimary)
                    }
                },
                title = {
                    Text("অ্যানালিটিক্স ও চার্ট", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = AppColors.TextPrimary)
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
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (canViewPnl) {
                        StatCard(
                            title = "নিট মুনাফা মার্জিন",
                            value = Fmt.percent(pnl.totalProfitMarginPercent),
                            icon = Icons.Outlined.TrendingUp,
                            color = if (pnl.totalNetProfit >= 0) AppColors.Success else AppColors.Danger,
                            modifier = Modifier.weight(1f)
                        )
                    } else {
                        val totalUnits = state.dailySales.sumOf { it.quantity } + state.installmentSales.size
                        StatCard(
                            title = "মোট পিস বিক্রি",
                            value = "${Fmt.qty(totalUnits)} পিস",
                            icon = Icons.Outlined.TrendingUp,
                            color = AppColors.Success,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    StatCard(
                        title = "মোট বিক্রি (নগদ+EMI)",
                        value = Fmt.taka(cashSaleTotal + state.installmentSales.sumOf { it.totalPrice }),
                        icon = Icons.Outlined.Payments,
                        color = AppColors.Primary,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            item {
                Text(
                    text = if (canViewPnl) "ব্র্যান্ডভিত্তিক আয় বনাম নিট লাভ" else "ব্র্যান্ডভিত্তিক মোট বিক্রি আয়",
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 15.sp,
                    color = AppColors.TextPrimary
                )
                Spacer(modifier = Modifier.height(6.dp))
                FirozaCard {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Canvas(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(200.dp)
                        ) {
                            val groupCount = kBrands.size
                            val groupWidth = size.width / groupCount
                            val barW = (groupWidth * if (canViewPnl) 0.28f else 0.42f).coerceAtMost(32f)
                            kBrands.forEachIndexed { idx, brand ->
                                val s = brandSummaries.firstOrNull { it.brandId == brand.id }
                                val rev = (s?.revenue ?: 0.0).toFloat().coerceAtLeast(0f)
                                val net = (s?.netProfit ?: 0.0).toFloat().coerceAtLeast(0f)
                                val revH = (rev / maxBrandRev) * size.height
                                val netH = (net / maxBrandRev) * size.height
                                val cx = groupWidth * idx + groupWidth / 2f
                                if (canViewPnl) {
                                    drawRoundRect(
                                        color = brand.color.copy(alpha = 0.45f),
                                        topLeft = Offset(cx - barW - 2f, size.height - revH),
                                        size = Size(barW, revH.coerceAtLeast(3f)),
                                        cornerRadius = CornerRadius(6f, 6f)
                                    )
                                    drawRoundRect(
                                        color = brand.color,
                                        topLeft = Offset(cx + 2f, size.height - netH),
                                        size = Size(barW, netH.coerceAtLeast(3f)),
                                        cornerRadius = CornerRadius(6f, 6f)
                                    )
                                } else {
                                    drawRoundRect(
                                        color = brand.color,
                                        topLeft = Offset(cx - barW / 2f, size.height - revH),
                                        size = Size(barW, revH.coerceAtLeast(3f)),
                                        cornerRadius = CornerRadius(6f, 6f)
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(modifier = Modifier.fillMaxWidth()) {
                            kBrands.forEach { b ->
                                Text(
                                    text = b.name.substringBefore(" "),
                                    fontSize = 9.5.sp,
                                    color = AppColors.TextSecondary,
                                    textAlign = TextAlign.Center,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = if (canViewPnl) "হালকা বার = মোট বিক্রি আয় • গাঢ় বার = নিট মুনাফা" else "বার = ব্র্যান্ডভিত্তিক মোট বিক্রি আয়",
                            fontSize = 11.5.sp,
                            color = AppColors.TextSecondary
                        )
                    }
                }
            }

            item {
                Text(
                    text = "কালেকশন ও বকেয়া বিভাজন",
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 15.sp,
                    color = AppColors.TextPrimary
                )
                Spacer(modifier = Modifier.height(6.dp))
                FirozaCard {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val c1 = AppColors.Success
                        val c2 = AppColors.Primary
                        val c3 = AppColors.Info
                        val c4 = AppColors.Warning
                        Canvas(modifier = Modifier.size(110.dp)) {
                            val stroke = Stroke(width = 22f, cap = StrokeCap.Butt)
                            val sweeps = listOf(
                                (cashSaleTotal / totalFlow).toFloat() * 360f to c1,
                                (emiDownTotal / totalFlow).toFloat() * 360f to c2,
                                (emiPartnerCollected / totalFlow).toFloat() * 360f to c3,
                                (emiOutstanding / totalFlow).toFloat() * 360f to c4
                            )
                            var start = -90f
                            sweeps.forEach { (sweep, col) ->
                                if (sweep > 0.5f) {
                                    drawArc(
                                        color = col,
                                        startAngle = start,
                                        sweepAngle = sweep,
                                        useCenter = false,
                                        style = stroke
                                    )
                                    start += sweep
                                }
                            }
                        }
                        Spacer(modifier = Modifier.width(16.dp))
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("দৈনিক নগদ/MFS: ${Fmt.taka(cashSaleTotal)}", fontSize = 12.5.sp, color = AppColors.Success, fontWeight = FontWeight.SemiBold)
                            Text("EMI ডাউন পেমেন্ট: ${Fmt.taka(emiDownTotal)}", fontSize = 12.5.sp, color = AppColors.Primary, fontWeight = FontWeight.SemiBold)
                            Text("পার্টনার জমা: ${Fmt.taka(emiPartnerCollected)}", fontSize = 12.5.sp, color = AppColors.Info, fontWeight = FontWeight.SemiBold)
                            Text("EMI বাকি: ${Fmt.taka(emiOutstanding)}", fontSize = 12.5.sp, color = AppColors.Warning, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }

            item {
                Text(
                    text = if (canViewPnl) "সবচেয়ে লাভজনক মডেল" else "সর্বাধিক বিক্রিত মডেল",
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 15.sp,
                    color = AppColors.TextPrimary
                )
            }
            if (topModels.isEmpty()) {
                item {
                    EmptyState(
                        icon = Icons.Outlined.Analytics,
                        title = "মডেল-ভিত্তিক ডেটা নেই",
                        subtitle = if (canViewPnl) "কেনা দামসহ বিক্রি যোগ করলে সেরা লাভজনক মডেলগুলো এখানে দেখাবে।" else "বিক্রি যোগ করলে সেরা বিক্রিত মডেলগুলো এখানে দেখাবে।"
                    )
                }
            } else {
                items(topModels, key = { "${it.brandId}_${it.modelName}" }) { m ->
                    FirozaCard {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(m.modelName, fontWeight = FontWeight.Bold, fontSize = 14.5.sp, color = AppColors.TextPrimary)
                                Text("${brandById(m.brandId).name} • ${m.totalQty} পিস • বিক্রি ${Fmt.taka(m.totalRevenue)}", fontSize = 12.sp, color = AppColors.TextSecondary)
                            }
                            if (canViewPnl) {
                                Text(
                                    text = "${if (m.netProfit >= 0) "+" else ""}${Fmt.taka(m.netProfit)}",
                                    fontWeight = FontWeight.ExtraBold,
                                    color = if (m.netProfit >= 0) AppColors.Success else AppColors.Danger
                                )
                            } else {
                                Text(
                                    text = Fmt.taka(m.totalRevenue),
                                    fontWeight = FontWeight.ExtraBold,
                                    color = AppColors.PrimaryDark
                                )
                            }
                        }
                    }
                }
            }

            if (partnerSpeed.isNotEmpty()) {
                item {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "পার্টনার সেটেলমেন্ট গতি",
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 15.sp,
                        color = AppColors.TextPrimary
                    )
                }
                item {
                    FirozaCard {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            partnerSpeed.forEachIndexed { i, (name, avgDays, outstanding) ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(name, fontWeight = FontWeight.SemiBold, fontSize = 13.5.sp, color = AppColors.TextPrimary)
                                    val daysText = avgDays?.let { "${String.format(Locale.US, "%.1f", it)} দিন" } ?: "চলমান"
                                    Text("$daysText • বাকি ${Fmt.taka(outstanding)}", fontSize = 12.5.sp, color = AppColors.Info)
                                }
                                if (i < partnerSpeed.lastIndex) {
                                    HorizontalDivider(color = AppColors.Border)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
