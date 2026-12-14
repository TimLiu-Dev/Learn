# Mobile System Design Resources (2027 Edition)

## Knowledge

- [Google Android Guide to App Architecture](https://developer.android.com/topic/architecture)
  Official standard for Modern Android Architecture. Use for: Unidirectional Data Flow (UDF), UI state production, offline-first Single Source of Truth (SSOT), and modularization boundaries.
- [Android Developers: Adaptive Apps, Window Size Classes & Android 16+ Large Screen Changes](https://developer.android.com/develop/ui/compose/layouts/adaptive)
  Authoritative reference for multi-form-factor design. Use for: Android 16/17 removal of orientation/resizability locks on `sw >= 600dp`, foldable `HALF_OPENED` postures, and `ListDetailPaneScaffold`.
- [Android Developers: Jetpack Navigation 3](https://developer.android.com/guide/navigation/navigation-3)
  2027 Compose-native navigation standard. Use for: user-owned `@Serializable` `NavKey` state-list backstacks, `NavDisplay`, and multi-pane adaptive scene strategies.
- [Kotlin Multiplatform (KMP) & Room Multiplatform Documentation](https://kotlinlang.org/docs/multiplatform.html)
  Official cross-platform sharing guide. Use for: sharing `commonMain` data/domain layers (Room KMP, Ktor, DataStore) while bridging `Flow` cancellation and sealed types to Swift via SKIE.
- [Designing Data-Intensive Applications — Martin Kleppmann](https://dataintensive.net/) & [Local-First Software (Ink & Switch)](https://www.inkandswitch.com/local-first/)
  Foundational distributed systems texts. Use for: client-side replication, CRDTs vs OT, Hybrid Logical Clocks (HLC), and lexicographic fractional indexing.
- [RFC 9000: QUIC — A UDP-Based Multiplexed and Secure Transport](https://www.rfc-editor.org/rfc/rfc9000.html)
  IETF HTTP/3 transport specification. Use for: 0-RTT handshakes, independent stream multiplexing (eliminating TCP Head-of-Line blocking), and Connection ID Wi-Fi/5G migration.
- [Google AI Edge: AICore, ML Kit GenAI APIs & LiteRT-LM](https://ai.google.dev/edge)
  2027 on-device AI stack. Use for: choosing between OS-managed Gemini Nano via AICore/ML Kit GenAI (0 MB APK overhead) and custom INT4 `mmap` SLMs via LiteRT-LM on NPU.
- [Android Developers: Support 16 KB Page Sizes](https://developer.android.com/guide/practices/page-sizes)
  Mandatory 2026/2027 OS kernel memory architecture guide. Use for: NDK ELF alignment, `sysconf(_SC_PAGESIZE)` `mmap` ring buffers, and TLB cold-start acceleration.
- [Android Developers: Baseline Profiles, Startup Profiles & Macrobenchmark](https://developer.android.com/topic/performance/baselineprofiles/overview)
  Client performance engineering reference. Use for: Ahead-Of-Time (AOT) ART compilation, DEX layout optimization, `JankStats` frame-budget tracking, and `reportFullyDrawn()`.
- [Android Security: Keystore, Passkeys (CredentialManager), Google Tink & Play Integrity API](https://developer.android.com/privacy-and-security/keystore)
  2027 zero-trust mobile security stack. Use for: replacing deprecated `EncryptedSharedPreferences` with Proto DataStore + Tink, hardware StrongBox keys, WebAuthn Passkeys, and nonce-bound device attestation.
- [Airbnb Engineering: A Deep Dive into Airbnb's Server-Driven UI System (Ghost Platform)](https://medium.com/airbnb-engineering/a-deep-dive-into-airbnbs-server-driven-ui-system-842244c5f5)
  Industry benchmark for SDUI. Use for: polymorphic component schemas, backward-compatible fallback rendering on older APKs, local SDUI caching, and generic action dispatch.
- [Android Developers: Progress-Centric Notifications (Live Updates), Glance & App Links](https://developer.android.com/develop/ui/views/notifications/live-update)
  System surface integration guides. Use for: real-time lock-screen delivery tracking (`Notification.ProgressStyle` / iOS `ActivityKit`), `GlanceAppWidget`, and verified `assetlinks.json` routing.
- [AndroidX Media3: ExoPlayer, Transformer & MediaSessionService](https://developer.android.com/media/media3)
  End-to-end mobile media stack. Use for: 2-player codec pooling, `SimpleCache` 2-second chunk prefetching, ABR, HEVC hardware transcoding, and background audio ducking.
- [Uber Engineering: Reliable Mobile Logging (`mmap`) & Driver Location Tracking](https://www.uber.com/blog/engineering/)
  Extreme-scale client resilience case studies. Use for: crash-surviving POSIX `mmap` ring buffers, `ActivityTransitionClient` GNSS gating, Kalman filtering, and IMU dead reckoning.
- [Apple Developer Documentation: Swift Concurrency, BGTaskScheduler & ActivityKit](https://developer.apple.com/documentation/)
  Authoritative iOS system references. Use for: cross-platform architectural parity in multi-stack Senior/Staff interviews.

## Wisdom (Communities)

- [Mobile Native Foundation](https://mobilenativefoundation.org/)
  Linux Foundation coalition led by Staff/Principal engineers from Uber, Slack, Airbnb, Robinhood, and Lyft. High-signal discussions on monorepos, SDUI, startup performance, and crash guardrails.
- [Kotlinlang Slack (`#android`, `#coroutines`, `#multiplatform`, `#compose`)](https://kotlinlang.slack.com/)
  Direct practitioner discussions with JetBrains and Google engineers on KMP boundaries, Compose Strong Skipping, and Coroutines edge cases.
- [r/androiddev](https://reddit.com/r/androiddev)
  Active practitioner forum with Google Developer Experts (GDEs) and AOSP engineers debating real-world OEM quirks, Play Integrity, and background work limits.
