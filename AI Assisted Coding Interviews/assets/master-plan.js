/* ==========================================================================
   Shared Progress & Master Plan Filter Helper (./assets/master-plan.js)
   Syncs localStorage completion from code-lab.js and quiz.js
   ========================================================================== */
(function () {
  function readLessonProgress(lessonId) {
    let labsPassed = 0;
    let labsTotal = 0;
    let quizCorrect = 0;
    let quizTotal = 0;

    try {
      for (let i = 0; i < localStorage.length; i++) {
        const key = localStorage.key(i);
        if (!key) continue;
        if (key.startsWith("ai_interview_course_lab_")) {
          const val = JSON.parse(localStorage.getItem(key) || "{}");
          if (val.lessonId === lessonId) {
            labsTotal++;
            if (val.passed) labsPassed++;
          }
        } else if (key.startsWith("ai_interview_course_quiz_")) {
          const val = JSON.parse(localStorage.getItem(key) || "{}");
          if (val.lessonId === lessonId) {
            quizCorrect += val.correct || 0;
            quizTotal += val.total || 0;
          }
        }
      }
    } catch (_) {
      // ignore storage errors
    }
    return { labsPassed, labsTotal, quizCorrect, quizTotal };
  }

  function updateAllProgressBadges() {
    document.querySelectorAll("[data-lesson-progress]").forEach((el) => {
      const lessonId = el.getAttribute("data-lesson-progress");
      const expectedLabs = parseInt(el.getAttribute("data-expected-labs") || "0", 10);
      const expectedQuiz = parseInt(el.getAttribute("data-expected-quiz") || "0", 10);
      const p = readLessonProgress(lessonId);
      const labCount = expectedLabs || p.labsTotal;
      const quizCount = expectedQuiz || p.quizTotal;

      if (labCount === 0 && quizCount === 0) return;

      const labDone = p.labsPassed;
      const quizDone = p.quizCorrect;
      const total = labCount + quizCount;
      const done = Math.min(labDone, labCount) + Math.min(quizDone, quizCount);
      const pct = total > 0 ? Math.round((done / total) * 100) : 0;

      const textEl = el.querySelector("[data-role='progress-text']");
      const fillEl = el.querySelector("[data-role='progress-fill']");
      if (textEl) textEl.textContent = `${pct}%`;
      if (fillEl) fillEl.style.width = `${pct}%`;
      if (el.hasAttribute("data-badge-mode")) {
        if (pct === 100) {
          el.className = "badge badge-sage";
          el.textContent = "✓ Completed";
        } else if (done > 0) {
          el.className = "badge badge-ochre";
          el.textContent = `In progress · ${pct}%`;
        } else {
          el.className = "badge badge-teal";
          el.textContent = "Start Lesson";
        }
      }
    });
  }

  function setupFilters() {
    const buttons = document.querySelectorAll("[data-filter-level]");
    if (!buttons.length) return;
    buttons.forEach((btn) => {
      btn.addEventListener("click", () => {
        buttons.forEach((b) => b.classList.remove("active"));
        btn.classList.add("active");
        const level = btn.getAttribute("data-filter-level");
        document.querySelectorAll(".lesson-row").forEach((row) => {
          const tags = (row.getAttribute("data-level") || "all").split(" ");
          if (level === "all" || tags.includes(level) || tags.includes("all")) {
            row.classList.remove("is-hidden");
          } else {
            row.classList.add("is-hidden");
          }
        });
      });
    });
  }

  document.addEventListener("DOMContentLoaded", () => {
    updateAllProgressBadges();
    setupFilters();
  });
  document.addEventListener("teach:progress", updateAllProgressBadges);
})();
