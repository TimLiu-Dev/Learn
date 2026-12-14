/* ==========================================================================
   Reusable Interactive Phase Labs (./assets/phase-labs.js)
   1. data-lab="resume-linter"    (Phase 1 · XYZ + Truth-Subset Resume Linter)
   2. data-lab="xray-builder"     (Phase 2 · 2027 ATS X-Ray & Hiring Query Lab)
   3. data-lab="outreach-linter"  (Phase 3 · 4-Sentence Cold Pitch Diagnostics)
   4. data-lab="vram-router"      (Phase 4 · Dual-128GB VRAM/KV/TTM Sizer)
   5. data-lab="scope-calibrator" (Phase 5 · L3 vs L4 vs L5 Behavioral Rubric)
   6. data-lab="capstone-slicer"  (Phase 6 · SignalApply Slice Tracker + XYZ)
   ========================================================================== */

(function () {
  function esc(s) {
    return String(s)
      .replace(/&/g, "&amp;")
      .replace(/</g, "&lt;")
      .replace(/>/g, "&gt;")
      .replace(/"/g, "&quot;");
  }

  /* ---------- 1. Phase 1: Dual-Track XYZ & Truth-Subset Linter ---------- */
  function mountResumeLinter(root) {
    const SAMPLES = {
      androidStrong: {
        track: "android",
        bullet:
          "Reduced BLE workout-sync dropoffs by 31% across 40K+ monthly sessions by refactoring Kotlin Coroutines retry state machines and Room offline queues.",
        skills: "Kotlin, Jetpack Compose, Coroutines, Room, Hilt, BLE, Java, Spring Boot, PostgreSQL"
      },
      backendStrong: {
        track: "backend",
        bullet:
          "Engineered idempotent Spring Boot 4 ingestion endpoints with PostgreSQL and Testcontainers, cutting duplicate job-feed writes by 99% across 1.2K daily postings.",
        skills: "Kotlin, Java, Spring Boot, Spring Boot 4, PostgreSQL, Testcontainers, Docker, Room"
      },
      hallucinated: {
        track: "backend",
        bullet:
          "Worked on backend microservices using Rust, Kubernetes, and Cassandra to help the team scale cloud infrastructure.",
        skills: "Kotlin, Jetpack Compose, Coroutines, Room, Hilt, Java, Spring Boot, PostgreSQL, Docker"
      }
    };

    root.innerHTML = `
      <div class="sandbox-panel">
        <div class="sandbox-controls">
          <button type="button" class="sandbox-btn is-active" data-sample="androidStrong">Android XYZ (Valid)</button>
          <button type="button" class="sandbox-btn" data-sample="backendStrong">Spring Boot XYZ (Valid)</button>
          <button type="button" class="sandbox-btn" data-sample="hallucinated">Weak + Hallucinated (Fails)</button>
        </div>
        <label style="display:block;font-weight:600;margin-bottom:0.25rem;">Target Resume Variant:</label>
        <select class="sandbox-input rl-track">
          <option value="android">Android SWE Variant (Kotlin / Compose / Room / BLE)</option>
          <option value="backend">Backend / JVM SWE Variant (Java / Kotlin / Spring Boot / Postgres)</option>
        </select>
        <label style="display:block;font-weight:600;margin-bottom:0.25rem;">Canonical Verified Skills (<code>profile.yaml</code> subset guard):</label>
        <input type="text" class="sandbox-input rl-skills" />
        <label style="display:block;font-weight:600;margin-bottom:0.25rem;">Resume Bullet Under Audit:</label>
        <textarea class="sandbox-textarea rl-bullet"></textarea>
        <div class="rl-output"></div>
      </div>
    `;

    const trackEl = root.querySelector(".rl-track");
    const skillsEl = root.querySelector(".rl-skills");
    const bulletEl = root.querySelector(".rl-bullet");
    const outEl = root.querySelector(".rl-output");
    const btns = root.querySelectorAll(".sandbox-btn[data-sample]");

    const KNOWN_TECH = [
      "Kotlin", "Jetpack Compose", "Compose", "Coroutines", "StateFlow", "Flow", "Room", "Hilt",
      "Navigation 3", "BLE", "WorkManager", "Java", "Spring Boot", "PostgreSQL", "Postgres",
      "Testcontainers", "Docker", "Kafka", "Redis", "Rust", "Kubernetes", "Cassandra", "Go", "GraphQL"
    ];

    function applySample(key) {
      const s = SAMPLES[key];
      trackEl.value = s.track;
      bulletEl.value = s.bullet;
      skillsEl.value = s.skills;
      evaluate();
    }

    function evaluate() {
      const text = bulletEl.value.trim();
      const words = text ? text.split(/\s+/).length : 0;
      const verified = skillsEl.value
        .split(",")
        .map((s) => s.trim().toLowerCase())
        .filter(Boolean);

      const hasMetric = /\b\d+(\.\d+)?\s*(%|ms|s|x|k\+?|m\+?|hrs?|days?)\b/i.test(text);
      const startsStrong = /^(Reduced|Engineered|Built|Cut|Designed|Shipped|Architected|Automated|Migrated|Improved|Decreased|Optimized)\b/i.test(text);
      const startsWeak = /^(Worked on|Helped|Assisted|Responsible for|Participated)\b/i.test(text);

      const androidTerms = ["kotlin", "compose", "coroutines", "room", "hilt", "ble", "workmanager", "navigation 3"];
      const backendTerms = ["spring boot", "java", "kotlin", "postgresql", "postgres", "testcontainers", "docker", "sql", "rest", "kafka", "redis"];
      const pool = trackEl.value === "android" ? androidTerms : backendTerms;
      const lower = text.toLowerCase();
      const matchedTrack = pool.filter((k) => lower.includes(k));

      const mentionedTech = KNOWN_TECH.filter((t) =>
        new RegExp(`(?<![a-z0-9])${t.replace(/[.*+?^${}()|[\]\\]/g, "\\$&")}(?![a-z0-9])`, "i").test(text)
      );
      const unverified = mentionedTech.filter(
        (t) => !verified.some((v) => v === t.toLowerCase() || v.includes(t.toLowerCase()) || t.toLowerCase().includes(v))
      );

      const checks = [
        { ok: startsStrong && !startsWeak, label: startsStrong ? "Strong ownership verb" : "Needs ownership action verb (avoid 'Worked on')" },
        { ok: hasMetric, label: hasMetric ? "Quantified Y metric present" : "Missing quantified Y metric (%, ms, K+)" },
        { ok: matchedTrack.length >= 2, label: `Track stack terms (${matchedTrack.length} matched)` },
        { ok: words >= 12 && words <= 30, label: `Length: ${words} words (target 12–30)` },
        {
          ok: unverified.length === 0,
          label: unverified.length === 0 ? "assert subset: PASS (0 hallucinations)" : `HALLUCINATION BLOCKED: ${unverified.join(", ")}`
        }
      ];

      const allOk = checks.every((c) => c.ok);
      outEl.innerHTML = `
        <div style="font-weight:700;color:${allOk ? "var(--ok)" : "var(--accent)"};margin-bottom:0.35rem;">
          ${allOk ? "PASS — Ready for 1-page single-column PDF compilation." : "NEEDS REVISION — Fix flagged checks below before compiling PDF:"}
        </div>
        <ul class="lab-pill-list">
          ${checks.map((c) => `<li class="lab-pill ${c.ok ? "ok" : "bad"}">${c.ok ? "✓" : "✗"} ${esc(c.label)}</li>`).join("")}
        </ul>
      `;
    }

    btns.forEach((b) =>
      b.addEventListener("click", () => {
        btns.forEach((x) => x.classList.toggle("is-active", x === b));
        applySample(b.getAttribute("data-sample"));
      })
    );
    [trackEl, skillsEl, bulletEl].forEach((el) => el.addEventListener("input", evaluate));
    applySample("androidStrong");
  }

  /* ---------- 2. Phase 2: 2027 ATS X-Ray & Channel Query Builder ---------- */
  function mountXrayBuilder(root) {
    root.innerHTML = `
      <div class="sandbox-panel">
        <div class="sandbox-grid" style="margin-bottom:0.65rem;">
          <div>
            <label style="display:block;font-weight:600;margin-bottom:0.25rem;">ATS / Platform Target:</label>
            <select class="sandbox-input xb-ats">
              <option value="greenhouse">Greenhouse (Modern job-boards + Legacy boards)</option>
              <option value="ashby">Ashby (High-growth Seed–Series D)</option>
              <option value="lever">Lever (Mid-Tech &amp; Scale-ups)</option>
              <option value="ripplingGem">Rippling + Gem ATS (2026–2027 Startups)</option>
              <option value="workday">Workday (Enterprise / Connected Hardware)</option>
              <option value="recruiter">LinkedIn Technical Recruiter / Sourcer X-Ray</option>
            </select>
          </div>
          <div>
            <label style="display:block;font-weight:600;margin-bottom:0.25rem;">2027 Role Track &amp; YoE Filter:</label>
            <select class="sandbox-input xb-track">
              <option value="dual">Dual-Stack (Android Kotlin OR Spring Boot) · Exclude Senior+</option>
              <option value="android">Android SWE (Kotlin / Jetpack Compose) · Exclude Senior+</option>
              <option value="spring">Backend SWE (Spring Boot / Java / Kotlin) · Exclude Senior+</option>
              <option value="seniorL5">Future North Star: Big Tech Senior (L5 / Staff)</option>
            </select>
          </div>
        </div>
        <label style="display:block;font-weight:600;margin-bottom:0.25rem;">Generated Google X-Ray String:</label>
        <pre style="margin:0 0 0.65rem;white-space:pre-wrap;"><code class="xb-query"></code></pre>
        <div style="display:flex;flex-wrap:wrap;gap:0.55rem;align-items:center;">
          <a class="btn-primary xb-link-week" target="_blank" rel="noopener" href="#">Open Google (Past 7 Days) &rarr;</a>
          <a class="btn-small xb-link-day" target="_blank" rel="noopener" href="#" style="text-decoration:none;">Past 24 Hours</a>
          <button type="button" class="btn-small xb-copy">Copy Query</button>
        </div>
      </div>
    `;

    const atsEl = root.querySelector(".xb-ats");
    const trackEl = root.querySelector(".xb-track");
    const qEl = root.querySelector(".xb-query");
    const weekLink = root.querySelector(".xb-link-week");
    const dayLink = root.querySelector(".xb-link-day");
    const copyBtn = root.querySelector(".xb-copy");

    const SITE_MAP = {
      greenhouse: "(site:job-boards.greenhouse.io OR site:boards.greenhouse.io)",
      ashby: "site:jobs.ashbyhq.com",
      lever: "site:jobs.lever.co",
      ripplingGem: "(site:ats.rippling.com OR site:jobs.gem.com)",
      workday: "site:myworkdayjobs.com",
      recruiter: "site:linkedin.com/in"
    };

    const TRACK_MAP = {
      dual: '("Android" OR "Jetpack Compose" OR "Spring Boot") ("Software Engineer" OR "Developer") -Senior -Staff -Principal -Director',
      android: '("Android Engineer" OR "Android Developer" OR "Mobile Engineer") ("Kotlin" OR "Jetpack Compose") -Senior -Staff -Principal',
      spring: '("Backend Engineer" OR "Software Engineer") ("Spring Boot" OR "Kotlin") ("PostgreSQL" OR "Java") -Senior -Staff -Principal',
      seniorL5: '("Senior Software Engineer") ("Android" OR "Kotlin" OR "Spring Boot") -Intern -Junior'
    };

    function render() {
      let q;
      if (atsEl.value === "recruiter") {
        const domainFocus =
          trackEl.value === "android"
            ? '("Mobile" OR "Android")'
            : trackEl.value === "spring"
            ? '("Backend" OR "Platform" OR "Core")'
            : '("Mobile" OR "Android" OR "Backend")';
        q = `${SITE_MAP.recruiter} ("Technical Recruiter" OR "Engineering Sourcer") ${domainFocus} ("Google" OR "Meta" OR "Stripe" OR "Toast" OR "Garmin")`;
      } else {
        q = `${SITE_MAP[atsEl.value]} ${TRACK_MAP[trackEl.value]}`;
      }
      qEl.textContent = q;
      const enc = encodeURIComponent(q);
      weekLink.href = `https://www.google.com/search?q=${enc}&tbs=qdr:w`;
      dayLink.href = `https://www.google.com/search?q=${enc}&tbs=qdr:d`;
    }

    copyBtn.addEventListener("click", () => {
      if (navigator.clipboard) navigator.clipboard.writeText(qEl.textContent);
      copyBtn.textContent = "Copied!";
      setTimeout(() => (copyBtn.textContent = "Copy Query"), 1400);
    });

    atsEl.addEventListener("change", render);
    trackEl.addEventListener("change", render);
    render();
  }

  /* ---------- 3. Phase 3: 4-Sentence Cold Outreach Pitch Linter ---------- */
  function mountOutreachLinter(root) {
    const TEMPLATES = {
      sourcer:
        "Hi Maya — I'm an Android Software Engineer at Johnson Health Tech (going on 2 YoE, Kotlin/Compose/BLE) also shipping Spring Boot 4 services. I just applied to Software Engineer, Mobile (Req #4812) and saw you lead Mobile sourcing. At JHT I cut BLE sync dropoffs by 31% across 40K+ sessions, and my offline-first Compose + Spring Boot repo is here: github.com/handle/signalapply. Open to a quick 10-minute alignment chat?",
      em:
        "Hi David — I'm an Android & Kotlin/Spring Boot engineer at Johnson Health Tech working on offline-first BLE hardware telemetry. I noticed your team is scaling connected-device sync on Req #4812. I recently cut workout-sync failures by 31% in production and built a Testcontainers-verified Spring Boot 4 + Compose pipeline (github.com/handle/signalapply). Would love to hear if that reliability background fits your 2027 roadmap.",
      peer:
        "Hi Chris — fellow UW alum here, currently shipping production Kotlin/Compose at Johnson Health Tech (1+ YoE) and building Spring Boot 4 services. I saw you transitioned onto the Mobile Platform team at Stripe last year. How has the balance between native Kotlin architecture and backend BFF ownership felt on your squad? No pressure at all, would just value a quick 10-minute perspective."
    };

    root.innerHTML = `
      <div class="sandbox-panel">
        <div class="sandbox-controls">
          <button type="button" class="sandbox-btn is-active" data-tpl="sourcer">Internal Sourcer Hook</button>
          <button type="button" class="sandbox-btn" data-tpl="em">Engineering Manager Hook</button>
          <button type="button" class="sandbox-btn" data-tpl="peer">2nd-Degree Peer (Warm Referral)</button>
        </div>
        <textarea class="sandbox-textarea ol-text" style="min-height:6rem;"></textarea>
        <div class="ol-diag"></div>
      </div>
    `;

    const textEl = root.querySelector(".ol-text");
    const diagEl = root.querySelector(".ol-diag");
    const btns = root.querySelectorAll(".sandbox-btn[data-tpl]");
    let mode = "sourcer";

    function render() {
      const txt = textEl.value.trim();
      const chars = txt.length;
      const sentences = txt ? txt.split(/[.!?]+/).filter((s) => s.trim().length > 0).length : 0;
      const hasMetricOrProof = /\b\d+%|\bgithub\.com|\bReq\s*#?\w+|\bSpring Boot|\bKotlin/i.test(txt);
      const asksReferralDirectly = /\brefer me\b|\bcan you submit a referral\b/i.test(txt);
      const leaksLowSalary = /\bminimum salary\b|\bcurrently make \$/i.test(txt);

      const checks = [
        { ok: chars > 80 && chars <= 480, label: `${chars}/480 chars (fits mobile preview)` },
        { ok: sentences >= 2 && sentences <= 5, label: `${sentences} sentences (target 3–4)` },
        { ok: hasMetricOrProof, label: "Includes concrete stack / metric / Req ID" },
        {
          ok: !(mode === "peer" && asksReferralDirectly),
          label: mode === "peer" && asksReferralDirectly ? "Avoid demanding referral in Msg #1" : "Appropriate CTA for recipient"
        },
        { ok: !leaksLowSalary, label: leaksLowSalary ? "Never anchor current salary in cold outreach" : "No downward comp self-anchor" }
      ];

      diagEl.innerHTML = `
        <ul class="lab-pill-list">
          ${checks.map((c) => `<li class="lab-pill ${c.ok ? "ok" : "bad"}">${c.ok ? "✓" : "✗"} ${esc(c.label)}</li>`).join("")}
        </ul>
      `;
    }

    btns.forEach((b) =>
      b.addEventListener("click", () => {
        mode = b.getAttribute("data-tpl");
        btns.forEach((x) => x.classList.toggle("is-active", x === b));
        textEl.value = TEMPLATES[mode];
        render();
      })
    );
    textEl.addEventListener("input", render);
    textEl.value = TEMPLATES.sourcer;
    render();
  }

  /* ---------- 4. Phase 4: Dual-128GB VRAM, KV-Cache & Linux TTM Sizer ---------- */
  function mountVramRouter(root) {
    const HW = {
      m5max: { label: "Apple M5 Max (128GB · 614 GB/s · macOS MLX)", usableGb: 108, bw: 614, stack: "mlx" },
      strixDefault: { label: "Ryzen AI Max+ 395 (Linux Default ~64GB GTT Cap)", usableGb: 62, bw: 256, stack: "rocm_default" },
      strixTtm: { label: "Ryzen AI Max+ 395 (TTM Unlocked ~120GB GTT · ROCm)", usableGb: 116, bw: 256, stack: "rocm_ttm" }
    };

    const MODELS = {
      qwenCoder80: { label: "Qwen3-Coder-Next (80B-A3B MoE · 4-bit)", weightGb: 46, activeGb: 3.5, kvPer8kFp16: 1.4, mlxId: "mlx-community/Qwen3-Coder-Next-4bit", gguf: "qwen3-coder-next-80b-a3b-q4_k_m.gguf" },
      qwen122: { label: "Qwen3.5-122B-A10B Instruct (MoE · 4-bit)", weightGb: 72, activeGb: 6.5, kvPer8kFp16: 2.0, mlxId: "mlx-community/Qwen3.5-122B-A10B-4bit", gguf: "qwen3.5-122b-a10b-q4_k_m.gguf" },
      qwen35q8: { label: "Qwen3.6-35B-A3B (MoE · 8-bit High Precision)", weightGb: 37, activeGb: 3.8, kvPer8kFp16: 1.1, mlxId: "mlx-community/Qwen3.6-35B-A3B-8bit", gguf: "qwen3.6-35b-a3b-q8_0.gguf" },
      muse30: { label: "Meta Muse Glimmer 30B (Dense · 4-bit Apache 2.0)", weightGb: 18, activeGb: 18.0, kvPer8kFp16: 1.6, mlxId: "mlx-community/Muse-Glimmer-30B-4bit", gguf: "muse-glimmer-30b-q4_k_m.gguf" },
      dense70: { label: "Dense 70B Reference (4-bit Q4_K_M)", weightGb: 42, activeGb: 42.0, kvPer8kFp16: 2.5, mlxId: "mlx-community/Llama-3.3-70B-Instruct-4bit", gguf: "model-70b-q4_k_m.gguf" }
    };

    root.innerHTML = `
      <div class="sandbox-panel">
        <div class="sandbox-grid" style="margin-bottom:0.65rem;">
          <div>
            <label style="display:block;font-weight:600;margin-bottom:0.25rem;">Hardware Node &amp; Kernel Pool:</label>
            <select class="sandbox-input vr-hw">
              <option value="m5max">${HW.m5max.label}</option>
              <option value="strixTtm">${HW.strixTtm.label}</option>
              <option value="strixDefault">${HW.strixDefault.label}</option>
            </select>
            <label style="display:block;font-weight:600;margin-bottom:0.25rem;">Local Open-Weights Model:</label>
            <select class="sandbox-input vr-model">
              ${Object.entries(MODELS).map(([k, v]) => `<option value="${k}">${esc(v.label)}</option>`).join("")}
            </select>
          </div>
          <div>
            <label style="display:block;font-weight:600;margin-bottom:0.25rem;">Context Window (Tokens):</label>
            <select class="sandbox-input vr-ctx">
              <option value="16384">16,384 (Single JD + Resume)</option>
              <option value="65536" selected>65,536 (Batch Multi-JD + Repo Context)</option>
              <option value="131072">131,072 (Full Codebase + History)</option>
            </select>
            <label style="display:block;font-weight:600;margin-bottom:0.25rem;">KV-Cache Precision:</label>
            <select class="sandbox-input vr-kv">
              <option value="fp16">FP16 Default</option>
              <option value="q8">Q8_0 Quantized KV (-ctk q8_0 -ctv q8_0 · requires Flash-Attn)</option>
            </select>
          </div>
        </div>
        <div class="vr-summary" style="margin-bottom:0.55rem;"></div>
        <pre style="margin:0;white-space:pre-wrap;"><code class="vr-cmd"></code></pre>
      </div>
    `;

    const hwEl = root.querySelector(".vr-hw");
    const modEl = root.querySelector(".vr-model");
    const ctxEl = root.querySelector(".vr-ctx");
    const kvEl = root.querySelector(".vr-kv");
    const sumEl = root.querySelector(".vr-summary");
    const cmdEl = root.querySelector(".vr-cmd");

    function render() {
      const hw = HW[hwEl.value];
      const m = MODELS[modEl.value];
      const ctx = Number(ctxEl.value);
      const kvScale = kvEl.value === "q8" ? 0.55 : 1.0;
      const kvGb = (ctx / 8192) * m.kvPer8kFp16 * kvScale;
      const runtimeOverhead = 3.5;
      const totalGb = +(m.weightGb + kvGb + runtimeOverhead).toFixed(1);
      const fits = totalGb <= hw.usableGb;
      const estTokSec = Math.round((hw.bw * 0.68) / m.activeGb);

      let statusHtml;
      if (!fits && hw.stack === "rocm_default") {
        statusHtml = `<span style="color:var(--accent);font-weight:700;">HIP OOM (${totalGb} GB &gt; ${hw.usableGb} GB default GTT)!</span> Unlock ~120GB on Linux with <code>ttm.pages_limit=30720000 ttm.page_pool_size=30720000</code> (BIOS UMA = 512MB).`;
      } else if (!fits) {
        statusHtml = `<span style="color:var(--accent);font-weight:700;">EXCEEDS SAFE POOL (${totalGb} GB / ${hw.usableGb} GB)!</span> Enable Q8 KV-cache or reduce context window.`;
      } else {
        statusHtml = `<span style="color:var(--ok);font-weight:700;">FITS CLEANLY (${totalGb} GB / ${hw.usableGb} GB GPU pool)</span> — Weights: ${m.weightGb} GB · KV Cache: ${kvGb.toFixed(1)} GB · Est. Decode: ~${estTokSec} tok/s`;
      }
      sumEl.innerHTML = statusHtml;

      if (hw.stack === "mlx") {
        cmdEl.textContent = `# Apple M5 Max (128GB) — OpenAI-compatible MLX server on port 8080\nmlx_lm.server --model ${m.mlxId} --port 8080`;
      } else {
        const kvFlags = kvEl.value === "q8" ? " -ctk q8_0 -ctv q8_0" : "";
        const ttmNote = hw.stack === "rocm_default" ? "# WARNING: Add ttm.pages_limit=30720000 to GRUB first for >62GB loads!\n" : "";
        cmdEl.textContent = `${ttmNote}export ROCBLAS_USE_HIPBLASLT=1\n./llama-server -m models/${m.gguf} --port 8080 -ngl 99 --flash-attn on${kvFlags} -c ${ctx}`;
      }
    }

    [hwEl, modEl, ctxEl, kvEl].forEach((el) => el.addEventListener("change", render));
    render();
  }

  /* ---------- 5. Phase 5: L3 vs L4 vs L5 Behavioral Scope Calibrator ---------- */
  function mountScopeCalibrator(root) {
    root.innerHTML = `
      <div class="sandbox-panel">
        <p style="margin:0 0 0.55rem;font-weight:600;">Check the signals present in your behavioral STAR story to see how a Google/Meta/Amazon interviewer levels it:</p>
        <div style="display:grid;grid-template-columns:repeat(auto-fit,minmax(16rem,1fr));gap:0.45rem;margin-bottom:0.75rem;">
          <label><input type="checkbox" class="sc-cb" data-pts="1" checked /> Uses explicit "I" decisions instead of vague "we"</label>
          <label><input type="checkbox" class="sc-cb" data-pts="1" checked /> Quantifies post-launch impact (latency, crashes, $)</label>
          <label><input type="checkbox" class="sc-cb" data-pts="2" /> Owned multi-week feature end-to-end without hand-holding</label>
          <label><input type="checkbox" class="sc-cb" data-pts="3" /> Defined ambiguous problem via RFC/design doc with tradeoffs</label>
          <label><input type="checkbox" class="sc-cb" data-pts="3" /> Aligned 2+ teams (e.g., Mobile + Backend/Firmware) or led postmortem</label>
          <label><input type="checkbox" class="sc-cb" data-pts="2" /> Multiplied others (mentored junior/intern, raised CI/testing bar)</label>
        </div>
        <div class="sc-result" style="padding:0.65rem 0.85rem;border-radius:4px;background:var(--bg-code);border:1px solid var(--border);"></div>
      </div>
    `;

    const cbs = root.querySelectorAll(".sc-cb");
    const resEl = root.querySelector(".sc-result");

    function render() {
      let pts = 0;
      cbs.forEach((cb) => {
        if (cb.checked) pts += Number(cb.getAttribute("data-pts"));
      });
      if (pts >= 9) {
        resEl.innerHTML = `<strong style="color:var(--ok);">Calibrated Level: Senior SWE (Google L5 / Meta E5 / Amazon L6)</strong> — Demonstrates ambiguity resolution, cross-team RFC alignment, quantified impact, and force multiplication. Protects against down-leveling.`;
      } else if (pts >= 4) {
        resEl.innerHTML = `<strong style="color:var(--info);">Calibrated Level: Mid-Level SWE (Google L4 / Meta E4 / Amazon L5)</strong> — Strong 2027 Mid-Tech target! Shows independent end-to-end feature delivery and metrics; add cross-team RFCs &amp; mentoring to reach L5.`;
      } else {
        resEl.innerHTML = `<strong style="color:var(--accent);">Calibrated Level: Entry / Junior SWE (L3 / E3 / SDE I)</strong> — Reads like ticket execution. Risk of down-leveling at 2+ YoE; surface design tradeoffs and independent ownership.`;
      }
    }

    cbs.forEach((cb) => cb.addEventListener("change", render));
    render();
  }

  /* ---------- 6. Phase 6: SignalApply Two-Slice Tracker & XYZ Generator ---------- */
  function mountCapstoneSlicer(root) {
    const ITEMS = [
      { id: "cap1", slice: "Slice A (Ship First)", label: "CAP-1: Python ingestor for SimplifyJobs (company_name), speedyapply MD, & Greenhouse/Lever/Ashby APIs" },
      { id: "cap3", slice: "Slice A (Ship First)", label: "CAP-3: Spring Boot 4 + Java 25 + Postgres + Flyway + @ServiceConnection Testcontainers + CI badge" },
      { id: "cap2", slice: "Slice B (Scale Out)", label: "CAP-2: Port-8080 OpenAI Router (M5 Max MLX + Strix Halo ROCm) with json_schema & subset guard" },
      { id: "cap4", slice: "Slice B (Scale Out)", label: "CAP-4: Kotlin + Compose + Navigation 3 + Hilt + Room + WorkManager + Baseline Profile Android app" },
      { id: "cap5", slice: "Slice B (Scale Out)", label: "CAP-5: Playwright autofill runner (visibility honeypot guard + human CAPTCHA pause) + 60s README GIF" }
    ];

    const storeApi = window.JSMStore;
    const saved = storeApi ? storeApi.load().capstone : {};

    root.innerHTML = `
      <div class="sandbox-panel">
        <p style="margin:0 0 0.6rem;font-weight:600;">Track your two-slice SignalApply build (saved in browser) and preview your unlocked 2027 resume bullets:</p>
        <div style="display:flex;flex-direction:column;gap:0.45rem;margin-bottom:0.8rem;">
          ${ITEMS.map(
            (it) => `
            <label style="display:flex;gap:0.55rem;align-items:flex-start;">
              <input type="checkbox" class="cs-cb" data-id="${it.id}" ${saved[it.id] ? "checked" : ""} style="margin-top:0.2rem;" />
              <span><span class="badge ${it.id === "cap1" || it.id === "cap3" ? "badge-track-a" : "badge-track-b"}">${it.slice}</span> ${esc(it.label)}</span>
            </label>`
          ).join("")}
        </div>
        <div class="sandbox-box">
          <h4>Unlocked Resume-Ready XYZ Proof</h4>
          <pre style="margin:0;white-space:pre-wrap;"><code class="cs-bullets"></code></pre>
        </div>
      </div>
    `;

    const cbs = root.querySelectorAll(".cs-cb");
    const out = root.querySelector(".cs-bullets");

    function render() {
      const state = {};
      cbs.forEach((cb) => (state[cb.getAttribute("data-id")] = cb.checked));
      if (storeApi) {
        const cur = storeApi.load();
        cur.capstone = state;
        storeApi.save(cur);
      }

      const lines = [];
      if (state.cap1 && state.cap3) {
        lines.push(
          '• [Backend Variant] Engineered SignalApply CRM in Spring Boot 4 (Java 25, PostgreSQL, Flyway) ingesting 1.2K+ daily ATS postings with 90%+ @ServiceConnection Testcontainers CI coverage.'
        );
      } else {
        lines.push("• [Locked] Complete Slice A (CAP-1 + CAP-3) first to unlock your live Spring Boot 4 GitHub proof before 2027 outreach!");
      }
      if (state.cap2) {
        lines.push(
          '• [AI/Systems Bullet] Built an OpenAI-compatible local LLM router across 128GB Apple MLX and Linux ROCm nodes using JSON-schema grammars and strict skill-subset assertions.'
        );
      }
      if (state.cap4) {
        lines.push(
          '• [Android Variant] Architected an offline-first Jetpack Compose + Navigation 3 + Room companion client with WorkManager sync and Macrobenchmark Baseline Profiles.'
        );
      }
      if (state.cap5) {
        lines.push(
          '• [Automation Bullet] Automated ATS form pre-filling in Playwright with DOM bounding-box honeypot guards, storageState session reuse, and human-in-the-loop verification handoff.'
        );
      }
      out.textContent = lines.join("\n");
    }

    cbs.forEach((cb) => cb.addEventListener("change", render));
    render();
  }

  function initLabs() {
    const handlers = {
      "resume-linter": mountResumeLinter,
      "xray-builder": mountXrayBuilder,
      "outreach-linter": mountOutreachLinter,
      "vram-router": mountVramRouter,
      "scope-calibrator": mountScopeCalibrator,
      "capstone-slicer": mountCapstoneSlicer
    };
    document.querySelectorAll("[data-lab]").forEach((el) => {
      const kind = el.getAttribute("data-lab");
      if (handlers[kind]) handlers[kind](el);
    });
  }

  if (document.readyState === "loading") {
    document.addEventListener("DOMContentLoaded", initLabs);
  } else {
    initLabs();
  }
})();
