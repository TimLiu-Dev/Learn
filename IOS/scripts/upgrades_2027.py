#!/usr/bin/env python3
"""
2027 WWDC26 / Swift 6.4 Content Infusions & Senior-Bar Exercise Overhauls
Keyed by slug stem (without the 4-digit numeric prefix, e.g. 'arc-and-memory-safety').
"""

import re


CONTENT_ADDITIONS_2027 = {
    "protocol-oriented-programming": """
        <h3>3. Swift 6.4 Ergonomics: Simplified Optional Opaque &amp; Existential Syntax (SE-0521)</h3>
        <p>Prior to Swift 6.4, combining <code>some</code> or <code>any</code> with optionals required awkward parentheses like <code>(some PaymentGateway)?</code> or <code>(any Logger)?</code>. Under <strong>SE-0521 (Swift 6.4)</strong>, you write <code>some PaymentGateway?</code> and <code>any Logger?</code> directly without extra parentheses—keeping protocol-driven APIs clean while preserving static vs. existential dispatch distinction.</p>
    """,
    "closures-and-error-handling": """
        <h3>3. Swift 6.4 Breakthrough: Asynchronous Cleanup Inside <code>defer</code></h3>
        <p>Historically, <code>defer</code> blocks were strictly synchronous, making actor-isolated resource teardown or async stream flushing tedious on early <code>throw</code> exits. <strong>Swift 6.4</strong> supports <code>await</code> inside <code>defer</code> within <code>async</code> functions—guaranteeing LIFO deterministic async cleanup (closing actor-owned sockets, committing telemetry batches) whether the scope returns normally or throws!</p>
    """,
    "noncopyable-types-inlinearray-and-span": """
        <h3>3. Swift 6.4 Zero-Copy <code>for-in</code> Iteration &amp; Noncopyable Containers</h3>
        <p><strong>Swift 6.4</strong> introduced noncopyable sequence iteration and standard containers holding <code>~Copyable</code> elements without Copy-on-Write overhead. You can now write standard <code>for element in span</code> and <code>for item in inlineArray</code> loops that borrow elements in place with zero implicit copying or heap traffic—plus direct C++20 <code>std::span</code> interop.</p>
    """,
    "result-builders-and-viewbuilder": """
        <h3>3. iOS 27 / Xcode 27 Update: Unified <code>@ContentBuilder</code> Backend</h3>
        <p>At WWDC26 (iOS 27), Apple unified SwiftUI's builder machinery onto a streamlined <strong><code>@ContentBuilder</code></strong> architecture. Complex conditional view hierarchies compile dramatically faster with sharper diagnostic pinpointing, though keeping subviews modular with <code>@ViewBuilder</code> helpers and avoiding <code>AnyView</code> remains essential for <code>AttributeGraph</code> diffing speed.</p>
    """,
    "observation-framework": """
        <h3>3. Swift 6.2+ / iOS 26–27: Transactional Streaming Outside Views (<code>SE-0475 Observations</code>)</h3>
        <p>While SwiftUI tracks <code>@Observable</code> reads inside <code>body</code> automatically, observing model changes in background actors, persistence coordinators, or analytics pipelines previously required clumsy recursive <code>withObservationTracking</code> calls. <strong>SE-0475</strong> adds <strong><code>Observations</code></strong>, a native transactional <code>AsyncSequence</code>:</p>
        <pre><code>let stateStream = Observations { viewModel.connectionStatus }
for await status in stateStream {
    // Coalesces multiple synchronous mutations up to the next suspension point!
    await telemetryActor.record(status)
}</code></pre>
    """,
    "scrollview-performance-and-preferencekey": """
        <h3>3. iOS 27 (WWDC26) Breakthrough: <code>swipeActionsContainer</code> &amp; Reorderable Stacks</h3>
        <p>Historically, needing swipe-to-delete or drag-to-reorder forced teams onto <code>List</code> even when custom card chrome demanded <code>LazyVStack</code> or <code>LazyVGrid</code>. <strong>iOS 27</strong> introduces <strong><code>swipeActionsContainer</code></strong> and native drag-and-drop reordering across <code>LazyVStack</code>, <code>LazyVGrid</code>, and custom containers—letting you choose <code>List</code> vs. <code>LazyVStack</code> purely on cell-recycling memory profile!</p>
    """,
    "adaptive-navigation-transitions-and-drag-drop": """
        <h3>3. iOS 27 Navigation &amp; Adaptive Chrome Upgrades</h3>
        <ul>
          <li><strong><code>CrossFadeNavigationTransition</code> &amp; <code>AnyNavigationTransition</code>:</strong> Clean native cross-fade push/pop transitions without requiring a matched geometry source ID, plus runtime transition switching.</li>
          <li><strong>Prominent Tab Roles &amp; Toolbar <code>visibilityPriority</code>:</strong> Highlight primary action tabs natively in <code>TabView</code> and dictate exact overflow priority when split-view windows resize in Xcode 27's Device Hub.</li>
        </ul>
    """,
    "swiftdata-fundamentals": """
        <h3>3. WWDC26 / iOS 27 SwiftData Power-User Upgrades</h3>
        <ul>
          <li><strong>Sectioned <code>@Query(sectionBy:)</code>:</strong> Group query results directly in SQLite via keypaths (accessing <code>_readings.sections</code>) without manual in-memory dictionary grouping.</li>
          <li><strong><code>@Attribute(.codable)</code> &amp; Native Enum <code>#Predicate</code>s:</strong> Persist nested <code>Codable</code> structs cleanly and filter by Swift enum cases directly inside <code>#Predicate</code> macros!</li>
        </ul>
    """,
    "advanced-swiftdata-and-migrations": """
        <h3>3. Observing SwiftData Outside SwiftUI (<code>ResultsObserver</code> &amp; <code>HistoryObserver</code>)</h3>
        <p>In <strong>iOS 27 (WWDC26)</strong>, SwiftData broke free from view-only reactivity by introducing <strong><code>ResultsObserver</code></strong> (first-class query observation inside ViewModels and coordinators) and <strong><code>HistoryObserver</code></strong> (streaming persistent history transactions directly into background sync engines without dropping down to raw Core Data <code>NSPersistentHistoryTrackingKey</code>).</p>
    """,
    "multi-package-spm-modularization": """
        <h3>3. Swift 6.4 Toolchain Standard: Unified Swift Build &amp; Native SBOMs</h3>
        <p>Starting in <strong>Swift 6.4 / Xcode 27</strong>, Swift Package Manager defaults to Apple's unified cross-platform <strong>Swift Build</strong> backend (matching Xcode's internal build graph) and natively emits <strong>Software Bill of Materials (SBOM)</strong> manifests in SPDX and CycloneDX formats for enterprise supply-chain compliance.</p>
    """,
    "objc-interop-and-runtime-bridging": """
        <h3>3. Swift 6.3 Direct C Export: The <code>@c</code> Attribute</h3>
        <p>Alongside <code>@objc</code> for Objective-C message dispatch, <strong>Swift 6.3</strong> stabilized the official <strong><code>@c</code></strong> attribute (replacing the underscored <code>@_cdecl</code>) to expose top-level Swift functions and C-compatible enums directly into generated C headers with zero Objective-C runtime dependency.</p>
    """,
    "modern-swift-testing-framework": """
        <h3>3. Swift 6.3+ Testing Additions: Warning Issues, Cancellation &amp; Attachments</h3>
        <p>Swift Testing in <strong>Swift 6.3 / Xcode 27</strong> gained non-failing <strong>warning-level issues</strong> (<code>Issue.record(..., severity: .warning)</code>), structured test cancellation hooks, and rich binary/image <strong><code>Attachment</code></strong> recording—attaching failed snapshot diffs or JSON payloads directly into <code>.xcresult</code> bundles.</p>
    """,
    "code-quality-linting-and-test-plans": """
        <h3>3. Swift 6.4 Source-Level Diagnostic Control (<code>@diagnose</code> / SE-0522)</h3>
        <p><strong>Swift 6.4 (SE-0522)</strong> introduced fine-grained compiler diagnostic controls allowing teams to promote specific warning groups directly into hard build errors (or scope-suppress known migration warnings) in source and SPM manifests alongside <code>swift-format</code> and SwiftLint.</p>
    """,
    "instruments-profiling-leaks-and-time": """
        <h3>3. Xcode 27 Instruments: Actor Contention &amp; Foundation Models Timelines</h3>
        <p><strong>Xcode 27 Instruments</strong> adds dedicated tracks for <strong>Swift Concurrency Actor Contention</strong> (pinpointing serialized actor mailbox queues delaying <code>@MainActor</code> frames) and <strong>Foundation Models Inference</strong> (visualizing model warm-up latency, prompt token throughput, and tool-call round-trips).</p>
    """,
    "foundation-models-and-coreml": """
        <h3>3. WWDC26 AI Engineering: Private Cloud Compute &amp; The <code>Evaluations</code> Framework</h3>
        <p>Because LLM outputs are probabilistic, traditional unit assertions fall short. At <strong>WWDC26 (iOS 27)</strong>, Apple shipped the <strong><code>Evaluations</code> Framework</strong> specifically to test <code>FoundationModels</code> prompts, <code>@Generable</code> schema adherence, and tool-calling reliability across benchmark datasets—paired with expanded Private Cloud Compute access and dedicated Xcode 27 Instruments AI profiling.</p>
    """,
}


