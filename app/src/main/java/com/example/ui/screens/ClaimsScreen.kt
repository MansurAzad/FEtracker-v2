package com.example.ui.screens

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
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Clear
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.FilterAlt
import androidx.compose.material.icons.outlined.Paid
import androidx.compose.material.icons.outlined.PendingActions
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.core.constants.brandById
import com.example.core.constants.kBrands
import com.example.core.utils.Fmt
import com.example.data.model.Claim
import com.example.data.model.ClaimStatus
import com.example.ui.components.BrandLogo
import com.example.ui.components.EmptyState
import com.example.ui.components.FirozaCard
import com.example.ui.components.StatCard
import com.example.ui.theme.AppColors
import com.example.ui.viewmodel.TrackerUiState

private enum class ClaimFilter(val label: String, val status: ClaimStatus?) {
    ALL("সব", null),
    PENDING("অপেক্ষমাণ", ClaimStatus.pending),
    APPROVED("অনুমোদিত", ClaimStatus.approved),
    PAID("পরিশোধিত", ClaimStatus.paid)
}

private fun claimStatusColor(status: ClaimStatus): Color = when (status) {
    ClaimStatus.pending -> AppColors.Warning
    ClaimStatus.approved -> AppColors.Info
    ClaimStatus.paid -> AppColors.Success
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ClaimsScreen(
    state: TrackerUiState,
    initialStatusFilter: String? = null,
    onBack: () -> Unit,
    onAddClaim: () -> Unit,
    onEditClaim: (String) -> Unit,
    onChangeStatus: (String, ClaimStatus) -> Unit,
    onDeleteClaim: (String) -> Unit
) {
    var filter by remember(initialStatusFilter) {
        mutableStateOf(
            when (initialStatusFilter) {
                ClaimStatus.pending.name -> ClaimFilter.PENDING
                ClaimStatus.approved.name -> ClaimFilter.APPROVED
                ClaimStatus.paid.name -> ClaimFilter.PAID
                else -> ClaimFilter.ALL
            }
        )
    }
    var selectedBrandId by remember { mutableStateOf<String?>(null) }
    var searchQuery by remember { mutableStateOf("") }
    var deleteConfirmClaim by remember { mutableStateOf<Claim?>(null) }

    val filteredClaims = remember(state.claims, filter, selectedBrandId, searchQuery) {
        val needle = searchQuery.trim().lowercase()
        state.claims.filter { claim ->
            val matchesStatus = filter.status == null || claim.status == filter.status
            val matchesBrand = selectedBrandId == null || claim.brandId == selectedBrandId
            val matchesQuery = needle.isEmpty() ||
                claim.title.lowercase().contains(needle) ||
                claim.status.labelBn.lowercase().contains(needle) ||
                brandById(claim.brandId).name.lowercase().contains(needle)
            matchesStatus && matchesBrand && matchesQuery
        }
    }

    deleteConfirmClaim?.let { targetClaim ->
        AlertDialog(
            onDismissRequest = { deleteConfirmClaim = null },
            containerColor = AppColors.Surface,
            title = { Text("ক্লেইম মুছে ফেলবেন?", fontWeight = FontWeight.Bold) },
            text = { Text("\"${targetClaim.title}\" (${Fmt.taka(targetClaim.amount)}) স্থায়ীভাবে মুছে যাবে।") },
            confirmButton = {
                Button(
                    onClick = {
                        deleteConfirmClaim = null
                        onDeleteClaim(targetClaim.id)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AppColors.Danger)
                ) {
                    Text("মুছুন")
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteConfirmClaim = null }) { Text("না") }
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
                        text = "ক্লেইম (${state.claims.size} টি)",
                        fontWeight = FontWeight.Bold,
                        fontSize = 19.sp,
                        color = AppColors.TextPrimary
                    )
                }
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onAddClaim,
                containerColor = AppColors.Primary,
                contentColor = Color.White,
                icon = { Icon(Icons.Outlined.Add, contentDescription = null) },
                text = { Text("নতুন ক্লেইম", fontWeight = FontWeight.SemiBold) },
                modifier = Modifier.testTag("add_claim_fab")
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 88.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    StatCard(
                        title = "অপেক্ষমাণ (${state.pendingClaims} টি)",
                        value = Fmt.taka(state.totalPendingClaimsAmount),
                        icon = Icons.Outlined.PendingActions,
                        color = AppColors.Warning,
                        modifier = Modifier.weight(1f),
                        onClick = { filter = ClaimFilter.PENDING }
                    )
                    StatCard(
                        title = "অনুমোদিত",
                        value = Fmt.taka(state.totalApprovedClaimsAmount),
                        icon = Icons.Outlined.CheckCircle,
                        color = AppColors.Info,
                        modifier = Modifier.weight(1f),
                        onClick = { filter = ClaimFilter.APPROVED }
                    )
                    StatCard(
                        title = "পরিশোধিত",
                        value = Fmt.taka(state.totalPaidClaimsAmount),
                        icon = Icons.Outlined.Paid,
                        color = AppColors.Success,
                        modifier = Modifier.weight(1f),
                        onClick = { filter = ClaimFilter.PAID }
                    )
                }
            }

            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("ক্লেইমের নাম, ব্র্যান্ড বা স্ট্যাটাস খুঁজুন", fontSize = 13.5.sp) },
                    leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Outlined.Clear, contentDescription = "খোঁজ মুছুন")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("claims_search_input")
                )
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ClaimFilter.entries.forEach { f ->
                            FilterChip(
                                selected = filter == f,
                                onClick = { filter = f },
                                label = { Text(f.label, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = AppColors.PrimarySoft,
                                    selectedLabelColor = AppColors.PrimaryDark
                                ),
                                border = null
                            )
                        }
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = selectedBrandId == null,
                            onClick = { selectedBrandId = null },
                            label = { Text("সব ব্র্যান্ড", fontSize = 12.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = AppColors.InfoSoft,
                                selectedLabelColor = AppColors.Info
                            ),
                            border = null
                        )
                        kBrands.forEach { b ->
                            FilterChip(
                                selected = selectedBrandId == b.id,
                                onClick = { selectedBrandId = b.id },
                                label = { Text(b.name.substringBefore(" "), fontSize = 12.sp) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = b.color.copy(alpha = 0.14f),
                                    selectedLabelColor = b.color
                                ),
                                border = null
                            )
                        }
                    }
                }
            }

            if (state.claims.isEmpty()) {
                item {
                    EmptyState(
                        title = "কোনো ক্লেইম নেই",
                        subtitle = "ইনসেনটিভ পাওনা হলে নিচের \"নতুন ক্লেইম\" বোতাম চেপে যোগ করুন",
                        icon = Icons.Outlined.ReceiptLong
                    )
                }
            } else if (filteredClaims.isEmpty()) {
                item {
                    EmptyState(
                        title = "এই ফিল্টারে কোনো ক্লেইম নেই",
                        subtitle = "অন্য স্ট্যাটাস বা ব্র্যান্ড ফিল্টার বেছে দেখুন",
                        icon = Icons.Outlined.FilterAlt
                    )
                }
            } else {
                items(filteredClaims, key = { it.id }) { claim ->
                    val brand = brandById(claim.brandId)
                    val sColor = claimStatusColor(claim.status)
                    FirozaCard(modifier = Modifier.testTag("claim_card_${claim.id}")) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                BrandLogo(brand = brand, size = 48.dp)
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = claim.title,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 16.sp,
                                        color = AppColors.TextPrimary
                                    )
                                    Text(
                                        text = "${brand.name} • ${Fmt.date(claim.dateMillis)}",
                                        fontSize = 13.sp,
                                        color = AppColors.TextSecondary
                                    )
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = Fmt.taka(claim.amount),
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 16.sp,
                                        color = AppColors.TextPrimary
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Surface(
                                        shape = RoundedCornerShape(99.dp),
                                        color = sColor.copy(alpha = 0.12f)
                                    ) {
                                        Text(
                                            text = claim.status.labelBn,
                                            color = sColor,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    modifier = Modifier
                                        .weight(1f)
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    ClaimStatus.entries.forEach { targetStatus ->
                                        val selected = claim.status == targetStatus
                                        val chipColor = claimStatusColor(targetStatus)
                                        FilterChip(
                                            selected = selected,
                                            onClick = {
                                                if (!selected) {
                                                    onChangeStatus(claim.id, targetStatus)
                                                }
                                            },
                                            label = {
                                                Text(
                                                    text = targetStatus.labelBn,
                                                    fontSize = 11.5.sp,
                                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                                )
                                            },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = chipColor.copy(alpha = 0.16f),
                                                selectedLabelColor = chipColor
                                            ),
                                            border = null,
                                            modifier = Modifier.testTag("claim_status_${claim.id}_${targetStatus.name}")
                                        )
                                    }
                                }

                                Row {
                                    IconButton(
                                        onClick = { onEditClaim(claim.id) },
                                        modifier = Modifier.size(38.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Edit,
                                            contentDescription = "এডিট",
                                            tint = AppColors.TextSecondary,
                                            modifier = Modifier.size(19.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(4.dp))
                                    IconButton(
                                        onClick = { deleteConfirmClaim = claim },
                                        modifier = Modifier.size(38.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Delete,
                                            contentDescription = stringResource(R.string.cd_delete),
                                            tint = AppColors.Danger,
                                            modifier = Modifier.size(19.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
