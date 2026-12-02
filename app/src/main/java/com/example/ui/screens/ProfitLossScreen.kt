package com.example.ui.screens

import android.content.Intent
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.TrendingUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SecondaryScrollableTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.core.analytics.LiftingPnL
import com.example.core.analytics.OfferActionPnL
import com.example.core.analytics.SalePnLStatus
import com.example.core.constants.brandById
import com.example.core.constants.kBrands
import com.example.core.utils.Fmt
import com.example.data.model.LiftingStatus
import com.example.data.model.OfferAction
import com.example.data.model.OfferActionStatus
import com.example.ui.components.EmptyState
import com.example.ui.components.FirozaCard
import com.example.ui.theme.AppColors
import com.example.ui.viewmodel.TrackerUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfitLossScreen(
    state: TrackerUiState,
    initialTab: Int = 0,
    initialBrandFilter: String? = null,
    onBack: () -> Unit,
    onEditDailySale: (String) -> Unit,
    onEditInstallmentSale: (String) -> Unit,
    onAddLifting: (String?) -> Unit,
    onEditLifting: (String) -> Unit,
    onDeleteLifting: (String) -> Unit,
    onAddSaleFromLifting: (liftingId: String, isInstallment: Boolean) -> Unit,
    onAddOfferAction: (String?) -> Unit,
    onEditOfferAction: (String) -> Unit,
    onDeleteOfferAction: (String) -> Unit,
    onUpdateOfferActionStatus: (OfferAction, OfferActionStatus) -> Unit,
    onOpenBrand: (String) -> Unit,
    onExportCsv: () -> Unit,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    var selectedTab by rememberSaveable(initialTab) { mutableIntStateOf(initialTab.coerceIn(0, 3)) }
    var selectedBrandId by rememberSaveable(initialBrandFilter) { mutableStateOf(initialBrandFilter) }

    var productByModel by rememberSaveable { mutableStateOf(true) }
    var productFilter by rememberSaveable { mutableStateOf(ProductPnLFilter.ALL) }
    var liftingFilter by rememberSaveable { mutableStateOf(LiftingPnLFilter.ALL) }
    var actionFilter by rememberSaveable { mutableStateOf(ActionPnLFilter.ALL) }

    var pendingDeleteLifting by remember { mutableStateOf<LiftingPnL?>(null) }
    var pendingDeleteAction by remember { mutableStateOf<OfferActionPnL?>(null) }

    val actionTitleMap = remember(state.offerActions) {
        state.offerActions.associate { it.id to it.title }
    }

    val filteredModels = remember(state.productModelPnLs, selectedBrandId, productFilter) {
        state.productModelPnLs.filter { m ->
            val brandOk = selectedBrandId == null || m.brandId == selectedBrandId
            val statusOk = when (productFilter) {
                ProductPnLFilter.ALL -> true
                ProductPnLFilter.PROFIT -> m.hasCostTracking && m.netProfit > 0.5
                ProductPnLFilter.LOSS -> m.hasCostTracking && m.netProfit < -0.5
                ProductPnLFilter.MISSING_COST -> m.missingCostQty > 0
            }
            brandOk && statusOk
        }
    }

    val filteredSaleItems = remember(state.saleItemPnLs, selectedBrandId, productFilter) {
        state.saleItemPnLs.filter { s ->
            val brandOk = selectedBrandId == null || s.brandId == selectedBrandId
            val statusOk = when (productFilter) {
                ProductPnLFilter.ALL -> true
                ProductPnLFilter.PROFIT -> s.status == SalePnLStatus.PROFIT
                ProductPnLFilter.LOSS -> s.status == SalePnLStatus.LOSS
                ProductPnLFilter.MISSING_COST -> s.status == SalePnLStatus.MISSING_COST
            }
            brandOk && statusOk
        }
    }

    val filteredLiftings = remember(state.liftingPnLs, selectedBrandId, liftingFilter) {
        state.liftingPnLs.filter { l ->
            val brandOk = selectedBrandId == null || l.batch.brandId == selectedBrandId
            val statusOk = when (liftingFilter) {
                LiftingPnLFilter.ALL -> true
                LiftingPnLFilter.PROFIT -> !l.isLoss && l.soldUnitsNetProfit > 0.5
                LiftingPnLFilter.LOSS -> l.isLoss
                LiftingPnLFilter.ACTIVE -> l.batch.status == LiftingStatus.active
            }
            brandOk && statusOk
        }
    }

    val filteredActions = remember(state.offerActionPnLs, selectedBrandId, actionFilter) {
        state.offerActionPnLs.filter { a ->
            val brandOk = selectedBrandId == null || a.action.brandId == selectedBrandId
            val statusOk = when (actionFilter) {
                ActionPnLFilter.ALL -> true
                ActionPnLFilter.IN_PROGRESS -> a.action.status == OfferActionStatus.inProgress
                ActionPnLFilter.ACHIEVED -> a.action.status == OfferActionStatus.achieved
                ActionPnLFilter.MISSED -> a.action.status == OfferActionStatus.missed
                ActionPnLFilter.SETTLED -> a.action.status == OfferActionStatus.settled
            }
            brandOk && statusOk
        }
    }

    pendingDeleteLifting?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingDeleteLifting = null },
            containerColor = AppColors.Surface,
            title = { Text("লিফটিং ব্যাচ মুছবেন?", fontWeight = FontWeight.Bold) },
            text = { Text("\"${target.batch.title}\" মুছে দিলে এই ব্যাচের হিসাব বাদ যাবে।") },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteLifting(target.batch.id)
                        pendingDeleteLifting = null
                        onShowMessage("লিফটিং ব্যাচ মুছে ফেলা হয়েছে")
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AppColors.Danger)
                ) { Text("মুছুন") }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteLifting = null }) { Text("বাতিল") }
            }
        )
    }

    pendingDeleteAction?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingDeleteAction = null },
            containerColor = AppColors.Surface,
            title = { Text("অ্যাকশন / অফার মুছবেন?", fontWeight = FontWeight.Bold) },
            text = { Text("\"${target.action.title}\" অ্যাকশনটি মুছে ফেলা হবে।") },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteOfferAction(target.action.id)
                        pendingDeleteAction = null
                        onShowMessage("অ্যাকশন মুছে ফেলা হয়েছে")
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AppColors.Danger)
                ) { Text("মুছুন") }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteAction = null }) { Text("বাতিল") }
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
                    Column {
                        Text(
                            text = "প্রফিট ও লস ট্র্যাকার",
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp,
                            color = AppColors.TextPrimary
                        )
                        Text(
                            text = "প্রোডাক্ট, লিফটিং ও অফার অ্যাকশন",
                            fontSize = 11.5.sp,
                            color = AppColors.TextSecondary
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = {
                            val summary = state.pnlSummary
                            val text = buildString {
                                appendLine("${state.shopProfile.shopName} — প্রফিট ও লস সারসংক্ষেপ (${state.shopProfile.activeMonth})")
                                appendLine("================================")
                                appendLine("মোট বিক্রি: ${Fmt.taka(summary.totalSalesRevenue)}")
                                appendLine("কেনা ও খরচ: ${Fmt.taka(summary.totalProductCost)}")
                                appendLine("প্রোডাক্ট লাভ: ${signedTakaStr(summary.grossProductProfit)}")
                                appendLine("ক্লেইম (অনুমোদিত/পরিশোধিত): ${signedTakaStr(summary.approvedPaidClaimsBonus)}")
                                appendLine("লিফটিং সমন্বয়: ${signedTakaStr(summary.liftingUnlinkedNetContribution)}")
                                appendLine("অ্যাকশন ও অফার নিট: ${signedTakaStr(summary.actionDirectNet)}")
                                appendLine("--------------------------------")
                                appendLine("সর্বমোট নিট লাভ/লস: ${signedTakaStr(summary.totalNetProfit)} (${Fmt.percent(summary.totalProfitMarginPercent)})")
                                if (state.offerActionPnLs.isNotEmpty()) {
                                    appendLine()
                                    appendLine("অ্যাকশন ও অফার অবস্থা:")
                                    state.offerActionPnLs.take(10).forEach { a ->
                                        appendLine("• ${a.action.title} (${brandById(a.action.brandId).name}): ${a.outcomeSummaryBn}")
                                    }
                                }
                            }
                            runCatching {
                                val intent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_TEXT, text)
                                }
                                context.startActivity(Intent.createChooser(intent, "লাভ-ক্ষতি রিপোর্ট শেয়ার করুন"))
                            }
                        },
                        modifier = Modifier.testTag("pnl_share_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Share,
                            contentDescription = "রিপোর্ট শেয়ার করুন",
                            tint = AppColors.TextPrimary
                        )
                    }
                    IconButton(
                        onClick = onExportCsv,
                        modifier = Modifier.testTag("pnl_export_csv_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.FileDownload,
                            contentDescription = "CSV ডাউনলোড",
                            tint = AppColors.PrimaryDark
                        )
                    }
                }
            )
        },
        floatingActionButton = {
            when (selectedTab) {
                2 -> ExtendedFloatingActionButton(
                    onClick = { onAddLifting(selectedBrandId) },
                    containerColor = AppColors.Primary,
                    contentColor = Color.White,
                    icon = { Icon(Icons.Outlined.Add, contentDescription = null) },
                    text = { Text("নতুন লিফটিং", fontWeight = FontWeight.Bold) },
                    modifier = Modifier.testTag("pnl_add_lifting_fab")
                )
                3 -> ExtendedFloatingActionButton(
                    onClick = { onAddOfferAction(selectedBrandId) },
                    containerColor = AppColors.Primary,
                    contentColor = Color.White,
                    icon = { Icon(Icons.Outlined.Add, contentDescription = null) },
                    text = { Text("নতুন অ্যাকশন", fontWeight = FontWeight.Bold) },
                    modifier = Modifier.testTag("pnl_add_action_fab")
                )
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            val tabTitles = listOf("সারসংক্ষেপ", "প্রোডাক্ট P&L", "লিফটিং P&L", "অ্যাকশন / অফার")
            SecondaryScrollableTabRow(
                selectedTabIndex = selectedTab,
                containerColor = AppColors.Background,
                contentColor = AppColors.PrimaryDark,
                edgePadding = 12.dp
            ) {
                tabTitles.forEachIndexed { idx, title ->
                    Tab(
                        selected = selectedTab == idx,
                        onClick = { selectedTab = idx },
                        text = {
                            Text(
                                text = title,
                                fontWeight = if (selectedTab == idx) FontWeight.ExtraBold else FontWeight.Medium,
                                fontSize = 13.5.sp
                            )
                        },
                        modifier = Modifier.testTag("pnl_tab_$idx")
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = selectedBrandId == null,
                    onClick = { selectedBrandId = null },
                    label = { Text("সব ব্র্যান্ড", fontSize = 12.sp, fontWeight = FontWeight.SemiBold) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = AppColors.PrimarySoft,
                        selectedLabelColor = AppColors.PrimaryDark
                    ),
                    border = null
                )
                kBrands.forEach { brand ->
                    FilterChip(
                        selected = selectedBrandId == brand.id,
                        onClick = {
                            selectedBrandId = if (selectedBrandId == brand.id) null else brand.id
                        },
                        label = { Text(brand.name, fontSize = 12.sp, fontWeight = FontWeight.SemiBold) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = brand.color.copy(alpha = 0.16f),
                            selectedLabelColor = brand.color
                        ),
                        border = null
                    )
                }
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 92.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                when (selectedTab) {
                    0 -> {
                        item {
                            val brandSummary = selectedBrandId?.let { state.brandPnL(it) }
                            OverviewSummaryCards(
                                summary = state.pnlSummary,
                                brandSummaries = state.brandPnLSummaries,
                                periodSummaries = state.periodPnLSummaries,
                                selectedBrandSummary = brandSummary,
                                onJumpToMissingCost = {
                                    productByModel = false
                                    productFilter = ProductPnLFilter.MISSING_COST
                                    selectedTab = 1
                                },
                                onSelectBrand = { id -> selectedBrandId = id },
                                onOpenBrand = onOpenBrand,
                                onAddLifting = onAddLifting,
                                onAddAction = onAddOfferAction
                            )
                        }
                    }

                    1 -> {
                        item {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    FilterChip(
                                        selected = productByModel,
                                        onClick = { productByModel = true },
                                        label = { Text("মডেল অনুযায়ী (${filteredModels.size})", fontWeight = FontWeight.SemiBold) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = AppColors.PrimarySoft,
                                            selectedLabelColor = AppColors.PrimaryDark
                                        ),
                                        border = null
                                    )
                                    FilterChip(
                                        selected = !productByModel,
                                        onClick = { productByModel = false },
                                        label = { Text("প্রতিটি বিক্রি (${filteredSaleItems.size})", fontWeight = FontWeight.SemiBold) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = AppColors.PrimarySoft,
                                            selectedLabelColor = AppColors.PrimaryDark
                                        ),
                                        border = null
                                    )
                                }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    ProductPnLFilter.entries.forEach { f ->
                                        FilterChip(
                                            selected = productFilter == f,
                                            onClick = { productFilter = f },
                                            label = { Text(f.labelBn, fontSize = 12.sp) },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = AppColors.InfoSoft,
                                                selectedLabelColor = AppColors.Info
                                            ),
                                            border = null
                                        )
                                    }
                                }
                            }
                        }

                        if (productByModel) {
                            if (filteredModels.isEmpty()) {
                                item {
                                    EmptyState(
                                        title = "কোনো প্রোডাক্ট পাওয়া যায়নি",
                                        subtitle = "এই ফিল্টারে কোনো বিক্রি নেই বা এখনো কেনা দামসহ বিক্রি যোগ হয়নি।",
                                        icon = Icons.Outlined.TrendingUp
                                    )
                                }
                            } else {
                                items(filteredModels, key = { it.key }) { model ->
                                    ProductModelPnLCard(model = model)
                                }
                            }
                        } else {
                            if (filteredSaleItems.isEmpty()) {
                                item {
                                    EmptyState(
                                        title = "কোনো বিক্রি পাওয়া যায়নি",
                                        subtitle = "নগদ বা কিস্তি বিক্রি যোগ করার সময় কেনা দাম দিলে এখানে প্রতিটি ফোনের লাভ-ক্ষতি দেখাবে।",
                                        icon = Icons.Outlined.TrendingUp
                                    )
                                }
                            } else {
                                items(filteredSaleItems, key = { "${it.isInstallment}_${it.id}" }) { item ->
                                    SaleItemPnLCard(
                                        item = item,
                                        onClick = {
                                            if (item.isInstallment) {
                                                onEditInstallmentSale(item.id)
                                            } else {
                                                onEditDailySale(item.id)
                                            }
                                        }
                                    )
                                }
                            }
                        }
                    }

                    2 -> {
                        item {
                            val totalInvested = filteredLiftings.sumOf { it.batch.netInvestment }
                            val totalSoldProfit = filteredLiftings.sumOf { it.soldUnitsNetProfit }
                            val totalRemainingVal = filteredLiftings.sumOf { it.remainingStockValue }
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                FirozaCard(containerColor = AppColors.PrimarySoft) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        PnLMetricRow("মোট লিফটিং বিনিয়োগ", Fmt.taka(totalInvested), bold = true)
                                        PnLMetricRow("বিক্রিত পিসে মোট লাভ / লস", signedTakaStr(totalSoldProfit), signedColor(totalSoldProfit), bold = true)
                                        PnLMetricRow("হাতে থাকা বাকি স্টকের দাম", Fmt.taka(totalRemainingVal), AppColors.PrimaryDark)
                                    }
                                }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    LiftingPnLFilter.entries.forEach { f ->
                                        FilterChip(
                                            selected = liftingFilter == f,
                                            onClick = { liftingFilter = f },
                                            label = { Text(f.labelBn, fontSize = 12.sp) },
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

                        if (filteredLiftings.isEmpty()) {
                            item {
                                EmptyState(
                                    title = "কোনো লিফটিং ব্যাচ নেই",
                                    subtitle = "নিচের \"নতুন লিফটিং\" বোতাম চেপে স্টক লিফটিং খরচ, রিবেট ও প্রাইস ড্রপ হিসাব যোগ করুন।",
                                    icon = Icons.Outlined.Inventory2
                                )
                            }
                        } else {
                            items(filteredLiftings, key = { it.batch.id }) { pnl ->
                                LiftingPnLCard(
                                    pnl = pnl,
                                    linkedActionTitle = actionTitleMap[pnl.batch.actionId],
                                    onEdit = { onEditLifting(pnl.batch.id) },
                                    onDelete = { pendingDeleteLifting = pnl },
                                    onAddSale = { isInstallment ->
                                        onAddSaleFromLifting(pnl.batch.id, isInstallment)
                                    }
                                )
                            }
                        }
                    }

                    3 -> {
                        item {
                            val totalCnt = filteredActions.size
                            val achievedCnt = filteredActions.count {
                                it.action.status == OfferActionStatus.achieved || it.action.status == OfferActionStatus.settled
                            }
                            val inProgCnt = filteredActions.count { it.action.status == OfferActionStatus.inProgress }
                            val missedCnt = filteredActions.count { it.action.status == OfferActionStatus.missed }
                            val expectedTotal = filteredActions.sumOf { it.action.expectedRewardAmount }
                            val receivedTotal = filteredActions.sumOf { it.action.receivedRewardAmount }
                            val combinedNet = filteredActions.sumOf { it.combinedActionNetProfit }
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                FirozaCard(containerColor = AppColors.InfoSoft) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Text(
                                            text = "অ্যাকশন সারসংক্ষেপ: মোট $totalCnt • অর্জিত $achievedCnt • চলমান $inProgCnt • মিসড $missedCnt",
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 13.sp,
                                            color = AppColors.Info
                                        )
                                        PnLMetricRow("প্রত্যাশিত বনাম প্রাপ্ত বোনাস", "${Fmt.taka(receivedTotal)} / ${Fmt.taka(expectedTotal)}")
                                        PnLMetricRow(
                                            "লিংকড সেলস ও বোনাসসহ মোট লাভ/লস",
                                            signedTakaStr(combinedNet),
                                            signedColor(combinedNet),
                                            bold = true
                                        )
                                    }
                                }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    ActionPnLFilter.entries.forEach { f ->
                                        FilterChip(
                                            selected = actionFilter == f,
                                            onClick = { actionFilter = f },
                                            label = { Text(f.labelBn, fontSize = 12.sp) },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = AppColors.InfoSoft,
                                                selectedLabelColor = AppColors.Info
                                            ),
                                            border = null
                                        )
                                    }
                                }
                            }
                        }

                        if (filteredActions.isEmpty()) {
                            item {
                                EmptyState(
                                    title = "কোনো অফার বা অ্যাকশন যোগ হয়নি",
                                    subtitle = "নিচের \"নতুন অ্যাকশন\" বোতাম চেপে মাস শেষে বা অফার শেষে কী অ্যাসিভ হয়েছে, কী বাকি ও কত লাভ হয়েছে তা ট্র্যাক করুন।",
                                    icon = Icons.Outlined.Flag
                                )
                            }
                        } else {
                            items(filteredActions, key = { it.action.id }) { pnl ->
                                OfferActionPnLCard(
                                    pnl = pnl,
                                    onEdit = { onEditOfferAction(pnl.action.id) },
                                    onDelete = { pendingDeleteAction = pnl },
                                    onUpdateStatus = { newStatus ->
                                        onUpdateOfferActionStatus(pnl.action, newStatus)
                                        onShowMessage("অ্যাকশনের অবস্থা আপডেট হয়েছে: ${newStatus.labelBn}")
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
