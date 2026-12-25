package goroutines

import (
	"context"
	"errors"
	"sync"
)

var ErrClosed = errors.New("channel closed before a value arrived")

// CheckAll calls check(url) for every URL concurrently and returns the results
// in the same order as urls. Each goroutine writes only its own slice index,
// so no mutex is needed.
func CheckAll(urls []string, check func(string) bool) []bool {
	results := make([]bool, len(urls))
	var wg sync.WaitGroup
	// TODO: Start one goroutine per URL with wg.Go(func() { ... }) (Go 1.25+).
	wg.Wait()
	return results
}

// Produce sends 1..n on the returned channel from a goroutine, then closes it.
// It must also stop, and still close the channel, when ctx is cancelled.
func Produce(ctx context.Context, n int) <-chan int {
	out := make(chan int)
	// TODO: Start a goroutine that defers close(out) and selects on
	// `out <- i` and `<-ctx.Done()`. Remove the close below.
	close(out)
	return out
}

// First returns the first value received from ch, ErrClosed if ch is closed,
// or ctx.Err() if ctx ends first.
func First(ctx context.Context, ch <-chan int) (int, error) {
	// TODO: select over `v, ok := <-ch` and `<-ctx.Done()`.
	return 0, nil
}
