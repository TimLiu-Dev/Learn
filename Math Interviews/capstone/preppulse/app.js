/* PrepPulse Dashboard Controller (Zero external deps, runs offline via file://) */
(function () {
  "use strict";

  const PP = window.PrepPulse;
  const { createRng } = PP.rng;
  const { gradeAnswer, formatAnswer } = PP.grader;
  const { generateSprintItem } = PP.generators.sprint;
  const { generateSeriesItem } = PP.generators.series;
  const { generateWordProblem } = PP.generators.wordProblems;
  const { runProgram } = PP.miis.interpreter;
  const { createExamState, reduceExam } = PP.exam.stateMachine;
  const { DEFAULT_RATING, updateRating, chooseDifficulty } = PP.adaptive.elo;
  const { loadHistory, saveSession, analyzeTopics, STORAGE_KEY } = PP.analytics.weakness;

  const SHL_BANK = [
    {
      topic: "shl_tables",
      difficulty: 2,
      prompt: "Table: Region East revenue rose from $1.2M (2025) to $1.5M (2026). What was the percent growth?",
      choices: ["20%", "25%", "30%", "15%"],
      correctIndex: 1,
      answer: "25%",
      explanation: "Divide the change by the starting value: (1.5 - 1.2) / 1.2 = 0.3 / 1.2 = 25%."
    },
    {
      topic: "shl_tables",
      difficulty: 2,
      prompt: "Operating margin moved from 18% to 25%. What is the relative percent increase in margin?",
      choices: ["7.0%", "28.0%", "38.9%", "42.0%"],
      correctIndex: 2,
      answer: "38.9%",
      explanation: "+7 percentage points relative to the starting 18% is 7 / 18 ≈ 38.9%."
    },
    {
      topic: "shl_tables",
      difficulty: 2,
      prompt: "Unit cost fell from $80 to $64. What percent increase would restore it back to $80?",
      choices: ["16%", "20%", "25%", "30%"],
      correctIndex: 2,
      answer: "25%",
      explanation: "Recovery uses the new base $64: +16 / 64 = 1/4 = 25%."
    },
    {
      topic: "shl_tables",
      difficulty: 3,
      prompt: "Q1 sales were $400k, Q2 grew 25%, Q3 fell 20%. What were Q3 sales ($k)?",
      answer: 400,
      explanation: "400 × 1.25 = 500; then 500 × 0.80 = 400 ($k)."
    }
  ];

  const CCAT_VERBAL_BANK = [
    {
      topic: "ccat_verbal",
      difficulty: 2,
      prompt: "Strict Syllogism: All servers are nodes. Some nodes are offline. Which MUST be true?",
      choices: [
        "Some servers are offline.",
        "Some nodes are servers.",
        "All nodes are servers.",
        "No servers are offline."
      ],
      correctIndex: 1,
      answer: "Some nodes are servers.",
      explanation: "Since all servers are nodes (non-empty), at least some nodes must be servers."
    },
    {
      topic: "ccat_verbal",
      difficulty: 1,
      prompt: "Analogy: EPHEMERAL is to PERMANENT as SPARSE is to:",
      choices: ["SCARCE", "BARREN", "ABUNDANT", "BRIEF"],
      correctIndex: 2,
      answer: "ABUNDANT",
      explanation: "Both pairs are direct antonyms."
    }
  ];

  let activeState = null;
  let timerId = null;
  let currentRatings = loadHistory(localStorage).ratings || {};

  // Tab switching
  document.querySelectorAll(".tab").forEach((btn) => {
    btn.addEventListener("click", () => {
      document.querySelectorAll(".tab").forEach((b) => b.classList.remove("active"));
      btn.classList.add("active");
      const target = btn.getAttribute("data-view");
      document.querySelectorAll(".view").forEach((v) => {
        const match = v.id === "view-" + target;
        v.hidden = !match;
        v.classList.toggle("active", match);
      });
      if (target === "analytics") renderAnalytics();
    });
  });

  function buildQuestionPool(modeKey, seed, adaptiveMode) {
    const rng = createRng(seed);
    const getDiff = (topic) =>
      adaptiveMode === "adaptive"
        ? chooseDifficulty(currentRatings[topic] || DEFAULT_RATING)
        : 2;

    if (modeKey === "epicSprint" || modeKey === "quant") {
      return Array.from({ length: 60 }, () =>
        generateSprintItem(rng, { difficulty: getDiff("arithmetic") })
      );
    }
    if (modeKey === "epicWords") {
      return ["workRate", "pipes", "ages", "meeting", "mixture", "doubling"].map((k) =>
        generateWordProblem(rng, { kind: k })
      );
    }
    if (modeKey === "ccat") {
      return [
        generateSeriesItem(rng, { kind: "letter", difficulty: getDiff("series") }),
        CCAT_VERBAL_BANK[0],
        generateSeriesItem(rng, { kind: "secondOrder", difficulty: getDiff("series") }),
        CCAT_VERBAL_BANK[1],
        generateSprintItem(rng, { kind: "percent", difficulty: getDiff("percents") }),
        generateSeriesItem(rng, { kind: "alternating", difficulty: 3 })
      ];
    }
    return SHL_BANK.slice();
  }

  function renderArena() {
    const st = activeState;
    if (!st) return;

    if (st.status === "finished") {
      clearInterval(timerId);
      finishAndShowResults();
      return;
    }

    const q = st.questions[st.index];
    document.getElementById("arena-mode-title").textContent = st.mode.label;
    document.getElementById("arena-score-pill").textContent = `Score: ${st.score}`;

    const timerEl = document.getElementById("arena-timer");
    timerEl.textContent = `${st.remainingSec}s`;
    timerEl.classList.toggle("urgent", st.remainingSec <= 15);

    const paceEl = document.getElementById("arena-pace-pill");
    if (st.mode.paceSec) {
      paceEl.hidden = false;
      paceEl.textContent = `Pace: ${st.elapsedOnCurrentSec}s / ${st.mode.paceSec}s`;
    } else {
      paceEl.hidden = true;
    }

    document.getElementById("q-meta").textContent =
      `Question ${st.index + 1} / ${st.questions.length} · Topic: ${q.topic} · Difficulty ${q.difficulty || 2}`;
    document.getElementById("q-prompt").textContent = q.prompt;

    const area = document.getElementById("q-input-area");
    area.innerHTML = "";

    if (q.choices) {
      const wrap = document.createElement("div");
      wrap.className = "choice-list";
      q.choices.forEach((choiceText, ci) => {
        const b = document.createElement("button");
        b.type = "button";
        b.className = "choice-btn";
        b.textContent = `${String.fromCharCode(65 + ci)}. ${choiceText}`;
        b.addEventListener("click", () => handleAnswer(ci === q.correctIndex, choiceText, q));
        wrap.appendChild(b);
      });
      area.appendChild(wrap);
    } else {
      const row = document.createElement("div");
      row.className = "exact-row";
      const inp = document.createElement("input");
      inp.type = "text";
      inp.placeholder = "Exact answer (e.g. 18, 3/8, 37.5%)";
      const sub = document.createElement("button");
      sub.type = "button";
      sub.className = "btn btn-primary";
      sub.textContent = "Submit";
      row.appendChild(inp);
      row.appendChild(sub);

      if (st.mode.allowSkip) {
        const skp = document.createElement("button");
        skp.type = "button";
        skp.className = "btn btn-ghost";
        skp.textContent = "Skip";
        skp.addEventListener("click", () => {
          activeState = reduceExam(activeState, { type: "SKIP" });
          renderArena();
        });
        row.appendChild(skp);
      }

      const submit = () => {
        if (!inp.value.trim()) return;
        const ok = gradeAnswer(inp.value, q.answer, { tolerance: q.tolerance || 1e-4 });
        handleAnswer(ok, inp.value.trim(), q);
      };
      sub.addEventListener("click", submit);
      inp.addEventListener("keydown", (e) => {
        if (e.key === "Enter") submit();
      });
      area.appendChild(row);
      inp.focus();
    }
  }

  function handleAnswer(isCorrect, given, q) {
    const topic = q.topic || "general";
    const oldR = currentRatings[topic] || DEFAULT_RATING;
    currentRatings[topic] = updateRating(oldR, q.difficulty || 2, isCorrect);
    activeState = reduceExam(activeState, { type: "ANSWER", isCorrect, given });
    renderArena();
  }

  function finishAndShowResults() {
    document.getElementById("arena-panel").hidden = true;
    document.getElementById("results-panel").hidden = false;

    const st = activeState;
    const total = st.correctCount + st.wrongCount + st.skippedCount;
    const acc = total ? Math.round((st.correctCount / total) * 100) : 0;

    saveSession(
      localStorage,
      {
        date: new Date().toISOString().slice(0, 16).replace("T", " "),
        mode: st.mode.label,
        seed: document.getElementById("seed-input").value,
        score: st.score,
        correct: st.correctCount,
        total,
        accuracyPct: acc,
        responses: st.responses
      },
      currentRatings
    );

    document.getElementById("results-summary").innerHTML = `
      <div class="stat-card"><div class="stat-val">${st.score}</div><div class="stat-lbl">Net Score</div></div>
      <div class="stat-card"><div class="stat-val">${st.correctCount}/${total}</div><div class="stat-lbl">Correct</div></div>
      <div class="stat-card"><div class="stat-val">${acc}%</div><div class="stat-lbl">Accuracy</div></div>
      <div class="stat-card"><div class="stat-val">${st.skippedCount}</div><div class="stat-lbl">Skipped</div></div>
    `;

    const rev = document.getElementById("results-review");
    rev.innerHTML = st.responses
      .map(
        (r, i) => `
        <li class="review-item ${r.correct ? "ok" : "bad"}">
          <strong>Q${i + 1} (${r.topic}, ${r.timeSec}s):</strong> ${r.prompt}<br />
          <span>Your answer: <code>${r.given || "(skipped)"}</code> · Expected: <code>${
            typeof r.expected === "number" ? formatAnswer(r.expected) : r.expected
          }</code></span><br />
          <span class="muted">${r.explanation}</span>
        </li>`
      )
      .join("");
  }

  document.getElementById("start-btn").addEventListener("click", () => {
    const modeKey = document.getElementById("mode-select").value;
    const seed = document.getElementById("seed-input").value.trim() || "default";
    const adaptive = document.getElementById("adaptive-toggle").value;
    const questions = buildQuestionPool(modeKey, seed, adaptive);

    activeState = createExamState(modeKey, questions);
    document.getElementById("lobby-panel").hidden = true;
    document.getElementById("results-panel").hidden = true;
    document.getElementById("arena-panel").hidden = false;
    document.getElementById("arena-seed-pill").textContent = `Seed: ${seed}`;

    clearInterval(timerId);
    timerId = setInterval(() => {
      activeState = reduceExam(activeState, { type: "TICK" });
      if (activeState.status === "finished") {
        renderArena();
      } else {
        const timerEl = document.getElementById("arena-timer");
        timerEl.textContent = `${activeState.remainingSec}s`;
        timerEl.classList.toggle("urgent", activeState.remainingSec <= 15);
        const paceEl = document.getElementById("arena-pace-pill");
        if (activeState.mode.paceSec) {
          paceEl.textContent = `Pace: ${activeState.elapsedOnCurrentSec}s / ${activeState.mode.paceSec}s`;
        }
      }
    }, 1000);

    renderArena();
  });

  document.getElementById("end-early-btn").addEventListener("click", () => {
    if (!activeState) return;
    activeState = reduceExam(activeState, { type: "FINISH" });
    renderArena();
  });

  document.getElementById("new-session-btn").addEventListener("click", () => {
    document.getElementById("results-panel").hidden = true;
    document.getElementById("lobby-panel").hidden = false;
  });

  // MIIS Playground
  document.getElementById("miis-run-btn").addEventListener("click", () => {
    const src = document.getElementById("miis-editor").value;
    const out = document.getElementById("miis-output");
    try {
      const res = runProgram(src);
      const lines = [
        "=== OUTPUTS ===",
        res.outputs.length ? res.outputs.join("\n") : "(no WRITE statements)",
        "\n=== STEP TRACE ===",
        ...res.trace.map((t) => `Step ${t.step} [${t.stmt}] -> ${JSON.stringify(t.value)} | env=${JSON.stringify(t.envSnapshot)}`)
      ];
      out.textContent = lines.join("\n");
    } catch (err) {
      out.textContent = "MIIS Error: " + err.message;
    }
  });

  document.getElementById("miis-sample-btn").addEventListener("click", () => {
    document.getElementById("miis-editor").value =
      'SET X = 2 + 3 * 4;\nSET Y = 11 # 4 + 3;\nWRITE Y _ X;\nSET Z = "15abc" + 5;\nWRITE Z;';
  });

  // Analytics view
  function renderAnalytics() {
    const hist = loadHistory(localStorage);
    const ratings = hist.ratings || {};
    const ratingKeys = Object.keys(ratings);
    document.getElementById("elo-cards").innerHTML = ratingKeys.length
      ? ratingKeys
          .map((k) => `<div class="stat-card"><div class="stat-val">${ratings[k]}</div><div class="stat-lbl">Elo · ${k}</div></div>`)
          .join("")
      : `<div class="stat-card"><div class="stat-val">${DEFAULT_RATING}</div><div class="stat-lbl">Default Elo (Run a session)</div></div>`;

    const allResponses = hist.sessions.flatMap((s) => s.responses || []);
    const topicStats = analyzeTopics(allResponses);
    document.getElementById("weakness-bars").innerHTML = topicStats.length
      ? topicStats
          .map(
            (t) => `
          <div class="bar-row">
            <strong>${t.topic}</strong>
            <div class="bar-track"><div class="bar-fill" style="width:${t.accuracyPct}%;"></div></div>
            <span>${t.accuracyPct}% (${t.avgTimeSec}s)</span>
          </div>`
          )
          .join("")
      : `<p class="muted">Complete at least one Assessment Arena session to populate topic weakness analytics.</p>`;

    document.getElementById("history-list").innerHTML = hist.sessions.length
      ? hist.sessions
          .map(
            (s) => `
          <li class="review-item">
            <strong>${s.mode}</strong> · ${s.date} · Score <code>${s.score}</code> (${s.correct}/${s.total}, ${s.accuracyPct}%) · Seed <code>${s.seed}</code>
          </li>`
          )
          .join("")
      : `<li class="review-item">No sessions recorded yet.</li>`;
  }

  document.getElementById("clear-history-btn").addEventListener("click", () => {
    localStorage.removeItem(STORAGE_KEY);
    currentRatings = {};
    renderAnalytics();
  });
})();
