# Workspace Curriculum Build & Expansion History

---

## 0003-phases-1-to-3-complete.md

# Phases 1 Through 3 Curriculum Generated & Verified

Completed the generation and verification of all 23 lessons across Phase 1 (Swift Compiler & Memory Internals), Phase 2 (Modern Swift 6 Concurrency & Enterprise Networking), and Phase 3 (High-Performance Declarative UI: SwiftUI & UIKit Interoperability). Each lesson includes an interactive HTML guide, systems-level Kotlin vs Swift Rosetta Stone anchors, interactive quizzes with uniform formatting, and runnable Swift exercise suites verified via `swift` CLI.

## Evidence
- 23 lesson HTML files generated in `./lessons/`.
- 23 runnable Swift practice scripts created and tested under `-module-cache-path /tmp/clang-module-cache` in `./exercises/`.
- 3 systems reference cheatsheets created in `./reference/`.
- Dashboard links updated in `index.html`.

## Implications
- The workspace now contains complete foundational coverage of Swift 6 compiler mechanics, actor isolation, URLSession/Codable networking, and high-performance SwiftUI.
- Next phase to execute is Phase 4: Local Persistence, Caching & Offline-First (SwiftData, VersionedSchema migrations, Core Data, and Keychain security).

---

## 0004-curriculum-complete-senior-ios.md

# Full 8-Phase Senior iOS Curriculum Complete & Verified

Completed the generation and verification of all 43 curriculum units (43 interactive lesson documents, 43 executable Swift exercises with assertion suites, and 7 high-density systems cheatsheets) spanning the full path from Junior Android Developer to Senior iOS Engineer.

## Evidence
- **43 Interactive Lessons** generated in `lessons/` (`0001` through `0043`), complete with Android/Kotlin vs iOS/Swift comparisons, senior-bar anti-patterns, and interactive single-choice quizzes with strict equal-length options.
- **43 Runnable Swift Practice Scripts** created in `exercises/` (`0001` through `0043`), all verified with exit code 0 using the Swift 6 compiler (`swift -module-cache-path /tmp/clang-module-cache practice.swift`).
- **7 Systems Reference Cheatsheets** in `reference/` covering Swift Syntax, Concurrency, SwiftUI Architecture, Persistence, Modularization, Profiling & Debugging, and App Store Ecosystem.
- **Central Navigation Portal** in `index.html` updated with interactive localStorage progress persistence, category filters, and an interactive Android-to-iOS Rosetta Stone lookup.
- **Capstone Specification** for "PulseFlow Enterprise" detailed in Phase 8 (`lessons/0043-capstone-portfolio-showcase.html` and `exercises/0043-capstone-portfolio-showcase/practice.swift`).

## Implications & Next Action
- The complete instructional curriculum is live, self-contained, and runnable offline on macOS.
- Ready for active learner engagement: executing exercises, answering conceptual questions, deep-diving into specific compiler or concurrency topics, or scaffolding the production "PulseFlow Enterprise" capstone multi-module Swift package.

---

## 0005-interactive-curriculum-overhaul.md

# 49-Lesson Senior iOS Curriculum Overhaul with Live In-Browser Swift Playground & Quiz Diagnostics

Comprehensive upgrade of the entire instructional curriculum to 49 full Senior iOS units, equipped with an in-browser live Swift 6 execution playground (`serve.py` + `assets/playground.js`), progressive multi-stage hints, final answer reveals, and deep diagnostic quizzes detailing why the correct answer is right and why every distractor is wrong.

## Evidence
- **49 Interactive Lesson Documents** in `lessons/` (`0001` through `0049`) expanded from 43 to 49 units, filling critical Senior iOS gaps:
  - *Phase 1*: Added Closures, Capture Semantics & Defensive Error Handling (Lesson 1.6), and Swift 6 Macros & Metaprogramming (Lesson 1.8).
  - *Phase 2*: Added Combine Essentials & Swift Concurrency Integration (Lesson 2.7).
  - *Phase 3*: Added UIKit Core Architecture: Lifecycles, Responders & Auto Layout (Lesson 3.8).
  - *Phase 4*: Added App Security: CryptoKit & SSL Certificate Pinning (Lesson 4.2).
  - *Phase 7*: Added App Extensions, WidgetKit, Live Activities & App Groups (Lesson 7.3).
  - *Phase 8*: Complete Capstone Blueprint & Runnable Practice Suite (Milestone 8.1 / Lesson 0049).
