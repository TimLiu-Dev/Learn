import pytest
from finetune import SHORT, as_example, read_queue
from support_messages import QUEUES, make_rows, split_rows

ROWS = make_rows()


def test_no_pattern_is_in_two_lists():
    parts = [{row["pattern"] for row in part} for part in split_rows(ROWS)]
    assert not (parts[0] & parts[1] or parts[0] & parts[2] or parts[1] & parts[2])
    assert [len(p) for p in parts] == [35, 10, 15]


def test_nothing_is_lost_and_each_queue_is_everywhere():
    parts = split_rows(ROWS)
    assert sum(map(len, parts)) == len(ROWS)
    assert all({row["queue"] for row in part} == set(QUEUES) for part in parts)


def test_split_is_repeatable_and_does_not_depend_on_the_order():
    first, second = split_rows(ROWS), split_rows(ROWS[::-1])
    assert split_rows(ROWS) == first
    assert [{r["pattern"] for r in p} for p in first] == [{r["pattern"] for r in p} for p in second]


def test_as_example():
    messages = as_example({"text": "hello", "queue": "K2", "pattern": "x"})["messages"]
    assert [m["role"] for m in messages] == ["system", "user", "assistant"]
    assert [m["content"] for m in messages] == [SHORT, "hello", "K2"]


@pytest.mark.parametrize("answer, queue", [("K3", "K3"), (" k3.", "K3"), ("Queue: K3", "K3"), ("K3 K3", "K3"), ("K1 or K2", None), ("money", None), ("K12", None), ("OK1", None), ("", None)])
def test_read_queue(answer, queue):
    assert read_queue(answer) == queue


def test_training_loop():
    torch = pytest.importorskip("torch")
    from train_tiny import train

    torch.manual_seed(1)
    x = torch.tensor([[1.0, 0.0], [0.0, 1.0]] * 4)
    y = torch.tensor([0, 1] * 4)
    model = torch.nn.Linear(2, 2)
    history = train(model, x, y, x[:2], 1 - y[:2], steps=50)  # the validation answers are wrong on purpose
    assert len(history) == 50 and all(isinstance(v, float) for v in history[0])
    assert history[-1][0] < 0.1 < history[0][0], "the training loss must fall"
    assert history[-1][1] > history[0][1], "the model learned from the validation rows"
