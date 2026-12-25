"""Invented support messages of Fernhill, and the queue for each one. The five codes have no meaning outside this company."""

import random

QUEUES = ["K1", "K2", "K3", "K4", "K5"]
RULES = """K1: money, for example payments, refunds, invoices, prices
K2: getting into the account, for example password, login, code, blocked account
K3: data that is missing, old or different between devices
K4: how the app looks or reads, for example colours, sizes, translations
K5: speed, battery, crashes, storage"""

PATTERNS = {
    "K1": ["I was charged twice for {thing}", "where is my refund for {thing}", "the invoice for {thing} shows the wrong amount", "my card is declined when I buy {thing}",
           "can I pay for {thing} by bank transfer", "the price of {thing} changed at the last step", "I cancelled {thing} but still have to pay", "please send me a receipt for {thing}",
           "the voucher does not lower the price of {thing}", "why does {thing} cost more than last month", "money left my account but {thing} was not ordered", "I need the tax number on the bill for {thing}"],
    "K2": ["I forgot my password on {device}", "the code by text message never arrives on {device}", "it says my account is blocked on {device}", "I cannot sign in on {device}",
           "the fingerprint is no longer accepted on {device}", "I am logged out every hour on {device}", "how do I change my email address on {device}", "somebody else is signed in on {device}",
           "the reset link is expired when I open it on {device}", "it asks for a second factor that I never set up on {device}", "my user name is unknown on {device}", "I want to close my profile on {device}"],
    "K3": ["{thing} is missing on {device} but I see it on my laptop", "my changes to {thing} are gone after a restart", "{device} still shows last week's version of {thing}", "I deleted {thing} and it came back",
           "{thing} exists twice since yesterday", "what I typed offline about {thing} was never saved", "my colleague sees a different {thing} than I do", "the list on {device} is empty although I added {thing}",
           "{thing} shows the old address again", "after the update all entries for {thing} disappeared", "the number of items in {thing} is not the same on both phones", "a draft about {thing} from Monday cannot be found"],
    "K4": ["the text under {thing} is cut off on {device}", "dark mode makes {thing} impossible to read", "the button next to {thing} is too small on {device}", "there is a spelling mistake in the title of {thing}",
           "the German translation of {thing} is wrong", "the icon for {thing} looks blurry on {device}", "the keyboard covers {thing} on {device}", "large font size breaks the page of {thing}",
           "the colours of {thing} are hard to see in the sun", "{thing} is not in the middle of the screen", "two labels overlap near {thing} on {device}", "the picture of {thing} is upside down"],
    "K5": ["the app closes when I open {thing}", "{device} gets hot when I look at {thing}", "opening {thing} takes half a minute", "the battery of {device} is empty by noon since the update",
           "scrolling through {thing} is not smooth on {device}", "the app uses four gigabytes on {device}", "it freezes when I rotate {device}", "{thing} never stops loading",
           "the app does not start any more on {device}", "typing in {thing} is very slow", "it stops working after ten minutes on {device}", "the download of {thing} stays at 99 percent"],
}
THINGS = ["my order", "the winter jacket", "the yearly plan", "the shopping list", "the delivery", "the family package", "the gift card", "the travel bag", "the monthly box", "the blue lamp"]
DEVICES = ["my tablet", "my Pixel", "my old phone", "the new Galaxy", "my work phone", "Android 16", "the phone of my son", "my foldable"]
BEFORE = ["", "", "hi, ", "hello team, ", "please help: ", "again: ", "urgent!! ", "since this morning "]
AFTER = ["", "", ". thanks", "!!", ". what can I do?", " :(", ". this is the third time", " and I need it today"]


def make_rows(per_pattern: int = 12, seed: int = 1) -> list[dict]:
    """{"text", "queue", "pattern"}. Rows with the same pattern differ only in a few words."""
    dice, rows = random.Random(seed), []
    for queue, patterns in PATTERNS.items():
        for number, pattern in enumerate(patterns):
            texts = set()
            while len(texts) < per_pattern:
                texts.add(dice.choice(BEFORE) + pattern.format(thing=dice.choice(THINGS), device=dice.choice(DEVICES)) + dice.choice(AFTER))
            rows += [{"text": text, "queue": queue, "pattern": f"{queue}-{number}"} for text in sorted(texts)]
    dice.shuffle(rows)
    return rows


def test_sample(rows: list[dict]) -> list[dict]:
    """60 rows of the test list for the slow measurements: 4 of each pattern, so 12 of each queue."""
    taken: dict[str, int] = {}
    sample = []
    for row in split_rows(rows)[2]:
        taken[row["pattern"]] = taken.get(row["pattern"], 0) + 1
        if taken[row["pattern"]] <= 4:
            sample.append(row)
    return sample


def split_rows(rows: list[dict], valid: int = 2, test: int = 3, seed: int = 1) -> tuple[list[dict], list[dict], list[dict]]:
    """Return (train, valid, test). Keep the order of the rows inside each list.

    All rows of one pattern go into the same list. If nearly the same sentence is in train and in test, the test only
    measures memory. For each queue: take its patterns in sorted order, shuffle them with ONE random.Random(seed) for
    all queues (queues in sorted order), give the first `test` patterns to test, the next `valid` ones to valid, the rest to train.
    """
    # >>> your part: split_rows
    dice, place = random.Random(seed), {}
    for queue in sorted({row["queue"] for row in rows}):
        patterns = sorted({row["pattern"] for row in rows if row["queue"] == queue})
        dice.shuffle(patterns)
        for i, pattern in enumerate(patterns):
            place[pattern] = "test" if i < test else "valid" if i < test + valid else "train"
    return tuple([row for row in rows if place[row["pattern"]] == name] for name in ("train", "valid", "test"))
    # <<< end
