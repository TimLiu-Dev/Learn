package testingsynctest

import (
	"context"
	"sync"
	"time"
)

// SafeBag is a concurrency-safe counter map tested with `go test -race`.
type SafeBag struct {
	mu     sync.Mutex
	counts map[string]int
}

func NewSafeBag() *SafeBag {
	return &SafeBag{counts: make(map[string]int)}
}

// Add increments key safely across concurrent goroutines.
func (b *SafeBag) Add(key string) {
	// TODO: Protect map mutation with b.mu.Lock()/Unlock().
	b.counts[key]++
}

func (b *SafeBag) Get(key string) int {
	b.mu.Lock()
	defer b.mu.Unlock()
	return b.counts[key]
}

// RetryAfterDelay waits for delay or returns early if ctx cancels.
// Tested instantaneously with Go 1.25's testing/synctest virtual clock!
func RetryAfterDelay(ctx context.Context, delay time.Duration) error {
	// TODO: Wait using time.NewTimer(delay) (always Stop timer on exit) and select on ctx.Done().
	_ = time.NewTimer
	return nil
}

// BackoffCase is one row of a table-driven test.
type BackoffCase struct {
	Name    string
	Attempt int
	Want    time.Duration
}

// BackoffCases is the test table YOU write for a function with this contract:
//
//	backoff(attempt) = 100ms * 2^attempt, capped at 2s; a negative attempt counts as 0.
//
// The suite runs your rows against a correct implementation (all must pass) and
// against five buggy ones (each bug must be caught by at least one row).
func BackoffCases() []BackoffCase {
	// TODO: Return rows such as {"first retry", 0, 100 * time.Millisecond}.
	// Think about growth, the exact cap boundary, far past the cap, and negatives.
	return nil
}
