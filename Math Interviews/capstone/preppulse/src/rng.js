/**
 * PrepPulse · rng.js
 * Seeded, deterministic pseudo-random numbers (mulberry32). Every generator in
 * PrepPulse draws from this module so an exam can be replayed from its seed.
 */
(function (root, factory) {
  const mod = factory();
  if (typeof module === "object" && module.exports) module.exports = mod;
  else (root.PrepPulse = root.PrepPulse || {}).rng = mod;
})(typeof self !== "undefined" ? self : this, function () {
  "use strict";

  /**
   * Hash a string (or number) into an unsigned 32-bit seed (FNV-1a).
   * @param {string|number} value
   * @returns {number}
   */
  function hashSeed(value) {
    const text = String(value);
    let h = 0x811c9dc5;
    for (let i = 0; i < text.length; i++) {
      h ^= text.charCodeAt(i);
      h = Math.imul(h, 0x01000193);
    }
    return h >>> 0;
  }

  /**
   * Create a seeded random source.
   * @param {string|number} seed Any string or number; equal seeds give equal streams.
   * @returns {{seed:number, next:() => number, int:(min:number, max:number) => number,
   *   pick:<T>(items:T[]) => T, shuffle:<T>(items:T[]) => T[]}}
   */
  function createRng(seed) {
    let state = typeof seed === "number" && Number.isInteger(seed) ? seed >>> 0 : hashSeed(seed);
    const initial = state;

    /** @returns {number} float in [0, 1) */
    function next() {
      state = (state + 0x6d2b79f5) >>> 0;
      let t = state;
      t = Math.imul(t ^ (t >>> 15), t | 1);
      t ^= t + Math.imul(t ^ (t >>> 7), t | 61);
      return ((t ^ (t >>> 14)) >>> 0) / 4294967296;
    }

    /** Integer in [min, max] inclusive. */
    function int(min, max) {
      return min + Math.floor(next() * (max - min + 1));
    }

    /** Uniformly chosen element of a non-empty array. */
    function pick(items) {
      if (!items.length) throw new Error("pick() needs a non-empty array");
      return items[Math.floor(next() * items.length)];
    }

    /** Fisher–Yates shuffle; returns a new array and leaves the input untouched. */
    function shuffle(items) {
      const out = items.slice();
      for (let i = out.length - 1; i > 0; i--) {
        const j = Math.floor(next() * (i + 1));
        [out[i], out[j]] = [out[j], out[i]];
      }
      return out;
    }

    return { seed: initial, next, int, pick, shuffle };
  }

  return { createRng, hashSeed };
});
