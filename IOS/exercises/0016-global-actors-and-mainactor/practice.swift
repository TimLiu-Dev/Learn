import Foundation

// TODO: 1. Annotate TelemetryStorageActor with @globalActor and provide `static let shared = StorageActor()`
struct TelemetryStorageActor {
    actor StorageActor {}
    static let shared = StorageActor()
}

// TODO: 2. Isolate TelemetryBuffer to @TelemetryStorageActor
final class TelemetryBuffer {
    private var events: [String] = []
    func append(_ event: String) { events.append(event) }
    func snapshotCount() -> Int { events.count }
}

@MainActor
final class DashboardPresenter {
    private(set) var badgeText: String = "0 events"

    // TODO: 3. Await buffer.snapshotCount() across global-actor domains and update badgeText = "<count> events"
    func refreshCount(from buffer: TelemetryBuffer) async {
        fatalError("TODO: Implement cross-global-actor refreshCount")
    }
}

func runTests() async {
    print("🧪 Running Global Actors & MainActor Verification Tests...")
    let buffer = await TelemetryBuffer()
    await withTaskGroup(of: Void.self) { group in
        for idx in 1...25 {
            group.addTask {
                await buffer.append("metric_\(idx)")
            }
        }
    }

    let presenter = await DashboardPresenter()
    await presenter.refreshCount(from: buffer)
    let text = await presenter.badgeText
    assert(text == "25 events", "Test Failed: Expected '25 events', got '\(text)'")
    print("  ✅ Challenge Passed: Custom @globalActor serialization & @MainActor UI hopping verified!")
}
await runTests()
