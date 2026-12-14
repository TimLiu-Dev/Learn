import CoreDatabase
import CoreNetwork
import DesignSystem
import Foundation
import Observation
import PulseDomain
import Telemetry

@Observable
@MainActor
public final class DashboardStore {
    public private(set) var visibleIncidents: [Incident] = []
    public private(set) var isSyncing: Bool = false
    @ObservationIgnored public var backgroundRenderScratchpadCount: Int = 0

    private let repository: SQLiteIncidentRepository
    private let authCoordinator: OAuthTokenCoordinator
    private let telemetry: any TelemetryRecording

    public init(
        repository: SQLiteIncidentRepository,
        authCoordinator: OAuthTokenCoordinator,
        telemetry: any TelemetryRecording
    ) {
        self.repository = repository
        self.authCoordinator = authCoordinator
        self.telemetry = telemetry
    }

    public func ingestAndRefresh(newIncidents: [Incident], minLatencyFilterMs: Int64) async throws {
        isSyncing = true
        defer { isSyncing = false }

        _ = try await authCoordinator.validToken()
        for item in newIncidents {
            try await repository.upsert(item)
        }
        visibleIncidents = try await repository.fetchSlowIncidents(minLatencyMs: minLatencyFilterMs)
        telemetry.incrementCounter("dashboard.refresh_completed")
    }
}
