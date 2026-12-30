# The three situations

| Situation | Your client (`my_llm.py`) | Course client (`practice/llm.py`) |
|---|---|---|
| Error event in the middle of a stream | raises `LLMError` | raises `LLMError` |
| Stream ends without a finish reason | raises `LLMError` | **ends normally: a cut answer looks complete** |
| Status 503 | raises `LLMError` with `retry=True`; `with_retry` waits and tries again | raises `LLMError`, no retry |

The weakness of the course client is the second line. For a program that prints text to you, this is
acceptable, because you see the cut. For a program that saves or sends the answer, use your own client.
