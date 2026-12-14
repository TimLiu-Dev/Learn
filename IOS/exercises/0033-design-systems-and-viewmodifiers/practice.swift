import Foundation
import SwiftUI

struct PulseTheme: Sendable, Equatable {
    let basePadding: CGFloat
    let elevatedContrast: Bool

    // TODO: 1. Compute semantic padding:
    // - Start with `basePadding` (or `basePadding * 0.75` when `isCompact == true`)
    // - If `dynamicTypeSize.isAccessibilitySize` is true, multiply by `1.5`
    // - If `elevatedContrast` is true, add `2.0` extra breathing room
    func resolvedPadding(for dynamicTypeSize: DynamicTypeSize, isCompact: Bool) -> CGFloat {
        fatalError("TODO: Implement resolvedPadding")
    }
}

// TODO: 2. Define a SwiftUI EnvironmentKey (or @Entry) exposing `var pulseTheme: PulseTheme` on `EnvironmentValues`
// Default value: PulseTheme(basePadding: 16, elevatedContrast: false)
private struct PulseThemeKey: EnvironmentKey {
    static let defaultValue = PulseTheme(basePadding: 16, elevatedContrast: false)
}

extension EnvironmentValues {
    var pulseTheme: PulseTheme {
        get { self[PulseThemeKey.self] }
        set {
            // TODO: Store newValue into self[PulseThemeKey.self]
            fatalError("TODO: Implement EnvironmentValues setter")
        }
    }
}

func runTests() {
    print("🧪 Running Real SwiftUI Design System Verification Tests...")
    var env = EnvironmentValues()
    assert(env.pulseTheme.basePadding == 16, "Test 1 Failed: Default EnvironmentKey value mismatch")

    let highContrast = PulseTheme(basePadding: 20, elevatedContrast: true)
    env.pulseTheme = highContrast
    assert(env.pulseTheme == highContrast, "Test 2 Failed: EnvironmentValues setter failed")

    assert(highContrast.resolvedPadding(for: .large, isCompact: false) == 22.0, "Test 3 Failed: 20 + 2 contrast")
    assert(highContrast.resolvedPadding(for: .accessibility3, isCompact: true) == 24.5, "Test 4 Failed: (20 * 0.75 * 1.5) + 2 = 24.5")
    print("  ✅ Challenge Passed: Real SwiftUI EnvironmentValues design tokens & DynamicType scaling verified!")
}
runTests()
