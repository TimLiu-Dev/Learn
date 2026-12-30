# How to write a lesson

Read `lessons/0001-will-it-fit-and-how-fast.html` completely first. It is the standard for structure, tone and honesty. Then read `NOTES.md`, `MISSION.md`, the entry of your lesson in `assets/course-map.js`, and the file in `research/` about your topic.

## The learner
A junior Android developer (Kotlin). Practical user of oMLX, OpenCode and Pi, but no theory shown. Knows Kotlin, coroutines, HTTP and Git. New to Python servers, machine learning and Kubernetes. Reads English as a second language: short sentences, plain words, active verbs. Explain every new term once, at its first use. Compare with Android only where it really helps. No idioms, no hype, no emojis, no slogans. Never promise a senior title.

## Parts, in this order
1. `<h1>`: exactly the title from the map. `<p class="lead">`: a puzzle or a problem from the learner's own machines or work.
2. `<div class="win">`: "After this lesson you can ...". One win.
3. The idea: only what the win needs. Small code examples, one picture or table when it explains more than text. 600 to 1,100 words. Link every outside claim to its source.
4. A simulator (`.sim`) if changing a number teaches something. Put its code in `assets/<topic>-sim.js`.
5. One or two labs (`.lab`), 10 to 20 minutes each. The code is the core idea of the lesson, not a side task.
6. A live lab (`.live-chat`, or your own with `window.liveModel.panel`) if a real model can show the idea.
7. `.quiz`: 5 to 7 questions. At least two show code (`"code"`), for example "What does this print?" or "Where is the bug?".
8. `<h2>The real task</h2>`: work in the terminal or editor, with files in `practice/<NN>-<topic>/`. Say what "finished" looks like. If it feeds a project, say so.
9. `<div class="source">`: one best source to read next, and why.

Set `data-lesson` and `data-ask` (a good follow-up question) on `<body>`. Copy the head of Lesson 1 and load only the scripts that you use. `course.js` adds navigation, progress and the ask box.

## Components
- **Python lab:** `<section class="lab" id="lab-x">` with `script.starter`, `script.solution`, `script.tests` (type `text/x-python`) and `<ol class="hints">` with exactly three hints, from a push to nearly the answer. Tests are functions `test_...` whose docstring is a sentence for the learner. Assert messages say what was expected and what came. Python standard library, or `data-packages="numpy"` on the section (also `sqlite3`). No network, no files. Time limit 10 seconds.
- **JavaScript lab:** `data-language="js"`, scripts of type `text/x-js`. Tests: `test("sentence", async () => { assert(condition, "message"); })`.
- **Chat lab:** see the comment at the top of `assets/live-model.js`. `body` is merged into the request. Ask for a prediction first with `"predict"`.
- **Quiz:** JSON as in Lesson 1. Four options with the same number of words (words are split at spaces) and similar length. `why` has one reason for every option: say why the wrong idea is tempting and wrong. No joke options. Put `answer` at different positions.
- Charts and pictures: HTML and CSS, or inline SVG with `currentColor` and the CSS variables. They must work in light and dark mode and at 390 px width. SVG text gets very small on a phone, so prefer HTML bars and tables.
- Put wide tables into `<div class="table">`. Do not write inline styles if a class exists.

## Practice files
- Python 3.11, small programs, few packages. Use `practice/llm.py` for calls to a model (`sys.path` or `PYTHONPATH=practice`), except where the lesson teaches a library. Extra packages go into `practice/<NN>-<topic>/requirements.txt` with exact versions that you installed and ran.
- Starter code and solution are separate: `practice/<NN>-<topic>/` for the learner and `practice/<NN>-<topic>/solution/` for the answer. Tests must fail for the starter and pass for the solution.

## Facts
- Model names, versions, prices and speeds go out of date. What to use now belongs only in `current/facts.js`; a page shows it with `data-now`, `data-checked` or `data-facts` (see `assets/show-facts.js`). In the text, teach the idea and link to `../reference/current-picks.html`. A command that works with any good model gets `<span data-now="fast.file">`. A measurement keeps its model name and its date. If a dated number is needed, write the date next to it.
- Use the `research/` files. Search again for everything that they do not cover, and prefer official documentation. Never invent a number, a benchmark, a quote or a link. Open every link that you add.
- Say what you measured, with model, build and settings. Say clearly when a command was not run (for example on the Z13). Do not write that the learner's machine did something that you did not see.

## Checks
    node tools/check-in-browser.mjs 0007 0008
A lesson that is added between two others gets a letter (`0017b`). Links to lessons that are not written yet may be reported as broken. Everything else must be clean. Then read your lesson once as the learner: can they do the lab with only what the lesson taught before it?
