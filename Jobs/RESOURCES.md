# Job Search Mastery Resources (2027 Edition)

## Knowledge

- [Guide: _Tech Interview Handbook_ — Yangshun Tay](https://www.techinterviewhandbook.org/)
  Open-source end-to-end SWE job search, ATS-safe resume blueprint, Grind 75 coding prep, behavioral frameworks, and offer negotiation. Use for: resume structure, FAANG interview loop prep, and negotiation baselines.
- [Book & Newsletter: _The Pragmatic Engineer_ & _The Tech Resume Inside Out_ — Gergely Orosz](https://www.pragmaticengineer.com/)
  Industry-leading analysis of SWE hiring markets, ATS parsing realities, single-column resume engineering, AI-era interview shifts, and referral dynamics. Use for: market context, ATS myths vs. reality, and mid-to-senior career progression.
- [Documentation: _Greenhouse Recruiting — Boolean Search & Hosted Boards_](https://support.greenhouse.io/)
  Primary-source documentation on how Greenhouse indexes candidate text, evaluates `AND`, `OR`, `NOT`, wildcards, and phrase matching, and serves hosted boards across `job-boards.greenhouse.io` and `boards.greenhouse.io`. Use for: Lesson 0001 and Lesson 0007 X-Ray queries.
- [Repo: _SimplifyJobs/New-Grad-Positions_ & Raw `listings.json`](https://github.com/SimplifyJobs/New-Grad-Positions)
  Community-curated SWE job feed with a machine-readable JSON source (`.github/scripts/listings.json` on `dev`) containing `id`, `company_name`, `title`, `category`, `locations`, `url`, `date_posted`, `date_updated`, `active`, `is_visible`, `terms`, and `sponsorship`. Use for: Lesson 0004 automated GitHub feed ingestion and hiring company discovery.
- [Repo: _speedyapply/2027-SWE-College-Jobs_ (`NEW_GRAD_USA.md`)](https://github.com/speedyapply/2027-SWE-College-Jobs/blob/main/NEW_GRAD_USA.md)
  Daily-updated Markdown table of 2027 US SWE roles (plus `NEW_GRAD_INTL.md` and `2027-AI-College-Jobs`) with company (`↳` continuation rows), title, location, salary, link, and posting age. Use for: Lesson 0004 Markdown table parsing and rapid early-career sweeps.
- [Direct-Employer Search Engine: _HiringCafe_ (`hiring.cafe`)](https://hiring.cafe/)
  AI-indexed job search engine scraping direct employer ATS career pages (Greenhouse, Ashby, Lever, Workday, Rippling, Gem) with granular stack (`Kotlin`, `Spring Boot`), YoE, and salary filters and near-zero ghost postings. Use for: Lesson 0007 high-signal 1–3 YoE Mid-Tech discovery.
- [Data & Benchmarks: _Levels.fyi — Engineering Levels & Compensation_](https://www.levels.fyi/)
  Crowdsourced leveling mappings (Google L3/L4/L5, Meta E3/E4/E5, Amazon L4/L5/L6) and compensation breakdowns including vesting schedules. Use for: calibrating the 1 YoE → 2 YoE Mid-Tech → Senior Big Tech ladder and Lesson 0018 offer negotiation.
- [Official Docs: _Android Developers Architecture, Navigation 3 & Baseline Profiles_](https://developer.android.com/topic/architecture)
  Canonical references for modern Kotlin 2.x, Jetpack Compose, state-driven Navigation 3 (`SnapshotStateList`), Hilt, Room offline-first sync, Baseline Profiles (`Macrobenchmark`), and Kotlin Multiplatform (KMP). Use for: Lessons 0003, 0015, 0016, and `SignalApply` Android client.
- [Official Docs: _Spring Boot 4 & Spring Framework 7 Reference_](https://spring.io/projects/spring-boot)
  Canonical guide to Spring Boot 4 on Java 21/25 LTS: `@ServiceConnection` Testcontainers integration, JSpecify null-safety, declarative `@HttpExchange` clients, API versioning, Virtual Threads, and `ProblemDetail` (RFC 9457). Use for: Lessons 0003, 0015, 0016, and `SignalApply` backend.
- [AI Crawling & Browser Frameworks: `Crawl4AI`, `Stagehand`, `browser-use`](https://github.com/unclecode/crawl4ai)
  Open-source Playwright-backed LLM crawling (`unclecode/crawl4ai`), self-healing DOM extraction (`browserbase/stagehand`), and autonomous browser agent loops (`browser-use/browser-use`). Use for: Phase 4 crawler/auto-fill architecture and Lesson 0020 Capstone.
- [Local 128GB Inference: `llama.cpp` (Metal / ROCm HIP) & Apple `MLX`](https://github.com/ggml-org/llama.cpp)
  High-throughput local LLM inference backends: MLX/Metal on Apple M5 Max (128GB, ~614 GB/s) and Linux ROCm/`hipBLASLt` + kernel `ttm.pages_limit` GTT tuning on AMD Ryzen AI Max+ 395 (128GB, ~256 GB/s). Use for: Lesson 0012 zero-marginal-cost JD scoring and resume tailoring.
- [Platform Guides: _Wellfound_, _Y Combinator Work at a Startup_ & _Built In_](https://wellfound.com/)
  Startup and regional scale-up marketplaces with funding stage filters, equity/salary bands, engineering stack metadata, and direct founder/EM access. Use for: Lesson 0006 scale-up channel playbooks.

## Wisdom (Communities)

- [r/androiddev](https://www.reddit.com/r/androiddev/)
  Active community of Android engineers and hiring managers debating Kotlin/Compose/Nav3/KMP portfolios, Play Store vs. GitHub signals, and hiring realities. Use for: real-world critique of Android portfolio repos.
- [r/ExperiencedDevs](https://www.reddit.com/r/ExperiencedDevs/)
  Moderated forum for experienced engineers discussing 2027 AI-assisted interview loops, Spring Boot/backend transitions, recruiter behavior, leveling, and career progression. Use for: Mid-Tech to Senior Big Tech transition wisdom.
- [r/LocalLLaMA](https://www.reddit.com/r/LocalLLaMA/)
  Practitioner community benchmarking MLX on Apple M5 Max and ROCm/`llama.cpp` + Linux TTM GTT tuning on AMD Strix Halo (Ryzen AI Max+ 395) 128GB systems. Use for: optimizing local model speeds (`Qwen3-Coder-Next`, `Qwen3.5-122B-A10B`, `DeepSeek-V4.1-Flash`, `Muse Glimmer 30B`) and quantization choices.

## Gaps

- Canonical public GitHub Markdown aggregators dedicated specifically to **Mid-Level (2–4 YoE) Android & Spring Boot** roles remain sparse compared to New-Grad lists — solved in Lessons 0007, 0011, and 0020 via `HiringCafe` + our custom direct Greenhouse/Lever/Ashby/Rippling ingestion worker.
- Empirical callback-rate tracking comparing frontier-tailored vs. local-80B/122B-tailored resumes across Android vs. Backend variants (to be measured in the `SignalApply` PostgreSQL CRM).
