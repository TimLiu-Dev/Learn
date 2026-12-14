# Behavioral & 2027 Android Reliability Glossary

Canonical terminology adhered to across all 16 lessons, rubrics, and printable reference sheets in this workspace.

## Behavioral & Leveling Terms

**STAR-T**:
A 5-part technical behavioral storytelling structure — **Situation**, **Task**, **Action**, **Result**, and **Technical Prevention** (the automated CI check, custom lint rule, architectural boundary, or post-mortem standard that prevents the entire class of failure from recurring).
_Avoid_: Generic STAR without systemic prevention, chronological rambling

**2-YoE Credibility Trap (Scope Inflation)**:
The failure mode where an early-career engineer (~2 YoE) claims implausible organizational authority (e.g., "drove a 120-engineer org mandate") instead of demonstrating genuine Senior signals through *scope depth* and *influencing without authority*, triggering Hiring Committee rejection for dishonesty or poor self-awareness.
_Avoid_: Title padding, fake Staff scope

**Influencing Without Authority**:
Driving technical adoption across peers or partner teams using empirical benchmarks, lightweight RFCs, reusable tooling, or codemods rather than managerial mandate or title seniority.
_Avoid_: Pulling rank, escalating minor debates to VPs

**Two-Way Door Decision**:
A reversible technical or product action (such as shipping behind a remote feature flag or 1% canary) where speed of execution and telemetry feedback beat weeks of upfront analysis.
_Avoid_: Reckless cowboy shipping, unflagged one-way gambles

**Guardrail Metric**:
A non-negotiable system health metric (such as crash-free sessions, ANR rate, P99 frame time, or 30-day uninstall rate) that automatically halts an experiment even when top-line engagement or revenue increases.
_Avoid_: Vanity metric, ignoring negative side effects

**Radical Accountability (AI-Native)**:
Owning 100% of the production reliability, concurrency safety, security, and maintainability consequences of every line of code in your PR — regardless of whether a human or an AI coding agent generated the syntax.
_Avoid_: "The AI wrote it", blind autocomplete merging

**Google X-Y-Z Formula**:
A high-signal resume bullet structure: *"Accomplished [X] as measured by [Y], by doing [Z]."*
_Avoid_: Duty-based resume bullets ("Responsible for writing Kotlin code")

## 2027 Android Technical Terms

**TTID / TTFD (Time to Initial Display / Time to Full Display)**:
Android's standard startup latency metrics measuring milliseconds until the first frame renders (`TTID`) and until asynchronous content is interactive (`TTFD`, reported via `reportFullyDrawn()`).
_Avoid_: Vague "app felt faster" startup claims

**Strong Skipping Mode**:
The default Jetpack Compose compiler mode (Kotlin 2.0.20+) that allows composables with unstable parameters (such as standard `List<T>`) to skip recomposition via referential equality (`===`), while stable types skip via structural equality (`.equals()`).
_Avoid_: Claiming primitive `data class` models are unstable

**16 KB Memory Page Size Alignment**:
Google Play's 2027 enforcement requiring all native `.so` libraries in apps targeting Android 15+ to be compiled with 16 KB ELF page alignment so they do not crash with `UnsatisfiedLinkError` on modern 16 KB hardware.
_Avoid_: Assuming third-party native SDKs work unchanged on Android 15/16+

**Hybrid Logical Clock (HLC)**:
A distributed conflict-resolution timestamp combining physical wall-clock time with a monotonic logical counter and node tie-breaker to safely order offline edits despite device clock skew.
_Avoid_: Calling a single client `System.currentTimeMillis()` timestamp a "Vector Clock"
