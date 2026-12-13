import DuesCore
import SwiftUI

/// Monthly spending, where it goes, and what is due within 30 days.
struct SummaryCard: View {
    @Environment(AppModel.self) private var model

    var body: some View {
        let all = totals(of: model.subscriptions)

        VStack(alignment: .leading, spacing: Theme.Space.l) {
            if let main = all.first {
                headline(main)
                split(shares(of: model.subscriptions, currency: main.currency))
            }
            ForEach(all.dropFirst(), id: \.currency) { total in
                Text("+ \(model.money(total.monthly, total.currency)) \(model.t("perMonth"))")
                    .font(.subheadline.weight(.semibold))
            }
            Divider()
            due
        }
        .padding(Theme.Space.l)
        .background(Theme.surface, in: RoundedRectangle(cornerRadius: 24, style: .continuous))
    }

    private func headline(_ total: Total) -> some View {
        VStack(alignment: .leading, spacing: 2) {
            Text(model.t("perMonth"))
                .font(.subheadline)
                .foregroundStyle(Theme.secondary)
            Text(model.money(total.monthly, total.currency))
                .font(Theme.total)
                .contentTransition(.numericText())
                .lineLimit(1)
                .minimumScaleFactor(0.6)
            Text(model.t("perYear", ["amount": model.money(total.yearly, total.currency)]))
                .font(Theme.note)
                .foregroundStyle(Theme.secondary)
        }
        .accessibilityElement(children: .combine)
    }

    /// A bar split by category, with the largest ones named by their icon.
    private func split(_ shares: [Share]) -> some View {
        VStack(alignment: .leading, spacing: Theme.Space.m) {
            GeometryReader { proxy in
                let gap: CGFloat = 3
                let width = proxy.size.width - gap * CGFloat(shares.count - 1)
                HStack(spacing: gap) {
                    ForEach(shares, id: \.category) { share in
                        Capsule()
                            .fill(share.category.color)
                            .frame(width: max(0, width * share.fraction))
                    }
                }
            }
            .frame(height: 10)
            .accessibilityHidden(true)

            HStack(spacing: Theme.Space.l) {
                ForEach(shares.prefix(4), id: \.category) { share in
                    HStack(spacing: 6) {
                        CategoryTile(category: share.category, size: 22)
                        Text(share.fraction.formatted(.percent.precision(.fractionLength(0)).locale(model.locale)))
                            .font(Theme.note.weight(.semibold))
                    }
                    .accessibilityElement(children: .ignore)
                    .accessibilityLabel(
                        "\(model.t(share.category.rawValue)) \(share.fraction.formatted(.percent.precision(.fractionLength(0))))")
                }
            }
        }
    }

    private var due: some View {
        var sums: [String: Int] = [:]
        for payment in payments(of: model.subscriptions, from: model.today, days: 30) {
            sums[payment.subscription.currency, default: 0] += payment.subscription.amount
        }
        let text = sums.isEmpty
            ? model.money(0, model.settings.currency)
            : sums.sorted { $0.value > $1.value }.map { model.money($0.value, $0.key) }.joined(separator: " + ")

        return HStack(alignment: .firstTextBaseline) {
            HStack(spacing: 6) {
                Image(systemName: "calendar")
                Text(model.t("next30"))
            }
            .foregroundStyle(Theme.secondary)
            Spacer()
            Text(text)
                .fontWeight(.semibold)
                .multilineTextAlignment(.trailing)
        }
        .font(.subheadline)
        .accessibilityElement(children: .combine)
    }
}
