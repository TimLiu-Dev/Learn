#!/usr/bin/env node
/* Verifies lesson/reference/master-plan HTML files.
   Usage: node tools/verify-lessons.js <file.html> [more.html ...]
   Checks: JSON configs parse; lab solutions pass all tests; starter code does NOT pass all tests;
   MCQs have exactly one correct option + explanations; drill/mock configs are well formed;
   local href/src links resolve (planned lesson filenames in the manifest count as valid). */
"use strict";
const fs = require("fs");
const path = require("path");

const ROOT = path.resolve(__dirname, "..");
const MANIFEST = [
  "0001-fraction-anchors-and-scaling-in-code.html",
  "0002-percent-chunking-and-sprint-generators.html",
  "0003-number-and-letter-series.html",
  "0004-work-rates-pipes-and-ages.html",
  "0005-relative-speed-and-clock-offsets.html",
  "0006-doubling-traps-and-mixtures.html",
  "0007-lsat-logic-puzzles.html",
  "0008-miis-spec-parsing.html",
  "0009-plain-text-coding-and-trace-tables.html",
  "0010-epic-coding-archetypes.html",
  "0011-ccat-rapid-switching.html",
  "0012-shl-data-tables.html",
  "0013-algorithmic-math-modulo-gcd-combinatorics.html",
  "0014-bayes-and-monte-carlo.html",
  "0015-expected-value-and-speed-discipline.html",
  "0016-capstone-preppulse.html"
].map((f) => path.join(ROOT, "lessons", f));

function deepEqual(a, b, tol) {
  if (typeof a === "number" && typeof b === "number") {
    if (Number.isNaN(a) && Number.isNaN(b)) return true;
    if (tol) return Math.abs(a - b) <= tol;
    return a === b;
  }
  if (a === b) return true;
  if (!a || !b || typeof a !== "object" || typeof b !== "object") return false;
  if (Array.isArray(a) !== Array.isArray(b)) return false;
  const ka = Object.keys(a), kb = Object.keys(b);
  if (ka.length !== kb.length) return false;
  return ka.every((k) => Object.prototype.hasOwnProperty.call(b, k) && deepEqual(a[k], b[k], tol));
}

function load(code, name) {
  const logs = [];
  const c = { log: (...x) => logs.push(x.join(" ")), warn() {}, error() {} };
  return new Function("console", `"use strict";\n${code}\nreturn (typeof ${name} !== "undefined") ? ${name} : undefined;`)(c);
}

function runTests(code, cfg) {
  let fn;
  try { fn = load(code, cfg.functionName); } catch (e) { return { passed: 0, err: e.message }; }
  if (typeof fn !== "function") return { passed: 0, err: "function missing" };
  let passed = 0;
  const fails = [];
  for (const tc of cfg.tests) {
    try {
      const got = fn(...JSON.parse(JSON.stringify(tc.args)));
      if (deepEqual(got, tc.expected, tc.tolerance || 0)) passed++;
      else fails.push(`${tc.name}: got ${JSON.stringify(got)} expected ${JSON.stringify(tc.expected)}`);
    } catch (e) { fails.push(`${tc.name}: threw ${e.message}`); }
  }
  return { passed, fails };
}

let errors = 0, warnings = 0;
const err = (f, m) => { errors++; console.log(`  ERROR [${path.basename(f)}] ${m}`); };
const warn = (f, m) => { warnings++; console.log(`  warn  [${path.basename(f)}] ${m}`); };

const files = process.argv.slice(2);
if (!files.length) { console.log("Usage: node tools/verify-lessons.js <file.html> ..."); process.exit(1); }

