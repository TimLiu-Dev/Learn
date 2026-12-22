/* ==========================================================================
   Reusable 60-Min Mock AI Interview Timer & Rubric Scorecard
   (./assets/mock-timer.js)
   ========================================================================== */
(function () {
  const STORAGE_PREFIX = "ai_interview_course_mock_";

  function fmt(sec) {
    const s = Math.max(0, sec);
    const m = Math.floor(s / 60);
    const r = s % 60;
    return String(m).padStart(2, "0") + ":" + String(r).padStart(2, "0");
  }

  window.initMockInterview = function initMockInterview(config) {
    const id = config.id;
    const totalSec = (config.minutes || 60) * 60;
    let remaining = totalSec;
    let interval = null;

    const hud = document.getElementById("mock-hud");
    if (hud) {
      hud.innerHTML = `
        <div class="mock-hud-top">
          <div>
            <div class="mock-hud-label">Mock AI Interview Clock</div>
            <div class="mock-hud-time" data-role="clock">${fmt(remaining)}</div>
          </div>
          <div class="mock-hud-phase" data-role="phase-label">Phase 1 · Read &amp; Fix Bug (Min 0–18)</div>
          <div style="display:flex;gap:0.45rem;flex-wrap:wrap;">
            <button type="button" class="btn btn-primary btn-sm" data-role="toggle">Start 60-Min Timer</button>
            <button type="button" class="btn btn-sm" data-role="reset">Reset</button>
          </div>
        </div>
        <div class="mock-bar-wrap">
          <div class="mock-bar-fill" data-role="bar" style="width:0%"></div>
          <span class="mock-tick" style="left:30%" title="Phase 2 target: 18 min">18m</span>
          <span class="mock-tick" style="left:70%" title="Phase 3 target: 42 min">42m</span>
        </div>
      `;

      const clockEl = hud.querySelector('[data-role="clock"]');
      const phaseEl = hud.querySelector('[data-role="phase-label"]');
      const barEl = hud.querySelector('[data-role="bar"]');
      const toggleBtn = hud.querySelector('[data-role="toggle"]');
      const resetBtn = hud.querySelector('[data-role="reset"]');

      function renderClock() {
        const elapsed = totalSec - remaining;
        const pct = Math.min(100, (elapsed / totalSec) * 100);
        clockEl.textContent = fmt(remaining);
        barEl.style.width = pct.toFixed(1) + "%";
        if (elapsed < 18 * 60) {
          phaseEl.textContent = "Phase 1 · Read & Fix Bug (Target: Min 0–18)";
        } else if (elapsed < 42 * 60) {
          phaseEl.textContent = "Phase 2 · Feature Extension (Target: Min 18–42)";
        } else if (remaining > 0) {
          phaseEl.textContent = "Phase 3 · Scale, Tests & Defense (Target: Min 42–60)";
        } else {
          phaseEl.textContent = "Time's up! Wrap up with trade-offs & test summary.";
        }
      }

      toggleBtn.addEventListener("click", () => {
        if (interval) {
          clearInterval(interval);
          interval = null;
          toggleBtn.textContent = "Resume Timer";
        } else {
          interval = setInterval(() => {
            if (remaining > 0) remaining--;
            renderClock();
            if (remaining === 0) {
              clearInterval(interval);
              interval = null;
              toggleBtn.textContent = "Finished";
            }
          }, 1000);
          toggleBtn.textContent = "Pause Timer";
        }
      });

      resetBtn.addEventListener("click", () => {
        if (interval) {
          clearInterval(interval);
          interval = null;
        }
        remaining = totalSec;
        toggleBtn.textContent = "Start 60-Min Timer";
        renderClock();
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
                  <strong>${item.title}</strong>
                  <div class="lesson-sub">${item.criteria}</div>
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

        let verdict = "Score each pillar (1=No-Hire, 2=Lean No, 3=Mid Hire, 4=Senior Strong Hire)";
        let vClass = "idle";
        const filled = Object.keys(saved).filter((k) => saved[k] > 0).length;
        if (filled === config.rubric.length) {
          const avg = total / config.rubric.length;
          if (avg >= 3.5) {
            verdict = `Strong Senior Signal (${total}/${max} · avg ${avg.toFixed(1)})`;
            vClass = "pass";
          } else if (avg >= 2.8) {
            verdict = `Solid Mid Hire / Borderline Senior (${total}/${max} · avg ${avg.toFixed(1)})`;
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
            try {
              localStorage.setItem(STORAGE_PREFIX + id, JSON.stringify(saved));
            } catch (_) {}
            renderScorer();
          });
        });
      }
      renderScorer();
    }
  };
})();
