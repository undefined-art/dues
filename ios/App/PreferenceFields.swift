import DuesCore
import SwiftUI
import UserNotifications

/// Rows shared by the first-launch wizard and the settings screen.
struct LanguagePicker: View {
    @Environment(AppModel.self) private var model

    var body: some View {
        @Bindable var model = model
        Picker(selection: $model.settings.language) {
            ForEach(Strings.languages, id: \.0) { Text($0.1).tag($0.0) }
        } label: {
            Label(model.t("language"), systemImage: "globe")
        }
    }
}

struct CurrencyPicker: View {
    @Environment(AppModel.self) private var model
    @Binding var selection: String

    var body: some View {
        Picker(selection: $selection) {
            ForEach(Limits.currencies, id: \.self) { Text(Currencies.label($0)).tag($0) }
        } label: {
            Label(model.t("currency"), systemImage: "banknote")
        }
    }
}

struct ThemePicker: View {
    @Environment(AppModel.self) private var model

    var body: some View {
        @Bindable var model = model
        Picker(selection: $model.settings.theme) {
            ForEach(ThemeChoice.allCases, id: \.self) {
                Text(model.t("theme" + $0.rawValue.capitalized))
            }
        } label: {
            Label(model.t("theme"), systemImage: "circle.lefthalf.filled")
        }
    }
}

struct ReminderFields: View {
    @Environment(AppModel.self) private var model

    var body: some View {
        @Bindable var model = model
        Toggle(isOn: $model.settings.reminders) {
            Label(model.t("reminders"), systemImage: "bell")
        }
        if model.settings.reminders {
            Picker(selection: $model.settings.daysBefore) {
                Text(model.t("sameDay")).tag(0)
                ForEach([1, 3, 7], id: \.self) { Text(model.t("daysBefore\($0)")).tag($0) }
            } label: {
                Label(model.t("remindWhen"), systemImage: "calendar")
            }
            Picker(selection: $model.settings.hour) {
                ForEach(0..<24, id: \.self) { Text(String(format: "%02d:00", $0)).tag($0) }
            } label: {
                Label(model.t("remindTime"), systemImage: "clock")
            }
        }
    }
}
