/* Interactive On-Device LLM Memory & Bandwidth Ceiling Calculator.
 * Renders controls once and updates output nodes in-place so range sliders drag smoothly.
 */
(function () {
  function renderKvCacheCalc(container) {
    if (!container) return;

    const presets = {
      tiny1b:  { name: "1B SLM (Llama 3.2 1B / Qwen3)", paramsB: 1.0, layers: 16, kvHeads: 8, headDim: 64,  wBits: 4.85, kvBits: 16, ctx: 2048, bwGBs: 50 },
      gemma2b: { name: "2.5B Edge (Gemma 4 E2B / Phi-4-mini)", paramsB: 2.5, layers: 26, kvHeads: 4, headDim: 128, wBits: 4.85, kvBits: 16, ctx: 4096, bwGBs: 68 },
      qwen4b:  { name: "4B Flagship (Gemma 4 E4B / 8 Elite Gen 5)", paramsB: 4.0, layers: 36, kvHeads: 8, headDim: 128, wBits: 4.85, kvBits: 8,  ctx: 4096, bwGBs: 84 },
      llm8b:   { name: "8B Stretch (12–16 GB Phone / Jetson)", paramsB: 8.0, layers: 32, kvHeads: 8, headDim: 128, wBits: 4.85, kvBits: 16, ctx: 4096, bwGBs: 50 }
    };

    let state = Object.assign({}, presets.gemma2b);

    function inferArchForParams(p) {
      if (p <= 1.4) return { layers: 16, kvHeads: 8, headDim: 64 };
      if (p <= 3.2) return { layers: 26, kvHeads: 4, headDim: 128 };
      if (p <= 5.5) return { layers: 36, kvHeads: 8, headDim: 128 };
      return { layers: 32, kvHeads: 8, headDim: 128 };
    }

    function calc() {
      const weightsMB = (state.paramsB * 1e9 * (state.wBits / 8)) / (1024 * 1024);
      const kvBytes = 2 * state.layers * state.kvHeads * state.headDim * state.ctx * (state.kvBits / 8);
      const kvMB = kvBytes / (1024 * 1024);
      const overheadMB = Math.round(220 + state.paramsB * 45);
      const totalMB = weightsMB + kvMB + overheadMB;
      const totalGB = totalMB / 1024;
      // Convert MiB to decimal GB (1024^2 / 1e9) to match DRAM GB/s cleanly
      const bytesPerTok = (weightsMB + kvMB * 0.5) * 1024 * 1024;
      const gbPerTok = bytesPerTok / 1e9;
      const maxTokSec = gbPerTok > 0 ? state.bwGBs / gbPerTok : 0;
      return { weightsMB, kvMB, overheadMB, totalMB, totalGB, maxTokSec };
    }

    container.innerHTML = `
      <div class="mem-widget">
        <div class="mem-toolbar">
          <button type="button" class="mem-btn" data-pre="tiny1b">1B SLM</button>
          <button type="button" class="mem-btn primary" data-pre="gemma2b">2.5B Edge</button>
          <button type="button" class="mem-btn" data-pre="qwen4b">4B Flagship</button>
          <button type="button" class="mem-btn" data-pre="llm8b">8B Stretch</button>
        </div>
        <div class="compare-grid" style="margin:0.4rem 0 0.8rem;">
          <div style="font-size:0.83rem;display:flex;flex-direction:column;gap:0.55rem;">
            <label>Params (B): <strong data-out="paramsB"></strong>
              <input type="range" min="0.3" max="8.0" step="0.1" value="${state.paramsB}" data-k="paramsB" style="width:100%;" />
            </label>
            <label>Weight Quant:
              <select data-k="wBits" style="margin-left:0.4rem;font-family:var(--font-mono);">
                <option value="16">FP16 (16.0 bpw)</option>
                <option value="8">INT8 (8.0 bpw)</option>
                <option value="4.85">Q4_K_M (~4.85 bpw)</option>
                <option value="4">Pure INT4 (4.0 bpw)</option>
              </select>
            </label>
            <label>Context Window: <strong data-out="ctx"></strong>
              <input type="range" min="512" max="16384" step="512" value="${state.ctx}" data-k="ctx" style="width:100%;" />
            </label>
          </div>
          <div style="font-size:0.83rem;display:flex;flex-direction:column;gap:0.55rem;">
            <label>KV Cache Precision:
              <select data-k="kvBits" style="margin-left:0.4rem;font-family:var(--font-mono);">
                <option value="16">FP16 (2 B/elem)</option>
                <option value="8">INT8 (1 B/elem)</option>
                <option value="4">INT4 (0.5 B/elem)</option>
              </select>
            </label>
            <label>DRAM Bandwidth: <strong data-out="bwGBs"></strong>
              <input type="range" min="15" max="150" step="5" value="${state.bwGBs}" data-k="bwGBs" style="width:100%;" />
            </label>
            <div style="color:var(--ink-muted);">Arch estimate: <strong data-out="arch"></strong></div>
          </div>
        </div>
        <div style="display:grid;grid-template-columns:repeat(auto-fit,minmax(130px,1fr));gap:0.5rem;">
          <div class="mem-byte hi-x"><strong data-out="weightsMB"></strong><span class="mem-byte-label">Weights</span></div>
          <div class="mem-byte hi-p"><strong data-out="kvMB"></strong><span class="mem-byte-label">KV Cache</span></div>
          <div class="mem-byte"><strong data-out="totalGB"></strong><span class="mem-byte-label">Total Est. RAM*</span></div>
          <div class="mem-byte hi-ok"><strong data-out="maxTokSec"></strong><span class="mem-byte-label">BW Ceiling</span></div>
        </div>
        <div class="mem-caption">
          <strong data-out="verdict"></strong><br/>
          <span data-out="footnote" style="font-size:0.78rem;color:var(--ink-muted);"></span>
        </div>
      </div>
    `;

    const out = {};
    container.querySelectorAll("[data-out]").forEach((el) => {
      out[el.dataset.out] = el;
    });
    const controls = {};
    container.querySelectorAll("[data-k]").forEach((el) => {
      controls[el.dataset.k] = el;
    });
    const preBtns = Array.from(container.querySelectorAll("[data-pre]"));

    function syncControls() {
      controls.paramsB.value = String(state.paramsB);
      controls.wBits.value = String(state.wBits);
      controls.ctx.value = String(state.ctx);
      controls.kvBits.value = String(state.kvBits);
      controls.bwGBs.value = String(state.bwGBs);
    }

    function updateOutputs() {
      const r = calc();
      let verdict = "Fits comfortably on 8 GB+ phones (leaves headroom for Android OS & UI).";
      let vColor = "var(--ok)";
      if (r.totalGB > 6.0) {
        verdict = "High LMK kill risk on 8 GB phones — requires 12–16 GB RAM, smaller model, or INT8/INT4 KV cache.";
        vColor = "var(--bad)";
      } else if (r.totalGB > 3.5) {
        verdict = "Borderline on 8 GB phones — monitor onTrimMemory() / MemoryBudgetManager & trim context.";
        vColor = "var(--warm)";
      }

      out.paramsB.textContent = `${state.paramsB.toFixed(1)}B`;
      out.ctx.textContent = `${state.ctx} tokens`;
      out.bwGBs.textContent = `${state.bwGBs} GB/s`;
      out.arch.textContent = `${state.layers}L / ${state.kvHeads} KV heads (dim ${state.headDim})`;
      out.weightsMB.textContent = `${Math.round(r.weightsMB)} MB`;
      out.kvMB.textContent = `${Math.round(r.kvMB)} MB`;
      out.totalGB.textContent = `${r.totalGB.toFixed(2)} GB`;
      out.maxTokSec.textContent = `~${r.maxTokSec.toFixed(1)} tok/s`;
      out.verdict.textContent = verdict;
      out.verdict.style.color = vColor;
      out.footnote.textContent =
        `*Includes ~${r.overheadMB} MB runtime/activation workspace estimate. Sustained mobile decode is typically 40–70% of theoretical DRAM bandwidth ceiling (lower under thermal throttling).`;
    }

    preBtns.forEach((btn) => {
      btn.addEventListener("click", () => {
        preBtns.forEach((b) => b.classList.toggle("primary", b === btn));
        state = Object.assign({}, presets[btn.dataset.pre]);
        syncControls();
        updateOutputs();
      });
    });

    Object.keys(controls).forEach((k) => {
      const el = controls[k];
      const onChange = () => {
        state[k] = Number(el.value);
        if (k === "paramsB") {
          Object.assign(state, inferArchForParams(state.paramsB));
          preBtns.forEach((b) => b.classList.remove("primary"));
        }
        updateOutputs();
      };
      el.addEventListener("input", onChange);
      el.addEventListener("change", onChange);
    });

    syncControls();
    updateOutputs();
  }

  window.renderKvCacheCalc = renderKvCacheCalc;
})();
