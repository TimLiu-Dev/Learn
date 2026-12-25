// Tests lessons in real Chrome. Usage: node tools/check.mjs [0001 0002 ...] [--links] [--shots folder]
// Without numbers it checks every lesson file that exists, the master plan and the review page.
import { spawn } from "node:child_process";
import { existsSync, mkdirSync, mkdtempSync, readFileSync, readdirSync, rmSync, writeFileSync } from "node:fs";
import { tmpdir } from "node:os";
import { dirname, join, resolve } from "node:path";
import { fileURLToPath, pathToFileURL } from "node:url";

const root = resolve(dirname(fileURLToPath(import.meta.url)), "..");
const args = process.argv.slice(2);
const shots = args.includes("--shots") ? resolve(args[args.indexOf("--shots") + 1]) : null;
const wanted = args.filter((a) => /^\d{4}$/.test(a));
const lessons = readdirSync(join(root, "lessons")).filter((f) => f.endsWith(".html") && (!wanted.length || wanted.includes(f.slice(0, 4)))).map((f) => "lessons/" + f);
const others = wanted.length ? [] : ["master-plan.html", ...readdirSync(join(root, "reference")).map((f) => "reference/" + f)];
const sleep = (ms) => new Promise((r) => setTimeout(r, ms));
let problems = 0;
const report = (page, list) => { problems += list.length; console.log(list.length ? `BAD  ${page}\n` + list.map((p) => "       " + p).join("\n") : `ok   ${page}`); };

// ---------------------------------------------------------------- Chrome
const profile = mkdtempSync(join(tmpdir(), "course-check-"));
const chrome = spawn(process.env.CHROME || "/Applications/Google Chrome.app/Contents/MacOS/Google Chrome",
  ["--headless=new", "--remote-debugging-port=0", "--user-data-dir=" + profile, "--no-first-run", "about:blank"], { stdio: "ignore" });
const portFile = join(profile, "DevToolsActivePort");
for (let i = 0; i < 100 && !existsSync(portFile); i++) await sleep(100);
await sleep(100);
const port = readFileSync(portFile, "utf8").split("\n")[0];

async function openTab() {
  const target = await (await fetch(`http://127.0.0.1:${port}/json/new?about:blank`, { method: "PUT" })).json();
  const ws = new WebSocket(target.webSocketDebuggerUrl);
  await new Promise((r) => (ws.onopen = r));
  let id = 0, loaded = null;
  const waiting = new Map(), errors = [];
  ws.onmessage = (e) => {
    const m = JSON.parse(e.data);
    if (m.id) { waiting.get(m.id)(m); waiting.delete(m.id); }
    else if (m.method === "Page.loadEventFired" && loaded) loaded();
    else if (m.method === "Runtime.exceptionThrown") errors.push("page error: " + (m.params.exceptionDetails.exception?.description || m.params.exceptionDetails.text));
    else if (m.method === "Log.entryAdded" && m.params.entry.level === "error") errors.push(`browser: ${m.params.entry.text} ${m.params.entry.url || ""}`);
  };
  const cmd = (method, params = {}) => new Promise((r) => { waiting.set(++id, r); ws.send(JSON.stringify({ id, method, params })); });
  await Promise.all(["Page.enable", "Runtime.enable", "Log.enable"].map((m) => cmd(m)));
  return {
    errors, cmd,
    go: async (page) => { const done = new Promise((r) => (loaded = r)); await cmd("Page.navigate", { url: pathToFileURL(join(root, page)).href }); await done; },
    js: async (fn, ...params) => {
      const r = await cmd("Runtime.evaluate", { expression: `(${fn})(...${JSON.stringify(params)})`, awaitPromise: true, returnByValue: true });
      if (r.result.exceptionDetails) throw new Error(r.result.exceptionDetails.exception?.description || r.result.exceptionDetails.text);
      return r.result.result.value;
    },
    close: () => { ws.close(); return fetch(`http://127.0.0.1:${port}/json/close/${target.id}`); }
  };
}

