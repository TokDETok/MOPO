package com.sentatsentut.mopo.domain.util

import com.sentatsentut.mopo.domain.model.AppLanguage
import com.sentatsentut.mopo.domain.model.ExpensePeriod
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.TemporalAdjusters
import java.util.Locale
import kotlin.math.abs

object Formatters {

    private val LOCALE_ID: Locale = Locale.forLanguageTag("id-ID")

    fun formatRupiah(amountIdr: Long, language: AppLanguage): String {
        val sep = if (language == AppLanguage.INDONESIAN) '.' else ','
        val digits = abs(amountIdr).toString()
        val sb = StringBuilder()
        val len = digits.length
        for (i in 0 until len) {
            sb.append(digits[i])
            val remaining = len - 1 - i
            if (remaining > 0 && remaining % 3 == 0) {
                sb.append(sep)
            }
        }
        val sign = if (amountIdr < 0L) "-" else ""
        return "${sign}Rp $sb"
    }

    fun formatRupiahShort(amountIdr: Long, language: AppLanguage): String {
        return when {
            amountIdr >= 1_000_000L -> {
                val jt = amountIdr / 1_000_000.0
                val text = if (amountIdr % 1_000_000L == 0L) {
                    "${amountIdr / 1_000_000L}"
                } else {
                    String.format(Locale.US, "%.1f", jt).let {
                        if (language == AppLanguage.INDONESIAN) it.replace('.', ',') else it
                    }
                }
                if (language == AppLanguage.INDONESIAN) "Rp ${text}jt" else "Rp ${text}M"
            }
            amountIdr >= 1_000L -> {
                val rb = amountIdr / 1_000L
                if (language == AppLanguage.INDONESIAN) "Rp ${rb}rb" else "Rp ${rb}k"
            }
            else -> formatRupiah(amountIdr, language)
        }
    }

    fun formatDistanceKm(distanceKm: Double, language: AppLanguage): String {
        val rounded = String.format(Locale.US, "%.1f", distanceKm.coerceAtLeast(0.1))
        val formatted = if (language == AppLanguage.INDONESIAN) rounded.replace('.', ',') else rounded
        return "$formatted km"
    }

    fun formatDurationMmSs(seconds: Int): String {
        val safe = seconds.coerceAtLeast(0)
        val m = safe / 60
        val s = safe % 60
        return String.format(Locale.US, "%02d:%02d", m, s)
    }

    fun startOfTodayMillis(zoneId: ZoneId = ZoneId.systemDefault()): Long {
        return LocalDate.now(zoneId).atStartOfDay(zoneId).toInstant().toEpochMilli()
    }

    fun endOfTodayMillis(zoneId: ZoneId = ZoneId.systemDefault()): Long {
        return LocalDate.now(zoneId).plusDays(1).atStartOfDay(zoneId).toInstant().toEpochMilli() - 1L
    }

    fun periodRangeMillis(
        period: ExpensePeriod,
        anchorDate: LocalDate,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): Pair<Long, Long> {
        val (startDate, endExclusive) = when (period) {
            ExpensePeriod.DAILY -> anchorDate to anchorDate.plusDays(1)
            ExpensePeriod.WEEKLY -> {
                val monday = anchorDate.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
                monday to monday.plusDays(7)
            }
            ExpensePeriod.MONTHLY -> {
                val first = anchorDate.withDayOfMonth(1)
                first to first.plusMonths(1)
            }
        }
        val start = startDate.atStartOfDay(zoneId).toInstant().toEpochMilli()
        val end = endExclusive.atStartOfDay(zoneId).toInstant().toEpochMilli() - 1L
        return start to end
    }

    fun formatPeriodLabel(
        period: ExpensePeriod,
        anchorDate: LocalDate,
        language: AppLanguage
    ): String {
        val locale = if (language == AppLanguage.INDONESIAN) LOCALE_ID else Locale.ENGLISH
        return when (period) {
            ExpensePeriod.DAILY -> {
                val today = LocalDate.now()
                val base = anchorDate.format(DateTimeFormatter.ofPattern("EEE, d MMM yyyy", locale))
                if (anchorDate == today) {
                    if (language == AppLanguage.INDONESIAN) "Hari ini • $base" else "Today • $base"
                } else {
                    base
                }
            }
            ExpensePeriod.WEEKLY -> {
                val monday = anchorDate.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
                val sunday = monday.plusDays(6)
                val fmt = DateTimeFormatter.ofPattern("d MMM", locale)
                "${monday.format(fmt)} – ${sunday.format(fmt)} ${sunday.year}"
            }
            ExpensePeriod.MONTHLY -> {
                anchorDate.format(DateTimeFormatter.ofPattern("MMMM yyyy", locale))
            }
        }
    }

    fun formatDateTimeShort(epochMillis: Long, language: AppLanguage): String {
        val zone = ZoneId.systemDefault()
        val dt = LocalDateTime.ofInstant(Instant.ofEpochMilli(epochMillis), zone)
        val today = LocalDate.now(zone)
        val locale = if (language == AppLanguage.INDONESIAN) LOCALE_ID else Locale.ENGLISH
        val timeText = dt.format(DateTimeFormatter.ofPattern("HH:mm", locale))
        return when (dt.toLocalDate()) {
            today -> if (language == AppLanguage.INDONESIAN) "Hari ini • $timeText" else "Today • $timeText"
            today.minusDays(1) -> if (language == AppLanguage.INDONESIAN) "Kemarin • $timeText" else "Yesterday • $timeText"
            else -> "${dt.format(DateTimeFormatter.ofPattern("d MMM", locale))} • $timeText"
        }
    }

    fun formatDateOnly(epochMillis: Long, language: AppLanguage): String {
        val zone = ZoneId.systemDefault()
        val dt = LocalDateTime.ofInstant(Instant.ofEpochMilli(epochMillis), zone)
        val locale = if (language == AppLanguage.INDONESIAN) LOCALE_ID else Locale.ENGLISH
        return dt.format(DateTimeFormatter.ofPattern("dd MMM yyyy", locale))
    }

    fun formatTimeOnly(epochMillis: Long): String {
        val zone = ZoneId.systemDefault()
        val dt = LocalDateTime.ofInstant(Instant.ofEpochMilli(epochMillis), zone)
        return dt.format(DateTimeFormatter.ofPattern("HH:mm", Locale.US))
    }
}
