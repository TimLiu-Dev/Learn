# 2027 Technical Interviews (Android · Backend · AI-Assisted) — Resources

## Knowledge

- [Article: "Yes, You Can Use AI in Our Interviews. In fact, we insist." — Simon Newton, Canva Engineering](https://www.canva.dev/blog/engineering/yes-you-can-use-ai-in-our-interviews/)
  Primary source explaining why Canva mandates AI tools in technical screens and grades planning, steering, critical code review, and full ownership. Use for: open-AI / BYOE philosophy and L4/L5 rubric framing.
- [Guide: "AI Interview Success: An Interviewer's Inside Guide" — Canva Engineering](https://www.canva.dev/blog/engineering/ai-interview-success-an-interviewers-inside-guide/)
  Detailed breakdown of Planning, Development, and Discussion phases plus common failure modes like uncritically accepting generated code. Use for: live narration habits and post-diff defense.
- [Practice Guide: AI-Enabled Coding Interviews — Hello Interview](https://www.hellointerview.com/practice/ai-coding)
  Breakdown of Meta's 60-minute multi-file CoderPad AI-enabled format (Phase 1 bug fix → Phase 2 feature → Phase 3 scale) and multi-file archetypes (`Schedulr`, `Fileshare`, `LinkLock`, LRU). Use for: 3-phase pacing and multi-file repo drills.
- [Docs: CoderPad AI Assist & Playback — CoderPad Documentation](https://coderpad.io/resources/docs/for-candidates/interview-preparation/)
  Candidate and platform documentation covering multi-file pads, Ask/Plan/Edit workflows, and keystroke/prompt playback visibility. Use for: Prompt Playback hygiene.
- [Official Guide: Jetpack Compose Performance, Stability & Phases — Android Developers](https://developer.android.com/develop/ui/compose/performance)
  Authoritative Google Android reference on Composition → Layout → Drawing phases, Strong Skipping Mode, `@Stable`/`@Immutable`, `derivedStateOf`, and `LazyColumn` keys. Use for: Lesson 25 and Senior Android UI audits.
- [Official Guide: Kotlin Coroutines & Flow Best Practices on Android — Android Developers](https://developer.android.com/kotlin/coroutines/coroutines-best-practices)
  Authoritative guidance on `viewModelScope`, `SupervisorJob`, dispatcher injection, `CancellationException` safety, `repeatOnLifecycle`, and `StateFlow`/`SharedFlow`. Use for: Lessons 13, 26, and Mocks M01–M02.
- [Official Guide: App Architecture, Offline-First & Saved UI State — Android Developers](https://developer.android.com/topic/architecture/data-layer/offline-first)
  Google's canonical architecture reference on Room Single Source of Truth (SSOT), offline mutation synchronization, conflict handling, and `SavedStateHandle` across process death. Use for: Lessons 27, 30, 31, and Mock M08.
- [Official Docs: Jetpack DataStore + Google Tink Encryption (`datastore-tink`) — Android Developers](https://developer.android.com/topic/libraries/architecture/datastore)
  Modern asynchronous, main-safe replacement for deprecated `EncryptedSharedPreferences`, pairing Proto/Preferences DataStore with Tink `AeadSerializer` and Android Keystore. Use for: Lesson 14 and Lesson 27 security audits.

## Wisdom (Communities)

- [interviewing.io](https://interviewing.io/)
  Anonymous live mock interviews (coding + mobile/backend system design) with FAANG engineers, plus public recordings of AI-assisted and senior loops. Use for: pressure-testing live verbal defense once solo mocks `M01–M08` are complete.
- [r/androiddev](https://www.reddit.com/r/androiddev/)
  Active practitioner community of Mid, Senior, and Staff Android engineers discussing real production trade-offs in Compose, Coroutines, KMP, DataStore/Tink, and 2026–2027 mobile hiring loops. Use for: production Android wisdom and architecture gut-checks.
- [r/cscareerquestions](https://www.reddit.com/r/cscareerquestions/)
  Broad engineering community tracking quarter-by-quarter FAANG and mid-tech interview loop shifts (AI-enabled vs. hybrid AI-free rounds). Use for: pre-loop recruiter policy sanity checks.

## Gaps

- Company- and team-specific AI allowances (e.g., Google Gemini Code Comprehension pilot teams vs. classic DSA teams, or agentic BYOE rules) shift each quarter—always run the 6-question recruiter checklist in `./reference/company-matrix.html` before every loop.
- No automated script can grade spoken composure under live interruption; bridge via out-loud Solo Defense Drills in every lesson, pasting mock runs into chat for strict teacher grading, and human mocks on `interviewing.io`.
