import DuesCore
import SwiftUI
import UniformTypeIdentifiers

struct WizardView: View {
    private enum Step: Int, CaseIterable {
        case language, currency, reminders, theme

        var title: String {
            ["language", "currency", "reminders", "theme"][rawValue]
        }

        var hint: String {
            ["hintLanguage", "hintCurrency", "hintReminders", "hintTheme"][rawValue]
        }
    }

    @Environment(AppModel.self) private var model
    @State private var step = Step.language
    @State private var forward = true
    @State private var importing = false
    @State private var finishing = false

    var body: some View {
        let t = model.t
        ScrollView {
            VStack(alignment: .leading, spacing: Theme.Space.xl) {
                if step == .language {
                    MarkCluster()
                        .padding(.top, Theme.Space.l)
                }
                VStack(alignment: .leading, spacing: Theme.Space.s) {
                    Text(t(step.title))
                        .font(Theme.title)
                    Text(t(step.hint))
                        .font(.subheadline)
                        .foregroundStyle(Theme.secondary)
                }
                .padding(.top, step == .language ? 0 : Theme.Space.xl)

                content
            }
            .padding(.horizontal, Theme.Space.xl)
            .padding(.bottom, Theme.Space.xl)
            .id(step)
            .transition(.asymmetric(
                insertion: .move(edge: forward ? .trailing : .leading).combined(with: .opacity),
                removal: .opacity))
        }
        .background(Theme.background)
        .safeAreaInset(edge: .bottom) { controls }
        .sensoryFeedback(.selection, trigger: model.settings)
        .fileImporter(isPresented: $importing, allowedContentTypes: [.json]) { result in
            if case .success(let url) = result { model.importBackup(from: url) }
        }
        .noticeAlert(model)
    }

    @ViewBuilder private var content: some View {
        switch step {
        case .language: languages
        case .currency: currencies
        case .reminders: ReminderSetup()
        case .theme: ThemeCards()
        }
    }

    private var controls: some View {
        HStack(spacing: Theme.Space.m) {
            HStack(spacing: Theme.Space.s) {
                ForEach(Step.allCases, id: \.self) { item in
                    Capsule()
                        .fill(item == step ? Theme.accent : Theme.secondary.opacity(0.3))
                        .frame(width: item == step ? 24 : 8, height: 8)
                }
            }
            .accessibilityElement()
            .accessibilityLabel(model.t("step", ["n": String(step.rawValue + 1), "total": String(Step.allCases.count)]))
            Spacer()
            if step != .language {
                Button {
                    move(-1)
                } label: {
                    Image(systemName: "arrow.left")
                        .font(.headline)
                        .frame(width: 48, height: 48)
                        .background(Theme.surface, in: Circle())
                }
                .accessibilityLabel(model.t("back"))
            }
            Button {
                if step == .theme { finish() } else { move(1) }
            } label: {
                HStack(spacing: Theme.Space.s) {
                    Text(model.t(step == .theme ? "start" : "next"))
                    Image(systemName: step == .theme ? "checkmark" : "arrow.right")
                }
            }
            .buttonStyle(PillButtonStyle())
            .disabled(finishing)
        }
        .padding(.horizontal, Theme.Space.xl)
        .padding(.vertical, Theme.Space.m)
        .background(Theme.background)
    }

    private var languages: some View {
        VStack(alignment: .leading, spacing: Theme.Space.l) {
            LazyVGrid(columns: Array(repeating: GridItem(spacing: Theme.Space.m), count: 2), spacing: Theme.Space.m) {
                ForEach(Strings.languages, id: \.0) { code, name in
                    ChoiceTile(selected: model.settings.language == code) {
                        model.settings.language = code
                    } content: {
                        Text(["en": "Aa", "ru": "Яя", "pl": "Łł", "de": "Ää"][code] ?? "Aa")
                            .font(.title.weight(.bold))
                            .foregroundStyle(Theme.accent)
                        Text(name)
                            .font(.subheadline.weight(.medium))
                    }
                }
            }
            Button(model.t("import"), systemImage: "square.and.arrow.down") { importing = true }
                .font(.subheadline.weight(.semibold))
                .frame(minHeight: 44)
            Label(model.t("privacy"), systemImage: "lock.fill")
                .font(Theme.note)
                .foregroundStyle(Theme.secondary)
        }
    }

    private var currencies: some View {
        LazyVGrid(columns: Array(repeating: GridItem(spacing: Theme.Space.m), count: 3), spacing: Theme.Space.m) {
            ForEach(Limits.currencies, id: \.self) { code in
                ChoiceTile(selected: model.settings.currency == code) {
                    model.settings.currency = code
                } content: {
                    Text(Currencies.symbol(code))
                        .font(.title2.weight(.bold))
                        .foregroundStyle(Theme.accent)
                    Text(code)
                        .font(.caption.weight(.medium))
                        .foregroundStyle(Theme.secondary)
                }
                .accessibilityLabel(model.locale.localizedString(forCurrencyCode: code) ?? code)
            }
        }
    }

    private func move(_ offset: Int) {
        forward = offset > 0
        withAnimation(.snappy) { step = Step(rawValue: step.rawValue + offset) ?? step }
    }

    private func finish() {
        finishing = true
        Task {
            if model.settings.reminders { _ = await Notifications.authorize() }
            model.settings.onboarded = true
        }
    }
}
