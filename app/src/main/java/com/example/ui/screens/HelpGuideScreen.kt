package com.example.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.CreditCard
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.PointOfSale
import androidx.compose.material.icons.outlined.QrCodeScanner
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material.icons.outlined.TrendingUp
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.components.FirozaCard
import com.example.ui.theme.AppColors

private data class GuideSection(
    val icon: ImageVector,
    val color: Color,
    val soft: Color,
    val title: String,
    val body: String
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HelpGuideScreen(onBack: () -> Unit) {
    val sections = listOf(
        GuideSection(
            icon = Icons.Outlined.PointOfSale,
            color = AppColors.Primary,
            soft = AppColors.PrimarySoft,
            title = "১. দৈনিক বিক্রি খাতা (নগদ / MFS / কার্ড)",
            body = "• ড্যাশবোর্ডের \"+ নগদ বিক্রি\" বা \"আরও → দৈনিক বিক্রি খাতা\" থেকে প্রতিদিনের বিক্রি মডেল, IMEI ও পেমেন্ট মাধ্যমসহ লিখে রাখুন।\n" +
                "• বিক্রির ফর্মে থাকা চেকবক্স চালু রাখলে সংশ্লিষ্ট ব্র্যান্ডের মাসিক টার্গেটে পিস ও টাকা স্বয়ংক্রিয়ভাবে যোগ হয়ে যাবে।\n" +
                "• উপরের ডাউনলোড বোতাম থেকে যেকোনো সময় দৈনিক বিক্রির CSV এক্সপোর্ট নিতে পারবেন।"
        ),
        GuideSection(
            icon = Icons.Outlined.Flag,
            color = AppColors.Primary,
            soft = AppColors.PrimarySoft,
            title = "২. ব্র্যান্ড ও মাসিক টার্গেট",
            body = "• ৮টি ব্র্যান্ডের (Vivo, Oppo, Honor, Tecno, Itel, Infinix, Samsung, Xiaomi/Mi) মাসিক পিস ও টাকার টার্গেট সেট করুন।\n" +
                "• \"টার্গেট\" ট্যাবে প্রতিটি ব্র্যান্ডের পাশে থাকা \"+১ পিস\" বোতাম দিয়ে দ্রুত সেল কাউন্ট বাড়ানো যাবে।\n" +
                "• প্রতিটি ব্র্যান্ডের বিস্তারিত পাতায় কোম্পানির দেওয়া পলিসি নোট সংরক্ষণ করে রাখতে পারবেন।"
        ),
        GuideSection(
            icon = Icons.Outlined.Payments,
            color = AppColors.Warning,
            soft = AppColors.WarningSoft,
            title = "৩. ইনসেনটিভ নিয়ম ও ক্লেইম",
            body = "• রিটেইলার, ব্র্যান্ড শপ ও ডিলার হাউসের ইনসেনটিভ নিয়ম যোগ করে রাখুন।\n" +
                "• ইনসেনটিভ পাওনা হলে সেই নিয়ম থেকে সরাসরি \"ক্লেইম তৈরি করুন\" বোতামে চাপলে অর্জন অনুযায়ী টাকার হিসাব বসে যাবে।\n" +
                "• ক্লেইমের অবস্থা \"অপেক্ষমাণ\" → \"অনুমোদিত\" → \"পরিশোধিত\" ধাপে আপডেট করুন।"
        ),
        GuideSection(
            icon = Icons.Outlined.Calculate,
            color = AppColors.Success,
            soft = AppColors.SuccessSoft,
            title = "৪. ইনসেনটিভ ক্যালকুলেটর",
            body = "• ব্র্যান্ড বেছে নিয়ে সংরক্ষিত নিয়ম অথবা নিজস্ব পিস-প্রতি রেট ও স্ল্যাব বোনাস দিয়ে মোট প্রাপ্য ইনসেনটিভ হিসাব করুন।\n" +
                "• হিসাব ঠিক থাকলে \"এই হিসাব থেকে ক্লেইম তৈরি করুন\" বোতামে চাপলেই ক্লেইম ফর্ম পূরণ হয়ে যাবে।"
        ),
        GuideSection(
            icon = Icons.Outlined.CreditCard,
            color = AppColors.Info,
            soft = AppColors.InfoSoft,
            title = "৫. কিস্তি বিক্রি (EMI) ও দায়িত্বের সীমানা",
            body = "• ক্রেতার কাছ থেকে কিস্তি আদায় করা ফাইন্যান্স কোম্পানির দায়িত্ব, Firoza-র নয়।\n" +
                "• এই অ্যাপে শুধু দোকানের প্রাপ্তি রাখা হয়: ক্রেতার দেওয়া ডাউন পেমেন্ট (সঙ্গে সঙ্গে), আর ফাইন্যান্স কোম্পানির কাছ থেকে ব্যাংকে আসা সেটেলমেন্ট টাকা।\n" +
                "• সম্ভাব্য জমার তারিখ বসিয়ে রাখলে সময় পেরিয়ে গেলে ড্যাশবোর্ডে স্বয়ংক্রিয়ভাবে সতর্কতা দেখাবে।"
        ),
        GuideSection(
            icon = Icons.Outlined.Search,
            color = AppColors.Info,
            soft = AppColors.InfoSoft,
            title = "৬. খোঁজ ও IMEI যাচাই",
            body = "• ড্যাশবোর্ডের উপরের Search আইকন বা \"আরও → খোঁজ ও IMEI যাচাই\" থেকে ব্র্যান্ড, মডেল, IMEI, ক্রেতার নাম বা ফোন নম্বর লিখে সব রেকর্ড একসঙ্গে খুঁজুন।"
        ),
        GuideSection(
            icon = Icons.Outlined.Backup,
            color = AppColors.Success,
            soft = AppColors.SuccessSoft,
            title = "৭. অফলাইন ডাটাবেজ, ব্যাকআপ ও CSV",
            body = "• সব ডেটা সম্পূর্ণ অফলাইনে ফোনের Room ডাটাবেজে (firoza_tracker.db) সংরক্ষিত থাকে।\n" +
                "• \"ডেটা ও ব্যাকআপ\" থেকে এক ট্যাপে JSON ব্যাকআপ নিয়ে Google Drive, WhatsApp বা ইমেইলে পাঠিয়ে রাখুন।\n" +
                "• ফোন বদলালে বা ডেটা রিস্টোর করতে চাইলে ওই JSON ফাইলটি বেছে নিয়ে সব ডেটা ফিরিয়ে আনতে পারবেন।"
        ),
        GuideSection(
            icon = Icons.Outlined.Storefront,
            color = AppColors.PrimaryDark,
            soft = AppColors.PrimarySoft,
            title = "৮. দোকানের প্রোফাইল ও মাস",
            body = "• \"আরও → দোকানের প্রোফাইল ও মাস\" থেকে আপনার দোকানের নাম ও চলতি মাস পরিবর্তন করতে পারবেন।"
        ),
        GuideSection(
            icon = Icons.Outlined.QrCodeScanner,
            color = AppColors.PrimaryDark,
            soft = AppColors.PrimarySoft,
            title = "৯. ৩৬০° বারকোড ও IMEI স্ক্যানার",
            body = "• উল্টানো, বাঁকা বা যেকোনো কোণে থাকা ১ডি বারকোড, QR ও ১৫ ডিজিট IMEI তাৎক্ষণিক শনাক্ত হয়।\n" +
                "• ফোনের বক্সের খুব ছোট বা ঝাপসা স্টিকারের জন্য ফ্ল্যাশ, ২x-৪x ম্যাক্রো জুম এবং \"তীক্ষ্ণ স্ক্যান\" বাটন ব্যবহার করুন — অথবা গ্যালারি থেকে ছবি বেছে নিন।\n" +
                "• সবুজ সিগন্যাল ও সংক্ষিপ্ত টোন মানে কোড/IMEI Luhn-যাচাইকৃত সঠিক; হলুদ সতর্কতা মানে আগে বিক্রি হওয়া ডুপ্লিকেট IMEI বা সংক্ষিপ্ত ফরম্যাট; লাল সিগন্যাল ও এরর টোন মানে অবৈধ চেক-ডিজিট বা ভুল মোড।"
        ),
        GuideSection(
            icon = Icons.Outlined.TrendingUp,
            color = AppColors.Success,
            soft = AppColors.SuccessSoft,
            title = "১০. প্রফিট-লস, লিফটিং ও অফার অ্যাকশন",
            body = "• নগদ ও কিস্তি বিক্রির ফর্মে কেনা দাম (অথবা লিফটিং ব্যাচ) যুক্ত করলে প্রতিটি প্রোডাক্ট ও মডেলের নিট লাভ/লস স্বয়ংক্রিয়ভাবে হিসাব হয়।\n" +
                "• \"লিফটিং P&L\" ট্যাবে প্রতিটি চালানের কেনা বিল, পরিবহন খরচ, ইনস্ট্যান্ট রিবেট, প্রাইস ড্রপ লস ও বাকি স্টকের দাম আলাদাভাবে ট্র্যাক করা যায়।\n" +
                "• \"অ্যাকশন / অফার\" ট্যাবে মাস শেষে বা অফার শেষে কত পিস অ্যাসিভ হলো, কী বাকি রইল এবং বোনাস ও খরচ বাদে নিট লাভ কত হলো তা দেখা যায়।"
        )
    )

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
                        text = "ব্যবহার নির্দেশিকা",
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
            items(sections, key = { it.title }) { sec ->
                FirozaCard {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(sec.soft),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = sec.icon,
                                    contentDescription = null,
                                    tint = sec.color,
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = sec.title,
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp,
                                color = AppColors.TextPrimary
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = sec.body,
                            fontSize = 13.5.sp,
                            color = AppColors.TextSecondary,
                            lineHeight = 20.sp
                        )
                    }
                }
            }
        }
    }
}
