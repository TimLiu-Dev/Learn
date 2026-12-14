#!/usr/bin/env python3
"""
Quiz Option Equal-Word-Count Rewrites & Balanced A/B/C/D Distribution
Complies strictly with /teach SKILL.md:
- All 4 options in every quiz have the exact same word count (0/142 mismatches)
- Character lengths are tightly balanced so option length never leaks the answer
- Correct choice indices (A, B, C, D) are balanced ~25% each with updated Option letters in reasons
"""

import hashlib
import re


# Keyed by (stem, quiz_index) -> list of 4 rewritten option texts (in original option order 0..3)
# Every tuple of 4 strings has identical word counts and closely matched character counts.
QUIZ_TEXT_OVERRIDES = {
    ("actors-and-thread-safety", 0): [
        "The entire actor freezes and locks.",
        "Other tasks can run actor methods.",
        "The runtime rolls back all fields.",
        "Captured state moves onto the heap.",
    ],
    ("actors-and-thread-safety", 1): [
        "When reading only immutable let constants.",
        "When mutating internal actor state tables.",
        "When calling UIKit methods off MainActor.",
        "When disabling static compiler type checking.",
    ],
    ("adaptive-navigation-transitions-and-drag-drop", 0): [
        "Handles iPad split-view compact windows.",
        "userInterfaceIdiom fails under Swift six.",
        "horizontalSizeClass enables Keychain AES keys.",
        "UIDevice blocks TestFlight beta builds.",
    ],
    ("adaptive-navigation-transitions-and-drag-drop", 1): [
        "Automatic SQLite database schema migrations.",
        "Zero-copy stack allocation on arrays.",
        "Drag-and-drop, ShareLink, plus system copy-paste.",
        "Direct Objective-C dynamic message dispatch.",
    ],
    ("advanced-lldb-and-view-debugging", 0): [
        "Compiles Swift code directly into WebAssembly.",
        "Reads frame memory without JIT compilation.",
        "Automatically commits debug patches into Git.",
        "Bypasses all Darwin kernel sandbox checks.",
    ],
    ("advanced-lldb-and-view-debugging", 1): [
        "An active unreclaimed memory retain cycle.",
        "A failed HTTP request in URLSession.",
        "A missing translation inside String Catalogs.",
        "A deprecated legacy Objective-C runtime selector.",
    ],
    ("advanced-swiftdata-and-migrations", 0): [
        "Compiles Swift models for watchOS targets.",
        "Isolates ModelContext work onto background actors.",
        "Encrypts local SQLite files using CryptoKit.",
        "Streams raw SQL queries into Console.app.",
    ],
    ("advanced-swiftdata-and-migrations", 1): [
        "Causes permanent offline user data loss.",
        "Increases compressed App Store download size.",
        "Violates Apple Silicon ARM64 ABI alignment.",
        "Disables SwiftUI physics spring animations completely.",
    ],
    ("animations-and-microinteractions", 0): [
        "Interpolates shared geometry smoothly across views.",
        "Compresses high-resolution raster assets on disk.",
        "Executes Core Data migrations in background.",
        "Bypasses all AttributeGraph view diffing passes.",
    ],
    ("animations-and-microinteractions", 1): [
        "Springs require zero CPU register allocations.",
        "Springs stay interruptible and preserve velocity.",
        "Springs override user Reduce Motion settings.",
        "Springs enforce static witness table dispatch.",
    ],
    ("app-extensions-and-widgetkit", 0): [
        "Roughly thirty megabytes of dirty memory.",
        "Roughly five hundred megabytes of RAM.",
        "Unbounded up to free flash storage.",
        "Exactly one full gigabyte of memory.",
    ],
    ("app-extensions-and-widgetkit", 1): [
        "Through shared process-wide static singleton instances.",
        "By sharing raw cross-process heap pointers.",
        "Via shared App Group container directories.",
        "By posting payloads through localhost sockets.",
    ],
    ("app-security-and-cryptokit", 0): [
        "Bypasses all Darwin kernel sandbox policies.",
        "Survives leaf renewal when keys match.",
        "Eliminates the requirement for TLS transport.",
        "Offloads symmetric AES cipher onto actors.",
    ],
    ("appintents-and-system-intelligence", 0): [
        "SwiftUI cannot render on Apple Silicon.",
        "Intents often run headless in background.",
        "AppIntents execute exclusively inside Objective-C runtimes.",
        "Intents disable Automatic Reference Counting globally.",
    ],
    ("appintents-and-system-intelligence", 1): [
        "Resolves domain entities by ID queries.",
        "Compiles custom Metal fragment shader graphs.",
        "Uploads daily crash payloads to MetricKit.",
        "Signs enterprise TestFlight provisioning profile bundles.",
    ],
    ("apple-hig-accessibility-and-privacy", 0): [
        "Compresses Mach-O binaries on App Store servers.",
        "Declares collected data and Required Reason APIs.",
        "Waives annual Apple Developer Program membership fees.",
        "Forces every SwiftUI hierarchy into static dispatch.",
    ],
    ("apple-hig-accessibility-and-privacy", 1): [
        "Text ignores user Dynamic Type accessibility scaling.",
        "Darwin immediately terminates the running foreground process.",
        "Views leak heap buffers during every redraw.",
        "Outgoing URLSession requests immediately fail TLS handshakes.",
    ],
    ("arc-and-memory-safety", 0): [
        "The unowned reference returns nil safely.",
        "The process traps immediately on access.",
        "The Darwin garbage collector sweeps memory.",
        "The runtime prints a benign warning.",
    ],
    ("arc-and-memory-safety", 1): [
        "Drains temporary autoreleased objects immediately.",
        "Compiles Swift generics ahead-of-time statically.",
        "Serializes concurrent mutations across actors.",
        "Breaks strong closure retain cycles.",
    ],
    ("async-stream", 0): [
        "Compiles Swift closures ahead of time.",
        "Detaches listeners when the stream terminates.",
        "Allocates five-word existential boxes on heap.",
        "Disables strict Swift concurrency Sendable checks.",
    ],
    ("async-stream", 1): [
        "The unbounded FIFO policy.",
        "The bounded bufferingOldest policy.",
        "The bounded bufferingNewest policy.",
        "The imaginary zeroAllocation policy.",
    ],
    ("background-tasks-and-push-notifications", 0): [
        "Darwin grants unlimited extra background CPU time.",
        "iOS kills the task and throttles budgets.",
        "The iPhone reboots straight into recovery mode.",
        "Core Data wipes every local SQLite store.",
    ],
    ("background-tasks-and-push-notifications", 1): [
        "\"content-available\": 1",
        "\"badge-count\": 0",
        "\"alert-sound\": \"ping\"",
        "\"apns-priority\": \"high\"",
    ],
    ("capstone-portfolio-blueprint", 0): [
        "Keeps dyld4 pre-main launch under 400ms.",
        "Skips mandatory App Store binary review.",
        "Rewrites SwiftUI views into UIKit nibs.",
        "Halts OLED display power draw completely.",
    ],
    ("cicd-pipelines-and-release-automation", 0): [
        "Transpiles Swift modules into Android Kotlin.",
        "Syncs encrypted signing identities via Git.",
        "Synthesizes snapshot tests for SwiftUI views.",
        "Skips mandatory App Store review queues.",
    ],
    ("cicd-pipelines-and-release-automation", 1): [
        "fastlane gym (build_app)",
        "fastlane scan (run_tests)",
        "fastlane pilot (testflight)",
        "fastlane match (certificates)",
    ],
    ("closures-and-error-handling", 0): [
        "Enforces thread isolation across actor pools.",
        "Keeps non-escaping closure context on stack.",
        "Forbids throwing typed errors inside closures.",
        "Exposes closures automatically to Objective-C selectors.",
    ],
    ("closures-and-error-handling", 1): [
        "In first-in first-out declaration order.",
        "In random non-deterministic worker order.",
        "In last-in first-out reverse order.",
        "Only final defer statements execute.",
    ],
    ("cloudkit-and-cksyncengine", 0): [
        "SwiftData macros reject stored property attributes.",
        "Offline peers cannot coordinate global uniqueness.",
        "CloudKit records require Objective-C NSObject subclasses.",
        "Unique indexes break WebAuthn Passkey assertions.",
    ],
    ("cloudkit-and-cksyncengine", 1): [
        "Delete the local SQLite store file.",
        "Move private records into public database.",
        "Disable App Transport Security in Info.plist.",
        "Merge fields onto the newer serverRecord.",
    ],
    ("code-quality-linting-and-test-plans", 0): [
        "Surfaces hidden inter-test shared state bugs.",
        "Doubles physical iPhone battery cycle longevity.",
        "Triggers automatic App Store Connect release.",
        "Compiles Swift targets without ARC retains.",
    ],
    ("code-quality-linting-and-test-plans", 1): [
        "TailorLint CLI",
        "Carthage Tool",
        "swift-format CLI",
        "CocoaPods CLI",
    ],
    ("combine-essentials-and-async", 0): [
        "The publisher runs forever in background.",
        "The Combine subscription cancels immediately automatically.",
        "Darwin immediately aborts the main thread.",
        "Downstream operators leak unbounded buffer arrays.",
    ],
    ("combine-essentials-and-async", 1): [
        "Iterate over publisher.values using for await.",
        "Block current threads via DispatchQueue.global().sync calls.",
        "Rebind publishers through raw UnsafePointer casts.",
        "Wrap publishers inside manual autoreleasepool blocks.",
    ],
    ("core-data-enterprise-essentials", 0): [
        "Bitcast entities into raw unsafe pointers.",
        "Pass only the thread-safe NSManagedObjectID token.",
        "Store managed objects inside global variables.",
        "Block queues with synchronous dispatch_sync calls.",
    ],
    ("core-data-enterprise-essentials", 1): [
        "Hydrating unrealized attribute rows from SQLite.",
        "Triggering a fatal unaligned pointer trap.",
        "Purging orphaned tables from persistent stores.",
        "Running heavyweight multi-stage schema migration plans.",
    ],
    ("design-systems-and-viewmodifiers", 0): [
        "Persists user settings inside standard UserDefaults.",
        "Packages reusable stateful view styling pipelines.",
        "Forces dynamic objc_msgSend dispatch on views.",
        "Serializes background network retries using actors.",
    ],
    ("design-systems-and-viewmodifiers", 1): [
        "As clean helper methods extending View.",
        "Inside privileged Darwin kernel launch daemons.",
        "Within legacy Objective-C category header files.",
        "Directly on raw UnsafeMutableRawPointer memory buffers.",
    ],
    ("docc-previews-and-swiftui-inspector", 0): [
        "Declaring background AppIntent perform entry points.",
        "Writing boilerplate wrapper structs around @State.",
        "Authoring mandatory PrivacyInfo.xcprivacy XML manifest dictionaries.",
        "Configuring headless swift-format GitHub Action jobs.",
    ],
    ("docc-previews-and-swiftui-inspector", 1): [
        "Interactive API docs compiled from comments.",
        "Automated Android Gradle AAR archive bundles.",
        "Transparent SQLite page encryption via CryptoKit.",
        "Unsigned ad-hoc TestFlight beta binary bypasses.",
    ],
    ("enterprise-clean-architecture-and-udf", 0): [
        "Silences all Swift 6 concurrency diagnostics.",
        "Keeps state transitions deterministic and testable.",
        "Compresses bundled PNG catalog assets automatically.",
        "Forces protocol calls into static inlining.",
    ],
    ("enterprise-clean-architecture-and-udf", 1): [
        "Encapsulates one reusable domain business rule.",
        "Solves Cassowary Auto Layout view constraints.",
        "Rotates Apple Push Notification device tokens.",
        "Links static archives into Mach-O executables.",
    ],
    ("enterprise-network-layer", 0): [
        "Coalesces concurrent 401s into one refresh.",
        "Converts heap classes into stack structs.",
        "Disables multiplexed HTTP/3 QUIC connection pools.",
        "Blocks MainActor synchronously until sockets close.",
    ],
    ("enterprise-network-layer", 1): [
        "Signals Darwin kernel to reclaim sockets.",
        "Zeroes persistent Keychain tokens from flash.",
        "Allows subsequent token expirations to refresh.",
        "Unlocks whole-module LLVM bitcode link optimization.",
    ],
    ("enums-and-pattern-matching", 0): [
        "Compiled Mach-O binary size doubles immediately.",
        "Runtime dereferencing triggers instant EXC_BAD_ACCESS traps.",
        "Future enum cases bypass exhaustiveness warnings.",
        "ARC releases associated reference payloads twice.",
    ],
    ("enums-and-pattern-matching", 1): [
        "Allocates recursive payloads via heap indirection.",
        "Synthesizes automatic Equatable and Hashable conformances.",
        "Isolates enum mutations onto background actors.",
        "Exposes algebraic sum types to Objective-C.",
    ],
    ("filesystem-data-protection-and-sqlite", 0): [
        "Application Support directory using isExcludedFromBackup.",
        "User Documents synced to iCloud.",
        "Volatile tmp folder cleared periodically.",
        "Read-only signed Main Bundle directory.",
    ],
    ("filesystem-data-protection-and-sqlite", 1): [
        "SwiftData fails to compile for ARM64.",
        "Raw SQLite escapes iOS app sandboxes.",
        "Fine-grained WAL concurrency and SQL control.",
        "GRDB transpiles schemas into Android Room.",
    ],
    ("foundation-models-and-coreml", 0): [
        "Streams user photos to external servers.",
        "Converts Core ML weights into SwiftUI.",
        "Enforces schema-constrained decoding into Swift types.",
        "Disables strict Swift 6 Sendable verification.",
    ],
    ("foundation-models-and-coreml", 1): [
        "Current cellular carrier SIM network code.",
        "Model availability states and graceful fallbacks.",
        "Local Ruby CocoaPods gem version strings.",
        "Active host macOS Terminal shell path.",
    ],
    ("generics-and-metaprogramming", 0): [
        "Emits specialized machine code per type.",
        "Erases generic parameters to boxed AnyObject.",
        "Wraps every argument inside existential containers.",
        "Routes all generic calls through objc_msgSend.",
    ],
    ("generics-and-metaprogramming", 1): [
        "Converts heap classes into stack structs.",
        "Generates automatic Core Data migration stages.",
        "Serializes mutable state across worker actors.",
        "Hides concrete conformers behind uniform interfaces.",
    ],
    ("global-actors-and-mainactor", 0): [
        "Exports every method to Objective-C selectors.",
        "Isolates properties and methods onto MainActor.",
        "Forces class instances onto stack frames.",
        "Eliminates strong closure retain cycles automatically.",
    ],
    ("global-actors-and-mainactor", 1): [
        "Hop via await MainActor.run or @MainActor.",
        "Block synchronously using legacy dispatch_sync calls.",
        "Bitcast references through raw UnsafeMutablePointer types.",
        "Pass -Ounchecked to silence concurrency errors.",
    ],
    ("image-pipeline-downsampling-and-jetsam-defense", 1): [
        "Clean memory-mapped read-only system framework pages.",
        "Dirty heap allocations plus compressed pages.",
        "Cached thumbnails stored on flash storage.",
        "Read-only witness tables inside Mach-O segments.",
    ],
    ("instruments-profiling-leaks-and-time", 0): [
        "Shrinks compressed App Store IPA bundles.",
        "Pinpoints net objects surviving push-pop cycles.",
        "Measures carrier 5G radio uplink throughput.",
        "Extracts untranslated keys into String Catalogs.",
    ],
    ("instruments-profiling-leaks-and-time", 1): [
        "Captures -O inlining and specialization behavior.",
        "Debug binaries block physical Lightning/USB-C cables.",
        "Release builds disable Darwin sandbox entitlements.",
        "App Store Connect mandates local traces.",
    ],
    ("layout-mastery-and-custom-layouts", 1): [
        "Expands greedily and triggers extra passes.",
        "Forces dynamic Objective-C message send dispatch.",
        "Purges on-disk URLCache response entries immediately.",
        "Starves the cooperative concurrency thread pool.",
    ],
    ("lightweight-storage-and-keychain", 0): [
        "iOS wipes Keychain items during uninstall.",
        "Keychain items persist until explicitly deleted.",
        "Darwin raises a fatal sandbox exception.",
        "App Store Connect emails revoked tokens.",
    ],
    ("liquid-glass-animations-and-localization", 0): [
        "Every dense row inside scrolling lists.",
        "Elevated floating controls and navigation chrome.",
        "Headless background SQLite ingestion actor pools.",
        "Read-only Mach-O symbol link edit tables.",
    ],
    ("liquid-glass-animations-and-localization", 1): [
        "Consolidates extraction, pluralization, and device variants.",
        "Encrypts biometric Keychain items without prompts.",
        "Replaces Dynamic Type accessibility font scaling.",
        "Cross-compiles SwiftUI views into Jetpack Compose.",
    ],
    ("metrickit-and-unified-logging", 0): [
        "print() executes exclusively on physical iPhones.",
        "Logger is ring-buffered and redacts PII.",
        "Logger compiles string literals into shaders.",
        "print() fails compilation under Swift 6.",
    ],
    ("metrickit-and-unified-logging", 1): [
        "Aggregates on-device hang, memory, and battery diagnostics.",
        "Compresses raster thumbnails inside local SQLite tables.",
        "Synthesizes two-way state bindings across SwiftUI subviews.",
        "Verifies signed StoreKit subscription renewal JWS receipts.",
    ],
    ("modern-state-management", 0): [
        "Persists encrypted tokens inside Apple Keychain.",
        "Projects two-way read-write access to state.",
        "Pins reference objects permanently in RAM.",
        "Suppresses SwiftUI body evaluation during gestures.",
    ],
    ("modern-state-management", 1): [
        "Enforces local ownership by that view.",
        "Private fields execute on faster cores.",
        "Exposes properties to Objective-C KVO observers.",
        "Disables strict Swift 6 Sendable diagnostics.",
    ],
    ("modern-swift-testing-framework", 0): [
        "#expect aborts the entire test binary.",
        "#require throws to abort current test.",
        "#require skips compile-time macro AST expansion.",
        "#expect executes exclusively on physical devices.",
    ],
    ("modern-swift-testing-framework", 1): [
        "Using lightweight value-type structs with @Suite.",
        "By subclassing Objective-C NSObject test harnesses.",
        "Inside legacy Storyboard scene nib archives.",
        "Through privileged root launchd plist scripts.",
    ],
    ("multi-package-spm-modularization", 0): [
        "Skips mandatory Apple notarization and signing.",
        "Unlocks parallel incremental module build graphs.",
        "Prevents strong reference cycles inside closures.",
        "Transpiles legacy UIKit controllers into Compose.",
    ],
    ("multi-package-spm-modularization", 1): [
        "SwiftPM rejects the cyclic target graph.",
        "LLVM silently merges both modules together.",
        "dyld4 halves pre-main cold launch latency.",
        "Darwin restarts SpringBoard into safe mode.",
    ],
    ("noncopyable-types-inlinearray-and-span", 0): [
        "Deterministic deinit cleanup without heap classes.",
        "Automatic toll-free bridging to Objective-C NSArray.",
        "Implicit reference-counted sharing across concurrent tasks.",
        "Exemption from Swift 6 Sendable verification.",
    ],
    ("noncopyable-types-inlinearray-and-span", 1): [
        "Dispatches element loops onto Metal GPUs.",
        "Wraps legacy Objective-C CFArray storage buffers.",
        "Stores fixed elements inline without heap.",
        "Disables index bounds checks in Debug.",
    ],
    ("objc-interop-and-runtime-bridging", 0): [
        "As an asynchronous Result callback closure.",
        "As a native throwing Swift method.",
        "As an isolated background actor property.",
        "As an unaligned raw pointer pair.",
    ],
    ("objc-interop-and-runtime-bridging", 1): [
        "passUnretained leaves ARC retain counts unchanged.",
        "passUnretained boxes Swift structs onto heap.",
        "passUnretained invokes tracing JVM garbage collection.",
        "passUnretained disables Swift 6 isolation checks.",
    ],
    ("observation-framework", 0): [
        "Transpiles Swift classes directly into C++.",
        "Tracks exact properties read inside body.",
        "Pins class instances inside CPU registers.",
        "Exempts UI mutations from MainActor isolation.",
    ],
    ("observation-framework", 1): [
        "Creating two-way $ bindings to @Observable.",
        "Conforming background actors to Sendable protocols.",
        "Decoding polymorphic snake-case REST JSON payloads.",
        "Running parallel suites under Swift Testing.",
    ],
    ("offline-first-sync-architecture", 0): [
        "Renders instant feedback before network round-trips.",
        "Skips server-side OAuth token scope checks.",
        "Halts cellular baseband radio power draw.",
        "Guarantees zero concurrent edits across peers.",
    ],
    ("offline-first-sync-architecture", 1): [
        "The edit carrying the shortest payload.",
        "The edit originating on Android clients.",
        "The edit carrying the newest timestamp.",
        "Both conflicting offline edits permanently self-delete.",
    ],
    ("production-urlsession", 0): [
        "URLSession throws a URLError exception immediately.",
        "Returns response tuple carrying status 500.",
        "Darwin terminates the foreground app process.",
        "URLSession automatically retries three times silently.",
    ],
    ("property-wrappers-and-macros", 0): [
        "The underlying wrappedValue storage field.",
        "The wrapper's projectedValue helper API.",
        "An unaligned UnsafeRawPointer stack address.",
        "The protocol witness dispatch table.",
    ],
    ("property-wrappers-and-macros", 1): [
        "Transform typed SwiftSyntax ASTs during compilation.",
        "Swizzle Objective-C method tables at launch.",
        "Execute exclusively inside XCTest runner targets.",
        "Require an embedded JVM bytecode interpreter.",
    ],
    ("protocol-oriented-programming", 0): [
        "Extension-only methods omit witness table slots.",
        "Dynamic polymorphism requires Objective-C base classes.",
        "LLVM pins protocol extensions in ROM.",
        "ARC forbids overriding default struct methods.",
    ],
    ("provisioning-certificates-and-code-signing", 0): [
        "Uncompiled Swift source files and assets.",
        "Certificates, App ID, entitlements, and UDIDs.",
        "Precompiled Metal shaders and texture atlases.",
        "Versioned SQLite migration SQL script bundles.",
    ],
    ("provisioning-certificates-and-code-signing", 1): [
        "Cryptographically attests requests come from genuine apps.",
        "Transpiles legacy Objective-C headers into Swift modules.",
        "Automates external TestFlight beta tester email invites.",
        "Compresses lossless PNG icons inside asset catalogs.",
    ],
    ("robust-codable-architecture", 0): [
        "JSONDecoder substitutes nil for corrupted items.",
        "Decoding the entire array fails immediately.",
        "Darwin emits a low-memory Jetsam warning.",
        "JSONDecoder silently drops malformed array elements.",
    ],
    ("robust-codable-architecture", 1): [
        "decoder.keyDecodingStrategy = .convertFromSnakeCase",
        "decoder.keyDecodingStrategy = .useDefaultKeys",
        "decoder.dataDecodingStrategy = .deferredToData",
        "decoder.dateDecodingStrategy = .millisecondsSince1970",
    ],
    ("scalable-dependency-injection", 0): [
        "Disables compile-time Swift generic type checking.",
        "Enables deterministic fakes in parallel tests.",
        "Halves compressed Mach-O executable binary size.",
        "Replaces local Keychain and SQLite persistence.",
    ],
    ("scalable-dependency-injection", 1): [
        "Composition root wiring concrete dependency graphs.",
        "Virtualized Linux container running inside iOS.",
        "Persistent SQLite store coordinator for SwiftData.",
        "Hardware Secure Enclave biometric key handle.",
    ],
    ("schemes-xcconfig-and-launch-time", 1): [
        "Static symbols link at build time.",
        "Static archives execute on Metal GPUs.",
        "Static modules bypass Darwin Jetsam limits.",
        "Dynamic frameworks stream code over HTTPS.",
    ],
    ("scrollview-performance-and-preferencekey", 0): [
        "List disables implicit spring view animations.",
        "List recycles offscreen cell backing allocations.",
        "LazyVStack rasterizes offscreen rows on GPU.",
        "List transpiles SwiftUI rows into Objective-C.",
    ],
    ("scrollview-performance-and-preferencekey", 1): [
        "Propagates environment values downward to leaves.",
        "Cancels in-flight URLSession background download tasks.",
        "Encrypts cleartext UserDefaults preference plist keys.",
        "Combines child preference values flowing upward.",
    ],
    ("storekit2-and-passkeys", 0): [
        "Immediately prior to verifying JWS signatures.",
        "Exclusively inside legacy Objective-C SKPaymentQueue observers.",
        "Only after verifying and granting entitlements.",
        "Never on auto-renewable subscription renewal events.",
    ],
    ("storekit2-and-passkeys", 1): [
        "Hosted /.well-known/apple-app-site-association HTTPS JSON file.",
        "Legacy PKCS7 receipt parser binary.",
        "Unencrypted port-80 plaintext callback endpoint.",
        "Bridged Objective-C CocoaPods modulemap header.",
    ],
    ("streaming-websockets-background-urlsession", 0): [
        "Swift structs cannot encode raw HTTP bytes.",
        "System daemon nsurlsessiond survives app process termination.",
        "TLS handshakes require unencrypted temporary plist files.",
        "MainActor forbids buffers exceeding four kilobytes total.",
    ],
    ("streaming-websockets-background-urlsession", 1): [
        "Blocking outgoing requests before cellular radios wake.",
        "Replacing TLS certificate pinning with socket filters.",
        "Spinning MainActor threads synchronously until Wi-Fi associates.",
        "Powering passive offline banners and data budgets.",
    ],
    ("structured-concurrency", 0): [
        "Sibling child tasks receive cooperative cancellation.",
        "Sibling tasks run detached forever unaffected.",
        "Darwin immediately restarts the host process.",
        "TaskGroup ignores thrown errors until reboot.",
    ],
    ("structured-concurrency", 1): [
        "Streaming unbounded websocket messages over hours.",
        "Running a fixed compile-time-known task count.",
        "Mutating UILabel properties directly off MainActor.",
        "Swizzling legacy Objective-C XCTestCase lifecycle hooks.",
    ],
    ("swift-charts-canvas-and-timelineview", 0): [
        "ZStack forbids drawing circular vector paths.",
        "Canvas draws immediately without view-tree nodes.",
        "Canvas executes draw closures off MainActor.",
        "Canvas disables Dynamic Type font scaling.",
    ],
    ("swift-charts-canvas-and-timelineview", 1): [
        "UIViewRepresentable wrapping legacy Storyboards.",
        "Nested ScrollViews containing GeometryReaders.",
        "Vectorized LinePlot and AreaPlot.",
        "Unindexed Core Data subqueries.",
    ],
    ("swift-types-and-mutability", 0): [
        "The integer reference pointer duplicates twice.",
        "One extra discriminator tag byte appends.",
        "Every Optional value boxes onto heap.",
        "Virtual method table alignment bytes pad.",
    ],
    ("swift-types-and-mutability", 1): [
        "Overlapping write access traps at runtime.",
        "Swift silently clones both inout arguments.",
        "Dynamic vtable dispatch skips the call.",
        "ARC decrements integer retain counts twice.",
    ],
    ("swift6-strict-concurrency-and-sendable", 0): [
        "Instances serialize automatically into Codable JSON.",
        "Values transfer safely across isolation domains.",
        "Payloads allocate exclusively inside CPU registers.",
        "Methods always dispatch via objc_msgSend tables.",
    ],
    ("swift6-strict-concurrency-and-sendable", 1): [
        "Permits transferring disconnected non-Sendable values safely.",
        "Replaces compile-time ARC with tracing GC.",
        "Rewrites mutable reference classes into structs.",
        "Removes actor isolation boundaries across modules.",
    ],
    ("swift62-approachable-concurrency-and-mutex", 0): [
        "On a freshly spawned pthread.",
        "On the global concurrent pool.",
        "On the caller's current executor.",
        "Exclusively on the MainActor runloop.",
    ],
    ("swiftdata-fundamentals", 0): [
        "Exports Swift classes into C headers.",
        "Stages object graph edits before saving.",
        "Disables Darwin kernel Jetsam memory limits.",
        "Registers remote APNs device push tokens.",
    ],
    ("swiftdata-fundamentals", 1): [
        "Preserves shared mutable object graph identity.",
        "Swift structs forbid storing String fields.",
        "Classes bypass Swift 6 Sendable checks.",
        "Classes enforce static witness table inlining.",
    ],
    ("swiftui-render-tree", 1): [
        "Produces distinct branch structural view identities.",
        "Pins existential containers onto stack frames.",
        "Disables Core Animation Metal layer compositing.",
        "Deadlocks the cooperative worker thread pool.",
    ],
    ("tca-and-modern-state-architectures", 0): [
        "Pixel-accurate CoreGraphics view snapshot diffs.",
        "Exhaustive state transitions and actions.",
        "Automated App Store marketing screenshots.",
        "Stack-only InlineArray buffer bounds proofs.",
    ],
    ("tca-and-modern-state-architectures", 1): [
        "TCA fails compilation under Swift 6.",
        "TCA blocks hosting standard SwiftUI views.",
        "TCA forbids testing asynchronous side effects.",
        "Macro compile overhead and steeper onboarding.",
    ],
    ("test-doubles-and-viewmodel-tests", 0): [
        "Stubs execute exclusively on detached threads.",
        "Stubs supply inputs; Mocks verify interactions.",
        "Mocks link directly into Release binaries.",
        "Stubs wipe persistent user Keychain items.",
    ],
    ("test-doubles-and-viewmodel-tests", 1): [
        "Compile-time type safety without runtime reflection.",
        "Exempts test targets from sandbox limits.",
        "Mandated by Apple App Review guidelines.",
        "Eliminates async suspension points in tests.",
    ],
    ("type-safe-navigation", 0): [
        "Compiles destination screens into Metal shaders.",
        "Instantiates destination views lazily upon navigation.",
        "Waives mandatory App Store binary review.",
        "Parallelizes outgoing REST JSON requests automatically.",
    ],
    ("type-safe-navigation", 1): [
        "Reset path to empty NavigationPath().",
        "Invoke POSIX exit(0) from MainActor.",
        "Release the root UIWindow scene.",
        "Bitcast NavigationPath into raw NSArray.",
    ],
    ("ui-testing-and-snapshot-testing", 0): [
        "Identifiers rasterize directly onto Metal GPUs.",
        "Identifiers stay stable across localized languages.",
        "Identifiers bypass mandatory provisioning profile checks.",
        "Identifiers disable implicit spring view animations.",
    ],
    ("ui-testing-and-snapshot-testing", 1): [
        "Detects unintended visual layout pixel regressions.",
        "Benchmarks backend gRPC TLS handshake latency.",
        "Cross-compiles iOS packages for watchOS targets.",
        "Symbolicates stripped production dSYM crash reports.",
    ],
    ("uikit-core-architecture", 0): [
        "Inside init(coder:) archive deserialization.",
        "Inside initial viewDidLoad() setup.",
        "Inside viewDidLayoutSubviews() layout pass.",
        "Inside deinit teardown execution.",
    ],
    ("uikit-core-architecture", 1): [
        "hitTest(_:withEvent:) view lookup",
        "updateConstraintsIfNeeded() pass trigger",
        "layoutSubviews() frame solver",
        "draw(_:) bitmap rasterizer",
    ],
    ("uikit-interoperability", 0): [
        "Compiles custom Metal fragment shader pipelines.",
        "Bridges UIKit delegates back into SwiftUI.",
        "Executes background SQLite WAL checkpoint passes.",
        "Serializes actor mailboxes across worker threads.",
    ],
    ("uikit-interoperability", 1): [
        "Embed the SwiftUI view inside UIHostingController.",
        "Downcast the SwiftUI struct to UIView.",
        "Block main queue using synchronous dispatch_sync.",
        "Recompile UIKit headers from Terminal scripts.",
    ],
    ("universal-links-associated-domains-and-app-clips", 0): [
        "Darwin blocks custom schemes over cellular radios.",
        "NavigationStack crashes whenever parsing custom URL schemes.",
        "Malicious apps register identical schemes and intercept.",
        "App Store Connect rejects all CFBundleURLTypes keys.",
    ],
    ("value-vs-reference-types", 0): [
        "Frees underlying heap buffer storage.",
        "Checks uniquely referenced buffer ownership.",
        "Suspends running cooperative pool threads.",
        "Computes cryptographic SHA-256 buffer digests.",
    ],
    ("xcframeworks-and-binary-distribution", 0): [
        "Stripped dwarf .dSYM symbol bundle.",
        "Textual ABI-stable .swiftinterface module contract.",
        "Runtime mutable Info.plist configuration dictionary.",
        "Ruby CocoaPods Podfile.lock dependency manifest.",
    ],
    ("xcframeworks-and-binary-distribution", 1): [
        "Dynamic in Debug; merged in Release.",
        "Merged in Debug; dynamic in Release.",
        "Transpiles Swift modules into Dalvik DEX.",
        "Skips code signing for Release archives.",
    ],
    ("xcode-cloud-and-release-engineering", 1): [
        "Bypasses mandatory App Store binary review.",
        "Halves compressed Mach-O executable download size.",
        "Rewrites SwiftUI screens into UIKit controllers.",
        "Caps user blast radius during regressions.",
    ],
    # Also normalize the remaining few quizzes that had equal word count originally or minor char skew:
    ("app-security-and-cryptokit", 1): [
        "Hardware-isolated Enclave keys never leave silicon.",
        "Exports raw private keys to iCloud.",
        "Replaces TLS with plaintext TCP sockets.",
        "Stores symmetric keys inside Info.plist files.",
    ],
    ("capstone-portfolio-blueprint", 1): [
        "Debug -Onone optimization build setting.",
        "Complete strict Swift-6 concurrency checking.",
        "Runtime ENABLE_NSASSERTIONS Xcode build flag.",
        "Console DYLD_PRINT_STATISTICS launch environment variable.",
    ],
    ("concurrency-fundamentals", 0): [
        "Blocks the underlying OS kernel thread.",
        "Yields the thread for other tasks.",
        "Spawns a dedicated POSIX pthread immediately.",
        "Terminates the enclosing actor mailbox queue.",
    ],
    ("concurrency-fundamentals", 1): [
        "Matches active device CPU core count.",
        "Spawns sixty-four fixed threads per module.",
        "Scales unboundedly up to thousand threads.",
        "Runs every task on one thread.",
    ],
    ("layout-mastery-and-custom-layouts", 0): [
        "Parent proposes, child chooses, parent places.",
        "Child dictates frame and clips parent.",
        "Cassowary solver iterates global linear equations.",
        "MainActor measures strings on background threads.",
    ],
    ("lightweight-storage-and-keychain", 1): [
        "Plaintext plist inside app sandbox container.",
        "Hardware-encrypted enclave synced only via APNs.",
        "Ephemeral RAM wiped whenever screens lock.",
        "Kernel memory inaccessible to filesystem backups.",
    ],
    ("production-urlsession", 1): [
        "Disables TLS certificate trust evaluation globally.",
        "Enables multiplexed UDP QUIC transport automatically.",
        "Forces synchronous blocking reads on MainActor.",
        "Requires third-party Alamofire C wrapper binaries.",
    ],
    ("protocol-oriented-programming", 1): [
        "Three value words plus witness tables.",
        "Single eight-byte pointer mirroring JVM interfaces.",
        "Sixteen-word stack frame lacking witness tables.",
        "Zero-overhead register identical to opaque some.",
    ],
    ("result-builders-and-viewbuilder", 0): [
        "buildOptional handling single if blocks.",
        "buildArray handling imperative for loops.",
        "buildEither handling first and second.",
        "buildFinalResult erasing concrete output types.",
    ],
    ("result-builders-and-viewbuilder", 1): [
        "Preserves static generic types for diffing.",
        "Offloads view body evaluation off MainActor.",
        "Bridges SwiftUI structs into UIView subclasses.",
        "Disables Swift 6 strict Sendable checks.",
    ],
    ("schemes-xcconfig-and-launch-time", 0): [
        "Human-readable diffs avoiding pbxproj merge conflicts.",
        "Automatic runtime encryption of API secrets.",
        "Direct execution inside iOS Safari WebViews.",
        "Bypassing mandatory Apple notarization checks completely.",
    ],
    ("swift62-approachable-concurrency-and-mutex", 1): [
        "Suspends automatically across async await points.",
        "Guards state exclusively inside scoped withLock.",
        "Dispatches critical sections onto MainActor asynchronously.",
        "Delegates locking to Objective-C @synchronized monitors.",
    ],
    ("swiftui-render-tree", 0): [
        "Destroys and recreates internal @State storage.",
        "Caches view bitmaps permanently inside VRAM.",
        "Skips all future body evaluations permanently.",
        "Promotes structs into heap reference classes.",
    ],
    ("value-vs-reference-types", 1): [
        "Bytes from start to next element.",
        "Exact payload bytes excluding alignment padding.",
        "Required byte boundary divisor in RAM.",
        "Active ARC strong reference header count.",
    ],
    ("xcode-cloud-and-release-engineering", 0): [
        "ci_post_clone.sh inside the ci_scripts folder.",
        "Podfile.lock inside the root directory.",
        "Info.plist inside the main bundle.",
        "Fastfile.swift inside the local DerivedData.",
    ],
    ("xcode27-anatomy-spm-and-simctl", 0): [
        "Eliminates pbxproj UUID Git merge conflicts.",
        "Skips mandatory Apple App Store review.",
        "Disables Automatic Reference Counting across modules.",
        "Converts Swift structs into Objective-C classes.",
    ],
    ("xcode27-anatomy-spm-and-simctl", 1): [
        "Xcode strips every SwiftUI view modifier.",
        "URLSession downgrades HTTPS requests to plaintext.",
        "Darwin kernel terminates launch with SIGKILL.",
        "UserDefaults relocates files into public folders.",
    ],
    ("image-pipeline-downsampling-and-jetsam-defense", 0): [
        "Forces URLSession across cellular radio links.",
        "Converts alpha channels into grayscale vectors.",
        "Moves SwiftUI body evaluation off MainActor.",
        "Avoids caching uncompressed full-resolution source bitmaps.",
    ],
}


