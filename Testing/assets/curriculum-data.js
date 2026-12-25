/* ==========================================================================
   Testing course 2027: study order, legend and tool radar.
   The order of lessons below IS the study order. File numbers are not.
     part1   Android testing + Project 1          (0001-0013)
     part1a  Backend testing + Project 1A         (0027-0031)
     part2   Test engineer core, ready to apply   (0032, 0014, 0033, 0015-0018, 0023, 0024, 0022, 0034)
     part3   Toward senior + capstone             (0019-0021, 0025, 0026)
   ========================================================================== */

window.CURRICULUM_DATA = {
  legend: {
    layers: [
      { id: "unit", label: "UNIT", chipClass: "chip-unit", desc: "Milliseconds, on the JVM: one function, ViewModel or rule at a time." },
      { id: "int", label: "INT / CONTRACT", chipClass: "chip-int", desc: "Several real parts together: Room, a fake HTTP server, Spring slices, PostgreSQL in a container, API contracts." },
      { id: "e2e", label: "UI / E2E", chipClass: "chip-e2e", desc: "Through the screen, like a user: Compose, Espresso, Maestro, Appium, Playwright." },
      { id: "nfr", label: "NON-FUNCTIONAL", chipClass: "chip-nfr", desc: "How well it works: speed, load, accessibility, security." },
      { id: "ops", label: "STRATEGY / OPS", chipClass: "chip-ops", desc: "Around the tests: plans, CI, flaky tests, metrics, AI, interviews." }
    ],
    paradigms: [
      { name: "White-Box", meaning: "Testing with full knowledge of source code, branches, loops, coverage, and mutation survival." },
      { name: "Black-Box", meaning: "Testing solely from requirements/specs via Equivalence Partitioning, Boundary Values, Decision Tables, and State Transitions." },
      { name: "Gray-Box", meaning: "Combining black-box flows with internal visibility (intercepting network calls, seeding DBs, inspecting logs/tokens)." },
      { name: "Shift-Left", meaning: "Preventing defects early via testable architecture, TDD, contracts, PR quality gates, and static analysis." },
      { name: "Shift-Right", meaning: "Validating quality in production using synthetic checks, canary releases, feature flags, and crash/ANR telemetry." }
    ]
  },
  toolingRadar: [
    { tool: "JUnit Jupiter (5/6) + Truth, AssertJ or Kotest", category: "Unit tests", status: "CORE", verdict: "Learn first", notes: "JUnit 6 kept the JUnit 5 API and needs Java 17. Android framework tests (Compose rule, Espresso, Hilt) still use JUnit 4, so expect both." },
    { tool: "MockK, fakes and Turbine", category: "Test doubles & Flow", status: "CORE", verdict: "Learn first", notes: "Fakes for things with state, MockK at the edges, Turbine for Flows." },
    { tool: "Compose test APIs v2", category: "Android UI", status: "CORE", verdict: "Learn first", notes: "The v1 rules were deprecated in 2026. v2 queues coroutines, so tests wait explicitly." },
    { tool: "Espresso, UI Automator, Kaspresso", category: "Android UI", status: "CORE", verdict: "Know well", notes: "For View screens, permission dialogs and other apps. Many companies still have View code." },
    { tool: "Roborazzi, Paparazzi, Compose Preview Screenshot Testing", category: "Visual tests", status: "GROWING", verdict: "Pick one", notes: "Compare pictures of screens on the JVM, without an emulator. Google’s standalone preview plugin is being replaced by test suites in the Android Gradle plugin." },
    { tool: "Spring Boot 4 test slices + Testcontainers 2", category: "Backend", status: "CORE", verdict: "Learn first", notes: "Boot 4 moved test annotations into new packages. Many companies still run Boot 3, so know both imports." },
    { tool: "REST Assured and SQL", category: "API automation", status: "CORE", verdict: "Know well", notes: "Common in adverts and take-home tasks. Version 7 (December 2026) needs a separate path engine." },
    { tool: "Pact", category: "Contracts", status: "USEFUL", verdict: "Know when to use", notes: "Worth it when different teams own app and backend. Too much for one small team." },
    { tool: "Playwright (TypeScript)", category: "Web & API E2E", status: "CORE", verdict: "Learn first", notes: "Waits by itself, records traces, and can test APIs." },
    { tool: "Selenium (Java or Kotlin)", category: "Web E2E", status: "ESTABLISHED", verdict: "Know well enough", notes: "Named in about as many adverts as Playwright, mostly for existing suites. You write two tests in shop-tests-kotlin." },
    { tool: "Maestro", category: "Mobile E2E", status: "GROWING", verdict: "Learn", notes: "Short YAML flows, good for a few smoke tests." },
    { tool: "Appium 3/4", category: "Mobile E2E", status: "ESTABLISHED", verdict: "Write two tests", notes: "For large iOS and Android suites and device clouds. Version 2 is old; tutorials often still use it." },
    { tool: "Device farms", category: "CI", status: "CHANGING", verdict: "Plan ahead", notes: "Firebase Test Lab shuts down on 30 September 2027. Google’s replacement is the Developer Device Platform, still in preview. Alternatives: BrowserStack, Sauce Labs, Gradle Managed Devices." },
    { tool: "Macrobenchmark and k6", category: "Speed & load", status: "SPECIALIST", verdict: "Learn in Part 3", notes: "App start and smooth scrolling on the phone; response times under load on the server." },
    { tool: "OWASP MASVS and API Top 10", category: "Security", status: "SPECIALIST", verdict: "Learn in Part 3", notes: "Start with one question: can Bob read Ada’s data?" },
    { tool: "AI for testing, and testing AI", category: "AI", status: "GROWING", verdict: "Use with review", notes: "Agents can write and repair tests. Check that a repaired test did not just stop noticing a real bug." }
  ],
  phases: [
    {
      id: "phase-1",
      part: "part1",
      title: "PART 1 — Phase 1: Foundations & Testable Code",
      subtitle: "Stop guessing test cases, and shape Kotlin code so that it can be tested.",
      targetLevel: "Start here",
      lessons: [
        {
          id: "lesson-01",
          num: "0001",
          title: "Testing Foundations: Error, Defect, Failure, Pyramid vs Trophy & Test Anatomy",
          file: "lessons/0001-testing-foundations-and-test-anatomy.html",
          isBenchmark: true,
          layers: ["unit", "int", "e2e"],
          paradigms: ["White-Box", "Black-Box", "Shift-Left"],
          tools: ["JUnit", "Kotlin", "JS Test Lab"],
          duration: "50 min",
          summary: "Error vs Fault vs Failure, Test Pyramid vs Trophy, AAA & F.I.R.S.T. principles, Test Oracles, and mutation-verified labs."
        },
        {
          id: "lesson-02",
          num: "0002",
          title: "Black-Box Test Design: Equivalence Partitioning, BVA, Decision Tables & State Machines",
          file: "lessons/0002-black-box-test-design.html",
          layers: ["unit", "e2e"],
          paradigms: ["Black-Box"],
          tools: ["Decision Matrices", "Pairwise (PICT)", "BVA"],
          duration: "40 min",
          summary: "Derive a small, strong set of tests from a description: partitions, boundaries, decision tables, state machines and pairwise combinations."
        },
        {
          id: "lesson-03",
          num: "0003",
          title: "White-Box Testing: Coverage (Line, Branch, MC/DC) & Mutation Testing",
          file: "lessons/0003-white-box-coverage-and-mutation.html",
          layers: ["unit"],
          paradigms: ["White-Box"],
          tools: ["JaCoCo", "Kover", "PIT"],
          duration: "40 min",
          summary: "Why high line coverage still ships bugs, what branch coverage adds, and how mutation testing shows whether your tests would notice."
        },
        {
          id: "lesson-04",
          num: "0004",
          title: "Testable Android Architecture: Clean Architecture, DI & Breaking Singletons",
          file: "lessons/0004-testable-android-architecture.html",
          layers: ["unit", "int"],
          paradigms: ["White-Box", "Shift-Left"],
          tools: ["Hilt", "Koin", "Clock/Dispatcher Injection"],
          duration: "45 min",
          summary: "Move clocks, ids, dispatchers and Android Context out of the logic, so it can be tested on the plain JVM."
        }
      ]
    },
    {
      id: "phase-2",
      part: "part1",
      title: "PART 1 — Phase 2: Unit Tests, Test Doubles & Coroutines",
      subtitle: "Fast tests on the JVM that give the same result every time.",
      targetLevel: "Android",
      lessons: [
        {
          id: "lesson-05",
          num: "0005",
          title: "JUnit 5/6 (Jupiter), Lifecycle, Nested Tests & Readable Assertions",
          file: "lessons/0005-junit5-and-fluent-assertions.html",
          layers: ["unit"],
          paradigms: ["White-Box"],
          tools: ["JUnit Jupiter", "Google Truth", "Kotest"],
          duration: "40 min",
          summary: "Parameterized and nested tests, extensions, soft assertions, clear failure messages, and where Android still needs JUnit 4."
        },
        {
          id: "lesson-06",
          num: "0006",
          title: "Test Doubles Deep Dive: Dummy, Stub, Spy, Fake vs Mock (MockK & Anti-Patterns)",
          file: "lessons/0006-test-doubles-and-mockk.html",
          layers: ["unit"],
          paradigms: ["White-Box"],
          tools: ["MockK", "In-Memory Fakes", "Spies"],
          duration: "45 min",
          summary: "When to write a fake, when to use MockK, and how to avoid tests that break on every refactoring."
        },
        {
          id: "lesson-07",
          num: "0007",
          title: "Testing Kotlin Coroutines, Dispatchers, TestScope, StateFlow & Turbine",
          file: "lessons/0007-coroutines-flows-and-turbine.html",
          layers: ["unit", "int"],
          paradigms: ["White-Box"],
          tools: ["kotlinx-coroutines-test", "Turbine", "TestDispatcher"],
          duration: "50 min",
          summary: "Control virtual time with runTest/advanceUntilIdle, test ViewModel StateFlow emissions cleanly, and catch coroutine leaks."
        },
        {
          id: "lesson-08",
          num: "0008",
          title: "TDD (Red-Green-Refactor), BDD & Property-Based Testing",
          file: "lessons/0008-tdd-bdd-and-property-testing.html",
          layers: ["unit"],
          paradigms: ["Black-Box", "White-Box", "Shift-Left"],
          tools: ["Kotest Property", "Given-When-Then", "Invariants"],
          duration: "45 min",
          summary: "Red, green, refactor; Given/When/Then; and checking rules against many generated inputs."
        }
      ]
    },
    {
      id: "phase-3",
      part: "part1",
      title: "PART 1 — Phase 3: Android Integration, Compose UI & Project 1",
      subtitle: "Real databases, network, screens and screenshots, then a complete app to test.",
      targetLevel: "Android",
      lessons: [
        {
          id: "lesson-09",
          num: "0009",
          title: "Android Component Integration: Robolectric, Room, DataStore, Paging & Hilt",
          file: "lessons/0009-android-integration-robolectric-room.html",
          layers: ["int"],
          paradigms: ["Gray-Box"],
          tools: ["Robolectric", "Room Migrations", "DataStore / Paging 3", "WorkManager & Hilt"],
          duration: "60 min",
          summary: "Test SQL queries, Room migrations, DataStore, Paging, Hilt modules and WorkManager with real Android components."
        },
        {
          id: "lesson-10",
          num: "0010",
          title: "API & Network Layer Testing: OkHttp MockWebServer, Retrofit/Ktor & Error Parsing",
          file: "lessons/0010-mockwebserver-and-network-testing.html",
          layers: ["int"],
          paradigms: ["Gray-Box", "Black-Box"],
          tools: ["OkHttp MockWebServer", "Retrofit/Ktor MockEngine", "HTTP 401/429"],
          duration: "45 min",
          summary: "Test token refresh interceptors, HTTP 429 backoff, malformed JSON, timeouts, and pagination without flaky live servers."
        },
        {
          id: "lesson-11",
          num: "0011",
          title: "Jetpack Compose UI Testing: ComposeTestRule, Semantics & TestNavHostController",
          file: "lessons/0011-compose-ui-testing.html",
          layers: ["e2e", "int"],
          paradigms: ["Gray-Box", "Black-Box"],
          tools: ["Compose test rule (v2)", "SemanticsMatcher", "TestNavHostController", "waitUntil"],
          duration: "50 min",
          summary: "Test Compose screens, state hoisting, Navigation routes, lazy lists, and clock-driven animations using accessibility semantics."
        },
        {
          id: "lesson-12",
          num: "0012",
          title: "Visual & Screenshot Regression at JVM Speed (Roborazzi, Paparazzi & Compose Preview)",
          file: "lessons/0012-screenshot-testing-paparazzi-roborazzi.html",
          layers: ["int", "e2e"],
          paradigms: ["Black-Box"],
          tools: ["Roborazzi", "Paparazzi", "Compose Preview Screenshot", "Dark/RTL/Font Matrix"],
          duration: "45 min",
          summary: "Catch clipped text, broken dark mode, and RTL layout regressions in seconds on JVM without booting an emulator."
        },
        {
          id: "project-1",
          num: "0013",
          title: "PROJECT 1: 'PulseCart Android' — Test a Real Android App",
          file: "lessons/0013-project-1-senior-dev-suite.html",
          isProject: true,
          layers: ["unit", "int", "e2e"],
          paradigms: ["White-Box", "Black-Box", "Gray-Box", "Shift-Left"],
          tools: ["Domain + ViewModel", "Room + MockWebServer", "Compose UI + Roborazzi", "Bug hunt"],
          duration: "Project (15-25 hrs)",
          summary: "The app is given and works. You write the tests, then a bug hunt puts real bugs into the app and shows which ones your tests catch."
        }
      ]
    },
    {
      id: "phase-3a",
      part: "part1a",
      title: "PART 1A — Backend Testing With Spring Boot (Java & Kotlin)",
      subtitle: "Starts with a primer for Android developers. Ends with a real order service to test.",
      targetLevel: "Backend",
      lessons: [
        {
          id: "lesson-0027",
          num: "0027",
          title: "Spring Boot for Testers: Primer, Context Caching & @WebMvcTest",
          file: "lessons/0027-spring-boot-unit-and-slices.html",
          layers: ["unit", "int"],
          paradigms: ["White-Box", "Gray-Box"],
          tools: ["JUnit", "@WebMvcTest / MockMvcTester", "@MockitoBean / @MockkBean", "Context cache"],
          duration: "60 min",
          summary: "What controllers, services and beans are, seen from Android. Then test the web layer without starting everything."
        },
        {
          id: "lesson-0028",
          num: "0028",
          title: "Spring Data JPA, Flyway, N+1 Queries, Redis & @ServiceConnection Testcontainers",
          file: "lessons/0028-spring-data-jpa-flyway-testcontainers.html",
          layers: ["int"],
          paradigms: ["Gray-Box"],
          tools: ["@DataJpaTest", "@ServiceConnection", "Postgres & Redis Containers", "Flyway"],
          duration: "50 min",
          summary: "Test real PostgreSQL constraints, Flyway migrations and Redis caching, see through Hibernate’s cache, and catch N+1 queries."
        },
        {
          id: "lesson-0029",
          num: "0029",
          title: "RestClient / WebClient, WireMock, Spring Security JWT, Awaitility & Kafka DLT",
          file: "lessons/0029-spring-webclient-kafka-async.html",
          layers: ["int", "nfr"],
          paradigms: ["Gray-Box", "Black-Box"],
          tools: ["@RestClientTest / WebTestClient", "WireMock", "Security jwt()", "Awaitility & Kafka DLT"],
          duration: "75 min",
          summary: "Test 401 and 403 rules, outgoing HTTP calls, asynchronous work without sleeps, and Kafka messages that keep failing."
        },
        {
          id: "lesson-0030",
          num: "0030",
          title: "Spring Transactions, Optimistic @Version Races, ArchUnit & Contracts",
          file: "lessons/0030-spring-concurrency-transactions-and-perf.html",
          layers: ["int", "nfr"],
          paradigms: ["White-Box", "Gray-Box"],
          tools: ["CountDownLatch", "@Version Optimistic Lock", "ArchUnit", "Pact / OpenAPI"],
          duration: "55 min",
          summary: "See why a rolled-back test can hide bugs, race two buyers for the last item, and guard the architecture with ArchUnit."
        },
        {
          id: "project-1a",
          num: "0031",
          title: "PROJECT 1A: 'PulseOrder Spring Boot' — Test a Real Backend",
          file: "lessons/0031-project-1a-senior-backend-suite.html",
          isProject1A: true,
          layers: ["unit", "int", "nfr"],
          paradigms: ["White-Box", "Black-Box", "Gray-Box", "Shift-Left"],
          tools: ["Domain + PIT", "@WebMvcTest + Security", "PostgreSQL + Flyway", "Concurrency + bug hunt"],
          duration: "Project (15-25 hrs)",
          summary: "A small Spring Boot order service is given. You write its tests, from pricing rules to two customers racing for the last item, and check them with the bug hunt."
        }
      ]
    },
    {
      id: "phase-4",
      part: "part2",
      title: "PART 2 — Phase 4: Test Engineer Core: Plans, Contracts & APIs",
      subtitle: "Skills that turn a developer who tests into a test engineer.",
      targetLevel: "Mid-level job skills",
      lessons: [
        {
          id: "lesson-32",
          num: "0032",
          title: "Test Plans, Exploratory Testing & Bug Reports",
          file: "lessons/0032-test-plans-exploratory-testing-bug-reports.html",
          layers: ["ops"],
          paradigms: ["Black-Box", "Shift-Left"],
          tools: ["One-page plan", "Session charter", "Bug report"],
          duration: "40 min",
          summary: "Decide what to check, find what nobody thought of, and report it so that it gets fixed."
        },
        {
          id: "lesson-14",
          num: "0014",
          title: "Testcontainers & Consumer-Driven Contracts With Pact",
          file: "lessons/0014-testcontainers-and-pact-contracts.html",
          layers: ["int"],
          paradigms: ["Gray-Box", "Shift-Left"],
          tools: ["Testcontainers (Docker)", "Pact", "OpenAPI"],
          duration: "50 min",
          summary: "Run real services in containers, and let the Android app and the backend agree on their API in a contract both sides test."
        },
        {
          id: "lesson-33",
          num: "0033",
          title: "API Test Automation With REST Assured & SQL",
          file: "lessons/0033-api-automation-rest-assured-sql.html",
          layers: ["int"],
          paradigms: ["Black-Box", "Gray-Box"],
          tools: ["REST Assured 7", "JSON Schema", "SQL", "GraphQL basics"],
          duration: "50 min",
          summary: "Test a running backend from outside: status, shape, values, other users’ data, and what really reached the database."
        },
        {
          id: "lesson-15",
          num: "0015",
          title: "Offline-First Sync, Caching Conflicts, Idempotency & Chaos / Fault Injection",
          file: "lessons/0015-offline-sync-and-chaos-testing.html",
          layers: ["int", "e2e"],
          paradigms: ["Gray-Box", "Black-Box"],
          tools: ["Toxiproxy", "Idempotency Keys", "Retry/Conflict Matrix"],
          duration: "45 min",
          summary: "Airplane mode in the middle of checkout, safe retries, stale caches and answers that arrive in the wrong order."
        }
      ]
    },
    {
      id: "phase-5",
      part: "part2",
      title: "PART 2 — Phase 5: End-to-End, Flaky Tests, CI, AI & Interviews",
      subtitle: "Mobile and web end-to-end tests that a team can trust. Start applying at the end of this phase.",
      targetLevel: "Mid-level job skills",
      lessons: [
        {
          id: "lesson-16",
          num: "0016",
          title: "Espresso, UI Automator & Kaspresso: Hybrid Views, Permissions & System Dialogs",
          file: "lessons/0016-espresso-uiautomator-kaspresso.html",
          layers: ["e2e"],
          paradigms: ["Black-Box", "Gray-Box"],
          tools: ["Espresso", "UI Automator", "Kaspresso", "IdlingResource"],
          duration: "45 min",
          summary: "Automate legacy XML screens, runtime OS permission dialogs, WebViews, and cross-app intents cleanly with Kaspresso."
        },
        {
          id: "lesson-17",
          num: "0017",
          title: "Cross-Platform Mobile E2E: Appium 3/4 vs Maestro, and Reading XCUITest",
          file: "lessons/0017-appium-vs-maestro-mobile-e2e.html",
          layers: ["e2e"],
          paradigms: ["Black-Box"],
          tools: ["Maestro YAML", "Appium 3/4 (Kotlin)", "WebdriverIO", "XCUITest"],
          duration: "55 min",
          summary: "Build the same flow in Appium and Maestro, learn when each fits, and read an iOS test."
        },
        {
          id: "lesson-18",
          num: "0018",
          title: "Web & API E2E With Playwright (TypeScript Primer Included)",
          file: "lessons/0018-playwright-web-and-api-e2e.html",
          layers: ["e2e", "int"],
          paradigms: ["Black-Box", "Gray-Box"],
          tools: ["Playwright", "TypeScript", "Trace Viewer", "Selenium"],
          duration: "55 min",
          summary: "Just enough TypeScript for a Kotlin developer, then waiting, locators, logged-in sessions, network control and traces."
        },
        {
          id: "lesson-23",
          num: "0023",
          title: "Fixing Flaky Tests: Seven Causes, Quarantine & Flake Budgets",
          file: "lessons/0023-deflaking-and-determinism-at-scale.html",
          layers: ["ops", "e2e"],
          paradigms: ["Gray-Box", "Shift-Left"],
          tools: ["Android Test Orchestrator", "Data Factories", "Flake Rate SLOs"],
          duration: "45 min",
          summary: "Find the cause of a flaky test instead of retrying it: async races, shared state, time, order, animations and outside services."
        },
        {
          id: "lesson-24",
          num: "0024",
          title: "CI/CD for Tests: GitHub Actions, Sharding & Device Farms",
          file: "lessons/0024-cicd-sharding-and-device-farms.html",
          layers: ["ops"],
          paradigms: ["Shift-Left", "Shift-Right"],
          tools: ["GitHub Actions", "Playwright shards", "Jenkinsfile", "Gradle Managed Devices", "Device farms after Test Lab"],
          duration: "50 min",
          summary: "A pipeline that really runs: fast checks on each pull request, slower ones after merge and at night, with useful reports."
        },
        {
          id: "lesson-22",
          num: "0022",
          title: "Testing AI Features & Using AI Safely as a Tester",
          file: "lessons/0022-ai-testing-and-llm-evals.html",
          layers: ["ops", "nfr"],
          paradigms: ["Black-Box", "Shift-Right"],
          tools: ["LLM evals", "Graders", "Playwright Test Agents", "Mutation check"],
          duration: "45 min",
          summary: "Test features whose answers vary, and review AI-written tests so that they check something real."
        },
        {
          id: "lesson-34",
          num: "0034",
          title: "Interview Practice for Test Engineers",
          file: "lessons/0034-interview-practice-test-engineer.html",
          layers: ["ops"],
          paradigms: ["Black-Box"],
          tools: ["Test design aloud", "Live coding", "CV"],
          duration: "60 min",
          summary: "Practise the rounds, answer questions about older tools honestly, and start applying."
        }
      ]
    },
    {
      id: "phase-6",
      part: "part3",
      title: "PART 3 — Phase 6: Specialist Areas",
      subtitle: "Accessibility, performance and security. Study these while you apply.",
      targetLevel: "Toward senior",
      lessons: [
        {
          id: "lesson-19",
          num: "0019",
          title: "Accessibility Testing: TalkBack, Compose Semantics, Contrast & Axe Audits",
          file: "lessons/0019-accessibility-testing-a11y.html",
          layers: ["nfr", "e2e"],
          paradigms: ["Black-Box", "White-Box"],
          tools: ["AccessibilityChecks", "axe-core + Playwright", "48dp / Contrast"],
          duration: "40 min",
          summary: "Automate WCAG 2.2 contrast, 48dp touch-target checks, screen-reader traversal order, and 200% font scaling gates in CI."
        },
        {
          id: "lesson-20",
          num: "0020",
          title: "Performance, Jank & Load Testing: Macrobenchmark, LeakCanary & Grafana k6",
          file: "lessons/0020-performance-macrobenchmark-and-k6.html",
          layers: ["nfr"],
          paradigms: ["Gray-Box", "Black-Box"],
          tools: ["Jetpack Macrobenchmark", "Baseline Profiles", "LeakCanary", "k6"],
          duration: "50 min",
          summary: "Measure cold start and slow frames, find memory leaks, and load-test an API without fooling yourself about latency."
        },
        {
          id: "lesson-21",
          num: "0021",
          title: "Mobile & API Security Testing: OWASP MASVS, AuthZ/IDOR, Pinning & Deep Links",
          file: "lessons/0021-security-testing-owasp-masvs.html",
          layers: ["nfr", "int"],
          paradigms: ["Black-Box", "Gray-Box"],
          tools: ["OWASP MASVS/MASTG", "JWT/BOLA Checks", "Deep-Link Fuzzing"],
          duration: "50 min",
          summary: "Test exported components, deep links, token storage and, above all, whether one user can reach another user’s data."
        }
      ]
    },
    {
      id: "phase-7",
      part: "part3",
      title: "PART 3 — Phase 7: Strategy & Capstone",
      subtitle: "Bring everything together, and learn what senior engineers do beyond writing tests.",
      targetLevel: "Toward senior",
      lessons: [
        {
          id: "lesson-25",
          num: "0025",
          title: "Toward Senior: Test Strategy, Risk, Metrics & Production Signals",
          file: "lessons/0025-senior-sdet-leadership-and-strategy.html",
          layers: ["ops"],
          paradigms: ["Shift-Left", "Shift-Right"],
          tools: ["Risk Matrices", "DORA Metrics", "OpenTelemetry & Canary Gates"],
          duration: "50 min",
          summary: "Write a one-page strategy, choose tests by risk, use DORA’s five metrics with care, and learn what separates mid-level from senior."
        },
        {
          id: "project-2",
          num: "0026",
          title: "CAPSTONE: 'ShopPulse' — One Quality Pipeline for App, API and Web",
          file: "lessons/0026-project-2-sdet-e2e-capstone.html",
          isCapstone: true,
          layers: ["unit", "int", "e2e", "nfr", "ops"],
          paradigms: ["White-Box", "Black-Box", "Gray-Box", "Shift-Left", "Shift-Right"],
          tools: ["Playwright + axe-core", "Maestro", "k6", "Contract + security tests", "GitHub Actions"],
          duration: "Capstone (20-30 hrs)",
          summary: "Connect both projects: end-to-end, contract, load, accessibility and security tests in one pipeline, plus a written strategy you can defend."
        }
      ]
    }
  ]
};
