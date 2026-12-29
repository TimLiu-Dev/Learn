/* Interactive framed telemetry packet + CRC-8 + COBS delimiter-collision lab. */
(function () {
  function crc8(bytes) {
    let crc = 0x00;
    for (const b of bytes) {
      crc ^= b & 0xff;
      for (let i = 0; i < 8; i++) {
        crc = crc & 0x80 ? ((crc << 1) ^ 0x07) & 0xff : (crc << 1) & 0xff;
      }
    }
    return crc;
  }

  function cobsEncode(bytes) {
    const out = [0];
    let codeIdx = 0;
    let code = 1;
    for (const b of bytes) {
      if (b === 0) {
        out[codeIdx] = code;
        codeIdx = out.length;
        out.push(0);
        code = 1;
      } else {
        out.push(b);
        code++;
        if (code === 0xff) {
          out[codeIdx] = code;
          codeIdx = out.length;
          out.push(0);
          code = 1;
        }
      }
    }
    out[codeIdx] = code;
    out.push(0x00); // unambiguous end-of-frame delimiter
    return out;
  }

  function hex(b) {
    return "0x" + (b & 0xff).toString(16).toUpperCase().padStart(2, "0");
  }

  function renderPacketLab(container) {
    if (!container) return;
    let seq = 1;
    let msgId = 0x10;
    let tempC = 25;
    let flipBit = false;
    let useCobs = false;

    container.innerHTML = `
      <div class="mem-widget">
        <div class="mem-toolbar">
          <label style="font-size:0.82rem;">Temp (°C): <input type="number" min="0" max="120" value="${tempC}" data-pkt="temp" style="width:62px;padding:0.25rem;font-family:var(--font-mono);" /></label>
          <button type="button" class="mem-btn" data-pkt="seq">Next SEQ (1)</button>
          <button type="button" class="mem-btn" data-pkt="collide">Force SEQ=0xAA</button>
          <button type="button" class="mem-btn" data-pkt="noise">Inject 1-Bit Noise</button>
          <button type="button" class="mem-btn" data-pkt="cobs">Mode: Raw SOF</button>
        </div>
        <div data-pkt="grid" style="display:grid;gap:0.35rem;"></div>
        <div class="mem-caption" data-pkt="caption"></div>
      </div>
    `;

    const tempEl = container.querySelector('[data-pkt="temp"]');
    const seqBtn = container.querySelector('[data-pkt="seq"]');
    const colBtn = container.querySelector('[data-pkt="collide"]');
    const noiseBtn = container.querySelector('[data-pkt="noise"]');
    const cobsBtn = container.querySelector('[data-pkt="cobs"]');
    const gridEl = container.querySelector('[data-pkt="grid"]');
    const capEl = container.querySelector('[data-pkt="caption"]');

    function update() {
      const payload = [msgId & 0xff, seq & 0xff, tempC & 0xff];
      const crcInput = [payload.length, ...payload]; // CRC covers LEN + payload
      const goodCrc = crc8(crcInput);

      const wirePayload = payload.slice();
      if (flipBit) wirePayload[2] ^= 0x01;
      const rxCheck = crc8([wirePayload.length, ...wirePayload]);
      const ok = rxCheck === goodCrc;
      const collision = !useCobs && (wirePayload.includes(0xaa) || goodCrc === 0xaa);

      seqBtn.textContent = `Next SEQ (${seq})`;
      noiseBtn.textContent = flipBit ? "Clear Line Noise" : "Inject 1-Bit Noise";
      noiseBtn.classList.toggle("primary", flipBit);
      cobsBtn.textContent = useCobs ? "Mode: COBS (0x00 EOP)" : "Mode: Raw SOF (0xAA)";
      cobsBtn.classList.toggle("primary", useCobs);

      let frame;
      if (!useCobs) {
        frame = [
          { val: 0xaa, role: "SOF", cls: "hi-p" },
          { val: wirePayload.length, role: "LEN", cls: "hi-x" },
          { val: wirePayload[0], role: "ID", cls: "" },
          { val: wirePayload[1], role: "SEQ", cls: wirePayload[1] === 0xaa ? "hi-bad" : "" },
          { val: wirePayload[2], role: "TEMP", cls: flipBit ? "hi-bad" : "" },
          { val: goodCrc, role: "CRC8", cls: ok ? "hi-ok" : "hi-bad" }
        ];
      } else {
        const encoded = cobsEncode([wirePayload.length, ...wirePayload, goodCrc]);
        frame = encoded.map((b, i) => {
          const isEop = i === encoded.length - 1;
          const isCode = i === 0;
          return {
            val: b,
            role: isEop ? "EOP(0)" : isCode ? "COBS" : `B${i}`,
            cls: isEop ? "hi-p" : isCode ? "hi-x" : flipBit && i === 4 ? "hi-bad" : ok ? "hi-ok" : "hi-bad"
          };
        });
      }

      gridEl.style.gridTemplateColumns = `repeat(${frame.length}, minmax(48px, 1fr))`;
      gridEl.innerHTML = frame
        .map((f) => `<div class="mem-byte ${f.cls}">${hex(f.val)}<span class="mem-byte-label">${f.role}</span></div>`)
        .join("");

      const colNote = collision
        ? `<br/><strong style="color:var(--warm);">Delimiter collision!</strong> Byte <code>0xAA</code> appeared inside the raw frame — a resyncing receiver can mistake it for a new SOF. Switch to <strong>COBS</strong> mode to eliminate delimiter collisions.`
        : useCobs
          ? `<br/><span style="color:var(--ok);">COBS guarantees zero <code>0x00</code> bytes appear anywhere inside the encoded body — only the trailing <code>EOP(0)</code> marks frame end.</span>`
          : "";

      capEl.innerHTML =
        `TX sent <code>CRC8(LEN+payload) = ${hex(goodCrc)}</code>. RX recomputed <code>${hex(rxCheck)}</code> — ` +
        `<strong style="color:${ok ? "var(--ok)" : "var(--bad)"};">${ok ? "VALID FRAME (ACK)" : "CORRUPTED FRAME (DROP &amp; RETRY)"}</strong>` +
        colNote;
    }

    tempEl.addEventListener("input", () => {
      const v = Number(tempEl.value);
      if (!Number.isNaN(v)) {
        tempC = Math.max(0, Math.min(120, Math.round(v)));
        update();
      }
    });
    seqBtn.addEventListener("click", () => {
      seq = (seq + 1) & 0xff;
      update();
    });
    colBtn.addEventListener("click", () => {
      seq = 0xaa;
      update();
    });
    noiseBtn.addEventListener("click", () => {
      flipBit = !flipBit;
      update();
    });
    cobsBtn.addEventListener("click", () => {
      useCobs = !useCobs;
      update();
    });

    update();
  }

  window.renderPacketLab = renderPacketLab;
})();
