/**
 * PrepPulse · adaptive/elo.js (Capstone Module 16A: Elo Difficulty Calibration)
 * Updates per-topic learner rating and picks the next difficulty (1, 2, or 3)
 * targeting ~70% expected success (Zone of Proximal Development).
 */
(function (root, factory) {
  const mod = factory();
  if (typeof module === "object" && module.exports) module.exports = mod;
  else ((root.PrepPulse = root.PrepPulse || {}).adaptive = root.PrepPulse.adaptive || {}).elo = mod;
})(typeof self !== "undefined" ? self : this, function () {
  "use strict";

  const DIFFICULTY_RATINGS = { 1: 900, 2: 1150, 3: 1400 };
  const DEFAULT_RATING = 1000;

  function expectedScore(playerRating, itemRating) {
    return 1 / (1 + 10 ** ((itemRating - playerRating) / 400));
  }

  /**
   * Update learner rating after answering an item of difficulty 1..3.
   */
  function updateRating(playerRating, difficulty, passed, kFactor = 32) {
    const itemRating = DIFFICULTY_RATINGS[difficulty] || DIFFICULTY_RATINGS[2];
    const exp = expectedScore(playerRating, itemRating);
    const actual = passed ? 1 : 0;
    return Math.round(playerRating + kFactor * (actual - exp));
  }

  /**
   * Select difficulty (1, 2, or 3) whose expected success rate is closest to 0.70.
   */
  function chooseDifficulty(playerRating, targetSuccess = 0.7) {
    let bestDiff = 1;
    let bestGap = Infinity;
    for (const d of [1, 2, 3]) {
      const p = expectedScore(playerRating, DIFFICULTY_RATINGS[d]);
      const gap = Math.abs(p - targetSuccess);
      if (gap < bestGap) {
        bestGap = gap;
        bestDiff = d;
      }
    }
    return bestDiff;
  }

  return { DIFFICULTY_RATINGS, DEFAULT_RATING, expectedScore, updateRating, chooseDifficulty };
});
