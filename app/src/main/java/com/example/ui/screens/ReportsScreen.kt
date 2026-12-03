package com.example.ui.screens

import android.content.Intent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.TrendingUp
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.core.constants.kBrands
import com.example.core.constants.partnerNameFor
import com.example.core.security.AppPermission
import com.example.core.utils.Fmt
import com.example.ui.components.BrandLogo
import com.example.ui.components.FirozaCard
import com.example.ui.theme.AppColors
import com.example.ui.viewmodel.TrackerUiState
import java.util.Locale

private enum class ChartMetric(val label: String) {
    QTY("পিস (Qty)"),
    AMOUNT("টাকা (৳)")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReportsScreen(
    state: TrackerUiState,
    onBack: () -> Unit,
    onOpenProfitLoss: () -> Unit = {},
    onOpenAnalytics: () -> Unit = {},
    onOpenCashBook: () -> Unit = {},
    onOpenBankReconciliation: () -> Unit = {}
) {
    val context = LocalContext.current
    val canViewPnl = state.hasPermission(AppPermission.VIEW_PROFIT_LOSS)
    var chartMetric by remember { mutableStateOf(ChartMetric.QTY) }
    val maxY = remember(state.targets, chartMetric) {
        if (chartMetric == ChartMetric.QTY) {
            state.targets.maxOfOrNull { maxOf(it.targetQty, it.achievedQty) }?.toFloat() ?: 0f
        } else {
            state.targets.maxOfOrNull { maxOf(it.targetAmount, it.achievedAmount) }?.toFloat() ?: 0f
        }
    }
    val chartMax = if (maxY <= 0f) 10f else maxY * 1.2f
    val brandsWithSales = kBrands.filter { state.salesForBrand(it.id).isNotEmpty() }
    val paymentMethodSummary = remember(state.dailySales) {
        state.dailySales.groupBy { it.paymentMethod.ifBlank { "নগদ" } }
            .mapValues { (_, list) ->
                Triple(list.size, list.sumOf { it.quantity }, list.sumOf { it.totalAmount })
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
                        text = "রিপোর্ট",
                        fontWeight = FontWeight.Bold,
                        fontSize = 19.sp,
                        color = AppColors.TextPrimary
                    )
                },
                actions = {
                    IconButton(
                        onClick = {
                            val summary = buildString {
                                appendLine("${state.shopProfile.shopName} — মাসিক ব্যবসার সারসংক্ষেপ (${state.shopProfile.activeMonth})")
                                appendLine("--------------------------------")
                                appendLine("টার্গেট অর্জন: ${Fmt.qty(state.totalAchievedQty)} / ${Fmt.qty(state.totalTargetQty)} পিস (${Fmt.taka(state.totalAchievedAmount)})")
                                appendLine("দৈনিক নগদ/কার্ড বিক্রি: ${state.totalDailySalesEntries} এন্ট্রি (${Fmt.qty(state.totalDailySalesQty)} পিস) — ${Fmt.taka(state.totalDailySalesAmount)}")
                                appendLine("ইনসেনটিভ নিয়ম: ${state.incentives.size} টি")
                                appendLine("ক্লেইম — অপেক্ষমাণ: ${Fmt.taka(state.totalPendingClaimsAmount)} | পরিশোধিত: ${Fmt.taka(state.totalPaidClaimsAmount)}")
                                if (canViewPnl) {
                                    val pnl = state.pnlSummary
                                    appendLine("প্রোডাক্ট লাভ: ${signedTakaStr(pnl.grossProductProfit)} | লিফটিং সমন্বয়: ${signedTakaStr(pnl.liftingUnlinkedNetContribution)} | অ্যাকশন নিট: ${signedTakaStr(pnl.actionDirectNet)}")
                                    appendLine("সর্বমোট নিট লাভ/লস: ${signedTakaStr(pnl.totalNetProfit)} (${Fmt.percent(pnl.totalProfitMarginPercent)})")
                                }
                                appendLine("কিস্তি বিক্রি: ${state.totalInstallmentSalesCount} টি")
                                appendLine("পার্টনার পাওনা: ${Fmt.taka(state.totalPartnerDue)} | ব্যাংকে এসেছে: ${Fmt.taka(state.totalPartnerReceived)} | বাকি: ${Fmt.taka(state.totalPartnerOutstanding)}")
                                if (state.overdueSettlementCount > 0) {
                                    append("মেয়াদোত্তীর্ণ কিস্তি সেটেলমেন্ট: ${state.overdueSettlementCount} টি")
                                }
                            }
                            runCatching {
                                val intent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_TEXT, summary)
                                }
                                context.startActivity(Intent.createChooser(intent, "রিপোর্ট শেয়ার করুন"))
                            }
                        },
                        modifier = Modifier.testTag("share_report_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Share,
                            contentDescription = "রিপোর্ট শেয়ার করুন",
                            tint = AppColors.TextPrimary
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
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilledTonalButton(
                        onClick = onOpenAnalytics,
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = AppColors.InfoSoft,
                            contentColor = AppColors.Info
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("reports_open_analytics_button")
                    ) {
                        Icon(Icons.Outlined.Analytics, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("অ্যানালিটিক্স", fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                    }
                    FilledTonalButton(
                        onClick = onOpenCashBook,
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = AppColors.SuccessSoft,
                            contentColor = AppColors.Success
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("reports_open_cashbook_button")
                    ) {
                        Icon(Icons.Outlined.AccountBalanceWallet, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("ক্যাশ বুক", fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                    }
                    FilledTonalButton(
                        onClick = onOpenBankReconciliation,
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = AppColors.PrimarySoft,
                            contentColor = AppColors.PrimaryDark
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("reports_open_reconciliation_button")
                    ) {
                        Icon(Icons.Outlined.AccountBalance, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("ব্যাংক মিলান", fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "টার্গেট বনাম অর্জন",
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 15.sp,
                        color = AppColors.TextPrimary
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        ChartMetric.entries.forEach { metric ->
                            FilterChip(
                                selected = chartMetric == metric,
                                onClick = { chartMetric = metric },
                                label = { Text(metric.label, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold) },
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

            item {
                FirozaCard {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp)
                    ) {
                        Canvas(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(220.dp)
                        ) {
                            val groupCount = kBrands.size
                            val groupWidth = size.width / groupCount
                            val barWidth = (groupWidth * 0.24f).coerceAtMost(28f)
                            val gap = barWidth * 0.28f

                            kBrands.forEachIndexed { i, brand ->
                                val target = state.targetForBrand(brand.id)
                                val centerX = groupWidth * i + groupWidth / 2f

                                val tVal = if (chartMetric == ChartMetric.QTY) {
                                    target.targetQty.toFloat()
                                } else {
                                    target.targetAmount.toFloat()
                                }
                                val aVal = if (chartMetric == ChartMetric.QTY) {
                                    target.achievedQty.toFloat()
                                } else {
                                    target.achievedAmount.toFloat()
                                }

                                val targetH = (tVal / chartMax) * size.height
                                val achievedH = (aVal / chartMax) * size.height

                                drawRoundRect(
                                    color = AppColors.Border,
                                    topLeft = Offset(centerX - barWidth - gap / 2f, size.height - targetH),
                                    size = Size(barWidth, targetH.coerceAtLeast(2f)),
                                    cornerRadius = CornerRadius(6f, 6f)
                                )
                                drawRoundRect(
                                    color = brand.color,
                                    topLeft = Offset(centerX + gap / 2f, size.height - achievedH),
                                    size = Size(barWidth, achievedH.coerceAtLeast(2f)),
                                    cornerRadius = CornerRadius(6f, 6f)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(modifier = Modifier.fillMaxWidth()) {
                            kBrands.forEach { brand ->
                                Text(
                                    text = brand.name.substringBefore(" "),
                                    fontSize = 9.sp,
                                    color = AppColors.TextSecondary,
                                    textAlign = TextAlign.Center,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }

            item {
                Text(
                    text = "ধূসর = টার্গেট, রঙিন = অর্জন • মোট অর্জন: " +
                        if (chartMetric == ChartMetric.QTY) {
                            "${Fmt.qty(state.totalAchievedQty)} / ${Fmt.qty(state.totalTargetQty)} পিস"
                        } else {
                            "${Fmt.taka(state.totalAchievedAmount)} / ${Fmt.taka(state.totalTargetAmount)}"
                        },
                    color = AppColors.TextSecondary,
                    fontSize = 13.sp
                )
            }

            item {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "দৈনিক বিক্রি সারসংক্ষেপ",
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 15.sp,
                    color = AppColors.TextPrimary
                )
                Spacer(modifier = Modifier.height(8.dp))
                FirozaCard {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        ReportLine("মোট বিক্রি এন্ট্রি", "${state.totalDailySalesEntries} টি")
                        ReportLine("মোট পিস বিক্রি", "${Fmt.qty(state.totalDailySalesQty)} পিস")
                        ReportLine("মোট বিক্রির টাকা", Fmt.taka(state.totalDailySalesAmount), bold = true)
                        if (paymentMethodSummary.isNotEmpty()) {
                            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp), color = AppColors.Border)
                            paymentMethodSummary.forEach { (method, stats) ->
                                ReportLine(
                                    label = "$method (${stats.first} টি • ${Fmt.qty(stats.second)} পিস)",
                                    value = Fmt.taka(stats.third)
                                )
                            }
                        }
                    }
                }
            }

            if (canViewPnl) {
                item {
                    val pnl = state.pnlSummary
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "প্রফিট ও লস (P&L) সারসংক্ষেপ",
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 15.sp,
                            color = AppColors.TextPrimary
                        )
                        FilledTonalButton(
                            onClick = onOpenProfitLoss,
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = AppColors.PrimarySoft,
                                contentColor = AppColors.PrimaryDark
                            )
                        ) {
                            Icon(Icons.Outlined.TrendingUp, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("বিস্তারিত P&L", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    FirozaCard(onClick = onOpenProfitLoss) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            ReportLine("মোট প্রোডাক্ট বিক্রি ও খরচ", "${Fmt.taka(pnl.totalSalesRevenue)} / ${Fmt.taka(pnl.totalProductCost)}")
                            ReportLine("প্রোডাক্ট বিক্রি লাভ", signedTakaStr(pnl.grossProductProfit))
                            ReportLine("লিফটিং ব্যাচ লাভ-ক্ষতি (${state.liftingBatches.size} টি)", signedTakaStr(pnl.totalLiftingSoldProfit))
                            ReportLine("অ্যাকশন ও অফার নিট (${state.offerActions.size} টি)", signedTakaStr(pnl.actionDirectNet))
                            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp), color = AppColors.Border)
                            ReportLine("সর্বমোট নিট লাভ / লস", "${signedTakaStr(pnl.totalNetProfit)} (${Fmt.percent(pnl.totalProfitMarginPercent)})", bold = true)
                        }
                    }
                }
            }

            item {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "ইনসেনটিভ ও ক্লেইম সারসংক্ষেপ",
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 15.sp,
                    color = AppColors.TextPrimary
                )
                Spacer(modifier = Modifier.height(8.dp))
                FirozaCard {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        ReportLine("মোট ইনসেনটিভ নিয়ম", "${state.incentives.size} টি")
                        ReportLine("অপেক্ষমাণ ক্লেইম (${state.pendingClaims} টি)", Fmt.taka(state.totalPendingClaimsAmount))
                        ReportLine("অনুমোদিত ক্লেইম", Fmt.taka(state.totalApprovedClaimsAmount))
                        ReportLine("পরিশোধিত ক্লেইম", Fmt.taka(state.totalPaidClaimsAmount), bold = true)
                    }
                }
            }

            item {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "কিস্তি বিক্রি — পার্টনার সেটেলমেন্ট রিপোর্ট",
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 15.sp,
                    color = AppColors.TextPrimary
                )
            }

            if (state.installmentSales.isEmpty()) {
                item {
                    Text(
                        text = "এখনো কোনো কিস্তি বিক্রি যোগ হয়নি। কিস্তি ট্যাব থেকে বিক্রি যোগ করলে পার্টনার অনুযায়ী পাওনা, ব্যাংকে প্রাপ্ত ও বাকি টাকার রিপোর্ট এখানে আসবে।",
                        color = AppColors.TextSecondary,
                        fontSize = 14.sp
                    )
                }
            } else {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        ReportLine("মোট কিস্তি বিক্রি", "${state.totalInstallmentSalesCount} টি")
                        ReportLine("ডাউন পেমেন্ট পাওয়া (সঙ্গে সঙ্গে)", Fmt.taka(state.totalDownPaymentReceived))
                        ReportLine("পার্টনারদের মোট পাওনা ছিল", Fmt.taka(state.totalPartnerDue))
                        ReportLine("ব্যাংকে এসেছে", Fmt.taka(state.totalPartnerReceived))
                        ReportLine("এখনো বাকি", Fmt.taka(state.totalPartnerOutstanding), bold = true)
                        ReportLine("মেয়াদোত্তীর্ণ বিক্রি", "${state.overdueSettlementCount} টি")
                    }
                }

                item {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "পার্টনার অনুযায়ী বাকি",
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = AppColors.TextPrimary
                    )
                }

                items(state.partnerIdsWithSales, key = { "report_partner_$it" }) { id ->
                    val sales = state.installmentSales.filter { it.partnerId == id }
                    val name = partnerNameFor(id, sales.first().customPartnerName)
                    val avgDays = state.averageSettlementDaysForPartner(id)
                    FirozaCard {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Text(
                                text = name,
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                                color = AppColors.TextPrimary
                            )
                            Text(
                                text = "${sales.size} টি বিক্রি • কোম্পানির কাছ থেকে মোট পাওনা ${Fmt.taka(state.receivableForPartner(id))} • ব্যাংকে এসেছে ${Fmt.taka(state.receivedForPartner(id))}",
                                fontSize = 13.5.sp
                            )
                            Text(
                                text = "এখনো বাকি: ${Fmt.taka(state.outstandingForPartner(id))}",
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 14.sp
                            )
                            if (avgDays != null) {
                                val avgStr = String.format(Locale.US, "%.1f", avgDays)
                                Text(
                                    text = "গড় সেটেলমেন্ট সময়: $avgStr দিন",
                                    color = AppColors.Info,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 13.sp
                                )
                            }
                            Text(
                                text = "আলাদা হিসাব — ডাউন পেমেন্ট পাওয়া: ${Fmt.taka(state.downPaymentForPartner(id))} (কোম্পানির জমার সঙ্গে মেশানো হয়নি)",
                                color = AppColors.TextSecondary,
                                fontSize = 13.sp
                            )
                        }
                    }
                }

                item {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "ব্র্যান্ড অনুযায়ী বাকি",
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = AppColors.TextPrimary
                    )
                }

                items(brandsWithSales, key = { "report_brand_${it.id}" }) { brand ->
                    FirozaCard {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            BrandLogo(brand = brand, size = 52.dp)
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = brand.name,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp,
                                    color = AppColors.TextPrimary
                                )
                                Text(
                                    text = "${state.salesForBrand(brand.id).size} টি কিস্তি বিক্রি",
                                    fontSize = 13.sp,
                                    color = AppColors.TextSecondary
                                )
                            }
                            Text(
                                text = Fmt.taka(state.outstandingForBrand(brand.id)),
                                fontWeight = FontWeight.ExtraBold,
                                color = AppColors.TextPrimary
                            )
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(12.dp)) }
        }
    }
}

@Composable
private fun ReportLine(label: String, value: String, bold: Boolean = false) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = label, color = AppColors.TextSecondary, fontSize = 14.sp)
        Text(
            text = value,
            fontWeight = if (bold) FontWeight.ExtraBold else FontWeight.SemiBold,
            fontSize = 14.sp,
            color = AppColors.TextPrimary
        )
    }
}
