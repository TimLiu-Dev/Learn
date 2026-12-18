/* ==========================================================================
   QuizEngine — Reusable MCQ Code/Concept Quizzes, Retrieval Drills, & Mock Exams
   ========================================================================== */
(function () {
  "use strict";

  const LETTERS = ["A", "B", "C", "D", "E"];

  /* ------------------------------------------------------------------------
     1. Multiple Choice Quizzes (with per-option Why Right / Why Wrong)
     ------------------------------------------------------------------------ */
  function mountMCQQuiz(container) {
    const cfgEl = container.querySelector("script.quiz-config");
    if (!cfgEl) return;
    const cfg = JSON.parse(cfgEl.textContent);
    const questions = cfg.questions || [];
    const answers = {}; // qId -> chosenIdx

    const listEl = document.createElement("div");
    listEl.className = "mcq-quiz";

    const scoreBar = document.createElement("div");
    scoreBar.className = "quiz-scorebar";
    const scoreText = document.createElement("div");
    const resetBtn = document.createElement("button");
    resetBtn.type = "button";
    resetBtn.className = "btn btn-sm btn-ghost";
    resetBtn.textContent = "Reset Quiz";

    function updateScore() {
      const answered = Object.keys(answers).length;
      let correct = 0;
      questions.forEach((q) => {
        const chosen = answers[q.id];
        if (chosen !== undefined && q.options[chosen] && q.options[chosen].isCorrect) {
          correct += 1;
        }
      });
      scoreText.innerHTML = `<strong>Quiz Score:</strong> ${correct} / ${questions.length} correct (${answered}/${questions.length} answered)`;
      if (cfg.id) {
        try {
          localStorage.setItem(
            "math_interview_quiz_" + cfg.id,
            JSON.stringify({ correct, total: questions.length, answered })
          );
        } catch (_) {}
      }
    }

    scoreBar.appendChild(scoreText);
    scoreBar.appendChild(resetBtn);

    function render() {
      listEl.innerHTML = "";
      questions.forEach((q, qi) => {
        const card = document.createElement("div");
        card.className = "quiz-card";

        const head = document.createElement("div");
        head.className = "quiz-q-header";
        head.innerHTML = `<span class="quiz-q-num">Question ${qi + 1} of ${questions.length}${q.tag ? " · " + q.tag : ""}</span>`;
        card.appendChild(head);

        const promptP = document.createElement("p");
        promptP.innerHTML = q.prompt;
        card.appendChild(promptP);

        if (q.code) {
          const pre = document.createElement("pre");
          pre.className = "code-pre";
          const codeEl = document.createElement("code");
          codeEl.textContent = q.code;
          pre.appendChild(codeEl);
          card.appendChild(pre);
        }

        const optsWrap = document.createElement("div");
        optsWrap.className = "quiz-options";

        const feedbackBox = document.createElement("div");
        feedbackBox.className = "quiz-feedback";
        feedbackBox.hidden = answers[q.id] === undefined;

        q.options.forEach((opt, oi) => {
          const btn = document.createElement("button");
          btn.type = "button";
          btn.className = "quiz-opt";
          const chosenIdx = answers[q.id];
          if (chosenIdx !== undefined) {
            btn.disabled = true;
            if (chosenIdx === oi) {
              btn.classList.add(opt.isCorrect ? "selected-correct" : "selected-wrong");
            } else if (opt.isCorrect) {
              btn.classList.add("reveal-correct");
            }
          }

          const letterSpan = document.createElement("span");
          letterSpan.className = "opt-letter";
          letterSpan.textContent = LETTERS[oi] + ".";
          const textSpan = document.createElement("span");
          textSpan.textContent = opt.text;
          btn.appendChild(letterSpan);
          btn.appendChild(textSpan);

          btn.addEventListener("click", () => {
            answers[q.id] = oi;
            render();
            updateScore();
          });
          optsWrap.appendChild(btn);
        });

        if (answers[q.id] !== undefined) {
          const chosenOpt = q.options[answers[q.id]];
          const banner = document.createElement("div");
          banner.className = "feedback-banner " + (chosenOpt.isCorrect ? "correct" : "wrong");
          banner.textContent = chosenOpt.isCorrect
            ? `Correct (${LETTERS[answers[q.id]]}). ${q.takeaway || ""}`
            : `Not quite (${LETTERS[answers[q.id]]}). ${q.takeaway || ""}`;
          feedbackBox.appendChild(banner);

          const breakdown = document.createElement("div");
          breakdown.className = "option-breakdown";
          q.options.forEach((opt, oi) => {
            const item = document.createElement("div");
            item.className = "breakdown-item" + (opt.isCorrect ? " is-right" : "");
            const tag = opt.isCorrect ? "✓ Why correct" : "✗ Why wrong";
            item.innerHTML = `<strong>${LETTERS[oi]} (${tag}):</strong> `;
            const expSpan = document.createElement("span");
            expSpan.textContent = opt.explanation;
            item.appendChild(expSpan);
            breakdown.appendChild(item);
          });
          feedbackBox.appendChild(breakdown);
        }

        card.appendChild(optsWrap);
        card.appendChild(feedbackBox);
        listEl.appendChild(card);
      });
    }

    resetBtn.addEventListener("click", () => {
      Object.keys(answers).forEach((k) => delete answers[k]);
      render();
      updateScore();
    });

    container.innerHTML = "";
    container.appendChild(listEl);
    container.appendChild(scoreBar);
    render();
    updateScore();
  }

  /* ------------------------------------------------------------------------
     2. Inline Retrieval Drill (5-question quick check with instant shortcut)
     ------------------------------------------------------------------------ */
  function mountRetrievalDrill(container) {
    const cfgEl = container.querySelector("script.drill-config");
    if (!cfgEl) return;
    const cfg = JSON.parse(cfgEl.textContent);
    const items = cfg.items || [];
    let idx = 0;
    let score = 0;

    function parseNum(str) {
      const cleaned = str.trim().replace(/,/g, "").replace(/%$/, "");
      if (!cleaned) return NaN;
      if (cleaned.includes("/")) {
        const parts = cleaned.split("/");
        if (parts.length === 2 && !isNaN(Number(parts[0])) && !isNaN(Number(parts[1])) && Number(parts[1]) !== 0) {
          return Number(parts[0]) / Number(parts[1]);
        }
      }
      return Number(cleaned);
    }

    function renderItem() {
      if (idx >= items.length) {
        container.innerHTML = `
          <div class="callout success">
            <div class="callout-title">Warm-Up Complete: ${score} / ${items.length}</div>
            <p>Target mental pace: under 8 seconds per item. Re-run anytime to build fluency before moving to code.</p>
            <button type="button" class="btn btn-sm" data-action="restart">Drill Again</button>
          </div>`;
        container.querySelector('[data-action="restart"]').addEventListener("click", () => {
          idx = 0;
          score = 0;
          renderItem();
        });
        return;
      }

      const item = items[idx];
      container.innerHTML = `
        <div class="mock-topbar">
          <strong>${cfg.title || "Mental Retrieval Warm-Up"}</strong>
          <span class="badge accent tabular">Item ${idx + 1} / ${items.length} · Score ${score}</span>
        </div>
        <div class="prompt-stage tabular">${item.prompt}</div>
        <div class="exact-input-row">
          <input type="text" class="exact-input" placeholder="Exact number (e.g. 0.375 or 18)" aria-label="Answer" />
          <button type="button" class="btn btn-primary" data-action="submit">Check</button>
          <button type="button" class="btn btn-ghost" data-action="reveal">Show Shortcut</button>
        </div>
        <div class="drill-feedback" style="margin-top:0.8rem;" hidden></div>
      `;

      const input = container.querySelector(".exact-input");
      const submitBtn = container.querySelector('[data-action="submit"]');
      const revealBtn = container.querySelector('[data-action="reveal"]');
      const fb = container.querySelector(".drill-feedback");

      input.focus();

      function showFeedback(isCorrect, userSkipped) {
        fb.hidden = false;
        input.disabled = true;
        submitBtn.disabled = true;
        revealBtn.disabled = true;
        if (isCorrect) score += 1;

        fb.innerHTML = `
          <div class="feedback-banner ${isCorrect ? "correct" : "wrong"}">
            ${isCorrect ? "Exact match!" : userSkipped ? "Answer: " + item.answerDisplay : "Expected: " + item.answerDisplay}
          </div>
          <div class="callout" style="margin:0.5rem 0;">
            <div class="callout-title">Fastest Mental Shortcut</div>
            <p style="margin:0;">${item.shortcut}</p>
          </div>
          <button type="button" class="btn btn-sm btn-primary" data-action="next">${idx + 1 < items.length ? "Next Question ->" : "Finish Warm-Up"}</button>
        `;
        fb.querySelector('[data-action="next"]').addEventListener("click", () => {
          idx += 1;
          renderItem();
        });
      }

      function handleSubmit() {
        const val = parseNum(input.value);
        if (Number.isNaN(val)) return;
        const tol = item.tolerance || 1e-4;
        const ok = Math.abs(val - item.answer) <= tol;
        showFeedback(ok, false);
      }

      submitBtn.addEventListener("click", handleSubmit);
      input.addEventListener("keydown", (e) => {
        if (e.key === "Enter") handleSubmit();
      });
      revealBtn.addEventListener("click", () => showFeedback(false, true));
    }

    renderItem();
  }

  /* ------------------------------------------------------------------------
     3. Timed Mock Interview Engine (for Master Plan & Timed Sprints)
     ------------------------------------------------------------------------ */
  function randInt(min, max) {
    return Math.floor(Math.random() * (max - min + 1)) + min;
  }

  function pick(arr) {
    return arr[Math.floor(Math.random() * arr.length)];
  }

  function generateSpeedQuestion() {
    const kind = randInt(1, 5);
    if (kind === 1) {
      // × 25 or ÷ 25
      if (Math.random() < 0.5) {
        const a = randInt(12, 96);
        return {
          prompt: `${a} × 25 = ?`,
          answer: a * 25,
          answerDisplay: String(a * 25),
          shortcut: `(${a} × 100) ÷ 4 = ${a * 100} ÷ 4 = ${a * 25}`
        };
      }
      const q = randInt(6, 48);
      const n = q * 25;
      return {
        prompt: `${n} ÷ 25 = ?`,
        answer: q,
        answerDisplay: String(q),
        shortcut: `(${n} × 4) ÷ 100 = ${n * 4} ÷ 100 = ${q}`
      };
    }
    if (kind === 2) {
      // Eighths / Sixths fraction of a clean multiple
      const fracs = [
        { num: 1, den: 8, dec: 0.125 },
        { num: 3, den: 8, dec: 0.375 },
        { num: 5, den: 8, dec: 0.625 },
        { num: 7, den: 8, dec: 0.875 }
      ];
      const f = pick(fracs);
      const k = randInt(2, 16);
      const base = k * 8;
      const ans = k * f.num;
      return {
        prompt: `What is ${f.dec * 100}% of ${base}?`,
        answer: ans,
        answerDisplay: String(ans),
        shortcut: `${f.dec * 100}% = ${f.num}/8. (${base} ÷ 8) × ${f.num} = ${k} × ${f.num} = ${ans}`
      };
    }
    if (kind === 3) {
      // × 5 or % chunking (15%, 18%, 22%)
      const base = randInt(4, 30) * 10;
      const pct = pick([15, 18, 25, 35]);
      const ans = (base * pct) / 100;
      return {
        prompt: `${pct}% of ${base} = ?`,
        answer: ans,
        answerDisplay: String(ans),
        shortcut: `Use 10% (${base * 0.1}) and 5% (${base * 0.05}) / 1% (${base * 0.01}) chunks.`
      };
    }
    if (kind === 4) {
      // Difference of squares: (m - d)(m + d)
      const m = pick([20, 30, 40, 50, 60]);
      const d = randInt(2, 6);
      const ans = m * m - d * d;
      return {
        prompt: `${m - d} × ${m + d} = ?`,
        answer: ans,
        answerDisplay: String(ans),
        shortcut: `(${m} - ${d})(${m} + ${d}) = ${m}² - ${d}² = ${m * m} - ${d * d} = ${ans}`
      };
    }
    // Missing-operand arithmetic
    const a = randInt(11, 29);
    const b = randInt(6, 19);
    const prod = a * b;
    return {
      prompt: `${a} × ? = ${prod}`,
      answer: b,
      answerDisplay: String(b),
      shortcut: `${prod} ÷ ${a} = ${b} (check units digit: ${a % 10} × ${b % 10} ends in ${prod % 10})`
    };
  }

  function mountMockEngine(container) {
    const cfgEl = container.querySelector("script.mock-config");
    if (!cfgEl) return;
    const cfg = JSON.parse(cfgEl.textContent);

    let timerHandle = null;
    let perQTimer = null;

    function renderLobby() {
      clearInterval(timerHandle);
      clearInterval(perQTimer);
      container.innerHTML = `
        <div class="mock-topbar">
          <div>
            <strong>${cfg.title}</strong>
            <div style="font-size:0.86rem;color:var(--ink-muted);">${cfg.subtitle || ""}</div>
          </div>
          <span class="badge accent">${cfg.durationSeconds}s · ${cfg.mode === "sprint" ? "Procedural Endless" : (cfg.questions || []).length + " Questions"}</span>
        </div>
        <p style="margin-bottom:0.9rem;">${cfg.instructions}</p>
        <button type="button" class="btn btn-primary" data-action="start">Start Mock Practice</button>
      `;
      container.querySelector('[data-action="start"]').addEventListener("click", startRun);
    }

    function startRun() {
      let remaining = cfg.durationSeconds;
      let qIndex = 0;
      let correctCount = 0;
      let attemptedCount = 0;
      const history = [];
      let currentQ = cfg.mode === "sprint" ? generateSpeedQuestion() : cfg.questions[0];
      let qElapsed = 0;

      function finishRun(reason) {
        clearInterval(timerHandle);
        clearInterval(perQTimer);
        const accuracy = attemptedCount ? Math.round((correctCount / attemptedCount) * 100) : 0;
        const benchmarkMsg =
          cfg.mode === "sprint"
            ? correctCount >= 35
              ? "Epic Benchmark Hit (35+)"
              : `Current: ${correctCount} — Target 35–45+ in 120s`
            : `${correctCount} / ${(cfg.questions || []).length} correct (${accuracy}% accuracy on attempted)`;

        let reviewHtml = history
          .map(
            (h, i) => `
            <li class="test-item ${h.correct ? "pass" : "fail"}">
              <div class="test-item-head">
                <span>Q${i + 1}: ${h.prompt}</span>
                <span>${h.correct ? "✓" : "✗"}</span>
              </div>
              <div class="test-item-detail">Your answer: ${h.given || "(skipped)"} | Correct: ${h.expected} — ${h.shortcut || ""}</div>
            </li>`
          )
          .join("");

        container.innerHTML = `
          <div class="mock-topbar">
            <strong>${cfg.title} — Results</strong>
            <span class="badge ${correctCount >= (cfg.passThreshold || 1) ? "success" : "warn"}">${reason}</span>
          </div>
          <div class="callout ${correctCount >= (cfg.passThreshold || 1) ? "success" : ""}">
            <div class="callout-title">${benchmarkMsg}</div>
            <p style="margin:0;">Attempted: ${attemptedCount} · Correct: ${correctCount} · Accuracy: ${accuracy}%</p>
          </div>
          <ul class="test-list" style="margin:0.9rem 0;">${reviewHtml || "<li class='test-item'>No questions attempted.</li>"}</ul>
          <button type="button" class="btn btn-primary" data-action="retry">Run Again</button>
          <button type="button" class="btn btn-ghost" data-action="lobby">Back</button>
        `;
        container.querySelector('[data-action="retry"]').addEventListener("click", startRun);
        container.querySelector('[data-action="lobby"]').addEventListener("click", renderLobby);
      }

      function renderQuestion() {
        qElapsed = 0;
        if (cfg.mode !== "sprint" && qIndex >= cfg.questions.length) {
          finishRun("Completed");
          return;
        }
        currentQ = cfg.mode === "sprint" ? generateSpeedQuestion() : cfg.questions[qIndex];

        const qLabel =
          cfg.mode === "sprint"
            ? `Solved: ${correctCount} · Attempted: ${attemptedCount}`
            : `Question ${qIndex + 1} / ${cfg.questions.length}`;

        const specHtml = currentQ.spec
          ? `<pre class="code-pre" style="margin-bottom:0.8rem;border-radius:6px;"><code>${currentQ.spec.replace(/</g, "&lt;")}</code></pre>`
          : "";

        let inputHtml = "";
        if (currentQ.choices) {
          inputHtml = `<div class="quiz-options">${currentQ.choices
            .map(
              (c, ci) =>
                `<button type="button" class="quiz-opt" data-choice="${ci}"><span class="opt-letter">${LETTERS[ci]}.</span><span>${c}</span></button>`
            )
            .join("")}</div>`;
        } else {
          inputHtml = `
            <div class="exact-input-row">
              <input type="text" class="exact-input" placeholder="Exact answer" autocomplete="off" />
              <button type="button" class="btn btn-primary" data-action="submit">Submit</button>
              <button type="button" class="btn btn-ghost" data-action="skip">Skip</button>
            </div>`;
        }

        container.innerHTML = `
          <div class="mock-topbar">
            <strong>${cfg.title}</strong>
            <div style="display:flex;gap:0.5rem;align-items:center;">
              <span class="badge accent tabular" id="q-meta">${qLabel}</span>
              ${cfg.paceSeconds ? `<span class="badge tabular" id="pace-pill">Pace: 0s / ${cfg.paceSeconds}s</span>` : ""}
              <span class="timer-pill" id="timer-pill">${remaining}s</span>
            </div>
          </div>
          ${specHtml}
          <div class="prompt-stage tabular">${currentQ.prompt}</div>
          ${inputHtml}
          <div style="margin-top:0.85rem;">
            <button type="button" class="btn btn-sm btn-ghost" data-action="end-early">End Early</button>
          </div>
        `;

        container.querySelector('[data-action="end-early"]').addEventListener("click", () => finishRun("Ended early"));

        if (currentQ.choices) {
          container.querySelectorAll("[data-choice]").forEach((btn) => {
            btn.addEventListener("click", () => {
              const ci = Number(btn.getAttribute("data-choice"));
              const isRight = ci === currentQ.correctIndex;
              attemptedCount += 1;
              if (isRight) correctCount += 1;
              history.push({
                prompt: currentQ.prompt,
                given: currentQ.choices[ci],
                expected: currentQ.choices[currentQ.correctIndex],
                correct: isRight,
                shortcut: currentQ.shortcut
              });
              qIndex += 1;
              renderQuestion();
            });
          });
        } else {
          const inp = container.querySelector(".exact-input");
          const sub = container.querySelector('[data-action="submit"]');
          const skp = container.querySelector('[data-action="skip"]');
          inp.focus();

          function submitExact() {
            const raw = inp.value.trim();
            if (!raw) return;
            const num = Number(raw.replace(/,/g, ""));
            const ok = !Number.isNaN(num) && Math.abs(num - currentQ.answer) <= (currentQ.tolerance || 1e-4);
            attemptedCount += 1;
            if (ok) correctCount += 1;
            history.push({
              prompt: currentQ.prompt,
              given: raw,
              expected: currentQ.answerDisplay || String(currentQ.answer),
              correct: ok,
              shortcut: currentQ.shortcut
            });
            qIndex += 1;
            renderQuestion();
          }

          sub.addEventListener("click", submitExact);
          inp.addEventListener("keydown", (e) => {
            if (e.key === "Enter") submitExact();
          });
          skp.addEventListener("click", () => {
            history.push({
              prompt: currentQ.prompt,
              given: "",
              expected: currentQ.answerDisplay || String(currentQ.answer),
              correct: false,
              shortcut: currentQ.shortcut
            });
            qIndex += 1;
            renderQuestion();
          });
        }
      }

      renderQuestion();

      timerHandle = setInterval(() => {
        remaining -= 1;
        qElapsed += 1;
        const tPill = container.querySelector("#timer-pill");
        if (tPill) {
          tPill.textContent = remaining + "s";
          if (remaining <= 15) tPill.classList.add("urgent");
        }
        const pacePill = container.querySelector("#pace-pill");
        if (pacePill && cfg.paceSeconds) {
          pacePill.textContent = `Pace: ${qElapsed}s / ${cfg.paceSeconds}s`;
          if (qElapsed > cfg.paceSeconds) pacePill.classList.add("warn");
        }
        if (remaining <= 0) {
          finishRun("Time Up");
        }
      }, 1000);
    }

    renderLobby();
  }

  function initAll() {
    document.querySelectorAll(".quiz-host").forEach(mountMCQQuiz);
    document.querySelectorAll(".retrieval-drill").forEach(mountRetrievalDrill);
    document.querySelectorAll(".mock-engine").forEach(mountMockEngine);
  }

  if (document.readyState === "loading") {
    document.addEventListener("DOMContentLoaded", initAll);
  } else {
    initAll();
  }

  window.QuizEngine = { initAll };
})();
