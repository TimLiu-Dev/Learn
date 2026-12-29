/* Reusable interactive RAM / byte-address / pointer stepper.
 * Usage:
 *   renderMemoryStepper(container, { codeLines, steps, legend? });
 *
 * Each step:
 *   {
 *     activeLine: number,     // 0-based index into codeLines
 *     caption: string,        // HTML explanation of what just changed
 *     bytes: {                // address string -> { val, cls, label }
 *       "0x1000": { val: "0x39", cls: "hi-x", label: "x[0]" }, ...
 *     },
 *     rows: ["0x1000", "0x1004", "0x1008", "0x100C"]
 *   }
 */
(function () {
  function renderMemoryStepper(container, config) {
    if (!container || !config || !Array.isArray(config.steps)) return;
    let idx = 0;

    const defaultLegend = [
      { style: "background:var(--accent-soft);border:1px solid var(--accent);", html: "<code>int32_t x</code> (4 bytes)" },
      { style: "background:var(--warm-soft);border:1px solid var(--warm);", html: "<code>int32_t *p</code> (stores address)" },
      { style: "background:#fff;border:2px solid var(--ok);", html: "Byte pointed to by <code>p</code>" }
    ];
    const legendItems = Array.isArray(config.legend) ? config.legend : defaultLegend;

    function hexAdd(baseHex, offset) {
      const val = parseInt(baseHex, 16) + offset;
      return "0x" + val.toString(16).toUpperCase().padStart(4, "0");
    }

    function draw() {
      const step = config.steps[idx];
      const rows = step.rows || ["0x1000", "0x1004", "0x1008"];

      const codeHtml = config.codeLines
        .map((line, li) => {
          const cls = li === step.activeLine ? "mem-line active" : "mem-line";
          return `<div class="${cls}">${line}</div>`;
        })
        .join("");

      const gridHtml = rows
        .map((rowBase) => {
          const cells = [0, 1, 2, 3]
            .map((off) => {
              const addr = hexAdd(rowBase, off);
              const cell = (step.bytes && step.bytes[addr]) || { val: "--", cls: "", label: "" };
              return `<div class="mem-byte ${cell.cls || ""}" title="${addr}">${cell.val}<span class="mem-byte-label">${cell.label || addr.slice(-2)}</span></div>`;
            })
            .join("");
          return `<div class="mem-row"><div class="mem-addr">${rowBase}</div>${cells}</div>`;
        })
        .join("");

      const legendHtml = legendItems
        .map((it) => `<span><span class="mem-swatch" style="${it.style}"></span>${it.html}</span>`)
        .join("");

      container.innerHTML = `
        <div class="mem-widget">
          <div class="mem-toolbar">
            <button type="button" class="mem-btn" data-act="prev" ${idx === 0 ? "disabled" : ""}>← Back</button>
            <button type="button" class="mem-btn primary" data-act="next" ${idx === config.steps.length - 1 ? "disabled" : ""}>Step →</button>
            <button type="button" class="mem-btn" data-act="reset">Reset</button>
            <span style="margin-left:auto;font-size:0.78rem;color:var(--ink-muted);">Step ${idx + 1} / ${config.steps.length}</span>
          </div>
          <div class="mem-layout">
            <div class="mem-code">${codeHtml}</div>
            <div class="mem-grid">${gridHtml}</div>
          </div>
          <div class="mem-caption">${step.caption}</div>
          <div class="mem-legend">${legendHtml}</div>
        </div>
      `;

      container.querySelector('[data-act="prev"]').addEventListener("click", () => {
        if (idx > 0) {
          idx--;
          draw();
        }
      });
      container.querySelector('[data-act="next"]').addEventListener("click", () => {
        if (idx < config.steps.length - 1) {
          idx++;
          draw();
        }
      });
      container.querySelector('[data-act="reset"]').addEventListener("click", () => {
        idx = 0;
        draw();
      });
    }

    draw();
  }

  window.renderMemoryStepper = renderMemoryStepper;
})();
