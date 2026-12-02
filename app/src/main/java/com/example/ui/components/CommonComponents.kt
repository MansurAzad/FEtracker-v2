package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Inbox
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.constants.BrandInfo
import com.example.core.constants.brandById
import com.example.core.constants.partnerById
import com.example.core.constants.partnerNameFor
import com.example.core.utils.Fmt
import com.example.data.model.BrandTarget
import com.example.data.model.DailySale
import com.example.data.model.InstallmentSale
import com.example.data.model.SettlementStatus
import com.example.ui.theme.AppColors

fun settlementColor(status: SettlementStatus): Color = when (status) {
    SettlementStatus.received -> AppColors.Success
    SettlementStatus.partial -> AppColors.Info
    SettlementStatus.overdue -> AppColors.Danger
    SettlementStatus.pending -> AppColors.Warning
}

@Composable
fun BrandLogo(
    brand: BrandInfo,
    size: Dp = 54.dp,
    modifier: Modifier = Modifier
) {
    Image(
        painter = painterResource(id = brand.logoRes),
        contentDescription = brand.name,
        contentScale = ContentScale.Fit,
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(size * 0.26f))
    )
}

@Composable
fun FirozaCard(
    modifier: Modifier = Modifier,
    containerColor: Color = AppColors.Surface,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(20.dp)
    val colors = CardDefaults.cardColors(containerColor = containerColor)
    val border = BorderStroke(1.dp, AppColors.Border)
    if (onClick != null) {
        Card(
            onClick = onClick,
            modifier = modifier,
            shape = shape,
            colors = colors,
            border = border,
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
            content = content
        )
    } else {
        Card(
            modifier = modifier,
            shape = shape,
            colors = colors,
            border = border,
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
            content = content
        )
    }
}

