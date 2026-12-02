package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.ShopProfile
import com.example.ui.components.FirozaCard
import com.example.ui.theme.AppColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShopProfileScreen(
    currentProfile: ShopProfile,
    onBack: () -> Unit,
    onSave: (ShopProfile) -> Unit
) {
    var shopName by remember(currentProfile) { mutableStateOf(currentProfile.shopName) }
    var ownerName by remember(currentProfile) { mutableStateOf(currentProfile.ownerName) }
    var shopPhone by remember(currentProfile) { mutableStateOf(currentProfile.shopPhone) }
    var activeMonth by remember(currentProfile) { mutableStateOf(currentProfile.activeMonth) }
    var error by remember { mutableStateOf<String?>(null) }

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
                        text = "দোকানের প্রোফাইল ও মাস",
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
            FirozaCard(containerColor = AppColors.PrimarySoft) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = "দোকানের তথ্য ড্যাশবোর্ড, টার্গেট ও ব্যাকআপ ফাইলে দেখানো হয়।",
                        fontSize = 13.5.sp,
                        color = AppColors.PrimaryDark,
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            OutlinedTextField(
                value = shopName,
                onValueChange = { shopName = it },
                label = { Text("দোকানের নাম") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("shop_name_input")
            )

            OutlinedTextField(
                value = ownerName,
                onValueChange = { ownerName = it },
                label = { Text("মালিকের / ম্যানেজারের নাম (ঐচ্ছিক)") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = shopPhone,
                onValueChange = { shopPhone = it },
                label = { Text("দোকানের মোবাইল নম্বর (ঐচ্ছিক)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = activeMonth,
                onValueChange = { activeMonth = it },
                label = { Text("চলতি মাস (যেমন: ডিসেম্বর ২০২৬)") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("active_month_input")
            )

            if (error != null) {
                Text(
                    text = error!!,
                    color = AppColors.Danger,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            Button(
                onClick = {
                    if (shopName.trim().isEmpty()) {
                        error = "দোকানের নাম লিখুন"
                        return@Button
                    }
                    error = null
                    onSave(
                        ShopProfile(
                            shopName = shopName.trim(),
                            ownerName = ownerName.trim(),
                            shopPhone = shopPhone.trim(),
                            activeMonth = activeMonth.trim().ifBlank { "চলতি মাস" }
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
                    .testTag("save_shop_profile_button")
            ) {
                Text("সংরক্ষণ করুন", fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
            }
        }
    }
}
