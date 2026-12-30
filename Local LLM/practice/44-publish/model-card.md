---
license: apache-2.0
base_model: Qwen/Qwen3-0.6B
base_model_revision: c1899de289a04d12100db370d81485cdf75e47ca
language: en
library_name: mlx
pipeline_tag: text-generation
---
# Phone commands, Qwen3-0.6B, 8-bit

Turns one English request into one app command: ALARM, TIMER, REMIND, CALL or NONE.
Changed from Qwen/Qwen3-0.6B: trained with LoRA, fused, quantized to 8 bits with mlx-lm 0.32.2.

System prompt: `Turn the request into one app command.` Use it with thinking off.

## Results

100 requests, written one by one and not made from the training templates.
The author of the test was an AI model, not real users. An answer counts only if the whole command is right.

| Run | Right | Cases |
|---|---|---|
| tuned-8bit | 85 | 100 |
| base-rules | 25 | 100 |

95% interval for tuned-8bit: 77 to 91%. `base-rules` is the model without training, with all rules and 8 examples in the prompt.

## Limits

- Weak with "quarter to" and with unusual sentences: "beep at 2:30" gives NONE.
- English only. Not tested with speech input or with real users.
- Without am or pm, hours 1 to 5 mean the afternoon. This is a rule of the example app.
- Do not use it for alarms that somebody depends on, for example for medicine.

## Data

1,108 sentences from 86 templates, made by a program. No personal data. Licence of the data: CC0-1.0.
