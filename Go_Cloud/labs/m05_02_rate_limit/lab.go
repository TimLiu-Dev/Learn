package limit

import (
	"net/http"
	"sync"
	"time"
)

type bucket struct {
	tokens float64
	at     time.Time // when tokens was last calculated
}

// Limiter gives every key its own token bucket. A new key starts with a full bucket.
type Limiter struct {
	Rate  float64 // tokens per second
	Burst float64 // size of the bucket

	mu      sync.Mutex
	buckets map[string]*bucket
}

// Allow takes one token for key. If there is none, it returns false and the time
// until one token will be available. A refused request does not use up anything.
func (l *Limiter) Allow(key string, now time.Time) (ok bool, retryAfter time.Duration) {
	// TODO: refill = seconds since the last time * Rate, never above Burst.
	return true, 0
}

// Shed lets at most maxInFlight requests run in next at the same time.
// Others are answered at once with 503 and the header Retry-After: 1. They never wait.
// A panic in next must not use up a place forever.
func Shed(maxInFlight int, next http.Handler) http.Handler {
	// TODO: a buffered channel works as a set of places; use select with default.
	return next
}
