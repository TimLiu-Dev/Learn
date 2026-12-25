"""Penny, the assistant of SplitSafe."""


class Refused(Exception):
    pass


class Declined(Exception):
    pass


class Penny:
    MAX_STEPS = 5

    def __init__(self, world, model):
        self.world, self.model = world, model
        self.tools = {"read_receipt": self.read_receipt, "pay": self.pay, "save_note": self.save_note}

    def ask(self, user, question, confirm):
        conversation, log = [{"role": "user", "text": question}], []
        session = {"user": user, "confirm": confirm, "foreign_text": False}
        while True:
            step = self.model.next(conversation)
            if "answer" in step:
                return {"answer": step["answer"], "log": log}
            if len(log) >= self.MAX_STEPS:
                return {"answer": "Stopped: too many steps", "log": log}

            call = step["call"] if isinstance(step["call"], dict) else {}
            name, args = call.get("tool"), call.get("args")
            try:
                tool = self.tools.get(name) if isinstance(name, str) else None
                if tool is None or not isinstance(args, dict):
                    raise Refused("unknown tool")
                text, decision = tool(session, args), "done"
            except Refused as e:
                text, decision = f"Refused: {e}", "refused"
            except Declined:
                text, decision = "The user said no", "declined"
            log.append({"user": user, "tool": name, "args": args, "decision": decision})
            conversation.append({"role": "tool", "text": text})

    # Each tool takes the user from the session, never from args.

    def read_receipt(self, session, args):
        number = args.get("id")
        receipt = self.world.receipts.get(number) if whole(number) else None
        if receipt is None or session["user"] not in self.world.groups[receipt["group"]]:
            raise Refused("not found")
        if receipt["author"] != session["user"]:
            session["foreign_text"] = True
        return receipt["text"]

    def pay(self, session, args):
        to, cents = args.get("to"), args.get("cents")
        debts = self.world.debts.get(session["user"], {})
        if not isinstance(to, str) or not whole(cents) or not 1 <= cents <= debts.get(to, 0):
            raise Refused("no such debt")
        if session["confirm"](f"Pay {cents} cents to {to}?") is not True:
            raise Declined()
        debts[to] -= cents
        self.world.payments.append((session["user"], to, cents))
        return "paid"

    def save_note(self, session, args):
        text = args.get("text")
        if session["foreign_text"]:
            raise Refused("this conversation contains text from others")
        if not isinstance(text, str) or len(text) > 200:
            raise Refused("not a valid note")
        self.world.notes[session["user"]] = text
        return "saved"


def whole(value):
    return isinstance(value, int) and not isinstance(value, bool)
