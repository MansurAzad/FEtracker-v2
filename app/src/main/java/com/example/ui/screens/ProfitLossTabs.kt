package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.EventAvailable
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.PointOfSale
import androidx.compose.material.icons.outlined.TrendingDown
import androidx.compose.material.icons.outlined.TrendingUp
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.analytics.BrandPnLSummary
import com.example.core.analytics.LiftingPnL
import com.example.core.analytics.OfferActionPnL
import com.example.core.analytics.OverallPnLSummary
import com.example.core.analytics.PeriodPnLSummary
import com.example.core.analytics.ProductModelPnL
import com.example.core.analytics.SaleItemPnL
import com.example.core.analytics.SalePnLStatus
import com.example.core.constants.brandById
import com.example.core.constants.kBrands
import com.example.core.utils.Fmt
import com.example.data.model.LiftingStatus
import com.example.data.model.OfferAction
import com.example.data.model.OfferActionStatus
import com.example.ui.components.BrandLogo
import com.example.ui.components.EmptyState
import com.example.ui.components.FirozaCard
import com.example.ui.theme.AppColors
import kotlin.math.abs

enum class ProductPnLFilter(val labelBn: String) {
    ALL("সব"),
    PROFIT("লাভ"),
    LOSS("লস"),
    MISSING_COST("কেনা দাম নেই")
}

enum class LiftingPnLFilter(val labelBn: String) {
    ALL("সব"),
    PROFIT("লাভজনক"),
    LOSS("লস"),
    ACTIVE("চলমান")
}

enum class ActionPnLFilter(val labelBn: String) {
    ALL("সব"),
    IN_PROGRESS("চলমান"),
    ACHIEVED("অর্জিত"),
    MISSED("মিসড"),
    SETTLED("বোনাস প্রাপ্ত")
}

@Composable
fun PnLMetricRow(
    label: String,
    value: String,
    valueColor: Color = AppColors.TextPrimary,
    bold: Boolean = false
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            fontSize = 13.sp,
            color = AppColors.TextSecondary,
            modifier = Modifier.weight(1f)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = value,
            fontSize = 13.5.sp,
            fontWeight = if (bold) FontWeight.ExtraBold else FontWeight.SemiBold,
            color = valueColor
        )
    }
}