EXERCISE_UPGRADES_2027 = {
    # 1. Fix Swift 6 #MutableGlobalVariable in ARC lesson
    "arc-and-memory-safety": {
        "title": "Eliminating Closure Retain Cycles & Verifying Deterministic ARC Teardown",
        "instructions": "<code>WorkerSession</code> leaks memory because <code>self.completionHandler</code> strongly captures <code>self</code>, while <code>DeinitTracker</code> counts deallocations without global mutable state. Fix the closure capture list using <code>[weak self]</code> so <code>session</code> deallocates deterministically at scope exit.",
        "starter_code": """import Foundation

final class DeinitTracker {
    private(set) var deinitCount = 0
    private(set) var workExecutedCount = 0
    func recordWork() { workExecutedCount += 1 }
    func recordDeinit() { deinitCount += 1 }
}

final class WorkerSession {
    let id: String
    let tracker: DeinitTracker
    var completionHandler: (() -> Void)?

    init(id: String, tracker: DeinitTracker) {
        self.id = id
        self.tracker = tracker
        // TODO: Fix retain cycle using [weak self] capture list and guard let self
        self.completionHandler = {
            self.performWork()
        }
    }

    func performWork() {
        tracker.recordWork()
    }

    deinit {
        tracker.recordDeinit()
    }
}

func runTests() {
    print("🧪 Running ARC & Memory Safety Verification Tests...")
    let tracker = DeinitTracker()
    do {
        let session = WorkerSession(id: "sess_42", tracker: tracker)
        session.completionHandler?()
        assert(tracker.workExecutedCount == 1, "Test 1 Failed: Work closure did not execute while alive")
        assert(tracker.deinitCount == 0, "Test 2 Failed: Premature deallocation while strong reference held")
    }
    assert(tracker.deinitCount == 1, "Test 3 Failed: WorkerSession leaked due to strong closure retain cycle!")
    print("  ✅ Challenge Passed: Retain cycle broken; deterministic ARC teardown verified!")
}
runTests()""",
        "hints": [
            "A stored closure property referencing `self` creates a `WorkerSession -> Closure -> WorkerSession` strong reference cycle.",
            "Add `[weak self] in` at the start of `self.completionHandler = { ... }` so the closure holds a non-owning side-table reference.",
            "Inside the closure, write `guard let self else { return }` before calling `self.performWork()`."
        ],
        "solution_code": """import Foundation

final class DeinitTracker {
    private(set) var deinitCount = 0
    private(set) var workExecutedCount = 0
    func recordWork() { workExecutedCount += 1 }
    func recordDeinit() { deinitCount += 1 }
}

final class WorkerSession {
    let id: String
    let tracker: DeinitTracker
    var completionHandler: (() -> Void)?

    init(id: String, tracker: DeinitTracker) {
        self.id = id
        self.tracker = tracker
        self.completionHandler = { [weak self] in
            guard let self else { return }
            self.performWork()
        }
    }

    func performWork() {
        tracker.recordWork()
    }

    deinit {
        tracker.recordDeinit()
    }
}

func runTests() {
    print("🧪 Running ARC & Memory Safety Verification Tests...")
    let tracker = DeinitTracker()
    do {
        let session = WorkerSession(id: "sess_42", tracker: tracker)
        session.completionHandler?()
        assert(tracker.workExecutedCount == 1)
        assert(tracker.deinitCount == 0)
    }
    assert(tracker.deinitCount == 1)
    print("  ✅ All tests passed!")
}
runTests()""",
        "solution_explanation": "Capturing `[weak self]` stores a side-table weak reference instead of incrementing the strong retain count, allowing ARC to deallocate WorkerSession immediately when its lexical scope ends—with zero Swift 6 global mutable state."
    },

    # 2. Upgrade 1-line POP & Witness Table Dispatch lesson
    "protocol-oriented-programming": {
        "title": "Protocol Witness Table Dispatch vs. Extension Shadowing Bug Fix",
        "instructions": "<code>PaymentReceiptGenerator</code> currently omits <code>calculateFee(cents:)</code> from the <code>PaymentGateway</code> protocol requirements, causing static extension dispatch to ignore <code>VIPGateway</code>'s custom zero-fee override when passed generically! Fix the protocol requirement so PWT dynamic dispatch runs, and implement <code>processBatch</code> using static generic specialization (<code>some PaymentGateway</code>).",
        "starter_code": """import Foundation

protocol PaymentGateway {
    var providerName: String { get }
    // TODO: 1. Promote calculateFee(cents: Int) -> Int into a formal protocol requirement
    // so conforming types dispatch through the Protocol Witness Table (PWT) instead of static extension shadowing!
}

extension PaymentGateway {
    // Default 3% fee
    func calculateFee(cents: Int) -> Int {
        (cents * 3) / 100
    }
}

struct StandardGateway: PaymentGateway {
    let providerName = "StandardStripe"
}

struct VIPZeroFeeGateway: PaymentGateway {
    let providerName = "EnterpriseDirect"
    func calculateFee(cents: Int) -> Int { 0 }
}

// TODO: 2. Implement totalNetSettlement(centsAmounts: [Int], using gateway: some PaymentGateway) -> Int
// For each amount, subtract gateway.calculateFee(cents: amount) and return the sum.
func totalNetSettlement(centsAmounts: [Int], using gateway: some PaymentGateway) -> Int {
    fatalError("TODO: Implement totalNetSettlement")
}

func runTests() {
    print("🧪 Running POP & Witness Table Dispatch Verification Tests...")
    let standard = StandardGateway()
    let vip = VIPZeroFeeGateway()
    let existentialVIP: any PaymentGateway = vip

    assert(totalNetSettlement(centsAmounts: [1000, 2000], using: standard) == 2910, "Test 1 Failed: Standard 3% fee expected")
    assert(totalNetSettlement(centsAmounts: [1000, 2000], using: vip) == 3000, "Test 2 Failed: VIP PWT override was shadowed by protocol extension!")
    assert(existentialVIP.calculateFee(cents: 5000) == 0, "Test 3 Failed: Existential container PWT lookup failed!")
    print("  ✅ Challenge Passed: Protocol Witness Table dispatch & generic specialization verified!")
}
runTests()""",
        "hints": [
            "Methods defined ONLY in a protocol extension are not added to the Protocol Witness Table (PWT); generic callers bind statically to the default implementation.",
            "Declare `func calculateFee(cents: Int) -> Int` inside `protocol PaymentGateway { ... }` so every conformer's PWT records its concrete implementation.",
            "Inside `totalNetSettlement`, reduce `centsAmounts` by summing `amount - gateway.calculateFee(cents: amount)`."
        ],
        "solution_code": """import Foundation

protocol PaymentGateway {
    var providerName: String { get }
    func calculateFee(cents: Int) -> Int
}

extension PaymentGateway {
    func calculateFee(cents: Int) -> Int {
        (cents * 3) / 100
    }
}

struct StandardGateway: PaymentGateway {
    let providerName = "StandardStripe"
}

struct VIPZeroFeeGateway: PaymentGateway {
    let providerName = "EnterpriseDirect"
    func calculateFee(cents: Int) -> Int { 0 }
}

func totalNetSettlement(centsAmounts: [Int], using gateway: some PaymentGateway) -> Int {
    centsAmounts.reduce(0) { acc, amount in
        acc + (amount - gateway.calculateFee(cents: amount))
    }
}

func runTests() {
    print("🧪 Running POP & Witness Table Dispatch Verification Tests...")
    let standard = StandardGateway()
    let vip = VIPZeroFeeGateway()
    let existentialVIP: any PaymentGateway = vip

    assert(totalNetSettlement(centsAmounts: [1000, 2000], using: standard) == 2910)
    assert(totalNetSettlement(centsAmounts: [1000, 2000], using: vip) == 3000)
    assert(existentialVIP.calculateFee(cents: 5000) == 0)
    print("  ✅ All tests passed!")
}
runTests()""",
        "solution_explanation": "Adding calculateFee(cents:) to the protocol declaration inserts a slot into the Protocol Witness Table (PWT), eliminating static extension shadowing while `some PaymentGateway` enables compile-time monomorphization without existential heap boxing."
    },

    # 3. Upgrade 1-line Generics & Type Erasure lesson
    "generics-and-metaprogramming": {
        "title": "Primary Associated Types & Type-Erased AnyCacheStore Wrapper",
        "instructions": "Complete the generic <code>AnyCacheStore&lt;Key, Value&gt;</code> type-erasing box forwarding <code>get</code>, <code>set</code>, and <code>removeAll</code> closures so heterogeneous concrete stores (like <code>InMemoryLRUStore</code> and <code>DiskBackedStore</code>) can be stored in uniform collections or swapped at runtime.",
        "starter_code": """import Foundation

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
        store.set("token_\\(idx)", for: "auth")
        assert(store.get("auth") == "token_\\(idx)", "Test 1 Failed at index \\(idx)")
        store.removeAll()
        assert(store.get("auth") == nil, "Test 2 Failed: removeAll did not clear store \\(idx)")
    }
    print("  ✅ Challenge Passed: Heterogeneous CacheStore type erasure verified!")
}
runTests()""",
        "hints": [
            "Type erasure hides the concrete type `S` inside closures whose signatures depend only on `Key` and `Value`.",
            "Assign `self._get = { store.get($0) }` and `self._set = { store.set($0, for: $1) }`.",
            "Assign `self._removeAll = { store.removeAll() }` to complete the witness forwarding box."
        ],
        "solution_code": """import Foundation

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

    init<S: CacheStore>(_ store: S) where S.Key == Key, S.Value == Value {
        self._get = { store.get($0) }
        self._set = { store.set($0, for: $1) }
        self._removeAll = { store.removeAll() }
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
        store.set("token_\\(idx)", for: "auth")
        assert(store.get("auth") == "token_\\(idx)")
        store.removeAll()
        assert(store.get("auth") == nil)
    }
    print("  ✅ All tests passed!")
}
runTests()""",
        "solution_explanation": "Capturing method closures inside AnyCacheStore erases the underlying concrete conformer while preserving full compile-time Key and Value type safety (alongside Swift's primary associated type syntax `any CacheStore<String, String>`)."
    },

    # 4. Fix Swift 6 Sendable capture error in AsyncStream lesson
    "async-stream": {
        "title": "Thread-Safe AsyncStream Bridging with Bounded Backpressure",
        "instructions": "Bridge the thread-safe <code>LegacySensorEmitter</code> callback API into an <code>AsyncStream&lt;Int&gt;</code> using <code>.bufferingNewest(5)</code> backpressure, and ensure <code>emitter.stop()</code> executes inside <code>continuation.onTermination</code> under strict Swift 6 concurrency.",
        "starter_code": """import Foundation
import Synchronization

final class LegacySensorEmitter: Sendable {
    private struct State {
        var callback: (@Sendable (Int) -> Void)?
        var isRunning: Bool = false
    }
    private let state = Mutex(State())

    var isRunning: Bool {
        state.withLock { $0.isRunning }
    }

    func start(onData: @escaping @Sendable (Int) -> Void) {
        state.withLock {
            $0.callback = onData
            $0.isRunning = true
        }
    }

    func emit(value: Int) {
        let cb = state.withLock { $0.callback }
        cb?(value)
    }

    func stop() {
        state.withLock {
            $0.isRunning = false
            $0.callback = nil
        }
    }
}

func makeEventStream(emitter: LegacySensorEmitter) -> AsyncStream<Int> {
    // TODO: Return AsyncStream(bufferingPolicy: .bufferingNewest(5)) { continuation in ... }
    // 1. Call emitter.start { value in continuation.yield(value) }
    // 2. Assign continuation.onTermination = { @Sendable _ in emitter.stop() }
    fatalError("TODO: Implement makeEventStream")
}

func runTests() async {
    print("🧪 Running AsyncStream Bridging Verification Tests...")
    let emitter = LegacySensorEmitter()

    let consumer = Task { () -> [Int] in
        var collected: [Int] = []
        for await val in makeEventStream(emitter: emitter) {
            collected.append(val)
            if collected.count == 2 { break }
        }
        return collected
    }

    while !emitter.isRunning {
        await Task.yield()
    }
    emitter.emit(value: 101)
    emitter.emit(value: 102)

    let collected = await consumer.value
    try? await Task.sleep(nanoseconds: 5_000_000)

    assert(collected == [101, 102], "Test 1 Failed: Expected [101, 102], got \\(collected)")
    assert(emitter.isRunning == false, "Test 2 Failed: Emitter must stop on stream termination")
    print("  ✅ Challenge Passed: Strict Swift 6 AsyncStream bridging & termination cleanup verified!")
}
await runTests()""",
        "hints": [
            "Initialize `AsyncStream<Int>(bufferingPolicy: .bufferingNewest(5)) { continuation in ... }`.",
            "Inside the builder closure, call `emitter.start { value in continuation.yield(value) }`.",
            "Set `continuation.onTermination = { @Sendable _ in emitter.stop() }` so breaking out of the `for await` loop deterministically halts the sensor."
        ],
        "solution_code": """import Foundation
import Synchronization

final class LegacySensorEmitter: Sendable {
    private struct State {
        var callback: (@Sendable (Int) -> Void)?
        var isRunning: Bool = false
    }
    private let state = Mutex(State())

    var isRunning: Bool {
        state.withLock { $0.isRunning }
    }

    func start(onData: @escaping @Sendable (Int) -> Void) {
        state.withLock {
            $0.callback = onData
            $0.isRunning = true
        }
    }

    func emit(value: Int) {
        let cb = state.withLock { $0.callback }
        cb?(value)
    }

    func stop() {
        state.withLock {
            $0.isRunning = false
            $0.callback = nil
        }
    }
}

func makeEventStream(emitter: LegacySensorEmitter) -> AsyncStream<Int> {
    AsyncStream(bufferingPolicy: .bufferingNewest(5)) { continuation in
        emitter.start { value in
            continuation.yield(value)
        }
        continuation.onTermination = { @Sendable _ in
            emitter.stop()
        }
    }
}

func runTests() async {
    print("🧪 Running AsyncStream Bridging Verification Tests...")
    let emitter = LegacySensorEmitter()
    let consumer = Task { () -> [Int] in
        var collected: [Int] = []
        for await val in makeEventStream(emitter: emitter) {
            collected.append(val)
            if collected.count == 2 { break }
        }
        return collected
    }
    while !emitter.isRunning {
        await Task.yield()
    }
    emitter.emit(value: 101)
    emitter.emit(value: 102)
    let collected = await consumer.value
    try? await Task.sleep(nanoseconds: 5_000_000)
    assert(collected == [101, 102])
    assert(emitter.isRunning == false)
    print("  ✅ All tests passed!")
}
await runTests()""",
        "solution_explanation": "Wrapping the legacy emitter's callback state in Synchronization.Mutex satisfies Sendable across @Sendable onTermination closures while .bufferingNewest(5) prevents unbounded dirty memory growth under bursty producers."
    },

    # 5. Upgrade 2-line Global Actors & MainActor lesson
    "global-actors-and-mainactor": {
        "title": "Custom @globalActor Isolation & @MainActor UI State Hopping",
        "instructions": "Declare a custom <code>@globalActor struct TelemetryStorageActor</code> isolated to a shared <code>ActorType</code>, annotate <code>TelemetryBuffer</code> with <code>@TelemetryStorageActor</code>, and implement <code>DashboardPresenter.refreshCount(from:)</code> on <code>@MainActor</code> so background ingestion and UI mutations stay strictly isolated.",
        "starter_code": """import Foundation

// TODO: 1. Annotate TelemetryStorageActor with @globalActor and provide `static let shared = StorageActor()`
struct TelemetryStorageActor {
    actor StorageActor {}
    static let shared = StorageActor()
}

// TODO: 2. Isolate TelemetryBuffer to @TelemetryStorageActor
final class TelemetryBuffer {
    private var events: [String] = []
    func append(_ event: String) { events.append(event) }
    func snapshotCount() -> Int { events.count }
}

@MainActor
final class DashboardPresenter {
    private(set) var badgeText: String = "0 events"

    // TODO: 3. Await buffer.snapshotCount() across global-actor domains and update badgeText = "<count> events"
    func refreshCount(from buffer: TelemetryBuffer) async {
        fatalError("TODO: Implement cross-global-actor refreshCount")
    }
}

func runTests() async {
    print("🧪 Running Global Actors & MainActor Verification Tests...")
    let buffer = await TelemetryBuffer()
    await withTaskGroup(of: Void.self) { group in
        for idx in 1...25 {
            group.addTask {
                await buffer.append("metric_\\(idx)")
            }
        }
    }

    let presenter = await DashboardPresenter()
    await presenter.refreshCount(from: buffer)
    let text = await presenter.badgeText
    assert(text == "25 events", "Test Failed: Expected '25 events', got '\\(text)'")
    print("  ✅ Challenge Passed: Custom @globalActor serialization & @MainActor UI hopping verified!")
}
await runTests()""",
        "hints": [
            "Add `@globalActor` directly above `struct TelemetryStorageActor` so it can be applied as an attribute across types and functions.",
            "Add `@TelemetryStorageActor` directly above `final class TelemetryBuffer` so Swift 6 proves its mutable `events` array is serialized across the 25 concurrent child tasks.",
            "Inside `@MainActor func refreshCount`, write `let count = await buffer.snapshotCount()` and `self.badgeText = \"\\(count) events\"`."
        ],
        "solution_code": """import Foundation

@globalActor
struct TelemetryStorageActor {
    actor StorageActor {}
    static let shared = StorageActor()
}

@TelemetryStorageActor
final class TelemetryBuffer {
    private var events: [String] = []
    func append(_ event: String) { events.append(event) }
    func snapshotCount() -> Int { events.count }
}

@MainActor
final class DashboardPresenter {
    private(set) var badgeText: String = "0 events"

    func refreshCount(from buffer: TelemetryBuffer) async {
        let count = await buffer.snapshotCount()
        self.badgeText = "\\(count) events"
    }
}

func runTests() async {
    print("🧪 Running Global Actors & MainActor Verification Tests...")
    let buffer = await TelemetryBuffer()
    await withTaskGroup(of: Void.self) { group in
        for idx in 1...25 {
            group.addTask {
                await buffer.append("metric_\\(idx)")
            }
        }
    }
    let presenter = await DashboardPresenter()
    await presenter.refreshCount(from: buffer)
    let text = await presenter.badgeText
    assert(text == "25 events")
    print("  ✅ All tests passed!")
}
await runTests()""",
        "solution_explanation": "Custom @globalActor domains let multiple storage classes share one serial executor without blocking @MainActor, while Swift 6 automatically enforces await hops at every cross-domain boundary."
    },

    # 6. Fix Lesson 2.6 Strict Concurrency & Sendable (was passing untouched!)
    "swift6-strict-concurrency-and-sendable": {
        "title": "Fixing Real Swift 6 Data-Race Errors Across Concurrent TaskGroups",
        "instructions": "This starter code <strong>fails to compile under Swift 6 (<code>-swift-version 6</code>)</strong> because <code>SecurityToken</code> has mutable properties and lacks <code>Sendable</code> conformance while being shared concurrently across 10 child tasks! Refactor <code>SecurityToken</code> into an immutable <code>Sendable</code> final class (or value type) and implement <code>validateConcurrently</code>.",
        "starter_code": """import Foundation

// TODO: Fix Swift 6 compiler error!
// 1. Make SecurityToken safe to share concurrently across TaskGroup child tasks
//    (final class with immutable `let` properties + `: Sendable`)
class SecurityToken {
    var rawToken: String
    var scopes: [String]

    init(rawToken: String, scopes: [String]) {
        self.rawToken = rawToken
        self.scopes = scopes
    }
}

func requireSendableConformant<T: Sendable>(_ value: T) -> T { value }

func validateConcurrently(token: SecurityToken, requiredScopes: [String]) async -> [Bool] {
    let verified = requireSendableConformant(token)
    // TODO: Use withTaskGroup(of: (Int, Bool).self) to check concurrently whether verified.scopes.contains(scope)
    // Return results ordered by the original requiredScopes index!
    return await withTaskGroup(of: (Int, Bool).self) { group in
        for (idx, scope) in requiredScopes.enumerated() {
            group.addTask {
                (idx, verified.scopes.contains(scope))
            }
        }
        fatalError("TODO: Collect (idx, matched) pairs and return Bool array in original index order")
    }
}

func runTests() async {
    print("🧪 Running Swift 6 Strict Concurrency Verification Tests...")
    let token = SecurityToken(rawToken: "jwt_prod_99", scopes: ["metrics:read", "incidents:write"])
    let checks = await validateConcurrently(
        token: token,
        requiredScopes: ["metrics:read", "billing:admin", "incidents:write"]
    )
    assert(checks == [true, false, true], "Test Failed: Expected [true, false, true], got \\(checks)")
    print("  ✅ Challenge Passed: Swift 6 compile-time Sendable proof & ordered concurrent fan-out verified!")
}
await runTests()""",
        "hints": [
            "Under `-swift-version 6`, sharing a non-final class with `var` properties across `group.addTask` fails compile-time Sendable checking.",
            "Change `class SecurityToken` to `final class SecurityToken: Sendable` and change both `var rawToken` and `var scopes` to `let`.",
            "Pre-allocate `var results = Array(repeating: false, count: requiredScopes.count)`, iterate `for await (idx, ok) in group { results[idx] = ok }`, and `return results`."
        ],
        "solution_code": """import Foundation

final class SecurityToken: Sendable {
    let rawToken: String
    let scopes: [String]

    init(rawToken: String, scopes: [String]) {
        self.rawToken = rawToken
        self.scopes = scopes
    }
}

func requireSendableConformant<T: Sendable>(_ value: T) -> T { value }

func validateConcurrently(token: SecurityToken, requiredScopes: [String]) async -> [Bool] {
    let verified = requireSendableConformant(token)
    return await withTaskGroup(of: (Int, Bool).self) { group in
        for (idx, scope) in requiredScopes.enumerated() {
            group.addTask {
                (idx, verified.scopes.contains(scope))
            }
        }
        var results = Array(repeating: false, count: requiredScopes.count)
        for await (idx, matched) in group {
            results[idx] = matched
        }
        return results
    }
}

func runTests() async {
    print("🧪 Running Swift 6 Strict Concurrency Verification Tests...")
    let token = SecurityToken(rawToken: "jwt_prod_99", scopes: ["metrics:read", "incidents:write"])
    let checks = await validateConcurrently(
        token: token,
        requiredScopes: ["metrics:read", "billing:admin", "incidents:write"]
    )
    assert(checks == [true, false, true])
    print("  ✅ All tests passed!")
}
await runTests()""",
        "solution_explanation": "Because child tasks execute concurrently on the cooperative pool, Swift 6 requires shared reference types to be `final`, store only immutable `let` Sendable properties, and explicitly conform to `Sendable`."
    },

    # 7. Fix Swift 6 #SendingRisksDataRace in Combine bridging lesson
    "combine-essentials-and-async": {
        "title": "Combine Publisher Pipelines & AsyncSequence (.values) Bridging",
        "instructions": "Implement generic <code>consumeUniquePositiveValues(from:limit:)</code> by filtering out non-positive integers and consecutive duplicates via Combine operators (<code>.filter</code> + <code>.removeDuplicates()</code>) and consuming the first <code>limit</code> values through <code>.values</code>!",
        "starter_code": """import Foundation
import Combine

func consumeUniquePositiveValues<P: Publisher>(
    from publisher: P,
    limit: Int
) async -> [Int] where P.Output == Int, P.Failure == Never {
    // TODO: 1. Guard limit > 0 else { return [] }
    // TODO: 2. Build pipeline: publisher.filter { $0 > 0 }.removeDuplicates()
    // TODO: 3. Iterate `for await val in pipeline.values`, collect `limit` items, then break and return them
    fatalError("TODO: Implement Combine -> AsyncSequence pipeline")
}

func runTests() async {
    print("🧪 Running Combine to Swift Concurrency Verification Tests...")
    let streamPublisher = [10, 10, -4, 25, 25, 0, 40, 99].publisher
    let results = await consumeUniquePositiveValues(from: streamPublisher, limit: 3)
    assert(results == [10, 25, 40], "Test 1 Failed: Expected [10, 25, 40], got \\(results)")

    let emptyResults = await consumeUniquePositiveValues(from: [-5, 0].publisher, limit: 2)
    assert(emptyResults.isEmpty, "Test 2 Failed: Expected empty array for non-positive inputs")
    print("  ✅ Challenge Passed: Combine operator pipeline + .values AsyncSequence verified under Swift 6!")
}
await runTests()""",
        "hints": [
            "Start with `guard limit > 0 else { return [] }` and chain `let pipeline = publisher.filter { $0 > 0 }.removeDuplicates()`.",
            "Consume `for await val in pipeline.values`, appending to `var collected: [Int] = []`.",
            "Check `if collected.count == limit { break }` so the underlying Combine subscription cancels automatically when leaving the loop."
        ],
        "solution_code": """import Foundation
import Combine

func consumeUniquePositiveValues<P: Publisher>(
    from publisher: P,
    limit: Int
) async -> [Int] where P.Output == Int, P.Failure == Never {
    guard limit > 0 else { return [] }
    let pipeline = publisher
        .filter { $0 > 0 }
        .removeDuplicates()

    var collected: [Int] = []
    for await value in pipeline.values {
        collected.append(value)
        if collected.count == limit {
            break
        }
    }
    return collected
}

func runTests() async {
    print("🧪 Running Combine to Swift Concurrency Verification Tests...")
    let streamPublisher = [10, 10, -4, 25, 25, 0, 40, 99].publisher
    let results = await consumeUniquePositiveValues(from: streamPublisher, limit: 3)
    assert(results == [10, 25, 40])
    let emptyResults = await consumeUniquePositiveValues(from: [-5, 0].publisher, limit: 2)
    assert(emptyResults.isEmpty)
    print("  ✅ All tests passed!")
}
await runTests()""",
        "solution_explanation": "Keeping Combine operator closures nonisolated avoids a classic Swift 6 runtime trap where AsyncPublisher.Iterator requests demand off MainActor and trips actor-isolation assertions on @MainActor-inferred filter closures."
    },

    # 8. Upgrade 1-line SwiftUI Render Tree lesson
    "swiftui-render-tree": {
        "title": "Structural vs. Explicit Identity Diffing in AttributeGraph",
        "instructions": "Implement <code>RenderTreeDiffer.reconcile</code>: preserve existing state ONLY when both <code>structuralPath</code> AND <code>explicitID</code> match the previous node; otherwise allocate a fresh <code>stateGeneration</code> (simulating how <code>if/else</code> branch flips or changing <code>.id(...)</code> destroy `@State`!).",
        "starter_code": """import Foundation

struct ViewNodeDescriptor: Equatable {
    let structuralPath: String   // e.g. "Root/ _ConditionalContent.first / CounterView"
    let explicitID: String?      // nil unless .id(...) was attached
}

struct MountedNode: Equatable {
    let descriptor: ViewNodeDescriptor
    let stateGeneration: Int
}

final class RenderTreeDiffer {
    private var nextGeneration = 1

    // TODO: Reconcile `nextDescriptors` against `previousNodes`:
    // - For each nextDesc, check if `previousNodes` contains a MountedNode with an EQUAL `descriptor`
    //   (both structuralPath and explicitID identical!).
    // - If found, reuse its `stateGeneration` (state preserved!).
    // - Otherwise allocate `nextGeneration` (and increment `nextGeneration += 1`), destroying old state.
    func reconcile(previousNodes: [MountedNode], nextDescriptors: [ViewNodeDescriptor]) -> [MountedNode] {
        fatalError("TODO: Implement AttributeGraph identity reconciliation")
    }
}

func runTests() {
    print("🧪 Running SwiftUI Render Tree Identity Verification Tests...")
    let differ = RenderTreeDiffer()

    // Frame 1: Initial mount on `if` branch
    let frame1 = differ.reconcile(
        previousNodes: [],
        nextDescriptors: [ViewNodeDescriptor(structuralPath: "Branch.true/PlayerView", explicitID: "vid_1")]
    )
    assert(frame1[0].stateGeneration == 1, "Test 1 Failed")

    // Frame 2: Re-render on same branch & same .id -> @State MUST survive (gen 1)
    let frame2 = differ.reconcile(
        previousNodes: frame1,
        nextDescriptors: [ViewNodeDescriptor(structuralPath: "Branch.true/PlayerView", explicitID: "vid_1")]
    )
    assert(frame2[0].stateGeneration == 1, "Test 2 Failed: Same identity must preserve @State")

    // Frame 3: Developer used if/else branch modifier anti-pattern -> structuralPath changed to Branch.false!
    let frame3 = differ.reconcile(
        previousNodes: frame2,
        nextDescriptors: [ViewNodeDescriptor(structuralPath: "Branch.false/PlayerView", explicitID: "vid_1")]
    )
    assert(frame3[0].stateGeneration == 2, "Test 3 Failed: Branch flip must destroy and recreate @State")

    // Frame 4: Developer mutated .id(UUID()) -> explicitID changed!
    let frame4 = differ.reconcile(
        previousNodes: frame3,
        nextDescriptors: [ViewNodeDescriptor(structuralPath: "Branch.false/PlayerView", explicitID: "vid_2")]
    )
    assert(frame4[0].stateGeneration == 3, "Test 4 Failed: Explicit .id change must reset @State")
    print("  ✅ Challenge Passed: Structural vs Explicit View Identity diffing verified!")
}
runTests()""",
        "hints": [
            "Map each `desc` in `nextDescriptors` to a `MountedNode`.",
            "Look up `previousNodes.first(where: { $0.descriptor == desc })` — since `ViewNodeDescriptor` conforms to `Equatable`, Swift compares both `structuralPath` and `explicitID`.",
            "If a match exists, keep `match.stateGeneration`; otherwise use `nextGeneration`, increment `nextGeneration += 1`, and return the new `MountedNode`."
        ],
        "solution_code": """import Foundation

struct ViewNodeDescriptor: Equatable {
    let structuralPath: String
    let explicitID: String?
}

struct MountedNode: Equatable {
    let descriptor: ViewNodeDescriptor
    let stateGeneration: Int
}

final class RenderTreeDiffer {
    private var nextGeneration = 1

    func reconcile(previousNodes: [MountedNode], nextDescriptors: [ViewNodeDescriptor]) -> [MountedNode] {
        nextDescriptors.map { desc in
            if let existing = previousNodes.first(where: { $0.descriptor == desc }) {
                return MountedNode(descriptor: desc, stateGeneration: existing.stateGeneration)
            } else {
                let gen = nextGeneration
                nextGeneration += 1
                return MountedNode(descriptor: desc, stateGeneration: gen)
            }
        }
    }
}

func runTests() {
    print("🧪 Running SwiftUI Render Tree Identity Verification Tests...")
    let differ = RenderTreeDiffer()
    let frame1 = differ.reconcile(previousNodes: [], nextDescriptors: [ViewNodeDescriptor(structuralPath: "Branch.true/PlayerView", explicitID: "vid_1")])
    assert(frame1[0].stateGeneration == 1)
    let frame2 = differ.reconcile(previousNodes: frame1, nextDescriptors: [ViewNodeDescriptor(structuralPath: "Branch.true/PlayerView", explicitID: "vid_1")])
    assert(frame2[0].stateGeneration == 1)
    let frame3 = differ.reconcile(previousNodes: frame2, nextDescriptors: [ViewNodeDescriptor(structuralPath: "Branch.false/PlayerView", explicitID: "vid_1")])
    assert(frame3[0].stateGeneration == 2)
    let frame4 = differ.reconcile(previousNodes: frame3, nextDescriptors: [ViewNodeDescriptor(structuralPath: "Branch.false/PlayerView", explicitID: "vid_2")])
    assert(frame4[0].stateGeneration == 3)
    print("  ✅ All tests passed!")
}
runTests()""",
        "solution_explanation": "Wrapping a view in an `if/else` alters its `_ConditionalContent` branch path, destroying `@State` and tearing down child allocations—whereas inert modifier arguments (`.opacity(isDimmed ? 0.4 : 1.0)`) preserve structural identity."
    },

    # 9. Upgrade 2-line fake Observation exercise to REAL Apple `import Observation`!
    "observation-framework": {
        "title": "Real Apple @Observable Dependency Tracking & @ObservationIgnored Optimization",
        "instructions": "Using Apple's real <code>Observation</code> framework, annotate <code>MetricsDashboardModel</code> with <code>@Observable</code>, mark <code>internalTelemetryBuffer</code> with <code>@ObservationIgnored</code> so background buffering triggers <strong>zero</strong> view invalidations, and wire <code>observeHeadlineCount</code> using <code>withObservationTracking</code>!",
        "starter_code": """import Foundation
import Observation
import Synchronization

// TODO: 1. Apply @Observable to MetricsDashboardModel
// TODO: 2. Mark `internalTelemetryBuffer` with @ObservationIgnored so appending raw samples does NOT invalidate UI!
final class MetricsDashboardModel {
    var activeIncidentCount: Int = 0
    var unrelatedBannerTitle: String = "Healthy"
    var internalTelemetryBuffer: [Double] = []
}

// TODO: 3. Use `withObservationTracking` to read `model.activeIncidentCount`, returning its current value,
// and invoke `onInvalidate()` inside the `onChange:` closure when that specific property mutates.
func observeActiveIncidents(
    model: MetricsDashboardModel,
    onInvalidate: @escaping @Sendable () -> Void
) -> Int {
    fatalError("TODO: Implement withObservationTracking read & onChange")
}

func runTests() {
    print("🧪 Running Real Apple Observation Framework Verification Tests...")
    let model = MetricsDashboardModel()
    let renderInvalidations = Mutex(0)

    let initial = observeActiveIncidents(model: model) {
        renderInvalidations.withLock { $0 += 1 }
    }
    assert(initial == 0, "Test 1 Failed")

    // Mutating @ObservationIgnored buffer + unread property MUST NOT invalidate view!
    model.internalTelemetryBuffer.append(98.6)
    model.unrelatedBannerTitle = "Degraded"
    assert(renderInvalidations.withLock { $0 } == 0, "Test 2 Failed: Unread or @ObservationIgnored property caused spurious invalidation!")

    // Mutating the exact read property MUST fire onChange once!
    model.activeIncidentCount = 3
    assert(renderInvalidations.withLock { $0 } == 1, "Test 3 Failed: Mutating tracked property did not fire invalidation!")
    print("  ✅ Challenge Passed: Real @Observable field-level tracking & @ObservationIgnored verified!")
}
runTests()""",
        "hints": [
            "Place `@Observable` above `final class MetricsDashboardModel` and `@ObservationIgnored` before `var internalTelemetryBuffer`.",
            "Call `withObservationTracking({ model.activeIncidentCount }, onChange: { onInvalidate() })`.",
            "Notice that `withObservationTracking` returns the value computed inside its first closure directly!"
        ],
        "solution_code": """import Foundation
import Observation
import Synchronization

@Observable
final class MetricsDashboardModel {
    var activeIncidentCount: Int = 0
    var unrelatedBannerTitle: String = "Healthy"
    @ObservationIgnored var internalTelemetryBuffer: [Double] = []
}

func observeActiveIncidents(
    model: MetricsDashboardModel,
    onInvalidate: @escaping @Sendable () -> Void
) -> Int {
    withObservationTracking {
        model.activeIncidentCount
    } onChange: {
        onInvalidate()
    }
}

func runTests() {
    print("🧪 Running Real Apple Observation Framework Verification Tests...")
    let model = MetricsDashboardModel()
    let renderInvalidations = Mutex(0)
    let initial = observeActiveIncidents(model: model) {
        renderInvalidations.withLock { $0 += 1 }
    }
    assert(initial == 0)
    model.internalTelemetryBuffer.append(98.6)
    model.unrelatedBannerTitle = "Degraded"
    assert(renderInvalidations.withLock { $0 } == 0)
    model.activeIncidentCount = 3
    assert(renderInvalidations.withLock { $0 } == 1)
    print("  ✅ All tests passed!")
}
runTests()""",
        "solution_explanation": "The @Observable macro rewrites stored properties to notify ObservationRegistrar per-keypath on access; unread properties (unrelatedBannerTitle) and @ObservationIgnored caches never trigger SwiftUI body re-evaluations."
    },

    # 10. Upgrade 1-line Design Systems lesson with REAL SwiftUI tokens & EnvironmentKey!
    "design-systems-and-viewmodifiers": {
        "title": "Real SwiftUI Semantic Design Tokens, Custom EnvironmentKey & Dynamic Type Scaling",
        "instructions": "Using real <code>SwiftUI</code>, register a custom <code>PulseTheme</code> in <code>EnvironmentValues</code> via <code>@Entry</code> (or <code>EnvironmentKey</code>) and implement <code>PulseTheme.resolvedPadding(for:isCompact:)</code> scaling spacing cleanly for Accessibility Dynamic Type sizes!",
        "starter_code": """import Foundation
import SwiftUI

struct PulseTheme: Sendable, Equatable {
    let basePadding: CGFloat
    let elevatedContrast: Bool

    // TODO: 1. Compute semantic padding:
    // - Start with `basePadding` (or `basePadding * 0.75` when `isCompact == true`)
    // - If `dynamicTypeSize.isAccessibilitySize` is true, multiply by `1.5`
    // - If `elevatedContrast` is true, add `2.0` extra breathing room
    func resolvedPadding(for dynamicTypeSize: DynamicTypeSize, isCompact: Bool) -> CGFloat {
        fatalError("TODO: Implement resolvedPadding")
    }
}

// TODO: 2. Define a SwiftUI EnvironmentKey (or @Entry) exposing `var pulseTheme: PulseTheme` on `EnvironmentValues`
// Default value: PulseTheme(basePadding: 16, elevatedContrast: false)
private struct PulseThemeKey: EnvironmentKey {
    static let defaultValue = PulseTheme(basePadding: 16, elevatedContrast: false)
}

extension EnvironmentValues {
    var pulseTheme: PulseTheme {
        get { self[PulseThemeKey.self] }
        set {
            // TODO: Store newValue into self[PulseThemeKey.self]
            fatalError("TODO: Implement EnvironmentValues setter")
        }
    }
}

func runTests() {
    print("🧪 Running Real SwiftUI Design System Verification Tests...")
    var env = EnvironmentValues()
    assert(env.pulseTheme.basePadding == 16, "Test 1 Failed: Default EnvironmentKey value mismatch")

    let highContrast = PulseTheme(basePadding: 20, elevatedContrast: true)
    env.pulseTheme = highContrast
    assert(env.pulseTheme == highContrast, "Test 2 Failed: EnvironmentValues setter failed")

    assert(highContrast.resolvedPadding(for: .large, isCompact: false) == 22.0, "Test 3 Failed: 20 + 2 contrast")
    assert(highContrast.resolvedPadding(for: .accessibility3, isCompact: true) == 24.5, "Test 4 Failed: (20 * 0.75 * 1.5) + 2 = 24.5")
    print("  ✅ Challenge Passed: Real SwiftUI EnvironmentValues design tokens & DynamicType scaling verified!")
}
runTests()""",
        "hints": [
            "In `resolvedPadding`, start with `var value = isCompact ? basePadding * 0.75 : basePadding`.",
            "Check `if dynamicTypeSize.isAccessibilitySize { value *= 1.5 }`, then `if elevatedContrast { value += 2.0 }`, and `return value`.",
            "In `EnvironmentValues.pulseTheme` setter, write `self[PulseThemeKey.self] = newValue`."
        ],
        "solution_code": """import Foundation
import SwiftUI

struct PulseTheme: Sendable, Equatable {
    let basePadding: CGFloat
    let elevatedContrast: Bool

    func resolvedPadding(for dynamicTypeSize: DynamicTypeSize, isCompact: Bool) -> CGFloat {
        var value = isCompact ? (basePadding * 0.75) : basePadding
        if dynamicTypeSize.isAccessibilitySize {
            value *= 1.5
        }
        if elevatedContrast {
            value += 2.0
        }
        return value
    }
}

private struct PulseThemeKey: EnvironmentKey {
    static let defaultValue = PulseTheme(basePadding: 16, elevatedContrast: false)
}

extension EnvironmentValues {
    var pulseTheme: PulseTheme {
        get { self[PulseThemeKey.self] }
        set { self[PulseThemeKey.self] = newValue }
    }
}

func runTests() {
    print("🧪 Running Real SwiftUI Design System Verification Tests...")
    var env = EnvironmentValues()
    assert(env.pulseTheme.basePadding == 16)
    let highContrast = PulseTheme(basePadding: 20, elevatedContrast: true)
    env.pulseTheme = highContrast
    assert(env.pulseTheme == highContrast)
    assert(highContrast.resolvedPadding(for: .large, isCompact: false) == 22.0)
    assert(highContrast.resolvedPadding(for: .accessibility3, isCompact: true) == 24.5)
    print("  ✅ All tests passed!")
}
runTests()""",
        "solution_explanation": "Propagating semantic design tokens through SwiftUI's EnvironmentValues tree ensures instant Dynamic Type accessibility scaling and high-contrast adaptation without global mutable singletons."
    },

    # 11. Upgrade 2-line Animations lesson to Spring Momentum & Detent Projection
    "animations-and-microinteractions": {
        "title": "Gesture Velocity Projection & Spring Sheet Detent Solver",
        "instructions": "Fluid iOS gestures project release momentum (UIScrollView deceleration math) before snapping a spring to the nearest detent! Implement <code>SpringDetentSolver.projectedEndOffset</code> and <code>nearestDetent</code>.",
        "starter_code": """import Foundation

enum SpringDetentSolver {
    // Apple WWDC Fluid Interfaces projection formula:
    // projectedOffset = currentOffset + (velocityPointsPerSec * decelerationFactor)
    // where decelerationFactor = 0.15 for snappy sheet/PiP flicks.
    static func projectedEndOffset(
        currentOffset: Double,
        velocityPointsPerSec: Double,
        decelerationFactor: Double = 0.15
    ) -> Double {
        // TODO: Compute projected resting offset from momentum
        fatalError("TODO: Implement projectedEndOffset")
    }

    // TODO: Project the end offset using projectedEndOffset, then return the detent in `detents`
    // with the minimum absolute distance `abs(detent - projected)`. Return currentOffset if detents is empty.
    static func targetDetent(
        currentOffset: Double,
        velocityPointsPerSec: Double,
        detents: [Double]
    ) -> Double {
        fatalError("TODO: Implement targetDetent")
    }
}

func runTests() {
    print("🧪 Running Fluid Spring Momentum Projection Verification Tests...")
    let detents = [120.0, 420.0, 760.0] // Collapsed, Half, Expanded sheet heights

    // Slow release near 160 -> stays at 120
    let snapCollapsed = SpringDetentSolver.targetDetent(currentOffset: 160, velocityPointsPerSec: 50, detents: detents)
    assert(snapCollapsed == 120.0, "Test 1 Failed: Expected 120.0, got \\(snapCollapsed)")

    // Fast upward flick from 180 at +1800 pt/s -> projects to 180 + 270 = 450 -> snaps to 420!
    let snapHalf = SpringDetentSolver.targetDetent(currentOffset: 180, velocityPointsPerSec: 1800, detents: detents)
    assert(snapHalf == 420.0, "Test 2 Failed: Fast flick must project to 420.0 detent, got \\(snapHalf)")

    // Aggressive upward swipe from 380 at +2500 pt/s -> projects to 755 -> snaps to 760!
    let snapFull = SpringDetentSolver.targetDetent(currentOffset: 380, velocityPointsPerSec: 2500, detents: detents)
    assert(snapFull == 760.0, "Test 3 Failed: Expected 760.0, got \\(snapFull)")
    print("  ✅ Challenge Passed: Momentum projection & spring target detent solver verified!")
}
runTests()""",
        "hints": [
            "In `projectedEndOffset`, return `currentOffset + (velocityPointsPerSec * decelerationFactor)`.",
            "In `targetDetent`, guard `!detents.isEmpty else { return currentOffset }` and compute `let projected = projectedEndOffset(currentOffset: currentOffset, velocityPointsPerSec: velocityPointsPerSec)`.",
            "Use `detents.min(by: { abs($0 - projected) < abs($1 - projected) })!` to pick the closest snap point."
        ],
        "solution_code": """import Foundation

enum SpringDetentSolver {
    static func projectedEndOffset(
        currentOffset: Double,
        velocityPointsPerSec: Double,
        decelerationFactor: Double = 0.15
    ) -> Double {
        currentOffset + (velocityPointsPerSec * decelerationFactor)
    }

    static func targetDetent(
        currentOffset: Double,
        velocityPointsPerSec: Double,
        detents: [Double]
    ) -> Double {
        guard !detents.isEmpty else { return currentOffset }
        let projected = projectedEndOffset(
            currentOffset: currentOffset,
            velocityPointsPerSec: velocityPointsPerSec
        )
        return detents.min(by: { abs($0 - projected) < abs($1 - projected) }) ?? currentOffset
    }
}

func runTests() {
    print("🧪 Running Fluid Spring Momentum Projection Verification Tests...")
    let detents = [120.0, 420.0, 760.0]
    assert(SpringDetentSolver.targetDetent(currentOffset: 160, velocityPointsPerSec: 50, detents: detents) == 120.0)
    assert(SpringDetentSolver.targetDetent(currentOffset: 180, velocityPointsPerSec: 1800, detents: detents) == 420.0)
    assert(SpringDetentSolver.targetDetent(currentOffset: 380, velocityPointsPerSec: 2500, detents: detents) == 760.0)
    print("  ✅ All tests passed!")
}
runTests()""",
        "solution_explanation": "Projecting release velocity before picking a spring target is the foundation of Apple's WWDC 'Designing Fluid Interfaces' guidelines, preventing unnatural reversals when flicking sheets or PiP windows."
    },

    # 12. Upgrade 1-line UIKit Interoperability Coordinator loop guard
    "uikit-interoperability": {
        "title": "Re-Entrancy-Safe UIViewRepresentable Coordinator Bridge",
        "instructions": "The #1 production bug in <code>UIViewRepresentable</code> is an infinite feedback loop: <code>updateUIView</code> sets <code>uiView.text</code> → fires delegate → mutates SwiftUI <code>@Binding</code> → triggers another <code>updateUIView</code>! Implement <code>SearchBarBridge.updateUIControl</code> and <code>Coordinator.controlTextDidChange</code> with equality &amp; re-entrancy guards.",
        "starter_code": """import Foundation

final class LegacyUISearchField {
    var onTextChanged: ((String) -> Void)?
    var text: String = "" {
        didSet {
            // Simulates UIKit firing programmatic change callbacks
            onTextChanged?(text)
        }
    }
}

final class SearchCoordinator {
    private var getBinding: () -> String
    private var setBinding: (String) -> Void
    var isProgrammaticUpdate = false
    private(set) var bindingWriteCount = 0

    init(get: @escaping () -> String, set: @escaping (String) -> Void) {
        self.getBinding = get
        self.setBinding = set
    }

    // TODO: 1. Ignore callback if `isProgrammaticUpdate` is true OR if `newText == getBinding()`
    // Otherwise increment `bindingWriteCount += 1` and call `setBinding(newText)`
    func controlTextDidChange(_ newText: String) {
        fatalError("TODO: Implement loop-safe delegate forwarding")
    }
}

enum SearchBarBridge {
    // TODO: 2. Only update `control.text = swiftUIText` when `control.text != swiftUIText`.
    // Wrap the assignment with `coordinator.isProgrammaticUpdate = true` and `defer { coordinator.isProgrammaticUpdate = false }`!
    static func updateUIControl(
        _ control: LegacyUISearchField,
        swiftUIText: String,
        coordinator: SearchCoordinator
    ) {
        fatalError("TODO: Implement re-entrancy-safe updateUIControl")
    }
}

func runTests() {
    print("🧪 Running UIKit Representable Coordinator Bridge Verification Tests...")
    var swiftUIState = "swift"
    let coordinator = SearchCoordinator(
        get: { swiftUIState },
        set: { swiftUIState = $0 }
    )
    let control = LegacyUISearchField()
    control.onTextChanged = { [weak coordinator] text in
        coordinator?.controlTextDidChange(text)
    }

    // 1. SwiftUI pushes initial state -> must NOT trigger redundant binding write back!
    SearchBarBridge.updateUIControl(control, swiftUIText: swiftUIState, coordinator: coordinator)
    assert(control.text == "swift", "Test 1 Failed")
    assert(coordinator.bindingWriteCount == 0, "Test 2 Failed: Programmatic updateUIView leaked back into @Binding!")

    // 2. Redundant SwiftUI re-render with identical text -> no-op
    SearchBarBridge.updateUIControl(control, swiftUIText: "swift", coordinator: coordinator)
    assert(coordinator.bindingWriteCount == 0, "Test 3 Failed")

    // 3. User types inside UIKit control -> MUST propagate to SwiftUI @Binding once!
    control.text = "swift 6.4"
    assert(swiftUIState == "swift 6.4" && coordinator.bindingWriteCount == 1, "Test 4 Failed")
    print("  ✅ Challenge Passed: Feedback-loop-free UIKit Coordinator bridge verified!")
}
runTests()""",
        "hints": [
            "In `controlTextDidChange`, write `guard !isProgrammaticUpdate, newText != getBinding() else { return }` before incrementing `bindingWriteCount` and calling `setBinding(newText)`.",
            "In `updateUIControl`, first check `guard control.text != swiftUIText else { return }` to avoid resetting IME cursor state.",
            "Set `coordinator.isProgrammaticUpdate = true`, declare `defer { coordinator.isProgrammaticUpdate = false }`, and assign `control.text = swiftUIText`."
        ],
        "solution_code": """import Foundation

final class LegacyUISearchField {
    var onTextChanged: ((String) -> Void)?
    var text: String = "" {
        didSet { onTextChanged?(text) }
    }
}

final class SearchCoordinator {
    private var getBinding: () -> String
    private var setBinding: (String) -> Void
    var isProgrammaticUpdate = false
    private(set) var bindingWriteCount = 0

    init(get: @escaping () -> String, set: @escaping (String) -> Void) {
        self.getBinding = get
        self.setBinding = set
    }

    func controlTextDidChange(_ newText: String) {
        guard !isProgrammaticUpdate, newText != getBinding() else { return }
        bindingWriteCount += 1
        setBinding(newText)
    }
}

enum SearchBarBridge {
    static func updateUIControl(
        _ control: LegacyUISearchField,
        swiftUIText: String,
        coordinator: SearchCoordinator
    ) {
        guard control.text != swiftUIText else { return }
        coordinator.isProgrammaticUpdate = true
        defer { coordinator.isProgrammaticUpdate = false }
        control.text = swiftUIText
    }
}

func runTests() {
    print("🧪 Running UIKit Representable Coordinator Bridge Verification Tests...")
    var swiftUIState = "swift"
    let coordinator = SearchCoordinator(get: { swiftUIState }, set: { swiftUIState = $0 })
    let control = LegacyUISearchField()
    control.onTextChanged = { [weak coordinator] text in coordinator?.controlTextDidChange(text) }

    SearchBarBridge.updateUIControl(control, swiftUIText: swiftUIState, coordinator: coordinator)
    assert(control.text == "swift" && coordinator.bindingWriteCount == 0)
    SearchBarBridge.updateUIControl(control, swiftUIText: "swift", coordinator: coordinator)
    assert(coordinator.bindingWriteCount == 0)
    control.text = "swift 6.4"
    assert(swiftUIState == "swift 6.4" && coordinator.bindingWriteCount == 1)
    print("  ✅ All tests passed!")
}
runTests()""",
        "solution_explanation": "Guarding both value equality (preventing Japanese/Chinese multistage IME composition resets) and programmatic re-entrancy flags eliminates 'Modifying state during view update' warnings in UIViewRepresentable."
    },

    # 13. Upgrade 2-line SwiftData Fundamentals exercise to Transactional Dirty-Tracking + Sectioned Query!
    "swiftdata-fundamentals": {
        "title": "Transactional ModelContext Unit-of-Work, Rollback & Sectioned Query Engine",
        "instructions": "Model how <code>ModelContext</code> stages inserts/deletes in a scratchpad before flushing to SQLite—and how iOS 27's <code>@Query(sectionBy:)</code> groups records! Implement <code>save()</code>, <code>rollback()</code>, and <code>fetchSectioned(by:)</code>.",
        "starter_code": """import Foundation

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

    let sections = ctx.fetchSectioned(by: \\.severity)
    assert(sections["critical"]?.map(\\.id) == ["r1", "r2"], "Test 5 Failed: Expected sorted ['r1', 'r2']")
    assert(sections["info"]?.map(\\.id) == ["r3"], "Test 6 Failed")
    print("  ✅ Challenge Passed: Transactional ModelContext rollback & sectioned @Query verified!")
}
runTests()""",
        "hints": [
            "In `save()`, assign `committedStore = stagedStore` and `hasChanges = false`.",
            "In `rollback()`, assign `stagedStore = committedStore` and `hasChanges = false`.",
            "In `fetchSectioned`, sort `stagedStore.values.sorted { $0.id < $1.id }` first, then group with `Dictionary(grouping: sorted, by: { $0[keyPath: keyPath] })`."
        ],
        "solution_code": """import Foundation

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

    func save() {
        committedStore = stagedStore
        hasChanges = false
    }

    func rollback() {
        stagedStore = committedStore
        hasChanges = false
    }

    func fetchSectioned<SectionKey: Hashable>(
        by keyPath: KeyPath<DeviceReading, SectionKey>
    ) -> [SectionKey: [DeviceReading]] {
        let sorted = stagedStore.values.sorted { $0.id < $1.id }
        return Dictionary(grouping: sorted, by: { $0[keyPath: keyPath] })
    }
}

func runTests() {
    print("🧪 Running SwiftData Scratchpad & Sectioned Query Verification Tests...")
    let ctx = ScratchpadModelContext()
    ctx.insertOrUpdate(DeviceReading(id: "r2", severity: "critical", value: 99.1))
    ctx.insertOrUpdate(DeviceReading(id: "r1", severity: "critical", value: 95.4))
    ctx.insertOrUpdate(DeviceReading(id: "r3", severity: "info", value: 20.0))
    assert(ctx.hasChanges == true)
    ctx.save()
    assert(ctx.hasChanges == false)
    ctx.delete(id: "r1")
    ctx.rollback()
    assert(ctx.hasChanges == false)
    let sections = ctx.fetchSectioned(by: \\.severity)
    assert(sections["critical"]?.map(\\.id) == ["r1", "r2"])
    assert(sections["info"]?.map(\\.id) == ["r3"])
    print("  ✅ All tests passed!")
}
runTests()""",
        "solution_explanation": "Understanding ModelContext as a Unit-of-Work scratchpad prevents partial UI mutations from persisting prematurely on error, while keypath sectioning mirrors iOS 27's native @Query(sectionBy:)."
    },

    # 14. Upgrade 1-line Core Data dictionary exercise to REAL Apple `import CoreData`!
    "core-data-enterprise-essentials": {
        "title": "Real Apple Core Data Private-Queue Ingestion & Predicate Fetch",
        "instructions": "Using real Apple <code>CoreData</code>, implement <code>ingestBatch</code> inside <code>writerContext.perform</code> and <code>fetchHighSeverityIDs</code> inside <code>readerContext.perform</code>—never touching <code>NSManagedObject</code> instances outside their owning queue!",
        "starter_code": """import Foundation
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
        .appendingPathComponent("pulse_cd_\\(UUID().uuidString).sqlite")
    defer {
        for suffix in ["", "-wal", "-shm"] {
            try? FileManager.default.removeItem(atPath: dbURL.path + suffix)
        }
    }

    let psc = try makeSQLiteCoordinator(at: dbURL)
    try await ingestBatch([("inc_low", 20), ("inc_crit", 95), ("inc_high", 75)], into: psc)

    let critical = try await fetchHighSeverityIDs(minScore: 70, from: psc)
    assert(critical == ["inc_crit", "inc_high"], "Test Failed: Expected ['inc_crit', 'inc_high'], got \\(critical)")
    print("  ✅ Challenge Passed: Real Core Data SQLite store & private-queue perform isolation verified!")
}
try await runTests()""",
        "hints": [
            "Initialize `let ctx = NSManagedObjectContext(concurrencyType: .privateQueueConcurrencyType)` and set `ctx.persistentStoreCoordinator = psc`.",
            "Inside `try await ctx.perform { ... }`, call `NSEntityDescription.insertNewObject(forEntityName: \"IncidentEntity\", into: ctx)`, `setValue(_:forKey:)`, and `try ctx.save()`.",
            "In `fetchHighSeverityIDs`, configure `NSFetchRequest<NSManagedObject>(entityName: \"IncidentEntity\")` with `NSPredicate(format: \"severityScore >= %lld\", minScore)` and `NSSortDescriptor(key: \"severityScore\", ascending: false)`, extracting `[String]` BEFORE leaving `reader.perform`!"
        ],
        "solution_code": """import Foundation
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

func ingestBatch(_ items: [(id: String, score: Int64)], into psc: NSPersistentStoreCoordinator) async throws {
    let writer = NSManagedObjectContext(concurrencyType: .privateQueueConcurrencyType)
    writer.persistentStoreCoordinator = psc
    try await writer.perform {
        for item in items {
            let obj = NSEntityDescription.insertNewObject(forEntityName: "IncidentEntity", into: writer)
            obj.setValue(item.id, forKey: "incidentID")
            obj.setValue(item.score, forKey: "severityScore")
        }
        try writer.save()
    }
}

func fetchHighSeverityIDs(minScore: Int64, from psc: NSPersistentStoreCoordinator) async throws -> [String] {
    let reader = NSManagedObjectContext(concurrencyType: .privateQueueConcurrencyType)
    reader.persistentStoreCoordinator = psc
    return try await reader.perform {
        let req = NSFetchRequest<NSManagedObject>(entityName: "IncidentEntity")
        req.predicate = NSPredicate(format: "severityScore >= %lld", minScore)
        req.sortDescriptors = [NSSortDescriptor(key: "severityScore", ascending: false)]
        let rows = try reader.fetch(req)
        return rows.compactMap { $0.value(forKey: "incidentID") as? String }
    }
}

func runTests() async throws {
    print("🧪 Running Real Apple Core Data Concurrency Verification Tests...")
    let dbURL = FileManager.default.temporaryDirectory
        .appendingPathComponent("pulse_cd_\\(UUID().uuidString).sqlite")
    defer {
        for suffix in ["", "-wal", "-shm"] {
            try? FileManager.default.removeItem(atPath: dbURL.path + suffix)
        }
    }
    let psc = try makeSQLiteCoordinator(at: dbURL)
    try await ingestBatch([("inc_low", 20), ("inc_crit", 95), ("inc_high", 75)], into: psc)
    let critical = try await fetchHighSeverityIDs(minScore: 70, from: psc)
    assert(critical == ["inc_crit", "inc_high"])
    print("  ✅ All tests passed!")
}
try await runTests()""",
        "solution_explanation": "NSManagedObject is never Sendable; projecting rows into immutable value types ([String] or NSManagedObjectID) inside `context.perform` satisfies Swift 6 strict concurrency and Core Data's queue confinement rule."
    },

    # 15. Upgrade Offline-First Sync lesson to Vector Clocks!
    "offline-first-sync-architecture": {
        "title": "Causal Vector Clocks & Conflict Detection Engine",
        "instructions": "Wall-clock timestamps skew across mobile devices in airplane mode! Implement <code>VectorClock.compare(to:)</code> to classify two distributed document versions as <code>.equal</code>, <code>.happenedBefore</code>, <code>.happenedAfter</code>, or <code>.concurrentConflict</code>, plus element-wise max <code>merged(with:)</code>.",
        "starter_code": """import Foundation

enum CausalOrdering: Equatable, Sendable {
    case equal
    case happenedBefore
    case happenedAfter
    case concurrentConflict
}

struct VectorClock: Equatable, Sendable {
    var versions: [String: Int] // deviceID -> logical counter

    mutating func tick(deviceID: String) {
        versions[deviceID, default: 0] += 1
    }

    // TODO: 1. Compare `self` against `other` across the union of all deviceID keys (missing key == 0):
    // - .equal if every counter is identical
    // - .happenedBefore if self[k] <= other[k] for all k AND strictly < for at least one k
    // - .happenedAfter if self[k] >= other[k] for all k AND strictly > for at least one k
    // - .concurrentConflict if self has at least one counter > other AND at least one counter < other!
    func compare(to other: VectorClock) -> CausalOrdering {
        fatalError("TODO: Implement VectorClock causal ordering")
    }

    // TODO: 2. Return a merged VectorClock taking `max(self[k], other[k])` for every key in the union
    func merged(with other: VectorClock) -> VectorClock {
        fatalError("TODO: Implement VectorClock element-wise max merge")
    }
}

func runTests() {
    print("🧪 Running Causal Vector Clock Sync Verification Tests...")
    var iphone = VectorClock(versions: ["iphone": 1, "ipad": 1])
    var ipad = iphone

    iphone.tick(deviceID: "iphone") // [iphone: 2, ipad: 1]
    assert(ipad.compare(to: iphone) == .happenedBefore, "Test 1 Failed")
    assert(iphone.compare(to: ipad) == .happenedAfter, "Test 2 Failed")

    // iPad edits offline before receiving iPhone's edit -> true split-brain conflict!
    ipad.tick(deviceID: "ipad")     // [iphone: 1, ipad: 2]
    assert(iphone.compare(to: ipad) == .concurrentConflict, "Test 3 Failed: Offline edits on both devices must flag conflict!")

    let resolved = iphone.merged(with: ipad)
    assert(resolved.versions == ["iphone": 2, "ipad": 2], "Test 4 Failed: Merged clock must dominate both branches")
    print("  ✅ Challenge Passed: Causal Vector Clock split-brain detection & merge verified!")
}
runTests()""",
        "hints": [
            "Form `let allKeys = Set(versions.keys).union(other.versions.keys)` and track `var hasLess = false` and `var hasGreater = false`.",
            "For each `key` in `allKeys`, read `let a = versions[key, default: 0]` and `let b = other.versions[key, default: 0]`; update `hasLess` if `a < b` and `hasGreater` if `a > b`.",
            "If `hasLess && hasGreater` -> `.concurrentConflict`; else if `hasLess` -> `.happenedBefore`; else if `hasGreater` -> `.happenedAfter`; else `.equal`."
        ],
        "solution_code": """import Foundation

enum CausalOrdering: Equatable, Sendable {
    case equal
    case happenedBefore
    case happenedAfter
    case concurrentConflict
}

struct VectorClock: Equatable, Sendable {
    var versions: [String: Int]

    mutating func tick(deviceID: String) {
        versions[deviceID, default: 0] += 1
    }

    func compare(to other: VectorClock) -> CausalOrdering {
        let allKeys = Set(versions.keys).union(other.versions.keys)
        var hasLess = false
        var hasGreater = false

        for key in allKeys {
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

    func merged(with other: VectorClock) -> VectorClock {
        let allKeys = Set(versions.keys).union(other.versions.keys)
        var out: [String: Int] = [:]
        for key in allKeys {
            out[key] = max(versions[key, default: 0], other.versions[key, default: 0])
        }
        return VectorClock(versions: out)
    }
}

func runTests() {
    print("🧪 Running Causal Vector Clock Sync Verification Tests...")
    var iphone = VectorClock(versions: ["iphone": 1, "ipad": 1])
    var ipad = iphone
    iphone.tick(deviceID: "iphone")
    assert(ipad.compare(to: iphone) == .happenedBefore)
    assert(iphone.compare(to: ipad) == .happenedAfter)
    ipad.tick(deviceID: "ipad")
    assert(iphone.compare(to: ipad) == .concurrentConflict)
    assert(iphone.merged(with: ipad).versions == ["iphone": 2, "ipad": 2])
    print("  ✅ All tests passed!")
}
runTests()""",
        "solution_explanation": "Vector clocks distinguish sequential causal updates from genuine concurrent offline edits without trusting skewed device wall clocks."
    },

    # 16. Upgrade Direct SQLite lesson to REAL `import SQLite3`!
    "filesystem-data-protection-and-sqlite": {
        "title": "Real SQLite3 C-API Prepared Statements & WAL High-Throughput Querying",
        "instructions": "Using Apple's real <code>SQLite3</code> module, implement <code>TelemetrySQLiteStore.insertEvent</code> and <code>querySlowEventIDs(minLatencyMs:)</code> using parameterized <code>sqlite3_prepare_v2</code> + <code>sqlite3_bind_*</code> statements (preventing SQL injection and amortizing query compilation)!",
        "starter_code": """import Foundation
import SQLite3

final class TelemetrySQLiteStore {
    private var db: OpaquePointer?

    init() throws {
        guard sqlite3_open(":memory:", &db) == SQLITE_OK else {
            throw NSError(domain: "SQLite", code: 1)
        }
        let schema = \"\"\"
        PRAGMA journal_mode=WAL;
        CREATE TABLE telemetry (
            event_id TEXT PRIMARY KEY NOT NULL,
            latency_ms INTEGER NOT NULL
        );
        \"\"\"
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
        "Test Failed: Expected parameterized results, got \\(slow)"
    )
    print("  ✅ Challenge Passed: Real SQLite3 parameterized bindings & SQL injection immunity verified!")
}
try runTests()""",
        "hints": [
            "Declare `var stmt: OpaquePointer?`, check `sqlite3_prepare_v2(db, sql, -1, &stmt, nil) == SQLITE_OK`, and immediately write `defer { sqlite3_finalize(stmt) }` so statements never leak!",
            "Create `let transient = unsafeBitCast(-1, to: sqlite3_destructor_type.self)` locally; note `sqlite3_bind_*` indices are **1-based** (1 and 2), whereas `sqlite3_column_text(stmt, 0)` is **0-based**!",
            "Loop `while sqlite3_step(stmt) == SQLITE_ROW`, read `if let cStr = sqlite3_column_text(stmt, 0) { results.append(String(cString: cStr)) }`."
        ],
        "solution_code": """import Foundation
import SQLite3

final class TelemetrySQLiteStore {
    private var db: OpaquePointer?

    init() throws {
        guard sqlite3_open(":memory:", &db) == SQLITE_OK else {
            throw NSError(domain: "SQLite", code: 1)
        }
        let schema = \"\"\"
        PRAGMA journal_mode=WAL;
        CREATE TABLE telemetry (
            event_id TEXT PRIMARY KEY NOT NULL,
            latency_ms INTEGER NOT NULL
        );
        \"\"\"
        guard sqlite3_exec(db, schema, nil, nil, nil) == SQLITE_OK else {
            throw NSError(domain: "SQLite", code: 2)
        }
    }

    deinit {
        sqlite3_close(db)
    }

    func insertEvent(eventID: String, latencyMs: Int64) throws {
        let sql = "INSERT INTO telemetry (event_id, latency_ms) VALUES (?, ?);"
        var stmt: OpaquePointer?
        guard sqlite3_prepare_v2(db, sql, -1, &stmt, nil) == SQLITE_OK else {
            throw NSError(domain: "SQLite", code: 3)
        }
        defer { sqlite3_finalize(stmt) }

        let transient = unsafeBitCast(-1, to: sqlite3_destructor_type.self)
        sqlite3_bind_text(stmt, 1, eventID, -1, transient)
        sqlite3_bind_int64(stmt, 2, latencyMs)
        guard sqlite3_step(stmt) == SQLITE_DONE else {
            throw NSError(domain: "SQLite", code: 4)
        }
    }

    func querySlowEventIDs(minLatencyMs: Int64) throws -> [String] {
        let sql = "SELECT event_id FROM telemetry WHERE latency_ms >= ? ORDER BY latency_ms DESC;"
        var stmt: OpaquePointer?
        guard sqlite3_prepare_v2(db, sql, -1, &stmt, nil) == SQLITE_OK else {
            throw NSError(domain: "SQLite", code: 5)
        }
        defer { sqlite3_finalize(stmt) }

        sqlite3_bind_int64(stmt, 1, minLatencyMs)
        var results: [String] = []
        while sqlite3_step(stmt) == SQLITE_ROW {
            if let cStr = sqlite3_column_text(stmt, 0) {
                results.append(String(cString: cStr))
            }
        }
        return results
    }
}

func runTests() throws {
    print("🧪 Running Real SQLite3 Prepared Statement Verification Tests...")
    let store = try TelemetrySQLiteStore()
    try store.insertEvent(eventID: "req_fast", latencyMs: 42)
    try store.insertEvent(eventID: "req_p99", latencyMs: 820)
    try store.insertEvent(eventID: "req_mid'; DROP TABLE telemetry;--", latencyMs: 310)
    let slow = try store.querySlowEventIDs(minLatencyMs: 250)
    assert(slow == ["req_p99", "req_mid'; DROP TABLE telemetry;--"])
    print("  ✅ All tests passed!")
}
try runTests()""",
        "solution_explanation": "Direct SQLite3 / GRDB access gives full control over WAL reader/writer concurrency, zero-copy cursor iteration, and SQLITE_TRANSIENT parameter binding while `defer { sqlite3_finalize(stmt) }` guarantees zero C-heap leaks."
    },

    # 17. Upgrade 2-line Dependency Injection lesson to Thread-Safe Lifetime Container!
    "scalable-dependency-injection": {
        "title": "Thread-Safe Scoped Dependency Container (.singleton vs .transient)",
        "instructions": "Implement a Swift 6 <code>Sendable</code> dependency container backed by <code>Synchronization.Mutex</code> supporting <code>.singleton</code> (cached once) and <code>.transient</code> (new instance per resolve) lifetimes plus test-double overrides!",
        "starter_code": """import Foundation
import Synchronization

enum ScopeLifetime: Sendable {
    case singleton
    case transient
}

final class ServiceContainer: Sendable {
    private struct Registration {
        let lifetime: ScopeLifetime
        let factory: @Sendable () -> Any
    }
    private struct State {
        var registrations: [ObjectIdentifier: Registration] = [:]
        var singletons: [ObjectIdentifier: Any] = [:]
    }
    private let state = Mutex(State())

    func register<T>(_ type: T.Type, lifetime: ScopeLifetime = .singleton, factory: @escaping @Sendable () -> T) {
        let key = ObjectIdentifier(type)
        state.withLock {
            $0.registrations[key] = Registration(lifetime: lifetime, factory: factory)
            $0.singletons.removeValue(forKey: key) // Clear stale singleton on test override!
        }
    }

    // TODO: Resolve T.Type:
    // - If lifetime == .singleton and a cached instance exists in `singletons[key]`, return it as? T
    // - Otherwise invoke `registration.factory()`; if lifetime == .singleton, cache it in `singletons[key]` before returning!
    func resolve<T>(_ type: T.Type) -> T? {
        fatalError("TODO: Implement thread-safe singleton vs transient resolution")
    }
}

protocol AnalyticsClient: AnyObject, Sendable { var instanceID: UUID { get } }
final class LiveAnalytics: AnalyticsClient { let instanceID = UUID() }
final class MockAnalytics: AnalyticsClient { let instanceID = UUID() }

func runTests() {
    print("🧪 Running Thread-Safe Scoped DI Container Verification Tests...")
    let container = ServiceContainer()
    container.register((any AnalyticsClient).self, lifetime: .singleton) { LiveAnalytics() }

    let a1 = container.resolve((any AnalyticsClient).self)!
    let a2 = container.resolve((any AnalyticsClient).self)!
    assert(a1.instanceID == a2.instanceID, "Test 1 Failed: Singleton must reuse cached instance")

    // Override with transient mock in unit test
    container.register((any AnalyticsClient).self, lifetime: .transient) { MockAnalytics() }
    let m1 = container.resolve((any AnalyticsClient).self)!
    let m2 = container.resolve((any AnalyticsClient).self)!
    assert(m1 is MockAnalytics, "Test 2 Failed: Override did not evict previous singleton")
    assert(m1.instanceID != m2.instanceID, "Test 3 Failed: Transient scope must create fresh instance per resolve")
    print("  ✅ Challenge Passed: Thread-safe singleton/transient DI container verified!")
}
runTests()""",
        "hints": [
            "Compute `let key = ObjectIdentifier(type)` and enter `state.withLock { state -> T? in ... }`.",
            "Look up `guard let reg = state.registrations[key] else { return nil }`; if `reg.lifetime == .singleton`, check `if let cached = state.singletons[key] as? T { return cached }`.",
            "Create `guard let created = reg.factory() as? T else { return nil }`; if `reg.lifetime == .singleton`, store `state.singletons[key] = created`; then `return created`."
        ],
        "solution_code": """import Foundation
import Synchronization

enum ScopeLifetime: Sendable {
    case singleton
    case transient
}

final class ServiceContainer: Sendable {
    private struct Registration {
        let lifetime: ScopeLifetime
        let factory: @Sendable () -> Any
    }
    private struct State {
        var registrations: [ObjectIdentifier: Registration] = [:]
        var singletons: [ObjectIdentifier: Any] = [:]
    }
    private let state = Mutex(State())

    func register<T>(_ type: T.Type, lifetime: ScopeLifetime = .singleton, factory: @escaping @Sendable () -> T) {
        let key = ObjectIdentifier(type)
        state.withLock {
            $0.registrations[key] = Registration(lifetime: lifetime, factory: factory)
            $0.singletons.removeValue(forKey: key)
        }
    }

    func resolve<T>(_ type: T.Type) -> T? {
        let key = ObjectIdentifier(type)
        return state.withLock { state in
            guard let reg = state.registrations[key] else { return nil }
            if reg.lifetime == .singleton, let cached = state.singletons[key] as? T {
                return cached
            }
            guard let instance = reg.factory() as? T else { return nil }
            if reg.lifetime == .singleton {
                state.singletons[key] = instance
            }
            return instance
        }
    }
}

protocol AnalyticsClient: AnyObject, Sendable { var instanceID: UUID { get } }
final class LiveAnalytics: AnalyticsClient { let instanceID = UUID() }
final class MockAnalytics: AnalyticsClient { let instanceID = UUID() }

func runTests() {
    print("🧪 Running Thread-Safe Scoped DI Container Verification Tests...")
    let container = ServiceContainer()
    container.register((any AnalyticsClient).self, lifetime: .singleton) { LiveAnalytics() }
    let a1 = container.resolve((any AnalyticsClient).self)!
    let a2 = container.resolve((any AnalyticsClient).self)!
    assert(a1.instanceID == a2.instanceID)
    container.register((any AnalyticsClient).self, lifetime: .transient) { MockAnalytics() }
    let m1 = container.resolve((any AnalyticsClient).self)!
    let m2 = container.resolve((any AnalyticsClient).self)!
    assert(m1 is MockAnalytics && m1.instanceID != m2.instanceID)
    print("  ✅ All tests passed!")
}
runTests()""",
        "solution_explanation": "Keying factory registrations by ObjectIdentifier inside Synchronization.Mutex delivers lock-safe O(1) resolution and deterministic test-double overrides without reflection or global mutable state."
    },

    # 18. Fix spoiled starter in SPM Modularization + add Layer Architecture Rule Auditor!
    "multi-package-spm-modularization": {
        "title": "SPM Dependency Cycle Detector & Architectural Layer Guard",
        "instructions": "Enforce clean multi-package SPM boundaries! Implement <code>hasCycle()</code> using three-state DFS (unvisited / visiting / visited) AND <code>layerViolations()</code> forbidding lower-tier modules (e.g., <code>Core</code>) from importing higher-tier modules (<code>Feature</code> or <code>App</code>) or horizontal <code>Feature → Feature</code> coupling!",
        "starter_code": """import Foundation

enum ModuleLayer: Int, Comparable, Sendable {
    case core = 0
    case domain = 1
    case feature = 2
    case app = 3

    static func < (lhs: ModuleLayer, rhs: ModuleLayer) -> Bool { lhs.rawValue < rhs.rawValue }
}

final class SPMGraphAuditor {
    private var layers: [String: ModuleLayer] = [:]
    private var edges: [String: [String]] = [:]

    func addModule(_ name: String, layer: ModuleLayer, imports: [String] = []) {
        layers[name] = layer
        edges[name] = imports
    }

    // TODO: 1. Detect if ANY directed cycle exists across `edges` using DFS recursion-stack tracking
    func hasCycle() -> Bool {
        fatalError("TODO: Implement hasCycle")
    }

    // TODO: 2. Return sorted strings `"<from>-><to>"` for every illegal import where:
    // - `fromLayer < toLayer` (e.g., Core importing Feature), OR
    // - `fromLayer == .feature && toLayer == .feature` (horizontal Feature-to-Feature coupling!)
    func layerViolations() -> [String] {
        fatalError("TODO: Implement layerViolations")
    }
}

func runTests() {
    print("🧪 Running SPM Modularization & Layer Boundary Verification Tests...")
    let clean = SPMGraphAuditor()
    clean.addModule("AppShell", layer: .app, imports: ["FeatureAuth", "FeatureFeed"])
    clean.addModule("FeatureAuth", layer: .feature, imports: ["DomainModels", "CoreNetwork"])
    clean.addModule("FeatureFeed", layer: .feature, imports: ["DomainModels", "CoreNetwork"])
    clean.addModule("DomainModels", layer: .domain, imports: ["CoreNetwork"])
    clean.addModule("CoreNetwork", layer: .core)

    assert(clean.hasCycle() == false, "Test 1 Failed: Clean DAG flagged as cyclic")
    assert(clean.layerViolations().isEmpty, "Test 2 Failed: Clean DAG flagged violations")

    let broken = SPMGraphAuditor()
    broken.addModule("FeatureAuth", layer: .feature, imports: ["FeatureFeed"]) // Illegal peer feature import!
    broken.addModule("FeatureFeed", layer: .feature, imports: ["CoreNetwork"])
    broken.addModule("CoreNetwork", layer: .core, imports: ["FeatureAuth"])    // Illegal upward import + cycle!

    assert(broken.hasCycle() == true, "Test 3 Failed: Cycle FeatureAuth -> FeatureFeed -> CoreNetwork -> FeatureAuth missed")
    assert(
        broken.layerViolations() == ["CoreNetwork->FeatureAuth", "FeatureAuth->FeatureFeed"],
        "Test 4 Failed: Expected layer violations, got \\(broken.layerViolations())"
    )
    print("  ✅ Challenge Passed: SPM DAG cycle & horizontal feature coupling guard verified!")
}
runTests()""",
        "hints": [
            "For `hasCycle()`, track `var visited: Set<String> = []` and `var activeStack: Set<String> = []` inside a recursive `dfs(_ node: String) -> Bool`.",
            "In `dfs`, insert into both sets; if a neighbor isn't in `visited` and `dfs(neighbor)` is true, return true; else if `activeStack.contains(neighbor)` return true; remove from `activeStack` on exit.",
            "For `layerViolations()`, iterate `(from, targets)` in `edges`, look up `fromLayer` and `toLayer`, and flag `\"\\(from)->\\(to)\"` when `fromLayer < toLayer || (fromLayer == .feature && toLayer == .feature)`."
        ],
        "solution_code": """import Foundation

enum ModuleLayer: Int, Comparable, Sendable {
    case core = 0
    case domain = 1
    case feature = 2
    case app = 3

    static func < (lhs: ModuleLayer, rhs: ModuleLayer) -> Bool { lhs.rawValue < rhs.rawValue }
}

final class SPMGraphAuditor {
    private var layers: [String: ModuleLayer] = [:]
    private var edges: [String: [String]] = [:]

    func addModule(_ name: String, layer: ModuleLayer, imports: [String] = []) {
        layers[name] = layer
        edges[name] = imports
    }

    func hasCycle() -> Bool {
        var visited: Set<String> = []
        var activeStack: Set<String> = []

        func dfs(_ node: String) -> Bool {
            visited.insert(node)
            activeStack.insert(node)
            for neighbor in edges[node, default: []] {
                if !visited.contains(neighbor) {
                    if dfs(neighbor) { return true }
                } else if activeStack.contains(neighbor) {
                    return true
                }
            }
            activeStack.remove(node)
            return false
        }

        for node in edges.keys where !visited.contains(node) {
            if dfs(node) { return true }
        }
        return false
    }

    func layerViolations() -> [String] {
        var violations: [String] = []
        for (from, targets) in edges {
            guard let fromLayer = layers[from] else { continue }
            for to in targets {
                guard let toLayer = layers[to] else { continue }
                if fromLayer < toLayer || (fromLayer == .feature && toLayer == .feature) {
                    violations.append("\\(from)->\\(to)")
                }
            }
        }
        return violations.sorted()
    }
}

func runTests() {
    print("🧪 Running SPM Modularization & Layer Boundary Verification Tests...")
    let clean = SPMGraphAuditor()
    clean.addModule("AppShell", layer: .app, imports: ["FeatureAuth", "FeatureFeed"])
    clean.addModule("FeatureAuth", layer: .feature, imports: ["DomainModels", "CoreNetwork"])
    clean.addModule("FeatureFeed", layer: .feature, imports: ["DomainModels", "CoreNetwork"])
    clean.addModule("DomainModels", layer: .domain, imports: ["CoreNetwork"])
    clean.addModule("CoreNetwork", layer: .core)
    assert(clean.hasCycle() == false && clean.layerViolations().isEmpty)

    let broken = SPMGraphAuditor()
    broken.addModule("FeatureAuth", layer: .feature, imports: ["FeatureFeed"])
    broken.addModule("FeatureFeed", layer: .feature, imports: ["CoreNetwork"])
    broken.addModule("CoreNetwork", layer: .core, imports: ["FeatureAuth"])
    assert(broken.hasCycle() == true)
    assert(broken.layerViolations() == ["CoreNetwork->FeatureAuth", "FeatureAuth->FeatureFeed"])
    print("  ✅ All tests passed!")
}
runTests()""",
        "solution_explanation": "Banning horizontal Feature-to-Feature imports (routing via Domain protocols instead) maximizes parallel Swift Build compilation and lets teams spin up isolated #Preview targets in under 2 seconds."
    },

    # 19. Upgrade 1-line Swift Testing lesson to Parameterized Matrix & Diagnostic Recorder!
    "modern-swift-testing-framework": {
        "title": "Parameterized Test Matrix Runner & #expect Expression Diagnostics",
        "instructions": "Model how Swift Testing's <code>@Test(arguments:)</code> and <code>#expect</code> capture rich value diffs without aborting sibling parameter cases! Implement <code>ParameterizedRunner.runSuite</code>.",
        "starter_code": """import Foundation

struct ExpectFailure: Equatable, Sendable {
    let argumentDescription: String
    let message: String
}

enum ParameterizedRunner {
    // TODO: Execute `body(arg)` for EVERY argument in `arguments` (do NOT stop on first failure!).
    // If `body(arg)` returns `actual != expected(arg)`, record an `ExpectFailure`:
    //   argumentDescription: "\\(arg)"
    //   message: "Expected \\(expected(arg)), got \\(actual)"
    static func runSuite<Arg, Output: Equatable>(
        arguments: [Arg],
        body: (Arg) -> Output,
        expected: (Arg) -> Output
    ) -> [ExpectFailure] {
        fatalError("TODO: Implement non-aborting parameterized #expect runner")
    }
}

func normalizeSlug(_ raw: String) -> String {
    raw.trimmingCharacters(in: .whitespaces).lowercased().replacingOccurrences(of: " ", with: "-")
}

func runTests() {
    print("🧪 Running Parameterized Swift Testing Engine Verification Tests...")
    // Passing suite
    let cleanFailures = ParameterizedRunner.runSuite(
        arguments: ["Swift Six", "  Liquid Glass "],
        body: normalizeSlug,
        expected: { $0.trimmingCharacters(in: .whitespaces).lowercased().replacingOccurrences(of: " ", with: "-") }
    )
    assert(cleanFailures.isEmpty, "Test 1 Failed: Expected 0 failures")

    // Failing cases must ALL be collected with exact argument + value diff diagnostics
    let failures = ParameterizedRunner.runSuite(
        arguments: [2, 3, 5],
        body: { $0 * 2 },
        expected: { $0 == 2 ? 4 : 99 }
    )
    assert(failures.count == 2, "Test 2 Failed: Both failing parameter cases must execute and record")
    assert(failures[0] == ExpectFailure(argumentDescription: "3", message: "Expected 99, got 6"), "Test 3 Failed")
    assert(failures[1] == ExpectFailure(argumentDescription: "5", message: "Expected 99, got 10"), "Test 4 Failed")
    print("  ✅ Challenge Passed: Parameterized test execution & #expect value-diff diagnostics verified!")
}
runTests()""",
        "hints": [
            "Initialize `var failures: [ExpectFailure] = []` and iterate `for arg in arguments`.",
            "Compute `let actual = body(arg)` and `let exp = expected(arg)`.",
            "When `actual != exp`, append `ExpectFailure(argumentDescription: \"\\(arg)\", message: \"Expected \\(exp), got \\(actual)\")` and continue through all remaining arguments."
        ],
        "solution_code": """import Foundation

struct ExpectFailure: Equatable, Sendable {
    let argumentDescription: String
    let message: String
}

enum ParameterizedRunner {
    static func runSuite<Arg, Output: Equatable>(
        arguments: [Arg],
        body: (Arg) -> Output,
        expected: (Arg) -> Output
    ) -> [ExpectFailure] {
        var failures: [ExpectFailure] = []
        for arg in arguments {
            let actual = body(arg)
            let exp = expected(arg)
            if actual != exp {
                failures.append(
                    ExpectFailure(
                        argumentDescription: "\\(arg)",
                        message: "Expected \\(exp), got \\(actual)"
                    )
                )
            }
        }
        return failures
    }
}

func normalizeSlug(_ raw: String) -> String {
    raw.trimmingCharacters(in: .whitespaces).lowercased().replacingOccurrences(of: " ", with: "-")
}

func runTests() {
    print("🧪 Running Parameterized Swift Testing Engine Verification Tests...")
    let cleanFailures = ParameterizedRunner.runSuite(
        arguments: ["Swift Six", "  Liquid Glass "],
        body: normalizeSlug,
        expected: { $0.trimmingCharacters(in: .whitespaces).lowercased().replacingOccurrences(of: " ", with: "-") }
    )
    assert(cleanFailures.isEmpty)
    let failures = ParameterizedRunner.runSuite(
        arguments: [2, 3, 5],
        body: { $0 * 2 },
        expected: { $0 == 2 ? 4 : 99 }
    )
    assert(failures.count == 2)
    assert(failures[0] == ExpectFailure(argumentDescription: "3", message: "Expected 99, got 6"))
    assert(failures[1] == ExpectFailure(argumentDescription: "5", message: "Expected 99, got 10"))
    print("  ✅ All tests passed!")
}
runTests()""",
        "solution_explanation": "Unlike #require (which throws to abort when a precondition nil-unwrap fails), #expect records expression diffs while allowing every independent @Test(arguments:) case to finish."
    },

    # 20. Fix Swift 6 Sendable error in Test Doubles & ViewModel Tests lesson using Synchronization.Mutex!
    "test-doubles-and-viewmodel-tests": {
        "title": "Swift 6 Sendable Test Spy with Mutex & @MainActor ViewModel State Machine",
        "instructions": "Under Swift 6 strict concurrency, a <code>Sendable</code> mock/spy cannot expose bare mutable <code>var</code> properties! Complete <code>MockNameService</code> using <code>Synchronization.Mutex</code> and implement <code>UserViewModel.loadData()</code> on <code>@MainActor</code>.",
        "starter_code": """import Foundation
import Synchronization

enum ViewState: Equatable, Sendable {
    case idle
    case loading
    case loaded(String)
    case failed
}

protocol NameService: Sendable {
    func fetchName() async throws -> String
}

final class MockNameService: NameService {
    private struct SpyState {
        var stubbedResult: Result<String, Error> = .success("TestUser")
        var callCount: Int = 0
    }
    private let state = Mutex(SpyState())

    var callCount: Int { state.withLock { $0.callCount } }

    func setStub(_ result: Result<String, Error>) {
        state.withLock { $0.stubbedResult = result }
    }

    func fetchName() async throws -> String {
        let result = state.withLock { s -> Result<String, Error> in
            s.callCount += 1
            return s.stubbedResult
        }
        return try result.get()
    }
}

@MainActor
final class UserViewModel {
    private let service: any NameService
    private(set) var state: ViewState = .idle

    init(service: any NameService) {
        self.service = service
    }

    // TODO: Transition state -> .loading, await service.fetchName() -> .loaded(name), or .failed on error
    func loadData() async {
        fatalError("TODO: Implement deterministic @MainActor loadData")
    }
}

@MainActor
func runTests() async {
    print("🧪 Running Swift 6 Sendable Spy & ViewModel Verification Tests...")
    let spy = MockNameService()
    let vm = UserViewModel(service: spy)

    await vm.loadData()
    assert(vm.state == .loaded("TestUser"), "Test 1 Failed")
    assert(spy.callCount == 1, "Test 2 Failed")

    spy.setStub(.failure(URLError(.timedOut)))
    await vm.loadData()
    assert(vm.state == .failed, "Test 3 Failed")
    assert(spy.callCount == 2, "Test 4 Failed")
    print("  ✅ Challenge Passed: Swift 6 Mutex-backed Sendable spy & ViewModel transitions verified!")
}
await runTests()""",
        "hints": [
            "Assign `state = .loading` synchronously at the start of `loadData()` before suspending.",
            "Inside a `do` block, call `let name = try await service.fetchName()` and assign `state = .loaded(name)`.",
            "Inside `catch`, assign `state = .failed`."
        ],
        "solution_code": """import Foundation
import Synchronization

enum ViewState: Equatable, Sendable {
    case idle
    case loading
    case loaded(String)
    case failed
}

protocol NameService: Sendable {
    func fetchName() async throws -> String
}

final class MockNameService: NameService {
    private struct SpyState {
        var stubbedResult: Result<String, Error> = .success("TestUser")
        var callCount: Int = 0
    }
    private let state = Mutex(SpyState())

    var callCount: Int { state.withLock { $0.callCount } }

    func setStub(_ result: Result<String, Error>) {
        state.withLock { $0.stubbedResult = result }
    }

    func fetchName() async throws -> String {
        let result = state.withLock { s -> Result<String, Error> in
            s.callCount += 1
            return s.stubbedResult
        }
        return try result.get()
    }
}

@MainActor
final class UserViewModel {
    private let service: any NameService
    private(set) var state: ViewState = .idle

    init(service: any NameService) {
        self.service = service
    }

    func loadData() async {
        state = .loading
        do {
            let name = try await service.fetchName()
            state = .loaded(name)
        } catch {
            state = .failed
        }
    }
}

@MainActor
func runTests() async {
    print("🧪 Running Swift 6 Sendable Spy & ViewModel Verification Tests...")
    let spy = MockNameService()
    let vm = UserViewModel(service: spy)
    await vm.loadData()
    assert(vm.state == .loaded("TestUser") && spy.callCount == 1)
    spy.setStub(.failure(URLError(.timedOut)))
    await vm.loadData()
    assert(vm.state == .failed && spy.callCount == 2)
    print("  ✅ All tests passed!")
}
await runTests()""",
        "solution_explanation": "Encapsulating spy counters and stubbed results inside Synchronization.Mutex makes MockNameService genuinely Sendable under Swift 6 without `@unchecked Sendable` hacks."
    },

    # 21. Upgrade 1-line Instruments Profiling lesson to Object Reference Graph Cycle & Heapshot Detector!
    "instruments-profiling-leaks-and-time": {
        "title": "Instruments Memory Graph Cycle Detector & Heapshot Growth Analyzer",
        "instructions": "Model Xcode Instruments' <em>Leaks</em> and <em>Allocations Generation Analysis</em>! Implement <code>MemoryGraphProfiler.leakedCycleNodes</code> (finding all objects unreachable from <code>gcRoots</code>—or participating in strong retain cycles) and <code>persistentGenerationGrowthBytes</code>.",
        "starter_code": """import Foundation

struct HeapSnapshot {
    let objectSizes: [String: Int]          // objectID -> dirty bytes
    let strongReferences: [String: [String]] // ownerID -> [retainedTargetIDs]
}

enum MemoryGraphProfiler {
    // TODO: 1. In ARC (unlike JVM tracing GC!), an object stays alive even after becoming unreachable
    // from `activeRootIDs` IF a strong retain cycle keeps its reference count > 0!
    // Perform BFS/DFS starting from `activeRootIDs` over `snapshot.strongReferences`.
    // Return sorted IDs of all objects in `snapshot.objectSizes.keys` that are NOT reachable from `activeRootIDs`!
    static func unreachableLeakedObjects(
        in snapshot: HeapSnapshot,
        activeRootIDs: Set<String>
    ) -> [String] {
        fatalError("TODO: Implement unreachable ARC cycle leak finder")
    }

    // TODO: 2. Given consecutive Allocations Generations (Heapshot byte totals after push+pop navigation loops),
    // return true if EVERY generation strictly increased by >= `minSlopeBytes` (classic steady memory leak!).
    static func hasMonotonicHeapshotLeak(generationBytes: [Int], minSlopeBytes: Int) -> Bool {
        fatalError("TODO: Implement Heapshot monotonic growth detector")
    }
}

func runTests() {
    print("🧪 Running Instruments Memory Graph & Heapshot Verification Tests...")
    let snap = HeapSnapshot(
        objectSizes: ["Window": 512, "HomeVC": 1024, "DetailVC": 2048, "ClosureBox": 256],
        strongReferences: [
            "Window": ["HomeVC"],
            "HomeVC": [],
            "DetailVC": ["ClosureBox"],  // Popped off nav stack, but DetailVC <-> ClosureBox retain each other!
            "ClosureBox": ["DetailVC"]
        ]
    )
    let leaked = MemoryGraphProfiler.unreachableLeakedObjects(in: snap, activeRootIDs: ["Window"])
    assert(leaked == ["ClosureBox", "DetailVC"], "Test 1 Failed: Expected leaked cycle ['ClosureBox', 'DetailVC'], got \\(leaked)")

    assert(
        MemoryGraphProfiler.hasMonotonicHeapshotLeak(generationBytes: [10_000, 14_500, 19_200, 24_000], minSlopeBytes: 4_000) == true,
        "Test 2 Failed: Steady +4KB/push-pop growth must flag leak"
    )
    assert(
        MemoryGraphProfiler.hasMonotonicHeapshotLeak(generationBytes: [10_000, 15_000, 10_200], minSlopeBytes: 4_000) == false,
        "Test 3 Failed: Reclaimed memory must not flag leak"
    )
    print("  ✅ Challenge Passed: ARC retain-cycle leak finder & Heapshot growth analyzer verified!")
}
runTests()""",
        "hints": [
            "Start `var reachable = activeRootIDs` and `var queue = Array(activeRootIDs)`; BFS across `snapshot.strongReferences[node, default: []]` inserting unseen targets into `reachable` and `queue`.",
            "Filter `snapshot.objectSizes.keys.filter { !reachable.contains($0) }.sorted()` to reveal leaked retain-cycle islands.",
            "In `hasMonotonicHeapshotLeak`, guard `generationBytes.count >= 2` and verify `zip(generationBytes, generationBytes.dropFirst()).allSatisfy { next - prev >= minSlopeBytes }`."
        ],
        "solution_code": """import Foundation

struct HeapSnapshot {
    let objectSizes: [String: Int]
    let strongReferences: [String: [String]]
}

enum MemoryGraphProfiler {
    static func unreachableLeakedObjects(
        in snapshot: HeapSnapshot,
        activeRootIDs: Set<String>
    ) -> [String] {
        var reachable: Set<String> = []
        var queue: [String] = []
        for root in activeRootIDs where snapshot.objectSizes[root] != nil {
            reachable.insert(root)
            queue.append(root)
        }
        var head = 0
        while head < queue.count {
            let current = queue[head]
            head += 1
            for target in snapshot.strongReferences[current, default: []] {
                if !reachable.contains(target), snapshot.objectSizes[target] != nil {
                    reachable.insert(target)
                    queue.append(target)
                }
            }
        }
        return snapshot.objectSizes.keys.filter { !reachable.contains($0) }.sorted()
    }

    static func hasMonotonicHeapshotLeak(generationBytes: [Int], minSlopeBytes: Int) -> Bool {
        guard generationBytes.count >= 2 else { return false }
        for (prev, next) in zip(generationBytes, generationBytes.dropFirst()) {
            if (next - prev) < minSlopeBytes {
                return false
            }
        }
        return true
    }
}

func runTests() {
    print("🧪 Running Instruments Memory Graph & Heapshot Verification Tests...")
    let snap = HeapSnapshot(
        objectSizes: ["Window": 512, "HomeVC": 1024, "DetailVC": 2048, "ClosureBox": 256],
        strongReferences: [
            "Window": ["HomeVC"],
            "HomeVC": [],
            "DetailVC": ["ClosureBox"],
            "ClosureBox": ["DetailVC"]
        ]
    )
    assert(MemoryGraphProfiler.unreachableLeakedObjects(in: snap, activeRootIDs: ["Window"]) == ["ClosureBox", "DetailVC"])
    assert(MemoryGraphProfiler.hasMonotonicHeapshotLeak(generationBytes: [10_000, 14_500, 19_200, 24_000], minSlopeBytes: 4_000) == true)
    assert(MemoryGraphProfiler.hasMonotonicHeapshotLeak(generationBytes: [10_000, 15_000, 10_200], minSlopeBytes: 4_000) == false)
    print("  ✅ All tests passed!")
}
runTests()""",
        "solution_explanation": "This exact root-reachability pass is how Xcode's Debug Memory Graph and Instruments Leaks pinpoint detached ARC retain-cycle islands that a tracing GC would have swept."
    },

    # 22. Upgrade 2-line MetricKit & Unified Logging lesson with REAL `import OSLog` + SLO Alerting!
    "metrickit-and-unified-logging": {
        "title": "Real Apple OSLog Subsystem Telemetry & MetricKit SLO Regression Evaluator",
        "instructions": "Using Apple's real <code>OSLog</code> framework, emit structured subsystem logs via <code>Logger</code> and implement <code>MetricKitEvaluator.evaluateDailyPayload</code> flagging hang-rate (&gt;250ms/hr) and Darwin Jetsam peak dirty-memory (&gt;180MB) regressions!",
        "starter_code": """import Foundation
import OSLog

struct DailyMetricPayload: Sendable {
    let appBuild: String
    let hangTimeMillisecondsPerHour: Double
    let peakDirtyMemoryMB: Double
    let backgroundExitJetsamCount: Int
}

enum TelemetryAlert: Equatable, Sendable {
    case mainThreadHangSLOExceeded
    case dirtyMemoryNearJetsamCeiling
    case backgroundJetsamTerminationsDetected(Int)
}

enum MetricKitEvaluator {
    static let logger = Logger(subsystem: "com.pulseflow.enterprise", category: "metrickit")

    // TODO: Evaluate `payload` against Senior iOS production SLOs (and log summary via `logger.notice` / `logger.error`):
    // 1. If `hangTimeMillisecondsPerHour > 250.0`, append `.mainThreadHangSLOExceeded`
    // 2. If `peakDirtyMemoryMB > 180.0`, append `.dirtyMemoryNearJetsamCeiling`
    // 3. If `backgroundExitJetsamCount > 0`, append `.backgroundJetsamTerminationsDetected(count)`
    // Return alerts in that exact order!
    static func evaluateDailyPayload(_ payload: DailyMetricPayload, userSessionID: String) -> [TelemetryAlert] {
        // Note: Never log userSessionID as `.public` — always redact PII with `privacy: .private`!
        fatalError("TODO: Implement OSLog structured logging + MetricKit SLO checks")
    }
}

func runTests() {
    print("🧪 Running Real OSLog & MetricKit SLO Verification Tests...")
    let healthy = DailyMetricPayload(
        appBuild: "2027.4.1",
        hangTimeMillisecondsPerHour: 80,
        peakDirtyMemoryMB: 95,
        backgroundExitJetsamCount: 0
    )
    assert(MetricKitEvaluator.evaluateDailyPayload(healthy, userSessionID: "usr_secret_1").isEmpty, "Test 1 Failed")

    let degraded = DailyMetricPayload(
        appBuild: "2027.4.2",
        hangTimeMillisecondsPerHour: 410,
        peakDirtyMemoryMB: 215,
        backgroundExitJetsamCount: 3
    )
    let alerts = MetricKitEvaluator.evaluateDailyPayload(degraded, userSessionID: "usr_secret_2")
    assert(
        alerts == [
            .mainThreadHangSLOExceeded,
            .dirtyMemoryNearJetsamCeiling,
            .backgroundJetsamTerminationsDetected(3)
        ],
        "Test 2 Failed: Unexpected alerts \\(alerts)"
    )
    print("  ✅ Challenge Passed: Real Apple OSLog redaction & MetricKit SLO evaluator verified!")
}
runTests()""",
        "hints": [
            "Log using `logger.info(\"Evaluating build \\(payload.appBuild, privacy: .public) for session \\(userSessionID, privacy: .private)\")`.",
            "Initialize `var alerts: [TelemetryAlert] = []` and check the three threshold conditions in sequence.",
            "Log `logger.error(...)` if `!alerts.isEmpty`, then return `alerts`."
        ],
        "solution_code": """import Foundation
import OSLog

struct DailyMetricPayload: Sendable {
    let appBuild: String
    let hangTimeMillisecondsPerHour: Double
    let peakDirtyMemoryMB: Double
    let backgroundExitJetsamCount: Int
}

enum TelemetryAlert: Equatable, Sendable {
    case mainThreadHangSLOExceeded
    case dirtyMemoryNearJetsamCeiling
    case backgroundJetsamTerminationsDetected(Int)
}

enum MetricKitEvaluator {
    static let logger = Logger(subsystem: "com.pulseflow.enterprise", category: "metrickit")

    static func evaluateDailyPayload(_ payload: DailyMetricPayload, userSessionID: String) -> [TelemetryAlert] {
        logger.info("Evaluating MetricKit build \\(payload.appBuild, privacy: .public) session \\(userSessionID, privacy: .private)")
        var alerts: [TelemetryAlert] = []

        if payload.hangTimeMillisecondsPerHour > 250.0 {
            alerts.append(.mainThreadHangSLOExceeded)
        }
        if payload.peakDirtyMemoryMB > 180.0 {
            alerts.append(.dirtyMemoryNearJetsamCeiling)
        }
        if payload.backgroundExitJetsamCount > 0 {
            alerts.append(.backgroundJetsamTerminationsDetected(payload.backgroundExitJetsamCount))
        }

        if !alerts.isEmpty {
            logger.error("SLO regression on build \\(payload.appBuild, privacy: .public): \\(alerts.count, privacy: .public) alerts")
        }
        return alerts
    }
}

func runTests() {
    print("🧪 Running Real OSLog & MetricKit SLO Verification Tests...")
    let healthy = DailyMetricPayload(appBuild: "2027.4.1", hangTimeMillisecondsPerHour: 80, peakDirtyMemoryMB: 95, backgroundExitJetsamCount: 0)
    assert(MetricKitEvaluator.evaluateDailyPayload(healthy, userSessionID: "usr_secret_1").isEmpty)
    let degraded = DailyMetricPayload(appBuild: "2027.4.2", hangTimeMillisecondsPerHour: 410, peakDirtyMemoryMB: 215, backgroundExitJetsamCount: 3)
    let alerts = MetricKitEvaluator.evaluateDailyPayload(degraded, userSessionID: "usr_secret_2")
    assert(alerts == [.mainThreadHangSLOExceeded, .dirtyMemoryNearJetsamCeiling, .backgroundJetsamTerminationsDetected(3)])
    print("  ✅ All tests passed!")
}
runTests()""",
        "solution_explanation": "Combining real OSLog privacy-redacted structured subsystems with MetricKit MXAppExitMetric (oom/jetsam counts) and MXAnimationMetric / hang-rate thresholds catches silent regressions in production."
    },

    # 23. Upgrade WidgetKit 2-line exercise to Budget & 30MB Memory Guard
    "app-extensions-and-widgetkit": {
        "title": "WidgetKit Timeline Budget Scheduler & 30MB Extension Jetsam Guard",
        "instructions": "Widget extensions run out-of-process with a strict ~30MB Jetsam ceiling and a ~40–70 daily reload budget! Implement <code>WidgetTimelinePlanner.generateSchedule</code> enforcing minimum 15-minute spacing and rejecting payloads exceeding 25MB safety headroom.",
        "starter_code": """import Foundation

struct WidgetSnapshotEntry: Equatable, Sendable {
    let timestampEpoch: Int
    let estimatedFootprintBytes: Int
}

enum WidgetPlannerError: Error, Equatable {
    case exceedsExtensionMemoryCeiling
}

enum WidgetTimelinePlanner {
    static let maxSafeBytes = 25 * 1024 * 1024 // 25MB safety margin below 30MB Widget Jetsam kill

    // TODO:
    // 1. If `perEntryBytes > maxSafeBytes`, throw `WidgetPlannerError.exceedsExtensionMemoryCeiling`
    // 2. Clamp `intervalSeconds = max(900, requestedIntervalSeconds)` (Apple's 15-min minimum budget rule)
    // 3. Clamp `safeCount = min(max(0, count), 24)` and generate `safeCount` entries starting at `startEpoch`,
    //    spaced by `intervalSeconds`!
    static func generateSchedule(
        startEpoch: Int,
        requestedIntervalSeconds: Int,
        count: Int,
        perEntryBytes: Int
    ) throws -> [WidgetSnapshotEntry] {
        fatalError("TODO: Implement WidgetKit budget & memory-safe timeline generator")
    }
}

func runTests() throws {
    print("🧪 Running WidgetKit Timeline & 30MB Jetsam Guard Verification Tests...")
    // Requesting aggressive 60s refresh MUST clamp to 900s (15 min)
    let entries = try WidgetTimelinePlanner.generateSchedule(
        startEpoch: 1_000,
        requestedIntervalSeconds: 60,
        count: 3,
        perEntryBytes: 2 * 1024 * 1024
    )
    assert(entries.map(\\.timestampEpoch) == [1_000, 1_900, 2_800], "Test 1 Failed: Must clamp interval to >= 900s")

    var caughtOOM = false
    do {
        _ = try WidgetTimelinePlanner.generateSchedule(
            startEpoch: 1_000,
            requestedIntervalSeconds: 900,
            count: 2,
            perEntryBytes: 28 * 1024 * 1024
        )
    } catch WidgetPlannerError.exceedsExtensionMemoryCeiling {
        caughtOOM = true
    }
    assert(caughtOOM, "Test 2 Failed: Uncompressed images >25MB will crash Widget extension!")
    print("  ✅ Challenge Passed: WidgetKit reload throttling & extension memory guard verified!")
}
try runTests()""",
        "hints": [
            "First check `guard perEntryBytes <= maxSafeBytes else { throw WidgetPlannerError.exceedsExtensionMemoryCeiling }`.",
            "Compute `let interval = max(900, requestedIntervalSeconds)` and `let safeCount = min(max(0, count), 24)`.",
            "Map `(0..<safeCount).map { idx in WidgetSnapshotEntry(timestampEpoch: startEpoch + idx * interval, estimatedFootprintBytes: perEntryBytes) }`."
        ],
        "solution_code": """import Foundation

struct WidgetSnapshotEntry: Equatable, Sendable {
    let timestampEpoch: Int
    let estimatedFootprintBytes: Int
}

enum WidgetPlannerError: Error, Equatable {
    case exceedsExtensionMemoryCeiling
}

enum WidgetTimelinePlanner {
    static let maxSafeBytes = 25 * 1024 * 1024

    static func generateSchedule(
        startEpoch: Int,
        requestedIntervalSeconds: Int,
        count: Int,
        perEntryBytes: Int
    ) throws -> [WidgetSnapshotEntry] {
        guard perEntryBytes <= maxSafeBytes else {
            throw WidgetPlannerError.exceedsExtensionMemoryCeiling
        }
        let interval = max(900, requestedIntervalSeconds)
        let safeCount = min(max(0, count), 24)
        return (0..<safeCount).map { idx in
            WidgetSnapshotEntry(
                timestampEpoch: startEpoch + (idx * interval),
                estimatedFootprintBytes: perEntryBytes
            )
        }
    }
}

func runTests() throws {
    print("🧪 Running WidgetKit Timeline & 30MB Jetsam Guard Verification Tests...")
    let entries = try WidgetTimelinePlanner.generateSchedule(startEpoch: 1_000, requestedIntervalSeconds: 60, count: 3, perEntryBytes: 2 * 1024 * 1024)
    assert(entries.map(\\.timestampEpoch) == [1_000, 1_900, 2_800])
    var caughtOOM = false
    do {
        _ = try WidgetTimelinePlanner.generateSchedule(startEpoch: 1_000, requestedIntervalSeconds: 900, count: 2, perEntryBytes: 28 * 1024 * 1024)
    } catch WidgetPlannerError.exceedsExtensionMemoryCeiling {
        caughtOOM = true
    }
    assert(caughtOOM)
    print("  ✅ All tests passed!")
}
try runTests()""",
        "solution_explanation": "Pre-generating 15-minute timeline batches avoids exhausting Chronod's daily reload quota, while downsampling widget bitmaps well below 25MB prevents instant WidgetKit Jetsam kills."
    },

    # 24. Upgrade Provisioning & Code Signing 2-line exercise
    "provisioning-certificates-and-code-signing": {
        "title": "Provisioning Profile, Wildcard App ID & Entitlements Compatibility Verifier",
        "instructions": "Diagnose code-signing failures before `xcodebuild archive`! Implement <code>SigningVerifier.validate</code> checking profile expiration, explicit/wildcard App ID matching (noting that Push &amp; Associated Domains <strong>forbid</strong> wildcard App IDs!), and entitlement subset authorization.",
        "starter_code": """import Foundation

struct ProvisioningProfile: Sendable {
    let teamID: String
    let appIDPattern: String          // e.g. "TEAM1.com.pulseflow.app" or "TEAM1.com.pulseflow.*"
    let expiresAtEpoch: Int
    let authorizedCapabilities: Set<String>
}

enum SigningFailure: Equatable, Sendable {
    case expiredProfile
    case appIDMismatch
    case wildcardForbiddenForCapability(String)
    case unauthorizedCapability(String)
}

enum SigningVerifier {
    static let explicitOnlyCapabilities: Set<String> = ["aps-environment", "com.apple.developer.associated-domains"]

    // TODO: Validate `bundleID` (combined as "`profile.teamID`.`bundleID`") against `profile` at `nowEpoch`:
    // 1. If `nowEpoch >= profile.expiresAtEpoch`, return `.expiredProfile`
    // 2. Check App ID match: either exact `fullAppID == profile.appIDPattern`, OR `profile.appIDPattern` ends with ".*"
    //    and `fullAppID` starts with the prefix before "*" (otherwise return `.appIDMismatch`)
    // 3. For each capability in `requestedCapabilities.sorted()`:
    //    - If profile is wildcard (`hasSuffix(".*")`) AND `explicitOnlyCapabilities.contains(cap)`,
    //      return `.wildcardForbiddenForCapability(cap)`
    //    - If `!profile.authorizedCapabilities.contains(cap)`, return `.unauthorizedCapability(cap)`
    // 4. Return `nil` if valid!
    static func validate(
        bundleID: String,
        requestedCapabilities: Set<String>,
        profile: ProvisioningProfile,
        nowEpoch: Int
    ) -> SigningFailure? {
        fatalError("TODO: Implement Provisioning Profile & Entitlements validator")
    }
}

func runTests() {
    print("🧪 Running Code Signing & Provisioning Verifier Tests...")
    let explicitProfile = ProvisioningProfile(
        teamID: "T99",
        appIDPattern: "T99.com.pulseflow.app",
        expiresAtEpoch: 5_000,
        authorizedCapabilities: ["aps-environment", "com.apple.security.application-groups"]
    )
    assert(
        SigningVerifier.validate(
            bundleID: "com.pulseflow.app",
            requestedCapabilities: ["aps-environment"],
            profile: explicitProfile,
            nowEpoch: 2_000
        ) == nil,
        "Test 1 Failed: Valid explicit profile rejected"
    )

    let wildcardProfile = ProvisioningProfile(
        teamID: "T99",
        appIDPattern: "T99.com.pulseflow.*",
        expiresAtEpoch: 5_000,
        authorizedCapabilities: ["aps-environment"]
    )
    assert(
        SigningVerifier.validate(
            bundleID: "com.pulseflow.demo",
            requestedCapabilities: ["aps-environment"],
            profile: wildcardProfile,
            nowEpoch: 2_000
        ) == .wildcardForbiddenForCapability("aps-environment"),
        "Test 2 Failed: Apple forbids APNs on wildcard App IDs!"
    )
    print("  ✅ Challenge Passed: Provisioning App ID, wildcard rules & entitlement subset verified!")
}
runTests()""",
        "hints": [
            "First check `if nowEpoch >= profile.expiresAtEpoch { return .expiredProfile }` and build `let fullID = \"\\(profile.teamID).\\(bundleID)\"`.",
            "Determine `let isWildcard = profile.appIDPattern.hasSuffix(\".*\")`; match `fullID.hasPrefix(String(profile.appIDPattern.dropLast(1)))` for wildcards or `fullID == profile.appIDPattern` otherwise.",
            "Iterate `for cap in requestedCapabilities.sorted()`, checking wildcard-forbidden capabilities first and `profile.authorizedCapabilities.contains(cap)` second."
        ],
        "solution_code": """import Foundation

struct ProvisioningProfile: Sendable {
    let teamID: String
    let appIDPattern: String
    let expiresAtEpoch: Int
    let authorizedCapabilities: Set<String>
}

enum SigningFailure: Equatable, Sendable {
    case expiredProfile
    case appIDMismatch
    case wildcardForbiddenForCapability(String)
    case unauthorizedCapability(String)
}

enum SigningVerifier {
    static let explicitOnlyCapabilities: Set<String> = ["aps-environment", "com.apple.developer.associated-domains"]

    static func validate(
        bundleID: String,
        requestedCapabilities: Set<String>,
        profile: ProvisioningProfile,
        nowEpoch: Int
    ) -> SigningFailure? {
        if nowEpoch >= profile.expiresAtEpoch {
            return .expiredProfile
        }
        let fullAppID = "\\(profile.teamID).\\(bundleID)"
        let isWildcard = profile.appIDPattern.hasSuffix(".*")
        let matchesID: Bool
        if isWildcard {
            let prefix = String(profile.appIDPattern.dropLast(1))
            matchesID = fullAppID.hasPrefix(prefix)
        } else {
            matchesID = (fullAppID == profile.appIDPattern)
        }
        guard matchesID else { return .appIDMismatch }

        for cap in requestedCapabilities.sorted() {
            if isWildcard && explicitOnlyCapabilities.contains(cap) {
                return .wildcardForbiddenForCapability(cap)
            }
            if !profile.authorizedCapabilities.contains(cap) {
                return .unauthorizedCapability(cap)
            }
        }
        return nil
    }
}

func runTests() {
    print("🧪 Running Code Signing & Provisioning Verifier Tests...")
    let explicitProfile = ProvisioningProfile(
        teamID: "T99",
        appIDPattern: "T99.com.pulseflow.app",
        expiresAtEpoch: 5_000,
        authorizedCapabilities: ["aps-environment", "com.apple.security.application-groups"]
    )
    assert(SigningVerifier.validate(bundleID: "com.pulseflow.app", requestedCapabilities: ["aps-environment"], profile: explicitProfile, nowEpoch: 2_000) == nil)
    let wildcardProfile = ProvisioningProfile(
        teamID: "T99",
        appIDPattern: "T99.com.pulseflow.*",
        expiresAtEpoch: 5_000,
        authorizedCapabilities: ["aps-environment"]
    )
    assert(SigningVerifier.validate(bundleID: "com.pulseflow.demo", requestedCapabilities: ["aps-environment"], profile: wildcardProfile, nowEpoch: 2_000) == .wildcardForbiddenForCapability("aps-environment"))
    print("  ✅ All tests passed!")
}
runTests()""",
        "solution_explanation": "Wildcard App IDs cannot bind per-app APNs certificates, Universal Link AASA domains, or In-App Purchase containers—catching this in pre-archive CI scripts saves hours of cryptic codesign errors."
    },

    # 25. Upgrade CI/CD 3-line exercise to TestFlight Release Train Gatekeeper!
    "cicd-pipelines-and-release-automation": {
        "title": "TestFlight Release Train SemVer & Monotonic Build Number Gatekeeper",
        "instructions": "App Store Connect rejects any upload whose <code>CFBundleVersion</code> build number is not strictly greater than the latest uploaded build for that <code>CFBundleShortVersionString</code> train! Implement <code>ReleaseTrainGatekeeper.prepareNextUpload</code>.",
        "starter_code": """import Foundation

struct SemanticVersion: Comparable, Equatable, CustomStringConvertible, Sendable {
    let major: Int
    let minor: Int
    let patch: Int
    var description: String { "\\(major).\\(minor).\\(patch)" }

    static func < (lhs: SemanticVersion, rhs: SemanticVersion) -> Bool {
        (lhs.major, lhs.minor, lhs.patch) < (rhs.major, rhs.minor, rhs.patch)
    }

    static func parse(_ raw: String) -> SemanticVersion? {
        let parts = raw.split(separator: ".").compactMap { Int($0) }
        guard parts.count == 3, parts.allSatisfy({ $0 >= 0 }) else { return nil }
        return SemanticVersion(major: parts[0], minor: parts[1], patch: parts[2])
    }
}

enum ReleaseGateError: Error, Equatable {
    case invalidSemVer
    case versionRegression
    case failedQualityChecks([String])
}

enum ReleaseTrainGatekeeper {
    // TODO:
    // 1. If `!failingChecks.isEmpty`, throw `.failedQualityChecks(failingChecks.sorted())`
    // 2. Parse `marketingVersion` via `SemanticVersion.parse` (throw `.invalidSemVer` if nil)
    // 3. If `let latest = latestStoreVersion`, ensure `parsed >= latest` (throw `.versionRegression` if `<`)
    // 4. Return `(version: parsed.description, nextBuildNumber: max(highestUploadedBuild, ciRunNumber) + 1)`!
    static func prepareNextUpload(
        marketingVersion: String,
        latestStoreVersion: SemanticVersion?,
        highestUploadedBuild: Int,
        ciRunNumber: Int,
        failingChecks: [String]
    ) throws -> (version: String, nextBuildNumber: Int) {
        fatalError("TODO: Implement TestFlight release train gatekeeper")
    }
}

func runTests() throws {
    print("🧪 Running CI/CD Release Train Gatekeeper Verification Tests...")
    let currentStore = SemanticVersion(major: 2, minor: 4, patch: 0)
    let next = try ReleaseTrainGatekeeper.prepareNextUpload(
        marketingVersion: "2.4.1",
        latestStoreVersion: currentStore,
        highestUploadedBuild: 410,
        ciRunNumber: 390,
        failingChecks: []
    )
    assert(next.version == "2.4.1" && next.nextBuildNumber == 411, "Test 1 Failed: Must beat highestUploadedBuild 410 -> 411")

    var blockedRegression = false
    do {
        _ = try ReleaseTrainGatekeeper.prepareNextUpload(
            marketingVersion: "2.3.9",
            latestStoreVersion: currentStore,
            highestUploadedBuild: 411,
            ciRunNumber: 500,
            failingChecks: []
        )
    } catch ReleaseGateError.versionRegression {
        blockedRegression = true
    }
    assert(blockedRegression, "Test 2 Failed: Marketing version < App Store live version must fail fast!")
    print("  ✅ Challenge Passed: TestFlight monotonic build & SemVer gatekeeper verified!")
}
try runTests()""",
        "hints": [
            "First check `if !failingChecks.isEmpty { throw ReleaseGateError.failedQualityChecks(failingChecks.sorted()) }`.",
            "Unwrap `guard let parsed = SemanticVersion.parse(marketingVersion) else { throw ReleaseGateError.invalidSemVer }` and verify `if let latest = latestStoreVersion, parsed < latest { throw ReleaseGateError.versionRegression }`.",
            "Compute `let nextBuild = max(highestUploadedBuild, ciRunNumber) + 1` and return `(parsed.description, nextBuild)`."
        ],
        "solution_code": """import Foundation

struct SemanticVersion: Comparable, Equatable, CustomStringConvertible, Sendable {
    let major: Int
    let minor: Int
    let patch: Int
    var description: String { "\\(major).\\(minor).\\(patch)" }

    static func < (lhs: SemanticVersion, rhs: SemanticVersion) -> Bool {
        (lhs.major, lhs.minor, lhs.patch) < (rhs.major, rhs.minor, rhs.patch)
    }

    static func parse(_ raw: String) -> SemanticVersion? {
        let parts = raw.split(separator: ".").compactMap { Int($0) }
        guard parts.count == 3, parts.allSatisfy({ $0 >= 0 }) else { return nil }
        return SemanticVersion(major: parts[0], minor: parts[1], patch: parts[2])
    }
}

enum ReleaseGateError: Error, Equatable {
    case invalidSemVer
    case versionRegression
    case failedQualityChecks([String])
}

enum ReleaseTrainGatekeeper {
    static func prepareNextUpload(
        marketingVersion: String,
        latestStoreVersion: SemanticVersion?,
        highestUploadedBuild: Int,
        ciRunNumber: Int,
        failingChecks: [String]
    ) throws -> (version: String, nextBuildNumber: Int) {
        if !failingChecks.isEmpty {
            throw ReleaseGateError.failedQualityChecks(failingChecks.sorted())
        }
        guard let parsed = SemanticVersion.parse(marketingVersion) else {
            throw ReleaseGateError.invalidSemVer
        }
        if let latest = latestStoreVersion, parsed < latest {
            throw ReleaseGateError.versionRegression
        }
        return (parsed.description, max(highestUploadedBuild, ciRunNumber) + 1)
    }
}

func runTests() throws {
    print("🧪 Running CI/CD Release Train Gatekeeper Verification Tests...")
    let currentStore = SemanticVersion(major: 2, minor: 4, patch: 0)
    let next = try ReleaseTrainGatekeeper.prepareNextUpload(marketingVersion: "2.4.1", latestStoreVersion: currentStore, highestUploadedBuild: 410, ciRunNumber: 390, failingChecks: [])
    assert(next.version == "2.4.1" && next.nextBuildNumber == 411)
    var blockedRegression = false
    do {
        _ = try ReleaseTrainGatekeeper.prepareNextUpload(marketingVersion: "2.3.9", latestStoreVersion: currentStore, highestUploadedBuild: 411, ciRunNumber: 500, failingChecks: [])
    } catch ReleaseGateError.versionRegression {
        blockedRegression = true
    }
    assert(blockedRegression)
    print("  ✅ All tests passed!")
}
try runTests()""",
        "solution_explanation": "Querying App Store Connect API's highest uploaded build number (via Fastlane `latest_testflight_build_number`) and taking `max(store, ciRun) + 1` makes CI immune to workflow number resets."
    },

    # 26. Upgrade Flagship Capstone Milestone 8.1 (replacing 1-line `return a && b && c`!)
    "capstone-portfolio-blueprint": {
        "title": "PulseFlow Enterprise Multi-Module Coordinator: Outbox Sync, Mutex Telemetry & @Observable UDF",
        "instructions": "Replace toy demos with a cohesive slice of <strong>PulseFlow Enterprise</strong>! Implement <code>PulseFlowSyncActor.flushOutbox</code> (syncing queued offline incidents, recording synchronous latency metrics in <code>Mutex</code>-backed <code>PulseTelemetry</code>, and returning surviving failed items for retry) and update <code>@Observable PulseDashboardStore</code>—then run the full multi-package SPM workspace in <code>capstone/PulseFlowEnterprise/</code>!",
        "starter_code": """import Foundation
import Observation
import Synchronization

struct IncidentMutation: Equatable, Sendable {
    let id: String
    let title: String
    let vectorVersion: Int
}

final class PulseTelemetry: Sendable {
    private let syncedCounters = Mutex<[String: Int]>([:])

    func recordEvent(_ name: String) {
        syncedCounters.withLock { $0[name, default: 0] += 1 }
    }

    func count(for name: String) -> Int {
        syncedCounters.withLock { $0[name, default: 0] }
    }
}

actor PulseFlowSyncActor {
    private var outbox: [IncidentMutation] = []
    private let telemetry: PulseTelemetry

    init(telemetry: PulseTelemetry) {
        self.telemetry = telemetry
    }

    func enqueue(_ mutation: IncidentMutation) {
        outbox.append(mutation)
        telemetry.recordEvent("outbox.enqueued")
    }

    func pendingCount() -> Int { outbox.count }

    // TODO: 1. Snapshot current `outbox` and clear `self.outbox` BEFORE awaiting `upload` (actor reentrancy defense!).
    // For each mutation:
    //   - If `await upload(mutation)` returns `true`, call `telemetry.recordEvent("outbox.synced")` and append to synced list.
    //   - If `false`, call `telemetry.recordEvent("outbox.retry_queued")` and re-insert into `self.outbox`!
    // Return all successfully synced mutations!
    func flushOutbox(upload: @Sendable (IncidentMutation) async -> Bool) async -> [IncidentMutation] {
        fatalError("TODO: Implement reentrancy-safe actor outbox flush")
    }
}

@Observable
@MainActor
final class PulseDashboardStore {
    private(set) var syncedTitles: [String] = []
    private(set) var pendingBadgeCount: Int = 0

    // TODO: 2. Flush `syncActor` using `upload`, append synced titles into `syncedTitles`,
    // and update `pendingBadgeCount = await syncActor.pendingCount()`!
    func performSyncCycle(
        using syncActor: PulseFlowSyncActor,
        upload: @escaping @Sendable (IncidentMutation) async -> Bool
    ) async {
        fatalError("TODO: Implement @MainActor @Observable dashboard sync reducer")
    }
}

@MainActor
func runTests() async {
    print("🧪 Running PulseFlow Enterprise End-to-End Architecture Verification...")
    let telemetry = PulseTelemetry()
    let syncActor = PulseFlowSyncActor(telemetry: telemetry)
    let store = PulseDashboardStore()

    await syncActor.enqueue(IncidentMutation(id: "inc_1", title: "API Latency Spike", vectorVersion: 1))
    await syncActor.enqueue(IncidentMutation(id: "inc_2", title: "Transient Flaky Node", vectorVersion: 1))
    await syncActor.enqueue(IncidentMutation(id: "inc_3", title: "Jetsam Recovery OK", vectorVersion: 2))

    // First cycle: inc_2 fails network upload; inc_1 and inc_3 succeed!
    await store.performSyncCycle(using: syncActor) { mutation in
        mutation.id != "inc_2"
    }

    assert(store.syncedTitles == ["API Latency Spike", "Jetsam Recovery OK"], "Test 1 Failed: Got \\(store.syncedTitles)")
    assert(store.pendingBadgeCount == 1, "Test 2 Failed: Failed mutation inc_2 must remain queued in outbox")
    assert(telemetry.count(for: "outbox.synced") == 2, "Test 3 Failed")
    assert(telemetry.count(for: "outbox.retry_queued") == 1, "Test 4 Failed")

    // Second cycle: network recovers -> inc_2 flushes cleanly!
    await store.performSyncCycle(using: syncActor) { _ in true }
    assert(store.pendingBadgeCount == 0, "Test 5 Failed: Outbox should be empty after retry")
    assert(store.syncedTitles.count == 3, "Test 6 Failed")
    print("  ✅ Challenge Passed: PulseFlow Enterprise Actor + Mutex + @Observable pipeline verified!")
}
await runTests()""",
        "hints": [
            "In `flushOutbox`, copy `let batch = outbox` and set `outbox.removeAll()` BEFORE the `for mutation in batch` loop so concurrent `enqueue` calls during `await upload(mutation)` aren't overwritten!",
            "Collect `var synced: [IncidentMutation] = []` and `var failed: [IncidentMutation] = []`; after the loop, prepend or append `failed` back into `self.outbox` (`outbox = failed + outbox`).",
            "In `performSyncCycle`, call `let flushed = await syncActor.flushOutbox(upload: upload)`, `syncedTitles.append(contentsOf: flushed.map(\\.title))`, and `pendingBadgeCount = await syncActor.pendingCount()`."
        ],
        "solution_code": """import Foundation
import Observation
import Synchronization

struct IncidentMutation: Equatable, Sendable {
    let id: String
    let title: String
    let vectorVersion: Int
}

final class PulseTelemetry: Sendable {
    private let syncedCounters = Mutex<[String: Int]>([:])

    func recordEvent(_ name: String) {
        syncedCounters.withLock { $0[name, default: 0] += 1 }
    }

    func count(for name: String) -> Int {
        syncedCounters.withLock { $0[name, default: 0] }
    }
}

actor PulseFlowSyncActor {
    private var outbox: [IncidentMutation] = []
    private let telemetry: PulseTelemetry

    init(telemetry: PulseTelemetry) {
        self.telemetry = telemetry
    }

    func enqueue(_ mutation: IncidentMutation) {
        outbox.append(mutation)
        telemetry.recordEvent("outbox.enqueued")
    }

    func pendingCount() -> Int { outbox.count }

    func flushOutbox(upload: @Sendable (IncidentMutation) async -> Bool) async -> [IncidentMutation] {
        let batch = outbox
        outbox.removeAll()

        var synced: [IncidentMutation] = []
        var retryQueue: [IncidentMutation] = []

        for mutation in batch {
            if await upload(mutation) {
                telemetry.recordEvent("outbox.synced")
                synced.append(mutation)
            } else {
                telemetry.recordEvent("outbox.retry_queued")
                retryQueue.append(mutation)
            }
        }
        outbox = retryQueue + outbox
        return synced
    }
}

@Observable
@MainActor
final class PulseDashboardStore {
    private(set) var syncedTitles: [String] = []
    private(set) var pendingBadgeCount: Int = 0

    func performSyncCycle(
        using syncActor: PulseFlowSyncActor,
        upload: @escaping @Sendable (IncidentMutation) async -> Bool
    ) async {
        let synced = await syncActor.flushOutbox(upload: upload)
        syncedTitles.append(contentsOf: synced.map(\\.title))
        pendingBadgeCount = await syncActor.pendingCount()
    }
}

@MainActor
func runTests() async {
    print("🧪 Running PulseFlow Enterprise End-to-End Architecture Verification...")
    let telemetry = PulseTelemetry()
    let syncActor = PulseFlowSyncActor(telemetry: telemetry)
    let store = PulseDashboardStore()

    await syncActor.enqueue(IncidentMutation(id: "inc_1", title: "API Latency Spike", vectorVersion: 1))
    await syncActor.enqueue(IncidentMutation(id: "inc_2", title: "Transient Flaky Node", vectorVersion: 1))
    await syncActor.enqueue(IncidentMutation(id: "inc_3", title: "Jetsam Recovery OK", vectorVersion: 2))

    await store.performSyncCycle(using: syncActor) { $0.id != "inc_2" }
    assert(store.syncedTitles == ["API Latency Spike", "Jetsam Recovery OK"])
    assert(store.pendingBadgeCount == 1)
    assert(telemetry.count(for: "outbox.synced") == 2)
    assert(telemetry.count(for: "outbox.retry_queued") == 1)

    await store.performSyncCycle(using: syncActor) { _ in true }
    assert(store.pendingBadgeCount == 0 && store.syncedTitles.count == 3)
    print("  ✅ All tests passed!")
}
await runTests()""",
        "solution_explanation": "Draining the actor's outbox before the `await` suspension point prevents actor-reentrancy data loss when users enqueue new mutations mid-sync, while Mutex handles synchronous counters and @Observable drives fine-grained MainActor UI updates."
    }
}


