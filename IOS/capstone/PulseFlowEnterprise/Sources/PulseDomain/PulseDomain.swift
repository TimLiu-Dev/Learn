import Foundation

public enum IncidentSeverity: String, Codable, Sendable, CaseIterable {
    case info
    case warning
    case critical
}

public enum CausalOrdering: Equatable, Sendable {
    case equal
    case happenedBefore
    case happenedAfter
    case concurrentConflict
}

public struct VectorClock: Codable, Equatable, Sendable {
    public private(set) var versions: [String: Int]

    public init(versions: [String: Int] = [:]) {
        self.versions = versions
    }

    public mutating func tick(nodeID: String) {
        versions[nodeID, default: 0] += 1
    }

    public func compare(to other: VectorClock) -> CausalOrdering {
        let keys = Set(versions.keys).union(other.versions.keys)
        var hasLess = false
        var hasGreater = false
        for key in keys {
            let lhs = versions[key, default: 0]
            let rhs = other.versions[key, default: 0]
            if lhs < rhs { hasLess = true }
            if lhs > rhs { hasGreater = true }
        }
        if hasLess && hasGreater { return .concurrentConflict }
        if hasLess { return .happenedBefore }
        if hasGreater { return .happenedAfter }
        return .equal
    }

    public func merged(with other: VectorClock) -> VectorClock {
        let keys = Set(versions.keys).union(other.versions.keys)
        var combined: [String: Int] = [:]
        for key in keys {
            combined[key] = max(versions[key, default: 0], other.versions[key, default: 0])
        }
        return VectorClock(versions: combined)
    }
}

public struct Incident: Codable, Equatable, Identifiable, Sendable {
    public let id: String
    public var title: String
    public var severity: IncidentSeverity
    public var latencyMs: Int64
    public var clock: VectorClock

    public init(
        id: String,
        title: String,
        severity: IncidentSeverity,
        latencyMs: Int64,
        clock: VectorClock = VectorClock()
    ) {
        self.id = id
        self.title = title
        self.severity = severity
        self.latencyMs = latencyMs
        self.clock = clock
    }
}

public protocol TelemetryRecording: Sendable {
    func incrementCounter(_ metric: String)
    func counterValue(_ metric: String) -> Int
}
