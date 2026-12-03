package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.data.model.AppThemeMode

private val LightColorScheme = lightColorScheme(
    primary = Color(0xFF0F766E),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE6F4F1),
    onPrimaryContainer = Color(0xFF115E59),
    secondary = Color(0xFF10B981),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE7F6EC),
    onSecondaryContainer = Color(0xFF15803D),
    background = Color(0xFFF7F8FA),
    onBackground = Color(0xFF14202B),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF14202B),
    surfaceVariant = Color(0xFFF7F8FA),
    onSurfaceVariant = Color(0xFF66727E),
    outline = Color(0xFFE5E8EC),
    error = Color(0xFFB91C1C),
    onError = Color.White,
    errorContainer = Color(0xFFFBEAEA),
    onErrorContainer = Color(0xFFB91C1C)
)

private val DarkColorScheme = darkColorScheme(
    primary = Color(0xFF2DD4BF),
    onPrimary = Color(0xFF052E2B),
    primaryContainer = Color(0xFF123632),
    onPrimaryContainer = Color(0xFF5EEAD4),
    secondary = Color(0xFF34D399),
    onSecondary = Color(0xFF042F1E),
    secondaryContainer = Color(0xFF123522),
    onSecondaryContainer = Color(0xFF4ADE80),
    background = Color(0xFF0D1418),
    onBackground = Color(0xFFF1F5F9),
    surface = Color(0xFF162026),
    onSurface = Color(0xFFF1F5F9),
    surfaceVariant = Color(0xFF1E2B33),
    onSurfaceVariant = Color(0xFF9FB0BE),
    outline = Color(0xFF28353E),
    error = Color(0xFFF87171),
    onError = Color(0xFF450A0A),
    errorContainer = Color(0xFF3B1818),
    onErrorContainer = Color(0xFFF87171)
)

val AppShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp)
)

@Composable
fun FirozaTheme(
    themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    content: @Composable () -> Unit
) {
    val isDark = when (themeMode) {
        AppThemeMode.SYSTEM -> isSystemInDarkTheme()
        AppThemeMode.LIGHT -> false
        AppThemeMode.DARK -> true
    }
    AppColors.isDarkState = isDark
    MaterialTheme(
        colorScheme = if (isDark) DarkColorScheme else LightColorScheme,
        typography = AppTypography,
        shapes = AppShapes,
        content = content
    )
}