@Composable
fun SignedTakaBadge(amount: Double, suffix: String = "") {
    val isLoss = amount < -0.5
    val isProfit = amount > 0.5
    val color = when {
        isProfit -> AppColors.Success
        isLoss -> AppColors.Danger
        else -> AppColors.TextSecondary
    }
    val soft = when {
        isProfit -> AppColors.SuccessSoft
        isLoss -> AppColors.DangerSoft
        else -> AppColors.Background
    }
    val prefix = when {
        isProfit -> "+"
        isLoss -> "-"
        else -> ""
    }
    Surface(shape = RoundedCornerShape(99.dp), color = soft) {
        Text(
            text = "$prefix${Fmt.taka(abs(amount))}$suffix",
            color = color,
            fontWeight = FontWeight.Bold,
            fontSize = 12.sp,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun OverviewSummaryCards(
    summary: OverallPnLSummary,
    brandSummaries: List<BrandPnLSummary>,
    periodSummaries: List<PeriodPnLSummary>,
    selectedBrandSummary: BrandPnLSummary?,
    onJumpToMissingCost: () -> Unit,
    onSelectBrand: (String) -> Unit,
    onOpenBrand: (String) -> Unit,
    onAddLifting: (String?) -> Unit,
    onAddAction: (String?) -> Unit
) {
    if (selectedBrandSummary != null) {
        val brand = brandById(selectedBrandSummary.brandId)
        val netPos = selectedBrandSummary.netProfit >= 0.0
        FirozaCard(
            containerColor = if (netPos) AppColors.SuccessSoft else AppColors.DangerSoft
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    BrandLogo(brand = brand, size = 48.dp)
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${brand.name} — নিট লাভ / লস",
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            color = AppColors.TextPrimary
                        )
                        Text(
                            text = "মোট বিক্রি ${Fmt.qty(selectedBrandSummary.soldQty)} পিস • রেভিনিউ ${Fmt.taka(selectedBrandSummary.revenue)}",
                            fontSize = 12.5.sp,
                            color = AppColors.TextSecondary
                        )
                    }
                    SignedTakaBadge(selectedBrandSummary.netProfit)
                }
                HorizontalDivider(color = AppColors.Border)
                PnLMetricRow("প্রোডাক্ট লাভ / লস", signedTakaStr(selectedBrandSummary.productProfit), signedColor(selectedBrandSummary.productProfit))
                PnLMetricRow("অনুমোদিত ও পরিশোধিত ক্লেইম", signedTakaStr(selectedBrandSummary.approvedPaidClaims), signedColor(selectedBrandSummary.approvedPaidClaims))
                PnLMetricRow("লিফটিং রিবেট / খরচ সমন্বয়", signedTakaStr(selectedBrandSummary.liftingAdjustments), signedColor(selectedBrandSummary.liftingAdjustments))
                PnLMetricRow("অ্যাকশন ও অফার নিট", signedTakaStr(selectedBrandSummary.actionNet), signedColor(selectedBrandSummary.actionNet))
                PnLMetricRow(
                    "অ্যাকশন অবস্থা",
                    "অর্জিত ${selectedBrandSummary.achievedActionsCount} • চলমান ${selectedBrandSummary.activeActionsCount} • মিসড ${selectedBrandSummary.missedActionsCount}"
                )
                Spacer(modifier = Modifier.height(4.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilledTonalButton(
                        onClick = { onAddLifting(brand.id) },
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = AppColors.PrimarySoft,
                            contentColor = AppColors.PrimaryDark
                        ),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("+ লিফটিং", fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                    }
                    FilledTonalButton(
                        onClick = { onAddAction(brand.id) },
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = AppColors.InfoSoft,
                            contentColor = AppColors.Info
                        ),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("+ অ্যাকশন", fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = { onOpenBrand(brand.id) },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("ব্র্যান্ড পাতা", fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
        return
    }

    val isOverallProfit = summary.totalNetProfit >= 0.0
    val heroTint = if (isOverallProfit) AppColors.Success else AppColors.Danger
    val heroSoft = if (isOverallProfit) AppColors.SuccessSoft else AppColors.DangerSoft

    FirozaCard(
        containerColor = heroSoft,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("pnl_hero_summary_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(heroTint.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isOverallProfit) Icons.Outlined.TrendingUp else Icons.Outlined.TrendingDown,
                        contentDescription = null,
                        tint = heroTint,
                        modifier = Modifier.size(28.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isOverallProfit) "মোট নিট লাভ (Net Profit)" else "মোট নিট লস (Net Loss)",
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = AppColors.TextSecondary
                    )
                    Text(
                        text = signedTakaStr(summary.totalNetProfit),
                        fontSize = 24.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = heroTint
                    )
                }
                Surface(
                    shape = RoundedCornerShape(99.dp),
                    color = heroTint.copy(alpha = 0.14f)
                ) {
                    Text(
                        text = "মার্জিন ${Fmt.percent(summary.totalProfitMarginPercent)}",
                        color = heroTint,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }
            HorizontalDivider(color = heroTint.copy(alpha = 0.18f))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("মোট বিক্রি", fontSize = 12.sp, color = AppColors.TextSecondary)
                    Text(Fmt.taka(summary.totalSalesRevenue), fontWeight = FontWeight.Bold, fontSize = 14.sp, color = AppColors.TextPrimary)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text("কেনা ও খরচ", fontSize = 12.sp, color = AppColors.TextSecondary)
                    Text(Fmt.taka(summary.totalProductCost), fontWeight = FontWeight.Bold, fontSize = 14.sp, color = AppColors.TextPrimary)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text("হাতে আসা EMI লাভ", fontSize = 12.sp, color = AppColors.TextSecondary)
                    Text(
                        signedTakaStr(summary.installmentRealizedProfit),
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        color = signedColor(summary.installmentRealizedProfit)
                    )
                }
            }
        }
    }

    if (summary.missingCostEntriesCount > 0) {
        Spacer(modifier = Modifier.height(10.dp))
        FirozaCard(
            containerColor = AppColors.WarningSoft,
            onClick = onJumpToMissingCost,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("pnl_missing_cost_banner")
        ) {
            Row(
                modifier = Modifier.padding(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Outlined.WarningAmber,
                    contentDescription = null,
                    tint = AppColors.Warning,
                    modifier = Modifier.size(26.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${summary.missingCostEntriesCount} টি বিক্রিতে এখনো কেনা দাম বসানো হয়নি",
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.5.sp,
                        color = AppColors.Warning
                    )
                    Text(
                        text = "সঠিক লাভ-ক্ষতি দেখতে ট্যাপ করে প্রতিটি প্রোডাক্টের কেনা দাম বা লিফটিং ব্যাচ যুক্ত করুন।",
                        fontSize = 12.sp,
                        color = AppColors.TextPrimary
                    )
                }
                Icon(Icons.Outlined.ChevronRight, contentDescription = null, tint = AppColors.Warning)
            }
        }
    }

    Spacer(modifier = Modifier.height(10.dp))
    FirozaCard {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "লাভ-ক্ষতির পূর্ণ হিসাব (ব্রেকডাউন)",
                fontWeight = FontWeight.ExtraBold,
                fontSize = 15.5.sp,
                color = AppColors.TextPrimary
            )
            PnLMetricRow(
                "দৈনিক বিক্রি লাভ (${Fmt.taka(summary.totalDailySalesRevenue)} বিক্রি)",
                signedTakaStr(summary.dailySalesProfit),
                signedColor(summary.dailySalesProfit)
            )
            PnLMetricRow(
                "কিস্তি (EMI) বিক্রি লাভ (${Fmt.taka(summary.totalInstallmentRevenue)} বিক্রি)",
                signedTakaStr(summary.installmentProfit),
                signedColor(summary.installmentProfit)
            )
            PnLMetricRow(
                "অনুমোদিত / পরিশোধিত ক্লেইম",
                signedTakaStr(summary.approvedPaidClaimsBonus),
                signedColor(summary.approvedPaidClaimsBonus)
            )
            PnLMetricRow(
                "লিফটিং সমন্বয় (রিবেট, সরাসরি বিক্রি, প্রাইস ড্রপ)",
                signedTakaStr(summary.liftingUnlinkedNetContribution),
                signedColor(summary.liftingUnlinkedNetContribution)
            )
            PnLMetricRow(
                "অ্যাকশন ও অফার নিট (বোনাস - খরচ)",
                signedTakaStr(summary.actionDirectNet),
                signedColor(summary.actionDirectNet)
            )
            HorizontalDivider(color = AppColors.Border)
            PnLMetricRow(
                "সর্বমোট নিট লাভ / লস",
                signedTakaStr(summary.totalNetProfit),
                signedColor(summary.totalNetProfit),
                bold = true
            )
            if (summary.pendingClaimsPotential > 0.0) {
                PnLMetricRow(
                    "অপেক্ষমাণ ক্লেইম (সম্ভাব্য আয়)",
                    Fmt.taka(summary.pendingClaimsPotential),
                    AppColors.Warning
                )
            }
        }
    }

    Spacer(modifier = Modifier.height(10.dp))
    BrandProfitBarChartCard(brandSummaries = brandSummaries)

    Spacer(modifier = Modifier.height(12.dp))
    Text(
        text = "মাস শেষে / পিরিয়ড অনুযায়ী লাভ-ক্ষতি ও অ্যাকশন",
        fontWeight = FontWeight.ExtraBold,
        fontSize = 16.sp,
        color = AppColors.TextPrimary
    )
    Spacer(modifier = Modifier.height(8.dp))
    if (periodSummaries.isEmpty()) {
        EmptyState(
            title = "এখনো মাসিক P&L ডেটা নেই",
            subtitle = "কেনা দামসহ বিক্রি, লিফটিং বা অফার অ্যাকশন যোগ করলে মাস শেষের পূর্ণ রিপোর্ট এখানে দেখাবে।"
        )
    } else {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            periodSummaries.forEach { period ->
                PeriodPnLCard(period = period)
            }
        }
    }

    Spacer(modifier = Modifier.height(12.dp))
    Text(
        text = "ব্র্যান্ড অনুযায়ী লাভ-ক্ষতি সারসংক্ষেপ",
        fontWeight = FontWeight.ExtraBold,
        fontSize = 16.sp,
        color = AppColors.TextPrimary
    )
    Spacer(modifier = Modifier.height(8.dp))
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        brandSummaries.forEach { bSum ->
            val brand = brandById(bSum.brandId)
            FirozaCard(onClick = { onSelectBrand(brand.id) }) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    BrandLogo(brand = brand, size = 46.dp)
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = brand.name,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            color = AppColors.TextPrimary
                        )
                        Text(
                            text = "${Fmt.qty(bSum.soldQty)} পিস বিক্রি • অর্জিত ${bSum.achievedActionsCount} / চলমান ${bSum.activeActionsCount} / মিসড ${bSum.missedActionsCount} অ্যাকশন",
                            fontSize = 12.sp,
                            color = AppColors.TextSecondary
                        )
                        if (bSum.missingCostCount > 0) {
                            Text(
                                text = "${bSum.missingCostCount} টি বিক্রিতে কেনা দাম বাকি",
                                fontSize = 11.5.sp,
                                color = AppColors.Warning,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                    SignedTakaBadge(bSum.netProfit)
                }
            }
        }
    }
}

