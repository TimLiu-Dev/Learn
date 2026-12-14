import Foundation
import Observation
import Synchronization

struct IncidentMutation: Equatable, Sendable {
    let id: String
    let title: String
    let vectorVersion: Int
}

final class PulseTelemetry: Sendable {
    private let syncedCounters = Mutex<[String: Int]>([:])

    func recordEvent(_ name: String) {
        syncedCounters.withLock { $0[name, default: 0] += 1 }
    }

    func count(for name: String) -> Int {
        syncedCounters.withLock { $0[name, default: 0] }
    }
}

actor PulseFlowSyncActor {
    private var outbox: [IncidentMutation] = []
    private let telemetry: PulseTelemetry

    init(telemetry: PulseTelemetry) {
        self.telemetry = telemetry
    }

    func enqueue(_ mutation: IncidentMutation) {
        outbox.append(mutation)
        telemetry.recordEvent("outbox.enqueued")
    }

    func pendingCount() -> Int { outbox.count }

    // TODO: 1. Snapshot current `outbox` and clear `self.outbox` BEFORE awaiting `upload` (actor reentrancy defense!).
    // For each mutation:
    //   - If `await upload(mutation)` returns `true`, call `telemetry.recordEvent("outbox.synced")` and append to synced list.
    //   - If `false`, call `telemetry.recordEvent("outbox.retry_queued")` and re-insert into `self.outbox`!
    // Return all successfully synced mutations!
    func flushOutbox(upload: @Sendable (IncidentMutation) async -> Bool) async -> [IncidentMutation] {
        fatalError("TODO: Implement reentrancy-safe actor outbox flush")
    }
}

@Observable
@MainActor
final class PulseDashboardStore {
    private(set) var syncedTitles: [String] = []
    private(set) var pendingBadgeCount: Int = 0

    // TODO: 2. Flush `syncActor` using `upload`, append synced titles into `syncedTitles`,
    // and update `pendingBadgeCount = await syncActor.pendingCount()`!
    func performSyncCycle(
        using syncActor: PulseFlowSyncActor,
        upload: @escaping @Sendable (IncidentMutation) async -> Bool
    ) async {
        fatalError("TODO: Implement @MainActor @Observable dashboard sync reducer")
    }
}

@MainActor
func runTests() async {
    print("🧪 Running PulseFlow Enterprise End-to-End Architecture Verification...")
    let telemetry = PulseTelemetry()
    let syncActor = PulseFlowSyncActor(telemetry: telemetry)
    let store = PulseDashboardStore()

    await syncActor.enqueue(IncidentMutation(id: "inc_1", title: "API Latency Spike", vectorVersion: 1))
    await syncActor.enqueue(IncidentMutation(id: "inc_2", title: "Transient Flaky Node", vectorVersion: 1))
    await syncActor.enqueue(IncidentMutation(id: "inc_3", title: "Jetsam Recovery OK", vectorVersion: 2))

    // First cycle: inc_2 fails network upload; inc_1 and inc_3 succeed!
    await store.performSyncCycle(using: syncActor) { mutation in
        mutation.id != "inc_2"
    }

    assert(store.syncedTitles == ["API Latency Spike", "Jetsam Recovery OK"], "Test 1 Failed: Got \(store.syncedTitles)")
    assert(store.pendingBadgeCount == 1, "Test 2 Failed: Failed mutation inc_2 must remain queued in outbox")
    assert(telemetry.count(for: "outbox.synced") == 2, "Test 3 Failed")
    assert(telemetry.count(for: "outbox.retry_queued") == 1, "Test 4 Failed")

    // Second cycle: network recovers -> inc_2 flushes cleanly!
    await store.performSyncCycle(using: syncActor) { _ in true }
    assert(store.pendingBadgeCount == 0, "Test 5 Failed: Outbox should be empty after retry")
    assert(store.syncedTitles.count == 3, "Test 6 Failed")
    print("  ✅ Challenge Passed: PulseFlow Enterprise Actor + Mutex + @Observable pipeline verified!")
}
await runTests()
