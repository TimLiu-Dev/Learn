// Checks every lesson: labs, quizzes, links and anchors.
// Run from the FDE folder:  node tools/check-course.mjs [lesson number]
import fs from "node:fs";
import path from "node:path";
import { fileURLToPath } from "node:url";

const root = path.resolve(path.dirname(fileURLToPath(import.meta.url)), "..");
const only = process.argv[2];
const read = (file) => fs.readFileSync(path.join(root, file), "utf8");
const htmlIn = (dir) => fs.readdirSync(path.join(root, dir)).filter((f) => f.endsWith(".html")).sort().map((f) => `${dir}/${f}`);

const lessons = htmlIn("lessons");
const pages = [...lessons, ...htmlIn("reference"), ...htmlIn("projects"), "master-plan.html"];
const problems = [];
const report = (file, message) => problems.push(`${file}: ${message}`);

// Raw Markdown backticks in HTML prose (outside script/style/pre/code)
for (const page of pages) {
  const body = read(page)
    .replace(/<script[\s\S]*?<\/script>/g, "")
    .replace(/<style[\s\S]*?<\/style>/g, "")
    .replace(/<pre[\s\S]*?<\/pre>/g, "")
    .replace(/<code[\s\S]*?<\/code>/g, "");
  const rawTicks = [...body.matchAll(/`[^`]+`/g)].map((m) => m[0]);
  if (rawTicks.length) report(page, `raw Markdown backticks in HTML prose: ${rawTicks.join(", ")}`);
}

// Links and anchors
const idsOf = (file) => new Set([...fs.readFileSync(file, "utf8").matchAll(/\sid="([^"]+)"/g)].map((m) => m[1]));
for (const page of pages) {
  for (const [, url] of read(page).matchAll(/(?:href|src)="([^"]+)"/g)) {
    if (/^(https?:|mailto:|data:)/.test(url) || url.includes("${")) continue;
    if (/\.md(?:#|$)/.test(url)) report(page, `raw Markdown link in HTML (use rendered HTML guide): ${url}`);
    const [target, anchor] = url.split("#");
    const file = target ? path.resolve(root, path.dirname(page), target.split("?")[0]) : path.join(root, page);
    if (!fs.existsSync(file)) report(page, `broken link ${url}`);
    else if (anchor && file.endsWith(".html") && !idsOf(file).has(anchor) && anchor !== "real-practice") report(page, `missing anchor ${url}`);
  }
}

// The lab engine's own runner, so results match the browser
const engineWindow = {};
const engineDocument = { addEventListener() {}, querySelectorAll: () => [] };
new Function("window", "document", read("assets/code-lab.js").replace("window.FDECodeLabs = {", "window.run = runJavaScriptLab; window.FDECodeLabs = {"))(engineWindow, engineDocument);

let labs = 0, questions = 0, correctIsLongest = 0;
for (const page of lessons) {
  const id = path.basename(page).slice(0, 4);
  if (only && id !== only) continue;
  const html = read(page);
  const h2Nums = [...html.matchAll(/<h2[^>]*>([\s\S]*?)<\/h2>/g)]
    .map((m) => m[1].replace(/<[^>]+>/g, "").trim().match(/^(\d+)\./)?.[1])
    .filter(Boolean);
  const expectedH2 = h2Nums.map((_, i) => String(i + 1));
  if (h2Nums.length > 0 && JSON.stringify(h2Nums) !== JSON.stringify(expectedH2)) {
    report(page, `broken h2 section numbering: ${h2Nums.join(", ")}`);
  }
  if (!/glossary\.html#/.test(html)) {
    report(page, "missing glossary reference link (../reference/glossary.html#...)");
  }
  const foundLabs = {}, foundQuizzes = {};
  let targets;
  const lessonWindow = {
    FDECodeLabs: { register: (key, value) => { foundLabs[key] = value; } },
    FDEQuizzes: { register: (key, value) => { foundQuizzes[key] = value; } },
    FDECourseProgress: { registerLessonTargets: (...args) => { targets = args; } }
  };
  for (const [, code] of html.matchAll(/<script(?![^>]*src)[^>]*>([\s\S]*?)<\/script>/g)) {
    try { new Function("window", "document", code)(lessonWindow, engineDocument); } catch (e) { report(page, `script error: ${e.message}`); }
  }
  const mounted = (attr) => [...html.matchAll(new RegExp(`${attr}="([^"]+)"`, "g"))].map((m) => m[1]);
  for (const [attr, found] of [["data-lab-id", foundLabs], ["data-quiz-id", foundQuizzes]]) {
    for (const key of mounted(attr)) if (!found[key]) report(page, `${key} is on the page but not registered`);
    for (const key of Object.keys(found)) if (!mounted(attr).includes(key)) report(page, `${key} is registered but not on the page`);
  }
  const items = Object.values(foundQuizzes).flatMap((q) => q.items);
  const expected = [id, Object.keys(foundLabs).length, items.length];
  if (JSON.stringify(targets) !== JSON.stringify(expected)) report(page, `registerLessonTargets is ${JSON.stringify(targets)}, expected ${JSON.stringify(expected)}`);

  for (const [key, lab] of Object.entries(foundLabs)) {
    labs++;
    if (lab.lessonId !== id) report(page, `${key} has lessonId ${lab.lessonId}`);
    if (lab.tests.length < 3) report(page, `${key} has only ${lab.tests.length} check(s)`);
    if (!lab.solutionExplanationHtml || !lab.solutionExplanationHtml.trim()) report(page, `${key} is missing solutionExplanationHtml`);
    if (!Array.isArray(lab.hints) || lab.hints.length < 3) report(page, `${key} has fewer than 3 hints (${lab.hints?.length || 0})`);
    const solved = await engineWindow.run(lab.solutionCode, lab.exportNames, lab.tests);
    for (const r of solved.results) if (!r.passed) report(page, `${key} reference answer fails "${r.name}": ${r.error}`);
    const start = await engineWindow.run(lab.starterCode, lab.exportNames, lab.tests);
    if (start.results.every((r) => r.passed)) report(page, `${key} starter already passes`);
  }
  for (const item of items) {
    questions++;
    const words = item.options.map((o) => o.trim().split(/\s+/).length);
    const chars = item.options.map((o) => o.length);
    if (item.options.length !== item.optionFeedback.length) report(page, `${item.id} feedback count differs from options`);
    if (!(item.correctIndex in item.options)) report(page, `${item.id} correctIndex is out of range`);
    if (new Set(words).size > 1) report(page, `${item.id} option word counts ${words.join("/")}`);
    if (Math.max(...chars) - Math.min(...chars) > 30) report(page, `${item.id} option lengths ${chars.join("/")}`);
    if (chars[item.correctIndex] === Math.max(...chars)) correctIsLongest++;
    if (/\b(option|answer|choice) [A-D]\b/i.test([item.summary, ...item.optionFeedback].join(" "))) report(page, `${item.id} names an option by letter, but options are shuffled`);
  }
}

console.log(problems.join("\n"));
console.log(`\n${labs} labs, ${questions} questions (correct option is the longest in ${correctIsLongest}), ${problems.length} problem(s)`);
process.exit(problems.length ? 1 : 0);
