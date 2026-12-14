import Foundation

struct HeapSnapshot {
    let objectSizes: [String: Int]          // objectID -> dirty bytes
    let strongReferences: [String: [String]] // ownerID -> [retainedTargetIDs]
}

enum MemoryGraphProfiler {
    // TODO: 1. In ARC (unlike JVM tracing GC!), an object stays alive even after becoming unreachable
    // from `activeRootIDs` IF a strong retain cycle keeps its reference count > 0!
    // Perform BFS/DFS starting from `activeRootIDs` over `snapshot.strongReferences`.
    // Return sorted IDs of all objects in `snapshot.objectSizes.keys` that are NOT reachable from `activeRootIDs`!
    static func unreachableLeakedObjects(
        in snapshot: HeapSnapshot,
        activeRootIDs: Set<String>
    ) -> [String] {
        fatalError("TODO: Implement unreachable ARC cycle leak finder")
    }

    // TODO: 2. Given consecutive Allocations Generations (Heapshot byte totals after push+pop navigation loops),
    // return true if EVERY generation strictly increased by >= `minSlopeBytes` (classic steady memory leak!).
    static func hasMonotonicHeapshotLeak(generationBytes: [Int], minSlopeBytes: Int) -> Bool {
        fatalError("TODO: Implement Heapshot monotonic growth detector")
    }
}

func runTests() {
    print("🧪 Running Instruments Memory Graph & Heapshot Verification Tests...")
    let snap = HeapSnapshot(
        objectSizes: ["Window": 512, "HomeVC": 1024, "DetailVC": 2048, "ClosureBox": 256],
        strongReferences: [
            "Window": ["HomeVC"],
            "HomeVC": [],
            "DetailVC": ["ClosureBox"],  // Popped off nav stack, but DetailVC <-> ClosureBox retain each other!
            "ClosureBox": ["DetailVC"]
        ]
    )
    let leaked = MemoryGraphProfiler.unreachableLeakedObjects(in: snap, activeRootIDs: ["Window"])
    assert(leaked == ["ClosureBox", "DetailVC"], "Test 1 Failed: Expected leaked cycle ['ClosureBox', 'DetailVC'], got \(leaked)")

    assert(
        MemoryGraphProfiler.hasMonotonicHeapshotLeak(generationBytes: [10_000, 14_500, 19_200, 24_000], minSlopeBytes: 4_000) == true,
        "Test 2 Failed: Steady +4KB/push-pop growth must flag leak"
    )
    assert(
        MemoryGraphProfiler.hasMonotonicHeapshotLeak(generationBytes: [10_000, 15_000, 10_200], minSlopeBytes: 4_000) == false,
        "Test 3 Failed: Reclaimed memory must not flag leak"
    )
    print("  ✅ Challenge Passed: ARC retain-cycle leak finder & Heapshot growth analyzer verified!")
}
runTests()
