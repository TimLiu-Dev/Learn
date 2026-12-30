# The image of the gateway. It holds the program and nothing else: no model, no config, no key.
# The digest after @ names exactly one image. The tag alone can point to another image tomorrow.
FROM python:3.11.18-slim-trixie@sha256:460ebf263e489b10d56154d7e3f4380623a3dbbb28c1c71d49a0a9766864801d

ENV PYTHONDONTWRITEBYTECODE=1 PYTHONUNBUFFERED=1
WORKDIR /app

# First the packages, then the program: if only the program changes, Docker keeps the packages from its cache.
COPY requirements-image.txt ./
RUN pip install --no-cache-dir --require-hashes -r requirements-image.txt

COPY gateway.py ./

# Not root. Kubernetes can check this only if it is a number.
USER 10001:10001
EXPOSE 9000

# As a list, so that Python itself gets the stop signal and can finish running answers.
CMD ["python", "gateway.py", "/config/config.toml", "--host", "0.0.0.0", "--port", "9000"]
