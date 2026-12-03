package com.example.ui.screens

import android.content.Intent
import android.net.Uri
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import androidx.compose.material.icons.outlined.Receipt
import com.example.core.constants.brandById
import com.example.core.constants.partnerById
import com.example.core.constants.partnerNameFor
import com.example.core.security.AppPermission
import com.example.core.utils.Fmt
import com.example.core.utils.ReceiptGenerator
import com.example.data.model.SettlementReceipt
import com.example.ui.components.BrandLogo
import com.example.ui.components.FirozaCard
import com.example.ui.components.settlementColor
import com.example.ui.theme.AppColors
import com.example.ui.viewmodel.TrackerUiState
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InstallmentDetailScreen(
    saleId: String,
    state: TrackerUiState,
    onBack: () -> Unit,
    onEditSale: (String) -> Unit,
    onDeleteSale: (String) -> Unit,
    onRecordReceipt: (String) -> Unit,
    onDeleteReceipt: (saleId: String, receiptId: String) -> Unit,
    onOpenPartners: () -> Unit
) {
    val sale = state.installmentSales.firstOrNull { it.id == saleId }
    val canViewPnl = state.hasPermission(AppPermission.VIEW_PROFIT_LOSS)
    val canEditDelete = state.hasPermission(AppPermission.EDIT_DELETE_SALES)
    val canRecordReceipt = state.hasPermission(AppPermission.MANAGE_SALES)
    val context = LocalContext.current
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var pendingDeleteReceipt by remember { mutableStateOf<SettlementReceipt?>(null) }

    if (sale == null) {
        Scaffold(
            containerColor = AppColors.Background,
            topBar = {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = AppColors.Background),
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                                contentDescription = stringResource(R.string.cd_back)
                            )
                        }
                    },
                    title = { Text("কিস্তি বিক্রি") }
                )
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                Text("এই বিক্রিটি আর নেই", color = AppColors.TextSecondary)
            }
        }
        return
    }

    val brand = brandById(sale.brandId)
    val partner = partnerById(sale.partnerId)
    val partnerLabel = partnerNameFor(sale.partnerId, sale.customPartnerName)
    val status = sale.status()
    val settleDays = sale.settlementDays
    val settlementProgress = if (sale.partnerDue <= 0.0) {
        1f
    } else {
        (sale.partnerReceived / sale.partnerDue).toFloat().coerceIn(0f, 1f)
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            containerColor = AppColors.Surface,
            title = { Text("বিক্রিটি মুছে ফেলবেন?", fontWeight = FontWeight.Bold) },
            text = { Text("এই কিস্তি-বিক্রি ও তার সব ব্যাংক রিসিট মুছে যাবে।") },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirm = false
                        onDeleteSale(sale.id)
                        onBack()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AppColors.Danger)
                ) {
                    Text("মুছুন")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text("না")
                }
            }
        )
    }

    pendingDeleteReceipt?.let { receiptToDelete ->
        AlertDialog(
            onDismissRequest = { pendingDeleteReceipt = null },
            containerColor = AppColors.Surface,
            title = { Text("ব্যাংক রিসিট মুছবেন?", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "${Fmt.taka(receiptToDelete.amount)} (${Fmt.date(receiptToDelete.dateMillis)}) রিসিটটি মুছে ফেললে পার্টনার বকেয়া আবার আপডেট হবে।"
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val targetId = receiptToDelete.id
                        pendingDeleteReceipt = null
                        onDeleteReceipt(sale.id, targetId)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AppColors.Danger),
                    modifier = Modifier.testTag("confirm_delete_receipt_button")
                ) {
                    Text("হ্যাঁ, মুছুন")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { pendingDeleteReceipt = null },
                    modifier = Modifier.testTag("cancel_delete_receipt_button")
                ) {
                    Text("না")
                }
            }
        )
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
                        text = sale.model,
                        fontWeight = FontWeight.Bold,
                        fontSize = 19.sp,
                        color = AppColors.TextPrimary
                    )
                },
                actions = {
                    IconButton(
                        onClick = {
                            runCatching {
                                val payload = ReceiptGenerator.fromInstallmentSale(sale, state.shopProfile)
                                val file = ReceiptGenerator.writeReceiptPng(context, payload, state.shopProfile)
                                ReceiptGenerator.shareReceiptPng(
                                    context,
                                    file,
                                    "${state.shopProfile.shopName} — ${sale.model} কিস্তি বিক্রয় রসিদ"
                                )
                            }
                        },
                        modifier = Modifier.testTag("share_receipt_image_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Receipt,
                            contentDescription = stringResource(R.string.cd_share_receipt),
                            tint = AppColors.PrimaryDark
                        )
                    }
                    IconButton(
                        onClick = {
                            val summary = buildString {
                                appendLine("${state.shopProfile.shopName} — কিস্তি বিক্রির হিসাব")
                                appendLine("ব্র্যান্ড ও মডেল: ${brand.name} • ${sale.model}")
                                appendLine("ক্রেতা: ${sale.customerName}${if (sale.customerPhone.isNotBlank()) " (${sale.customerPhone})" else ""}")
                                if (sale.imei.isNotBlank()) appendLine("IMEI: ${sale.imei}")
                                appendLine("পার্টনার: $partnerLabel")
                                appendLine("বিক্রির তারিখ: ${Fmt.date(sale.saleDateMillis)}")
                                appendLine("মোট দাম: ${Fmt.taka(sale.totalPrice)}")
                                appendLine("ডাউন পেমেন্ট: ${Fmt.taka(sale.downPayment)} (${sale.downPaymentMethod})")
                                appendLine("পার্টনার পাওনা: ${Fmt.taka(sale.partnerDue)}")
                                appendLine("ব্যাংকে এসেছে: ${Fmt.taka(sale.partnerReceived)}")
                                appendLine("এখনো বাকি: ${Fmt.taka(sale.partnerOutstanding)}")
                                append("অবস্থা: ${status.labelBn}")
                            }
                            runCatching {
                                val intent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_TEXT, summary)
                                }
                                context.startActivity(Intent.createChooser(intent, "কিস্তি হিসাব শেয়ার করুন"))
                            }
                        },
                        modifier = Modifier.testTag("share_installment_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Share,
                            contentDescription = "হিসাব শেয়ার করুন",
                            tint = AppColors.TextPrimary
                        )
                    }
                    if (canEditDelete) {
                        IconButton(
                            onClick = { onEditSale(sale.id) },
                            modifier = Modifier.testTag("edit_sale_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Edit,
                                contentDescription = "বিক্রি এডিট করুন",
                                tint = AppColors.TextPrimary
                            )
                        }
                        IconButton(
                            onClick = { showDeleteConfirm = true },
                            modifier = Modifier.testTag("delete_sale_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Delete,
                                contentDescription = "বিক্রিটি মুছুন",
                                tint = AppColors.TextPrimary
                            )
                        }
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
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(brand.color)
                        .padding(18.dp)
                ) {
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = Color.White,
                                modifier = Modifier.size(58.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    BrandLogo(brand = brand, size = 50.dp)
                                }
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${brand.name} • ${sale.model}",
                                    color = Color.White,
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                val phoneSuffix = if (sale.customerPhone.isNotEmpty()) " • ${sale.customerPhone}" else ""
                                Text(
                                    text = "${sale.customerName}$phoneSuffix • $partnerLabel",
                                    color = Color.White.copy(alpha = 0.85f),
                                    fontSize = 13.5.sp
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(99.dp),
                                color = settlementColor(status).copy(alpha = 0.9f)
                            ) {
                                Text(
                                    text = status.labelBn,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.5.sp,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                            if (sale.customerPhone.isNotBlank()) {
                                FilledTonalButton(
                                    onClick = {
                                        runCatching {
                                            val dialIntent = Intent(
                                                Intent.ACTION_DIAL,
                                                Uri.parse("tel:${sale.customerPhone.trim()}")
                                            )
                                            context.startActivity(dialIntent)
                                        }
                                    },
                                    shape = RoundedCornerShape(99.dp),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                    colors = ButtonDefaults.filledTonalButtonColors(
                                        containerColor = Color.White.copy(alpha = 0.22f),
                                        contentColor = Color.White
                                    ),
                                    modifier = Modifier
                                        .height(32.dp)
                                        .testTag("call_customer_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Call,
                                        contentDescription = null,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("কল করুন", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    }
                }
            }

            item {
                FirozaCard {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "সেটেলমেন্ট অগ্রগতি",
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                color = AppColors.TextPrimary
                            )
                            Text(
                                text = String.format(Locale.US, "%.0f%%", settlementProgress * 100f),
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 14.sp,
                                color = settlementColor(status)
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        LinearProgressIndicator(
                            progress = { settlementProgress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp),
                            color = settlementColor(status),
                            trackColor = AppColors.Border,
                            strokeCap = StrokeCap.Round
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "পাওয়া ${Fmt.taka(sale.partnerReceived)} / পাওনা ${Fmt.taka(sale.partnerDue)}",
                            fontSize = 12.sp,
                            color = AppColors.TextSecondary
                        )
                    }
                }
            }

            if (canViewPnl) {
                item {
                    val linkedBatch = remember(sale.liftingId, state.liftingBatches) {
                        if (sale.liftingId.isBlank()) null else state.liftingBatches.firstOrNull { it.id == sale.liftingId }
                    }
                    val effCost = if (sale.costPrice > 0.0) sale.costPrice else (linkedBatch?.effectiveUnitCost ?: 0.0)
                    val hasCost = effCost > 0.0
                    val totalCost = if (hasCost) effCost + sale.extraCost else 0.0
                    val netProfit = if (hasCost) sale.totalPrice - totalCost else 0.0
                    val realizedProfit = if (hasCost) sale.realizedCashIn - totalCost else 0.0
                    val isProfit = netProfit >= 0.0
                    FirozaCard(
                        containerColor = when {
                            !hasCost -> AppColors.Surface
                            isProfit -> AppColors.SuccessSoft
                            else -> AppColors.DangerSoft
                        }
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "লাভ-ক্ষতি বিশ্লেষণ (P&L)",
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 14.5.sp,
                                    color = AppColors.TextPrimary
                                )
                                if (hasCost) {
                                    Text(
                                        text = "${if (isProfit) "+" else "-"}${Fmt.taka(kotlin.math.abs(netProfit))}",
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 16.sp,
                                        color = if (isProfit) AppColors.Success else AppColors.Danger
                                    )
                                } else if (canEditDelete) {
                                    TextButton(onClick = { onEditSale(sale.id) }) {
                                        Text("কেনা দাম বসান", fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                                    }
                                }
                            }
                            if (hasCost) {
                                val margin = if (totalCost > 0.0) (netProfit / totalCost * 100.0) else 0.0
                                DetailLine("ফোনের কেনা দাম", Fmt.taka(effCost))
                                if (sale.extraCost > 0.0) {
                                    DetailLine("অতিরিক্ত খরচ / ফি", Fmt.taka(sale.extraCost))
                                }
                                DetailLine("মোট খরচ", Fmt.taka(totalCost))
                                DetailLine("মার্জিন", Fmt.percent(margin))
                                DetailLine(
                                    "এখন পর্যন্ত হাতে/ব্যাংকে (${Fmt.taka(sale.realizedCashIn)}) বনাম খরচ",
                                    "${if (realizedProfit >= 0.0) "+" else "-"}${Fmt.taka(kotlin.math.abs(realizedProfit))}",
                                    bold = true
                                )
                            } else {
                                Text(
                                    text = "কেনা দাম বসানো হলে এই বিক্রির লাভ-ক্ষতি ও মার্জিন % স্বয়ংক্রিয়ভাবে দেখা যাবে।",
                                    fontSize = 12.5.sp,
                                    color = AppColors.TextSecondary
                                )
                            }
                            if (linkedBatch != null) {
                                Text(
                                    text = "লিংককৃত লিফটিং: ${linkedBatch.title}",
                                    fontSize = 12.sp,
                                    color = AppColors.PrimaryDark,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            }

            item {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "টাকার হিসাব",
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 16.sp,
                    color = AppColors.TextPrimary
                )
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    DetailLine("নগদ দাম", Fmt.taka(sale.cashPrice))
                    if (sale.emiPrice > 0.0 && sale.emiPrice != sale.cashPrice) {
                        DetailLine("কিস্তির দাম", Fmt.taka(sale.emiPrice))
                    }
                    DetailLine("মোট দাম", Fmt.taka(sale.totalPrice), bold = true)
                    DetailLine(
                        "ডাউন পেমেন্ট (সঙ্গে সঙ্গে পাওয়া, ${sale.downPaymentMethod})",
                        "${Fmt.taka(sale.downPayment)} (${Fmt.percent(sale.downPaymentPercent)})"
                    )
                    DetailLine("পার্টনারের কাছ থেকে পাওনা", Fmt.taka(sale.partnerDue))
                    DetailLine("ব্যাংকে এসেছে", Fmt.taka(sale.partnerReceived))
                    DetailLine("এখনো বাকি", Fmt.taka(sale.partnerOutstanding), bold = true)

                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = AppColors.Border)

                    DetailLine("বিক্রির তারিখ", Fmt.date(sale.saleDateMillis))
                    DetailLine("কোম্পানির কিস্তির মেয়াদ (চুক্তির তথ্য)", "${sale.tenureMonths} মাস")
                    if (sale.partnerApplicationId.isNotEmpty()) {
                        DetailLine("অ্যাপ্লিকেশন / লোন আইডি", sale.partnerApplicationId)
                    }
                    if (sale.imei.isNotEmpty()) {
                        DetailLine("IMEI", sale.imei)
                    }
                    sale.expectedSettlementDateMillis?.let {
                        DetailLine("সম্ভাব্য জমার তারিখ", Fmt.date(it))
                    }
                    if (settleDays != null) {
                        DetailLine(
                            "পুরো টাকা আসতে লেগেছে",
                            if (settleDays == 0) "একই দিনে" else "$settleDays দিন"
                        )
                    } else if (!sale.isSettled) {
                        DetailLine("বকেয়া আছে", "${sale.daysSinceSale()} দিন ধরে")
                    }
                    if (sale.note.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text("নোট: ${sale.note}", color = AppColors.TextSecondary, fontSize = 13.5.sp)
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "দ্রষ্টব্য: ক্রেতার কিস্তি আদায় ফাইন্যান্স কোম্পানির দায়িত্ব। এখানে শুধু দোকানের প্রাপ্তি রাখা হয় — ডাউন পেমেন্ট ও কোম্পানির ব্যাংক জমা।",
                        color = AppColors.TextSecondary,
                        fontSize = 12.sp
                    )
                }
            }

            item {
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "ব্যাংক রিসিট",
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 16.sp,
                        color = AppColors.TextPrimary,
                        modifier = Modifier.weight(1f)
                    )
                    if (!sale.isSettled && canRecordReceipt) {
                        Button(
                            onClick = { onRecordReceipt(sale.id) },
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = AppColors.Primary,
                                contentColor = Color.White
                            ),
                            modifier = Modifier.testTag("record_receipt_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.AccountBalance,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("টাকা এসেছে", fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }

            if (sale.receipts.isEmpty()) {
                item {
                    Text(
                        text = "এখনো পার্টনারের টাকা ব্যাংকে আসেনি। টাকা এলেই \"টাকা এসেছে\" চেপে তারিখ ও ব্যাংক রেফারেন্সসহ রিসিট যোগ করুন — তাহলেই জানা যাবে কোন পার্টনার কত দিনে টাকা দেয়।",
                        color = AppColors.TextSecondary,
                        fontSize = 14.sp
                    )
                }
            } else {
                items(sale.receipts, key = { it.id }) { receipt ->
                    FirozaCard {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(AppColors.PrimarySoft),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.AccountBalance,
                                    contentDescription = null,
                                    tint = AppColors.PrimaryDark,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = Fmt.taka(receipt.amount),
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp
                                )
                                val refPart = if (receipt.bankReference.isNotEmpty()) " • রেফ: ${receipt.bankReference}" else ""
                                val notePart = if (receipt.note.isNotEmpty()) "\n${receipt.note}" else ""
                                Text(
                                    text = "${Fmt.date(receipt.dateMillis)}$refPart$notePart",
                                    color = AppColors.TextSecondary,
                                    fontSize = 13.sp
                                )
                            }
                            if (canEditDelete) {
                                IconButton(
                                    onClick = { pendingDeleteReceipt = receipt },
                                    modifier = Modifier.testTag("delete_receipt_button_${receipt.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Delete,
                                        contentDescription = stringResource(R.string.cd_delete),
                                        tint = AppColors.Danger
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "পার্টনারের তথ্য",
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 16.sp,
                    color = AppColors.TextPrimary
                )
            }

            item {
                FirozaCard(onClick = onOpenPartners) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(52.dp)
                                .clip(CircleShape)
                                .background(partner.color),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = partner.name.take(1),
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 18.sp
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = partner.nameBn,
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                                color = AppColors.TextPrimary
                            )
                            Text(
                                text = "${partner.downPaymentNote}\n${partner.settlementNote}",
                                color = AppColors.TextSecondary,
                                fontSize = 13.sp
                            )
                        }
                        Icon(
                            imageVector = Icons.Outlined.ChevronRight,
                            contentDescription = stringResource(R.string.cd_chevron_right),
                            tint = AppColors.TextSecondary
                        )
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }
}

@Composable
private fun DetailLine(label: String, value: String, bold: Boolean = false) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            color = AppColors.TextSecondary,
            fontSize = 14.sp,
            modifier = Modifier.weight(1f)
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = value,
            fontWeight = if (bold) FontWeight.ExtraBold else FontWeight.SemiBold,
            fontSize = 14.sp,
            color = AppColors.TextPrimary
        )
    }
}
