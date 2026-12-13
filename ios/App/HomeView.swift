import DuesCore
import SwiftUI

struct HomeView: View {
    private enum Sheet: Identifiable {
        case settings
        case editor(Subscription?)

        var id: String {
            switch self {
            case .settings: "settings"
            case .editor(let subscription): subscription?.id ?? "new"
            }
        }
    }

    @Environment(AppModel.self) private var model
    @State private var sheet: Sheet?

    var body: some View {
        let t = model.t
        let active = model.subscriptions
            .filter { !$0.paused }
            .map { ($0, $0.nextPayment(from: model.today)) }
            .sorted { ($0.1, $0.0.name) < ($1.1, $1.0.name) }
        let paused = model.subscriptions.filter(\.paused).sorted { $0.name < $1.name }

        NavigationStack {
            Group {
                if model.subscriptions.isEmpty {
                    empty
                } else {
                    List {
                        if !active.isEmpty {
                            Section {
                                SummaryCard()
                                    .listRowBackground(Color.clear)
                                    .listRowInsets(EdgeInsets())
                            }
                        }
                        Section {
                            ForEach(active, id: \.0.id) { subscription, next in
                                row(
                                    subscription, detail: detail(subscription, next: next),
                                    soon: model.today.days(until: next) <= 3)
                            }
                        }
                        if !paused.isEmpty {
                            Section(t("paused")) {
                                ForEach(paused) { subscription in
                                    row(subscription, detail: cycle(subscription), soon: false)
                                        .opacity(0.55)
                                }
                            }
                        }
                    }
                    .contentMargins(.top, Theme.Space.s, for: .scrollContent)
                    .contentMargins(.bottom, 88, for: .scrollContent)
                    .overlay(alignment: .bottomTrailing) { addButton }
                }
            }
            .frame(maxWidth: .infinity, maxHeight: .infinity)
            .background(Theme.background)
            .scrollContentBackground(.hidden)
            .safeAreaInset(edge: .top, spacing: 0) { header }
            .toolbar(.hidden, for: .navigationBar)
        }
        .sheet(item: $sheet) { sheet in
            Group {
                switch sheet {
                case .settings: SettingsView()
                case .editor(let subscription): EditorView(subscription: subscription, model: model)
                }
            }
            .environment(model)
            .environment(\.locale, model.locale)
            .tint(Theme.accent)
            .fontDesign(.rounded)
        }
        .noticeAlert(model, isActive: sheet == nil)
    }

    private var header: some View {
        HStack(spacing: Theme.Space.m) {
            Mark(size: 34)
            Text(model.t("appName"))
                .font(Theme.title)
                .accessibilityAddTraits(.isHeader)
            Spacer()
            Button {
                sheet = .settings
            } label: {
                Image(systemName: "gearshape")
                    .font(.body.weight(.semibold))
                    .frame(width: 44, height: 44)
                    .background(Theme.surface, in: Circle())
            }
            .accessibilityLabel(model.t("settings"))
        }
        .padding(.horizontal, Theme.Space.l)
        .padding(.vertical, Theme.Space.s)
        .background(Theme.background)
    }

    private var addButton: some View {
        Button {
            sheet = .editor(nil)
        } label: {
            Image(systemName: "plus")
                .font(.title2.weight(.semibold))
                .foregroundStyle(Theme.onAccent)
                .frame(width: 60, height: 60)
                .background(Theme.accent, in: Circle())
                .shadow(color: .black.opacity(0.18), radius: 10, y: 4)
        }
        .accessibilityLabel(model.t("add"))
        .padding(Theme.Space.xl)
    }

    private var empty: some View {
        VStack(spacing: Theme.Space.xl) {
            MarkCluster()
            VStack(spacing: Theme.Space.s) {
                Text(model.t("emptyTitle"))
                    .font(Theme.title)
                Text(model.t("emptyHint"))
                    .foregroundStyle(Theme.secondary)
            }
            .multilineTextAlignment(.center)
            Button(model.t("add"), systemImage: "plus") { sheet = .editor(nil) }
                .buttonStyle(PillButtonStyle())
        }
        .padding(Theme.Space.xl)
    }

    private func row(_ subscription: Subscription, detail: String, soon: Bool) -> some View {
        Button {
            sheet = .editor(subscription)
        } label: {
            HStack(spacing: Theme.Space.m) {
                CategoryTile(category: subscription.category)
                VStack(alignment: .leading, spacing: 2) {
                    Text(subscription.name)
                        .font(.body.weight(.semibold))
                        .lineLimit(1)
                    Text(detail)
                        .font(.subheadline)
                        .foregroundStyle(soon ? Theme.accent : Theme.secondary)
                }
                Spacer()
                Text(model.money(subscription.amount, subscription.currency))
                    .font(.body.weight(.semibold))
                    .monospacedDigit()
                    .fixedSize()
            }
            .contentShape(Rectangle())
        }
        .buttonStyle(.plain)
        .listRowBackground(Theme.surface)
    }

    private func relative(_ day: Day) -> String {
        switch model.today.days(until: day) {
        case 0: model.t("today")
        case 1: model.t("tomorrow")
        case 2...30: model.t("inDays", ["n": String(model.today.days(until: day))])
        default: model.date(day)
        }
    }

    /// Monthly is the norm, so only other cycles are spelled out.
    private func detail(_ subscription: Subscription, next: Day) -> String {
        subscription.unit == .month && subscription.every == 1
            ? relative(next) : "\(relative(next)) · \(cycle(subscription))"
    }

    private func cycle(_ subscription: Subscription) -> String {
        model.cycle(subscription.unit, every: subscription.every)
    }
}
