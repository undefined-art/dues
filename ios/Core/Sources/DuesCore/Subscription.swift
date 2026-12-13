import Foundation

public enum CycleUnit: String, Codable, CaseIterable, Sendable {
    case week, month, year
}

public enum Category: String, Codable, CaseIterable, Sendable {
    case video, music, cloud, game, fitness, news, phone, home, tools, learn, shop, other
}

public struct Subscription: Codable, Identifiable, Hashable, Sendable {
    public var id: String
    public var name: String
    public var category: Category
    /// Price in hundredths of the currency unit.
    public var amount: Int
    public var currency: String
    public var every: Int
    public var unit: CycleUnit
    /// Any past or future payment date; the schedule repeats from it.
    public var date: Day
    public var paused: Bool

    public init(
        id: String = UUID().uuidString, name: String, category: Category = .other, amount: Int, currency: String,
        every: Int = 1, unit: CycleUnit = .month, date: Day, paused: Bool = false
    ) {
        self.id = id
        self.name = name
        self.category = category
        self.amount = amount
        self.currency = currency
        self.every = every
        self.unit = unit
        self.date = date
        self.paused = paused
    }
}

public enum Limits {
    /// Only currencies with two decimal places, so `amount` needs no per-currency scale.
    public static let currencies = [
        "EUR", "USD", "RUB", "PLN", "GBP", "CHF", "UAH", "BYN", "KZT", "CZK", "SEK", "NOK", "DKK", "TRY",
    ]
    public static let amount = 1...99_999_999_999
    public static let every = 1...120
    public static let nameLength = 60
    public static let years = 1970...2100
    public static let subscriptions = 1000
    public static let backupBytes = 1_000_000
}

extension Subscription {
    var isValid: Bool {
        let trimmed = name.trimmingCharacters(in: .whitespacesAndNewlines)
        return !id.isEmpty && id.count <= 64
            && !trimmed.isEmpty && name.unicodeScalars.count <= Limits.nameLength
            && Limits.amount.contains(amount)
            && Limits.currencies.contains(currency)
            && Limits.every.contains(every)
            && Limits.years.contains(date.components.year!)
    }
}
