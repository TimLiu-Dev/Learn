# Teaching & Workspace Notes

## Learner Profile & Preferences
- **Current Role**: Junior Android Developer (bridges best from mobile/client concepts: OkHttp/Retrofit, Coroutines, Room/SQLite, Gradle, REST/JSON).
- **Target Role**: Mid-level AWS engineer first, then senior, in 2027 (must be job-ready and defensible in interviews).
- **Curriculum Structure**:
  1. `master-plan.html` acts as the Master Legend across the entire curriculum, audited against `roadmap.sh/aws` (showing what is kept, added, and removed/deprioritized).
  2. **Part 1**: What makes a strong Senior Software Engineer (backend, networking, databases, async/distributed systems, containers/observability) + **Part 1 Capstone Project**.
  3. **Part 2**: What is required to become a Senior AWS Engineer (IAM/Orgs, VPC/PrivateLink, Compute, Storage/CDN/DNS, Databases, Serverless/Events, IaC CDK+Terraform, Security/Observability/FinOps/DR) + **Part 2 Ending Resume-Grade Capstone Project**.
- **Lesson Design Requirements (Benchmark = Lesson 0001)**:
  - Self-contained HTML linking shared `./assets/styles.css` and `./assets/lesson-widgets.js`.
  - Clean, Tufte-inspired editorial design (high readability, margin notes, print-friendly).
  - Concise conceptual teaching grounded in primary sources + bridged from Android dev intuition.
  - Runnable code examples and interactive code practice **directly inside the HTML** with real automated test checks, progressive hints, reset, and final answer reveal.
  - Multiple-choice quizzes with **balanced option lengths** (per `SKILL.md` rule: no formatting clues!) and detailed explanations for **why the right answer is right AND why every wrong option is wrong**.
  - Links to `master-plan.html`, `reference/glossary.html`, previous/next lessons, primary source reading, and reminder to ask follow-up questions.

## Working Notes (audit of 2026-12-22)
- **Lesson order differs from file number**: 0015 → 0053 → 0016–0018 → 0054 → 0019–0047 → 0056 → 0048–0052 → 0055. `master-plan.html` is the source of truth; keep footers in sync.
- Shared widgets shuffle quiz options, so never refer to an option by letter or position in a prompt or explanation.
- A lesson completes only with a perfect quiz *and* a lab passed with the learner's own code (pasting the reference solution earns nothing).
- Quiz answers feed `review.html` (1, 3, 7, 21, 60 days). Start sessions by asking about due reviews.
- Real-AWS practice lives in `reference/hands-on-labs.html` and `projects/hands-on-labs`. The CDK, Terraform and Python there were synthesized, validated and unit-tested, but never deployed to a real account.
- AWS facts were checked in December 2026. Recheck prices, quotas and exam versions about every six months.
- **Portfolio structure (learner's choice, 2026-12-22)**: two mid projects plus one senior project that extends the first. Briefs are in `reference/projects.html`. CloudPulse (Capstone 2) is reference only.
- Project 2 ships failing tests and no solution on purpose. Review the learner's code instead of writing it for them.
- Mock interviews and the scoring table are in `reference/mock-interviews.html`. Record each score in a learning record.
