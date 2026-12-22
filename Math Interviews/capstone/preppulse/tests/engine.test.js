const test = require("node:test");
const assert = require("node:assert/strict");

const { checkOrdering, solveOrderings } = require("../src/logic/constraints");
const { tokenize } = require("../src/miis/lexer");
const { toMiisNumber, evalTokens, runProgram } = require("../src/miis/interpreter");
const { createExamState, reduceExam } = require("../src/exam/stateMachine");
const { DEFAULT_RATING, expectedScore, updateRating, chooseDifficulty } = require("../src/adaptive/elo");
const { createMemoryStorage, saveSession, loadHistory, analyzeTopics } = require("../src/analytics/weakness");

test("constraints: checks before, adjacent, notAdjacent, atPosition, notPosition", () => {
  const rules = [
    { type: "before", a: "A", b: "B" },
    { type: "adjacent", a: "B", b: "C" },
    { type: "notAdjacent", a: "A", b: "C" },
    { type: "atPosition", a: "D", pos: 0 },
    { type: "notPosition", a: "C", pos: 2 }
  ];
  assert.equal(checkOrdering(["D", "A", "B", "C"], rules), true);
  assert.equal(checkOrdering(["D", "A", "C", "B"], rules), false);
});

test("constraints: throws on unknown constraint type", () => {
  assert.throws(() => checkOrdering(["A", "B"], [{ type: "diagonal", a: "A", b: "B" }]), /Unknown constraint/);
});

test("constraints: solveOrderings finds unique valid schedule", () => {
  const sols = solveOrderings(["A", "B", "C", "D"], [
    { type: "atPosition", a: "B", pos: 0 },
    { type: "before", a: "A", b: "C" },
    { type: "adjacent", a: "C", b: "D" },
    { type: "notPosition", a: "D", pos: 2 }
  ]);
  assert.deepEqual(sols, [["B", "A", "C", "D"]]);
});

test("constraints: solveOrderings returns empty array on contradiction", () => {
  const sols = solveOrderings(["A", "B"], [
    { type: "before", a: "A", b: "B" },
    { type: "before", a: "B", b: "A" }
  ]);
  assert.deepEqual(sols, []);
});

test("miis/lexer: tokenizes numbers, strings, identifiers, operators, and parens", () => {
  const toks = tokenize('SET A = ("12px" + 3) # 2;');
  assert.equal(toks[0].value, "SET");
  assert.equal(toks[3].type, "LPAREN");
  assert.equal(toks[4].value, "12px");
  assert.equal(toks[8].value, "#");
});

test("miis/lexer: rejects invalid character and unterminated string", () => {
  assert.throws(() => tokenize("SET X = $;"), /Unexpected character/);
  assert.throws(() => tokenize('WRITE "oops'), /Unterminated/);
});

test("miis/lexer: rejects malformed multi-dot numeric literals", () => {
  assert.throws(() => tokenize("SET X = 1.2.3;"), /Invalid numeric literal/);
});

test("miis/interpreter: coerces concatenated string back to number on math op", () => {
  assert.equal(evalTokens(tokenize("2 _ 3 + 4"), {}), 27);
});

test("miis/interpreter: coerces leading numeric prefixes and defaults non-numeric to 0", () => {
  assert.equal(toMiisNumber("12abc"), 12);
  assert.equal(toMiisNumber(" -4.5x"), -4.5);
  assert.equal(toMiisNumber("hello"), 0);
});

test("miis/interpreter: evaluates strictly left-to-right unless parenthesized", () => {
  assert.equal(evalTokens(tokenize("2 + 3 * 4"), {}), 20);
  assert.equal(evalTokens(tokenize("2 + (3 * 4)"), {}), 14);
  assert.equal(evalTokens(tokenize("11 # 4 + 3"), {}), 5);
});

test("miis/interpreter: concatenates strings with '_' and throws on div by 0", () => {
  assert.equal(evalTokens(tokenize('5 _ 3'), {}), "53");
  assert.throws(() => evalTokens(tokenize("10 # 0"), {}), /Division by zero/);
  assert.throws(() => evalTokens(tokenize("10 / 0"), {}), /Division by zero/);
});

test("miis/interpreter: runs multi-statement program and captures step trace", () => {
  const res = runProgram('SET A = "12px" + 3 * 2;\nSET B = 17 # 5;\nWRITE A _ "-" _ B;');
  assert.deepEqual(res.outputs, ["30-3"]);
  assert.equal(res.env.A, 30);
  assert.equal(res.env.B, 3);
  assert.equal(res.trace.length, 3);
  assert.equal(res.trace[0].envSnapshot.A, 30);
});

test("miis/interpreter: throws on undefined variable or unknown command", () => {
  assert.throws(() => runProgram("WRITE MISSING;"), /Undefined variable/);
  assert.throws(() => runProgram("PRINT 5;"), /Unknown command/);
});

test("exam/stateMachine: ticks timer and finishes at zero", () => {
  let st = createExamState("ccat", [{ topic: "series", prompt: "x", answer: 1 }]);
  for (let i = 0; i < 180; i++) st = reduceExam(st, { type: "TICK" });
  assert.equal(st.remainingSec, 0);
  assert.equal(st.status, "finished");
});

