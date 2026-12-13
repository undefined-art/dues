import XCTest
@testable import DuesCore

/// Test vectors in `shared/fixtures.json` are also run by the Android tests.
final class CoreTests: XCTestCase {
    private let root = URL(fileURLWithPath: #filePath).appendingPathComponent("../../../../..").standardized

    private func fixtures() throws -> [String: Any] {
        let data = try Data(contentsOf: root.appendingPathComponent("shared/fixtures.json"))
        return try XCTUnwrap(JSONSerialization.jsonObject(with: data) as? [String: Any])
    }

    private func subscriptions(_ json: Any?) throws -> [Subscription] {
        try JSONDecoder().decode([Subscription].self, from: JSONSerialization.data(withJSONObject: json as Any))
    }

    func testNextPayment() throws {
        for row in try XCTUnwrap(fixtures()["next"] as? [[Any]]) {
            let subscription = Subscription(
                name: "x", amount: 1, currency: "EUR", every: row[1] as! Int,
                unit: CycleUnit(rawValue: row[2] as! String)!, date: Day(row[0] as! String)!)
            XCTAssertEqual(subscription.nextPayment(from: Day(row[3] as! String)!).description, row[4] as! String, "\(row)")
        }
    }

    func testAmounts() throws {
        for row in try XCTUnwrap(fixtures()["amount"] as? [[Any]]) {
            XCTAssertEqual(parseAmount(row[0] as! String), row[1] as? Int, "\(row)")
        }
    }

    func testTotals() throws {
        let fixture = try XCTUnwrap(fixtures()["monthly"] as? [String: Any])
        let result = totals(of: try subscriptions(fixture["subscriptions"]))
        let expect = try XCTUnwrap(fixture["expect"] as? [[Any]])
        XCTAssertEqual(result.map(\.currency), expect.map { $0[0] as! String })
        XCTAssertEqual(result.map(\.monthly), expect.map { $0[1] as! Int })
    }

    func testShares() throws {
        let fixture = try XCTUnwrap(fixtures()["monthly"] as? [String: Any])
        let result = shares(of: try subscriptions(fixture["subscriptions"]), currency: "EUR")
        XCTAssertEqual(result.map(\.category), [.other])
        XCTAssertEqual(result.map(\.fraction), [1])
    }

    func testReminders() throws {
        let f = try XCTUnwrap(fixtures()["reminders"] as? [String: Any])
        let result = reminders(
            for: try subscriptions(f["subscriptions"]), today: Day(f["today"] as! String)!,
            nowHour: f["nowHour"] as! Int, daysBefore: f["daysBefore"] as! Int, hour: f["hour"] as! Int, limit: 6)
        XCTAssertEqual(
            result.map { [$0.subscription.id, $0.day.description, $0.charge.description] },
            f["expect"] as? [[String]])
    }

    func testUpcomingPayments() throws {
        let f = try XCTUnwrap(fixtures()["upcoming"] as? [String: Any])
        let result = payments(of: try subscriptions(f["subscriptions"]), from: Day(f["today"] as! String)!, days: f["days"] as! Int)
        let expect = try XCTUnwrap(f["expect"] as? [[Any]])
        XCTAssertEqual(result.map(\.subscription.id), expect.map { $0[0] as! String })
        XCTAssertEqual(result.map(\.offset), expect.map { $0[1] as! Int })
    }

    func testInvalidBackupsAreRejected() throws {
        for text in try XCTUnwrap(fixtures()["invalidBackups"] as? [String]) {
            XCTAssertThrowsError(try Backup.decode(Data(text.utf8)), text)
        }
    }

    func testRoundTripAndMerge() throws {
        let old = Subscription(id: "a", name: "A", amount: 100, currency: "EUR", date: Day("2026-01-01")!)
        var changed = old
        changed.amount = 200
        let other = Subscription(id: "b", name: "B", amount: 100, currency: "PLN", date: Day("2026-01-01")!)
        XCTAssertEqual(try Backup.decode(Backup.encode([old, other])), [old, other])
        XCTAssertEqual(Backup.merge([old, other], with: [changed]), [other, changed])
    }

    func testUnreadableFileIsKept() throws {
        let folder = FileManager.default.temporaryDirectory.appendingPathComponent(UUID().uuidString)
        try FileManager.default.createDirectory(at: folder, withIntermediateDirectories: true)
        defer { try? FileManager.default.removeItem(at: folder) }
        let url = folder.appendingPathComponent("data.json")
        try Data("broken".utf8).write(to: url)

        let store = Store(url: url)
        XCTAssertTrue(store.load().failed)
        try store.save([])

        let files = try FileManager.default.contentsOfDirectory(atPath: folder.path)
        XCTAssertEqual(files.count, 2)
    }

    func testEveryStringHasEveryLanguage() throws {
        let data = try Data(contentsOf: root.appendingPathComponent("shared/assets/strings.json"))
        let table = try JSONDecoder().decode([String: [String: String]].self, from: data)
        for (key, values) in table {
            XCTAssertEqual(Set(values.keys), ["en", "ru", "pl", "de"], key)
            let placeholders = values.values.map { Set($0.matches(of: #/\{[a-z]+\}/#).map { String($0.output) }) }
            XCTAssertEqual(Set(placeholders).count, 1, key)
        }
    }
}
