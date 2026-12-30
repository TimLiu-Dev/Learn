// Opens every page in headless Chrome at phone width. Runs each lab twice: the starter must fail, the answer must pass.
// Answers the quiz, and checks fair options, links between pages, errors and page width.
//   node tools/check-in-browser.mjs [0007 ...]
import { spawn } from "node:child_process";
import fs from "node:fs";
import os from "node:os";
import path from "node:path";
import { fileURLToPath, pathToFileURL } from "node:url";

const root = path.resolve(path.dirname(fileURLToPath(import.meta.url)), "..");
const CHROME = process.env.CHROME ?? "/Applications/Google Chrome.app/Contents/MacOS/Google Chrome";
const chosen = process.argv.slice(2);
const planned = fs.readFileSync(path.join(root, "assets/course-map.js"), "utf8");
const lessons = fs.readdirSync(path.join(root, "lessons")).filter((f) => planned.includes(`"${f}"`) && (!chosen.length || chosen.includes(f.split("-")[0]))).sort().map((f) => `lessons/${f}`);
const pages = chosen.length ? lessons : [...lessons, "master-plan.html", ...fs.readdirSync(path.join(root, "reference")).filter((f) => f.endsWith(".html")).map((f) => `reference/${f}`)];

const profile = fs.mkdtempSync(path.join(os.tmpdir(), "local-llm-check-"));
const chrome = spawn(CHROME, ["--headless=new", "--remote-debugging-port=0", `--user-data-dir=${profile}`, "--no-first-run", "about:blank"], { stdio: ["ignore", "ignore", "pipe"] });
const endpoint = await new Promise((resolve) => { let log = ""; chrome.stderr.on("data", (d) => { log += d; const m = log.match(/ws:\/\/\S+/); if (m) resolve(m[0]); }); });
const socket = new WebSocket(endpoint);
await new Promise((resolve) => { socket.onopen = resolve; });
let last = 0;
const waiting = new Map(), errors = new Map();
socket.onmessage = ({ data }) => {
  const m = JSON.parse(data);
  if (m.id) { waiting.get(m.id)?.(m); waiting.delete(m.id); }
  if (m.method === "Runtime.exceptionThrown") errors.get(m.sessionId)?.push(m.params.exceptionDetails.exception?.description ?? m.params.exceptionDetails.text);
};
const send = (method, params = {}, sessionId) => new Promise((resolve) => { const id = ++last; waiting.set(id, resolve); socket.send(JSON.stringify({ id, method, params, sessionId })); });

const visit = `(async () => {
  const found = [];
  const until = async (test, ms) => { const end = Date.now() + ms; while (!test()) { if (Date.now() > end) return false; await new Promise((r) => setTimeout(r, 50)); } return true; };
  if (document.documentElement.scrollWidth > window.innerWidth + 1) found.push("wider than the phone screen: " + document.documentElement.scrollWidth);
  for (const lab of document.querySelectorAll(".lab")) {
    lab.querySelector("button.main").click();
    await until(() => !/^(Running|Run the)/.test(lab.querySelector(".output").textContent), 45000);
    if (lab.querySelector(".output").textContent.includes("All checks pass.")) found.push(lab.id + ": the starting code already passes");
    lab.querySelector("textarea").value = lab.querySelector("script.solution").textContent.replace(/^\\n/, "");
    lab.querySelector("button.main").click();
    const output = lab.querySelector(".output");
    if (!(await until(() => !/^(Running|Run the)/.test(output.textContent), 45000)) || !output.textContent.includes("All checks pass.")) found.push(lab.id + ": " + output.textContent.slice(0, 300));
  }
  const quiz = document.querySelector(".quiz script");
  for (const [n, q] of (quiz ? JSON.parse(quiz.textContent) : []).entries()) {
    const words = new Set(q.options.map((o) => o.trim().split(/\\s+/).length));
    if (words.size > 1) found.push("question " + (n + 1) + ": options have different word counts: " + q.options.map((o) => o.trim().split(/\\s+/).length));
    if (q.why.length !== q.options.length || !(q.answer in q.options)) found.push("question " + (n + 1) + ": answer or reasons do not match the options");
  }
  for (const box of document.querySelectorAll(".quiz fieldset")) for (const b of [...box.querySelectorAll(".option")]) if (!b.querySelector(".why")) b.click();
  const status = document.querySelector(".status");
  if (status) {
    const title = window.COURSE.lessons[document.body.dataset.lesson].title;
    if (document.querySelector("h1").textContent.trim() !== title) found.push("the h1 is not the title in course-map.js: " + title);
    if (!document.querySelector(".source a")) found.push("no source to read next");
    if (!document.querySelector(".quiz")) found.push("no quiz");
  }
  if (status) {
    if (/undefined|NaN/.test(document.querySelector("main").innerText.replace(/\\bundefined\\b(?= (function|name|variable|behaviou?r))/g, ""))) found.push("undefined or NaN in the text");
    status.querySelector("input").click();
    if (!/Next review/.test(document.querySelector(".status").textContent)) found.push("the lesson does not become complete: " + document.querySelector(".status").textContent);
  }
  return found;
})()`;

let bad = 0;
const queue = [...pages];
const tab = async () => {
  while (queue.length) {
    const page = queue.shift();
    const { result: { browserContextId } } = await send("Target.createBrowserContext");
    const { result: { targetId } } = await send("Target.createTarget", { url: "about:blank", browserContextId });
    const { result: { sessionId } } = await send("Target.attachToTarget", { targetId, flatten: true });
    errors.set(sessionId, []);
    await send("Runtime.enable", {}, sessionId);
    await send("Page.enable", {}, sessionId);
    await send("Emulation.setDeviceMetricsOverride", { width: 390, height: 844, deviceScaleFactor: 2, mobile: true }, sessionId);
    await send("Page.navigate", { url: pathToFileURL(path.join(root, page)).href }, sessionId);
    await new Promise((r) => setTimeout(r, 700));
    const { result } = await send("Runtime.evaluate", { expression: visit, awaitPromise: true, returnByValue: true }, sessionId);
    const value = result.result?.value;
    const links = (await send("Runtime.evaluate", { expression: "[...document.querySelectorAll('a[href]')].map((a) => a.href).filter((h) => h.startsWith('file:'))", returnByValue: true }, sessionId)).result.result.value;
    const missing = [...new Set(links)].filter((h) => !fs.existsSync(fileURLToPath(h.split("#")[0]))).map((h) => `broken link: ${h}`);
    const found = [...missing, ...(Array.isArray(value) ? value : [JSON.stringify(result).slice(0, 600)]), ...errors.get(sessionId)];
    if (found.length) { bad++; console.log(`${page}\n  ${found.join("\n  ")}`); }
    await send("Target.closeTarget", { targetId });
  }
};
await Promise.all(Array.from({ length: 5 }, tab));
console.log(`${pages.length} page(s) opened, ${bad} with problems`);
chrome.kill();
await new Promise((r) => chrome.on("exit", r));
try { fs.rmSync(profile, { recursive: true, force: true, maxRetries: 10, retryDelay: 200 }); } catch { /* Chrome still writes; macOS cleans its temporary folder */ }
process.exit(bad ? 1 : 0);
