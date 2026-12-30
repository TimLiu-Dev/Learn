# A stand-in for vLLM without GPU and model. Build it from the course folder:
#   docker build -f practice/49-kubernetes/fake-gpu.Dockerfile -t fake-gpu:1 practice
FROM python:3.11.18-slim-trixie@sha256:460ebf263e489b10d56154d7e3f4380623a3dbbb28c1c71d49a0a9766864801d
ENV PYTHONDONTWRITEBYTECODE=1 PYTHONUNBUFFERED=1
WORKDIR /app
COPY 48-release/requirements-image.txt ./
RUN pip install --no-cache-dir --require-hashes -r requirements-image.txt
COPY 47-vllm/fake_gpu.py ./
USER 10001:10001
ENTRYPOINT ["python", "fake_gpu.py", "--host", "0.0.0.0", "--port", "8000"]
