# syntax=docker/dockerfile:1

# --- Build stage: runs on your machine's CPU, cross-compiles for the target CPU ---
FROM --platform=$BUILDPLATFORM golang:1.27-alpine AS builder
WORKDIR /build

# Copy module files first so dependency downloads are cached between code changes.
# Milestone 1 adds dependencies: change this line to `COPY go.mod go.sum ./`.
COPY go.mod ./
RUN go mod download
COPY . .

# CGO_ENABLED=0 makes a fully static binary. PGO switches on by itself once
# cmd/server/default.pgo exists (Milestone 7).
ARG TARGETOS TARGETARCH
RUN CGO_ENABLED=0 GOOS=$TARGETOS GOARCH=$TARGETARCH go build \
    -trimpath -ldflags="-s -w -X main.version=2027.1.0" \
    -o /build/ledger-service ./cmd/server

# --- Final stage: no shell, no package manager, CA certificates included ---
FROM gcr.io/distroless/static-debian13:nonroot
WORKDIR /app
COPY --from=builder /build/ledger-service /app/ledger-service
USER 65532:65532
EXPOSE 8080 9090
ENTRYPOINT ["/app/ledger-service"]
