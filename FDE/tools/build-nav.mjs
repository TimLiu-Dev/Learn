// Writes the top bar, the line above the title, the footer links and the script tags of every lesson,
// and the lesson tables of the master plan. The study order lives only here.
// After adding or moving a lesson, run:  node tools/build-nav.mjs
import fs from "node:fs";
import path from "node:path";
import { fileURLToPath } from "node:url";

const root = path.resolve(path.dirname(fileURLToPath(import.meta.url)), "..");
const PROJECT_1 = { title: "Project 1: Order import", href: "projects/aegisops-guide.html", text: "Milestones M1 to M4. Prove that no order is lost, whatever the customer's system does." };
const PROJECT_3 = { title: "Project 3: One real user", href: "projects/real-user-project.html", text: "Find a person with a problem, agree on a scope, deliver a small tool, watch them use it, and hand it over." };

const parts = [
  { stage: 1, title: "The job, and the language", weeks: "3 to 4 weeks", units: ["0000", "0040", "0001", "0002", "0003", "0059", "0004"] },
  { stage: 1, title: "Data that arrives broken", weeks: "4 weeks", units: ["0005", "0006", "0007", "0008", "0009"] },
  { stage: 1, title: "Inside the customer's company", weeks: "3 weeks", units: ["0010", "0011", "0012", "0045", "0046"], project: PROJECT_1 },
  { stage: 1, title: "Answers from documents", weeks: "4 weeks", units: ["0041", "0013", "0014", "0015", "0016", "0017", "0042"] },
  { stage: 1, title: "Agents, tools and tests", weeks: "3 weeks", units: ["0018", "0031", "0032", "0019", "0043"] },
  { stage: 1, title: "Project 2: AegisOps Core", weeks: "3 weeks", units: ["0020", "0021"] },
  { stage: 1, title: "A real user, and the job search", weeks: "4 weeks, then continuously", units: ["0044"], projectFirst: PROJECT_3 },
  { stage: 2, title: "Data and permissions", weeks: "3 weeks", units: ["0022", "0023", "0024", "0025", "0026", "0027"] },
  { stage: 2, title: "Running it", weeks: "3 weeks", units: ["0028", "0029", "0048", "0030", "0033"] },
  { stage: 2, title: "Quality and handover", weeks: "2 weeks", units: ["0034", "0035", "0047", "0036"] },
  { stage: 2, title: "Project 4: AegisOps Enterprise", weeks: "5 weeks", units: ["0038", "0039", "0037"] },
  { stage: 3, title: "JVM, Spring Boot 4.1 & Full-Stack Bridge", weeks: "parallel or post-Stage 1 (BYO repo)", units: ["0049", "0050", "0051", "0052", "0053"] },
  { stage: 4, title: "On-Device Android AI (Path C-over-A)", weeks: "optional post-Stage 1 branch (BYO repo)", units: ["0054", "0055", "0056", "0057", "0058"] }
];
const skills = {
  "Working with people": { "Discovery and scope": "0001,0002", "The job and its interviews": "0000,0044,0037", "Compliance and ROI/TCO": "0047", "Handover and sign-off": "0036", "From one customer to many": "0022" },
  "Code": { "Python, FastAPI and Pydantic": "0040,0059", "TypeScript, React and Next.js": "0042,0053", "Java 25, Kotlin and Spring Boot 4.1": "0049,0050,0051,0052", "Timed coding": "0004", "Working with coding agents": "0043" },
  "Data": { "Webhooks, retries and sync": "0005,0006,0007", "SQL, Postgres, pooling and migrations": "0008,0009,0045", "Redis caching and queues": "0046", "Matching records": "0023", "Safe reports from a model": "0024" },
  "Inside the customer's company": { "One backend, many customers": "0003", "Networks and TLS": "0010", "Login and permissions": "0011,0025,0026", "Containers and clusters": "0012,0028", "Private data": "0027" },
  "Applied AI": { "First call and tool loop": "0041", "Reading documents": "0013,0014", "Search": "0015", "Reliable answers": "0016,0017", "Agents, approvals and MCP": "0018,0031,0032,0033", "On-device Android AI": "0054,0055,0056,0057,0058" },
  "Quality and operation": { "Error analysis and test questions": "0019", "Search metrics and model judges": "0034", "Attacks and release checks": "0035", "Logs, traces and profiling": "0029,0048", "Your own model server": "0030", "Projects": "0020,0021,0038,0039" }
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
  const stageUnits = parts.filter((p) => p.stage === part.stage).flatMap((p) => p.units);
  const stageIndex = stageUnits.indexOf(id) + 1;
  const stageBadge =
    part.stage === 1
      ? `Stage 1 · Step ${stageIndex} of ${stageUnits.length}`
      : `Stage ${part.stage} · Lesson ${stageIndex} of ${stageUnits.length}`;
  const link = (other, text) => `<a href="./${files[other]}">${text}</a>`;
  const before = order[index - 1];
  const after = order[index + 1];
  const afterPart = after && parts.find((p) => p.units.includes(after));
  const project = parts.find((p) => p.projectFirst && [id, after].includes(p.units[0]))?.projectFirst;
  const projectLink = project && ((text) => `<a href="../${project.href}">${text}</a>`);
  const nextLabel = after
    ? afterPart.stage !== part.stage
      ? `Stage ${afterPart.stage}: ${title(after)} &rarr;`
      : `Next: ${title(after)} &rarr;`
    : "";
  let html = pages[id];
  html = replaceOnce(id, html, /<nav class="course-topbar"[\s\S]*?<\/nav>/, `<nav class="course-topbar" aria-label="Course navigation">
    <div class="topbar-inner">
      <a class="topbar-brand" href="../master-plan.html">
        <span class="topbar-badge">${stageBadge}</span>
        <span>Forward Deployed Engineer</span>
      </a>
      <div class="topbar-links">
        <a href="../master-plan.html">Master Plan</a>
        <a href="../reference/glossary.html">Glossary</a>
        <a href="../reference/android-to-fde-bridge.html">Android Bridge</a>
        <a href="../reference/fde-cli-and-debugging.html">CLI Cheat Sheet</a>
        <a href="../reference/resources.html">Sources</a>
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
        ${part.project && part.units.at(-1) === id ? `<a href="../${part.project.href}">${part.project.title}</a>` : ""}
        ${projectLink && !part.projectFirst ? projectLink(`Next: ${project.title} &rarr;`) : after ? link(after, nextLabel) : ""}
      </div>`);
  html = html.replace(/ *<script src="\.\.\/assets\/practice-map\.js"><\/script>\n/, "");
  html = replaceOnce(id, html, / *<script src="\.\.\/assets\/course-shell\.js"><\/script>/, `  <script src="../assets/practice-map.js"></script>\n  <script src="../assets/course-shell.js"></script>`);
  fs.writeFileSync(path.join(root, "lessons", files[id]), html);
});

