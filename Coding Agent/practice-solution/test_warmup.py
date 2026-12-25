import pytest
from warmup import Message, add_message, parse_line, read_conversation, texts_by_role, total_tokens


def test_total_tokens():
    assert total_tokens([Message("user", "a", 3), Message("user", "b"), Message("assistant", "c", 4)]) == 7


def test_texts_by_role():
    messages = [Message("user", "a"), Message("assistant", "b"), Message("user", "c")]
    assert texts_by_role(messages) == {"user": ["a", "c"], "assistant": ["b"]}


def test_add_message_changes_nothing_else():
    old = [Message("user", "a")]
    assert len(add_message(Message("user", "b"), old)) == 2 and len(old) == 1
    assert len(add_message(Message("user", "x"))) == len(add_message(Message("user", "y"))) == 1


def test_parse_line():
    assert parse_line("user: Hello: again") == Message("user", "Hello: again")
    with pytest.raises(ValueError, match="no colon here"):
        parse_line("no colon here")


def test_read_conversation(tmp_path):
    file = tmp_path / "talk.txt"
    file.write_text("user: Hi\n\nassistant: Grüß dich\n", encoding="utf-8")
    assert read_conversation(file) == [Message("user", "Hi"), Message("assistant", "Grüß dich")]
