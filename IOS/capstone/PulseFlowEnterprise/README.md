# PulseFlow Enterprise — Multi-Module Swift 6 Capstone Workspace

This is the hands-on multi-package Swift Package Manager workspace backing **Phase 8 (Milestone 8.1)** of the Junior-Android-to-Senior-iOS 2027 curriculum.

## Module Dependency Graph (Zero Cycles, Static Linkage)

```
PulseFlowVerify / AppShell
  └── FeatureDashboard (@MainActor @Observable UDF Store)
        ├── CoreNetwork      (Actor single-flight OAuth2 + zero-buffer SSE decoder)
        ├── CoreDatabase     (SQLite3 WAL prepared statements + custom CoWBuffer)
        ├── DesignSystem     (SwiftUI EnvironmentValues tokens + @resultBuilder DSL)
        ├── Telemetry        (OSLog privacy redaction + Synchronization.Mutex + MetricKit SLOs)
        └── PulseDomain      (Sendable domain entities + causal Vector Clocks)
```

## Build & Run End-to-End Integration Suite

From the root of the learning workspace (`/Users/tl/Documents/Learns/IOS`):

```bash
swift run --package-path capstone/PulseFlowEnterprise PulseFlowVerify
```

Or open `capstone/PulseFlowEnterprise/Package.swift` directly in **Xcode 27** to add SwiftUI `#Preview` views, `.xcstrings` String Catalogs, `WidgetKit` / `AppIntents` targets, and `.xctestplan` matrices as you progress through Phases 1–8.
