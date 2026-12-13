package app.dues.core

import java.time.LocalDate
import java.time.temporal.ChronoUnit
import kotlin.math.roundToLong

data class Reminder(val day: LocalDate, val charge: LocalDate, val subscription: Subscription)

data class Total(val currency: String, val monthly: Long, val yearly: Long)

/** The first payment on or after [today]. */
fun Subscription.nextPayment(today: LocalDate): LocalDate {
    if (date >= today) return date
    // Always counted from the first date, so 31 Jan → 28 Feb → 31 Mar.
    fun payment(cycle: Long): LocalDate = when (unit) {
        CycleUnit.week -> date.plusWeeks(every * cycle)
        CycleUnit.month -> date.plusMonths(every * cycle)
        CycleUnit.year -> date.plusYears(every * cycle)
    }
    val passed = when (unit) {
        CycleUnit.week -> ChronoUnit.WEEKS.between(date, today)
        CycleUnit.month -> ChronoUnit.MONTHS.between(date, today)
        CycleUnit.year -> ChronoUnit.YEARS.between(date, today)
    }
    var cycle = passed / every
    while (payment(cycle) < today) cycle++
    return payment(cycle)
}

private val Subscription.monthlyAmount: Double
    get() = when (unit) {
        CycleUnit.week -> amount * 52.0 / 12 / every
        CycleUnit.month -> amount.toDouble() / every
        CycleUnit.year -> amount / (12.0 * every)
    }

/** Active spending per currency, largest first. Currencies are never converted. */
fun totals(subscriptions: List<Subscription>): List<Total> =
    subscriptions.filterNot { it.paused }
        .groupBy { it.currency }
        .map { (currency, list) ->
            val monthly = list.sumOf { it.monthlyAmount }
            Total(currency, monthly.roundToLong(), (monthly * 12).roundToLong())
        }
        .sortedWith(compareByDescending<Total> { it.monthly }.thenBy { it.currency })

/** [offset] is counted in days from today. */
data class Payment(val offset: Int, val subscription: Subscription)

/** Every payment due within the next [days], today included, soonest first. */
fun payments(subscriptions: List<Subscription>, today: LocalDate, days: Int): List<Payment> {
    val all = mutableListOf<Payment>()
    for (subscription in subscriptions.filterNot { it.paused }) {
        var charge = subscription.nextPayment(today)
        while (ChronoUnit.DAYS.between(today, charge) < days) {
            all += Payment(ChronoUnit.DAYS.between(today, charge).toInt(), subscription)
            charge = subscription.nextPayment(charge.plusDays(1))
        }
    }
    return all.sortedWith(compareBy<Payment> { it.offset }.thenBy { it.subscription.id })
}

/** [fraction] of the currency's monthly total, 0..1. */
data class Share(val category: Category, val fraction: Double)

/** How the monthly spending in one currency splits by category, largest first. */
fun shares(subscriptions: List<Subscription>, currency: String): List<Share> {
    val sums = subscriptions.filter { !it.paused && it.currency == currency }
        .groupBy { it.category }
        .mapValues { (_, list) -> list.sumOf { it.monthlyAmount } }
    val total = sums.values.sum()
    return sums.map { Share(it.key, it.value / total) }
        .sortedWith(compareByDescending<Share> { it.fraction }.thenBy { it.category.name })
}

/** Upcoming reminders that fire after [nowHour] of [today], soonest first. */
fun reminders(
    subscriptions: List<Subscription>, today: LocalDate, nowHour: Int, daysBefore: Int, hour: Int, limit: Int,
): List<Reminder> {
    val all = mutableListOf<Reminder>()
    for (subscription in subscriptions.filterNot { it.paused }) {
        var charge = subscription.nextPayment(today)
        var count = 0
        while (count < limit) {
            val day = charge.minusDays(daysBefore.toLong())
            if (day > today || (day == today && hour > nowHour)) {
                all += Reminder(day, charge, subscription)
                count++
            }
            charge = subscription.nextPayment(charge.plusDays(1))
        }
    }
    return all.sortedWith(compareBy<Reminder> { it.day }.thenBy { it.subscription.id }).take(limit)
}

private val amountPattern = Regex("[0-9]{1,9}([.,][0-9]{1,2})?")

/** Parses user input such as `12`, `12,5` or `1 299.99` into hundredths. */
fun parseAmount(text: String): Long? {
    val compact = text.filterNot { it.isWhitespace() || Character.isSpaceChar(it) }
    if (!amountPattern.matches(compact)) return null
    val parts = compact.split('.', ',')
    val fraction = parts.getOrElse(1) { "" }.padEnd(2, '0')
    return (parts[0].toLong() * 100 + fraction.toLong()).takeIf { it in Limits.amount }
}
