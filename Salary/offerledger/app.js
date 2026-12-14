/* ==========================================================================
   OfferLedger Web Dashboard UI Controller (2027 Edition)
   ========================================================================== */
(function () {
  'use strict';

  const E = window.OfferLedgerEngine;
  const STORAGE_KEY = 'offerledger_app_offers_v2';

  function escapeHtml(str) {
    return String(str == null ? '' : str)
      .replace(/&/g, '&amp;')
      .replace(/</g, '&lt;')
      .replace(/>/g, '&gt;')
      .replace(/"/g, '&quot;');
  }

  const DEFAULT_OFFERS = [
    {
      name: 'Job 1 · Johnson Health Tech (Baseline)',
      level: 'L3',
      tier: 'tier1',
      geoZone: 'zoneC',
      base: 85000,
      bonusPct: 0.0588,
      rsuGrant: 0,
      vesting: [0.25, 0.25, 0.25, 0.25],
      signOn: [0, 0, 0, 0],
      effectiveTaxRate: 0.21,
      marginalFedRate: 0.22,
      colIndex: 100,
      match401k: 3400,
      esppBenefit: 0
    },
    {
      name: 'Job 2 · Remote Mid-Tech Android (SWE II)',
      level: 'L4',
      tier: 'tier2',
      geoZone: 'zoneC',
      base: 162000,
      bonusPct: 0.10,
      rsuGrant: 80000,
      vesting: [0.25, 0.25, 0.25, 0.25],
      signOn: [15000, 0, 0, 0],
      effectiveTaxRate: 0.25,
      marginalFedRate: 0.24,
      colIndex: 102,
      match401k: 8000,
      esppBenefit: 3500
    },
    {
      name: 'Job 2 · Big Tech Hub (L4 Android)',
      level: 'L4',
      tier: 'tier3',
      geoZone: 'zoneA',
      base: 180000,
      bonusPct: 0.15,
      rsuGrant: 260000,
      vesting: [0.38, 0.32, 0.20, 0.10],
      signOn: [25000, 0, 0, 0],
      effectiveTaxRate: 0.34,
      marginalFedRate: 0.32,
      colIndex: 148,
      match401k: 11000,
      esppBenefit: 5000
    }
  ];

  function loadOffers() {
    try {
      const raw = localStorage.getItem(STORAGE_KEY);
      if (raw) {
        const parsed = JSON.parse(raw);
        if (Array.isArray(parsed) && parsed.length > 0) return parsed;
      }
    } catch (_) { /* ignore */ }
    return JSON.parse(JSON.stringify(DEFAULT_OFFERS));
  }

  let offers = loadOffers();
  let selectedTargetIdx = offers.length > 2 ? 2 : (offers.length > 1 ? 1 : 0);
  let selectedCompetingMode = 'auto';

  function saveOffers() {
    try {
      localStorage.setItem(STORAGE_KEY, JSON.stringify(offers));
    } catch (_) { /* ignore */ }
  }

  function fmt(n) {
    return '$' + Math.round(n).toLocaleString('en-US');
  }

  function getVestingKey(v) {
    if (!Array.isArray(v)) return 'even';
    if (Math.abs(v[0] - 0.05) < 0.01) return 'back';
    if (Math.abs(v[0] - 0.38) < 0.01 || Math.abs(v[0] - 0.35) < 0.01) return 'front';
    return 'even';
  }

  function geoLabel(zone, tier) {
    if (tier === 'tier1') return 'Local Tier 1';
    if (zone === 'zoneB') return 'Zone B (0.92x)';
    if (zone === 'zoneC') return 'Zone C / Remote (0.85x)';
    if (zone === 'agnostic') return 'Single-Band Remote (1.00x)';
    return 'Zone A Hub (1.00x)';
  }

  function syncCounterSelectors() {
    if (selectedTargetIdx >= offers.length || selectedTargetIdx < 0) {
      selectedTargetIdx = offers.length - 1;
    }
    const targetSel = document.getElementById('counter-target-select');
    const compSel = document.getElementById('competing-offer-select');

    targetSel.innerHTML = offers.map(function (o, idx) {
      return '<option value="' + idx + '" ' + (idx === selectedTargetIdx ? 'selected' : '') + '>#' + (idx + 1) + ' · ' + escapeHtml(o.name) + '</option>';
    }).join('');

    const compOptions = [
      '<option value="auto" ' + (selectedCompetingMode === 'auto' ? 'selected' : '') + '>Auto (Best Higher External Offer)</option>',
      '<option value="none" ' + (selectedCompetingMode === 'none' ? 'selected' : '') + '>None (Market & Band Data Only)</option>'
    ].concat(offers.map(function (o, idx) {
      if (idx === selectedTargetIdx) return '';
      const val = 'idx_' + idx;
      return '<option value="' + val + '" ' + (selectedCompetingMode === val ? 'selected' : '') + '>Cite: ' + escapeHtml(o.name) + '</option>';
    })).join('');

    compSel.innerHTML = compOptions;
  }

  function renderOfferInputs() {
    const container = document.getElementById('offer-editors');
    container.innerHTML = offers.map(function (o, idx) {
      const vKey = getVestingKey(o.vesting);
      const fedPct = Math.round((o.marginalFedRate || 0.24) * 100);
      return `
        <div class="card" data-offer-idx="${idx}">
          <div style="display:flex;justify-content:space-between;align-items:center;gap:0.5rem;margin-bottom:0.65rem;">
            <strong style="font-family:var(--font-serif);font-size:1.05rem;">Scenario ${idx + 1}</strong>
            ${offers.length > 1 ? `<button type="button" class="btn" data-remove="${idx}">Remove</button>` : ''}
          </div>
          <div class="grid-2" style="gap:0.6rem;margin:0;">
            <label>Label<br><input class="ol-input" data-field="name" value="${escapeHtml(o.name)}" /></label>
            <label>Level / Tier<br>
              <div style="display:flex;gap:0.4rem;">
                <select class="ol-input" data-field="level">
                  ${['L3', 'L4', 'L5', 'L6', 'L7'].map(function (lvl) { return '<option value="' + lvl + '" ' + (o.level === lvl ? 'selected' : '') + '>' + lvl + '</option>'; }).join('')}
                </select>
                <select class="ol-input" data-field="tier">
                  <option value="tier1" ${o.tier === 'tier1' ? 'selected' : ''}>Tier 1</option>
                  <option value="tier2" ${o.tier === 'tier2' ? 'selected' : ''}>Tier 2 Mid</option>
                  <option value="tier3" ${o.tier === 'tier3' ? 'selected' : ''}>Tier 3 Big</option>
                </select>
              </div>
            </label>
            <label>Geo-Tier Band Policy<br>
              <select class="ol-input" data-field="geoZone">
                <option value="zoneA" ${(o.geoZone || 'zoneA') === 'zoneA' ? 'selected' : ''}>Zone A Hub (1.00x SF/NYC/SEA)</option>
                <option value="zoneB" ${o.geoZone === 'zoneB' ? 'selected' : ''}>Zone B Hub (0.92x AUS/CHI/BOS)</option>
                <option value="zoneC" ${o.geoZone === 'zoneC' ? 'selected' : ''}>Zone C / Remote (0.85x Midwest)</option>
                <option value="agnostic" ${o.geoZone === 'agnostic' ? 'selected' : ''}>Location-Agnostic Remote (1.00x)</option>
              </select>
            </label>
            <label>Vesting Schedule (2027)<br>
              <select class="ol-input" data-field="vestingPreset">
                <option value="even" ${vKey === 'even' ? 'selected' : ''}>Even 25 / 25 / 25 / 25 (Meta/Mid-Tech)</option>
                <option value="front" ${vKey === 'front' ? 'selected' : ''}>Front-Loaded 38 / 32 / 20 / 10 (Google)</option>
                <option value="back" ${vKey === 'back' ? 'selected' : ''}>Back-Loaded 5 / 15 / 40 / 40 (Amazon)</option>
              </select>
            </label>
            <label>Base Salary ($)<br><input type="number" min="0" class="ol-input" data-field="base" value="${o.base}" /></label>
            <label>Target Bonus (%)<br><input type="number" min="0" step="0.5" class="ol-input" data-field="bonusPctDisplay" value="${((o.bonusPct || 0) * 100).toFixed(1)}" /></label>
            <label>4-Year RSU Grant ($)<br><input type="number" min="0" class="ol-input" data-field="rsuGrant" value="${o.rsuGrant}" /></label>
            <label>Year-1 Sign-On ($)<br><input type="number" min="0" class="ol-input" data-field="signOnY1" value="${(o.signOn && o.signOn[0]) || 0}" /></label>
            <label>Year-2 Sign-On ($)<br><input type="number" min="0" class="ol-input" data-field="signOnY2" value="${(o.signOn && o.signOn[1]) || 0}" /></label>
            <label>Effective All-In Tax (%)<br><input type="number" min="0" max="65" step="1" class="ol-input" data-field="taxPctDisplay" value="${Math.round((o.effectiveTaxRate || 0.25) * 100)}" /></label>
            <label>2027 Marginal Fed Bracket<br>
              <select class="ol-input" data-field="marginalFedPct">
                ${[22, 24, 32, 35, 37].map(function (b) { return '<option value="' + b + '" ' + (fedPct === b ? 'selected' : '') + '>' + b + '% Federal Bracket</option>'; }).join('')}
              </select>
            </label>
            <label>COL Index (100 = Base)<br><input type="number" min="50" class="ol-input" data-field="colIndex" value="${o.colIndex || 100}" /></label>
            <label>401(k) Match ($/yr)<br><input type="number" min="0" class="ol-input" data-field="match401k" value="${o.match401k || 0}" /></label>
            <label>ESPP / Benefits ($/yr)<br><input type="number" min="0" class="ol-input" data-field="esppBenefit" value="${o.esppBenefit || 0}" /></label>
          </div>
        </div>
      `;
    }).join('');

    container.querySelectorAll('[data-offer-idx]').forEach(function (card) {
      const idx = Number(card.getAttribute('data-offer-idx'));
      card.querySelectorAll('.ol-input').forEach(function (input) {
        const handler = function (ev) {
          const f = input.getAttribute('data-field');
          const o = offers[idx];
          if (f === 'name' || f === 'level' || f === 'tier' || f === 'geoZone') o[f] = input.value;
          else if (f === 'base' || f === 'rsuGrant' || f === 'match401k' || f === 'esppBenefit') o[f] = Math.max(0, Number(input.value) || 0);
          else if (f === 'colIndex') o.colIndex = Math.max(50, Number(input.value) || 100);
          else if (f === 'bonusPctDisplay') o.bonusPct = Math.max(0, Number(input.value) || 0) / 100;
          else if (f === 'taxPctDisplay') o.effectiveTaxRate = Math.min(0.65, Math.max(0, Number(input.value) || 0) / 100);
          else if (f === 'marginalFedPct') o.marginalFedRate = (Number(input.value) || 24) / 100;
          else if (f === 'signOnY1') o.signOn = [Math.max(0, Number(input.value) || 0), (o.signOn && o.signOn[1]) || 0, 0, 0];
          else if (f === 'signOnY2') o.signOn = [(o.signOn && o.signOn[0]) || 0, Math.max(0, Number(input.value) || 0), 0, 0];
          else if (f === 'vestingPreset') {
            if (input.value === 'back') o.vesting = [0.05, 0.15, 0.40, 0.40];
            else if (input.value === 'front') o.vesting = [0.38, 0.32, 0.20, 0.10];
            else o.vesting = [0.25, 0.25, 0.25, 0.25];
          }
          saveOffers();
          if (f === 'name' && ev.type === 'change') syncCounterSelectors();
          renderAnalysis();
        };
        input.addEventListener('input', handler);
        input.addEventListener('change', handler);
      });
    });

    container.querySelectorAll('[data-remove]').forEach(function (btn) {
      btn.addEventListener('click', function () {
        offers.splice(Number(btn.getAttribute('data-remove')), 1);
        saveOffers();
        syncCounterSelectors();
        renderOfferInputs();
        renderAnalysis();
      });
    });
  }

  function renderAnalysis() {
    const ranked = E.compareAndRankOffers(offers);
    const tbody = document.getElementById('comparison-tbody');
    tbody.innerHTML = ranked.map(function (r, idx) {
      let cliffBadge = '<span class="pill pill-planned">$0 Y2 (Flat)</span>';
      if (r.year1ToYear2Delta < 0) {
        cliffBadge = '<span class="pill pill-planned">' + fmt(r.year1ToYear2Delta) + ' Y2 drop</span>';
      } else if (r.year1ToYear2Delta > 0) {
        cliffBadge = '<span class="pill pill-live">+' + fmt(r.year1ToYear2Delta) + ' Y2</span>';
      }
      const taxPill = r.y1WithholdingGap > 0
        ? '<span class="pill pill-planned">Reserve ' + fmt(r.y1WithholdingGap) + '</span>'
        : '<span class="pill pill-live">$0 gap</span>';

      return `
        <tr>
          <td><strong>#${idx + 1} · ${escapeHtml(r.name)}</strong><br><small>${escapeHtml(r.level)} · ${escapeHtml(r.tier.toUpperCase())} · ${escapeHtml(geoLabel(r.geoZone, r.tier))}</small></td>
          <td class="num">${fmt(r.year1Tc)}</td>
          <td class="num">${fmt(r.fourYearAvgTc)}</td>
          <td class="num"><strong>${fmt(r.colAdjustedRealValue)}</strong></td>
          <td class="num">${r.bandPercentile}%<br><small>${escapeHtml(r.bandZone)} (${fmt(r.bandMin)}–${fmt(r.bandMax)})</small></td>
          <td class="num">${taxPill}</td>
          <td>${cliffBadge}</td>
        </tr>
      `;
    }).join('');

    const byOrigIdx = {};
    ranked.forEach(function (r) { byOrigIdx[r.origIdx] = r; });
    const target = byOrigIdx[selectedTargetIdx] || ranked[0];

    // Resolve competing offer
    let competingOffer = null;
    if (selectedCompetingMode === 'auto') {
      const candidates = ranked.filter(function (r) {
        return r.origIdx !== target.origIdx && r.tier !== 'tier1' && r.fourYearAvgTc > target.fourYearAvgTc;
      }).sort(function (a, b) { return b.fourYearAvgTc - a.fourYearAvgTc; });
      competingOffer = candidates[0] || null;
    } else if (selectedCompetingMode.indexOf('idx_') === 0) {
      const cIdx = Number(selectedCompetingMode.slice(4));
      competingOffer = byOrigIdx[cIdx] || null;
    }

    const competingTc = competingOffer && competingOffer.fourYearAvgTc > target.fourYearAvgTc
      ? competingOffer.fourYearAvgTc
      : 0;

    const counter = E.generateCounterTarget(target.fourYearAvgTc, target.bandMax, competingTc);
    const desiredBaseIfCash = target.base + Math.round(counter.askDelta / (1 + (target.bonusPct || 0)));
    const swap = E.swapCompLevers(desiredBaseIfCash, target.baseCap, 4, target.bonusPct);

    const signOnAsk = swap.isCapped
      ? swap.extraSignOn
      : Math.round(counter.askDelta * 0.5);
    const extraRsuAsk = swap.isCapped
      ? swap.extraRsuGrant
      : Math.round(counter.askDelta * 2);

    const capLineHtml = swap.isCapped
      ? `<strong>Base-Cap Swap (${escapeHtml(target.level)} Cap = ${fmt(swap.baseCap)}):</strong> Ask for <strong>${fmt(swap.cappedBase)} base</strong>, then pivot the remaining <strong>${fmt(swap.annualCompGap)}/yr</strong> comp gap (base + target bonus) into <strong>+${fmt(signOnAsk)} Year-1 Sign-On</strong> + <strong>+${fmt(extraRsuAsk)} 4-Year RSUs</strong>.`
      : `<strong>Base Headroom Clear (${escapeHtml(target.level)} Cap = ${fmt(target.baseCap)}):</strong> Your full ask fits inside base salary at <strong>${fmt(desiredBaseIfCash)} base</strong> (or offer a flexible split of <strong>+${fmt(signOnAsk)} Year-1 Sign-On</strong> + <strong>+${fmt(extraRsuAsk)} 4-Year RSUs</strong> if HR prefers equity/cash mix).`;

    const taxWarnHtml = target.y1WithholdingGap > 0
      ? `<br><strong>2027 RSU/Bonus Withholding Alert:</strong> Default 22% federal supplemental withholding leaves an estimated <strong>${fmt(target.y1WithholdingGap)} Year-1 federal shortfall</strong>—set aside shares at vest or add W-4 Line 4(c) withholding.`
      : '';

    document.getElementById('counter-summary').innerHTML = `
      <p style="margin-bottom:0.75rem;">
        <strong>Selected Target:</strong> ${escapeHtml(target.name)} (Base: <strong>${fmt(target.base)}</strong> · 4-Yr Avg TC: <strong>${fmt(target.fourYearAvgTc)}</strong>, ${target.bandPercentile}% of ${escapeHtml(target.level)} ${escapeHtml(geoLabel(target.geoZone, target.tier))} band <strong>${fmt(target.bandMin)}–${fmt(target.bandMax)}</strong>).<br>
        <strong>Calibrated Counter Anchor:</strong> <strong>${fmt(counter.counterTc)}</strong> (+${fmt(counter.askDelta)}/yr, +${counter.askPct}%)${competingOffer ? ` · Leveraged against <strong>${escapeHtml(competingOffer.name)}</strong> (${fmt(competingOffer.fourYearAvgTc)})` : ''}.<br>
        ${capLineHtml}
        ${taxWarnHtml}
      </p>
    `;

    const recruiterName = document.getElementById('recruiter-name-input').value.trim() || 'Alex';
    const candidateName = document.getElementById('candidate-name-input').value.trim() || '[Your Name]';

    const emailText = E.buildForwardableEmail({
      companyName: target.name.split('·').pop().trim(),
      roleTitle: target.level + ' Android Engineer',
      levelLabel: target.level + ' (' + geoLabel(target.geoZone, target.tier) + ')',
      recruiterName: recruiterName,
      highlightImpact: 'production Kotlin, Jetpack Compose, BLE reliability, and mobile architecture ownership',
      competingCompany: competingOffer ? competingOffer.name.split('·').pop().trim() : '',
      targetTc: counter.counterTc,
      currentBase: target.base,
      isCapped: swap.isCapped,
      cappedBase: swap.cappedBase,
      signOnAsk: signOnAsk,
      extraRsuAsk: extraRsuAsk,
      candidateName: candidateName
    });
    document.getElementById('email-preview').textContent = emailText;
  }

  document.getElementById('counter-target-select').addEventListener('change', function () {
    selectedTargetIdx = Number(this.value) || 0;
    if (selectedCompetingMode === 'idx_' + selectedTargetIdx) {
      selectedCompetingMode = 'auto';
    }
    syncCounterSelectors();
    renderAnalysis();
  });

  document.getElementById('competing-offer-select').addEventListener('change', function () {
    selectedCompetingMode = this.value;
    renderAnalysis();
  });

  document.getElementById('recruiter-name-input').addEventListener('input', renderAnalysis);
  document.getElementById('candidate-name-input').addEventListener('input', renderAnalysis);

  document.getElementById('add-offer-btn').addEventListener('click', function () {
    offers.push({
      name: 'New Offer ' + (offers.length + 1),
      level: 'L4',
      tier: 'tier2',
      geoZone: 'agnostic',
      base: 165000,
      bonusPct: 0.10,
      rsuGrant: 90000,
      vesting: [0.25, 0.25, 0.25, 0.25],
      signOn: [15000, 0, 0, 0],
      effectiveTaxRate: 0.26,
      marginalFedRate: 0.24,
      colIndex: 105,
      match401k: 7500,
      esppBenefit: 3000
    });
    selectedTargetIdx = offers.length - 1;
    saveOffers();
    syncCounterSelectors();
    renderOfferInputs();
    renderAnalysis();
  });

  document.getElementById('reset-offers-btn').addEventListener('click', function () {
    offers = JSON.parse(JSON.stringify(DEFAULT_OFFERS));
    selectedTargetIdx = 2;
    selectedCompetingMode = 'auto';
    saveOffers();
    syncCounterSelectors();
    renderOfferInputs();
    renderAnalysis();
  });

  document.getElementById('copy-email-btn').addEventListener('click', function () {
    const text = document.getElementById('email-preview').textContent;
    if (navigator.clipboard) {
      navigator.clipboard.writeText(text);
    }
    this.textContent = 'Copied!';
    setTimeout(() => { this.textContent = 'Copy Email Template'; }, 1500);
  });

  document.getElementById('export-json-btn').addEventListener('click', function () {
    const blob = new Blob([JSON.stringify(offers, null, 2)], { type: 'application/json' });
    const a = document.createElement('a');
    a.href = URL.createObjectURL(blob);
    a.download = 'offerledger-2027-scenarios.json';
    a.click();
  });

  const importInput = document.getElementById('import-json-input');
  document.getElementById('import-json-btn').addEventListener('click', function () {
    importInput.click();
  });
  importInput.addEventListener('change', function () {
    const file = importInput.files && importInput.files[0];
    if (!file) return;
    const reader = new FileReader();
    reader.onload = function (ev) {
      try {
        const parsed = JSON.parse(String(ev.target.result));
        if (Array.isArray(parsed) && parsed.length > 0 && typeof parsed[0].base === 'number') {
          offers = parsed;
          selectedTargetIdx = offers.length - 1;
          selectedCompetingMode = 'auto';
          saveOffers();
          syncCounterSelectors();
          renderOfferInputs();
          renderAnalysis();
        }
      } catch (_) { /* ignore invalid json */ }
      importInput.value = '';
    };
    reader.readAsText(file);
  });

  syncCounterSelectors();
  renderOfferInputs();
  renderAnalysis();
})();
