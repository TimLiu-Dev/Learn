"""Turn raw rows into one summary, and the summary into Markdown and HTML."""
import collections
import itertools
import statistics
from html import escape

from .stats import bootstrap_difference, sign_test, wilson


def newest(rows):
    """Keep the last setup of every target, the newest case version, and the last row for every job."""
    sessions = {row["target"]: row for row in rows if row["kind"] == "session"}  # later rows replace earlier ones
    results = {row["key"]: row for row in rows if row.get("key") and row["setup"] == sessions.get(row["target"], {}).get("setup")}
    versions = [row["cases_version"] for row in rows if row["kind"] == "quality"]
    return sessions, [row for row in results.values() if row["kind"] != "quality" or row["cases_version"] == versions[-1]]


def spread(values):
    return {"median": statistics.median(values), "low": min(values), "high": max(values), "runs": len(values)}


def summarize(rows):
    sessions, rows = newest(rows)
    good = [row for row in rows if "error" not in row]
    groups = collections.defaultdict(list)
    for row in good:
        size = row.get("prompt_tokens") or row.get("requests")
        groups[row["kind"], row["target"], size, row.get("write_tokens")].append(row)
    speed, parallel = [], []
    for (kind, target, size, write_tokens), group in groups.items():
        if kind == "speed":
            speed.append({"target": target, "prompt": round(statistics.median(row["read"] for row in group)), "size": size,
                          "cached": max(row["cached"] for row in group), "ttft": spread([row["ttft"] for row in group]),
                          "writing": spread([row["write_speed"] for row in group]), "reading": spread([row["read_speed"] for row in group])})
        elif kind == "parallel":
            parallel.append({"target": target, "requests": size, "total": spread([row["total_speed"] for row in group]),
                             "each": spread([row["median_write_speed"] for row in group]), "slowest_ttft": spread([row["slowest_ttft"] for row in group])})
    speed.sort(key=lambda row: (row["size"], -row["writing"]["median"]))
    parallel.sort(key=lambda row: (row["target"], row["requests"]))
    return {"sessions": sessions, "speed": speed, "parallel": parallel, "errors": len(rows) - len(good), **quality_part(good)}


def quality_part(rows):
    rows = [row for row in rows if row["kind"] == "quality"]
    runs = collections.defaultdict(lambda: collections.defaultdict(list))  # target -> case -> [True, False ...]
    category = {}
    for row in rows:
        category[row["case"]] = row["category"]
        if row["passed"] is not None:
            runs[row["target"]][row["case"]].append(row["passed"])
    score = {target: {case: statistics.mean(results) for case, results in cases.items()} for target, cases in runs.items()}
    quality = []
    for target, cases in score.items():
        # The interval counts cases, not runs: three tries at one task are not three tasks.
        low, high = wilson(sum(cases.values()), len(cases))
        parts = collections.defaultdict(list)
        for case, value in cases.items():
            parts[category[case]].append(value)
        quality.append({"target": target, "rate": statistics.mean(cases.values()), "low": low, "high": high, "cases": len(cases),
                        "repeats": max(len(results) for results in runs[target].values()),
                        "skipped": len({row["case"] for row in rows if row["target"] == target and row["passed"] is None}),
                        "categories": {name: (sum(values), len(values)) for name, values in sorted(parts.items())}})
    quality.sort(key=lambda row: -row["rate"])
    pairs = []
    for a, b in itertools.combinations([row["target"] for row in quality], 2):
        both = sorted(score[a].keys() & score[b].keys())
        if not both:
            continue
        first, second = [score[a][case] for case in both], [score[b][case] for case in both]
        better, worse = sum(x > y for x, y in zip(first, second)), sum(x < y for x, y in zip(first, second))
        low, high = bootstrap_difference(first, second)
        pairs.append({"a": a, "b": b, "cases": len(both), "better": better, "worse": worse, "p": sign_test(better, worse),
                      "difference": statistics.mean(first) - statistics.mean(second), "low": low, "high": high})
    failures = [row for row in rows if row["passed"] is False]
    return {"quality": quality, "pairs": pairs, "failures": failures, "cases_version": rows[0]["cases_version"] if rows else None}


# One list of sections feeds both formats: (title, explanation, table head, table rows)
def _range(value, digits=1):
    return f"{value['median']:.{digits}f} ({value['low']:.{digits}f} to {value['high']:.{digits}f})"


