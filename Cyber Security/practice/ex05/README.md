# ex05: a threat model for SplitSafe (Lesson 5)

**The system.** SplitSafe has an Android app, an API, a database and a store for photos.

- Users log in with email and password and get a token.
- They add receipts with a photo to a group. All members of the group can see them.
- "Settle up" sends a payment order to a payment company. The company later reports the result to the API with an HTTP request (a webhook).

Run the commands in `practice/ex05`.

1. Draw the system on paper, with trust boundaries. 15 minutes at most.
2. Fill in `starter/threat-model.md`. Go arrow by arrow, and ask all six STRIDE questions about each arrow that crosses a boundary.
3. Look for gaps: `python3 check.py`
4. Ask your AI teacher: "Here is my threat model. Ask me questions about what I missed, but do not give me the answers."
5. Only now, compare with `solution/threat-model.md`. Add what you missed, and note why you missed it.

**Portfolio:** copy the finished model to `findings/threat-model-splitsafe.md`. You will use it again in the capstone. GitHub shows Mermaid diagrams as pictures.
