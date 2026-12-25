/* Course engine: page frame, theme, progress, labs, decisions, quizzes, recall cards.
   No dependencies; works from file://. How to write a lesson: tools/AUTHORING.md

   Course.lab({ id, setup, exports, starter, answer, hints, checks, text })
     setup    source that runs before the learner's code; must define a `lab` object
     exports  functions the learner's code must define; checks get them as `mine`
     text     true when the learner edits plain text (XML, YAML, SQL...) and not JavaScript.
              Checks then get the whole text as `mine.text`, and exports is not needed.
     checks   [{ name, run: async ({ lab, mine, expect }) => {} }]  a check fails when it throws
   Every check gets a fresh copy of setup + learner code, in a Web Worker with a time limit,
   so an endless loop cannot freeze the page. `run` is sent as text: it cannot use outside variables.

   Course.decide({ id, choices: ["Accept", "Fix"], items: [{ text, answer: "Fix", why }] })
     One choice per item. For triage, threat modelling and other judgement tasks.

   Course.quiz({ mount, questions: [{ id, topic, text, code?, options: [{ text, why, right? }] }] })
     Options are shuffled, so never refer to one by position. */
(function () {
  "use strict";
  const KEY = "cyber_security_course_2027";
  const TIME_LIMIT_MS = 4000;
  const lessonId = document.body.dataset.lesson || null;
  const plan = (window.CURRICULUM || []).flatMap((part) => part.lessons);
  const lesson = plan.find((l) => l.n === lessonId);
  const KINDS = { break: "Break", fix: "Fix", prove: "Prove", design: "Design", run: "Run" };
  const registry = { labs: [], decisions: [], questions: [] }; // read by tools/check.mjs

  /* ---------- storage ---------- */
  function read(key) { try { return localStorage.getItem(key); } catch (_) { return null; } }
  function write(key, value) {
    try { value === null ? localStorage.removeItem(key) : localStorage.setItem(key, value); } catch (_) { /* private mode */ }
  }
  function progress() { try { return JSON.parse(read(KEY)) || {}; } catch (_) { return {}; } }
  function lessonProgress(id) { return Object.assign({ passed: {}, done: false }, progress()[id]); }
  function saveLesson(change) {
    const all = progress();
    const mine = lessonProgress(lessonId);
    change(mine);
    all[lessonId] = mine;
    write(KEY, JSON.stringify(all));
    showProgress();
  }

  /* ---------- helpers ---------- */
  function el(tag, props, ...children) {
    const node = Object.assign(document.createElement(tag), props || {});
    node.append(...children);
    return node;
  }
  function shuffled(list) {
    const copy = list.slice();
    for (let i = copy.length - 1; i > 0; i--) {
      const j = Math.floor(Math.random() * (i + 1));
      [copy[i], copy[j]] = [copy[j], copy[i]];
    }
    return copy;
  }

  /* ---------- theme ---------- */
  function initTheme() {
    const system = window.matchMedia && matchMedia("(prefers-color-scheme: dark)").matches ? "dark" : "light";
    const set = (theme) => { document.documentElement.dataset.theme = theme; };
    set(read(KEY + ":theme") || system);
    const button = document.getElementById("theme");
    if (button) button.addEventListener("click", () => {
      const next = document.documentElement.dataset.theme === "dark" ? "light" : "dark";
      set(next);
      write(KEY + ":theme", next);
    });
  }

  /* ---------- page frame: header, contents, warm-up, recall, previous and next ---------- */
  function card(c) {
    return el("details", {}, el("summary", { textContent: c.q }), el("p", { textContent: c.a }));
  }
  function buildFrame() {
    if (!lesson) return;
    const main = document.querySelector("main");
    const link = (l, label) => (l && l.ready ? el("a", { href: l.file, textContent: `${label}: ${l.title}` })
      : el("span", { className: "small", textContent: l ? `${label}: ${l.title} (planned)` : "" }));
    document.title = `Lesson ${Number(lesson.n)}: ${lesson.title}`;

    const theme = el("button", { id: "theme", className: "btn", type: "button", textContent: "Light / dark" });
    const bar = el("div", { className: "topbar-inner" }, el("strong", { textContent: "Cyber Security 2027" }),
      el("a", { href: "../master-plan.html", textContent: "Master plan" }),
      el("a", { href: "../reference/review.html", textContent: "Daily review" }));
    if (lesson.sheet) bar.append(el("a", { href: `../reference/${lesson.sheet}.html`, textContent: "Cheat sheet" }));
    bar.append(theme);

    main.querySelector(".lead").before(
      ...lesson.kinds.map((k) => el("span", { className: "tag " + k, textContent: KINDS[k] })),
      el("h1", { textContent: lesson.title }));

    const cards = window.CARDS || {};
    main.querySelectorAll("[data-recall]").forEach((box) => {
      const pool = shuffled(box.dataset.recall.split(" ").flatMap((n) => cards[n] || []));
      box.append(...pool.slice(0, 3).map(card));
    });
    main.querySelectorAll("[data-own-cards]").forEach((box) => box.append(...(cards[lessonId] || []).map(card)));

    const list = el("ol");
    main.querySelectorAll("section[id]").forEach((s) => {
      list.append(el("li", {}, el("a", { href: "#" + s.id, textContent: s.dataset.toc || s.querySelector("h2").textContent })));
    });
    const toc = el("nav", { className: "toc" }, list, el("div", { id: "progress-label", className: "small" }),
      el("div", { className: "meter" }, el("div", { id: "progress-fill" })),
      el("button", { id: "mark-done", className: "btn", type: "button" }));
    toc.setAttribute("aria-label", "In this lesson");

    const at = plan.indexOf(lesson);
    main.append(el("p", {}, el("strong", { textContent: "Something unclear? " }),
      "Ask your AI teacher in this folder. It can explain, give you another exercise, or review what you wrote."),
      el("div", { className: "pager" }, at > 0 ? link(plan.slice(0, at).findLast((l) => l.ready), "Previous") : el("span"), link(plan.slice(at + 1).find((l) => l.ready), "Next")));
    const shell = el("div", { className: "lesson" });
    main.before(el("header", { className: "topbar" }, bar), shell);
    shell.append(toc, main);
  }

  /* ---------- lesson progress ---------- */
  function showProgress() {
    const label = document.getElementById("progress-label");
    if (!label) return;
    const ids = [...document.querySelectorAll("[data-check]")].map((n) => n.dataset.check);
    const state = lessonProgress(lessonId);
    const count = ids.filter((id) => state.passed[id]).length;
    label.textContent = `${count} of ${ids.length} checks passed`;
    document.getElementById("progress-fill").style.width = (ids.length ? (100 * count) / ids.length : 0) + "%";
    document.getElementById("mark-done").textContent = state.done ? "Done (click to undo)" : "Mark lesson as done";
  }

  /* ---------- running learner code ---------- */
  // Runs inside the worker (or on the page if workers are blocked). Must not use anything from outside.
  async function runChecks(job, post) {
    const text = (v) => (typeof v === "string" ? v : JSON.stringify(v));
    const expect = (condition, message) => { if (!condition) throw new Error(message); };
    const log = (...args) => post({ log: args.map(text).join(" ") });
    const build = (print) => {
      if (job.text) return { lab: new Function(`${job.setup}\nreturn lab;`)(), mine: { text: job.code } };
      const names = job.exports.map((n) => `${n}: typeof ${n} === "undefined" ? undefined : ${n}`).join(", ");
      const source = `${job.setup}\nconst mine = (function () { "use strict";\n${job.code}\nreturn { ${names} };\n})();\nreturn { lab, mine };`;
      return new Function("console", source)({ log: print, error: print, warn: print, info: print });
    };
    try {
      const first = build(log);
      for (const name of job.text ? [] : job.exports) {
        if (typeof first.mine[name] !== "function") throw new Error(`The function ${name} is missing. Press Reset if you deleted it by accident.`);
      }
    } catch (error) {
      post({ fatal: String(error) });
      return;
    }
    for (let i = 0; i < job.checks.length; i++) {
      post({ start: i });
      try {
        const world = build(i === 0 ? log : () => {});
        await new Function("return (" + job.checks[i] + ")")()({ lab: world.lab, mine: world.mine, expect });
        post({ index: i, ok: true });
      } catch (error) {
        post({ index: i, ok: false, message: error && error.message ? error.message : String(error) });
      }
    }
    post({ end: true });
  }

  function execute(config, code) {
    const job = { setup: config.setup || "const lab = {};", code, text: Boolean(config.text), exports: config.exports || [], checks: config.checks.map((c) => c.run.toString()) };
    return new Promise((resolve) => {
      const out = { logs: [], results: [], fatal: null };
      let current = -1, worker = null, timer = null;
      const finish = () => { clearTimeout(timer); if (worker) worker.terminate(); resolve(out); };
      const receive = (m) => {
        if ("log" in m) { if (out.logs.length < 100) out.logs.push(m.log); }
        else if ("fatal" in m) { out.fatal = m.fatal; finish(); }
        else if ("start" in m) current = m.start;
        else if ("index" in m) out.results[m.index] = m;
        else finish();
      };
      try {
        const source = `${runChecks.toString()}\nonmessage = (e) => runChecks(e.data, postMessage);`;
        worker = new Worker(URL.createObjectURL(new Blob([source], { type: "text/javascript" })));
      } catch (_) {
        runChecks(job, receive);
        return;
      }
      timer = setTimeout(() => {
        out.fatal = `Stopped after ${TIME_LIMIT_MS / 1000} seconds${current >= 0 ? ` during "${config.checks[current].name}"` : ""}. Is there an endless loop?`;
        finish();
      }, TIME_LIMIT_MS);
      worker.onmessage = (e) => receive(e.data);
      worker.onerror = (e) => { out.fatal = e.message; finish(); };
      worker.postMessage(job);
    });
  }

  /* ---------- labs ---------- */
  function lab(config) {
    registry.labs.push(config);
    const root = document.getElementById(config.id);
    const draftKey = `${KEY}:draft:${lessonId}:${config.id}`;
    root.dataset.check = config.id;

    const editor = el("textarea", { className: "editor", spellcheck: false, autocapitalize: "off", value: read(draftKey) || config.starter });
    editor.setAttribute("aria-label", "Code editor");
    const status = el("span", { className: "status" });
    status.setAttribute("role", "status");
    const output = el("div", { className: "output" });
    output.setAttribute("aria-live", "polite");
    const hints = el("div", { className: "hints", hidden: true });
    const answer = el("div", { className: "answer", hidden: true },
      el("p", {}, "One good answer. Read it, hide it, then write your own version."),
      el("pre", {}, el("code", { textContent: config.answer })));
    const run = el("button", { className: "btn primary", type: "button", textContent: "Run checks" });
    const hint = el("button", { className: "btn", type: "button", textContent: `Hint (0/${config.hints.length})` });
    const show = el("button", { className: "btn", type: "button", textContent: "Show final answer" });
    const reset = el("button", { className: "btn", type: "button", textContent: "Reset" });

    function setStatus(kind, text) { status.className = "status " + kind; status.textContent = text; }
    if (lessonProgress(lessonId).passed[config.id]) setStatus("ok", "Passed"); else setStatus("", "Not passed yet");

    editor.addEventListener("input", () => write(draftKey, editor.value));
    let leave = false; // Esc, then Tab, moves the focus out of the editor
    editor.addEventListener("keydown", (e) => {
      if ((e.metaKey || e.ctrlKey) && e.key === "Enter") { e.preventDefault(); run.click(); }
      else if (e.key === "Escape") leave = true;
      else if (e.key === "Tab" && !e.shiftKey && !leave) {
        e.preventDefault();
        editor.setRangeText("  ", editor.selectionStart, editor.selectionEnd, "end");
        write(draftKey, editor.value);
      } else leave = false;
    });

    let shown = 0;
    hint.addEventListener("click", () => {
      if (shown === config.hints.length) return;
      hints.append(el("p", { textContent: `${shown + 1}. ${config.hints[shown]}` }));
      shown++;
      hints.hidden = false;
      hint.textContent = `Hint (${shown}/${config.hints.length})`;
    });
    show.addEventListener("click", () => {
      answer.hidden = !answer.hidden;
      show.textContent = answer.hidden ? "Show final answer" : "Hide final answer";
    });
    reset.addEventListener("click", () => {
      if (editor.value !== config.starter && !confirm("Replace your code with the starter code?")) return;
      editor.value = config.starter;
      write(draftKey, null);
      output.textContent = "";
    });
    run.addEventListener("click", async () => {
      run.disabled = true;
      setStatus("", "Running");
      const code = editor.value;
      const result = await execute(config, code);
      run.disabled = false;
      output.textContent = "";
      const line = (kind, mark, text) => output.append(el("span", { className: kind, textContent: mark }), ` ${text}\n`);
      config.checks.forEach((check, i) => {
        const r = result.results[i];
        if (r) line(r.ok ? "ok" : "no", r.ok ? "PASS" : "FAIL", check.name + (r.ok ? "" : `\n     ${r.message}`));
      });
      if (result.logs.length) output.append("\nYour console.log output:\n" + result.logs.map((l) => "  " + l).join("\n") + "\n");
      if (result.fatal) line("no", "STOP", result.fatal);
      const passed = !result.fatal && config.checks.every((_, i) => result.results[i] && result.results[i].ok);
      const same = (a, b) => a.replace(/\s+/g, "") === b.replace(/\s+/g, "");
      if (passed && same(code, config.answer)) {
        setStatus("", "Answer works, not counted");
        output.append("\nThis is the final answer itself, so it does not count as passed. Press Reset and write it from memory.");
      } else if (passed) {
        setStatus("ok", "Passed");
        saveLesson((s) => { s.passed[config.id] = true; });
      } else setStatus("no", "Not yet");
    });

    root.querySelector(".lab-head").append(status);
    root.append(editor, el("div", { className: "row" }, run, hint, show, reset), hints, answer, output,
      el("p", { className: "small", textContent: "Ctrl or Cmd + Enter runs the checks. Your draft is saved in this browser. To leave the editor with the keyboard: Esc, then Tab." }));
  }

  /* ---------- decisions ---------- */
  function decide(config) {
    registry.decisions.push(config);
    const root = document.getElementById(config.id);
    root.dataset.check = config.id;
    const status = el("span", { className: "status", textContent: lessonProgress(lessonId).passed[config.id] ? "Passed" : "Not passed yet" });
    status.setAttribute("role", "status");
    const rows = config.items.map((item, i) => {
      const select = el("select", { className: "choice" }, el("option", { value: "", textContent: "Choose" }),
        ...config.choices.map((c) => el("option", { value: c, textContent: c })));
      const label = el("label", { textContent: item.text });
      label.htmlFor = select.id = `${config.id}-${i}`;
      const why = el("p", { className: "small" });
      return { item, select, why, node: el("div", { className: "decision" }, el("div", {}, label, why), select) };
    });
    const check = el("button", { className: "btn primary", type: "button", textContent: "Check" });
    const show = el("button", { className: "btn", type: "button", textContent: "Show final answer" });
    const mark = (row, reveal) => {
      const right = row.select.value === row.item.answer;
      row.why.textContent = right ? "Correct. " + row.item.why : reveal ? `${row.item.answer}. ${row.item.why}` : row.select.value ? "Not this one. Think again." : "Choose an answer.";
      row.select.classList.toggle("right", right);
      return right;
    };
    check.addEventListener("click", () => {
      const right = rows.map((row) => mark(row, false)).filter(Boolean).length;
      const passed = right === rows.length;
      status.textContent = passed ? "Passed" : `${right} of ${rows.length} correct`;
      status.className = "status " + (passed ? "ok" : "no");
      if (passed) saveLesson((s) => { s.passed[config.id] = true; });
    });
    show.addEventListener("click", () => rows.forEach((row) => mark(row, true)));
    root.querySelector(".lab-head").append(status);
    root.append(...rows.map((r) => r.node), el("div", { className: "row" }, check, show));
  }

  /* ---------- quizzes ---------- */
  function quiz(config) {
    const mount = document.getElementById(config.mount);
    config.questions.forEach((question, n) => {
      registry.questions.push(question);
      const card = el("div", { className: "quiz" });
      card.dataset.check = question.id;
      const status = el("span", { className: "status" });
      if (lessonProgress(lessonId).passed[question.id]) { status.textContent = "Passed"; status.className = "status ok"; }
      const options = el("div");
      const after = el("div");
      after.setAttribute("role", "status");
      card.append(el("div", { className: "lab-head" }, el("span", { className: "small", textContent: `Question ${n + 1} of ${config.questions.length}: ${question.topic}` }), status),
        el("p", { className: "q", textContent: question.text }));
      if (question.code) card.append(el("pre", {}, el("code", { textContent: question.code })));
      card.append(options, after);
      mount.append(card);

      function ask() {
        options.textContent = "";
        after.textContent = "";
        const buttons = shuffled(question.options).map((option) => {
          const button = el("button", { className: "option", type: "button", textContent: option.text });
          button.addEventListener("click", () => {
            buttons.forEach(({ button: b, option: o }) => {
              b.disabled = true;
              if (o.right) b.classList.add("right"); else if (o === option) b.classList.add("wrong");
              b.append(el("span", { className: "why", textContent: (o.right ? "Correct. " : "Wrong. ") + o.why }));
            });
            if (option.right) {
              after.append(el("strong", { textContent: "You got it." }));
              status.textContent = "Passed"; status.className = "status ok";
              saveLesson((s) => { s.passed[question.id] = true; });
            } else {
              const retry = el("button", { className: "btn", type: "button", textContent: "Try again" });
              retry.addEventListener("click", ask);
              after.append(el("p", { textContent: "Not this time. Read why each option is right or wrong." }), retry);
            }
          });
          return { button, option };
        });
        options.append(...buttons.map((b) => b.button));
      }
      ask();
    });
  }

  window.Course = { lab, decide, quiz, lessonProgress, el, card, read, write, KEY, KINDS, registry };
  buildFrame();
  initTheme();
  document.addEventListener("DOMContentLoaded", () => {
    const done = document.getElementById("mark-done");
    if (done) done.addEventListener("click", () => saveLesson((s) => { s.done = !s.done; }));
    showProgress();
  });
})();
