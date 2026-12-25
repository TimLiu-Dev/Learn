# ex33: review a design in 60 minutes (Lesson 33)

Work in `practice/ex33`. You need only an editor and a clock.

1. **10 minutes:** read `design.md`. Draw the data flow with trust boundaries, as in Lesson 5. What is the most valuable thing here?
2. **10 minutes:** the six questions from the lesson. Note everything, without an order.
3. **30 minutes:** write your review in `findings/ex33.md`:
   - the purpose in one sentence, and what is not needed for it
   - three to six **musts** as testable requirements, each with the step of the design
   - the **shoulds**
   - questions that you cannot answer
4. **10 minutes:** delete everything that is not important. Read it once as the team that has to build it.
5. Only now: `model-review.md`. Compare.

## Judge yourself

| | Points |
|---|---|
| Each must can be tested by a stranger | 3 |
| The bank login in the WebView was noticed | 2 |
| The token in the address was noticed | 2 |
| Something from "Later" became a must, with a reason | 2 |
| The hole in "Deleting" was noticed | 2 |
| The message from BankLink needs a proof | 2 |
| The data for the AI service was questioned | 2 |
| The feature became smaller somewhere | 2 |
| At most six musts | 1 |

From 13 points on, your review would help a real team.

Then ask your AI teacher: "Play the product manager. The release is in three weeks, and you find my musts exaggerated." Defend them, and find out which one you would give up.

**Portfolio:** your review, not the model. It shows work that is normally done by experienced people.
