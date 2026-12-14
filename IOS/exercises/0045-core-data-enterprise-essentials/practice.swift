import Foundation
import CoreData

func makeSQLiteCoordinator(at url: URL) throws -> NSPersistentStoreCoordinator {
    let model = NSManagedObjectModel()
    let entity = NSEntityDescription()
    entity.name = "IncidentEntity"
    entity.managedObjectClassName = NSStringFromClass(NSManagedObject.self)

    let idAttr = NSAttributeDescription()
    idAttr.name = "incidentID"
    idAttr.attributeType = .stringAttributeType
    idAttr.isOptional = false

    let scoreAttr = NSAttributeDescription()
    scoreAttr.name = "severityScore"
    scoreAttr.attributeType = .integer64AttributeType
    scoreAttr.isOptional = false

    entity.properties = [idAttr, scoreAttr]
    model.entities = [entity]

    let psc = NSPersistentStoreCoordinator(managedObjectModel: model)
    _ = try psc.addPersistentStore(ofType: NSSQLiteStoreType, configurationName: nil, at: url, options: nil)
    return psc
}

// TODO: 1. Create a `.privateQueueConcurrencyType` context attached to `psc`,
// and inside `try await context.perform { ... }` insert each (id, score) as "IncidentEntity" and `try context.save()`.
func ingestBatch(_ items: [(id: String, score: Int64)], into psc: NSPersistentStoreCoordinator) async throws {
    fatalError("TODO: Implement private-queue Core Data batch insert")
}

// TODO: 2. Create a separate `.privateQueueConcurrencyType` reader context attached to `psc`,
// and inside `try await reader.perform { ... }` fetch "IncidentEntity" rows with `severityScore >= minScore`
// sorted descending by `severityScore`, returning ONLY Sendable `[String]` incidentIDs!
func fetchHighSeverityIDs(minScore: Int64, from psc: NSPersistentStoreCoordinator) async throws -> [String] {
    fatalError("TODO: Implement thread-safe Core Data predicate fetch")
}

func runTests() async throws {
    print("🧪 Running Real Apple Core Data Concurrency Verification Tests...")
    let dbURL = FileManager.default.temporaryDirectory
        .appendingPathComponent("pulse_cd_\(UUID().uuidString).sqlite")
    defer {
        for suffix in ["", "-wal", "-shm"] {
            try? FileManager.default.removeItem(atPath: dbURL.path + suffix)
        }
    }

    let psc = try makeSQLiteCoordinator(at: dbURL)
    try await ingestBatch([("inc_low", 20), ("inc_crit", 95), ("inc_high", 75)], into: psc)

    let critical = try await fetchHighSeverityIDs(minScore: 70, from: psc)
    assert(critical == ["inc_crit", "inc_high"], "Test Failed: Expected ['inc_crit', 'inc_high'], got \(critical)")
    print("  ✅ Challenge Passed: Real Core Data SQLite store & private-queue perform isolation verified!")
}
try await runTests()
