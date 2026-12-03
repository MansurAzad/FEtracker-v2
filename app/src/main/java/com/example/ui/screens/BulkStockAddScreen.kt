package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ArrowDropDown
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.QrCodeScanner
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.core.constants.brandById
import com.example.core.constants.kBrands
import com.example.core.security.AppPermission
import com.example.core.utils.Fmt
import com.example.core.utils.IdGenerator
import com.example.core.utils.ValidationUtils
import com.example.data.model.ImeiConflictFinder
import com.example.data.model.StockItem
import com.example.data.model.StockStatus
import com.example.ui.components.BrandLogo
import com.example.ui.components.FirozaCard
import com.example.ui.theme.AppColors
import com.example.ui.viewmodel.TrackerUiState

data class BulkStockDraftRow(
    val rowId: String = IdGenerator.newId("bsrow"),
    val brandId: String = "vivo",
    val liftingId: String = "",
    val model: String = "",
    val variant: String = "",
    val imei: String = "",
    val buyPriceText: String = "",
    val note: String = ""
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BulkStockAddScreen(
    state: TrackerUiState,
    initialBrandId: String? = null,
    initialImeis: List<String> = emptyList(),
    scannedBatchImeis: List<String>? = null,
    onConsumeScannedBatchImeis: () -> Unit = {},
    onScanBatchImeis: () -> Unit = {},
    onBack: () -> Unit,
    onSaveStockBatch: (List<StockItem>) -> Unit
) {
    val canViewPnl = state.hasPermission(AppPermission.VIEW_PROFIT_LOSS)
    var templateBrandId by remember(initialBrandId) { mutableStateOf(initialBrandId ?: "vivo") }
    var templateLiftingId by remember { mutableStateOf("") }
    var templateModel by remember { mutableStateOf("") }
    var templateVariant by remember { mutableStateOf("") }
    var templateBuyPriceText by remember { mutableStateOf("") }
    var templateImeiInput by remember { mutableStateOf("") }
    var templateQtyWithoutImei by remember { mutableStateOf("1") }
    var templateNote by remember { mutableStateOf("") }
    var formError by remember { mutableStateOf<String?>(null) }

    var brandMenuOpen by remember { mutableStateOf(false) }
    var liftingMenuOpen by remember { mutableStateOf(false) }

    val draftRows = remember {
        mutableStateListOf<BulkStockDraftRow>().apply {
            initialImeis
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .distinctBy { it.lowercase() }
                .forEach { code ->
                    add(
                        BulkStockDraftRow(
                            brandId = initialBrandId ?: "vivo",
                            imei = code
                        )
                    )
                }
        }
    }

    LaunchedEffect(scannedBatchImeis) {
        if (!scannedBatchImeis.isNullOrEmpty()) {
            val existingKeys = draftRows.mapNotNull { it.imei.trim().takeIf(String::isNotEmpty)?.lowercase() }.toMutableSet()
            scannedBatchImeis.forEach { raw ->
                val clean = raw.trim()
                if (clean.isNotEmpty() && existingKeys.add(clean.lowercase())) {
                    draftRows.add(
                        BulkStockDraftRow(
                            brandId = templateBrandId,
                            liftingId = templateLiftingId,
                            model = templateModel.trim(),
                            variant = templateVariant.trim(),
                            imei = clean,
                            buyPriceText = templateBuyPriceText.trim(),
                            note = templateNote.trim()
                        )
                    )
                }
            }
            formError = null
            onConsumeScannedBatchImeis()
        }
    }

    val brandLiftings = remember(state.liftingBatches, templateBrandId) {
        state.liftingBatches.filter { it.brandId == templateBrandId }
    }

    val batchConflicts = remember(
        draftRows.toList(),
        state.stockItems,
        state.dailySales,
        state.installmentSales
    ) {
        ImeiConflictFinder.findStockBatchConflicts(
            draftImeis = draftRows.map { it.imei },
            stockItems = state.stockItems,
            dailySales = state.dailySales,
            installmentSales = state.installmentSales
        )
    }

    fun rowValidationError(row: BulkStockDraftRow): String? {
        if (row.model.trim().isEmpty()) return "মোবাইলের মডেল দিন"
        val cleanImei = row.imei.trim()
        if (cleanImei.isNotEmpty()) {
            val syntaxErr = ImeiConflictFinder.validateImeiFormat(cleanImei, requireNonBlank = false)
            if (syntaxErr != null) return syntaxErr
            val conflict = batchConflicts[cleanImei.lowercase()]
            if (conflict != null) return conflict
        }
        if (row.buyPriceText.isNotBlank() && ValidationUtils.parseNonNegativeDouble(row.buyPriceText) == null) {
            return "সঠিক কেনা দাম দিন"
        }
        return null
    }

    val rowErrors = draftRows.associate { it.rowId to rowValidationError(it) }
    val errorCount = rowErrors.values.count { it != null }
    val totalBuyValue = draftRows.sumOf { ValidationUtils.parseNonNegativeDouble(it.buyPriceText) ?: 0.0 }
    val hasBlankModelRows = draftRows.any { it.model.trim().isBlank() }

    fun addManualToQueue() {
        formError = null
        val cleanModel = templateModel.trim()
        if (templateBuyPriceText.isNotBlank() && ValidationUtils.parseNonNegativeDouble(templateBuyPriceText) == null) {
            formError = "সঠিক কেনা দাম লিখুন"
            return
        }
        val imeiTokens = templateImeiInput
            .split(',', ';', '\n', ' ')
            .map { it.trim() }
            .filter { it.isNotEmpty() }

        if (imeiTokens.isEmpty()) {
            if (cleanModel.isEmpty()) {
                formError = "মোবাইলের মডেল লিখুন"
                return
            }
            val qty = (templateQtyWithoutImei.trim().toIntOrNull() ?: 1).coerceIn(1, 50)
            repeat(qty) {
                draftRows.add(
                    BulkStockDraftRow(
                        brandId = templateBrandId,
                        liftingId = templateLiftingId,
                        model = cleanModel,
                        variant = templateVariant.trim(),
                        imei = "",
                        buyPriceText = templateBuyPriceText.trim(),
                        note = templateNote.trim()
                    )
                )
            }
            templateQtyWithoutImei = "1"
        } else {
            val existingKeys = draftRows.mapNotNull { it.imei.trim().takeIf(String::isNotEmpty)?.lowercase() }.toMutableSet()
            var added = 0
            imeiTokens.forEach { code ->
                if (existingKeys.add(code.lowercase())) {
                    draftRows.add(
                        BulkStockDraftRow(
                            brandId = templateBrandId,
                            liftingId = templateLiftingId,
                            model = cleanModel,
                            variant = templateVariant.trim(),
                            imei = code,
                            buyPriceText = templateBuyPriceText.trim(),
                            note = templateNote.trim()
                        )
                    )
                    added++
                }
            }
            if (added == 0) {
                formError = "এই IMEI ইতিমধ্যেই তালিকায় যুক্ত আছে"
                return
            }
            templateImeiInput = ""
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
                    Column {
                        Text(
                            text = "মাল্টি-প্রোডাক্ট / মাল্টি-IMEI স্টক",
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp,
                            color = AppColors.TextPrimary
                        )
                        Text(
                            text = "একের পর এক IMEI স্ক্যান বা একাধিক পণ্য একসাথে যোগ করুন",
                            fontSize = 11.5.sp,
                            color = AppColors.TextSecondary
                        )
                    }
                }
            )
        },
        bottomBar = {
            Surface(
                color = AppColors.Surface,
                shadowElevation = 6.dp,
                modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "তালিকায় মোট: ${draftRows.size} পিস",
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.5.sp,
                            color = AppColors.TextPrimary
                        )
                        if (canViewPnl) {
                            Text(
                                text = "ক্রয়মূল্য: ${Fmt.taka(totalBuyValue)}",
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 14.5.sp,
                                color = AppColors.PrimaryDark
                            )
                        }
                    }
                    Button(
                        onClick = {
                            if (draftRows.isEmpty()) {
                                formError = "কমপক্ষে ১টি প্রোডাক্ট বা IMEI তালিকায় যোগ করুন"
                                return@Button
                            }
                            if (errorCount > 0) {
                                val firstErr = rowErrors.values.firstNotNullOfOrNull { it }
                                formError = firstErr ?: "তালিকায় ত্রুটি আছে — লাল চিহ্নিত আইটেম ঠিক করুন"
                                return@Button
                            }
                            val now = System.currentTimeMillis()
                            val items = draftRows.mapIndexed { idx, r ->
                                StockItem(
                                    id = IdGenerator.newId("stk"),
                                    brandId = r.brandId,
                                    model = r.model.trim(),
                                    variant = r.variant.trim(),
                                    imei = r.imei.trim(),
                                    buyPrice = ValidationUtils.parseNonNegativeDouble(r.buyPriceText) ?: 0.0,
                                    liftingId = r.liftingId,
                                    status = StockStatus.inStock,
                                    note = r.note.trim(),
                                    addedAtMillis = now + idx
                                )
                            }
                            onSaveStockBatch(items)
                        },
                        enabled = draftRows.isNotEmpty(),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (errorCount == 0) AppColors.Primary else AppColors.Danger,
                            contentColor = Color.White
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("bulk_stock_save_all_button")
                    ) {
                        Icon(Icons.Outlined.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (errorCount > 0) "ত্রুটি ঠিক করুন ($errorCount টি)" else "সব স্টকে সংরক্ষণ করুন (${draftRows.size} পিস)",
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.5.sp
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .testTag("bulk_stock_list"),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                FirozaCard {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "পণ্য বিবরণ ও মাল্টি-IMEI যোগ",
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            color = AppColors.TextPrimary
                        )

                        Box(modifier = Modifier.fillMaxWidth()) {
                            OutlinedTextField(
                                value = brandById(templateBrandId).name,
                                onValueChange = {},
                                readOnly = true,
                                label = { Text("ব্র্যান্ড") },
                                trailingIcon = { Icon(Icons.Outlined.ArrowDropDown, contentDescription = null) },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            )
                            Box(
                                modifier = Modifier
                                    .matchParentSize()
                                    .clickable { brandMenuOpen = true }
                            )
                            DropdownMenu(
                                expanded = brandMenuOpen,
                                onDismissRequest = { brandMenuOpen = false }
                            ) {
                                kBrands.forEach { b ->
                                    DropdownMenuItem(
                                        text = { Text(b.name) },
                                        onClick = {
                                            templateBrandId = b.id
                                            templateLiftingId = ""
                                            brandMenuOpen = false
                                        }
                                    )
                                }
                            }
                        }

                        if (brandLiftings.isNotEmpty()) {
                            val selectedBatch = brandLiftings.firstOrNull { it.id == templateLiftingId }
                            Box(modifier = Modifier.fillMaxWidth()) {
                                OutlinedTextField(
                                    value = selectedBatch?.title ?: "লিফটিং ব্যাচ (ঐচ্ছিক)",
                                    onValueChange = {},
                                    readOnly = true,
                                    label = { Text("লিফটিং ব্যাচ") },
                                    trailingIcon = { Icon(Icons.Outlined.ArrowDropDown, contentDescription = null) },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Box(
                                    modifier = Modifier
                                        .matchParentSize()
                                        .clickable { liftingMenuOpen = true }
                                )
                                DropdownMenu(
                                    expanded = liftingMenuOpen,
                                    onDismissRequest = { liftingMenuOpen = false }
                                ) {
                                    DropdownMenuItem(
                                        text = { Text("কোনো ব্যাচের সাথে যুক্ত নয়") },
                                        onClick = {
                                            templateLiftingId = ""
                                            liftingMenuOpen = false
                                        }
                                    )
                                    brandLiftings.forEach { batch ->
                                        DropdownMenuItem(
                                            text = {
                                                Text(
                                                    if (canViewPnl) "${batch.title} • ${Fmt.taka(batch.effectiveUnitCost)}" else batch.title
                                                )
                                            },
                                            onClick = {
                                                templateLiftingId = batch.id
                                                if (templateModel.isBlank() && batch.modelName.isNotBlank()) {
                                                    templateModel = batch.modelName
                                                }
                                                if (templateBuyPriceText.isBlank() && batch.effectiveUnitCost > 0.0) {
                                                    templateBuyPriceText = Fmt.formatSimpleNumber(batch.effectiveUnitCost)
                                                }
                                                liftingMenuOpen = false
                                            }
                                        )
                                    }
                                }
                            }
                        }

                        OutlinedTextField(
                            value = templateModel,
                            onValueChange = { templateModel = it; formError = null },
                            label = { Text("মোবাইলের মডেল *") },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("bulk_stock_model_input")
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedTextField(
                                value = templateVariant,
                                onValueChange = { templateVariant = it },
                                label = { Text("ভ্যারিয়েন্ট (8/128GB)") },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f)
                            )
                            if (canViewPnl) {
                                OutlinedTextField(
                                    value = templateBuyPriceText,
                                    onValueChange = { templateBuyPriceText = it; formError = null },
                                    label = { Text("কেনা দাম (৳)") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("bulk_stock_buy_price_input")
                                )
                            }
                        }

                        FilledTonalButton(
                            onClick = onScanBatchImeis,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = AppColors.PrimarySoft,
                                contentColor = AppColors.PrimaryDark
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("bulk_stock_scan_batch_button")
                        ) {
                            Icon(Icons.Outlined.QrCodeScanner, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("ধারাবাহিক মাল্টি-IMEI স্ক্যান করুন", fontWeight = FontWeight.Bold, fontSize = 13.5.sp)
                        }

                        OutlinedTextField(
                            value = templateImeiInput,
                            onValueChange = { templateImeiInput = it; formError = null },
                            label = { Text("ম্যানুয়াল IMEI (১টি বা কমা/নতুন লাইনে একাধিক)") },
                            placeholder = { Text("যেমন: 356938035643809, 864521049876541", fontSize = 12.sp) },
                            minLines = 1,
                            maxLines = 3,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("bulk_stock_imei_input")
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (templateImeiInput.isBlank()) {
                                OutlinedTextField(
                                    value = templateQtyWithoutImei,
                                    onValueChange = { templateQtyWithoutImei = it },
                                    label = { Text("পিস (IMEI ছাড়া)") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.weight(0.8f)
                                )
                            }
                            Button(
                                onClick = { addManualToQueue() },
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = AppColors.PrimaryDark),
                                modifier = Modifier
                                    .weight(1.4f)
                                    .height(48.dp)
                                    .testTag("bulk_stock_add_to_queue_button")
                            ) {
                                Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("তালিকায় যোগ করুন", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                            }
                        }

                        if (hasBlankModelRows && templateModel.trim().isNotEmpty()) {
                            TextButton(
                                onClick = {
                                    for (i in draftRows.indices) {
                                        val r = draftRows[i]
                                        if (r.model.isBlank()) {
                                            draftRows[i] = r.copy(
                                                brandId = templateBrandId,
                                                liftingId = templateLiftingId,
                                                model = templateModel.trim(),
                                                variant = r.variant.ifBlank { templateVariant.trim() },
                                                buyPriceText = r.buyPriceText.ifBlank { templateBuyPriceText.trim() }
                                            )
                                        }
                                    }
                                },
                                modifier = Modifier.testTag("bulk_stock_apply_model_button")
                            ) {
                                Text("উপরের মডেল ও দাম সব খালি আইটেমে বসান", fontWeight = FontWeight.Bold)
                            }
                        }

                        formError?.let { msg ->
                            Text(
                                text = msg,
                                color = AppColors.Danger,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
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
                        text = "স্টকে যোগের তালিকা (${draftRows.size} টি)",
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = AppColors.TextPrimary
                    )
                    if (draftRows.isNotEmpty()) {
                        TextButton(onClick = { draftRows.clear() }) {
                            Text("তালিকা খালি করুন", color = AppColors.Danger, fontSize = 12.sp)
                        }
                    }
                }
            }

            if (draftRows.isEmpty()) {
                item {
                    FirozaCard(containerColor = AppColors.Surface) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Inventory2,
                                contentDescription = null,
                                tint = AppColors.TextSecondary,
                                modifier = Modifier.size(34.dp)
                            )
                            Text(
                                text = "এখনও কোনো পণ্য তালিকায় যোগ হয়নি",
                                fontWeight = FontWeight.Bold,
                                color = AppColors.TextPrimary
                            )
                            Text(
                                text = "উপরে মডেল লিখে \"ধারাবাহিক মাল্টি-IMEI স্ক্যান\" বা \"তালিকায় যোগ করুন\" চাপুন। ভিন্ন মডেলের ফোনও একই ব্যাচে যোগ করতে পারবেন।",
                                fontSize = 12.5.sp,
                                color = AppColors.TextSecondary
                            )
                        }
                    }
                }
            } else {
                itemsIndexed(draftRows, key = { _, item -> item.rowId }) { index, row ->
                    val err = rowErrors[row.rowId]
                    val brand = brandById(row.brandId)
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = AppColors.Surface,
                        border = BorderStroke(
                            width = if (err != null) 1.5.dp else 1.dp,
                            color = if (err != null) AppColors.Danger else AppColors.Border
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("bulk_stock_row_$index")
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                BrandLogo(brand = brand, size = 36.dp)
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "#${index + 1} • ${brand.name}",
                                        fontSize = 11.5.sp,
                                        color = AppColors.TextSecondary,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = row.model.ifBlank { "মডেল লেখা বাকি" },
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.5.sp,
                                        color = if (row.model.isBlank()) AppColors.Danger else AppColors.TextPrimary
                                    )
                                }
                                IconButton(
                                    onClick = { draftRows.removeAt(index) },
                                    modifier = Modifier
                                        .size(40.dp)
                                        .testTag("bulk_stock_remove_$index")
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Delete,
                                        contentDescription = stringResource(R.string.cd_delete),
                                        tint = AppColors.Danger
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedTextField(
                                    value = row.model,
                                    onValueChange = { v -> draftRows[index] = row.copy(model = v) },
                                    label = { Text("মডেল") },
                                    singleLine = true,
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.weight(1.3f)
                                )
                                if (canViewPnl) {
                                    OutlinedTextField(
                                        value = row.buyPriceText,
                                        onValueChange = { v -> draftRows[index] = row.copy(buyPriceText = v) },
                                        label = { Text("কেনা (৳)") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        singleLine = true,
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.weight(0.9f)
                                    )
                                }
                            }

                            OutlinedTextField(
                                value = row.imei,
                                onValueChange = { v -> draftRows[index] = row.copy(imei = v) },
                                label = { Text("IMEI (১৫ ডিজিট)") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            )

                            if (err != null) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(AppColors.DangerSoft)
                                        .padding(horizontal = 10.dp, vertical = 6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.ErrorOutline,
                                        contentDescription = null,
                                        tint = AppColors.Danger,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = err,
                                        color = AppColors.Danger,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            } else if (row.imei.isNotBlank()) {
                                Text(
                                    text = "✓ Luhn যাচাইকৃত ও অনন্য IMEI: ${row.imei}",
                                    fontSize = 11.5.sp,
                                    fontFamily = FontFamily.Monospace,
                                    color = AppColors.Success,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
