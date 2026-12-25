// Writes the top bar, the line above the title, the footer links and the script tags of every lesson,
// and the lesson tables of the master plan. The study order lives only here.
// After adding or moving a lesson, run:  node tools/build-nav.mjs
import fs from "node:fs";
import path from "node:path";
import { fileURLToPath } from "node:url";

const root = path.resolve(path.dirname(fileURLToPath(import.meta.url)), "..");
const PROJECT_1 = { title: "Project 1: Order import", href: "aegisops/README.md", text: "Milestones M1 to M4. Prove that no order is lost, whatever the customer's system does." };
const PROJECT_3 = { title: "Project 3: One real user", href: "projects/real-user-project.html", text: "Find a person with a problem, agree on a scope, deliver a small tool, watch them use it, and hand it over." };

const parts = [
  { stage: 1, title: "The job, and the language", weeks: "3 weeks", units: ["0000", "0040", "0001", "0002", "0003", "0004"] },
  { stage: 1, title: "Data that arrives broken", weeks: "3 weeks", units: ["0005", "0006", "0007", "0008", "0009"] },
  { stage: 1, title: "Inside the customer's company", weeks: "2 weeks", units: ["0010", "0011", "0012"], project: PROJECT_1 },
  { stage: 1, title: "Answers from documents", weeks: "4 weeks", units: ["0041", "0013", "0014", "0015", "0016", "0017", "0042"] },
  { stage: 1, title: "Agents, tools and tests", weeks: "3 weeks", units: ["0018", "0031", "0032", "0019", "0043"] },
  { stage: 1, title: "Project 2: AegisOps Core", weeks: "3 weeks", units: ["0020", "0021"] },
  { stage: 1, title: "A real user, and the job search", weeks: "4 weeks, then continuously", units: ["0044"], projectFirst: PROJECT_3 },
  { stage: 2, title: "Data and permissions", weeks: "3 weeks", units: ["0022", "0023", "0024", "0025", "0026", "0027"] },
  { stage: 2, title: "Running it", weeks: "2 weeks", units: ["0028", "0029", "0030", "0033"] },
  { stage: 2, title: "Quality and handover", weeks: "2 weeks", units: ["0034", "0035", "0036"] },
  { stage: 2, title: "Project 4: AegisOps Enterprise", weeks: "5 weeks", units: ["0038", "0039", "0037"] }
];
const skills = {
  "Working with people": { "Discovery and scope": "0001,0002", "The job and its interviews": "0000,0044,0037", "Handover and sign-off": "0036", "From one customer to many": "0022" },
  "Code": { "Python": "0040", "TypeScript and React": "0042", "Timed coding": "0004", "Working with coding agents": "0043" },
  "Data": { "Webhooks, retries and sync": "0005,0006,0007", "SQL and PostgreSQL": "0008,0009", "Matching records": "0023", "Safe reports from a model": "0024" },
  "Inside the customer's company": { "One backend, many customers": "0003", "Networks and TLS": "0010", "Login and permissions": "0011,0025,0026", "Containers and clusters": "0012,0028", "Private data": "0027" },
  "Applied AI": { "First call and tool loop": "0041", "Reading documents": "0013,0014", "Search": "0015", "Reliable answers": "0016,0017", "Agents, approvals and MCP": "0018,0031,0032,0033" },
  "Quality and operation": { "Error analysis and test questions": "0019", "Search metrics and model judges": "0034", "Attacks and release checks": "0035", "Logs and traces": "0029", "Your own model server": "0030", "Projects": "0020,0021,0038,0039" }
};
const whenNeeded = new Set(["0030", "0033"]);

const files = Object.fromEntries(fs.readdirSync(path.join(root, "lessons")).filter((f) => /^\d{4}-.*\.html$/.test(f)).map((f) => [f.slice(0, 4), f]));
const order = parts.flatMap((part) => part.units);
const unplanned = Object.keys(files).filter((id) => !order.includes(id));
if (unplanned.length || new Set(order).size !== order.length) throw new Error(`Not in the order exactly once: ${unplanned}`);

const pages = Object.fromEntries(order.map((id) => [id, fs.readFileSync(path.join(root, "lessons", files[id]), "utf8")]));
const find = (id, pattern) => pages[id].match(pattern)?.[1].replace(/\s+/g, " ").trim() ?? "";
const title = (id) => find(id, /<h1[^>]*>([\s\S]*?)<\/h1>/);
const win = (id) => find(id, /<strong>Tangible Win:<\/strong>([\s\S]*?)<\/span>/);
const time = (id) => find(id, /<strong>Estimated Time:<\/strong>([\s\S]*?)<\/span>/);

const replaceOnce = (id, html, pattern, text) => {
  if ((html.match(new RegExp(pattern.source, "g")) ?? []).length !== 1) throw new Error(`${id}: ${pattern} must match once`);
  return html.replace(pattern, () => text);
};

