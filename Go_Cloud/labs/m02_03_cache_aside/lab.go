package cache

import (
	"context"
	"errors"
	"sync"
	"time"
)

var ErrMiss = errors.New("cache miss")

type Cache interface {
	Get(ctx context.Context, key string) (string, error) // ErrMiss, or a connection error
	Set(ctx context.Context, key, value string, ttl time.Duration) error
}

// call is one load in progress. done is closed when val and err are ready to read.
type call struct {
	done chan struct{}
	val  string
	err  error
}

type Loader struct {
	Cache Cache
	Load  func(ctx context.Context, key string) (string, error)
	TTL   time.Duration

	mu    sync.Mutex
	calls map[string]*call
}

// Jitter returns ttl changed by -10% to +10%. r is a random number from 0 up to 1.
func Jitter(ttl time.Duration, r float64) time.Duration {
	// TODO: r=0 gives 90% of ttl, r=0.5 gives ttl, and r near 1 gives almost 110%.
	return ttl
}

// Get returns the cached value or loads it. Concurrent misses for one key share one Load.
func (l *Loader) Get(ctx context.Context, key string) (string, error) {
	// TODO:
	// 1. Return a cache hit. Treat ANY cache error as a miss.
	// 2. Under l.mu: if l.calls[key] exists, unlock and wait for its done channel.
	// 3. Otherwise register a new call, unlock, Load, and Set on success.
	// 4. Remove the call from the map, then close done.
	return l.Load(ctx, key)
}
