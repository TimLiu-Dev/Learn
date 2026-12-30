# One image, three commands: web, worker, fake-model. No model, no config, no key.
#   pip wheel --no-deps -w wheels ~/code/agent-team .
#   docker build -f deploy/Dockerfile -t private-ai:1 .
FROM python:3.11.18-slim-trixie@sha256:460ebf263e489b10d56154d7e3f4380623a3dbbb28c1c71d49a0a9766864801d
ENV PYTHONDONTWRITEBYTECODE=1 PYTHONUNBUFFERED=1
WORKDIR /app
COPY deploy/requirements-image.txt ./
RUN pip install --no-cache-dir --require-hashes -r requirements-image.txt
COPY wheels /wheels
RUN pip install --no-cache-dir --no-deps /wheels/*.whl
# The invented documents. Real ones are never in an image: mount them over this folder.
COPY documents /documents
USER 10001:10001
ENTRYPOINT ["python", "-m", "private_ai", "--config", "/config/platform.toml"]
