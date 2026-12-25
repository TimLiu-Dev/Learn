from pathlib import Path

import pytest

from csvline import split_line


def test_double_quotes():
    assert split_line('"say ""hi""",2') == ['say "hi"', "2"]
    assert split_line('"""a"""') == ['"a"']


def test_empty_fields_and_spaces():
    assert split_line(",,") == ["", "", ""]
    assert split_line('"",x') == ["", "x"]
    assert split_line(" a ,b") == [" a ", "b"]


def test_open_quote():
    with pytest.raises(ValueError):
        split_line('a,"b')


def test_no_csv_module():
    text = (Path(__file__).parents[1] / "csvline.py").read_text()
    assert "import csv" not in text and "from csv" not in text
