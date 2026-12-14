import Foundation

protocol CacheStore<Key, Value>: AnyObject {
    associatedtype Key: Hashable
    associatedtype Value
    func get(_ key: Key) -> Value?
    func set(_ value: Value, for key: Key)
    func removeAll()
}

final class InMemoryStore<K: Hashable, V>: CacheStore {
    private var dict: [K: V] = [:]
    func get(_ key: K) -> V? { dict[key] }
    func set(_ value: V, for key: K) { dict[key] = value }
    func removeAll() { dict.removeAll() }
}

final class PrefixedMemoryStore: CacheStore {
    private var raw: [String: String] = [:]
    private let prefix: String
    init(prefix: String) { self.prefix = prefix }
    func get(_ key: String) -> String? { raw[prefix + key] }
    func set(_ value: String, for key: String) { raw[prefix + key] = value }
    func removeAll() { raw.removeAll() }
}

final class AnyCacheStore<Key: Hashable, Value>: CacheStore {
    private let _get: (Key) -> Value?
    private let _set: (Value, Key) -> Void
    private let _removeAll: () -> Void

    // TODO: Capture store.get, store.set, and store.removeAll closures inside init<S: CacheStore>
    init<S: CacheStore>(_ store: S) where S.Key == Key, S.Value == Value {
        fatalError("TODO: Implement type-erasing initializer")
    }

    func get(_ key: Key) -> Value? { _get(key) }
    func set(_ value: Value, for key: Key) { _set(value, key) }
    func removeAll() { _removeAll() }
}

func runTests() {
    print("🧪 Running Generics & Type Erasure Verification Tests...")
    let stores: [AnyCacheStore<String, String>] = [
        AnyCacheStore(InMemoryStore<String, String>()),
        AnyCacheStore(PrefixedMemoryStore(prefix: "v2_"))
    ]

    for (idx, store) in stores.enumerated() {
        store.set("token_\(idx)", for: "auth")
        assert(store.get("auth") == "token_\(idx)", "Test 1 Failed at index \(idx)")
        store.removeAll()
        assert(store.get("auth") == nil, "Test 2 Failed: removeAll did not clear store \(idx)")
    }
    print("  ✅ Challenge Passed: Heterogeneous CacheStore type erasure verified!")
}
runTests()
