(function () {
  const THEME_KEY = "os2027_theme";
  const STORAGE_KEY = "os2027_progress_v1";
  const DRAFT_KEY = "os2027_drafts_v1";
  const LAB_TIMEOUT_MS = 3000;

  function applyTheme(t) {
    document.documentElement.setAttribute("data-theme", t);
    try { localStorage.setItem(THEME_KEY, t); } catch (_) {}
  }

  function loadProgress() {
    try {
      const parsed = JSON.parse(localStorage.getItem(STORAGE_KEY)) || {};
      return {
        completedLessons: parsed.completedLessons || {},
        lessonScores: parsed.lessonScores || {},
        passedLabs: parsed.passedLabs || {},
        quizSelections: parsed.quizSelections || {},
        checklists: parsed.checklists || {}
      };
    } catch (_) {
      return { completedLessons: {}, lessonScores: {}, passedLabs: {}, quizSelections: {}, checklists: {} };
    }
  }

  function saveProgress(data) {
    try { localStorage.setItem(STORAGE_KEY, JSON.stringify(data)); } catch (_) {}
  }

  function loadDrafts() {
    try { return JSON.parse(localStorage.getItem(DRAFT_KEY)) || {}; } catch (_) { return {}; }
  }

  // code === null removes the draft
  function saveDraft(key, code) {
    const drafts = loadDrafts();
    if (code === null) delete drafts[key]; else drafts[key] = code;
    try { localStorage.setItem(DRAFT_KEY, JSON.stringify(drafts)); } catch (_) {}
  }

  // Runs in the worker. "tests" may be written as a method or as a function expression.
  function labWorkerMain(event) {
    const { code, fnName, tests } = event.data;
    try {
      const isMethod = /^(async\s+)?tests\s*\(/.test(tests);
      const testFn = new Function(isMethod ? `return ({ ${tests} }).tests;` : `return (${tests});`)();
      const userFn = new Function(`"use strict";\n${code}\nreturn typeof ${fnName} === "function" ? ${fnName} : null;`)();
      if (!userFn) throw new Error(`Function "${fnName}" was not defined.`);
      let returnedNothing = false;
      const spy = function () {
        const value = userFn.apply(null, arguments);
        if (value === undefined) returnedNothing = true;
        return value;
      };
      let results;
      try {
        results = testFn(spy);
      } catch (err) {
        if (returnedNothing) throw new Error(`${fnName}() returned nothing for the first test. Write the missing part and return the result the task asks for.`);
        throw err;
      }
      return { results: results.map((t) => ({ name: String(t.name), detail: String(t.detail), pass: Boolean(t.pass) })) };
    } catch (err) {
      return { error: String((err && err.message) || err) };
    }
  }

  // The code runs in a worker, so an endless loop cannot freeze the page.
  function executeLab(lab, code) {
    const data = { code, fnName: lab.fnName, tests: lab.tests.toString() };
    return new Promise((resolve) => {
      let worker, url;
      try {
        url = URL.createObjectURL(new Blob([`${labWorkerMain.toString()}\nonmessage = (e) => postMessage(labWorkerMain(e));`], { type: "text/javascript" }));
        worker = new Worker(url);
      } catch (_) {
        resolve(labWorkerMain({ data }));
        return;
      }
      const finish = (result) => {
        clearTimeout(timer);
        worker.terminate();
        URL.revokeObjectURL(url);
        resolve(result);
      };
      const timer = setTimeout(() => finish({ error: `Stopped after ${LAB_TIMEOUT_MS / 1000} seconds. Look for a loop that never ends.` }), LAB_TIMEOUT_MS);
      worker.onmessage = (e) => finish(e.data);
      worker.onerror = (e) => { e.preventDefault(); finish(labWorkerMain({ data })); };
      worker.postMessage(data);
    });
  }

  function escapeHtml(str) {
    return String(str)
      .replace(/&/g, "&amp;")
      .replace(/</g, "&lt;")
      .replace(/>/g, "&gt;");
  }

  // Escape text and show `code` in code style
  function formatText(str) {
    return escapeHtml(str).replace(/`([^`]+)`/g, "<code>$1</code>");
  }

  window.initOsCourse = function initOsCourse(cfg) {
    const lessonNum = cfg.num;
    const LABS = cfg.labs || {};
    const QUIZZES = cfg.quizzes || [];
    const labIds = Object.keys(LABS);

    const savedTheme = (function () {
      try { return localStorage.getItem(THEME_KEY) || "dark"; } catch (_) { return "dark"; }
    })();
    applyTheme(savedTheme);

    const themeBtn = document.getElementById("themeToggle");
    if (themeBtn) {
      themeBtn.addEventListener("click", function () {
        applyTheme(document.documentElement.getAttribute("data-theme") === "dark" ? "light" : "dark");
      });
    }

    const initialProgress = loadProgress();
    const savedLabList = Array.isArray(initialProgress.passedLabs[lessonNum]) ? initialProgress.passedLabs[lessonNum] : [];
    const passedLabs = new Set(savedLabList.map(String));
    const savedQuizMap = initialProgress.quizSelections[lessonNum] && typeof initialProgress.quizSelections[lessonNum] === "object"
      ? initialProgress.quizSelections[lessonNum]
      : {};
    const quizAnswered = {};
    const hintState = {};
    labIds.forEach((id) => {
      hintState[id] = 0;
      if (passedLabs.has(String(id))) {
        const statusEl = document.getElementById(`lab${id}-status`);
        if (statusEl) {
          statusEl.textContent = "PASS (Saved)";
          statusEl.className = "lab-status pass";
        }
      }
    });

    function persistLabState() {
      const data = loadProgress();
      data.passedLabs[lessonNum] = Array.from(passedLabs);
      saveProgress(data);
    }

    function persistQuizSelection(qIdx, oIdx) {
      const data = loadProgress();
      if (!data.quizSelections[lessonNum] || typeof data.quizSelections[lessonNum] !== "object") {
        data.quizSelections[lessonNum] = {};
      }
      data.quizSelections[lessonNum][qIdx] = oIdx;
      saveProgress(data);
    }

    function refreshProgressPills() {
      const labPill = document.getElementById("labProgressPill");
      if (labPill) labPill.textContent = `Labs Passed: ${passedLabs.size} / ${labIds.length}`;

      const correctCount = Object.values(quizAnswered).filter(Boolean).length;
      const quizPill = document.getElementById("quizProgressPill");
      if (quizPill) quizPill.textContent = `Quiz Score: ${correctCount} / ${QUIZZES.length}`;

      const data = loadProgress();
      if (Object.keys(quizAnswered).length > 0) {
        data.lessonScores[lessonNum] = `${correctCount}/${QUIZZES.length}`;
      } else {
        delete data.lessonScores[lessonNum];
      }
      saveProgress(data);

      const completeBtn = document.getElementById("markLessonComplete");
      if (completeBtn) {
        completeBtn.textContent = data.completedLessons[lessonNum]
          ? `Lesson ${lessonNum} Completed ✓`
          : `Mark Lesson ${lessonNum} Complete`;
      }
    }

    const completeBtn = document.getElementById("markLessonComplete");
    if (completeBtn) {
      completeBtn.addEventListener("click", function () {
        const data = loadProgress();
        data.completedLessons[lessonNum] = !data.completedLessons[lessonNum];
        saveProgress(data);
        refreshProgressPills();
      });
    }

    const checklist = document.querySelectorAll(".checklist input[type=checkbox]");
    const savedChecks = initialProgress.checklists[lessonNum] || {};
    checklist.forEach((box, idx) => {
      box.checked = Boolean(savedChecks[idx]);
      box.addEventListener("change", function () {
        const data = loadProgress();
        const checks = data.checklists[lessonNum] || {};
        checks[idx] = box.checked;
        data.checklists[lessonNum] = checks;
        saveProgress(data);
      });
    });

    document.querySelectorAll(".copy-btn").forEach((btn) => {
      btn.addEventListener("click", async function () {
        const el = document.getElementById(btn.dataset.copy);
        if (!el) return;
        try {
          await navigator.clipboard.writeText(el.textContent);
          const orig = btn.textContent;
          btn.textContent = "Copied!";
          setTimeout(() => { btn.textContent = orig; }, 1200);
        } catch (_) {
          btn.textContent = "Select & Copy";
        }
      });
    });

    const labRunning = {};

    window.runLab = async function runLab(id) {
      const lab = LABS[id];
      const codeEl = document.getElementById(`lab${id}-code`);
      const outEl = document.getElementById(`lab${id}-output`);
      const statusEl = document.getElementById(`lab${id}-status`);
      if (!lab || !codeEl || !outEl || !statusEl || labRunning[id]) return;

      labRunning[id] = true;
      statusEl.textContent = "Running…";
      statusEl.className = "lab-status";
      const { results, error } = await executeLab(lab, codeEl.value);
      labRunning[id] = false;

      outEl.classList.add("visible");
      if (error) {
        statusEl.textContent = "Error";
        statusEl.className = "lab-status fail";
        outEl.innerHTML = `<div class="test-row test-fail"><span><strong>ERROR:</strong> ${escapeHtml(error)}</span></div>`;
        return;
      }

      outEl.innerHTML = results.map((t) => `
        <div class="test-row ${t.pass ? "test-pass" : "test-fail"}">
          <span><strong>${t.pass ? "PASS" : "FAIL"}</strong> — ${escapeHtml(t.name)}</span>
          <span>${escapeHtml(t.detail)}</span>
        </div>
      `).join("");

      const passed = results.filter((t) => t.pass).length;
      const allPass = passed === results.length;
      statusEl.textContent = `${allPass ? "PASS" : "FAIL"} (${passed}/${results.length})`;
      statusEl.className = `lab-status ${allPass ? "pass" : "fail"}`;
      if (allPass) {
        // A lab stays passed, also when you experiment with it later.
        passedLabs.add(String(id));
        persistLabState();
        refreshProgressPills();
      }
    };

    window.revealNextHint = function revealNextHint(id) {
      const box = document.getElementById(`lab${id}-hints`);
      const countEl = document.getElementById(`lab${id}-hint-count`);
      const hints = LABS[id].hints;
      if (hintState[id] < hints.length) hintState[id]++;
      if (countEl) countEl.textContent = `${hintState[id]}/${hints.length}`;
      if (box) {
        box.classList.add("visible");
        box.innerHTML = hints.slice(0, hintState[id]).map((h) => `<p style="margin:0.3rem 0;">${formatText(h)}</p>`).join("");
      }
    };

    window.toggleSolution = function toggleSolution(id) {
      const box = document.getElementById(`lab${id}-solution`);
      if (!box) return;
      if (box.classList.contains("visible")) {
        box.classList.remove("visible");
        return;
      }
      box.classList.add("visible");
      box.innerHTML = `
        <strong>Reference Solution:</strong>
        <pre class="code" style="background:var(--bg-code); border:1px solid var(--border); border-radius:8px; margin:0.5rem 0;">${escapeHtml(LABS[id].solution)}</pre>
        <p style="margin:0.35rem 0 0; color:var(--text-muted);">${formatText(LABS[id].solutionExplain)}</p>
      `;
    };

    window.resetLab = function resetLab(id) {
      const ta = document.getElementById(`lab${id}-code`);
      if (ta) ta.value = LABS[id].starter;
      saveDraft(`${lessonNum}-${id}`, null);
      ["output", "hints", "solution"].forEach((s) => {
        const el = document.getElementById(`lab${id}-${s}`);
        if (el) el.classList.remove("visible");
      });
      hintState[id] = 0;
      const countEl = document.getElementById(`lab${id}-hint-count`);
      if (countEl) countEl.textContent = `0/${LABS[id].hints.length}`;
      const statusEl = document.getElementById(`lab${id}-status`);
      if (statusEl) {
        const done = passedLabs.has(String(id));
        statusEl.textContent = done ? "PASS (Saved)" : "Not Run";
        statusEl.className = done ? "lab-status pass" : "lab-status";
      }
    };

    const drafts = loadDrafts();
    labIds.forEach((id) => {
      const ta = document.getElementById(`lab${id}-code`);
      if (!ta) return;
      const draftKey = `${lessonNum}-${id}`;
      ta.value = typeof drafts[draftKey] === "string" ? drafts[draftKey] : LABS[id].starter;
      ta.addEventListener("input", () => saveDraft(draftKey, ta.value));
      ta.addEventListener("keydown", function (e) {
        if (e.key === "Tab") {
          e.preventDefault();
          const start = ta.selectionStart;
          const end = ta.selectionEnd;
          ta.value = ta.value.substring(0, start) + "  " + ta.value.substring(end);
          ta.selectionStart = ta.selectionEnd = start + 2;
          saveDraft(draftKey, ta.value);
        } else if ((e.metaKey || e.ctrlKey) && e.key === "Enter") {
          e.preventDefault();
          window.runLab(id);
        }
      });
    });

    // The first answer counts. "Retake quiz" clears all answers of this lesson.
    const LETTERS = ["A", "B", "C", "D"];
    const quizContainer = document.getElementById("quizContainer");

    function showAnswer(card, qIdx, oIdx) {
      const item = QUIZZES[qIdx];
      const right = oIdx === item.correct;
      quizAnswered[qIdx] = right;
      card.querySelectorAll(".quiz-opt").forEach((b, idx) => {
        b.disabled = true;
        if (idx === item.correct) b.classList.add(right ? "selected-correct" : "reveal-correct");
        else if (idx === oIdx) b.classList.add("selected-wrong");
      });
      const fb = card.querySelector(".quiz-feedback");
      fb.classList.add("visible");
      fb.innerHTML = `
        <div style="font-weight:700; margin-bottom:0.45rem; color:${right ? "var(--green)" : "var(--red)"};">
          ${right ? "Correct!" : "Not quite. Here is why each choice is right or wrong:"}
        </div>
        ${item.why.map((line, idx) => `
          <div class="opt-explain ${idx === item.correct ? "ok" : "bad"}"><strong>${LETTERS[idx]} ${idx === item.correct ? "(correct)" : "(wrong)"}:</strong> ${formatText(line)}</div>
        `).join("")}
      `;
    }

    function renderQuiz(selections) {
      quizContainer.innerHTML = "";
      QUIZZES.forEach((item, qIdx) => {
        const card = document.createElement("div");
        card.className = "quiz-card";
        card.innerHTML = `
          <p class="quiz-q">${qIdx + 1}. ${formatText(item.q).replace(/\n/g, "<br/>")}</p>
          <div class="quiz-options">
            ${item.options.map((opt, oIdx) => `
              <button class="quiz-opt" type="button"><strong>${LETTERS[oIdx]}.</strong> ${formatText(opt)}</button>
            `).join("")}
          </div>
          <div class="quiz-feedback"></div>
        `;
        card.querySelectorAll(".quiz-opt").forEach((btn, oIdx) => {
          btn.addEventListener("click", function () {
            persistQuizSelection(qIdx, oIdx);
            showAnswer(card, qIdx, oIdx);
            refreshProgressPills();
          });
        });
        quizContainer.appendChild(card);
        if (Object.prototype.hasOwnProperty.call(selections, qIdx)) showAnswer(card, qIdx, Number(selections[qIdx]));
      });

      const retake = document.createElement("button");
      retake.className = "btn";
      retake.type = "button";
      retake.textContent = "Retake quiz";
      retake.addEventListener("click", function () {
        const data = loadProgress();
        delete data.quizSelections[lessonNum];
        saveProgress(data);
        Object.keys(quizAnswered).forEach((k) => delete quizAnswered[k]);
        renderQuiz({});
        refreshProgressPills();
      });
      quizContainer.appendChild(retake);
    }

    if (quizContainer) renderQuiz(savedQuizMap);

    refreshProgressPills();
  };
})();
