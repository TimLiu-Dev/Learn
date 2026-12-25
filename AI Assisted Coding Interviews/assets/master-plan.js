/* ==========================================================================
   Shared Progress, Spaced-Retrieval & Filter Helper (./assets/master-plan.js)
   Syncs localStorage completion from code-lab.js, quiz.js, and mock-timer.js
   ========================================================================== */
(function () {
  const REVIEW_DUE_MS = 3 * 24 * 60 * 60 * 1000; // +3 days spaced retrieval threshold

  function readLessonProgress(lessonId) {
    let labsPassed = 0;
    let labsTotal = 0;
    let quizCorrect = 0;
    let quizTotal = 0;
    let rubricFilled = 0;
    let latestRunMs = 0;

    try {
      for (let i = 0; i < localStorage.length; i++) {
        const key = localStorage.key(i);
        if (!key) continue;
        if (key.startsWith("ai_interview_course_lab_")) {
          const val = JSON.parse(localStorage.getItem(key) || "{}");
          if (val.lessonId === lessonId) {
            labsTotal++;
            if (val.passed) labsPassed++;
            if (val.lastRunAt) {
              const t = Date.parse(val.lastRunAt);
              if (!Number.isNaN(t) && t > latestRunMs) latestRunMs = t;
            }
          }
        } else if (key.startsWith("ai_interview_course_quiz_")) {
          const val = JSON.parse(localStorage.getItem(key) || "{}");
          if (val.lessonId === lessonId) {
            quizCorrect += val.correct || 0;
            quizTotal += val.total || 0;
          }
        } else if (key === "ai_interview_course_mock_" + lessonId) {
          const val = JSON.parse(localStorage.getItem(key) || "{}");
          rubricFilled = Object.keys(val).filter((k) => k.startsWith("r") && Number(val[k]) > 0).length;
          if (val.updatedAt) {
            const t = Date.parse(val.updatedAt);
            if (!Number.isNaN(t) && t > latestRunMs) latestRunMs = t;
          }
        }
      }
    } catch (_) {
      // ignore storage errors
    }
    return { labsPassed, labsTotal, quizCorrect, quizTotal, rubricFilled, latestRunMs };
  }

  function updateAllProgressBadges() {
    let lessonsComplete = 0;
    let lessonsTotal = 0;
    let mocksComplete = 0;
    let mocksTotal = 0;
    let totalUnitsDone = 0;
    let totalUnitsExpected = 0;
    let reviewDueCount = 0;

    document.querySelectorAll("[data-lesson-progress]").forEach((el) => {
      const lessonId = el.getAttribute("data-lesson-progress");
      const expectedLabs = parseInt(el.getAttribute("data-expected-labs") || "0", 10);
      const expectedQuiz = parseInt(el.getAttribute("data-expected-quiz") || "0", 10);
      const expectedRubric = parseInt(el.getAttribute("data-expected-rubric") || "0", 10);
      const p = readLessonProgress(lessonId);

      const labCount = expectedLabs || p.labsTotal;
      const quizCount = expectedQuiz || p.quizTotal;
      const rubricCount = expectedRubric;

      const total = labCount + quizCount + rubricCount;
      if (total === 0) return;

      const done =
        Math.min(p.labsPassed, labCount) +
        Math.min(p.quizCorrect, quizCount) +
        Math.min(p.rubricFilled, rubricCount);
      const pct = Math.round((done / total) * 100);
      const isDue = pct === 100 && p.latestRunMs > 0 && Date.now() - p.latestRunMs > REVIEW_DUE_MS;

      if (el.hasAttribute("data-badge-mode")) {
        const isMock = lessonId.startsWith("mock-");
        if (isMock) {
          mocksTotal++;
          if (pct === 100) mocksComplete++;
        } else {
          lessonsTotal++;
          if (pct === 100) lessonsComplete++;
        }
        totalUnitsDone += done;
        totalUnitsExpected += total;
        if (isDue) reviewDueCount++;

        if (isDue) {
          el.className = "badge badge-ochre";
          el.textContent = "↻ Review Due (+3d)";
        } else if (pct === 100) {
          el.className = "badge badge-sage";
          el.textContent = "✓ Completed";
        } else if (done > 0) {
          el.className = "badge badge-ochre";
          el.textContent = `In progress · ${pct}%`;
        } else {
          el.className = "badge badge-teal";
          el.textContent = isMock ? "Start Mock" : "Start Lesson";
        }
      }

      const textEl = el.querySelector("[data-role='progress-text']");
      const fillEl = el.querySelector("[data-role='progress-fill']");
      if (textEl) textEl.textContent = `${pct}%`;
      if (fillEl) fillEl.style.width = `${pct}%`;
    });

    const overallPct = totalUnitsExpected > 0 ? Math.round((totalUnitsDone / totalUnitsExpected) * 100) : 0;
    const setStat = (name, val) => {
      const node = document.querySelector(`[data-course-stat="${name}"]`);
      if (node) node.textContent = String(val);
    };
    setStat("lessons", `${lessonsComplete} / ${lessonsTotal}`);
    setStat("mocks", `${mocksComplete} / ${mocksTotal}`);
    setStat("review-due", reviewDueCount);
    setStat("overall-pct", `${overallPct}%`);
    const overallFill = document.querySelector('[data-course-stat="overall-fill"]');
    if (overallFill) overallFill.style.width = `${overallPct}%`;
  }

  function setupFilters() {
    const levelButtons = document.querySelectorAll("[data-filter-level]");
    const trackButtons = document.querySelectorAll("[data-filter-track]");
    if (!levelButtons.length && !trackButtons.length) return;

    let activeLevel = "all";
    let activeTrack = "all";

    function applyFilters() {
      document.querySelectorAll(".lesson-row").forEach((row) => {
        const levelTags = (row.getAttribute("data-level") || "").trim().split(/\s+/).filter(Boolean);
        const trackTags = (row.getAttribute("data-track") || "").trim().split(/\s+/).filter(Boolean);

        const levelMatch = activeLevel === "all" || levelTags.includes(activeLevel);
        const trackMatch = activeTrack === "all" || trackTags.includes(activeTrack);

        row.classList.toggle("is-hidden", !(levelMatch && trackMatch));
      });

      document.querySelectorAll(".phase-block[data-filterable-phase]").forEach((phase) => {
        const visibleRows = phase.querySelectorAll(".lesson-row:not(.is-hidden)");
        phase.classList.toggle("is-hidden", visibleRows.length === 0);
      });
    }

    levelButtons.forEach((btn) => {
      btn.addEventListener("click", () => {
        levelButtons.forEach((b) => b.classList.remove("active"));
        btn.classList.add("active");
        activeLevel = btn.getAttribute("data-filter-level") || "all";
        applyFilters();
      });
    });

    trackButtons.forEach((btn) => {
      btn.addEventListener("click", () => {
        trackButtons.forEach((b) => b.classList.remove("active"));
        btn.classList.add("active");
        activeTrack = btn.getAttribute("data-filter-track") || "all";
        applyFilters();
      });
    });
  }

  document.addEventListener("DOMContentLoaded", () => {
    updateAllProgressBadges();
    setupFilters();
  });
  document.addEventListener("teach:progress", updateAllProgressBadges);
})();
