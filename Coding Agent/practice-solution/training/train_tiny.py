"""Train a very small model with PyTorch:  python train_tiny.py

It counts words and learns one number for each pair (word, queue). It has no idea of grammar, and it is ready in seconds.
"""

import re

import torch
from torch import nn

from support_messages import QUEUES, make_rows, split_rows, test_sample


def words(text: str) -> list[str]:
    return re.findall(r"[a-z]+", text.lower())


def vocabulary(rows: list[dict]) -> dict[str, int]:
    """Only from the training rows. The words of the test rows are not known at training time."""
    return {word: i for i, word in enumerate(sorted({w for row in rows for w in words(row["text"])}))}


def to_tensors(rows: list[dict], vocab: dict[str, int]) -> tuple[torch.Tensor, torch.Tensor]:
    """x: one line for each row, with 1.0 for every known word in it. y: the number of the queue."""
    x = torch.zeros(len(rows), len(vocab))
    for i, row in enumerate(rows):
        for word in words(row["text"]):
            if word in vocab:
                x[i, vocab[word]] = 1.0
    return x, torch.tensor([QUEUES.index(row["queue"]) for row in rows])


def accuracy(model: nn.Module, x: torch.Tensor, y: torch.Tensor) -> float:
    with torch.no_grad():  # we only look, so PyTorch does not have to remember how to go back
        return (model(x).argmax(dim=1) == y).float().mean().item()


def train(model: nn.Module, x: torch.Tensor, y: torch.Tensor, x_valid: torch.Tensor, y_valid: torch.Tensor, steps: int = 200, rate: float = 0.05) -> list[tuple[float, float]]:
    """The training loop. Return [(training loss, validation loss), ...], one pair for each step.

    Before the loop: loss_of = nn.CrossEntropyLoss() and optimizer = torch.optim.Adam(model.parameters(), lr=rate).
    In each step: 1. optimizer.zero_grad()  2. loss = loss_of(model(x), y)  3. loss.backward()  4. optimizer.step()
    Then calculate the validation loss inside torch.no_grad(). Never call backward() on it: the model must not learn from it.
    Store plain numbers with .item().
    """
    # >>> your part: train
    loss_of, optimizer = nn.CrossEntropyLoss(), torch.optim.Adam(model.parameters(), lr=rate)
    history = []
    for _ in range(steps):
        optimizer.zero_grad()
        loss = loss_of(model(x), y)
        loss.backward()
        optimizer.step()
        with torch.no_grad():
            history.append((loss.item(), loss_of(model(x_valid), y_valid).item()))
    return history
    # <<< end


def main() -> None:
    torch.manual_seed(1)
    train_rows, valid_rows, test_rows = split_rows(make_rows())
    vocab = vocabulary(train_rows)
    x, y = to_tensors(train_rows, vocab)
    x_valid, y_valid = to_tensors(valid_rows, vocab)
    model = nn.Linear(len(vocab), len(QUEUES))
    history = train(model, x, y, x_valid, y_valid)
    for step in (0, 9, 49, 99, 199):
        print(f"step {step + 1:3}  training loss {history[step][0]:.2f}  validation loss {history[step][1]:.2f}")
    print(f"{sum(p.numel() for p in model.parameters())} parameters")
    print(f"right: training {accuracy(model, x, y):.0%}, validation {accuracy(model, x_valid, y_valid):.0%}, test {accuracy(model, *to_tensors(test_rows, vocab)):.0%}")
    print(f"{round(60 * accuracy(model, *to_tensors(test_sample(make_rows()), vocab)))} of the 60 messages that finetune.py also uses")


if __name__ == "__main__":
    main()