for (const rel of files) {
  const f = path.resolve(rel);
  console.log(`Checking ${path.relative(ROOT, f)}`);
  const html = fs.readFileSync(f, "utf8");
  const blocks = [...html.matchAll(/<script type="application\/json" class="([^"]+)"[^>]*>([\s\S]*?)<\/script>/g)];
  const counts = {};
  for (const [, cls, body] of blocks) {
    counts[cls] = (counts[cls] || 0) + 1;
    let cfg;
    try { cfg = JSON.parse(body); } catch (e) { err(f, `${cls} JSON parse: ${e.message}`); continue; }

    if (cls === "lab-config") {
      for (const k of ["id", "functionName", "starterCode", "hints", "solution", "tests"]) if (!(k in cfg)) err(f, `lab missing ${k}`);
      if (!cfg.tests || cfg.tests.length < 4) warn(f, `lab ${cfg.id} has <4 tests`);
      if (!cfg.hints || cfg.hints.length < 3) warn(f, `lab ${cfg.id} has <3 hints`);
      const sol = runTests(cfg.solution, cfg);
      if (sol.err) err(f, `lab ${cfg.id} solution: ${sol.err}`);
      else if (sol.passed !== cfg.tests.length) err(f, `lab ${cfg.id} solution fails: ${sol.fails.join(" | ")}`);
      const st = runTests(cfg.starterCode, cfg);
      if (!st.err && st.passed === cfg.tests.length) err(f, `lab ${cfg.id} starter code already passes every test`);
    } else if (cls === "example-config") {
      try { new Function("console", cfg.code)({ log() {}, warn() {}, error() {} }); }
      catch (e) { err(f, `example throws: ${e.message}`); }
    } else if (cls === "quiz-config") {
      for (const q of cfg.questions || []) {
        const correct = q.options.filter((o) => o.isCorrect).length;
        if (correct !== 1) err(f, `quiz ${q.id} has ${correct} correct options`);
        if (q.options.some((o) => !o.explanation)) err(f, `quiz ${q.id} option missing explanation`);
        const wc = q.options.map((o) => o.text.trim().split(/\s+/).length);
        if (Math.max(...wc) - Math.min(...wc) > 2) warn(f, `quiz ${q.id} option word counts uneven: ${wc.join(",")}`);
        const correctIdx = q.options.findIndex((o) => o.isCorrect);
        q._ci = correctIdx;
      }
      const idxs = (cfg.questions || []).map((q) => q._ci);
      if (idxs.length >= 4 && new Set(idxs).size === 1) warn(f, `quiz correct answer always in position ${idxs[0]}`);
    } else if (cls === "drill-config") {
      for (const it of cfg.items || []) if (typeof it.answer !== "number" || !it.shortcut) err(f, `drill item malformed: ${it.prompt}`);
    } else if (cls === "mock-config") {
      if (cfg.mode !== "sprint") {
        for (const q of cfg.questions || []) {
          if (q.choices) { if (!(q.correctIndex >= 0 && q.correctIndex < q.choices.length)) err(f, `mock correctIndex bad: ${q.prompt}`); }
          else if (typeof q.answer !== "number") err(f, `mock exact answer not numeric: ${q.prompt}`);
        }
      }
    }
  }
  console.log(`  blocks: ${JSON.stringify(counts)}`);

  const dir = path.dirname(f);
  for (const [, ref] of html.matchAll(/(?:href|src)="(\.{1,2}\/[^"#?]+)/g)) {
    const target = path.resolve(dir, ref);
    if (!fs.existsSync(target) && !MANIFEST.includes(target)) err(f, `broken link ${ref}`);
  }

  // Check for leaked draft monologues or stray markdown backticks in HTML prose
  const proseOnly = html.replace(/<script[\s\S]*?<\/script>/g, "").replace(/<pre[\s\S]*?<\/pre>/g, "");
  const strayBackticks = proseOnly.match(/`[^`]+`/g);
  if (strayBackticks) warn(f, `stray markdown backticks in HTML prose: ${strayBackticks.slice(0, 3).join(", ")}`);
  for (const leak of ["Wait:", "Wait—", "verify-lessons", "TODO:", "FIXME:"]) {
    if (html.includes(leak)) err(f, `leaked draft note containing "${leak}"`);
  }
}
console.log(`\n${errors} error(s), ${warnings} warning(s)`);
process.exit(errors ? 1 : 0);
