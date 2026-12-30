# LocalBench

Measure speed and quality of language models on your own machines. It works with every server that speaks the OpenAI chat API and sends token counts in the stream, for example oMLX and llama.cpp. It needs Python 3.11 and no packages.

It answers three questions:

1. How long do I wait, and how fast does the model write, with short and long prompts and with several requests at once?
2. How many of **my** test cases does it solve, and how sure is this number?
3. Is model A better than model B on the same cases, or is it luck?

## Start

    pip install -e .
    cp localbench.example.toml localbench.toml      # then change servers and models
    localbench check localbench.toml                # file, cases and servers
    localbench run localbench.toml                  # stop with Ctrl-C, start again to continue
    localbench report results/results.jsonl         # report/report.md and report/report.html

`run --only speed`, `--only parallel` or `--only quality` does one part.

## How it measures

- **First token**: from sending the request to the first piece with text or thinking. The network is included.
- **Writing speed**: (tokens − 1) ÷ (time of the last piece − time of the first piece). Tokens come from the `usage` report, because one piece can hold several tokens.
- **No cache**: every speed prompt starts with a new random line. The report shows how many tokens still came from a cache.
- **Parallel**: total speed = all written tokens ÷ time until the last request ends.
- **Quality**: a case passes if all its checks pass. The 95% interval (Wilson) counts cases, not runs.
- **Comparison**: sign test and bootstrap on the cases that both models have.
- **Continue**: every job has a key, made from the model, options, settings, case version and run number. Finished jobs are skipped, failed ones are tried again. If you change a setting, it is a new experiment, and the report shows only the last one.

## Raw data

One JSON object per line. A row of the kind `session` holds machine, runtime version, settings and memory. Then one row for every job with the times or the complete answer.

Version and memory come from the server: oMLX reports both, llama.cpp reports its build but no memory. Everything else is marked “not reported”, so write the version into `runtime` yourself.

## Limits

- It does not test agents or long conversations.
- `run_code = true` runs Python code that a model wrote in a separate process with a time limit. This is **not a sandbox**.
- Automatic checks can be wrong. Read the failed answers in the HTML report.

## Tests

    pip install -e '.[dev]' && pytest

The tests use a fake server. They need no model and no GPU.
