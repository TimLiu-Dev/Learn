/* ==========================================================================
   Stateful Code Quiz Engine + Course Mastery Tracker (./assets/quiz.js)
   - Renders shuffled code MCQs with per-option "Why Right / Why Wrong"
   - Persists quiz answers, lesson checkpoints, and capstone slices in
     localStorage (`jsm_2027_progress_v1`) across sessions
   - Hydrates live mastery badges and progress bar on master-plan.html
   ========================================================================== */

(function () {
  const STORAGE_KEY = "jsm_2027_progress_v1";

  function loadStore() {
    try {
      const raw = localStorage.getItem(STORAGE_KEY);
      if (raw) {
        const parsed = JSON.parse(raw);
        return {
          quizzes: parsed.quizzes || {},
          wins: parsed.wins || {},
          capstone: parsed.capstone || {},
          lastLesson: parsed.lastLesson || ""
        };
      }
    } catch (_) {}
    return { quizzes: {}, wins: {}, capstone: {}, lastLesson: "" };
  }

  function saveStore(store) {
    try {
      localStorage.setItem(STORAGE_KEY, JSON.stringify(store));
    } catch (_) {}
  }

  window.JSMStore = { load: loadStore, save: saveStore, KEY: STORAGE_KEY };

  function escapeHtml(str) {
    return String(str)
      .replace(/&/g, "&amp;")
      .replace(/</g, "&lt;")
      .replace(/>/g, "&gt;")
      .replace(/"/g, "&quot;")
      .replace(/'/g, "&#39;");
  }

  function formatInlineCode(str) {
    return escapeHtml(str).replace(/`([^`]+)`/g, "<code>$1</code>");
  }

  function shuffleArray(items) {
    const arr = items.slice();
    for (let i = arr.length - 1; i > 0; i--) {
      const j = Math.floor(Math.random() * (i + 1));
      [arr[i], arr[j]] = [arr[j], arr[i]];
    }
    return arr;
  }

  function getLessonIdFromPath() {
    const m = (window.location.pathname || "").match(/(\d{4})-([^/]+\.html)$/);
    return m ? { num: m[1], rel: `lessons/${m[1]}-${m[2]}` } : null;
  }

  function initLessonPage(lessonInfo) {
    const store = loadStore();
    store.lastLesson = lessonInfo.rel;
    saveStore(store);

    const containers = document.querySelectorAll(".quiz-widget[data-quiz-id]");
    const scoreEl = document.getElementById("quiz-score-value");
    const totalEl = document.getElementById("quiz-total-value");
    const statusEl = document.getElementById("quiz-mastery-status");
    const initialStatus = statusEl
      ? statusEl.textContent
      : "Complete all quizzes below to verify lesson mastery.";

    const lessonQuizIds = [];
    containers.forEach((c, i) => {
      lessonQuizIds.push(c.getAttribute("data-quiz-id") || `${lessonInfo.num}-q${i + 1}`);
    });

    if (totalEl) totalEl.textContent = String(containers.length);

    function updateScoreboard() {
      const cur = loadStore();
      let correctCount = 0;
      let answeredCount = 0;
      lessonQuizIds.forEach((id) => {
        if (cur.quizzes[id]) {
          answeredCount++;
          if (cur.quizzes[id].correct) correctCount++;
        }
      });
      if (scoreEl) scoreEl.textContent = String(correctCount);
      if (statusEl) {
        if (answeredCount === 0) {
          statusEl.textContent = initialStatus;
        } else if (correctCount === containers.length && answeredCount === containers.length) {
          statusEl.textContent = "All quizzes verified and saved! Check off your Tangible Win below.";
        } else {
          statusEl.textContent = `${answeredCount}/${containers.length} answered (${correctCount} correct) — review the option breakdowns carefully.`;
        }
      }
    }

    containers.forEach((container, index) => {
      const dataScript = container.querySelector("script.quiz-data[type='application/json']");
      if (!dataScript) return;

      let quiz;
      try {
        quiz = JSON.parse(dataScript.textContent);
      } catch (err) {
        container.innerHTML = `<p>Quiz configuration error: ${escapeHtml(err.message)}</p>`;
        return;
      }

      const quizId = container.getAttribute("data-quiz-id") || `${lessonInfo.num}-q${index + 1}`;
      const letters = ["A", "B", "C", "D", "E"];
      let activeOptions = shuffleArray(quiz.options || []);

      const card = document.createElement("div");
      card.className = "quiz-card";
      const codeHtml = quiz.code ? `<pre><code>${escapeHtml(quiz.code)}</code></pre>` : "";

      card.innerHTML = `
        <div class="quiz-header">
          <span><strong>Quiz ${index + 1}</strong> · ${escapeHtml(quiz.tag || "Code Verification")}</span>
          <button type="button" class="btn-small quiz-reset" hidden>Reset</button>
        </div>
        <p class="quiz-prompt">${formatInlineCode(quiz.prompt)}</p>
        ${codeHtml}
        <div class="quiz-options" role="group" aria-label="Quiz options"></div>
        <div class="quiz-feedback" hidden></div>
      `;

      container.appendChild(card);

      const optionsContainer = card.querySelector(".quiz-options");
      const feedbackEl = card.querySelector(".quiz-feedback");
      const resetBtn = card.querySelector(".quiz-reset");

      function renderOptions() {
        optionsContainer.innerHTML = activeOptions
          .map((opt, idx) => {
            const key = letters[idx] || String(idx + 1);
            const labelHtml = opt.isCode
              ? `<code>${escapeHtml(opt.text)}</code>`
              : formatInlineCode(opt.text);
            return `
              <button type="button" class="quiz-option" data-opt-index="${idx}">
                <span class="quiz-option-key">${key}.</span>
                <span>${labelHtml}</span>
              </button>
            `;
          })
          .join("");

        optionsContainer.querySelectorAll(".quiz-option").forEach((btn) => {
          btn.addEventListener("click", () => {
            const idx = Number(btn.getAttribute("data-opt-index"));
            renderFeedback(idx, true);
          });
        });
      }

      function renderFeedback(selectedIdx, persist) {
        const chosen = activeOptions[selectedIdx];
        if (!chosen) return;
        const isCorrect = Boolean(chosen.correct);

        if (persist) {
          const cur = loadStore();
          cur.quizzes[quizId] = {
            lesson: lessonInfo.num,
            correct: isCorrect,
            chosenText: chosen.text,
            ts: Date.now()
          };
          saveStore(cur);
        }
        updateScoreboard();

        const optionButtons = optionsContainer.querySelectorAll(".quiz-option");
        optionButtons.forEach((btn, idx) => {
          btn.disabled = true;
          btn.classList.remove("is-correct", "is-wrong");
          if (activeOptions[idx].correct) {
            btn.classList.add("is-correct");
          } else if (idx === selectedIdx) {
            btn.classList.add("is-wrong");
          }
        });

        const breakdownItems = activeOptions
          .map((opt, idx) => {
            const key = letters[idx];
            const statusLabel = opt.correct ? "Why Correct" : "Why Wrong";
            const itemClass = [
              opt.correct ? "is-right-item" : "is-wrong-item",
              idx === selectedIdx ? "is-selected-item" : ""
            ]
              .filter(Boolean)
              .join(" ");
            const yourPick = idx === selectedIdx ? " (Your pick)" : "";
            return `
              <li class="${itemClass}">
                <strong>${key} — ${statusLabel}${yourPick}:</strong> ${formatInlineCode(opt.why)}
              </li>
            `;
          })
          .join("");

        feedbackEl.innerHTML = `
          <div class="quiz-verdict ${isCorrect ? "ok" : "wrong"}">
            ${
              isCorrect
                ? `Correct (${letters[selectedIdx]}). Full option breakdown:`
                : `Not quite (${letters[selectedIdx]}). Review why the right option works and why each distractor fails:`
            }
          </div>
          <ul class="quiz-breakdown">${breakdownItems}</ul>
        `;
        feedbackEl.hidden = false;
        resetBtn.hidden = false;
      }

      resetBtn.addEventListener("click", () => {
        const cur = loadStore();
        delete cur.quizzes[quizId];
        saveStore(cur);
        activeOptions = shuffleArray(quiz.options || []);
        updateScoreboard();
        renderOptions();
        feedbackEl.hidden = true;
        feedbackEl.innerHTML = "";
        resetBtn.hidden = true;
      });

      renderOptions();

      // Hydrate saved answer if present
      const saved = loadStore().quizzes[quizId];
      if (saved && saved.chosenText) {
        const savedIdx = activeOptions.findIndex((o) => o.text === saved.chosenText);
        if (savedIdx >= 0) {
          renderFeedback(savedIdx, false);
        }
      }
    });

    // Enhance .callout-win with stateful completion toggle
    const winBox = document.querySelector(".callout-win");
    if (winBox && !winBox.querySelector(".win-toggle-row")) {
      const row = document.createElement("label");
      row.className = "win-toggle-row";
      const checked = Boolean(loadStore().wins[lessonInfo.num]);
      row.innerHTML = `
        <input type="checkbox" ${checked ? "checked" : ""} />
        <span><strong>Mark Lesson ${lessonInfo.num} Actionable Checkpoint Complete</strong> (synced to Master Plan)</span>
      `;
      const cb = row.querySelector("input");
      cb.addEventListener("change", () => {
        const cur = loadStore();
        if (cb.checked) cur.wins[lessonInfo.num] = true;
        else delete cur.wins[lessonInfo.num];
        saveStore(cur);
      });
      winBox.appendChild(row);
    }

    updateScoreboard();
  }

  function initMasterPlanPage() {
    const dashboard = document.getElementById("master-progress-dashboard");
    const rows = document.querySelectorAll("tr[data-lesson-num]");
    if (!dashboard && rows.length === 0) return;

    function renderMasterProgress() {
      const store = loadStore();
      let masteredUnits = 0;
      let totalCorrectQuizzes = 0;
      let totalWins = 0;
      let nextUnfinishedHref = "lessons/0001-the-tech-hiring-funnel-and-ats-parsing.html";
      let nextUnfinishedLabel = "Start Lesson 0001";
      let foundNext = false;

      rows.forEach((tr) => {
        const num = tr.getAttribute("data-lesson-num"); // "0001" .. "0020"
        const nInt = parseInt(num, 10);
        const prefix = `l${nInt}-q`;
        let qCorrect = 0;
        let qAnswered = 0;
        for (let q = 1; q <= 3; q++) {
          const rec = store.quizzes[`${prefix}${q}`];
          if (rec) {
            qAnswered++;
            if (rec.correct) qCorrect++;
          }
        }
        totalCorrectQuizzes += qCorrect;
        const winDone = Boolean(store.wins[num]);
        if (winDone) totalWins++;

        const badgeCell = tr.querySelector(".status-cell");
        const linkEl = tr.querySelector("a[href^='lessons/']");
        const isMastered = qCorrect === 3;
        if (isMastered) masteredUnits++;

        if (!isMastered && !foundNext && linkEl) {
          foundNext = true;
          nextUnfinishedHref = linkEl.getAttribute("href");
          nextUnfinishedLabel = qAnswered > 0 || winDone ? `Resume Lesson ${num}` : `Next: Lesson ${num}`;
        }

        if (badgeCell) {
          if (isMastered && winDone) {
            badgeCell.innerHTML = `<span class="badge badge-ready">Mastered · 3/3 + Win ✓</span>`;
          } else if (isMastered) {
            badgeCell.innerHTML = `<span class="badge badge-ready">Quizzes 3/3 ✓</span>`;
          } else if (qAnswered > 0 || winDone) {
            badgeCell.innerHTML = `<span class="badge badge-track-b">In Progress · ${qCorrect}/3</span>`;
          } else {
            badgeCell.innerHTML = `<span class="badge">Ready · 0/3</span>`;
          }
        }
      });

      const totalUnits = rows.length || 20;
      const pct = Math.round((masteredUnits / totalUnits) * 100);

      if (dashboard) {
        dashboard.innerHTML = `
          <div class="progress-header">
            <span><strong>Your Saved Progress:</strong> ${masteredUnits} / ${totalUnits} Units Mastered (${pct}%) · ${totalCorrectQuizzes} / ${totalUnits * 3} Quizzes Verified · ${totalWins} / ${totalUnits} Checkpoints Done</span>
            <span class="badge ${masteredUnits === totalUnits ? "badge-ready" : "badge-track-a"}">${masteredUnits === totalUnits ? "Course Complete!" : "Saved Locally"}</span>
          </div>
          <div class="progress-track" aria-label="Course completion progress">
            <div class="progress-fill" style="width:${pct}%"></div>
          </div>
          <div class="progress-actions">
            <a class="btn-primary" href="${escapeHtml(nextUnfinishedHref)}">${escapeHtml(nextUnfinishedLabel)} &rarr;</a>
            <a class="btn-small" href="review.html" style="text-decoration:none;">Spaced Review Deck (${masteredUnits > 0 ? `${masteredUnits} units unlocked` : "Interleaved Quiz Practice"})</a>
            <button type="button" class="btn-small" id="jsm-export-btn">Export Progress JSON</button>
            <button type="button" class="btn-small" id="jsm-reset-all-btn">Reset All Progress</button>
          </div>
        `;

        const expBtn = document.getElementById("jsm-export-btn");
        if (expBtn) {
          expBtn.addEventListener("click", () => {
            const blob = new Blob([JSON.stringify(loadStore(), null, 2)], { type: "application/json" });
            const url = URL.createObjectURL(blob);
            const a = document.createElement("a");
            a.href = url;
            a.download = "job-search-mastery-progress-2027.json";
            a.click();
            URL.revokeObjectURL(url);
          });
        }

        const resetAllBtn = document.getElementById("jsm-reset-all-btn");
        if (resetAllBtn) {
          resetAllBtn.addEventListener("click", () => {
            if (window.confirm("Reset all saved quiz scores and lesson checkpoints?")) {
              saveStore({ quizzes: {}, wins: {}, capstone: {}, lastLesson: "" });
              renderMasterProgress();
            }
          });
        }
      }
    }

    renderMasterProgress();
  }

  function boot() {
    const lessonInfo = getLessonIdFromPath();
    if (lessonInfo) {
      initLessonPage(lessonInfo);
    }
    initMasterPlanPage();
  }

  if (document.readyState === "loading") {
    document.addEventListener("DOMContentLoaded", boot);
  } else {
    boot();
  }
})();
