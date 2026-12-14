import Foundation

final class DeinitTracker {
    private(set) var deinitCount = 0
    private(set) var workExecutedCount = 0
    func recordWork() { workExecutedCount += 1 }
    func recordDeinit() { deinitCount += 1 }
}

final class WorkerSession {
    let id: String
    let tracker: DeinitTracker
    var completionHandler: (() -> Void)?

    init(id: String, tracker: DeinitTracker) {
        self.id = id
        self.tracker = tracker
        // TODO: Fix retain cycle using [weak self] capture list and guard let self
        self.completionHandler = {
            self.performWork()
        }
    }

    func performWork() {
        tracker.recordWork()
    }

    deinit {
        tracker.recordDeinit()
    }
}

func runTests() {
    print("🧪 Running ARC & Memory Safety Verification Tests...")
    let tracker = DeinitTracker()
    do {
        let session = WorkerSession(id: "sess_42", tracker: tracker)
        session.completionHandler?()
        assert(tracker.workExecutedCount == 1, "Test 1 Failed: Work closure did not execute while alive")
        assert(tracker.deinitCount == 0, "Test 2 Failed: Premature deallocation while strong reference held")
    }
    assert(tracker.deinitCount == 1, "Test 3 Failed: WorkerSession leaked due to strong closure retain cycle!")
    print("  ✅ Challenge Passed: Retain cycle broken; deterministic ARC teardown verified!")
}
runTests()
