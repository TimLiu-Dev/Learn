import Foundation

struct AASAComponentRule: Sendable {
    let pathPattern: String   // Supports exact "/login" or trailing wildcard "/incidents/*"
    let exclude: Bool

    init(pathPattern: String, exclude: Bool = false) {
        self.pathPattern = pathPattern
        self.exclude = exclude
    }
}

enum UniversalLinkVerifier {
    // Rules:
    // 1. url.scheme?.lowercased() MUST equal "https"
    // 2. url.host?.lowercased() MUST be inside allowedHosts (case-insensitive)
    // 3. Evaluate `rules` top-to-bottom:
    //    - If pathPattern ends with "/*", match if url.path starts with the prefix before "*"
    //      (e.g. "/incidents/*" matches "/incidents/42" and "/incidents/")
    //    - Otherwise match exact url.path == pathPattern
    //    - On FIRST matching rule: return !rule.exclude
    // 4. If no rule matches, return false
    static func shouldOpenInApp(
        url: URL,
        allowedHosts: Set<String>,
        rules: [AASAComponentRule]
    ) -> Bool {
        // TODO: Implement secure Universal Link host & top-down AASA rule matching
        fatalError("TODO: Implement shouldOpenInApp")
    }
}

func runTests() {
    print("🧪 Running Lesson 3.8 Verification Tests...")
    let hosts: Set<String> = ["pulseflow.app", "www.pulseflow.app"]
    let rules = [
        AASAComponentRule(pathPattern: "/incidents/export/*", exclude: true),
        AASAComponentRule(pathPattern: "/incidents/*"),
        AASAComponentRule(pathPattern: "/dashboard")
    ]

    assert(
        UniversalLinkVerifier.shouldOpenInApp(
            url: URL(string: "https://pulseflow.app/incidents/99")!,
            allowedHosts: hosts,
            rules: rules
        ) == true,
        "Test 1 Failed: Matching Universal Link should open in app"
    )
    assert(
        UniversalLinkVerifier.shouldOpenInApp(
            url: URL(string: "https://pulseflow.app/incidents/export/csv")!,
            allowedHosts: hosts,
            rules: rules
        ) == false,
        "Test 2 Failed: Excluded rule placed first must stay in browser"
    )
    assert(
        UniversalLinkVerifier.shouldOpenInApp(
            url: URL(string: "pulseflow://incidents/99")!,
            allowedHosts: hosts,
            rules: rules
        ) == false,
        "Test 3 Failed: Insecure custom scheme must be rejected"
    )
    assert(
        UniversalLinkVerifier.shouldOpenInApp(
            url: URL(string: "https://evil.example.com/incidents/99")!,
            allowedHosts: hosts,
            rules: rules
        ) == false,
        "Test 4 Failed: Untrusted host must be rejected"
    )
    print("  ✅ Challenge Passed: Universal Link HTTPS origin & AASA rule engine verified!")
}
runTests()
