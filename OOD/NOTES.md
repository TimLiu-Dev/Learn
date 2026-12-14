# Teaching Notes & Student Profile

## Target Goal
- **Target Role**: Senior / Staff / Principal Software Engineer (L5 / L6 / E5 / E6 / IC5 / IC6)
- **Target Companies**:
  - Mid-Tech: Stripe, Datadog, Shopify, Airbnb, DoorDash, Figma
  - Big-Tech: Meta, Google, Uber, Netflix, Apple, Amazon
- **Target Interview Year**: 2027 (including AI-assisted refactoring & mid-round requirement pivots)

## Confirmed Language Strategy
1. **Primary**: **Kotlin 2.3** (Default tab across all lessons: `@JvmInline value class`, `data class`, `sealed interface` + `data object`, `ReentrantReadWriteLock`, Coroutine `Mutex`).
2. **Secondary**: **Python 3.14** (Fast-typing fallback: `@dataclass(frozen=True, slots=True)`, PEP 695 generics, `typing.Protocol`, explicit `RLock` safe under PEP 779 free-threaded `no-GIL` builds).
3. **Secondary / Enterprise**: **Java 25 LTS** (Universal Big-Tech standard: `record` compact constructors, `sealed interface` pattern `switch`, `SequencedMap`, Virtual Threads, `ScopedValue`).
4. **Browser Sandbox**: Modern JavaScript (`#private` class fields) running 100% client-side for zero-setup automated verification.

## Pedagogical Conventions (`/teach`)
- **Lesson Granularity**: 15 tightly scoped HTML modules (`lessons/0001-*.html` to `0015-*.html`), each delivering one clear architectural win within working-memory limits.
- **Storage Strength over Fluency**:
  - Every Practice Studio includes both **Guided Scaffold Mode** (`// TODO`) and **Blank Whiteboard Mode** paired with a **45-Minute Interview Timer** (displaying live 5-phase interview pacing).
  - Dedicated interleaved Mock Interview Labs (`0008` Mid-Tech, `0014` Big-Tech) test unprompted pattern selection and 2027 AI-generated code auditing.
  - Quizzes enforce **strictly equal word counts across all 4 options (`A`–`D`)** and balanced `correctIndex` distribution so formatting never leaks the answer.
- **Current Progress State**: Pre-Lesson `0001` (Curriculum audited & upgraded; ready to begin Lesson `0001`).
