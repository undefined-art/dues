import Foundation

public struct Reminder: Equatable, Sendable {
    public let day: Day
    public let charge: Day
    public let subscription: Subscription
}

public struct Total: Equatable, Sendable {
    public let currency: String
    public let monthly: Int
    public let yearly: Int
}

extension Subscription {
    /// The first payment on or after `today`.
    public func nextPayment(from today: Day) -> Day {
        if date >= today { return date }
        // Always counted from the first date, so 31 Jan → 28 Feb → 31 Mar.
        var cycle: Int
        switch unit {
        case .week:
            cycle = date.days(until: today) / (7 * every)
        case .month, .year:
            let from = date.components, to = today.components
            let months = (to.year! - from.year!) * 12 + to.month! - from.month!
            cycle = max(0, months / (unit == .year ? 12 * every : every) - 1)
        }
        while payment(cycle) < today { cycle += 1 }
        return payment(cycle)
    }

    private func payment(_ cycle: Int) -> Day {
        switch unit {
        case .week: date.adding(days: 7 * every * cycle)
        case .month: date.adding(months: every * cycle)
        case .year: date.adding(months: 12 * every * cycle)
        }
    }

    var monthlyAmount: Double {
        let amount = Double(amount), every = Double(every)
        return switch unit {
        case .week: amount * 52 / 12 / every
        case .month: amount / every
        case .year: amount / (12 * every)
        }
    }
}

/// Active spending per currency, largest first. Currencies are never converted.
public func totals(of subscriptions: [Subscription]) -> [Total] {
    var sums: [String: Double] = [:]
    for subscription in subscriptions where !subscription.paused {
        sums[subscription.currency, default: 0] += subscription.monthlyAmount
    }
    return sums
        .map { Total(currency: $0.key, monthly: Int($0.value.rounded()), yearly: Int(($0.value * 12).rounded())) }
        .sorted { ($1.monthly, $0.currency) < ($0.monthly, $1.currency) }
}

public struct Payment: Equatable, Sendable {
    /// Days from today.
    public let offset: Int
    public let subscription: Subscription
}

/// Every payment due within the next `days`, today included, soonest first.
public func payments(of subscriptions: [Subscription], from today: Day, days: Int) -> [Payment] {
    var all: [Payment] = []
    for subscription in subscriptions where !subscription.paused {
        var charge = subscription.nextPayment(from: today)
        while today.days(until: charge) < days {
            all.append(Payment(offset: today.days(until: charge), subscription: subscription))
            charge = subscription.nextPayment(from: charge.adding(days: 1))
        }
    }
    return all.sorted { ($0.offset, $0.subscription.id) < ($1.offset, $1.subscription.id) }
}

public struct Share: Equatable, Sendable {
    public let category: Category
    /// Fraction of the currency's monthly total, 0...1.
    public let fraction: Double
}

/// How the monthly spending in one currency splits by category, largest first.
public func shares(of subscriptions: [Subscription], currency: String) -> [Share] {
    var sums: [Category: Double] = [:]
    for subscription in subscriptions where !subscription.paused && subscription.currency == currency {
        sums[subscription.category, default: 0] += subscription.monthlyAmount
    }
    let total = sums.values.reduce(0, +)
    return sums
        .map { Share(category: $0.key, fraction: $0.value / total) }
        .sorted { ($1.fraction, $0.category.rawValue) < ($0.fraction, $1.category.rawValue) }
}

/// Upcoming reminders that fire after `nowHour` of `today`, soonest first.
public func reminders(
    for subscriptions: [Subscription], today: Day, nowHour: Int, daysBefore: Int, hour: Int, limit: Int
) -> [Reminder] {
    var all: [Reminder] = []
    for subscription in subscriptions where !subscription.paused {
        var charge = subscription.nextPayment(from: today)
        var count = 0
        while count < limit {
            let day = charge.adding(days: -daysBefore)
            if day > today || (day == today && hour > nowHour) {
                all.append(Reminder(day: day, charge: charge, subscription: subscription))
                count += 1
            }
            charge = subscription.nextPayment(from: charge.adding(days: 1))
        }
    }
    return Array(all.sorted { ($0.day, $0.subscription.id) < ($1.day, $1.subscription.id) }.prefix(limit))
}

/// Parses user input such as `12`, `12,5` or `1 299.99` into hundredths.
public func parseAmount(_ text: String) -> Int? {
    let compact = text.filter { !$0.isWhitespace }
    guard compact.wholeMatch(of: #/[0-9]{1,9}([.,][0-9]{1,2})?/#) != nil else { return nil }
    let parts = compact.split { $0 == "." || $0 == "," }
    let fraction = parts.count == 2 ? String(parts[1]).padding(toLength: 2, withPad: "0", startingAt: 0) : "00"
    let amount = Int(parts[0])! * 100 + Int(fraction)!
    return Limits.amount.contains(amount) ? amount : nil
}
