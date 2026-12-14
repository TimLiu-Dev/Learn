/* ==========================================================================
   Interactive Total Compensation & 4-Year Vesting Calculator
   Compares Big Tech RSU schedules (Even 25% vs Amazon 5/15/40/40 quarterly)
   and discounts illiquid Startup Option grants (409A / risk haircut).
   ========================================================================== */

(function () {
  const PRESETS = {
    midtech: {
      label: "2027 Mid-Tech L4",
      base: 168000,
      bonusPct: 10,
      rsuTotal: 160000,
      equityHaircutPct: 0,
      signOnY1: 20000,
      signOnY2: 0,
      schedule: "even",
      note: "Liquid public/late-stage RSU grant vesting 25% per year."
    },
    startupSeriesB: {
      label: "Series B Startup (Paper Options)",
      base: 175000,
      bonusPct: 0,
      rsuTotal: 220000,
      equityHaircutPct: 60,
      signOnY1: 15000,
      signOnY2: 0,
      schedule: "even",
      note: "Illiquid ISO/NSO paper options: 60% risk/409A haircut models realistic expected liquid value."
    },
    bigtechEven: {
      label: "Google / Meta L5 (25/25/25/25)",
      base: 215000,
      bonusPct: 15,
      rsuTotal: 480000,
      equityHaircutPct: 0,
      signOnY1: 50000,
      signOnY2: 0,
      schedule: "even",
      note: "Standard Big Tech L5/E5 liquid quarterly RSU schedule (some front-loaded variants vest 38/32/20/10 at Google)."
    },
    amazonBackloaded: {
      label: "Amazon L5/L6 (5/15/40/40)",
      base: 195000,
      bonusPct: 0,
      rsuTotal: 440000,
      equityHaircutPct: 0,
      signOnY1: 95000,
      signOnY2: 75000,
      schedule: "backloaded",
      note: "Amazon 5/15/40/40 RSU split (now vesting quarterly in Feb/May/Aug/Nov) bridged by Year 1–2 monthly cash sign-ons."
    }
  };

  const SCHEDULES = {
    even: [0.25, 0.25, 0.25, 0.25],
    frontGoogle: [0.38, 0.32, 0.20, 0.10],
    backloaded: [0.05, 0.15, 0.40, 0.40]
  };

  function fmtMoney(n) {
    return "$" + Math.round(n).toLocaleString("en-US");
  }

  function initCalculator() {
    document.querySelectorAll(".offer-calc[data-offer-calc]").forEach((root, idx) => {
      root.innerHTML = `
        <div class="sandbox-panel">
          <div class="sandbox-controls">
            <button type="button" class="sandbox-btn is-active" data-preset="midtech">2027 Mid-Tech L4</button>
            <button type="button" class="sandbox-btn" data-preset="startupSeriesB">Series B Options (Haircut)</button>
            <button type="button" class="sandbox-btn" data-preset="bigtechEven">Google/Meta L5 (Even)</button>
            <button type="button" class="sandbox-btn" data-preset="amazonBackloaded">Amazon (5/15/40/40)</button>
          </div>
          <p class="oc-preset-note" style="margin:0 0 0.75rem;font-size:0.82rem;color:var(--ink-muted);"></p>
          <div class="sandbox-grid" style="margin-bottom:0.75rem;">
            <div class="sandbox-box">
              <h4>Cash &amp; Sign-On</h4>
              <label style="display:block;margin-bottom:0.35rem;">Base Salary ($):
                <input class="sandbox-input oc-base" type="number" step="5000" value="168000" style="margin-bottom:0.35rem;" />
              </label>
              <label style="display:block;margin-bottom:0.35rem;">Target Annual Bonus (%):
                <input class="sandbox-input oc-bonus" type="number" step="1" value="10" style="margin-bottom:0.35rem;" />
              </label>
              <label style="display:block;margin-bottom:0;">Sign-On Year 1 / Year 2 ($):
                <div style="display:flex;gap:0.4rem;">
                  <input class="sandbox-input oc-s1" type="number" step="5000" value="20000" style="margin-bottom:0;" />
                  <input class="sandbox-input oc-s2" type="number" step="5000" value="0" style="margin-bottom:0;" />
                </div>
              </label>
            </div>
            <div class="sandbox-box">
              <h4>4-Year Equity &amp; Illiquidity</h4>
              <label style="display:block;margin-bottom:0.35rem;">Total 4-Yr Grant Face Value ($):
                <input class="sandbox-input oc-rsu" type="number" step="10000" value="160000" style="margin-bottom:0.35rem;" />
              </label>
              <label style="display:block;margin-bottom:0.35rem;">Illiquidity / 409A Risk Haircut (%):
                <input class="sandbox-input oc-haircut" type="number" min="0" max="100" step="5" value="0" style="margin-bottom:0.35rem;" />
              </label>
              <label style="display:block;margin-bottom:0;">Vesting Schedule:
                <select class="sandbox-input oc-sched" style="margin-bottom:0;">
                  <option value="even">Even Quarterly (25% / 25% / 25% / 25%)</option>
                  <option value="frontGoogle">Front-Loaded (38% / 32% / 20% / 10%)</option>
                  <option value="backloaded">Amazon Back-Loaded (5% / 15% / 40% / 40%)</option>
                </select>
              </label>
            </div>
          </div>
          <div class="oc-summary" style="font-weight:700;margin-bottom:0.5rem;"></div>
          <div class="oc-table"></div>
        </div>
      `;

      const baseEl = root.querySelector(".oc-base");
      const bonusEl = root.querySelector(".oc-bonus");
      const s1El = root.querySelector(".oc-s1");
      const s2El = root.querySelector(".oc-s2");
      const rsuEl = root.querySelector(".oc-rsu");
      const haircutEl = root.querySelector(".oc-haircut");
      const schedEl = root.querySelector(".oc-sched");
      const noteEl = root.querySelector(".oc-preset-note");
      const summaryEl = root.querySelector(".oc-summary");
      const tableEl = root.querySelector(".oc-table");
      const presetBtns = root.querySelectorAll(".sandbox-btn[data-preset]");
      let activeNote = PRESETS.midtech.note;

      function render() {
        const base = Number(baseEl.value) || 0;
        const bonus = base * ((Number(bonusEl.value) || 0) / 100);
        const s1 = Number(s1El.value) || 0;
        const s2 = Number(s2El.value) || 0;
        const rsuFace = Number(rsuEl.value) || 0;
        const haircut = Math.min(100, Math.max(0, Number(haircutEl.value) || 0));
        const rsuEffective = rsuFace * (1 - haircut / 100);
        const weights = SCHEDULES[schedEl.value] || SCHEDULES.even;
        const signOns = [s1, s2, 0, 0];

        noteEl.textContent = activeNote;

        const rows = weights.map((w, i) => {
          const equity = rsuEffective * w;
          const signOn = signOns[i];
          const total = base + bonus + equity + signOn;
          return { year: i + 1, pct: Math.round(w * 100), equity, signOn, total };
        });

        const fourYrTotal = rows.reduce((acc, r) => acc + r.total, 0);
        const avgTc = fourYrTotal / 4;
        const minTc = Math.min(...rows.map((r) => r.total));
        const maxTc = Math.max(...rows.map((r) => r.total));
        const cliffGap = maxTc - minTc;

        summaryEl.innerHTML =
          `Risk-Adjusted 4-Yr Avg TC: <span style="color:var(--ok)">${fmtMoney(avgTc)}/yr</span> ` +
          `(${fmtMoney(fourYrTotal)} total) · Max Year-to-Year Cliff/Swing: ` +
          `<span style="color:${cliffGap > 25000 ? "var(--accent)" : "var(--ink)"}">${fmtMoney(cliffGap)}</span>`;

        tableEl.innerHTML = `
          <table style="margin:0;font-size:0.84rem;">
            <thead>
              <tr>
                <th>Year</th>
                <th>Base + Bonus</th>
                <th>Risk-Adj Equity</th>
                <th>Sign-On</th>
                <th>Annual TC</th>
              </tr>
            </thead>
            <tbody>
              ${rows
                .map(
                  (r) => `
                <tr>
                  <td><strong>Year ${r.year}</strong> (${r.pct}%)</td>
                  <td>${fmtMoney(base + bonus)}</td>
                  <td>${fmtMoney(r.equity)}</td>
                  <td>${fmtMoney(r.signOn)}</td>
                  <td><strong>${fmtMoney(r.total)}</strong></td>
                </tr>`
                )
                .join("")}
            </tbody>
          </table>
        `;
      }

      presetBtns.forEach((btn) => {
        btn.addEventListener("click", () => {
          const p = PRESETS[btn.getAttribute("data-preset")];
          if (!p) return;
          presetBtns.forEach((b) => b.classList.toggle("is-active", b === btn));
          baseEl.value = p.base;
          bonusEl.value = p.bonusPct;
          rsuEl.value = p.rsuTotal;
          haircutEl.value = p.equityHaircutPct;
          s1El.value = p.signOnY1;
          s2El.value = p.signOnY2;
          schedEl.value = p.schedule;
          activeNote = p.note;
          render();
        });
      });

      [baseEl, bonusEl, s1El, s2El, rsuEl, haircutEl, schedEl].forEach((el) => {
        el.addEventListener("input", render);
        el.addEventListener("change", render);
      });

      render();
    });
  }

  if (document.readyState === "loading") {
    document.addEventListener("DOMContentLoaded", initCalculator);
  } else {
    initCalculator();
  }
})();
