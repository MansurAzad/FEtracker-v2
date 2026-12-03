package com.example.ui.screens

import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.History
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.constants.brandById
import com.example.core.constants.kBrands
import com.example.core.utils.Fmt
import com.example.ui.components.BrandCard
import com.example.ui.components.BrandLogo
import com.example.ui.components.EmptyState
import com.example.ui.components.FirozaCard
import com.example.ui.theme.AppColors
import com.example.ui.viewmodel.TrackerUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TargetsScreen(
    state: TrackerUiState,
    onEditTarget: (String) -> Unit,
    onQuickIncrement: (String) -> Unit,
    onArchiveMonth: (archivedLabel: String, nextLabel: String, carryOver: Boolean) -> Unit = { _, _, _ -> },
    onDeleteArchivedMonth: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    var showHistoryTab by rememberSaveable { mutableStateOf(false) }
    var selectedArchiveMonth by rememberSaveable { mutableStateOf<String?>(null) }
    var showArchiveDialog by rememberSaveable { mutableStateOf(false) }
    var archiveMonthInput by rememberSaveable { mutableStateOf(state.shopProfile.activeMonth) }
    var nextMonthInput by rememberSaveable { mutableStateOf("") }
    var carryOverTargets by rememberSaveable { mutableStateOf(true) }
    var deleteMonthConfirm by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(state.archivedMonthLabels) {
        if (selectedArchiveMonth == null || selectedArchiveMonth !in state.archivedMonthLabels) {
            selectedArchiveMonth = state.archivedMonthLabels.firstOrNull()
        }
    }

    if (showArchiveDialog) {
        AlertDialog(
            onDismissRequest = { showArchiveDialog = false },
            containerColor = AppColors.Surface,
            title = { Text("মাস শেষ ও সংরক্ষণ করুন", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "চলতি মাসের সব ব্র্যান্ডের টার্গেট ও অর্জন 'পুরনো মাসের হিসাব'-এ সংরক্ষিত থাকবে এবং নতুন মাসের জন্য অর্জন ০ থেকে শুরু হবে।",
                        fontSize = 13.sp,
                        color = AppColors.TextSecondary
                    )
                    OutlinedTextField(
                        value = archiveMonthInput,
                        onValueChange = { archiveMonthInput = it },
                        label = { Text("সংরক্ষিত মাসের নাম") },
                        placeholder = { Text("যেমন: জানুয়ারি ২০২৬") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = nextMonthInput,
                        onValueChange = { nextMonthInput = it },
                        label = { Text("নতুন মাসের নাম") },
                        placeholder = { Text("যেমন: ফেব্রুয়ারি ২০২৬") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { carryOverTargets = !carryOverTargets },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = carryOverTargets,
                            onCheckedChange = { carryOverTargets = it },
                            colors = CheckboxDefaults.colors(checkedColor = AppColors.Primary)
                        )
                        Text(
                            text = "নতুন মাসে বর্তমান টার্গেট পরিমাণ বহাল রাখুন",
                            fontSize = 13.sp,
                            color = AppColors.TextPrimary
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val archived = archiveMonthInput.trim().ifBlank { state.shopProfile.activeMonth }
                        val next = nextMonthInput.trim().ifBlank { "নতুন মাস" }
                        showArchiveDialog = false
                        onArchiveMonth(archived, next, carryOverTargets)
                        selectedArchiveMonth = archived
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AppColors.Primary),
                    modifier = Modifier.testTag("confirm_archive_month_button")
                ) {
                    Text("সংরক্ষণ ও রিসেট")
                }
            },
            dismissButton = {
                TextButton(onClick = { showArchiveDialog = false }) { Text("বাতিল") }
            }
        )
    }

    deleteMonthConfirm?.let { monthLabel ->
        AlertDialog(
            onDismissRequest = { deleteMonthConfirm = null },
            containerColor = AppColors.Surface,
            title = { Text("সংরক্ষিত মাস মুছবেন?", fontWeight = FontWeight.Bold) },
            text = { Text("\"$monthLabel\"-এর সব সংরক্ষিত টার্গেট হিসাব স্থায়ীভাবে মুছে যাবে।") },
            confirmButton = {
                Button(
                    onClick = {
                        deleteMonthConfirm = null
                        onDeleteArchivedMonth(monthLabel)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AppColors.Danger)
                ) { Text("মুছুন") }
            },
            dismissButton = {
                TextButton(onClick = { deleteMonthConfirm = null }) { Text("না") }
            }
        )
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
                },
                actions = {
                    FilledTonalButton(
                        onClick = {
                            archiveMonthInput = state.shopProfile.activeMonth
                            nextMonthInput = ""
                            showArchiveDialog = true
                        },
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = AppColors.PrimarySoft,
                            contentColor = AppColors.PrimaryDark
                        ),
                        modifier = Modifier
                            .padding(end = 12.dp)
                            .testTag("targets_archive_month_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Archive,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("মাস শেষ", fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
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
                    FilterChip(
                        selected = !showHistoryTab,
                        onClick = { showHistoryTab = false },
                        leadingIcon = {
                            Icon(Icons.Outlined.CalendarMonth, contentDescription = null, modifier = Modifier.size(16.dp))
                        },
                        label = {
                            Text(
                                text = "চলতি মাস (${state.shopProfile.activeMonth})",
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = AppColors.PrimarySoft,
                            selectedLabelColor = AppColors.PrimaryDark
                        ),
                        border = null,
                        modifier = Modifier.testTag("targets_tab_current")
                    )
                    FilterChip(
                        selected = showHistoryTab,
                        onClick = { showHistoryTab = true },
                        leadingIcon = {
                            Icon(Icons.Outlined.History, contentDescription = null, modifier = Modifier.size(16.dp))
                        },
                        label = {
                            Text(
                                text = "পুরনো মাসের হিসাব (${state.archivedMonthLabels.size})",
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = AppColors.InfoSoft,
                            selectedLabelColor = AppColors.Info
                        ),
                        border = null,
                        modifier = Modifier.testTag("targets_tab_history")
                    )
                }
            }

            if (!showHistoryTab) {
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
            } else {
                val monthLabels = state.archivedMonthLabels
                if (monthLabels.isEmpty()) {
                    item {
                        EmptyState(
                            title = "এখনো কোনো পুরনো মাস সংরক্ষিত হয়নি",
                            subtitle = "মাস শেষে উপরের \"মাস শেষ\" বোতাম চেপে চলতি মাসের টার্গেট ও অর্জন এখানে স্থায়ীভাবে সংরক্ষণ করুন।",
                            icon = Icons.Outlined.History
                        )
                    }
                } else {
                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            monthLabels.forEach { label ->
                                FilterChip(
                                    selected = selectedArchiveMonth == label,
                                    onClick = { selectedArchiveMonth = label },
                                    label = { Text(label, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = AppColors.PrimarySoft,
                                        selectedLabelColor = AppColors.PrimaryDark
                                    ),
                                    border = null
                                )
                            }
                        }
                    }

                    val activeLabel = selectedArchiveMonth ?: monthLabels.first()
                    val snapshots = state.snapshotsForMonth(activeLabel)
                    val totalTQty = snapshots.sumOf { it.targetQty }
                    val totalAQty = snapshots.sumOf { it.achievedQty }
                    val totalTAmt = snapshots.sumOf { it.targetAmount }
                    val totalAAmt = snapshots.sumOf { it.achievedAmount }
                    val progress = if (totalTQty <= 0) 0f else (totalAQty.toFloat() / totalTQty.toFloat()).coerceIn(0f, 1f)
                    val archivedAt = snapshots.maxOfOrNull { it.archivedAtMillis }

                    item {
                        FirozaCard(containerColor = AppColors.InfoSoft) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = activeLabel,
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 17.sp,
                                            color = AppColors.TextPrimary
                                        )
                                        if (archivedAt != null && archivedAt > 0L) {
                                            Text(
                                                text = "সংরক্ষিত: ${Fmt.date(archivedAt)}",
                                                fontSize = 12.sp,
                                                color = AppColors.TextSecondary
                                            )
                                        }
                                    }
                                    Text(
                                        text = Fmt.percent((progress * 100f).toDouble()),
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 17.sp,
                                        color = AppColors.Info
                                    )
                                    IconButton(onClick = { deleteMonthConfirm = activeLabel }) {
                                        Icon(
                                            imageVector = Icons.Outlined.Delete,
                                            contentDescription = "সংরক্ষিত মাস মুছুন",
                                            tint = AppColors.Danger
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                LinearProgressIndicator(
                                    progress = { progress },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(8.dp)
                                        .clip(RoundedCornerShape(99.dp)),
                                    color = AppColors.Info,
                                    trackColor = AppColors.Info.copy(alpha = 0.16f),
                                    strokeCap = StrokeCap.Round
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = "পিস: ${Fmt.qty(totalAQty)} / ${Fmt.qty(totalTQty)} • টাকা: ${Fmt.taka(totalAAmt)} / ${Fmt.taka(totalTAmt)}",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = AppColors.TextPrimary
                                )
                            }
                        }
                    }

                    items(snapshots, key = { it.id }) { snap ->
                        val brand = brandById(snap.brandId)
                        FirozaCard {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    BrandLogo(brand = brand, size = 46.dp)
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = brand.name,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 15.5.sp,
                                            color = AppColors.TextPrimary
                                        )
                                        Text(
                                            text = "অর্জন: ${Fmt.qty(snap.achievedQty)} / টার্গেট: ${Fmt.qty(snap.targetQty)} পিস",
                                            fontSize = 13.sp,
                                            color = AppColors.TextSecondary
                                        )
                                        if (snap.targetAmount > 0.0 || snap.achievedAmount > 0.0) {
                                            Text(
                                                text = "${Fmt.taka(snap.achievedAmount)} / ${Fmt.taka(snap.targetAmount)}",
                                                fontSize = 12.sp,
                                                color = AppColors.TextSecondary
                                            )
                                        }
                                    }
                                    Text(
                                        text = Fmt.percent((snap.progress * 100f).toDouble()),
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 15.sp,
                                        color = brand.color
                                    )
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                LinearProgressIndicator(
                                    progress = { snap.progress },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(99.dp)),
                                    color = brand.color,
                                    trackColor = brand.color.copy(alpha = 0.14f),
                                    strokeCap = StrokeCap.Round
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
