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
      const waitDays = allRight ? REVIEW_DAYS[lesson.review.stage] : 1;
      lesson.review.dueAt = now + waitDays * DAY_MS;
      this.updateReviewBanner(allRight, waitDays);
    },

    updateReviewBanner(allRight, waitDays) {
      const banner = document.querySelector("[data-review-banner]");
      if (!banner) return;
      banner.className = `callout ${allRight ? "pass" : "warn"}`;
      banner.innerHTML = allRight
        ? `<div class="callout-title">Review complete</div><p>All questions answered correctly on the first try. Next review scheduled in <strong>${waitDays} days</strong>. <a href="../master-plan.html#reviews">Back to Master Plan</a>.</p>`
        : `<div class="callout-title">Review recorded</div><p>One or more first answers missed. Scheduled again for <strong>tomorrow</strong> so the concept sticks. <a href="../master-plan.html#reviews">Back to Master Plan</a>.</p>`;
    },

    mountReviewBanner() {
      if (!this.isReviewMode()) return;
      const quizzes = document.getElementById("quizzes");
      if (!quizzes || quizzes.querySelector("[data-review-banner]")) return;
      const banner = document.createElement("div");
      banner.setAttribute("data-review-banner", "");
      banner.className = "callout";
      banner.innerHTML = `<div class="callout-title">Spaced-Repetition Review Mode</div><p>Answer every question below from memory. Your first answer to each question schedules the next review (3, 10, or 30 days).</p>`;
      const heading = quizzes.querySelector("h2");
      if (heading && heading.nextSibling) quizzes.insertBefore(banner, heading.nextSibling);
      else quizzes.prepend(banner);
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
      const stageTotals = {};
      const stageDone = {};
      badges.forEach((el) => {
        const lessonId = el.getAttribute("data-master-lesson-status");
        const stage = el.closest("section[id^='stage-']")?.id?.replace("stage-", "") || "";
        if (stage) {
          stageTotals[stage] = (stageTotals[stage] || 0) + 1;
          stageDone[stage] = stageDone[stage] || 0;
        }
        const s = this.getLessonSummary(lessonId);
        if (s.complete) {
          completedCount += 1;
          if (stage) stageDone[stage] += 1;
          el.className = "badge badge-done";
          el.textContent = "Completed";
        } else if (s.labsPassed > 0 || s.quizzesCorrect > 0 || s.practiceDone) {
          el.className = "badge badge-ready";
          const practiceSuffix = s.needsPractice ? (s.practiceDone ? " · Practice done" : " · Practice to do") : "";
          el.textContent = `In Progress (${s.labsPassed}/${s.labsTotal} Labs · ${s.quizzesCorrect}/${s.quizzesTotal} Quiz${practiceSuffix})`;
        }
      });
      document.querySelectorAll("[data-stage-progress]").forEach((el) => {
        const stage = el.getAttribute("data-stage-progress");
        const total = stageTotals[stage] || 0;
        const done = stageDone[stage] || 0;
        if (total > 0) el.textContent = `${done} / ${total} done`;
      });
      const overallEl = document.querySelector("[data-overall-progress]");
      if (overallEl && badges.length > 0) {
        if (stageTotals["1"]) {
          overallEl.textContent = `Stage 1: ${stageDone["1"] || 0}/${stageTotals["1"]} · Total: ${completedCount}/${badges.length}`;
        } else {
          overallEl.textContent = `${completedCount} / ${badges.length} lessons done`;
        }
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
        box.innerHTML = "<p>Nothing is due. A finished lesson comes back after 3, 10 and 30 days.</p>";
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
    },

    renderNextLesson() {
      const descEl = document.querySelector("[data-next-lesson-desc]");
      const linkEl = document.querySelector("[data-next-lesson-link]");
      if (!descEl || !linkEl) return;
      const stage1Rows = [...document.querySelectorAll("#stage-1 [data-lesson-row]")];
      const allRows = [...document.querySelectorAll("[data-lesson-row]")];
      if (!allRows.length) return;
      const nextStage1 = stage1Rows.find((a) => !this.getLessonSummary(a.getAttribute("data-lesson-row")).complete);
      if (nextStage1) {
        const idx = stage1Rows.indexOf(nextStage1) + 1;
        const id = nextStage1.getAttribute("data-lesson-row");
        const s = this.getLessonSummary(id);
        const started = s.labsPassed > 0 || s.quizzesCorrect > 0 || s.practiceDone;
        descEl.textContent = `Stage 1 · Step ${idx} of ${stage1Rows.length}: ${nextStage1.textContent}`;
        linkEl.href = nextStage1.getAttribute("href");
        linkEl.textContent = `${started ? "Resume" : idx === 1 ? "Start" : "Continue"} Step ${idx} →`;
        return;
      }
      const nextAny = allRows.find((a) => !this.getLessonSummary(a.getAttribute("data-lesson-row")).complete);
      if (nextAny) {
        descEl.textContent = `Stage 1 complete (ready to apply!). Next optional lesson: ${nextAny.textContent}`;
        linkEl.href = nextAny.getAttribute("href");
        linkEl.textContent = "Open Next Lesson →";
      } else {
        descEl.textContent = "All 60 lessons across all 4 stages completed.";
        linkEl.href = "#projects";
        linkEl.textContent = "Review Your Projects →";
      }
    },

    installProgressBackup() {
      const exportBtn = document.querySelector("[data-export-progress]");
      const importBtn = document.querySelector("[data-import-progress]");
      const fileInput = document.querySelector("[data-import-input]");
      const statusEl = document.querySelector("[data-backup-status]");
      if (!exportBtn || !importBtn || !fileInput) return;

      const say = (msg) => {
        if (statusEl) statusEl.textContent = msg;
      };

      exportBtn.addEventListener("click", () => {
        const payload = JSON.stringify(loadState(), null, 2);
        const blob = new Blob([payload], { type: "application/json" });
        const url = URL.createObjectURL(blob);
        const a = document.createElement("a");
        const day = new Date().toISOString().slice(0, 10);
        a.href = url;
        a.download = `fde-progress-${day}.json`;
        document.body.appendChild(a);
        a.click();
        a.remove();
        URL.revokeObjectURL(url);
        say(`Exported fde-progress-${day}.json`);
      });

      importBtn.addEventListener("click", () => fileInput.click());
      fileInput.addEventListener("change", async () => {
        const file = fileInput.files?.[0];
        if (!file) return;
        try {
          const parsed = JSON.parse(await file.text());
          if (!parsed || typeof parsed !== "object" || typeof parsed.lessons !== "object") {
            throw new Error("Invalid progress file");
          }
          saveState(parsed);
          this.hydrateMasterPlanBadges();
          this.renderDueReviews();
          this.renderNextLesson();
          say(`Restored ${Object.keys(parsed.lessons).length} lesson record(s).`);
        } catch (_) {
          say("Could not read file — choose a valid fde-progress JSON backup.");
        } finally {
          fileInput.value = "";
        }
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
    ProgressAPI.renderNextLesson();
    ProgressAPI.installProgressBackup();
    ProgressAPI.mountReviewBanner();
    mountPractice();
    document.querySelectorAll("[data-lesson-progress]").forEach((el) => {
      const id = el.getAttribute("data-lesson-progress");
      ProgressAPI.refreshHeaderBadge(id);
    });
  });
})();
