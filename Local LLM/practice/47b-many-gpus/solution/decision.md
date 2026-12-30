# One possible answer (calculated, not measured)

## Case A: one model that fits on each machine

Two copies, with your gateway in front. Only text travels, so the home network is good enough.
A split would make one answer slower: the layers wait for each other, and the Z13 reads its half at 256 GB/s.
I would measure: tokens per second of both copies together, and how often a conversation changes the machine and loses its cache.

## Case B: one model that fits on neither

Example: GLM-5.3-Flash 320B-A18B with 4.7 bits.
- File: 320 × 4.7 ÷ 8 = 188 GB. Mac 115.4 + Z13 96 = 211.4 GB, so 23 GB stay free for conversations.
- Read for one token: 18 × 4.7 ÷ 8 = 10.6 GB. If the split follows the memory: 5.8 GB on the Mac, 4.8 GB on the Z13.
- Ceiling: 1 ÷ (5.8 ÷ 614 + 4.8 ÷ 256) = 35 tokens/s. Mixture-of-experts models reached a third to two thirds of the ceiling in Lesson 1, so 12 to 24. The network takes more from this.
- Only your test set (Lesson 19) can say if this model is so much better than Qwen4 on the Mac alone.

## Case C: the company

- Conversations: 10 × 12,300 tokens × 327,680 bytes = 40 GB. With the weights 113 GB. Two GPUs of 80 GB, minus 2 GB each for the program, give 156 GB. So one copy = 2 GPUs, split across every layer, on a machine with NVLink.
- 15 ÷ 2 = 7.5, so 8 copies = 16 GPUs, and a router that knows the prefix cache.
- First question: what limits one copy to 2 requests per second? If long prompts disturb the answers, test chunked prefill first, then separate machines for reading and writing. A second good question: does a smaller model pass the test set?
