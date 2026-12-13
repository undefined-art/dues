package app.dues.core

import java.time.LocalDate

enum class CycleUnit { week, month, year }

enum class Category { video, music, cloud, game, fitness, news, phone, home, tools, learn, shop, other }

data class Subscription(
    val id: String,
    val name: String,
    /** Price in hundredths of the currency unit. */
    val amount: Long,
    val currency: String,
    val every: Int = 1,
    val unit: CycleUnit = CycleUnit.month,
    /** Any past or future payment date; the schedule repeats from it. */
    val date: LocalDate,
    val paused: Boolean = false,
    val category: Category = Category.other,
) {
    val isValid: Boolean
        get() = id.length in 1..64 &&
            name.isNotBlank() && name.codePointCount(0, name.length) <= Limits.NAME_LENGTH &&
            amount in Limits.amount &&
            currency in Limits.currencies &&
            every in Limits.every &&
            date.year in Limits.years
}

object Limits {
    /** Only currencies with two decimal places, so `amount` needs no per-currency scale. */
    val currencies = listOf(
        "EUR", "USD", "RUB", "PLN", "GBP", "CHF", "UAH", "BYN", "KZT", "CZK", "SEK", "NOK", "DKK", "TRY",
    )
    val amount = 1L..99_999_999_999L
    val every = 1..120
    val years = 1970..2100
    const val NAME_LENGTH = 60
    const val SUBSCRIPTIONS = 1000
    const val BACKUP_BYTES = 1_000_000
}
