/* Interactive 8-bit / 16-bit MMIO register & bitwise operator lab. */
(function () {
  function renderBitLab(container, opts) {
    if (!container) return;
    let reg = (opts && typeof opts.initial === "number" ? opts.initial : 0x05) & 0xff;
    let lastOp = "Click any bit or run a C register operation below.";
    const names = (opts && opts.bitNames) || [
      "IRQ_EN", "DMA_EN", "TX_EN", "RX_EN", "CLK_SEL", "ERR", "BUSY", "READY"
    ];

    function toBin(v) {
      return "0b" + (v & 0xff).toString(2).padStart(8, "0");
    }
    function toHex(v) {
      return "0x" + (v & 0xff).toString(16).toUpperCase().padStart(2, "0");
    }

    function draw() {
      const cells = [7, 6, 5, 4, 3, 2, 1, 0]
        .map((b) => {
          const on = (reg >> b) & 1;
          return `<button type="button" class="bit-cell ${on ? "on" : ""}" data-bit="${b}">
            <span class="bit-idx">b${b}</span>
            <span class="bit-val">${on}</span>
            <span class="bit-name">${names[b] || ""}</span>
          </button>`;
        })
        .join("");

      container.innerHTML = `
        <div class="mem-widget">
          <div class="bit-readout">
            <span><strong>REG_CTRL</strong></span>
            <span>Hex: <code>${toHex(reg)}</code></span>
            <span>Bin: <code>${toBin(reg)}</code></span>
            <span>Dec: <code>${reg}</code></span>
          </div>
          <div class="bit-grid">${cells}</div>
          <div class="mem-toolbar" style="margin-top:0.85rem;margin-bottom:0.4rem;">
            <button type="button" class="mem-btn" data-op="set3">REG |= (1U &lt;&lt; 3) // set RX_EN</button>
            <button type="button" class="mem-btn" data-op="clr2">REG &amp;= ~(1U &lt;&lt; 2) // clear TX_EN</button>
            <button type="button" class="mem-btn" data-op="tog0">REG ^= (1U &lt;&lt; 0) // toggle IRQ_EN</button>
            <button type="button" class="mem-btn" data-op="rst">Reset (0x05)</button>
          </div>
          <div class="mem-caption">${lastOp}</div>
        </div>
      `;

      container.querySelectorAll("[data-bit]").forEach((btn) => {
        btn.addEventListener("click", () => {
          const b = Number(btn.dataset.bit);
          reg ^= 1 << b;
          lastOp = `Toggled bit ${b} (${names[b]}): <code>REG ^= (1U &lt;&lt; ${b});</code> → <code>${toHex(reg)}</code>`;
          draw();
        });
      });

      const ops = {
        set3: () => {
          reg |= 1 << 3;
          lastOp = `<strong>Set:</strong> <code>REG |= (1U &lt;&lt; 3);</code> leaves all other bits untouched → <code>${toHex(reg)}</code>`;
        },
        clr2: () => {
          reg &= ~(1 << 2);
          lastOp = `<strong>Clear:</strong> <code>REG &amp;= ~(1U &lt;&lt; 2);</code> masks bit 2 to 0 safely → <code>${toHex(reg)}</code>`;
        },
        tog0: () => {
          reg ^= 1 << 0;
          lastOp = `<strong>Toggle:</strong> <code>REG ^= (1U &lt;&lt; 0);</code> flips only bit 0 → <code>${toHex(reg)}</code>`;
        },
        rst: () => {
          reg = (opts && typeof opts.initial === "number" ? opts.initial : 0x05) & 0xff;
          lastOp = "Reset register to initial hardware state.";
        }
      };

      container.querySelectorAll("[data-op]").forEach((btn) => {
        btn.addEventListener("click", () => {
          ops[btn.dataset.op]();
          draw();
        });
      });
    }

    draw();
  }

  window.renderBitLab = renderBitLab;
})();
