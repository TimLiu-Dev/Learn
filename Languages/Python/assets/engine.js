/* ==========================================================================
   Python 2027 Senior & AI Backend Engineer Curriculum — Interactive Runtime
   ========================================================================== */

(function () {
  "use strict";

  const STORAGE_KEY = "py2027_progress_v1";
  const CODE_STORAGE_KEY = "py2027_code_v1";
  const THEME_KEY = "py2027_theme_v1";

  // Unvendored stdlib & prebuilt Pyodide packages that require explicit loadPackage
  const PYODIDE_AUTO_PACKAGES = new Set([
    "sqlite3",
    "ssl",
    "hashlib",
    "lzma",
    "decimal",
    "pydantic",
    "pytest",
    "tzdata",
    "micropip",
  ]);
  const loadedPackages = new Set();

  let pyodideInstance = null;
  let pyodidePromise = null;

  /* ---------------- Progress, Code Drafts & Theme Storage ---------------- */
  function loadProgress() {
    try {
      const raw = localStorage.getItem(STORAGE_KEY);
      return raw ? JSON.parse(raw) : { lessons: {} };
    } catch {
      return { lessons: {} };
    }
  }

  function saveProgress(data) {
    try {
      localStorage.setItem(STORAGE_KEY, JSON.stringify(data));
    } catch {
      // Ignore storage quota errors
    }
  }

  function loadCodeDrafts() {
    try {
      const raw = localStorage.getItem(CODE_STORAGE_KEY);
      return raw ? JSON.parse(raw) : {};
    } catch {
      return {};
    }
  }

  function getSavedDraft(boxKey) {
    const drafts = loadCodeDrafts();
    return Object.prototype.hasOwnProperty.call(drafts, boxKey) ? drafts[boxKey] : null;
  }

  function saveDraft(boxKey, code, initialCode) {
    try {
      const drafts = loadCodeDrafts();
      if (code === initialCode) {
        delete drafts[boxKey];
      } else {
        drafts[boxKey] = code;
      }
      localStorage.setItem(CODE_STORAGE_KEY, JSON.stringify(drafts));
    } catch {
      // Ignore storage quota errors
    }
  }

  function clearDraft(boxKey) {
    try {
      const drafts = loadCodeDrafts();
      delete drafts[boxKey];
      localStorage.setItem(CODE_STORAGE_KEY, JSON.stringify(drafts));
    } catch {
      // Ignore storage quota errors
    }
  }

  function getLessonProgress(lessonId) {
    const data = loadProgress();
    if (!data.lessons[lessonId]) {
      data.lessons[lessonId] = { practices: {}, quizzes: {}, completed: false };
    }
    return { data, lesson: data.lessons[lessonId] };
  }

  function initTheme() {
    const saved = localStorage.getItem(THEME_KEY) || "dark";
    document.documentElement.setAttribute("data-theme", saved);
    const btn = document.getElementById("theme-toggle");
    if (btn) {
      btn.textContent = saved === "dark" ? "Light Mode" : "Dark Mode";
      btn.addEventListener("click", () => {
        const current = document.documentElement.getAttribute("data-theme") || "dark";
        const next = current === "dark" ? "light" : "dark";
        document.documentElement.setAttribute("data-theme", next);
        localStorage.setItem(THEME_KEY, next);
        btn.textContent = next === "dark" ? "Light Mode" : "Dark Mode";
      });
    }
  }

  /* ---------------- Pyodide Runtime Loader & Loop Watchdog ---------------- */
  function setRuntimeStatus(state, text) {
    const pill = document.getElementById("runtime-pill");
    const label = document.getElementById("runtime-label");
    if (!pill || !label) return;
    pill.classList.remove("ready", "error");
    if (state === "ready") pill.classList.add("ready");
    if (state === "error") pill.classList.add("error");
    label.textContent = text;
  }

  function detectNeededPackages(codeStr) {
    const needed = [];
    const importRegex = /^\s*(?:import|from)\s+([a-zA-Z0-9_]+)/gm;
    let match;
    while ((match = importRegex.exec(codeStr)) !== null) {
      const rootMod = match[1];
      if (PYODIDE_AUTO_PACKAGES.has(rootMod) && !loadedPackages.has(rootMod)) {
        needed.push(rootMod);
      }
      if (rootMod === "zoneinfo" && !loadedPackages.has("tzdata")) {
        needed.push("tzdata");
      }
    }
    return Array.from(new Set(needed));
  }

  async function ensurePyodide() {
    if (pyodideInstance) return pyodideInstance;
    if (pyodidePromise) return pyodidePromise;

    if (typeof window.loadPyodide !== "function") {
      setRuntimeStatus("error", "Python runtime unavailable (offline?)");
      throw new Error(
        "Pyodide failed to load. Check your internet connection so the browser can fetch Pyodide from jsDelivr CDN."
      );
    }

    setRuntimeStatus("loading", "Loading Python WASM...");
    pyodidePromise = window
      .loadPyodide({
        indexURL: "https://cdn.jsdelivr.net/pyodide/v0.27.6/full/",
      })
      .then((py) => {
        pyodideInstance = py;
        py.runPython(`
import sys, io, json, time, traceback, types
from pyodide.code import eval_code_async

def _py2027_make_watchdog(max_seconds=4.0):
    t0 = time.perf_counter()
    steps = 0
    def _tracer(frame, event, arg):
        nonlocal steps
        steps += 1
        if (steps & 0x3FF) == 0 and (time.perf_counter() - t0) > max_seconds:
            raise TimeoutError(
                f"Execution exceeded {max_seconds:.1f}s limit — check your loop termination condition for an infinite loop."
            )
        return _tracer
    return _tracer

async def _py2027_run_isolated(user_code, tests_json=None):
    main_mod = types.ModuleType("__main__")
    ns = main_mod.__dict__
    old_main = sys.modules.get("__main__")
    sys.modules["__main__"] = main_mod
    buf_out = io.StringIO()
    buf_err = io.StringIO()
    old_out, old_err = sys.stdout, sys.stderr
    old_trace = sys.gettrace()
    use_watchdog = ("cProfile" not in user_code) and ("settrace" not in user_code) and (old_trace is None)
    sys.stdout, sys.stderr = buf_out, buf_err
    error_msg = None
    test_results = []
    t_start = time.perf_counter()

    try:
        if use_watchdog:
            sys.settrace(_py2027_make_watchdog(4.0))
        try:
            await eval_code_async(user_code, globals=ns, locals=ns)
        except SystemExit as e:
            code_val = e.code if e.code is not None else 0
            if code_val not in (0, None):
                error_msg = f"SystemExit: exited with status {code_val}"
        except Exception:
            error_msg = traceback.format_exc()
        finally:
            if use_watchdog:
                sys.settrace(old_trace)
            sys.stdout, sys.stderr = old_out, old_err

        if error_msg is None and tests_json:
            tests = json.loads(tests_json)
            for t in tests:
                t_out = io.StringIO()
                t_err = io.StringIO()
                sys.stdout, sys.stderr = t_out, t_err
                if use_watchdog:
                    sys.settrace(_py2027_make_watchdog(4.0))
                try:
                    await eval_code_async(t["code"], globals=ns, locals=ns)
                    test_results.append({"name": t["name"], "passed": True, "detail": ""})
                except AssertionError as e:
                    detail = str(e) if str(e) else "Assertion failed"
                    test_results.append({"name": t["name"], "passed": False, "detail": detail})
                except (Exception, SystemExit) as e:
                    test_results.append({"name": t["name"], "passed": False, "detail": f"{type(e).__name__}: {e}"})
                finally:
                    if use_watchdog:
                        sys.settrace(old_trace)
                    sys.stdout, sys.stderr = old_out, old_err
    finally:
        if old_main is not None:
            sys.modules["__main__"] = old_main

    elapsed_ms = round((time.perf_counter() - t_start) * 1000.0, 1)
    return json.dumps({
        "stdout": buf_out.getvalue(),
        "stderr": buf_err.getvalue(),
        "error": error_msg,
        "tests": test_results,
        "elapsed_ms": elapsed_ms,
    })
`);
        setRuntimeStatus("ready", "Python WASM Ready");
        return py;
      })
      .catch((err) => {
        pyodidePromise = null;
        setRuntimeStatus("error", "Python load failed");
        throw err;
      });

    return pyodidePromise;
  }

  async function ensurePackagesForCode(py, userCode, tests) {
    const combined = [
      userCode,
      ...(tests || []).map((t) => t.code || ""),
    ].join("\n");

    const explicitPkgs = detectNeededPackages(combined);
    if (explicitPkgs.length > 0) {
      setRuntimeStatus("loading", `Loading ${explicitPkgs.join(", ")}...`);
      for (const pkg of explicitPkgs) {
        try {
          await py.loadPackage(pkg);
          loadedPackages.add(pkg);
        } catch {
          // Try micropip fallback for pure-Python wheels like tzdata
          try {
            await py.loadPackage("micropip");
            const micropip = py.pyimport("micropip");
            await micropip.install(pkg);
            loadedPackages.add(pkg);
          } catch {
            // Leave to runtime import handling if unavailable
          }
        }
      }
      setRuntimeStatus("ready", "Python WASM Ready");
    }

    if (typeof py.loadPackagesFromImports === "function") {
      try {
        await py.loadPackagesFromImports(combined);
      } catch {
        // Non-fatal if an internal/simulated import name is used
      }
    }
  }

  async function runPythonIsolated(userCode, tests) {
    const py = await ensurePyodide();
    await ensurePackagesForCode(py, userCode, tests);
    const runner = py.globals.get("_py2027_run_isolated");
    const testsJson = tests ? JSON.stringify(tests) : null;
    const rawResult = await runner(userCode, testsJson);
    return JSON.parse(rawResult);
  }

  /* ---------------- Code Editor Ergonomics ---------------- */
  function attachEditorShortcuts(textarea, onRun, onCheck) {
    textarea.addEventListener("keydown", (e) => {
      if (e.key === "Tab") {
        e.preventDefault();
        const start = textarea.selectionStart;
        const end = textarea.selectionEnd;
        const val = textarea.value;
        textarea.value = val.slice(0, start) + "    " + val.slice(end);
        textarea.selectionStart = textarea.selectionEnd = start + 4;
        textarea.dispatchEvent(new Event("input", { bubbles: true }));
      } else if ((e.metaKey || e.ctrlKey) && e.key === "Enter") {
        e.preventDefault();
        if (e.shiftKey && onCheck) {
          onCheck();
        } else if (onRun) {
          onRun();
        }
      }
    });
  }

  /* ---------------- Static Code Copy Buttons ---------------- */
  function initStaticCopyButtons() {
    const pres = document.querySelectorAll(".callout pre, .ref-grid pre, .card pre, article > section > pre");
    pres.forEach((pre) => {
      if (pre.closest(".code-box") || pre.closest(".quiz-code")) return;
      const wrapper = document.createElement("div");
      wrapper.className = "pre-copy-wrap";
      pre.parentNode.insertBefore(wrapper, pre);
      wrapper.appendChild(pre);

      const btn = document.createElement("button");
      btn.type = "button";
      btn.className = "btn-copy-code no-print";
      btn.textContent = "Copy";
      btn.addEventListener("click", async () => {
        try {
          await navigator.clipboard.writeText(pre.textContent || "");
          btn.textContent = "Copied ✓";
          setTimeout(() => {
            btn.textContent = "Copy";
          }, 1400);
        } catch {
          btn.textContent = "Press Cmd/Ctrl+C";
        }
      });
      wrapper.appendChild(btn);
    });
  }

  /* ---------------- Render & Bind Lesson Playground & Practices ---------------- */
  function updateLessonProgressUI(lessonId) {
    const lessonData = window.LESSON_DATA;
    if (!lessonData) return;

    const { data, lesson } = getLessonProgress(lessonId);
    const totalPractices = Object.keys(lessonData.practices || {}).length;
    const solvedPractices = Object.keys(lessonData.practices || {}).filter(
      (id) => lesson.practices[id]
    ).length;

    const totalQuizzes = (lessonData.quizzes || []).length;
    const correctQuizzes = (lessonData.quizzes || []).filter(
      (q) => lesson.quizzes[q.id] && lesson.quizzes[q.id].correct
    ).length;

    const totalItems = totalPractices + totalQuizzes;
    const completedItems = solvedPractices + correctQuizzes;
    const pct = totalItems > 0 ? Math.round((completedItems / totalItems) * 100) : 0;

    const nowComplete = totalItems > 0 && completedItems === totalItems;
    if (lesson.completed !== nowComplete) {
      lesson.completed = nowComplete;
      saveProgress(data);
    }

    const fill = document.getElementById("lesson-progress-fill");
    const text = document.getElementById("lesson-progress-text");
    const stats = document.getElementById("lesson-progress-stats");
    if (fill) fill.style.width = `${pct}%`;
    if (text) text.textContent = `${pct}%`;
    if (stats) {
      stats.textContent = `Practices: ${solvedPractices}/${totalPractices} · Quizzes: ${correctQuizzes}/${totalQuizzes}`;
    }
  }

  function initCodeBoxes(lessonId) {
    const lessonData = window.LESSON_DATA || { practices: {} };
    const boxes = document.querySelectorAll(".code-box");

    boxes.forEach((box, boxIdx) => {
      const editor = box.querySelector("textarea.code-editor");
      const runBtn = box.querySelector(".btn-run");
      const checkBtn = box.querySelector(".btn-check");
      const resetBtn = box.querySelector(".btn-reset");
      const hintBtn = box.querySelector(".btn-hint");
      const answerBtn = box.querySelector(".btn-answer");
      const loadAnswerBtn = box.querySelector(".btn-load-answer");

      const outputEl = box.querySelector(".output-panel");
      const testResultsEl = box.querySelector(".test-results");
      const hintDrawer = box.querySelector(".hint-drawer");
      const solutionDrawer = box.querySelector(".solution-drawer");
      const toolbarRight = box.querySelector(".code-toolbar-right") || box.querySelector(".code-toolbar");

      if (!editor) return;
      const initialCode = editor.value;
      const practiceId = box.getAttribute("data-practice-id");
      const boxStorageKey = practiceId
        ? `${lessonId}:practice:${practiceId}`
        : `${lessonId}:example:${boxIdx}`;
      const practiceSpec = practiceId ? lessonData.practices[practiceId] : null;

      // Draft status indicator for practice cells
      let draftBadge = null;
      if (practiceId && toolbarRight) {
        draftBadge = document.createElement("span");
        draftBadge.className = "draft-badge";
        toolbarRight.insertBefore(draftBadge, toolbarRight.firstChild);
      }

      function showDraftFeedback(msg) {
        if (!draftBadge) return;
        draftBadge.textContent = msg;
        draftBadge.classList.add("visible");
      }

      // Restore saved draft if present
      const savedCode = getSavedDraft(boxStorageKey);
      if (savedCode !== null && savedCode !== initialCode) {
        editor.value = savedCode;
        showDraftFeedback("Draft restored");
      }

      // Debounced autosave on typing
      let saveTimer = null;
      editor.addEventListener("input", () => {
        if (saveTimer) clearTimeout(saveTimer);
        saveTimer = setTimeout(() => {
          saveDraft(boxStorageKey, editor.value, initialCode);
          if (editor.value !== initialCode) {
            showDraftFeedback("Draft saved");
          } else if (draftBadge) {
            draftBadge.classList.remove("visible");
          }
        }, 220);
      });

      if (practiceId) {
        const { lesson } = getLessonProgress(lessonId);
        if (lesson.practices[practiceId]) {
          box.classList.add("is-solved");
        }
      }

      async function handleRun() {
        if (!outputEl) return;
        saveDraft(boxStorageKey, editor.value, initialCode);
        outputEl.classList.add("visible");
        outputEl.classList.remove("has-error");
        outputEl.textContent = "Running...";
        if (testResultsEl) testResultsEl.classList.remove("visible");

        try {
          const res = await runPythonIsolated(editor.value, null);
          const combined = [res.stdout, res.stderr, res.error].filter(Boolean).join("\n");
          if (res.error) outputEl.classList.add("has-error");
          const timing = typeof res.elapsed_ms === "number" ? `\n\n[Finished in ${res.elapsed_ms} ms]` : "";
          outputEl.textContent = (combined || "(Program finished with no stdout)") + timing;
        } catch (err) {
          outputEl.classList.add("has-error");
          outputEl.textContent = String(err.message || err);
        }
      }

      async function handleCheck() {
        if (!practiceSpec || !testResultsEl) return;
        saveDraft(boxStorageKey, editor.value, initialCode);
        outputEl.classList.add("visible");
        outputEl.classList.remove("has-error");
        outputEl.textContent = "Running code & test suite...";
        testResultsEl.classList.remove("visible");

        try {
          const res = await runPythonIsolated(editor.value, practiceSpec.tests);
          const combined = [res.stdout, res.stderr, res.error].filter(Boolean).join("\n");
          if (res.error) {
            outputEl.classList.add("has-error");
            outputEl.textContent = combined;
            testResultsEl.classList.add("visible");
            testResultsEl.innerHTML = `<div class="test-item fail">✗ Execution error before tests could run. Fix the error above and re-check.</div>`;
            return;
          }

          const timing = typeof res.elapsed_ms === "number" ? ` (${res.elapsed_ms} ms)` : "";
          outputEl.textContent = combined || `(No stdout produced${timing})`;
          testResultsEl.classList.add("visible");
          testResultsEl.innerHTML = "";

          let allPassed = res.tests.length > 0;
          res.tests.forEach((t) => {
            const row = document.createElement("div");
            row.className = `test-item ${t.passed ? "pass" : "fail"}`;
            row.textContent = t.passed
              ? `✓ PASS: ${t.name}`
              : `✗ FAIL: ${t.name} — ${t.detail}`;
            testResultsEl.appendChild(row);
            if (!t.passed) allPassed = false;
          });

          if (allPassed) {
            box.classList.add("is-solved");
            const { data, lesson } = getLessonProgress(lessonId);
            lesson.practices[practiceId] = true;
            saveProgress(data);
            updateLessonProgressUI(lessonId);

            const summary = document.createElement("div");
            summary.className = "test-item pass";
            summary.style.fontWeight = "700";
            summary.style.marginTop = "0.4rem";
            summary.textContent = `All checks passed${timing}! Practice & code saved.`;
            testResultsEl.appendChild(summary);
          }
        } catch (err) {
          outputEl.classList.add("has-error");
          outputEl.textContent = String(err.message || err);
        }
      }

      if (runBtn) runBtn.addEventListener("click", handleRun);
      if (checkBtn) checkBtn.addEventListener("click", handleCheck);

      if (resetBtn) {
        resetBtn.addEventListener("click", () => {
          if (practiceId && editor.value !== initialCode) {
            if (!confirm("Reset this editor back to the original starter code?")) {
              return;
            }
          }
          editor.value = initialCode;
          clearDraft(boxStorageKey);
          if (draftBadge) draftBadge.classList.remove("visible");
          if (outputEl) {
            outputEl.classList.remove("visible", "has-error");
            outputEl.textContent = "";
          }
          if (testResultsEl) {
            testResultsEl.classList.remove("visible");
            testResultsEl.innerHTML = "";
          }
        });
      }

      if (hintBtn && hintDrawer) {
        let revealedCount = 0;
        const steps = hintDrawer.querySelectorAll(".hint-step");
        steps.forEach((s) => (s.style.display = "none"));

        hintBtn.addEventListener("click", () => {
          hintDrawer.classList.add("visible");
          if (revealedCount < steps.length) {
            steps[revealedCount].style.display = "block";
            revealedCount++;
            hintBtn.textContent =
              revealedCount < steps.length
                ? `Next Hint (${revealedCount}/${steps.length})`
                : `All Hints Shown`;
          } else {
            hintDrawer.classList.toggle("visible");
          }
        });
      }

      if (answerBtn && solutionDrawer) {
        answerBtn.addEventListener("click", () => {
          const isOpen = solutionDrawer.classList.toggle("visible");
          answerBtn.textContent = isOpen ? "Hide Final Answer" : "Final Answer";
        });
      }

      if (loadAnswerBtn && practiceSpec && practiceSpec.solution) {
        loadAnswerBtn.addEventListener("click", () => {
          editor.value = practiceSpec.solution;
          saveDraft(boxStorageKey, editor.value, initialCode);
          showDraftFeedback("Answer loaded");
        });
      }

      attachEditorShortcuts(editor, handleRun, practiceSpec ? handleCheck : null);
    });
  }

  /* ---------------- Render & Bind Quizzes ---------------- */
  function escapeHtml(str) {
    return str
      .replace(/&/g, "&amp;")
      .replace(/</g, "&lt;")
      .replace(/>/g, "&gt;")
      .replace(/"/g, "&quot;");
  }

  function initQuizzes(lessonId) {
    const container = document.getElementById("quiz-container");
    const lessonData = window.LESSON_DATA;
    if (!container || !lessonData || !lessonData.quizzes) return;

    const { lesson } = getLessonProgress(lessonId);

    function renderAll() {
      container.innerHTML = "";
      lessonData.quizzes.forEach((q, idx) => {
        const card = document.createElement("div");
        card.className = "quiz-card";
        const savedChoice = lesson.quizzes[q.id]?.selected || null;

        let codeHtml = "";
        if (q.code) {
          codeHtml = `<div class="quiz-code"><pre>${escapeHtml(q.code)}</pre></div>`;
        }

        const optionsHtml = q.options
          .map((opt) => {
            let cls = "quiz-option";
            if (savedChoice) {
              if (opt.key === savedChoice && opt.key === q.answer) {
                cls += " selected-correct";
              } else if (opt.key === savedChoice && opt.key !== q.answer) {
                cls += " selected-wrong";
              } else if (opt.key === q.answer) {
                cls += " reveal-correct";
              }
            }
            return `
              <button class="${cls}" data-key="${opt.key}" ${savedChoice ? "disabled" : ""} type="button">
                <span class="option-key">${opt.key}</span>
                <span>${escapeHtml(opt.text)}</span>
              </button>`;
          })
          .join("");

        const rationaleItems = q.options
          .map((opt) => {
            const isRight = opt.key === q.answer;
            return `
              <li class="rationale-item ${isRight ? "is-right" : "is-wrong"}">
                <strong>${opt.key} (${isRight ? "Correct" : "Why this is wrong"}):</strong>
                ${escapeHtml(opt.why)}
              </li>`;
          })
          .join("");

        const statusHtml = savedChoice
          ? savedChoice === q.answer
            ? `<div class="rationale-status correct">✓ Correct! (${q.answer})</div>`
            : `<div class="rationale-status wrong">✗ You chose ${savedChoice}. Correct answer is ${q.answer}.</div>`
          : "";

        const retryBtnHtml = savedChoice
          ? `<button class="btn btn-sm btn-retry-question" data-qid="${escapeHtml(q.id)}" type="button">↺ Try Question Again</button>`
          : "";

        card.innerHTML = `
          <div class="quiz-question">Q${idx + 1}. ${escapeHtml(q.question)}</div>
          ${codeHtml}
          <div class="quiz-options">${optionsHtml}</div>
          <div class="quiz-rationale ${savedChoice ? "visible" : ""}">
            <div class="rationale-header">${statusHtml}${retryBtnHtml}</div>
            <ul class="rationale-list">${rationaleItems}</ul>
          </div>
        `;

        card.querySelectorAll(".quiz-option").forEach((btn) => {
          btn.addEventListener("click", () => {
            const chosen = btn.getAttribute("data-key");
            const isCorrect = chosen === q.answer;
            const latest = getLessonProgress(lessonId);
            latest.lesson.quizzes[q.id] = { selected: chosen, correct: isCorrect };
            saveProgress(latest.data);
            lesson.quizzes[q.id] = { selected: chosen, correct: isCorrect };
            renderAll();
            updateLessonProgressUI(lessonId);
          });
        });

        const retryBtn = card.querySelector(".btn-retry-question");
        if (retryBtn) {
          retryBtn.addEventListener("click", () => {
            const latest = getLessonProgress(lessonId);
            delete latest.lesson.quizzes[q.id];
            saveProgress(latest.data);
            delete lesson.quizzes[q.id];
            renderAll();
            updateLessonProgressUI(lessonId);
          });
        }

        container.appendChild(card);
      });

      const scoreEl = document.getElementById("quiz-score-banner");
      if (scoreEl) {
        const answered = lessonData.quizzes.filter((q) => lesson.quizzes[q.id]).length;
        const right = lessonData.quizzes.filter((q) => lesson.quizzes[q.id]?.correct).length;
        scoreEl.textContent = `Quiz Score: ${right} / ${lessonData.quizzes.length} correct (${answered} answered)`;
      }
    }

    const resetQuizBtn = document.getElementById("reset-quiz-btn");
    if (resetQuizBtn) {
      resetQuizBtn.addEventListener("click", () => {
        const latest = getLessonProgress(lessonId);
        latest.lesson.quizzes = {};
        latest.lesson.completed = false;
        saveProgress(latest.data);
        lesson.quizzes = {};
        renderAll();
        updateLessonProgressUI(lessonId);
      });
    }

    renderAll();
  }

  /* ---------------- Master Plan Progress Dashboard ---------------- */
  function initMasterPlan() {
    const progress = loadProgress();
    const cards = document.querySelectorAll(".lesson-card[data-lesson-id]");
    let readyCount = 0;
    let completedCount = 0;
    let nextLessonHref = null;
    let nextLessonLabel = null;

    cards.forEach((card, index) => {
      const id = card.getAttribute("data-lesson-id");
      const isReady = card.getAttribute("data-status") === "ready";
      if (isReady) readyCount++;
      const lp = progress.lessons[id];
      const badge = card.querySelector(".lesson-progress-tag");
      const openLink = card.querySelector("a[href^='lessons/']");

      if (lp && lp.completed) {
        completedCount++;
        if (badge) {
          badge.textContent = "Completed ✓";
          badge.className = "status-pill status-ready lesson-progress-tag";
        }
      } else {
        if (!nextLessonHref && openLink) {
          nextLessonHref = openLink.getAttribute("href");
          const numStr = String(index + 1).padStart(2, "0");
          nextLessonLabel = index === 0 && completedCount === 0 && !lp
            ? "Start Lesson 01 →"
            : `Continue Module ${numStr} →`;
        }
        if (lp && (Object.keys(lp.practices || {}).length > 0 || Object.keys(lp.quizzes || {}).length > 0)) {
          const pCount = Object.values(lp.practices || {}).filter(Boolean).length;
          const qCount = Object.values(lp.quizzes || {}).filter((q) => q && q.correct).length;
          if (badge) {
            badge.textContent = `In Progress (${pCount}P · ${qCount}Q)`;
          }
        }
      }
    });

    const summaryEl = document.getElementById("master-progress-summary");
    if (summaryEl) {
      summaryEl.textContent = `${completedCount} / ${cards.length} modules completed`;
    }

    const overallFill = document.getElementById("master-overall-fill");
    const overallText = document.getElementById("master-overall-text");
    const pct = cards.length > 0 ? Math.round((completedCount / cards.length) * 100) : 0;
    if (overallFill) overallFill.style.width = `${pct}%`;
    if (overallText) {
      overallText.textContent = `${completedCount} of ${cards.length} modules completed (${pct}%)`;
    }

    const continueBtns = document.querySelectorAll(".js-continue-cta");
    continueBtns.forEach((btn) => {
      if (nextLessonHref) {
        btn.setAttribute("href", nextLessonHref);
        btn.textContent = nextLessonLabel;
      } else if (cards.length > 0) {
        const lastLink = cards[cards.length - 1].querySelector("a[href^='lessons/']");
        if (lastLink) btn.setAttribute("href", lastLink.getAttribute("href"));
        btn.textContent = "All 21 Complete! Review Capstone →";
      }
    });

    const resetAllBtn = document.getElementById("reset-all-progress");
    if (resetAllBtn) {
      resetAllBtn.addEventListener("click", () => {
        if (confirm("Reset all saved lesson progress, quiz scores, and saved code drafts in this browser?")) {
          localStorage.removeItem(STORAGE_KEY);
          localStorage.removeItem(CODE_STORAGE_KEY);
          location.reload();
        }
      });
    }
  }

  /* ---------------- Boot ---------------- */
  document.addEventListener("DOMContentLoaded", () => {
    initTheme();
    initStaticCopyButtons();

    // Open Cheat Sheet links from inside lessons in a separate tab so editors keep live state
    if (document.body.getAttribute("data-page") === "lesson") {
      document.querySelectorAll("a[href*='../reference/']").forEach((a) => {
        a.setAttribute("target", "_blank");
        a.setAttribute("rel", "noopener");
      });
    }

    const pageType = document.body.getAttribute("data-page");
    if (pageType === "master-plan") {
      initMasterPlan();
    } else if (pageType === "lesson") {
      const lessonId = document.body.getAttribute("data-lesson-id") || "lesson-01";
      initCodeBoxes(lessonId);
      initQuizzes(lessonId);
      updateLessonProgressUI(lessonId);
      ensurePyodide().catch(() => {});
    }
  });

  window.PY2027 = {
    loadProgress,
    ensurePyodide,
  };
})();