test("exam/stateMachine: tracks per-question pace and resets on answer", () => {
  let st = createExamState("ccat", [
    { topic: "series", prompt: "q1", answer: 1 },
    { topic: "series", prompt: "q2", answer: 2 }
  ]);
  st = reduceExam(st, { type: "TICK" });
  st = reduceExam(st, { type: "TICK" });
  assert.equal(st.elapsedOnCurrentSec, 2);
  st = reduceExam(st, { type: "ANSWER", isCorrect: true, given: "1" });
  assert.equal(st.elapsedOnCurrentSec, 0);
  assert.equal(st.responses[0].timeSec, 2);
});

test("exam/stateMachine: allows skip in epicSprint and ignores skip in quant", () => {
  let sp = createExamState("epicSprint", [{ topic: "arithmetic", prompt: "1+1", answer: 2 }]);
  sp = reduceExam(sp, { type: "SKIP" });
  assert.equal(sp.skippedCount, 1);
  assert.equal(sp.status, "finished");

  let qt = createExamState("quant", [{ topic: "arithmetic", prompt: "1+1", answer: 2 }]);
  qt = reduceExam(qt, { type: "SKIP" });
  assert.equal(qt.index, 0);
  assert.equal(qt.skippedCount, 0);
});

test("exam/stateMachine: enforces +1 / -1 scoring in quant mode", () => {
  let st = createExamState("quant", [
    { topic: "arithmetic", prompt: "a", answer: 1 },
    { topic: "arithmetic", prompt: "b", answer: 2 }
  ]);
  st = reduceExam(st, { type: "ANSWER", isCorrect: false, given: "9" });
  assert.equal(st.score, -1);
  st = reduceExam(st, { type: "ANSWER", isCorrect: true, given: "2" });
  assert.equal(st.score, 0);
  assert.equal(st.status, "finished");
});

test("exam/stateMachine: FINISH action ends session immediately and locks state", () => {
  let st = createExamState("epicWords", [{ topic: "pipes", prompt: "p", answer: 4 }]);
  st = reduceExam(st, { type: "FINISH" });
  assert.equal(st.status, "finished");
  const after = reduceExam(st, { type: "ANSWER", isCorrect: true, given: "4" });
  assert.equal(after, st);
});

test("exam/stateMachine: epicMiis mode supports skipping and +1/0 scoring", () => {
  let st = createExamState("epicMiis", [
    { topic: "miis_spec", prompt: "2 + 3 * 4", answer: 20 },
    { topic: "miis_spec", prompt: "2 _ 3 + 4", answer: 27 }
  ]);
  st = reduceExam(st, { type: "SKIP" });
  assert.equal(st.skippedCount, 1);
  assert.equal(st.score, 0);
  st = reduceExam(st, { type: "ANSWER", isCorrect: true, given: "27" });
  assert.equal(st.score, 1);
  assert.equal(st.status, "finished");
});

test("exam/stateMachine: shl Verify mode enforces forward-only no-skip navigation", () => {
  let st = createExamState("shl", [{ topic: "shl_tables", prompt: "t", answer: 25 }]);
  const afterSkip = reduceExam(st, { type: "SKIP" });
  assert.equal(afterSkip.index, 0);
  assert.equal(afterSkip.skippedCount, 0);
});

test("adaptive/elo: sustained wins advance difficulty from 1 to 3", () => {
  let r = DEFAULT_RATING;
  for (let i = 0; i < 20; i++) r = updateRating(r, 3, true);
  assert.equal(chooseDifficulty(r), 3);
});

test("adaptive/elo: expectedScore is 0.5 at equal ratings and monotonic", () => {
  assert.equal(expectedScore(1000, 1000), 0.5);
  assert.ok(expectedScore(1200, 1000) > 0.5);
  assert.ok(expectedScore(800, 1000) < 0.5);
});

test("adaptive/elo: updateRating moves up on pass and down on fail", () => {
  assert.ok(updateRating(DEFAULT_RATING, 2, true) > DEFAULT_RATING);
  assert.ok(updateRating(DEFAULT_RATING, 2, false) < DEFAULT_RATING);
});

test("adaptive/elo: chooseDifficulty selects ZPD level near 70% expected score", () => {
  assert.equal(chooseDifficulty(980), 1);
  assert.equal(chooseDifficulty(1250), 2);
  assert.equal(chooseDifficulty(1550), 3);
});

test("analytics/weakness: saveSession persists and caps history at 30 sessions", () => {
  const mem = createMemoryStorage();
  for (let i = 0; i < 35; i++) saveSession(mem, { id: i }, { arithmetic: 1000 + i });
  const hist = loadHistory(mem);
  assert.equal(hist.sessions.length, 30);
  assert.equal(hist.sessions[0].id, 34);
  assert.equal(hist.ratings.arithmetic, 1034);
});

test("analytics/weakness: analyzeTopics sorts weakest accuracy then slowest avgTime", () => {
  const stats = analyzeTopics([
    { topic: "pipes", correct: false, timeSec: 40 },
    { topic: "pipes", correct: true, timeSec: 20 },
    { topic: "series", correct: true, timeSec: 12 },
    { topic: "series", correct: false, timeSec: 8 },
    { topic: "arithmetic", correct: true, timeSec: 3 }
  ]);
  assert.equal(stats[0].topic, "pipes"); // 50%, avg 30s
  assert.equal(stats[1].topic, "series"); // 50%, avg 10s
  assert.equal(stats[2].topic, "arithmetic"); // 100%
});
