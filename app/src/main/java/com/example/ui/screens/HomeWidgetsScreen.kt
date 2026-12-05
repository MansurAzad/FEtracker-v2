package com.example.ui.screens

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.AddToHomeScreen
import androidx.compose.material.icons.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.outlined.Widgets
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.example.R
import com.example.core.security.AppPermission
import com.example.core.utils.Fmt
import com.example.ui.components.FirozaCard
import com.example.ui.theme.AppColors
import com.example.ui.viewmodel.TrackerUiState
import com.example.widget.FirozaWidgetSpec
import com.example.widget.WidgetDestinations
import com.example.widget.WidgetRefreshCoordinator
import com.example.widget.WidgetSnapshotLoader
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeWidgetsScreen(
    state: TrackerUiState,
    onBack: () -> Unit,
    onToggleMaskSensitive: (Boolean) -> Unit,
    onRefreshAllWidgets: () -> Unit,
    onOpenWidgetDestination: (String) -> Unit,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var placedCounts by remember {
        mutableStateOf(WidgetRefreshCoordinator.installedInstanceCounts(context))
    }
    val canPin = remember(context) { WidgetRefreshCoordinator.canRequestPin(context) }

    LaunchedEffect(lifecycleOwner) {
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            placedCounts = WidgetRefreshCoordinator.installedInstanceCounts(context)
        }
    }

    val totalPlaced = placedCounts.values.sum()
    val previewMap = remember(state) { buildLivePreviewMap(state) }

    Scaffold(
        containerColor = AppColors.Background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = AppColors.Background),
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("home_widgets_back_btn")) {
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
                            text = "হোম স্ক্রিন উইজেট (১০টি)",
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp,
                            color = AppColors.TextPrimary
                        )
                        Text(
                            text = if (totalPlaced > 0) "সক্রিয় উইজেট: ${totalPlaced}টি" else "হোম স্ক্রিনে প্রয়োজনীয় উইজেট যোগ করুন",
                            fontSize = 12.sp,
                            color = AppColors.TextSecondary
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = {
                            onRefreshAllWidgets()
                            placedCounts = WidgetRefreshCoordinator.installedInstanceCounts(context)
                            onShowMessage("সব হোম স্ক্রিন উইজেট রিফ্রেশ করা হয়েছে")
                        },
                        modifier = Modifier.testTag("home_widgets_refresh_all_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Refresh,
                            contentDescription = "সব উইজেট রিফ্রেশ",
                            tint = AppColors.Primary
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .testTag("home_widgets_list"),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                FirozaCard(
                    containerColor = AppColors.PrimarySoft,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Outlined.Widgets,
                                contentDescription = null,
                                tint = AppColors.PrimaryDark,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "১-ট্যাপে হোম স্ক্রিনে যোগ ও প্রাইভেসি নিয়ন্ত্রণ",
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 14.5.sp,
                                color = AppColors.TextPrimary
                            )
                        }
                        Text(
                            text = if (canPin) {
                                "নিচের প্রতিটি উইজেটের 'হোম স্ক্রিনে যোগ করুন' বাটনে ট্যাপ করুন, অথবা ফোনের হোম স্ক্রিনে লং-প্রেস করে Widgets > Firoza Tracker থেকে যোগ করুন।"
                            } else {
                                "ফোনের হোম স্ক্রিনে ফাঁকা জায়গায় লং-প্রেস করে Widgets > Firoza Tracker নির্বাচন করে যেকোনো উইজেট যোগ করতে পারবেন।"
                            },
                            fontSize = 12.sp,
                            color = AppColors.TextSecondary
                        )
                    }
                }
            }

            item {
                FirozaCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(AppColors.WarningSoft),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.VisibilityOff,
                                contentDescription = null,
                                tint = AppColors.Warning,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "উইজেট প্রাইভেসি মাস্ক (•••)",
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                color = AppColors.TextPrimary
                            )
                            Text(
                                text = "চালু করলে হোম স্ক্রিনের উইজেটে লাভ-ক্ষতি (P&L), ক্যাশ ব্যালেন্স ও স্টক মূল্য লুকানো থাকবে।",
                                fontSize = 11.5.sp,
                                color = AppColors.TextSecondary
                            )
                        }
                        Switch(
                            checked = state.appPrefs.widgetMaskSensitive,
                            onCheckedChange = { checked ->
                                onToggleMaskSensitive(checked)
                                onShowMessage(
                                    if (checked) "উইজেট প্রাইভেসি মাস্ক চালু হয়েছে"
                                    else "উইজেট প্রাইভেসি মাস্ক বন্ধ হয়েছে"
                                )
                            },
                            colors = SwitchDefaults.colors(checkedTrackColor = AppColors.Primary),
                            modifier = Modifier.testTag("home_widgets_privacy_switch")
                        )
                    }
                }
            }

            items(FirozaWidgetSpec.entries, key = { it.id }) { spec ->
                val count = placedCounts[spec] ?: 0
                val preview = previewMap[spec] ?: "ডেটা প্রস্তুত"
                FirozaCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("widget_hub_card_${spec.id}")
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = spec.titleBn,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 14.5.sp,
                                    color = AppColors.TextPrimary
                                )
                                Text(
                                    text = spec.subtitleBn,
                                    fontSize = 12.sp,
                                    color = AppColors.TextSecondary
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (count > 0) AppColors.SuccessSoft else AppColors.Background)
                                        .padding(horizontal = 8.dp, vertical = 4.dp)
                                ) {
                                    Text(
                                        text = if (count > 0) "যোগ করা: $count" else spec.defaultSizeLabel,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (count > 0) AppColors.Success else AppColors.TextSecondary
                                    )
                                }
                            }
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(AppColors.Background)
                                .padding(horizontal = 10.dp, vertical = 8.dp)
                        ) {
                            Text(
                                text = "লাইভ প্রিভিউ: $preview",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = AppColors.TextPrimary
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = {
                                    val launched = WidgetRefreshCoordinator.requestPinWidget(context, spec)
                                    if (launched) {
                                        onShowMessage("'${spec.titleBn}' হোম স্ক্রিনে পিন রিকোয়েস্ট পাঠানো হয়েছে")
                                    } else {
                                        onShowMessage("এই লঞ্চারে সরাসরি পিন সমর্থিত নয় — হোম স্ক্রিনে লং-প্রেস করে Widgets থেকে যোগ করুন")
                                    }
                                    placedCounts = WidgetRefreshCoordinator.installedInstanceCounts(context)
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = AppColors.Primary),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("pin_widget_btn_${spec.id}")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.AddToHomeScreen,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "হোম স্ক্রিনে যোগ",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1
                                )
                            }

                            OutlinedButton(
                                onClick = { onOpenWidgetDestination(spec.previewDestination) },
                                modifier = Modifier.testTag("open_widget_dest_btn_${spec.id}")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.OpenInNew,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "খুলুন",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(12.dp)) }
        }
    }
}

