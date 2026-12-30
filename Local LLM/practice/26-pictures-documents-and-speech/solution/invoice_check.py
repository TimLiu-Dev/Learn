"""Rules that a real invoice must follow. No model is needed here, only arithmetic."""
from decimal import ROUND_HALF_UP, Decimal, InvalidOperation

CENT = Decimal("0.01")


def money(text):
    """Decimal from a text such as "2200.43". Never float: 0.1 + 0.2 is not 0.3 in float."""
    return Decimal(text)


def check_invoice(data):
    """List of problems in the data that the model read. An empty list means: all sums agree."""
    problems = []
    try:
        for number, line in enumerate(data["lines"], 1):
            expected = (line["quantity"] * money(line["unit_price"])).quantize(CENT, ROUND_HALF_UP)
            if expected != money(line["amount"]):
                problems.append(f"line {number}: {line['quantity']} x {line['unit_price']} = {expected}, not {line['amount']}")
        net, tax, total = money(data["net"]), money(data["tax"]), money(data["total"])
        lines = sum(money(line["amount"]) for line in data["lines"])
        if lines != net:
            problems.append(f"the lines add up to {lines}, not {net}")
        expected = (net * money(data["tax_percent"]) / 100).quantize(CENT, ROUND_HALF_UP)
        if expected != tax:
            problems.append(f"{data['tax_percent']}% of {net} is {expected}, not {tax}")
        if net + tax != total:
            problems.append(f"net and tax are {net + tax}, not {total}")
    except InvalidOperation:
        problems.append("an amount is not a number")
    return problems
