import Foundation
import SQLite3

final class TelemetrySQLiteStore {
    private var db: OpaquePointer?

    init() throws {
        guard sqlite3_open(":memory:", &db) == SQLITE_OK else {
            throw NSError(domain: "SQLite", code: 1)
        }
        let schema = """
        PRAGMA journal_mode=WAL;
        CREATE TABLE telemetry (
            event_id TEXT PRIMARY KEY NOT NULL,
            latency_ms INTEGER NOT NULL
        );
        """
        guard sqlite3_exec(db, schema, nil, nil, nil) == SQLITE_OK else {
            throw NSError(domain: "SQLite", code: 2)
        }
    }

    deinit {
        sqlite3_close(db)
    }

    // TODO: 1. Prepare "INSERT INTO telemetry (event_id, latency_ms) VALUES (?, ?);"
    // Bind eventID at index 1 (using `unsafeBitCast(-1, to: sqlite3_destructor_type.self)`), latencyMs at index 2, step, and finalize!
    func insertEvent(eventID: String, latencyMs: Int64) throws {
        fatalError("TODO: Implement parameterized sqlite3 insertEvent")
    }

    // TODO: 2. Prepare "SELECT event_id FROM telemetry WHERE latency_ms >= ? ORDER BY latency_ms DESC;"
    // Bind minLatencyMs at index 1, step through SQLITE_ROW results reading column 0, finalize, and return IDs!
    func querySlowEventIDs(minLatencyMs: Int64) throws -> [String] {
        fatalError("TODO: Implement parameterized sqlite3 querySlowEventIDs")
    }
}

func runTests() throws {
    print("🧪 Running Real SQLite3 Prepared Statement Verification Tests...")
    let store = try TelemetrySQLiteStore()
    try store.insertEvent(eventID: "req_fast", latencyMs: 42)
    try store.insertEvent(eventID: "req_p99", latencyMs: 820)
    // Injection attempt in ID must be stored safely as literal text, never executed!
    try store.insertEvent(eventID: "req_mid'; DROP TABLE telemetry;--", latencyMs: 310)

    let slow = try store.querySlowEventIDs(minLatencyMs: 250)
    assert(
        slow == ["req_p99", "req_mid'; DROP TABLE telemetry;--"],
        "Test Failed: Expected parameterized results, got \(slow)"
    )
    print("  ✅ Challenge Passed: Real SQLite3 parameterized bindings & SQL injection immunity verified!")
}
try runTests()
