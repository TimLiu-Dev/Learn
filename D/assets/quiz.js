/**
 * Reusable Multiple-Choice Quiz Engine for End-to-End Dating Lessons.
 * Reads JSON from <script type="application/json" id="quiz-data"> inside the lesson.
 * Features:
 * - Deterministic/fresh Fisher-Yates option shuffling (stored per lesson in localStorage
 *   so answer order stays stable across reloads, and re-shuffles cleanly on Reset Quiz)
 * - Persists user answers & score per lesson in localStorage
 * - Displays immediate feedback explaining BOTH why the correct option is right
 *   AND why every incorrect option is wrong.
 */
(function () {
  "use strict";

  const LETTERS = ["A", "B", "C", "D", "E", "F"];
  const QUIZ_STORAGE_PREFIX = "dating_mastery_quiz_v2:";

  function escapeHtml(str) {
    return String(str)
      .replace(/&/g, "&amp;")
      .replace(/</g, "&lt;")
      .replace(/>/g, "&gt;")
      .replace(/"/g, "&quot;")
      .replace(/'/g, "&#39;");
  }

  function getLessonKey() {
    const bodyId = document.body && document.body.getAttribute("data-lesson-id");
    if (bodyId) return bodyId;
    const path = window.location.pathname || "default";
    const file = path.split("/").pop() || "default";
    return file.replace(/\.html$/i, "");
  }

  function makeShuffledOrder(len) {
    const arr = Array.from({ length: len }, (_, i) => i);
    for (let i = arr.length - 1; i > 0; i -= 1) {
      const j = Math.floor(Math.random() * (i + 1));
      const tmp = arr[i];
      arr[i] = arr[j];
      arr[j] = tmp;
    }
    return arr;
  }

  function loadSavedState(storageKey, rawQuestions) {
    try {
      const raw = localStorage.getItem(storageKey);
      if (!raw) return null;
      const parsed = JSON.parse(raw);
      if (
        !parsed ||
        !Array.isArray(parsed.orders) ||
        !Array.isArray(parsed.answers) ||
        parsed.orders.length !== rawQuestions.length ||
        parsed.answers.length !== rawQuestions.length
      ) {
        return null;
      }
      for (let i = 0; i < rawQuestions.length; i += 1) {
        const expectedLen = rawQuestions[i].options.length;
        if (
          !Array.isArray(parsed.orders[i]) ||
          parsed.orders[i].length !== expectedLen
        ) {
          return null;
        }
      }
      return parsed;
    } catch (_) {
      return null;
    }
  }

  function saveState(storageKey, state) {
    try {
      localStorage.setItem(storageKey, JSON.stringify(state));
    } catch (_) {}
  }

  function initQuiz() {
    const dataEl = document.getElementById("quiz-data");
    const root = document.getElementById("quiz-root");
    if (!dataEl || !root) return;

    let rawQuestions;
    try {
      rawQuestions = JSON.parse(dataEl.textContent);
    } catch (err) {
      root.innerHTML = "<p>Quiz configuration error.</p>";
      return;
    }

    const storageKey = QUIZ_STORAGE_PREFIX + getLessonKey();
    let state = loadSavedState(storageKey, rawQuestions);
    if (!state) {
      state = {
        orders: rawQuestions.map((q) => makeShuffledOrder(q.options.length)),
        answers: new Array(rawQuestions.length).fill(null)
      };
      saveState(storageKey, state);
    }

    function getDisplayQuestion(qIdx) {
      const raw = rawQuestions[qIdx];
      const order = state.orders[qIdx];
      const options = order.map((origIdx) => raw.options[origIdx]);
      const explanations = order.map((origIdx) => raw.explanations[origIdx]);
      const correctIndex = order.indexOf(raw.correctIndex);
      return {
        prompt: raw.prompt,
        options,
        explanations,
        correctIndex
      };
    }

    function render() {
      const displayQuestions = rawQuestions.map((_, idx) => getDisplayQuestion(idx));
      const answeredCount = state.answers.filter((a) => a !== null).length;
      const correctCount = state.answers.reduce((acc, ans, idx) => {
        if (ans === null) return acc;
        return acc + (ans === displayQuestions[idx].correctIndex ? 1 : 0);
      }, 0);

      let html = `
        <div class="quiz-header">
          <h3 class="quiz-title">Retrieval Check — Scenario Quiz</h3>
          <div class="quiz-controls">
            <span class="quiz-score">Score: ${correctCount} / ${displayQuestions.length}</span>
            <button type="button" class="btn" id="quiz-reset-btn" title="Clears answers and re-randomizes option order">Reset &amp; Shuffle</button>
          </div>
        </div>
      `;

      displayQuestions.forEach((q, qIdx) => {
        const chosen = state.answers[qIdx];
        const isAnswered = chosen !== null;
        const isCorrect = chosen === q.correctIndex;

        html += `<div class="quiz-question" data-q="${qIdx}">`;
        html += `<p class="quiz-prompt">${qIdx + 1}. ${escapeHtml(q.prompt)}</p>`;
        html += `<div class="quiz-options">`;

        q.options.forEach((optText, oIdx) => {
          let cls = "quiz-opt";
          if (isAnswered) {
            if (oIdx === q.correctIndex) cls += " is-correct";
            else if (oIdx === chosen) cls += " is-wrong";
          }
          html += `
            <button
              type="button"
              class="${cls}"
              data-q="${qIdx}"
              data-o="${oIdx}"
              ${isAnswered ? "disabled" : ""}
            >
              <span class="quiz-opt-letter">${LETTERS[oIdx]}.</span>
              <span>${escapeHtml(optText)}</span>
            </button>
          `;
        });

        html += `</div>`;

        if (isAnswered) {
          html += `<div class="quiz-feedback">`;
          html += `<div class="quiz-verdict ${isCorrect ? "ok" : "bad"}">${
            isCorrect
              ? `Correct (${LETTERS[q.correctIndex]}).`
              : `Incorrect — you selected ${LETTERS[chosen]}, correct answer is ${LETTERS[q.correctIndex]}.`
          }</div>`;
          html += `<ul class="quiz-breakdown">`;
          q.options.forEach((_, oIdx) => {
            const right = oIdx === q.correctIndex;
            const tag = right ? "Why Correct" : "Why Wrong";
            html += `
              <li class="${right ? "correct-item" : ""}">
                <strong>${LETTERS[oIdx]} (${tag}):</strong> ${escapeHtml(q.explanations[oIdx])}
              </li>
            `;
          });
          html += `</ul></div>`;
        }

        html += `</div>`;
      });

      if (answeredCount === displayQuestions.length) {
        const pct = Math.round((correctCount / displayQuestions.length) * 100);
        const verdict =
          pct >= 80
            ? "Strong calibration. Complete the Field Micro-Rep below, then click 'Mark Lesson Complete' to update your Master Plan progress."
            : "Review the highlighted breakdowns and click 'Reset & Shuffle' to re-test before doing the Field Micro-Rep.";
        html += `
          <div class="quiz-summary">
            <strong>Final Score: ${correctCount} / ${displayQuestions.length} (${pct}%).</strong> ${escapeHtml(verdict)}
          </div>
        `;
      }

      root.innerHTML = html;

      root.querySelectorAll(".quiz-opt").forEach((btn) => {
        btn.addEventListener("click", function () {
          const qIdx = Number(this.getAttribute("data-q"));
          const oIdx = Number(this.getAttribute("data-o"));
          if (state.answers[qIdx] === null) {
            state.answers[qIdx] = oIdx;
            saveState(storageKey, state);
            render();
          }
        });
      });

      const resetBtn = document.getElementById("quiz-reset-btn");
      if (resetBtn) {
        resetBtn.addEventListener("click", function () {
          state = {
            orders: rawQuestions.map((q) => makeShuffledOrder(q.options.length)),
            answers: new Array(rawQuestions.length).fill(null)
          };
          saveState(storageKey, state);
          render();
        });
      }
    }

    render();
  }

  if (document.readyState === "loading") {
    document.addEventListener("DOMContentLoaded", initQuiz);
  } else {
    initQuiz();
  }
})();
