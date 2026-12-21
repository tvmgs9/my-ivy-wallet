package com.ivy.wallet.ui.components

import com.ivy.wallet.ui.PeriodFilter
import com.ivy.wallet.ui.i18n.AppLanguage
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.TemporalAdjusters

fun formatMoney(amount: Double, currencyCode: String, language: AppLanguage = AppLanguage.AR): String {
    return String.format(language.locale, "%,.2f %s", amount, currencyCode)
}

fun formatNumber(amount: Double, language: AppLanguage = AppLanguage.AR): String {
    return String.format(language.locale, "%,.2f", amount)
}

fun formatPercent(pct: Float): String {
    return "${pct.toInt().coerceIn(0, 100)}%"
}

fun formatPeriodLabel(filter: PeriodFilter, anchor: LocalDate, language: AppLanguage): String {
    val locale = language.locale
    return when (filter) {
        PeriodFilter.DAY -> anchor.format(DateTimeFormatter.ofPattern("d MMMM yyyy", locale))
        PeriodFilter.WEEK -> {
            val start = anchor.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
            val end = start.plusDays(6)
            val fmt = DateTimeFormatter.ofPattern("d MMM", locale)
            "${start.format(fmt)} – ${end.format(fmt)}"
        }
        PeriodFilter.MONTH -> anchor.format(DateTimeFormatter.ofPattern("MMMM yyyy", locale))
        PeriodFilter.YEAR -> anchor.format(DateTimeFormatter.ofPattern("yyyy", locale))
    }
}

fun formatTxDate(instant: Instant, language: AppLanguage): String {
    return instant.atZone(ZoneId.systemDefault())
        .format(DateTimeFormatter.ofPattern("EEE, d MMM", language.locale))
}

fun formatFullDate(instant: Instant, language: AppLanguage): String {
    return instant.atZone(ZoneId.systemDefault())
        .format(DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy", language.locale))
}
