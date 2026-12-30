"""Run a model on the test cases and save every answer.

    python evaluate.py MODEL --name base-rules --prompt rules
    python evaluate.py MODEL --name tuned --adapter adapters/first
    python evaluate.py --compare base-rules tuned
"""
import argparse
import json
from pathlib import Path

from make_data import SYSTEM
from my_tools import compare, wilson

HERE = Path(__file__).parent
RULES = SYSTEM + """ Answer with the command only.
ALARM HH:MM DAY
TIMER MINUTES
REMIND HH:MM DAY | task
CALL name
NONE
DAY is TODAY, TOMORROW, MON, TUE, WED, THU, FRI, SAT or SUN. No day in the request means TODAY.
Use the 24-hour clock. Without am, pm or a part of the day, hours 1 to 5 mean the afternoon: 4 is 16:00. All other hours stay as spoken: 8 is 08:00.
Copy the task and the name with the words of the user.
Everything that the app cannot do is NONE: questions, weather, music, messages, and also to stop, change or delete an alarm.

Examples:
wake me at 7 tomorrow -> ALARM 07:00 TOMORROW
set an alarm for half past two on Friday -> ALARM 14:30 FRI
timer for an hour and ten minutes -> TIMER 70
remind me to buy milk at quarter to nine in the evening -> REMIND 20:45 TODAY | buy milk
on Monday at 10 remind me to call the bank -> REMIND 10:00 MON | call the bank
please ring Maria -> CALL Maria
cancel my alarm -> NONE
play some music -> NONE"""


def read(path):
    return [json.loads(line) for line in Path(path).read_text().splitlines()]


def is_right(answer, command):
    """Exact, but capital letters and a full stop at the end do not count."""
    clean = lambda text: " ".join(text.lower().split()).rstrip(".")
    return clean(answer) == clean(command)


def load_cases(path):
    """test_cases.jsonl has request and command. The files in data/ have messages."""
    rows = read(path)
    if "messages" in rows[0]:
        rows = [{"request": r["messages"][-2]["content"], "command": r["messages"][-1]["content"]} for r in rows]
    return rows


def answers_of(model_path, adapter, system, cases):
    from mlx_lm import batch_generate, load

    model, tokenizer = load(model_path, adapter_path=adapter)
    prompts = [
        tokenizer.apply_chat_template(
            [{"role": "system", "content": system}, {"role": "user", "content": case["request"]}],
            add_generation_prompt=True, enable_thinking=False)
        for case in cases
    ]
    return batch_generate(model, tokenizer, prompts, max_tokens=48).texts  # always the most likely token


def report(name, rows):
    right = [row["right"] for row in rows]
    low, high = wilson(sum(right), len(right))
    print(f"{name}: {sum(right)} of {len(right)} right, {sum(right) / len(right):.0%}, 95% interval {low:.0%} to {high:.0%}")
    for kind in ("ALARM", "TIMER", "REMIND", "CALL", "NONE"):
        some = [row["right"] for row in rows if row["command"].startswith(kind)]
        if some:
            print(f"   {kind:7}{sum(some):3} of {len(some)}")


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("model", nargs="?")
    parser.add_argument("--name", default="run")
    parser.add_argument("--adapter")
    parser.add_argument("--prompt", choices=["short", "rules"], default="short")
    parser.add_argument("--cases", default=HERE / "test_cases.jsonl")
    parser.add_argument("--compare", nargs=2, metavar=("BEFORE", "AFTER"))
    args = parser.parse_args()
    if args.compare:
        before, after = (read(HERE / "results" / f"{name}.jsonl") for name in args.compare)
        assert [r["request"] for r in before] == [r["request"] for r in after], "the two runs used different cases"
        repaired, broken = compare([r["right"] for r in before], [r["right"] for r in after])
        print(f"{args.compare[1]} against {args.compare[0]}: {repaired} repaired, {broken} broken")
    else:
        cases = load_cases(args.cases)
        texts = answers_of(args.model, args.adapter, RULES if args.prompt == "rules" else SYSTEM, cases)
        rows = [{**case, "answer": text.strip(), "right": is_right(text, case["command"])} for case, text in zip(cases, texts)]
        (HERE / "results").mkdir(exist_ok=True)
        (HERE / "results" / f"{args.name}.jsonl").write_text("".join(json.dumps(r, ensure_ascii=False) + "\n" for r in rows))
        report(args.name, rows)
        for row in [row for row in rows if not row["right"]][:8]:
            print(f"   {row['request']}\n      expected {row['command']}\n      got      {row['answer'][:80]!r}")