def sections(summary):
    result = [("Setup", "Everything here can change the results.",
               ["Target", "Machine", "Model", "Runtime", "Settings", "Request options", "Memory of loaded models", "Date"],
               [[name, s["machine"], s["model"], f"{s['runtime']} {s['version'] or '(version not reported)'}", s["settings"], str(s["options"] or "none"),
                 f"{s['memory_gb']} GB" if s["memory_gb"] else "not reported", s["time"][:10]] for name, s in summary["sessions"].items()])]
    if summary["speed"]:
        result.append(("Speed, one request", "Median, with the lowest and highest run. Reading speed is only useful for long prompts.",
                       ["Target", "Prompt tokens", "First token, s", "Writing, tokens/s", "Reading, tokens/s", "Runs", "Cached tokens"],
                       [[r["target"], r["prompt"], _range(r["ttft"], 2), _range(r["writing"]), f"{r['reading']['median']:.0f}", r["ttft"]["runs"], r["cached"]] for r in summary["speed"]]))
    if summary["parallel"]:
        result.append(("Speed, several requests at once", "Total: all written tokens divided by the time until the last request ends, with the waiting time.",
                       ["Target", "Requests", "Total, tokens/s", "Each request, tokens/s", "Slowest first token, s"],
                       [[r["target"], r["requests"], _range(r["total"]), _range(r["each"]), _range(r["slowest_ttft"], 2)] for r in summary["parallel"]]))
    if summary["quality"]:
        result.append(("Quality", f"Case version {summary['cases_version']}. The interval contains the true pass rate for tasks of this kind in about 95 of 100 tests.",
                       ["Target", "Passed", "95% interval", "Cases", "Runs per case", "Skipped", "By category"],
                       [[r["target"], f"{r['rate']:.0%}", f"{r['low']:.0%} to {r['high']:.0%}", r["cases"], r["repeats"], r["skipped"],
                         ", ".join(f"{name} {passed:g}/{total}" for name, (passed, total) in r["categories"].items())] for r in summary["quality"]]))
    if summary["pairs"]:
        result.append(("Which model is better?", "The same cases for both. p is the chance of a split at least this uneven if both models were equally good.",
                       ["A", "B", "Only or more often solved by A", "By B", "A minus B, points", "95% interval", "p", "Clear?"],
                       [[r["a"], r["b"], r["better"], r["worse"], f"{100 * r['difference']:+.0f}", f"{100 * r['low']:+.0f} to {100 * r['high']:+.0f}",
                         f"{r['p']:.3f}", "yes" if r["p"] < 0.05 else "no"] for r in summary["pairs"]]))
    return result


LIMITS = ["The results are true for these machines, versions, settings and cases, on this date.",
          "The client measures the time, so the network between the client and the server is part of it.",
          "Automatic checks can be wrong. Read the failed answers before you trust a pass rate.",
          "If there are many pairs, one of them can look clear by luck."]


def markdown(summary):
    cell = lambda value: str(value).replace("|", "\\|").replace("\n", " ")  # noqa: E731
    lines = ["# LocalBench report", ""]
    for title, text, head, rows in sections(summary):
        lines += [f"## {title}", "", text, "", "| " + " | ".join(head) + " |", "|" + "---|" * len(head)]
        lines += ["| " + " | ".join(cell(value) for value in row) + " |" for row in rows] + [""]
    lines += ["## Limits", "", *[f"- {text}" for text in LIMITS], f"- Failed requests that are not in the tables: {summary['errors']}.", ""]
    return "\n".join(lines)


STYLE = """:root{color-scheme:light dark}body{font:16px/1.5 system-ui,sans-serif;max-width:1000px;margin:auto;padding:24px}
.t{overflow-x:auto}table{border-collapse:collapse;width:100%;font-size:14px}th,td{text-align:left;vertical-align:top;padding:6px 10px 6px 0;border-bottom:1px solid #8886}
.bar{position:relative;height:18px;background:#8883;margin:2px 0 12px}.bar i{position:absolute;height:100%;background:#0f8b76}.bar b{position:absolute;width:3px;height:100%;background:currentColor}
pre{white-space:pre-wrap;background:#8882;padding:10px;font-size:13px}"""


def html(summary):
    """One file without scripts. Everything that comes from a model or a config goes through escape()."""
    parts = []
    for title, text, head, rows in sections(summary):
        parts.append(f"<h2>{escape(title)}</h2><p>{escape(text)}</p>")
        if title == "Quality":
            for r in summary["quality"]:
                parts.append(f"<div>{escape(r['target'])}: {r['rate']:.0%}</div><div class=bar><i style='left:{100 * r['low']:.1f}%;width:{100 * (r['high'] - r['low']):.1f}%'></i>"
                             f"<b style='left:{min(99.5, 100 * r['rate']):.1f}%'></b></div>")
            parts.append("<p>Bar: the 95% interval, from 0% to 100%. Line: the measured rate.</p>")
        cells = "".join(f"<th>{escape(name)}</th>" for name in head)
        body = "".join("<tr>" + "".join(f"<td>{escape(str(value))}</td>" for value in row) + "</tr>" for row in rows)
        parts.append(f"<div class=t><table><thead><tr>{cells}</tr></thead><tbody>{body}</tbody></table></div>")
    if summary["failures"]:
        parts.append("<h2>Failed answers</h2>")
        for row in summary["failures"]:
            parts.append(f"<details><summary>{escape(row['target'])}, {escape(row['case'])}, run {row['run']}: {escape('; '.join(row['reasons']))}</summary><pre>{escape(row['answer'])}</pre></details>")
    limits = "".join(f"<li>{escape(text)}</li>" for text in LIMITS)
    return (f"<!DOCTYPE html><html lang=en><head><meta charset=utf-8><meta name=viewport content='width=device-width'><title>LocalBench report</title><style>{STYLE}</style></head>"
            f"<body><h1>LocalBench report</h1>{''.join(parts)}<h2>Limits</h2><ul>{limits}<li>Failed requests that are not in the tables: {summary['errors']}.</li></ul></body></html>")
