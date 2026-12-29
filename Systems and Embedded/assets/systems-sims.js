/* Shared interactive systems & AI simulators:
 *   1. renderCacheDmaSim(container)         — Write-back D-Cache vs RAM vs DMA TX/RX Clean/Invalidate
 *   2. renderSchedulerSim(container)        — RTOS / PREEMPT_RT Priority Inversion vs Inheritance
 *   3. renderOtaSim(container)              — MCUboot / RAUC Signed A/B OTA, Anti-Rollback & Power-Cut
 *   4. renderNpuFallbackSim(container)      — NPU Graph Partition & CPU Fallback Latency Simulator
 *   5. renderHybridRouterSim(container)     — Path C Deterministic Smart Routing Gate Tester
 */
(function () {
  /* 1. DMA & Write-Back D-Cache Coherency Simulator */
  function renderCacheDmaSim(container) {
    if (!container) return;
    let dcache = "0x10 (Old)";
    let dirty = false;
    let ram = "0x10 (Old)";
    let dmaWire = "--";
    let msg = "Initial state: D-Cache and physical SRAM both hold <code>0x10</code>.";

    function draw() {
      const mismatch = dcache !== ram;
      container.innerHTML = `
        <div class="mem-widget">
          <div class="mem-toolbar">
            <button type="button" class="mem-btn" data-act="cpuw">1. CPU Write 0x99 (TX)</button>
            <button type="button" class="mem-btn" data-act="clean">D-Cache Clean</button>
            <button type="button" class="mem-btn primary" data-act="dmatx">Kick DMA TX → Wire</button>
            <button type="button" class="mem-btn" data-act="dmarx">2. DMA RX ← Sensor 0x7F</button>
            <button type="button" class="mem-btn" data-act="inv">D-Cache Invalidate</button>
            <button type="button" class="mem-btn primary" data-act="cpur">CPU Read Buffer</button>
            <button type="button" class="mem-btn" data-act="rst">Reset</button>
          </div>
          <div style="display:grid;grid-template-columns:repeat(auto-fit,minmax(160px,1fr));gap:0.5rem;">
            <div class="mem-byte ${dirty ? "hi-p" : "hi-x"}"><strong>${dcache}</strong><span class="mem-byte-label">CPU L1 D-Cache ${dirty ? "(DIRTY)" : "(CLEAN)"}</span></div>
            <div class="mem-byte ${mismatch ? "hi-bad" : "hi-ok"}"><strong>${ram}</strong><span class="mem-byte-label">Physical SRAM</span></div>
            <div class="mem-byte"><strong>${dmaWire}</strong><span class="mem-byte-label">Last DMA TX / CPU Read</span></div>
          </div>
          <div class="mem-caption">${msg}</div>
        </div>
      `;

      const acts = {
        cpuw: () => {
          dcache = "0x99 (New TX)";
          dirty = true;
          msg = "<strong>CPU wrote 0x99:</strong> Write-back D-cache is now <em>DIRTY</em>, while physical SRAM still holds stale <code>" + ram + "</code>! What happens if you kick DMA TX without cleaning?";
        },
        clean: () => {
          ram = dcache;
          dirty = false;
          msg = "<strong style='color:var(--ok);'>D-Cache Cleaned (Flushed):</strong> Dirty cache line pushed out to physical SRAM (<code>" + ram + "</code>). Safe to start DMA TX!";
        },
        dmatx: () => {
          dmaWire = "TX sent " + ram;
          const bug = dirty && dcache !== ram;
          msg = bug
            ? "<strong style='color:var(--bad);'>COHERENCY BUG!</strong> DMA bypasses CPU D-cache and transmitted stale SRAM (<code>" + ram + "</code>) instead of <code>" + dcache + "</code>! Click <strong>D-Cache Clean</strong> before DMA TX."
            : "<strong style='color:var(--ok);'>Clean DMA TX!</strong> Peripheral transmitted <code>" + ram + "</code> from SRAM.";
        },
        dmarx: () => {
          ram = "0x7F (Sensor)";
          msg = "<strong>DMA RX completed:</strong> DMA wrote fresh sensor byte <code>0x7F</code> directly into SRAM. Notice D-cache still caches <code>" + dcache + "</code>!";
        },
        inv: () => {
          if (dirty) {
            dcache = ram;
            dirty = false;
            msg = "<strong style='color:var(--warm);'>Invalidated dirty line:</strong> Discarded cached edits and reloaded <code>" + ram + "</code> from SRAM (why DMA RX buffers must align to cache lines!).";
          } else {
            dcache = ram;
            msg = "<strong style='color:var(--ok);'>D-Cache Invalidated:</strong> Discarded stale cache line; next CPU read fetches fresh <code>" + ram + "</code> from SRAM.";
          }
        },
        cpur: () => {
          dmaWire = "CPU read " + dcache;
          const bug = dcache !== ram;
          msg = bug
            ? "<strong style='color:var(--bad);'>STALE READ BUG!</strong> CPU got cached <code>" + dcache + "</code> instead of SRAM's fresh <code>" + ram + "</code>! Click <strong>D-Cache Invalidate</strong> after DMA RX."
            : "<strong style='color:var(--ok);'>Coherent Read!</strong> CPU read fresh <code>" + dcache + "</code>.";
        },
        rst: () => {
          dcache = "0x10 (Old)";
          dirty = false;
          ram = "0x10 (Old)";
          dmaWire = "--";
          msg = "Reset: D-Cache and physical SRAM both hold <code>0x10</code>.";
        }
      };

      container.querySelectorAll("[data-act]").forEach((b) =>
        b.addEventListener("click", () => {
          acts[b.dataset.act]();
          draw();
        })
      );
    }
    draw();
  }

  /* 2. Priority Inversion vs Priority Inheritance Simulator */
  function renderSchedulerSim(container) {
    if (!container) return;
    let inherit = false;

    function draw() {
      // 8 time slots: t0..t7 (High deadline at t6)
      const slots = inherit
        ? [
            { t: "t0", run: "LOW",  cls: "hi-x",  note: "Locks Mutex" },
            { t: "t1", run: "HIGH", cls: "hi-p",  note: "Wakes, wants Mutex" },
            { t: "t2", run: "LOW*", cls: "hi-ok", note: "Boosted to HIGH!" },
            { t: "t3", run: "LOW*", cls: "hi-ok", note: "Unlocks (MED waits)" },
            { t: "t4", run: "HIGH", cls: "hi-ok", note: "Acquires & finishes!" },
            { t: "t5", run: "MED",  cls: "",      note: "Runs after HIGH" },
            { t: "t6", run: "MED",  cls: "",      note: "Deadline MET ✓" }
          ]
        : [
            { t: "t0", run: "LOW",  cls: "hi-x",   note: "Locks Mutex" },
            { t: "t1", run: "HIGH", cls: "hi-p",   note: "Blocks on Mutex" },
            { t: "t2", run: "MED",  cls: "hi-bad", note: "Preempts LOW!" },
            { t: "t3", run: "MED",  cls: "hi-bad", note: "Starves HIGH..." },
            { t: "t4", run: "MED",  cls: "hi-bad", note: "Still running..." },
            { t: "t5", run: "LOW",  cls: "hi-x",   note: "Finally unlocks" },
            { t: "t6", run: "HIGH", cls: "hi-bad", note: "DEADLINE MISSED ✗" }
          ];

      const grid = slots
        .map(
          (s) =>
            `<div class="mem-byte ${s.cls}"><strong>${s.run}</strong><span class="mem-byte-label">${s.t}: ${s.note}</span></div>`
        )
        .join("");

      container.innerHTML = `
        <div class="mem-widget">
          <div class="mem-toolbar">
            <button type="button" class="mem-btn ${!inherit ? "primary" : ""}" data-inh="0">Naive Lock (Priority Inversion Bug)</button>
            <button type="button" class="mem-btn ${inherit ? "primary" : ""}" data-inh="1">Priority Inheritance ON (Zephyr k_mutex / PREEMPT_RT)</button>
          </div>
          <div style="display:grid;grid-template-columns:repeat(auto-fit,minmax(100px,1fr));gap:0.35rem;">${grid}</div>
          <div class="mem-caption">
            ${
              inherit
                ? "<strong style='color:var(--ok);'>Deadline Met (Bounded WCET):</strong> When <code>HIGH</code> blocks at <code>t1</code>, <code>LOW</code> temporarily inherits <code>HIGH</code>'s priority so unrelated <code>MED</code> cannot preempt it. <code>HIGH</code> finishes at <code>t4</code> well before the <code>t6</code> deadline."
                : "<strong style='color:var(--bad);'>Unbounded Priority Inversion (Mars Pathfinder Bug):</strong> <code>MED</code> doesn't even use the mutex, yet at <code>t2..t4</code> it preempts <code>LOW</code> — indirectly blocking <code>HIGH</code> past its <code>t6</code> deadline!"
            }
          </div>
        </div>
      `;

      container.querySelectorAll("[data-inh]").forEach((b) =>
        b.addEventListener("click", () => {
          inherit = b.dataset.inh === "1";
          draw();
        })
      );
    }
    draw();
  }

  /* 3. Signed A/B OTA, Anti-Rollback & Crash Rollback State Simulator */
  function renderOtaSim(container) {
    if (!container) return;
    let state = {
      otpVer: 3,
      slotA: "v3 (Confirmed)",
      slotB: "Empty",
      active: "A",
      mode: "CONFIRMED",
      log: "Device running Slot A (v3, confirmed). Hardware OTP anti-rollback counter = 3."
    };

    function draw() {
      container.innerHTML = `
        <div class="mem-widget">
          <div class="mem-toolbar">
            <button type="button" class="mem-btn" data-ota="good">Stage Signed v4 → Slot B</button>
            <button type="button" class="mem-btn" data-ota="tamper">Stage Bad-Sig v4</button>
            <button type="button" class="mem-btn" data-ota="downgrade">Stage Signed Old v2</button>
            <button type="button" class="mem-btn primary" data-ota="reboot">Reboot Bootloader</button>
            <button type="button" class="mem-btn" data-ota="confirm">Self-Test OK (Confirm)</button>
            <button type="button" class="mem-btn" data-ota="crash">Simulate WDT Crash!</button>
            <button type="button" class="mem-btn" data-ota="rst">Reset</button>
          </div>
          <div style="display:grid;grid-template-columns:repeat(auto-fit,minmax(145px,1fr));gap:0.45rem;">
            <div class="mem-byte ${state.active === "A" ? "hi-ok" : ""}"><strong>${state.slotA}</strong><span class="mem-byte-label">Slot A ${state.active === "A" ? "(RUNNING)" : "(STANDBY)"}</span></div>
            <div class="mem-byte ${state.active === "B" ? (state.mode === "TEST" ? "hi-p" : "hi-ok") : ""}"><strong>${state.slotB}</strong><span class="mem-byte-label">Slot B ${state.active === "B" ? "(" + state.mode + ")" : "(STANDBY)"}</span></div>
            <div class="mem-byte hi-x"><strong>OTP = v${state.otpVer}</strong><span class="mem-byte-label">Anti-Rollback Fuse</span></div>
          </div>
          <div class="mem-caption">${state.log}</div>
        </div>
      `;

      const acts = {
        good: () => {
          state.slotB = "v4 (Signed, Pending)";
          state.log = "Downloaded validly signed <strong>v4</strong> into inactive Slot B while Slot A kept running cleanly. Click <strong>Reboot Bootloader</strong>.";
        },
        tamper: () => {
          state.slotB = "v4 (BAD SIG)";
          state.log = "Downloaded corrupted/tampered v4 into Slot B. Click <strong>Reboot Bootloader</strong> to test signature gate.";
        },
        downgrade: () => {
          state.slotB = "v2 (Valid Old Sig)";
          state.log = "Attacker staged an older validly signed <strong>v2</strong> image (with known CVE) into Slot B. Click <strong>Reboot Bootloader</strong>.";
        },
        reboot: () => {
          if (state.mode === "TEST") {
            state.active = "A";
            state.mode = "CONFIRMED";
            state.slotB = "v4 (Reverted: Failed Boot)";
            state.log = "<strong style='color:var(--ok);'>AUTOMATIC ROLLBACK!</strong> Slot B rebooted while still unconfirmed in TEST mode — bootloader reverted safely to Slot A (v3). Zero bricked devices!";
          } else if (state.slotB.includes("BAD SIG")) {
            state.slotB = "Rejected (Bad ECDSA)";
            state.log = "<strong style='color:var(--bad);'>Signature Check Failed:</strong> Bootloader rejected tampered Slot B before executing a single instruction; booted Slot A (v3).";
          } else if (state.slotB.includes("v2")) {
            state.slotB = "Rejected (v2 < OTP v3)";
            state.log = "<strong style='color:var(--bad);'>Anti-Rollback Blocked Downgrade:</strong> v2 carries a valid signature, but <code>2 &lt; OTP counter (3)</code>! Booted Slot A (v3).";
          } else if (state.slotB.includes("Pending")) {
            state.active = "B";
            state.mode = "TEST";
            state.slotB = "v4 (TEST — Unconfirmed)";
            state.log = "<strong style='color:var(--warm);'>Booted Slot B in TEST mode:</strong> New v4 is running one trial boot. Try <strong>Self-Test OK (Confirm)</strong> OR <strong>Simulate WDT Crash!</strong>";
          } else {
            state.log = "Normal verified boot into active confirmed Slot " + state.active + ".";
          }
        },
        confirm: () => {
          if (state.mode === "TEST" && state.active === "B") {
            state.mode = "CONFIRMED";
            state.slotB = "v4 (Confirmed)";
            state.otpVer = 4;
            state.log = "<strong style='color:var(--ok);'>Update Committed!</strong> App passed self-test, marked Slot B confirmed, and advanced hardware OTP anti-rollback counter to <strong>v4</strong>.";
          } else {
            state.log = "No pending TEST boot to confirm right now — stage v4 and reboot first.";
          }
        },
        crash: () => {
          if (state.mode === "TEST") {
            state.active = "A";
            state.mode = "CONFIRMED";
            state.slotB = "v4 (Rolled Back)";
            state.log = "<strong style='color:var(--ok);'>Watchdog Reset → Automatic Rollback!</strong> v4 crashed before calling confirm; bootloader immediately fell back to known-good Slot A (v3).";
          } else {
            state.log = "Watchdog reset active confirmed slot; rebooted cleanly.";
          }
        },
        rst: () => {
          state = { otpVer: 3, slotA: "v3 (Confirmed)", slotB: "Empty", active: "A", mode: "CONFIRMED", log: "Reset: Running Slot A (v3, confirmed), OTP counter = 3." };
        }
      };

      container.querySelectorAll("[data-ota]").forEach((b) =>
        b.addEventListener("click", () => {
          acts[b.dataset.ota]();
          draw();
        })
      );
    }
    draw();
  }

  /* 4. NPU Op Fallback Latency Simulator */
  function renderNpuFallbackSim(container) {
    if (!container) return;
    let fallbacks = 0;

    container.innerHTML = `
      <div class="mem-widget">
        <label style="display:block;font-size:0.85rem;margin-bottom:0.55rem;">
          Unsupported Ops Falling Back to CPU (out of 120 total ops): <strong data-npu="cnt">0 ops (100% NPU)</strong>
          <input type="range" min="0" max="6" step="1" value="0" data-npu="slider" style="width:100%;margin-top:0.3rem;" />
        </label>
        <div style="display:grid;grid-template-columns:repeat(auto-fit,minmax(130px,1fr));gap:0.45rem;">
          <div class="mem-byte hi-x"><strong data-npu="parts">1</strong><span class="mem-byte-label">NPU Partitions</span></div>
          <div class="mem-byte hi-p"><strong data-npu="copies">0 MB</strong><span class="mem-byte-label">Extra DRAM Copies</span></div>
          <div class="mem-byte" data-npu="latbox"><strong data-npu="lat">4.2 ms</strong><span class="mem-byte-label">Frame Latency</span></div>
        </div>
        <div class="mem-caption" data-npu="cap"></div>
      </div>
    `;

    const slider = container.querySelector('[data-npu="slider"]');
    const cnt = container.querySelector('[data-npu="cnt"]');
    const parts = container.querySelector('[data-npu="parts"]');
    const copies = container.querySelector('[data-npu="copies"]');
    const lat = container.querySelector('[data-npu="lat"]');
    const latbox = container.querySelector('[data-npu="latbox"]');
    const cap = container.querySelector('[data-npu="cap"]');

    function update() {
      const pct = (((120 - fallbacks) / 120) * 100).toFixed(1);
      const numParts = fallbacks + 1;
      const copyMB = fallbacks * 14; // intermediate activation flush+reload
      const totalMs = (4.2 + fallbacks * 9.6).toFixed(1);
      cnt.textContent = `${fallbacks} ops (${pct}% NPU delegated)`;
      parts.textContent = `${numParts} subgraph${numParts > 1 ? "s" : ""}`;
      copies.textContent = `${copyMB} MB/inf`;
      lat.textContent = `${totalMs} ms`;
      latbox.className = "mem-byte " + (fallbacks === 0 ? "hi-ok" : fallbacks <= 2 ? "hi-p" : "hi-bad");
      cap.innerHTML =
        fallbacks === 0
          ? "<strong style='color:var(--ok);'>Single fused NPU subgraph (4.2 ms):</strong> Activations stay inside fast on-chip Hexagon VTCM/SRAM from input to output."
          : `<strong style='color:var(--bad);'>${ (totalMs / 4.2).toFixed(1) }× slower (${totalMs} ms) despite ${pct}% NPU coverage!</strong> Just ${fallbacks} unsupported op${fallbacks > 1 ? "s" : ""} split the graph into ${numParts} NPU partitions and forced ${fallbacks * 2} DRAM round-trip copies.`;
    }
    slider.addEventListener("input", () => {
      fallbacks = Number(slider.value);
      update();
    });
    update();
  }

  /* 5. Hybrid Local <-> Cloud Smart Routing Gate Simulator */
  function renderHybridRouterSim(container) {
    if (!container) return;
    const s = { online: true, pii: false, thermalSevere: false, lowMem: false, complex: false, cloudDown: false };

    function decide() {
      if (!s.online) {
        return s.lowMem
          ? { target: "DEGRADE GRACEFULLY", cls: "hi-bad", why: "Offline + severe memory pressure: unload optional caches and run compact quantized fallback or return offline notice." }
          : { target: "LOCAL SLM (Offline)", cls: "hi-ok", why: "Device is offline — routing straight to on-device LiteRT-LM / llama.cpp." };
      }
      if (s.pii) {
        return { target: "LOCAL SLM (Privacy Gate)", cls: "hi-ok", why: "Unscrubbed sensitive PII detected — data never leaves the device." };
      }
      if (s.thermalSevere || s.lowMem) {
        return s.cloudDown
          ? { target: "DEGRADE / COOLDOWN", cls: "hi-bad", why: "Device hot/low-RAM AND cloud timed out — shed heavy generation safely to prevent Android LMK kill." }
          : { target: "CLOUD API (Health Offload)", cls: "hi-p", why: "ADPF thermal throttling or onTrimMemory() pressure active — offloading protects phone UX & prevents LMK kill." };
      }
      if (!s.complex) {
        return { target: "LOCAL SLM (Fast & Free)", cls: "hi-ok", why: "Low-complexity intent / tool call — handled locally in <250 ms at $0 cloud token cost." };
      }
      return s.cloudDown
        ? { target: "LOCAL FALLBACK (Cloud Timeout)", cls: "hi-p", why: "Complex query routed to Cloud first, but Cloud timed out (HTTP 504) → fell back automatically to local SLM!" }
        : { target: "CLOUD FRONTIER MODEL", cls: "hi-x", why: "High-complexity reasoning + online + healthy thermals + zero raw PII → route to Cloud." };
    }

    function draw() {
      const d = decide();
      const toggles = [
        ["online", "Online"],
        ["pii", "Raw PII"],
        ["complex", "High Complexity"],
        ["thermalSevere", "ADPF Thermal Severe"],
        ["lowMem", "onTrimMemory High"],
        ["cloudDown", "Simulate Cloud 504"]
      ];
      const btns = toggles
        .map(
          ([k, label]) =>
            `<button type="button" class="filter-pill ${s[k] ? "active" : ""}" data-rk="${k}">${label}: ${s[k] ? "ON" : "OFF"}</button>`
        )
        .join("");

      container.innerHTML = `
        <div class="mem-widget">
          <div class="hub-controls" style="margin-top:0;margin-bottom:0.8rem;">${btns}</div>
          <div class="mem-byte ${d.cls}" style="padding:0.6rem;"><strong>Decision: ${d.target}</strong></div>
          <div class="mem-caption">${d.why}</div>
        </div>
      `;

      container.querySelectorAll("[data-rk]").forEach((b) =>
        b.addEventListener("click", () => {
          const k = b.dataset.rk;
          s[k] = !s[k];
          draw();
        })
      );
    }
    draw();
  }

  window.renderCacheDmaSim = renderCacheDmaSim;
  window.renderSchedulerSim = renderSchedulerSim;
  window.renderOtaSim = renderOtaSim;
  window.renderNpuFallbackSim = renderNpuFallbackSim;
  window.renderHybridRouterSim = renderHybridRouterSim;
})();
