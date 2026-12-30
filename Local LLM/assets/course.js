// Navigation, Python labs, quizzes and progress for every page of the course.
(() => {
  const course = window.COURSE;
  const order = course.parts.flatMap((part) => part.lessons);
  const KEY = "local-llm-course";
  const DAY = 86400000;
  const REVIEW_DAYS = [3, 10, 30];

  // Progress is saved in this browser only.
  const load = () => { try { return JSON.parse(localStorage.getItem(KEY)) || {}; } catch { return {}; } };
  const state = load();
  const of = (id) => (state[id] ??= { labs: {}, code: {}, quiz: {}, practice: false });
  // Write only this page's lesson. Another tab may have saved a different lesson after this page was opened.
  const save = () => {
    const id = document.body.dataset.lesson;
    try { localStorage.setItem(KEY, JSON.stringify({ ...load(), [id]: state[id] })); } catch { /* private window */ }
  };

  const el = (tag, props = {}, ...children) => {
    const node = Object.assign(document.createElement(tag), props);
    node.append(...children.filter((child) => child != null));
    return node;
  };
  // Text in `backticks` becomes code. Everything else stays plain text.
  const rich = (text) => text.split(/(`[^`]+`)/).map((piece) => (/^`.+`$/.test(piece) ? el("code", { textContent: piece.slice(1, -1) }) : piece));
  const isDue = (id) => state[id]?.nextReview && Date.now() >= state[id].nextReview;
  const isStarted = (id) => state[id] && (Object.keys(state[id].labs).length || Object.keys(state[id].quiz).length || state[id].practice);
  const statusText = (id) => (!course.lessons[id].file ? "Planned" : isDue(id) ? "Review due" : state[id]?.done ? "Complete" : isStarted(id) ? "Started" : "Ready");
  const root = document.currentScript.getAttribute("src").startsWith("../") ? ".." : ".";
  // "0007" is Lesson 7, "0017b" is Lesson 17b. Letters keep the other numbers stable when a lesson is added.
  const numberOf = (id) => id.replace(/^0+(?=.)/, "");
  const hoursOf = (ids) => ids.reduce((sum, id) => sum + course.lessons[id].minutes, 0) / 60;
  const timeOf = ({ minutes }) => (minutes < 240 ? `${minutes} min` : `${minutes / 60} h`);
  const urlOf = (id) => `${root}/lessons/${course.lessons[id].file}`;
  window.courseTools = { el, rich, of, save };

  // Python runs in a worker, so a loop that never ends can be stopped.
  // Stay on Pyodide 0.29: newer versions need module workers, and Chrome does not start those from a page on disk.
  const WORKER = `
    importScripts("https://cdn.jsdelivr.net/pyodide/v0.29.0/full/pyodide.js");
    const ready = loadPyodide();
    ready.then(() => postMessage({ ready: true }), (e) => postMessage({ failed: String(e) }));
    onmessage = async ({ data }) => {
      const py = await ready;
      if (data.packages.length) await py.loadPackage(data.packages);
      postMessage({ started: true });
      py.globals.set("SOURCE", data.code); py.globals.set("TESTS", data.tests);
      postMessage({ result: await py.runPythonAsync(data.runner) });
    };`;
  const RUNNER = `
import asyncio, contextlib, io, json, traceback
async def run_lab(source, tests):
    out, results = io.StringIO(), []
    space = {"__name__": "lab"}
    def short(e):
        last = [f for f in traceback.extract_tb(e.__traceback__) if f.filename == "your_code.py"]
        where = f" (your code, line {last[-1].lineno})" if last else (f" (your code, line {e.lineno})" if isinstance(e, SyntaxError) else "")
        return f"{type(e).__name__}: {e}{where}"
    with contextlib.redirect_stdout(out), contextlib.redirect_stderr(out):
        try:
            exec(compile(source, "your_code.py", "exec"), space)
            before = set(space)
            exec(compile(tests, "checks.py", "exec"), space)
        except BaseException as e:
            return {"output": out.getvalue(), "results": [{"name": "Your code runs", "error": short(e)}]}
        for name, fn in list(space.items()):
            if not name.startswith("test_") or name in before: continue
            title = (fn.__doc__ or name[5:].replace("_", " ")).strip()
            try:
                value = fn()
                if asyncio.iscoroutine(value): await value
                results.append({"name": title, "error": None})
            except BaseException as e:
                results.append({"name": title, "error": short(e)})
    return {"output": out.getvalue(), "results": results}
json.dumps(await run_lab(SOURCE, TESTS))`;
  let worker, workerReady;
  const startWorker = () => {
    worker = new Worker(URL.createObjectURL(new Blob([WORKER], { type: "text/javascript" })));
    workerReady = new Promise((resolve, reject) => {
      worker.addEventListener("message", ({ data }) => { if (data.ready) resolve(); if (data.failed) reject(new Error(data.failed)); });
      worker.addEventListener("error", (e) => reject(new Error(e.message || "Python could not start")));
    });
    workerReady.catch(() => { worker = null; });
  };
  // JavaScript labs. The tests call test("name", fn) and assert(condition, message).
  const runJavaScript = (code, tests) => new Promise((resolve, reject) => {
    const source = `const results = [], printed = [], queue = [];
      console.log = (...a) => printed.push(a.map((x) => (typeof x === "string" ? x : JSON.stringify(x))).join(" "));
      const assert = (ok, message = "This is not true") => { if (!ok) throw new Error(message); };
      const test = (name, fn) => queue.push([name, fn]);
      (async () => {
        try { await new (Object.getPrototypeOf(async () => {}).constructor)("test", "assert", ${JSON.stringify(`${code}\n;\n${tests}`)})(test, assert); }
        catch (e) { results.push({ name: "Your code runs", error: String(e) }); }
        for (const [name, fn] of queue) { try { await fn(); results.push({ name, error: null }); } catch (e) { results.push({ name, error: String(e) }); } }
        postMessage({ results, output: printed.join("\\n") });
      })();`;
    const runner = new Worker(URL.createObjectURL(new Blob([source], { type: "text/javascript" })));
    const timer = setTimeout(() => { runner.terminate(); reject(new Error("Stopped after 10 seconds. Look for a loop that never ends.")); }, 10000);
    runner.onmessage = ({ data }) => { clearTimeout(timer); runner.terminate(); resolve(data); };
    runner.onerror = (e) => { clearTimeout(timer); runner.terminate(); reject(new Error(e.message)); };
  });
  const runPython = async (code, tests, packages = []) => {
    if (!worker) startWorker();
    await workerReady;
    return new Promise((resolve, reject) => {
      let timer;
      const onMessage = ({ data }) => {
        if (data.started) timer = setTimeout(() => { worker.terminate(); worker = null; reject(new Error("Stopped after 10 seconds. Look for a loop that never ends.")); }, 10000);
        if (data.result) { clearTimeout(timer); worker.removeEventListener("message", onMessage); resolve(JSON.parse(data.result)); }
      };
      worker.addEventListener("message", onMessage);
      worker.postMessage({ code, tests, packages, runner: RUNNER });
    });
  };

  const buildLab = (section, id, onChange) => {
    const key = section.id;
    const javascript = section.dataset.language === "js";
    const packages = (section.dataset.packages ?? "").split(" ").filter(Boolean);
    const part = (name) => section.querySelector(`script.${name}`).textContent.replace(/^\n/, "").replace(/\s+$/, "\n");
    const [starter, solution, tests] = [part("starter"), part("solution"), part("tests")];
    const list = section.querySelector(".hints");
    const hints = [...list.children];
    list.hidden = true;
    hints.forEach((hint) => { hint.hidden = true; });
    const editor = el("textarea", { value: of(id).code[key] ?? starter, spellcheck: false, ariaLabel: javascript ? "JavaScript code" : "Python code" });
    const output = el("pre", { className: "output", ariaLive: "polite", textContent: "Run the checks to see the result here." });
    const answer = el("pre", { hidden: true }, el("code", { textContent: solution }));
    const run = el("button", { className: "main", type: "button", textContent: "Run the checks" });
    const hint = el("button", { type: "button", textContent: `Hint (0 of ${hints.length})` });
    const show = el("button", { type: "button", textContent: "Show the answer" });
    const reset = el("button", { type: "button", textContent: "Start again" });
    editor.addEventListener("input", () => { of(id).code[key] = editor.value; save(); });
    // Tab indents. Escape, then Tab, leaves the editor for keyboard users.
    let leave = false;
    editor.addEventListener("keydown", (e) => {
      if (e.key === "Escape") { leave = true; return; }
      if (e.key === "Tab" && !e.shiftKey && !leave) {
        e.preventDefault();
        editor.setRangeText("    ", editor.selectionStart, editor.selectionEnd, "end");
        editor.dispatchEvent(new Event("input"));
      }
      leave = false;
    });
    run.addEventListener("click", async () => {
      run.disabled = true;
      output.textContent = javascript ? "Running." : "Running. The first run downloads Python (about 10 MB) and can take some seconds.";
      try {
        const { output: printed, results } = await (javascript ? runJavaScript(editor.value, tests) : runPython(editor.value, tests, packages));
        const passed = results.length > 0 && results.every((r) => !r.error);
        output.replaceChildren(...results.map((r) => el("div", { className: r.error ? "fail" : "pass", textContent: `${r.error ? "✗" : "✓"} ${r.name}${r.error ? `\n   ${r.error}` : ""}` })));
        if (printed) output.append(el("div", { textContent: `\nPrinted by your code:\n${printed}` }));
        if (passed) { output.append(el("div", { className: "pass", textContent: "\nAll checks pass." })); of(id).labs[key] = true; save(); onChange(); }
      } catch (e) {
        output.textContent = /10 seconds/.test(e.message) ? e.message : `Python could not start in this browser (${e.message}). You need an internet connection for the first run. Nothing was checked.`;
      } finally { run.disabled = false; }
    });
    let shown = 0;
    hint.addEventListener("click", () => {
      list.hidden = false;
      if (shown < hints.length) hints[shown++].hidden = false;
      hint.textContent = `Hint (${shown} of ${hints.length})`;
      hint.disabled = shown === hints.length;
    });
    show.addEventListener("click", () => { answer.hidden = !answer.hidden; show.textContent = answer.hidden ? "Show the answer" : "Hide the answer"; });
    reset.addEventListener("click", () => { if (confirm("Replace your code with the starting code?")) { editor.value = starter; delete of(id).code[key]; save(); } });
    section.append(editor, el("div", { className: "buttons" }, run, hint, show, reset), list, output, answer);
  };

  const shuffle = (list) => { for (let i = list.length - 1; i > 0; i--) { const j = Math.floor(Math.random() * (i + 1)); [list[i], list[j]] = [list[j], list[i]]; } return list; };
  const buildQuiz = (section, id, questions, onChange) => {
    section.prepend(el("h2", { textContent: "Check yourself" }), el("p", { textContent: "Answer from memory, without scrolling up. After the right answer, every option explains itself." }));
    questions.forEach((question, index) => {
      const box = el("fieldset", {}, el("legend", {}, ...rich(question.q)));
      if (question.code) box.append(el("pre", {}, el("code", { textContent: question.code })));
      shuffle(question.options.map((text, i) => ({ text, i }))).forEach(({ text, i }) => {
        const right = i === question.answer;
        const button = el("button", { className: "option", type: "button" }, ...rich(text));
        button.addEventListener("click", () => {
          if (button.querySelector(".why")) return;
          button.classList.add(right ? "right" : "wrong");
          button.append(el("span", { className: "why" }, `${right ? "Correct. " : "Not this one. "}`, ...rich(question.why[i])));
          const saved = of(id).quiz;
          saved[index] ??= { first: right };
          if (right) {
            saved[index].done = true;
            box.querySelectorAll(".option").forEach((other) => { if (!other.querySelector(".why")) other.click(); });
          }
          save(); onChange();
        });
        box.append(button);
      });
      section.append(box);
    });
  };

  const topbar = (label) => document.body.prepend(el("nav", { className: "topbar", ariaLabel: "Course" }, el("div", {}, el("strong", { textContent: label }),
    el("a", { href: `${root}/master-plan.html`, textContent: "Master plan" }), el("a", { href: `${root}/reference/current-picks.html`, textContent: "Current picks" }),
    el("a", { href: `${root}/reference/glossary.html`, textContent: "Glossary" }), el("a", { href: `${root}/reference/formulas.html`, textContent: "Formulas" }))));

  const buildLesson = (id) => {
    const lesson = course.lessons[id];
    const part = course.parts.find((p) => p.lessons.includes(id));
    const at = order.indexOf(id);
    const main = document.querySelector("main");
    const labs = [...document.querySelectorAll(".lab")];
    const quiz = document.querySelector(".quiz");
    const questions = quiz ? JSON.parse(quiz.querySelector("script").textContent) : [];
    document.title = `${numberOf(id)} · ${lesson.title}`;
    topbar(`Lesson ${numberOf(id)}`);
    main.prepend(el("p", { className: "eyebrow", textContent: `Stage ${part.stage}: ${course.stages[part.stage].title} · ${part.title} · about ${lesson.minutes < 240 ? `${lesson.minutes} minutes` : `${lesson.minutes / 60} hours`}` }));

    const status = el("section", { className: "status" });
    const refresh = () => {
      const mine = of(id);
      const labsDone = labs.filter((lab) => mine.labs[lab.id]).length;
      const right = questions.filter((_, i) => mine.quiz[i]?.done).length;
      if (labsDone === labs.length && right === questions.length && mine.practice && !mine.done) {
        mine.done = Date.now(); mine.round = 0;
        const slips = questions.some((_, i) => !mine.quiz[i].first);
        mine.nextReview = Date.now() + (slips ? 1 : REVIEW_DAYS[0]) * DAY;
        save();
      }
      const box = el("input", { type: "checkbox", checked: mine.practice });
      box.addEventListener("change", () => { mine.practice = box.checked; if (!box.checked) { delete mine.done; delete mine.nextReview; } save(); refresh(); });
      status.replaceChildren(el("h2", { textContent: "Your progress" }),
        el("p", { textContent: `${labs.length ? `Labs ${labsDone} of ${labs.length}. ` : ""}Questions ${right} of ${questions.length}.` }),
        el("p", {}, el("label", {}, box, " I did the real task above")));
      if (!mine.nextReview) return;
      status.append(el("p", { className: isDue(id) ? "stale" : "", textContent: isDue(id) ? "This lesson is due for review. Reload the page, answer the questions again from memory, then press the button." : `Next review: ${new Date(mine.nextReview).toLocaleDateString()}.` }));
      if (!isDue(id)) return;
      const reviewed = el("button", { type: "button", textContent: "I reviewed it" });
      reviewed.addEventListener("click", () => { mine.round = (mine.round ?? 0) + 1; mine.nextReview = mine.round < REVIEW_DAYS.length ? Date.now() + REVIEW_DAYS[mine.round] * DAY : null; save(); refresh(); });
      status.append(reviewed);
    };
    labs.forEach((lab) => buildLab(lab, id, refresh));
    if (quiz) buildQuiz(quiz, id, questions, refresh);
    const ask = document.body.dataset.ask;
    main.append(status, el("aside", { className: "ask" }, el("p", {}, "Something unclear? Ask your teacher: open Claude Code in this folder. ", ask ? `For example: “${ask}”` : "")));
    const link = (other, text) => (other && course.lessons[other].file ? el("a", { href: urlOf(other), textContent: text }) : el("span", { className: "small", textContent: other ? `Next: ${course.lessons[other].title} (not written yet)` : "" }));
    const [before, after] = [order[at - 1], order[at + 1]];
    main.append(el("nav", { className: "footer-nav", ariaLabel: "Lessons" }, before ? link(before, `← ${course.lessons[before].title}`) : el("a", { href: "../master-plan.html", textContent: "← Master plan" }), link(after, after ? `${course.lessons[after].title} →` : "")));
    refresh();
  };

  const buildPlan = (mount) => {
    const total = hoursOf(order), first = hoursOf(order.slice(0, order.indexOf("0040") + 1));
    const weeks = (hours, perWeek) => Math.round(hours / perWeek);
    document.getElementById("count").textContent = order.length;
    mount.append(el("p", {}, `${order.length} lessons, about ${Math.round(total / 5) * 5} hours. With 5 to 6 hours per week you finish Project 2 after about ${weeks(first, 5.5)} weeks, and everything after about ${weeks(total, 5.5)}. With 9 hours per week it is ${weeks(first, 9)} and ${weeks(total, 9)}. These are estimates. Nobody has taken the complete course yet.`));
    for (const [number, stage] of Object.entries(course.stages)) {
      mount.append(el("h2", { id: `stage-${number}`, textContent: `Stage ${number}: ${stage.title}` }), el("p", { textContent: stage.goal }));
      course.parts.filter((part) => part.stage === Number(number)).forEach((part) => {
        const rows = part.lessons.map((id) => {
          const lesson = course.lessons[id];
          return el("tr", { className: lesson.file ? "" : "soon" }, el("td", { textContent: numberOf(id) }),
            el("td", {}, lesson.file ? el("a", { href: urlOf(id), textContent: lesson.title }) : lesson.title),
            el("td", { textContent: lesson.win }), el("td", { textContent: timeOf(lesson) }), el("td", { textContent: lesson.track }), el("td", { textContent: lesson.runs }), el("td", { className: isDue(id) ? "stale" : "", textContent: statusText(id) }));
        });
        mount.append(el("h3", { textContent: `${part.title} (about ${Math.round(hoursOf(part.lessons))} hours)` }), el("div", { className: "table" }, el("table", {},
          el("thead", {}, el("tr", {}, ...["No.", "Lesson", "What you can do afterwards", "Time", "Job", "Runs on", "Status"].map((t) => el("th", { textContent: t })))), el("tbody", {}, ...rows))));
      });
    }
    const next = document.getElementById("next-step");
    const id = order.find(isDue) ?? order.find((lesson) => course.lessons[lesson].file && !state[lesson]?.done);
    next.replaceChildren(id ? el("a", { href: urlOf(id), textContent: `${isDue(id) ? "Review" : isStarted(id) ? "Continue" : "Start"}: ${course.lessons[id].title}` }) : "You finished every written lesson. Ask your teacher for the next one.");
    // The table is old when a lesson was saved in another tab, or when the browser shows a kept copy of this page.
    addEventListener("storage", (e) => { if (e.key === KEY) location.reload(); });
    addEventListener("pageshow", (e) => { if (e.persisted) location.reload(); });
  };

  // Progress lives in one browser. A file protects months of work, and moves it to another computer.
  const buildBackup = (mount) => {
    const message = el("p", { className: "small", ariaLive: "polite" });
    const saveFile = el("button", { type: "button", textContent: "Save my progress to a file" });
    saveFile.addEventListener("click", () => {
      const link = el("a", { href: URL.createObjectURL(new Blob([JSON.stringify(load(), null, 1)], { type: "application/json" })), download: `local-llm-progress-${new Date().toISOString().slice(0, 10)}.json` });
      link.click();
      message.textContent = `Saved ${Object.keys(load()).length} lessons. The file is in your downloads folder.`;
    });
    const file = el("input", { type: "file", accept: ".json", hidden: true });
    file.addEventListener("change", async () => {
      try {
        const saved = JSON.parse(await file.files[0].text());
        const known = Object.entries(saved).filter(([id, mine]) => course.lessons[id] && mine?.labs && mine.code && mine.quiz);
        if (!known.length) throw new Error("it holds no lessons of this course");
        if (!confirm(`Replace the progress in this browser with the ${known.length} lessons from the file?`)) return;
        localStorage.setItem(KEY, JSON.stringify(Object.fromEntries(known)));
        location.reload();
      } catch (e) { message.textContent = `This file was not loaded: ${e.message}. Nothing was changed.`; }
      finally { file.value = ""; }
    });
    const loadFile = el("button", { type: "button", textContent: "Load it from a file" });
    loadFile.addEventListener("click", () => file.click());
    mount.append(el("div", { className: "buttons" }, saveFile, loadFile), file, message);
  };

  document.addEventListener("DOMContentLoaded", () => {
    if (document.body.dataset.lesson) buildLesson(document.body.dataset.lesson);
    else topbar("Local LLM Engineer");
    const plan = document.getElementById("plan");
    if (plan) buildPlan(plan);
    const backup = document.getElementById("backup");
    if (backup) buildBackup(backup);
  });
})();
