import Foundation

/// The on-disk and export format, shared with the Android app.
public enum Backup {
    public struct Invalid: Error {
        public init() {}
    }

    private struct File: Codable {
        var version: Int
        var subscriptions: [Subscription]
    }

    public static func encode(_ subscriptions: [Subscription]) throws -> Data {
        let encoder = JSONEncoder()
        encoder.outputFormatting = [.prettyPrinted, .sortedKeys]
        return try encoder.encode(File(version: 1, subscriptions: subscriptions))
    }

    /// Rejects the whole file if any part of it is invalid.
    public static func decode(_ data: Data) throws -> [Subscription] {
        guard data.count <= Limits.backupBytes else { throw Invalid() }
        let file = try JSONDecoder().decode(File.self, from: data)
        let list = file.subscriptions
        guard file.version == 1, list.count <= Limits.subscriptions, list.allSatisfy(\.isValid),
              Set(list.map(\.id)).count == list.count
        else { throw Invalid() }
        return list
    }

    /// Imported entries replace those with the same id; nothing else is removed.
    public static func merge(_ current: [Subscription], with imported: [Subscription]) -> [Subscription] {
        let ids = Set(imported.map(\.id))
        return current.filter { !ids.contains($0.id) } + imported
    }
}

public final class Store {
    private let url: URL
    private var readOnly = false

    public init(url: URL) {
        self.url = url
    }

    /// An unreadable file is moved aside, never overwritten.
    public func load() -> (subscriptions: [Subscription], failed: Bool) {
        guard FileManager.default.fileExists(atPath: url.path) else { return ([], false) }
        do {
            return (try Backup.decode(Data(contentsOf: url)), false)
        } catch {
            let copy = url.deletingPathExtension()
                .appendingPathExtension("unreadable-\(Int(Date().timeIntervalSince1970)).json")
            do {
                try FileManager.default.moveItem(at: url, to: copy)
            } catch {
                readOnly = true
            }
            return ([], true)
        }
    }

    public func save(_ subscriptions: [Subscription]) throws {
        if readOnly { throw CocoaError(.fileWriteNoPermission) }
        try FileManager.default.createDirectory(at: url.deletingLastPathComponent(), withIntermediateDirectories: true)
        try Backup.encode(subscriptions).write(to: url, options: .atomic)
    }
}
