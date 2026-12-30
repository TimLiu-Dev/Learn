"""Checks for invoice_check.py. They need no model.

    python3.11 test_invoice_check.py              your file
    python3.11 test_invoice_check.py --solution   the answer
"""
import copy
import sys
import unittest
from pathlib import Path

if "--solution" in sys.argv:
    sys.argv.remove("--solution")
    sys.path.insert(0, str(Path(__file__).resolve().parent / "solution"))
from invoice_check import check_invoice
from make_files import TRUTH


class InvoiceTest(unittest.TestCase):
    def setUp(self):
        self.data = copy.deepcopy(TRUTH)

    def test_correct_invoice(self):
        self.assertEqual(check_invoice(self.data), [])

    def test_wrong_digit_in_a_line(self):
        self.data["lines"][1]["amount"] = "222.84"
        self.assertEqual(len(check_invoice(self.data)), 2)  # the line, and the sum of the lines

    def test_wrong_tax(self):
        self.data["tax"] = "418.80"
        self.assertEqual(len(check_invoice(self.data)), 2)  # the tax, and the total

    def test_wrong_total(self):
        self.data["total"] = "2681.51"
        problems = check_invoice(self.data)
        self.assertEqual(len(problems), 1)
        self.assertIn("2618.51", problems[0])

    def test_unreadable_amount(self):
        self.data["net"] = "?"
        self.assertEqual(len(check_invoice(self.data)), 1)

    def test_a_wrong_date_is_not_found(self):
        self.data["date"] = "2026-11-08"
        self.assertEqual(check_invoice(self.data), [])  # this check cannot see it. Know the limits of your tools.


if __name__ == "__main__":
    unittest.main()
