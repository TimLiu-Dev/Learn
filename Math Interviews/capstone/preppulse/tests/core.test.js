const test = require("node:test");
const assert = require("node:assert/strict");

const { createRng, hashSeed } = require("../src/rng");
const { parseAnswer, gradeAnswer, roundTo, fractionPercent, formatAnswer } = require("../src/grader");
const { KINDS: SPRINT_KINDS, generateSprintItem, generateSprint } = require("../src/generators/sprint");
const { nextByDifferences, shiftLetter, generateSeriesItem } = require("../src/generators/series");
const { KINDS: WORD_KINDS, PIPE_PAIRS, MIXTURE_CONFIGS, solveCombinedTime, solveWaterToAdd, generateWordProblem } = require("../src/generators/wordProblems");

test("rng: hashSeed returns unsigned 32-bit integer", () => {
  const h = hashSeed("epic-2027");
  assert.ok(Number.isInteger(h) && h >= 0 && h <= 0xffffffff);
});

test("rng: identical string seeds produce identical streams", () => {
  const a = createRng("epic-2027");
  const b = createRng("epic-2027");
  assert.deepEqual(Array.from({ length: 8 }, () => a.int(1, 500)), Array.from({ length: 8 }, () => b.int(1, 500)));
});

test("rng: different seeds produce distinct streams", () => {
  const a = createRng("seed-a");
  const b = createRng("seed-b");
  assert.notDeepEqual(Array.from({ length: 6 }, () => a.int(1, 500)), Array.from({ length: 6 }, () => b.int(1, 500)));
});

test("rng: int stays strictly within inclusive bounds", () => {
  const rng = createRng(99);
  for (let i = 0; i < 40; i++) {
    const v = rng.int(5, 9);
    assert.ok(v >= 5 && v <= 9);
  }
});

test("rng: pick throws on empty array", () => {
  assert.throws(() => createRng(1).pick([]), /non-empty/);
});

test("rng: shuffle preserves elements without mutating source", () => {
  const src = [10, 20, 30, 40];
  const out = createRng(42).shuffle(src);
  assert.deepEqual(src, [10, 20, 30, 40]);
  assert.deepEqual(out.slice().sort((x, y) => x - y), src);
});

test("grader: parses decimals with whitespace", () => {
  assert.deepEqual(parseAnswer("  -0.375  "), { value: -0.375, isPercent: false });
});

test("grader: parses simple fractions and mixed numbers", () => {
  assert.deepEqual(parseAnswer("3/8"), { value: 0.375, isPercent: false });
  assert.deepEqual(parseAnswer("1 1/2"), { value: 1.5, isPercent: false });
  assert.deepEqual(parseAnswer("-2 1/4"), { value: -2.25, isPercent: false });
});

test("grader: parses currency and commas", () => {
  assert.deepEqual(parseAnswer("$1,250.50"), { value: 1250.5, isPercent: false });
  assert.deepEqual(parseAnswer("-$400"), { value: -400, isPercent: false });
});

test("grader: rejects empty, non-numeric, and zero-denominator inputs", () => {
  assert.equal(parseAnswer("   "), null);
  assert.equal(parseAnswer("12px"), null);
  assert.equal(parseAnswer("3/0"), null);
  assert.equal(parseAnswer(null), null);
});

test("grader: handles IEEE-754 drift and percentUnits flag", () => {
  assert.equal(gradeAnswer("0.30000000000000004", 0.3), true);
  assert.equal(gradeAnswer("37.5%", 0.375), true);
  assert.equal(gradeAnswer("37.5%", 37.5, { percentUnits: true }), true);
  assert.equal(gradeAnswer("", 0), false);
});

test("grader: roundTo and fractionPercent compute clean outputs", () => {
  assert.equal(roundTo(0.1 + 0.2, 4), 0.3);
  assert.deepEqual(fractionPercent(3, 8, 64), { percentStr: "37.5%", exactValue: 24 });
  assert.deepEqual(fractionPercent(1, 6, 120), { percentStr: "16.67%", exactValue: 20 });
});

test("grader: formatAnswer formats integers and reduced rationals", () => {
  assert.equal(formatAnswer(18), "18");
  assert.match(formatAnswer(1 / 6), /^1\/6/);
  assert.equal(formatAnswer(0.375), "0.375");
});

