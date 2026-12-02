package com.example.core.constants

import androidx.compose.ui.graphics.Color

enum class PartnerVerification {
    verified,
    notFound,
    notEmi,
    general;

    val labelBn: String
        get() = when (this) {
            verified -> "যাচাই করা পার্টনার"
            notFound -> "EMI কোম্পানি হিসেবে পাওয়া যায়নি"
            notEmi -> "মোবাইল EMI সেবা নয়"
            general -> "সাধারণ / নিজস্ব ব্যবস্থা"
        }
}

data class FinancePartnerInfo(
    val id: String,
    val name: String,
    val nameBn: String,
    val brandIds: List<String>,
    val downPaymentNote: String,
    val tenureNote: String,
    val settlementNote: String,
    val feeNote: String,
    val sourceUrl: String,
    val verification: PartnerVerification,
    val color: Color
) {
    fun covers(brandId: String): Boolean = brandIds.contains(brandId)
}

const val kSettlementUnknown: String =
    "প্রকাশিত সময় পাওয়া যায়নি — চুক্তিতে লিখিতভাবে কত দিনে " +
        "ব্যাংকে টাকা আসবে তা জেনে নিন, তারপর সম্ভাব্য তারিখ বসান।"

val kFinancePartners: List<FinancePartnerInfo> = listOf(
    FinancePartnerInfo(
        id = "halal_flex",
        name = "Halal Flex",
        nameBn = "হালাল ফ্লেক্স",
        brandIds = listOf("xiaomi"),
        downPaymentNote = "সাধারণত ২০% ডাউন পেমেন্ট",
        tenureNote = "সাধারণত ৪–৬ মাস (কিছু অফারে ৬/৮ মাস)",
        settlementNote = kSettlementUnknown,
        feeNote = "প্রকাশিত ফি-এর তালিকা পাওয়া যায়নি। সুদমুক্ত বলে " +
            "প্রচার করা হয়, তবে শরিয়াহ বোর্ড/সনদ পাওয়া যায়নি।",
        sourceUrl = "https://digibanglatech.news/176406",
        verification = PartnerVerification.verified,
        color = Color(0xFFFF6900)
    ),
    FinancePartnerInfo(
        id = "palmpay",
        name = "PalmPay",
        nameBn = "পামপে",
        brandIds = listOf("tecno", "itel", "infinix"),
        downPaymentNote = "সাধারণত ১৫% (Grameenphone অফারে সর্বনিম্ন ৫%)",
        tenureNote = "সর্বোচ্চ ৯ মাস (৪ / ৬ / ৯ মাস)",
        settlementNote = kSettlementUnknown,
        feeNote = "কিস্তির দাম নগদ দামের চেয়ে বেশি হতে পারে — " +
            "টেকনিক্যাল সার্ভিস ফি ও Chetona-র ফি যোগ হয়। " +
            "বাংলাদেশ ব্যাংকের পাইলট নথিতে বকেয়ার ওপর মাসে ২% " +
            "হারের কথা আছে; \"০%\" শুধু নির্দিষ্ট ক্যাম্পেইনে।",
        sourceUrl = "https://banglalink.net/prepaid/others/4g-smartphone-on-instalment",
        verification = PartnerVerification.verified,
        color = Color(0xFF1B4F9C)
    ),
    FinancePartnerInfo(
        id = "toppay",
        name = "TOPPAY",
        nameBn = "টপপে",
        brandIds = listOf("oppo"),
        downPaymentNote = "প্রকাশিত হার পাওয়া যায়নি",
        tenureNote = "প্রকাশিত মেয়াদ পাওয়া যায়নি — নিজের সাইটে " +
            "কিস্তির ক্যালকুলেটর আছে, অনুমোদন প্রায় ৩০ মিনিটে",
        settlementNote = kSettlementUnknown,
        feeNote = "সার্ভিস/প্রসেসিং ফি যোগ হতে পারে — প্রকাশিত তালিকা পাওয়া যায়নি।",
        sourceUrl = "https://www.toppaybd.com/",
        verification = PartnerVerification.verified,
        color = Color(0xFF0A7A42)
    ),
    FinancePartnerInfo(
        id = "momo_emi",
        name = "MoMo EMI",
        nameBn = "মোমো EMI",
        brandIds = listOf("vivo"),
        downPaymentNote = "সাধারণত ২০% (কিছু মডেলে ২০–৫০%)",
        tenureNote = "সাধারণত ৩–৬ মাস",
        settlementNote = kSettlementUnknown,
        feeNote = "Vivo-র নিজের তথ্য অনুযায়ী ০% সুদ সাধারণত দেওয়া হয় না — আসল হার চুক্তিতে যাচাই করুন।",
        sourceUrl = "https://www.dailytechpublic.com/vivo-y400-now-available-on-easy-momo-emi-with-no-credit-card-hassle/",
        verification = PartnerVerification.verified,
        color = Color(0xFF415FFF)
    ),
    FinancePartnerInfo(
        id = "sahaj_mobile",
        name = "SahajMobile",
        nameBn = "সহজ মোবাইল",
        brandIds = listOf("samsung", "xiaomi", "vivo", "infinix"),
        downPaymentNote = "প্রকাশিত শতকরা হার পাওয়া যায়নি",
        tenureNote = "৩ / ৬ / ৯ মাস (শরিয়াহভিত্তিক মুরাবাহা বলে প্রচারিত)",
        settlementNote = kSettlementUnknown,
        feeNote = "বাংলাদেশ ব্যাংকের অনুমতি ৬ মাসের পাইলটের জন্য (৯ আগস্ট ২০২৬) — স্থায়ী লাইসেন্স নয়।",
        sourceUrl = "https://www.sahajmobile.org/",
        verification = PartnerVerification.verified,
        color = Color(0xFF7C3AED)
    ),
    FinancePartnerInfo(
        id = "bank_card_emi",
        name = "Bank Card EMI",
        nameBn = "ব্যাংক কার্ড EMI",
        brandIds = listOf("vivo", "oppo", "honor", "tecno", "itel", "infinix", "samsung", "xiaomi"),
        downPaymentNote = "ক্রেতার ক্রেডিট কার্ডের সীমা অনুযায়ী",
        tenureNote = "ব্যাংক অনুযায়ী ৩–৩৬ মাস",
        settlementNote = "কার্ড EMI-তে ব্যাংক দোকানকে পরিশোধ করে — " +
            "কত দিনে ও কত কাটা হবে, তা অ্যাকোয়ারিং ব্যাংকের " +
            "চুক্তি অনুযায়ী। নিজের ব্যাংকে নিশ্চিত হয়ে তারিখ বসান।",
        feeNote = "শুধু ক্রেডিট কার্ডধারীদের জন্য (দেশে প্রায় ৫%)। " +
            "Samsung ও Honor-এর জন্য এটাই প্রধান যাচাই করা পথ।",
        sourceUrl = "https://www.islamibankbd.com/offer/ezzybuy-emi/mobile",
        verification = PartnerVerification.general,
        color = Color(0xFF1428A0)
    ),
    FinancePartnerInfo(
        id = "own_kisti",
        name = "Own Shop Kisti",
        nameBn = "নিজস্ব কিস্তি (পার্টনার ছাড়া)",
        brandIds = listOf("vivo", "oppo", "honor", "tecno", "itel", "infinix", "samsung", "xiaomi"),
        downPaymentNote = "দোকান নিজে ঠিক করে",
        tenureNote = "দোকান নিজে ঠিক করে",
        settlementNote = "পার্টনার নেই — ক্রেতা সরাসরি দোকানকে কিস্তি " +
            "দেয়, তাই পুরো ঝুঁকি দোকানের। এই রেকর্ডে \"পার্টনারের " +
            "পাওনা\" মানে ক্রেতার কাছে দোকানের বাকি পাওনা।",
        feeNote = "কোনো পার্টনার ফি নেই, তবে খেলাপির ঝুঁকি পুরোপুরি দোকানের।",
        sourceUrl = "",
        verification = PartnerVerification.general,
        color = Color(0xFF0F766E)
    ),
    FinancePartnerInfo(
        id = "ulala",
        name = "Ulala",
        nameBn = "উলালা",
        brandIds = emptyList(),
        downPaymentNote = "তথ্য পাওয়া যায়নি",
        tenureNote = "তথ্য পাওয়া যায়নি",
        settlementNote = "তথ্য পাওয়া যায়নি",
        feeNote = "সতর্কতা: \"Ulala\" নামে কোনো মোবাইল EMI কোম্পানি " +
            "খুঁজে পাওয়া যায়নি — এই নামে পাওয়া যায় শুধু একটি " +
            "গেম (Ulala: Idle Adventure)। নামটি যিনি দিয়েছেন, তাঁর " +
            "কাছ থেকে বানান / লিংক / ফোন নম্বর নিয়ে যাচাই করুন। " +
            "স্থানীয়ভাবে সত্যিই চুক্তি থাকলে নিচের \"অন্যান্য\" ঘরে " +
            "আসল নাম লিখে রেকর্ড রাখুন।",
        sourceUrl = "https://arorashop.com/direct-topup/details/ulala-idle-adventure-pearls",
        verification = PartnerVerification.notFound,
        color = Color(0xFFB45309)
    ),
    FinancePartnerInfo(
        id = "money_express",
        name = "Money Express",
        nameBn = "মানি এক্সপ্রেস",
        brandIds = emptyList(),
        downPaymentNote = "প্রযোজ্য নয়",
        tenureNote = "প্রযোজ্য নয়",
        settlementNote = "প্রযোজ্য নয়",
        feeNote = "সতর্কতা: Money Express হলো UnionPay-এর বিদেশ থেকে " +
            "টাকা পাঠানোর (রেমিট্যান্স) সেবা — মোবাইল কিস্তির " +
            "কোম্পানি নয়। এই নামে কেউ EMI অফার দিলে ট্রেড " +
            "লাইসেন্স ও পরিচয় যাচাই না করে চুক্তি করবেন না।",
        sourceUrl = "https://www.unionpayintl.com/en/",
        verification = PartnerVerification.notEmi,
        color = Color(0xFFB45309)
    ),
    FinancePartnerInfo(
        id = "other",
        name = "Other",
        nameBn = "অন্যান্য / কাস্টম পার্টনার",
        brandIds = listOf("vivo", "oppo", "honor", "tecno", "itel", "infinix", "samsung", "xiaomi"),
        downPaymentNote = "নিজের চুক্তি অনুযায়ী",
        tenureNote = "নিজের চুক্তি অনুযায়ী",
        settlementNote = kSettlementUnknown,
        feeNote = "তালিকায় নেই এমন পার্টনারের আসল নাম লিখে রেকর্ড রাখুন।",
        sourceUrl = "",
        verification = PartnerVerification.general,
        color = Color(0xFF475569)
    )
)

fun partnerById(id: String): FinancePartnerInfo =
    kFinancePartners.firstOrNull { it.id == id } ?: kFinancePartners.last()

fun partnersForBrand(brandId: String): List<FinancePartnerInfo> {
    val specific = kFinancePartners.filter {
        it.verification == PartnerVerification.verified && it.covers(brandId)
    }
    val general = kFinancePartners.filter {
        it.verification == PartnerVerification.general && it.covers(brandId)
    }
    val unverified = kFinancePartners.filter {
        it.verification == PartnerVerification.notFound || it.verification == PartnerVerification.notEmi
    }
    return specific + general + unverified
}

fun partnerNameFor(partnerId: String, customPartnerName: String): String {
    if (partnerId == "other" && customPartnerName.trim().isNotEmpty()) {
        return customPartnerName.trim()
    }
    return partnerById(partnerId).name
}
