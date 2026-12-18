/**
 * PrepPulse · generators/series.js (Capstone Module 3: Number & Letter Series)
 * Generates arithmetic, second-order difference, geometric, Fibonacci-like, and
 * letter-offset sequences with deterministic seeded RNG.
 */
(function (root, factory) {
  const mod = factory();
  if (typeof module === "object" && module.exports) module.exports = mod;
  else ((root.PrepPulse = root.PrepPulse || {}).generators = root.PrepPulse.generators || {}).series = mod;
})(typeof self !== "undefined" ? self : this, function () {
  "use strict";

  const KINDS = ["arithmetic", "secondOrder", "geometric", "alternating", "letter"];

  /**
   * Predict the next value in a numeric sequence using finite differences.
   * @param {number[]} seq
   * @returns {number|null}
   */
  function nextByDifferences(seq) {
    if (!Array.isArray(seq) || seq.length < 2) return null;
    const layers = [seq.slice()];
    while (layers[layers.length - 1].length > 1) {
      const cur = layers[layers.length - 1];
      if (cur.every((v) => v === cur[0])) break;
      const diffs = [];
      for (let i = 1; i < cur.length; i++) diffs.push(cur[i] - cur[i - 1]);
      layers.push(diffs);
    }
    const last = layers[layers.length - 1];
    if (last.length < 2 || !last.every((v) => v === last[0])) return null;
    for (let i = layers.length - 2; i >= 0; i--) {
      const prevLayer = layers[i];
      const below = layers[i + 1];
      prevLayer.push(prevLayer[prevLayer.length - 1] + below[below.length - 1]);
    }
    return layers[0][layers[0].length - 1];
  }

  /**
   * Shift an uppercase A-Z letter by `delta` with wraparound mod 26.
   * @param {string} ch
   * @param {number} delta
   * @returns {string}
   */
  function shiftLetter(ch, delta) {
    const idx = ch.toUpperCase().charCodeAt(0) - 65;
    if (idx < 0 || idx > 25) throw new Error(`Invalid letter: ${ch}`);
    const nextIdx = (((idx + delta) % 26) + 26) % 26;
    return String.fromCharCode(65 + nextIdx);
  }

  /**
   * Generate one series question.
   * @param {object} rng
   * @param {{difficulty?:1|2|3, kind?:string}} [options]
   */
  function generateSeriesItem(rng, options = {}) {
    const kind = options.kind || rng.pick(KINDS);
    const difficulty = options.difficulty || rng.int(1, 3);

    if (kind === "arithmetic") {
      const start = rng.int(2, 20);
      const step = rng.int(3, 7 + difficulty * 3) * (rng.next() < 0.3 ? -1 : 1);
      const seq = Array.from({ length: 5 }, (_, i) => start + i * step);
      const ans = start + 5 * step;
      return {
        topic: "series",
        difficulty,
        prompt: `Next number in series: ${seq.join(", ")}, ?`,
        answer: ans,
        explanation: `Constant difference of ${step >= 0 ? "+" + step : step}: ${seq[4]} + (${step}) = ${ans}.`
      };
    }

    if (kind === "secondOrder") {
      let cur = rng.int(1, 8);
      const startJump = rng.int(2, 5);
      const accel = rng.int(1, difficulty + 1);
      const seq = [cur];
      for (let i = 0; i < 4; i++) {
        cur += startJump + i * accel;
        seq.push(cur);
      }
      const nextJump = startJump + 4 * accel;
      const ans = cur + nextJump;
      return {
        topic: "series",
        difficulty: Math.max(2, difficulty),
        prompt: `Next number in series: ${seq.join(", ")}, ?`,
        answer: ans,
        explanation: `Jumps grow by +${accel} each step; next jump is +${nextJump} -> ${cur} + ${nextJump} = ${ans}.`
      };
    }

    if (kind === "geometric") {
      const r = rng.pick([2, 3]);
      const start = rng.int(1, 5);
      const seq = Array.from({ length: 5 }, (_, i) => start * (r ** i));
      const ans = start * (r ** 5);
      return {
        topic: "series",
        difficulty,
        prompt: `Next number in series: ${seq.join(", ")}, ?`,
        answer: ans,
        explanation: `Each term multiplies by ${r}: ${seq[4]} × ${r} = ${ans}.`
      };
    }

    if (kind === "alternating") {
      const a0 = rng.int(3, 12), d1 = rng.int(3, 6);
      const b0 = rng.int(20, 40), d2 = -rng.int(2, 5);
      const seq = [a0, b0, a0 + d1, b0 + d2, a0 + 2 * d1];
      const ans = b0 + 2 * d2;
      return {
        topic: "series",
        difficulty: 3,
        prompt: `Next number in alternating series: ${seq.join(", ")}, ?`,
        answer: ans,
        explanation: `Even positions (2nd, 4th, 6th) change by ${d2}: ${b0 + d2} + (${d2}) = ${ans}.`
      };
    }

    // letter series (returns multiple choice so grading stays uniform)
    const startIdx = rng.int(0, 14);
    const step = rng.int(2, 4);
    const accel = difficulty >= 2 ? 1 : 0;
    const letters = [String.fromCharCode(65 + startIdx)];
    let curIdx = startIdx;
    for (let i = 0; i < 4; i++) {
      curIdx = (curIdx + step + i * accel) % 26;
      letters.push(String.fromCharCode(65 + curIdx));
    }
    const nextStep = step + 4 * accel;
    const ansChar = String.fromCharCode(65 + ((curIdx + nextStep) % 26));
    const distractors = [-1, 1, 2].map((off) => shiftLetter(ansChar, off));
    const choices = rng.shuffle([ansChar, ...distractors]);
    return {
      topic: "series",
      difficulty,
      prompt: `Next letter in series: ${letters.join(", ")}, ?`,
      choices,
      correctIndex: choices.indexOf(ansChar),
      answer: ansChar,
      explanation: `Convert A=1..Z=26; jumps are ${[0, 1, 2, 3, 4].map((i) => "+" + (step + i * accel)).join(", ")} -> ${ansChar}.`
    };
  }

  return { KINDS, nextByDifferences, shiftLetter, generateSeriesItem };
});
