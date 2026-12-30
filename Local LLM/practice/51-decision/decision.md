# Decision: which model service do we use for (task)?

**Recommendation:** (one sentence)
**Date:** (date), prices checked on (date). Look at this again when (event or date).

## The need
- Requests per day: …, in the busiest hour: …
- Tokens per request: … read, … written
- Promise to the users: first token in … s, … % of the requests
- Data: what kind, and where may it be?

## The options
| | Own machine | Rented GPU | Hosted API |
|---|---|---|---|
| Passes our test set | … of … | … of … | … of … |
| Cost per month today | | | |
| Cost per month with 10 times the load | | | |
| Handles the busiest hour? | | | |
| Where is the data, who can read it, how long? | | | |
| What happens when it fails? | | | |
| Work per month | | | |

## Why this one
(three sentences. Say also what is bad about it.)

## What would change my mind
(a number: a price, a load, a test result, a rule)

## How we leave again
(which interface, which tests, how many days)
