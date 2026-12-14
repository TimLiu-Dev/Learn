/**
 * Behavioral Mastery Hub — Shared Interactive Learning Engine (2027 Edition)
 * Powers localStorage Story Bank persistence, comment-safe code assertions,
 * progressive 3-step hints, equal-length quiz tracking, and 2-minute spoken timer.
 */
(function () {
  const STORAGE_PREFIX = 'bm2027_';

  function stripComments(src) {
    if (!src) return '';
    // Strip block comments /* ... */, line comments // ..., and Gradle # ... lines
    return src
      .replace(/\/\*[\s\S]*?\*\//g, '')
      .replace(/(^|[^:])\/\/.*$/gm, '$1')
      .replace(/^\s*#.*$/gm, '');
  }

  function getJSON(key, fallback) {
    try {
      const raw = localStorage.getItem(STORAGE_PREFIX + key);
      return raw ? JSON.parse(raw) : fallback;
    } catch (e) {
      return fallback;
    }
  }

  function setJSON(key, val) {
    try {
      localStorage.setItem(STORAGE_PREFIX + key, JSON.stringify(val));
    } catch (e) {
      // Ignore quota errors in restricted webviews
    }
  }

  const state = {
    config: null,
    initialStarterCode: '',
    hintStep: 0,
    timerSeconds: 0,
    timerInterval: null
  };

  function switchTier(tierId, btnEl) {
    const container = btnEl ? btnEl.closest('.content-card') || document : document;
    container.querySelectorAll('.tab-btn').forEach(function (t) {
      t.classList.remove('active');
    });
    if (btnEl) btnEl.classList.add('active');

    container.querySelectorAll('.tier-content').forEach(function (c) {
      c.style.display = 'none';
    });
    const target = document.getElementById(tierId);
    if (target) target.style.display = 'block';
  }

  function toggleProbe(btnEl) {
    if (!btnEl) return;
    const item = btnEl.closest('.probe-item');
    if (item) item.classList.toggle('open');
  }

  function cycleHint(btnEl) {
    if (!state.config || !state.config.hints || !state.config.hints.length) return;
    const box = document.getElementById('hintBox');
    const hints = state.config.hints;
    const total = hints.length;

    if (state.hintStep >= total) {
      state.hintStep = 0;
      if (box) box.style.display = 'none';
      if (btnEl) btnEl.textContent = 'Get Hint (1/' + total + ') 💡';
      return;
    }

    state.hintStep += 1;
    if (box) {
      box.style.display = 'block';
      box.innerHTML = hints
        .slice(0, state.hintStep)
        .map(function (h, idx) {
          return '<div class="hint-step"><strong>💡 Hint ' + (idx + 1) + '/' + total + ':</strong> ' + h + '</div>';
        })
        .join('');
    }
    if (btnEl) {
      if (state.hintStep < total) {
        btnEl.textContent = 'Next Hint (' + (state.hintStep + 1) + '/' + total + ') 💡';
      } else {
        btnEl.textContent = 'Hide Hints (' + total + '/' + total + ') ✕';
      }
    }
  }

  function toggleSolution() {
    const box = document.getElementById('solutionBox');
    if (!box) return;
    box.style.display = box.style.display === 'block' ? 'none' : 'block';
  }

  function resetStarterCode() {
    const editor = document.getElementById('codeEditor');
    if (!editor) return;
    editor.value = state.initialStarterCode;
    if (state.config && state.config.lessonId) {
      localStorage.removeItem(STORAGE_PREFIX + 'code_' + state.config.lessonId);
    }
    const consoleBox = document.getElementById('consoleBox');
    if (consoleBox) {
      consoleBox.innerHTML =
        '<div class="console-title">Test Harness Output</div>' +
        '<div class="console-log">Starter code restored. Click "Run Test Suite ▶" to verify your fix.</div>';
    }
  }

  function runCodeTests() {
    if (!state.config || !state.config.codeTests) return;
    const editor = document.getElementById('codeEditor');
    const consoleBox = document.getElementById('consoleBox');
    if (!editor || !consoleBox) return;

    const rawCode = editor.value;
    const cleanCode = stripComments(rawCode);
    setJSON('code_' + state.config.lessonId, { code: rawCode, updatedAt: Date.now() });

    consoleBox.innerHTML = '<div class="console-title">Test Harness Output (Comments Stripped)</div>';
    function log(msg, type) {
      const div = document.createElement('div');
      div.className = 'console-' + (type || 'log');
      div.textContent = msg;
      consoleBox.appendChild(div);
    }

    log('[VERIFYING] Running 2027 static AST pattern & architecture assertions...');
    let allPassed = true;

    state.config.codeTests.forEach(function (test, idx) {
      let ok = false;
      try {
        ok = Boolean(test.check(cleanCode, rawCode));
      } catch (err) {
        ok = false;
      }
      if (ok) {
        log('✔ Test ' + (idx + 1) + ' PASSED (' + test.name + '): ' + test.passMsg, 'success');
      } else {
        log('❌ Test ' + (idx + 1) + ' FAILED (' + test.name + '): ' + test.failMsg, 'error');
        allPassed = false;
      }
    });

    if (allPassed) {
      log('🎉 ALL TESTS PASSED! Implementation meets 2027 Production Android Standards.', 'success');
      setJSON('code_passed_' + state.config.lessonId, true);
    } else {
      log('👉 Address the failing assertions above, or use progressive hints (1/3) to unblock.', 'log');
    }
  }

  function checkQuiz(qNum, selectedLetter, btnEl) {
    if (!state.config || !state.config.quizzes) return;
    const quizDef = state.config.quizzes[qNum];
    if (!quizDef) return;

    const isCorrect = selectedLetter === quizDef.correct;
    const qCard = document.getElementById('q' + qNum);
    if (qCard) {
      qCard.querySelectorAll('.quiz-option').forEach(function (opt) {
        opt.classList.remove('selected-correct', 'selected-wrong');
      });
    }
    if (btnEl) {
      btnEl.classList.add(isCorrect ? 'selected-correct' : 'selected-wrong');
    }

    const expBox = document.getElementById('q' + qNum + '-exp');
    if (expBox) {
      expBox.style.display = 'block';
      expBox.style.background = isCorrect ? 'rgba(16, 185, 129, 0.14)' : 'rgba(244, 63, 94, 0.14)';
      expBox.style.border = '1px solid ' + (isCorrect ? 'var(--accent-emerald)' : 'var(--accent-rose)');
      expBox.innerHTML = quizDef.explanation;
    }

    const savedQuizzes = getJSON('quiz_' + state.config.lessonId, {});
    savedQuizzes[qNum] = { selected: selectedLetter, correct: isCorrect };
    setJSON('quiz_' + state.config.lessonId, savedQuizzes);
    updateQuizScoreUI();
  }

  function updateQuizScoreUI() {
    if (!state.config || !state.config.quizzes) return;
    const pill = document.getElementById('quizScorePill');
    if (!pill) return;
    const total = Object.keys(state.config.quizzes).length;
    const saved = getJSON('quiz_' + state.config.lessonId, {});
    let correctCount = 0;
    Object.keys(saved).forEach(function (k) {
      if (saved[k] && saved[k].correct) correctCount += 1;
    });
    pill.textContent = 'Mastery Score: ' + correctCount + ' / ' + total + ' Correct';
  }

  function getStoryFields() {
    const ids = ['storyS', 'storyT', 'storyA', 'storyR', 'storyTech'];
    const result = {};
    ids.forEach(function (id) {
      const el = document.getElementById(id);
      result[id] = el ? el.value : '';
    });
    return result;
  }

  function saveStoryDraft() {
    if (!state.config || !state.config.lessonId) return;
    const fields = getStoryFields();
    const hasContent = Object.keys(fields).some(function (k) {
      return fields[k].trim().length > 0;
    });
    setJSON('story_' + state.config.lessonId, {
      lessonId: state.config.lessonId,
      lessonTitle: state.config.lessonTitle || '',
      rolePart: state.config.rolePart || '',
      fields: fields,
      hasContent: hasContent,
      updatedAt: Date.now()
    });
    const statusEl = document.getElementById('autosaveStatus');
    if (statusEl) {
      statusEl.textContent = hasContent ? '✓ Auto-saved to Story Bank' : 'Ready to draft (saves locally)';
    }
  }

  function loadTemplate(kind) {
    if (!state.config || !state.config.templates) return;
    const tpl = state.config.templates[kind];
    if (!tpl) return;
    const map = { storyS: tpl.S, storyT: tpl.T, storyA: tpl.A, storyR: tpl.R, storyTech: tpl.Tech };
    Object.keys(map).forEach(function (id) {
      const el = document.getElementById(id);
      if (el && typeof map[id] === 'string') el.value = map[id];
    });
    saveStoryDraft();
    evaluateStory();
  }

  function evaluateStory() {
    const out = document.getElementById('evalResult');
    if (!out) return;
    out.style.display = 'block';

    const f = getStoryFields();
    const s = f.storyS.trim();
    const t = f.storyT.trim();
    const a = f.storyA.trim();
    const r = f.storyR.trim();
    const tech = f.storyTech.trim();

    const missing = [];
    if (s.length < 20) missing.push('Situation (S)');
    if (t.length < 20) missing.push('Task (T)');
    if (a.length < 30) missing.push('Action (A)');
    if (r.length < 20) missing.push('Result (R)');
    if (tech.length < 20) missing.push('Technical Prevention (T)');

    if (missing.length > 0) {
      out.innerHTML =
        '<div style="color:var(--accent-rose); font-weight:700;">⚠️ Complete all 5 STAR-T sections (minimum 1–2 sentences each) before scoring.</div>' +
        '<div style="color:var(--text-secondary); font-size:0.86rem; margin-top:6px;">Missing or too brief: <strong>' +
        missing.join(', ') +
        '</strong></div>';
      return;
    }

    let score = 0;
    const feedback = [];
    const fullText = [s, t, a, r, tech].join(' ');
    const wordCount = fullText.split(/\s+/).filter(Boolean).length;

    // 1. Quantified Metrics in S + R (20 pts)
    const metricRegex = /(\d+(\.\d+)?\s*(%|ms|s|sec|seconds|min|minutes|hrs|hours|days|weeks|months|quarters|releases|sprints|k|m|x|fps|mb|gb|kb|users|dau|mau|squads|teams|prs|crashes|technicians))|(\$\d+)|(p50|p90|p95|p99)/i;
    if (metricRegex.test(s) && metricRegex.test(r)) {
      score += 20;
      feedback.push('✔ <strong>Quantified Context & Outcome (20/20):</strong> Both Situation and Result anchor impact with concrete numbers.');
    } else if (metricRegex.test(s + ' ' + r)) {
      score += 12;
      feedback.push('⚠️ <strong>Partial Metrics (12/20):</strong> Found numbers in either Situation or Result — quantify <em>both</em> baseline pain and final outcome.');
    } else {
      feedback.push('❌ <strong>Missing Metrics (0/20):</strong> Add concrete baselines and outcomes (e.g., latency in ms, crash %, DAU, or hours saved).');
    }

    // 2. Role Clarity & 2-YoE Credibility Check (20 pts)
    const inflationRegex = /\b(85-person|90-person|120-person|140-engineer|40\+\s*teams|18\s*feature\s*teams|100m\+|120m\s*active|350m\s*feed)\b/i;
    const roleRegex = /\b(owner|owned|dri|on-call|responsible|accountable|led|drove|spearheaded|feature|module|engineer|authored|partnered|partner|initiative|volunteered|prioritizing|evaluating|targeted|stepped|set|goal)\b/i;
    if (roleRegex.test(t)) {
      score += 20;
      feedback.push('✔ <strong>Explicit Task Ownership (20/20):</strong> Clear personal accountability established in Task.');
    } else {
      score += 8;
      feedback.push('⚠️ <strong>Vague Task Scope (8/20):</strong> State explicitly what <em>you</em> were accountable for delivering or protecting.');
    }
    if (inflationRegex.test(fullText)) {
      feedback.push('💡 <strong>2-YoE Credibility Calibration Note:</strong> Your draft cites massive multi-org/100M+ scale. Only claim org sizes matching your real resume timeline — for 2 YoE, Senior signal comes from <em>scope depth & influencing without authority</em>.');
    }

    // 3. First-Person Active Voice ("I" vs "We") in Action (20 pts)
    const iMatches = (a.match(/\bI\s+[a-z-]+ed\b|\bI\s+(built|wrote|ran|led|drove|cut|set|took|held|made|found|split)\b/g) || []).length;
    const weMatches = (a.match(/\bwe\s+/gi) || []).length;
    if (iMatches >= 2 && iMatches >= weMatches) {
      score += 20;
      feedback.push('✔ <strong>High-Signal Personal Agency (20/20):</strong> Strong first-person active verbs ("I profiled", "I built") dominate over "we".');
    } else if (iMatches >= 1) {
      score += 12;
      feedback.push('⚠️ <strong>Mixed Ownership (12/20):</strong> Detected some "I" actions, but tighten "we" phrasing so the interviewer knows your exact decisions.');
    } else {
      feedback.push('❌ <strong>Passive / "We"-Heavy Action (0/20):</strong> Rewrite Action using explicit first-person engineering verbs ("I benchmarked", "I proposed").');
    }

    // 4. Lesson-Specific Technical / Domain Rigor (20 pts)
    const customPattern =
      state.config && state.config.storyRubric && state.config.storyRubric.domainRegex
        ? state.config.storyRubric.domainRegex
        : /(coroutine|flow|stateflow|compose|room|workmanager|profiler|perfetto|macrobenchmark|baseline|okhttp|gradle|ksp|lint|detekt|canary|rfc|mutex|cache)/i;
    if (customPattern.test(a + ' ' + tech)) {
      score += 20;
      feedback.push(
        '✔ <strong>2027 Technical & Domain Depth (20/20):</strong> ' +
          ((state.config && state.config.storyRubric && state.config.storyRubric.passNote) ||
            'Specific Android tooling, architecture trade-offs, and verification mechanisms named.')
      );
    } else {
      score += 6;
      feedback.push(
        '❌ <strong>Thin Technical Proof (6/20):</strong> ' +
          ((state.config && state.config.storyRubric && state.config.storyRubric.failNote) ||
            'Name exact Android tools, profiling data, or architectural trade-offs you evaluated.')
      );
    }

    // 5. Systemic Technical Prevention — Final "T" (20 pts)
    const prevRegex = /(lint|detekt|ci|pipeline|guardrail|post-mortem|retrospective|adr|rfc|guideline|template|convention|automated|regression|macrobenchmark|canary|gatekeeper|charter|check|rule|playbook|agents\.md)/i;
    if (prevRegex.test(tech)) {
      score += 20;
      feedback.push('✔ <strong>Systemic Prevention Multiplier (20/20):</strong> Durable team/CI safeguard prevents this class of problem from recurring.');
    } else {
      score += 5;
      feedback.push('⚠️ <strong>One-Off Fix in Final "T" (5/20):</strong> Add an automated guardrail (Detekt/Lint check, CI gate, RFC template, or test harness).');
    }

    // Spoken length pacing hint (ideal 130–280 words => ~60–130s spoken + pauses)
    const estSeconds = Math.round((wordCount / 140) * 60);
    feedback.push(
      '⏱️ <strong>Spoken Pacing Estimate:</strong> ' +
        wordCount +
        ' words (~' +
        estSeconds +
        's at 140 wpm). Target 150–300 words (90–150 seconds out loud).'
    );

    let verdictClass = 'verdict-mid';
    let verdictLabel = 'Calibrated Level: Mid-Tech Mid-Level (L4)';
    if (score >= 88) {
      verdictClass = 'verdict-bigtech-senior';
      verdictLabel = 'Calibrated Level: Big Tech Senior / High-Bar Stretch L5 (88+/100)';
    } else if (score >= 74) {
      verdictClass = 'verdict-bigtech-mid';
      verdictLabel = 'Calibrated Level: Big Tech Mid (L4/E4/SDE II) & Mid-Tech Senior (74+/100)';
    } else if (score >= 60) {
      verdictClass = 'verdict-senior';
      verdictLabel = 'Calibrated Level: Solid Mid-Tech Mid / Borderline Senior';
    }

    setJSON('story_score_' + state.config.lessonId, score);
    saveStoryDraft();

    out.innerHTML =
      '<div style="display:flex; justify-content:space-between; align-items:center; flex-wrap:wrap; gap:10px; margin-bottom:10px;">' +
      '<div style="font-size:1.15rem; font-weight:800;">STAR-T Rubric Score: ' +
      score +
      ' / 100</div>' +
      '<span class="eval-verdict ' +
      verdictClass +
      '" style="margin-top:0;">' +
      verdictLabel +
      '</span>' +
      '</div>' +
      '<ul style="margin-top:12px; list-style:none; display:flex; flex-direction:column; gap:8px; font-size:0.88rem; color:var(--text-body);">' +
      feedback
        .map(function (item) {
          return '<li>' + item + '</li>';
        })
        .join('') +
      '</ul>';
  }

  // 2-Minute Spoken Delivery Timer
  function formatTime(sec) {
    const m = Math.floor(sec / 60);
    const s = sec % 60;
    return String(m).padStart(2, '0') + ':' + String(s).padStart(2, '0');
  }

  function updateTimerUI() {
    const readout = document.getElementById('timerReadout');
    const status = document.getElementById('timerStatus');
    if (!readout) return;
    readout.textContent = formatTime(state.timerSeconds);
    readout.classList.remove('zone-target', 'zone-warn');
    if (state.timerSeconds >= 90 && state.timerSeconds <= 150) {
      readout.classList.add('zone-target');
      if (status) status.textContent = '🎯 Ideal 90–150s Delivery Zone';
    } else if (state.timerSeconds > 150) {
      readout.classList.add('zone-warn');
      if (status) status.textContent = '⚠️ Over 2:30 — Land the Result & Prevention!';
    } else {
      if (status) status.textContent = 'Target: 01:30 – 02:30 spoken';
    }
  }

  function toggleTimer(btnEl) {
    if (state.timerInterval) {
      clearInterval(state.timerInterval);
      state.timerInterval = null;
      if (btnEl) btnEl.textContent = 'Resume Timer ▶';
    } else {
      state.timerInterval = setInterval(function () {
        state.timerSeconds += 1;
        updateTimerUI();
      }, 1000);
      if (btnEl) btnEl.textContent = 'Pause Timer ⏸';
    }
  }

  function resetTimer() {
    if (state.timerInterval) {
      clearInterval(state.timerInterval);
      state.timerInterval = null;
    }
    state.timerSeconds = 0;
    updateTimerUI();
    const startBtn = document.getElementById('timerStartBtn');
    if (startBtn) startBtn.textContent = 'Start 2-Min Timer ⏱️';
  }

  function toggleLessonComplete(btnEl) {
    if (!state.config || !state.config.lessonId) return;
    const key = 'done_' + state.config.lessonId;
    const next = !Boolean(getJSON(key, false));
    setJSON(key, next);
    renderCompleteButton(btnEl || document.getElementById('completeToggleBtn'), next);
  }

  function renderCompleteButton(btnEl, isDone) {
    if (!btnEl) return;
    if (isDone) {
      btnEl.classList.add('completed');
      btnEl.textContent = '✓ Lesson Completed';
    } else {
      btnEl.classList.remove('completed');
      btnEl.textContent = 'Mark Complete ○';
    }
  }

  function initLesson(config) {
    state.config = config;
    const editor = document.getElementById('codeEditor');
    if (editor) {
      state.initialStarterCode = editor.value;
      const savedCode = getJSON('code_' + config.lessonId, null);
      if (savedCode && savedCode.code) {
        editor.value = savedCode.code;
      }
      editor.addEventListener('input', function () {
        setJSON('code_' + config.lessonId, { code: editor.value, updatedAt: Date.now() });
      });
    }

    // Restore saved story draft & bind live auto-save
    const savedStory = getJSON('story_' + config.lessonId, null);
    ['storyS', 'storyT', 'storyA', 'storyR', 'storyTech'].forEach(function (id) {
      const el = document.getElementById(id);
      if (!el) return;
      if (savedStory && savedStory.fields && typeof savedStory.fields[id] === 'string') {
        el.value = savedStory.fields[id];
      }
      el.addEventListener('input', saveStoryDraft);
    });
    if (savedStory && savedStory.hasContent) {
      const statusEl = document.getElementById('autosaveStatus');
      if (statusEl) statusEl.textContent = '✓ Restored from Story Bank';
    }

    // Restore quiz selections
    if (config.quizzes) {
      const savedQuizzes = getJSON('quiz_' + config.lessonId, {});
      Object.keys(savedQuizzes).forEach(function (qNum) {
        const entry = savedQuizzes[qNum];
        const qDef = config.quizzes[qNum];
        const qCard = document.getElementById('q' + qNum);
        if (!entry || !qDef || !qCard) return;
        const btn = qCard.querySelector('[data-opt="' + entry.selected + '"]');
        if (btn) {
          btn.classList.add(entry.correct ? 'selected-correct' : 'selected-wrong');
        }
        const expBox = document.getElementById('q' + qNum + '-exp');
        if (expBox) {
          expBox.style.display = 'block';
          expBox.style.background = entry.correct ? 'rgba(16, 185, 129, 0.14)' : 'rgba(244, 63, 94, 0.14)';
          expBox.style.border = '1px solid ' + (entry.correct ? 'var(--accent-emerald)' : 'var(--accent-rose)');
          expBox.innerHTML = qDef.explanation;
        }
      });
      updateQuizScoreUI();
    }

    // Restore completion status
    const done = Boolean(getJSON('done_' + config.lessonId, false));
    renderCompleteButton(document.getElementById('completeToggleBtn'), done);
    updateTimerUI();
  }

  function getAllProgress(totalLessons) {
    const count = totalLessons || 16;
    const items = [];
    for (let i = 1; i <= count; i++) {
      const id = String(i).padStart(2, '0');
      const done = Boolean(getJSON('done_' + id, false));
      const story = getJSON('story_' + id, null);
      const storyScore = getJSON('story_score_' + id, null);
      const codePassed = Boolean(getJSON('code_passed_' + id, false));
      const quizObj = getJSON('quiz_' + id, {});
      const quizCorrect = Object.keys(quizObj).filter(function (k) {
        return quizObj[k] && quizObj[k].correct;
      }).length;
      items.push({
        id: id,
        done: done,
        hasStory: Boolean(story && story.hasContent),
        story: story,
        storyScore: storyScore,
        codePassed: codePassed,
        quizCorrect: quizCorrect
      });
    }
    return items;
  }

  window.BehavioralEngine = {
    stripComments: stripComments,
    getJSON: getJSON,
    setJSON: setJSON,
    initLesson: initLesson,
    switchTier: switchTier,
    toggleProbe: toggleProbe,
    cycleHint: cycleHint,
    toggleSolution: toggleSolution,
    resetStarterCode: resetStarterCode,
    runCodeTests: runCodeTests,
    checkQuiz: checkQuiz,
    loadTemplate: loadTemplate,
    evaluateStory: evaluateStory,
    saveStoryDraft: saveStoryDraft,
    toggleTimer: toggleTimer,
    resetTimer: resetTimer,
    toggleLessonComplete: toggleLessonComplete,
    getAllProgress: getAllProgress
  };
})();
