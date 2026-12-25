/**
 * Camera distance widget: how much larger the nose looks than the ears.
 * Plain perspective geometry: apparent size is proportional to 1 / distance,
 * with the ears taken as 12 cm behind the tip of the nose.
 */
(function (global) {
  "use strict";
  const DEPTH_CM = 12;

  function init(id) {
    const root = document.getElementById(id);
    if (!root) return;
    root.innerHTML = `
      <div class="sim-card">
        <div class="sim-header"><div class="sim-title">Camera distance and your face</div></div>
        <div class="sim-grid">
          <div class="sim-controls">
            <label for="dist">Distance to camera: <span id="dist-val"></span></label>
            <input id="dist" type="range" min="25" max="300" step="5" value="30" />
          </div>
          <div>
            <svg viewBox="0 0 200 200" width="180" height="180" role="img" aria-label="Face drawn at the chosen camera distance">
              <ellipse id="ear-l" cy="100" ry="16" fill="#c99b7d"/><ellipse id="ear-r" cy="100" ry="16" fill="#c99b7d"/>
              <ellipse cx="100" cy="100" rx="58" ry="76" fill="#dcb093"/>
              <circle cx="78" cy="84" r="5" fill="#2b221c"/><circle cx="122" cy="84" r="5" fill="#2b221c"/>
              <ellipse id="nose" cx="100" cy="108" fill="#c48f70"/>
              <path d="M78 140 Q100 154 122 140" stroke="#8a4a3c" stroke-width="4" fill="none"/>
            </svg>
            <div class="sim-readout" id="dist-out" aria-live="polite"></div>
          </div>
        </div>
      </div>`;
    const $ = (s) => root.querySelector(s);
    function update() {
      const d = Number($("#dist").value);
      const pct = Math.round((DEPTH_CM / d) * 100);
      const k = 1 + DEPTH_CM / d;
      $("#dist-val").textContent = d + " cm";
      $("#nose").setAttribute("rx", 11 * k * k);
      $("#nose").setAttribute("ry", 15 * k * k);
      const ear = 13 / (k * k);
      [["#ear-l", 44], ["#ear-r", 156]].forEach(([s, x]) => { $(s).setAttribute("cx", x); $(s).setAttribute("rx", ear); });
      $("#dist-out").innerHTML = `The nose is magnified <strong>${pct}%</strong> more than the ears. ` +
        (d < 60 ? "Arm's-length selfie range: visibly distorted." : d < 140 ? "Better, but step back further." : "Portrait range: natural proportions.") +
        " (Drawing exaggerated.)";
    }
    $("#dist").addEventListener("input", update);
    update();
  }
  global.DistanceSim = { init };
})(window);
