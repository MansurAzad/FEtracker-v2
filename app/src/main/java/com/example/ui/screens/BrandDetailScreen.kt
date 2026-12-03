package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.PointOfSale
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.TrendingUp
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.core.constants.PartnerVerification
import com.example.core.constants.brandById
import com.example.core.constants.kFinancePartners
import com.example.core.security.AppPermission
import com.example.core.utils.Fmt
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import com.example.data.model.ClaimStatus
import com.example.data.model.IncentiveRule
import com.example.data.model.IncentiveType
import com.example.data.model.StockStatus

import com.example.ui.components.BrandLogo
import com.example.ui.components.DailySaleCard
import com.example.ui.components.EmptyState
import com.example.ui.components.FirozaCard
import com.example.ui.components.InstallmentCard
import com.example.ui.theme.AppColors
import com.example.ui.viewmodel.TrackerUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BrandDetailScreen(
    brandId: String,
    state: TrackerUiState,
    onBack: () -> Unit,
    onEditTarget: (String) -> Unit,
    onQuickIncrement: (String) -> Unit,
    onSavePolicyNote: (String, String) -> Unit,
    onAddDailySale: (String) -> Unit,
    onOpenDailySales: () -> Unit,
    onAddIncentive: (String) -> Unit,
    onCreateClaim: (String) -> Unit,
    onOpenClaims: () -> Unit,
    onAddSale: (String) -> Unit,
    onOpenPartners: () -> Unit,
    onOpenSale: (String) -> Unit,
    onEditDailySale: (String) -> Unit = {},
    onOpenBrandStock: (String) -> Unit = {},
    onOpenBrandPnL: (String) -> Unit = {},
    onAddLiftingForBrand: (String) -> Unit = {},
    onAddActionForBrand: (String) -> Unit = {},
    onEditIncentive: (String) -> Unit = {},
    onDeleteIncentive: (String) -> Unit = {},
    onCreateClaimFromRule: (IncentiveRule) -> Unit = {}
) {
    val brand = brandById(brandId)
    val canViewPnl = state.hasPermission(AppPermission.VIEW_PROFIT_LOSS)
    val canManageIncentives = state.hasPermission(AppPermission.MANAGE_CLAIMS_INCENTIVES)
    val target = state.targetForBrand(brand.id)
    val incentives = state.incentives.filter { it.brandId == brand.id }
    val claims = state.claimsForBrand(brand.id)
    val dailySales = state.dailySalesForBrand(brand.id)
    val brandInStockCount = state.stockForBrand(brand.id).count { it.status == StockStatus.inStock }
    val policyNote = state.policyNoteForBrand(brand.id)
    val emiSales = state.salesForBrand(brand.id)
    val emiPartners = kFinancePartners.filter {
        it.verification == PartnerVerification.verified && it.covers(brand.id)
    }

    var showPolicyDialog by remember { mutableStateOf(false) }
    var draftNote by remember(policyNote) { mutableStateOf(policyNote) }
    var incentiveTypeFilter by remember { mutableStateOf<IncentiveType?>(null) }
    var selectedIncentive by remember { mutableStateOf<IncentiveRule?>(null) }
    var pendingDeleteIncentive by remember { mutableStateOf<IncentiveRule?>(null) }

    val filteredIncentives = remember(incentives, incentiveTypeFilter) {
        if (incentiveTypeFilter == null) incentives
        else incentives.filter { it.type == incentiveTypeFilter }
    }

    if (showPolicyDialog) {
        AlertDialog(
            onDismissRequest = { showPolicyDialog = false },
            containerColor = AppColors.Surface,
            title = { Text("${brand.name} — পলিসি নোট", fontWeight = FontWeight.Bold) },
            text = {
                OutlinedTextField(
                    value = draftNote,
                    onValueChange = { draftNote = it },
                    label = { Text("কোম্পানির পলিসি নোট") },
                    placeholder = { Text("টার্গেট স্ল্যাব, প্রাইস প্রোটেকশন বা ডেমো নিয়ম লিখুন") },
                    minLines = 4,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showPolicyDialog = false
                        onSavePolicyNote(brand.id, draftNote)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AppColors.Primary)
                ) {
                    Text("সংরক্ষণ")
                }
            },
            dismissButton = {
                TextButton(onClick = { showPolicyDialog = false }) { Text("বাতিল") }
            }
        )
    }

    selectedIncentive?.let { rule ->
        val autoEstimated = state.autoEstimatedForRule(rule)
        AlertDialog(
            onDismissRequest = { selectedIncentive = null },
            containerColor = AppColors.Surface,
            title = { Text(rule.title, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("${brand.name} • ${rule.type.labelBn}")
                    Text("প্রতি ইউনিট: ${Fmt.taka(rule.amountPerUnit)}")
                    Text("অটো প্রাপ্য: ${Fmt.taka(autoEstimated)}", fontWeight = FontWeight.Bold, color = AppColors.Success)
                    if (rule.period.isNotBlank()) Text("সময়কাল: ${rule.period}")
                    if (rule.policyNote.isNotBlank()) Text("নোট: ${rule.policyNote}", color = AppColors.TextSecondary)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        selectedIncentive = null
                        onCreateClaimFromRule(rule)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AppColors.Primary)
                ) { Text("ক্লেইম করুন") }
            },
            dismissButton = {
                Row {
                    TextButton(
                        onClick = {
                            selectedIncentive = null
                            onEditIncentive(rule.id)
                        }
                    ) { Text("এডিট") }
                    TextButton(
                        onClick = {
                            selectedIncentive = null
                            pendingDeleteIncentive = rule
                        }
                    ) { Text("মুছুন", color = AppColors.Danger) }
                }
            }
        )
    }

    pendingDeleteIncentive?.let { rule ->
        AlertDialog(
            onDismissRequest = { pendingDeleteIncentive = null },
            containerColor = AppColors.Surface,
            title = { Text("ইনসেনটিভ নিয়ম মুছবেন?", fontWeight = FontWeight.Bold) },
            text = { Text("\"${rule.title}\" স্থায়ীভাবে মুছে যাবে।") },
            confirmButton = {
                Button(
                    onClick = {
                        pendingDeleteIncentive = null
                        onDeleteIncentive(rule.id)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AppColors.Danger)
                ) { Text("মুছুন") }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteIncentive = null }) { Text("না") }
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
                        text = brand.name,
                        fontWeight = FontWeight.Bold,
                        fontSize = 19.sp,
                        color = AppColors.TextPrimary
                    )
                },
                actions = {
                    IconButton(
                        onClick = { onEditTarget(brand.id) },
                        modifier = Modifier.testTag("brand_detail_edit_target")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Edit,
                            contentDescription = "টার্গেট এডিট",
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
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(brand.color)
                        .padding(18.dp)
                ) {
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = Color.White,
                                shadowElevation = 2.dp
                            ) {
                                BrandLogo(
                                    brand = brand,
                                    size = 64.dp,
                                    modifier = Modifier.padding(3.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = brand.name,
                                    color = Color.White,
                                    fontSize = 22.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                Text(
                                    text = "${brand.nameBn} • ${brand.tagline}",
                                    color = Color.White.copy(alpha = 0.85f),
                                    fontSize = 14.sp
                                )
                            }
                            Text(
                                text = Fmt.percent((target.progress * 100f).toDouble()),
                                color = Color.White,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                        Spacer(modifier = Modifier.height(14.dp))
                        LinearProgressIndicator(
                            progress = { target.progress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(99.dp)),
                            color = Color.White,
                            trackColor = Color.White.copy(alpha = 0.25f),
                            strokeCap = StrokeCap.Round
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "অর্জন ${Fmt.qty(target.achievedQty)} / টার্গেট ${Fmt.qty(target.targetQty)} পিস" +
                                if (target.targetAmount > 0.0) " • ${Fmt.taka(target.achievedAmount)} / ${Fmt.taka(target.targetAmount)}" else "",
                            color = Color.White,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 14.sp
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilledTonalButton(
                                onClick = { onQuickIncrement(brand.id) },
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.filledTonalButtonColors(
                                    containerColor = Color.White.copy(alpha = 0.22f),
                                    contentColor = Color.White
                                ),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                modifier = Modifier.height(36.dp)
                            ) {
                                Text("+১ পিস অর্জন", fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                            }
                            FilledTonalButton(
                                onClick = { onEditTarget(brand.id) },
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.filledTonalButtonColors(
                                    containerColor = Color.White.copy(alpha = 0.22f),
                                    contentColor = Color.White
                                ),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                modifier = Modifier.height(36.dp)
                            ) {
                                Text("টার্গেট এডিট", fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                            }
                        }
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
                    FilledTonalButton(
                        onClick = { onAddDailySale(brand.id) },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = AppColors.SuccessSoft,
                            contentColor = AppColors.Success
                        )
                    ) {
                        Icon(Icons.Outlined.PointOfSale, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("+ নগদ বিক্রি", fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                    }
                    FilledTonalButton(
                        onClick = { onAddIncentive(brand.id) },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = AppColors.PrimarySoft,
                            contentColor = AppColors.PrimaryDark
                        )
                    ) {
                        Icon(Icons.Outlined.Payments, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("+ ইনসেনটিভ", fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                    }
                    FilledTonalButton(
                        onClick = { onCreateClaim(brand.id) },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = AppColors.WarningSoft,
                            contentColor = AppColors.Warning
                        )
                    ) {
                        Icon(Icons.Outlined.ReceiptLong, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("+ ক্লেইম", fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                    }
                    FilledTonalButton(
                        onClick = { onAddSale(brand.id) },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = AppColors.InfoSoft,
                            contentColor = AppColors.Info
                        )
                    ) {
                        Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("+ কিস্তি বিক্রি", fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                    }
                    FilledTonalButton(
                        onClick = { onAddLiftingForBrand(brand.id) },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = AppColors.PrimarySoft,
                            contentColor = AppColors.PrimaryDark
                        )
                    ) {
                        Icon(Icons.Outlined.Inventory2, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("+ লিফটিং", fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                    }
                    FilledTonalButton(
                        onClick = { onOpenBrandStock(brand.id) },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = AppColors.SuccessSoft,
                            contentColor = AppColors.Success
                        )
                    ) {
                        Icon(Icons.Outlined.Inventory2, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("স্টক ($brandInStockCount)", fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                    }
                    FilledTonalButton(
                        onClick = { onAddActionForBrand(brand.id) },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = AppColors.WarningSoft,
                            contentColor = AppColors.Warning
                        )
                    ) {
                        Icon(Icons.Outlined.Flag, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("+ অ্যাকশন", fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }

            if (canViewPnl) {
                item {
                    val bPnL = state.brandPnL(brand.id)
                    val isPos = bPnL.netProfit >= 0.0
                    val pnlTint = if (isPos) AppColors.Success else AppColors.Danger
                    val pnlSoft = if (isPos) AppColors.SuccessSoft else AppColors.DangerSoft
                    FirozaCard(
                        containerColor = pnlSoft,
                        onClick = { onOpenBrandPnL(brand.id) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("brand_detail_pnl_card")
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Outlined.TrendingUp, contentDescription = null, tint = pnlTint, modifier = Modifier.size(22.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "এই ব্র্যান্ডের লাভ-ক্ষতি ও অ্যাকশন",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.5.sp,
                                    color = AppColors.TextPrimary,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = signedTakaStr(bPnL.netProfit),
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 16.sp,
                                    color = pnlTint
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Icon(Icons.Outlined.ChevronRight, contentDescription = null, tint = pnlTint)
                            }
                            HorizontalDivider(color = pnlTint.copy(alpha = 0.2f))
                            Text(
                                text = "প্রোডাক্ট: ${signedTakaStr(bPnL.productProfit)} • লিফটিং: ${signedTakaStr(bPnL.liftingAdjustments)} • অ্যাকশন: ${signedTakaStr(bPnL.actionNet)}",
                                fontSize = 12.sp,
                                color = AppColors.TextPrimary
                            )
                            Text(
                                text = "অ্যাকশন অবস্থা: অর্জিত ${bPnL.achievedActionsCount} • চলমান ${bPnL.activeActionsCount} • মিসড ${bPnL.missedActionsCount}" +
                                    if (bPnL.missingCostCount > 0) " • ${bPnL.missingCostCount} টি বিক্রিতে কেনা দাম বাকি" else "",
                                fontSize = 11.5.sp,
                                color = AppColors.TextSecondary
                            )
                        }
                    }
                }
            }

            item {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "ইনসেনটিভ নিয়ম (${incentives.size} টি)",
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 16.sp,
                    color = AppColors.TextPrimary
                )
                if (incentives.size > 1) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = incentiveTypeFilter == null,
                            onClick = { incentiveTypeFilter = null },
                            label = { Text("সব (${incentives.size})", fontSize = 12.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = AppColors.PrimarySoft,
                                selectedLabelColor = AppColors.PrimaryDark
                            ),
                            border = null
                        )
                        IncentiveType.entries.forEach { t ->
                            val count = incentives.count { it.type == t }
                            if (count > 0) {
                                FilterChip(
                                    selected = incentiveTypeFilter == t,
                                    onClick = { incentiveTypeFilter = t },
                                    label = { Text("${t.labelBn} ($count)", fontSize = 12.sp) },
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
            }

            if (filteredIncentives.isEmpty()) {
                item {
                    EmptyState(
                        title = if (incentives.isEmpty()) "এখনো কোনো ইনসেনটিভ যোগ হয়নি" else "এই ফিল্টারে কোনো নিয়ম নেই",
                        subtitle = "উপরের \"+ ইনসেনটিভ\" বোতাম চেপে এই ব্র্যান্ডের নিয়ম যোগ করুন"
                    )
                }
            } else {
                items(filteredIncentives, key = { it.id }) { rule ->
                    val autoTotal = state.autoEstimatedForRule(rule)
                    FirozaCard(
                        onClick = { selectedIncentive = rule },
                        modifier = Modifier.testTag("brand_incentive_card_${rule.id}")
                    ) {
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
                                    text = rule.title,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp,
                                    color = AppColors.TextPrimary
                                )
                                Text(
                                    text = "${rule.type.labelBn}${if (rule.period.isNotBlank()) " • ${rule.period}" else ""}",
                                    fontSize = 13.sp,
                                    color = AppColors.TextSecondary
                                )
                                Text(
                                    text = "অর্জন ${Fmt.qty(target.achievedQty)} × ${Fmt.taka(rule.amountPerUnit)} = ${Fmt.taka(autoTotal)}",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (autoTotal > 0.0) AppColors.Success else AppColors.TextSecondary
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = Fmt.taka(rule.amountPerUnit),
                                    fontWeight = FontWeight.Bold,
                                    color = AppColors.TextPrimary
                                )
                                if (canManageIncentives) {
                                    Row {
                                        IconButton(
                                            onClick = { onEditIncentive(rule.id) },
                                            modifier = Modifier.size(34.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.Edit,
                                                contentDescription = "এডিট",
                                                tint = AppColors.TextSecondary,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                        IconButton(
                                            onClick = { pendingDeleteIncentive = rule },
                                            modifier = Modifier.size(34.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.Delete,
                                                contentDescription = stringResource(R.string.cd_delete),
                                                tint = AppColors.Danger,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item {
                val pendingSum = claims.filter { it.status == ClaimStatus.pending }.sumOf { it.amount }
                val totalClaimSum = claims.sumOf { it.amount }
                FirozaCard(onClick = onOpenClaims) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(AppColors.WarningSoft),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.ReceiptLong,
                                contentDescription = null,
                                tint = AppColors.Warning,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "এই ব্র্যান্ডের ক্লেইম (${claims.size} টি)",
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                                color = AppColors.TextPrimary
                            )
                            Text(
                                text = if (claims.isEmpty()) {
                                    "এখনো কোনো ক্লেইম তৈরি হয়নি"
                                } else {
                                    "মোট ${Fmt.taka(totalClaimSum)} • অপেক্ষমাণ ${Fmt.taka(pendingSum)}"
                                },
                                fontSize = 13.sp,
                                color = AppColors.TextSecondary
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

            item {
                FirozaCard(
                    onClick = {
                        draftNote = policyNote
                        showPolicyDialog = true
                    },
                    modifier = Modifier.testTag("brand_policy_note_card")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "পলিসি নোট",
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 16.sp,
                                color = AppColors.TextPrimary
                            )
                            Text(
                                text = if (policyNote.isBlank()) "+ যোগ করুন" else "এডিট",
                                color = AppColors.Primary,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.5.sp
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = policyNote.ifBlank {
                                "কোম্পানির দেওয়া পলিসি কাগজ অনুযায়ী এখানে নোট রাখুন। ট্যাপ করে নোট লিখুন।"
                            },
                            color = if (policyNote.isBlank()) AppColors.TextSecondary else AppColors.TextPrimary,
                            fontSize = 14.sp
                        )
                    }
                }
            }

            if (dailySales.isNotEmpty()) {
                item {
                    Text(
                        text = "এই ব্র্যান্ডের নগদ/কার্ড বিক্রি (${dailySales.size} টি)",
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 16.sp,
                        color = AppColors.TextPrimary
                    )
                }
                items(dailySales.take(5), key = { "brand_daily_${it.id}" }) { dSale ->
                    DailySaleCard(sale = dSale, onClick = { onEditDailySale(dSale.id) })
                }
            }

            item {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "কিস্তি (EMI) — ফাইন্যান্স পার্টনার",
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 16.sp,
                    color = AppColors.TextPrimary
                )
            }

            if (emiPartners.isEmpty()) {
                item {
                    Text(
                        text = "এই ব্র্যান্ডের জন্য নির্দিষ্ট কার্ডলেস EMI পার্টনার পাওয়া যায়নি — ব্যাংক কার্ড EMI-ই যাচাই করা পথ। বিস্তারিত \"ফাইন্যান্স পার্টনার\" পেজে দেখুন।",
                        color = AppColors.TextSecondary,
                        fontSize = 14.sp
                    )
                }
            } else {
                items(emiPartners, key = { it.id }) { partner ->
                    FirozaCard(onClick = onOpenPartners) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(50.dp)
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
                                    text = "${partner.downPaymentNote} • ${partner.tenureNote}",
                                    fontSize = 13.sp,
                                    color = AppColors.TextSecondary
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
            }

            item {
                Text(
                    text = "এই ব্র্যান্ডের কিস্তি বিক্রি (${emiSales.size} টি) — ব্যাংকে বাকি ${Fmt.taka(state.outstandingForBrand(brand.id))}",
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 16.sp,
                    color = AppColors.TextPrimary
                )
            }

            if (emiSales.isEmpty()) {
                item {
                    Text(
                        text = "এই ব্র্যান্ডের কোনো কিস্তি বিক্রি এখনো যোগ হয়নি। উপরের \"+ কিস্তি বিক্রি\" বোতাম থেকে যোগ করুন।",
                        color = AppColors.TextSecondary,
                        fontSize = 14.sp
                    )
                }
            } else {
                items(emiSales, key = { it.id }) { sale ->
                    InstallmentCard(
                        sale = sale,
                        onClick = { onOpenSale(sale.id) }
                    )
                }
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }
}
