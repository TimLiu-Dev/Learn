# Stage 4 added: On-Device Android AI (Path C-over-A)

On 2026-12-27 the learner asked to add an On-Device Android AI specialty based on their Path C blueprint, explicitly asking to add or remove anything beneficial for their lessons.

**Evidence:** The learner's message (2026-12-27) and Kotlin/Android background (`0001`).

**Decisions:**
- **Added Stage 4 (`0054`–`0058`)** targeting **Path C-over-A** (Kotlin Android + LiteRT-LM / ExecuTorch / ML Kit GenAI + Python FastAPI cloud fallback):
  - `0054`: Layer 1–3 architecture, Android lifecycle (`onTrimMemory`), CameraX drop-oldest backpressure, minimal zero-copy `ByteBuffer`/JNI bridge.
  - `0055`: LiteRT / LiteRT-LM (`CompiledModel` API), ExecuTorch 1.0+ (XNNPACK + QNN), ONNX Runtime (`ORT-GenAI`), and `llama.cpp` (`GGUF`).
  - `0056`: PTQ vs. QAT, KV-cache memory math, prefill vs. decode bottlenecks, and QNN/Hexagon NPU→CPU fallback debugging.
  - `0057`: TTFT, tok/s, peak PSS, battery drain, and 15-minute sustained thermal throttling benchmarks (`PowerManager.getThermalHeadroom`).
  - `0058`: Deterministic privacy/offline/thermal/cost hybrid router, signed model OTA delivery with rollback, and Path C-over-A capstone.
- **Deliberately trimmed (deferred unless branching to Path C-over-B embedded/robotics):** building runtimes with Bazel from source, NVIDIA TensorRT/Triton, Intel OpenVINO, TinyML/`CMSIS-NN`, and OpenCV/sensor fusion/ROS 2.
