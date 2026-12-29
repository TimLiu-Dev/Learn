/* Reusable Active-Recall & Spot-the-Bug micro-lab widget.
 * Builds generative storage strength beyond multiple-choice recognition.
 *
 * Usage:
 *   renderCodeChallenge(container, {
 *     title: string,
 *     instruction: string,
 *     lines: string[],          // code lines displayed with 1-based line numbers
 *     bugLine: number,          // 1-based index of the buggy / critical line
 *     fixPrompt: string,        // active-recall prompt once line is spotted (or direct)
 *     acceptedAnswers: string[],// normalized tokens accepted (case/space-insensitive option)
 *     caseSensitive?: boolean,
 *     hint: string,
 *     explanation: string
 *   });
 */
(function () {
  function norm(s, cs) {
    const collapsed = String(s || "").trim().replace(/\s+/g, " ");
    return cs ? collapsed : collapsed.toLowerCase();
  }

  function escapeHtml(str) {
    return String(str)
      .replace(/&/g, "&amp;")
      .replace(/</g, "&lt;")
      .replace(/>/g, "&gt;");
  }

  function renderCodeChallenge(container, cfg) {
    if (!container || !cfg || !Array.isArray(cfg.lines)) return;
    let foundLine = false;
    let solved = false;
    let showHint = false;

    container.innerHTML = `
      <div class="mem-widget">
        <div style="display:flex;justify-content:space-between;align-items:center;gap:0.5rem;flex-wrap:wrap;margin-bottom:0.45rem;">
          <strong style="font-size:0.86rem;color:var(--accent);text-transform:uppercase;letter-spacing:0.05em;">${cfg.title || "Spot-the-Bug & Active Recall"}</strong>
          <span data-cc="badge" class="badge">Step 1: Click Buggy Line</span>
        </div>
        <p style="font-size:0.88rem;margin:0 0 0.65rem;">${cfg.instruction}</p>
        <div class="mem-code" data-cc="code" style="cursor:pointer;"></div>
        <div data-cc="fixwrap" style="display:none;margin-top:0.75rem;">
          <label style="display:block;font-size:0.85rem;font-weight:600;margin-bottom:0.35rem;">${cfg.fixPrompt}</label>
          <div style="display:flex;gap:0.45rem;flex-wrap:wrap;">
            <input type="text" data-cc="input" class="hub-search" style="font-family:var(--font-mono);font-size:0.84rem;" placeholder="Type exact token / expression..." />
            <button type="button" class="mem-btn primary" data-cc="check">Verify</button>
            <button type="button" class="mem-btn" data-cc="hintbtn">Hint</button>
            <button type="button" class="mem-btn" data-cc="reveal">Show Answer</button>
          </div>
        </div>
        <div class="mem-caption" data-cc="feedback" style="margin-top:0.75rem;">Click the exact line in the snippet above that contains the bug or hazard.</div>
      </div>
    `;

    const codeEl = container.querySelector('[data-cc="code"]');
    const badgeEl = container.querySelector('[data-cc="badge"]');
    const fixWrap = container.querySelector('[data-cc="fixwrap"]');
    const inputEl = container.querySelector('[data-cc="input"]');
    const checkBtn = container.querySelector('[data-cc="check"]');
    const hintBtn = container.querySelector('[data-cc="hintbtn"]');
    const revealBtn = container.querySelector('[data-cc="reveal"]');
    const fbEl = container.querySelector('[data-cc="feedback"]');

    function drawLines(selectedLine) {
      codeEl.innerHTML = cfg.lines
        .map((ln, idx) => {
          const num = idx + 1;
          let cls = "mem-line";
          let bg = "";
          if (foundLine && num === cfg.bugLine) {
            cls += " active";
          } else if (selectedLine === num && num !== cfg.bugLine) {
            bg = "background:rgba(158,42,43,0.35);color:#fff;";
          }
          const numStr = String(num).padStart(2, " ");
          return `<div class="${cls}" data-line="${num}" style="${bg}"><span style="opacity:0.5;user-select:none;margin-right:0.75rem;">${numStr}</span>${escapeHtml(ln)}</div>`;
        })
        .join("");

      codeEl.querySelectorAll("[data-line]").forEach((row) => {
        row.addEventListener("click", () => {
          if (foundLine) return;
          const n = Number(row.dataset.line);
          if (n === cfg.bugLine) {
            foundLine = true;
            badgeEl.textContent = "Step 2: Recall Fix";
            fixWrap.style.display = "block";
            fbEl.innerHTML = `<strong style="color:var(--ok);">Line ${n} spotted!</strong> Now recall and type the fix above to lock in storage strength.`;
            drawLines(n);
            inputEl.focus();
          } else {
            drawLines(n);
            fbEl.innerHTML = `<strong style="color:var(--bad);">Line ${n} is safe.</strong> Look closely for undefined behavior, missing synchronization, or wrong hardware semantics.`;
          }
        });
      });
    }

    function checkAnswer() {
      if (solved) return;
      const cs = Boolean(cfg.caseSensitive);
      const val = norm(inputEl.value, cs);
      const noSpaceVal = val.replace(/\s+/g, "");
      const ok = (cfg.acceptedAnswers || []).some((a) => {
        const target = norm(a, cs);
        return val === target || noSpaceVal === target.replace(/\s+/g, "");
      });
      if (ok) {
        solved = true;
        badgeEl.textContent = "✓ Mastered";
        badgeEl.className = "badge done";
        inputEl.disabled = true;
        checkBtn.disabled = true;
        fbEl.innerHTML = `<strong style="color:var(--ok);">Exact match!</strong> ${cfg.explanation}`;
      } else {
        fbEl.innerHTML =
          `<strong style="color:var(--warm);">Not quite.</strong> Try again` +
          (showHint ? ` — <em>Hint:</em> ${cfg.hint}` : ` (or click <strong>Hint</strong>).`);
      }
    }

    checkBtn.addEventListener("click", checkAnswer);
    inputEl.addEventListener("keydown", (e) => {
      if (e.key === "Enter") checkAnswer();
    });
    hintBtn.addEventListener("click", () => {
      showHint = true;
      fbEl.innerHTML = `<strong>Hint:</strong> ${cfg.hint}`;
    });
    revealBtn.addEventListener("click", () => {
      solved = true;
      inputEl.value = cfg.acceptedAnswers[0] || "";
      inputEl.disabled = true;
      checkBtn.disabled = true;
      badgeEl.textContent = "Revealed";
      badgeEl.className = "badge opt";
      fbEl.innerHTML = `<strong>Answer:</strong> <code>${escapeHtml(cfg.acceptedAnswers[0] || "")}</code> — ${cfg.explanation}`;
    });

    drawLines(0);
  }

  window.renderCodeChallenge = renderCodeChallenge;
})();
