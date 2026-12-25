package probes

import (
	"context"
	"net/http"
	"sync/atomic"
	"time"
)

// Health serves the probes. Check pings what the service cannot work without.
type Health struct {
	Check        func(ctx context.Context) error
	CheckTimeout time.Duration
	draining     atomic.Bool
}

// Livez answers 200 as long as the process can answer. It must not call Check.
func (h *Health) Livez(w http.ResponseWriter, r *http.Request) {
	// TODO: is this really the right place for a dependency check?
	if err := h.Check(r.Context()); err != nil {
		w.WriteHeader(http.StatusServiceUnavailable)
	}
}

// Readyz answers 503 while draining, or if Check fails or takes longer than CheckTimeout.
// Otherwise it answers 200.
func (h *Health) Readyz(w http.ResponseWriter, r *http.Request) {
	// TODO
}

// Step is one part of the shutdown, such as stopping the HTTP server or closing the pool.
type Step func(ctx context.Context) error

// Drain marks the service as not ready, waits for delay so that load balancers notice,
// then runs the steps in order. All steps share one deadline of timeout, which starts
// after the delay. A failing step does not stop the later ones; all errors are returned.
func (h *Health) Drain(delay, timeout time.Duration, steps ...Step) error {
	// TODO
	return nil
}
