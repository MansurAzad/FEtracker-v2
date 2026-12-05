package com.example.widget

import android.appwidget.AppWidgetManager
import android.content.Context
import android.widget.RemoteViews
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.ColorFilter
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.action.Action
import androidx.glance.action.clickable
import androidx.glance.appwidget.LinearProgressIndicator
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.cornerRadius
import androidx.glance.background
import androidx.glance.color.ColorProvider as DayNightColorProvider
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.ColumnScope
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.example.R
import com.example.data.model.AppThemeMode

data class WidgetPalette(
    val background: ColorProvider,
    val surface: ColorProvider,
    val surfaceAlt: ColorProvider,
    val primary: ColorProvider,
    val primarySoft: ColorProvider,
    val onPrimary: ColorProvider,
    val success: ColorProvider,
    val successSoft: ColorProvider,
    val warning: ColorProvider,
    val warningSoft: ColorProvider,
    val danger: ColorProvider,
    val dangerSoft: ColorProvider,
    val info: ColorProvider,
    val infoSoft: ColorProvider,
    val textPrimary: ColorProvider,
    val textSecondary: ColorProvider
)

object WidgetUiKit {
    fun palette(themeMode: AppThemeMode): WidgetPalette {
        fun cp(day: Long, night: Long): ColorProvider = when (themeMode) {
            AppThemeMode.LIGHT -> ColorProvider(Color(day))
            AppThemeMode.DARK -> ColorProvider(Color(night))
            AppThemeMode.SYSTEM -> DayNightColorProvider(day = Color(day), night = Color(night))
        }
        return WidgetPalette(
            background = cp(0xFFF3F8F7, 0xFF0E1618),
            surface = cp(0xFFFFFFFF, 0xFF172226),
            surfaceAlt = cp(0xFFE7F2F0, 0xFF203036),
            primary = cp(0xFF0D9488, 0xFF2DD4BF),
            primarySoft = cp(0xFFD9F3EF, 0xFF163A38),
            onPrimary = cp(0xFFFFFFFF, 0xFF072320),
            success = cp(0xFF15803D, 0xFF4ADE80),
            successSoft = cp(0xFFDCFCE7, 0xFF133322),
            warning = cp(0xFFB45309, 0xFFFBBF24),
            warningSoft = cp(0xFFFEF3C7, 0xFF3A2C12),
            danger = cp(0xFFB91C1C, 0xFFF87171),
            dangerSoft = cp(0xFFFEE2E2, 0xFF3D191B),
            info = cp(0xFF1D4ED8, 0xFF60A5FA),
            infoSoft = cp(0xFFDBEAFE, 0xFF192B4A),
            textPrimary = cp(0xFF0F172A, 0xFFF1F5F9),
            textSecondary = cp(0xFF475569, 0xFF94A3B8)
        )
    }

    fun showFallbackRemoteView(context: Context, appWidgetId: Int, message: String) {
        val rv = RemoteViews(context.packageName, android.R.layout.simple_list_item_1).apply {
            setTextViewText(android.R.id.text1, message)
        }
        AppWidgetManager.getInstance(context).updateAppWidget(appWidgetId, rv)
    }
}

@Composable
fun WidgetShell(
    palette: WidgetPalette,
    modifier: GlanceModifier = GlanceModifier,
    onHeaderTap: Action? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val baseMod = modifier
        .fillMaxSize()
        .background(palette.background)
        .cornerRadius(18.dp)
        .padding(12.dp)
    Column(
        modifier = if (onHeaderTap != null) baseMod else baseMod,
        content = content
    )
}

