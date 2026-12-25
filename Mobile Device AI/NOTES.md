# Teaching Notes & Learner Preferences

- **Background**: Junior Android developer targeting 2027 mobile on-device AI jobs.
- **Hardware lab**: MacBook Pro M5 Max (128GB), ROG Flow Z13 (128GB), Samsung Galaxy S25 Ultra (512GB, SM8750 / 12GB RAM).
- **Format preferences**:
  - Interactive HTML lessons using the `/teach` workspace structure (`MISSION.md`, `RESOURCES.md`, `NOTES.md`, `./assets/`, `./reference/`, `./lessons/`).
  - Code examples (Kotlin, Python, C++/JNI, ADB/Shell) + live runnable in-browser JS code practice with automated test checks, progressive hints, and final answer.
  - Multiple-choice quizzes with **balanced option lengths** (no formatting/length clues) and per-option explanations showing *why* the correct answer is right and *why* each wrong option is wrong.
  - **2 capstone projects** (not 3): one **Mid-Level** (*EdgeLens AI*) and one **Senior-Level** (*PocketAgent Runtime*).
  - Reusable shared assets (`./assets/lesson.css`, `./assets/lesson.js`) + printable quick references (`./reference/glossary.html`, `./reference/android-ai-cheatsheet.html`).
- **Goal order**: mid-level job first (steps 1 to 16), then the senior track (steps 17 to 20). Never say that finishing the course makes someone senior.
- **Course structure (rebuilt December 24, 2026)**: file numbers = study order. Lesson IDs are L01 to L18, projects are P1 and P2. Lesson completion needs labs, quiz and project tasks. Reviews are due after 3, 10 and 30 days, or 1 day after a mistake.
- **Practice**: `practice/kotlin` (tests fail at the start, answers with `-Psolution`), `practice/python`, `practice/android` (starter app that grows into Capstone 1), and `practice/agent` (agent with the real Gemma 4 on the Mac).
- **Tested on the Android 14 emulator (December 24, 2026)**: L02, L04, L06 (photo and camera), L07 (chat, Stop, speed), L08 `EvalRun`, L11 (C++ bridge with NDK and CMake), L12 (only the fallback), L13 (word search and embeddings), L16 (JSON with a schema), L17 (both `.pte` files). The language model there was a very small one, not Gemma 4.
- **Tested with the real Gemma 4 E2B on the Mac (CPU, `litertlm-jvm` 0.21.0)**: L07 (chat, Stop and ask again, history), L16 (JSON with a schema, agent loop, firewall against an attack).
- **Not tested**: everything on a real phone, Gemini Nano (L05), microphone and speech (L09), GPU speed, the NPU itself (L12), Gemma 4 on Android (L07), the Qualcomm export (L17), the LiteRT Torch export (L18), a real CI run on GitHub (the file passes `actionlint`). Check these together with the user when they reach the lesson.
- **Pending state**: `learning-records/` is created only after the user finishes practice or tells us what they already know (reading is not learning).
- **Android skills**: not known yet. `WarmupTest` before L04 checks coroutines and Flow. Ask for the result, and for their experience with Compose and CameraX, at L04.
