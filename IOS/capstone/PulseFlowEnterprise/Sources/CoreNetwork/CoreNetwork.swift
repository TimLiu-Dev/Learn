import Foundation
import PulseDomain
import Telemetry

public actor OAuthTokenCoordinator {
    private var currentToken: String?
    private var inFlightRefresh: Task<String, Error>?
    private let refreshProvider: @Sendable () async throws -> String
    private let telemetry: any TelemetryRecording

    public init(
        telemetry: any TelemetryRecording,
        refreshProvider: @escaping @Sendable () async throws -> String
    ) {
        self.telemetry = telemetry
        self.refreshProvider = refreshProvider
    }

    /// Coalesces N concurrent 401 token refresh calls into a single network round-trip.
    public func validToken(forceRefresh: Bool = false) async throws -> String {
        if !forceRefresh, let token = currentToken {
            return token
        }
        if let activeTask = inFlightRefresh {
            telemetry.incrementCounter("oauth.coalesced_waiters")
            return try await activeTask.value
        }

        let task = Task<String, Error> { [refreshProvider] in
            try await refreshProvider()
        }
        inFlightRefresh = task
        defer { inFlightRefresh = nil }

        let freshToken = try await task.value
        currentToken = freshToken
        telemetry.incrementCounter("oauth.network_refreshes")
        return freshToken
    }
}

public struct SSEFrame: Equatable, Sendable {
    public let event: String
    public let payload: String
}

public enum SSEStreamDecoder {
    public static func decode<S: AsyncSequence>(_ lines: S) async throws -> [SSEFrame] where S.Element == String {
        var frames: [SSEFrame] = []
        var currentEvent = "message"
        var dataBuffer: [String] = []

        for try await line in lines {
            if line.hasPrefix(":") { continue }
            if line.isEmpty {
                if !dataBuffer.isEmpty {
                    frames.append(SSEFrame(event: currentEvent, payload: dataBuffer.joined(separator: "\n")))
                }
                currentEvent = "message"
                dataBuffer.removeAll(keepingCapacity: true)
            } else if line.hasPrefix("event:") {
                let raw = line.dropFirst(6)
                currentEvent = raw.first == " " ? String(raw.dropFirst()) : String(raw)
            } else if line.hasPrefix("data:") {
                let raw = line.dropFirst(5)
                let val = raw.first == " " ? String(raw.dropFirst()) : String(raw)
                if val == "[DONE]" { break }
                dataBuffer.append(val)
            }
        }
        return frames
    }
}
