/* ==========================================================================
   Reusable Multiple-Choice Code Quiz Engine (./assets/quiz.js)
   Features:
   - Code snippet rendering inside questions
   - Equal-visual-weight choices (no formatting giveaways)
   - Immediate feedback showing WHY your choice is right/wrong
     AND a full breakdown explaining EVERY single option
   - localStorage persistence + live score readout
   ========================================================================== */
(function () {
  const STORAGE_PREFIX = "ai_interview_course_quiz_";
  const LETTERS = ["A", "B", "C", "D", "E"];

  function escapeHtml(str) {
    return String(str)
      .replace(/&/g, "&amp;")
      .replace(/</g, "&lt;")
      .replace(/>/g, "&gt;")
      .replace(/"/g, "&quot;");
  }

  function loadQuizState(id) {
    try {
      const raw = localStorage.getItem(STORAGE_PREFIX + id);
      return raw ? JSON.parse(raw) : { answers: {} };
    } catch (_) {
      return { answers: {} };
    }
  }

  function saveQuizState(id, state) {
    try {
      localStorage.setItem(STORAGE_PREFIX + id, JSON.stringify(state));
    } catch (_) {
      // ignore storage errors
    }
  }

  function notifyProgress() {
    document.dispatchEvent(new CustomEvent("teach:progress"));
  }

  /**
   * createQuizSuite(container, config)
   * config = {
   *   id: string,
   *   lessonId: string,
   *   questions: Array<{
   *     id: string,
   *     tag: string,
   *     prompt: string,
   *     code?: string,
   *     codeLang?: string,
   *     options: Array<{ text: string, why: string }>,
   *     correctIndex: number,
   *     summary: string
   *   }>
   * }
   */
  window.createQuizSuite = function createQuizSuite(container, config) {
    const state = loadQuizState(config.id);
    if (!state.answers) state.answers = {};

    function computeScore() {
      let answered = 0;
      let correct = 0;
      for (const q of config.questions) {
        if (typeof state.answers[q.id] === "number") {
          answered++;
          if (state.answers[q.id] === q.correctIndex) correct++;
        }
      }
      return { answered, correct, total: config.questions.length };
    }

    function persist() {
      const s = computeScore();
      state.lessonId = config.lessonId || "";
      state.correct = s.correct;
      state.total = s.total;
      state.complete = s.answered === s.total;
      saveQuizState(config.id, state);
      notifyProgress();
    }

    function render() {
      const score = computeScore();
      const headerHtml = `
        <div class="quiz-section-header">
          <div style="font-size:0.84rem;color:var(--ink-muted);">
            Select an option to check immediately and inspect why <strong>every</strong> choice is right or wrong.
          </div>
          <div style="display:flex;align-items:center;gap:0.5rem;">
            <span class="quiz-score-pill">Score: ${score.correct}/${score.total} (${score.answered} answered)</span>
            ${score.answered > 0 ? `<button type="button" class="btn btn-sm" data-role="reset-all">Retry All</button>` : ""}
          </div>
        </div>
      `;

      const cardsHtml = config.questions
        .map((q, qi) => {
          const picked = state.answers[q.id];
          const isAnswered = typeof picked === "number";
          const isRight = isAnswered && picked === q.correctIndex;

          const optsHtml = q.options
            .map((opt, oi) => {
              let cls = "quiz-opt";
              if (isAnswered) {
                if (oi === q.correctIndex) cls += " is-correct";
                else if (oi === picked) cls += " is-wrong";
              }
              return `
                <button type="button" class="${cls}" data-qid="${escapeHtml(q.id)}" data-oi="${oi}" ${isAnswered ? "disabled" : ""}>
                  <span class="quiz-opt-letter">${LETTERS[oi]}</span>
                  <span>${escapeHtml(opt.text)}</span>
                </button>`;
            })
            .join("");

          let feedbackHtml = "";
          if (isAnswered) {
            const breakdownHtml = q.options
              .map((opt, oi) => {
                const label = oi === q.correctIndex ? "✓ Correct" : "✕ Incorrect";
                const color = oi === q.correctIndex ? "var(--sage)" : "var(--rust)";
                return `<div class="quiz-breakdown-item"><strong style="color:${color};">${LETTERS[oi]} (${label}):</strong> ${opt.why}</div>`;
              })
              .join("");

            feedbackHtml = `
              <div class="quiz-feedback ${isRight ? "correct" : "wrong"}">
                <strong>${isRight ? "✓ Spot on." : `✕ Not quite — the correct answer is ${LETTERS[q.correctIndex]}.`}</strong>
                <span> ${q.summary}</span>
                <div class="quiz-breakdown">${breakdownHtml}</div>
                <div class="quiz-actions">
                  <button type="button" class="btn btn-sm" data-role="retry-one" data-qid="${escapeHtml(q.id)}">Try this question again</button>
                </div>
              </div>
            `;
          }

          return `
            <article class="quiz-card">
              <div class="quiz-meta">
                <span>Question ${qi + 1} of ${config.questions.length}</span>
                <span class="badge badge-neutral">${escapeHtml(q.tag || "Audit")}</span>
              </div>
              <p class="quiz-question">${q.prompt}</p>
              ${q.code ? `<pre class="quiz-code"><code>${escapeHtml(q.code)}</code></pre>` : ""}
              <div class="quiz-options">${optsHtml}</div>
              ${feedbackHtml}
            </article>
          `;
        })
        .join("");

      container.innerHTML = headerHtml + cardsHtml;

      container.querySelectorAll(".quiz-opt").forEach((btn) => {
        btn.addEventListener("click", () => {
          const qid = btn.getAttribute("data-qid");
          const oi = parseInt(btn.getAttribute("data-oi"), 10);
          state.answers[qid] = oi;
          persist();
          render();
        });
      });

      container.querySelectorAll('[data-role="retry-one"]').forEach((btn) => {
        btn.addEventListener("click", () => {
          const qid = btn.getAttribute("data-qid");
          delete state.answers[qid];
          persist();
          render();
        });
      });

      const resetAll = container.querySelector('[data-role="reset-all"]');
      if (resetAll) {
        resetAll.addEventListener("click", () => {
          state.answers = {};
          persist();
          render();
        });
      }
    }

    render();
  };
})();