@Composable
fun StatCard(
    title: String,
    value: String,
    icon: ImageVector,
    color: Color,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null
) {
    FirozaCard(modifier = modifier, onClick = onClick) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(color.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = color,
                    modifier = Modifier.size(28.dp)
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontSize = 17.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = AppColors.TextPrimary
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.bodySmall.copy(
                    fontSize = 12.sp,
                    color = AppColors.TextSecondary
                ),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun BrandCard(
    brand: BrandInfo,
    target: BrandTarget,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onQuickIncrement: (() -> Unit)? = null
) {
    FirozaCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("brand_card_${brand.id}"),
        onClick = onClick
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                BrandLogo(brand = brand, size = 58.dp)
                Spacer(modifier = Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = brand.name,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.5.sp,
                        color = AppColors.TextPrimary
                    )
                    Text(
                        text = "${brand.nameBn} • ${brand.tagline}",
                        fontSize = 12.5.sp,
                        color = AppColors.TextSecondary
                    )
                }
                Text(
                    text = Fmt.percent((target.progress * 100f).toDouble()),
                    color = brand.color,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 15.5.sp
                )
            }
            Spacer(modifier = Modifier.height(14.dp))
            LinearProgressIndicator(
                progress = { target.progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(99.dp)),
                color = brand.color,
                trackColor = brand.color.copy(alpha = 0.14f),
                strokeCap = StrokeCap.Round
            )
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "টার্গেট: ${Fmt.qty(target.targetQty)}  •  অর্জন: ${Fmt.qty(target.achievedQty)}  •  বাকি: ${Fmt.qty(target.remainingQty)}",
                    fontSize = 13.sp,
                    color = AppColors.TextPrimary,
                    modifier = Modifier.weight(1f)
                )
                if (onQuickIncrement != null) {
                    Spacer(modifier = Modifier.width(8.dp))
                    FilledTonalButton(
                        onClick = onQuickIncrement,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = brand.color.copy(alpha = 0.12f),
                            contentColor = brand.color
                        ),
                        modifier = Modifier
                            .height(34.dp)
                            .testTag("quick_inc_${brand.id}")
                    ) {
                        Text("+১ পিস", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
fun InstallmentCard(
    sale: InstallmentSale,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val brand = brandById(sale.brandId)
    val partner = partnerById(sale.partnerId)
    val status = sale.status()
    val statusCol = settlementColor(status)
    val progress = if (sale.partnerDue == 0.0) {
        1f
    } else {
        (sale.partnerReceived / sale.partnerDue).toFloat().coerceIn(0f, 1f)
    }

    FirozaCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("installment_card_${sale.id}"),
        onClick = onClick
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                BrandLogo(brand = brand, size = 52.dp)
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = sale.model,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        color = AppColors.TextPrimary
                    )
                    Text(
                        text = "${sale.customerName} • ${partnerNameFor(sale.partnerId, sale.customPartnerName)}",
                        fontSize = 13.5.sp,
                        color = AppColors.TextSecondary
                    )
                }
                Surface(
                    shape = RoundedCornerShape(99.dp),
                    color = statusCol.copy(alpha = 0.12f)
                ) {
                    Text(
                        text = status.labelBn,
                        color = statusCol,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(99.dp)),
                color = partner.color,
                trackColor = partner.color.copy(alpha = 0.15f),
                strokeCap = StrokeCap.Round
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = "মোট ${Fmt.taka(sale.totalPrice)} • ডাউন ${Fmt.taka(sale.downPayment)} " +
                    "• ব্যাংকে এসেছে ${Fmt.taka(sale.partnerReceived)} " +
                    "• বাকি ${Fmt.taka(sale.partnerOutstanding)}",
                fontSize = 13.sp,
                color = AppColors.TextPrimary
            )
            Spacer(modifier = Modifier.height(4.dp))
            val expPart = sale.expectedSettlementDateMillis?.let {
                " • সম্ভাব্য জমা: ${Fmt.date(it)}"
            } ?: ""
            Text(
                text = "বিক্রি: ${Fmt.date(sale.saleDateMillis)} • ${sale.daysSinceSale()} দিন হয়েছে$expPart",
                fontSize = 12.sp,
                color = AppColors.TextSecondary
            )
            if (sale.hasCostData) {
                Spacer(modifier = Modifier.height(6.dp))
                val isProfit = sale.netProfit >= 0.0
                val pnlColor = if (isProfit) AppColors.Success else AppColors.Danger
                val pnlSoft = if (isProfit) AppColors.SuccessSoft else AppColors.DangerSoft
                Surface(
                    shape = RoundedCornerShape(99.dp),
                    color = pnlSoft
                ) {
                    Text(
                        text = if (isProfit) {
                            "লাভ +${Fmt.taka(sale.netProfit)} (${Fmt.percent(sale.profitMarginPercent)})"
                        } else {
                            "লস -${Fmt.taka(kotlin.math.abs(sale.netProfit))}"
                        },
                        color = pnlColor,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun DailySaleCard(
    sale: DailySale,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val brand = brandById(sale.brandId)
    FirozaCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("daily_sale_card_${sale.id}"),
        onClick = onClick
    ) {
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
                    text = sale.model,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    color = AppColors.TextPrimary
                )
                val customerPart = if (sale.customerName.isNotBlank()) " • ${sale.customerName}" else ""
                Text(
                    text = "${brand.name} • ${Fmt.qty(sale.quantity)} পিস • ${sale.paymentMethod}$customerPart",
                    fontSize = 13.sp,
                    color = AppColors.TextSecondary
                )
                val imeiPart = if (sale.imei.isNotBlank()) " • IMEI: ${sale.imei}" else ""
                Text(
                    text = "${Fmt.date(sale.saleDateMillis)}$imeiPart",
                    fontSize = 12.sp,
                    color = AppColors.TextSecondary
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = Fmt.taka(sale.totalAmount),
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 15.5.sp,
                    color = AppColors.PrimaryDark
                )
                Surface(
                    shape = RoundedCornerShape(99.dp),
                    color = AppColors.SuccessSoft
                ) {
                    Text(
                        text = sale.paymentMethod,
                        color = AppColors.Success,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
                if (sale.hasCostData) {
                    Spacer(modifier = Modifier.height(4.dp))
                    val isProfit = sale.netProfit >= 0.0
                    val pnlColor = if (isProfit) AppColors.Success else AppColors.Danger
                    val pnlSoft = if (isProfit) AppColors.SuccessSoft else AppColors.DangerSoft
                    Surface(
                        shape = RoundedCornerShape(99.dp),
                        color = pnlSoft
                    ) {
                        Text(
                            text = if (isProfit) {
                                "লাভ +${Fmt.taka(sale.netProfit)}"
                            } else {
                                "লস -${Fmt.taka(kotlin.math.abs(sale.netProfit))}"
                            },
                            color = pnlColor,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun EmptyState(
    title: String,
    subtitle: String,
    icon: ImageVector = Icons.Outlined.Inbox,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(32.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(AppColors.PrimarySoft)
                    .padding(22.dp),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = AppColors.Primary,
                    modifier = Modifier.size(44.dp)
                )
            }
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = title,
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
                color = AppColors.TextPrimary,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = subtitle,
                color = AppColors.TextSecondary,
                fontSize = 14.sp,
                textAlign = TextAlign.Center
            )
        }
    }
}
