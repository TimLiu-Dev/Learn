import Foundation
import OSLog
import PulseDomain
import Synchronization

public struct DailyDiagnosticsSnapshot: Sendable, Equatable {
    public let buildNumber: String
    public let hangMsPerHour: Double
    public let peakDirtyMemoryMB: Double
    public let jetsamBackgroundExits: Int

    public init(
        buildNumber: String,
        hangMsPerHour: Double,
        peakDirtyMemoryMB: Double,
        jetsamBackgroundExits: Int
    ) {
        self.buildNumber = buildNumber
        self.hangMsPerHour = hangMsPerHour
        self.peakDirtyMemoryMB = peakDirtyMemoryMB
        self.jetsamBackgroundExits = jetsamBackgroundExits
    }
}

public enum SLOAlert: Sendable, Equatable {
    case hangRateBreached
    case dirtyMemoryNearJetsamLimit
    case jetsamKillsObserved(Int)
}

public final class PulseTelemetryEngine: TelemetryRecording, Sendable {
    private let logger = Logger(subsystem: "com.pulseflow.enterprise", category: "observability")
    private let counters = Mutex<[String: Int]>([:])

    public init() {}

    public func incrementCounter(_ metric: String) {
        counters.withLock { $0[metric, default: 0] += 1 }
    }

    public func counterValue(_ metric: String) -> Int {
        counters.withLock { $0[metric, default: 0] }
    }

    public func evaluateMetricKitSnapshot(
        _ snapshot: DailyDiagnosticsSnapshot,
        redactedSessionID: String
    ) -> [SLOAlert] {
        logger.info(
            "Auditing MetricKit build \(snapshot.buildNumber, privacy: .public) session \(redactedSessionID, privacy: .private)"
        )
        var alerts: [SLOAlert] = []
        if snapshot.hangMsPerHour > 250.0 {
            alerts.append(.hangRateBreached)
        }
        if snapshot.peakDirtyMemoryMB > 180.0 {
            alerts.append(.dirtyMemoryNearJetsamLimit)
        }
        if snapshot.jetsamBackgroundExits > 0 {
            alerts.append(.jetsamKillsObserved(snapshot.jetsamBackgroundExits))
        }
        if !alerts.isEmpty {
            incrementCounter("slo.breach")
        }
        return alerts
    }
}
