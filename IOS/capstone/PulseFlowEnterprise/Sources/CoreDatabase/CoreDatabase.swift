import Foundation
import PulseDomain
import SQLite3
import Telemetry

private let SQLITE_TRANSIENT_BIND = unsafeBitCast(-1, to: sqlite3_destructor_type.self)

/// Custom Copy-on-Write value buffer utilizing `isKnownUniquelyReferenced`
public struct CoWBuffer<Element: Equatable>: Equatable {
    private final class Storage {
        var elements: [Element]
        init(_ elements: [Element]) { self.elements = elements }
    }

    private var storage: Storage

    public init(_ elements: [Element] = []) {
        self.storage = Storage(elements)
    }

    public var count: Int { storage.elements.count }
    public var elements: [Element] { storage.elements }

    public mutating func append(_ item: Element) {
        if !isKnownUniquelyReferenced(&storage) {
            storage = Storage(storage.elements)
        }
        storage.elements.append(item)
    }

    public static func == (lhs: CoWBuffer<Element>, rhs: CoWBuffer<Element>) -> Bool {
        lhs.storage === rhs.storage || lhs.storage.elements == rhs.storage.elements
    }
}

public enum DatabaseError: Error {
    case openFailed
    case schemaFailed
    case statementFailed
}

/// Actor-isolated SQLite3 WAL store using parameterized prepared statements
public actor SQLiteIncidentRepository {
    private nonisolated(unsafe) var db: OpaquePointer?
    private let telemetry: any TelemetryRecording

    public init(path: String = ":memory:", telemetry: any TelemetryRecording) throws {
        self.telemetry = telemetry
        var handle: OpaquePointer?
        guard sqlite3_open(path, &handle) == SQLITE_OK else {
            throw DatabaseError.openFailed
        }
        self.db = handle

        let ddl = """
        PRAGMA journal_mode=WAL;
        CREATE TABLE IF NOT EXISTS incidents (
            id TEXT PRIMARY KEY NOT NULL,
            title TEXT NOT NULL,
            severity TEXT NOT NULL,
            latency_ms INTEGER NOT NULL
        );
        """
        guard sqlite3_exec(handle, ddl, nil, nil, nil) == SQLITE_OK else {
            sqlite3_close(handle)
            throw DatabaseError.schemaFailed
        }
    }

    deinit {
        if let db {
            sqlite3_close(db)
        }
    }

    public func upsert(_ incident: Incident) throws {
        let sql = """
        INSERT INTO incidents (id, title, severity, latency_ms)
        VALUES (?, ?, ?, ?)
        ON CONFLICT(id) DO UPDATE SET
            title = excluded.title,
            severity = excluded.severity,
            latency_ms = excluded.latency_ms;
        """
        var stmt: OpaquePointer?
        guard sqlite3_prepare_v2(db, sql, -1, &stmt, nil) == SQLITE_OK else {
            throw DatabaseError.statementFailed
        }
        defer { sqlite3_finalize(stmt) }

        sqlite3_bind_text(stmt, 1, incident.id, -1, SQLITE_TRANSIENT_BIND)
        sqlite3_bind_text(stmt, 2, incident.title, -1, SQLITE_TRANSIENT_BIND)
        sqlite3_bind_text(stmt, 3, incident.severity.rawValue, -1, SQLITE_TRANSIENT_BIND)
        sqlite3_bind_int64(stmt, 4, incident.latencyMs)

        guard sqlite3_step(stmt) == SQLITE_DONE else {
            throw DatabaseError.statementFailed
        }
        telemetry.incrementCounter("sqlite.upserts")
    }

    public func fetchSlowIncidents(minLatencyMs: Int64) throws -> [Incident] {
        let sql = """
        SELECT id, title, severity, latency_ms
        FROM incidents
        WHERE latency_ms >= ?
        ORDER BY latency_ms DESC;
        """
        var stmt: OpaquePointer?
        guard sqlite3_prepare_v2(db, sql, -1, &stmt, nil) == SQLITE_OK else {
            throw DatabaseError.statementFailed
        }
        defer { sqlite3_finalize(stmt) }

        sqlite3_bind_int64(stmt, 1, minLatencyMs)
        var results: [Incident] = []

        while sqlite3_step(stmt) == SQLITE_ROW {
            guard let idPtr = sqlite3_column_text(stmt, 0),
                  let titlePtr = sqlite3_column_text(stmt, 1),
                  let sevPtr = sqlite3_column_text(stmt, 2) else {
                continue
            }
            let severity = IncidentSeverity(rawValue: String(cString: sevPtr)) ?? .info
            let latency = sqlite3_column_int64(stmt, 3)
            results.append(
                Incident(
                    id: String(cString: idPtr),
                    title: String(cString: titlePtr),
                    severity: severity,
                    latencyMs: latency
                )
            )
        }
        return results
    }
}
