/* PrepPulse Dashboard Controller (Zero external deps, runs offline via file://) */
(function () {
  "use strict";

  const PP = window.PrepPulse;
  const { createRng } = PP.rng;
  const { gradeAnswer, formatAnswer, roundTo } = PP.grader;
  const { generateSprintItem } = PP.generators.sprint;
  const { generateSeriesItem } = PP.generators.series;
  const { KINDS: WORD_KINDS, generateWordProblem } = PP.generators.wordProblems;
  const { solveOrderings } = PP.logic.constraints;
  const { runProgram } = PP.miis.interpreter;
  const { createExamState, reduceExam } = PP.exam.stateMachine;
  const { DEFAULT_RATING, updateRating, chooseDifficulty } = PP.adaptive.elo;
  const { loadHistory, saveSession, analyzeTopics, STORAGE_KEY } = PP.analytics.weakness;

  function escapeHtml(val) {
    return String(val == null ? "" : val)
      .replace(/&/g, "&amp;")
      .replace(/</g, "&lt;")
      .replace(/>/g, "&gt;")
      .replace(/"/g, "&quot;");
  }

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
    },
    {
      topic: "ccat_verbal",
      difficulty: 2,
      prompt: "Analogy: MITIGATE is to SEVERITY as ALLEVIATE is to:",
      choices: ["PAIN", "CAUSE", "INCREASE", "SYMPTOM"],
      correctIndex: 0,
      answer: "PAIN",
      explanation: "Verb to what it reduces: MITIGATE reduces SEVERITY; ALLEVIATE reduces PAIN."
    },
    {
      topic: "ccat_verbal",
      difficulty: 2,
      prompt: "Strict Syllogism: No static assets use cookies. All hero images are static assets. Therefore:",
      choices: [
        "Some hero images use cookies.",
        "No hero images use cookies.",
        "All cookie-free files are hero images.",
        "Some static assets are not cached."
      ],
      correctIndex: 1,
      answer: "No hero images use cookies.",
      explanation: "Hero images are a subset of static assets, which are disjoint from cookie users."
    }
  ];

  function buildLogicConstraintItem(rng) {
    const names = rng.shuffle(["Alice", "Bob", "Cara", "Dan"]);
    const [n0, n1, n2, n3] = names;
    const rules = [
      { type: "atPosition", a: n0, pos: 0 },
      { type: "before", a: n1, b: n2 },
      { type: "adjacent", a: n2, b: n3 },
      { type: "notPosition", a: n3, pos: 2 }
    ];
    const valid = solveOrderings(names, rules)[0]; // [n0, n1, n2, n3]
    const choices = rng.shuffle([n0, n1, n2, n3]);
    return {
      topic: "logic_constraints",
      difficulty: 3,
      prompt: `4 speakers (${names.join(", ")}) present 1st–4th. ${n0} is 1st. ${n1} is before ${n2}. ${n2} and ${n3} are adjacent, and ${n3} is NOT 3rd. Who presents 4th?`,
      choices,
      correctIndex: choices.indexOf(valid[3]),
      answer: valid[3],
      explanation: `Unique valid schedule via constraint solver: ${valid.join(" -> ")}, so ${valid[3]} is 4th.`
    };
  }

  function buildShlPool(rng) {
    const baseRev = rng.pick([1.2, 1.6, 2.0, 2.4]);
    const growthPct = rng.pick([25, 20, 50]);
    const nextRev = roundTo(baseRev * (1 + growthPct / 100), 2);
    const trapPct = roundTo(((nextRev - baseRev) / nextRev) * 100, 1);
    const q1Choices = rng.shuffle([`${growthPct}%`, `${trapPct}%`, `${growthPct + 5}%`, `${Math.max(5, growthPct - 10)}%`]);

    const m1 = rng.pick([15, 16, 20]);
    const deltaPp = rng.pick([3, 4, 5]);
    const m2 = m1 + deltaPp;
    const relMargin = roundTo((deltaPp / m1) * 100, 1);

    const budget = rng.pick([600, 800, 1000]);
    const share = rng.pick([20, 25, 30]);
    const bump = rng.pick([10, 20, 25]);
    const targetVal = roundTo(budget * (share / 100) * (1 + bump / 100), 2);

    const dropPct = rng.pick([20, 25]);
    const recoverPct = dropPct === 20 ? 25 : 33.33;

    return [
      {
        topic: "shl_tables",
        difficulty: 2,
        prompt: `Table: Region North revenue rose from $${baseRev}M (2025) to $${nextRev}M (2026). What was the percent growth?`,
        choices: q1Choices,
        correctIndex: q1Choices.indexOf(`${growthPct}%`),
        answer: `${growthPct}%`,
        explanation: `Divide change by STARTING base: (${nextRev} - ${baseRev}) / ${baseRev} = ${growthPct}% (${trapPct}% divides by ending value).`
      },
      {
        topic: "shl_tables",
        difficulty: 2,
        prompt: `Operating margin moved from ${m1}% to ${m2}%. What is the relative percent increase in margin (rounded to 1 decimal)?`,
        answer: relMargin,
        tolerance: 0.15,
        explanation: `+${deltaPp} percentage points relative to starting ${m1}% is ${deltaPp} / ${m1} ≈ ${relMargin}%.`
      },
      {
        topic: "shl_tables",
        difficulty: 3,
        prompt: `SHL Verify Interactive Bar Target: Total 2027 Infra Budget is $${budget}k. Data Platform holds ${share}% of budget and grows +${bump}% next quarter. Enter exact target ($k):`,
        answer: targetVal,
        explanation: `${share}% of $${budget}k = $${(budget * share) / 100}k; × ${1 + bump / 100} = $${targetVal}k.`
      },
      {
        topic: "shl_tables",
        difficulty: 2,
        prompt: `Unit cloud cost dropped by ${dropPct}% in Q1. What percent increase in Q2 restores it to the original cost (up to 2 decimals)?`,
        answer: recoverPct,
        tolerance: 0.05,
        explanation: `After × ${(100 - dropPct) / 100}, recovery factor is 100 / ${100 - dropPct} -> +${recoverPct}%.`
      },
      {
        topic: "shl_tables",
        difficulty: 3,
        prompt: `Q1 sales were $400k, Q2 grew +25%, and Q3 fell -20%. What were Q3 sales ($k)?`,
        answer: 400,
        explanation: `400 × 1.25 = 500; 500 × 0.80 = 400 ($k).`
      }
    ];
  }

  function buildMiisPool(rng) {
    const a = rng.int(3, 9), b = rng.int(2, 6), c = rng.int(2, 5);
    const p1 = `WRITE ${a} + ${b} * ${c};`;
    const r1 = Number(runProgram(p1).outputs[0]);

    const n = rng.int(13, 29), d = rng.int(3, 6), add = rng.int(2, 5);
    const p2 = `WRITE ${n} # ${d} + ${add};`;
    const r2 = Number(runProgram(p2).outputs[0]);

    const px = rng.int(8, 19), m = rng.int(2, 4);
    const p3 = `WRITE "${px}px" + 4 * ${m};`;
    const r3 = Number(runProgram(p3).outputs[0]);

    const d1 = rng.int(1, 4), d2 = rng.int(2, 8), tail = rng.int(3, 9);
    const p4 = `WRITE ${d1} _ ${d2} + ${tail};`;
    const r4 = Number(runProgram(p4).outputs[0]);

    const p5 = `SET X = "hello" + ${a} * 2;\nWRITE X;`;
    const r5 = Number(runProgram(p5).outputs[0]);

    const p6 = `SET A = (${a} + ${b}) # 2;\nSET B = A * 3;\nWRITE B;`;
    const r6 = Number(runProgram(p6).outputs[0]);

    return [
      {
        topic: "miis_spec",
        difficulty: 1,
        prompt: `MINI-MIIS (strict left-to-right, no PEMDAS): Evaluate  ${a} + ${b} * ${c}`,
        answer: r1,
        explanation: `Left-to-right: (${a} + ${b}) = ${a + b}, then ${a + b} * ${c} = ${r1}.`
      },
      {
        topic: "miis_spec",
        difficulty: 2,
        prompt: `MINI-MIIS ('#' = floor division): Evaluate  ${n} # ${d} + ${add}`,
        answer: r2,
        explanation: `${n} # ${d} = ${Math.floor(n / d)}; + ${add} = ${r2}.`
      },
      {
        topic: "miis_spec",
        difficulty: 2,
        prompt: `MINI-MIIS (leading-numeric coercion + left-to-right): Evaluate  "${px}px" + 4 * ${m}`,
        answer: r3,
        explanation: `"${px}px" coerces to ${px}; (${px} + 4) * ${m} = ${r3}.`
      },
      {
        topic: "miis_spec",
        difficulty: 3,
        prompt: `MINI-MIIS ('_' = concat, '+' coerces back to number): Evaluate  ${d1} _ ${d2} + ${tail}`,
        answer: r4,
        explanation: `${d1} _ ${d2} = "${d1}${d2}", then + ${tail} coerces "${d1}${d2}" -> ${Number(`${d1}${d2}`)} + ${tail} = ${r4}.`
      },
      {
        topic: "miis_spec",
        difficulty: 2,
        prompt: `MINI-MIIS (non-numeric string -> 0): Trace  SET X = "hello" + ${a} * 2;  What is X?`,
        answer: r5,
        explanation: `"hello" coerces to 0; (0 + ${a}) * 2 = ${r5}.`
      },
      {
        topic: "miis_spec",
        difficulty: 2,
        prompt: `MINI-MIIS: Trace  SET A = (${a} + ${b}) # 2; SET B = A * 3;  What is B?`,
        answer: r6,
        explanation: `A = floor(${a + b} / 2) = ${Math.floor((a + b) / 2)}; B = A * 3 = ${r6}.`
      }
    ];
  }

  let activeState = null;
  let timerId = null;
  let currentRatings = loadHistory(localStorage).ratings || {};

  // Tab switching (ignore plain anchor links like <- Course Plan)
  document.querySelectorAll(".tab[data-view]").forEach((btn) => {
    btn.addEventListener("click", () => {
      document.querySelectorAll(".tab[data-view]").forEach((b) => b.classList.remove("active"));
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
      return WORD_KINDS.map((k) => generateWordProblem(rng, { kind: k }));
    }
    if (modeKey === "epicMiis") {
      return buildMiisPool(rng);
    }
    if (modeKey === "ccat") {
      const verbals = rng.shuffle(CCAT_VERBAL_BANK);
      return [
        generateSeriesItem(rng, { kind: "letter", difficulty: getDiff("series") }),
        verbals[0],
        generateSeriesItem(rng, { kind: "secondOrder", difficulty: getDiff("series") }),
        buildLogicConstraintItem(rng),
        verbals[1],
        generateSprintItem(rng, { kind: "percent", difficulty: getDiff("percents") }),
        generateSeriesItem(rng, { kind: "alternating", difficulty: 3 }),
        verbals[2]
      ];
    }
    return buildShlPool(rng);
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
        const ok = gradeAnswer(inp.value, q.answer, {
          tolerance: q.tolerance || 1e-4,
          percentUnits: q.topic === "shl_tables"
        });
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
          <strong>Q${i + 1} (${escapeHtml(r.topic)}, ${r.timeSec}s):</strong> ${escapeHtml(r.prompt)}<br />
          <span>Your answer: <code>${escapeHtml(r.given || "(skipped)")}</code> · Expected: <code>${escapeHtml(
          typeof r.expected === "number" ? formatAnswer(r.expected) : r.expected
        )}</code></span><br />
          <span class="muted">${escapeHtml(r.explanation)}</span>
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
          .map((k) => `<div class="stat-card"><div class="stat-val">${escapeHtml(ratings[k])}</div><div class="stat-lbl">Elo · ${escapeHtml(k)}</div></div>`)
          .join("")
      : `<div class="stat-card"><div class="stat-val">${DEFAULT_RATING}</div><div class="stat-lbl">Default Elo (Run a session)</div></div>`;

    const allResponses = hist.sessions.flatMap((s) => s.responses || []);
    const topicStats = analyzeTopics(allResponses);
    document.getElementById("weakness-bars").innerHTML = topicStats.length
      ? topicStats
          .map(
            (t) => `
          <div class="bar-row">
            <strong>${escapeHtml(t.topic)}</strong>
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
            <strong>${escapeHtml(s.mode)}</strong> · ${escapeHtml(s.date)} · Score <code>${escapeHtml(s.score)}</code> (${s.correct}/${s.total}, ${s.accuracyPct}%) · Seed <code>${escapeHtml(s.seed)}</code>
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
