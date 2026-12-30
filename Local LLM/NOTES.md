# Notes for the teacher

## Learner
- Junior Android developer (Kotlin). Same goal as in the other courses: a mid-level job in 2027. Both job tracks, AI engineer first. No fixed hours yet.
- Already used oMLX (242 requests before the course), OpenCode and Pi. Do not teach how to install a chat app. No evidence yet of theory: speed, KV cache, quantization.
- Wants: everything end to end, always current, code that runs in the page with checks, hints and an answer, quizzes with a reason for every option, a project for the CV.
- Plain words, short sentences. No promise of a senior title.
- Course `Coding Agent` overlaps in Stage 2. Do not make them learn it twice: ask what they did there.

## Course rules
- `lessons/0001-...html` is the standard for every lesson: puzzle from their own machines, idea, simulator, lab, live lab, quiz, real task, one source.
- `assets/course-map.js` holds order, titles and times. A lesson gets a `file` only when it is written. The h1 must be the same as the title. A lesson that joins later gets a letter (17b, 47b, 51b): never renumber, hundreds of texts name lesson numbers. The plan page calculates all hours and weeks from the map.
- The key of the model server is always in `LLM_KEY` (Z13: `Z13_KEY`), the model name in `LLM_MODEL`. Lessons 5 and 7 set them in `~/.zshrc`. A new program that calls a server must read both.
- Dated facts live only in `current/facts.js`; `assets/show-facts.js` shows them on the pages. "Refresh the current facts" (or "picks") means: follow `current/UPDATE.md`.
- All lessons were written on 2026-12-28 and 29 at the learner's request. Check a lesson's versions and commands again when the learner arrives there. `tools/AUTHORING.md` is the standard.
- Quiz options must have the same number of words. The page shuffles them.
- Pyodide stays on 0.29: newer versions need module workers, which do not start from `file://` in Chrome.
- Stay honest: say what was measured, on which build, and what was not.

## Check after every change
    node tools/check-in-browser.mjs          # labs (starter fails, answer passes), quiz, links, phone width
    node tools/check-in-browser.mjs 0001     # one lesson

## Machine facts (2026-12-28)
- Mac: 40-core GPU, macOS 27.3. GPU limit 107.5 GiB = 115.4 GB (`iogpu.wired_limit_mb` = 0).
- oMLX 0.8.7 from Homebrew, **without native kernels**. Settings: CORS `*`, key check skipped. The learner was told; nothing was changed.
- `python3` is 3.9.6, `python3.11` exists. No docker, uv or gh. OpenCode 1.17.11 and Pi 0.80.6 are old major versions.
- MTP is on by default for most of their MoE models.
- Many of their models are changed versions (heretic, abliterated, distill). Use originals for tests.

## Measured on 2026-12-28 and 29 (practice/01-fit-and-speed/measure.py, medians)
| Model | MTP off, tokens/s | MTP on |
|---|---|---|
| Qwen4-35B-A3B oQ8e | 116.7 | 85 to 267: copying text 260, code 208, poem 118, poem at temperature 1.5 about 100 |
| Mistral 5 Nano (NemoChonk) oQ4e | 73.5 | 141 (105 to 178, two runs) |
| Inkling 2 Mini oQ4e | 84.7 | 115 |
| Qwen3.8-27B 8-bit (Opus-Distill version) | 18.1 | no MTP weights |
| Gemma 4 31B 8-bit | 14.8 | not tested |
| Qwen3.8-Flash-Next oQ4h, lookup table on SSD | not tested | 91 (two runs) |

8,000-token prompt, first token: Qwen4 1.7 and 4.1 s, Gemma 13.1 and 14.9 s.
Gemma 4 31B gets slower with a long prompt: 15 tokens/s after 150 tokens, about 9 after 16,000. The KV cache explains only a small part; the rest is unknown (Lesson 13).
Qwen4 with 1, 2, 4 and 8 requests at once: 107, 118, 154, 186 tokens/s in total (Lesson 17).

## State (2026-12-29)
All 57 lessons (0 to 53, and 17b, 47b, 51b), their practice folders and three projects (starter and solution) are written. An audit on the same day followed the practice steps literally in copies: it added Lessons 0, 17b, 47b and 51b, corrected the times (142 to about 217 hours), and repaired the server key for the pool and the projects. Seven readers who had not written them went through Lessons 1 to 52 as a learner and attacked the programs, and five more read Lessons 1 to 53 in the audit. Lessons 0 and 51b were only tested by their author. Every lab: the starter fails and the answer passes in Chrome. Every practice folder with tests: the starter fails and the solution passes. Project tests: LocalBench 39, agent team 61, platform 95. The platform ran once completely with Qwen4: page, rights, a killed worker, approval.

## Not tested
- Everything on the Z13 and the iPad. Lesson 4 uses published numbers of another owner. The real Safari: all pages pass in Firefox and in WebKit, the engine of Safari, but only as test versions on the Mac.
- Docker images, kind, a running pod, autoscaling, GitHub Actions, vLLM, SGLang, a rented GPU (Lessons 47 to 49, 52). Commands and manifests were checked against the documentation, a linter or an API server. The load tests used a fake GPU server.
- Installers of llama.cpp, Ollama and LM Studio; Tailscale; the admin steps of oMLX in Lesson 5; `brew reinstall omlx --with-grammar`.
- Hugging Face upload. Phoenix with real traces of the learner. Temporal and DBOS (only read).
- Live labs: all 24 were clicked in Chrome from disk with Qwen4 on 29 December, and the results fit the lessons. Other models were not tried this way.
- The learner's own oMLX settings: all tests used a second server on port 8010.
- Hours are estimates by readers, not measured with a learner. When the learner reports real times, correct `minutes` in the map.
- Lesson 47b: nothing ran on several GPUs. Lesson 17b: no NVIDIA card.

## Small samples (the lessons say so; do not repeat these as facts)
- 28 harness comparison: one run. 29 notes: worked in 1 of 6 runs. 31: 5 to 7 runs. 32: one run of 8 questions. 36: 20 runs. 40: 12 easy questions, 3 runs. 41 to 44: one training each, 100 requests written by an AI model; the ranking of the 4-bit files did not repeat.

## Refresh dates
Early April 2027: MCP (next version planned for 30 March), Mistral 5 Nano (still a preview), more Qwen4 models. Before Lesson 47: vLLM and GPU prices. Node 22 ends in April 2027. Python 3.11 gets security fixes until October 2027.

## Goes out of date first
1. Prices: `current/facts.js`. The numbers in the text of Lessons 47 and 51 are dated examples.
2. Picks, versions and prices: `current/facts.js`. The scores in `assets/index-sim.js` and Lesson 18 are a dated example and stay.
3. oMLX 0.8.7 behaviour: strict schemas are not enforced and `tool_choice: required` is ignored in the Homebrew build (Lessons 10, 11, 25). Speeds.
4. Versions: vLLM 0.36.0, SGLang 1.0.1, GuideLLM 0.9.0, KEDA, LangGraph 1.3.6, MCP 2026-07-28 (`mcp==2.4.1`), mlx-lm 0.32.2, mlx-lm-lora 5.10.2, Node 22, image digests and action commits in 48 and 49.
5. Default port of llama.cpp: 9931 now, 8080 in older versions.
6. The job posts that Lesson 53 quotes.

## Careful
- Never edit `research/`: Lessons 23 to 25 use its exact text as test data (`practice/23-document-search/questions.json`).
- The 40 example labels in Lesson 20 are the teacher's opinion.
