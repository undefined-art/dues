import DuesCore
import UserNotifications

enum Notifications {
    /// iOS keeps at most 64 pending requests; they are refilled on every launch.
    private static let limit = 60

    static func schedule(_ subscriptions: [Subscription], settings: Settings, locale: Locale) async {
        let center = UNUserNotificationCenter.current()
        center.removeAllPendingNotificationRequests()
        guard settings.reminders, settings.onboarded else { return }

        let now = Date()
        let upcoming = reminders(
            for: subscriptions, today: Day(now), nowHour: Calendar.current.component(.hour, from: now),
            daysBefore: settings.daysBefore, hour: settings.hour, limit: limit)
        let t = Strings(language: settings.language)

        for reminder in upcoming {
            let subscription = reminder.subscription
            let content = UNMutableNotificationContent()
            content.title = subscription.name
            content.body = t("reminderBody", [
                "amount": (Decimal(subscription.amount) / 100).formatted(.currency(code: subscription.currency).locale(locale)),
                "date": reminder.charge.localDate.formatted(.dateTime.day().month().locale(locale)),
            ])
            content.sound = .default

            var when = reminder.day.components
            when.calendar = Calendar(identifier: .gregorian)
            when.hour = settings.hour
            let request = UNNotificationRequest(
                identifier: "\(subscription.id)-\(reminder.day)",
                content: content,
                trigger: UNCalendarNotificationTrigger(dateMatching: when, repeats: false))
            try? await center.add(request)
        }
    }

    /// Asks the first time; returns whether reminders can be delivered.
    static func authorize() async -> Bool {
        (try? await UNUserNotificationCenter.current().requestAuthorization(options: [.alert, .sound])) ?? false
    }
}