order.forEach((id, index) => {
  const part = parts.find((p) => p.units.includes(id));
  const link = (other, text) => `<a href="./${files[other]}">${text}</a>`;
  const before = order[index - 1];
  const after = order[index + 1];
  const project = parts.find((p) => p.projectFirst && [id, after].includes(p.units[0]))?.projectFirst;
  const projectLink = project && ((text) => `<a href="../${project.href}">${text}</a>`);
  let html = pages[id];
  html = replaceOnce(id, html, /<nav class="course-topbar"[\s\S]*?<\/nav>/, `<nav class="course-topbar" aria-label="Course navigation">
    <div class="topbar-inner">
      <a class="topbar-brand" href="../master-plan.html">
        <span class="topbar-badge">Step ${index + 1} of ${order.length} · Stage ${part.stage}</span>
        <span>Forward Deployed Engineer</span>
      </a>
      <div class="topbar-links">
        <a href="../master-plan.html">Master Plan</a>
        <a href="../reference/glossary.html">Glossary</a>
        <a href="../reference/android-to-fde-bridge.html">Android Bridge</a>
      </div>
      <div class="topbar-progress" data-lesson-progress="${id}" title="Completed labs and quizzes in lesson ${id}">
        <span class="progress-dot"></span>
        <span class="progress-label">Labs 0/2 · Quiz 0/4</span>
      </div>
    </div>
  </nav>`);
  html = replaceOnce(id, html, /<p class="doc-eyebrow">[\s\S]*?<\/p>/, `<p class="doc-eyebrow">Stage ${part.stage} · ${part.title} · Lesson ${id}${whenNeeded.has(id) ? " · Learn it when a job needs it" : ""}</p>`);
  html = replaceOnce(id, html, /<div class="nav-footer-links">[\s\S]*?<\/div>/, `<div class="nav-footer-links">
        ${projectLink && part.projectFirst ? projectLink(`&larr; ${project.title}`) : before ? link(before, `&larr; ${title(before)}`) : ""}
        <a href="../master-plan.html">Master Plan</a>
        ${projectLink && !part.projectFirst ? projectLink(`Next: ${project.title} &rarr;`) : after ? link(after, `Next: ${title(after)} &rarr;`) : ""}
      </div>`);
  html = html.replace(/ *<script src="\.\.\/assets\/practice-map\.js"><\/script>\n/, "");
  html = replaceOnce(id, html, / *<script src="\.\.\/assets\/course-shell\.js"><\/script>/, `  <script src="../assets/practice-map.js"></script>\n  <script src="../assets/course-shell.js"></script>`);
  fs.writeFileSync(path.join(root, "lessons", files[id]), html);
});

const projectRow = (project) => `
          <tr><td>Project</td><td><a class="lesson-row-link" href="./${project.href}">${project.title}</a></td><td>${project.text}</td><td></td><td><span class="badge badge-capstone">Project</span></td></tr>`;
const row = (id) => `
          <tr><td>${order.indexOf(id) + 1}</td><td><a class="lesson-row-link" data-lesson-row="${id}" href="./lessons/${files[id]}">${title(id)}</a>${whenNeeded.has(id) ? "<br><small>Learn it when a job needs it</small>" : ""}</td><td>${win(id)}</td><td>${time(id)}</td><td><span class="badge badge-planned" data-master-lesson-status="${id}">Not started</span></td></tr>`;
const table = (part, index) => `
      <div class="phase-block" id="part-${index + 1}">
        <div class="phase-head"><h3>${index + 1}. ${part.title}</h3><span class="phase-tag">${part.weeks}</span></div>
        <div class="table-wrap"><table>
          <thead><tr><th style="width:7%">Step</th><th style="width:33%">Lesson</th><th style="width:32%">What you can do afterwards</th><th style="width:13%">Time</th><th style="width:15%">Status</th></tr></thead>
          <tbody>${part.projectFirst ? projectRow(part.projectFirst) : ""}${part.units.map(row).join("")}${part.project ? projectRow(part.project) : ""}
          </tbody>
        </table></div>
      </div>`;

const planFile = path.join(root, "master-plan.html");
let plan = fs.readFileSync(planFile, "utf8");
for (const stage of [1, 2]) {
  const html = parts.map((part, index) => (part.stage === stage ? table(part, index) : "")).join("");
  plan = replaceOnce("master-plan", plan, new RegExp(`<!-- stage-${stage} -->[\\s\\S]*?<!-- /stage-${stage} -->`), `<!-- stage-${stage} -->${html}\n      <!-- /stage-${stage} -->`);
}
const skillHtml = Object.entries(skills).map(([branch, nodes]) => `
        <div class="skill-branch">
          <div class="skill-branch-head"><h3>${branch}</h3></div>
          <div class="skill-node-list">${Object.entries(nodes).map(([name, ids]) => `
            <a class="skill-node" href="./lessons/${files[ids.slice(0, 4)]}" data-skill-lessons="${ids}"><span class="skill-node-title">${name}</span><span class="skill-node-meta">${ids.replaceAll(",", ", ")}</span></a>`).join("")}
          </div>
        </div>`).join("");
const taught = Object.values(skills).flatMap((nodes) => Object.values(nodes)).join(",").split(",").sort().join();
if (taught !== [...order].sort().join()) throw new Error("Each lesson must appear exactly once in the skills list");
plan = replaceOnce("master-plan", plan, /<!-- skills -->[\s\S]*?<!-- \/skills -->/, `<!-- skills -->${skillHtml}\n        <!-- /skills -->`);
fs.writeFileSync(planFile, plan);
console.log(`${order.length} lessons and the master plan updated`);
