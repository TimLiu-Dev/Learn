import Foundation

struct SemanticVersion: Comparable, Equatable, CustomStringConvertible, Sendable {
    let major: Int
    let minor: Int
    let patch: Int
    var description: String { "\(major).\(minor).\(patch)" }

    static func < (lhs: SemanticVersion, rhs: SemanticVersion) -> Bool {
        (lhs.major, lhs.minor, lhs.patch) < (rhs.major, rhs.minor, rhs.patch)
    }

    static func parse(_ raw: String) -> SemanticVersion? {
        let parts = raw.split(separator: ".").compactMap { Int($0) }
        guard parts.count == 3, parts.allSatisfy({ $0 >= 0 }) else { return nil }
        return SemanticVersion(major: parts[0], minor: parts[1], patch: parts[2])
    }
}

enum ReleaseGateError: Error, Equatable {
    case invalidSemVer
    case versionRegression
    case failedQualityChecks([String])
}

enum ReleaseTrainGatekeeper {
    // TODO:
    // 1. If `!failingChecks.isEmpty`, throw `.failedQualityChecks(failingChecks.sorted())`
    // 2. Parse `marketingVersion` via `SemanticVersion.parse` (throw `.invalidSemVer` if nil)
    // 3. If `let latest = latestStoreVersion`, ensure `parsed >= latest` (throw `.versionRegression` if `<`)
    // 4. Return `(version: parsed.description, nextBuildNumber: max(highestUploadedBuild, ciRunNumber) + 1)`!
    static func prepareNextUpload(
        marketingVersion: String,
        latestStoreVersion: SemanticVersion?,
        highestUploadedBuild: Int,
        ciRunNumber: Int,
        failingChecks: [String]
    ) throws -> (version: String, nextBuildNumber: Int) {
        fatalError("TODO: Implement TestFlight release train gatekeeper")
    }
}

func runTests() throws {
    print("🧪 Running CI/CD Release Train Gatekeeper Verification Tests...")
    let currentStore = SemanticVersion(major: 2, minor: 4, patch: 0)
    let next = try ReleaseTrainGatekeeper.prepareNextUpload(
        marketingVersion: "2.4.1",
        latestStoreVersion: currentStore,
        highestUploadedBuild: 410,
        ciRunNumber: 390,
        failingChecks: []
    )
    assert(next.version == "2.4.1" && next.nextBuildNumber == 411, "Test 1 Failed: Must beat highestUploadedBuild 410 -> 411")

    var blockedRegression = false
    do {
        _ = try ReleaseTrainGatekeeper.prepareNextUpload(
            marketingVersion: "2.3.9",
            latestStoreVersion: currentStore,
            highestUploadedBuild: 411,
            ciRunNumber: 500,
            failingChecks: []
        )
    } catch ReleaseGateError.versionRegression {
        blockedRegression = true
    }
    assert(blockedRegression, "Test 2 Failed: Marketing version < App Store live version must fail fast!")
    print("  ✅ Challenge Passed: TestFlight monotonic build & SemVer gatekeeper verified!")
}
try runTests()
