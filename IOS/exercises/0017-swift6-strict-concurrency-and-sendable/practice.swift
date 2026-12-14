import Foundation

// TODO: Fix Swift 6 compiler error!
// 1. Make SecurityToken safe to share concurrently across TaskGroup child tasks
//    (final class with immutable `let` properties + `: Sendable`)
class SecurityToken {
    var rawToken: String
    var scopes: [String]

    init(rawToken: String, scopes: [String]) {
        self.rawToken = rawToken
        self.scopes = scopes
    }
}

func requireSendableConformant<T: Sendable>(_ value: T) -> T { value }

func validateConcurrently(token: SecurityToken, requiredScopes: [String]) async -> [Bool] {
    let verified = requireSendableConformant(token)
    // TODO: Use withTaskGroup(of: (Int, Bool).self) to check concurrently whether verified.scopes.contains(scope)
    // Return results ordered by the original requiredScopes index!
    return await withTaskGroup(of: (Int, Bool).self) { group in
        for (idx, scope) in requiredScopes.enumerated() {
            group.addTask {
                (idx, verified.scopes.contains(scope))
            }
        }
        fatalError("TODO: Collect (idx, matched) pairs and return Bool array in original index order")
    }
}

func runTests() async {
    print("🧪 Running Swift 6 Strict Concurrency Verification Tests...")
    let token = SecurityToken(rawToken: "jwt_prod_99", scopes: ["metrics:read", "incidents:write"])
    let checks = await validateConcurrently(
        token: token,
        requiredScopes: ["metrics:read", "billing:admin", "incidents:write"]
    )
    assert(checks == [true, false, true], "Test Failed: Expected [true, false, true], got \(checks)")
    print("  ✅ Challenge Passed: Swift 6 compile-time Sendable proof & ordered concurrent fan-out verified!")
}
await runTests()
