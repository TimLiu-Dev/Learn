# Teaching Notes & User Preferences

- **User background:** Junior Android Developer on macOS transitioning to Senior Linux Engineer in 2027 (starting Dec 2026).
- **Pedagogical style requested:**
  - Interactive HTML lessons that work offline (`file://`) with zero external runtime dependencies.
  - Runnable code examples directly in the HTML, plus an interactive Vim/Nano modal editor inside the browser terminal.
  - Runnable code practice labs with realistic privilege boundaries (`sudo tee` required for root-owned `/etc`, `/usr`, `/boot` paths), automated checks, progressive hints, and revealable/runnable final answers.
  - Diagnostic multiple-choice quizzes where **every choice** explains why it is correct or why it is wrong — options must stay balanced in word count (<= 3-word spread) and character length (<= 24-char spread) so length never leaks the answer, and auto-completion requires 100% correct quiz answers + 100% passed labs.
  - End-to-end, resume-grade Capstone project (`AegisOps`) with real chaos verification (atomic `nftables`, sandboxed `systemd`, backup/restore SHA-256 parity, and `kill -9` self-healing) suitable for job applications and Senior Linux interviews.
- **2027 technical standards:**
  - Anchor examples and multi-distro guidance in **Ubuntu 24.04 / 26.04 LTS** and **RHEL / Rocky 9–10** (mandatory `cgroups v2`, `jq` + `-j` JSON tooling, `PSI` `/proc/pressure` + `systemd-oomd`, `sudo-rs` & `run0`, Post-Quantum OpenSSH 10 + FIDO2/SSH CA certs, `coredumpctl`, rootless Podman Quadlets with `pasta`, and `bootc` / `systemctl soft-reboot`).
  - Include a local macOS real-kernel VM companion workflow (OrbStack / Lima / Multipass) starting in Lesson 0001.
- **Curriculum pacing & cognitive load:**
  - Keep each lesson tightly scoped (20–35 min, 1–2 core skills) so working memory is respected.
  - Include spaced retrieval warmups with click-to-reveal answer verification starting in Lesson 0002+.
  - Pair lessons with printable `./reference/*.html` cheat sheets and maintain `./reference/glossary.html` consistently across all lessons.
  - Every lesson includes inline external authoritative citations, a primary recommended reading/source, and a prompt to ask follow-up questions.
