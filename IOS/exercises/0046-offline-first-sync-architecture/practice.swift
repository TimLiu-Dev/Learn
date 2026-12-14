import Foundation

enum CausalOrdering: Equatable, Sendable {
    case equal
    case happenedBefore
    case happenedAfter
    case concurrentConflict
}

struct VectorClock: Equatable, Sendable {
    var versions: [String: Int] // deviceID -> logical counter

    mutating func tick(deviceID: String) {
        versions[deviceID, default: 0] += 1
    }

    // TODO: 1. Compare `self` against `other` across the union of all deviceID keys (missing key == 0):
    // - .equal if every counter is identical
    // - .happenedBefore if self[k] <= other[k] for all k AND strictly < for at least one k
    // - .happenedAfter if self[k] >= other[k] for all k AND strictly > for at least one k
    // - .concurrentConflict if self has at least one counter > other AND at least one counter < other!
    func compare(to other: VectorClock) -> CausalOrdering {
        fatalError("TODO: Implement VectorClock causal ordering")
    }

    // TODO: 2. Return a merged VectorClock taking `max(self[k], other[k])` for every key in the union
    func merged(with other: VectorClock) -> VectorClock {
        fatalError("TODO: Implement VectorClock element-wise max merge")
    }
}

func runTests() {
    print("🧪 Running Causal Vector Clock Sync Verification Tests...")
    var iphone = VectorClock(versions: ["iphone": 1, "ipad": 1])
    var ipad = iphone

    iphone.tick(deviceID: "iphone") // [iphone: 2, ipad: 1]
    assert(ipad.compare(to: iphone) == .happenedBefore, "Test 1 Failed")
    assert(iphone.compare(to: ipad) == .happenedAfter, "Test 2 Failed")

    // iPad edits offline before receiving iPhone's edit -> true split-brain conflict!
    ipad.tick(deviceID: "ipad")     // [iphone: 1, ipad: 2]
    assert(iphone.compare(to: ipad) == .concurrentConflict, "Test 3 Failed: Offline edits on both devices must flag conflict!")

    let resolved = iphone.merged(with: ipad)
    assert(resolved.versions == ["iphone": 2, "ipad": 2], "Test 4 Failed: Merged clock must dominate both branches")
    print("  ✅ Challenge Passed: Causal Vector Clock split-brain detection & merge verified!")
}
runTests()