test("sprint: generateSprint is deterministic and respects count", () => {
  const s1 = generateSprint(createRng("sp-1"), 12);
  const s2 = generateSprint(createRng("sp-1"), 12);
  assert.equal(s1.length, 12);
  assert.deepEqual(s1, s2);
});

test("sprint: every kind generates valid numeric answer and shortcut", () => {
  const rng = createRng(77);
  for (const kind of SPRINT_KINDS) {
    for (const d of [1, 2, 3]) {
      const q = generateSprintItem(rng, { kind, difficulty: d });
      assert.equal(typeof q.answer, "number");
      assert.ok(Number.isFinite(q.answer));
      assert.ok(q.explanation.length > 5);
    }
  }
});

test("sprint: throws on unknown kind", () => {
  assert.throws(() => generateSprintItem(createRng(1), { kind: "trig" }), /Unknown sprint kind/);
});

test("series: nextByDifferences solves linear and quadratic sequences", () => {
  assert.equal(nextByDifferences([4, 9, 14, 19]), 24);
  assert.equal(nextByDifferences([3, 6, 11, 18, 27]), 38);
  assert.equal(nextByDifferences([1, 8, 27, 64, 125]), 216);
});

test("series: nextByDifferences returns null on too-short or non-polynomial sequence", () => {
  assert.equal(nextByDifferences([5]), null);
  assert.equal(nextByDifferences([1, 2, 4, 8, 16]), null);
});

test("series: shiftLetter handles positive and negative mod-26 wraparound", () => {
  assert.equal(shiftLetter("Y", 3), "B");
  assert.equal(shiftLetter("B", -4), "X");
  assert.throws(() => shiftLetter("1", 2), /Invalid letter/);
});

test("series: generateSeriesItem produces valid numeric and letter items", () => {
  const rng = createRng(9);
  for (const kind of ["arithmetic", "secondOrder", "geometric", "alternating"]) {
    const q = generateSeriesItem(rng, { kind, difficulty: 2 });
    assert.equal(typeof q.answer, "number");
  }
  const lq = generateSeriesItem(rng, { kind: "letter", difficulty: 3 });
  assert.equal(lq.choices.length, 4);
  assert.equal(lq.choices[lq.correctIndex], lq.answer);
});

test("wordProblems: solveCombinedTime handles fill, drain, and net-negative", () => {
  assert.equal(solveCombinedTime([6, -10]), 15);
  assert.equal(solveCombinedTime([6, 12]), 4);
  assert.equal(solveCombinedTime([10, -6]), Infinity);
});

test("wordProblems: solveWaterToAdd computes exact dilution and guards invalid targets", () => {
  assert.equal(solveWaterToAdd(40, 25, 20), 10);
  assert.equal(solveWaterToAdd(60, 30, 20), 30);
  assert.throws(() => solveWaterToAdd(40, 20, 25), /between 0 and fromPct/);
});

test("wordProblems: all 8 Epic templates produce finite answers", () => {
  const rng = createRng("wp-all");
  for (const kind of WORD_KINDS) {
    const q = generateWordProblem(rng, { kind });
    assert.ok(Number.isFinite(q.answer));
    assert.ok(q.explanation.length > 10);
  }
});

test("wordProblems: every pipes tuple matches solveCombinedTime invariant", () => {
  for (const [a, b, expectedHours] of PIPE_PAIRS) {
    assert.equal(solveCombinedTime([a, b]), expectedHours, `Mismatch on pipes [${a}, ${b}]`);
  }
});

test("wordProblems: every mixture config matches solveWaterToAdd invariant", () => {
  for (const cfg of MIXTURE_CONFIGS) {
    assert.equal(solveWaterToAdd(cfg.v, cfg.from, cfg.to), cfg.ans);
  }
});

test("wordProblems: clockOffset and pigeonhole answers are positive integers", () => {
  const rng = createRng("epic-2027");
  for (let i = 0; i < 10; i++) {
    const c = generateWordProblem(rng, { kind: "clockOffset" });
    const p = generateWordProblem(rng, { kind: "pigeonhole" });
    assert.ok(Number.isInteger(c.answer) && c.answer > 0 && c.answer < 120);
    assert.ok(Number.isInteger(p.answer) && p.answer >= 5);
  }
});
