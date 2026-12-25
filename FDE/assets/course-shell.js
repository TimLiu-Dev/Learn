/* ==========================================================================
   Shared Course Progress, Navigation Badges, and Copy Helpers
   Persists progress across Master Plan & Lessons via localStorage
   ========================================================================== */
(function () {
  const STORAGE_KEY = "fde_senior_2027_progress_v1";
  const DAY_MS = 24 * 60 * 60 * 1000;
  const REVIEW_DAYS = [3, 10, 30];
  const reviewAnswers = {};
  let reviewRecorded = false;

  function loadState() {
    try {
      const raw = localStorage.getItem(STORAGE_KEY);
      if (!raw) return { lessons: {} };
      const parsed = JSON.parse(raw);
      return parsed && typeof parsed === "object" ? parsed : { lessons: {} };
    } catch (_) {
      return { lessons: {} };
    }
  }

  function saveState(state) {
    try {
      localStorage.setItem(STORAGE_KEY, JSON.stringify(state));
    } catch (_) {
      // Ignore storage quota / privacy mode blocks gracefully
    }
  }

  function ensureLesson(state, lessonId) {
    if (!state.lessons[lessonId]) {
      state.lessons[lessonId] = {
        labs: {},
        quizzes: {},
        targets: { labs: 0, quizzes: 0 }
      };
    }
    return state.lessons[lessonId];
  }

  /** Counts for one stored lesson; `complete` needs every lab, quiz and the real practice. */
  function summarize(lesson) {
    if (!lesson) {
      return { labsPassed: 0, labsTotal: 0, quizzesCorrect: 0, quizzesTotal: 0, complete: false };
    }
    const labsPassed = Object.values(lesson.labs || {}).filter((l) => l && l.passed).length;
    const quizzesCorrect = Object.values(lesson.quizzes || {})
      .flatMap((suite) => Object.values(suite || {}))
      .filter((item) => item && item.everCorrect).length;
    const labsTotal = lesson.targets?.labs || 0;
    const quizzesTotal = lesson.targets?.quizzes || 0;
    const needsPractice = Boolean(lesson.targets?.practice);
    const practiceDone = Boolean(lesson.practiceDone);
    const complete =
      labsTotal + quizzesTotal > 0 &&
      labsPassed >= labsTotal &&
      quizzesCorrect >= quizzesTotal &&
      (!needsPractice || practiceDone);
    return { labsPassed, labsTotal, quizzesCorrect, quizzesTotal, needsPractice, practiceDone, complete };
  }

  const ProgressAPI = {
    registerLessonTargets(lessonId, totalLabs, totalQuizzes) {
      const state = loadState();
      const lesson = ensureLesson(state, lessonId);
      lesson.targets = {
        labs: totalLabs,
        quizzes: totalQuizzes,
        practice: Boolean(window.FDEPractice?.[lessonId])
      };
      saveState(state);
      this.refreshHeaderBadge(lessonId);
    },

    saveLabDraft(lessonId, labId, code) {
      const state = loadState();
      const lesson = ensureLesson(state, lessonId);
      const prev = lesson.labs[labId] || {};
      lesson.labs[labId] = {
        ...prev,
        code,
        updatedAt: Date.now()
      };
      saveState(state);
    },

    /** A pass is kept: later experiments in the editor do not undo it. */
    recordLabRun(lessonId, labId, passed, code) {
      const state = loadState();
      const lesson = ensureLesson(state, lessonId);
      const prev = lesson.labs[labId] || {};
      lesson.labs[labId] = {
        passed: Boolean(passed) || Boolean(prev.passed),
        code,
        updatedAt: Date.now()
      };
      this.stampCompletion(lesson);
      saveState(state);
      this.refreshHeaderBadge(lessonId);
    },

    getLabState(lessonId, labId) {
      const state = loadState();
      return state.lessons?.[lessonId]?.labs?.[labId] || null;
    },

    markQuizAnswered(lessonId, quizId, itemId, chosenIndex, isCorrect) {
      const state = loadState();
      const lesson = ensureLesson(state, lessonId);
      if (!lesson.quizzes[quizId]) lesson.quizzes[quizId] = {};
      const prev = lesson.quizzes[quizId][itemId];
      const now = Date.now();
      lesson.quizzes[quizId][itemId] = {
        chosenIndex,
        isCorrect: Boolean(isCorrect),
        // Kept once earned, so retrying a question cannot undo a finished lesson.
        everCorrect: Boolean(isCorrect) || Boolean(prev?.everCorrect),
        updatedAt: now
      };
      if (this.isReviewMode()) this.recordReviewAnswer(lesson, itemId, Boolean(isCorrect), now);
      this.stampCompletion(lesson);
      saveState(state);
      this.refreshHeaderBadge(lessonId);
    },

    isReviewMode() {
      return new URLSearchParams(window.location.search).get("review") === "1";
    },

    /** Counts first answers only. When every question has one, the next review date is set. */
    recordReviewAnswer(lesson, itemId, isCorrect, now) {
      if (!lesson.review) return;
      reviewAnswers[itemId] = reviewAnswers[itemId] ?? isCorrect;
      const answers = Object.values(reviewAnswers);
      if (answers.length < (lesson.targets?.quizzes || Infinity) || reviewRecorded) return;
      reviewRecorded = true;
      const allRight = answers.every(Boolean);
      lesson.review.stage = allRight ? Math.min(lesson.review.stage + 1, REVIEW_DAYS.length - 1) : 0;
      lesson.review.dueAt = now + (allRight ? REVIEW_DAYS[lesson.review.stage] : 1) * DAY_MS;
    },

    setPracticeDone(lessonId, done) {
      const state = loadState();
      const lesson = ensureLesson(state, lessonId);
      lesson.practiceDone = Boolean(done);
      this.stampCompletion(lesson);
      saveState(state);
      this.refreshHeaderBadge(lessonId);
    },

    /** The first time a lesson is complete, its first review is scheduled. */
    stampCompletion(lesson) {
      if (!lesson.review && summarize(lesson).complete) {
        lesson.review = { stage: 0, dueAt: Date.now() + REVIEW_DAYS[0] * DAY_MS };
      }
    },

    getDueReviews(now = Date.now()) {
      const lessons = loadState().lessons || {};
      return Object.keys(lessons)
        .filter((id) => lessons[id].review && lessons[id].review.dueAt <= now)
        .sort((a, b) => lessons[a].review.dueAt - lessons[b].review.dueAt);
    },

    getQuizState(lessonId, quizId) {
      const state = loadState();
      return state.lessons?.[lessonId]?.quizzes?.[quizId] || {};
    },

    getLessonSummary(lessonId) {
      const state = loadState();
      const lesson = state.lessons?.[lessonId];
      return summarize(lesson);
    },

    refreshHeaderBadge(lessonId) {
      const el = document.querySelector(`[data-lesson-progress="${lessonId}"]`);
      if (!el) return;
      const s = this.getLessonSummary(lessonId);
      const dot = el.querySelector(".progress-dot");
      const label = el.querySelector(".progress-label");
      if (label) {
        const practice = s.needsPractice ? ` · Practice ${s.practiceDone ? "done" : "to do"}` : "";
        label.textContent = `Labs ${s.labsPassed}/${s.labsTotal} · Quiz ${s.quizzesCorrect}/${s.quizzesTotal}${practice}`;
      }
      if (dot) {
        dot.classList.toggle("done", s.complete);
      }
    },

    hydrateMasterPlanBadges() {
      const badges = document.querySelectorAll("[data-master-lesson-status]");
      let completedCount = 0;
      badges.forEach((el) => {
        const lessonId = el.getAttribute("data-master-lesson-status");
        const s = this.getLessonSummary(lessonId);
        if (s.complete) completedCount += 1;
        if (s.complete) {
          el.className = "badge badge-done";
          el.textContent = "Completed";
        } else if (s.labsPassed > 0 || s.quizzesCorrect > 0) {
          el.className = "badge badge-ready";
          el.textContent = `In Progress (${s.labsPassed}/${s.labsTotal} Labs · ${s.quizzesCorrect}/${s.quizzesTotal} Quiz)`;
        }
      });
      const overallEl = document.querySelector("[data-overall-progress]");
      if (overallEl && badges.length > 0) {
        overallEl.textContent = `${completedCount} / ${badges.length} lessons done`;
      }

      document.querySelectorAll("[data-skill-lessons]").forEach((node) => {
        const ids = (node.getAttribute("data-skill-lessons") || "")
          .split(",")
          .map((s) => s.trim())
          .filter(Boolean);
        if (!ids.length) return;
        const doneCount = ids.filter((id) => this.getLessonSummary(id).complete).length;
        const meta = node.querySelector(".skill-node-meta");
        if (doneCount === ids.length) {
          node.classList.add("done");
          if (meta) meta.textContent = `Done (${ids.join(", ")})`;
        } else if (doneCount > 0) {
          if (meta) meta.textContent = `${doneCount}/${ids.length} (${ids.join(", ")})`;
        }
      });
    },

    renderDueReviews() {
      const box = document.querySelector("[data-due-reviews]");
      if (!box) return;
      const due = this.getDueReviews();
      if (!due.length) {
        box.textContent = "Nothing is due. A finished lesson comes back after 3, 10 and 30 days.";
        return;
      }
      box.innerHTML = "";
      due.forEach((id) => {
        const source = document.querySelector(`[data-lesson-row="${id}"]`);
        if (!source) return;
        const link = document.createElement("a");
        link.className = "review-link";
        link.href = `${source.getAttribute("href")}?review=1#quizzes`;
        link.textContent = source.textContent;
        box.appendChild(link);
      });
    }
  };

  function installCopyButtons() {
    document.querySelectorAll(".code-example").forEach((block) => {
      const btn = block.querySelector(".copy-btn");
      const code = block.querySelector("pre code");
      if (!btn || !code) return;
      btn.addEventListener("click", async () => {
        try {
          await navigator.clipboard.writeText(code.textContent);
          const orig = btn.textContent;
          btn.textContent = "Copied";
          setTimeout(() => {
            btn.textContent = orig;
          }, 1400);
        } catch (_) {
          btn.textContent = "Select & Copy";
        }
      });
    });
  }

  /** Adds the "do it for real" task from practice-map.js above the lesson footer. */
  function mountPractice() {
    const lessonId = document.querySelector("[data-lesson-progress]")?.getAttribute("data-lesson-progress");
    const task = window.FDEPractice?.[lessonId];
    const footer = document.querySelector(".lesson-footer");
    if (!task || !footer) return;
    const box = document.createElement("section");
    box.className = "practice-box prose-col";
    box.id = "real-practice";
    box.innerHTML = `
      <h2>Do It for Real</h2>
      <p class="practice-where"><strong>${task.where}</strong> · about ${task.time}</p>
      <ol>${task.steps.map((step) => `<li>${step}</li>`).join("")}</ol>
      <label class="practice-done"><input type="checkbox"> <span>${task.done}</span></label>`;
    footer.parentNode.insertBefore(box, footer);
    const checkbox = box.querySelector("input");
    checkbox.checked = Boolean(loadState().lessons?.[lessonId]?.practiceDone);
    checkbox.addEventListener("change", () => ProgressAPI.setPracticeDone(lessonId, checkbox.checked));
  }

  window.FDECourseProgress = ProgressAPI;

  document.addEventListener("DOMContentLoaded", () => {
    installCopyButtons();
    ProgressAPI.hydrateMasterPlanBadges();
    ProgressAPI.renderDueReviews();
    mountPractice();
    document.querySelectorAll("[data-lesson-progress]").forEach((el) => {
      const id = el.getAttribute("data-lesson-progress");
      ProgressAPI.refreshHeaderBadge(id);
    });
  });
})();
