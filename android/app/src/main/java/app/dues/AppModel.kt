package app.dues

import android.app.Application
import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import app.dues.core.Backup
import app.dues.core.Limits
import app.dues.core.Subscription
import java.time.LocalDate

class Notice(val key: String, val arguments: Array<Pair<String, Any>> = emptyArray())

class AppModel(private val app: Application) : AndroidViewModel(app) {
    private val store = store(app)
    private val loaded = store.load()

    var subscriptions by mutableStateOf(loaded.subscriptions)
        private set
    var today by mutableStateOf(LocalDate.now())
        private set
    var settings by mutableStateOf(Settings.load(app))
        private set
    var notice by mutableStateOf(if (loaded.failed) Notice("loadFailed") else null)

    fun update(settings: Settings) {
        this.settings = settings
        settings.save(app)
        Reminders.sync(app)
    }

    fun save(subscription: Subscription): Boolean {
        val index = subscriptions.indexOfFirst { it.id == subscription.id }
        val list = if (index < 0) subscriptions + subscription
        else subscriptions.toMutableList().apply { set(index, subscription) }
        return commit(list)
    }

    fun delete(id: String): Boolean = commit(subscriptions.filterNot { it.id == id })

    fun export(uri: Uri) {
        try {
            // "wt" truncates, so a shorter backup leaves nothing of the old file behind.
            app.contentResolver.openOutputStream(uri, "wt")!!.use { it.write(Backup.encode(subscriptions)) }
        } catch (e: Exception) {
            notice = Notice("exportFailed")
        }
    }

    fun import(uri: Uri) {
        try {
            val bytes = app.contentResolver.openInputStream(uri)!!.use { input ->
                val buffer = ByteArray(Limits.BACKUP_BYTES + 1)
                var size = 0
                while (size < buffer.size) {
                    val read = input.read(buffer, size, buffer.size - size)
                    if (read < 0) break
                    size += read
                }
                buffer.copyOf(size)
            }
            val imported = Backup.decode(bytes)
            val merged = Backup.merge(subscriptions, imported)
            if (merged.size > Limits.SUBSCRIPTIONS) throw Backup.Invalid()
            if (commit(merged)) notice = Notice("imported", arrayOf("n" to imported.size))
        } catch (e: Exception) {
            notice = Notice("importFailed")
        }
    }

    private fun commit(list: List<Subscription>): Boolean {
        try {
            store.save(list)
        } catch (e: Exception) {
            notice = Notice("saveFailed")
            return false
        }
        subscriptions = list
        Reminders.sync(app)
        return true
    }

    fun refresh() {
        today = LocalDate.now()
        Reminders.sync(app)
    }
}
