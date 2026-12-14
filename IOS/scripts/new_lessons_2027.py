#!/usr/bin/env python3
"""
4 Brand-New 2027 Senior iOS Lessons:
1. Xcode 27 Workspace Anatomy, Targets, Schemes & simctl
2. Streaming (URLSession.bytes), WebSockets, Background Transfers & NWPathMonitor
3. Universal Links (AASA), Deep-Link Security & App Clips
4. Image Pipeline, CGImageSource Downsampling & Darwin Jetsam Defense
"""

NEW_LESSONS_2027 = {
    "xcode27-anatomy-spm-and-simctl": {
        "title": "Xcode 27 Workspace Anatomy, Targets, Schemes & simctl",
        "subtitle": "From Android Studio, Gradle & adb to Xcode 27, thin .xcodeproj shells, SPM-first workspaces, .entitlements, Device Hub, and xcrun simctl.",
        "cheatsheet_url": "../reference/architecture-and-modularization-cheatsheet.html",
        "cheatsheet_title": "Architecture & Modularization Cheatsheet",
        "android_anchor_html": """
        <p>Coming from Android, your muscle memory revolves around <code>settings.gradle.kts</code>, <code>build.gradle.kts</code>, <code>AndroidManifest.xml</code>, <code>res/</code>, and <code>adb</code>. Opening an enterprise iOS repository without mapping those primitives to Apple's build graph causes immediate friction.</p>
        <div class="table-wrapper">
          <table class="comparison-table">
            <thead>
              <tr><th>Dimension</th><th>Android / Gradle</th><th>iOS / Xcode 27</th><th>Senior Architectural Rule</th></tr>
            </thead>
            <tbody>
              <tr><td><strong>Project Graph</strong></td><td><code>settings.gradle.kts</code> + modules</td><td><code>.xcworkspace</code> + <code>Package.swift</code></td><td>Keep <code>.xcodeproj</code> as a thin ~5-file app runner shell; house 95% of code in local SPM packages to eliminate <code>project.pbxproj</code> merge conflicts.</td></tr>
              <tr><td><strong>App Metadata vs Capabilities</strong></td><td><code>AndroidManifest.xml</code></td><td><code>Info.plist</code> + <code>.entitlements</code></td><td><code>Info.plist</code> stores runtime config; <code>.entitlements</code> are cryptographically baked into the Mach-O binary signature (Keychain, Push, Associated Domains).</td></tr>
              <tr><td><strong>Build Variants</strong></td><td>Product Flavors &amp; BuildTypes</td><td>Targets, Schemes &amp; <code>.xcconfig</code></td><td>Externalize build settings into plain-text <code>.xcconfig</code> files rather than burying flags inside opaque <code>project.pbxproj</code> XML/plist diffs.</td></tr>
              <tr><td><strong>Device &amp; Emulator CLI</strong></td><td><code>adb install / shell / am start</code></td><td><code>xcrun simctl</code> + Device Hub</td><td>Automate deep links, push notifications, privacy resets, and video captures deterministically via <code>xcrun simctl</code>.</td></tr>
            </tbody>
          </table>
        </div>
        """,
        "core_sections_html": """
        <h3>1. Eliminating <code>project.pbxproj</code> Merge Hell in 2027</h3>
        <p>Historically, Xcode recorded every source file reference by 24-character hex UUID inside <code>App.xcodeproj/project.pbxproj</code>. Two engineers adding files on separate branches triggered constant merge conflicts. Modern Senior iOS teams (and Xcode 27's folder-backed synchronized groups + SPM-first architecture) enforce a <strong>Thin App Shell</strong>:</p>
        <pre><code>PulseFlow.xcworkspace
├── AppShell.xcodeproj          // Thin runner: AppEntry.swift, Assets.xcassets, PulseFlow.entitlements
└── Packages/                   // Pure Swift Package Manager (Swift Build backend in Swift 6.4+)
    └── Package.swift           // Zero UUIDs! Git-clean declarative target graph</code></pre>

        <h3>2. Xcode 27 Tooling: Device Hub &amp; Agentic Workflows</h3>
        <ul>
          <li><strong>Apple Silicon Native &amp; Unified Swift Build:</strong> Xcode 27 dropped Intel hosts (~30% smaller footprint) and shares the open-source <strong>Swift Build</strong> engine directly with SwiftPM.</li>
          <li><strong>Device Hub:</strong> Unifies physical devices, iPhone Mirroring, and resizable Simulator configurations to test adaptive windowing, Dynamic Type, and thermal states in one pane.</li>
          <li><strong>Agentic Coding &amp; MCP:</strong> Xcode 27 integrates Model Context Protocol (MCP) tools and coding skills directly with String Catalogs (<code>.xcstrings</code>), Previews, and Swift Testing diagnostics.</li>
        </ul>

        <h3>3. The Senior <code>adb</code> ⇄ <code>xcrun simctl</code> Command Matrix</h3>
        <pre><code># Boot simulator &amp; open deep link (like `adb shell am start -a VIEW -d ...`)
xcrun simctl boot "iPhone 17 Pro"
xcrun simctl openurl booted "https://pulseflow.app/incidents/42"

# Simulate remote APNs push notification locally without a backend server!
xcrun simctl push booted com.pulseflow.enterprise payload.apns

# Reset privacy permissions &amp; override status bar for deterministic App Store / snapshot tests
xcrun simctl privacy booted reset all com.pulseflow.enterprise
xcrun simctl status_bar booted override --time "9:41" --batteryState charged --batteryLevel 100</code></pre>
        """,
        "failure_mode_html": """
        <p><strong>Confusing <code>Info.plist</code> Keys with Signed <code>.entitlements</code>:</strong> Adding <code>UIBackgroundModes</code> to <code>Info.plist</code> does <em>not</em> grant Push Notification, App Group, or Universal Link privileges. Hardware/daemon capabilities (<code>aps-environment</code>, <code>com.apple.security.application-groups</code>, <code>com.apple.developer.associated-domains</code>) live in <code>.entitlements</code> and are verified by the Darwin kernel (`amfid`) against your Provisioning Profile at launch—mismatches crash instantly on launch with <code>EXC_CRASH (SIGKILL) / Code Signature Invalid</code>.</p>
        """,
        "quizzes": [
            {
                "question": "Why do Senior iOS teams keep .xcodeproj as a thin app shell while placing feature code in local SPM packages?",
                "correct_idx": 0,
                "options": [
                    {"text": "Eliminates pbxproj UUID Git merge conflicts cleanly.", "reason": "Option A is correct: Package.swift resolves sources by directory convention without generating conflicting pbxproj file UUIDs."},
                    {"text": "Allows bypassing Apple App Store code review.", "reason": "Option B is wrong because all shipped binaries undergo identical App Store review regardless of project structure."},
                    {"text": "Disables Automatic Reference Counting inside Swift modules.", "reason": "Option C is wrong because ARC manages reference memory identically across SPM packages and Xcode targets."},
                    {"text": "Converts Swift structs into Objective-C dynamic classes.", "reason": "Option D is wrong because Swift value types compile to native Mach-O code without Objective-C conversion."}
                ]
            },
            {
                "question": "What happens at launch if your binary's .entitlements file requests an App Group missing from its Provisioning Profile?",
                "correct_idx": 2,
                "options": [
                    {"text": "Xcode silently strips every SwiftUI view modifier.", "reason": "Option A is wrong because entitlement verification happens in the OS kernel, not SwiftUI rendering."},
                    {"text": "URLSession automatically falls back to HTTP plaintext.", "reason": "Option B is wrong because App Transport Security is unrelated to code-signing entitlement mismatches."},
                    {"text": "Darwin kernel kills the process with SIGKILL.", "reason": "Option C is correct: Apple Mobile File Integrity (amfid) rejects unsigned entitlements immediately at process spawn."},
                    {"text": "UserDefaults migrates containers into public temporary folders.", "reason": "Option D is wrong because sandboxed containers never silently downgrade to unverified directories."}
                ]
            }
        ],
        "exercise": {
            "title": "Entitlement Signature Auditor & simctl Command Builder",
            "instructions": "Implement <code>EntitlementAuditor.missingEntitlements</code> to verify that every capability enabled by a target has its required signed key in <code>signedEntitlements</code>, and implement <code>SimctlCommand.buildPushArgs</code> to construct deterministic <code>xcrun simctl push</code> CLI arguments.",
            "starter_code": """import Foundation

enum AppCapability: Sendable {
    case pushNotifications
    case appGroups(String)
    case associatedDomains(String)
}

struct EntitlementAuditor {
    // Required mapping:
    // - .pushNotifications -> key "aps-environment" must exist with non-empty String
    // - .appGroups(let groupID) -> key "com.apple.security.application-groups" must contain groupID in [String]
    // - .associatedDomains(let domain) -> key "com.apple.developer.associated-domains" must contain "applinks:\\(domain)" in [String]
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
        "Test 1 Failed: Expected missing entitlements, got \\(missing)"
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
runTests()""",
            "hints": [
                "Iterate over capabilities and switch on each AppCapability case, collecting any missing identifier into a [String] array.",
                "Cast signedEntitlements[\"com.apple.security.application-groups\"] as? [String] and check .contains(groupID); do the same with \"applinks:\\(domain)\" for associated domains.",
                "In buildPushArgs, guard bundleID.contains(\".\") && !deviceUDID.isEmpty && payloadPath.hasSuffix(\".apns\") else { throw ValidationError.invalidInput }."
            ],
            "solution_code": """import Foundation

enum AppCapability: Sendable {
    case pushNotifications
    case appGroups(String)
    case associatedDomains(String)
}

struct EntitlementAuditor {
    static func missingEntitlements(
        capabilities: [AppCapability],
        signedEntitlements: [String: Any]
    ) -> [String] {
        var missing: [String] = []
        for capability in capabilities {
            switch capability {
            case .pushNotifications:
                if let env = signedEntitlements["aps-environment"] as? String, !env.isEmpty {
                    continue
                }
                missing.append("aps-environment")
            case .appGroups(let groupID):
                let groups = signedEntitlements["com.apple.security.application-groups"] as? [String] ?? []
                if !groups.contains(groupID) {
                    missing.append(groupID)
                }
            case .associatedDomains(let domain):
                let expected = "applinks:\\(domain)"
                let domains = signedEntitlements["com.apple.developer.associated-domains"] as? [String] ?? []
                if !domains.contains(expected) {
                    missing.append(expected)
                }
            }
        }
        return missing.sorted()
    }
}

struct SimctlCommand {
    enum ValidationError: Error, Equatable { case invalidInput }

    static func buildPushArgs(
        deviceUDID: String = "booted",
        bundleID: String,
        payloadPath: String
    ) throws -> [String] {
        guard !deviceUDID.isEmpty,
              bundleID.contains("."),
              payloadPath.hasSuffix(".apns") else {
            throw ValidationError.invalidInput
        }
        return ["xcrun", "simctl", "push", deviceUDID, bundleID, payloadPath]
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
    assert(missing == ["applinks:pulseflow.app", "group.com.pulseflow.widgets"])
    let args = try? SimctlCommand.buildPushArgs(bundleID: "com.pulseflow.app", payloadPath: "alert.apns")
    assert(args == ["xcrun", "simctl", "push", "booted", "com.pulseflow.app", "alert.apns"])
    var rejectedBadFile = false
    do {
        _ = try SimctlCommand.buildPushArgs(bundleID: "com.pulseflow.app", payloadPath: "alert.txt")
    } catch {
        rejectedBadFile = true
    }
    assert(rejectedBadFile)
    print("  ✅ All tests passed!")
}
runTests()""",
            "solution_explanation": "Auditing .entitlements keys in CI prevents SIGKILL launch failures before TestFlight upload, while standardized simctl push/openurl runners replace fragile manual QA steps."
        },
        "primary_sources": [
            {"title": "Apple Developer: Diagnosing Issues Using Entitlements", "url": "https://developer.apple.com/documentation/bundleresources/entitlements", "desc": "Canonical reference for signed Mach-O entitlements and capability verification."},
            {"title": "Apple Developer: Installing and Managing Simulator Runtimes (simctl)", "url": "https://developer.apple.com/documentation/xcode/installing-and-managing-simulator-runtimes", "desc": "Official CLI guide for automating iOS Simulators in local workflows and CI."}
        ],
        "coaching_prompt": "How does separating a thin AppShell.xcodeproj from your local Package.swift modules compare to multi-module Gradle convention plugins you used in Android?"
    },

    "streaming-websockets-background-urlsession": {
        "title": "Streaming (URLSession.bytes), WebSockets, Background Transfers & NWPathMonitor",
        "subtitle": "Zero-buffer AsyncBytes SSE/AI token streaming, URLSessionWebSocketTask, out-of-process nsurlsessiond background uploads, and waitsForConnectivity.",
        "cheatsheet_url": "../reference/swift-concurrency-cheatsheet.html",
        "cheatsheet_title": "Swift Concurrency & Networking Cheatsheet",
        "android_anchor_html": """
        <p>In Android, streaming LLM tokens or live telemetry uses OkHttp <code>EventSource</code> / <code>WebSocket</code>, background uploads rely on <code>WorkManager</code>, and connectivity checks use <code>ConnectivityManager.NetworkCallback</code>.</p>
        <p>In iOS, first-party <code>URLSession</code> and <code>Network.framework</code> provide all four natively—with kernel-assisted daemon handoff (<code>nsurlsessiond</code>) that continues transferring gigabytes even after Darwin Jetsam terminates your app process.</p>
        """,
        "core_sections_html": """
        <h3>1. Zero-Buffer Streaming with <code>URLSession.bytes(for:)</code></h3>
        <p>Calling <code>session.data(for:)</code> buffers the <em>entire</em> HTTP response in dirty heap memory before returning—fatal for large downloads or Server-Sent Events (SSE) / AI token streams. <code>URLSession.AsyncBytes</code> streams chunks incrementally with automatic TCP backpressure:</p>
        <pre><code>let (bytes, response) = try await URLSession.shared.bytes(for: sseRequest)
guard (response as? HTTPURLResponse)?.statusCode == 200 else { throw StreamError.badStatus }

for try await line in bytes.lines {
    if line.hasPrefix("data: ") {
        let payload = String(line.dropFirst(6))
        if payload == "[DONE]" { break }
        await onTokenChunk(payload)
    }
}</code></pre>

        <h3>2. Full-Duplex <code>URLSessionWebSocketTask</code></h3>
        <p>Unlike single-shot HTTP calls, <code>receive()</code> on <code>URLSessionWebSocketTask</code> pulls <em>one</em> frame at a time; run a structured <code>while !Task.isCancelled</code> loop paired with periodic <code>sendPing</code> heartbeats to detect half-open NAT drops.</p>

        <h3>3. Out-of-Process Background Transfers (<code>nsurlsessiond</code>)</h3>
        <ul>
          <li>Configure with <code>URLSessionConfiguration.background(withIdentifier: "com.pulseflow.upload")</code> and pass a <strong>file URL</strong> (not in-memory <code>Data</code>!) to <code>uploadTask(with:fromFile:)</code>.</li>
          <li>iOS hands the transfer off to the system <code>nsurlsessiond</code> daemon. If the user swipes away or Jetsam evicts your app, the daemon finishes the upload and relaunches your app in the background to deliver completion events.</li>
        </ul>

        <h3>4. <code>waitsForConnectivity</code> vs. <code>NWPathMonitor</code></h3>
        <p>Use <code>NWPathMonitor</code> <strong>only</strong> to drive passive UI banners (e.g., an "Offline Mode" pill or Wi-Fi vs. Cellular constrained-data hints). Never gate outgoing requests on a pre-flight connectivity boolean!</p>
        """,
        "failure_mode_html": """
        <p><strong>Pre-Flight Reachability Checks (TOCTOU Anti-Pattern):</strong> Checking <code>if networkMonitor.isConnected { sendRequest() }</code> introduces a Time-of-Check to Time-of-Use race condition and prevents iOS from waking the cellular radio on demand. Instead, set <code>configuration.waitsForConnectivity = true</code> and <code>timeoutIntervalForResource</code>, letting Darwin's Multipath TCP / Happy Eyeballs stack negotiate interfaces atomically.</p>
        """,
        "quizzes": [
            {
                "question": "Why must background URLSession upload tasks read from a disk file URL rather than in-memory Data?",
                "correct_idx": 1,
                "options": [
                    {"text": "Swift structs cannot serialize byte arrays into HTTP.", "reason": "Option A is wrong because standard foreground upload tasks accept in-memory Data structs directly."},
                    {"text": "Out-of-process nsurlsessiond survives after app memory terminates.", "reason": "Option B is correct: the system daemon owns the transfer across process suspension or Jetsam termination and reads payload bytes from disk."},
                    {"text": "TLS encryption requires unencrypted temporary plist files first.", "reason": "Option C is wrong because TLS encrypts the transport stream regardless of payload storage location."},
                    {"text": "MainActor forbids allocating buffers larger than four kilobytes.", "reason": "Option D is wrong because MainActor imposes no four-kilobyte allocation cap."}
                ]
            },
            {
                "question": "What is the Apple-recommended role of NWPathMonitor in a production iOS networking stack?",
                "correct_idx": 3,
                "options": [
                    {"text": "Blocking all URLSession calls before cellular radios wake.", "reason": "Option A is wrong because pre-flight blocking prevents on-demand radio bring-up and creates race conditions."},
                    {"text": "Replacing HTTPS TLS pinning with local socket filters.", "reason": "Option B is wrong because NWPathMonitor observes interface paths, not X.509 certificate chains."},
                    {"text": "Forcing MainActor synchronous waits until Wi-Fi connects.", "reason": "Option C is wrong because blocking MainActor triggers watchdog crashes."},
                    {"text": "Driving passive offline UI indicators and data budgets.", "reason": "Option D is correct: pair passive UI status from NWPathMonitor with URLSession waitsForConnectivity for actual requests."}
                ]
            }
        ],
        "exercise": {
            "title": "Zero-Buffer SSE Stream Parser & Bounded Reconnect Backoff",
            "instructions": "Implement <code>SSEParser.consumeStream</code> to parse multi-line Server-Sent Event frames (accumulating multiple <code>data:</code> lines per event until a blank line or <code>[DONE]</code> sentinel), and implement <code>ReconnectSchedule.delayMilliseconds</code> using capped exponential backoff.",
            "starter_code": """import Foundation

struct SSEMessage: Equatable, Sendable {
    let id: String?
    let event: String
    let data: String
}

enum SSEParser {
    // Parse an async sequence of raw lines following the W3C SSE spec:
    // - Lines starting with ":" are comments (ignore)
    // - "id: <val>" sets current event id
    // - "event: <val>" sets current event name (defaults to "message" if omitted)
    // - "data: <val>" appends <val> to current data buffer (multiple data lines join with "\\n")
    // - If a data payload equals "[DONE]", immediately stop parsing and return emitted messages
    // - An empty line ("") flushes the current event IF at least one data line was buffered, then resets id/event/data
    static func consumeStream<S: AsyncSequence>(lines: S) async throws -> [SSEMessage] where S.Element == String {
        // TODO: Implement streaming SSE frame state machine
        fatalError("TODO: Implement consumeStream")
    }
}

enum ReconnectSchedule {
    // TODO: Compute min(maxMs, baseMs * (2 ^ attempt)) for attempt >= 0 (e.g. attempt 0 -> baseMs)
    static func delayMilliseconds(attempt: Int, baseMs: Int = 500, maxMs: Int = 16_000) -> Int {
        fatalError("TODO: Implement delayMilliseconds")
    }
}

struct MockAsyncLines: AsyncSequence {
    typealias Element = String
    let lines: [String]
    struct AsyncIterator: AsyncIteratorProtocol {
        var idx = 0
        let lines: [String]
        mutating func next() async -> String? {
            guard idx < lines.count else { return nil }
            defer { idx += 1 }
            return lines[idx]
        }
    }
    func makeAsyncIterator() -> AsyncIterator { AsyncIterator(lines: lines) }
}

func runTests() async throws {
    print("🧪 Running Lesson 2.12 Verification Tests...")
    let raw = [
        ": keep-alive comment",
        "id: evt_1",
        "event: token",
        "data: Hello",
        "data: World",
        "",
        "data: Second chunk",
        "",
        "data: [DONE]",
        "data: Ignored after DONE",
        ""
    ]
    let parsed = try await SSEParser.consumeStream(lines: MockAsyncLines(lines: raw))
    assert(parsed.count == 2, "Test 1 Failed: Expected 2 messages, got \\(parsed.count)")
    assert(parsed[0] == SSEMessage(id: "evt_1", event: "token", data: "Hello\\nWorld"), "Test 2 Failed")
    assert(parsed[1] == SSEMessage(id: nil, event: "message", data: "Second chunk"), "Test 3 Failed")

    assert(ReconnectSchedule.delayMilliseconds(attempt: 0) == 500, "Test 4A Failed")
    assert(ReconnectSchedule.delayMilliseconds(attempt: 3) == 4000, "Test 4B Failed")
    assert(ReconnectSchedule.delayMilliseconds(attempt: 9) == 16_000, "Test 4C Failed: Must cap at maxMs")
    print("  ✅ Challenge Passed: Streaming SSE frame parser & exponential backoff verified!")
}
try await runTests()""",
            "hints": [
                "Track var currentID: String?, var currentEvent = \"message\", and var dataLines: [String] = [] while iterating `for try await line in lines`.",
                "When line.hasPrefix(\"data:\"), trim one optional leading space after the colon; if value == \"[DONE]\", break immediately before flushing.",
                "For delayMilliseconds, clamp attempt with max(0, attempt), shift `1 << min(attempt, 20)`, multiply by baseMs, and clamp with min(maxMs, ...)."
            ],
            "solution_code": """import Foundation

struct SSEMessage: Equatable, Sendable {
    let id: String?
    let event: String
    let data: String
}

enum SSEParser {
    private static func extractValue(_ line: String, prefix: String) -> String {
        let rest = line.dropFirst(prefix.count)
        return rest.first == " " ? String(rest.dropFirst()) : String(rest)
    }

    static func consumeStream<S: AsyncSequence>(lines: S) async throws -> [SSEMessage] where S.Element == String {
        var emitted: [SSEMessage] = []
        var currentID: String? = nil
        var currentEvent = "message"
        var dataLines: [String] = []

        for try await line in lines {
            if line.hasPrefix(":") {
                continue
            } else if line.isEmpty {
                if !dataLines.isEmpty {
                    emitted.append(
                        SSEMessage(id: currentID, event: currentEvent, data: dataLines.joined(separator: "\\n"))
                    )
                }
                currentID = nil
                currentEvent = "message"
                dataLines.removeAll(keepingCapacity: true)
            } else if line.hasPrefix("id:") {
                currentID = extractValue(line, prefix: "id:")
            } else if line.hasPrefix("event:") {
                currentEvent = extractValue(line, prefix: "event:")
            } else if line.hasPrefix("data:") {
                let value = extractValue(line, prefix: "data:")
                if value == "[DONE]" {
                    break
                }
                dataLines.append(value)
            }
        }
        return emitted
    }
}

enum ReconnectSchedule {
    static func delayMilliseconds(attempt: Int, baseMs: Int = 500, maxMs: Int = 16_000) -> Int {
        let safeAttempt = min(max(0, attempt), 20)
        return min(maxMs, baseMs * (1 << safeAttempt))
    }
}

struct MockAsyncLines: AsyncSequence {
    typealias Element = String
    let lines: [String]
    struct AsyncIterator: AsyncIteratorProtocol {
        var idx = 0
        let lines: [String]
        mutating func next() async -> String? {
            guard idx < lines.count else { return nil }
            defer { idx += 1 }
            return lines[idx]
        }
    }
    func makeAsyncIterator() -> AsyncIterator { AsyncIterator(lines: lines) }
}

func runTests() async throws {
    print("🧪 Running Lesson 2.12 Verification Tests...")
    let raw = [
        ": keep-alive comment",
        "id: evt_1",
        "event: token",
        "data: Hello",
        "data: World",
        "",
        "data: Second chunk",
        "",
        "data: [DONE]",
        "data: Ignored after DONE",
        ""
    ]
    let parsed = try await SSEParser.consumeStream(lines: MockAsyncLines(lines: raw))
    assert(parsed.count == 2)
    assert(parsed[0] == SSEMessage(id: "evt_1", event: "token", data: "Hello\\nWorld"))
    assert(parsed[1] == SSEMessage(id: nil, event: "message", data: "Second chunk"))
    assert(ReconnectSchedule.delayMilliseconds(attempt: 0) == 500)
    assert(ReconnectSchedule.delayMilliseconds(attempt: 3) == 4000)
    assert(ReconnectSchedule.delayMilliseconds(attempt: 9) == 16_000)
    print("  ✅ All tests passed!")
}
try await runTests()""",
            "solution_explanation": "Consuming AsyncSequence lines one frame at a time keeps dirty memory O(1) during long AI or telemetry streams while adhering strictly to W3C Server-Sent Event framing."
        },
        "primary_sources": [
            {"title": "Apple Developer: URLSession.AsyncBytes", "url": "https://developer.apple.com/documentation/foundation/urlsession/asyncbytes", "desc": "Streaming HTTP response bytes asynchronously with backpressure."},
            {"title": "Apple Developer: Downloading Files in the Background", "url": "https://developer.apple.com/documentation/foundation/url-loading-system/downloading-files-in-the-background", "desc": "Architecture of out-of-process nsurlsessiond background transfers."}
        ],
        "coaching_prompt": "When designing an AI chat or live incident feed, how would you combine URLSession.bytes(for:) in the foreground with silent APNs or Background URLSession when backgrounded?"
    },

    "universal-links-associated-domains-and-app-clips": {
        "title": "Universal Links (AASA), Deep-Link Security & App Clips",
        "subtitle": "Cryptographic domain verification via apple-app-site-association, swcd CDN validation, OAuth hijacking defense, and 15MB App Clips.",
        "cheatsheet_url": "../reference/swiftui-architecture-cheatsheet.html",
        "cheatsheet_title": "SwiftUI Architecture Cheatsheet",
        "android_anchor_html": """
        <p>On Android, unverified intent filters trigger a disambiguation chooser (or hijacking!), while verified <strong>Android App Links</strong> validate <code>/.well-known/assetlinks.json</code>. Similarly, Google Play Instant delivers lightweight instant apps.</p>
        <p>On iOS, <strong>Universal Links</strong> pair your signed <code>applinks:</code> entitlement with <code>/.well-known/apple-app-site-association</code> (AASA) fetched via Apple's CDN by the system <code>swcd</code> daemon, while <strong>App Clips</strong> deliver instant &lt;15MB native experiences via NFC, QR, Safari, or Maps.</p>
        """,
        "core_sections_html": """
        <h3>1. Why Custom URL Schemes (<code>myapp://</code>) Are Insecure</h3>
        <p>iOS does <strong>not</strong> enforce global uniqueness for <code>CFBundleURLSchemes</code>. If your app uses <code>pulseflow://oauth/callback?code=...</code>, a malicious app installed on the same device can claim <code>pulseflow://</code> and intercept OAuth authorization codes or payment tokens. Senior standard: <strong>always use HTTPS Universal Links</strong> (or <code>ASWebAuthenticationSession</code> with <code>callbackURLScheme</code> / HTTPS callbacks).</p>

        <h3>2. Modern AASA <code>components</code> Matching Architecture</h3>
        <pre><code>{
  "applinks": {
    "details": [{
      "appIDs": ["TEAMID1234.com.pulseflow.enterprise"],
      "components": [
        { "/": "/sso/*", "exclude": true, "comment": "Keep SSO handshake in Safari" },
        { "/": "/incidents/*", "comment": "Open incident detail in native app" }
      ]
    }]
  },
  "appclips": { "apps": ["TEAMID1234.com.pulseflow.enterprise.Clip"] }
}</code></pre>
        <ul>
          <li><strong>Zero Redirects Allowed:</strong> <code>https://domain/.well-known/apple-app-site-association</code> must return HTTP <code>200 OK</code> directly with valid JSON—any <code>301/302</code> redirect fails verification!</li>
          <li><strong>Top-Down Rule Evaluation:</strong> Rules in <code>components</code> evaluate sequentially in order; the first matching rule wins (so <code>"exclude": true</code> exceptions must appear <em>before</em> broader wildcards).</li>
        </ul>

        <h3>3. App Clips (&lt;15MB Instant Experiences)</h3>
        <p>App Clips share code with your main app via modular SPM packages (e.g., <code>DesignSystem</code> + <code>FeatureQuickCheckIn</code>), enforce a strict uncompressed binary budget, and migrate shared data into an App Group container so upgrading to the full app preserves user state seamlessly.</p>
        """,
        "failure_mode_html": """
        <p><strong>Trusting Deep-Link Parameters Without Origin &amp; Path Validation:</strong> Even with Universal Links, any webpage can link to <code>https://pulseflow.app/transfer?amount=9999&amp;autoConfirm=true</code>. Never execute state-mutating or destructive actions automatically from a deep-link handler—only navigate to confirmation UI and strictly whitelist allowed hosts and paths.</p>
        """,
        "quizzes": [
            {
                "question": "Why must OAuth2 redirect callbacks never rely on bare custom URL schemes like pulseflow://auth on iOS?",
                "correct_idx": 2,
                "options": [
                    {"text": "Darwin blocks custom URL schemes on cellular networks.", "reason": "Option A is wrong because custom URL schemes are local IPC dispatches independent of network interfaces."},
                    {"text": "SwiftUI NavigationStack crashes when parsing custom schemes.", "reason": "Option B is wrong because URL parsing handles any RFC-compliant scheme without crashing."},
                    {"text": "Malicious apps can register identical schemes and hijack tokens.", "reason": "Option C is correct: iOS allows multiple apps to declare the same custom scheme, exposing authorization codes to interception."},
                    {"text": "App Store Connect rejects binaries declaring CFBundleURLTypes.", "reason": "Option D is wrong because CFBundleURLTypes remains legal for non-sensitive integrations, though insecure for auth."}
                ]
            },
            {
                "question": "How does iOS evaluate the ordered `components` array inside an apple-app-site-association (AASA) file?",
                "correct_idx": 0,
                "options": [
                    {"text": "Sequentially top-to-bottom where the first matching rule wins.", "reason": "Option A is correct: placing `exclude: true` rules above broader wildcards ensures excluded web paths stay in Safari."},
                    {"text": "Alphabetically by path length ignoring rule array order.", "reason": "Option B is wrong because Apple's swcd daemon strictly respects the declared array order."},
                    {"text": "Randomly across worker threads during every link tap.", "reason": "Option C is wrong because rule matching is deterministic and ordered."},
                    {"text": "Only after following up to five HTTP redirects.", "reason": "Option D is wrong because Apple's AASA fetcher rejects any HTTP redirect."}
                ]
            }
        ],
        "exercise": {
            "title": "Ordered AASA Universal Link Rule Evaluator & Host Guard",
            "instructions": "Implement <code>UniversalLinkVerifier.shouldOpenInApp(url:allowedHosts:rules:)</code> enforcing HTTPS-only transport, whitelisted hosts, and top-down AASA <code>components</code> prefix/wildcard matching with <code>exclude</code> support.",
            "starter_code": """import Foundation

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
runTests()""",
            "hints": [
                "First verify url.scheme?.lowercased() == \"https\" and check that allowedHosts.map { $0.lowercased() } contains url.host?.lowercased().",
                "Loop over rules in order; for a pattern ending in \"/*\", let prefix = String(pattern.dropLast(1)) (which keeps the trailing \"/\") and check url.path.hasPrefix(prefix).",
                "As soon as a rule matches, immediately `return !rule.exclude`; if the loop finishes without a match, `return false`."
            ],
            "solution_code": """import Foundation

struct AASAComponentRule: Sendable {
    let pathPattern: String
    let exclude: Bool

    init(pathPattern: String, exclude: Bool = false) {
        self.pathPattern = pathPattern
        self.exclude = exclude
    }
}

enum UniversalLinkVerifier {
    private static func matches(path: String, pattern: String) -> Bool {
        if pattern.hasSuffix("/*") {
            let prefix = String(pattern.dropLast(1))
            return path.hasPrefix(prefix)
        }
        return path == pattern
    }

    static func shouldOpenInApp(
        url: URL,
        allowedHosts: Set<String>,
        rules: [AASAComponentRule]
    ) -> Bool {
        guard url.scheme?.lowercased() == "https",
              let host = url.host?.lowercased() else {
            return false
        }
        let normalizedHosts = Set(allowedHosts.map { $0.lowercased() })
        guard normalizedHosts.contains(host) else {
            return false
        }

        let path = url.path
        for rule in rules {
            if matches(path: path, pattern: rule.pathPattern) {
                return !rule.exclude
            }
        }
        return false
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
    assert(UniversalLinkVerifier.shouldOpenInApp(url: URL(string: "https://pulseflow.app/incidents/99")!, allowedHosts: hosts, rules: rules) == true)
    assert(UniversalLinkVerifier.shouldOpenInApp(url: URL(string: "https://pulseflow.app/incidents/export/csv")!, allowedHosts: hosts, rules: rules) == false)
    assert(UniversalLinkVerifier.shouldOpenInApp(url: URL(string: "pulseflow://incidents/99")!, allowedHosts: hosts, rules: rules) == false)
    assert(UniversalLinkVerifier.shouldOpenInApp(url: URL(string: "https://evil.example.com/incidents/99")!, allowedHosts: hosts, rules: rules) == false)
    print("  ✅ All tests passed!")
}
runTests()""",
            "solution_explanation": "Validating HTTPS schemes, whitelisted domains, and top-down AASA exclusions mirrors Apple's swcd daemon and eliminates custom-scheme deep-link hijacking."
        },
        "primary_sources": [
            {"title": "Apple Developer: Supporting Associated Domains & Universal Links", "url": "https://developer.apple.com/documentation/xcode/supporting-associated-domains", "desc": "Official specification for AASA components, CDN fetching, and entitlement setup."},
            {"title": "Apple Developer: App Clips Overview", "url": "https://developer.apple.com/documentation/app_clips", "desc": "Architecting sub-15MB instant experiences and migrating data to full app installs."}
        ],
        "coaching_prompt": "How would you structure your SPM modules so an App Clip target reuses your DesignSystem and CoreNetwork packages while staying well below the 15MB uncompressed binary limit?"
    },

    "image-pipeline-downsampling-and-jetsam-defense": {
        "title": "Image Pipeline, CGImageSource Downsampling & Darwin Jetsam Defense",
        "subtitle": "Dirty vs clean VM pages, preventing 195MB bitmap spikes with ImageIO thumbnail downsampling, cost-bounded NSCache, and AsyncImage pitfalls.",
        "cheatsheet_url": "../reference/profiling-and-testing-cheatsheet.html",
        "cheatsheet_title": "Profiling & Testing Cheatsheet",
        "android_anchor_html": """
        <p>On Android, loading full-resolution camera photos into a <code>RecyclerView</code> or Compose <code>LazyColumn</code> causes <code>OutOfMemoryError</code> unless Coil/Glide downsamples via <code>BitmapFactory.Options.inSampleSize</code>.</p>
        <p>On iOS, there is no JVM heap cap—instead, the <strong>Darwin Kernel Jetsam</strong> daemon tracks your process's <strong>Dirty + Compressed Memory Footprint</strong> (with zero disk swap for app heap!). Four full-resolution 48MP photos decoded simultaneously will spike dirty RAM by ~780MB and instantly kill your app.</p>
        """,
        "core_sections_html": """
        <h3>1. Dirty vs. Clean Memory &amp; The Bitmap Math</h3>
        <p>Memory Footprint = <strong>Dirty Pages</strong> + <strong>Compressed Pages</strong> (Clean memory-mapped files like Mach-O code or unmutated <code>Data(contentsOf: options: .mappedIfSafe)</code> can be evicted freely by the kernel and do <em>not</em> count against Jetsam!).</p>
        <ul>
          <li>A compressed 3MB 48MP HEIC/JPEG file (<code>8064 × 6048</code>) decoded via <code>UIImage(data:)</code> allocates an uncompressed RGBA raster buffer: <code>8064 × 6048 × 4 bytes ≈ 195 MB</code> of <strong>dirty memory</strong>!</li>
          <li>If displayed inside a <code>100pt × 75pt</code> thumbnail on a <code>3x</code> Retina display (<code>300 × 225 px</code>), the needed buffer is only <code>300 × 225 × 4 ≈ 270 KB</code>—<strong>a 720× memory reduction</strong>!</li>
        </ul>

        <h3>2. Zero-Full-Decode Downsampling with <code>ImageIO</code></h3>
        <pre><code>import ImageIO

func downsample(imageData: Data, maxPointDimension: CGFloat, scale: CGFloat) -&gt; CGImage? {
    // 1. Do NOT decode full image when creating source container:
    let sourceOpts = [kCGImageSourceShouldCache: false] as CFDictionary
    guard let source = CGImageSourceCreateWithData(imageData as CFData, sourceOpts) else { return nil }

    // 2. Stream-decode ONLY the target thumbnail pixels immediately:
    let downsampleOpts: [CFString: Any] = [
        kCGImageSourceCreateThumbnailFromImageAlways: true,
        kCGImageSourceShouldCacheImmediately: true,
        kCGImageSourceCreateThumbnailWithTransform: true,
        kCGImageSourceThumbnailMaxPixelSize: maxPointDimension * scale
    ]
    return CGImageSourceCreateThumbnailAtIndex(source, 0, downsampleOpts as CFDictionary)
}</code></pre>

        <h3>3. Why SwiftUI's Built-In <code>AsyncImage</code> Fails in Production Feeds</h3>
        <p><code>AsyncImage</code> decodes full bitmaps without point-size downsampling, lacks a dedicated decoded-pixel cost budget, and cancels/restarts downloads aggressively during fast scrolling. Production apps build an actor-coalesced downloader backed by <code>ImageIO</code> downsampling + cost-bounded <code>NSCache</code> (where <code>cost = bytesPerRow * height</code>) + disk cache (or Nuke / Kingfisher).</p>
        """,
        "failure_mode_html": """
        <p><strong>Resizing via <code>UIImage(data:)</code> Before Drawing Into a Smaller Context:</strong> Calling <code>UIImage(data: rawBytes)</code> and then drawing it into a smaller <code>UIGraphicsImageRenderer</code> still allocates the massive 195MB uncompressed source bitmap spike first—triggering Jetsam high-water-mark termination! Always downsample straight from compressed bytes/URL using <code>CGImageSourceCreateThumbnailAtIndex</code> with <code>kCGImageSourceShouldCache: false</code>.</p>
        """,
        "quizzes": [
            {
                "question": "Why must kCGImageSourceShouldCache be false when creating the CGImageSource before downsampling?",
                "correct_idx": 3,
                "options": [
                    {"text": "Forces URLSession to bypass cellular data limits.", "reason": "Option A is wrong because ImageIO flags govern local decoding buffers, not network interfaces."},
                    {"text": "Converts PNG alpha channels into grayscale vectors.", "reason": "Option B is wrong because caching flags do not alter color spaces or alpha channels."},
                    {"text": "Moves SwiftUI body evaluation onto background actors.", "reason": "Option C is wrong because SwiftUI view bodies remain isolated to MainActor."},
                    {"text": "Prevents caching the full uncompressed source bitmap.", "reason": "Option D is correct: disabling source caching avoids allocating the massive full-resolution raster buffer in dirty memory."}
                ]
            },
            {
                "question": "Which memory category directly counts toward Darwin Jetsam terminating an iOS app?",
                "correct_idx": 1,
                "options": [
                    {"text": "Clean memory-mapped read-only system framework binaries.", "reason": "Option A is wrong because clean pages backed by disk files can be discarded and paged back in by the kernel."},
                    {"text": "Dirty heap allocations plus compressed memory pages.", "reason": "Option B is correct: iOS has no swap space for app heap, so Jetsam kills processes whose dirty + compressed footprint breaches device limits."},
                    {"text": "Files saved inside the excluded Caches directory.", "reason": "Option C is wrong because files on flash storage consume disk space, not virtual memory footprint."},
                    {"text": "Static witness tables inside compiled Mach-O segments.", "reason": "Option D is wrong because read-only Mach-O segments are clean pages."}
                ]
            }
        ],
        "exercise": {
            "title": "Real ImageIO Thumbnail Downsampler & Dirty-Byte Budget Calculator",
            "instructions": "Using real Apple <code>CoreGraphics</code> and <code>ImageIO</code>, implement <code>ImagePipeline.downsample</code> with <code>kCGImageSourceShouldCache: false</code> and <code>CGImageSourceCreateThumbnailAtIndex</code>, plus <code>ImagePipeline.decodedByteFootprint</code> (<code>bytesPerRow * height</code>).",
            "starter_code": """import Foundation
import CoreGraphics
import ImageIO
import UniformTypeIdentifiers

enum ImagePipeline {
    // TODO: 1. Create CGImageSource with [kCGImageSourceShouldCache: false]
    // TODO: 2. Downsample at index 0 using:
    //   - kCGImageSourceCreateThumbnailFromImageAlways: true
    //   - kCGImageSourceShouldCacheImmediately: true
    //   - kCGImageSourceCreateThumbnailWithTransform: true
    //   - kCGImageSourceThumbnailMaxPixelSize: Int(ceil(maxPointSize * scale))
    static func downsample(data: Data, maxPointSize: CGFloat, scale: CGFloat) -> CGImage? {
        fatalError("TODO: Implement ImageIO downsample")
    }

    // TODO: Return exact dirty raster byte footprint of a CGImage (bytesPerRow * height)
    static func decodedByteFootprint(of image: CGImage) -> Int {
        fatalError("TODO: Implement decodedByteFootprint")
    }
}

func makeSyntheticPNG(width: Int, height: Int) -> (data: Data, fullImage: CGImage) {
    let colorSpace = CGColorSpaceCreateDeviceRGB()
    let ctx = CGContext(
        data: nil,
        width: width,
        height: height,
        bitsPerComponent: 8,
        bytesPerRow: width * 4,
        space: colorSpace,
        bitmapInfo: CGImageAlphaInfo.premultipliedLast.rawValue
    )!
    let full = ctx.makeImage()!
    let mutableData = NSMutableData()
    let dest = CGImageDestinationCreateWithData(mutableData, UTType.png.identifier as CFString, 1, nil)!
    CGImageDestinationAddImage(dest, full, nil)
    CGImageDestinationFinalize(dest)
    return (mutableData as Data, full)
}

func runTests() {
    print("🧪 Running Lesson 3.14 Verification Tests...")
    let (pngData, fullImage) = makeSyntheticPNG(width: 1600, height: 1200)
    let fullBytes = ImagePipeline.decodedByteFootprint(of: fullImage)
    assert(fullBytes == 1600 * 1200 * 4, "Test 1 Failed: Full byte footprint mismatch")

    guard let thumb = ImagePipeline.downsample(data: pngData, maxPointSize: 100, scale: 3.0) else {
        assertionFailure("Test 2 Failed: Downsample returned nil")
        return
    }
    assert(thumb.width == 300 && thumb.height == 225, "Test 2 Failed: Expected 300x225, got \\(thumb.width)x\\(thumb.height)")

    let thumbBytes = ImagePipeline.decodedByteFootprint(of: thumb)
    assert(thumbBytes < fullBytes / 20, "Test 3 Failed: Expected >95% dirty memory reduction")
    print("  ✅ Challenge Passed: Real ImageIO downsampling reduced dirty bitmap from \\(fullBytes)B to \\(thumbBytes)B!")
}
runTests()""",
            "hints": [
                "Create source options `let srcOpts = [kCGImageSourceShouldCache: false] as CFDictionary` and guard `let src = CGImageSourceCreateWithData(data as CFData, srcOpts)`.",
                "Build downsampleOpts dictionary with the four kCGImageSource* keys and pass `Int(ceil(maxPointSize * scale))` for kCGImageSourceThumbnailMaxPixelSize.",
                "In decodedByteFootprint, return `image.bytesPerRow * image.height`."
            ],
            "solution_code": """import Foundation
import CoreGraphics
import ImageIO
import UniformTypeIdentifiers

enum ImagePipeline {
    static func downsample(data: Data, maxPointSize: CGFloat, scale: CGFloat) -> CGImage? {
        let sourceOptions = [kCGImageSourceShouldCache: false] as CFDictionary
        guard let source = CGImageSourceCreateWithData(data as CFData, sourceOptions) else {
            return nil
        }

        let maxPixelSize = max(1, Int(ceil(maxPointSize * scale)))
        let downsampleOptions: [CFString: Any] = [
            kCGImageSourceCreateThumbnailFromImageAlways: true,
            kCGImageSourceShouldCacheImmediately: true,
            kCGImageSourceCreateThumbnailWithTransform: true,
            kCGImageSourceThumbnailMaxPixelSize: maxPixelSize
        ]
        return CGImageSourceCreateThumbnailAtIndex(source, 0, downsampleOptions as CFDictionary)
    }

    static func decodedByteFootprint(of image: CGImage) -> Int {
        image.bytesPerRow * image.height
    }
}

func makeSyntheticPNG(width: Int, height: Int) -> (data: Data, fullImage: CGImage) {
    let colorSpace = CGColorSpaceCreateDeviceRGB()
    let ctx = CGContext(
        data: nil,
        width: width,
        height: height,
        bitsPerComponent: 8,
        bytesPerRow: width * 4,
        space: colorSpace,
        bitmapInfo: CGImageAlphaInfo.premultipliedLast.rawValue
    )!
    let full = ctx.makeImage()!
    let mutableData = NSMutableData()
    let dest = CGImageDestinationCreateWithData(mutableData, UTType.png.identifier as CFString, 1, nil)!
    CGImageDestinationAddImage(dest, full, nil)
    CGImageDestinationFinalize(dest)
    return (mutableData as Data, full)
}

func runTests() {
    print("🧪 Running Lesson 3.14 Verification Tests...")
    let (pngData, fullImage) = makeSyntheticPNG(width: 1600, height: 1200)
    let fullBytes = ImagePipeline.decodedByteFootprint(of: fullImage)
    assert(fullBytes == 1600 * 1200 * 4)
    guard let thumb = ImagePipeline.downsample(data: pngData, maxPointSize: 100, scale: 3.0) else {
        assertionFailure("Downsample failed")
        return
    }
    assert(thumb.width == 300 && thumb.height == 225)
    let thumbBytes = ImagePipeline.decodedByteFootprint(of: thumb)
    assert(thumbBytes < fullBytes / 20)
    print("  ✅ All tests passed!")
}
runTests()""",
            "solution_explanation": "ImageIO stream-decodes only the 300x225 thumbnail buffer (~270 KB) instead of the 1600x1200 full raster (~7.68 MB), preventing dirty-memory spikes that trigger Darwin Jetsam kills."
        },
        "primary_sources": [
            {"title": "WWDC18 / Apple Docs: Image and Graphics Best Practices", "url": "https://developer.apple.com/documentation/imageio/cgimagesource", "desc": "Canonical Apple engineering deep dive on dirty memory, ImageIO downsampling, and backing-store reduction."},
            {"title": "Apple Developer: Reducing Your App's Memory Use", "url": "https://developer.apple.com/documentation/xcode/reducing-your-app-s-memory-use", "desc": "Understanding Darwin Jetsam limits, clean vs dirty vs compressed VM pages, and NSCache budgets."}
        ],
        "coaching_prompt": "How would you pair this ImageIO downsampler with an actor-isolated in-flight request coalescer so 5 identical avatar cells scrolling onscreen only trigger 1 network fetch and 1 decode?"
    }
}
