/**
 * PrepPulse · generators/wordProblems.js (Capstone Modules 4–6)
 * Parameterized Epic-style exact-entry word problem templates:
 * 3-variable work rates, pipes, ages, relative meeting points, doubling traps,
 * mixtures, clock-offset timelines, and worst-case pigeonhole draws.
 */
(function (root, factory) {
  const mod = factory();
  if (typeof module === "object" && module.exports) module.exports = mod;
  else ((root.PrepPulse = root.PrepPulse || {}).generators = root.PrepPulse.generators || {}).wordProblems = mod;
})(typeof self !== "undefined" ? self : this, function () {
  "use strict";

  const KINDS = ["workRate", "pipes", "ages", "meeting", "mixture", "doubling", "clockOffset", "pigeonhole"];

  const PIPE_PAIRS = [
    [6, -10, 15],
    [4, -12, 6],
    [3, -6, 6],
    [3, -12, 4],
    [6, 12, 4]
  ];

  const MIXTURE_CONFIGS = [
    { v: 40, from: 25, to: 20, ans: 10 },
    { v: 60, from: 30, to: 20, ans: 30 },
    { v: 50, from: 24, to: 20, ans: 10 },
    { v: 80, from: 15, to: 10, ans: 40 }
  ];

  function solveCombinedTime(rates) {
    let net = 0;
    for (const r of rates) {
      if (r === 0) continue;
      net += 1 / r;
    }
    if (net <= 0) return Infinity;
    return Math.round((1 / net) * 1e6) / 1e6;
  }

  function solveWaterToAdd(volume, fromPct, toPct) {
    if (toPct <= 0 || toPct >= fromPct) throw new Error("Target concentration must be between 0 and fromPct");
    const solute = volume * (fromPct / 100);
    const newVol = solute / (toPct / 100);
    return Math.round((newVol - volume) * 1e6) / 1e6;
  }

  const templates = {
    workRate(rng) {
      const w1 = rng.pick([2, 3, 4]), d1 = rng.pick([2, 3, 5]);
      const unitOut = rng.int(1, 3);
      const out1 = w1 * d1 * unitOut;
      const w2 = rng.int(4, 9), d2 = rng.int(2, 6);
      const ans = w2 * d2 * unitOut;
      return {
        topic: "word_problems",
        difficulty: 2,
        prompt: `If ${w1} workers assemble ${out1} widgets in ${d1} days, how many widgets do ${w2} workers assemble in ${d2} days?`,
        answer: ans,
        explanation: `Unit rate = ${out1} / (${w1} × ${d1}) = ${unitOut} widget/worker/day. Output = ${w2} × ${d2} × ${unitOut} = ${ans}.`
      };
    },
    pipes(rng) {
      const [a, b, ans] = rng.pick(PIPE_PAIRS);
      const isDrain = b < 0;
      const absB = Math.abs(b);
      return {
        topic: "word_problems",
        difficulty: 2,
        prompt: isDrain
          ? `Pipe A fills a tank in ${a} hours while Pipe B drains it in ${absB} hours. How many hours to fill the tank with both open?`
          : `Pipe A fills a tank in ${a} hours and Pipe B fills it in ${absB} hours. How many hours to fill it together?`,
        answer: ans,
        explanation: isDrain
          ? `Net rate = 1/${a} - 1/${absB} = 1/${ans} tank/hour -> ${ans} hours.`
          : `Net rate = 1/${a} + 1/${absB} = 1/${ans} tank/hour -> ${ans} hours.`
      };
    },
    ages(rng) {
      const multNow = rng.pick([3, 4]);
      const years = multNow === 3 ? rng.pick([6, 8, 10, 12]) : rng.pick([6, 10, 12]);
      const s = years / (multNow - 2);
      const alex = multNow * s;
      return {
        topic: "word_problems",
        difficulty: 2,
        prompt: `Alex is ${multNow} times as old as Sam today. In ${years} years, Alex will be twice as old as Sam. How old is Alex today?`,
        answer: alex,
        explanation: `${multNow}s + ${years} = 2(s + ${years}) -> ${multNow - 2}s = ${years} -> s = ${s}, Alex = ${alex}.`
      };
    },
    meeting(rng) {
      const speedA = rng.int(3, 7);
      const speedB = rng.int(6, 11);
      const t = rng.int(2, 6);
      const startA = rng.int(1, 5);
      const gap = (speedA + speedB) * t;
      const startB = startA + gap;
      const meet = startA + speedA * t;
      return {
        topic: "word_problems",
        difficulty: 2,
        prompt: `Person A starts at office ${startA} walking at ${speedA} offices/min toward office ${startB}. Person B starts at office ${startB} walking at ${speedB} offices/min toward A. At which office number do they meet?`,
        answer: meet,
        explanation: `Gap = ${gap}. Closing speed = ${speedA} + ${speedB} = ${speedA + speedB}/min -> t = ${t} min. Office = ${startA} + ${speedA}×${t} = ${meet}.`
      };
    },
    mixture(rng) {
      const c = rng.pick(MIXTURE_CONFIGS);
      return {
        topic: "word_problems",
        difficulty: 3,
        prompt: `How many liters of pure water must be added to ${c.v} L of ${c.from}% saline solution to dilute it to ${c.to}%?`,
        answer: c.ans,
        explanation: `Salt is invariant: ${c.from}% of ${c.v} = ${(c.v * c.from) / 100} L. New volume = ${(c.v * c.from) / c.to} L -> add ${c.ans} L.`
      };
    },
    doubling(rng) {
      const day = rng.int(10, 20);
      const fullHeight = rng.pick([8, 16, 32, 64]);
      const targetHeight = fullHeight / 4;
      const ans = day - 2;
      return {
        topic: "word_problems",
        difficulty: 1,
        prompt: `A tree doubles in height every day and reaches ${fullHeight} ft on day ${day}. On which day was it ${targetHeight} ft tall?`,
        answer: ans,
        explanation: `Work backward by halving: day ${day} = ${fullHeight} ft, day ${day - 1} = ${fullHeight / 2} ft, day ${ans} = ${targetHeight} ft.`
      };
    },
    clockOffset(rng) {
      const configs = [
        { h1: 3, h2: 5, ago: 50, mult: 4, ans: 14 },
        { h1: 2, h2: 4, ago: 40, mult: 3, ans: 20 },
        { h1: 4, h2: 6, ago: 45, mult: 2, ans: 25 }
      ];
      const c = rng.pick(configs);
      return {
        topic: "word_problems",
        difficulty: 3,
        prompt: `How many minutes before ${c.h2}:00 PM is it if ${c.ago} minutes ago it was ${c.mult} times as many minutes past ${c.h1}:00 PM?`,
        answer: c.ans,
        explanation: `Span ${c.h1}:00 to ${c.h2}:00 = 120 min. (120 - x) - ${c.ago} = ${c.mult}x -> ${c.mult + 1}x = ${120 - c.ago} -> x = ${c.ans}.`
      };
    },
    pigeonhole(rng) {
      const colors = rng.int(4, 9);
      const pairsNeeded = rng.pick([1, 2]);
      // To guarantee 1 pair among C colors: C + 1; for 2 pairs of ANY colors: C + 3? Keep exact k-of-same-color: (k - 1)*C + 1
      const targetSame = pairsNeeded === 1 ? 2 : 3;
      const ans = (targetSame - 1) * colors + 1;
      return {
        topic: "word_problems",
        difficulty: pairsNeeded === 1 ? 1 : 2,
        prompt: `A dark drawer holds loose socks in ${colors} distinct colors (plenty of each). Minimum socks pulled blindly to GUARANTEE ${targetSame} matching socks of the same color?`,
        answer: ans,
        explanation: `Worst case picks ${targetSame - 1} of each of the ${colors} colors first (${(targetSame - 1) * colors}), plus 1 more = ${ans}.`
      };
    }
  };

  function generateWordProblem(rng, options = {}) {
    const kind = options.kind || rng.pick(KINDS);
    if (!templates[kind]) throw new Error(`Unknown word problem kind: ${kind}`);
    return templates[kind](rng);
  }

  return { KINDS, PIPE_PAIRS, MIXTURE_CONFIGS, solveCombinedTime, solveWaterToAdd, generateWordProblem };
});
