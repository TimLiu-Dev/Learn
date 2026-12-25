package main

import (
	"context"
	"encoding/json"
	"errors"
	"fmt"
	"log/slog"
	"net/http"
	"os"
	"os/signal"
	"runtime"
	"sync"
	"sync/atomic"
	"syscall"
	"time"

	"gocloud/capstone/domain"
	"gocloud/capstone/outbox"
	"gocloud/capstone/pool"
)

var version = "2027.1.0"

type transferRequest struct {
	IdempotencyKey string `json:"idempotency_key"`
	FromAccountID  int64  `json:"from_account_id"`
	ToAccountID    int64  `json:"to_account_id"`
	AmountCents    int64  `json:"amount_cents"`
}

func main() {
	logger := slog.New(slog.NewJSONHandler(os.Stdout, &slog.HandlerOptions{Level: slog.LevelInfo}))
	slog.SetDefault(logger)

	if err := run(logger); err != nil {
		logger.Error("service stopped", slog.String("error", err.Error()))
		os.Exit(1)
	}
}

func run(logger *slog.Logger) error {
	// maxReplicas in k8s/deployment.yaml, then PostgreSQL's default max_connections.
	if err := pool.ValidatePoolConfig(pool.DefaultProductionSettings(), 10, 100); err != nil {
		return fmt.Errorf("pool config: %w", err)
	}

	engine := domain.NewLedgerEngine()
	engine.RegisterAccount(1001, 1_000_000)
	engine.RegisterAccount(1002, 500_000)

	publisher := &outbox.MockKafkaPublisher{}
	processor := outbox.NewOutboxProcessor(publisher, 100, 100*time.Millisecond)

	ctx, stop := signal.NotifyContext(context.Background(), os.Interrupt, syscall.SIGTERM)
	defer stop()

	// The worker has its own context so it keeps publishing while HTTP requests drain.
	workerCtx, stopWorker := context.WithCancel(context.Background())
	defer stopWorker()
	var wg sync.WaitGroup
	wg.Go(func() { _ = processor.Run(workerCtx) })

	var ready atomic.Bool
	ready.Store(true)

	apiMux := http.NewServeMux()
	apiMux.HandleFunc("POST /v1/ledger/transfer", func(w http.ResponseWriter, r *http.Request) {
		var req transferRequest
		if err := json.NewDecoder(http.MaxBytesReader(w, r.Body, 1<<20)).Decode(&req); err != nil {
			http.Error(w, "invalid JSON payload", http.StatusBadRequest)
			return
		}
		if req.IdempotencyKey == "" {
			http.Error(w, "idempotency_key is required", http.StatusBadRequest)
			return
		}
		tx := domain.Transaction{
			IdempotencyKey: req.IdempotencyKey,
			CreatedAt:      time.Now(),
			Entries: []domain.LedgerEntry{
				{AccountID: req.FromAccountID, Amount: req.AmountCents, Type: domain.Debit},
				{AccountID: req.ToAccountID, Amount: req.AmountCents, Type: domain.Credit},
			},
		}
		if err := engine.ExecuteTransaction(tx); err != nil {
			status := http.StatusUnprocessableEntity
			if errors.Is(err, domain.ErrDuplicateIdempotency) {
				status = http.StatusConflict
			}
			http.Error(w, err.Error(), status)
			return
		}
		payload, _ := json.Marshal(req)
		processor.Enqueue(fmt.Sprintf("tx-%s", req.IdempotencyKey), "transfer.completed", payload)
		w.Header().Set("Content-Type", "application/json")
		w.WriteHeader(http.StatusCreated)
		_ = json.NewEncoder(w).Encode(map[string]any{"status": "committed"})
	})

	metricsMux := http.NewServeMux()
	metricsMux.HandleFunc("GET /healthz", func(w http.ResponseWriter, r *http.Request) {
		w.WriteHeader(http.StatusOK)
		_, _ = w.Write([]byte("ok"))
	})
	metricsMux.HandleFunc("GET /readyz", func(w http.ResponseWriter, r *http.Request) {
		if !ready.Load() {
			http.Error(w, "draining", http.StatusServiceUnavailable)
			return
		}
		w.WriteHeader(http.StatusOK)
		_, _ = w.Write([]byte("ready"))
	})
	metricsMux.HandleFunc("GET /metrics", func(w http.ResponseWriter, r *http.Request) {
		pub, fail := processor.Stats()
		w.Header().Set("Content-Type", "text/plain; version=0.0.4")
		_, _ = fmt.Fprintf(w, "cloudscale_transactions_total %d\ncloudscale_outbox_published_total %d\ncloudscale_outbox_failed_total %d\n",
			engine.TotalTransactionsProcessed(), pub, fail)
	})

	apiSrv := newServer(":8080", apiMux)
	metricsSrv := newServer(":9090", metricsMux)

	serveErr := make(chan error, 2)
	for _, srv := range []*http.Server{apiSrv, metricsSrv} {
		go func() {
			if err := srv.ListenAndServe(); !errors.Is(err, http.ErrServerClosed) {
				serveErr <- fmt.Errorf("listen on %s: %w", srv.Addr, err)
			}
		}()
	}
	logger.Info("CloudScale Ledger booted",
		slog.String("version", version),
		slog.Int("gomaxprocs", runtime.GOMAXPROCS(0)),
	)

	select {
	case err := <-serveErr:
		return err
	case <-ctx.Done():
	}

	// Order matters: stop new traffic, finish requests, publish their events, then exit.
	logger.Info("shutting down")
	ready.Store(false)
	shutdownCtx, cancel := context.WithTimeout(context.Background(), 20*time.Second)
	defer cancel()
	err := apiSrv.Shutdown(shutdownCtx)
	stopWorker()
	wg.Wait()
	for {
		n, drainErr := processor.ProcessBatch(shutdownCtx)
		if err = errors.Join(err, drainErr); n == 0 || drainErr != nil {
			break
		}
	}
	return errors.Join(err, metricsSrv.Shutdown(shutdownCtx))
}

func newServer(addr string, handler http.Handler) *http.Server {
	return &http.Server{
		Addr:              addr,
		Handler:           handler,
		ReadHeaderTimeout: 5 * time.Second,
		ReadTimeout:       10 * time.Second,
		WriteTimeout:      15 * time.Second,
		IdleTimeout:       60 * time.Second,
	}
}
