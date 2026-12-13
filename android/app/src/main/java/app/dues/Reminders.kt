package app.dues

import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import app.dues.core.Store
import app.dues.core.reminders
import java.io.File
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

fun store(context: Context) = Store(File(context.filesDir, "subscriptions.json"))

/** Keeps a single alarm for the next reminder; each delivery schedules the one after it. */
object Reminders {
    private const val CHANNEL = "payments"

    fun sync(context: Context) {
        deliverDue(context)
        scheduleNext(context)
    }

    private fun scheduleNext(context: Context) {
        val alarms = context.getSystemService(AlarmManager::class.java)
        val intent = PendingIntent.getBroadcast(
            context, 0, Intent(context, ReminderReceiver::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        alarms.cancel(intent)
        val preferences = Settings.preferences(context)
        preferences.edit().remove("due").apply()

        val settings = Settings.load(context)
        if (!settings.reminders || !settings.onboarded) return
        val now = LocalDateTime.now()
        val next = reminders(
            store(context).load().subscriptions, now.toLocalDate(), now.hour,
            settings.daysBefore, settings.hour, 1,
        ).firstOrNull() ?: return

        val due = next.day.atTime(settings.hour, 0)
        preferences.edit().putString("due", due.toString()).apply()
        // Inexact on purpose: exact alarms need an extra permission.
        alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, due.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli(), intent)
    }

    private fun deliverDue(context: Context) {
        val due = Settings.preferences(context).getString("due", null)?.let(LocalDateTime::parse) ?: return
        if (due.isAfter(LocalDateTime.now())) return
        Settings.preferences(context).edit().remove("due").apply()

        val settings = Settings.load(context)
        val manager = context.getSystemService(NotificationManager::class.java)
        if (!settings.reminders || !manager.areNotificationsEnabled()) return

        val t = Strings(context, settings.language)
        manager.createNotificationChannel(
            NotificationChannel(CHANNEL, t("reminders"), NotificationManager.IMPORTANCE_DEFAULT),
        )
        val open = PendingIntent.getActivity(
            context, 0, Intent(context, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE,
        )
        val day: LocalDate = due.toLocalDate()
        reminders(store(context).load().subscriptions, day, due.hour - 1, settings.daysBefore, due.hour, 50)
            .filter { it.day == day }
            .forEach {
                val subscription = it.subscription
                val body = t(
                    "reminderBody",
                    "amount" to money(subscription.amount, subscription.currency, settings.locale),
                    "date" to date(it.charge, settings.locale),
                )
                manager.notify(
                    subscription.id, 0,
                    Notification.Builder(context, CHANNEL)
                        .setSmallIcon(R.drawable.ic_notification)
                        .setContentTitle(subscription.name)
                        .setContentText(body)
                        .setContentIntent(open)
                        .setAutoCancel(true)
                        .build(),
                )
            }
    }
}

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) = Reminders.sync(context)
}
