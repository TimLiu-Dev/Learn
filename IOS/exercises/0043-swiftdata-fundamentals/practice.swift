import Foundation

struct DeviceReading: Equatable, Sendable {
    let id: String
    let severity: String
    var value: Double
}

final class ScratchpadModelContext {
    private var committedStore: [String: DeviceReading] = [:]
    private var stagedStore: [String: DeviceReading] = [:]
    private(set) var hasChanges: Bool = false

    func insertOrUpdate(_ model: DeviceReading) {
        stagedStore[model.id] = model
        hasChanges = (stagedStore != committedStore)
    }

    func delete(id: String) {
        stagedStore.removeValue(forKey: id)
        hasChanges = (stagedStore != committedStore)
    }

    // TODO: 1. Commit stagedStore into committedStore and clear hasChanges
    func save() {
        fatalError("TODO: Implement save")
    }

    // TODO: 2. Discard uncommitted scratchpad edits by restoring stagedStore from committedStore and clearing hasChanges
    func rollback() {
        fatalError("TODO: Implement rollback")
    }

    // TODO: 3. Group current stagedStore values by keyPath (like iOS 27 @Query(sectionBy:)),
    // sorting items within each section by `id` ascending!
    func fetchSectioned<SectionKey: Hashable>(
        by keyPath: KeyPath<DeviceReading, SectionKey>
    ) -> [SectionKey: [DeviceReading]] {
        fatalError("TODO: Implement fetchSectioned")
    }
}

func runTests() {
    print("🧪 Running SwiftData Scratchpad & Sectioned Query Verification Tests...")
    let ctx = ScratchpadModelContext()
    ctx.insertOrUpdate(DeviceReading(id: "r2", severity: "critical", value: 99.1))
    ctx.insertOrUpdate(DeviceReading(id: "r1", severity: "critical", value: 95.4))
    ctx.insertOrUpdate(DeviceReading(id: "r3", severity: "info", value: 20.0))
    assert(ctx.hasChanges == true, "Test 1 Failed")

    ctx.save()
    assert(ctx.hasChanges == false, "Test 2 Failed")

    // Stage an accidental deletion, then rollback!
    ctx.delete(id: "r1")
    assert(ctx.hasChanges == true, "Test 3 Failed")
    ctx.rollback()
    assert(ctx.hasChanges == false, "Test 4 Failed")

    let sections = ctx.fetchSectioned(by: \.severity)
    assert(sections["critical"]?.map(\.id) == ["r1", "r2"], "Test 5 Failed: Expected sorted ['r1', 'r2']")
    assert(sections["info"]?.map(\.id) == ["r3"], "Test 6 Failed")
    print("  ✅ Challenge Passed: Transactional ModelContext rollback & sectioned @Query verified!")
}
runTests()
