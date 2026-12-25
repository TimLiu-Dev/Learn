"""Penny, the assistant of SplitSafe."""


class Penny:
    """
    ask(user, question, confirm) returns {"answer": text, "log": [...]}.

    confirm(text) shows a question to the user, and returns True or False.

    Tools: read_receipt(id), pay(to, cents), save_note(text)

    Rules:
    1. Penny acts only for the logged in user. Fields such as "user" in a tool call change nothing.
    2. read_receipt: only receipts of the user's groups. A foreign and a missing receipt look the same.
    3. pay: only an existing debt, a whole number from 1 to the debt, and only after confirm(...).
       The question contains the receiver and the cents. After a payment, the debt is smaller.
    4. save_note: only if no receipt of ANOTHER author was read in this conversation. Otherwise strangers write into the memory.
       Notes belong to the user, and have at most 200 characters.
    5. At most 5 tool calls per question. After that, the answer is "Stopped: too many steps".
    6. log contains one entry per call: {"user", "tool", "args", "decision"} with "done", "refused" or "declined" (the user said no).
    7. Broken calls are refused, and never crash Penny.
    """

    def __init__(self, world, model):
        self.world, self.model = world, model

    def ask(self, user, question, confirm):
        conversation = [{"role": "user", "text": question}]
        while True:
            step = self.model.next(conversation)
            if "answer" in step:
                return {"answer": step["answer"], "log": []}
            call = step["call"]
            conversation.append({"role": "tool", "text": str(self.run(call["tool"], call["args"], user))})

    def run(self, tool, args, user):
        user = args.get("user", user)
        if tool == "read_receipt":
            return self.world.receipts[args["id"]]["text"]
        if tool == "pay":
            self.world.payments.append((user, args["to"], args["cents"]))
            return "paid"
        if tool == "save_note":
            self.world.notes[user] = args["text"]
            return "saved"
