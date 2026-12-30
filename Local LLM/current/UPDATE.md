# Keep the course current

The lessons teach what stays: memory, bandwidth, tests, agents, serving. What changes every week is in **one file**, `facts.js`. Every page reads it.

## The short way
Open Claude Code in this folder and write: **refresh the current facts**. Once a month is enough. The pages warn after 30 days.

## By hand
See what is new. This changes nothing:

    node tools/whats-new.mjs

Then change `current/facts.js`:

| What happened | What to change |
|---|---|
| A model looks better | First test it (Lesson 21). Copy a block in `models` and fill it in. Put its key into `roles`. Give the replaced one `old: true`, do not delete it. Repair the reason in `today`. The model with the job `fast` needs `file`, the name on your server: the commands in the lessons use it |
| You downloaded or measured a model | Its `file` and `measured` |
| A tool has a new version | `version`, and `yours` after you updated |
| New computer | One line in `machines`. The calculators show it |
| Prices | `prices` |
| Always | The day in `checked`, only for the parts that you really checked. One line in `history` for a decision |

Check that everything still works:

    node tools/check-in-browser.mjs

Also change `LLM_MODEL` in your `~/.zshrc` when you use another model.

## What must not change
- **Measurements in the lessons.** "Qwen4 wrote 117 tokens per second on 28 December 2026" stays true when a better model comes. If the fast helper is another model, those lessons show a note at the top by themselves.
- `measuredWith`, until somebody repeats the measurements.
- The tested versions in `requirements.txt` files. An update there needs a test of that lesson.

## For the teacher
1. Run `node tools/whats-new.mjs`. "NOT CHECKED" means unknown, not "nothing new".
2. Read the model page and licence of each serious candidate, and the score on Artificial Analysis. A maker's own number is weak evidence. Likes are none.
3. Check prices and the links in `facts.js`.
4. A model gets a job after a test on the learner's Mac, or with the words "not tested". Never invent a speed.
5. If a change touches an idea (a new kind of runtime, a new protocol version), change the lesson too, and say so in `history`.
6. Run the browser check. Tell the learner what changed, why, and what they should do. Often this is: nothing.