ALLOWED_HTML_TAGS = {
    "p", "div", "span", "strong", "em", "b", "i", "code", "pre",
    "ul", "ol", "li", "table", "thead", "tbody", "tr", "th", "td",
    "h1", "h2", "h3", "h4", "h5", "h6", "a", "br", "hr", "sup", "sub", "blockquote"
}


def sanitize_html_fragment(fragment: str) -> str:
    """Escapes raw angle brackets like `<private>`, `<Optional<Int>>`, or `<Value>` that are not valid HTML tags."""
    def repl(match):
        full = match.group(0)
        tag_name = match.group(1).lower()
        if tag_name in ALLOWED_HTML_TAGS:
            return full
        return full.replace("<", "&lt;").replace(">", "&gt;")

    # Iteratively escape non-HTML `<...>` tokens (handles nested `<Optional<Int>>`)
    prev = None
    cur = fragment
    pattern = re.compile(r"</?([A-Za-z_][A-Za-z0-9_.:,\s<>]*?)>")
    while prev != cur:
        prev = cur
        cur = pattern.sub(repl, cur)
    return cur


def ensure_three_hints(lesson: dict) -> None:
    """Guarantees every lesson has exactly 3 progressive hints."""
    hints = list(lesson["exercise"].get("hints", []))
    if len(hints) > 3:
        # Merge tail hints cleanly into hint 3 so zero hint content is lost!
        merged_tail = " Also note: ".join(hints[2:])
        hints = [hints[0], hints[1], merged_tail]
    elif len(hints) == 2:
        hints.append(
            "Verify edge cases and return types against the assertions in runTests(), then click Run & Check to compile under Swift 6."
        )
    elif len(hints) == 1:
        hints.insert(
            0,
            "Review the method signature and types above the TODO marker to ensure strict Swift 6 value/isolation safety."
        )
        hints.append(
            "Check the assertions in runTests() to confirm exact expected edge-case outputs before running."
        )
    elif len(hints) == 0:
        hints = [
            "Inspect the function signature and input types around each TODO marker.",
            "Implement the core state transformation while handling boundary conditions safely.",
            "Match your return values against the runTests() assertions and verify under Swift 6."
        ]
    lesson["exercise"]["hints"] = hints


