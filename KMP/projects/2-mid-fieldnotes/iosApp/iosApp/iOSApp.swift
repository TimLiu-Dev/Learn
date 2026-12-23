import BackgroundTasks
import Shared
import SwiftUI

@main
struct iOSApp: App {
    init() {
        IosPlatformKt.startApp()
    }

    var body: some Scene {
        WindowGroup {
            ComposeView().ignoresSafeArea()
        }
        // SwiftUI registers this identifier with BGTaskScheduler. It must also be listed in Info.plist.
        .backgroundTask(.appRefresh("dev.fieldnotes.refresh")) {
            _ = try? await IosPlatformKt.runBackgroundSync()
        }
    }
}

struct ComposeView: UIViewControllerRepresentable {
    func makeUIViewController(context: Context) -> UIViewController {
        IosPlatformKt.MainViewController()
    }

    func updateUIViewController(_ controller: UIViewController, context: Context) {}
}
