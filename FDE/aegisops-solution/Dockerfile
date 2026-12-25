# Stage 1: build the browser app
FROM node:24-slim AS web
WORKDIR /web
COPY apps/workbench/package.json apps/workbench/package-lock.json ./
RUN npm ci
COPY apps/workbench ./
RUN npm run build

# Stage 2: install exactly the locked Python packages
FROM python:3.13-slim AS packages
COPY --from=ghcr.io/astral-sh/uv:latest /uv /usr/local/bin/uv
WORKDIR /app
COPY pyproject.toml uv.lock ./
RUN uv sync --locked --no-default-groups

# Stage 3: what runs. No compiler, no npm, no uv, no tests.
FROM python:3.13-slim
RUN useradd --uid 10001 --no-create-home app
WORKDIR /app
COPY --from=packages /app/.venv .venv
COPY services services
COPY configs configs
COPY db db
COPY data data
COPY --from=web /web/dist apps/workbench/dist
ENV PATH="/app/.venv/bin:$PATH" PYTHONUNBUFFERED=1 PYTHONDONTWRITEBYTECODE=1
USER 10001
EXPOSE 8000
CMD ["uvicorn", "services.api:app", "--host", "0.0.0.0", "--port", "8000"]