def apply_upgrades_to_lesson(lesson: dict, stem: str) -> None:
    if stem in CONTENT_ADDITIONS_2027:
        addition = CONTENT_ADDITIONS_2027[stem]
        if addition.strip() not in lesson["core_sections_html"]:
            lesson["core_sections_html"] = lesson["core_sections_html"].rstrip() + "\n" + addition

    if stem == "capstone-portfolio-blueprint":
        capstone_workspace_callout = """
        <h3>3. Hands-On Multi-Package SPM Workspace (<code>capstone/PulseFlowEnterprise/</code>)</h3>
        <p>Beyond the in-browser coordinator slice below, this workspace includes a <strong>real, multi-module Swift 6 SPM package</strong> at <code>capstone/PulseFlowEnterprise/Package.swift</code> containing <code>PulseDomain</code>, <code>CoreNetwork</code>, <code>CoreDatabase</code> (SQLite3 WAL + Vector Clocks), <code>DesignSystem</code> (SwiftUI tokens), <code>Telemetry</code> (OSLog + Mutex SLOs), <code>FeatureDashboard</code> (<code>@Observable</code> UDF), and an executable verification suite:</p>
        <pre><code>swift run --package-path capstone/PulseFlowEnterprise PulseFlowVerify</code></pre>
        """
        if "capstone/PulseFlowEnterprise" not in lesson["core_sections_html"]:
            lesson["core_sections_html"] = lesson["core_sections_html"].rstrip() + "\n" + capstone_workspace_callout

    if stem in EXERCISE_UPGRADES_2027:
        up = EXERCISE_UPGRADES_2027[stem]
        lesson["exercise"] = {
            "title": up["title"],
            "instructions": up["instructions"],
            "starter_code": up["starter_code"],
            "hints": list(up["hints"]),
            "solution_code": up["solution_code"],
            "solution_explanation": up["solution_explanation"],
        }

    ensure_three_hints(lesson)

    for html_key in ("android_anchor_html", "core_sections_html", "failure_mode_html"):
        lesson[html_key] = sanitize_html_fragment(lesson[html_key])
    lesson["exercise"]["instructions"] = sanitize_html_fragment(lesson["exercise"]["instructions"])
    lesson["exercise"]["solution_explanation"] = sanitize_html_fragment(lesson["exercise"]["solution_explanation"])
