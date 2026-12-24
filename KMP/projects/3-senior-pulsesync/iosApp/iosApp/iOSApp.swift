import PulseSdk
import SwiftUI

@main
struct iOSApp: App {
    @State private var model = IncidentsModel()

    var body: some Scene {
        WindowGroup { IncidentsView(model: model) }
    }
}

/// The only file that knows the shared code is written in Kotlin.
@MainActor @Observable
final class IncidentsModel {
    private(set) var state: IncidentsState
    @ObservationIgnored private let sdk: PulseSdk
    @ObservationIgnored private var subscription: PulseSubscription?

    init() {
        let sdk = PulseSdk.companion.demo()
        self.sdk = sdk
        state = sdk.incidents.currentState
    }

    func start() {
        guard subscription == nil else { return }
        // weak: otherwise the subscription keeps this model alive for ever.
        subscription = sdk.incidents.observe { [weak self] newState in
            // The SDK promises to call on the main thread.
            MainActor.assumeIsolated { self?.state = newState }
        }
    }

    func stop() {
        subscription?.cancel()
        subscription = nil
    }

    func acknowledge(_ id: String) { sdk.incidents.acknowledge(id: id) }
    func dismissError() { sdk.incidents.dismissError() }
}

struct IncidentsView: View {
    let model: IncidentsModel

    var body: some View {
        NavigationStack {
            List(model.state.rows, id: \.incident.id) { row in
                HStack {
                    VStack(alignment: .leading) {
                        Text(row.incident.title).font(.headline)
                        Text("\(row.incident.severity.name) / \(row.incident.status.name)")
                            .font(.subheadline).foregroundStyle(.secondary)
                    }
                    Spacer()
                    if row.isSaving {
                        ProgressView()
                    } else if row.incident.status == .open {
                        Button("Acknowledge") { model.acknowledge(row.incident.id) }
                            .buttonStyle(.borderedProminent)
                    }
                }
            }
            .navigationTitle("Incidents")
            .safeAreaInset(edge: .bottom) {
                if !model.state.isLive {
                    Text("Not live. This list may be old.").padding(8)
                }
            }
            .alert("Could not acknowledge", isPresented: .constant(model.state.failedId != nil)) {
                Button("OK") { model.dismissError() }
            }
        }
        .onAppear { model.start() }
        .onDisappear { model.stop() }
    }
}
