# Teacher Notes & Learner Preferences

## Stated Preferences (from initial request)
- Wants end-to-end coverage of AI-assisted tech interviews targeting **mid-level and senior-level** roles at **mid-tech and Big Tech / FAANG** companies in **2027**.
- Every lesson HTML should include:
  - Clear **code examples**
  - **Runnable & auto-checked code practice** directly inside the HTML, with **progressive hints** and a **final answer**
  - **Multiple-choice code quizzes** with detailed explanations of **why the right answer is correct AND why every wrong answer is wrong**
- Wants a **Master Plan HTML** first that serves as the **legend** for the entire curriculum.
- Wants **Lesson 1** built as the **benchmark** for all future lessons.
- Wants a comprehensive **end-to-end capstone project** strong enough to feature on a resume and help land a job.

## Pedagogical Rules (Workspace Standard)
- Aesthetic: Clean, readable Tufte-inspired editorial design (`./assets/styles.css`) with generous whitespace, crisp typography, sidenotes, and printable reference sheets.
- Quizzes: Every MCQ option must have the **exact same word count** (and closely matched character count) with zero formatting clues.
- Reuse: Shared CSS, code lab runner (`code-lab.js`), and quiz engine (`quiz.js`) live in `./assets/` and are linked by every lesson.
- Terminology: Strictly adhere to `./reference/glossary.html`.
## Learner Profile (Confirmed 2026-12-20)
- **Languages:** Kotlin, Java, Python
- **Tracks:** Mobile Android (Kotlin/Coroutines/Compose/Lifecycle) + Spring Boot Backend (Java/Kotlin/JPA/Transactions/Web/Messaging)
- **Levels:** Prepare for **both Mid (L4/E4) and Senior (L5/E5)** portions
- **Extra Request:** Include dedicated **Mock AI Interviews** for practice directly in the Master Plan

## Confirmed Decisions (2026-12-21)
- **Timeline:** Normalized, self-paced (no fixed target date or calendar week pressure).
- **Companies:** Cover all major Big Tech & mid-tech companies in the landscape/playbooks (`./reference/company-matrix.html`).
- **Practice Mode:** Keep HTML interactive JS labs + add real local companion practice repo (`./practice-repo/`).
- **Capstone Backend:** **Java + Spring Boot** primary, with **Kotlin snippets** on the side (+ Android Kotlin/Compose client + Python AI-audit eval harness).
- **Live Mocks:** Solo practice with agent for now; human mocks later.
- **Full Curriculum:** Build out all 24 lessons, 6 Mock AI Interviews (`M01–M06`), reference sheets, capstone guide, and local practice repo.
