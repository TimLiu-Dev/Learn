import Foundation

struct WidgetSnapshotEntry: Equatable, Sendable {
    let timestampEpoch: Int
    let estimatedFootprintBytes: Int
}

enum WidgetPlannerError: Error, Equatable {
    case exceedsExtensionMemoryCeiling
}

enum WidgetTimelinePlanner {
    static let maxSafeBytes = 25 * 1024 * 1024 // 25MB safety margin below 30MB Widget Jetsam kill

    // TODO:
    // 1. If `perEntryBytes > maxSafeBytes`, throw `WidgetPlannerError.exceedsExtensionMemoryCeiling`
    // 2. Clamp `intervalSeconds = max(900, requestedIntervalSeconds)` (Apple's 15-min minimum budget rule)
    // 3. Clamp `safeCount = min(max(0, count), 24)` and generate `safeCount` entries starting at `startEpoch`,
    //    spaced by `intervalSeconds`!
    static func generateSchedule(
        startEpoch: Int,
        requestedIntervalSeconds: Int,
        count: Int,
        perEntryBytes: Int
    ) throws -> [WidgetSnapshotEntry] {
        fatalError("TODO: Implement WidgetKit budget & memory-safe timeline generator")
    }
}

func runTests() throws {
    print("🧪 Running WidgetKit Timeline & 30MB Jetsam Guard Verification Tests...")
    // Requesting aggressive 60s refresh MUST clamp to 900s (15 min)
    let entries = try WidgetTimelinePlanner.generateSchedule(
        startEpoch: 1_000,
        requestedIntervalSeconds: 60,
        count: 3,
        perEntryBytes: 2 * 1024 * 1024
    )
    assert(entries.map(\.timestampEpoch) == [1_000, 1_900, 2_800], "Test 1 Failed: Must clamp interval to >= 900s")

    var caughtOOM = false
    do {
        _ = try WidgetTimelinePlanner.generateSchedule(
            startEpoch: 1_000,
            requestedIntervalSeconds: 900,
            count: 2,
            perEntryBytes: 28 * 1024 * 1024
        )
    } catch WidgetPlannerError.exceedsExtensionMemoryCeiling {
        caughtOOM = true
    }
    assert(caughtOOM, "Test 2 Failed: Uncompressed images >25MB will crash Widget extension!")
    print("  ✅ Challenge Passed: WidgetKit reload throttling & extension memory guard verified!")
}
try runTests()
