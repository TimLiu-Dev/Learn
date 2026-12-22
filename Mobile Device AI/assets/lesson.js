/* Shared Interactive Engine for Mobile On-Device AI (2027) Lessons & Capstones */
(function () {
  const PROGRESS_KEY = "mobile_ai_2027_progress_v1";
  const THEME_KEY = "mobile_ai_2027_theme_v1";

  function readJSON(k, fb) { try { return JSON.parse(localStorage.getItem(k) || "null") ?? fb; } catch { return fb; } }
  function writeJSON(k, v) { try { localStorage.setItem(k, JSON.stringify(v)); } catch {} }

  // Theme initialization (available on every page including reference docs)
  const root = document.documentElement;
  const savedTheme = localStorage.getItem(THEME_KEY);
  if (savedTheme) root.setAttribute("data-theme", savedTheme);
  document.addEventListener("DOMContentLoaded", () => {
    const tBtn = document.getElementById("themeToggle");
    if (tBtn) {
      tBtn.addEventListener("click", () => {
        const next = root.getAttribute("data-theme") === "dark" ? "light" : "dark";
        root.setAttribute("data-theme", next);
        localStorage.setItem(THEME_KEY, next);
      });
    }
    // Code tabs & copy (works anywhere)
    document.querySelectorAll(".code-shell").forEach(shell => {
      const tabs = shell.querySelectorAll(".tab-btn");
      const panels = shell.querySelectorAll(".tab-panel");
      tabs.forEach(btn => {
        btn.addEventListener("click", () => {
          tabs.forEach(b => b.classList.remove("active"));
          panels.forEach(p => p.classList.remove("active"));
          btn.classList.add("active");
          const target = shell.querySelector("#tab-" + btn.dataset.tab);
          if (target) target.classList.add("active");
        });
      });
      const copyBtn = shell.querySelector(".copy-code-btn");
      if (copyBtn) {
        copyBtn.addEventListener("click", async () => {
          const pre = shell.querySelector(".tab-panel.active pre") || shell.querySelector("pre");
          if (!pre) return;
          try {
            await navigator.clipboard.writeText(pre.textContent);
            copyBtn.textContent = "Copied!";
            setTimeout(() => (copyBtn.textContent = "Copy Active Tab"), 1300);
          } catch { copyBtn.textContent = "Select & Copy"; }
        });
      }
    });

    // If lesson payload is present, hydrate labs, quizzes, hardware checklist & progress sync
    const cfg = window.LESSON_DATA;
    if (!cfg) return;

    const LESSON_ID = cfg.id;
    const STATE_KEY = "mobile_ai_2027_" + LESSON_ID.toLowerCase() + "_state_v1";
    const LABS = cfg.labs || [];
    const QUIZZES = cfg.quizzes || [];
    const HW_TASKS = cfg.hwTasks || [];
    const TOTAL_HW = HW_TASKS.reduce((s, g) => s + g.tasks.length, 0);

    let state = readJSON(STATE_KEY, { labsPassed: {}, labCode: {}, quizAnswers: {}, hwChecked: {} });
    function persistState() { writeJSON(STATE_KEY, state); updateStats(); }

    // Labs
    const labsEl = document.getElementById("labsContainer");
    if (labsEl) {
      LABS.forEach(lab => {
        const passed = !!state.labsPassed[lab.id];
        const saved = state.labCode[lab.id] ?? lab.starter;
        const card = document.createElement("div");
        card.className = "lab-card" + (passed ? " passed" : "");
        card.id = "card-" + lab.id;
        card.innerHTML = `
          <div class="lab-head">
            <div>
              <div style="display:flex;gap:7px;align-items:center;flex-wrap:wrap;margin-bottom:4px;">
                <span class="badge ${lab.badgeClass || "b-blue"}">${lab.badge}</span>
                <span class="badge b-dim">[BROWSER JS]</span>
                <span class="badge ${passed ? "b-green" : "b-dim"}" id="status-${lab.id}">${passed ? "PASSED" : "NOT PASSED"}</span>
              </div>
              <h3 style="margin:0;">${lab.title}</h3>
            </div>
          </div>
          <div class="lab-body">
            <p style="margin-top:0;font-size:0.9rem;color:var(--text-muted);">${lab.prompt}</p>
            <textarea class="lab-editor" id="editor-${lab.id}" spellcheck="false"></textarea>
            <div class="lab-toolbar">
              <button class="btn btn-success" type="button" id="run-${lab.id}">&#9654; Run Tests</button>
              ${lab.hints.map((_, i) => `<button class="btn btn-outline btn-sm" type="button" data-hint="${i}">Hint ${i + 1}</button>`).join("")}
              <button class="btn btn-outline btn-sm" type="button" id="solToggle-${lab.id}">Show Final Answer</button>
              <button class="btn btn-outline btn-sm" type="button" id="reset-${lab.id}" style="margin-left:auto;">Reset Code</button>
            </div>
            ${lab.hints.map((h, i) => `<div class="hint-box" id="hintbox-${lab.id}-${i}"><strong>Hint ${i + 1}:</strong> ${h}</div>`).join("")}
            <div class="solution-box" id="solbox-${lab.id}">
              <div style="display:flex;justify-content:space-between;align-items:center;padding:8px 12px;background:#101622;border-bottom:1px solid var(--border);font-size:0.76rem;color:#9aa8bd;font-family:var(--font-mono);">
                <span>Reference Solution</span>
                <button class="btn btn-primary btn-sm" type="button" id="applySol-${lab.id}">Load Into Editor</button>
              </div>
              <pre></pre>
            </div>
            <div class="console-out" id="console-${lab.id}"></div>
            <div class="test-results" id="results-${lab.id}"></div>
          </div>`;
        labsEl.appendChild(card);

        const editor = card.querySelector("#editor-" + lab.id);
        editor.value = saved;
        card.querySelector("#solbox-" + lab.id + " pre").textContent = lab.solution;
        editor.addEventListener("keydown", e => {
          if (e.key === "Tab") {
            e.preventDefault();
            const s = editor.selectionStart, end = editor.selectionEnd;
            editor.value = editor.value.substring(0, s) + "  " + editor.value.substring(end);
            editor.selectionStart = editor.selectionEnd = s + 2;
          }
        });
        editor.addEventListener("input", () => { state.labCode[lab.id] = editor.value; persistState(); });
        card.querySelectorAll("[data-hint]").forEach(hb => hb.addEventListener("click", () => {
          card.querySelector("#hintbox-" + lab.id + "-" + hb.dataset.hint).classList.toggle("open");
        }));
        card.querySelector("#solToggle-" + lab.id).addEventListener("click", function () {
          const box = card.querySelector("#solbox-" + lab.id);
          box.classList.toggle("open");
          this.textContent = box.classList.contains("open") ? "Hide Final Answer" : "Show Final Answer";
        });
        card.querySelector("#applySol-" + lab.id).addEventListener("click", () => {
          editor.value = lab.solution; state.labCode[lab.id] = lab.solution; persistState();
        });
        card.querySelector("#reset-" + lab.id).addEventListener("click", () => {
          editor.value = lab.starter; state.labCode[lab.id] = lab.starter;
          card.querySelector("#results-" + lab.id).innerHTML = "";
          card.querySelector("#console-" + lab.id).classList.remove("open");
          persistState();
        });
        card.querySelector("#run-" + lab.id).addEventListener("click", () => {
          const logs = [];
          const fakeConsole = {
            log: (...a) => logs.push(a.map(x => typeof x === "object" ? JSON.stringify(x) : String(x)).join(" ")),
            warn: (...a) => logs.push("[warn] " + a.join(" ")),
            error: (...a) => logs.push("[err] " + a.join(" "))
          };
          const resEl = card.querySelector("#results-" + lab.id);
          const conEl = card.querySelector("#console-" + lab.id);
          resEl.innerHTML = "";
          let fn;
          try {
            fn = new Function("console", `"use strict";\n${editor.value}\nreturn typeof ${lab.fnName} === "function" ? ${lab.fnName} : null;`)(fakeConsole);
            if (!fn) throw new Error(`Function "${lab.fnName}" not found.`);
          } catch (err) {
            resEl.innerHTML = `<div class="test-item fail"><span>Syntax/Load Error: ${err.message}</span><span>FAIL</span></div>`;
            state.labsPassed[lab.id] = false; setLabBadge(lab.id, false); persistState(); return;
          }
          let allPass = true;
          lab.tests.forEach(t => {
            try {
              const actual = fn(...JSON.parse(JSON.stringify(t.args)));
              const ok = JSON.stringify(actual) === JSON.stringify(t.expected);
              if (!ok) allPass = false;
              const row = document.createElement("div");
              row.className = "test-item " + (ok ? "pass" : "fail");
              row.innerHTML = `<span>${ok ? "✓" : "✗"} ${t.name}${ok ? "" : ` — expected <code>${JSON.stringify(t.expected)}</code>, got <code>${JSON.stringify(actual)}</code>`}</span><span>${ok ? "PASS" : "FAIL"}</span>`;
              resEl.appendChild(row);
            } catch (err) {
              allPass = false;
              const row = document.createElement("div");
              row.className = "test-item fail";
              row.innerHTML = `<span>✗ ${t.name} — runtime error: ${err.message}</span><span>FAIL</span>`;
              resEl.appendChild(row);
            }
          });
          if (logs.length) { conEl.textContent = logs.join("\n"); conEl.classList.add("open"); } else conEl.classList.remove("open");
          state.labsPassed[lab.id] = allPass; setLabBadge(lab.id, allPass); persistState();
        });
      });
    }
    function setLabBadge(id, ok) {
      const b = document.getElementById("status-" + id);
      if (b) { b.textContent = ok ? "PASSED" : "NOT PASSED"; b.className = "badge " + (ok ? "b-green" : "b-dim"); }
      const c = document.getElementById("card-" + id);
      if (c) c.classList.toggle("passed", ok);
    }

    // Quizzes
    const LETTERS = ["A", "B", "C", "D"];
    const quizEl = document.getElementById("quizContainer");
    function renderQuizzes() {
      if (!quizEl) return;
      quizEl.innerHTML = "";
      let correctCount = 0;
      QUIZZES.forEach((q, qIdx) => {
        const picked = state.quizAnswers[q.id];
        const answered = picked !== undefined;
        const isRight = picked === q.correct;
        if (isRight) correctCount++;
        const card = document.createElement("div");
        card.className = "quiz-card" + (answered ? (isRight ? " q-correct" : " q-wrong") : "");
        card.innerHTML = `
          <div style="display:flex;justify-content:space-between;align-items:center;gap:8px;">
            <span class="badge b-purple">Q${qIdx + 1} &middot; ${q.tag}</span>
            ${answered ? `<span class="badge ${isRight ? "b-green" : "b-red"}">${isRight ? "CORRECT" : "REVIEW"}</span>` : '<span class="badge b-dim">UNANSWERED</span>'}
          </div>
          <div class="quiz-q">${q.question}</div>
          ${q.code ? '<pre class="quiz-snippet"></pre>' : ""}
          <div class="quiz-options">
            ${q.options.map((o, idx) => {
              let cls = "quiz-opt";
              if (answered) { if (idx === q.correct) cls += " is-correct"; else if (idx === picked) cls += " is-wrong"; }
              return `<button type="button" class="${cls}" data-idx="${idx}"><span class="opt-letter">${LETTERS[idx]}</span><span>${o.text}</span></button>`;
            }).join("")}
          </div>
          <div class="quiz-explanations ${answered ? "open" : ""}">
            ${q.options.map((o, idx) => {
              const isC = idx === q.correct;
              return `<div class="exp-row ${isC ? "right" : "wrong"}"><strong>${LETTERS[idx]} (${isC ? "CORRECT" : "WRONG"}):</strong> ${o.why}</div>`;
            }).join("")}
          </div>`;
        if (q.code) card.querySelector(".quiz-snippet").textContent = q.code;
        card.querySelectorAll(".quiz-opt").forEach(btn => btn.addEventListener("click", () => {
          state.quizAnswers[q.id] = Number(btn.dataset.idx);
          persistState(); renderQuizzes();
        }));
        quizEl.appendChild(card);
      });
      const badge = document.getElementById("quizScoreBadge");
      if (badge) badge.textContent = `Score: ${correctCount} / ${QUIZZES.length} answered correctly`;
    }
    const resetQuizBtn = document.getElementById("resetQuizBtn");
    if (resetQuizBtn) resetQuizBtn.addEventListener("click", () => { state.quizAnswers = {}; persistState(); renderQuizzes(); });
    renderQuizzes();

    // Hardware Checklist
    const hwEl = document.getElementById("hwLabContainer");
    if (hwEl) {
      HW_TASKS.forEach(group => {
        const card = document.createElement("div");
        card.className = "card";
        card.innerHTML = `<div style="margin-bottom:10px;"><span class="badge ${group.badge}">[${group.device}]</span></div>`;
        group.tasks.forEach(t => {
          const checked = !!state.hwChecked[t.id];
          const lbl = document.createElement("label");
          lbl.className = "hw-check-item" + (checked ? " checked" : "");
          lbl.innerHTML = `<input type="checkbox" ${checked ? "checked" : ""} /><span>${t.text}</span>`;
          const inp = lbl.querySelector("input");
          inp.addEventListener("change", () => { state.hwChecked[t.id] = inp.checked; lbl.classList.toggle("checked", inp.checked); persistState(); });
          card.appendChild(lbl);
        });
        hwEl.appendChild(card);
      });
    }

    // Completion sync
    function updateStats() {
      const ld = LABS.filter(l => !!state.labsPassed[l.id]).length;
      const qr = QUIZZES.filter(q => state.quizAnswers[q.id] === q.correct).length;
      const hd = Object.values(state.hwChecked).filter(Boolean).length;
      const hl = document.getElementById("heroLabStat"); if (hl) hl.textContent = `${ld} / ${LABS.length}`;
      const hq = document.getElementById("heroQuizStat"); if (hq) hq.textContent = `${qr} / ${QUIZZES.length}`;
      const hh = document.getElementById("heroHwStat"); if (hh) hh.textContent = `${hd} / ${TOTAL_HW}`;
      const mp = readJSON(PROGRESS_KEY, {});
      const done = !!mp[LESSON_ID];
      const mb = document.getElementById("markCompleteBtn");
      if (mb) mb.textContent = done ? `✓ ${LESSON_ID} Completed (Undo)` : `Mark ${LESSON_ID} Complete`;
      const ct = document.getElementById("completeTitle");
      if (ct) ct.textContent = done ? `${LESSON_ID} Complete — Synced to Master Plan!` : `Progress: ${ld}/${LABS.length} Labs · ${qr}/${QUIZZES.length} Quiz · ${hd}/${TOTAL_HW} Device Tasks`;
    }
    const mb = document.getElementById("markCompleteBtn");
    if (mb) mb.addEventListener("click", () => {
      const mp = readJSON(PROGRESS_KEY, {});
      mp[LESSON_ID] = !mp[LESSON_ID];
      writeJSON(PROGRESS_KEY, mp);
      updateStats();
    });

    updateStats();
  });
})();
