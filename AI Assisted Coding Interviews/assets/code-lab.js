/* ==========================================================================
   Reusable In-Browser JavaScript Code Lab Engine (./assets/code-lab.js)
   Features:
   - Editable code panel with Tab indentation & Cmd/Ctrl+Enter run shortcut
   - Isolated runner with captured console.log & runtime timing (ms)
   - Automated test suite assertions (expected vs actual diff)
   - Progressive hints (reveal one at a time)
   - Final answer reveal + "Load into Editor"
   - Cold Retry reset (clears completion state for honest spaced retrieval)
   - localStorage draft & completion persistence (including syntax-error clears)
   ========================================================================== */
(function () {
  const STORAGE_PREFIX = "ai_interview_course_lab_";

  function escapeHtml(str) {
    return String(str)
      .replace(/&/g, "&amp;")
      .replace(/</g, "&lt;")
      .replace(/>/g, "&gt;")
      .replace(/"/g, "&quot;");
  }

  function formatValue(val) {
    if (val === undefined) return "undefined";
    if (typeof val === "number" && Number.isNaN(val)) return "NaN";
    if (val instanceof Set) return "Set(" + JSON.stringify(Array.from(val)) + ")";
    if (val instanceof Map) return "Map(" + JSON.stringify(Array.from(val.entries())) + ")";
    try {
      return JSON.stringify(val, null, 0);
    } catch (_) {
      return String(val);
    }
  }

  function deepEqual(a, b) {
    if (Object.is(a, b)) return true;
    if (typeof a !== typeof b || a === null || b === null) return false;
    if (Array.isArray(a) && Array.isArray(b)) {
      if (a.length !== b.length) return false;
      for (let i = 0; i < a.length; i++) {
        if (!deepEqual(a[i], b[i])) return false;
      }
      return true;
    }
    if (a instanceof Date && b instanceof Date) return a.getTime() === b.getTime();
    if (typeof a === "object" && typeof b === "object") {
      const keysA = Object.keys(a);
      const keysB = Object.keys(b);
      if (keysA.length !== keysB.length) return false;
      return keysA.every((k) => Object.prototype.hasOwnProperty.call(b, k) && deepEqual(a[k], b[k]));
    }
    return false;
  }

  function assertEq(actual, expected, msg) {
    if (!deepEqual(actual, expected)) {
      const err = new Error(
        (msg ? msg + " — " : "") +
          "Expected " +
          formatValue(expected) +
          ", got " +
          formatValue(actual)
      );
      err.isAssertion = true;
      throw err;
    }
  }

  function assertThrows(fn, substring) {
    let threw = false;
    let errMsg = "";
    try {
      fn();
    } catch (e) {
      threw = true;
      errMsg = e && e.message ? e.message : String(e);
    }
    if (!threw) {
      const err = new Error("Expected function to throw an error, but it returned normally");
      err.isAssertion = true;
      throw err;
    }
    if (substring && !errMsg.toLowerCase().includes(substring.toLowerCase())) {
      const err = new Error(
        'Expected thrown message to include "' + substring + '", got "' + errMsg + '"'
      );
      err.isAssertion = true;
      throw err;
    }
  }

  function getSavedState(id) {
    try {
      const raw = localStorage.getItem(STORAGE_PREFIX + id);
      return raw ? JSON.parse(raw) : {};
    } catch (_) {
      return {};
    }
  }

  function saveState(id, patch) {
    try {
      const prev = getSavedState(id);
      localStorage.setItem(STORAGE_PREFIX + id, JSON.stringify(Object.assign({}, prev, patch)));
    } catch (_) {
      // ignore storage errors in restricted browsing modes
    }
  }

  function notifyProgress() {
    document.dispatchEvent(new CustomEvent("teach:progress"));
  }

  window.createCodeLab = function createCodeLab(container, config) {
    const saved = getSavedState(config.id);
    let revealedHints = 0;
    let solutionOpen = false;

    const badgeClass = config.badgeClass || "badge-teal";
    const initialCode = typeof saved.code === "string" ? saved.code : config.starterCode;

    container.className = "code-lab";
    container.innerHTML = `
      <div class="lab-header">
        <div>
          <div class="lab-title-row">
            <span class="badge ${badgeClass}">${escapeHtml(config.badge || "Code Lab")}</span>
            <h3 class="lab-title">${escapeHtml(config.title)}</h3>
          </div>
        </div>
        <span class="badge ${saved.passed ? "badge-sage" : "badge-neutral"}" data-role="status">
          ${saved.passed ? "✓ Passed" : "Not passed"}
        </span>
      </div>
      <div class="lab-prompt">${config.promptHtml}</div>
      <div class="lab-editor-wrap">
        <div class="lab-editor-bar">
          <span>${escapeHtml(config.filename || "solution.js")}</span>
          <span data-role="meta">ES2022 · Cmd/Ctrl + Enter to run</span>
        </div>
        <textarea class="lab-textarea" spellcheck="false" autocomplete="off" autocorrect="off" autocapitalize="off" aria-label="Code editor for ${escapeHtml(config.title)}"></textarea>
      </div>
      <div class="lab-toolbar">
        <div class="lab-toolbar-group">
          <button type="button" class="btn btn-primary" data-role="run">▶ Run &amp; Check Tests</button>
          <button type="button" class="btn" data-role="reset" title="Restore starter code without clearing completion">Reset Code</button>
          <button type="button" class="btn btn-sm" data-role="cold-retry" title="Restore starter code AND reset Passed status for spaced retrieval">↻ Cold Retry</button>
        </div>
        <div class="lab-toolbar-group">
          <button type="button" class="btn btn-sm" data-role="hint">Hint (0/${(config.hints || []).length})</button>
          <button type="button" class="btn btn-sm" data-role="solution">Show Final Answer</button>
        </div>
      </div>
      <div class="lab-results" data-role="results">
        <div class="lab-summary idle">Click <strong>Run &amp; Check Tests</strong> to execute your code against ${config.tests.length} automated checks. After passing, translate the core logic cold into <strong>Kotlin</strong>!</div>
      </div>
      <div class="lab-drawer" data-role="hints-drawer" hidden></div>
      <div class="lab-drawer solution" data-role="solution-drawer" hidden></div>
    `;

    const textarea = container.querySelector(".lab-textarea");
    const runBtn = container.querySelector('[data-role="run"]');
    const resetBtn = container.querySelector('[data-role="reset"]');
    const coldRetryBtn = container.querySelector('[data-role="cold-retry"]');
    const hintBtn = container.querySelector('[data-role="hint"]');
    const solBtn = container.querySelector('[data-role="solution"]');
    const resultsEl = container.querySelector('[data-role="results"]');
    const hintsDrawer = container.querySelector('[data-role="hints-drawer"]');
    const solDrawer = container.querySelector('[data-role="solution-drawer"]');
    const statusBadge = container.querySelector('[data-role="status"]');
    const metaEl = container.querySelector('[data-role="meta"]');

    textarea.value = initialCode;

    function updateLineMeta() {
      const lines = textarea.value.split("\n").length;
      metaEl.textContent = `${lines} lines · ES2022 · Cmd/Ctrl + Enter to run`;
    }
    updateLineMeta();

    textarea.addEventListener("input", () => {
      updateLineMeta();
      saveState(config.id, { code: textarea.value });
    });

    textarea.addEventListener("keydown", (e) => {
      if ((e.metaKey || e.ctrlKey) && e.key === "Enter") {
        e.preventDefault();
        runTests();
        return;
      }
      if (e.key === "Tab") {
        e.preventDefault();
        const start = textarea.selectionStart;
        const end = textarea.selectionEnd;
        const val = textarea.value;
        textarea.value = val.slice(0, start) + "  " + val.slice(end);
        textarea.selectionStart = textarea.selectionEnd = start + 2;
        saveState(config.id, { code: textarea.value });
      }
    });

    function runTests() {
      const code = textarea.value;
      saveState(config.id, { code });
      const logs = [];
      const mockConsole = {
        log: (...args) => logs.push(args.map((a) => (typeof a === "string" ? a : formatValue(a))).join(" ")),
        warn: (...args) => logs.push("[warn] " + args.map((a) => (typeof a === "string" ? a : formatValue(a))).join(" ")),
        error: (...args) => logs.push("[error] " + args.map((a) => (typeof a === "string" ? a : formatValue(a))).join(" ")),
      };

      const exportObj = (config.exportNames || [])
        .map((name) => `${name}: (typeof ${name} !== "undefined" ? ${name} : undefined)`)
        .join(", ");

      let compiled;
      const t0 = performance.now();
      try {
        const factory = new Function(
          "console",
          `"use strict";\n${code}\nreturn { ${exportObj} };`
        );
        compiled = factory(mockConsole);
      } catch (syntaxOrRuntimeErr) {
        const dt = (performance.now() - t0).toFixed(2);
        saveState(config.id, {
          passed: false,
          lessonId: config.lessonId || "",
          lastRunAt: new Date().toISOString(),
        });
        resultsEl.innerHTML = `
          <div class="lab-summary fail">
            <span>✕ Code failed to compile/run</span>
            <span>${dt} ms</span>
          </div>
          <div class="test-item fail">
            <span class="test-icon">✕</span>
            <div>
              <strong>Runtime / Syntax Error</strong>
              <div class="test-detail">${escapeHtml(syntaxOrRuntimeErr.name + ": " + syntaxOrRuntimeErr.message)}</div>
            </div>
          </div>
          ${logs.length ? `<div class="lab-console"><div class="lab-console-title">Console Output</div>${escapeHtml(logs.join("\n"))}</div>` : ""}
        `;
        statusBadge.className = "badge badge-rust";
        statusBadge.textContent = "✕ Error";
        notifyProgress();
        return;
      }

      const helpers = { assertEq, assertThrows, deepEqual, formatValue };
      const outcomes = [];
      let passCount = 0;

      for (const test of config.tests) {
        try {
          test.run(compiled, helpers, mockConsole);
          passCount++;
          outcomes.push({ name: test.name, pass: true, detail: "" });
        } catch (err) {
          outcomes.push({
            name: test.name,
            pass: false,
            detail: err && err.message ? err.message : String(err),
          });
        }
      }

      const dt = (performance.now() - t0).toFixed(2);
      const allPassed = passCount === config.tests.length;

      saveState(config.id, {
        passed: allPassed,
        lessonId: config.lessonId || "",
        lastRunAt: new Date().toISOString(),
      });
      statusBadge.className = allPassed ? "badge badge-sage" : "badge badge-rust";
      statusBadge.textContent = allPassed ? "✓ Passed" : `${passCount}/${config.tests.length} passed`;

      const listHtml = outcomes
        .map(
          (o) => `
          <li class="test-item ${o.pass ? "pass" : "fail"}">
            <span class="test-icon">${o.pass ? "✓" : "✕"}</span>
            <div>
              <strong>${escapeHtml(o.name)}</strong>
              ${o.detail ? `<div class="test-detail">${escapeHtml(o.detail)}</div>` : ""}
            </div>
          </li>`
        )
        .join("");

      resultsEl.innerHTML = `
        <div class="lab-summary ${allPassed ? "pass" : "fail"}">
          <span>${allPassed ? "✓ All checks passed! Next: rewrite this invariant cold in Kotlin or Java." : `${passCount} of ${config.tests.length} checks passed — inspect the failures below.`}</span>
          <span>${dt} ms</span>
        </div>
        <ul class="test-list">${listHtml}</ul>
        ${logs.length ? `<div class="lab-console"><div class="lab-console-title">Console Output</div>${escapeHtml(logs.join("\n"))}</div>` : ""}
      `;

      notifyProgress();
    }

    runBtn.addEventListener("click", runTests);

    resetBtn.addEventListener("click", () => {
      textarea.value = config.starterCode;
      updateLineMeta();
      saveState(config.id, { code: config.starterCode });
      resultsEl.innerHTML = `<div class="lab-summary idle">Editor reset to starter code. Click <strong>Run &amp; Check Tests</strong> to check again.</div>`;
    });

    const totalHints = (config.hints || []).length;

    coldRetryBtn.addEventListener("click", () => {
      textarea.value = config.starterCode;
      updateLineMeta();
      revealedHints = 0;
      solutionOpen = false;
      hintsDrawer.hidden = true;
      hintsDrawer.innerHTML = "";
      solDrawer.hidden = true;
      solDrawer.innerHTML = "";
      if (totalHints > 0) hintBtn.textContent = `Hint (0/${totalHints})`;
      solBtn.textContent = "Show Final Answer";
      saveState(config.id, {
        code: config.starterCode,
        passed: false,
        lessonId: config.lessonId || "",
        lastRunAt: new Date().toISOString(),
      });
      statusBadge.className = "badge badge-neutral";
      statusBadge.textContent = "Cold Retry";
      resultsEl.innerHTML = `<div class="lab-summary idle">Cold Retry active: hints hidden &amp; status reset. Narrate your invariants out loud and solve without peeking!</div>`;
      notifyProgress();
    });

    if (totalHints === 0) {
      hintBtn.style.display = "none";
    } else {
      hintBtn.addEventListener("click", () => {
        if (revealedHints < totalHints) revealedHints++;
        hintBtn.textContent =
          revealedHints >= totalHints
            ? `All hints shown (${totalHints}/${totalHints})`
            : `Next Hint (${revealedHints}/${totalHints})`;
        hintsDrawer.hidden = false;
        hintsDrawer.innerHTML = config.hints
          .slice(0, revealedHints)
          .map((h, idx) => `<div class="lab-hint-item"><strong>Hint ${idx + 1}:</strong> ${h}</div>`)
          .join("");
      });
    }

    solBtn.addEventListener("click", () => {
      solutionOpen = !solutionOpen;
      solBtn.textContent = solutionOpen ? "Hide Final Answer" : "Show Final Answer";
      solDrawer.hidden = !solutionOpen;
      if (solutionOpen) {
        solDrawer.innerHTML = `
          <div style="display:flex;align-items:center;justify-content:space-between;gap:0.75rem;flex-wrap:wrap;margin-bottom:0.45rem;">
            <strong>Final Reference Answer</strong>
            <button type="button" class="btn btn-sm" data-role="load-solution">Load into Editor</button>
          </div>
          ${config.solutionNote ? `<p style="margin:0 0 0.5rem;">${config.solutionNote}</p>` : ""}
          <pre class="lab-solution-pre"><code>${escapeHtml(config.solutionCode)}</code></pre>
        `;
        solDrawer.querySelector('[data-role="load-solution"]').addEventListener("click", () => {
          textarea.value = config.solutionCode;
          updateLineMeta();
          saveState(config.id, { code: config.solutionCode });
          runTests();
        });
      }
    });
  };
})();
