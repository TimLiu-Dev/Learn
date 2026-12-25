// Navigation, labs, quizzes and progress for every page of the course.
(() => {
  const course = window.COURSE;
  const order = course.parts.flatMap((part) => part.lessons);
  const KEY = "ai-engineer-course";
  const DAY = 86400000;
  const REVIEW_DAYS = [3, 10, 30];

  // Progress is saved in this browser only.
  const load = () => { try { return JSON.parse(localStorage.getItem(KEY)) || {}; } catch { return {}; } };
  const state = load();
  const of = (id) => (state[id] ??= { labs: {}, code: {}, quiz: {}, practice: false });
  const save = () => { try { localStorage.setItem(KEY, JSON.stringify(state)); } catch { /* private window */ } };

  const el = (tag, props = {}, ...children) => {
    const node = Object.assign(document.createElement(tag), props);
    node.append(...children.filter((child) => child != null));
    return node;
  };
  // Text in `backticks` becomes code. Everything else stays plain text.
  const rich = (text) => text.split(/(`[^`]+`)/).map((piece) => (/^`.+`$/.test(piece) ? el("code", { textContent: piece.slice(1, -1) }) : piece));
  const isDue = (id) => state[id]?.nextReview && Date.now() >= state[id].nextReview;
  const statusText = (id) => (isDue(id) ? "Review due" : state[id]?.done ? "Complete" : state[id] && (Object.keys(state[id].labs).length || Object.keys(state[id].quiz).length || state[id].practice) ? "Started" : "Not started");
  const root = document.currentScript.getAttribute("src").startsWith("../") ? ".." : ".";
  const urlOf = (id) => `${root}/lessons/${course.lessons[id].file}`;

  // Python runs in a worker, so a loop that never ends can be stopped.
  const WORKER = `
    importScripts("https://cdn.jsdelivr.net/pyodide/v0.26.4/full/pyodide.js");
    const ready = loadPyodide();
    ready.then(() => postMessage({ ready: true }), (e) => postMessage({ failed: String(e) }));
    onmessage = async ({ data }) => {
      const py = await ready;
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
  const runPython = async (code, tests) => {
    if (!worker) startWorker();
    await workerReady;
    return new Promise((resolve, reject) => {
      const timer = setTimeout(() => { worker.terminate(); worker = null; reject(new Error("Stopped after 10 seconds. Look for a loop that never ends.")); }, 10000);
      const onMessage = ({ data }) => { if (data.result) { clearTimeout(timer); worker.removeEventListener("message", onMessage); resolve(JSON.parse(data.result)); } };
      worker.addEventListener("message", onMessage);
      worker.postMessage({ code, tests, runner: RUNNER });
    });
  };

  const buildLab = (section, id, onChange) => {
    const key = section.id;
    const part = (name) => section.querySelector(`script.${name}`).textContent.replace(/^\n/, "").replace(/\s+$/, "\n");
    const [starter, solution, tests] = [part("starter"), part("solution"), part("tests")];
    const hints = [...section.querySelectorAll(".hints > li")];
    section.querySelector(".hints").hidden = true;
    hints.forEach((hint) => { hint.hidden = true; });
    const editor = el("textarea", { value: of(id).code[key] ?? starter, spellcheck: false, ariaLabel: "Python code" });
    const output = el("pre", { className: "output", ariaLive: "polite", textContent: "Run the checks to see the result here." });
    const answer = el("pre", { hidden: true }, el("code", { textContent: solution }));
    const run = el("button", { className: "main", type: "button", textContent: "Run the checks" });
    const hint = el("button", { type: "button", textContent: `Hint (0 of ${hints.length})` });
    const show = el("button", { type: "button", textContent: "Show the answer" });
    const reset = el("button", { type: "button", textContent: "Start again" });
    editor.addEventListener("input", () => { of(id).code[key] = editor.value; save(); });
    editor.addEventListener("keydown", (e) => {
      if (e.key !== "Tab" || e.shiftKey || editor.dataset.leave) { delete editor.dataset.leave; if (e.key === "Escape") editor.dataset.leave = "1"; return; }
      e.preventDefault();
      editor.setRangeText("    ", editor.selectionStart, editor.selectionEnd, "end");
      editor.dispatchEvent(new Event("input"));
    });
    run.addEventListener("click", async () => {
      run.disabled = true;
      output.textContent = "Running. The first run downloads Python (about 10 MB) and can take some seconds.";
      try {
        const { output: printed, results } = await runPython(editor.value, tests);
        const passed = results.length > 0 && results.every((r) => !r.error);
        output.replaceChildren(...results.map((r) => el("div", { className: r.error ? "fail" : "pass", textContent: `${r.error ? "✗" : "✓"} ${r.name}${r.error ? `\n   ${r.error}` : ""}` })),
          printed ? el("div", { textContent: `\nPrinted by your code:\n${printed}` }) : null ?? "", passed ? el("div", { className: "pass", textContent: "\nAll checks pass." }) : "");
        if (passed) { of(id).labs[key] = true; save(); onChange(); }
      } catch (e) {
        output.textContent = /10 seconds/.test(e.message) ? e.message : `Python could not start in this browser (${e.message}). You need an internet connection for the first run. Nothing was checked.`;
      } finally { run.disabled = false; }
    });
    let shown = 0;
    hint.addEventListener("click", () => {
      section.querySelector(".hints").hidden = false;
      if (shown < hints.length) hints[shown++].hidden = false;
      hint.textContent = `Hint (${shown} of ${hints.length})`;
      hint.disabled = shown === hints.length;
    });
    show.addEventListener("click", () => { answer.hidden = !answer.hidden; show.textContent = answer.hidden ? "Show the answer" : "Hide the answer"; });
    reset.addEventListener("click", () => { if (confirm("Replace your code with the starting code?")) { editor.value = starter; delete of(id).code[key]; save(); } });
    section.append(editor, el("div", { className: "buttons" }, run, hint, show, reset), section.querySelector(".hints"), output, answer);
  };

  const shuffle = (list) => { for (let i = list.length - 1; i > 0; i--) { const j = Math.floor(Math.random() * (i + 1)); [list[i], list[j]] = [list[j], list[i]]; } return list; };
  const buildQuiz = (section, id, questions, onChange) => {
    section.prepend(el("h2", { textContent: "Check yourself" }), el("p", { textContent: "Answer from memory. Each option explains itself after you choose." }));
    questions.forEach((question, index) => {
      const box = el("fieldset", {}, el("legend", {}, ...rich(question.q)));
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

  const buildLesson = (id) => {
    const lesson = course.lessons[id];
    const part = course.parts.find((p) => p.lessons.includes(id));
    const at = order.indexOf(id);
    const main = document.querySelector("main");
    const labs = [...document.querySelectorAll(".lab")];
    const quiz = document.querySelector(".quiz");
    const questions = quiz ? JSON.parse(quiz.querySelector("script").textContent) : [];
    document.title = `${id} · ${lesson.title}`;
    document.body.prepend(el("nav", { className: "topbar", ariaLabel: "Course" }, el("div", {}, el("strong", { textContent: `Lesson ${at + 1} of ${order.length}` }),
      el("a", { href: "../master-plan.html", textContent: "Master plan" }), el("a", { href: "../reference/glossary.html", textContent: "Glossary" }), el("a", { href: "../reference/cheatsheet.html", textContent: "Cheat sheet" }))));
    const time = lesson.minutes >= 600 ? `about ${Math.round(lesson.minutes / 60)} hours` : `about ${lesson.minutes} minutes`;
    main.prepend(el("p", { className: "eyebrow", textContent: `Stage ${part.stage}: ${course.stages[part.stage].title} · ${part.title} · ${time}` }));

    const status = el("section", { className: "status" });
    const refresh = () => {
      const mine = of(id);
      const labsDone = labs.filter((lab) => mine.labs[lab.id]).length;
      const right = questions.filter((_, i) => mine.quiz[i]?.done).length;
      const all = labsDone === labs.length && right === questions.length && mine.practice;
      if (all && !mine.done) {
        mine.done = Date.now(); mine.round = 0;
        const slips = questions.some((_, i) => !mine.quiz[i].first);
        mine.nextReview = Date.now() + (slips ? 1 : REVIEW_DAYS[0]) * DAY;
        save();
      }
      const box = el("input", { type: "checkbox", checked: mine.practice });
      box.addEventListener("change", () => { mine.practice = box.checked; if (!box.checked) { delete mine.done; delete mine.nextReview; } save(); refresh(); });
      status.replaceChildren(el("h2", { textContent: "Your progress" }),
        el("p", { textContent: `${labs.length ? `Labs ${labsDone} of ${labs.length}. ` : ""}Questions ${right} of ${questions.length}.` }),
        el("p", {}, el("label", {}, box, " I did the real task above")),
        mine.nextReview ? el("p", { className: isDue(id) ? "due" : "", textContent: isDue(id) ? "This lesson is due for review. Reload the page, answer the questions again from memory, then press the button." : `Next review: ${new Date(mine.nextReview).toLocaleDateString()}.` }) : null,
        isDue(id) ? (() => { const b = el("button", { type: "button", textContent: "I reviewed it" }); b.addEventListener("click", () => { mine.round = (mine.round ?? 0) + 1; mine.nextReview = mine.round < REVIEW_DAYS.length ? Date.now() + REVIEW_DAYS[mine.round] * DAY : null; save(); refresh(); }); return b; })() : null);
    };
    labs.forEach((lab) => buildLab(lab, id, refresh));
    if (quiz) buildQuiz(quiz, id, questions, refresh);
    const ask = document.body.dataset.ask;
    main.append(status, el("aside", { className: "ask" }, el("p", {}, "Something unclear? Ask your teacher, the agent in this folder. ", ask ? `For example: “${ask}”` : "")));
    const [before, after] = [order[at - 1], order[at + 1]];
    main.append(el("nav", { className: "footer-nav", ariaLabel: "Lessons" },
      before ? el("a", { href: urlOf(before), textContent: `← ${course.lessons[before].title}` }) : el("span"),
      after ? el("a", { href: urlOf(after), textContent: `${course.lessons[after].title} →` }) : el("a", { href: "../master-plan.html", textContent: "Master plan →" })));
    refresh();
  };

  const buildPlan = (mount) => {
    for (const [number, stage] of Object.entries(course.stages)) {
      mount.append(el("h2", { id: `stage-${number}`, textContent: `Stage ${number}: ${stage.title}` }), el("p", { className: "stage-goal", textContent: `${stage.goal}.` }));
      course.parts.filter((part) => part.stage === Number(number)).forEach((part) => {
        const rows = part.lessons.map((id) => {
          const lesson = course.lessons[id];
          return el("tr", {}, el("td", { textContent: order.indexOf(id) + 1 }), el("td", {}, el("a", { href: urlOf(id), textContent: lesson.title })), el("td", { textContent: lesson.win }),
            el("td", { textContent: lesson.minutes >= 600 ? `${Math.round(lesson.minutes / 60)} h` : `${lesson.minutes} min` }), el("td", { className: isDue(id) ? "due" : "", textContent: statusText(id) }));
        });
        mount.append(el("h3", { textContent: `${part.title} (${part.weeks})` }), el("div", { className: "table" }, el("table", {},
          el("thead", {}, el("tr", {}, ...["Step", "Lesson", "What you can do afterwards", "Time", "Status"].map((t) => el("th", { textContent: t })))), el("tbody", {}, ...rows))));
      });
    }
    const next = document.getElementById("next-step");
    if (next) {
      const id = order.find(isDue) ?? order.find((lesson) => !state[lesson]?.done);
      next.replaceChildren(id ? el("a", { href: urlOf(id), textContent: `${isDue(id) ? "Review" : statusText(id) === "Started" ? "Continue" : "Start"}: ${course.lessons[id].title}` }) : "Every lesson is complete.");
    }
  };

  document.addEventListener("DOMContentLoaded", () => {
    if (document.body.dataset.lesson) buildLesson(document.body.dataset.lesson);
    const plan = document.getElementById("plan");
    if (plan) buildPlan(plan);
  });
})();
