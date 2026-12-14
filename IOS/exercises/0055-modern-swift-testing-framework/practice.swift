import Foundation

struct ExpectFailure: Equatable, Sendable {
    let argumentDescription: String
    let message: String
}

enum ParameterizedRunner {
    // TODO: Execute `body(arg)` for EVERY argument in `arguments` (do NOT stop on first failure!).
    // If `body(arg)` returns `actual != expected(arg)`, record an `ExpectFailure`:
    //   argumentDescription: "\(arg)"
    //   message: "Expected \(expected(arg)), got \(actual)"
    static func runSuite<Arg, Output: Equatable>(
        arguments: [Arg],
        body: (Arg) -> Output,
        expected: (Arg) -> Output
    ) -> [ExpectFailure] {
        fatalError("TODO: Implement non-aborting parameterized #expect runner")
    }
}

func normalizeSlug(_ raw: String) -> String {
    raw.trimmingCharacters(in: .whitespaces).lowercased().replacingOccurrences(of: " ", with: "-")
}

func runTests() {
    print("🧪 Running Parameterized Swift Testing Engine Verification Tests...")
    // Passing suite
    let cleanFailures = ParameterizedRunner.runSuite(
        arguments: ["Swift Six", "  Liquid Glass "],
        body: normalizeSlug,
        expected: { $0.trimmingCharacters(in: .whitespaces).lowercased().replacingOccurrences(of: " ", with: "-") }
    )
    assert(cleanFailures.isEmpty, "Test 1 Failed: Expected 0 failures")

    // Failing cases must ALL be collected with exact argument + value diff diagnostics
    let failures = ParameterizedRunner.runSuite(
        arguments: [2, 3, 5],
        body: { $0 * 2 },
        expected: { $0 == 2 ? 4 : 99 }
    )
    assert(failures.count == 2, "Test 2 Failed: Both failing parameter cases must execute and record")
    assert(failures[0] == ExpectFailure(argumentDescription: "3", message: "Expected 99, got 6"), "Test 3 Failed")
    assert(failures[1] == ExpectFailure(argumentDescription: "5", message: "Expected 99, got 10"), "Test 4 Failed")
    print("  ✅ Challenge Passed: Parameterized test execution & #expect value-diff diagnostics verified!")
}
runTests()
