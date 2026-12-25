package incident

import (
	"context"
	"fmt"
	"io"
	"sync"
)

type Backend func(ctx context.Context) (string, error)

// First asks all backends at the same time and returns the first success. The others are
// cancelled. If all fail, it returns an error that wraps
// one of theirs. If ctx ends first, it returns ctx.Err().
//
// INCIDENT 1: the goroutine count grows with every request.
func First(ctx context.Context, backends ...Backend) (string, error) {
	results := make(chan string)
	for _, b := range backends {
		go func() {
			if v, err := b(ctx); err == nil {
				results <- v
			}
		}()
	}
	return <-results, nil
}

// Recent remembers the last max IDs, to recognise repeated requests.
//
// INCIDENT 2: OOMKilled after three days.
type Recent struct {
	max  int
	mu   sync.Mutex
	seen map[string]bool
}

func NewRecent(max int) *Recent { return &Recent{max: max, seen: map[string]bool{}} }

// Add stores id and reports whether it was already known. When more than max IDs are
// stored, the oldest one is forgotten. A repeated ID does not become newer.
func (r *Recent) Add(id string) (known bool) {
	r.mu.Lock()
	defer r.mu.Unlock()
	known = r.seen[id]
	r.seen[id] = true
	return known
}

func (r *Recent) Len() int {
	r.mu.Lock()
	defer r.mu.Unlock()
	return len(r.seen)
}

// Counters counts requests for each route.
//
// INCIDENT 3: every request froze while a slow client was reading /metrics.
type Counters struct {
	mu sync.Mutex
	m  map[string]int
}

func (c *Counters) Inc(route string) {
	c.mu.Lock()
	defer c.mu.Unlock()
	if c.m == nil {
		c.m = map[string]int{}
	}
	c.m[route]++
}

// Write writes one line for each route, in alphabetical order: "route 3\n".
func (c *Counters) Write(w io.Writer) error {
	c.mu.Lock()
	defer c.mu.Unlock()
	for route, n := range c.m {
		if _, err := fmt.Fprintf(w, "%s %d\n", route, n); err != nil {
			return err
		}
	}
	return nil
}
