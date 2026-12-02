package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.core.constants.brandById
import com.example.core.utils.Fmt
import com.example.data.model.BrandTarget
import com.example.ui.components.FirozaCard
import com.example.ui.theme.AppColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditTargetScreen(
    brandId: String,
    currentTarget: BrandTarget,
    onBack: () -> Unit,
    onSave: (BrandTarget) -> Unit
) {
    val brand = brandById(brandId)
    var month by remember(currentTarget) {
        mutableStateOf(currentTarget.month.ifBlank { "চলতি মাস" })
    }
    var targetQty by remember(currentTarget) {
        mutableStateOf(if (currentTarget.targetQty == 0) "" else currentTarget.targetQty.toString())
    }
    var achievedQty by remember(currentTarget) {
        mutableStateOf(if (currentTarget.achievedQty == 0) "" else currentTarget.achievedQty.toString())
    }
    var targetAmount by remember(currentTarget) {
        mutableStateOf(
            if (currentTarget.targetAmount == 0.0) "" else Fmt.formatSimpleNumber(currentTarget.targetAmount)
        )
    }
    var achievedAmount by remember(currentTarget) {
        mutableStateOf(
            if (currentTarget.achievedAmount == 0.0) "" else Fmt.formatSimpleNumber(currentTarget.achievedAmount)
        )
    }

    val previewTargetQty = targetQty.trim().toIntOrNull() ?: 0
    val previewAchievedQty = achievedQty.trim().toIntOrNull() ?: 0
    val previewProgress = if (previewTargetQty <= 0) {
        0f
    } else {
        (previewAchievedQty.toFloat() / previewTargetQty.toFloat()).coerceIn(0f, 1f)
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
                        text = "${brand.name} - টার্গেট এডিট",
                        fontWeight = FontWeight.Bold,
                        fontSize = 19.sp,
                        color = AppColors.TextPrimary
                    )
                }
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
            FirozaCard {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "${brand.name} অগ্রগতি",
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp
                        )
                        Text(
                            text = Fmt.percent((previewProgress * 100f).toDouble()),
                            color = brand.color,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    LinearProgressIndicator(
                        progress = { previewProgress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(99.dp)),
                        color = brand.color,
                        trackColor = brand.color.copy(alpha = 0.14f),
                        strokeCap = StrokeCap.Round
                    )
                }
            }

            OutlinedTextField(
                value = month,
                onValueChange = { month = it },
                label = { Text("মাস / সময়কাল (যেমন: ডিসেম্বর ২০২৬)") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = targetQty,
                onValueChange = { targetQty = it },
                label = { Text("টার্গেট (পিস)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("target_qty_input")
            )
            OutlinedTextField(
                value = achievedQty,
                onValueChange = { achievedQty = it },
                label = { Text("অর্জন (পিস)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("achieved_qty_input")
            )
            OutlinedTextField(
                value = targetAmount,
                onValueChange = { targetAmount = it },
                label = { Text("টার্গেট টাকা (৳)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("target_amount_input")
            )
            OutlinedTextField(
                value = achievedAmount,
                onValueChange = { achievedAmount = it },
                label = { Text("অর্জিত টাকা (৳)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("achieved_amount_input")
            )
            Spacer(modifier = Modifier.height(8.dp))
            Button(
                onClick = {
                    onSave(
                        currentTarget.copy(
                            month = month.trim().ifBlank { "চলতি মাস" },
                            targetQty = targetQty.trim().toIntOrNull() ?: 0,
                            achievedQty = achievedQty.trim().toIntOrNull() ?: 0,
                            targetAmount = targetAmount.trim().toDoubleOrNull() ?: 0.0,
                            achievedAmount = achievedAmount.trim().toDoubleOrNull() ?: 0.0
                        )
                    )
                    onBack()
                },
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = AppColors.Primary,
                    contentColor = Color.White
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("save_target_button")
            ) {
                Text("সংরক্ষণ করুন", fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
            }
        }
    }
}
