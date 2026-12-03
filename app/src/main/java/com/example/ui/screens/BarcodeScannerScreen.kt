package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Matrix
import android.graphics.Rect
import android.net.Uri
import android.provider.Settings
import android.util.Size
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.ImageProxy
import androidx.camera.mlkit.vision.MlKitAnalyzer
import androidx.camera.view.CameraController
import androidx.camera.view.LifecycleCameraController
import androidx.camera.view.PreviewView
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.AutoFixHigh
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.CreditCard
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.FlashOff
import androidx.compose.material.icons.outlined.FlashOn
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.Keyboard
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.OpenInNew
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.PointOfSale
import androidx.compose.material.icons.outlined.QrCodeScanner
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Vibration
import androidx.compose.material.icons.outlined.VolumeOff
import androidx.compose.material.icons.outlined.VolumeUp
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size as ComposeSize
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.R
import com.example.core.scanner.BarcodeImageDecoder
import com.example.core.scanner.BarcodeSemanticType
import com.example.core.scanner.BarcodeValidationResult
import com.example.core.scanner.BarcodeValidator
import com.example.core.scanner.ScanFeedbackManager
import com.example.core.scanner.ScanSignalStatus
import com.example.core.scanner.ScannerContext
import com.example.core.scanner.ScannerMode
import com.example.data.model.ScanHistoryRecord
import com.example.ui.theme.AppColors
import com.example.ui.viewmodel.TrackerUiState
import com.google.mlkit.vision.barcode.BarcodeScannerOptions
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.ZoomSuggestionOptions
import com.google.mlkit.vision.barcode.common.Barcode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale
import java.util.UUID

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BarcodeScannerScreen(
    state: TrackerUiState,
    initialMode: String = ScannerMode.ALL_360.id,
    initialScannerContext: String = ScannerContext.GENERAL.id,
    isReturnMode: Boolean = false,
    isMultiReturnMode: Boolean = false,
    onBack: () -> Unit,
    onReturnScannedCode: ((String) -> Unit)? = null,
    onReturnBatchCodes: ((List<String>) -> Unit)? = null,
    onSaveScanRecord: (ScanHistoryRecord) -> Unit,
    onOpenHistory: () -> Unit,
    onAddDailySaleWithImei: (String) -> Unit,
    onAddInstallmentWithImei: (String) -> Unit,
    onAddStockWithImei: (String) -> Unit = {},
    onAddBatchStockWithImeis: (List<String>) -> Unit = {},
    onAddBatchSaleWithImeis: (List<String>) -> Unit = {},
    onOpenSearchWithQuery: (String) -> Unit,
    onOpenDuplicateSale: (saleId: String, isInstallment: Boolean) -> Unit,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()

    val feedbackManager = remember(context) { ScanFeedbackManager(context) }
    DisposableEffect(feedbackManager) {
        onDispose { feedbackManager.release() }
    }

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.CAMERA
            ) == PackageManager.PERMISSION_GRANTED
        )
    }
    var permissionRequestedOnce by remember { mutableStateOf(false) }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted
        permissionRequestedOnce = true
    }

    LaunchedEffect(Unit) {
        if (!hasCameraPermission) {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    var activeMode by remember(initialMode) { mutableStateOf(ScannerMode.fromId(initialMode)) }
    val scannerContext = remember(initialScannerContext) { ScannerContext.fromId(initialScannerContext) }
    var multiBatchMode by remember(isMultiReturnMode) { mutableStateOf(isMultiReturnMode) }
    var batchQueue by remember { mutableStateOf<List<String>>(emptyList()) }

    var torchEnabled by remember { mutableStateOf(false) }
    var soundEnabled by remember { mutableStateOf(true) }
    var vibrationEnabled by remember { mutableStateOf(true) }
    var continuousMode by remember(isReturnMode, isMultiReturnMode) { mutableStateOf(isMultiReturnMode || !isReturnMode) }
    var isProcessingStill by remember { mutableStateOf(false) }
    var showManualDialog by remember { mutableStateOf(false) }
    var manualInputText by remember { mutableStateOf("") }

    var zoomRatio by remember { mutableFloatStateOf(1f) }
    var maxZoomRatio by remember { mutableFloatStateOf(5f) }
    var sessionScanCount by remember { mutableIntStateOf(0) }

    var activeBoundingBoxes by remember { mutableStateOf<List<Rect>>(emptyList()) }
    var hasPotentialTarget by remember { mutableStateOf(false) }
    var tapFocusOffset by remember { mutableStateOf<Offset?>(null) }

    var lastResult by remember { mutableStateOf<BarcodeValidationResult?>(null) }
    var lastDecodedKey by remember { mutableStateOf("") }
    var lastDecodedAtMillis by remember { mutableLongStateOf(0L) }
    var isReturning by remember { mutableStateOf(false) }

    fun handleDecodedHit(
        rawValue: String,
        formatId: Int,
        explicitFormatName: String? = null,
        bypassDebounce: Boolean = false
    ) {
        val now = System.currentTimeMillis()
        val dedupeKey = "${activeMode.id}|$multiBatchMode|$rawValue"
        if (!bypassDebounce && dedupeKey == lastDecodedKey && (now - lastDecodedAtMillis) < 1700L) {
            return
        }
        lastDecodedKey = dedupeKey
        lastDecodedAtMillis = now

        val validation = BarcodeValidator.validate(
            rawValue = rawValue,
            formatId = formatId,
            mode = activeMode,
            dailySales = state.dailySales,
            installmentSales = state.installmentSales,
            explicitFormatName = explicitFormatName,
            stockItems = state.stockItems,
            queuedCodes = if (multiBatchMode) batchQueue.toSet() else emptySet(),
            scannerContext = scannerContext
        )
        lastResult = validation
        sessionScanCount += 1

        feedbackManager.emitFeedback(
            signal = validation.signal,
            soundEnabled = soundEnabled,
            vibrationEnabled = vibrationEnabled
        )

        onSaveScanRecord(
            ScanHistoryRecord(
                id = UUID.randomUUID().toString(),
                rawValue = validation.normalizedValue.ifBlank { validation.rawValue },
                formatName = validation.formatName,
                semanticType = validation.semanticType.labelBn,
                signalName = validation.signal.name,
                headlineBn = validation.headlineBn,
                detailBn = validation.detailBn,
                scannedAtMillis = validation.scannedAtMillis
            )
        )

        if (multiBatchMode &&
            validation.signal == ScanSignalStatus.VALID &&
            !validation.alreadyInQueue &&
            validation.normalizedValue.isNotBlank() &&
            batchQueue.none { it.equals(validation.normalizedValue, ignoreCase = true) }
        ) {
            batchQueue = batchQueue + validation.normalizedValue
        } else if (isReturnMode &&
            !multiBatchMode &&
            !continuousMode &&
            validation.signal == ScanSignalStatus.VALID &&
            !isReturning &&
            onReturnScannedCode != null
        ) {
            isReturning = true
            scope.launch {
                delay(380L)
                onReturnScannedCode(validation.normalizedValue)
            }
        }
    }

    val galleryPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            isProcessingStill = true
            scope.launch {
                val hit = BarcodeImageDecoder.decodeFromUri(context, uri)
                isProcessingStill = false
                if (hit != null) {
                    handleDecodedHit(
                        rawValue = hit.rawValue,
                        formatId = hit.formatId,
                        explicitFormatName = "${hit.formatName} (${hit.engineLabel})",
                        bypassDebounce = true
                    )
                } else {
                    feedbackManager.emitFeedback(
                        signal = ScanSignalStatus.INVALID,
                        soundEnabled = soundEnabled,
                        vibrationEnabled = vibrationEnabled
                    )
                    lastResult = BarcodeValidationResult(
                        rawValue = "",
                        normalizedValue = "",
                        formatId = Barcode.FORMAT_UNKNOWN,
                        formatName = "ছবি স্ক্যান",
                        semanticType = BarcodeSemanticType.TEXT,
                        signal = ScanSignalStatus.INVALID,
                        headlineBn = "ছবিতে কোনো বারকোড পড়া যায়নি",
                        detailBn = "ছবিটি খুব ঝাপসা বা কাটা হতে পারে। বারকোডটি পুরো ফ্রেমে স্পষ্ট করে আরেকটি ছবি দিন।"
                    )
                }
            }
        }
    }

    val cameraController = remember {
        LifecycleCameraController(context).apply {
            cameraSelector = CameraSelector.DEFAULT_BACK_CAMERA
            setEnabledUseCases(CameraController.IMAGE_ANALYSIS or CameraController.IMAGE_CAPTURE)
            isPinchToZoomEnabled = true
            isTapToFocusEnabled = true
            imageAnalysisTargetSize = CameraController.OutputSize(Size(1280, 720))
        }
    }

    DisposableEffect(cameraController, hasCameraPermission, lifecycleOwner) {
        if (!hasCameraPermission) {
            onDispose {}
        } else {
            val mainExecutor = ContextCompat.getMainExecutor(context)
            val zoomObserver = androidx.lifecycle.Observer<androidx.camera.core.ZoomState> { zs ->
                if (zs != null) {
                    zoomRatio = zs.zoomRatio
                    maxZoomRatio = zs.maxZoomRatio.coerceIn(2f, 8f)
                }
            }
            cameraController.zoomState.observe(lifecycleOwner, zoomObserver)

            val options = BarcodeScannerOptions.Builder()
                .setBarcodeFormats(Barcode.FORMAT_ALL_FORMATS)
                .enableAllPotentialBarcodes()
                .setZoomSuggestionOptions(
                    ZoomSuggestionOptions.Builder { suggestedRatio ->
                        val clamped = suggestedRatio.coerceIn(1f, maxZoomRatio)
                        cameraController.setZoomRatio(clamped)
                        true
                    }
                        .setMaxSupportedZoomRatio(6f)
                        .build()
                )
                .build()
            val scanner = BarcodeScanning.getClient(options)

            cameraController.setImageAnalysisAnalyzer(
                mainExecutor,
                MlKitAnalyzer(
                    listOf(scanner),
                    CameraController.COORDINATE_SYSTEM_VIEW_REFERENCED,
                    mainExecutor
                ) { result ->
                    val barcodes = result?.getValue(scanner).orEmpty()
                    activeBoundingBoxes = barcodes.mapNotNull { it.boundingBox }
                    hasPotentialTarget = barcodes.isNotEmpty()
                    val decoded = barcodes.firstOrNull { !it.rawValue.isNullOrBlank() }
                    if (decoded != null) {
                        val raw = decoded.rawValue.orEmpty()
                        handleDecodedHit(
                            rawValue = raw,
                            formatId = decoded.format
                        )
                    }
                }
            )

            runCatching {
                cameraController.bindToLifecycle(lifecycleOwner)
            }.onFailure {
                onShowMessage("ক্যামেরা চালু করা যায়নি: ${it.localizedMessage ?: "ত্রুটি"}")
            }

            onDispose {
                cameraController.zoomState.removeObserver(zoomObserver)
                cameraController.clearImageAnalysisAnalyzer()
                runCatching { cameraController.enableTorch(false) }
                runCatching { cameraController.unbind() }
                runCatching { scanner.close() }
            }
        }
    }

    LaunchedEffect(tapFocusOffset) {
        if (tapFocusOffset != null) {
            delay(750L)
            tapFocusOffset = null
        }
    }

    fun triggerSharpBoostCapture() {
        if (!hasCameraPermission || isProcessingStill) return
        isProcessingStill = true
        val mainExecutor = ContextCompat.getMainExecutor(context)
        cameraController.takePicture(
            mainExecutor,
            object : ImageCapture.OnImageCapturedCallback() {
                override fun onCaptureSuccess(image: ImageProxy) {
                    scope.launch {
                        val hit = withContext(Dispatchers.Default) {
                            val bmp = runCatching {
                                val raw = image.toBitmap()
                                val rotation = image.imageInfo.rotationDegrees
                                if (rotation != 0) {
                                    val m = Matrix().apply { postRotate(rotation.toFloat()) }
                                    Bitmap.createBitmap(raw, 0, 0, raw.width, raw.height, m, true).also {
                                        if (it !== raw) raw.recycle()
                                    }
                                } else {
                                    raw
                                }
                            }.getOrNull()
                            image.close()
                            if (bmp != null) {
                                try {
                                    BarcodeImageDecoder.decodeBitmapMultiPass(bmp)
                                } finally {
                                    bmp.recycle()
                                }
                            } else null
                        }
                        isProcessingStill = false
                        if (hit != null) {
                            handleDecodedHit(
                                rawValue = hit.rawValue,
                                formatId = hit.formatId,
                                explicitFormatName = "${hit.formatName} (${hit.engineLabel})",
                                bypassDebounce = true
                            )
                        } else {
                            feedbackManager.emitFeedback(
                                signal = ScanSignalStatus.INVALID,
                                soundEnabled = soundEnabled,
                                vibrationEnabled = vibrationEnabled
                            )
                            onShowMessage("তীক্ষ্ণ স্ক্যানেও কোড পড়া যায়নি — ফ্ল্যাশ চালু করে বা জুম বাড়িয়ে চেষ্টা করুন")
                        }
                    }
                }

                override fun onError(exception: ImageCaptureException) {
                    isProcessingStill = false
                    onShowMessage("ছবি তোলা যায়নি: ${exception.message ?: "ত্রুটি"}")
                }
            }
        )
    }

    if (showManualDialog) {
        AlertDialog(
            onDismissRequest = { showManualDialog = false },
            containerColor = AppColors.Surface,
            title = { Text("ম্যানুয়াল কোড / IMEI যাচাই", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "বারকোড ছিঁড়ে গেলে বা কপি করা IMEI / EAN-13 নম্বর সরাসরি লিখে যাচাই করুন।",
                        fontSize = 13.sp,
                        color = AppColors.TextSecondary
                    )
                    OutlinedTextField(
                        value = manualInputText,
                        onValueChange = { manualInputText = it },
                        label = { Text("IMEI / বারকোড নম্বর") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("scanner_manual_input")
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val candidate = manualInputText.trim()
                        showManualDialog = false
                        if (candidate.isNotEmpty()) {
                            handleDecodedHit(
                                rawValue = candidate,
                                formatId = Barcode.FORMAT_UNKNOWN,
                                explicitFormatName = "ম্যানুয়াল এন্ট্রি",
                                bypassDebounce = true
                            )
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AppColors.Primary)
                ) {
                    Text("যাচাই করুন")
                }
            },
            dismissButton = {
                TextButton(onClick = { showManualDialog = false }) {
                    Text("বাতিল")
                }
            }
        )
    }

    val signalColor by animateColorAsState(
        targetValue = when (lastResult?.signal) {
            ScanSignalStatus.VALID -> AppColors.Success
            ScanSignalStatus.WARNING -> AppColors.Warning
            ScanSignalStatus.INVALID -> AppColors.Danger
            null -> if (hasPotentialTarget) AppColors.Warning else AppColors.Primary
        },
        animationSpec = tween(220),
        label = "scanner_signal_color"
    )

    Scaffold(
        containerColor = Color.Black,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.Black.copy(alpha = 0.72f),
                    titleContentColor = Color.White,
                    navigationIconContentColor = Color.White,
                    actionIconContentColor = Color.White
                ),
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = stringResource(R.string.cd_back)
                        )
                    }
                },
                title = {
                    Column {
                        Text(
                            text = when {
                                isMultiReturnMode -> "মাল্টি-IMEI ব্যাচ স্ক্যান (${batchQueue.size}টি)"
                                isReturnMode -> "IMEI / বারকোড স্ক্যান"
                                multiBatchMode -> "৩৬০° মাল্টি-ব্যাচ স্ক্যান (${batchQueue.size})"
                                else -> "৩৬০° বারকোড স্ক্যানার"
                            },
                            fontWeight = FontWeight.Bold,
                            fontSize = 17.sp,
                            color = Color.White
                        )
                        Text(
                            text = if (isMultiReturnMode) {
                                "${scannerContext.labelBn} • একের পর এক স্ক্যান করে শেষ করুন"
                            } else {
                                "${activeMode.labelBn} • উল্টানো/ছোট/ঝাপসা সাপোর্ট"
                            },
                            fontSize = 11.sp,
                            color = Color.White.copy(alpha = 0.78f)
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = { soundEnabled = !soundEnabled },
                        modifier = Modifier.testTag("scanner_sound_toggle")
                    ) {
                        Icon(
                            imageVector = if (soundEnabled) Icons.Outlined.VolumeUp else Icons.Outlined.VolumeOff,
                            contentDescription = if (soundEnabled) "সাউন্ড বন্ধ করুন" else "সাউন্ড চালু করুন",
                            tint = if (soundEnabled) Color.White else AppColors.Warning
                        )
                    }
                    IconButton(
                        onClick = { vibrationEnabled = !vibrationEnabled },
                        modifier = Modifier.testTag("scanner_vibrate_toggle")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Vibration,
                            contentDescription = "ভাইব্রেশন চালু বা বন্ধ",
                            tint = if (vibrationEnabled) Color.White else Color.White.copy(alpha = 0.45f)
                        )
                    }
                    if (!isReturnMode && !isMultiReturnMode) {
                        IconButton(
                            onClick = onOpenHistory,
                            modifier = Modifier.testTag("scanner_history_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.History,
                                contentDescription = "স্ক্যান হিস্ট্রি ও জেনারেটর",
                                tint = Color.White
                            )
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .windowInsetsPadding(WindowInsets.navigationBars)
        ) {
            if (hasCameraPermission) {
                AndroidView(
                    factory = { ctx ->
                        PreviewView(ctx).apply {
                            scaleType = PreviewView.ScaleType.FILL_CENTER
                            implementationMode = PreviewView.ImplementationMode.COMPATIBLE
                            controller = cameraController
                        }
                    },
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(Unit) {
                            detectTapGestures { offset ->
                                tapFocusOffset = offset
                            }
                        }
                )

                // Crisp 360° laser reticle + live bounding-box overlay + Green/Amber/Red signal border
                ScannerOverlayCanvas(
                    signalColor = signalColor,
                    hasResult = lastResult != null,
                    boundingBoxes = activeBoundingBoxes,
                    tapFocusOffset = tapFocusOffset
                )
            } else {
                // Graceful Camera Permission Rationale & Offline Photo/Manual Fallback
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color(0xFF0F172A))
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = AppColors.Surface,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(64.dp)
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(AppColors.PrimarySoft),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.CameraAlt,
                                    contentDescription = null,
                                    tint = AppColors.PrimaryDark,
                                    modifier = Modifier.size(34.dp)
                                )
                            }
                            Text(
                                text = "ক্যামেরা অনুমতি প্রয়োজন",
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 18.sp,
                                color = AppColors.TextPrimary
                            )
                            Text(
                                text = "তাৎক্ষণিক ৩৬০° বারকোড ও ছোট/ঝাপসা IMEI স্ক্যান করার জন্য ক্যামেরার অনুমতি দিন। চাইলে গ্যালারির ছবি বা ম্যানুয়াল যাচাইও ব্যবহার করতে পারবেন।",
                                fontSize = 13.5.sp,
                                color = AppColors.TextSecondary
                            )
                            Button(
                                onClick = {
                                    if (permissionRequestedOnce) {
                                        runCatching {
                                            val intent = Intent(
                                                Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                                Uri.fromParts("package", context.packageName, null)
                                            )
                                            context.startActivity(intent)
                                        }
                                    } else {
                                        cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                                    }
                                },
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = AppColors.Primary),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                            ) {
                                Text("ক্যামেরা চালু করুন", fontWeight = FontWeight.Bold)
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        galleryPickerLauncher.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Outlined.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("ছবি স্ক্যান", fontSize = 12.5.sp)
                                }
                                OutlinedButton(
                                    onClick = { showManualDialog = true },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Outlined.Keyboard, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("ম্যানুয়াল", fontSize = 12.5.sp)
                                }
                            }
                        }
                    }
                }
            }

            // Top Mode Filter + Signal LED Strip
            Column(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            listOf(Color.Black.copy(alpha = 0.72f), Color.Transparent)
                        )
                    )
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ScannerMode.entries.forEach { mode ->
                        val selected = activeMode == mode
                        FilterChip(
                            selected = selected,
                            onClick = { activeMode = mode },
                            label = {
                                Text(
                                    text = mode.labelBn,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = Color.Black.copy(alpha = 0.45f),
                                labelColor = Color.White,
                                selectedContainerColor = AppColors.Primary,
                                selectedLabelColor = Color.White
                            ),
                            border = BorderStroke(
                                1.dp,
                                if (selected) AppColors.Primary else Color.White.copy(alpha = 0.25f)
                            )
                        )
                    }
                    if (!isMultiReturnMode) {
                        FilterChip(
                            selected = multiBatchMode,
                            onClick = {
                                val next = !multiBatchMode
                                multiBatchMode = next
                                if (next) continuousMode = true
                            },
                            label = {
                                Text(
                                    text = if (multiBatchMode) "মাল্টি ব্যাচ (${batchQueue.size})" else "মাল্টি ব্যাচ",
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = Color.Black.copy(alpha = 0.45f),
                                labelColor = Color.White,
                                selectedContainerColor = AppColors.Info,
                                selectedLabelColor = Color.White
                            ),
                            border = BorderStroke(
                                1.dp,
                                if (multiBatchMode) AppColors.Info else Color.White.copy(alpha = 0.25f)
                            ),
                            modifier = Modifier.testTag("scanner_multi_batch_chip")
                        )
                    }
                    if (!multiBatchMode) {
                        FilterChip(
                            selected = continuousMode,
                            onClick = { continuousMode = !continuousMode },
                            label = {
                                Text(
                                    text = if (continuousMode) "টানা স্ক্যান" else "একক স্ক্যান",
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = Color.Black.copy(alpha = 0.45f),
                                labelColor = Color.White,
                                selectedContainerColor = AppColors.Success,
                                selectedLabelColor = Color.White
                            ),
                            border = null
                        )
                    }
                }

                // Live Signal Indicator Pill (Green / Amber / Red)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(99.dp),
                        color = signalColor.copy(alpha = 0.24f),
                        border = BorderStroke(1.dp, signalColor)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(9.dp)
                                    .clip(CircleShape)
                                    .background(signalColor)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = when (lastResult?.signal) {
                                    ScanSignalStatus.VALID -> "সবুজ সিগন্যাল • ${lastResult?.headlineBn}"
                                    ScanSignalStatus.WARNING -> "সতর্কতা • ${lastResult?.headlineBn}"
                                    ScanSignalStatus.INVALID -> "লাল সিগন্যাল • ${lastResult?.headlineBn}"
                                    null -> if (hasPotentialTarget) "বারকোড শনাক্ত হয়েছে — ফোকাস হচ্ছে..." else "৩৬০° স্ক্যান প্রস্তুত — যেকোনো দিক থেকে ধরুন"
                                },
                                color = Color.White,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    if (sessionScanCount > 0) {
                        Surface(
                            shape = RoundedCornerShape(99.dp),
                            color = Color.Black.copy(alpha = 0.55f)
                        ) {
                            Text(
                                text = "$sessionScanCount স্ক্যান",
                                color = Color.White,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }
                }
            }

            // Processing overlay for Sharp Boost / Gallery scan
            AnimatedVisibility(
                visible = isProcessingStill,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier.align(Alignment.Center)
            ) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color.Black.copy(alpha = 0.82f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(22.dp),
                            color = AppColors.Primary,
                            strokeWidth = 2.5.dp
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = "ঝাপসা/ছোট বারকোড তীক্ষ্ণ করে পড়া হচ্ছে…",
                            color = Color.White,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            // Bottom Controls + Live Result Card
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            listOf(Color.Transparent, Color.Black.copy(alpha = 0.88f))
                        )
                    )
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Result Card (Green / Amber / Red)
                lastResult?.let { res ->
                    ValidationResultCard(
                        result = res,
                        isReturnMode = isReturnMode && !multiBatchMode,
                        compactBatchMode = multiBatchMode,
                        onUseScannedCode = { code ->
                            onReturnScannedCode?.invoke(code)
                        },
                        onCopy = {
                            clipboard.setText(AnnotatedString(res.normalizedValue.ifBlank { res.rawValue }))
                            onShowMessage("কোড কপি হয়েছে")
                        },
                        onAddDailySale = { code -> onAddDailySaleWithImei(code) },
                        onAddInstallment = { code -> onAddInstallmentWithImei(code) },
                        onAddStock = { code -> onAddStockWithImei(code) },
                        onSearch = { code -> onOpenSearchWithQuery(code) },
                        onOpenDuplicate = { dup ->
                            onOpenDuplicateSale(dup.saleId, dup.isInstallment)
                        },
                        onOpenUrl = { url ->
                            runCatching {
                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                            }
                        },
                        onCallPhone = { phone ->
                            val clean = phone.removePrefix("tel:").trim()
                            runCatching {
                                context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$clean")))
                            }
                        }
                    )
                }

                // Multi-IMEI Sequential Batch Queue Tray
                if (multiBatchMode) {
                    MultiBatchQueueCard(
                        batchQueue = batchQueue,
                        isMultiReturnMode = isMultiReturnMode,
                        state = state,
                        onRemoveCode = { code -> batchQueue = batchQueue.filterNot { it == code } },
                        onClearAll = { batchQueue = emptyList() },
                        onFinishBatchReturn = {
                            onReturnBatchCodes?.invoke(batchQueue)
                        },
                        onSendToBulkStock = {
                            onAddBatchStockWithImeis(batchQueue)
                        },
                        onSendToMultiSale = {
                            onAddBatchSaleWithImeis(batchQueue)
                        }
                    )
                }

                // Macro Zoom Bar (helpful for small IMEI barcodes on boxes)
                if (hasCameraPermission) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(1f, 2f, 3f, 4f).filter { it <= maxZoomRatio }.forEach { preset ->
                            val selected = kotlin.math.abs(zoomRatio - preset) < 0.35f
                            Surface(
                                shape = RoundedCornerShape(99.dp),
                                color = if (selected) AppColors.Primary else Color.Black.copy(alpha = 0.55f),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f)),
                                modifier = Modifier.clickable {
                                    cameraController.setZoomRatio(preset.coerceIn(1f, maxZoomRatio))
                                }
                            ) {
                                Text(
                                    text = "${preset.toInt()}x",
                                    color = Color.White,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                        }
                        Slider(
                            value = zoomRatio.coerceIn(1f, maxZoomRatio),
                            onValueChange = { ratio ->
                                cameraController.setZoomRatio(ratio)
                            },
                            valueRange = 1f..maxZoomRatio,
                            colors = SliderDefaults.colors(
                                thumbColor = Color.White,
                                activeTrackColor = AppColors.Primary,
                                inactiveTrackColor = Color.White.copy(alpha = 0.28f)
                            ),
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = String.format(Locale.US, "%.1fx", zoomRatio),
                            color = Color.White,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                // Action Toolbar: Flash, Sharp Boost, Gallery Photo, Manual Input
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (hasCameraPermission) {
                        FilledTonalButton(
                            onClick = {
                                val next = !torchEnabled
                                torchEnabled = next
                                runCatching { cameraController.enableTorch(next) }
                            },
                            shape = RoundedCornerShape(14.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = if (torchEnabled) AppColors.Warning else Color.White.copy(alpha = 0.16f),
                                contentColor = if (torchEnabled) Color.Black else Color.White
                            ),
                            modifier = Modifier.testTag("scanner_torch_button")
                        ) {
                            Icon(
                                imageVector = if (torchEnabled) Icons.Outlined.FlashOn else Icons.Outlined.FlashOff,
                                contentDescription = stringResource(R.string.cd_torch),
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        Button(
                            onClick = { triggerSharpBoostCapture() },
                            enabled = !isProcessingStill,
                            shape = RoundedCornerShape(14.dp),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = AppColors.Primary,
                                contentColor = Color.White
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                                .testTag("scanner_sharp_boost_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.AutoFixHigh,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("তীক্ষ্ণ স্ক্যান", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        }
                    }

                    FilledTonalButton(
                        onClick = {
                            galleryPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = Color.White.copy(alpha = 0.16f),
                            contentColor = Color.White
                        ),
                        modifier = Modifier
                            .height(46.dp)
                            .testTag("scanner_gallery_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.PhotoLibrary,
                            contentDescription = stringResource(R.string.cd_pick_image),
                            modifier = Modifier.size(20.dp)
                        )
                        if (!hasCameraPermission) {
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("ছবি স্ক্যান", fontSize = 12.5.sp)
                        }
                    }

                    FilledTonalButton(
                        onClick = { showManualDialog = true },
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = Color.White.copy(alpha = 0.16f),
                            contentColor = Color.White
                        ),
                        modifier = Modifier
                            .height(46.dp)
                            .testTag("scanner_manual_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Keyboard,
                            contentDescription = "ম্যানুয়াল যাচাই",
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ScannerOverlayCanvas(
    signalColor: Color,
    hasResult: Boolean,
    boundingBoxes: List<Rect>,
    tapFocusOffset: Offset?
) {
    val transition = rememberInfiniteTransition(label = "laser_sweep")
    val laserProgress by transition.animateFloat(
        initialValue = 0.08f,
        targetValue = 0.92f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1650, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "laser_progress"
    )

    Canvas(modifier = Modifier.fillMaxSize()) {
        val boxW = size.width * 0.78f
        val boxH = (size.height * 0.30f).coerceIn(220f, 380f)
        val left = (size.width - boxW) / 2f
        val top = (size.height - boxH) * 0.42f
        val right = left + boxW
        val bottom = top + boxH
        val radius = 26f

        // Subtle cutout dark overlay outside the target window
        val scrimPath = Path().apply {
            addRect(androidx.compose.ui.geometry.Rect(0f, 0f, size.width, size.height))
            addRoundRect(
                androidx.compose.ui.geometry.RoundRect(
                    left = left,
                    top = top,
                    right = right,
                    bottom = bottom,
                    cornerRadius = CornerRadius(radius, radius)
                )
            )
            fillType = androidx.compose.ui.graphics.PathFillType.EvenOdd
        }
        drawPath(
            path = scrimPath,
            color = Color.Black.copy(alpha = 0.48f)
        )

        // Full-perimeter signal border when a scan just completed
        if (hasResult) {
            drawRoundRect(
                color = signalColor.copy(alpha = 0.85f),
                topLeft = Offset(left, top),
                size = ComposeSize(boxW, boxH),
                cornerRadius = CornerRadius(radius, radius),
                style = Stroke(width = 4.dp.toPx())
            )
        }

        // Precision 4 corner brackets
        val cornerLen = 36.dp.toPx()
        val strokeW = 4.5.dp.toPx()
        // Top-Left
        drawLine(signalColor, Offset(left, top + cornerLen), Offset(left, top + radius * 0.4f), strokeW, StrokeCap.Round)
        drawLine(signalColor, Offset(left + radius * 0.4f, top), Offset(left + cornerLen, top), strokeW, StrokeCap.Round)
        // Top-Right
        drawLine(signalColor, Offset(right - cornerLen, top), Offset(right - radius * 0.4f, top), strokeW, StrokeCap.Round)
        drawLine(signalColor, Offset(right, top + radius * 0.4f), Offset(right, top + cornerLen), strokeW, StrokeCap.Round)
        // Bottom-Left
        drawLine(signalColor, Offset(left, bottom - cornerLen), Offset(left, bottom - radius * 0.4f), strokeW, StrokeCap.Round)
        drawLine(signalColor, Offset(left + radius * 0.4f, bottom), Offset(left + cornerLen, bottom), strokeW, StrokeCap.Round)
        // Bottom-Right
        drawLine(signalColor, Offset(right - cornerLen, bottom), Offset(right - radius * 0.4f, bottom), strokeW, StrokeCap.Round)
        drawLine(signalColor, Offset(right, bottom - cornerLen), Offset(right, bottom - radius * 0.4f), strokeW, StrokeCap.Round)

        // Animated razor-sharp laser scan line
        val laserY = top + boxH * laserProgress
        drawLine(
            brush = Brush.horizontalGradient(
                listOf(
                    Color.Transparent,
                    signalColor.copy(alpha = 0.9f),
                    Color.White,
                    signalColor.copy(alpha = 0.9f),
                    Color.Transparent
                ),
                startX = left + 16f,
                endX = right - 16f
            ),
            start = Offset(left + 16f, laserY),
            end = Offset(right - 16f, laserY),
            strokeWidth = 2.5.dp.toPx(),
            cap = StrokeCap.Round
        )

        // Live ML Kit bounding-box polygons (360° orientation-aware coordinates)
        boundingBoxes.forEach { box ->
            if (box.width() > 4 && box.height() > 4) {
                drawRoundRect(
                    color = signalColor,
                    topLeft = Offset(box.left.toFloat(), box.top.toFloat()),
                    size = ComposeSize(box.width().toFloat(), box.height().toFloat()),
                    cornerRadius = CornerRadius(12f, 12f),
                    style = Stroke(width = 3.dp.toPx())
                )
            }
        }

        // Tap-to-focus ring feedback
        tapFocusOffset?.let { center ->
            drawCircle(
                color = Color.White.copy(alpha = 0.9f),
                radius = 28.dp.toPx(),
                center = center,
                style = Stroke(width = 2.dp.toPx())
            )
            drawCircle(
                color = AppColors.Primary.copy(alpha = 0.7f),
                radius = 6.dp.toPx(),
                center = center
            )
        }
    }
}

@Composable
private fun MultiBatchQueueCard(
    batchQueue: List<String>,
    isMultiReturnMode: Boolean,
    state: TrackerUiState,
    onRemoveCode: (String) -> Unit,
    onClearAll: () -> Unit,
    onFinishBatchReturn: () -> Unit,
    onSendToBulkStock: () -> Unit,
    onSendToMultiSale: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = Color(0xFF0F172A).copy(alpha = 0.94f),
        border = BorderStroke(1.dp, AppColors.Primary.copy(alpha = 0.65f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("scanner_batch_tray")
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Outlined.Layers,
                        contentDescription = null,
                        tint = AppColors.Primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "স্ক্যান ব্যাচ (${batchQueue.size} টি)",
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.5.sp
                    )
                }
                if (batchQueue.isNotEmpty()) {
                    TextButton(
                        onClick = onClearAll,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                        modifier = Modifier.height(30.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.DeleteSweep,
                            contentDescription = null,
                            tint = AppColors.Warning,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("সব মুছুন", color = AppColors.Warning, fontSize = 11.5.sp)
                    }
                }
            }

            if (batchQueue.isEmpty()) {
                Text(
                    text = "একটির পর একটি বারকোড / IMEI ধরুন — সঠিক কোডগুলো স্বয়ংক্রিয়ভাবে এখানে জমা হবে।",
                    color = Color.White.copy(alpha = 0.72f),
                    fontSize = 12.sp
                )
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    batchQueue.forEachIndexed { idx, code ->
                        val matchedStock = state.findMatchingInStockItem(code)
                        val label = buildString {
                            append("#${idx + 1} ")
                            append(if (code.length > 10) "..${code.takeLast(8)}" else code)
                            if (matchedStock != null) append(" (${matchedStock.model})")
                        }
                        Surface(
                            shape = RoundedCornerShape(99.dp),
                            color = if (matchedStock != null) AppColors.Success.copy(alpha = 0.25f) else Color.White.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, if (matchedStock != null) AppColors.Success else Color.White.copy(alpha = 0.25f))
                        ) {
                            Row(
                                modifier = Modifier.padding(start = 10.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = label,
                                    color = Color.White,
                                    fontSize = 11.5.sp,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.SemiBold
                                )
                                IconButton(
                                    onClick = { onRemoveCode(code) },
                                    modifier = Modifier.size(24.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Close,
                                        contentDescription = "সরিয়ে ফেলুন",
                                        tint = Color.White.copy(alpha = 0.85f),
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (isMultiReturnMode) {
                Button(
                    onClick = onFinishBatchReturn,
                    enabled = batchQueue.isNotEmpty(),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AppColors.Success,
                        contentColor = Color.White
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("scanner_finish_batch_button")
                ) {
                    Icon(Icons.Outlined.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (batchQueue.isEmpty()) "স্ক্যান করে তালিকা তৈরি করুন" else "স্ক্যান শেষ করুন (${batchQueue.size} টি ব্যবহার)",
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.5.sp
                    )
                }
            } else if (batchQueue.isNotEmpty()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilledTonalButton(
                        onClick = onSendToBulkStock,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = AppColors.Primary,
                            contentColor = Color.White
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("scanner_batch_to_stock")
                    ) {
                        Icon(Icons.Outlined.Inventory2, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(5.dp))
                        Text("স্টকে যোগ (${batchQueue.size})", fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                    }
                    Button(
                        onClick = onSendToMultiSale,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = AppColors.Success,
                            contentColor = Color.White
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("scanner_batch_to_sale")
                    ) {
                        Icon(Icons.Outlined.PointOfSale, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(5.dp))
                        Text("একসাথে বিক্রি (${batchQueue.size})", fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun ValidationResultCard(
    result: BarcodeValidationResult,
    isReturnMode: Boolean,
    compactBatchMode: Boolean = false,
    onUseScannedCode: (String) -> Unit,
    onCopy: () -> Unit,
    onAddDailySale: (String) -> Unit,
    onAddInstallment: (String) -> Unit,
    onAddStock: (String) -> Unit,
    onSearch: (String) -> Unit,
    onOpenDuplicate: (com.example.core.scanner.DuplicateSaleMatch) -> Unit,
    onOpenUrl: (String) -> Unit,
    onCallPhone: (String) -> Unit
) {
    val signalBg = when (result.signal) {
        ScanSignalStatus.VALID -> Color(0xFF064E3B).copy(alpha = 0.96f)
        ScanSignalStatus.WARNING -> Color(0xFF78350F).copy(alpha = 0.96f)
        ScanSignalStatus.INVALID -> Color(0xFF7F1D1D).copy(alpha = 0.96f)
    }
    val signalAccent = when (result.signal) {
        ScanSignalStatus.VALID -> AppColors.Success
        ScanSignalStatus.WARNING -> AppColors.Warning
        ScanSignalStatus.INVALID -> AppColors.Danger
    }
    val signalIcon = when (result.signal) {
        ScanSignalStatus.VALID -> Icons.Outlined.CheckCircle
        ScanSignalStatus.WARNING -> Icons.Outlined.WarningAmber
        ScanSignalStatus.INVALID -> Icons.Outlined.ErrorOutline
    }

    val code = result.normalizedValue.ifBlank { result.rawValue }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = signalBg,
        border = BorderStroke(1.5.dp, signalAccent),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("scanner_result_card")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(signalAccent.copy(alpha = 0.25f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = signalIcon,
                        contentDescription = result.signal.labelBn,
                        tint = Color.White,
                        modifier = Modifier.size(26.dp)
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = result.headlineBn,
                        color = Color.White,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 15.sp
                    )
                    Text(
                        text = "${result.formatName} • ${result.semanticType.labelBn}" +
                            (result.checkDigitInfo?.let { " • $it" } ?: ""),
                        color = Color.White.copy(alpha = 0.85f),
                        fontSize = 11.5.sp
                    )
                }
                if (code.isNotEmpty()) {
                    IconButton(onClick = onCopy) {
                        Icon(
                            imageVector = Icons.Outlined.ContentCopy,
                            contentDescription = "কপি করুন",
                            tint = Color.White
                        )
                    }
                }
            }

            if (code.isNotEmpty()) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Color.Black.copy(alpha = 0.35f)
                ) {
                    Text(
                        text = code,
                        color = Color.White,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
            }

            Text(
                text = result.detailBn,
                color = Color.White.copy(alpha = 0.92f),
                fontSize = 12.5.sp
            )

            result.duplicateMatch?.let { dup ->
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Color.White.copy(alpha = 0.14f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenDuplicate(dup) }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "বিদ্যমান রেকর্ড: ${dup.sourceLabel} — ${dup.title}",
                            color = Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.weight(1f)
                        )
                        Icon(
                            imageVector = Icons.Outlined.OpenInNew,
                            contentDescription = "বিক্রি দেখুন",
                            tint = Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            if (code.isNotEmpty() && !compactBatchMode) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (isReturnMode && result.signal != ScanSignalStatus.INVALID) {
                        Button(
                            onClick = { onUseScannedCode(code) },
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color.White,
                                contentColor = Color(0xFF064E3B)
                            ),
                            modifier = Modifier.testTag("use_scanned_code_button")
                        ) {
                            Icon(Icons.Outlined.QrCodeScanner, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("ফর্মে ব্যবহার করুন", fontWeight = FontWeight.ExtraBold, fontSize = 12.5.sp)
                        }
                    } else if (result.signal != ScanSignalStatus.INVALID) {
                        Button(
                            onClick = { onAddDailySale(code) },
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color.White,
                                contentColor = Color(0xFF064E3B)
                            )
                        ) {
                            Icon(Icons.Outlined.PointOfSale, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(5.dp))
                            Text("নগদ বিক্রি", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }
                        FilledTonalButton(
                            onClick = { onAddInstallment(code) },
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = Color.White.copy(alpha = 0.2f),
                                contentColor = Color.White
                            )
                        ) {
                            Icon(Icons.Outlined.CreditCard, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(5.dp))
                            Text("কিস্তি বিক্রি", fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                        }
                        if (result.duplicateMatch == null) {
                            FilledTonalButton(
                                onClick = { onAddStock(code) },
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.filledTonalButtonColors(
                                    containerColor = Color.White.copy(alpha = 0.2f),
                                    contentColor = Color.White
                                )
                            ) {
                                Icon(Icons.Outlined.Inventory2, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(5.dp))
                                Text("স্টকে রাখুন", fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                            }
                        }
                        FilledTonalButton(
                            onClick = { onSearch(code) },
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = Color.White.copy(alpha = 0.2f),
                                contentColor = Color.White
                            )
                        ) {
                            Icon(Icons.Outlined.Search, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(5.dp))
                            Text("খুঁজুন", fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                        }
                    }

                    if (result.semanticType == BarcodeSemanticType.URL) {
                        FilledTonalButton(
                            onClick = { onOpenUrl(code) },
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = Color.White.copy(alpha = 0.2f),
                                contentColor = Color.White
                            )
                        ) {
                            Icon(Icons.Outlined.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(5.dp))
                            Text("লিংক খুলুন", fontSize = 12.sp)
                        }
                    } else if (result.semanticType == BarcodeSemanticType.PHONE) {
                        FilledTonalButton(
                            onClick = { onCallPhone(code) },
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = Color.White.copy(alpha = 0.2f),
                                contentColor = Color.White
                            )
                        ) {
                            Icon(Icons.Outlined.Call, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(5.dp))
                            Text("কল করুন", fontSize = 12.sp)
                        }
                    }
                }
            }
        }
    }
}
