import DuesCore
import SwiftUI

struct EditorView: View {
    private struct Cycle: Hashable {
        let unit: CycleUnit
        let every: Int
    }

    private static let presets = [
        Cycle(unit: .week, every: 1), Cycle(unit: .week, every: 2), Cycle(unit: .month, every: 1),
        Cycle(unit: .month, every: 3), Cycle(unit: .month, every: 6), Cycle(unit: .year, every: 1),
    ]

    @Environment(AppModel.self) private var model
    @Environment(\.dismiss) private var dismiss

    private let existing: Subscription?
    @State private var draft: Subscription
    @State private var amount: String
    @State private var date: Date
    @State private var custom: Bool
    @State private var choosingCategory = false
    @State private var confirmingDelete = false
    @FocusState private var nameFocused: Bool

    init(subscription: Subscription?, model: AppModel) {
        existing = subscription
        let draft = subscription ?? Subscription(name: "", amount: 0, currency: model.settings.currency, date: model.today)
        _draft = State(initialValue: draft)
        _date = State(initialValue: draft.date.localDate)
        _custom = State(initialValue: !Self.presets.contains(Cycle(unit: draft.unit, every: draft.every)))

        let separator = model.locale.decimalSeparator ?? "."
        let cents = draft.amount % 100
        _amount = State(initialValue: draft.amount == 0 ? ""
            : "\(draft.amount / 100)" + (cents == 0 ? "" : separator + String(format: "%02d", cents)))
    }

    private var result: Subscription? {
        let name = draft.name.trimmingCharacters(in: .whitespacesAndNewlines)
        guard !name.isEmpty, let amount = parseAmount(amount) else { return nil }
        var result = draft
        result.name = String(String.UnicodeScalarView(name.unicodeScalars.prefix(Limits.nameLength)))
        result.amount = amount
        result.date = Day(date)
        return result
    }

    /// `nil` stands for the custom interval.
    private var cycle: Binding<Cycle?> {
        Binding {
            custom ? nil : Cycle(unit: draft.unit, every: draft.every)
        } set: { choice in
            custom = choice == nil
            if let choice {
                draft.unit = choice.unit
                draft.every = choice.every
            }
        }
    }

    var body: some View {
        let t = model.t
        NavigationStack {
            Form {
                Section {
                    HStack(spacing: Theme.Space.m) {
                        categoryButton
                        TextField(t("name"), text: $draft.name)
                            .font(.headline)
                            .focused($nameFocused)
                    }
                    HStack {
                        TextField(t("amount"), text: $amount)
                            .font(.title2.weight(.semibold))
                            .keyboardType(.decimalPad)
                        Picker(t("currency"), selection: $draft.currency) {
                            ForEach(Limits.currencies, id: \.self) { Text(Currencies.label($0)).tag($0) }
                        }
                        .labelsHidden()
                    }
                }
                .listRowBackground(Theme.surface)

                Section {
                    Picker(t("repeat"), selection: cycle) {
                        ForEach(Self.presets, id: \.self) {
                            Text(model.cycle($0.unit, every: $0.every)).tag(Cycle?.some($0))
                        }
                        Text(t("custom")).tag(Cycle?.none)
                    }
                    if custom {
                        Picker(t("repeat"), selection: $draft.unit) {
                            ForEach(CycleUnit.allCases, id: \.self) { Text(t($0.rawValue)) }
                        }
                        .pickerStyle(.segmented)
                        Stepper(t("interval", ["n": String(draft.every)]), value: $draft.every, in: Limits.every)
                    }
                    DatePicker(t("paymentDate"), selection: $date, in: dateRange, displayedComponents: .date)
                }
                .listRowBackground(Theme.surface)

                if let existing {
                    Section {
                        Toggle(t("pause"), isOn: $draft.paused)
                        Button(t("delete"), role: .destructive) { confirmingDelete = true }
                            .foregroundStyle(Theme.danger)
                            .confirmationDialog(
                                t("deleteConfirm", ["name": existing.name]),
                                isPresented: $confirmingDelete, titleVisibility: .visible
                            ) {
                                Button(t("delete"), role: .destructive) {
                                    if model.delete(existing.id) { dismiss() }
                                }
                                Button(t("cancel"), role: .cancel) {}
                            }
                    }
                    .listRowBackground(Theme.surface)
                }
            }
            .themedList()
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .cancellationAction) {
                    Button(t("cancel")) { dismiss() }
                }
                ToolbarItem(placement: .confirmationAction) {
                    Button(t("save")) {
                        if let result, model.save(result) { dismiss() }
                    }
                    .disabled(result == nil)
                }
            }
        }
        .presentationDetents([.medium, .large])
        .onAppear { nameFocused = existing == nil }
        .noticeAlert(model)
    }

    private var categoryButton: some View {
        Button {
            choosingCategory = true
        } label: {
            CategoryTile(category: draft.category)
        }
        .buttonStyle(.plain)
        .accessibilityLabel("\(model.t("category")): \(model.t(draft.category.rawValue))")
        .popover(isPresented: $choosingCategory) {
            CategoryGrid(selection: $draft.category)
                .frame(width: 240)
                .padding(Theme.Space.m)
                .presentationCompactAdaptation(.popover)
                .environment(model)
        }
        .onChange(of: draft.category) { choosingCategory = false }
    }

    private var dateRange: ClosedRange<Date> {
        Day("1970-01-01")!.localDate...Day("2100-12-31")!.localDate
    }
}
