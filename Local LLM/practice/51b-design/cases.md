# Four cases for 45 minutes

Take one. The interviewer says only the first sentence. The numbers are the answers that you get if you ask for them. Cover them with your hand, and write down your questions first.

## 1. Support for an online shop
"Design an assistant that answers the e-mails of our customers."

- 12,000 e-mails per day, a fifth of them in the busiest hour. An answer within ten minutes is fine.
- The assistant needs the order of the customer (a database) and 300 help pages.
- Money goes back to customers in 8% of the cases. A wrong refund costs 40 euros on average.
- The data may use a European cloud, but no provider may train on it.

## 2. Code assistant for a bank
"Our 300 developers want an AI in the editor. No code may leave the building."

- Two kinds of use: completion while typing (30 per developer and hour, 2,000 tokens in, 60 out, first token in 300 ms), and agents (10 jobs per developer and day, about 40 calls each, 25,000 tokens in, mostly the same beginning).
- The bank has a server room with room for eight GPUs.
- Developers work in one time zone, from 9:00 to 18:00.

## 3. Search in meetings
"We record all meetings. Make it possible to ask questions about them."

- 2,000 employees, 900 hours of recordings per week, four languages.
- People ask 3 questions per week on average, and most of them on Monday morning.
- Only people who were invited to a meeting may see what was said there. Invitations change.
- Recordings must be deleted after one year, and earlier if a person demands it.

## 4. Replace the hosted model
"We pay 45,000 dollars per month for a hosted model. Should we run our own?"

- 60 billion tokens read and 5 billion written per month. 70% of what is read repeats earlier text.
- The load at night is a tenth of the load at noon.
- The team has two engineers who know Kubernetes, and none who ran GPUs before.
- The quality today: 91% of 400 own test cases. The best open model that they tried: 86%.