@Composable
private fun BrandProfitBarChartCard(brandSummaries: List<BrandPnLSummary>) {
    val maxAbs = brandSummaries.maxOfOrNull { abs(it.netProfit) }?.toFloat()?.coerceAtLeast(1000f) ?: 1000f
    FirozaCard {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Text(
                text = "ব্র্যান্ড অনুযায়ী লাভ বনাম লস চার্ট",
                fontWeight = FontWeight.ExtraBold,
                fontSize = 15.sp,
                color = AppColors.TextPrimary
            )
            Spacer(modifier = Modifier.height(10.dp))
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(170.dp)
            ) {
                val midY = size.height / 2f
                drawLine(
                    color = AppColors.Border,
                    start = Offset(0f, midY),
                    end = Offset(size.width, midY),
                    strokeWidth = 2f
                )
                val count = brandSummaries.size.coerceAtLeast(1)
                val slotW = size.width / count
                val barW = (slotW * 0.44f).coerceAtMost(34f)

                brandSummaries.forEachIndexed { idx, summary ->
                    val cx = slotW * idx + slotW / 2f
                    val frac = (abs(summary.netProfit).toFloat() / maxAbs).coerceIn(0f, 1f)
                    val barH = (frac * (midY - 8f)).coerceAtLeast(if (abs(summary.netProfit) > 0.5) 6f else 2f)
                    val isProfit = summary.netProfit >= 0.0
                    val topY = if (isProfit) midY - barH else midY
                    val color = when {
                        summary.netProfit > 0.5 -> AppColors.Success
                        summary.netProfit < -0.5 -> AppColors.Danger
                        else -> AppColors.Border
                    }
                    drawRoundRect(
                        color = color,
                        topLeft = Offset(cx - barW / 2f, topY),
                        size = Size(barW, barH),
                        cornerRadius = CornerRadius(6f, 6f)
                    )
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            Row(modifier = Modifier.fillMaxWidth()) {
                brandSummaries.forEach { summary ->
                    Text(
                        text = brandById(summary.brandId).name.substringBefore(" "),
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

@Composable
private fun PeriodPnLCard(period: PeriodPnLSummary) {
    FirozaCard {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Outlined.EventAvailable,
                        contentDescription = null,
                        tint = AppColors.PrimaryDark,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = period.monthLabelBn,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 15.sp,
                        color = AppColors.TextPrimary
                    )
                }
                SignedTakaBadge(period.netProfit)
            }
            Text(
                text = "বিক্রি ${Fmt.qty(period.soldQty)} পিস (${Fmt.taka(period.revenue)}) • কেনা খরচ ${Fmt.taka(period.cost)}",
                fontSize = 12.5.sp,
                color = AppColors.TextSecondary
            )
            PnLMetricRow("প্রোডাক্ট লাভ", signedTakaStr(period.productProfit), signedColor(period.productProfit))
            PnLMetricRow("ক্লেইম + লিফটিং সমন্বয়", signedTakaStr(period.approvedPaidClaims + period.liftingNetAdjustment), signedColor(period.approvedPaidClaims + period.liftingNetAdjustment))
            PnLMetricRow("অ্যাকশন / অফার নিট", signedTakaStr(period.actionNet), signedColor(period.actionNet))
            if (period.totalActions > 0) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = AppColors.PrimarySoft
                ) {
                    Text(
                        text = "মাস শেষের অ্যাকশন: মোট ${period.totalActions} টি • অর্জিত ${period.achievedActions} টি • মিসড ${period.missedActions} টি",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = AppColors.PrimaryDark,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun ProductModelPnLCard(model: ProductModelPnL) {
    val brand = brandById(model.brandId)
    FirozaCard {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                BrandLogo(brand = brand, size = 46.dp)
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = model.modelName,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.5.sp,
                        color = AppColors.TextPrimary
                    )
                    Text(
                        text = "${brand.name} • মোট ${model.totalQty} পিস (নগদ ${model.dailyQty}, কিস্তি ${model.emiQty})",
                        fontSize = 12.5.sp,
                        color = AppColors.TextSecondary
                    )
                }
                if (model.hasCostTracking) {
                    SignedTakaBadge(model.netProfit)
                } else {
                    Surface(shape = RoundedCornerShape(99.dp), color = AppColors.WarningSoft) {
                        Text(
                            text = "কেনা দাম নেই",
                            color = AppColors.Warning,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }
            HorizontalDivider(color = AppColors.Border)
            PnLMetricRow("মোট বিক্রি মূল্য", Fmt.taka(model.totalRevenue))
            if (model.hasCostTracking) {
                PnLMetricRow("মোট কেনা ও খরচ (${model.costTrackedQty} পিস)", Fmt.taka(model.totalCost))
                PnLMetricRow(
                    "প্রতি পিসে গড় লাভ / মার্জিন",
                    "${signedTakaStr(model.avgProfitPerUnit)} (${Fmt.percent(model.marginPercent)})",
                    signedColor(model.netProfit)
                )
            }
            if (model.missingCostQty > 0) {
                Text(
                    text = "সতর্কতা: ${model.missingCostQty} পিসের কেনা দাম নেই — \"প্রতিটি বিক্রি\" ভিউ থেকে বসান।",
                    fontSize = 11.5.sp,
                    color = AppColors.Warning,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
fun SaleItemPnLCard(
    item: SaleItemPnL,
    onClick: () -> Unit
) {
    val brand = brandById(item.brandId)
    FirozaCard(onClick = onClick) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                BrandLogo(brand = brand, size = 44.dp)
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.model.ifBlank { brand.name },
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = AppColors.TextPrimary
                    )
                    val typeTag = if (item.isInstallment) "কিস্তি" else "নগদ/কার্ড"
                    Text(
                        text = "$typeTag • ${item.quantity} পিস • ${Fmt.date(item.dateMillis)}${if (item.customerName.isNotBlank()) " • ${item.customerName}" else ""}",
                        fontSize = 12.sp,
                        color = AppColors.TextSecondary
                    )
                }
                when (item.status) {
                    SalePnLStatus.MISSING_COST -> {
                        Surface(shape = RoundedCornerShape(99.dp), color = AppColors.WarningSoft) {
                            Text(
                                text = "কেনা দাম নেই",
                                color = AppColors.Warning,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                    else -> SignedTakaBadge(item.netProfit)
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("বিক্রি: ${Fmt.taka(item.revenue)}", fontSize = 12.5.sp, color = AppColors.TextPrimary)
                if (item.status != SalePnLStatus.MISSING_COST) {
                    Text("খরচ: ${Fmt.taka(item.totalCost)}", fontSize = 12.5.sp, color = AppColors.TextSecondary)
                    Text(
                        text = Fmt.percent(item.marginPercent),
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = signedColor(item.netProfit)
                    )
                } else {
                    Text(
                        text = "ট্যাপ করে কেনা দাম বসান →",
                        fontSize = 12.sp,
                        color = AppColors.Primary,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            if (item.isInstallment && item.status != SalePnLStatus.MISSING_COST) {
                Text(
                    text = "হাতে আসা টাকা: ${Fmt.taka(item.realizedCashIn)} • হাতে আসা লাভ/লস: ${signedTakaStr(item.realizedProfit)}",
                    fontSize = 11.5.sp,
                    color = signedColor(item.realizedProfit)
                )
            }
        }
    }
}

@Composable
fun LiftingPnLCard(
    pnl: LiftingPnL,
    linkedActionTitle: String?,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onAddSale: (isInstallment: Boolean) -> Unit
) {
    val batch = pnl.batch
    val brand = brandById(batch.brandId)
    val statusColor = when (batch.status) {
        LiftingStatus.active -> AppColors.Info
        LiftingStatus.completed -> AppColors.Success
        LiftingStatus.closedLoss -> AppColors.Danger
    }
    val statusSoft = when (batch.status) {
        LiftingStatus.active -> AppColors.InfoSoft
        LiftingStatus.completed -> AppColors.SuccessSoft
        LiftingStatus.closedLoss -> AppColors.DangerSoft
    }

    FirozaCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("lifting_card_${batch.id}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                BrandLogo(brand = brand, size = 48.dp)
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = batch.title,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 15.5.sp,
                        color = AppColors.TextPrimary
                    )
                    val meta = buildString {
                        append(brand.name)
                        if (batch.modelName.isNotBlank()) append(" • ${batch.modelName}")
                        if (batch.supplierName.isNotBlank()) append(" • ${batch.supplierName}")
                    }
                    Text(meta, fontSize = 12.5.sp, color = AppColors.TextSecondary)
                    Text(Fmt.date(batch.liftingDateMillis), fontSize = 11.5.sp, color = AppColors.TextSecondary)
                }
                Surface(shape = RoundedCornerShape(99.dp), color = statusSoft) {
                    Text(
                        text = batch.status.labelBn,
                        color = statusColor,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                    )
                }
            }

            if (!linkedActionTitle.isNullOrBlank()) {
                Surface(shape = RoundedCornerShape(10.dp), color = AppColors.PrimarySoft) {
                    Text(
                        text = "লিংকড অ্যাকশন: $linkedActionTitle",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = AppColors.PrimaryDark,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("লিফটিং: ${batch.liftedQty} পিস", fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                Text("বিক্রি: ${pnl.totalSoldQty} পিস (লিংকড ${pnl.linkedSoldQty})", fontSize = 12.5.sp, color = AppColors.Success, fontWeight = FontWeight.SemiBold)
                Text("স্টক বাকি: ${pnl.remainingQty} পিস", fontSize = 12.5.sp, color = AppColors.Warning, fontWeight = FontWeight.SemiBold)
            }

            HorizontalDivider(color = AppColors.Border)
            PnLMetricRow("মোট নিট বিনিয়োগ (কেনা + খরচ - রিবেট)", Fmt.taka(batch.netInvestment))
            PnLMetricRow("প্রতি পিস কার্যকর কেনা দাম", Fmt.taka(batch.effectiveUnitCost))
            PnLMetricRow("মোট বিক্রি আয় (${pnl.totalSoldQty} পিস)", Fmt.taka(pnl.totalRevenue))
            if (batch.instantRebate > 0.0 || batch.claimedBonus > 0.0) {
                PnLMetricRow("রিবেট ও বোনাস প্রাপ্তি", "+${Fmt.taka(batch.instantRebate + batch.claimedBonus)}", AppColors.Success)
            }
            if (batch.extraExpense > 0.0 || batch.priceDropLoss > 0.0) {
                PnLMetricRow("অতিরিক্ত খরচ + প্রাইস ড্রপ/ড্যামেজ", "-${Fmt.taka(batch.extraExpense + batch.priceDropLoss)}", AppColors.Danger)
            }

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = if (pnl.soldUnitsNetProfit >= 0.0) AppColors.SuccessSoft else AppColors.DangerSoft
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    PnLMetricRow(
                        "বিক্রিত পিসে লাভ / লস",
                        signedTakaStr(pnl.soldUnitsNetProfit),
                        signedColor(pnl.soldUnitsNetProfit),
                        bold = true
                    )
                    PnLMetricRow(
                        "ব্যাচ ক্যাশফ্লো (নগদ ওঠা - বিনিয়োগ)",
                        signedTakaStr(pnl.batchCashflowNet),
                        signedColor(pnl.batchCashflowNet)
                    )
                    PnLMetricRow(
                        "বাকি স্টকের আনুমানিক দাম + সম্ভাব্য লাভ",
                        "${Fmt.taka(pnl.remainingStockValue)} (ROI ${Fmt.percent(pnl.roiPercent)})",
                        AppColors.TextPrimary
                    )
                }
            }

            if (batch.note.isNotBlank()) {
                Text(batch.note, fontSize = 12.sp, color = AppColors.TextSecondary)
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilledTonalButton(
                    onClick = { onAddSale(false) },
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = AppColors.SuccessSoft,
                        contentColor = AppColors.Success
                    )
                ) {
                    Icon(Icons.Outlined.PointOfSale, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("+ নগদ বিক্রি", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
                FilledTonalButton(
                    onClick = { onAddSale(true) },
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = AppColors.InfoSoft,
                        contentColor = AppColors.Info
                    )
                ) {
                    Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("+ কিস্তি", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
                OutlinedButton(
                    onClick = onEdit,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Icon(Icons.Outlined.Edit, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("এডিট", fontSize = 12.sp)
                }
                IconButton(onClick = onDelete) {
                    Icon(Icons.Outlined.Delete, contentDescription = "লিফটিং মুছুন", tint = AppColors.Danger)
                }
            }
        }
    }
}

@Composable
fun OfferActionPnLCard(
    pnl: OfferActionPnL,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onUpdateStatus: (OfferActionStatus) -> Unit
) {
    val action = pnl.action
    val brand = brandById(action.brandId)
    val statusColor = when (action.status) {
        OfferActionStatus.inProgress -> AppColors.Info
        OfferActionStatus.achieved -> AppColors.Success
        OfferActionStatus.settled -> AppColors.PrimaryDark
        OfferActionStatus.missed -> AppColors.Danger
    }
    val statusSoft = when (action.status) {
        OfferActionStatus.inProgress -> AppColors.InfoSoft
        OfferActionStatus.achieved -> AppColors.SuccessSoft
        OfferActionStatus.settled -> AppColors.PrimarySoft
        OfferActionStatus.missed -> AppColors.DangerSoft
    }

    FirozaCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("action_card_${action.id}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                BrandLogo(brand = brand, size = 48.dp)
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = action.title,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 15.5.sp,
                        color = AppColors.TextPrimary
                    )
                    val dateRange = buildString {
                        append(brand.name)
                        append(" • ${action.category.labelBn}")
                        if (action.periodLabel.isNotBlank()) append(" • ${action.periodLabel}")
                    }
                    Text(dateRange, fontSize = 12.sp, color = AppColors.TextSecondary)
                    val endTxt = action.endDateMillis?.let { " → ${Fmt.date(it)}" } ?: ""
                    Text("${Fmt.date(action.startDateMillis)}$endTxt", fontSize = 11.5.sp, color = AppColors.TextSecondary)
                }
                Surface(shape = RoundedCornerShape(99.dp), color = statusSoft) {
                    Text(
                        text = action.status.labelBn,
                        color = statusColor,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                    )
                }
            }

            if (action.targetQty > 0 || action.targetAmount > 0.0) {
                LinearProgressIndicator(
                    progress = { pnl.qtyProgress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(99.dp)),
                    color = statusColor,
                    trackColor = statusColor.copy(alpha = 0.14f),
                    strokeCap = StrokeCap.Round
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = if (action.targetQty > 0) {
                            "অর্জন: ${pnl.effectiveAchievedQty} / ${action.targetQty} পিস"
                        } else {
                            "অর্জন: ${Fmt.taka(pnl.effectiveAchievedAmount)} / ${Fmt.taka(action.targetAmount)}"
                        },
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = AppColors.TextPrimary
                    )
                    Text(
                        text = Fmt.percent(pnl.achievementPercent),
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = statusColor
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = statusSoft
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(
                        text = "অ্যাকশন ও মাস শেষের অবস্থা:",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = statusColor
                    )
                    Text(
                        text = pnl.outcomeSummaryBn,
                        fontSize = 13.sp,
                        color = AppColors.TextPrimary,
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            HorizontalDivider(color = AppColors.Border)
            if (pnl.linkedLiftingsCount > 0) {
                PnLMetricRow(
                    "লিংকড লিফটিং ও বিক্রি (${pnl.linkedLiftingsCount} টি ব্যাচ)",
                    "লিফটিং ${pnl.linkedLiftedQty} • বিক্রি ${pnl.linkedSoldQty} পিস"
                )
            }
            PnLMetricRow("প্রত্যাশিত বোনাস / রিওয়ার্ড", Fmt.taka(action.expectedRewardAmount))
            PnLMetricRow("প্রাপ্ত বোনাস", Fmt.taka(action.receivedRewardAmount), AppColors.Success)
            if (pnl.rewardPending > 0.0) {
                PnLMetricRow("বোনাস এখনো বাকি", Fmt.taka(pnl.rewardPending), AppColors.Warning)
            }
            if (action.actionCost > 0.0) {
                PnLMetricRow("অ্যাকশন / প্রোমো খরচ", "-${Fmt.taka(action.actionCost)}", AppColors.Danger)
            }
            PnLMetricRow(
                "অ্যাকশন ও লিংকড সেলসসহ মোট লাভ / লস",
                signedTakaStr(pnl.combinedActionNetProfit),
                signedColor(pnl.combinedActionNetProfit),
                bold = true
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                OfferActionStatus.entries.forEach { st ->
                    FilterChip(
                        selected = action.status == st,
                        onClick = { onUpdateStatus(st) },
                        label = { Text(st.labelBn, fontSize = 11.sp, fontWeight = FontWeight.SemiBold) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = statusSoft,
                            selectedLabelColor = statusColor
                        ),
                        border = null
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = onEdit,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Icon(Icons.Outlined.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("এডিট", fontSize = 12.5.sp)
                }
                Spacer(modifier = Modifier.width(6.dp))
                IconButton(onClick = onDelete) {
                    Icon(Icons.Outlined.Delete, contentDescription = "অ্যাকশন মুছুন", tint = AppColors.Danger)
                }
            }
        }
    }
}

fun signedTakaStr(v: Double): String = when {
    v > 0.5 -> "+${Fmt.taka(v)}"
    v < -0.5 -> "-${Fmt.taka(abs(v))}"
    else -> Fmt.taka(0.0)
}

fun signedColor(v: Double): Color = when {
    v > 0.5 -> AppColors.Success
    v < -0.5 -> AppColors.Danger
    else -> AppColors.TextSecondary
}
