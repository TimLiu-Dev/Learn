/**
 * PrepPulse · logic/constraints.js (Capstone Module 7: LSAT Constraint Solver)
 * Validates ordering arrangements and solves finite scheduling puzzles via backtracking.
 */
(function (root, factory) {
  const mod = factory();
  if (typeof module === "object" && module.exports) module.exports = mod;
  else ((root.PrepPulse = root.PrepPulse || {}).logic = root.PrepPulse.logic || {}).constraints = mod;
})(typeof self !== "undefined" ? self : this, function () {
  "use strict";

  /**
   * Check whether a candidate ordering satisfies all constraints.
   * Constraint types:
   *  - { type: "before", a, b }       -> index(a) < index(b)
   *  - { type: "adjacent", a, b }     -> |index(a) - index(b)| === 1
   *  - { type: "notAdjacent", a, b }  -> |index(a) - index(b)| !== 1
   *  - { type: "atPosition", a, pos } -> index(a) === pos (0-indexed)
   *  - { type: "notPosition", a, pos }-> index(a) !== pos (0-indexed)
   */
  function checkOrdering(order, constraints) {
    const pos = new Map();
    order.forEach((item, idx) => pos.set(item, idx));

    for (const c of constraints) {
      if (c.type === "before") {
        if (pos.get(c.a) >= pos.get(c.b)) return false;
      } else if (c.type === "adjacent") {
        if (Math.abs(pos.get(c.a) - pos.get(c.b)) !== 1) return false;
      } else if (c.type === "notAdjacent") {
        if (Math.abs(pos.get(c.a) - pos.get(c.b)) === 1) return false;
      } else if (c.type === "atPosition") {
        if (pos.get(c.a) !== c.pos) return false;
      } else if (c.type === "notPosition") {
        if (pos.get(c.a) === c.pos) return false;
      } else {
        throw new Error(`Unknown constraint type: ${c.type}`);
      }
    }
    return true;
  }

  /**
   * Find all valid orderings of `items` satisfying `constraints` via backtracking.
   * @param {string[]} items
   * @param {Array<object>} constraints
   * @returns {string[][]}
   */
  function solveOrderings(items, constraints) {
    const results = [];
    const used = new Array(items.length).fill(false);
    const current = [];

    function partialValid(item, idx) {
      for (const c of constraints) {
        if (c.type === "atPosition" && c.a === item && idx !== c.pos) return false;
        if (c.type === "notPosition" && c.a === item && idx === c.pos) return false;
        if (c.type === "before" && c.a === item && current.includes(c.b)) return false;
      }
      return true;
    }

    function backtrack() {
      if (current.length === items.length) {
        if (checkOrdering(current, constraints)) results.push(current.slice());
        return;
      }
      const nextIdx = current.length;
      for (let i = 0; i < items.length; i++) {
        if (used[i]) continue;
        if (!partialValid(items[i], nextIdx)) continue;
        used[i] = true;
        current.push(items[i]);
        backtrack();
        current.pop();
        used[i] = false;
      }
    }

    backtrack();
    return results;
  }

  return { checkOrdering, solveOrderings };
});
