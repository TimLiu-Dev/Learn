# Train two small models

For the lessons 0021 and 0022. The exercise: sort the support messages of Fernhill into five queues, K1 to K5. The codes are invented, so no model knows them.

You need a Mac with Apple silicon for the second part. Use a second environment, because these packages are large (about 1 GB on disk):

```bash
cd practice/training
python3.11 -m venv .venv-training
source .venv-training/bin/activate
pip install -r ../../requirements-training.txt
```

## Lesson 0021: a tiny model with PyTorch

1. Complete `split_rows` in `support_messages.py` and `train` in `train_tiny.py`. Check: `pytest -k "split or pattern or lost or loop"`
2. Run `python train_tiny.py`. Compare the training result with the test result. Where does the difference come from?

## Lesson 0022: a language model with LoRA

1. Complete `as_example` and `read_queue` in `finetune.py`. Check: `pytest`
2. Write down your guess: how many of 60 messages will be right with a short prompt, with the rules in the prompt, and after training?
3. Run:

```bash
python finetune.py data
python finetune.py measure     # downloads the model, about 350 MB
python finetune.py train       # less than a minute on a fast Mac
python finetune.py measure
```

4. The fair comparison. In a new terminal, in the course folder, with the normal environment: `python practice/training/large_model.py`

Now decide: would you use the adapter, the small classifier, or the large model with a prompt? Think of quality, cost per message, speed, private data, and the day when Fernhill adds a queue K6.
