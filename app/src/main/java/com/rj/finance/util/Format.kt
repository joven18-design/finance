package com.rj.finance.util

import java.text.NumberFormat
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Currency
import java.util.Locale

// The app uses Philippine Pesos regardless of the device locale.
private val phLocale: Locale = Locale.Builder().setLanguage("en").setRegion("PH").build()
private val currencyFormat: NumberFormat = NumberFormat.getCurrencyInstance(phLocale).apply {
    currency = Currency.getInstance("PHP")
}

/** Formats integer cents as a peso string, e.g. 1250 -> "₱12.50". */
fun formatMoney(cents: Long): String = currencyFormat.format(cents / 100.0)

/** The peso symbol, used as a prefix on the amount input. */
fun currencySymbol(): String = "₱"

fun localDateOf(epochMillis: Long): LocalDate =
    Instant.ofEpochMilli(epochMillis).atZone(ZoneId.systemDefault()).toLocalDate()

private val dayHeaderFormat: DateTimeFormatter =
    DateTimeFormatter.ofPattern("EEE, d MMM", Locale.getDefault())

/** A friendly day label: "Today", "Yesterday", or "Wed, 3 Jun". */
fun dayLabel(date: LocalDate, today: LocalDate): String = when (date) {
    today -> "Today"
    today.minusDays(1) -> "Yesterday"
    else -> date.format(dayHeaderFormat)
}

fun yearMonthOf(epochMillis: Long): YearMonth =
    localDateOf(epochMillis).let { YearMonth.of(it.year, it.month) }

private val monthOnlyFormat: DateTimeFormatter =
    DateTimeFormatter.ofPattern("MMMM", Locale.getDefault())
private val monthYearFormat: DateTimeFormatter =
    DateTimeFormatter.ofPattern("MMMM yyyy", Locale.getDefault())

/** "June" for the current year, otherwise "June 2025". */
fun monthLabel(month: YearMonth, currentYear: Int): String =
    if (month.year == currentYear) month.format(monthOnlyFormat)
    else month.format(monthYearFormat)

private val fullDateFormat: DateTimeFormatter =
    DateTimeFormatter.ofPattern("EEE, d MMM yyyy", Locale.getDefault())

/** A full, readable date for the advanced editor, e.g. "Tue, 3 Jun 2026". */
fun fullDate(date: LocalDate): String = date.format(fullDateFormat)

// Material 3's DatePicker works in UTC-midnight millis; these convert to/from a LocalDate.
fun localDateToUtcMillis(date: LocalDate): Long =
    date.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()

fun utcMillisToLocalDate(millis: Long): LocalDate =
    Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate()

/** Replaces the calendar date of [epochMillis] with [date], keeping its time-of-day. */
fun withDate(epochMillis: Long, date: LocalDate): Long {
    val zone = ZoneId.systemDefault()
    val time = Instant.ofEpochMilli(epochMillis).atZone(zone).toLocalTime()
    return date.atTime(time).atZone(zone).toInstant().toEpochMilli()
}
