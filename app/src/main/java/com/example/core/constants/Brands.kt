package com.example.core.constants

import androidx.annotation.DrawableRes
import androidx.compose.ui.graphics.Color
import com.example.R

data class BrandInfo(
    val id: String,
    val name: String,
    val nameBn: String,
    val color: Color,
    val tagline: String,
    @param:DrawableRes val logoRes: Int
)

val kBrands: List<BrandInfo> = listOf(
    BrandInfo(
        id = "vivo",
        name = "Vivo",
        nameBn = "ভিভো",
        color = Color(0xFF415FFF),
        tagline = "Camera & Music",
        logoRes = R.drawable.ic_brand_vivo
    ),
    BrandInfo(
        id = "oppo",
        name = "Oppo",
        nameBn = "অপো",
        color = Color(0xFF0A7A42),
        tagline = "Camera Phone",
        logoRes = R.drawable.ic_brand_oppo
    ),
    BrandInfo(
        id = "honor",
        name = "Honor",
        nameBn = "অনার",
        color = Color(0xFF00A8E0),
        tagline = "For the Brave",
        logoRes = R.drawable.ic_brand_honor
    ),
    BrandInfo(
        id = "tecno",
        name = "Tecno",
        nameBn = "টেকনো",
        color = Color(0xFF1B4F9C),
        tagline = "Stop At Nothing",
        logoRes = R.drawable.ic_brand_tecno
    ),
    BrandInfo(
        id = "itel",
        name = "Itel",
        nameBn = "আইটেল",
        color = Color(0xFFE60012),
        tagline = "Enjoy Better Life",
        logoRes = R.drawable.ic_brand_itel
    ),
    BrandInfo(
        id = "infinix",
        name = "Infinix",
        nameBn = "ইনফিনিক্স",
        color = Color(0xFF6CBE45),
        tagline = "The Future Is Now",
        logoRes = R.drawable.ic_brand_infinix
    ),
    BrandInfo(
        id = "samsung",
        name = "Samsung",
        nameBn = "স্যামসাং",
        color = Color(0xFF1428A0),
        tagline = "Galaxy",
        logoRes = R.drawable.ic_brand_samsung
    ),
    BrandInfo(
        id = "xiaomi",
        name = "Xiaomi / Mi",
        nameBn = "শাওমি / মি",
        color = Color(0xFFFF6900),
        tagline = "Just For Fans",
        logoRes = R.drawable.ic_brand_xiaomi
    )
)

fun brandById(id: String): BrandInfo =
    kBrands.firstOrNull { it.id == id } ?: kBrands.first()
