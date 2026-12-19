from lib import *
secs=[
sec('Machine learning basics (%s)'%E(9),[
 ('Loss','MSE = mean((ŷ − y)²): one number to minimise'),
 ('Gradient descent','w ← w − α·∂L/∂w; α too big diverges, too small crawls'),
 ('Feature scaling','standardise (x − mean)/sd with <b>training</b> stats only ★'),
 ('Logistic','ŷ = σ(w·x + b), σ(z) = 1/(1 + e<sup>−z</sup>); gradient (ŷ − y)·x'),
 ('Log loss','−[y·ln ŷ + (1 − y)·ln(1 − ŷ)]: punishes confident mistakes'),
 ('Precision / recall','TP/(TP+FP) · TP/(TP+FN); F1 = harmonic mean'),
 ('Rare class ★','accuracy lies (99% by always saying no): read the confusion matrix'),
 ('Splits','train fits · validation tunes · test reports once'),
 ('Regularise','L2: + λ·Σw² shrinks weights against overfitting'),
 ('Leakage ★','test or future information in training: too-good scores'),
],E(9)+' · <a href="https://developers.google.com/machine-learning/crash-course">Google ML Crash Course</a> · <a href="https://scikit-learn.org/stable/common_pitfalls.html">scikit-learn pitfalls</a>'),
sec('Neural nets &amp; LLMs (%s)'%E(10),[
 ('MLP','layers of w·x + b → activation (ReLU); stacking adds curves'),
 ('Backprop','chain rule from the loss backwards, layer by layer'),
 ('Gradient check','compare with (L(w+ε) − L(w−ε)) / 2ε'),
 ('BPE','start from bytes; merge the most frequent pair, repeat → token vocabulary'),
 ('Embedding','token → vector; cosine = a·b / (|a|·|b|)'),
 ('Attention','softmax(QKᵀ/√d)·V: each token mixes the others by relevance'),
 ('Sampling','logits/T → softmax; top-p keeps the smallest set with mass ≥ p'),
 ('Context window','max tokens in + out; cost and latency grow with tokens'),
 ('Hallucination ★','fluent ≠ true: ground in sources, check the claims'),
],E(10)+' · <a href="https://arxiv.org/abs/1706.03762">Vaswani et al. 2017</a> · <a href="https://www.deeplearningbook.org/">Goodfellow et al.</a>'),
part('e11.html'),
part('e12.html'),
]
head='''<!doctype html>
<html lang="en">
<head>
<meta charset="utf-8">
<meta name="viewport" content="width=device-width, initial-scale=1">
<title>AI &amp; Machine Learning</title>
<link rel="stylesheet" href="../assets/course.css">
</head>
<body>
<main class="sheet-page">
<div class="kicker">CS Fundamentals · Reference · from electives %s</div>
<h1>AI &amp; Machine Learning</h1>
<p class="subtitle">The AI electives on one page: training a model by gradient descent, measuring it honestly, neural nets and how LLMs produce text, then building with LLM APIs and searching vectors. Every section is elective. Rows marked ★ are the traps.</p>

<div class="sheet">
'''%(', '.join(E(i) for i in (9,10,11,12)))
open(REF+'ai-and-ml.html','w').write(head+'\n'.join(secs)+'\n</div>\n<!--v7-->\n</main>\n</body>\n</html>\n')
print('ai ok')