- **In-Browser Swift Playground Engine**:
  - `serve.py`: High-performance local Swift 6 compilation daemon (`ThreadingHTTPServer`) with CORS and `/api/run` executing `swift -module-cache-path /tmp/clang-module-cache` with a 12s timeout.
  - `assets/playground.js`: Live editor with Tab indentation support, starter code reset, progressive hints toggle (Hint 1, Hint 2, Hint 3), terminal execution window with styled stdout/stderr, and collapsible Solution/Final Answer reveals.
  - Offline fallback: Static code inspection when viewed via `file://` without the local compilation daemon.
- **Diagnostic Quiz Engine (`assets/quiz.js`)**:
  - Immediate visual feedback on option selection.
  - Full option breakdown table explaining exactly why the correct answer is accurate and why each alternative distractor is incorrect.
- **49 Runnable Verification Test Suites**:
  - All 49 practice solutions in `exercises/` (`0001` through `0049`) verified 100% against the macOS Swift 6 compiler (`swift`) with zero assertion failures.
- **Canonical Systems Glossary**:
  - Created `GLOSSARY.md` and `reference/glossary.html` documenting 30+ core iOS systems terms (AttributeGraph, existential containers, ARC, Jetsam, dyld4, PWT/VWT, Sendable) cross-referenced with Android/JVM equivalents.
- **Central Navigation Portal & Master Plan**:
  - `index.html` updated with 49 lesson cards, updated progress counter (`0 of 49 completed`), link to `reference/glossary.html`, and fresh unticked checkboxes.
  - `MASTER_PLAN.md` synchronized with the exact 49-lesson syllabus and reset progress checklist.

## Implications & Next Action
- The entire learning platform is fully prepared and end-to-end verified before the user begins Lesson 1.1.
- The user can either run the lessons locally in their browser at `http://127.0.0.1:8000/lessons/0001-swift-types-and-mutability.html` (with live compilation) or double-click the HTML files directly.
- The learner can begin Lesson 1.1: The Swift Type System, Mutability & Optionals.

---

## 0006-roadmap-sh-2027-expansion.md

# Expansion Record: `roadmap.sh/ios` Audit & 2027 Senior iOS Frontier (Phase 8 + Phase 9)

Audited the live `roadmap.sh/ios` curriculum against our Junior-Android-to-Senior-iOS transition workspace and expanded the syllabus from 49 to **61 lessons** (Phases 1–9) calibrated for the 2027 iOS engineering bar (Swift 6.3 / Xcode 26 / iOS 26+).

## Decisions & Additions
- **Kept Intact (No Trimming)**: All 48 core lessons in Phases 1–7 remain untouched (`0001`–`0048`), with `0048` linked forward into the new Phase 8 frontier track (`0049`).
- **Added Phase 8 — 2027 Senior iOS Frontier & Platform Expansion (`0049`–`0060`)**:
  - `0049` (Lesson 8.1): Objective-C Interoperability & Legacy Runtime Bridging (`@objc`, `dynamic`, `NSError**`, `Unmanaged<T>`).
  - `0050` (Lesson 8.2): Swift 6.2/6.3 Approachable Concurrency (`nonisolated(nonsending)`, `@concurrent`) & `Synchronization.Mutex`.
  - `0051` (Lesson 8.3): Zero-Copy & Noncopyable Swift (`~Copyable`, `InlineArray`, `Span<T>`).
  - `0052` (Lesson 8.4): The Composable Architecture (TCA) vs. `@Observable` UDF.
  - `0053` (Lesson 8.5): File System Sandboxing, `FileProtectionType`, & Direct SQLite / GRDB.
  - `0054` (Lesson 8.6): `XCFramework`s, Library Evolution (`.swiftinterface`), & Mergeable Libraries.
  - `0055` (Lesson 8.7): Code Quality Gates (`swift-format`, SwiftLint) & Xcode `.xctestplan` Matrices.
  - `0056` (Lesson 8.8): iOS 26 Liquid Glass, `PhaseAnimator`/`KeyframeAnimator`, & `.xcstrings` String Catalogs.
  - `0057` (Lesson 8.9): On-Device AI (`FoundationModels` `@Generable` + `Core ML`).
  - `0058` (Lesson 8.10): `AppIntents`, `AppEntity`, Siri, Spotlight, & System Intelligence.
  - `0059` (Lesson 8.11): `StoreKit 2` JWS Verification & FIDO2 Passkeys.
  - `0060` (Lesson 8.12): Xcode Cloud & Multi-Channel Release Engineering (Phased Rollouts).
