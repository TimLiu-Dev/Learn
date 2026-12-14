import Foundation

enum AppCapability: Sendable {
    case pushNotifications
    case appGroups(String)
    case associatedDomains(String)
}

struct EntitlementAuditor {
    // Required mapping:
    // - .pushNotifications -> key "aps-environment" must exist with non-empty String
    // - .appGroups(let groupID) -> key "com.apple.security.application-groups" must contain groupID in [String]
    // - .associatedDomains(let domain) -> key "com.apple.developer.associated-domains" must contain "applinks:\(domain)" in [String]
    // Return sorted array of missing requirement descriptions:
    //   "aps-environment", groupID, or "applinks:<domain>"
    static func missingEntitlements(
        capabilities: [AppCapability],
        signedEntitlements: [String: Any]
    ) -> [String] {
        // TODO: Audit each capability against signedEntitlements and return sorted missing identifiers
        fatalError("TODO: Implement missingEntitlements")
    }
}

struct SimctlCommand {
    // TODO: Build CLI arguments array:
    // ["xcrun", "simctl", "push", deviceUDID, bundleID, payloadPath]
    // Throw ValidationError.invalidInput if bundleID lacks "." or payloadPath doesn't end with ".apns"
    enum ValidationError: Error, Equatable { case invalidInput }

    static func buildPushArgs(
        deviceUDID: String = "booted",
        bundleID: String,
        payloadPath: String
    ) throws -> [String] {
        fatalError("TODO: Implement buildPushArgs")
    }
}

func runTests() {
    print("🧪 Running Lesson 1.1 Verification Tests...")
    let signed: [String: Any] = [
        "aps-environment": "production",
        "com.apple.security.application-groups": ["group.com.pulseflow.shared"]
    ]
    let caps: [AppCapability] = [
        .pushNotifications,
        .appGroups("group.com.pulseflow.shared"),
        .appGroups("group.com.pulseflow.widgets"),
        .associatedDomains("pulseflow.app")
    ]
    let missing = EntitlementAuditor.missingEntitlements(capabilities: caps, signedEntitlements: signed)
    assert(
        missing == ["applinks:pulseflow.app", "group.com.pulseflow.widgets"],
        "Test 1 Failed: Expected missing entitlements, got \(missing)"
    )

    let args = try? SimctlCommand.buildPushArgs(bundleID: "com.pulseflow.app", payloadPath: "alert.apns")
    assert(args == ["xcrun", "simctl", "push", "booted", "com.pulseflow.app", "alert.apns"], "Test 2 Failed")

    var rejectedBadFile = false
    do {
        _ = try SimctlCommand.buildPushArgs(bundleID: "com.pulseflow.app", payloadPath: "alert.txt")
    } catch {
        rejectedBadFile = true
    }
    assert(rejectedBadFile, "Test 3 Failed: Non-.apns payload should throw")
    print("  ✅ Challenge Passed: Entitlement signature auditing & simctl automation verified!")
}
runTests()
