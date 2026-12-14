import Foundation
import Observation
import Synchronization

// TODO: 1. Apply @Observable to MetricsDashboardModel
// TODO: 2. Mark `internalTelemetryBuffer` with @ObservationIgnored so appending raw samples does NOT invalidate UI!
final class MetricsDashboardModel {
    var activeIncidentCount: Int = 0
    var unrelatedBannerTitle: String = "Healthy"
    var internalTelemetryBuffer: [Double] = []
}

// TODO: 3. Use `withObservationTracking` to read `model.activeIncidentCount`, returning its current value,
// and invoke `onInvalidate()` inside the `onChange:` closure when that specific property mutates.
func observeActiveIncidents(
    model: MetricsDashboardModel,
    onInvalidate: @escaping @Sendable () -> Void
) -> Int {
    fatalError("TODO: Implement withObservationTracking read & onChange")
}

func runTests() {
    print("🧪 Running Real Apple Observation Framework Verification Tests...")
    let model = MetricsDashboardModel()
    let renderInvalidations = Mutex(0)

    let initial = observeActiveIncidents(model: model) {
        renderInvalidations.withLock { $0 += 1 }
    }
    assert(initial == 0, "Test 1 Failed")

    // Mutating @ObservationIgnored buffer + unread property MUST NOT invalidate view!
    model.internalTelemetryBuffer.append(98.6)
    model.unrelatedBannerTitle = "Degraded"
    assert(renderInvalidations.withLock { $0 } == 0, "Test 2 Failed: Unread or @ObservationIgnored property caused spurious invalidation!")

    // Mutating the exact read property MUST fire onChange once!
    model.activeIncidentCount = 3
    assert(renderInvalidations.withLock { $0 } == 1, "Test 3 Failed: Mutating tracked property did not fire invalidation!")
    print("  ✅ Challenge Passed: Real @Observable field-level tracking & @ObservationIgnored verified!")
}
runTests()
