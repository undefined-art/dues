package app.dues

import app.dues.core.Backup
import app.dues.core.CycleUnit
import app.dues.core.Store
import app.dues.core.Subscription
import app.dues.core.nextPayment
import app.dues.core.parseAmount
import app.dues.core.payments
import app.dues.core.reminders
import app.dues.core.shares
import app.dues.core.Category
import app.dues.core.totals
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.time.LocalDate

/** Test vectors in `shared/fixtures.json` are also run by the iOS tests. */
class CoreTest {
    @get:Rule
    val folder = TemporaryFolder()

    private val fixtures = JSONObject(File("../../shared/fixtures.json").readText())

    private fun rows(array: JSONArray) = List(array.length()) { array.getJSONArray(it) }

    private fun subscriptions(array: JSONArray) =
        Backup.decode(JSONObject().put("version", 1).put("subscriptions", array).toString().toByteArray())

    private fun date(text: String) = LocalDate.parse(text)

    @Test
    fun nextPayment() {
        for (row in rows(fixtures.getJSONArray("next"))) {
            val subscription = Subscription(
                "x", "x", 1, "EUR", row.getInt(1), CycleUnit.valueOf(row.getString(2)), date(row.getString(0)),
            )
            assertEquals(row.toString(), date(row.getString(4)), subscription.nextPayment(date(row.getString(3))))
        }
    }

    @Test
    fun amounts() {
        for (row in rows(fixtures.getJSONArray("amount"))) {
            val expected = if (row.isNull(1)) null else row.getLong(1)
            assertEquals(row.toString(), expected, parseAmount(row.getString(0)))
        }
    }

    @Test
    fun totals() {
        val fixture = fixtures.getJSONObject("monthly")
        val result = totals(subscriptions(fixture.getJSONArray("subscriptions")))
        val expected = rows(fixture.getJSONArray("expect")).map { it.getString(0) to it.getLong(1) }
        assertEquals(expected, result.map { it.currency to it.monthly })
    }

    @Test
    fun shares() {
        val list = subscriptions(fixtures.getJSONObject("monthly").getJSONArray("subscriptions"))
        assertEquals(listOf(Category.other to 1.0), shares(list, "EUR").map { it.category to it.fraction })
    }

    @Test
    fun reminders() {
        val f = fixtures.getJSONObject("reminders")
        val result = reminders(
            subscriptions(f.getJSONArray("subscriptions")), date(f.getString("today")),
            f.getInt("nowHour"), f.getInt("daysBefore"), f.getInt("hour"), 6,
        )
        val expected = rows(f.getJSONArray("expect")).map { row -> List(3) { row.getString(it) } }
        assertEquals(expected, result.map { listOf(it.subscription.id, it.day.toString(), it.charge.toString()) })
    }

    @Test
    fun upcomingPayments() {
        val f = fixtures.getJSONObject("upcoming")
        val result = payments(subscriptions(f.getJSONArray("subscriptions")), date(f.getString("today")), f.getInt("days"))
        val expected = rows(f.getJSONArray("expect")).map { it.getString(0) to it.getInt(1) }
        assertEquals(expected, result.map { it.subscription.id to it.offset })
    }

    @Test
    fun invalidBackupsAreRejected() {
        val cases = fixtures.getJSONArray("invalidBackups")
        for (index in 0 until cases.length()) {
            val text = cases.getString(index)
            assertThrows(text, Backup.Invalid::class.java) { Backup.decode(text.toByteArray()) }
        }
    }

    @Test
    fun roundTripAndMerge() {
        val old = Subscription("a", "A", 100, "EUR", date = date("2026-01-01"))
        val changed = old.copy(amount = 200)
        val other = Subscription("b", "B", 100, "PLN", date = date("2026-01-01"))
        assertEquals(listOf(old, other), Backup.decode(Backup.encode(listOf(old, other))))
        assertEquals(listOf(other, changed), Backup.merge(listOf(old, other), listOf(changed)))
    }

    @Test
    fun unreadableFileIsKept() {
        val file = folder.newFile("data.json").apply { writeText("broken") }
        val store = Store(file)
        assertTrue(store.load().failed)
        store.save(emptyList())
        assertEquals(2, folder.root.list()!!.size)
    }
}
