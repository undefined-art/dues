package app.dues

import android.content.Context
import org.json.JSONObject
import java.util.Locale

/** Lookup into `shared/assets/strings.json`, so the language can change without a restart. */
class Strings(context: Context, private val language: String) {
    private val table = load(context)

    operator fun invoke(key: String, vararg arguments: Pair<String, Any>): String =
        arguments.fold(table.optJSONObject(key)?.optString(language) ?: key) { text, (name, value) ->
            text.replace("{$name}", value.toString())
        }

    companion object {
        val languages = listOf("en" to "English", "ru" to "Русский", "pl" to "Polski", "de" to "Deutsch")

        val deviceLanguage: String
            get() = Locale.getDefault().language.takeIf { code -> languages.any { it.first == code } } ?: "en"

        private var cache: JSONObject? = null

        private fun load(context: Context): JSONObject = cache
            ?: JSONObject(context.assets.open("strings.json").use { it.readBytes().decodeToString() }).also { cache = it }
    }
}
