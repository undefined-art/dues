import SwiftUI

/// Design tokens. Mirrored in the Android `Theme.kt`; see `docs/design-system.md`.
enum Theme {
    static let background = Color(light: 0xF4F4F6, dark: 0x000000)
    static let surface = Color(light: 0xFFFFFF, dark: 0x1C1C1E)
    static let secondary = Color(light: 0x66666B, dark: 0x9E9EA4)
    static let accent = Color(light: 0x1F6F5C, dark: 0x5CC2A5)
    static let onAccent = Color(light: 0xFFFFFF, dark: 0x08231C)
    static let danger = Color(light: 0xB3261E, dark: 0xFF6B61)
    /// The brand fill behind the mark and in previews.
    static let card = Color(light: 0x1F6F5C, dark: 0x174A3D)

    enum Space {
        static let xs: CGFloat = 4
        static let s: CGFloat = 8
        static let m: CGFloat = 12
        static let l: CGFloat = 16
        static let xl: CGFloat = 24
    }

    static let radius: CGFloat = 16

    static let total = Font.system(.largeTitle, design: .rounded).weight(.bold).monospacedDigit()
    static let title = Font.title2.weight(.bold)
    /// Secondary explanations; small, but never lighter than `secondary`.
    static let note = Font.footnote
}

private extension Color {
    init(light: UInt32, dark: UInt32) {
        self.init(uiColor: UIColor { traits in
            let value = traits.userInterfaceStyle == .dark ? dark : light
            return UIColor(
                red: CGFloat(value >> 16 & 0xFF) / 255,
                green: CGFloat(value >> 8 & 0xFF) / 255,
                blue: CGFloat(value & 0xFF) / 255,
                alpha: 1)
        })
    }
}

/// A compact capsule sized to its label.
struct PillButtonStyle: ButtonStyle {
    func makeBody(configuration: Configuration) -> some View {
        configuration.label
            .font(.headline)
            .padding(.horizontal, Theme.Space.xl)
            .frame(minHeight: 48)
            .foregroundStyle(Theme.onAccent)
            .background(Theme.accent, in: Capsule())
            .scaleEffect(configuration.isPressed ? 0.96 : 1)
            .animation(.snappy(duration: 0.15), value: configuration.isPressed)
    }
}

extension View {
    func themedList() -> some View {
        listSectionSpacing(Theme.Space.l).scrollContentBackground(.hidden).background(Theme.background)
    }
}
