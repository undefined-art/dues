import DuesCore
import Observation
import SwiftUI

enum ThemeChoice: String, Codable, CaseIterable {
    case system, light, dark
}

struct Settings: Codable, Equatable {
    var language = Strings.deviceLanguage
    var currency = Settings.deviceCurrency
    var theme = ThemeChoice.system
    var reminders = true
    var daysBefore = 1
    var hour = 10
    var onboarded = false

    private static var deviceCurrency: String {
        let code = Locale.current.currency?.identifier ?? ""
        return Limits.currencies.contains(code) ? code : "EUR"
    }
}

@Observable @MainActor
final class AppModel {
    private(set) var subscriptions: [Subscription]
    private(set) var today = Day(Date())
    /// Message key shown to the user in an alert.
    var notice: Notice?

    var settings: Settings {
        didSet {
            guard settings != oldValue else { return }
            UserDefaults.standard.set(try? JSONEncoder().encode(settings), forKey: "settings")
            if settings.theme != oldValue.theme { applyTheme() }
            reschedule()
        }
    }

    struct Notice: Equatable {
        var key: String
        var arguments: [String: String] = [:]
    }

    private let store = Store(url: URL.applicationSupportDirectory.appendingPathComponent("subscriptions.json"))
    private var scheduling: Task<Void, Never>?

    init() {
        let loaded = store.load()
        subscriptions = loaded.subscriptions
        settings = UserDefaults.standard.data(forKey: "settings")
            .flatMap { try? JSONDecoder().decode(Settings.self, from: $0) } ?? Settings()
        if loaded.failed { notice = Notice(key: "loadFailed") }
    }

    var t: Strings { Strings(language: settings.language) }

    var locale: Locale {
        Locale(identifier: "\(settings.language)_\(Locale.current.region?.identifier ?? "US")")
    }

    func money(_ amount: Int, _ currency: String) -> String {
        (Decimal(amount) / 100).formatted(.currency(code: currency).locale(locale))
    }

    func cycle(_ unit: CycleUnit, every: Int) -> String {
        let keys = switch unit {
        case .week: ("weekly", "everyWeeks")
        case .month: ("monthly", "everyMonths")
        case .year: ("yearly", "everyYears")
        }
        return every == 1 ? t(keys.0) : t(keys.1, ["n": String(every)])
    }

    func date(_ day: Day) -> String {
        day.localDate.formatted(.dateTime.day().month().year().locale(locale))
    }

    @discardableResult
    func save(_ subscription: Subscription) -> Bool {
        var list = subscriptions
        if let index = list.firstIndex(where: { $0.id == subscription.id }) {
            list[index] = subscription
        } else {
            list.append(subscription)
        }
        return commit(list)
    }

    func delete(_ id: String) -> Bool {
        commit(subscriptions.filter { $0.id != id })
    }

    func importBackup(from url: URL) {
        let scoped = url.startAccessingSecurityScopedResource()
        defer { if scoped { url.stopAccessingSecurityScopedResource() } }
        do {
            let size = try url.resourceValues(forKeys: [.fileSizeKey]).fileSize ?? 0
            guard size <= Limits.backupBytes else { throw Backup.Invalid() }
            let imported = try Backup.decode(Data(contentsOf: url))
            let merged = Backup.merge(subscriptions, with: imported)
            guard merged.count <= Limits.subscriptions else { throw Backup.Invalid() }
            if commit(merged) {
                notice = Notice(key: "imported", arguments: ["n": String(imported.count)])
            }
        } catch {
            notice = Notice(key: "importFailed")
        }
    }

    private func commit(_ list: [Subscription]) -> Bool {
        do {
            try store.save(list)
        } catch {
            notice = Notice(key: "saveFailed")
            return false
        }
        withAnimation { subscriptions = list }
        reschedule()
        return true
    }

    func refresh() {
        today = Day(Date())
        applyTheme()
        reschedule()
    }

    private func applyTheme() {
        let style: UIUserInterfaceStyle = switch settings.theme {
        case .system: .unspecified
        case .light: .light
        case .dark: .dark
        }
        for case let scene as UIWindowScene in UIApplication.shared.connectedScenes {
            scene.windows.forEach { $0.overrideUserInterfaceStyle = style }
        }
    }

    private func reschedule() {
        let previous = scheduling
        let settings = settings, subscriptions = subscriptions, locale = locale
        scheduling = Task {
            await previous?.value
            await Notifications.schedule(subscriptions, settings: settings, locale: locale)
        }
    }
}
