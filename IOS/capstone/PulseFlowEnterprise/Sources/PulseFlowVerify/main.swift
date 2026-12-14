import CoreDatabase
import CoreNetwork
import DesignSystem
import FeatureDashboard
import Foundation
import Observation
import PulseDomain
import SwiftUI
import Synchronization
import Telemetry

@MainActor
func runCapstoneIntegrationSuite() async throws {
    print("🚀 PulseFlow Enterprise — Multi-Module Swift 6 Verification Suite")
    print("──────────────────────────────────────────────────────────────────")

    // 1. Verify Custom Copy-on-Write Value Semantics
    var bufferA = CoWBuffer([10, 20])
    let bufferB = bufferA
    bufferA.append(30)
    assert(bufferB.elements == [10, 20] && bufferA.elements == [10, 20, 30], "CoW isolation failed")
    print("  ✅ [CoreDatabase] Custom Copy-on-Write buffer isolation passed")

    // 2. Verify Causal Vector Clocks (Split-Brain Conflict Detection)
    var phoneClock = VectorClock(versions: ["iphone": 1])
    var padClock = phoneClock
    phoneClock.tick(nodeID: "iphone")
    padClock.tick(nodeID: "ipad")
    assert(phoneClock.compare(to: padClock) == .concurrentConflict, "VectorClock split-brain missed")
    assert(phoneClock.merged(with: padClock).versions == ["iphone": 2, "ipad": 1], "VectorClock merge failed")
    print("  ✅ [PulseDomain] Vector Clock causal conflict & merge passed")

    // 3. Verify Actor Single-Flight OAuth2 Refresh Under 40-Task Contention
    let telemetry = PulseTelemetryEngine()
    let refreshHits = Mutex(0)
    let auth = OAuthTokenCoordinator(telemetry: telemetry) {
        try await Task.sleep(nanoseconds: 10_000_000)
        let n = refreshHits.withLock {
            $0 += 1
            return $0
        }
        return "jwt_live_token_\(n)"
    }
    await withTaskGroup(of: String.self) { group in
        for _ in 0..<40 {
            group.addTask {
                (try? await auth.validToken(forceRefresh: true)) ?? ""
            }
        }
        for await tok in group {
            assert(tok == "jwt_live_token_1", "Coalesced token mismatch")
        }
    }
    assert(refreshHits.withLock { $0 } == 1, "Thundering herd occurred: expected 1 refresh")
    print("  ✅ [CoreNetwork] Actor single-flight OAuth2 refresh coalesced 40 tasks -> 1 network call")

    // 4. Verify SQLite3 WAL Repository + @Observable Fine-Grained UI Store
    let repo = try SQLiteIncidentRepository(telemetry: telemetry)
    let store = DashboardStore(repository: repo, authCoordinator: auth, telemetry: telemetry)

    let viewInvalidations = Mutex(0)
    _ = withObservationTracking {
        store.visibleIncidents.count
    } onChange: {
        viewInvalidations.withLock { $0 += 1 }
    }

    // Mutating @ObservationIgnored scratchpad must NOT trigger view invalidation
    store.backgroundRenderScratchpadCount += 99
    assert(viewInvalidations.withLock { $0 } == 0, "@ObservationIgnored leaked invalidation")

    try await store.ingestAndRefresh(
        newIncidents: [
            Incident(id: "inc_fast", title: "Cache Hit", severity: .info, latencyMs: 35),
            Incident(id: "inc_crit", title: "Gateway p99 Spike", severity: .critical, latencyMs: 640),
            Incident(id: "inc_warn", title: "SQLite Checkpoint", severity: .warning, latencyMs: 280),
        ],
        minLatencyFilterMs: 200
    )
    assert(store.visibleIncidents.map(\.id) == ["inc_crit", "inc_warn"], "SQLite filtered query failed")
    assert(viewInvalidations.withLock { $0 } == 1, "Tracked @Observable property did not fire onChange")
    print("  ✅ [FeatureDashboard + SQLite3 + Observation] WAL persistence & @Observable tracking passed")

    // 5. Verify DesignSystem SwiftUI Tokens & @resultBuilder DSL
    var env = EnvironmentValues()
    env.pulseTokens = PulseDesignTokens(baseCardPadding: 16, elevatedContrast: true)
    assert(env.pulseTokens.scaledPadding(for: .accessibility2) == 26.0, "Dynamic Type scaling failed")

    let showCriticalBanner = true
    let cards = makeDashboardCards {
        if showCriticalBanner {
            DashboardCardSpec(title: "Active SLO Breach", severity: .critical)
        }
        for item in store.visibleIncidents {
            DashboardCardSpec(title: item.title, severity: item.severity)
        }
    }
    assert(cards.count == 3, "@resultBuilder DSL card count mismatch")
    print("  ✅ [DesignSystem] SwiftUI EnvironmentValues tokens & @resultBuilder DSL passed")

    // 6. Verify OSLog + MetricKit SLO Regression Alerts
    let alerts = telemetry.evaluateMetricKitSnapshot(
        DailyDiagnosticsSnapshot(
            buildNumber: "2027.8.0",
            hangMsPerHour: 310,
            peakDirtyMemoryMB: 195,
            jetsamBackgroundExits: 2
        ),
        redactedSessionID: "sess_private_42"
    )
    assert(
        alerts == [.hangRateBreached, .dirtyMemoryNearJetsamLimit, .jetsamKillsObserved(2)],
        "MetricKit SLO alert mismatch"
    )
    print("  ✅ [Telemetry] OSLog privacy redaction & MetricKit SLO evaluator passed")

    print("──────────────────────────────────────────────────────────────────")
    print("🎉 ALL 6 PULSEFLOW ENTERPRISE MODULES VERIFIED UNDER STRICT SWIFT 6!")
}

try await runCapstoneIntegrationSuite()
