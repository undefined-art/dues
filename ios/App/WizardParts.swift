import DuesCore
import SwiftUI

struct ChoiceTile<Content: View>: View {
    let selected: Bool
    var height: CGFloat = 76
    let action: () -> Void
    @ViewBuilder let content: Content

    var body: some View {
        Button(action: action) {
            VStack(spacing: Theme.Space.xs) { content }
                .frame(maxWidth: .infinity, minHeight: height)
                .background(Theme.surface, in: RoundedRectangle(cornerRadius: Theme.radius, style: .continuous))
                .overlay(
                    RoundedRectangle(cornerRadius: Theme.radius, style: .continuous)
                        .strokeBorder(Theme.accent, lineWidth: selected ? 2 : 0))
                .contentShape(Rectangle())
        }
        .buttonStyle(.plain)
        .accessibilityAddTraits(selected ? .isSelected : [])
    }
}

/// Reminder settings under a live preview of the notification they produce.
struct ReminderSetup: View {
    @Environment(AppModel.self) private var model

    var body: some View {
        @Bindable var model = model
        VStack(spacing: Theme.Space.m) {
            preview
                .opacity(model.settings.reminders ? 1 : 0.4)
                .padding(.bottom, Theme.Space.s)

            Toggle(isOn: $model.settings.reminders) {
                Label(model.t("reminders"), systemImage: "bell.fill")
            }
            .padding(Theme.Space.l)
            .background(Theme.surface, in: RoundedRectangle(cornerRadius: Theme.radius, style: .continuous))

            if model.settings.reminders {
                LazyVGrid(columns: Array(repeating: GridItem(spacing: Theme.Space.m), count: 2), spacing: Theme.Space.m) {
                    ForEach([0, 1, 3, 7], id: \.self) { days in
                        ChoiceTile(selected: model.settings.daysBefore == days, height: 48) {
                            model.settings.daysBefore = days
                        } content: {
                            Text(model.t(days == 0 ? "sameDay" : "daysBefore\(days)"))
                                .font(.subheadline.weight(.medium))
                                .multilineTextAlignment(.center)
                        }
                    }
                }
                HStack {
                    Label(model.t("remindTime"), systemImage: "clock.fill")
                    Spacer()
                    Picker(model.t("remindTime"), selection: $model.settings.hour) {
                        ForEach(0..<24, id: \.self) { Text(String(format: "%02d:00", $0)).tag($0) }
                    }
                }
                .padding(.horizontal, Theme.Space.l)
                .padding(.vertical, Theme.Space.s)
                .background(Theme.surface, in: RoundedRectangle(cornerRadius: Theme.radius, style: .continuous))
            }
        }
        .animation(.snappy, value: model.settings.reminders)
    }

    private var preview: some View {
        HStack(spacing: Theme.Space.m) {
            Mark(size: 40)
            VStack(alignment: .leading, spacing: 2) {
                Text(model.t("music"))
                    .font(.subheadline.weight(.semibold))
                Text(model.t("reminderBody", [
                    "amount": model.money(999, model.settings.currency),
                    "date": model.today.adding(days: model.settings.daysBefore).localDate
                        .formatted(.dateTime.day().month().locale(model.locale)),
                ]))
                .font(.subheadline)
            }
            Spacer()
            Text(String(format: "%02d:00", model.settings.hour))
                .font(.caption)
                .foregroundStyle(Theme.secondary)
        }
        .padding(Theme.Space.l)
        .background(Theme.surface, in: RoundedRectangle(cornerRadius: 24, style: .continuous))
        .shadow(color: .black.opacity(0.08), radius: 16, y: 8)
        .accessibilityElement(children: .combine)
    }
}

/// Miniature home screens, one per appearance.
struct ThemeCards: View {
    @Environment(AppModel.self) private var model

    var body: some View {
        HStack(spacing: Theme.Space.m) {
            card(.system, symbol: "circle.lefthalf.filled")
            card(.light, symbol: "sun.max.fill")
            card(.dark, symbol: "moon.fill")
        }
    }

    private func card(_ choice: ThemeChoice, symbol: String) -> some View {
        let selected = model.settings.theme == choice
        return Button {
            model.settings.theme = choice
        } label: {
            VStack(spacing: Theme.Space.m) {
                ZStack {
                    miniature(dark: choice == .dark)
                    if choice == .system {
                        miniature(dark: true)
                            .mask(alignment: .trailing) {
                                GeometryReader { Rectangle().frame(width: $0.size.width / 2).offset(x: $0.size.width / 2) }
                            }
                    }
                }
                .clipShape(RoundedRectangle(cornerRadius: Theme.radius, style: .continuous))
                .overlay(
                    RoundedRectangle(cornerRadius: Theme.radius, style: .continuous)
                        .strokeBorder(selected ? Theme.accent : Theme.secondary.opacity(0.25), lineWidth: selected ? 3 : 1))
                Image(systemName: symbol)
                    .foregroundStyle(selected ? Theme.accent : Theme.secondary)
                Text(model.t("theme" + choice.rawValue.capitalized))
                    .font(.caption.weight(.medium))
                    .multilineTextAlignment(.center)
            }
            .frame(maxWidth: .infinity)
        }
        .buttonStyle(.plain)
        .accessibilityAddTraits(selected ? .isSelected : [])
    }

    private func miniature(dark: Bool) -> some View {
        let surface = dark ? Color(white: 0.11) : .white
        return VStack(spacing: 6) {
            VStack(alignment: .leading, spacing: 8) {
                Capsule().fill(.gray.opacity(0.5)).frame(width: 36, height: 8)
                HStack(spacing: 2) {
                    ForEach(Array(DuesCore.Category.allCases.prefix(4)), id: \.self) { category in
                        Capsule().fill(category.color).frame(height: 5)
                    }
                }
            }
            .padding(8)
            .frame(maxWidth: .infinity, minHeight: 60, alignment: .leading)
            .background(surface, in: RoundedRectangle(cornerRadius: 8))
            ForEach(Array(DuesCore.Category.allCases.prefix(8)), id: \.self) { category in
                HStack(spacing: 5) {
                    RoundedRectangle(cornerRadius: 4).fill(category.color).frame(width: 16, height: 16)
                    Capsule().fill(.gray.opacity(0.5)).frame(height: 4)
                }
                .padding(6)
                .background(surface, in: RoundedRectangle(cornerRadius: 7))
            }
        }
        .padding(8)
        .frame(height: 340, alignment: .top)
        .background(dark ? Color.black : Color(white: 0.95))
        .clipped()
    }
}
