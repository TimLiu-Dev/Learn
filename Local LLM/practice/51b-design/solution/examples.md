# One possible answer for each case

Do not read this before your own try. All speeds use the assumption of the lesson: one GPU reads 10,000 and writes 2,000 tokens per second, and at most two thirds of it may be busy.

## 2. Code assistant for a bank (complete)

**Ask.** Which languages? Is a slow agent acceptable at noon? Who may see which repository? I will not build my own editor extension: I take an open one that speaks the OpenAI API.

**Calculate.** 300 developers. I assume that the busiest hour has twice the average load.

| | Completion | Agents |
|---|---|---|
| Requests per second, average | 300 × 30 ÷ 3,600 = 2.5 | 300 × 10 jobs × 40 calls ÷ 9 hours ÷ 3,600 = 3.7 |
| Read, busiest hour | 5 × 2,000 = 10,000 tokens/s | 7.4 × 25,000 = 185,000 tokens/s |
| The same, if 90% comes from the prefix cache | | 18,500 tokens/s |
| Written, busiest hour | 5 × 60 = 300 tokens/s | 7.4 × 500 = 3,700 tokens/s (500 per call is my assumption) |

- Without a prefix cache: 21.5 GPUs of pure work, 32 with a free third. The room has space for 8. So the design is impossible without the cache.
- With 90% from the cache: 4.9 GPUs of pure work, 7.3 with a free third. This is 8, and no machine is left for a failure.
- So there are too many agents at noon. I set a limit for each developer, and jobs above it wait. This is a decision about people, so I would talk to the team leads first.

**Draw.** Editor → gateway (key for each developer, two classes of work) → a small, fast model for completion on 2 GPUs → a larger model for agents on 6 GPUs. The gateway sends all calls of one agent job to the same server, because the cache lives there (Lesson 47b). The agents run in a sandbox without internet.

**Break.** (1) An agent server stops: its jobs continue on another one, but the cache is empty, so everything is slow for some minutes. (2) Completion must never wait for agents. That is why they have separate GPUs. I give up some use of these two GPUs at night. (3) An agent reads a hostile text in a dependency: it has no internet and no rights to push code.

**Measure.** Completion: p95 of the first token under 300 ms, and the share of suggestions that people keep. Agents: solved tasks from a set of 40 real tickets of the bank. The share of tokens from the cache gets an alarm: if it falls from 90% to 50%, the whole calculation breaks.

## 1. Support for an online shop (short)

- 12,000 × 0.2 ÷ 3,600 = 0.67 e-mails per second in the busiest hour. With 3,000 tokens in and 300 out: 0.3 GPU. Speed is not the problem, and ten minutes allow a simple queue.
- The money is the problem. 960 refunds per day; if 1% of them are wrong, that is 384 euros per day. So the model never decides about money. It fills in a form that must match a schema, a normal function checks the rules (order exists, amount not above the price, only once), and above a limit a person approves.
- Data: a hosted API in the EU with a contract is fine here. An own GPU would be 70% idle.
- Hostile e-mails are certain. The model that reads the e-mail gets no tool that can pay.

## 3. Search in meetings (short)

- 900 hours of audio per week is a job for the night, not for a live system. Measure how many minutes of audio one GPU writes down per minute, then calculate the hours.
- 6,000 questions per week is almost nothing, also on a Monday morning.
- The difficult part is the rights. They change after the meeting, so I ask the calendar at the moment of the question, and I do not store the list of people in the index only. This makes each question a little slower.
- Deleting is a function from the first day: recording, text, passages, vectors, summaries and caches carry the number of the meeting. A test deletes a meeting and searches for it.

## 4. Replace the hosted model (short)

- 30% of 60 billion tokens must really be read: 6,900 per second on average. Written: 1,900 per second. That is 1.7 GPUs of pure work on average. If noon has twice the average load, then 3.3, and 5 with a free third, and one for failures: 6 GPUs. At $2.69 per hour (Lesson 51) this is about $11,600 per month.
- So it looks four times cheaper. Three things are missing in this number: the work of the engineers who must learn it, the nights when something breaks, and the quality.
- 86% against 91% on 400 cases is probably a real loss (Lesson 20). Five more wrong answers in every 100 requests: what does each one cost?
- My answer today is "not everything". First ask for the lower price for repeated tokens, because 70% of the reading repeats. Then send one easy task to an own model for a month, and compare. Decide with these numbers.
