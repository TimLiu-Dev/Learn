/**
 * PrepPulse · generators/sprint.js  (Capstone Module 2: Procedural Sprint Generator)
 * Arithmetic sprint items (Zetamac / Epic Part A style) with a mental shortcut
 * attached to each item. Pure: all randomness comes from the injected rng.
 */
(function (root, factory) {
  const mod = factory();
  if (typeof module === "object" && module.exports) module.exports = mod;
  else ((root.PrepPulse = root.PrepPulse || {}).generators = root.PrepPulse.generators || {}).sprint = mod;
})(typeof self !== "undefined" ? self : this, function () {
  "use strict";

  /** @typedef {{topic:string, difficulty:number, prompt:string, answer:number, explanation:string, tolerance?:number}} Item */

  const KINDS = ["add", "sub", "mul", "div", "percent"];

  const builders = {
    add(rng, d) {
      const [lo, hi] = d === 1 ? [10, 99] : d === 2 ? [100, 999] : [1000, 9999];
      const a = rng.int(lo, hi);
      const b = rng.int(10, d === 3 ? 999 : 99);
      const roundUp = Math.ceil(b / 10) * 10;
      return item("arithmetic", d, `${a} + ${b}`, a + b,
        `Round ${b} up to ${roundUp}: ${a} + ${roundUp} = ${a + roundUp}, then subtract ${roundUp - b}.`);
    },
    sub(rng, d) {
      const [lo, hi] = d === 1 ? [20, 99] : d === 2 ? [100, 999] : [1000, 9999];
      const a = rng.int(lo, hi);
      const b = rng.int(10, Math.min(a - 1, d === 3 ? 999 : 99));
      return item("arithmetic", d, `${a} − ${b}`, a - b,
        `Count up from ${b} to ${a}: the gap is ${a - b}.`);
    },
    mul(rng, d) {
      if (d === 1) {
        const a = rng.int(3, 9), b = rng.int(12, 49);
        return item("arithmetic", d, `${a} × ${b}`, a * b,
          `Split ${b} = ${b - (b % 10)} + ${b % 10}: ${a * (b - (b % 10))} + ${a * (b % 10)} = ${a * b}.`);
      }
      if (d === 2) {
        const factor = rng.pick([5, 25]);
        const n = factor === 5 ? rng.int(6, 49) * 2 : rng.int(3, 39) * 4;
        const shortcut = factor === 5
          ? `×5 = ÷2 then ×10: ${n} ÷ 2 = ${n / 2} → ${n * 5}.`
          : `×25 = ÷4 then ×100: ${n} ÷ 4 = ${n / 4} → ${n * 25}.`;
        return item("arithmetic", d, `${n} × ${factor}`, n * factor, shortcut);
      }
      const mid = rng.int(2, 9) * 10, off = rng.int(1, 4);
      return item("arithmetic", d, `${mid - off} × ${mid + off}`, mid * mid - off * off,
        `Difference of squares: ${mid}² − ${off}² = ${mid * mid} − ${off * off} = ${mid * mid - off * off}.`);
    },
    div(rng, d) {
      if (d === 2) {
        const q = rng.int(3, 40);
        return item("arithmetic", d, `${q * 25} ÷ 25`, q,
          `÷25 = ×4 then ÷100: ${q * 25} × 4 = ${q * 100} → ${q}.`);
      }
      const divisor = d === 1 ? rng.int(3, 9) : rng.int(12, 25);
      const q = d === 1 ? rng.int(6, 19) : rng.int(6, 40);
      return item("arithmetic", d, `${divisor * q} ÷ ${divisor}`, q,
        `Think multiplication: ${divisor} × ? = ${divisor * q} → ${q}.`);
    },
    percent(rng, d) {
      if (d === 1) {
        const p = rng.pick([10, 25, 50]), base = rng.int(2, 40) * 4 * (p === 10 ? 5 : 1);
        return item("percents", d, `${p}% of ${base}`, (p * base) / 100,
          `${p}% = 1/${100 / p}: ${base} ÷ ${100 / p} = ${(p * base) / 100}.`);
      }
      if (d === 2) {
        const k = rng.pick([1, 3, 5, 7]), base = rng.int(2, 15) * 8;
        return item("percents", d, `${(k * 12.5).toString()}% of ${base}`, (k * base) / 8,
          `${k * 12.5}% = ${k}/8: ${base} ÷ 8 = ${base / 8}, × ${k} = ${(k * base) / 8}.`);
      }
      const chunks = { 15: "10% + 5%", 35: "25% + 10%", 45: "50% − 5%", 18: "20% − 2%" };
      const p = rng.pick([15, 35, 45, 18]), base = rng.int(2, 30) * 20;
      const answer = (p * base) / 100;
      return item("percents", d, `${p}% of ${base}`, answer,
        `Chunk it: ${p}% = ${chunks[p]}, and 10% of ${base} = ${base / 10} → ${answer}.`);
    },
  };

  function item(topic, difficulty, prompt, answer, explanation) {
    return { topic, difficulty, prompt, answer, explanation };
  }

  /**
   * Generate one sprint item.
   * @param {{int:Function, pick:Function}} rng Seeded rng from rng.js.
   * @param {{difficulty?:1|2|3, kind?:string}} [options] Defaults: random kind, difficulty 1–3.
   * @returns {Item}
   */
  function generateSprintItem(rng, options = {}) {
    const kind = options.kind || rng.pick(KINDS);
    const difficulty = options.difficulty || rng.int(1, 3);
    if (!builders[kind]) throw new Error(`Unknown sprint kind: ${kind}`);
    return builders[kind](rng, difficulty);
  }

  /**
   * Generate `count` sprint items.
   * @param {object} rng
   * @param {number} count
   * @param {{difficulty?:1|2|3, kind?:string}} [options]
   * @returns {Item[]}
   */
  function generateSprint(rng, count, options = {}) {
    return Array.from({ length: count }, () => generateSprintItem(rng, options));
  }

  return { KINDS, generateSprintItem, generateSprint };
});
