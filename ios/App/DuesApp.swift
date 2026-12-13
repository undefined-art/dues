import SwiftUI

@main
struct DuesApp: App {
    @State private var model = AppModel()
    @Environment(\.scenePhase) private var phase

    var body: some Scene {
        WindowGroup {
            Group {
                if model.settings.onboarded {
                    HomeView()
                } else {
                    WizardView()
                }
            }
            .environment(model)
            .environment(\.locale, model.locale)
            .tint(Theme.accent)
            .fontDesign(.rounded)
            .onChange(of: phase, initial: true) { _, phase in
                if phase == .active { model.refresh() }
            }
            .onReceive(NotificationCenter.default.publisher(for: UIApplication.significantTimeChangeNotification)) { _ in
                model.refresh()
            }
        }
    }
}

extension View {
    /// Attach to whichever screen is on top, so the alert is not hidden behind a sheet.
    func noticeAlert(_ model: AppModel, isActive: Bool = true) -> some View {
        alert(
            model.notice.map { model.t($0.key, $0.arguments) } ?? "",
            isPresented: Binding(
                get: { isActive && model.notice != nil },
                set: { if !$0 { model.notice = nil } })
        ) {
            Button("OK", role: .cancel) {}
        }
    }
}