const projectRow = (project) => `
          <tr><td>Project</td><td><a class="lesson-row-link" href="./${project.href}">${project.title}</a></td><td>${project.text}</td><td></td><td><span class="badge badge-capstone">Project</span></td></tr>`;
const row = (id) => {
  const part = parts.find((p) => p.units.includes(id));
  const stageUnits = parts.filter((p) => p.stage === part.stage).flatMap((p) => p.units);
  const stepNum = part.stage === 1 ? stageUnits.indexOf(id) + 1 : `S${part.stage}.${stageUnits.indexOf(id) + 1}`;
  return `
          <tr><td>${stepNum}</td><td><a class="lesson-row-link" data-lesson-row="${id}" href="./lessons/${files[id]}">${title(id)}</a>${whenNeeded.has(id) ? "<br><small>Learn it when a job needs it</small>" : ""}</td><td>${win(id)}</td><td>${time(id)}</td><td><span class="badge badge-planned" data-master-lesson-status="${id}">Not started</span></td></tr>`;
};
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
for (const stage of [1, 2, 3, 4]) {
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

// Render browser-friendly HTML companion guides directly from Markdown sources so .md and .html never drift.
const esc = (s) => s.replace(/&(?!(?:amp|lt|gt|quot|rarr|larr|harr|times|le|ge);)/g, "&amp;").replace(/</g, "&lt;").replace(/>/g, "&gt;");
const inlineMd = (text, linkMap = {}) =>
  esc(text)
    .replace(/`([^`]+)`/g, (_, c) => (linkMap[c] ? `<a href="${linkMap[c]}"><code>${c}</code></a>` : `<code>${c}</code>`))
    .replace(/\*\*([^*]+)\*\*/g, "<strong>$1</strong>")
    .replace(/\[([^\]]+)\]\(((?:[^()\s]+|\([^()\s]*\))+)\)/g, (_, label, url) => {
      const mapped = linkMap[url] || url;
      const ext = /^https?:/.test(mapped) ? ' target="_blank" rel="noopener"' : "";
      return `<a href="${mapped}"${ext}>${label}</a>`;
    });

function renderMarkdownGuide({ src, out, badge, eyebrow, activeLink, linkMap = {} }) {
  const md = fs.readFileSync(path.join(root, src), "utf8").replace(/\r\n/g, "\n");
  const lines = md.split("\n");
  let pageTitle = badge;
  let subtitle = "";
  const blocks = [];
  let i = 0;

  while (i < lines.length) {
    const line = lines[i];
    if (!line.trim()) { i++; continue; }
    if (line.startsWith("# ")) {
      pageTitle = line.slice(2).trim();
      i++;
      while (i < lines.length && !lines[i].trim()) i++;
      const subLines = [];
      while (i < lines.length && lines[i].trim() && !/^(#|```|\||- )/.test(lines[i])) {
        subLines.push(lines[i].trim());
        i++;
      }
      subtitle = subLines.join(" ");
      continue;
    }
    if (line.startsWith("## ")) {
      const first = !blocks.some((b) => b.startsWith("<h2"));
      blocks.push(`<h2${first ? ' class="no-rule"' : ""}>${inlineMd(line.slice(3).trim(), linkMap)}</h2>`);
      i++;
      continue;
    }
    if (line.startsWith("### ")) {
      blocks.push(`<h3>${inlineMd(line.slice(4).trim(), linkMap)}</h3>`);
      i++;
      continue;
    }
    if (line.startsWith("```")) {
      const lang = line.slice(3).trim() || "Shell";
      i++;
      const codeLines = [];
      while (i < lines.length && !lines[i].startsWith("```")) {
        codeLines.push(lines[i]);
        i++;
      }
      i++;
      blocks.push(`<div class="code-example">
        <div class="code-example-header">
          <div class="code-example-title"><span class="lang-pill">${esc(lang)}</span><span>${esc(src)}</span></div>
          <button type="button" class="copy-btn">Copy</button>
        </div>
        <pre><code>${codeLines.join("\n").replace(/&/g, "&amp;").replace(/</g, "&lt;").replace(/>/g, "&gt;")}</code></pre>
      </div>`);
      continue;
    }
    if (line.startsWith("|")) {
      const tLines = [];
      while (i < lines.length && lines[i].startsWith("|")) {
        tLines.push(lines[i]);
        i++;
      }
      const parseCells = (row) => row.split("|").slice(1, -1).map((c) => inlineMd(c.trim(), linkMap));
      const headers = parseCells(tLines[0]);
      const rows = tLines.slice(2).map(parseCells);
      blocks.push(`<div class="table-wrap"><table>
        <thead><tr>${headers.map((h) => `<th>${h}</th>`).join("")}</tr></thead>
        <tbody>${rows.map((r) => `<tr>${r.map((c) => `<td>${c}</td>`).join("")}</tr>`).join("")}</tbody>
      </table></div>`);
      continue;
    }
    if (line.startsWith("- ")) {
      const items = [];
      while (i < lines.length && (lines[i].startsWith("- ") || lines[i].startsWith("  "))) {
        if (lines[i].startsWith("- ")) items.push(lines[i].slice(2).trim());
        else if (items.length) items[items.length - 1] += "<br />" + lines[i].trim();
        i++;
      }
      blocks.push(`<ul>${items.map((it) => {
        const parts2 = it.split("<br />");
        return `<li>${parts2.map((p) => inlineMd(p, linkMap)).join("<br />")}</li>`;
      }).join("")}</ul>`);
      continue;
    }
    const pLines = [];
    while (i < lines.length && lines[i].trim() && !/^(#|```|\||- )/.test(lines[i])) {
      pLines.push(lines[i].trim());
      i++;
    }
    blocks.push(`<p>${inlineMd(pLines.join(" "), linkMap)}</p>`);
  }

  const outHtml = `<!DOCTYPE html>
<html lang="en">
<head>
  <meta charset="utf-8" />
  <meta name="viewport" content="width=device-width, initial-scale=1" />
  <title>${esc(pageTitle)} — Forward Deployed Engineer</title>
  <link rel="stylesheet" href="../assets/fde-course.css" />
</head>
<body>
  <nav class="course-topbar" aria-label="Course navigation">
    <div class="topbar-inner">
      <a class="topbar-brand" href="../master-plan.html">
        <span class="topbar-badge">${esc(badge)}</span>
        <span>Forward Deployed Engineer</span>
      </a>
      <div class="topbar-links">
        <a href="../master-plan.html">Master Plan</a>
        <a href="../reference/glossary.html">Glossary</a>
        <a href="../reference/android-to-fde-bridge.html">Android Bridge</a>
        <a href="../reference/fde-cli-and-debugging.html">CLI Cheat Sheet</a>
        <a href="../reference/resources.html"${activeLink === "sources" ? ' class="active"' : ""}>Sources</a>
      </div>
    </div>
  </nav>

  <main class="page-shell">
    <header class="doc-header">
      <p class="doc-eyebrow">${esc(eyebrow)}</p>
      <h1>${esc(pageTitle)}</h1>
      ${subtitle ? `<p class="doc-subtitle">${inlineMd(subtitle, linkMap)}</p>` : ""}
      <div class="meta-strip">
        <span class="meta-item"><strong>Source file in workspace:</strong> <code>${esc(src)}</code></span>
      </div>
    </header>

    <section class="wide-block">
      ${blocks.join("\n      ")}
    </section>

    <footer class="lesson-footer prose-col">
      <div class="nav-footer-links">
        <a href="../master-plan.html">&larr; Master Plan</a>
        <a href="../reference/fde-cli-and-debugging.html">CLI Cheat Sheet</a>
        <a href="../reference/glossary.html">Glossary &rarr;</a>
      </div>
    </footer>
  </main>

  <script src="../assets/course-shell.js"></script>
</body>
</html>
`;
  fs.writeFileSync(path.join(root, out), outHtml);
}

renderMarkdownGuide({
  src: "aegisops/README.md",
  out: "projects/aegisops-guide.html",
  badge: "AegisOps Guide",
  eyebrow: "Projects 1, 2 & 4 · Starter folder ./aegisops/",
  linkMap: { "../projects/real-user-project.html": "./real-user-project.html" }
});
renderMarkdownGuide({
  src: "practice/README.md",
  out: "projects/practice-guide.html",
  badge: "Practice Guide",
  eyebrow: "Hands-on drills · Starter folder ./practice/"
});
renderMarkdownGuide({
  src: "RESOURCES.md",
  out: "reference/resources.html",
  badge: "Reference",
  eyebrow: "Reference · Annotated primary sources",
  activeLink: "sources"
});

console.log(`${order.length} lessons, 3 companion HTML guides, and the master plan updated`);
