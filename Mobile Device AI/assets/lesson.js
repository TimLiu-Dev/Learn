/* Shared engine for the Mobile On-Device AI course: theme, code tabs, labs, quiz, checklist, progress, reviews.
   Lesson pages set window.LESSON_DATA before loading this file. master-plan.html uses window.Course. */
(function () {
  const PREFIX = "mobile_ai_2027_";
  const PROGRESS_KEY = PREFIX + "progress_v2";
  const THEME_KEY = PREFIX + "theme_v1";
  const DAY = 24 * 60 * 60 * 1000;
  const REVIEW_DAYS = [3, 10, 30]; // spaced reviews after a lesson is finished
  const LAB_TIMEOUT_MS = 2000;

  function readJSON(key, fallback) { try { return JSON.parse(localStorage.getItem(key) || "null") ?? fallback; } catch { return fallback; } }
  function writeJSON(key, value) { try { localStorage.setItem(key, JSON.stringify(value)); } catch {} }
  function esc(s) { return String(s).replace(/[&<>"]/g, c => ({ "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;" }[c])); }
  // Quiz text is plain text. `code` between backticks becomes <code>.
  function rich(s) { return esc(s).replace(/`([^`]+)`/g, "<code>$1</code>"); }

  // Progress: { L01: { done: ms, stage: 0..3, due: ms | null } }
  const Course = window.Course = {
    PREFIX, PROGRESS_KEY,
    progress: () => readJSON(PROGRESS_KEY, {}),
    isDue: p => !!p && p.due !== null && p.due <= Date.now(),
    complete(id) {
      const all = Course.progress();
      all[id] = { done: Date.now(), stage: 0, due: Date.now() + REVIEW_DAYS[0] * DAY };
      writeJSON(PROGRESS_KEY, all);
    },
    undo(id) { const all = Course.progress(); delete all[id]; writeJSON(PROGRESS_KEY, all); },
    // All answers right: longer wait. Any mistake: again tomorrow.
    reviewed(id, allCorrect) {
      const all = Course.progress(), p = all[id];
      if (!p) return;
      if (allCorrect) {
        p.stage += 1;
        p.due = p.stage < REVIEW_DAYS.length ? Date.now() + REVIEW_DAYS[p.stage] * DAY : null;
      } else p.due = Date.now() + DAY;
      writeJSON(PROGRESS_KEY, all);
    },
    resetAll() {
      try { Object.keys(localStorage).filter(k => k.startsWith(PREFIX) && k !== THEME_KEY).forEach(k => localStorage.removeItem(k)); } catch {}
    },
    exportAll: () => JSON.stringify(Object.fromEntries(Object.entries(localStorage).filter(([k]) => k.startsWith(PREFIX)))),
    // Returns false and changes nothing when the text is not a backup of this course.
    importAll(text) {
      let data;
      try { data = JSON.parse(text); JSON.parse(data[PROGRESS_KEY] ?? "{}"); } catch { return false; }
      const entries = Object.entries(data ?? {});
      if (!entries.length || !entries.every(([k, v]) => k.startsWith(PREFIX) && typeof v === "string")) return false;
      Course.resetAll();
      entries.forEach(([k, v]) => localStorage.setItem(k, v));
      return true;
    }
  };

  const root = document.documentElement;
  try { const saved = localStorage.getItem(THEME_KEY); if (saved) root.setAttribute("data-theme", saved); } catch {}

  function deepEqual(a, b) {
    if (a === b || Object.is(a, b)) return true; // 0 and -0 are equal, and so are NaN and NaN
    if (typeof a !== "object" || typeof b !== "object" || a === null || b === null) return false;
    if (Array.isArray(a) !== Array.isArray(b)) return false;
    const ka = Object.keys(a), kb = Object.keys(b);
    return ka.length === kb.length && ka.every(k => Object.prototype.hasOwnProperty.call(b, k) && deepEqual(a[k], b[k]));
  }
  function show(v) { return typeof v === "string" || (typeof v === "object" && v !== null) ? JSON.stringify(v) : String(v); }

  // Learner code runs in a worker, so an endless loop cannot freeze the page.
  function runLab(lab, code) {
    const source = `${deepEqual}\n${show}\nonmessage = e => {
      const { code, fnName, tests } = e.data, logs = [];
      const log = tag => (...a) => { if (logs.length < 200) logs.push(tag + a.map(x => typeof x === "string" ? x : show(x)).join(" ")); };
      const con = { log: log(""), warn: log("[warn] "), error: log("[error] ") };
      let fn;
      try {
        fn = new Function("console", '"use strict";\\n' + code + '\\nreturn typeof ' + fnName + ' === "function" ? ' + fnName + ' : null;')(con);
        if (!fn) throw new Error('Function "' + fnName + '" not found.');
      } catch (err) { postMessage({ loadError: String(err), logs, results: [] }); return; }
      const results = tests.map(t => {
        try {
          const actual = fn(...structuredClone(t.args));
          return { name: t.name, ok: deepEqual(actual, t.expected), expected: show(t.expected), actual: show(actual) };
        } catch (err) { return { name: t.name, ok: false, error: String(err) }; }
      });
      postMessage({ logs, results });
    };`;
    return new Promise(resolve => {
      const url = URL.createObjectURL(new Blob([source], { type: "text/javascript" }));
      const worker = new Worker(url);
      const finish = out => { clearTimeout(timer); worker.terminate(); URL.revokeObjectURL(url); resolve(out); };
      const timer = setTimeout(() => finish({ loadError: "Stopped after 2 seconds. Is there an endless loop?", logs: [], results: [] }), LAB_TIMEOUT_MS);
      worker.onmessage = e => finish(e.data);
      worker.onerror = e => finish({ loadError: e.message || "The code could not run.", logs: [], results: [] });
      worker.postMessage({ code, fnName: lab.fnName, tests: lab.tests });
    });
  }

  document.addEventListener("DOMContentLoaded", () => {
    const themeBtn = document.getElementById("themeToggle");
    if (themeBtn) themeBtn.addEventListener("click", () => {
      const next = root.getAttribute("data-theme") === "dark" ? "light" : "dark";
      root.setAttribute("data-theme", next);
      try { localStorage.setItem(THEME_KEY, next); } catch {}
    });

    document.querySelectorAll(".code-shell").forEach(shell => {
      const tabs = shell.querySelectorAll(".tab-btn"), panels = shell.querySelectorAll(".tab-panel");
      tabs.forEach((btn, i) => btn.addEventListener("click", () => {
        tabs.forEach(b => b.classList.remove("active"));
        panels.forEach(p => p.classList.remove("active"));
        btn.classList.add("active");
        panels[i].classList.add("active");
      }));
      const copyBtn = shell.querySelector(".copy-code-btn");
      if (copyBtn) copyBtn.addEventListener("click", async () => {
        const pre = shell.querySelector(".tab-panel.active pre") || shell.querySelector("pre");
        const label = copyBtn.textContent;
        try { await navigator.clipboard.writeText(pre.textContent); copyBtn.textContent = "Copied"; }
        catch { copyBtn.textContent = "Copy failed: select the text"; }
        setTimeout(() => (copyBtn.textContent = label), 1500);
      });
    });

    const cfg = window.LESSON_DATA;
    if (!cfg) return;

    const ID = cfg.id;
    const STATE_KEY = PREFIX + ID.toLowerCase() + "_state_v2";
    const LABS = cfg.labs || [], QUIZZES = cfg.quizzes || [], GROUPS = cfg.hwTasks || [];
    const TASKS = GROUPS.flatMap(g => g.tasks);
    const REQUIRED = TASKS.filter(t => !t.optional);
    const state = readJSON(STATE_KEY, { labsPassed: {}, labCode: {}, quizAnswers: {}, hwChecked: {}, reviewing: false });
    const save = () => { writeJSON(STATE_KEY, state); updateStats(); };
    const $ = id => document.getElementById(id);

    // Labs
    LABS.forEach(lab => {
      const card = document.createElement("div");
      card.className = "lab-card";
      card.innerHTML = `
        <div class="lab-head"><div>
          <div class="lab-badges">
            <span class="badge ${lab.badgeClass}">${lab.badge}</span>
            <span class="badge b-dim">JavaScript, in this page</span>
            <span class="badge b-dim" data-status></span>
          </div>
          <h3>${lab.title}</h3>
        </div></div>
        <div class="lab-body">
          <p class="lab-prompt">${lab.prompt}</p>
          <textarea class="lab-editor" spellcheck="false" aria-label="Code for ${esc(lab.title)}"></textarea>
          <div class="lab-toolbar">
            <button class="btn btn-success" type="button" data-run>&#9654; Run tests</button>
            ${lab.hints.map((_, i) => `<button class="btn btn-outline btn-sm" type="button" data-hint="${i}">Hint ${i + 1}</button>`).join("")}
            <button class="btn btn-outline btn-sm" type="button" data-solution>Show answer</button>
            <button class="btn btn-outline btn-sm" type="button" data-reset style="margin-left:auto;">Reset code</button>
          </div>
          ${lab.hints.map((h, i) => `<div class="hint-box"><strong>Hint ${i + 1}:</strong> ${h}</div>`).join("")}
          <div class="solution-box"><pre></pre></div>
          <div class="console-out"></div>
          <div class="test-results" aria-live="polite"></div>
        </div>`;
      $("labsContainer").appendChild(card);
      const q = s => card.querySelector(s);
      const editor = q("textarea"), results = q(".test-results"), consoleBox = q(".console-out"), runBtn = q("[data-run]");
      const showStatus = () => {
        const ok = !!state.labsPassed[lab.id], badge = q("[data-status]");
        badge.textContent = ok ? "PASSED" : "NOT PASSED YET";
        badge.className = "badge " + (ok ? "b-green" : "b-dim");
        card.classList.toggle("passed", ok);
      };
      editor.value = state.labCode[lab.id] ?? lab.starter;
      q(".solution-box pre").textContent = lab.solution;
      showStatus();

      editor.addEventListener("input", () => { state.labCode[lab.id] = editor.value; save(); });
      editor.addEventListener("keydown", e => {
        if (e.key !== "Tab" || e.shiftKey) return; // Shift+Tab still leaves the editor
        e.preventDefault();
        editor.setRangeText("  ", editor.selectionStart, editor.selectionEnd, "end");
        editor.dispatchEvent(new Event("input"));
      });
      const hintBoxes = card.querySelectorAll(".hint-box");
      card.querySelectorAll("[data-hint]").forEach(b => b.addEventListener("click", () => hintBoxes[+b.dataset.hint].classList.toggle("open")));
      q("[data-solution]").addEventListener("click", e => {
        const open = q(".solution-box").classList.toggle("open");
        e.target.textContent = open ? "Hide answer" : "Show answer";
      });
      q("[data-reset]").addEventListener("click", () => {
        if (editor.value !== lab.starter && !confirm("Replace your code with the starting code?")) return;
        editor.value = lab.starter; delete state.labCode[lab.id];
        results.innerHTML = ""; consoleBox.classList.remove("open"); save();
      });
      runBtn.addEventListener("click", async () => {
        runBtn.disabled = true;
        const out = await runLab(lab, editor.value);
        runBtn.disabled = false;
        const row = (ok, text) => `<div class="test-item ${ok ? "pass" : "fail"}"><span>${text}</span><span>${ok ? "PASS" : "FAIL"}</span></div>`;
        results.innerHTML = out.loadError ? row(false, esc(out.loadError)) : out.results.map(r => row(r.ok,
          esc(r.name) + (r.ok ? "" : r.error ? `: ${esc(r.error)}` : `: expected <code>${esc(r.expected)}</code>, got <code>${esc(r.actual)}</code>`))).join("");
        consoleBox.textContent = out.logs.join("\n");
        consoleBox.classList.toggle("open", out.logs.length > 0);
        const ok = !out.loadError && out.results.every(r => r.ok);
        if (ok) state.labsPassed[lab.id] = true; // a later experiment does not take the pass away
        showStatus(); save();
      });
    });

    // Quiz: the first answer counts and is locked. "Try again" clears all answers.
    const LETTERS = "ABCD";
    const isAnswered = q => state.quizAnswers[q.id] !== undefined;
    const isRight = q => state.quizAnswers[q.id] === q.correct;
    function renderQuiz() {
      const box = $("quizContainer");
      box.innerHTML = "";
      QUIZZES.forEach((q, n) => {
        const picked = state.quizAnswers[q.id], answered = isAnswered(q);
        const card = document.createElement("div");
        card.className = "quiz-card" + (answered ? (isRight(q) ? " q-correct" : " q-wrong") : "");
        card.innerHTML = `
          <div class="quiz-top"><span class="badge b-purple">Q${n + 1} &middot; ${esc(q.tag)}</span>
            <span class="badge ${answered ? (isRight(q) ? "b-green" : "b-red") : "b-dim"}">${answered ? (isRight(q) ? "CORRECT" : "NOT QUITE") : "NOT ANSWERED"}</span></div>
          <div class="quiz-q">${rich(q.question)}</div>
          <div class="quiz-options">${q.options.map((o, i) => {
            const mark = !answered ? "" : i === q.correct ? " is-correct" : i === picked ? " is-wrong" : "";
            return `<button type="button" class="quiz-opt${mark}" data-i="${i}" ${answered ? "disabled" : ""}><span class="opt-letter">${LETTERS[i]}</span><span>${rich(o.text)}</span></button>`;
          }).join("")}</div>
          <div class="quiz-explanations ${answered ? "open" : ""}">${!answered ? "" : q.options.map((o, i) =>
            `<div class="exp-row ${i === q.correct ? "right" : "wrong"}"><strong>${LETTERS[i]} is ${i === q.correct ? "right" : "wrong"}.</strong> ${rich(o.why)}</div>`).join("")}</div>`;
        card.querySelectorAll(".quiz-opt").forEach(b => b.addEventListener("click", () => {
          state.quizAnswers[q.id] = +b.dataset.i;
          if (state.reviewing && QUIZZES.every(isAnswered)) {
            state.reviewing = false;
            Course.reviewed(ID, QUIZZES.every(isRight));
          }
          save(); renderQuiz(); renderReview();
        }));
        box.appendChild(card);
      });
    }
    $("resetQuizBtn").addEventListener("click", () => { state.quizAnswers = {}; state.reviewing = false; save(); renderQuiz(); renderReview(); });

    // Spaced review banner
    function renderReview() {
      const box = $("reviewBanner"), p = Course.progress()[ID];
      box.hidden = !(state.reviewing || Course.isDue(p));
      if (box.hidden) return;
      box.innerHTML = state.reviewing
        ? "<strong>Review in progress.</strong> Answer every quiz question from memory, without reading the lesson first."
        : '<strong>Review due.</strong> Answer the quiz again from memory. All right: the next review moves further away. A mistake: it comes back tomorrow. <button class="btn btn-primary btn-sm" type="button">Start review</button>';
      const btn = box.querySelector("button");
      if (btn) btn.addEventListener("click", () => {
        state.reviewing = true; state.quizAnswers = {}; save(); renderQuiz(); renderReview();
        $("quizzes").scrollIntoView();
      });
    }

    // Device tasks
    GROUPS.forEach(g => {
      const card = document.createElement("div");
      card.className = "card";
      card.innerHTML = `<div style="margin-bottom:10px;"><span class="badge ${g.badge}">${g.device}</span></div>`;
      g.tasks.forEach(t => {
        const label = document.createElement("label");
        label.className = "hw-check-item";
        label.innerHTML = `<input type="checkbox" /><span>${t.optional ? "<em>Optional.</em> " : ""}${t.text}</span>`;
        const input = label.querySelector("input");
        input.checked = !!state.hwChecked[t.id];
        label.classList.toggle("checked", input.checked);
        input.addEventListener("change", () => { state.hwChecked[t.id] = input.checked; label.classList.toggle("checked", input.checked); save(); });
        card.appendChild(label);
      });
      $("hwLabContainer").appendChild(card);
    });

    function updateStats() {
      const labs = LABS.filter(l => state.labsPassed[l.id]).length;
      const answered = QUIZZES.filter(isAnswered).length, right = QUIZZES.filter(isRight).length;
      const tasks = TASKS.filter(t => state.hwChecked[t.id]).length;
      $("heroLabStat").textContent = `${labs} / ${LABS.length}`;
      $("heroQuizStat").textContent = `${right} / ${QUIZZES.length}`;
      $("heroHwStat").textContent = `${tasks} / ${TASKS.length}`;
      $("quizScoreBadge").textContent = `${right} right, ${answered} of ${QUIZZES.length} answered`;
      const done = !!Course.progress()[ID];
      const missing = [];
      if (labs < LABS.length) missing.push(`${LABS.length - labs} lab(s)`);
      if (answered < QUIZZES.length) missing.push(`${QUIZZES.length - answered} quiz question(s)`);
      const open = REQUIRED.filter(t => !state.hwChecked[t.id]).length;
      if (open) missing.push(`${open} real-project task(s)`);
      const btn = $("markCompleteBtn");
      btn.disabled = !done && missing.length > 0;
      btn.textContent = done ? "Undo complete" : `Mark ${ID} complete`;
      $("completeTitle").textContent = done ? `${ID} is complete` : missing.length ? `Still to do: ${missing.join(", ")}` : `${ID} is ready to complete`;
    }
    $("markCompleteBtn").addEventListener("click", () => {
      if (Course.progress()[ID]) Course.undo(ID); else Course.complete(ID);
      updateStats(); renderReview();
    });

    renderQuiz(); renderReview(); updateStats();
  });
})();
