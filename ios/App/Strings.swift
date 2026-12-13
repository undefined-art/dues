import Foundation

/// Lookup into `shared/assets/strings.json`, so the language can change without a restart.
struct Strings {
    static let languages = [("en", "English"), ("ru", "Русский"), ("pl", "Polski"), ("de", "Deutsch")]

    private static let table: [String: [String: String]] = {
        guard let url = Bundle.main.url(forResource: "strings", withExtension: "json"),
              let data = try? Data(contentsOf: url),
              let table = try? JSONDecoder().decode([String: [String: String]].self, from: data)
        else { fatalError("strings.json is missing from the bundle") }
        return table
    }()

    static var deviceLanguage: String {
        let preferred = Locale.preferredLanguages.lazy.compactMap { Locale(identifier: $0).language.languageCode?.identifier }
        return preferred.first { code in languages.contains { $0.0 == code } } ?? "en"
    }

    let language: String

    func callAsFunction(_ key: String, _ arguments: [String: String] = [:]) -> String {
        arguments.reduce(Self.table[key]?[language] ?? key) { text, argument in
            text.replacingOccurrences(of: "{\(argument.key)}", with: argument.value)
        }
    }
}