private fun buildLivePreviewMap(state: TrackerUiState): Map<FirozaWidgetSpec, String> {
    val zone = ZoneId.systemDefault()
    val today = LocalDate.now(zone)
    val startMillis = today.atStartOfDay(zone).toInstant().toEpochMilli()
    val endMillis = today.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()

    val todayDailyAmt = state.dailySales.filter { it.saleDateMillis in startMillis until endMillis }.sumOf { it.totalAmount }
    val todayEmiAmt = state.installmentSales.filter { it.saleDateMillis in startMillis until endMillis }.sumOf { it.totalPrice }
    val masked = !state.appPrefs.activeUserIsActive || state.appPrefs.widgetMaskSensitive
    val canPnL = state.hasPermission(AppPermission.VIEW_PROFIT_LOSS) && !masked
    val canCash = state.hasPermission(AppPermission.VIEW_CASH_BOOK) && !masked

    val lastScan = state.scanHistory.maxByOrNull { it.scannedAtMillis }

    return mapOf(
        FirozaWidgetSpec.TODAY_SALES to "আজ নগদ ${Fmt.taka(todayDailyAmt)} • কিস্তি ${Fmt.taka(todayEmiAmt)}",
        FirozaWidgetSpec.MONTHLY_TARGET to "${state.totalAchievedQty}/${state.totalTargetQty} পিস (${Fmt.percent(state.overallQtyProgress * 100.0)})",
        FirozaWidgetSpec.SCANNER_LAUNCHER to (lastScan?.let { "${it.headlineBn}: ${it.rawValue}" } ?: "মোট ${state.scanHistory.size}টি স্ক্যান"),
        FirozaWidgetSpec.PROFIT_LOSS to if (canPnL) "নিট ${Fmt.taka(state.pnlSummary.totalNetProfit)} (${Fmt.percent(state.pnlSummary.totalProfitMarginPercent)})" else "সুরক্ষিত (রোল/মাস্ক চালু)",
        FirozaWidgetSpec.INSTALLMENT_ALERT to "ওভারডিউ ${state.overdueSettlementCount}টি • বাকি ${Fmt.taka(state.totalPartnerOutstanding)}",
        FirozaWidgetSpec.CASH_BOOK to if (canCash) "ব্যালেন্স ${Fmt.taka(state.cashBookBalance)}" else "সুরক্ষিত (রোল/মাস্ক চালু)",
        FirozaWidgetSpec.STOCK_COUNTER to "ইন-স্টক ${state.inStockCount} পিস • বিক্রি ${state.soldStockCount} পিস",
        FirozaWidgetSpec.INCENTIVE_CLAIM to "অটো ${Fmt.taka(state.totalAutoEstimatedIncentive)} • পেন্ডিং ${state.pendingClaims}টি",
        FirozaWidgetSpec.REMINDERS to "মোট সতর্কতা ${state.pendingRemindersCount}টি (${state.reminders.count { !it.completed }} কাস্টম)",
        FirozaWidgetSpec.CLOUD_SYNC to "${state.appPrefs.activeStaffName} (${state.appPrefs.activeRole.labelBn}) • ${WidgetSnapshotLoader.syncStatusSummaryBn(state.cloudSession, state.pendingOutboxCount)}"
    )
}
