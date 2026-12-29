/* Reusable retrieval-practice quiz widget.
 * Automatically reports scores to progress.js (when loaded) for spaced-repetition scheduling.
 *
 * Usage:
 *   renderQuiz(container, questionsArray, { onRetry?: () => void, lessonId?: string });
 */
(function () {
  function shuffleIndices(n) {
    const arr = Array.from({ length: n }, (_, i) => i);
    for (let i = arr.length - 1; i > 0; i--) {
      const j = Math.floor(Math.random() * (i + 1));
      [arr[i], arr[j]] = [arr[j], arr[i]];
    }
    return arr;
  }

  function detectLessonId(qPrompt) {
    if (qPrompt) {
      const m = qPrompt.match(/^\[(\d{4})\]/);
      if (m) return m[1];
    }
    const btn = document.querySelector("[data-lesson-complete]");
    return btn ? btn.getAttribute("data-lesson-complete") : null;
  }

  function renderQuiz(container, questions, opts) {
    if (!container || !Array.isArray(questions)) return;
    const onRetry = opts && typeof opts.onRetry === "function" ? opts.onRetry : null;
    let correctCount = 0;
    let answeredCount = 0;

    function build() {
      correctCount = 0;
      answeredCount = 0;
      container.innerHTML = "";
      container.classList.add("quiz-container");

      questions.forEach((q, qi) => {
        const card = document.createElement("div");
        card.className = "quiz-card";

        const num = document.createElement("div");
        num.className = "quiz-qnum";
        num.textContent = `Retrieval Check ${qi + 1} of ${questions.length}`;
        card.appendChild(num);

        const prompt = document.createElement("p");
        prompt.className = "quiz-prompt";
        prompt.innerHTML = q.prompt;
        card.appendChild(prompt);

        const optsWrap = document.createElement("div");
        optsWrap.className = "quiz-options";

        const feedback = document.createElement("div");
        feedback.className = "quiz-feedback";
        feedback.setAttribute("aria-live", "polite");

        const order = shuffleIndices(q.options.length);
        const buttons = [];

        order.forEach((origIdx) => {
          const btn = document.createElement("button");
          btn.type = "button";
          btn.className = "quiz-option";
          btn.textContent = q.options[origIdx];
          btn.dataset.idx = String(origIdx);

          btn.addEventListener("click", () => {
            if (card.dataset.answered === "1") return;
            card.dataset.answered = "1";
            answeredCount++;

            const isRight = origIdx === q.answer;
            if (isRight) {
              correctCount++;
              btn.classList.add("selected-correct");
            } else {
              btn.classList.add("selected-wrong");
              buttons.forEach((b) => {
                if (Number(b.dataset.idx) === q.answer) {
                  b.classList.add("reveal-correct");
                }
              });
            }

            buttons.forEach((b) => {
              b.disabled = true;
            });

            // If in Mixed Review Lab ([00XX] prefix), update that lesson's spaced review interval!
            const taggedId = q.prompt && q.prompt.match(/^\[(\d{4})\]/);
            if (taggedId && typeof window.recordSpacedReviewItem === "function") {
              window.recordSpacedReviewItem(taggedId[1], isRight);
            }

            feedback.innerHTML =
              (isRight ? "<strong>Correct.</strong> " : "<strong>Not quite.</strong> ") +
              q.explanation;
            feedback.classList.add("show");
            updateSummary();
          });

          buttons.push(btn);
          optsWrap.appendChild(btn);
        });

        card.appendChild(optsWrap);
        card.appendChild(feedback);
        container.appendChild(card);
      });

      const summary = document.createElement("div");
      summary.className = "quiz-summary";
      summary.innerHTML =
        `<span class="quiz-score">Progress: 0 / ${questions.length} answered</span>` +
        `<button type="button" class="mem-btn">${onRetry ? "Draw Fresh Quiz" : "Shuffle & Retry"}</button>`;
      summary.querySelector("button").addEventListener("click", () => {
        if (onRetry) onRetry();
        else build();
      });
      container.appendChild(summary);
    }

    function updateSummary() {
      const el = container.querySelector(".quiz-score");
      if (!el) return;
      if (answeredCount < questions.length) {
        el.textContent = `Answered ${answeredCount} / ${questions.length} — Score so far: ${correctCount}`;
      } else {
        const lid = (opts && opts.lessonId) || detectLessonId(null);
        if (lid && !onRetry && typeof window.recordLessonQuizScore === "function") {
          window.recordLessonQuizScore(lid, correctCount, questions.length);
        }
        const msg =
          correctCount === questions.length
            ? "100% retrieval! Spaced review timer scheduled automatically."
            : "Re-read missed explanations, then hit Shuffle & Retry from memory.";
        el.textContent = `Score: ${correctCount} / ${questions.length} — ${msg}`;
      }
    }

    build();
  }

  window.renderQuiz = renderQuiz;
})();
