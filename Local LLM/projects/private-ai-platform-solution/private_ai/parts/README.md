# Parts from the lessons

You wrote these programs before. Here they are only joined. Better: replace them with your own files, and copy your tests too.

| File | From | What changed for the platform |
|---|---|---|
| `gateway.py` | Lesson 45 | no command line |
| `observe.py` | Lesson 46 | no command line, other imports |
| `breaker.py` | Lesson 50 | `guards.py` and `guarded_gateway.py` in one file |
| `chunks.py`, `docsearch.py`, `embedder.py` | Lesson 23 | imports; the embedder can ask a server at its own address |
| `hybrid.py` | Lesson 24 | imports |
| `answer.py` | Lesson 25 | `ask` gets the function `chat` as an argument. `check` accepts numbers from the question and from every cited passage, not only from the quotes: the strict form warned about right answers, for example because of a year in the question |

The agent team of Project 2 is not copied. It is installed as a package and used through its class `Team`.
