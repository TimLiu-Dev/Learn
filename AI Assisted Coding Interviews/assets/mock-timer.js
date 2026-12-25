/* ==========================================================================
   Reusable Timed Mock Interview Clock (Wall-Clock Accurate) & Rubric Scorecard
   (./assets/mock-timer.js)
   - Uses Date.now() delta so background tab throttling never drifts while
     you switch to Android Studio / IntelliJ / Terminal!
   - Supports custom durations (45m / 60m) and custom phase milestones
   ========================================================================== */
(function () {
  const STORAGE_PREFIX = "ai_interview_course_mock_";

  function escapeHtml(str) {
    return String(str)
      .replace(/&/g, "&amp;")
      .replace(/</g, "&lt;")
      .replace(/>/g, "&gt;")
      .replace(/"/g, "&quot;");
  }

  function fmt(sec) {
    const s = Math.max(0, sec);
    const m = Math.floor(s / 60);
    const r = s % 60;
    return String(m).padStart(2, "0") + ":" + String(r).padStart(2, "0");
  }

  function notifyProgress() {
    document.dispatchEvent(new CustomEvent("teach:progress"));
  }

  window.initMockInterview = function initMockInterview(config) {
    const id = config.id;
    const totalMinutes = config.minutes || 60;
    const totalSec = totalMinutes * 60;
    let remaining = totalSec;
    let targetEndMs = null;
    let interval = null;

    const phases =
      config.phases && config.phases.length
        ? config.phases
        : [
            { startMin: 0, endMin: 18, label: "Phase 1 · Read & Fix Bug (Target: Min 0–18)" },
            { startMin: 18, endMin: 42, label: "Phase 2 · Feature Extension (Target: Min 18–42)" },
            { startMin: 42, endMin: 60, label: "Phase 3 · Scale, Tests & Defense (Target: Min 42–60)" },
          ];

    const ticksHtml = phases
      .slice(1)
      .map((p) => {
        const leftPct = Math.min(98, Math.max(2, (p.startMin / totalMinutes) * 100)).toFixed(1);
        return `<span class="mock-tick" style="left:${leftPct}%" title="${escapeHtml(p.label)}">${p.startMin}m</span>`;
      })
      .join("");

    const hud = document.getElementById("mock-hud");
    if (hud) {
      hud.className = "mock-hud";
      hud.innerHTML = `
        <div class="mock-hud-top">
          <div>
            <div class="mock-hud-label">Wall-Clock Mock Timer (${totalMinutes} Min · Drift-Proof)</div>
            <div class="mock-hud-time" data-role="clock">${fmt(remaining)}</div>
          </div>
          <div class="mock-hud-phase" data-role="phase-label">${escapeHtml(phases[0].label)}</div>
          <div style="display:flex;gap:0.45rem;flex-wrap:wrap;">
            <button type="button" class="btn btn-primary btn-sm" data-role="toggle">Start ${totalMinutes}-Min Timer</button>
            <button type="button" class="btn btn-sm" data-role="reset">Reset</button>
          </div>
        </div>
        <div class="mock-bar-wrap">
          <div class="mock-bar-fill" data-role="bar" style="width:0%"></div>
          ${ticksHtml}
        </div>
      `;

      const clockEl = hud.querySelector('[data-role="clock"]');
      const phaseEl = hud.querySelector('[data-role="phase-label"]');
      const barEl = hud.querySelector('[data-role="bar"]');
      const toggleBtn = hud.querySelector('[data-role="toggle"]');
      const resetBtn = hud.querySelector('[data-role="reset"]');

      function syncRemainingFromWallClock() {
        if (targetEndMs !== null) {
          remaining = Math.max(0, Math.round((targetEndMs - Date.now()) / 1000));
        }
      }

      function renderClock() {
        syncRemainingFromWallClock();
        const elapsedSec = totalSec - remaining;
        const elapsedMin = elapsedSec / 60;
        const pct = Math.min(100, (elapsedSec / totalSec) * 100);
        clockEl.textContent = fmt(remaining);
        barEl.style.width = pct.toFixed(1) + "%";

        if (remaining <= 0) {
          phaseEl.textContent = "Time's up! Deliver your 60-second invariants, Big-O & rollout recap.";
        } else {
          const active =
            phases.find((p) => elapsedMin >= p.startMin && elapsedMin < p.endMin) ||
            phases[phases.length - 1];
          phaseEl.textContent = active.label;
        }
      }

      function tick() {
        renderClock();
        if (remaining <= 0 && interval) {
          clearInterval(interval);
          interval = null;
          targetEndMs = null;
          toggleBtn.textContent = "Finished";
        }
      }

      toggleBtn.addEventListener("click", () => {
        if (interval) {
          syncRemainingFromWallClock();
          clearInterval(interval);
          interval = null;
          targetEndMs = null;
          toggleBtn.textContent = "Resume Timer";
          renderClock();
        } else {
          if (remaining <= 0) remaining = totalSec;
          targetEndMs = Date.now() + remaining * 1000;
          interval = setInterval(tick, 500);
          toggleBtn.textContent = "Pause Timer";
          renderClock();
        }
      });

      resetBtn.addEventListener("click", () => {
        if (interval) {
          clearInterval(interval);
          interval = null;
        }
        targetEndMs = null;
        remaining = totalSec;
        toggleBtn.textContent = `Start ${totalMinutes}-Min Timer`;
        renderClock();
      });

      document.addEventListener("visibilitychange", () => {
        if (interval) tick();
      });
    }

    // Progressive Phase / Curveball Reveal Buttons
    document.querySelectorAll("[data-reveal-target]").forEach((btn) => {
      btn.addEventListener("click", () => {
        const target = document.getElementById(btn.getAttribute("data-reveal-target"));
        if (!target) return;
        const hidden = target.hidden;
        target.hidden = !hidden;
        btn.textContent = hidden
          ? btn.getAttribute("data-hide-label") || "Hide Section"
          : btn.getAttribute("data-show-label") || "Reveal Section";
      });
    });

    // Persistent Mid / Senior Rubric Self-Scorecard
    const scorer = document.getElementById("mock-scorecard");
    if (scorer && config.rubric) {
      let saved = {};
      try {
        saved = JSON.parse(localStorage.getItem(STORAGE_PREFIX + id) || "{}");
      } catch (_) {}

      function renderScorer() {
        let total = 0;
        const max = config.rubric.length * 4;
        const rows = config.rubric
          .map((item, idx) => {
            const val = Number(saved["r" + idx] || 0);
            total += val;
            return `
              <div class="rubric-row">
                <div>
                  <strong>${escapeHtml(item.title)}</strong>
                  <div class="lesson-sub">${escapeHtml(item.criteria)}</div>
                </div>
                <div class="rubric-btns">
                  ${[1, 2, 3, 4]
                    .map(
                      (score) =>
                        `<button type="button" class="btn btn-sm ${val === score ? "btn-primary" : ""}" data-ridx="${idx}" data-score="${score}">${score}</button>`
                    )
                    .join("")}
                </div>
              </div>
            `;
          })
          .join("");

        let verdict = "Score each pillar (1=No-Hire, 2=Lean No, 3=Mid L4 Hire, 4=Senior L5 Strong Hire)";
        let vClass = "idle";
        const filled = Object.keys(saved).filter((k) => k.startsWith("r") && Number(saved[k]) > 0).length;
        if (filled === config.rubric.length) {
          const avg = total / config.rubric.length;
          if (avg >= 3.5) {
            verdict = `Strong Senior L5 Signal (${total}/${max} · avg ${avg.toFixed(1)})`;
            vClass = "pass";
          } else if (avg >= 2.8) {
            verdict = `Solid Mid L4 Hire / Borderline Senior (${total}/${max} · avg ${avg.toFixed(1)})`;
            vClass = "pass";
          } else {
            verdict = `Needs Another Cold Retry (${total}/${max} · avg ${avg.toFixed(1)})`;
            vClass = "fail";
          }
        }

        scorer.innerHTML = `
          <div class="lab-summary ${vClass}">${verdict}</div>
          ${rows}
        `;

        scorer.querySelectorAll("[data-ridx]").forEach((btn) => {
          btn.addEventListener("click", () => {
            saved["r" + btn.getAttribute("data-ridx")] = Number(btn.getAttribute("data-score"));
            saved.updatedAt = new Date().toISOString();
            try {
              localStorage.setItem(STORAGE_PREFIX + id, JSON.stringify(saved));
            } catch (_) {}
            renderScorer();
            notifyProgress();
          });
        });
      }
      renderScorer();
    }
  };
})();
