package app.dues.core

import org.json.JSONArray
import org.json.JSONObject
import org.json.JSONTokener
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.time.LocalDate

/** The on-disk and export format, shared with the iOS app. */
object Backup {
    class Invalid(cause: Throwable? = null) : Exception(cause)

    fun encode(subscriptions: List<Subscription>): ByteArray {
        val list = JSONArray()
        for (s in subscriptions) {
            list.put(
                JSONObject()
                    .put("id", s.id).put("name", s.name).put("amount", s.amount).put("currency", s.currency)
                    .put("every", s.every).put("unit", s.unit.name).put("date", s.date.toString())
                    .put("paused", s.paused).put("category", s.category.name),
            )
        }
        return JSONObject().put("version", 1).put("subscriptions", list).toString(2).toByteArray()
    }

    /** Rejects the whole file if any part of it is invalid. */
    fun decode(bytes: ByteArray): List<Subscription> {
        if (bytes.size > Limits.BACKUP_BYTES) throw Invalid()
        val list = try {
            val root = JSONTokener(bytes.decodeToString()).nextValue() as JSONObject
            require(root.get("version") == 1)
            val array = root.getJSONArray("subscriptions")
            require(array.length() <= Limits.SUBSCRIPTIONS)
            List(array.length()) { subscription(array.getJSONObject(it)) }
        } catch (e: Exception) {
            throw Invalid(e)
        }
        if (list.any { !it.isValid } || list.distinctBy { it.id }.size != list.size) throw Invalid()
        return list
    }

    // `get` with a cast, because `getString` and `getInt` silently convert other types.
    private fun subscription(json: JSONObject) = Subscription(
        id = json.get("id") as String,
        name = json.get("name") as String,
        amount = json.wholeNumber("amount"),
        currency = json.get("currency") as String,
        every = Math.toIntExact(json.wholeNumber("every")),
        unit = CycleUnit.valueOf(json.get("unit") as String),
        date = LocalDate.parse(json.get("date") as String),
        paused = json.get("paused") as Boolean,
        category = Category.valueOf(json.get("category") as String),
    )

    private fun JSONObject.wholeNumber(key: String): Long = when (val value = get(key)) {
        is Int -> value.toLong()
        is Long -> value
        else -> throw IllegalArgumentException(key)
    }

    /** Imported entries replace those with the same id; nothing else is removed. */
    fun merge(current: List<Subscription>, imported: List<Subscription>): List<Subscription> {
        val ids = imported.mapTo(HashSet()) { it.id }
        return current.filterNot { it.id in ids } + imported
    }
}

class Store(private val file: File) {
    private var readOnly = false

    data class Loaded(val subscriptions: List<Subscription>, val failed: Boolean)

    /** An unreadable file is moved aside, never overwritten. */
    fun load(): Loaded {
        if (!file.exists()) return Loaded(emptyList(), false)
        return try {
            Loaded(Backup.decode(file.readBytes()), false)
        } catch (e: Exception) {
            val copy = File(file.parentFile, "${file.nameWithoutExtension}.unreadable-${System.currentTimeMillis()}.json")
            if (!file.renameTo(copy)) readOnly = true
            Loaded(emptyList(), true)
        }
    }

    fun save(subscriptions: List<Subscription>) {
        if (readOnly) throw IOException("Unreadable data file")
        val temporary = File(file.parentFile, "${file.name}.tmp")
        FileOutputStream(temporary).use {
            it.write(Backup.encode(subscriptions))
            it.fd.sync()
        }
        Files.move(temporary.toPath(), file.toPath(), StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING)
    }
}