// ---------------------------------------------------------------- runs inside the page
async function testLesson() {
  const bad = [], wait = (ms) => new Promise((r) => setTimeout(r, ms));
  window.confirm = () => true;
  const { labs, decisions, questions } = Course.registry;
  const number = document.body.dataset.lesson;
  const need = (ok, text) => { if (!ok) bad.push(text); };
  need(labs.length + decisions.length >= 2, "needs at least two tasks (labs or decisions)");
  need(labs.length >= 1, "needs at least one code lab");
  need(questions.length >= 6, `has ${questions.length} quiz questions, needs 6`);
  for (const id of ["quiz", "real", "recall"]) need(document.getElementById(id), `section #${id} is missing`);
  need((window.CARDS || {})[number]?.length >= 4, `assets/cards/${number}.js needs at least 4 cards`);
  if (number !== "0001") need(document.querySelectorAll("[data-recall] details").length === 3, "the warm-up does not show three cards of earlier lessons");
  const ids = [...document.querySelectorAll("[id]")].map((n) => n.id);
  need(new Set(ids).size === ids.length, "duplicate id: " + ids.filter((x, i) => ids.indexOf(x) !== i));

  const run = async (lab, code) => {
    const box = document.getElementById(lab.id), editor = box.querySelector("textarea"), button = box.querySelector(".btn.primary");
    editor.value = code; button.click();
    while (button.disabled) await wait(20);
    return { status: box.querySelector(".status").textContent, output: box.querySelector(".output").textContent };
  };
  for (const lab of labs) {
    need(lab.hints.length >= 2, `${lab.id}: needs at least two hints`);
    need(lab.checks.length >= 2, `${lab.id}: needs at least two checks`);
    const start = await run(lab, lab.starter);
    need(start.status === "Not yet", `${lab.id}: the starter code already passes`);
    need(!start.output.includes("STOP"), `${lab.id}: the starter code stops with an error: ${start.output.slice(0, 200)}`);
    const empty = await run(lab, lab.text ? "" : lab.starter.replace(/\{[\s\S]*\}/, "{}"));
    need(empty.status === "Not yet", `${lab.id}: an empty answer passes`);
    const answer = await run(lab, lab.answer);
    need(answer.status === "Answer works, not counted", `${lab.id}: the final answer fails: ${answer.output.slice(0, 500)}`);
  }
  for (const d of decisions) {
    const box = document.getElementById(d.id), selects = [...box.querySelectorAll("select")];
    need(d.items.length >= 5, `${d.id}: needs at least five items`);
    d.items.forEach((item) => need(d.choices.includes(item.answer) && item.why, `${d.id}: bad answer or no reason: ${item.text}`));
    need(d.choices.every((c) => d.items.some((i) => i.answer === c)), `${d.id}: a choice is never correct`);
    selects.forEach((s, i) => { s.value = d.items[i].answer; });
    box.querySelector(".btn.primary").click();
    need(box.querySelector(".status").textContent === "Passed", `${d.id}: the correct answers do not pass`);
  }
  let longest = 0;
  questions.forEach((q) => {
    const words = q.options.map((o) => o.text.trim().split(/\s+/).length), size = q.options.map((o) => o.text.length);
    need(q.options.length === 4 && q.options.filter((o) => o.right).length === 1, `${q.id}: needs four options and one correct`);
    need(new Set(words).size === 1, `${q.id}: options have different word counts: ${words}`);
    need(q.options.every((o) => o.why), `${q.id}: an option has no explanation`);
    need(!q.options.some((o) => /\b(option|answer) [A-D]\b/.test(o.why)), `${q.id}: refers to an option by letter`);
    if (size[q.options.findIndex((o) => o.right)] === Math.max(...size)) longest++;
  });
  need(longest <= Math.ceil(questions.length / 2), `the correct option is the longest in ${longest} of ${questions.length} questions, which gives it away`);
  return bad;
}
function links() { return [...document.querySelectorAll("a[href]")].map((a) => a.href); }
function wide() { return document.documentElement.scrollWidth - document.documentElement.clientWidth; }

// ---------------------------------------------------------------- run, six pages at a time
const external = new Map();
async function checkPage(page) {
  const tab = await openTab(), bad = [];
  try {
    await tab.go(page);
    if (page.startsWith("lessons/")) bad.push(...await tab.js(testLesson.toString()));
    await tab.js("() => localStorage.clear()");
    for (const href of await tab.js(links.toString())) {
      const url = new URL(href);
      if (url.protocol === "file:") {
        const file = fileURLToPath(url.origin === "null" ? "file://" + url.pathname : url);
        if (!existsSync(file)) bad.push("missing file: " + file.replace(root + "/", ""));
        else if (url.hash && file.endsWith(".html") && !readFileSync(file, "utf8").includes(`id="${url.hash.slice(1)}"`)) bad.push("missing anchor: " + href);
      } else if (!/^(localhost|127\.)/.test(url.hostname)) external.set(url.href.split("#")[0], page);
    }
    await tab.cmd("Emulation.setDeviceMetricsOverride", { width: 390, height: 844, deviceScaleFactor: 1, mobile: true });
    await sleep(100);
    const extra = await tab.js(wide.toString());
    if (extra > 0) bad.push(`wider than a phone by ${extra} px`);
    if (shots) {
      mkdirSync(shots, { recursive: true });
      await tab.cmd("Emulation.setDeviceMetricsOverride", { width: 1200, height: 900, deviceScaleFactor: 1, mobile: false });
      await tab.go(page);
      const shot = await tab.cmd("Page.captureScreenshot", { captureBeyondViewport: true, clip: { x: 0, y: 0, width: 1200, height: Math.min(9000, await tab.js("() => document.documentElement.scrollHeight")), scale: 0.6 } });
      writeFileSync(join(shots, page.replace(/.*\//, "").replace(".html", ".png")), Buffer.from(shot.result.data, "base64"));
    }
  } catch (error) { bad.push("check stopped: " + error.message); }
  report(page, [...bad, ...tab.errors]);
  await tab.close();
}
const queue = [...lessons, ...others];
await Promise.all(Array.from({ length: 6 }, async () => { while (queue.length) await checkPage(queue.shift()); }));

if (args.includes("--links")) {
  const urls = [...external.keys()], dead = [];
  await Promise.all(Array.from({ length: 20 }, async () => {
    while (urls.length) {
      const url = urls.shift();
      try {
        const r = await fetch(url, { headers: { "User-Agent": "Mozilla/5.0" }, signal: AbortSignal.timeout(20000) });
        if (!r.ok) dead.push(`${r.status} ${url} (${external.get(url)})`);
      } catch (e) { dead.push(`${e.cause?.code || e.name} ${url} (${external.get(url)})`); }
    }
  }));
  report(`${external.size} external links`, dead);
}
chrome.kill();
await new Promise((r) => chrome.once("exit", r));
rmSync(profile, { recursive: true, force: true, maxRetries: 5 });
console.log(problems ? `\n${problems} problem(s)` : "\nAll good");
process.exit(problems ? 1 : 0);
