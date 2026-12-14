import Foundation

enum ModuleLayer: Int, Comparable, Sendable {
    case core = 0
    case domain = 1
    case feature = 2
    case app = 3

    static func < (lhs: ModuleLayer, rhs: ModuleLayer) -> Bool { lhs.rawValue < rhs.rawValue }
}

final class SPMGraphAuditor {
    private var layers: [String: ModuleLayer] = [:]
    private var edges: [String: [String]] = [:]

    func addModule(_ name: String, layer: ModuleLayer, imports: [String] = []) {
        layers[name] = layer
        edges[name] = imports
    }

    // TODO: 1. Detect if ANY directed cycle exists across `edges` using DFS recursion-stack tracking
    func hasCycle() -> Bool {
        fatalError("TODO: Implement hasCycle")
    }

    // TODO: 2. Return sorted strings `"<from>-><to>"` for every illegal import where:
    // - `fromLayer < toLayer` (e.g., Core importing Feature), OR
    // - `fromLayer == .feature && toLayer == .feature` (horizontal Feature-to-Feature coupling!)
    func layerViolations() -> [String] {
        fatalError("TODO: Implement layerViolations")
    }
}

func runTests() {
    print("🧪 Running SPM Modularization & Layer Boundary Verification Tests...")
    let clean = SPMGraphAuditor()
    clean.addModule("AppShell", layer: .app, imports: ["FeatureAuth", "FeatureFeed"])
    clean.addModule("FeatureAuth", layer: .feature, imports: ["DomainModels", "CoreNetwork"])
    clean.addModule("FeatureFeed", layer: .feature, imports: ["DomainModels", "CoreNetwork"])
    clean.addModule("DomainModels", layer: .domain, imports: ["CoreNetwork"])
    clean.addModule("CoreNetwork", layer: .core)

    assert(clean.hasCycle() == false, "Test 1 Failed: Clean DAG flagged as cyclic")
    assert(clean.layerViolations().isEmpty, "Test 2 Failed: Clean DAG flagged violations")

    let broken = SPMGraphAuditor()
    broken.addModule("FeatureAuth", layer: .feature, imports: ["FeatureFeed"]) // Illegal peer feature import!
    broken.addModule("FeatureFeed", layer: .feature, imports: ["CoreNetwork"])
    broken.addModule("CoreNetwork", layer: .core, imports: ["FeatureAuth"])    // Illegal upward import + cycle!

    assert(broken.hasCycle() == true, "Test 3 Failed: Cycle FeatureAuth -> FeatureFeed -> CoreNetwork -> FeatureAuth missed")
    assert(
        broken.layerViolations() == ["CoreNetwork->FeatureAuth", "FeatureAuth->FeatureFeed"],
        "Test 4 Failed: Expected layer violations, got \(broken.layerViolations())"
    )
    print("  ✅ Challenge Passed: SPM DAG cycle & horizontal feature coupling guard verified!")
}
runTests()
