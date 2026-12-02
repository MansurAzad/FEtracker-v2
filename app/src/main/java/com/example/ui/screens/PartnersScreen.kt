package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.OpenInNew
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.core.constants.PartnerVerification
import com.example.core.constants.brandById
import com.example.core.constants.kBrands
import com.example.core.constants.kFinancePartners
import com.example.ui.components.BrandLogo
import com.example.ui.components.FirozaCard
import com.example.ui.theme.AppColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PartnersScreen(
    onBack: () -> Unit,
    onCreateSaleForPartner: ((brandId: String, partnerId: String) -> Unit)? = null
) {
    val uriHandler = LocalUriHandler.current
    var selectedBrandId by remember { mutableStateOf<String?>(null) }

    val displayedPartners = remember(selectedBrandId) {
        if (selectedBrandId == null) {
            kFinancePartners
        } else {
            kFinancePartners.filter { it.covers(selectedBrandId!!) }
        }
    }

    fun brandNames(ids: List<String>): String = when {
        ids.isEmpty() -> "কোনো ব্র্যান্ডের জন্য যাচাই হয়নি"
        ids.size >= 8 -> "সব ৮টি ব্র্যান্ড"
        else -> ids.joinToString(", ") { brandById(it).name }
    }

    fun badgeColor(v: PartnerVerification): Color = when (v) {
        PartnerVerification.verified -> AppColors.Success
        PartnerVerification.general -> AppColors.Primary
        PartnerVerification.notFound, PartnerVerification.notEmi -> AppColors.Danger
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
                        text = "ফাইন্যান্স পার্টনার",
                        fontWeight = FontWeight.Bold,
                        fontSize = 19.sp,
                        color = AppColors.TextPrimary
                    )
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
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = AppColors.AmberBg,
                    border = BorderStroke(1.dp, AppColors.AmberBorder)
                ) {
                    Text(
                        text = "সবচেয়ে গুরুত্বপূর্ণ: কোনো পার্টনারই দোকানের ব্যাংক " +
                            "অ্যাকাউন্টে বাকি টাকা কত দিনে জমা হবে, তা প্রকাশ্যে " +
                            "জানায়নি। তাই চুক্তি করার সময় লিখিতভাবে জেনে নিন — " +
                            "কত দিনে টাকা আসবে, কত ফি কাটা হবে, আর ক্রেতা খেলাপ " +
                            "করলে টাকা ফেরত নেওয়া (clawback) হবে কি না। প্রতিটি " +
                            "বিক্রিতে সম্ভাব্য জমার তারিখ বসিয়ে রাখলে এই অ্যাপ " +
                            "নিজে থেকেই বকেয়া ও মেয়াদোত্তীর্ণ বিক্রি দেখিয়ে দেবে।",
                        fontSize = 13.sp,
                        color = AppColors.TextPrimary,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }

            item {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "ব্র্যান্ড অনুযায়ী কোন পার্টনার",
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 16.sp,
                    color = AppColors.TextPrimary
                )
            }

            items(kBrands, key = { "brand_partner_${it.id}" }) { brand ->
                val verifiedNames = kFinancePartners
                    .filter { it.verification == PartnerVerification.verified && it.covers(brand.id) }
                    .map { it.name }
                FirozaCard(onClick = { selectedBrandId = if (selectedBrandId == brand.id) null else brand.id }) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        BrandLogo(brand = brand, size = 52.dp)
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = brand.name,
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                                color = AppColors.TextPrimary
                            )
                            Text(
                                text = if (verifiedNames.isEmpty()) {
                                    "নির্দিষ্ট কার্ডলেস পার্টনার পাওয়া যায়নি — ব্যাংক কার্ড EMI-ই যাচাই করা পথ"
                                } else {
                                    verifiedNames.joinToString(", ")
                                },
                                fontSize = 13.sp,
                                color = AppColors.TextSecondary
                            )
                        }
                    }
                }
            }

            item {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "সব পার্টনারের বিবরণ",
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 16.sp,
                    color = AppColors.TextPrimary
                )
                Spacer(modifier = Modifier.height(6.dp))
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
                            selectedContainerColor = AppColors.PrimarySoft,
                            selectedLabelColor = AppColors.PrimaryDark
                        ),
                        border = null
                    )
                    kBrands.forEach { brand ->
                        FilterChip(
                            selected = selectedBrandId == brand.id,
                            onClick = { selectedBrandId = brand.id },
                            label = { Text(brand.name.substringBefore(" "), fontSize = 12.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = brand.color.copy(alpha = 0.14f),
                                selectedLabelColor = brand.color
                            ),
                            border = null
                        )
                    }
                }
            }

            items(displayedPartners, key = { it.id }) { partner ->
                val bCol = badgeColor(partner.verification)
                FirozaCard {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(52.dp)
                                    .clip(CircleShape)
                                    .background(partner.color),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = partner.name.take(1),
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 18.sp
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = partner.nameBn,
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp,
                                color = AppColors.TextPrimary,
                                modifier = Modifier.weight(1f)
                            )
                            Surface(
                                shape = RoundedCornerShape(99.dp),
                                color = bCol.copy(alpha = 0.12f)
                            ) {
                                Text(
                                    text = partner.verification.labelBn,
                                    color = bCol,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text("ব্র্যান্ড: ${brandNames(partner.brandIds)}", fontSize = 13.5.sp)
                        Text("ডাউন পেমেন্ট: ${partner.downPaymentNote}", fontSize = 13.5.sp)
                        Text("মেয়াদ: ${partner.tenureNote}", fontSize = 13.5.sp)
                        Text("ব্যাংকে জমা: ${partner.settlementNote}", fontSize = 13.5.sp)
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = partner.feeNote,
                            color = AppColors.TextSecondary,
                            fontSize = 13.sp
                        )
                        if (partner.sourceUrl.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .clickable {
                                        runCatching { uriHandler.openUri(partner.sourceUrl) }
                                    }
                                    .padding(vertical = 2.dp)
                            ) {
                                Text(
                                    text = "উৎস: ${partner.sourceUrl}",
                                    color = AppColors.Info,
                                    fontSize = 11.5.sp,
                                    textDecoration = TextDecoration.Underline,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Icon(
                                    imageVector = Icons.Outlined.OpenInNew,
                                    contentDescription = "লিংক খুলুন",
                                    tint = AppColors.Info,
                                    modifier = Modifier.size(13.dp)
                                )
                            }
                        }
                        if (onCreateSaleForPartner != null &&
                            partner.verification != PartnerVerification.notFound &&
                            partner.verification != PartnerVerification.notEmi
                        ) {
                            Spacer(modifier = Modifier.height(8.dp))
                            val targetBrand = selectedBrandId ?: partner.brandIds.firstOrNull() ?: "xiaomi"
                            FilledTonalButton(
                                onClick = { onCreateSaleForPartner(targetBrand, partner.id) },
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                colors = ButtonDefaults.filledTonalButtonColors(
                                    containerColor = AppColors.PrimarySoft,
                                    contentColor = AppColors.PrimaryDark
                                ),
                                modifier = Modifier.height(34.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Add,
                                    contentDescription = null,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("এই পার্টনারে কিস্তি বিক্রি", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }

            item {
                Text(
                    text = "তথ্যসূত্র: অনলাইন গবেষণা, ২ ডিসেম্বর ২০২৬। শর্ত বদলাতে পারে — চুক্তির আগে পার্টনারের কাছ থেকে বর্তমান শর্ত লিখিতভাবে নিন।",
                    color = AppColors.TextSecondary,
                    fontSize = 12.sp
                )
                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }
}
