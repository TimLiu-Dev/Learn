FROM python:3.12-slim
WORKDIR /app
RUN useradd --create-home app
# The server does not run as administrator, so it needs its own folder for the traces.
RUN mkdir traces && chown app traces
# The embedding model goes into the image. Otherwise every new container downloads it at the first question.
ENV FASTEMBED_CACHE_PATH=/opt/fastembed
# >>> your part: order the steps so that a change in the code does not install all packages again
# ... Copy requirements.txt and install it first. Then load the embedding model:
# ... RUN python -c "from fastembed import TextEmbedding; TextEmbedding('BAAI/bge-small-en-v1.5')"
# ... Then copy assistant/, docs/ and static/. Never copy .env.
COPY requirements.txt .
RUN pip install --no-cache-dir -r requirements.txt
RUN python -c "from fastembed import TextEmbedding; TextEmbedding('BAAI/bge-small-en-v1.5')"
COPY assistant/ assistant/
COPY docs/ docs/
COPY static/ static/
# <<< end
USER app
EXPOSE 8200
HEALTHCHECK CMD python -c "import urllib.request; urllib.request.urlopen('http://127.0.0.1:8200/health')"
CMD ["uvicorn", "assistant.api:app", "--host", "0.0.0.0", "--port", "8200"]
