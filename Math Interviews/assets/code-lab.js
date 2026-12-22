/* ==========================================================================
   CodeLab — Reusable In-Browser JavaScript Example & Unit-Test Practice Runner
   Works offline (file://) with zero external dependencies.
   Includes inline `code` hint formatting & Plain-Text No-Compiler Exam Mode.
   ========================================================================== */
(function () {
  "use strict";

  function formatVal(val) {
    if (val === undefined) return "undefined";
    if (val === null) return "null";
    if (typeof val === "number") {
      if (Number.isNaN(val)) return "NaN";
      if (Object.is(val, -0)) return "-0";
      return String(val);
    }
    if (typeof val === "string") return JSON.stringify(val);
    if (typeof val === "function") return "[Function]";
    try {
      return JSON.stringify(val);
    } catch (_) {
      return String(val);
    }
  }

  function appendFormattedHint(parent, text) {
    const parts = String(text).split(/`([^`]+)`/g);
    parts.forEach((part, idx) => {
      if (idx % 2 === 1) {
        const codeEl = document.createElement("code");
        codeEl.textContent = part;
        parent.appendChild(codeEl);
      } else if (part) {
        parent.appendChild(document.createTextNode(part));
      }
    });
  }

  function deepEqual(a, b, tolerance) {
    if (typeof a === "number" && typeof b === "number") {
      if (Number.isNaN(a) && Number.isNaN(b)) return true;
      if (tolerance && tolerance > 0) {
        return Math.abs(a - b) <= tolerance;
      }
      return Object.is(a, b) || a === b;
    }
    if (a === b) return true;
    if (a === null || b === null || typeof a !== "object" || typeof b !== "object") {
      return false;
    }
    if (Array.isArray(a) !== Array.isArray(b)) return false;
    const keysA = Object.keys(a);
    const keysB = Object.keys(b);
    if (keysA.length !== keysB.length) return false;
    for (const k of keysA) {
      if (!Object.prototype.hasOwnProperty.call(b, k)) return false;
      if (!deepEqual(a[k], b[k], tolerance)) return false;
    }
    return true;
  }

  function runSandboxedCode(codeStr, exportName) {
    const logs = [];
    const fakeConsole = {
      log: (...args) => logs.push(args.map((x) => (typeof x === "string" ? x : formatVal(x))).join(" ")),
      warn: (...args) => logs.push("WARN: " + args.map(formatVal).join(" ")),
      error: (...args) => logs.push("ERR: " + args.map(formatVal).join(" "))
    };
    const body = exportName
      ? `"use strict";\n${codeStr}\nreturn (typeof ${exportName} !== "undefined") ? ${exportName} : undefined;`
      : `"use strict";\n${codeStr}`;

    const fn = new Function("console", body);
    const result = fn(fakeConsole);
    return { logs, result };
  }

  function mountExample(container) {
    const cfgEl = container.querySelector("script.example-config");
    if (!cfgEl) return;
    const cfg = JSON.parse(cfgEl.textContent);

    const pre = container.querySelector(".code-pre code");
    if (pre && cfg.code) {
      pre.textContent = cfg.code;
    }

    const runBtn = container.querySelector('[data-action="run-example"]');
    const clearBtn = container.querySelector('[data-action="clear-example"]');
    const outBox = container.querySelector(".lab-output");
    const consoleBox = container.querySelector(".console-box");

    if (!runBtn || !outBox || !consoleBox) return;

    runBtn.addEventListener("click", () => {
      outBox.hidden = false;
      try {
        const { logs, result } = runSandboxedCode(cfg.code, null);
        const lines = [...logs];
        if (result !== undefined) {
          lines.push("-> Return: " + formatVal(result));
        }
        consoleBox.textContent = lines.length ? lines.join("\n") : "(No output logged)";
      } catch (err) {
        consoleBox.textContent = "Runtime Error: " + err.message;
      }
    });

    if (clearBtn) {
      clearBtn.addEventListener("click", () => {
        outBox.hidden = true;
        consoleBox.textContent = "";
      });
    }
  }

  function mountLab(container) {
    const cfgEl = container.querySelector("script.lab-config");
    if (!cfgEl) return;
    const cfg = JSON.parse(cfgEl.textContent);

    const editor = container.querySelector(".code-editor");
    const headerEl = container.querySelector(".lab-header");
    const runBtn = container.querySelector('[data-action="run-tests"]');
    const resetBtn = container.querySelector('[data-action="reset-code"]');
    const hintBtn = container.querySelector('[data-action="next-hint"]');
    const solBtn = container.querySelector('[data-action="toggle-solution"]');
    const loadSolBtn = container.querySelector('[data-action="load-solution"]');
    const statusEl = container.querySelector(".lab-status");
    const outBox = container.querySelector(".lab-output");
    const consoleBox = container.querySelector(".console-box");
    const testList = container.querySelector(".test-list");
    const hintsBox = container.querySelector(".lab-hints");
    const solBox = container.querySelector(".lab-solution");
    const solPre = solBox ? solBox.querySelector("pre code") : null;
    const solNote = solBox ? solBox.querySelector(".solution-note") : null;

    if (!editor) return;

    const storageKey = cfg.id ? "math_interview_lab_" + cfg.id : null;
    let savedCode = null;
    let prevPassed = false;
    try {
      savedCode = storageKey ? localStorage.getItem(storageKey + "_code") : null;
      prevPassed = storageKey ? localStorage.getItem(storageKey + "_passed") === "1" : false;
    } catch (_) {}
    editor.value = savedCode !== null ? savedCode : cfg.starterCode;

    if (prevPassed && statusEl) {
      statusEl.textContent = "Previously passed ✓";
      statusEl.className = "lab-status pass";
    }

    if (solPre && cfg.solution) {
      solPre.textContent = cfg.solution;
    }
    if (solNote && cfg.solutionNote) {
      solNote.textContent = cfg.solutionNote;
    }

    let hintIdx = 0;
    const hints = cfg.hints || [];
    if (hintBtn) {
      hintBtn.textContent = hints.length ? `Hint (0/${hints.length})` : "No hints";
      hintBtn.disabled = hints.length === 0;
    }

    // Optional Epic Plain-Text No-Compiler Exam Mode
    let examMode = Boolean(cfg.defaultExamMode);
    let examSubmitted = false;

    const scratchpad = document.createElement("div");
    scratchpad.className = "exam-scratchpad";
    scratchpad.hidden = !examMode;
    scratchpad.innerHTML =
      `<strong>Epic No-Compiler Dry-Run Mode:</strong> Hints &amp; repeated test runs are locked. ` +
      `Trace at least 1 edge case and 1 normal input below before submitting your single plain-text attempt.`;
    const traceArea = document.createElement("textarea");
    traceArea.placeholder = "Manual trace table (e.g., edge input [] -> ... | normal input -> i=0: ..., i=1: ... -> return ...)";
    traceArea.setAttribute("aria-label", "Manual Dry-Run Trace Scratchpad");
    scratchpad.appendChild(traceArea);
    editor.parentNode.insertBefore(scratchpad, editor);

    const examBtn = document.createElement("button");
    examBtn.type = "button";
    examBtn.className = "btn btn-sm" + (examMode ? " btn-exam-active" : " btn-ghost");
    examBtn.textContent = examMode ? "No-Compiler Mode: ON" : "No-Compiler Mode";
    examBtn.title = "Simulate Epic's plain-text coding box: dry-run by hand before a single final submission.";
    if (headerEl) {
      headerEl.appendChild(examBtn);
    }

    function syncExamUi() {
      scratchpad.hidden = !examMode;
      examBtn.className = "btn btn-sm" + (examMode ? " btn-exam-active" : " btn-ghost");
      examBtn.textContent = examMode ? "No-Compiler Mode: ON" : "No-Compiler Mode";
      if (examMode) {
        if (hintsBox) hintsBox.hidden = true;
        if (solBox) solBox.hidden = true;
        if (hintBtn) hintBtn.disabled = true;
        if (solBtn) {
          solBtn.disabled = true;
          solBtn.textContent = "Reveal Final Answer";
        }
        if (runBtn) {
          runBtn.textContent = examSubmitted ? "Attempt Graded (Reset to Retry)" : "Submit Final No-Compiler Attempt";
          runBtn.disabled = examSubmitted;
        }
      } else {
        examSubmitted = false;
        if (hintBtn) hintBtn.disabled = hintIdx >= hints.length || hints.length === 0;
        if (solBtn) solBtn.disabled = false;
        if (runBtn) {
          runBtn.textContent = "Run & Check";
          runBtn.disabled = false;
        }
      }
    }

    examBtn.addEventListener("click", () => {
      examMode = !examMode;
      examSubmitted = false;
      if (outBox && examMode) outBox.hidden = true;
      syncExamUi();
    });
    syncExamUi();

    // Tab indentation & Cmd/Ctrl+Enter run shortcut
    editor.addEventListener("keydown", (e) => {
      if (e.key === "Tab") {
        e.preventDefault();
        const start = editor.selectionStart;
        const end = editor.selectionEnd;
        editor.value = editor.value.slice(0, start) + "  " + editor.value.slice(end);
        editor.selectionStart = editor.selectionEnd = start + 2;
      } else if ((e.metaKey || e.ctrlKey) && e.key === "Enter") {
        e.preventDefault();
        if (runBtn && !runBtn.disabled) runBtn.click();
      }
    });

    editor.addEventListener("input", () => {
      if (storageKey) {
        try {
          localStorage.setItem(storageKey + "_code", editor.value);
        } catch (_) {}
      }
    });

    if (resetBtn) {
      resetBtn.addEventListener("click", () => {
        editor.value = cfg.starterCode;
        traceArea.value = "";
        examSubmitted = false;
        if (storageKey) {
          try {
            localStorage.removeItem(storageKey + "_code");
            localStorage.removeItem(storageKey + "_passed");
          } catch (_) {}
        }
        if (outBox) outBox.hidden = true;
        if (statusEl) {
          statusEl.textContent = "";
          statusEl.className = "lab-status";
        }
        syncExamUi();
      });
    }

    if (hintBtn && hintsBox) {
      hintBtn.addEventListener("click", () => {
        if (hintIdx < hints.length) {
          hintsBox.hidden = false;
          const card = document.createElement("div");
          card.className = "hint-card";
          const strong = document.createElement("strong");
          strong.textContent = `Hint ${hintIdx + 1}: `;
          card.appendChild(strong);
          const span = document.createElement("span");
          appendFormattedHint(span, hints[hintIdx]);
          card.appendChild(span);
          hintsBox.appendChild(card);
          hintIdx += 1;
          hintBtn.textContent =
            hintIdx < hints.length
              ? `Next Hint (${hintIdx}/${hints.length})`
              : `All Hints Shown (${hints.length}/${hints.length})`;
          if (hintIdx >= hints.length) {
            hintBtn.disabled = true;
          }
        }
      });
    }

    if (solBtn && solBox) {
      solBtn.addEventListener("click", () => {
        const willShow = solBox.hidden;
        solBox.hidden = !willShow;
        solBtn.textContent = willShow ? "Hide Final Answer" : "Reveal Final Answer";
      });
    }

    if (loadSolBtn && cfg.solution) {
      loadSolBtn.addEventListener("click", () => {
        editor.value = cfg.solution;
        if (storageKey) {
          try {
            localStorage.setItem(storageKey + "_code", editor.value);
          } catch (_) {}
        }
      });
    }

    if (runBtn) {
      runBtn.addEventListener("click", () => {
        if (examMode && !traceArea.value.trim()) {
          if (statusEl) {
            statusEl.textContent = "Write a quick hand-trace in the yellow scratchpad first!";
            statusEl.className = "lab-status fail";
          }
          traceArea.focus();
          return;
        }

        outBox.hidden = false;
        testList.innerHTML = "";
        consoleBox.hidden = true;
        consoleBox.textContent = "";

        if (examMode) {
          examSubmitted = true;
          syncExamUi();
        }

        let compiled;
        try {
          compiled = runSandboxedCode(editor.value, cfg.functionName);
        } catch (err) {
          if (statusEl) {
            statusEl.textContent = examMode ? "No-Compiler Attempt: Syntax Error" : "Syntax / Runtime Error";
            statusEl.className = "lab-status fail";
          }
          consoleBox.hidden = false;
          consoleBox.textContent = "Error: " + err.message;
          return;
        }

        const fn = compiled.result;
        const allLogs = [...compiled.logs];

        if (typeof fn !== "function") {
          if (statusEl) {
            statusEl.textContent = `Missing function ${cfg.functionName}`;
            statusEl.className = "lab-status fail";
          }
          consoleBox.hidden = false;
          consoleBox.textContent = `Could not find function "${cfg.functionName}". Keep the function name intact.`;
          return;
        }

        let passedCount = 0;
        const tests = cfg.tests || [];

        tests.forEach((tc, i) => {
          const li = document.createElement("li");
          let passed = false;
          let actual;
          let errMsg = null;

          try {
            const argsClone = JSON.parse(JSON.stringify(tc.args));
            actual = fn(...argsClone);
            const tol = tc.tolerance || 0;
            passed = deepEqual(actual, tc.expected, tol);
          } catch (err) {
            errMsg = err.message;
          }

          if (passed) passedCount += 1;

          li.className = "test-item " + (passed ? "pass" : "fail");
          const head = document.createElement("div");
          head.className = "test-item-head";
          const titleSpan = document.createElement("span");
          titleSpan.textContent = `${passed ? "PASS" : "FAIL"} — Test ${i + 1}: ${tc.name}`;
          const badge = document.createElement("span");
          badge.textContent = passed ? "✓" : "✗";
          head.appendChild(titleSpan);
          head.appendChild(badge);

          const detail = document.createElement("div");
          detail.className = "test-item-detail";
          if (errMsg) {
            detail.textContent = `Input: ${formatVal(tc.args)} | Threw: ${errMsg}`;
          } else {
            detail.textContent = `Input: (${tc.args.map(formatVal).join(", ")}) | Expected: ${formatVal(tc.expected)} | Got: ${formatVal(actual)}`;
          }

          li.appendChild(head);
          li.appendChild(detail);
          testList.appendChild(li);
        });

        if (allLogs.length) {
          consoleBox.hidden = false;
          consoleBox.textContent = allLogs.join("\n");
        }

        const allPass = passedCount === tests.length;
        if (statusEl) {
          const prefix = examMode && allPass ? "First-Try No-Compiler PASS! " : "";
          statusEl.textContent = `${prefix}${passedCount}/${tests.length} tests passed`;
          statusEl.className = "lab-status " + (allPass ? "pass" : "fail");
        }

        if (storageKey) {
          try {
            localStorage.setItem(storageKey + "_passed", allPass ? "1" : "0");
            if (examMode && allPass) {
              localStorage.setItem(storageKey + "_nocompiler_pass", "1");
            }
          } catch (_) {}
        }

        document.dispatchEvent(
          new CustomEvent("codelab:evaluated", {
            detail: { id: cfg.id, passedCount, total: tests.length, allPass, examMode }
          })
        );
      });
    }
  }

  function initAll() {
    document.querySelectorAll(".code-example").forEach(mountExample);
    document.querySelectorAll(".code-lab").forEach(mountLab);
  }

  if (document.readyState === "loading") {
    document.addEventListener("DOMContentLoaded", initAll);
  } else {
    initAll();
  }

  window.CodeLab = { initAll, deepEqual, formatVal };
})();
