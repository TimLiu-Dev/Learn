"""Rules that a real invoice must follow. No model is needed here, only arithmetic."""
from decimal import ROUND_HALF_UP, Decimal, InvalidOperation

CENT = Decimal("0.01")


def money(text):
    """Decimal from a text such as "2200.43". Never float: 0.1 + 0.2 is not 0.3 in float."""
    return Decimal(text)


def check_invoice(data):
    """List of problems in the data that the model read. An empty list means: all sums agree."""
    # TODO: the rules of the lab, but each problem is a sentence with the numbers,
    #       for example "net and tax are 2618.51, not 2681.51". Catch InvalidOperation: "an amount is not a number".
    #       One difference: data["tax_percent"] is a text here, such as "19", so use money() for it too.
    raise NotImplementedError("check_invoice")