- **Moved & Upgraded Capstone (`0061` / Milestone 9.1 / Phase 9)**:
  - Removed obsolete `0049-capstone-portfolio-blueprint` and regenerated Capstone at `0061-capstone-portfolio-blueprint` incorporating the 2027 deliverables.
- **Explicitly Excluded from `roadmap.sh/ios`** (documented in `MISSION.md`): Carthage, CocoaPods authoring, RxSwift, Storyboards/XIBs/IBOutlets, Alamofire, deprecated `NavigationView`, and `Tailor`.

## Verification
- Verified all 12 Phase 8 lessons (`test_phase8_frontier.py`) and all 6 Phase 7 & 9 lessons (`test_phase7_and_8.py`) against `swift` (`Apple Swift version 6.3.3`) with 100% passing assertions.
- Updated `index.html` (`0 of 61 completed`), `MASTER_PLAN.md`, `MISSION.md`, `RESOURCES.md`, `GLOSSARY.md`, `reference/glossary.html`, and added `reference/2027-frontier-cheatsheet.html`.

---

## 0007-roadmap-sh-swiftui-expansion.md

# Expansion Record: `roadmap.sh/swift-ui` Audit & Phase 9 SwiftUI Mastery (67 Lessons Total)

Audited the live `roadmap.sh/swift-ui` node tree against the 61-lesson curriculum and added **6 missing high-ROI SwiftUI & Apple-ecosystem lessons** as **Phase 9** (`0061`–`0066`), moving the flagship Capstone to **Phase 10 / Milestone 10.1 (`0067`)**.

## Additions (Phase 9 — Advanced SwiftUI DSL, Graphics, CloudKit & Tooling)
- `0061` (Lesson 9.1): Result Builders (`@resultBuilder`) & `@ViewBuilder` Mechanics (`buildBlock`, `buildOptional`, `buildEither`, `buildArray`, avoiding `AnyView`).
- `0062` (Lesson 9.2): High-Performance `ScrollView`, Lazy Containers (`List` vs `LazyVStack`) & `PreferenceKey` (`onScrollGeometryChange`, `.visualEffect`).
- `0063` (Lesson 9.3): `Swift Charts`, `Canvas` & 120fps Custom Graphics (vectorized `LinePlot`, `chartXSelection`, immediate-mode `Canvas` + `TimelineView`).
- `0064` (Lesson 9.4): Adaptive Navigation, Custom Transitions & `Transferable` Drag-Drop (`NavigationSplitView`, adaptive `Tab`/`TabSection`, `ViewThatFits`, `Transition` protocol).
- `0065` (Lesson 9.5): First-Party Cloud Sync: `CloudKit` & `CKSyncEngine` (SwiftData + CloudKit schema rules, `serverRecordChanged` merges).
- `0066` (Lesson 9.6): `DocC` Documentation, `#Preview` (`@Previewable`) & SwiftUI Inspector (`swift-docc-plugin`, mocked previews).

## Excluded from `roadmap.sh/swift-ui`
- Server-side Swift (`Vapor`, `Hummingbird`, `MongoKitten`, `SwiftNIO`, `Static Linux SDK`, `Wasm`), legacy pre-Observation wrappers (`@ObservedObject`, `@StateObject`, `@EnvironmentObject`), third-party wrappers (`Alamofire`, `Moya`, `Realm`, `Firebase`, `CocoaLumberjack`), and alternative editors (`VSCode`, `Emacs`, `Neovim`).

## Verification
- Verified all Phase 9 lessons (`test_phase9_swiftui_mastery.py`), Phase 8 lessons (`test_phase8_frontier.py`), and Phase 7 & 10 Capstone (`test_phase7_and_8.py`) against `swift` (`Apple Swift version 6.3.3`) with 100% passing assertions.
- Synchronized `index.html` (`0 of 67 completed`), `MASTER_PLAN.md`, `MISSION.md`, `RESOURCES.md`, `GLOSSARY.md`, `reference/glossary.html`, and `reference/swiftui-architecture-cheatsheet.html`.
