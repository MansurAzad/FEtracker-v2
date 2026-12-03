package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.core.constants.brandById
import com.example.core.constants.kBrands
import com.example.core.security.AppPermission
import com.example.core.security.RoleAccessControl
import com.example.core.utils.Fmt
import com.example.core.utils.IdGenerator
import com.example.core.utils.ValidationUtils
import com.example.data.model.StaffMember
import com.example.data.model.UserRole
import com.example.ui.components.EmptyState
import com.example.ui.components.FirozaCard
import com.example.ui.theme.AppColors
import com.example.ui.viewmodel.TrackerUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StaffShopScreen(
    state: TrackerUiState,
    onBack: () -> Unit,
    onSaveStaff: (StaffMember) -> Unit,
    onDeleteStaff: (String) -> Unit,
    onSwitchActiveRole: (String, UserRole, Map<String, Boolean>, Boolean, String) -> Unit,
    onOpenShopProfile: () -> Unit,
    onOpenAdminDashboard: () -> Unit = {},
    onShowMessage: (String) -> Unit
) {
    var roleFilter by remember { mutableStateOf<UserRole?>(null) }
    var editing by remember { mutableStateOf<StaffMember?>(null) }
    var showForm by remember { mutableStateOf(false) }
    var pendingDelete by remember { mutableStateOf<StaffMember?>(null) }

    val filtered = remember(state.staffMembers, roleFilter) {
        state.staffMembers.filter { roleFilter == null || it.role == roleFilter }
    }

    if (showForm) {
        BackHandler { showForm = false; editing = null }
        StaffEditorForm(
            initial = editing,
            defaultBranch = state.shopProfile.shopName,
            onCancel = { showForm = false; editing = null },
            onSave = { member ->
                onSaveStaff(member)
                onShowMessage("${member.name} সেভ হয়েছে")
                showForm = false
                editing = null
            }
        )
        return
    }

    pendingDelete?.let { member ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            containerColor = AppColors.Surface,
            title = { Text("স্টাফ/রিটেইলার মুছবেন?", fontWeight = FontWeight.Bold) },
            text = { Text("${member.name}-কে তালিকা থেকে মুছে ফেলা হবে।") },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteStaff(member.id)
                        pendingDelete = null
                        onShowMessage("সদস্য মোছা হয়েছে")
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AppColors.Danger)
                ) { Text("মুছে ফেলুন") }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) { Text("বাতিল") }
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
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = stringResource(R.string.cd_back), tint = AppColors.TextPrimary)
                    }
                },
                title = {
                    Text(
                        text = "দোকান, স্টাফ ও রিটেইলার",
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        color = AppColors.TextPrimary
                    )
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { editing = null; showForm = true },
                containerColor = AppColors.Primary,
                contentColor = Color.White,
                modifier = Modifier.testTag("add_staff_fab")
            ) {
                Icon(Icons.Outlined.Add, contentDescription = "নতুন স্টাফ বা রিটেইলার যোগ করুন")
            }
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
                FirozaCard(containerColor = AppColors.PrimarySoft) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Outlined.Storefront, contentDescription = null, tint = AppColors.PrimaryDark)
                            Spacer(modifier = Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(state.shopProfile.shopName, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp, color = AppColors.TextPrimary)
                                Text(
                                    text = "সক্রিয় ব্যবহারকারী: ${state.appPrefs.activeStaffName} (${state.appPrefs.activeRole.labelBn})",
                                    fontSize = 12.5.sp,
                                    color = AppColors.PrimaryDark,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            OutlinedButton(onClick = onOpenShopProfile, shape = RoundedCornerShape(10.dp)) {
                                Text("প্রোফাইল", fontSize = 12.sp)
                            }
                        }
                        Text(
                            text = "মোট সদস্য: ${state.staffMembers.size} জন • সক্রিয়: ${state.staffMembers.count { it.active }} জন • রিটেইলার: ${state.staffMembers.count { it.role == UserRole.RETAILER }} জন",
                            fontSize = 12.sp,
                            color = AppColors.TextSecondary
                        )
                        if (state.isAdmin) {
                            OutlinedButton(
                                onClick = onOpenAdminDashboard,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.testTag("staff_open_admin_dashboard")
                            ) {
                                Text("অ্যাডমিন কন্ট্রোল ও ক্লাউড টিম দেখুন", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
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
                    FilterChip(
                        selected = roleFilter == null,
                        onClick = { roleFilter = null },
                        label = { Text("সব (${state.staffMembers.size})") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = AppColors.PrimarySoft,
                            selectedLabelColor = AppColors.PrimaryDark
                        )
                    )
                    UserRole.entries.forEach { role ->
                        FilterChip(
                            selected = roleFilter == role,
                            onClick = { roleFilter = role },
                            label = { Text(role.labelBn.substringBefore(" ")) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = AppColors.PrimarySoft,
                                selectedLabelColor = AppColors.PrimaryDark
                            )
                        )
                    }
                }
            }

            if (filtered.isEmpty()) {
                item {
                    EmptyState(
                        icon = Icons.Outlined.Badge,
                        title = "কোনো স্টাফ বা রিটেইলার যোগ করা হয়নি",
                        subtitle = "দোকানের ম্যানেজার, সেলস স্টাফ ও রিটেইলারদের তালিকা ও শাখা এখানে রাখুন এবং অ্যাক্টিভ ইউজার সুইচ করুন।"
                    )
                }
            } else {
                items(filtered, key = { it.id }) { m ->
                    val isCurrent = state.appPrefs.activeStaffName == m.name && state.appPrefs.activeRole == m.role
                    val brandSales = if (m.assignedBrandId.isNotBlank()) {
                        state.dailySalesForBrand(m.assignedBrandId).sumOf { it.totalAmount }
                    } else 0.0
                    FirozaCard(
                        containerColor = if (isCurrent) AppColors.SuccessSoft else AppColors.Surface,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("staff_card_${m.id}")
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(if (m.active) AppColors.PrimarySoft else AppColors.Border),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Outlined.AdminPanelSettings, contentDescription = null, tint = AppColors.PrimaryDark)
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${m.name}${if (!m.active) " (নিষ্ক্রিয়)" else ""}",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 15.sp,
                                        color = AppColors.TextPrimary
                                    )
                                    Text(
                                        text = "${m.role.labelBn}${if (m.branchOrShop.isNotBlank()) " • ${m.branchOrShop}" else ""}",
                                        fontSize = 12.5.sp,
                                        color = AppColors.TextSecondary
                                    )
                                }
                                IconButton(onClick = { editing = m; showForm = true }) {
                                    Icon(Icons.Outlined.Edit, contentDescription = "সম্পাদনা", tint = AppColors.Primary)
                                }
                                IconButton(onClick = { pendingDelete = m }) {
                                    Icon(Icons.Outlined.DeleteOutline, contentDescription = "মুছুন", tint = AppColors.Danger)
                                }
                            }
                            if (m.phone.isNotBlank() || m.email.isNotBlank()) {
                                val contact = listOfNotNull(
                                    m.phone.takeIf { it.isNotBlank() }?.let { "ফোন: $it" },
                                    m.email.takeIf { it.isNotBlank() }?.let { "ইমেইল: $it" }
                                ).joinToString(" • ")
                                Text(contact, fontSize = 12.5.sp, color = AppColors.TextSecondary)
                            }
                            if (m.permissionsOverride.isNotEmpty()) {
                                Text(
                                    text = "বিশেষ পারমিশন রুল: ${m.permissionsOverride.size} টি কাস্টম সেটিংস",
                                    fontSize = 12.sp,
                                    color = AppColors.PrimaryDark,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            if (m.assignedBrandId.isNotBlank()) {
                                val brand = brandById(m.assignedBrandId)
                                Text(
                                    text = "দায়িত্বপ্রাপ্ত ব্র্যান্ড: ${brand.name} • নগদ বিক্রি: ${Fmt.taka(brandSales)}",
                                    fontSize = 12.5.sp,
                                    color = AppColors.Info,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            if (m.note.isNotBlank()) {
                                Text(m.note, fontSize = 12.sp, color = AppColors.TextSecondary)
                            }
                            OutlinedButton(
                                onClick = {
                                    onSwitchActiveRole(
                                        m.name,
                                        m.role,
                                        m.permissionsOverride,
                                        m.active,
                                        m.assignedBrandId
                                    )
                                    onShowMessage("সক্রিয় ইউজার এখন: ${m.name} (${m.role.labelBn})")
                                },
                                enabled = !isCurrent && m.active,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.testTag("activate_staff_${m.id}")
                            ) {
                                if (isCurrent) {
                                    Icon(Icons.Outlined.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp), tint = AppColors.Success)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("বর্তমানে সক্রিয় (অডিটে নাম যাবে)")
                                } else {
                                    Text("এই ইউজার হিসেবে কাজ করুন")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun StaffEditorForm(
    initial: StaffMember?,
    defaultBranch: String,
    onCancel: () -> Unit,
    onSave: (StaffMember) -> Unit
) {
    var name by remember { mutableStateOf(initial?.name.orEmpty()) }
    var phone by remember { mutableStateOf(initial?.phone.orEmpty()) }
    var email by remember { mutableStateOf(initial?.email.orEmpty()) }
    var role by remember { mutableStateOf(initial?.role ?: UserRole.STAFF) }
    var branch by remember { mutableStateOf(initial?.branchOrShop ?: defaultBranch) }
    var brandId by remember { mutableStateOf(initial?.assignedBrandId.orEmpty()) }
    var active by remember { mutableStateOf(initial?.active ?: true) }
    var note by remember { mutableStateOf(initial?.note.orEmpty()) }
    var overrides by remember { mutableStateOf(initial?.permissionsOverride ?: emptyMap()) }
    var error by remember { mutableStateOf<String?>(null) }

    Scaffold(
        containerColor = AppColors.Background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = AppColors.Background),
                navigationIcon = {
                    IconButton(onClick = onCancel) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = stringResource(R.string.cd_back))
                    }
                },
                title = { Text(if (initial == null) "নতুন স্টাফ / রিটেইলার" else "সদস্য আপডেট", fontWeight = FontWeight.Bold) }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it; error = null },
                label = { Text("নাম *") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("staff_name_input")
            )
            OutlinedTextField(
                value = phone,
                onValueChange = { phone = it; error = null },
                label = { Text("মোবাইল নম্বর") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = email,
                onValueChange = { email = it; error = null },
                label = { Text("ইমেইল (মাল্টি-ডিভাইস লগইনের জন্য)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("staff_email_input")
            )
            Text("রোল / পদবি", fontWeight = FontWeight.SemiBold, fontSize = 13.5.sp, color = AppColors.TextSecondary)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                UserRole.entries.forEach { r ->
                    FilterChip(
                        selected = role == r,
                        onClick = { role = r },
                        label = { Text(r.labelBn) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = AppColors.PrimarySoft,
                            selectedLabelColor = AppColors.PrimaryDark
                        )
                    )
                }
            }
            OutlinedTextField(
                value = branch,
                onValueChange = { branch = it },
                label = { Text("শাখা / দোকানের নাম") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            )
            Text("দায়িত্বপ্রাপ্ত ব্র্যান্ড (ঐচ্ছিক)", fontWeight = FontWeight.SemiBold, fontSize = 13.5.sp, color = AppColors.TextSecondary)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = brandId.isBlank(),
                    onClick = { brandId = "" },
                    label = { Text("সব ব্র্যান্ড") }
                )
                kBrands.forEach { b ->
                    FilterChip(
                        selected = brandId == b.id,
                        onClick = { brandId = b.id },
                        label = { Text(b.name.substringBefore(" ")) }
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("সক্রিয় সদস্য (Active)", fontWeight = FontWeight.SemiBold, color = AppColors.TextPrimary)
                Switch(checked = active, onCheckedChange = { active = it })
            }

            if (role != UserRole.OWNER) {
                val defaults = remember(role) { RoleAccessControl.defaultPermissionsFor(role) }
                FirozaCard(containerColor = AppColors.Background) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("ফিচার অ্যাক্সেস রুল (RBAC)", fontWeight = FontWeight.Bold, fontSize = 13.5.sp, color = AppColors.TextPrimary)
                            TextButton(onClick = { overrides = emptyMap() }) {
                                Text("রোল ডিফল্ট", fontSize = 12.sp)
                            }
                        }
                        AppPermission.entries.forEach { perm ->
                            val enabled = overrides[perm.key] ?: (perm in defaults)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(perm.labelBn, fontSize = 12.5.sp, color = AppColors.TextPrimary, modifier = Modifier.weight(1f))
                                Switch(
                                    checked = enabled,
                                    onCheckedChange = { checked ->
                                        val next = overrides.toMutableMap()
                                        if (checked == (perm in defaults)) {
                                            next.remove(perm.key)
                                        } else {
                                            next[perm.key] = checked
                                        }
                                        overrides = next
                                    }
                                )
                            }
                        }
                    }
                }
            }

            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                label = { Text("নোট / কমিশন শর্ত") },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            )
            error?.let { Text(it, color = AppColors.Danger, fontSize = 13.sp, fontWeight = FontWeight.SemiBold) }
            Button(
                onClick = {
                    val cleanName = name.trim()
                    when {
                        cleanName.isBlank() -> error = "নাম লিখুন"
                        !ValidationUtils.isValidBdPhoneOrBlank(phone) -> error = "সঠিক মোবাইল নম্বর দিন"
                        else -> onSave(
                            StaffMember(
                                id = initial?.id ?: IdGenerator.newId("staff"),
                                name = cleanName,
                                phone = phone.trim(),
                                email = email.trim(),
                                role = role,
                                branchOrShop = branch.trim(),
                                assignedBrandId = brandId,
                                active = active,
                                permissionsOverride = overrides,
                                deviceTag = initial?.deviceTag.orEmpty(),
                                note = note.trim(),
                                createdAtMillis = initial?.createdAtMillis ?: System.currentTimeMillis()
                            )
                        )
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = AppColors.Primary),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("save_staff_button")
            ) { Text("সেভ করুন", fontWeight = FontWeight.Bold) }
        }
    }
}
