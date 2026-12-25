"""Lesson L01: train, validate and test a tiny digit classifier.

Run:  python train_digits.py
Makes: digits.pt (weights) and digits_test.pt (the test split, reused in L10 and L17)
"""
import torch
from sklearn.datasets import load_digits
from sklearn.model_selection import train_test_split
from torch import nn

torch.manual_seed(0)


class DigitNet(nn.Module):
    """8x8 grey image (64 numbers) -> 10 scores, one per digit."""

    def __init__(self):
        super().__init__()
        self.net = nn.Sequential(nn.Linear(64, 64), nn.ReLU(), nn.Linear(64, 10))

    def forward(self, x):
        return self.net(x)


def accuracy(model, x, y):
    with torch.no_grad():
        return (model(x).argmax(dim=1) == y).float().mean().item()


def main():
    data = load_digits()
    x = torch.tensor(data.data, dtype=torch.float32) / 16.0  # pixels 0..16 -> 0..1
    y = torch.tensor(data.target)

    # 60% train, 20% validation, 20% test. The test part is used once, at the very end.
    idx_train, idx_rest = train_test_split(range(len(y)), test_size=0.4, random_state=0, stratify=y)
    idx_val, idx_test = train_test_split(idx_rest, test_size=0.5, random_state=0, stratify=y[idx_rest])

    model = DigitNet()
    optimizer = torch.optim.Adam(model.parameters(), lr=1e-3)
    loss_fn = nn.CrossEntropyLoss()

    best_val, best_state = 0.0, None
    for epoch in range(1, 61):
        model.train()
        order = torch.randperm(len(idx_train))
        for start in range(0, len(order), 32):
            batch = [idx_train[i] for i in order[start:start + 32]]
            loss = loss_fn(model(x[batch]), y[batch])  # 1. how wrong are we?
            optimizer.zero_grad()
            loss.backward()                            # 2. which way should each weight move?
            optimizer.step()                           # 3. move every weight a little
        model.eval()
        val = accuracy(model, x[idx_val], y[idx_val])
        if val > best_val:
            best_val = val
            best_state = {k: v.clone() for k, v in model.state_dict().items()}
        if epoch % 10 == 0:
            train = accuracy(model, x[idx_train], y[idx_train])
            print(f"epoch {epoch:2d}  loss {loss.item():.3f}  train {train:.3f}  val {val:.3f}")

    model.load_state_dict(best_state)
    print(f"\nTEST accuracy: {accuracy(model, x[idx_test], y[idx_test]):.3f}")

    # Accuracy hides which digits fail, so look at every class.
    predicted = model(x[idx_test]).argmax(dim=1)
    print("digit  precision  recall")
    for digit in range(10):
        hit = ((predicted == digit) & (y[idx_test] == digit)).sum().item()
        said = (predicted == digit).sum().item()
        real = (y[idx_test] == digit).sum().item()
        print(f"  {digit}      {hit / max(said, 1):.2f}      {hit / real:.2f}")

    torch.save(model.state_dict(), "digits.pt")
    torch.save({"x": x[idx_test], "y": y[idx_test], "calib": x[idx_train][:200]}, "digits_test.pt")


if __name__ == "__main__":
    main()
