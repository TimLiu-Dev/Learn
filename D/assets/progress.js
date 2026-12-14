/**
 * LocalStorage progress tracker for Master Plan, Individual Lessons & Capstone Sprint Log.
 * Syncs lesson completion across Master Plan checkboxes and in-lesson completion buttons.
 */
(function () {
  "use strict";

  const PROGRESS_KEY = "dating_mastery_completed_v1";
  const SPRINT_KEY = "dating_mastery_capstone_sprint_v1";

  function loadJson(key, fallback) {
    try {
      const raw = localStorage.getItem(key);
      return raw ? JSON.parse(raw) : fallback;
    } catch (_) {
      return fallback;
    }
  }

  function saveJson(key, val) {
    try {
      localStorage.setItem(key, JSON.stringify(val));
    } catch (_) {}
  }

  function detectLessonIdFromPage() {
    const explicit = document.body && document.body.getAttribute("data-lesson-id");
    if (explicit) return explicit;
    const path = window.location.pathname || "";
    const file = path.split("/").pop() || "";
    const coreMatch = file.match(/^(\d{4})-/);
    if (coreMatch) return coreMatch[1];
    const optMatch = file.match(/^(opt-\d{2})-/i);
    if (optMatch) return optMatch[1].toUpperCase();
    return null;
  }

  function initMasterPlanProgress() {
    const summaryEl = document.getElementById("progress-summary");
    const fillEl = document.getElementById("progress-fill");
    const checkboxes = Array.from(document.querySelectorAll(".lesson-check[data-lesson-id]"));
    if (!checkboxes.length) return;

    const doneMap = loadJson(PROGRESS_KEY, {});

    function refresh() {
      let doneCount = 0;
      checkboxes.forEach((cb) => {
        const id = cb.getAttribute("data-lesson-id");
        const checked = Boolean(doneMap[id]);
        cb.checked = checked;
        const row = cb.closest(".lesson-item");
        if (row) row.classList.toggle("is-done", checked);
        if (checked) doneCount += 1;
      });
      const total = checkboxes.length;
      const pct = Math.round((doneCount / total) * 100);
      if (summaryEl) {
        summaryEl.textContent = `${doneCount} / ${total} modules completed (${pct}%)`;
      }
      if (fillEl) {
        fillEl.style.width = `${pct}%`;
      }
    }

    checkboxes.forEach((cb) => {
      cb.addEventListener("change", function () {
        const id = this.getAttribute("data-lesson-id");
        doneMap[id] = this.checked;
        saveJson(PROGRESS_KEY, doneMap);
        refresh();
      });
    });

    const resetBtn = document.getElementById("progress-reset-btn");
    if (resetBtn) {
      resetBtn.addEventListener("click", function () {
        if (!window.confirm("Reset completion checkmarks across all 28 modules?")) {
          return;
        }
        Object.keys(doneMap).forEach((k) => delete doneMap[k]);
        saveJson(PROGRESS_KEY, doneMap);
        refresh();
      });
    }

    window.addEventListener("storage", function (e) {
      if (e.key === PROGRESS_KEY) {
        const latest = loadJson(PROGRESS_KEY, {});
        Object.keys(doneMap).forEach((k) => delete doneMap[k]);
        Object.assign(doneMap, latest);
        refresh();
      }
    });

    refresh();
  }

  function initInLessonCompletion() {
    const lessonId = detectLessonIdFromPage();
    if (!lessonId) return;

    const metaRow = document.querySelector(".lesson-header .meta-row");
    const footer = document.querySelector(".lesson-footer");

    const buttons = [];

    function createToggleBtn(extraClass) {
      const btn = document.createElement("button");
      btn.type = "button";
      btn.className = "lesson-complete-btn" + (extraClass ? " " + extraClass : "");
      btn.setAttribute("data-lesson-toggle", lessonId);
      buttons.push(btn);
      return btn;
    }

    if (metaRow && !metaRow.querySelector("[data-lesson-toggle]")) {
      metaRow.appendChild(createToggleBtn("meta-complete-btn"));
    }

    if (footer && !document.querySelector(".lesson-complete-bar")) {
      const bar = document.createElement("div");
      bar.className = "lesson-complete-bar";
      const label = document.createElement("span");
      label.className = "lesson-complete-hint";
      label.textContent = `Finished the quiz and Field Micro-Rep for Module ${lessonId}?`;
      const btn = createToggleBtn("");
      bar.appendChild(label);
      bar.appendChild(btn);
      footer.parentNode.insertBefore(bar, footer);
    }

    function syncButtons() {
      const doneMap = loadJson(PROGRESS_KEY, {});
      const isDone = Boolean(doneMap[lessonId]);
      buttons.forEach((btn) => {
        btn.classList.toggle("is-done", isDone);
        btn.setAttribute("aria-pressed", isDone ? "true" : "false");
        btn.textContent = isDone
          ? `✓ Module ${lessonId} Completed`
          : `Mark Module ${lessonId} Complete`;
      });
    }

    buttons.forEach((btn) => {
      btn.addEventListener("click", function () {
        const doneMap = loadJson(PROGRESS_KEY, {});
        doneMap[lessonId] = !doneMap[lessonId];
        saveJson(PROGRESS_KEY, doneMap);
        syncButtons();
      });
    });

    syncButtons();
  }

  function initCapstoneSprint() {
    const inputs = Array.from(document.querySelectorAll(".sprint-input[data-sprint-key]"));
    if (!inputs.length) return;

    const saved = loadJson(SPRINT_KEY, {});
    const totalEl = document.getElementById("sprint-rubric-total");

    function clampIfNumeric(el) {
      if (el.type !== "number" || el.value === "") return;
      let val = Number(el.value);
      if (Number.isNaN(val)) {
        el.value = "";
        return;
      }
      const minAttr = el.getAttribute("min");
      const maxAttr = el.getAttribute("max");
      if (minAttr !== null && minAttr !== "") {
        val = Math.max(Number(minAttr), val);
      }
      if (maxAttr !== null && maxAttr !== "") {
        val = Math.min(Number(maxAttr), val);
      }
      el.value = String(val);
    }

    function updateRubricTotal() {
      if (!totalEl) return;
      let sum = 0;
      inputs.forEach((el) => {
        if (el.getAttribute("data-sprint-score") === "true") {
          const val = Number(el.value) || 0;
          const max = Number(el.getAttribute("max")) || 0;
          sum += Math.max(0, Math.min(max, val));
        }
      });
      totalEl.textContent = `${sum} / 100 pts`;
    }

    inputs.forEach((el) => {
      const k = el.getAttribute("data-sprint-key");
      if (el.type === "checkbox") {
        el.checked = Boolean(saved[k]);
      } else if (saved[k] !== undefined) {
        el.value = saved[k];
        clampIfNumeric(el);
      }
      el.addEventListener("input", function () {
        if (el.getAttribute("data-sprint-score") === "true") {
          clampIfNumeric(el);
        }
        saved[k] = el.type === "checkbox" ? el.checked : el.value;
        saveJson(SPRINT_KEY, saved);
        updateRubricTotal();
      });
      el.addEventListener("change", function () {
        clampIfNumeric(el);
        saved[k] = el.type === "checkbox" ? el.checked : el.value;
        saveJson(SPRINT_KEY, saved);
        updateRubricTotal();
      });
    });

    const clearBtn = document.getElementById("sprint-reset-btn");
    if (clearBtn) {
      clearBtn.addEventListener("click", function () {
        if (!window.confirm("Clear all saved Capstone rubric scores and 6-week field sprint logs?")) {
          return;
        }
        Object.keys(saved).forEach((k) => delete saved[k]);
        saveJson(SPRINT_KEY, saved);
        inputs.forEach((el) => {
          if (el.type === "checkbox") el.checked = false;
          else el.value = "";
        });
        updateRubricTotal();
      });
    }

    updateRubricTotal();
  }

  function init() {
    initMasterPlanProgress();
    initInLessonCompletion();
    initCapstoneSprint();
  }

  if (document.readyState === "loading") {
    document.addEventListener("DOMContentLoaded", init);
  } else {
    init();
  }
})();
