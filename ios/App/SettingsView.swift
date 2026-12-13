import DuesCore
import SwiftUI
import UniformTypeIdentifiers
import UserNotifications

struct SettingsView: View {
    @Environment(AppModel.self) private var model
    @Environment(\.dismiss) private var dismiss
    @Environment(\.openURL) private var openURL
    @Environment(\.scenePhase) private var phase

    @State private var exporting = false
    @State private var importing = false
    @State private var blocked = false

    var body: some View {
        @Bindable var model = model
        let t = model.t
        NavigationStack {
            Form {
                Section {
                    LanguagePicker()
                    CurrencyPicker(selection: $model.settings.currency)
                    ThemePicker()
                }
                .listRowBackground(Theme.surface)
                Section {
                    ReminderFields()
                    if blocked && model.settings.reminders { blockedNote }
                }
                .listRowBackground(Theme.surface)
                Section {
                    Button(t("export"), systemImage: "square.and.arrow.up") { exporting = true }
                        .disabled(model.subscriptions.isEmpty)
                    Button(t("import"), systemImage: "square.and.arrow.down") { importing = true }
                } footer: {
                    Label(t("privacy"), systemImage: "lock.fill")
                        .font(Theme.note)
                }
                .listRowBackground(Theme.surface)
            }
            .themedList()
            .navigationTitle(t("settings"))
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .confirmationAction) {
                    Button(t("done")) { dismiss() }
                }
            }
        }
        .fileExporter(
            isPresented: $exporting,
            document: BackupDocument(data: (try? Backup.encode(model.subscriptions)) ?? Data()),
            contentType: .json,
            defaultFilename: "dues-\(model.today)"
        ) { result in
            if case .failure = result { model.notice = .init(key: "exportFailed") }
        }
        .fileImporter(isPresented: $importing, allowedContentTypes: [.json]) { result in
            if case .success(let url) = result { model.importBackup(from: url) }
        }
        .task(id: "\(model.settings.reminders) \(phase == .active)") {
            if model.settings.reminders { _ = await Notifications.authorize() }
            let status = await UNUserNotificationCenter.current().notificationSettings().authorizationStatus
            blocked = status == .denied
        }
        .noticeAlert(model)
    }
}

extension SettingsView {
    fileprivate var blockedNote: some View {
        HStack(spacing: Theme.Space.s) {
            Label(model.t("notificationsBlocked"), systemImage: "exclamationmark.circle.fill")
                .foregroundStyle(Theme.danger)
            Spacer()
            Button(model.t("openSystemSettings")) {
                openURL(URL(string: UIApplication.openNotificationSettingsURLString)!)
            }
            .fontWeight(.semibold)
            .buttonStyle(.borderless)
        }
        .font(Theme.note)
    }
}

private struct BackupDocument: FileDocument {
    static let readableContentTypes = [UTType.json]
    let data: Data

    init(data: Data) {
        self.data = data
    }

    init(configuration: ReadConfiguration) throws {
        data = configuration.file.regularFileContents ?? Data()
    }

    func fileWrapper(configuration: WriteConfiguration) throws -> FileWrapper {
        FileWrapper(regularFileWithContents: data)
    }
}
