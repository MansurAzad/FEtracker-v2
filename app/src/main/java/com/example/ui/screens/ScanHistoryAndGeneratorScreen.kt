package com.example.ui.screens

import androidx.compose.foundation.Image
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Clear
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.CreditCard
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.PointOfSale
import androidx.compose.material.icons.outlined.QrCode2
import androidx.compose.material.icons.outlined.QrCodeScanner
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.core.scanner.BarcodeBitmapGenerator
import com.example.core.scanner.BarcodeValidator
import com.example.core.scanner.GeneratorBarcodeType
import com.example.core.scanner.ScanSignalStatus
import com.example.core.utils.Fmt
import com.example.data.model.ScanHistoryRecord
import com.example.ui.components.EmptyState
import com.example.ui.components.FirozaCard
import com.example.ui.components.StatCard
import com.example.ui.theme.AppColors
import com.example.ui.viewmodel.TrackerUiState
import kotlinx.coroutines.launch

private enum class ScanHistoryFilter(val labelBn: String, val signalName: String?) {
    ALL("সব", null),
    VALID("সঠিক (সবুজ)", ScanSignalStatus.VALID.name),
    WARNING("সতর্কতা", ScanSignalStatus.WARNING.name),
    INVALID("অবৈধ (লাল)", ScanSignalStatus.INVALID.name)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScanHistoryAndGeneratorScreen(
    state: TrackerUiState,
    initialTab: Int = 0,
    onBack: () -> Unit,
    onOpenScanner: () -> Unit,
    onAddDailySale: (String) -> Unit,
    onAddInstallment: (String) -> Unit,
    onSearchCode: (String) -> Unit,
    onDeleteRecord: (String) -> Unit,
    onClearHistory: () -> Unit,
    onExportCsv: () -> Unit,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()

    var selectedTab by remember(initialTab) { mutableIntStateOf(initialTab.coerceIn(0, 1)) }
    var filter by remember { mutableStateOf(ScanHistoryFilter.ALL) }
    var searchQuery by remember { mutableStateOf("") }
    var showClearConfirm by remember { mutableStateOf(false) }

    // Generator state
    var genInput by remember { mutableStateOf("") }
    var genType by remember { mutableStateOf(GeneratorBarcodeType.CODE_128) }
    val generatedResult = remember(genInput, genType) {
        if (genInput.isBlank()) null else BarcodeBitmapGenerator.generate(genInput, genType)
    }

    val filteredHistory = remember(state.scanHistory, filter, searchQuery) {
        val needle = searchQuery.trim().lowercase()
        state.scanHistory.filter { rec ->
            val matchesFilter = filter.signalName == null || rec.signalName == filter.signalName
            val matchesQuery = needle.isEmpty() ||
                rec.rawValue.lowercase().contains(needle) ||
                rec.formatName.lowercase().contains(needle) ||
                rec.headlineBn.lowercase().contains(needle)
            matchesFilter && matchesQuery
        }
    }

    val validCount = state.scanHistory.count { it.signalName == ScanSignalStatus.VALID.name }
    val issueCount = state.scanHistory.count { it.signalName != ScanSignalStatus.VALID.name }

    if (showClearConfirm) {
        AlertDialog(
            onDismissRequest = { showClearConfirm = false },
            containerColor = AppColors.Surface,
            title = { Text("সব স্ক্যান হিস্ট্রি মুছবেন?", fontWeight = FontWeight.Bold) },
            text = { Text("সংরক্ষিত সব স্ক্যান রেকর্ড স্থায়ীভাবে মুছে যাবে।") },
            confirmButton = {
                Button(
                    onClick = {
                        showClearConfirm = false
                        onClearHistory()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AppColors.Danger)
                ) {
                    Text("সব মুছুন")
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearConfirm = false }) { Text("না") }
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
                        text = "স্ক্যান হিস্ট্রি ও বারকোড তৈরি",
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        color = AppColors.TextPrimary
                    )
                },
                actions = {
                    IconButton(
                        onClick = onOpenScanner,
                        modifier = Modifier.testTag("history_open_scanner_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.QrCodeScanner,
                            contentDescription = stringResource(R.string.cd_scan_barcode),
                            tint = AppColors.PrimaryDark
                        )
                    }
                    if (selectedTab == 0 && state.scanHistory.isNotEmpty()) {
                        IconButton(onClick = onExportCsv) {
                            Icon(
                                imageVector = Icons.Outlined.Download,
                                contentDescription = stringResource(R.string.cd_export_csv),
                                tint = AppColors.TextPrimary
                            )
                        }
                        IconButton(onClick = { showClearConfirm = true }) {
                            Icon(
                                imageVector = Icons.Outlined.DeleteSweep,
                                contentDescription = "সব হিস্ট্রি মুছুন",
                                tint = AppColors.Danger
                            )
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            TabRow(
                selectedTabIndex = selectedTab,
                containerColor = AppColors.Surface,
                contentColor = AppColors.PrimaryDark,
                indicator = { tabPositions ->
                    TabRowDefaults.SecondaryIndicator(
                        modifier = Modifier.tabIndicatorOffset(tabPositions[selectedTab]),
                        color = AppColors.Primary
                    )
                }
            ) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = { Text("স্ক্যান হিস্ট্রি (${state.scanHistory.size})", fontWeight = FontWeight.Bold) }
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text("বারকোড / QR তৈরি", fontWeight = FontWeight.Bold) }
                )
            }

            if (selectedTab == 0) {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            StatCard(
                                title = "সঠিক স্ক্যান (সবুজ)",
                                value = validCount.toString(),
                                icon = Icons.Outlined.CheckCircle,
                                color = AppColors.Success,
                                modifier = Modifier.weight(1f)
                            )
                            StatCard(
                                title = "সতর্কতা / অবৈধ",
                                value = issueCount.toString(),
                                icon = Icons.Outlined.WarningAmber,
                                color = if (issueCount > 0) AppColors.Danger else AppColors.Primary,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    item {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            placeholder = { Text("কোড, IMEI বা ফরম্যাট খুঁজুন", fontSize = 13.5.sp) },
                            leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                            trailingIcon = {
                                if (searchQuery.isNotEmpty()) {
                                    IconButton(onClick = { searchQuery = "" }) {
                                        Icon(Icons.Outlined.Clear, contentDescription = "মুছুন")
                                    }
                                }
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ScanHistoryFilter.entries.forEach { f ->
                                FilterChip(
                                    selected = filter == f,
                                    onClick = { filter = f },
                                    label = { Text(f.labelBn, fontSize = 12.sp, fontWeight = FontWeight.SemiBold) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = AppColors.PrimarySoft,
                                        selectedLabelColor = AppColors.PrimaryDark
                                    ),
                                    border = null
                                )
                            }
                        }
                    }

                    if (filteredHistory.isEmpty()) {
                        item {
                            EmptyState(
                                title = "কোনো স্ক্যান হিস্ট্রি নেই",
                                subtitle = "৩৬০° স্ক্যানার দিয়ে যেকোনো IMEI বা বারকোড স্ক্যান করলে তার ভ্যালিডেশন রিপোর্ট এখানে জমা থাকবে।",
                                icon = Icons.Outlined.QrCodeScanner
                            )
                        }
                    } else {
                        items(filteredHistory, key = { it.id }) { item ->
                            ScanHistoryRowCard(
                                record = item,
                                onCopy = {
                                    clipboard.setText(AnnotatedString(item.rawValue))
                                    onShowMessage("কোড কপি হয়েছে")
                                },
                                onAddDailySale = { onAddDailySale(item.rawValue) },
                                onAddInstallment = { onAddInstallment(item.rawValue) },
                                onSearch = { onSearchCode(item.rawValue) },
                                onDelete = { onDeleteRecord(item.id) }
                            )
                        }
                    }
                }
            } else {
                // Barcode & QR Generator Tab
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "বারকোডের ধরন বাছুন",
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 15.sp,
                        color = AppColors.TextPrimary
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        GeneratorBarcodeType.entries.forEach { t ->
                            FilterChip(
                                selected = genType == t,
                                onClick = { genType = t },
                                label = { Text(t.labelBn, fontSize = 12.sp, fontWeight = FontWeight.SemiBold) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = AppColors.PrimarySoft,
                                    selectedLabelColor = AppColors.PrimaryDark
                                ),
                                border = null
                            )
                        }
                    }

                    OutlinedTextField(
                        value = genInput,
                        onValueChange = { genInput = it },
                        label = {
                            Text(
                                when (genType) {
                                    GeneratorBarcodeType.CODE_128 -> "IMEI বা সিরিয়াল নম্বর লিখুন"
                                    GeneratorBarcodeType.QR_CODE -> "লিঙ্ক, ফোন বা যেকোনো তথ্য লিখুন"
                                    GeneratorBarcodeType.EAN_13 -> "১২ বা ১৩ ডিজিট সংখ্যা লিখুন"
                                }
                            )
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("barcode_generator_input")
                    )

                    // Helper for 14-digit IMEI check digit auto-completion
                    val trimmed = genInput.trim()
                    if (trimmed.length == 14 && trimmed.all(Char::isDigit)) {
                        val expected = BarcodeValidator.expectedLuhnCheckDigit(trimmed)
                        OutlinedButton(
                            onClick = { genInput = trimmed + expected },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Outlined.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Luhn ১৫তম চেক ডিজিট ($expected) যোগ করুন")
                        }
                    } else if (trimmed.length == 15 && trimmed.all(Char::isDigit)) {
                        val isOk = BarcodeValidator.isValidLuhn(trimmed)
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (isOk) AppColors.SuccessSoft else AppColors.DangerSoft
                        ) {
                            Text(
                                text = if (isOk) {
                                    "✓ সঠিক ১৫ ডিজিট IMEI (Luhn যাচাইকৃত)"
                                } else {
                                    "✕ IMEI চেক ডিজিট ভুল — সঠিক শেষ অঙ্ক: ${BarcodeValidator.expectedLuhnCheckDigit(trimmed.take(14))}"
                                },
                                color = if (isOk) AppColors.Success else AppColors.Danger,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.5.sp,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }
                    }

                    if (generatedResult != null) {
                        generatedResult.onSuccess { bmp ->
                            FirozaCard {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(16.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = Color.White,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Image(
                                            bitmap = bmp.asImageBitmap(),
                                            contentDescription = "তৈরিকৃত বারকোড",
                                            contentScale = ContentScale.Fit,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(if (genType == GeneratorBarcodeType.QR_CODE) 240.dp else 150.dp)
                                                .padding(12.dp)
                                        )
                                    }
                                    Text(
                                        text = trimmed,
                                        fontFamily = FontFamily.Monospace,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 15.sp,
                                        color = AppColors.TextPrimary
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Button(
                                            onClick = {
                                                scope.launch {
                                                    BarcodeBitmapGenerator.shareBarcodeImage(
                                                        context = context,
                                                        bitmap = bmp,
                                                        label = "${state.shopProfile.shopName} • ${genType.labelBn}: $trimmed"
                                                    ).onFailure {
                                                        onShowMessage("শেয়ার করা যায়নি: ${it.message}")
                                                    }
                                                }
                                            },
                                            shape = RoundedCornerShape(12.dp),
                                            colors = ButtonDefaults.buttonColors(containerColor = AppColors.Primary),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("ছবি শেয়ার")
                                        }
                                        OutlinedButton(
                                            onClick = {
                                                clipboard.setText(AnnotatedString(trimmed))
                                                onShowMessage("কোড কপি হয়েছে")
                                            },
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("কপি করুন")
                                        }
                                    }
                                }
                            }
                        }.onFailure { err ->
                            FirozaCard(containerColor = AppColors.DangerSoft) {
                                Text(
                                    text = err.message ?: "বারকোড তৈরি করা যায়নি",
                                    color = AppColors.Danger,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 13.sp,
                                    modifier = Modifier.padding(14.dp)
                                )
                            }
                        }
                    } else {
                        EmptyState(
                            title = "বারকোড বা QR তৈরি করুন",
                            subtitle = "উপরের ঘরে IMEI, প্রোডাক্ট নম্বর বা দোকানের পেমেন্ট/লিংক লিখলেই তাৎক্ষণিক স্ক্যানযোগ্য বারকোড তৈরি হবে।",
                            icon = Icons.Outlined.QrCode2
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ScanHistoryRowCard(
    record: ScanHistoryRecord,
    onCopy: () -> Unit,
    onAddDailySale: () -> Unit,
    onAddInstallment: () -> Unit,
    onSearch: () -> Unit,
    onDelete: () -> Unit
) {
    val signal = runCatching { ScanSignalStatus.valueOf(record.signalName) }
        .getOrDefault(ScanSignalStatus.VALID)
    val accent = when (signal) {
        ScanSignalStatus.VALID -> AppColors.Success
        ScanSignalStatus.WARNING -> AppColors.Warning
        ScanSignalStatus.INVALID -> AppColors.Danger
    }
    val soft = when (signal) {
        ScanSignalStatus.VALID -> AppColors.SuccessSoft
        ScanSignalStatus.WARNING -> AppColors.WarningSoft
        ScanSignalStatus.INVALID -> AppColors.DangerSoft
    }
    val icon = when (signal) {
        ScanSignalStatus.VALID -> Icons.Outlined.CheckCircle
        ScanSignalStatus.WARNING -> Icons.Outlined.WarningAmber
        ScanSignalStatus.INVALID -> Icons.Outlined.ErrorOutline
    }

    FirozaCard {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(soft),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = signal.labelBn,
                        tint = accent,
                        modifier = Modifier.size(26.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = record.rawValue.ifBlank { "(খালি/অপাঠ্য)" },
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = AppColors.TextPrimary
                    )
                    Text(
                        text = "${record.headlineBn} • ${record.formatName} • ${Fmt.date(record.scannedAtMillis)}",
                        fontSize = 12.sp,
                        color = accent,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                IconButton(onClick = onDelete) {
                    Icon(
                        imageVector = Icons.Outlined.Delete,
                        contentDescription = stringResource(R.string.cd_delete),
                        tint = AppColors.TextSecondary
                    )
                }
            }

            if (record.detailBn.isNotBlank()) {
                Text(
                    text = record.detailBn,
                    fontSize = 12.5.sp,
                    color = AppColors.TextSecondary
                )
            }

            if (record.rawValue.isNotBlank()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TextButton(onClick = onCopy) {
                        Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("কপি", fontSize = 12.sp)
                    }
                    if (signal != ScanSignalStatus.INVALID) {
                        TextButton(onClick = onAddDailySale) {
                            Icon(Icons.Outlined.PointOfSale, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("নগদ বিক্রি", fontSize = 12.sp)
                        }
                        TextButton(onClick = onAddInstallment) {
                            Icon(Icons.Outlined.CreditCard, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("কিস্তি", fontSize = 12.sp)
                        }
                    }
                    TextButton(onClick = onSearch) {
                        Icon(Icons.Outlined.Search, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("খুঁজুন", fontSize = 12.sp)
                    }
                }
            }
        }
    }
}
