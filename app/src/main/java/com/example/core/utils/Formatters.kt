package com.example.core.utils

import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToLong

object Fmt {
    private val enUsSymbols = DecimalFormatSymbols(Locale.US)
    private val dateFormatter = DateTimeFormatter.ofPattern("dd MMM yyyy", Locale.US)
    private val dateTimeFormatter = DateTimeFormatter.ofPattern("dd MMM yyyy, hh:mm a", Locale.US)

    /**
     * Indian/Bangladeshi grouping (#,##,###) matching Dart's NumberFormat('#,##,###', 'en_IN').
     */
    private fun formatGrouped(value: Long): String {
        if (value < 0) return "-" + formatGrouped(-value)
        val s = value.toString()
        if (s.length <= 3) return s
        val last3 = s.takeLast(3)
        val rest = s.dropLast(3)
        val groupedRest = rest.reversed().chunked(2).joinToString(",").reversed()
        return "$groupedRest,$last3"
    }

    fun taka(v: Double): String = "৳ ${formatGrouped(v.roundToLong())}"

    fun qty(v: Int): String = formatGrouped(v.toLong())

    fun percent(v: Double): String = String.format(Locale.US, "%.1f%%", v)

    fun date(epochMillis: Long): String {
        val localDate = Instant.ofEpochMilli(epochMillis)
            .atZone(ZoneId.systemDefault())
            .toLocalDate()
        return localDate.format(dateFormatter)
    }

    fun dateTime(epochMillis: Long): String {
        val ldt = Instant.ofEpochMilli(epochMillis)
            .atZone(ZoneId.systemDefault())
            .toLocalDateTime()
        return ldt.format(dateTimeFormatter)
    }

    fun dateIso(epochMillis: Long): String {
        val ldt = Instant.ofEpochMilli(epochMillis)
            .atZone(ZoneId.systemDefault())
            .toLocalDateTime()
        return ldt.format(DateTimeFormatter.ISO_LOCAL_DATE_TIME)
    }

    fun dateShortIso(epochMillis: Long): String {
        val localDate = Instant.ofEpochMilli(epochMillis)
            .atZone(ZoneId.systemDefault())
            .toLocalDate()
        return localDate.format(DateTimeFormatter.ISO_LOCAL_DATE)
    }

    fun parseIsoToMillis(iso: String): Long {
        return runCatching {
            Instant.parse(iso).toEpochMilli()
        }.recoverCatching {
            LocalDateTime.parse(iso, DateTimeFormatter.ISO_LOCAL_DATE_TIME)
                .atZone(ZoneId.systemDefault())
                .toInstant()
                .toEpochMilli()
        }.recoverCatching {
            LocalDate.parse(iso.take(10), DateTimeFormatter.ISO_LOCAL_DATE)
                .atStartOfDay(ZoneId.systemDefault())
                .toInstant()
                .toEpochMilli()
        }.getOrDefault(System.currentTimeMillis())
    }

    fun daysLabel(days: Int): String = when {
        days == 0 -> "আজ"
        days > 0 -> "$days দিন পেরিয়ে গেছে"
        else -> "${-days} দিন বাকি"
    }

    fun formatSimpleNumber(v: Double): String {
        val df = DecimalFormat("#", enUsSymbols)
        return df.format(v)
    }
}
