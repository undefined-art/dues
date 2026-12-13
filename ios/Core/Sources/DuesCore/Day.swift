import Foundation

/// A calendar date without a time or time zone, stored as `yyyy-MM-dd`.
public struct Day: Hashable, Comparable, Sendable {
    /// Midnight UTC, so that day arithmetic never crosses a DST boundary.
    let date: Date

    static let calendar: Calendar = {
        var calendar = Calendar(identifier: .gregorian)
        calendar.timeZone = TimeZone(identifier: "UTC")!
        return calendar
    }()

    init(date: Date) {
        self.date = date
    }

    public init?(_ iso: String) {
        let parts = iso.split(separator: "-", omittingEmptySubsequences: false).map { Int($0) }
        guard iso.count == 10, parts.count == 3,
              let year = parts[0], let month = parts[1], let day = parts[2],
              let date = Day.calendar.date(from: DateComponents(year: year, month: month, day: day))
        else { return nil }
        self.date = date
        // Calendar silently rolls 30 February over to March.
        guard description == iso else { return nil }
    }

    /// The calendar date the user sees at `instant`.
    public init(_ instant: Date, in timeZone: TimeZone = .current) {
        var local = Calendar(identifier: .gregorian)
        local.timeZone = timeZone
        let parts = local.dateComponents([.year, .month, .day], from: instant)
        date = Day.calendar.date(from: parts)!
    }

    public var components: DateComponents {
        Day.calendar.dateComponents([.year, .month, .day], from: date)
    }

    /// Noon of this day in the device time zone, for pickers and formatting.
    public var localDate: Date {
        var parts = components
        parts.hour = 12
        return Calendar(identifier: .gregorian).date(from: parts)!
    }

    public func adding(days: Int) -> Day {
        Day(date: Day.calendar.date(byAdding: .day, value: days, to: date)!)
    }

    func adding(months: Int) -> Day {
        Day(date: Day.calendar.date(byAdding: .month, value: months, to: date)!)
    }

    public func days(until other: Day) -> Int {
        Day.calendar.dateComponents([.day], from: date, to: other.date).day!
    }

    public static func < (lhs: Day, rhs: Day) -> Bool {
        lhs.date < rhs.date
    }
}

extension Day: CustomStringConvertible {
    public var description: String {
        let parts = components
        return String(format: "%04d-%02d-%02d", parts.year!, parts.month!, parts.day!)
    }
}

extension Day: Codable {
    public init(from decoder: Decoder) throws {
        let container = try decoder.singleValueContainer()
        guard let day = Day(try container.decode(String.self)) else {
            throw DecodingError.dataCorruptedError(in: container, debugDescription: "Invalid date")
        }
        self = day
    }

    public func encode(to encoder: Encoder) throws {
        var container = encoder.singleValueContainer()
        try container.encode(description)
    }
}
