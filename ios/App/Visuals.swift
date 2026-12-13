import DuesCore
import SwiftUI

extension DuesCore.Category {
    var symbol: String {
        switch self {
        case .video: "play.tv.fill"
        case .music: "music.note"
        case .cloud: "cloud.fill"
        case .game: "gamecontroller.fill"
        case .fitness: "dumbbell.fill"
        case .news: "newspaper.fill"
        case .phone: "antenna.radiowaves.left.and.right"
        case .home: "house.fill"
        case .tools: "wrench.and.screwdriver.fill"
        case .learn: "graduationcap.fill"
        case .shop: "bag.fill"
        case .other: "arrow.triangle.2.circlepath"
        }
    }

    /// Mirrored in the Android `Visuals.kt`.
    var color: Color {
        let value: UInt32 = switch self {
        case .video: 0xD1483E
        case .music: 0xC2417A
        case .cloud: 0x3377BF
        case .game: 0x7459C0
        case .fitness: 0xC75A14
        case .news: 0x5D6B75
        case .phone: 0x2E8B57
        case .home: 0x8F6B36
        case .tools: 0x46556E
        case .learn: 0x177F8E
        case .shop: 0x9E4C9E
        case .other: 0x1F6F5C
        }
        return Color(
            red: Double(value >> 16 & 0xFF) / 255, green: Double(value >> 8 & 0xFF) / 255,
            blue: Double(value & 0xFF) / 255)
    }
}

enum Currencies {
    static func symbol(_ code: String) -> String {
        [
            "EUR": "€", "USD": "$", "RUB": "₽", "PLN": "zł", "GBP": "£", "CHF": "Fr", "UAH": "₴",
            "BYN": "Br", "KZT": "₸", "CZK": "Kč", "SEK": "kr", "NOK": "kr", "DKK": "kr", "TRY": "₺",
        ][code] ?? code
    }

    /// Short enough for any language: the code and its sign.
    static func label(_ code: String) -> String {
        "\(code) · \(symbol(code))"
    }
}

struct CategoryTile: View {
    let category: DuesCore.Category
    var size: CGFloat = 44

    var body: some View {
        Image(systemName: category.symbol)
            .font(.system(size: size * 0.44, weight: .semibold))
            .foregroundStyle(.white)
            .frame(width: size, height: size)
            .background(category.color.gradient, in: RoundedRectangle(cornerRadius: size * 0.3, style: .continuous))
            .accessibilityHidden(true)
    }
}

/// The app's mark: one billing cycle and the day it comes due.
struct Mark: View {
    var size: CGFloat

    var body: some View {
        ZStack {
            RoundedRectangle(cornerRadius: size * 0.28, style: .continuous)
                .fill(Theme.card.gradient)
            Circle()
                .trim(from: 0, to: 0.75)
                .stroke(.white, style: StrokeStyle(lineWidth: size * 0.09, lineCap: .round))
                .frame(width: size * 0.5, height: size * 0.5)
            Circle()
                .fill(.white)
                .frame(width: size * 0.15, height: size * 0.15)
                .offset(x: size * 0.177, y: -size * 0.177)
        }
        .frame(width: size, height: size)
        .accessibilityHidden(true)
    }
}

/// The mark surrounded by the kinds of things people subscribe to.
struct MarkCluster: View {
    private let satellites: [(DuesCore.Category, x: CGFloat, y: CGFloat, size: CGFloat, angle: Double)] = [
        (.video, -112, -38, 50, -10), (.music, -74, 44, 42, 8), (.cloud, -148, 30, 34, -6),
        (.game, 108, -46, 44, 9), (.fitness, 80, 42, 50, -7), (.news, 150, 18, 34, 12),
    ]

    var body: some View {
        ZStack {
            Mark(size: 96)
            ForEach(satellites, id: \.0) { item in
                CategoryTile(category: item.0, size: item.size)
                    .rotationEffect(.degrees(item.angle))
                    .offset(x: item.x, y: item.y)
            }
        }
        .frame(maxWidth: .infinity, minHeight: 148)
        .accessibilityHidden(true)
    }
}

struct CategoryGrid: View {
    @Environment(AppModel.self) private var model
    @Binding var selection: DuesCore.Category

    var body: some View {
        LazyVGrid(columns: Array(repeating: GridItem(.flexible()), count: 4), spacing: Theme.Space.m) {
            ForEach(DuesCore.Category.allCases, id: \.self) { category in
                Button {
                    selection = category
                } label: {
                    CategoryTile(category: category, size: 40)
                        .padding(3)
                        .overlay(
                            RoundedRectangle(cornerRadius: 15, style: .continuous)
                                .stroke(category.color, lineWidth: selection == category ? 2 : 0))
                }
                .buttonStyle(.plain)
                .accessibilityLabel(model.t(category.rawValue))
                .accessibilityAddTraits(selection == category ? .isSelected : [])
            }
        }
        .padding(.vertical, Theme.Space.xs)
        .sensoryFeedback(.selection, trigger: selection)
    }
}