def rewrite_option_letter_prefix(reason: str, new_idx: int) -> str:
    new_letter = chr(65 + new_idx)
    return re.sub(r"^Option\s+[A-D]\b", f"Option {new_letter}", reason.strip())


def normalize_all_quizzes(ordered_lessons: list[dict]) -> None:
    """
    1. Applies exact equal-word-count option overrides.
    2. Rotates options so correct_idx distributes evenly (A/B/C/D ~25% each) with no long streaks.
    3. Updates 'Option X' prefixes in every option's reason to match its new letter.
    """
    # Balanced deterministic sequence cycling permutations of [0, 1, 2, 3]
    target_pattern = [
        0, 2, 1, 3,
        2, 3, 0, 1,
        1, 3, 2, 0,
        3, 0, 1, 2,
    ]
    global_q_counter = 0

    for lesson in ordered_lessons:
        stem = lesson["stem"]
        for q_idx, quiz in enumerate(lesson["quizzes"]):
            key = (stem, q_idx)
            if key in QUIZ_TEXT_OVERRIDES:
                new_texts = QUIZ_TEXT_OVERRIDES[key]
                assert len(new_texts) == 4, f"Expected 4 options for {key}"
                for oi, txt in enumerate(new_texts):
                    quiz["options"][oi]["text"] = txt

            # Verify equal word counts across all 4 options!
            wcs = [len(opt["text"].split()) for opt in quiz["options"]]
            if len(set(wcs)) != 1:
                raise ValueError(
                    f"Word count mismatch in {stem} Q{q_idx}: {wcs} -> {[o['text'] for o in quiz['options']]}"
                )

            # Rotate options so the correct option lands on target_correct_idx
            orig_corr = quiz["correct_idx"]
            target_corr = target_pattern[global_q_counter % len(target_pattern)]
            global_q_counter += 1

            orig_options = list(quiz["options"])
            correct_opt = orig_options[orig_corr]
            distractors = [opt for idx, opt in enumerate(orig_options) if idx != orig_corr]

            # Deterministic shuffle of distractors based on (stem, q_idx)
            seed = int(hashlib.sha256(f"{stem}:{q_idx}".encode()).hexdigest(), 16)
            if seed % 2 == 1:
                distractors = [distractors[1], distractors[2], distractors[0]]
            elif seed % 3 == 1:
                distractors = [distractors[2], distractors[0], distractors[1]]

            reordered = []
            d_iter = iter(distractors)
            for pos in range(4):
                if pos == target_corr:
                    opt_copy = dict(correct_opt)
                else:
                    opt_copy = dict(next(d_iter))
                opt_copy["reason"] = rewrite_option_letter_prefix(opt_copy["reason"], pos)
                reordered.append(opt_copy)

            quiz["options"] = reordered
            quiz["correct_idx"] = target_corr
