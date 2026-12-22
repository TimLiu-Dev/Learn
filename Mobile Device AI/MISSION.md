# Mission: Mobile On-Device AI Engineering (2027)

## Why
As a junior Android developer entering 2027, I want to learn mobile on-device AI end-to-end—from hardware physics and turnkey Android APIs through quantization, NPU acceleration, RAG/agents, and production MLOps—so I can build **two resume-ready capstone projects (Mid-Level and Senior-Level)** and land an Android / On-Device AI engineering role.

## Success looks like
- Explain and calculate memory bandwidth, KV-cache, quantization, and thermal tradeoffs on a real flagship phone (Samsung Galaxy S25 Ultra, Snapdragon 8 Elite / SM8750).
- Ship **Capstone 1 (Mid-Level): EdgeLens AI** — offline voice + multimodal RAG Android app using `ML Kit GenAI` (`AICore`) with `LiteRT-LM` fallback, hybrid search, and measured CPU vs GPU vs Hexagon NPU benchmarks.
- Ship **Capstone 2 (Senior-Level): PocketAgent Runtime** — custom fine-tuned/distilled model (M5 Max) lowered to QNN HTP / ExecuTorch (Z13) running constrained tool-calling, hybrid edge-cloud routing, differential OTA, and regression CI on S25 Ultra with a 2-page System Design RFC.
- Pass technical screens and system-design interviews covering post-NNAPI Android AI architecture, memory/LMK safety, quantization, NPU fallbacks, and production reliability.

## Constraints
- Target platform: Android (Kotlin, Jetpack Compose, Coroutines, NDK/JNI) in late 2026 / 2027.
- Hardware lab:
  - **MacBook Pro M5 Max (128GB unified memory)**: Android Studio, MLX / PyTorch MPS fine-tuning, local teacher LLMs & eval judges.
  - **ROG Flow Z13 (128GB unified memory)**: Linux/WSL2 compiler box for Qualcomm `QNN SDK`, `ExecuTorch`, `ai-edge-torch`, Docker pipelines.
  - **Samsung Galaxy S25 Ultra (512GB, SM8750, 12GB RAM)**: Physical profiling, thermal curves, `AICore`, Hexagon NPU, battery/PSS measurements.
- Preferred learning style: self-contained interactive HTML lessons with live runnable code checks (hints + final answer), balanced multiple-choice quizzes explaining why every choice is right or wrong, and printable references.

## Out of scope
- Cloud-only LLM wrapper apps with no on-device execution or hardware grounding.
- iOS / CoreML deep dives (focus is Android / Snapdragon first; transfer concepts later if needed).
- Deprecated Android NNAPI tutorials (replaced post-Android 15 by LiteRT, LiteRT-LM, ExecuTorch, and vendor backends like QNN).
- Pretraining foundation models from scratch.
