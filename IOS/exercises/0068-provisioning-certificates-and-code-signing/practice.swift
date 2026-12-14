import Foundation

struct ProvisioningProfile: Sendable {
    let teamID: String
    let appIDPattern: String          // e.g. "TEAM1.com.pulseflow.app" or "TEAM1.com.pulseflow.*"
    let expiresAtEpoch: Int
    let authorizedCapabilities: Set<String>
}

enum SigningFailure: Equatable, Sendable {
    case expiredProfile
    case appIDMismatch
    case wildcardForbiddenForCapability(String)
    case unauthorizedCapability(String)
}

enum SigningVerifier {
    static let explicitOnlyCapabilities: Set<String> = ["aps-environment", "com.apple.developer.associated-domains"]

    // TODO: Validate `bundleID` (combined as "`profile.teamID`.`bundleID`") against `profile` at `nowEpoch`:
    // 1. If `nowEpoch >= profile.expiresAtEpoch`, return `.expiredProfile`
    // 2. Check App ID match: either exact `fullAppID == profile.appIDPattern`, OR `profile.appIDPattern` ends with ".*"
    //    and `fullAppID` starts with the prefix before "*" (otherwise return `.appIDMismatch`)
    // 3. For each capability in `requestedCapabilities.sorted()`:
    //    - If profile is wildcard (`hasSuffix(".*")`) AND `explicitOnlyCapabilities.contains(cap)`,
    //      return `.wildcardForbiddenForCapability(cap)`
    //    - If `!profile.authorizedCapabilities.contains(cap)`, return `.unauthorizedCapability(cap)`
    // 4. Return `nil` if valid!
    static func validate(
        bundleID: String,
        requestedCapabilities: Set<String>,
        profile: ProvisioningProfile,
        nowEpoch: Int
    ) -> SigningFailure? {
        fatalError("TODO: Implement Provisioning Profile & Entitlements validator")
    }
}

func runTests() {
    print("🧪 Running Code Signing & Provisioning Verifier Tests...")
    let explicitProfile = ProvisioningProfile(
        teamID: "T99",
        appIDPattern: "T99.com.pulseflow.app",
        expiresAtEpoch: 5_000,
        authorizedCapabilities: ["aps-environment", "com.apple.security.application-groups"]
    )
    assert(
        SigningVerifier.validate(
            bundleID: "com.pulseflow.app",
            requestedCapabilities: ["aps-environment"],
            profile: explicitProfile,
            nowEpoch: 2_000
        ) == nil,
        "Test 1 Failed: Valid explicit profile rejected"
    )

    let wildcardProfile = ProvisioningProfile(
        teamID: "T99",
        appIDPattern: "T99.com.pulseflow.*",
        expiresAtEpoch: 5_000,
        authorizedCapabilities: ["aps-environment"]
    )
    assert(
        SigningVerifier.validate(
            bundleID: "com.pulseflow.demo",
            requestedCapabilities: ["aps-environment"],
            profile: wildcardProfile,
            nowEpoch: 2_000
        ) == .wildcardForbiddenForCapability("aps-environment"),
        "Test 2 Failed: Apple forbids APNs on wildcard App IDs!"
    )
    print("  ✅ Challenge Passed: Provisioning App ID, wildcard rules & entitlement subset verified!")
}
runTests()
