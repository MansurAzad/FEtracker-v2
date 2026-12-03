package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.Backspace
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.PinLockState
import com.example.data.repository.TrackerRepository
import com.example.ui.components.FirozaCard
import com.example.ui.theme.AppColors
import kotlinx.coroutines.delay

enum class PinScreenMode {
    UNLOCK,
    SETUP
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PinLockScreen(
    mode: PinScreenMode,
    shopName: String,
    pinLockState: PinLockState,
    autoLockOnBackground: Boolean = true,
    onToggleAutoLock: (Boolean) -> Unit = {},
    onBack: () -> Unit = {},
    onVerifyPin: (String, (TrackerRepository.PinVerifyResult) -> Unit) -> Unit = { _, _ -> },
    onSavePin: (String, (Result<Unit>) -> Unit) -> Unit = { _, _ -> },
    onDisablePin: ((Result<Unit>) -> Unit) -> Unit = {}
) {
    var pinInput by remember { mutableStateOf("") }
    var currentPinVerified by remember(mode, pinLockState.enabled) {
        mutableStateOf(mode == PinScreenMode.UNLOCK || !pinLockState.enabled)
    }
    var firstPinStep by remember { mutableStateOf<String?>(null) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var showDisableConfirm by remember { mutableStateOf(false) }

    val remainingLockSeconds = ((pinLockState.lockoutUntilMillis - nowMillis).coerceAtLeast(0L) + 999L) / 1000L
    val isLockedOut = remainingLockSeconds > 0L && (mode == PinScreenMode.UNLOCK || !currentPinVerified)

    LaunchedEffect(pinLockState.lockoutUntilMillis) {
        while (System.currentTimeMillis() < pinLockState.lockoutUntilMillis) {
            nowMillis = System.currentTimeMillis()
            delay(500L)
        }
        nowMillis = System.currentTimeMillis()
    }

    if (showDisableConfirm) {
        AlertDialog(
            onDismissRequest = { showDisableConfirm = false },
            containerColor = AppColors.Surface,
            title = { Text("পিন লক বন্ধ করবেন?", fontWeight = FontWeight.Bold) },
            text = { Text("পিন লক বন্ধ করলে অ্যাপ খোলার সময় আর পিন চাইবে না।") },
            confirmButton = {
                Button(
                    onClick = {
                        showDisableConfirm = false
                        onDisablePin { res ->
                            res.onSuccess { onBack() }
                                .onFailure { errorMsg = it.message ?: "পিন বন্ধ করা যায়নি" }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AppColors.Danger)
                ) { Text("বন্ধ করুন") }
            },
            dismissButton = {
                TextButton(onClick = { showDisableConfirm = false }) { Text("না") }
            }
        )
    }

    fun submitCurrentPin() {
        val clean = pinInput
        if (clean.length !in 4..6) {
            errorMsg = "৪ থেকে ৬ সংখ্যার পিন দিন"
            return
        }
        if (mode == PinScreenMode.UNLOCK) {
            if (isLockedOut) return
            onVerifyPin(clean) { result ->
                when (result) {
                    TrackerRepository.PinVerifyResult.Success -> {
                        errorMsg = null
                        pinInput = ""
                    }
                    is TrackerRepository.PinVerifyResult.Invalid -> {
                        pinInput = ""
                        errorMsg = "ভুল পিন — আরও ${result.remainingAttempts} বার চেষ্টা বাকি"
                    }
                    is TrackerRepository.PinVerifyResult.LockedOut -> {
                        pinInput = ""
                        nowMillis = System.currentTimeMillis()
                        errorMsg = "অনেকবার ভুল পিন দেওয়া হয়েছে — কিছুক্ষণ পর চেষ্টা করুন"
                    }
                }
            }
        } else if (!currentPinVerified) {
            if (isLockedOut) return
            onVerifyPin(clean) { result ->
                when (result) {
                    TrackerRepository.PinVerifyResult.Success -> {
                        currentPinVerified = true
                        pinInput = ""
                        firstPinStep = null
                        errorMsg = null
                    }
                    is TrackerRepository.PinVerifyResult.Invalid -> {
                        pinInput = ""
                        errorMsg = "বর্তমান পিন মেলেনি — আরও ${result.remainingAttempts} বার চেষ্টা বাকি"
                    }
                    is TrackerRepository.PinVerifyResult.LockedOut -> {
                        pinInput = ""
                        nowMillis = System.currentTimeMillis()
                        errorMsg = "অনেকবার ভুল পিন দেওয়া হয়েছে — কিছুক্ষণ পর চেষ্টা করুন"
                    }
                }
            }
        } else {
            val first = firstPinStep
            if (first == null) {
                firstPinStep = clean
                pinInput = ""
                errorMsg = null
            } else if (first != clean) {
                firstPinStep = null
                pinInput = ""
                errorMsg = "দুইবারের পিন মেলেনি — আবার নতুন পিন দিন"
            } else {
                onSavePin(clean) { res ->
                    res.onSuccess {
                        errorMsg = null
                        onBack()
                    }.onFailure { err ->
                        errorMsg = err.message ?: "পিন সংরক্ষণ করা যায়নি"
                    }
                }
            }
        }
    }

    Scaffold(
        containerColor = AppColors.Background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            if (mode == PinScreenMode.SETUP) {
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
                            text = if (pinLockState.enabled) "পিন লক পরিবর্তন বা বন্ধ" else "নতুন পিন লক সেট করুন",
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp,
                            color = AppColors.TextPrimary
                        )
                    }
                )
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .windowInsetsPadding(WindowInsets.statusBars)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Column(
                modifier = Modifier.widthIn(max = 420.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .clip(CircleShape)
                        .background(if (isLockedOut) AppColors.DangerSoft else AppColors.PrimarySoft),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (mode == PinScreenMode.UNLOCK) Icons.Outlined.Lock else Icons.Outlined.Shield,
                        contentDescription = null,
                        tint = if (isLockedOut) AppColors.Danger else AppColors.PrimaryDark,
                        modifier = Modifier.size(34.dp)
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = when {
                        mode == PinScreenMode.UNLOCK -> shopName.ifBlank { "Firoza Tracker" }
                        !currentPinVerified -> "বর্তমান পিন যাচাই করুন"
                        firstPinStep == null -> "৪–৬ সংখ্যার নতুন পিন দিন"
                        else -> "নিশ্চিত করতে পিনটি আবার দিন"
                    },
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 20.sp,
                    color = AppColors.TextPrimary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.testTag("pin_setup_step_title")
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = when {
                        isLockedOut -> "$remainingLockSeconds সেকেন্ড পর আবার চেষ্টা করুন"
                        mode == PinScreenMode.UNLOCK -> "অ্যাপ আনলক করতে আপনার পিন দিন"
                        !currentPinVerified -> "পিন পরিবর্তন বা বন্ধ করতে আগে বর্তমান পিন দিন"
                        else -> "এই পিন দিয়ে অ্যাপ খোলার সময় ডেটা সুরক্ষিত থাকবে"
                    },
                    fontSize = 13.5.sp,
                    color = if (isLockedOut) AppColors.Danger else AppColors.TextSecondary,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(20.dp))

                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.testTag("pin_dots_indicator")
                ) {
                    repeat(6) { idx ->
                        val filled = idx < pinInput.length
                        Box(
                            modifier = Modifier
                                .size(if (filled) 16.dp else 13.dp)
                                .clip(CircleShape)
                                .background(
                                    when {
                                        filled -> AppColors.Primary
                                        idx < 4 -> AppColors.Border
                                        else -> AppColors.Border.copy(alpha = 0.45f)
                                    }
                                )
                        )
                    }
                }

                errorMsg?.let { msg ->
                    Spacer(modifier = Modifier.height(12.dp))
                    FirozaCard(containerColor = AppColors.DangerSoft) {
                        Text(
                            text = msg,
                            color = AppColors.Danger,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.sp,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                                .testTag("pin_error_text")
                        )
                    }
                }

                Spacer(modifier = Modifier.height(22.dp))

                val keypadRows = listOf(
                    listOf("1", "2", "3"),
                    listOf("4", "5", "6"),
                    listOf("7", "8", "9")
                )

                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    keypadRows.forEach { row ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally)
                        ) {
                            row.forEach { digit ->
                                PinDigitKey(
                                    label = digit,
                                    enabled = !isLockedOut && pinInput.length < 6,
                                    onClick = {
                                        pinInput += digit
                                        errorMsg = null
                                    },
                                    modifier = Modifier.testTag("pin_key_$digit")
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally)
                    ) {
                        Surface(
                            onClick = {
                                if (pinInput.isNotEmpty()) {
                                    pinInput = pinInput.dropLast(1)
                                }
                            },
                            enabled = !isLockedOut && pinInput.isNotEmpty(),
                            shape = CircleShape,
                            color = AppColors.Surface,
                            border = BorderStroke(1.dp, AppColors.Border),
                            modifier = Modifier
                                .size(68.dp)
                                .testTag("pin_backspace_button")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Outlined.Backspace,
                                    contentDescription = "মুছুন",
                                    tint = AppColors.TextPrimary
                                )
                            }
                        }

                        PinDigitKey(
                            label = "0",
                            enabled = !isLockedOut && pinInput.length < 6,
                            onClick = {
                                pinInput += "0"
                                errorMsg = null
                            },
                            modifier = Modifier.testTag("pin_key_0")
                        )

                        Button(
                            onClick = { submitCurrentPin() },
                            enabled = !isLockedOut && pinInput.length in 4..6,
                            shape = CircleShape,
                            contentPadding = PaddingValues(0.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = AppColors.Primary,
                                contentColor = Color.White
                            ),
                            modifier = Modifier
                                .size(68.dp)
                                .testTag("pin_submit_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.LockOpen,
                                contentDescription = "জমা দিন"
                            )
                        }
                    }
                }

                if (mode == PinScreenMode.SETUP && pinLockState.enabled) {
                    Spacer(modifier = Modifier.height(20.dp))
                    FirozaCard {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "ব্যাকগ্রাউন্ডে অটো-লক",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    color = AppColors.TextPrimary
                                )
                                Text(
                                    text = "অ্যাপ মিনিমাইজ বা বন্ধ করলে পুনরায় পিন চাইবে",
                                    fontSize = 12.sp,
                                    color = AppColors.TextSecondary
                                )
                            }
                            Switch(
                                checked = autoLockOnBackground,
                                onCheckedChange = onToggleAutoLock,
                                colors = SwitchDefaults.colors(checkedTrackColor = AppColors.Primary),
                                modifier = Modifier.testTag("pin_auto_lock_switch")
                            )
                        }
                    }

                    if (currentPinVerified) {
                        Spacer(modifier = Modifier.height(14.dp))
                        OutlinedButton(
                            onClick = { showDisableConfirm = true },
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, AppColors.Danger),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = AppColors.Danger),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("pin_disable_button")
                        ) {
                            Text("পিন লক বন্ধ করুন", fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PinDigitKey(
    label: String,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = CircleShape,
        color = AppColors.Surface,
        border = BorderStroke(1.dp, AppColors.Border),
        modifier = modifier.size(68.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                color = if (enabled) AppColors.TextPrimary else AppColors.TextSecondary.copy(alpha = 0.4f)
            )
        }
    }
}
