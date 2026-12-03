package com.example.ui.theme

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color

object AppColors {
    internal var isDarkState by mutableStateOf(false)

    val Primary: Color
        get() = if (isDarkState) Color(0xFF2DD4BF) else Color(0xFF0F766E)

    val PrimaryDark: Color
        get() = if (isDarkState) Color(0xFF5EEAD4) else Color(0xFF115E59)

    val PrimarySoft: Color
        get() = if (isDarkState) Color(0xFF123632) else Color(0xFFE6F4F1)

    val Accent: Color
        get() = if (isDarkState) Color(0xFF34D399) else Color(0xFF10B981)

    val Background: Color
        get() = if (isDarkState) Color(0xFF0D1418) else Color(0xFFF7F8FA)

    val Surface: Color
        get() = if (isDarkState) Color(0xFF162026) else Color(0xFFFFFFFF)

    val Border: Color
        get() = if (isDarkState) Color(0xFF28353E) else Color(0xFFE5E8EC)

    val TextPrimary: Color
        get() = if (isDarkState) Color(0xFFF1F5F9) else Color(0xFF14202B)

    val TextSecondary: Color
        get() = if (isDarkState) Color(0xFF9FB0BE) else Color(0xFF66727E)

    val Success: Color
        get() = if (isDarkState) Color(0xFF4ADE80) else Color(0xFF15803D)

    val SuccessSoft: Color
        get() = if (isDarkState) Color(0xFF123522) else Color(0xFFE7F6EC)

    val Warning: Color
        get() = if (isDarkState) Color(0xFFFBBF24) else Color(0xFFB45309)

    val WarningSoft: Color
        get() = if (isDarkState) Color(0xFF382810) else Color(0xFFFDF1E0)

    val Danger: Color
        get() = if (isDarkState) Color(0xFFF87171) else Color(0xFFB91C1C)

    val DangerSoft: Color
        get() = if (isDarkState) Color(0xFF3B1818) else Color(0xFFFBEAEA)

    val Info: Color
        get() = if (isDarkState) Color(0xFF60A5FA) else Color(0xFF1D4ED8)

    val InfoSoft: Color
        get() = if (isDarkState) Color(0xFF172744) else Color(0xFFE8EEFD)

    val AmberBg: Color
        get() = if (isDarkState) Color(0xFF33260F) else Color(0xFFFFFBEB)

    val AmberBorder: Color
        get() = if (isDarkState) Color(0xFFB45309) else Color(0xFFFCD34D)
}
