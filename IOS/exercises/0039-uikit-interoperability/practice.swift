import Foundation

final class LegacyUISearchField {
    var onTextChanged: ((String) -> Void)?
    var text: String = "" {
        didSet {
            // Simulates UIKit firing programmatic change callbacks
            onTextChanged?(text)
        }
    }
}

final class SearchCoordinator {
    private var getBinding: () -> String
    private var setBinding: (String) -> Void
    var isProgrammaticUpdate = false
    private(set) var bindingWriteCount = 0

    init(get: @escaping () -> String, set: @escaping (String) -> Void) {
        self.getBinding = get
        self.setBinding = set
    }

    // TODO: 1. Ignore callback if `isProgrammaticUpdate` is true OR if `newText == getBinding()`
    // Otherwise increment `bindingWriteCount += 1` and call `setBinding(newText)`
    func controlTextDidChange(_ newText: String) {
        fatalError("TODO: Implement loop-safe delegate forwarding")
    }
}

enum SearchBarBridge {
    // TODO: 2. Only update `control.text = swiftUIText` when `control.text != swiftUIText`.
    // Wrap the assignment with `coordinator.isProgrammaticUpdate = true` and `defer { coordinator.isProgrammaticUpdate = false }`!
    static func updateUIControl(
        _ control: LegacyUISearchField,
        swiftUIText: String,
        coordinator: SearchCoordinator
    ) {
        fatalError("TODO: Implement re-entrancy-safe updateUIControl")
    }
}

func runTests() {
    print("🧪 Running UIKit Representable Coordinator Bridge Verification Tests...")
    var swiftUIState = "swift"
    let coordinator = SearchCoordinator(
        get: { swiftUIState },
        set: { swiftUIState = $0 }
    )
    let control = LegacyUISearchField()
    control.onTextChanged = { [weak coordinator] text in
        coordinator?.controlTextDidChange(text)
    }

    // 1. SwiftUI pushes initial state -> must NOT trigger redundant binding write back!
    SearchBarBridge.updateUIControl(control, swiftUIText: swiftUIState, coordinator: coordinator)
    assert(control.text == "swift", "Test 1 Failed")
    assert(coordinator.bindingWriteCount == 0, "Test 2 Failed: Programmatic updateUIView leaked back into @Binding!")

    // 2. Redundant SwiftUI re-render with identical text -> no-op
    SearchBarBridge.updateUIControl(control, swiftUIText: "swift", coordinator: coordinator)
    assert(coordinator.bindingWriteCount == 0, "Test 3 Failed")

    // 3. User types inside UIKit control -> MUST propagate to SwiftUI @Binding once!
    control.text = "swift 6.4"
    assert(swiftUIState == "swift 6.4" && coordinator.bindingWriteCount == 1, "Test 4 Failed")
    print("  ✅ Challenge Passed: Feedback-loop-free UIKit Coordinator bridge verified!")
}
runTests()
