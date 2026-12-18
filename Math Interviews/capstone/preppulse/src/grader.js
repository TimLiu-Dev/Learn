/**
 * PrepPulse · grader.js  (Capstone Modules 1A + 1B)
 * Exact-entry answer parsing and tolerance-based grading. Accepts the formats
 * candidates actually type: "0.375", "3/8", "1 1/2", "37.5%", "$1,200", "-4".
 */
(function (root, factory) {
  const mod = factory();
  if (typeof module === "object" && module.exports) module.exports = mod;
  else (root.PrepPulse = root.PrepPulse || {}).grader = mod;
})(typeof self !== "undefined" ? self : this, function () {
  "use strict";

  const DECIMAL = /^[+-]?(\d+\.?\d*|\.\d+)$/;
  const FRACTION = /^([+-]?)(?:(\d+)\s+)?(\d+)\s*\/\s*(\d+)$/;

  /**
   * Round to at most `decimals` places, removing IEEE-754 float dust.
   * @param {number} value
   * @param {number} [decimals=4]
   * @returns {number}
   */
  function roundTo(value, decimals = 4) {
    const factor = 10 ** decimals;
    return Math.round((value + Math.sign(value) * Number.EPSILON) * factor) / factor;
  }

  /**
   * Parse a typed answer.
   * @param {string} input Raw user input.
   * @returns {{value:number, isPercent:boolean} | null} null when unparseable.
   *   For "37.5%" value is 37.5 and isPercent is true.
   */
  function parseAnswer(input) {
    if (typeof input !== "string") return null;
    let text = input.trim().replace(/,/g, "").replace(/^\$/, "").replace(/^([+-])\$/, "$1");
    if (text === "") return null;
    let isPercent = false;
    if (text.endsWith("%")) {
      isPercent = true;
      text = text.slice(0, -1).trim();
    }
    if (DECIMAL.test(text)) return { value: Number(text), isPercent };
    const m = FRACTION.exec(text);
    if (!m) return null;
    const [, sign, whole, num, den] = m;
    if (Number(den) === 0) return null;
    const magnitude = Number(whole || 0) + Number(num) / Number(den);
    return { value: sign === "-" ? -magnitude : magnitude, isPercent };
  }

  /**
   * Grade an exact-entry answer.
   * @param {string} input Raw user input.
   * @param {number} expected Correct answer.
   * @param {{tolerance?:number, percentUnits?:boolean}} [options]
   *   percentUnits: the expected value is already in percent (e.g. 37.5), so
   *   both "37.5" and "37.5%" are accepted. Otherwise "37.5%" means 0.375.
   * @returns {boolean}
   */
  function gradeAnswer(input, expected, options = {}) {
    const { tolerance = 1e-6, percentUnits = false } = options;
    const parsed = parseAnswer(input);
    if (!parsed) return false;
    const value = parsed.isPercent && !percentUnits ? parsed.value / 100 : parsed.value;
    return Math.abs(value - expected) <= tolerance;
  }

  /**
   * Express numerator/denominator as a percent string and its share of a whole.
   * @param {number} numerator
   * @param {number} denominator
   * @param {number} ofValue
   * @returns {{percentStr:string, exactValue:number}} e.g. (3, 8, 64) → {"37.5%", 24}
   */
  function fractionPercent(numerator, denominator, ofValue) {
    return {
      percentStr: roundTo((numerator * 100) / denominator, 2) + "%",
      exactValue: roundTo((numerator * ofValue) / denominator, 4),
    };
  }

  /**
   * Format a rational answer for display: integers as-is, otherwise
   * "p/q (≈d)" when the reduced denominator is small, else a rounded decimal.
   * @param {number} value
   * @returns {string}
   */
  function formatAnswer(value) {
    if (Number.isInteger(roundTo(value, 6))) return String(roundTo(value, 6));
    for (let q = 2; q <= 64; q++) {
      const p = Math.round(value * q);
      if (Math.abs(p / q - value) < 1e-9) {
        const decimal = roundTo(value, 4);
        return Math.abs(decimal - value) < 1e-12 ? String(decimal) : `${p}/${q} (≈${decimal})`;
      }
    }
    return String(roundTo(value, 4));
  }

  return { parseAnswer, gradeAnswer, roundTo, fractionPercent, formatAnswer };
});
