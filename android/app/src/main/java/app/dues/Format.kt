package app.dues

import app.dues.core.CycleUnit
import java.math.BigDecimal
import java.text.NumberFormat
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Currency
import java.util.Locale

fun money(amount: Long, currency: String, locale: Locale): String =
    NumberFormat.getCurrencyInstance(locale).apply {
        this.currency = Currency.getInstance(currency)
    }.format(BigDecimal.valueOf(amount, 2))

fun date(day: LocalDate, locale: Locale): String =
    DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(locale).format(day)

fun cycleName(t: Strings, unit: CycleUnit, every: Int): String {
    val (one, many) = when (unit) {
        CycleUnit.week -> "weekly" to "everyWeeks"
        CycleUnit.month -> "monthly" to "everyMonths"
        CycleUnit.year -> "yearly" to "everyYears"
    }
    return if (every == 1) t(one) else t(many, "n" to every)
}
