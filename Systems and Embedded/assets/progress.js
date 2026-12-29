/* LocalStorage-backed progress, quiz mastery & spaced-repetition (1d -> 3d -> 7d -> 14d -> 30d) tracker. */
(function () {
  const KEY = "embedded_path_bc_completed_v2";
  const LEGACY_KEY = "embedded_path_b_completed_v1";
  const META_KEY = "embedded_path_bc_spaced_v1";
  const INTERVAL_DAYS = [1, 3, 7, 14, 30];
  const DAY_MS = 86400 * 1000;

  function loadSet() {
    try {
      const raw = localStorage.getItem(KEY) || localStorage.getItem(LEGACY_KEY);
      return new Set(raw ? JSON.parse(raw) : []);
    } catch (_) {
      return new Set();
    }
  }

  function saveSet(set) {
    try {
      localStorage.setItem(KEY, JSON.stringify(Array.from(set).sort()));
    } catch (_) {}
  }

  function loadMeta() {
    try {
      const raw = localStorage.getItem(META_KEY);
      return raw ? JSON.parse(raw) : {};
    } catch (_) {
      return {};
    }
  }

  function saveMeta(meta) {
    try {
      localStorage.setItem(META_KEY, JSON.stringify(meta));
    } catch (_) {}
  }

  function scheduleNext(entry, passed) {
    const now = Date.now();
    const curStage = typeof entry.stage === "number" ? entry.stage : -1;
    const nextStage = passed ? Math.min(curStage + 1, INTERVAL_DAYS.length - 1) : 0;
    entry.stage = nextStage;
    entry.lastReviewedAt = now;
    entry.nextReviewAt = now + INTERVAL_DAYS[nextStage] * DAY_MS;
    return entry;
  }

  window.recordLessonQuizScore = function (lessonId, score, total) {
    if (!lessonId) return;
    const meta = loadMeta();
    const entry = meta[lessonId] || {};
    const prevBest = typeof entry.bestScore === "number" ? entry.bestScore : -1;
    entry.bestScore = Math.max(prevBest, score);
    entry.total = total;
    scheduleNext(entry, score === total);
    meta[lessonId] = entry;
    saveMeta(meta);
  };

  window.recordSpacedReviewItem = function (lessonId, isRight) {
    if (!lessonId) return;
    const meta = loadMeta();
    const entry = meta[lessonId] || {};
    scheduleNext(entry, isRight);
    meta[lessonId] = entry;
    saveMeta(meta);
  };

  function isDueForReview(id, completedSet, meta) {
    const m = meta[id];
    if (!completedSet.has(id) && !m) return false;
    if (!m || !m.nextReviewAt) return completedSet.has(id);
    return Date.now() >= m.nextReviewAt;
  }

  function initLessonToggle() {
    const btn = document.querySelector("[data-lesson-complete]");
    if (!btn) return;
    const id = btn.getAttribute("data-lesson-complete");
    function render() {
      const done = loadSet().has(id);
      btn.classList.toggle("is-done", done);
      btn.setAttribute("aria-pressed", String(done));
      btn.textContent = done ? "✓ Completed (click to unmark)" : "Mark lesson complete";
    }
    btn.addEventListener("click", () => {
      const s = loadSet();
      if (s.has(id)) {
        s.delete(id);
      } else {
        s.add(id);
        const meta = loadMeta();
        if (!meta[id] || !meta[id].nextReviewAt) {
          meta[id] = scheduleNext(meta[id] || {}, true);
          saveMeta(meta);
        }
      }
      saveSet(s);
      render();
    });
    render();
  }

  function initKeyboardNav() {
    document.addEventListener("keydown", (e) => {
      if (e.target && /^(INPUT|TEXTAREA|SELECT)$/.test(e.target.tagName)) return;
      if (e.altKey && (e.key === "ArrowRight" || e.key === "ArrowLeft")) {
        const links = Array.from(document.querySelectorAll(".lesson-nav-bottom a"));
        const target = e.key === "ArrowRight"
          ? links.find((a) => a.textContent.includes("→"))
          : links.find((a) => a.textContent.includes("←"));
        if (target && target.href) {
          e.preventDefault();
          window.location.href = target.href;
        }
      }
    });
  }

  function initHubProgress() {
    const bar = document.getElementById("course-progress-bar");
    const label = document.getElementById("course-progress-label");
    const resumeLink = document.getElementById("resume-lesson-btn");
    const resetBtn = document.getElementById("reset-progress-btn");
    const exportBtn = document.getElementById("export-progress-btn");
    const importBtn = document.getElementById("import-progress-btn");
    const searchInput = document.getElementById("hub-search");
    const filterBtns = document.querySelectorAll("[data-hub-filter]");
    const duePill = document.querySelector('[data-hub-filter="due"]');
    const cards = Array.from(document.querySelectorAll("[data-hub-lesson]"));
    const phaseSections = Array.from(document.querySelectorAll("[data-phase-section]"));
    const emptyState = document.getElementById("hub-empty-state");
    if (!cards.length) return;

    let activeFilter = "all";

    function updateProgress() {
      const s = loadSet();
      const meta = loadMeta();
      let count = 0;
      let dueCount = 0;

      cards.forEach((card) => {
        const id = card.getAttribute("data-hub-lesson");
        const badge = card.querySelector("[data-status-badge]");
        const tagRow = card.querySelector(".tag-row");
        const origText = card.dataset.origBadge || (badge ? badge.textContent : "Core");
        const origCls = card.dataset.origBadgeCls || (badge ? badge.className : "badge");
        card.dataset.origBadge = origText;
        card.dataset.origBadgeCls = origCls;

        if (s.has(id)) {
          count++;
          card.classList.add("is-completed");
          if (badge) {
            badge.textContent = "✓ Done";
            badge.className = "badge done";
          }
        } else {
          card.classList.remove("is-completed");
          if (badge) {
            badge.textContent = origText;
            badge.className = origCls;
          }
        }

        const due = isDueForReview(id, s, meta);
        if (due) dueCount++;

        // Render quiz mastery / due pill dynamically
        if (tagRow) {
          let qBadge = tagRow.querySelector("[data-quiz-badge]");
          const m = meta[id];
          if (m && typeof m.bestScore === "number" && m.total) {
            if (!qBadge) {
              qBadge = document.createElement("span");
              qBadge.setAttribute("data-quiz-badge", "1");
              tagRow.appendChild(qBadge);
            }
            qBadge.className = "badge " + (due ? "opt" : m.bestScore === m.total ? "done" : "");
            qBadge.textContent = due ? `Review Due · ${m.bestScore}/${m.total}` : `Quiz ${m.bestScore}/${m.total}`;
          } else if (due) {
            if (!qBadge) {
              qBadge = document.createElement("span");
              qBadge.setAttribute("data-quiz-badge", "1");
              tagRow.appendChild(qBadge);
            }
            qBadge.className = "badge opt";
            qBadge.textContent = "Review Due";
          } else if (qBadge) {
            qBadge.remove();
          }
        }
      });

      const pct = Math.round((count / cards.length) * 100);
      if (bar) bar.style.width = pct + "%";
      if (label) {
        label.textContent = `${count} / ${cards.length} lessons completed (${pct}%)${dueCount ? ` · ${dueCount} due for review` : ""}`;
      }
      if (duePill) {
        duePill.textContent = `Due for Review (${dueCount})`;
      }
      applyFilters();
    }

    function applyFilters() {
      const q = (searchInput ? searchInput.value : "").trim().toLowerCase();
      const s = loadSet();
      const meta = loadMeta();
      let visibleCount = 0;
      let nextVisible = null;
      let nextCore = null;

      cards.forEach((card) => {
        const id = card.getAttribute("data-hub-lesson");
        const text = card.textContent.toLowerCase();
        const tagList = (card.getAttribute("data-tags") || "")
          .toLowerCase()
          .split(/\s+/)
          .filter(Boolean);

        let matchFilter = true;
        if (activeFilter === "remaining") matchFilter = !s.has(id);
        else if (activeFilter === "due") matchFilter = isDueForReview(id, s, meta);
        else if (activeFilter !== "all") matchFilter = tagList.includes(activeFilter);

        const matchSearch = !q || text.includes(q) || tagList.some((t) => t.includes(q));
        const show = matchFilter && matchSearch;
        card.style.display = show ? "" : "none";

        if (show) {
          visibleCount++;
          if (!s.has(id) && !nextVisible) nextVisible = card;
        }
        if (!s.has(id) && tagList.includes("core") && !nextCore) {
          nextCore = card;
        }
      });

      phaseSections.forEach((sec) => {
        const anyShown = Array.from(sec.querySelectorAll("[data-hub-lesson]")).some(
          (c) => c.style.display !== "none"
        );
        sec.style.display = anyShown ? "" : "none";
      });

      if (emptyState) {
        emptyState.style.display = visibleCount === 0 ? "block" : "none";
      }

      if (resumeLink) {
        const target = activeFilter === "all" && !q ? nextCore || nextVisible : nextVisible;
        if (target) {
          const tid = target.getAttribute("data-hub-lesson");
          resumeLink.href = target.getAttribute("href");
          resumeLink.textContent = `Resume: Lesson ${tid} →`;
        } else {
          resumeLink.href = "review.html";
          resumeLink.textContent = "All matching done! Mixed Review →";
        }
      }
    }

    filterBtns.forEach((btn) => {
      btn.addEventListener("click", () => {
        activeFilter = btn.getAttribute("data-hub-filter");
        filterBtns.forEach((b) => b.classList.toggle("active", b === btn));
        applyFilters();
      });
    });

    if (searchInput) searchInput.addEventListener("input", applyFilters);

    if (resetBtn) {
      resetBtn.addEventListener("click", () => {
        if (confirm("Reset all locally saved lesson checkmarks and quiz scores?")) {
          saveSet(new Set());
          saveMeta({});
          updateProgress();
        }
      });
    }

    if (exportBtn) {
      exportBtn.addEventListener("click", () => {
        const payload = JSON.stringify({
          completed: Array.from(loadSet()).sort(),
          spaced: loadMeta()
        });
        if (navigator.clipboard && navigator.clipboard.writeText) {
          navigator.clipboard.writeText(payload).then(
            () => alert("Progress & spaced-review JSON copied to clipboard!"),
            () => prompt("Copy your progress backup JSON:", payload)
          );
        } else {
          prompt("Copy your progress backup JSON:", payload);
        }
      });
    }

    if (importBtn) {
      importBtn.addEventListener("click", () => {
        const raw = prompt("Paste previously exported progress JSON:");
        if (!raw) return;
        try {
          const parsed = JSON.parse(raw);
          const list = Array.isArray(parsed) ? parsed : parsed.completed;
          if (!Array.isArray(list)) throw new Error("Invalid format");
          saveSet(new Set(list.map(String)));
          if (parsed && parsed.spaced && typeof parsed.spaced === "object") {
            saveMeta(parsed.spaced);
          }
          updateProgress();
        } catch (_) {
          alert('Could not parse progress JSON. Expected {"completed":["0001",...]}.');
        }
      });
    }

    updateProgress();
  }

  document.addEventListener("DOMContentLoaded", () => {
    initLessonToggle();
    initHubProgress();
    initKeyboardNav();
  });
})();
