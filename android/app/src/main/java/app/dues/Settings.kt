package app.dues

import android.content.Context
import app.dues.core.Limits
import java.util.Currency
import java.util.Locale

enum class ThemeChoice { system, light, dark }

data class Settings(
    val language: String,
    val currency: String,
    val theme: ThemeChoice = ThemeChoice.system,
    val reminders: Boolean = true,
    val daysBefore: Int = 1,
    val hour: Int = 10,
    val onboarded: Boolean = false,
) {
    /** The chosen language with the device's regional formats. */
    val locale: Locale
        get() = Locale.forLanguageTag("$language-${Locale.getDefault().country.ifEmpty { "US" }}")

    fun save(context: Context) {
        preferences(context).edit()
            .putString("language", language)
            .putString("currency", currency)
            .putString("theme", theme.name)
            .putBoolean("reminders", reminders)
            .putInt("daysBefore", daysBefore)
            .putInt("hour", hour)
            .putBoolean("onboarded", onboarded)
            .apply()
    }

    companion object {
        fun preferences(context: Context) = context.getSharedPreferences("settings", Context.MODE_PRIVATE)

        fun load(context: Context): Settings {
            val saved = preferences(context)
            val deviceCurrency = runCatching { Currency.getInstance(Locale.getDefault()).currencyCode }.getOrNull()
            return Settings(
                language = saved.getString("language", null) ?: Strings.deviceLanguage,
                currency = saved.getString("currency", null)
                    ?: deviceCurrency?.takeIf { it in Limits.currencies } ?: "EUR",
                theme = ThemeChoice.entries.firstOrNull { it.name == saved.getString("theme", null) }
                    ?: ThemeChoice.system,
                reminders = saved.getBoolean("reminders", true),
                daysBefore = saved.getInt("daysBefore", 1),
                hour = saved.getInt("hour", 10),
                onboarded = saved.getBoolean("onboarded", false),
            )
        }
    }
}