@Composable
fun WidgetHeaderRow(
    title: String,
    subtitle: String? = null,
    badgeText: String? = null,
    badgeColor: ColorProvider? = null,
    badgeSoft: ColorProvider? = null,
    palette: WidgetPalette,
    onTitleClick: Action,
    showRefresh: Boolean = true
) {
    Row(
        modifier = GlanceModifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            modifier = GlanceModifier
                .defaultWeight()
                .clickable(onTitleClick)
        ) {
            Text(
                text = title,
                style = TextStyle(
                    color = palette.textPrimary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                ),
                maxLines = 1
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = TextStyle(
                        color = palette.textSecondary,
                        fontSize = 10.sp
                    ),
                    maxLines = 1
                )
            }
        }
        if (!badgeText.isNullOrBlank()) {
            Box(
                modifier = GlanceModifier
                    .background(badgeSoft ?: palette.primarySoft)
                    .cornerRadius(8.dp)
                    .padding(horizontal = 6.dp, vertical = 3.dp)
                    .clickable(onTitleClick),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = badgeText,
                    style = TextStyle(
                        color = badgeColor ?: palette.primary,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    maxLines = 1
                )
            }
            Spacer(modifier = GlanceModifier.width(4.dp))
        }
        if (showRefresh) {
            Box(
                modifier = GlanceModifier
                    .size(26.dp)
                    .background(palette.surface)
                    .cornerRadius(8.dp)
                    .clickable(actionRunCallback<RefreshAllWidgetsAction>()),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    provider = ImageProvider(R.drawable.ic_widget_refresh),
                    contentDescription = "রিফ্রেশ",
                    colorFilter = ColorFilter.tint(palette.primary),
                    modifier = GlanceModifier.size(15.dp)
                )
            }
        }
    }
}

@Composable
fun WidgetMetricTile(
    label: String,
    value: String,
    valueColor: ColorProvider,
    bgColor: ColorProvider,
    labelColor: ColorProvider,
    modifier: GlanceModifier = GlanceModifier,
    onClick: Action? = null
) {
    val tileMod = modifier
        .background(bgColor)
        .cornerRadius(12.dp)
        .padding(horizontal = 8.dp, vertical = 7.dp)
        .let { if (onClick != null) it.clickable(onClick) else it }
    Column(modifier = tileMod) {
        Text(
            text = label,
            style = TextStyle(color = labelColor, fontSize = 10.sp),
            maxLines = 1
        )
        Spacer(modifier = GlanceModifier.height(2.dp))
        Text(
            text = value,
            style = TextStyle(
                color = valueColor,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold
            ),
            maxLines = 1
        )
    }
}

@Composable
fun WidgetActionPill(
    label: String,
    bgColor: ColorProvider,
    textColor: ColorProvider,
    onClick: Action,
    modifier: GlanceModifier = GlanceModifier,
    verticalPadding: Dp = 7.dp
) {
    Box(
        modifier = modifier
            .background(bgColor)
            .cornerRadius(10.dp)
            .padding(horizontal = 6.dp, vertical = verticalPadding)
            .clickable(onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = TextStyle(
                color = textColor,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold
            ),
            maxLines = 1
        )
    }
}

@Composable
fun WidgetProgressBar(
    progress: Float,
    color: ColorProvider,
    trackColor: ColorProvider,
    height: Dp = 7.dp
) {
    LinearProgressIndicator(
        progress = progress.coerceIn(0f, 1f),
        modifier = GlanceModifier
            .fillMaxWidth()
            .height(height)
            .cornerRadius(height / 2),
        color = color,
        backgroundColor = trackColor
    )
}

@Composable
fun WidgetLockedCard(
    title: String,
    reason: String,
    palette: WidgetPalette,
    onOpenSettings: Action
) {
    Column(
        modifier = GlanceModifier
            .fillMaxWidth()
            .background(palette.surface)
            .cornerRadius(12.dp)
            .padding(10.dp)
            .clickable(onOpenSettings),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Image(
            provider = ImageProvider(R.drawable.ic_widget_lock),
            contentDescription = "সুরক্ষিত",
            colorFilter = ColorFilter.tint(palette.warning),
            modifier = GlanceModifier.size(22.dp)
        )
        Spacer(modifier = GlanceModifier.height(4.dp))
        Text(
            text = title,
            style = TextStyle(
                color = palette.textPrimary,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold
            ),
            maxLines = 1
        )
        Spacer(modifier = GlanceModifier.height(2.dp))
        Text(
            text = reason,
            style = TextStyle(
                color = palette.textSecondary,
                fontSize = 10.sp
            ),
            maxLines = 2
        )
    }
}
