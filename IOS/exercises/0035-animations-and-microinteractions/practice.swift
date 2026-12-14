import Foundation

enum SpringDetentSolver {
    // Apple WWDC Fluid Interfaces projection formula:
    // projectedOffset = currentOffset + (velocityPointsPerSec * decelerationFactor)
    // where decelerationFactor = 0.15 for snappy sheet/PiP flicks.
    static func projectedEndOffset(
        currentOffset: Double,
        velocityPointsPerSec: Double,
        decelerationFactor: Double = 0.15
    ) -> Double {
        // TODO: Compute projected resting offset from momentum
        fatalError("TODO: Implement projectedEndOffset")
    }

    // TODO: Project the end offset using projectedEndOffset, then return the detent in `detents`
    // with the minimum absolute distance `abs(detent - projected)`. Return currentOffset if detents is empty.
    static func targetDetent(
        currentOffset: Double,
        velocityPointsPerSec: Double,
        detents: [Double]
    ) -> Double {
        fatalError("TODO: Implement targetDetent")
    }
}

func runTests() {
    print("🧪 Running Fluid Spring Momentum Projection Verification Tests...")
    let detents = [120.0, 420.0, 760.0] // Collapsed, Half, Expanded sheet heights

    // Slow release near 160 -> stays at 120
    let snapCollapsed = SpringDetentSolver.targetDetent(currentOffset: 160, velocityPointsPerSec: 50, detents: detents)
    assert(snapCollapsed == 120.0, "Test 1 Failed: Expected 120.0, got \(snapCollapsed)")

    // Fast upward flick from 180 at +1800 pt/s -> projects to 180 + 270 = 450 -> snaps to 420!
    let snapHalf = SpringDetentSolver.targetDetent(currentOffset: 180, velocityPointsPerSec: 1800, detents: detents)
    assert(snapHalf == 420.0, "Test 2 Failed: Fast flick must project to 420.0 detent, got \(snapHalf)")

    // Aggressive upward swipe from 380 at +2500 pt/s -> projects to 755 -> snaps to 760!
    let snapFull = SpringDetentSolver.targetDetent(currentOffset: 380, velocityPointsPerSec: 2500, detents: detents)
    assert(snapFull == 760.0, "Test 3 Failed: Expected 760.0, got \(snapFull)")
    print("  ✅ Challenge Passed: Momentum projection & spring target detent solver verified!")
}
runTests()
