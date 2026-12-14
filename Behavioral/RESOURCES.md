# Android Behavioral & Leadership Interview Resources (2027)

## Knowledge

- [Official Guide: _Android App Architecture — UI Layer Events_ — Google Android Developers](https://developer.android.com/topic/architecture/ui-layer/events)
  Canonical guidance on modeling one-time UI events as observable state vs channels to survive configuration changes and process recreation. Use for: Lesson 05 (PR & Architecture Disagreements).
- [Official Guide: _Jetpack Compose Stability & Strong Skipping Mode_ — Google Android Developers](https://developer.android.com/develop/ui/compose/performance/stability/strongskipping)
  Primary reference on how Kotlin 2.0.20+ Strong Skipping Mode compares stable types (`.equals()`) vs unstable interfaces like `List<T>` (`===`), `@Immutable`, and `LazyColumn` keys. Use for: Lesson 11 (Meta Metric & Performance Engineering).
- [Official Docs: _Manage Your App's Memory & ComponentCallbacks2 Deprecations_ — Google Android Developers](https://developer.android.com/topic/performance/memory)
  Documents why `TRIM_MEMORY_RUNNING_*` callbacks stopped firing in Android 14 (API 34) and how to size `LruCache` and respond to `TRIM_MEMORY_UI_HIDDEN` / `TRIM_MEMORY_BACKGROUND`. Use for: Lesson 10 (Google G&L & Global Device Equity).
- [Official Docs: _Support 16 KB Page Sizes (Google Play 2027 Mandate)_ — Google Android Developers](https://developer.android.com/guide/practices/page-sizes)
  Primary specification for native `.so` ELF alignment required by Google Play in 2027 on Android 15+ devices. Use for: Lesson 10 & Lesson 13 (Platform Migrations).
- [Official Docs: _Foreground Service Types & Android 15/16 `dataSync` Timeouts_ — Google Android Developers](https://developer.android.com/about/versions/15/changes/foreground-service-types)
  Details the 6-hour per 24-hour `dataSync` foreground service cap, `Service.onTimeout()`, and `WorkManager` alternatives. Use for: Lesson 06 (Pushing Back on PMs with Platform Constraints).
- [Official Docs: _Baseline Profiles & Macrobenchmark_ — Google Android Developers](https://developer.android.com/topic/performance/baselineprofiles/overview)
  Primary source on AOT compilation profiles for reducing cold startup latency (TTID / TTFD) by 30%+. Use for: Lesson 09 (Amazon Customer Obsession) & Lesson 14 (OmniPulse Capstone).
- [Official Docs: _Kotlin Coroutines Best Practices on Android_ — Google Android Developers](https://developer.android.com/kotlin/coroutines/coroutines-best-practices)
  Covers injected dispatchers, structured concurrency, avoiding `GlobalScope`, and `CancellationException` propagation. Use for: Lesson 02 (Outage Recovery) & Lesson 12 (Auditing AI-Generated Kotlin).
- [Primary Reference: _Amazon's 16 Leadership Principles_ — Amazon Jobs](https://www.amazon.jobs/content/en/our-workplace/leadership-principles)
  Official definitions of all 16 Amazon Leadership Principles evaluated by Hiring Managers and Bar Raisers. Use for: Lesson 09 & Story Matrix mapping.
- [Primary Reference: _How We Hire & Googleyness / Structured Interviewing_ — Google Careers & re:Work](https://www.google.com/about/careers/applications/how-we-hire/)
  Official overview of Google's 4 evaluation pillars: GCA, Role-Related Knowledge, Leadership, and Googleyness. Use for: Lesson 10.
- [Guide: _Tech Interview Handbook — Behavioral Interview Preparation_ — Yangshun Tay](https://www.techinterviewhandbook.org/behavioral-interview/)
  Practitioner-vetted story matrix methodology and company-specific behavioral rubrics for Meta, Google, and Amazon. Use for: Lesson 01 (Core Story Matrix) & Lesson 16 (Reverse-Interviewing).
- [Book / Archive: _StaffEng: Stories & Guides on Influencing Without Authority_ — Will Larson](https://staffeng.com/guides/)
  High-trust primary essays on RFCs, driving multi-team alignment without formal authority, and engineering strategy. Use for: Lesson 07, Lesson 08, and Lesson 13.

## Wisdom (Communities)

- [Kotlinlang Slack — `#android` & `#coroutines` Channels](https://surveys.jetbrains.com/s3/kotlin-slack-sign-up)
  Direct access to JetBrains/Google engineers and senior Android practitioners discussing real production coroutine, Compose, and KMP trade-offs. Use for: stress-testing the technical half (`T`) of your behavioral stories.
- [r/ExperiencedDevs](https://www.reddit.com/r/ExperiencedDevs/)
  High-moderation engineering career community. Use for: calibrating L4 vs L5 behavioral stories, avoiding the 2-YoE credibility trap, and sanity-checking offer negotiations.
- [r/androiddev](https://www.reddit.com/r/androiddev/)
  Active practitioner community covering Android Vitals, Play Console enforcement, AGP/KSP build bottlenecks, and Android interview loops. Use for: real-world Android war stories and 2027 ecosystem shifts.
- [Exponent / Pramp Peer Mock Interviews](https://www.tryexponent.com/practice)
  Live timed behavioral mock sessions with other Big Tech and Mid-Tech software engineers. Use for: practicing spoken 2-minute `STAR-T` delivery under human follow-up pressure after completing Lesson 15.
