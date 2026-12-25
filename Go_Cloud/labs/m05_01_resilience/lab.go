package resilience

import (
	"context"
	"errors"
	"sync"
	"time"
)

// ErrPermanent marks errors that a retry cannot fix. Wrap it: fmt.Errorf("...: %w", ErrPermanent).
var ErrPermanent = errors.New("permanent failure")

// Retry calls op up to attempts times and waits base, 2*base, 4*base... between the calls.
// It returns nil on success. It stops at once for ErrPermanent, and when ctx ends while
// waiting. It does not wait after the last attempt. The returned error wraps op's last error.
func Retry(ctx context.Context, attempts int, base time.Duration, op func(context.Context) error) error {
	// TODO
	return op(ctx)
}

var ErrOpen = errors.New("circuit breaker is open")

// Breaker opens after MaxFailures failures in a row and stays open for OpenFor.
// After that, one trial call passes: success closes the breaker, failure opens it again.
// It is safe for concurrent use.
type Breaker struct {
	MaxFailures int
	OpenFor     time.Duration

	mu        sync.Mutex
	failures  int
	openUntil time.Time
	trial     bool // a trial call is running
}

// Do calls op, or returns ErrOpen without calling it. It must not hold mu while op runs.
func (b *Breaker) Do(op func() error) error {
	// TODO
	return op()
}
